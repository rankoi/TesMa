package jp.rankoi.tesma.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import jp.rankoi.tesma.R

// §6.1: Plus Jakarta Sans を同梱（SIL OFL 1.1。ライセンスは assets/OFL-PlusJakartaSans.txt）。
val TesMaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),     // 400
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),      // 500
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),  // 600
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),          // 700
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold) // 800
)

private fun Typography.withFontFamily(family: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family)
)

val TesMaTypography = Typography().withFontFamily(TesMaFontFamily)