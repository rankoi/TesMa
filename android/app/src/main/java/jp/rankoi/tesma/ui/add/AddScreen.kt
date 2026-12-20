package jp.rankoi.tesma.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.rankoi.tesma.R
import jp.rankoi.tesma.data.model.TaskType
import jp.rankoi.tesma.ui.AddFormState
import jp.rankoi.tesma.ui.AppViewModel
import jp.rankoi.tesma.ui.Screen
import jp.rankoi.tesma.ui.UiState
import jp.rankoi.tesma.ui.components.TesMaDatePickerDialog
import jp.rankoi.tesma.ui.components.TesMaTextArea
import jp.rankoi.tesma.ui.components.rememberPressScale
import jp.rankoi.tesma.ui.theme.Background
import jp.rankoi.tesma.ui.theme.OnPrimary
import jp.rankoi.tesma.ui.theme.OnPrimaryContainer
import jp.rankoi.tesma.ui.theme.OnSecondaryFixedVariant
import jp.rankoi.tesma.ui.theme.OnSurface
import jp.rankoi.tesma.ui.theme.OnSurfaceVariant
import jp.rankoi.tesma.ui.theme.OutlineVariant
import jp.rankoi.tesma.ui.theme.Primary
import jp.rankoi.tesma.ui.theme.PrimaryContainer
import jp.rankoi.tesma.ui.theme.PrimaryDim
import jp.rankoi.tesma.ui.theme.Surface
import jp.rankoi.tesma.ui.theme.SurfaceContainerHigh
import jp.rankoi.tesma.ui.theme.SurfaceContainerLow
import jp.rankoi.tesma.ui.theme.SurfaceContainerLowest
import jp.rankoi.tesma.ui.theme.SurfaceVariant
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale

/** ③ 追加（§6.2③）。 */
@Composable
fun AddScreen(vm: AppViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val type = (state.screen as? Screen.Add)?.type ?: TaskType.ASSIGNMENT
    val form = state.addForm
    val scrollState = rememberScrollState()
    var subjectExpanded by remember { mutableStateOf(false) }
    val wide = LocalConfiguration.current.screenWidthDp >= 768

    // §6.2 / §6.7: 登録成功時 scroll to top + 4秒後に自動で消える
    LaunchedEffect(state.successVisible) {
        if (state.successVisible) {
            scrollState.animateScrollTo(0)
            delay(4000)
            vm.onSuccessMessageHidden()
        }
    }

    val titleRes =
        if (type == TaskType.QUIZ) R.string.add_title_quiz else R.string.add_title_assignment
    val contentLabelRes =
        if (type == TaskType.QUIZ) R.string.label_scope else R.string.label_content
    val contentPlaceholderRes =
        if (type == TaskType.QUIZ) R.string.placeholder_scope else R.string.placeholder_content

    // 2026-12-14 バグ修正: 入力欄（内容・何日前に警告する？等）外タップでキーボードを閉じる
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .imePadding()
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            }
    ) {
        // グラスナビ ヘッダー
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface.copy(alpha = 0.7f))
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val (backIs, backMod) = rememberPressScale()
                Row(
                    modifier = backMod
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .clickable(interactionSource = backIs, indication = null) {
                            vm.goHome()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        stringResource(R.string.back),
                        color = OnSurfaceVariant,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    stringResource(R.string.app_name),
                    color = Primary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.05).em,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
                .padding(top = 32.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 672.dp)) {
                // タイトルセクション
                Text(
                    stringResource(titleRes),
                    color = OnSurface,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.05).em,
                    modifier = Modifier.padding(bottom = 40.dp)
                )
                if (state.successVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryContainer)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_circle),
                            contentDescription = null,
                            tint = OnPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            stringResource(R.string.add_success),
                            color = OnPrimaryContainer,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
                // サブタイトル（add_subtitle_*）は 2026-12-14 のユーザー指示で削除

                // フォーム（space-y-8 = 32dp）
                Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    // 期限・実施日 ＋ 教科名
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            DeadlineField(
                                deadline = form.deadline,
                                modifier = Modifier.weight(1f),
                                onPick = vm::onAddDeadlineChange
                            )
                            SubjectField(
                                state = state,
                                form = form,
                                expanded = subjectExpanded,
                                onExpandedChange = { subjectExpanded = it },
                                modifier = Modifier.weight(1f),
                                onSubjectChange = vm::onAddSubjectChange
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            DeadlineField(
                                deadline = form.deadline,
                                modifier = Modifier.fillMaxWidth(),
                                onPick = vm::onAddDeadlineChange
                            )
                            SubjectField(
                                state = state,
                                form = form,
                                expanded = subjectExpanded,
                                onExpandedChange = { subjectExpanded = it },
                                modifier = Modifier.fillMaxWidth(),
                                onSubjectChange = vm::onAddSubjectChange
                            )
                        }
                    }

                    // 内容（課題）/ 範囲（テスト）: textarea rows=4、必須
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FieldLabel(stringResource(contentLabelRes))
                        TesMaTextArea(
                            value = form.content,
                            onValueChange = vm::onAddContentChange,
                            placeholder = stringResource(contentPlaceholderRes),
                            minLines = 4
                        )
                    }

                    // 何日前に警告する？: 数値入力、既定 3、min 0、接尾辞「日前」
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FieldLabel(stringResource(R.string.field_alert_days))
                        AlertDaysField(
                            value = form.alertDaysInput,
                            onValueChange = vm::onAddAlertDaysChange
                        )
                    }

                    // リンク (任意) ＋ メモ (任意): card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceContainerLowest)
                            .border(1.dp, SurfaceVariant, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FieldLabel(stringResource(R.string.field_link))
                            TesMaTextField(
                                value = form.link,
                                onValueChange = vm::onAddLinkChange,
                                placeholder = stringResource(R.string.placeholder_link),
                                iconRes = R.drawable.ic_link,
                                keyboardType = KeyboardType.Uri
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FieldLabel(stringResource(R.string.field_memo))
                            TesMaTextField(
                                value = form.memo,
                                onValueChange = vm::onAddMemoChange,
                                placeholder = stringResource(R.string.placeholder_memo),
                                iconRes = R.drawable.ic_notes
                            )
                        }
                    }

                    // 登録ボタン（h-72px、rounded-full、グラデーション shadow、task_alt FILL=1）
                    val (submitIs, submitMod) = rememberPressScale()
                    Box(
                        modifier = submitMod
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(72.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Primary, PrimaryDim)))
                            .shadow(
                                10.dp,
                                CircleShape,
                                ambientColor = Primary.copy(alpha = 0.3f),
                                spotColor = Primary.copy(alpha = 0.3f)
                            )
                            .clickable(
                                enabled = !form.submitting,
                                interactionSource = submitIs, indication = null
                            ) { vm.submitTask() }
                            .alpha(if (form.submitting) 0.5f else 1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_task_alt),
                                contentDescription = null,
                                tint = OnPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                stringResource(
                                    if (form.submitting) R.string.submitting else R.string.submit
                                ),
                                color = OnPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // フッター（全画面共通）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.footer_copyright),
                    color = OnSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(vertical = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        color = OnSurfaceVariant,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

/** 期限・実施日（日付ピッカー。min=今日 は保存時バリデーション、§6.5）。 */
@Composable
private fun DeadlineField(
    deadline: LocalDate,
    modifier: Modifier,
    onPick: (LocalDate) -> Unit
) {
    // 2026-12-14: カスタム Compose 日付ピッカー（枠外タップで選択を反映、キャンセルのみ破棄）
    var showDatePicker by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FieldLabel(stringResource(R.string.field_deadline))
        val (fieldIs, fieldMod) = rememberPressScale()
        Box(
            modifier = fieldMod
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceContainerHigh)
                .clickable(interactionSource = fieldIs, indication = null) {
                    showDatePicker = true
                }
                .padding(start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar_today),
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    String.format(
                        Locale.ROOT,
                        "%04d/%02d/%02d",
                        deadline.year,
                        deadline.monthValue,
                        deadline.dayOfMonth
                    ),
                    color = OnSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (showDatePicker) {
            TesMaDatePickerDialog(
                initialDate = deadline,
                onDismiss = { showDatePicker = false },
                onApply = onPick
            )
        }
    }
}

/** 教科名セレクト（book_5 アイコン。必須）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectField(
    state: UiState,
    form: AddFormState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier,
    onSubjectChange: (String) -> Unit
) {
    val placeholder = stringResource(R.string.subject_placeholder)
    val display = if (state.subjectsLoading) {
        stringResource(R.string.loading)
    } else {
        form.subject.ifEmpty { placeholder }
    }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FieldLabel(stringResource(R.string.field_subject))
            val (fieldIs, fieldMod) = rememberPressScale()
            Box(
                modifier = fieldMod
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceContainerHigh)
                    // 修正: menuAnchor() 无だと ExposedDropdownMenuBox 内部の FocusRequester が
                    // 未接続となり、展開時に IllegalStateException (FocusRequester is not initialized) でクラッシュする
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .clickable(interactionSource = fieldIs, indication = null) {
                        onExpandedChange(!expanded)
                    }
                    .padding(start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book_5),
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        display,
                        color = OnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_expand_more),
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            DropdownMenuItem(
                text = { Text(placeholder) },
                onClick = {
                    onSubjectChange("")
                    onExpandedChange(false)
                }
            )
            state.subjects.forEach { subject ->
                DropdownMenuItem(
                    text = { Text(subject.name) },
                    onClick = {
                        onSubjectChange(subject.name)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}

/**
 * 何日前に警告する？（数値入力・数字のみ・既定 3）。
 *
 * issue #7（レビュー指摘）: 64dp の入力枠全体（アイコン・余白を含む）をタップ可能にする。
 * 以前はテキストが描画される 1 行帯しかタップできず、枠上下やアイコンをタップすると
 * キーボードが開かなかった。FocusRequester で枠全体のクリックをフィールドのフォーカスに
 * 紐付ける。
 */
@Composable
private fun AlertDaysField(value: String, onValueChange: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerLow)
            .border(1.dp, SurfaceVariant, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .clickable { focusRequester.requestFocus() },
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notifications_active),
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                    BasicTextField(
                        value = value,
                        // 数値入力（min=0）に忠実: 数字のみ許容
                        onValueChange = { newValue ->
                            if (newValue.all { it.isDigit() }) onValueChange(newValue)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(Primary),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                    )
                }
            }
            Text(
                stringResource(R.string.suffix_days_before),
                color = OnSurfaceVariant,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    }
}

/**
 * 1行テキスト入力（アイコン付き）。リンク・メモ用。
 *
 * issue #7（レビュー指摘で修正）: 表示枠全体（アイコン・左右余白を含む）をタップ可能にする。
 * BasicTextField だけを高さ方向に広げるだけではアイコンと余白がタップ領域から外れるため、
 * FocusRequester で枠全体のクリックをフィールドのフォーカスに紐付けた。
 * （以前はテキスト/placeholder が描画される 1 行帯しかタップできず、枠の上下やアイコンを
 * タップするとキーボードが開かなかった。）
 */
@Composable
private fun TesMaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val focusRequester = remember { FocusRequester() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceContainerLow)
            .clickable { focusRequester.requestFocus() }
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = OnSecondaryFixedVariant,
            modifier = Modifier.size(24.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            textStyle = TextStyle(
                color = OnSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(Primary),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusRequester(focusRequester),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = OutlineVariant,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}