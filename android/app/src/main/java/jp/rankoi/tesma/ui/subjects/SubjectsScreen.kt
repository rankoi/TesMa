package jp.rankoi.tesma.ui.subjects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.rankoi.tesma.R
import jp.rankoi.tesma.data.model.Subject
import jp.rankoi.tesma.domain.SubjectColors
import jp.rankoi.tesma.ui.AppViewModel
import jp.rankoi.tesma.ui.SubjectEditorState
import jp.rankoi.tesma.ui.components.ModalScaffold
import jp.rankoi.tesma.ui.components.rememberPressScale
import jp.rankoi.tesma.ui.theme.Background
import jp.rankoi.tesma.ui.theme.Error
import jp.rankoi.tesma.ui.theme.ErrorContainer
import jp.rankoi.tesma.ui.theme.OnPrimary
import jp.rankoi.tesma.ui.theme.OnSecondaryContainer
import jp.rankoi.tesma.ui.theme.OnSurface
import jp.rankoi.tesma.ui.theme.OnSurfaceVariant
import jp.rankoi.tesma.ui.theme.OutlineVariant
import jp.rankoi.tesma.ui.theme.Primary
import jp.rankoi.tesma.ui.theme.PrimaryContainer
import jp.rankoi.tesma.ui.theme.PrimaryDim
import jp.rankoi.tesma.ui.theme.SecondaryContainer
import jp.rankoi.tesma.ui.theme.Surface
import jp.rankoi.tesma.ui.theme.SurfaceContainerHigh
import jp.rankoi.tesma.ui.theme.SurfaceContainerLowest
import jp.rankoi.tesma.ui.theme.SurfaceVariant

/**
 * 教科名管理（移植側追加: 学年変更対応の教科 CRUD）。
 * 本家 教科名管理 シート（name・color）の追加・編集・削除画面。
 * 既存タスクの教科名は変更されない（本家(sheet)モデル踏襲: 教科色は JOIN で付与、
 * 見つからなければ既定 #007bff）。
 */
@Composable
fun SubjectsScreen(vm: AppViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        // グラスナビ ヘッダー（Add 画面準拠: 「戻る」+ ブランド）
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
                        .clickable(interactionSource = backIs, indication = null) { vm.goHome() }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 32.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 672.dp)) {
                Text(
                    stringResource(R.string.subjects_title),
                    color = OnSurface,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.05).em,
                    modifier = Modifier.padding(bottom = 40.dp)
                )
                // subjects_subtitle は 2026-12-14 のユーザー指示で削除

                // 追加ボタン（グラデーション rounded-full、本家登録ボタン様式）
                val (addIs, addMod) = rememberPressScale()
                Box(
                    modifier = addMod
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Primary, PrimaryContainer)))
                        .shadow(
                            6.dp, CircleShape,
                            ambientColor = Primary.copy(alpha = 0.1f),
                            spotColor = Primary.copy(alpha = 0.1f)
                        )
                        .clickable(interactionSource = addIs, indication = null) { vm.openSubjectAdd() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = OnPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            stringResource(R.string.subjects_add),
                            color = OnPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                if (state.subjects.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_book_5),
                            contentDescription = null,
                            tint = OutlineVariant,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            stringResource(R.string.subjects_empty_title),
                            color = OnSurfaceVariant,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                        Text(
                            stringResource(R.string.subjects_empty_subtitle),
                            color = OnSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.subjects.forEach { subject ->
                            SubjectRow(
                                subject = subject,
                                onEdit = { vm.openSubjectEdit(subject) },
                                onDelete = { vm.deleteSubject(subject.name) }
                            )
                        }
                    }
                }
            }

            // フッター（全画面共通・スクロール末尾。一覧/追加画面に準拠）
            Text(
                text = stringResource(R.string.footer_copyright),
                color = OnSurfaceVariant.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 24.dp)
            )
        }
    }
}

/** 教科1行: 色ドット + 教科名 + 編集 / 削除。 */
@Composable
private fun SubjectRow(subject: Subject, onEdit: () -> Unit, onDelete: () -> Unit) {
    val stripe = parseColor(subject.color) ?: PrimaryDim
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerLowest)
            .border(1.dp, SurfaceVariant, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(stripe)
                .border(1.dp, SurfaceVariant, CircleShape)
        )
        Text(
            subject.name,
            color = OnSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        IconAction(
            iconRes = R.drawable.ic_edit,
            tint = OnSecondaryContainer,
            background = SecondaryContainer,
            contentDescription = stringResource(R.string.edit),
            onClick = onEdit
        )
        IconAction(
            iconRes = R.drawable.ic_delete,
            tint = Error,
            background = ErrorContainer.copy(alpha = 0.15f),
            contentDescription = stringResource(R.string.cd_delete),
            onClick = onDelete
        )
    }
}

/** アイコンのみの丸ボタン（教科行の編集 / 削除）。 */
@Composable
private fun IconAction(
    iconRes: Int,
    tint: Color,
    background: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    val (actionIs, actionMod) = rememberPressScale()
    Box(
        modifier = actionMod
            .size(40.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = actionIs, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** 教科エディタモーダル（追加 / 編集）。教科名・色の入力と保存。 */
@Composable
fun SubjectEditorDialogHost(editor: SubjectEditorState?, vm: AppViewModel) {
    // 2026-12-14 ユーザー依頼: 枠外タップで閉じる（キャンセルと同じ動作）
    ModalScaffold(visible = editor != null, onDismiss = { if (editor != null) vm.closeSubjectEditor() }) {
        editor?.let { e ->
            // 2026-12-14 バグ修正: モーダル内の入力欄外タップでキーボードを閉じる
            val editorFocusManager = LocalFocusManager.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceContainerLowest)
                    .pointerInput(Unit) {
                        detectTapGestures { editorFocusManager.clearFocus() }
                    }
                    .padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            if (e.originalName == null) R.drawable.ic_add else R.drawable.ic_edit_square
                        ),
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        stringResource(
                            if (e.originalName == null) R.string.subject_dialog_add_title
                            else R.string.subject_dialog_edit_title
                        ),
                        color = OnSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(20.dp))

                Text(
                    stringResource(R.string.subject_name_label),
                    color = OnSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                SubjectTextField(
                    value = e.name,
                    onValueChange = vm::onSubjectEditorNameChange,
                    placeholder = stringResource(R.string.subject_name_placeholder),
                    iconRes = R.drawable.ic_book_5
                )
                Spacer(Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.subject_color_label),
                        color = OnSurfaceVariant,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    val preview = SubjectColors.normalize(e.color)?.let { parseColor(it) }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(preview ?: SurfaceContainerHigh)
                            .border(1.dp, SurfaceVariant, CircleShape)
                    )
                }
                Spacer(Modifier.height(12.dp))

                // 色の GUI 選択（2026-12-14 ユーザー依頼: カラーコード入力 besides スウォッチタップ選択）
                // 2026-12-14  fix: 固定 32dp だと行幅が足りず右端のスウォッチが潰れるため、
                // 各行を weight(1f)+aspectRatio(1f) の均等分割に変更（画面幅に追従）
                val currentColor = SubjectColors.normalize(e.color)?.let { parseColor(it) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorPresets.chunked(8).forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowColors.forEach { preset ->
                                ColorSwatch(
                                    modifier = Modifier.weight(1f),
                                    color = parseColor(preset) ?: SurfaceContainerHigh,
                                    selected = currentColor != null && currentColor == parseColor(preset),
                                    onClick = { vm.onSubjectEditorColorChange(preset) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SubjectTextField(
                    value = e.color,
                    onValueChange = vm::onSubjectEditorColorChange,
                    placeholder = stringResource(R.string.subject_color_placeholder),
                    iconRes = null
                )
                Text(
                    stringResource(R.string.subject_color_helper),
                    color = OnSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (cancelIs, cancelMod) = rememberPressScale()
                    Box(
                        modifier = cancelMod
                            .clip(RoundedCornerShape(999.dp))
                            .background(SurfaceContainerHigh)
                            .clickable(interactionSource = cancelIs, indication = null) {
                                vm.closeSubjectEditor()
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
                    Spacer(Modifier.width(12.dp))
                    val (saveIs, saveMod) = rememberPressScale()
                    Box(
                        modifier = saveMod
                            .clip(RoundedCornerShape(999.dp))
                            .background(Primary)
                            .clickable(interactionSource = saveIs, indication = null) {
                                if (!e.saving) vm.saveSubject()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_save),
                                contentDescription = null,
                                tint = OnPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                stringResource(if (e.saving) R.string.saving else R.string.save),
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
}

/**
 * 1行テキスト入力（Add 画面の入力欄様式: surface-container-high・角丸 12dp）。
 *
 * issue #7（レビュー指摘）: 枠全体（アイコン・余白を含む）をタップ可能にする。
 * 以前は外側の Box の余白とアイコンがタップ領域でなく、それらが描画される行帯しか
 * キーボードを開かなかった。FocusRequester で枠全体のクリックをフィールドのフォーカスに
 * 紐付ける。
 */
@Composable
private fun SubjectTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    iconRes: Int?
) {
    val focusRequester = remember { FocusRequester() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerHigh)
            .clickable { focusRequester.requestFocus() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        color = OutlineVariant,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = OnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(Primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
        }
    }
}

private fun parseColor(value: String): Color? = runCatching {
    Color(android.graphics.Color.parseColor(value))
}.getOrNull()

/**
 * 色プリセット（GUI 色選択、2026-12-14 ユーザー依頼で追加）。
 * 先頭の 13 色は本家「教科名管理」の色 + 既定色、続きは一般色。8×3 行で描画する。
 */
private val colorPresets = listOf(
    "#FF0000", "#FF8C00", "#FFFF00", "#006400", "#008000", "#00BFFF", "#0000FF", "#800080",
    "#FF00A6", "#FFC0CB", "#FFDAB9", "#8B4513", "#808080", "#F5F5F5", "#FFFFFF", "#000000",
    "#007bff", "#4B0082", "#008080", "#2E8B57", "#FF4500", "#B22222", "#4682B4", "#DDA0DD"
)

/** 色プリセットのスウォッチ（選択中は Primary のリング表示）。 */
@Composable
private fun ColorSwatch(
    modifier: Modifier,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (swatchIs, swatchMod) = rememberPressScale()
    Box(
        modifier = swatchMod
            .then(modifier)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) Primary else SurfaceVariant,
                shape = CircleShape
            )
            .clickable(interactionSource = swatchIs, indication = null, onClick = onClick)
    )
}