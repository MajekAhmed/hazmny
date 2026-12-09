package com.majek.hazmny.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R

/**
 * Typography tokens from BRAND.md / PROJECT.md §9.
 *
 * Cairo ships in the app - the same four weights the older build used - so the type does
 * not depend on what the phone happens to have. The family has four real steps (400, 600,
 * 700, 800) and every role takes one of them, so nothing is synthesised: figures at the
 * heaviest, section titles a step down, body below that, captions at the lightest real
 * weight.
 */
val HazmnyFontFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
    Font(R.font.cairo_extrabold, FontWeight.ExtraBold)
)

val HazmnyTypography = Typography(
    displayLarge = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold),
    displayMedium = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold),
    headlineLarge = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
    headlineSmall = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodySmall = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelLarge = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = HazmnyFontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
)

/**
 * The same roles with every size multiplied by [scale], for حجم الخط in الإعدادات.
 * Weights, families and colours are untouched: only the text grows.
 */
fun scaledTypography(scale: Float): Typography {
    if (scale == 1f) return HazmnyTypography
    fun TextStyle.grown(): TextStyle = copy(fontSize = fontSize * scale)
    return Typography(
        displayLarge = HazmnyTypography.displayLarge.grown(),
        displayMedium = HazmnyTypography.displayMedium.grown(),
        headlineLarge = HazmnyTypography.headlineLarge.grown(),
        headlineMedium = HazmnyTypography.headlineMedium.grown(),
        headlineSmall = HazmnyTypography.headlineSmall.grown(),
        titleLarge = HazmnyTypography.titleLarge.grown(),
        titleMedium = HazmnyTypography.titleMedium.grown(),
        titleSmall = HazmnyTypography.titleSmall.grown(),
        bodyLarge = HazmnyTypography.bodyLarge.grown(),
        bodyMedium = HazmnyTypography.bodyMedium.grown(),
        bodySmall = HazmnyTypography.bodySmall.grown(),
        labelLarge = HazmnyTypography.labelLarge.grown(),
        labelMedium = HazmnyTypography.labelMedium.grown(),
        labelSmall = HazmnyTypography.labelSmall.grown()
    )
}

/** The figures the eye lands on first: every headline figure uses this. */
val FigureWeight = FontWeight.ExtraBold
