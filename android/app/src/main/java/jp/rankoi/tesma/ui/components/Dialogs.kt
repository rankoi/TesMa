package jp.rankoi.tesma.ui.components

import android.app.TimePickerDialog
import android.view.ContextThemeWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import jp.rankoi.tesma.R
import jp.rankoi.tesma.ui.AppViewModel
import jp.rankoi.tesma.ui.DialogIcon
import jp.rankoi.tesma.ui.DialogState
import jp.rankoi.tesma.ui.EditState
import jp.rankoi.tesma.prefs.Prefs
import jp.rankoi.tesma.ui.theme.Error
import jp.rankoi.tesma.ui.theme.InverseSurface
import jp.rankoi.tesma.ui.theme.OnPrimary
import jp.rankoi.tesma.ui.theme.OnSecondaryContainer
import jp.rankoi.tesma.ui.theme.OnSurface
import jp.rankoi.tesma.ui.theme.OnSurfaceVariant
import jp.rankoi.tesma.ui.theme.OutlineVariant
import jp.rankoi.tesma.ui.theme.Primary
import jp.rankoi.tesma.ui.theme.SecondaryContainer
import jp.rankoi.tesma.ui.theme.SurfaceContainerHigh
import jp.rankoi.tesma.ui.theme.SurfaceContainerLow
import jp.rankoi.tesma.ui.theme.SurfaceContainerLowest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/**
 * §6.5 / §6.7: モーダル Overlay。
 * 背景 inverse-surface/40 + 箱の scale-95/opacity アニメーション
 * （開 10ms 遅延、閉 200ms）。
 * 2026-12-14 ユーザー依頼: 枠外タップでポップアップを閉じる（キャンセルと同じ動作）。
 * 閉じる処理は onDismiss で受け取る（閉じアニメーション中の二重実行はガードする）。
 */
@Composable
fun ModalScaffold(
    visible: Boolean,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 150, delayMillis = 10)) +
            scaleIn(initialScale = 0.95f, animationSpec = tween(durationMillis = 150)),
        exit = fadeOut(tween(durationMillis = 200)) +
            scaleOut(targetScale = 0.95f, animationSpec = tween(durationMillis = 200))
    ) {
        val scrimIs = remember { MutableInteractionSource() }
        val focusManager = LocalFocusManager.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InverseSurface.copy(alpha = 0.4f))
                .clickable(interactionSource = scrimIs, indication = null) {
                    // 枠外タップで閉じるときのキーボードも消灯する
                    focusManager.clearFocus()
                    onDismiss?.invoke()
                },
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

// ---------------------------------------------------------------------
// 共通ダイアログ（§6.5）
// ---------------------------------------------------------------------

@Composable
fun AppDialogHost(dialog: DialogState?, onResult: (Boolean) -> Unit) {
    // 閉じアニメーション中も内容を描画できるようデータを保持する
    var cached by remember { mutableStateOf<DialogState?>(null) }
    LaunchedEffect(dialog) {
        if (dialog != null) cached = dialog
    }
    // 2026-12-14 ユーザー依頼: 枠外タップで閉じる（キャンセル相当）
    ModalScaffold(visible = dialog != null, onDismiss = { if (dialog != null) onResult(false) }) {
        cached?.let { AppDialogContent(it, onResult) }
    }
}

@Composable
private fun AppDialogContent(dialog: DialogState, onResult: (Boolean) -> Unit) {
    val iconRes = when (dialog.icon) {
        DialogIcon.INFO -> R.drawable.ic_info
        DialogIcon.ERROR -> R.drawable.ic_error
        DialogIcon.UNDO -> R.drawable.ic_undo
        DialogIcon.DELETE -> R.drawable.ic_delete
    }
    // §6.5: 確認型は error 色、通知型は primary 色
    val iconColor = if (dialog.iconTintError) Error else Primary
    val message = dialog.message ?: stringResource(dialog.messageRes)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 384.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerLowest)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(30.dp)
            )
            Text(
                stringResource(dialog.titleRes),
                color = OnSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(message, color = OnSurfaceVariant, fontSize = 14.sp, lineHeight = 21.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dialog.confirm) {
                val (cancelIs, cancelMod) = rememberPressScale()
                Box(
                    modifier = cancelMod
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .clickable(interactionSource = cancelIs, indication = null) { onResult(false) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        stringResource(R.string.dialog_cancel),
                        color = OnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val (okIs, okMod) = rememberPressScale()
            Box(
                modifier = okMod
                    .clip(CircleShape)
                    .background(Primary)
                    .clickable(interactionSource = okIs, indication = null) { onResult(true) }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    stringResource(R.string.dialog_ok),
                    color = OnPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// 編集モーダル（§6.5）
// ---------------------------------------------------------------------

@Composable
fun EditDialogHost(edit: EditState?, vm: AppViewModel) {
    var cached by remember { mutableStateOf<EditState?>(null) }
    LaunchedEffect(edit) {
        if (edit != null) cached = edit
    }
    ModalScaffold(visible = edit != null, onDismiss = { if (edit != null) vm.closeEdit() }) {
        cached?.let { EditDialogContent(it, vm) }
    }
}

@Composable
private fun EditDialogContent(edit: EditState, vm: AppViewModel) {
    var showDatePicker by remember { mutableStateOf(false) }
    // 2026-12-14 バグ修正: モーダル内の入力欄外タップでキーボードを閉じる
    val editFocusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 448.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerLowest)
            .pointerInput(Unit) {
                detectTapGestures { editFocusManager.clearFocus() }
            }
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_edit_square),
                contentDescription = null,
                tint = jp.rankoi.tesma.ui.theme.Secondary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                stringResource(R.string.edit_title),
                color = OnSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 新しい期限・実施日
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.edit_deadline_label),
                color = OnSurfaceVariant,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            val (dateIs, dateMod) = rememberPressScale()
            Box(
                modifier = dateMod
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceContainerHigh)
                    // 2026-12-14: カスタム Compose 日付ピッカー（枠外タップで選択を反映）
                    .clickable(interactionSource = dateIs, indication = null) {
                        showDatePicker = true
                    }
                    .padding(start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar_today),
                        contentDescription = null,
                        tint = jp.rankoi.tesma.ui.theme.Secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        String.format(
                            Locale.ROOT,
                            "%04d/%02d/%02d",
                            edit.deadline.year,
                            edit.deadline.monthValue,
                            edit.deadline.dayOfMonth
                        ),
                        color = OnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 内容・範囲（rows=3、必須）
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.edit_content_label),
                color = OnSurfaceVariant,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            TesMaTextArea(
                value = edit.content,
                onValueChange = vm::onEditContentChange,
                placeholder = "",
                minLines = 3
            )
        }

        // 日付ピッカー（2026-12-14: 枠外タップ・戻るで選択を反映、キャンセルのみ破棄）
        if (showDatePicker) {
            TesMaDatePickerDialog(
                initialDate = edit.deadline,
                onDismiss = { showDatePicker = false },
                onApply = { vm.onEditDeadlineChange(it) }
            )
        }

        // キャンセル / 保存
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!edit.saving) {
                val (cancelIs, cancelMod) = rememberPressScale()
                Box(
                    modifier = cancelMod
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .clickable(interactionSource = cancelIs, indication = null) { vm.closeEdit() }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        stringResource(R.string.dialog_cancel),
                        color = OnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val (saveIs, saveMod) = rememberPressScale()
            Box(
                modifier = saveMod
                    .clip(CircleShape)
                    .background(Primary)
                    .clickable(
                        enabled = !edit.saving,
                        interactionSource = saveIs, indication = null
                    ) { vm.saveEdit() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .alpha(if (edit.saving) 0.5f else 1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (edit.saving) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sync),
                            contentDescription = null,
                            tint = OnPrimary,
                            modifier = Modifier
                                .size(18.dp)
                                .spinReverse()
                        )
                        Text(
                            stringResource(R.string.saving),
                            color = OnPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_save),
                            contentDescription = null,
                            tint = OnPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.save),
                            color = OnPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 通知設定ダイアログ（移植側追加、§7.2: 時刻変更可能）
// ---------------------------------------------------------------------

@Composable
fun SettingsDialogHost(visible: Boolean, vm: AppViewModel) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    // 2026-12-14 ユーザー依頼: 枠外タップで閉じる（キャンセル相当）
    ModalScaffold(visible = visible, onDismiss = { if (visible) vm.closeSettings() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 384.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceContainerLowest)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_notifications_active),
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    stringResource(R.string.settings_title),
                    color = OnSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                stringResource(R.string.settings_message),
                color = OnSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
            // issue #6: 朝/夕方の通知時刻を2つに分けて設定する
            SettingsTimeRow(
                labelRes = R.string.settings_morning_time,
                timeText = String.format(Locale.ROOT, "%02d:%02d", prefs.notifyHour, prefs.notifyMinute),
                hour = prefs.notifyHour,
                minute = prefs.notifyMinute,
                vm = vm,
                evening = false
            )
            SettingsTimeRow(
                labelRes = R.string.settings_evening_time,
                timeText = String.format(
                    Locale.ROOT,
                    "%02d:%02d",
                    prefs.notifyEveningHour,
                    prefs.notifyEveningMinute
                ),
                hour = prefs.notifyEveningHour,
                minute = prefs.notifyEveningMinute,
                vm = vm,
                evening = true
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (cancelIs, cancelMod) = rememberPressScale()
                Box(
                    modifier = cancelMod
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .clickable(interactionSource = cancelIs, indication = null) { vm.closeSettings() }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        stringResource(R.string.dialog_cancel),
                        color = OnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** issue #6: 通知時刻の行（ラベル＋「時刻を変更」ボタン）。[evening] で夕スロットを選択。 */
@Composable
private fun SettingsTimeRow(
    labelRes: Int,
    timeText: String,
    hour: Int,
    minute: Int,
    vm: AppViewModel,
    evening: Boolean
) {
    val context = LocalContext.current
    val (changeIs, changeMod) = rememberPressScale()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(labelRes, timeText),
            color = OnSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = changeMod
                .clip(CircleShape)
                .background(Primary)
                .clickable(interactionSource = changeIs, indication = null) {
                    val themed = ContextThemeWrapper(
                        context,
                        android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
                    )
                    TimePickerDialog(
                        themed,
                        { _, pickedHour, pickedMinute ->
                            vm.saveNotificationTime(pickedHour, pickedMinute, evening)
                        },
                        hour,
                        minute,
                        true // 24時間表記
                    ).show()
                }
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                stringResource(R.string.settings_change_time),
                color = OnPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ---------------------------------------------------------------------
// 日付ピッカーダイアログ（android.app.DatePickerDialog の置き換え、2026-12-14）
// ユーザー依頼: カレンダー枠外タップ・システムバックでも選択日を反映する。
// 「キャンセル」ボタンだけ破棄。「OK」は反映。
// ---------------------------------------------------------------------

/** LocalDate → エポックミリ秒（UTC 自零時。M3 DatePicker の基準）。 */
private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** エポックミリ秒（UTC）→ LocalDate。 */
private fun Long.toUtcLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TesMaDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onApply: (LocalDate) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toUtcMillis()
    )

    fun applySelection() {
        val millis = state.selectedDateMillis ?: initialDate.toUtcMillis()
        onApply(millis.toUtcLocalDate())
    }

    Dialog(
        onDismissRequest = {
            // 枠外タップ / システムバック: 選択を反映して閉じる（キャンセルのみ破棄）
            applySelection()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            // 2026-12-14 ユーザー指示: 上端が白く見える接缝をなくすため、
            // 外側 Surface と内側 DatePicker のコンテナを同色（SurfaceContainerLow）に統一
            color = SurfaceContainerLow,
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DatePicker(
                    state = state,
                    modifier = Modifier.widthIn(max = 440.dp),
                    colors = DatePickerDefaults.colors(containerColor = SurfaceContainerLow)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // キャンセル: 破棄（反映しない）
                    // 2026-12-14 ユーザー指示: 背景と同色化で紛れるため枠（OutlineVariant）を追加
                    val (pickerCancelIs, pickerCancelMod) = rememberPressScale()
                    Box(
                        modifier = pickerCancelMod
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                            .border(1.dp, OutlineVariant, CircleShape)
                            .clickable(interactionSource = pickerCancelIs, indication = null) {
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            stringResource(R.string.dialog_cancel),
                            color = OnSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    // OK: 反映
                    val (pickerOkIs, pickerOkMod) = rememberPressScale()
                    Box(
                        modifier = pickerOkMod
                            .clip(CircleShape)
                            .background(Primary)
                            .clickable(interactionSource = pickerOkIs, indication = null) {
                                applySelection()
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            stringResource(R.string.dialog_ok),
                            color = OnPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}