package jp.rankoi.tesma.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import jp.rankoi.tesma.R
import jp.rankoi.tesma.data.local.TesMaDatabase
import jp.rankoi.tesma.data.model.Subject
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.data.model.TaskType
import jp.rankoi.tesma.data.repository.SubjectRepository
import jp.rankoi.tesma.data.repository.TaskRepository
import jp.rankoi.tesma.data.seed.SeedImporter
import jp.rankoi.tesma.domain.FormValidation
import jp.rankoi.tesma.domain.SubjectColors
import jp.rankoi.tesma.notifications.AlertScheduler
import jp.rankoi.tesma.prefs.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** 画面（3画面 SPA + 教科名管理、§6.2）。 */
sealed interface Screen {
    data object Home : Screen
    data object List : Screen
    data class Add(val type: TaskType) : Screen
    data object Subjects : Screen
}

/** 共通ダイアログのアイコン（§6.5）。 */
enum class DialogIcon { INFO, ERROR, UNDO, DELETE }

/**
 * 共通ダイアログの状態。
 * message（解決済み文字列）または messageRes（文字列リソース）のどちらか。
 * iconTintError=true のときアイコンを error 色（§6.5: 確認型は error 色）。
 */
data class DialogState(
    val titleRes: Int,
    val message: String? = null,
    val messageRes: Int = 0,
    val icon: DialogIcon,
    val confirm: Boolean,
    val iconTintError: Boolean = false
)

/** 編集モーダルの状態（§6.5: 期限と内容のみ編集対象）。 */
data class EditState(
    val task: Task,
    val deadline: LocalDate,
    val content: String,
    val saving: Boolean
)

/** 教科エディタモーダルの状態（移植側追加: 教科名管理）。originalName が null なら追加モード。 */
data class SubjectEditorState(
    val originalName: String?,
    val name: String,
    val color: String,
    val saving: Boolean
)

/** 追加フォームの状態（§6.2③）。 */
data class AddFormState(
    val deadline: LocalDate,
    val subject: String,
    val content: String,
    val alertDaysInput: String,
    val link: String,
    val memo: String,
    val submitting: Boolean
)

/** カード処理中状態（§6.3: ボタン無効化 + 「処理中...」+ sync 逆回転）。 */
data class ProcessingState(val taskId: String, val kind: Kind) {
    enum class Kind { DELETE, COMPLETE, UNDO, SUBMIT, UNSUBMIT }
}

data class UiState(
    val screen: Screen = Screen.Home,
    val tasks: List<Task> = emptyList(),
    val subjects: List<Subject> = emptyList(),
    val subjectsLoading: Boolean = true,
    val tasksLoading: Boolean = true,
    val addForm: AddFormState = AddFormState(
        deadline = LocalDate.now(),
        subject = "",
        content = "",
        alertDaysInput = "3",
        link = "",
        memo = "",
        submitting = false
    ),
    val successVisible: Boolean = false,
    val dialog: DialogState? = null,
    val edit: EditState? = null,
    val processing: ProcessingState? = null,
    val settingsVisible: Boolean = false,
    val subjectEditor: SubjectEditorState? = null
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = TesMaDatabase.get(app)
    private val taskRepository = TaskRepository(db.taskDao(), db.subjectDao())
    private val subjectRepository = SubjectRepository(db.subjectDao())
    private val prefs = Prefs(app)

    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    private var dialogCallback: ((Boolean) -> Unit)? = null

    /** §6.2: 同時取得多重起動防止フラグ（Flow の収集単一化で対応）。 */
    private var tasksCollecting = false

    init {
        observeSubjects()
        observeTasks()
    }

    private fun observeSubjects() {
        viewModelScope.launch {
            subjectRepository.observeAll().collect { list ->
                _uiState.update { it.copy(subjects = list, subjectsLoading = false) }
            }
        }
    }

    private fun observeTasks() {
        if (tasksCollecting) return
        tasksCollecting = true
        viewModelScope.launch {
            taskRepository.observeAll()
                .catch { e ->
                    // §9.5: 取得失敗時は「通信エラー」ダイアログ様式でエラーを出す
                    _uiState.update { it.copy(tasksLoading = false) }
                    showDialog(
                        DialogState(
                            titleRes = R.string.dialog_comm_error,
                            message = e.message,
                            icon = DialogIcon.ERROR,
                            confirm = false
                        ),
                        null
                    )
                }
                .collect { list ->
                    // 本家 renderTasks: 期限昇順でソート（stable）
                    _uiState.update {
                        it.copy(tasks = list.sortedBy { task -> task.deadline }, tasksLoading = false)
                    }
                }
        }
    }

    // ----------------------------------------------------------------
    // 初回インポート（2026-12-14 ユーザー指示で廃止）
    //  - 初回起動の自動インポートと確認ダイアログ（ImportDialogHost）は削除した。
    //  - SeedImporter / tesma_seed.json は dormant（単体テスト用）としてのみ残す。
    //  - データは Room（tesma.db）+ Prefs に永続化され、アップデート
    //    （adb install -r・同一署名キー・applicationId 不変）では消えない。
    // ----------------------------------------------------------------

    // ----------------------------------------------------------------
    // ダイアログ（§6.5）
    // ----------------------------------------------------------------

    private fun showDialog(state: DialogState, callback: ((Boolean) -> Unit)?) {
        dialogCallback = callback
        _uiState.update { it.copy(dialog = state) }
    }

    fun onDialogResult(confirmed: Boolean) {
        _uiState.update { it.copy(dialog = null) }
        val callback = dialogCallback
        dialogCallback = null
        callback?.invoke(confirmed)
    }

    // ----------------------------------------------------------------
    // ナビゲーション
    // ----------------------------------------------------------------

    fun goHome() {
        _uiState.update { it.copy(screen = Screen.Home, subjectEditor = null) }
    }

    fun goToList() {
        _uiState.update { it.copy(screen = Screen.List) }
    }

    /** 本家 openAdd(): フォームリセット、期限=今日、成功メッセージ非表示。 */
    fun openAdd(type: TaskType) {
        _uiState.update {
            it.copy(
                screen = Screen.Add(type),
                addForm = AddFormState(
                    deadline = LocalDate.now(),
                    subject = "",
                    content = "",
                    alertDaysInput = "3",
                    link = "",
                    memo = "",
                    submitting = false
                ),
                successVisible = false
            )
        }
    }

    // ----------------------------------------------------------------
    // 追加フォーム（§6.2③）
    // ----------------------------------------------------------------

    fun onAddDeadlineChange(date: LocalDate) = updateForm { it.copy(deadline = date) }
    fun onAddSubjectChange(subject: String) = updateForm { it.copy(subject = subject) }
    fun onAddContentChange(content: String) = updateForm { it.copy(content = content) }
    fun onAddAlertDaysChange(value: String) = updateForm { it.copy(alertDaysInput = value) }
    fun onAddLinkChange(link: String) = updateForm { it.copy(link = link) }
    fun onAddMemoChange(memo: String) = updateForm { it.copy(memo = memo) }

    private inline fun updateForm(update: (AddFormState) -> AddFormState) {
        _uiState.update { it.copy(addForm = update(it.addForm)) }
    }

    /**
     * 本家 submitTask(): 過去日はブロック（§6.5）。
     * 必須: 教科名・内容（本家ではブラウザバリデーションがブロック）。
     * alertDays は数値入力（min=0、既定 3）。
     */
    fun submitTask() {
        val state = _uiState.value
        val form = state.addForm
        if (form.submitting) return

        val today = LocalDate.now()
        if (FormValidation.isPastDate(form.deadline, today)) {
            showDialog(
                DialogState(
                    titleRes = R.string.dialog_error,
                    messageRes = R.string.error_past_date,
                    icon = DialogIcon.ERROR,
                    confirm = false
                ),
                null
            )
            return
        }
        if (form.subject.isBlank()) return
        if (form.content.isBlank()) return
        val alertDays = FormValidation.parseAlertDays(form.alertDaysInput) ?: return

        val type = (state.screen as? Screen.Add)?.type ?: TaskType.ASSIGNMENT
        val task = Task(
            id = UUID.randomUUID().toString(),
            subject = form.subject,
            type = type.raw,
            deadline = form.deadline,
            alertDays = alertDays,
            link = form.link,
            memo = form.memo,
            status = Task.STATUS_PENDING,
            createdAt = System.currentTimeMillis(),
            content = form.content,
            customColor = SeedImporter.DEFAULT_COLOR
        )
        _uiState.update { it.copy(addForm = form.copy(submitting = true)) }
        viewModelScope.launch {
            try {
                taskRepository.insert(task)
                // 成功: フォームリセット（期限は今日に戻る）+ 成功メッセージ表示（§6.2）
                _uiState.update {
                    it.copy(
                        addForm = AddFormState(
                            deadline = LocalDate.now(),
                            subject = "",
                            content = "",
                            alertDaysInput = "3",
                            link = "",
                            memo = "",
                            submitting = false
                        ),
                        successVisible = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(addForm = it.addForm.copy(submitting = false)) }
                showDialog(
                    DialogState(
                        titleRes = R.string.dialog_comm_error,
                        message = e.message,
                        icon = DialogIcon.ERROR,
                        confirm = false
                    ),
                    null
                )
            }
        }
    }

    fun onSuccessMessageHidden() {
        _uiState.update { it.copy(successVisible = false) }
    }

    // ----------------------------------------------------------------
    // カード操作（§6.3）
    // ----------------------------------------------------------------

    fun completeTask(id: String) {
        startProcessing(id, ProcessingState.Kind.COMPLETE)
        viewModelScope.launch {
            try {
                taskRepository.updateStatus(id, Task.STATUS_COMPLETED)
            } catch (e: Exception) {
                showError(e)
            }
            stopProcessing()
        }
    }

    fun undoCompleteTask(id: String) {
        showDialog(
            DialogState(
                titleRes = R.string.dialog_undo_title,
                messageRes = R.string.dialog_undo_message,
                icon = DialogIcon.UNDO,
                confirm = true,
                iconTintError = true
            )
        ) { confirmed ->
            if (confirmed) {
                startProcessing(id, ProcessingState.Kind.UNDO)
                viewModelScope.launch {
                    try {
                        taskRepository.updateStatus(id, Task.STATUS_PENDING)
                    } catch (e: Exception) {
                        showError(e)
                    }
                    stopProcessing()
                }
            }
        }
    }

    /**
     * issue #5: 課題を「提出済み」にする。提出済みタスクはリマインド通知の対象外
     * （AlertRules.itemFor が null を返す）。
     */
    fun submitAssignment(id: String) {
        startProcessing(id, ProcessingState.Kind.SUBMIT)
        viewModelScope.launch {
            try {
                taskRepository.updateStatus(id, Task.STATUS_SUBMITTED)
            } catch (e: Exception) {
                showError(e)
            }
            stopProcessing()
        }
    }

    /** issue #5: 提出の取り消し（確認ダイアログ経由で「未完了」に戻す）。 */
    fun undoSubmit(id: String) {
        showDialog(
            DialogState(
                titleRes = R.string.dialog_undo_submit_title,
                messageRes = R.string.dialog_undo_message,
                icon = DialogIcon.UNDO,
                confirm = true,
                iconTintError = true
            )
        ) { confirmed ->
            if (confirmed) {
                startProcessing(id, ProcessingState.Kind.UNSUBMIT)
                viewModelScope.launch {
                    try {
                        taskRepository.updateStatus(id, Task.STATUS_PENDING)
                    } catch (e: Exception) {
                        showError(e)
                    }
                    stopProcessing()
                }
            }
        }
    }

    fun deleteTask(id: String) {
        showDialog(
            DialogState(
                titleRes = R.string.dialog_delete_title,
                messageRes = R.string.dialog_delete_message,
                icon = DialogIcon.DELETE,
                confirm = true,
                iconTintError = true
            )
        ) { confirmed ->
            if (confirmed) {
                startProcessing(id, ProcessingState.Kind.DELETE)
                viewModelScope.launch {
                    try {
                        taskRepository.delete(id)
                    } catch (e: Exception) {
                        showError(e)
                    }
                    stopProcessing()
                }
            }
        }
    }

    private fun startProcessing(id: String, kind: ProcessingState.Kind) {
        _uiState.update { it.copy(processing = ProcessingState(id, kind)) }
    }

    private fun stopProcessing() {
        _uiState.update { it.copy(processing = null) }
    }

    private fun showError(e: Exception) {
        showDialog(
            DialogState(
                titleRes = R.string.dialog_comm_error,
                message = e.message,
                icon = DialogIcon.ERROR,
                confirm = false
            ),
            null
        )
    }

    // ----------------------------------------------------------------
    // 編集モーダル（§6.5: 期限・実施日と内容・範囲のみ）
    // ----------------------------------------------------------------

    fun openEdit(task: Task) {
        _uiState.update { it.copy(edit = EditState(task, task.deadline, task.content, false)) }
    }

    fun closeEdit() {
        _uiState.update { it.copy(edit = null) }
    }

    fun onEditDeadlineChange(date: LocalDate) {
        _uiState.update { it.copy(edit = it.edit?.copy(deadline = date)) }
    }

    fun onEditContentChange(content: String) {
        _uiState.update { it.copy(edit = it.edit?.copy(content = content)) }
    }

    /** 本家 submitEditTask(): 期限と内容のみ更新。過去日は保存時にもブロック。 */
    fun saveEdit() {
        val edit = _uiState.value.edit ?: return
        if (edit.saving) return
        if (edit.content.isBlank()) return // 必須
        val today = LocalDate.now()
        if (FormValidation.isPastDate(edit.deadline, today)) {
            showDialog(
                DialogState(
                    titleRes = R.string.dialog_error,
                    messageRes = R.string.error_past_date,
                    icon = DialogIcon.ERROR,
                    confirm = false
                ),
                null
            )
            return
        }
        _uiState.update { it.copy(edit = edit.copy(saving = true)) }
        viewModelScope.launch {
            try {
                taskRepository.updateDeadlineAndContent(edit.task.id, edit.deadline, edit.content)
                // 保存成功で一覧は Flow 経由で自動再読込
                _uiState.update { it.copy(edit = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(edit = it.edit?.copy(saving = false)) }
                showDialog(
                    DialogState(
                        titleRes = R.string.dialog_comm_error,
                        message = e.message,
                        icon = DialogIcon.ERROR,
                        confirm = false
                    ),
                    null
                )
            }
        }
    }

    // ----------------------------------------------------------------
    // 教科名管理（移植側追加: 学年変更対応の教科 CRUD）
    // ----------------------------------------------------------------

    fun goToSubjects() {
        _uiState.update { it.copy(screen = Screen.Subjects, subjectEditor = null) }
    }

    fun openSubjectAdd() {
        _uiState.update { it.copy(subjectEditor = SubjectEditorState(null, "", "", false)) }
    }

    fun openSubjectEdit(subject: Subject) {
        _uiState.update {
            it.copy(subjectEditor = SubjectEditorState(subject.name, subject.name, subject.color, false))
        }
    }

    fun closeSubjectEditor() {
        _uiState.update { it.copy(subjectEditor = null) }
    }

    fun onSubjectEditorNameChange(name: String) {
        _uiState.update { it.copy(subjectEditor = it.subjectEditor?.copy(name = name)) }
    }

    fun onSubjectEditorColorChange(color: String) {
        _uiState.update { it.copy(subjectEditor = it.subjectEditor?.copy(color = color)) }
    }

    /**
     * 教科の保存（追加 / 色更新 / 名前変更）。
     * - 教科名は必須（trim 後空ならエラーダイアログ）。
     * - 色は SubjectColors.normalize で検証・正規化（空→既定 #007bff、不正→エラー）。
     * - 名前変更時・追加時に同名が既にあればエラー。
     * 既存タスクの教科名は変更されない（本家 教科名管理 はタスクと独立）。
     */
    fun saveSubject() {
        val editor = _uiState.value.subjectEditor ?: return
        if (editor.saving) return
        val name = editor.name.trim()
        if (name.isEmpty()) {
            showDialog(
                DialogState(
                    titleRes = R.string.dialog_error,
                    messageRes = R.string.error_subject_name,
                    icon = DialogIcon.ERROR,
                    confirm = false
                ),
                null
            )
            return
        }
        val color = SubjectColors.normalize(editor.color)
        if (color == null) {
            showDialog(
                DialogState(
                    titleRes = R.string.dialog_error,
                    messageRes = R.string.error_subject_color,
                    icon = DialogIcon.ERROR,
                    confirm = false
                ),
                null
            )
            return
        }
        val original = editor.originalName
        _uiState.update { it.copy(subjectEditor = editor.copy(saving = true)) }
        viewModelScope.launch {
            try {
                val isChange = (original ?: "") != name
                if (isChange && subjectRepository.exists(name)) {
                    _uiState.update { it.copy(subjectEditor = editor.copy(saving = false)) }
                    showDialog(
                        DialogState(
                            titleRes = R.string.dialog_error,
                            messageRes = R.string.error_subject_duplicate,
                            icon = DialogIcon.ERROR,
                            confirm = false
                        ),
                        null
                    )
                    return@launch
                }
                if (original == null) {
                    subjectRepository.insert(Subject(name, color))
                } else if (isChange) {
                    subjectRepository.rename(original, name, color)
                } else {
                    subjectRepository.updateColor(original, color)
                }
                _uiState.update { it.copy(subjectEditor = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(subjectEditor = editor.copy(saving = false)) }
                showError(e)
            }
        }
    }

    /** 教科の削除（確認ダイアログ経由）。参照タスクは残る（色は既定 #007bff）。 */
    fun deleteSubject(name: String) {
        showDialog(
            DialogState(
                titleRes = R.string.dialog_subject_delete_title,
                messageRes = R.string.dialog_subject_delete_message,
                icon = DialogIcon.DELETE,
                confirm = true,
                iconTintError = true
            )
        ) { confirmed ->
            if (confirmed) {
                viewModelScope.launch {
                    try {
                        subjectRepository.delete(name)
                    } catch (e: Exception) {
                        showError(e)
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------------
    // 通知設定（移植側追加、§7.2: 時刻変更可能）
    // ----------------------------------------------------------------

    fun openSettings() {
        _uiState.update { it.copy(settingsVisible = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(settingsVisible = false) }
    }

    fun saveNotificationTime(hour: Int, minute: Int) {
        prefs.notifyHour = hour
        prefs.notifyMinute = minute
        AlertScheduler.schedule(getApplication(), force = true)
        _uiState.update { it.copy(settingsVisible = false) }
    }
}