package jp.rankoi.tesma.ui.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import jp.rankoi.tesma.ui.theme.Error

/** §6.7: 全ボタン active:scale-95（モバイルはタップ状態のみ）。 */
@Composable
fun rememberPressScale(): Pair<MutableInteractionSource, Modifier> {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 120)
    )
    val modifier = Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    return interactionSource to modifier
}

/** §6.7: spin-reverse — sync アイコン: 0 → -360deg、1s linear infinite。 */
@Composable
fun Modifier.spinReverse(): Modifier {
    val infinite = rememberInfiniteTransition(label = "spin-reverse")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    return this.rotate(rotation)
}

/** §6.7: pulse —「本日！」バッジ（Tailwind animate-pulse: opacity 1 → 0.5 → 1、2s）。 */
@Composable
fun rememberPulseAlpha(): Float {
    val infinite = rememberInfiniteTransition(label = "pulse")
    val alpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse-alpha"
    )
    return alpha
}

/**
 * §6.4 / §6.7: alert-glow — 2s 周期の赤い box-shadow パルス + border。
 * CSS: 0%/100% で shadow 0・border transparent、50% で
 * shadow 20px rgba(168,56,54,0.2)・border rgba(168,56,54,0.4)。
 */
@Composable
fun Modifier.alertGlow(shape: Shape): Modifier {
    val infinite = rememberInfiniteTransition(label = "alert-glow")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow-phase"
    )
    return this
        .border(width = 1.dp, color = Error.copy(alpha = 0.4f * phase), shape = shape)
        .shadow(
            elevation = 10.dp * phase,
            shape = shape,
            ambientColor = Error.copy(alpha = 0.2f * phase),
            spotColor = Error.copy(alpha = 0.2f * phase)
        )
}