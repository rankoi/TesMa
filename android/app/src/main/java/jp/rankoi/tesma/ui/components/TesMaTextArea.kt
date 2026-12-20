package jp.rankoi.tesma.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.rankoi.tesma.ui.theme.OnSurface
import jp.rankoi.tesma.ui.theme.OutlineVariant
import jp.rankoi.tesma.ui.theme.Primary
import jp.rankoi.tesma.ui.theme.SurfaceContainerHigh

/**
 * テキストエリア（本家の textarea 相当）。
 * 背景 surface-container-high・角丸 12dp・パディング 24dp（p-6）。
 * placeholder は outline-variant 色。改行をそのまま保持する。
 *
 * issue #7: 表示枠全体がタップ対象になるよう、高さ・背景を BasicTextField 自体に
 * 持たせる（以前は外側 Box が minLines 分広がっても入力ノードは 1 行分しかなく、
 * placeholder 以外の枠をタップしてもキーボードが開なかった）。
 * パディングは decorationBox 内に置き、枠の余白も入力領域に含める。
 */
@Composable
fun TesMaTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 4
) {
    val minHeight = (minLines * 28 + 48).dp
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerHigh),
        textStyle = TextStyle(
            color = OnSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 24.sp
        ),
        cursorBrush = SolidColor(Primary),
        decorationBox = { innerTextField ->
            Box(modifier = Modifier.padding(24.dp)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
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
