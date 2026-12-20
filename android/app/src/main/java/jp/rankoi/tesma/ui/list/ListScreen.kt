package jp.rankoi.tesma.ui.list

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.rankoi.tesma.R
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.domain.DateFormats
import jp.rankoi.tesma.domain.DeadlineBadge
import jp.rankoi.tesma.domain.FormValidation
import jp.rankoi.tesma.domain.TaskDisplay
import jp.rankoi.tesma.domain.TaskDisplayLogic
import jp.rankoi.tesma.ui.AppViewModel
import jp.rankoi.tesma.ui.ProcessingState
import jp.rankoi.tesma.ui.components.alertGlow
import jp.rankoi.tesma.ui.components.rememberPressScale
import jp.rankoi.tesma.ui.components.rememberPulseAlpha
import jp.rankoi.tesma.ui.components.spinReverse
import jp.rankoi.tesma.ui.theme.Background
import jp.rankoi.tesma.ui.theme.Error
import jp.rankoi.tesma.ui.theme.ErrorContainer
import jp.rankoi.tesma.ui.theme.ErrorDim
import jp.rankoi.tesma.ui.theme.OnError
import jp.rankoi.tesma.ui.theme.OnPrimary
import jp.rankoi.tesma.ui.theme.OnSecondaryContainer
import jp.rankoi.tesma.ui.theme.OnSurface
import jp.rankoi.tesma.ui.theme.OnSurfaceVariant
import jp.rankoi.tesma.ui.theme.OnTertiary
import jp.rankoi.tesma.ui.theme.Outline
import jp.rankoi.tesma.ui.theme.OutlineVariant
import jp.rankoi.tesma.ui.theme.Primary
import jp.rankoi.tesma.ui.theme.PrimaryDim
import jp.rankoi.tesma.ui.theme.SecondaryContainer
import jp.rankoi.tesma.ui.theme.Surface
import jp.rankoi.tesma.ui.theme.SurfaceContainer
import jp.rankoi.tesma.ui.theme.SurfaceContainerHigh
import jp.rankoi.tesma.ui.theme.SurfaceContainerHighest
import jp.rankoi.tesma.ui.theme.SurfaceContainerLow
import jp.rankoi.tesma.ui.theme.SurfaceContainerLowest
import jp.rankoi.tesma.ui.theme.SurfaceVariant
import jp.rankoi.tesma.ui.theme.Tertiary
import java.time.LocalDate

/** ② 一覧（§6.2②）。 */
@Composable
fun ListScreen(vm: AppViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        // グラスナビ ヘッダー（rgba(250,249,254,0.7)）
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
                // ホームに戻る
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 通知設定（移植側追加、§7.2: 時刻変更可能）
                    val (notifIs, notifMod) = rememberPressScale()
                    Box(
                        modifier = notifMod
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                            .clickable(interactionSource = notifIs, indication = null) {
                                vm.openSettings()
                            }
                            .padding(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notifications_active),
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        stringResource(R.string.app_name),
                        color = Primary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.05).em,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 32.dp, bottom = 24.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 768.dp)) {
                Text(
                    stringResource(R.string.list_title),
                    color = OnSurface,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.025).em,
                    modifier = Modifier.padding(bottom = 40.dp)
                )
                // list_subtitle は 2026-12-14 のユーザー指示で削除

                when {
                    state.tasksLoading -> LoadingBlock()
                    else -> {
                        val displays = TaskDisplayLogic.prepare(state.tasks, today)
                        if (displays.isEmpty()) {
                            // 2026-12-14 ユーザー指示: タスクはあるが全件が期限フィルタで
                            // 非描画のときも空状態を表示する（従来は tasks.isEmpty() のときのみ）
                            EmptyBlock()
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                                displays.forEach { display ->
                                    TaskCard(
                                        display = display,
                                        vm = vm,
                                        processing = state.processing
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // フッター（全画面共通）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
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
private fun LoadingBlock() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sync),
            contentDescription = null,
            tint = Primary,
            modifier = Modifier
                .size(32.dp)
                .spinReverse()
        )
        Text(
            stringResource(R.string.list_loading),
            color = Primary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmptyBlock() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainer)
            .padding(vertical = 64.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_task),
            contentDescription = null,
            tint = OnSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.list_empty_title),
            color = OnSurfaceVariant,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.list_empty_subtitle),
            color = OnSurfaceVariant.copy(alpha = 0.8f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

// ---------------------------------------------------------------------
// タスクカード（§6.3）
// ---------------------------------------------------------------------

@Composable
fun TaskCard(display: TaskDisplay, vm: AppViewModel, processing: ProcessingState?) {
    val task = display.task
    // 完了済み・提出済みカード: くたびれ表示（issue #5: 提出も「済み」状態として扱う）
    val dimmed = task.isCompleted || task.isSubmitted
    val wide = LocalConfiguration.current.screenWidthDp >= 768
    val textColor = if (dimmed) OnSurface.copy(alpha = 0.5f) else OnSurface
    // §6.3: ストライプ色 customColor || '#495f8b'
    val stripeColor = parseColor(task.customColor) ?: PrimaryDim
    val cardShape = RoundedCornerShape(12.dp)
    val cardBackground =
        if (dimmed) SurfaceContainerLow.copy(alpha = 0.5f) else SurfaceContainerLowest

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBackground)
            .then(if (!dimmed && display.glow) Modifier.alertGlow(cardShape) else Modifier)
            // 完了済み・提出済みカード: 全体 opacity 70%
            .alpha(if (dimmed) 0.7f else 1f)
    ) {
        if (wide) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .background(stripeColor)
                )
                TaskCardContent(display, textColor, Modifier.weight(1f).padding(24.dp))
                TaskCardActions(display, processing, vm, Modifier.padding(24.dp))
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .background(stripeColor)
                )
                Column(modifier = Modifier.weight(1f)) {
                    TaskCardContent(display, textColor, Modifier.padding(24.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(SurfaceVariant)
                    )
                    TaskCardActions(
                        display,
                        processing,
                        vm,
                        Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}

private fun parseColor(value: String): Color? = runCatching {
    Color(android.graphics.Color.parseColor(value))
}.getOrNull()

@Composable
private fun TaskCardContent(
    display: TaskDisplay,
    textColor: Color,
    modifier: Modifier
) {
    val task = display.task
    val isQuiz = task.isQuiz
    val wide = LocalConfiguration.current.screenWidthDp >= 768
    val contentLabel =
        if (isQuiz) stringResource(R.string.label_scope) else stringResource(R.string.label_content)
    val dateLabel =
        if (isQuiz) stringResource(R.string.label_quiz_date) else stringResource(R.string.label_deadline)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // ヘッダー行: 教科名 + 期限バッジ + 種別バッジ
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(task.subject, color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            DeadlineBadgeView(display.badge)
            TypeBadge(type = task.type, isQuiz = isQuiz)
        }

        // 2列グリッド（md 以上）/ 1列（モバイル）
        if (wide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ContentBlock(contentLabel, task.content, textColor, Modifier.weight(1f))
                DateBlock(dateLabel, task.deadline, textColor, Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ContentBlock(contentLabel, task.content, textColor, Modifier.fillMaxWidth())
                DateBlock(dateLabel, task.deadline, textColor, Modifier.fillMaxWidth())
            }
        }

        // メモ（ある場合）
        if (task.memo.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SectionLabel(stringResource(R.string.label_memo))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceContainer)
                        .padding(12.dp)
                ) {
                    Text(task.memo, color = OnSurfaceVariant, fontSize = 14.sp)
                }
            }
        }

        // リンク（ある場合）。http/https のスキームのみボタンを表示（issue #3）
        if (FormValidation.isSafeLink(task.link)) {
            LinkButton(link = task.link)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = Outline,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.05.em
    )
}

@Composable
private fun ContentBlock(label: String, content: String, textColor: Color, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(label)
        // 改行を保持（本家 whitespace-pre-wrap 相当）
        Text(
            content,
            color = textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 28.sp
        )
    }
}

@Composable
private fun DateBlock(label: String, date: LocalDate, textColor: Color, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(label)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_event),
                contentDescription = null,
                tint = Outline,
                modifier = Modifier.size(18.dp)
            )
            Text(
                DateFormats.yearMonthDay(date),
                color = textColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TypeBadge(type: String, isQuiz: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isQuiz) Tertiary else Primary)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            type,
            color = if (isQuiz) OnTertiary else OnPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** §6.4 期限バッジ。 */
@Composable
private fun DeadlineBadgeView(badge: DeadlineBadge) {
    when (badge) {
        is DeadlineBadge.Completed -> {
            val label = if (badge.isQuiz) {
                stringResource(R.string.badge_quiz_completed)
            } else {
                stringResource(R.string.badge_completed)
            }
            BadgePill(label, SurfaceContainerHighest, OnSurfaceVariant, FontWeight.SemiBold, alpha = 1f)
        }

        // issue #5: 提出済みバッジ
        DeadlineBadge.Submitted -> {
            BadgePill(
                stringResource(R.string.badge_submitted),
                SurfaceContainerHighest,
                OnSurfaceVariant,
                FontWeight.SemiBold,
                alpha = 1f
            )
        }

        is DeadlineBadge.DaysAfter -> {
            val label = stringResource(R.string.badge_days_after, badge.days)
            if (badge.warning) {
                BadgePill(label, ErrorContainer.copy(alpha = 0.2f), Error, FontWeight.SemiBold, alpha = 1f)
            } else {
                BadgePill(label, SecondaryContainer, OnSecondaryContainer, FontWeight.SemiBold, alpha = 1f)
            }
        }

        DeadlineBadge.Today -> {
            BadgePill(
                stringResource(R.string.badge_today),
                Error,
                OnError,
                FontWeight.Bold,
                alpha = rememberPulseAlpha()
            )
        }

        is DeadlineBadge.Expired -> {
            BadgePill(
                stringResource(R.string.badge_expired, badge.daysOver),
                ErrorDim,
                OnError,
                FontWeight.Bold,
                alpha = 1f
            )
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    background: Color,
    contentColor: Color,
    fontWeight: FontWeight,
    alpha: Float
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .alpha(alpha)
    ) {
        Text(text, color = contentColor, fontSize = 12.sp, fontWeight = fontWeight)
    }
}

@Composable
private fun LinkButton(link: String) {
    val context = LocalContext.current
    val (interactionSource, scaleModifier) = rememberPressScale()
    Row(
        modifier = scaleModifier
            .clip(RoundedCornerShape(8.dp))
            .background(Primary.copy(alpha = 0.1f))
            .clickable(interactionSource = interactionSource, indication = null) {
                // 外部ブラウザで開く（ユーザー操作時のみ。オフラインアプリでもリンク先は外部）
                // スキーム検証（http/https のみ）を通過したリンクのみ起動する（issue #3）
                // trim 済みの値で検証と Uri.parse の両方行う（レビュー指摘: 検証値と
                // 実値の不一致で「表示されるのにタップで何も起きない」状態を防ぐ）
                val normalized = link.trim()
                if (FormValidation.isSafeLink(normalized)) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                    } catch (e: Exception) {
                        // ブラウザがない場合は無視
                    }
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_link),
            contentDescription = null,
            tint = Primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            stringResource(R.string.open_link),
            color = Primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ---------------------------------------------------------------------
// アクションボタン（§6.3）
// ---------------------------------------------------------------------

@Composable
private fun TaskCardActions(
    display: TaskDisplay,
    processing: ProcessingState?,
    vm: AppViewModel,
    modifier: Modifier
) {
    val task = display.task
    val wide = LocalConfiguration.current.screenWidthDp >= 768
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = if (wide) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = if (wide) Modifier else Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val itemModifier = if (wide) Modifier else Modifier.weight(1f)
            DeleteButton(task, processing, vm, itemModifier)
            EditButton(task, vm, itemModifier)
        }
        val fullModifier = if (wide) Modifier else Modifier.fillMaxWidth()
        // issue #5: 「完了」と「提出」は独立フラグ（レビュー指摘）。課題は両トグルを、
        // テストは完了トグルのみ表示する。
        if (task.isQuiz) {
            // テスト: 完了トグルのみ（提出は課題のみ。issue #5）
            if (task.isCompleted) {
                UndoButton(task, processing, vm, fullModifier)
            } else {
                CompleteButton(task, processing, vm, fullModifier)
            }
        } else if (wide) {
            // 課題（ワイド）: 完了トグル＋提出トグルを横並び
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (task.isCompleted) UndoButton(task, processing, vm, Modifier)
                else CompleteButton(task, processing, vm, Modifier)
                if (task.isSubmitted) UndoSubmitButton(task, processing, vm, Modifier)
                else SubmitButton(task, processing, vm, Modifier)
            }
        } else {
            // 課題（狭い画面）: 縦積みの全幅配置。半分の幅だと「処理中...」が見切れる
            // ため（レビュー指摘）
            if (task.isCompleted) UndoButton(task, processing, vm, fullModifier)
            else CompleteButton(task, processing, vm, fullModifier)
            if (task.isSubmitted) UndoSubmitButton(task, processing, vm, fullModifier)
            else SubmitButton(task, processing, vm, fullModifier)
        }
    }
}

@Composable
private fun DeleteButton(
    task: Task,
    processing: ProcessingState?,
    vm: AppViewModel,
    modifier: Modifier
) {
    val processingThis =
        processing?.taskId == task.id && processing?.kind == ProcessingState.Kind.DELETE
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = scaleModifier
            .then(modifier)
            .clip(CircleShape)
            .background(ErrorContainer.copy(alpha = 0.1f))
            .clickable(
                enabled = !processingThis,
                interactionSource = interactionSource, indication = null
            ) { vm.deleteTask(task.id) }
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .alpha(if (processingThis) 0.5f else 1f),
        contentAlignment = Alignment.Center
    ) {
        if (processingThis) {
            Icon(
                painter = painterResource(R.drawable.ic_sync),
                contentDescription = null,
                tint = Error,
                modifier = Modifier
                    .size(18.dp)
                    .spinReverse()
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = null,
                tint = Error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EditButton(task: Task, vm: AppViewModel, modifier: Modifier) {
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = scaleModifier
            .then(modifier)
            .clip(CircleShape)
            .background(SecondaryContainer.copy(alpha = 0.5f))
            .clickable(interactionSource = interactionSource, indication = null) {
                vm.openEdit(task)
            }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = null,
                tint = OnSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                stringResource(R.string.edit),
                color = OnSecondaryContainer,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CompleteButton(
    task: Task,
    processing: ProcessingState?,
    vm: AppViewModel,
    modifier: Modifier
) {
    val processingThis =
        processing?.taskId == task.id && processing?.kind == ProcessingState.Kind.COMPLETE
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = scaleModifier
            .then(modifier)
            .clip(CircleShape)
            .background(Primary)
            .clickable(
                enabled = !processingThis,
                interactionSource = interactionSource, indication = null
            ) { vm.completeTask(task.id) }
            .padding(horizontal = 32.dp, vertical = 12.dp)
            .alpha(if (processingThis) 0.5f else 1f),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (processingThis) {
                Icon(
                    painter = painterResource(R.drawable.ic_sync),
                    contentDescription = null,
                    tint = OnPrimary,
                    modifier = Modifier
                        .size(18.dp)
                        .spinReverse()
                )
                Text(
                    stringResource(R.string.processing),
                    color = OnPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                // §9.7: 完了/check_circle ↔ 対策完了/verified
                Icon(
                    painter = painterResource(
                        if (task.isQuiz) R.drawable.ic_verified else R.drawable.ic_check_circle
                    ),
                    contentDescription = null,
                    tint = OnPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(if (task.isQuiz) R.string.complete_quiz else R.string.complete),
                    color = OnPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UndoButton(
    task: Task,
    processing: ProcessingState?,
    vm: AppViewModel,
    modifier: Modifier
) {
    val processingThis =
        processing?.taskId == task.id && processing?.kind == ProcessingState.Kind.UNDO
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = scaleModifier
            .then(modifier)
            .clip(CircleShape)
            .background(SurfaceContainerHigh)
            .border(1.dp, OutlineVariant.copy(alpha = 0.3f), CircleShape)
            .clickable(
                enabled = !processingThis,
                interactionSource = interactionSource, indication = null
            ) { vm.undoCompleteTask(task.id) }
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .alpha(if (processingThis) 0.5f else 1f),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (processingThis) {
                Icon(
                    painter = painterResource(R.drawable.ic_sync),
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .spinReverse()
                )
                Text(
                    stringResource(R.string.processing),
                    color = OnSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_undo),
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.undo_complete),
                    color = OnSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** issue #5: 提出ボタン（課題）。タップで「提出済み」になり、以後リマインド通知の対象外になる。 */
@Composable
private fun SubmitButton(
    task: Task,
    processing: ProcessingState?,
    vm: AppViewModel,
    modifier: Modifier
) {
    val processingThis =
        processing?.taskId == task.id && processing?.kind == ProcessingState.Kind.SUBMIT
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = scaleModifier
            .then(modifier)
            .clip(CircleShape)
            .background(SecondaryContainer)
            .clickable(
                enabled = !processingThis,
                interactionSource = interactionSource, indication = null
            ) { vm.submitAssignment(task.id) }
            .padding(horizontal = 32.dp, vertical = 12.dp)
            .alpha(if (processingThis) 0.5f else 1f),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (processingThis) {
                Icon(
                    painter = painterResource(R.drawable.ic_sync),
                    contentDescription = null,
                    tint = OnSecondaryContainer,
                    modifier = Modifier
                        .size(18.dp)
                        .spinReverse()
                )
                Text(
                    stringResource(R.string.processing),
                    color = OnSecondaryContainer,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_task_alt),
                    contentDescription = null,
                    tint = OnSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.submit_button),
                    color = OnSecondaryContainer,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** issue #5: 提出の取り消し（確認ダイアログ経由で「未完了」に戻す）。 */
@Composable
private fun UndoSubmitButton(
    task: Task,
    processing: ProcessingState?,
    vm: AppViewModel,
    modifier: Modifier
) {
    val processingThis =
        processing?.taskId == task.id && processing?.kind == ProcessingState.Kind.UNSUBMIT
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = scaleModifier
            .then(modifier)
            .clip(CircleShape)
            .background(SurfaceContainerHigh)
            .border(1.dp, OutlineVariant.copy(alpha = 0.3f), CircleShape)
            .clickable(
                enabled = !processingThis,
                interactionSource = interactionSource, indication = null
            ) { vm.undoSubmit(task.id) }
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .alpha(if (processingThis) 0.5f else 1f),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (processingThis) {
                Icon(
                    painter = painterResource(R.drawable.ic_sync),
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .spinReverse()
                )
                Text(
                    stringResource(R.string.processing),
                    color = OnSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_undo),
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.undo_submit),
                    color = OnSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
