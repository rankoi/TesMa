package jp.rankoi.tesma.data.repository

import jp.rankoi.tesma.data.local.SubjectDao
import jp.rankoi.tesma.data.local.TaskDao
import jp.rankoi.tesma.data.local.TaskEntity
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.domain.DateFormats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

/**
 * タスクリポジトリ。元 getTasks() / addTask() / completeTask() 等に対応する。
 * 教科色（customColor）は教科名管理との JOIN（ルックアップ）で付与する。
 * 見つからなければ #007bff（本家 getTasks に忠実）。
 */
class TaskRepository(private val taskDao: TaskDao, private val subjectDao: SubjectDao) {

    fun observeAll(): Flow<List<Task>> =
        combine(taskDao.observeAll(), subjectDao.observeAll()) { entities, subjects ->
            val colorMap = subjects.associate { it.name to it.color }
            entities.map { it.toDomain(colorMap[it.subject] ?: DEFAULT_COLOR) }
        }

    suspend fun getAll(): List<Task> {
        val colorMap = subjectDao.getAll().associate { it.name to it.color }
        return taskDao.getAll().map { it.toDomain(colorMap[it.subject] ?: DEFAULT_COLOR) }
    }

    suspend fun count(): Int = taskDao.count()

    /** 元 addTask(): status=未完了、createdAt=現在時刻（呼び出し側で設定）。 */
    suspend fun insert(task: Task) = taskDao.insertAll(listOf(task.toEntity()))

    /** 初回インポート用（§8）。 */
    suspend fun insertAll(tasks: List<Task>) = taskDao.insertAll(tasks.map { it.toEntity() })

    /** 元 completeTask() / undoCompleteTask(): H列（status）を ID 一致で更新。 */
    suspend fun updateStatus(id: String, status: String) = taskDao.updateStatus(id, status)

    /** issue #5: 提出フラグを更新（status と独立 — レビュー指摘）。 */
    suspend fun updateSubmitted(id: String, submitted: Boolean) = taskDao.updateSubmitted(id, submitted)

    /** 元 editTaskDetails(): D列（期限）と J列（内容）のみ更新。 */
    suspend fun updateDeadlineAndContent(id: String, deadline: LocalDate, content: String) =
        taskDao.updateDeadlineAndContent(id, DateFormats.iso(deadline), content)

    /** 元 deleteTask(): 該当行を削除。 */
    suspend fun delete(id: String) = taskDao.deleteById(id)

    companion object {
        const val DEFAULT_COLOR = "#007bff"
    }
}

private fun TaskEntity.toDomain(customColor: String): Task = Task(
    id = id,
    subject = subject,
    type = type,
    deadline = DateFormats.parseIso(deadline) ?: LocalDate.ofEpochDay(0),
    alertDays = alertDays,
    link = link,
    memo = memo,
    status = status,
    submitted = submitted,
    createdAt = createdAt,
    content = content,
    customColor = customColor
)

private fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    subject = subject,
    type = type,
    deadline = DateFormats.iso(deadline),
    alertDays = alertDays,
    link = link,
    memo = memo,
    status = status,
    submitted = submitted,
    createdAt = createdAt,
    content = content
)
