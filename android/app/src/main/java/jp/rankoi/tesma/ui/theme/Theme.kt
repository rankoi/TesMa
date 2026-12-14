package jp.rankoi.tesma.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * TesMa テーマ。§6.1: ライトモードのみ（本家ではダークモード未使用）。
 * カラートークンは Color.kt を直接参照する方が正確なため、
 * MaterialTheme の colorScheme は標準ロールのみ写す。
 */
@Composable
fun TesMaTheme(content: @Composable () -> Unit) {
    val colorScheme = lightColorScheme(
        primary = Primary,
        onPrimary = OnPrimary,
        primaryContainer = PrimaryContainer,
        onPrimaryContainer = OnPrimaryContainer,
        secondary = Secondary,
        onSecondary = OnPrimary,
        secondaryContainer = SecondaryContainer,
        onSecondaryContainer = OnSecondaryContainer,
        tertiary = Tertiary,
        onTertiary = OnTertiary,
        tertiaryContainer = TertiaryContainer,
        error = Error,
        onError = OnError,
        errorContainer = ErrorContainer,
        background = Background,
        onBackground = OnSurface,
        surface = Surface,
        onSurface = OnSurface,
        surfaceVariant = SurfaceVariant,
        onSurfaceVariant = OnSurfaceVariant,
        outline = Outline,
        outlineVariant = OutlineVariant,
        inverseSurface = InverseSurface,
        inverseOnSurface = Color(0xFF9C9CA2)
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TesMaTypography,
        content = content
    )
}