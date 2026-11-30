package com.majek.hazmny.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography tokens from BRAND.md / PROJECT.md §9.
 * Material 3 names are used so every component picks the right scale;
 * [HazmnyAmountStyle] is the extra token for large money figures.
 */
val HazmnyTypography = Typography(
    headlineLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Medium),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
)

/** Money amounts (24sp / Medium) — see PROJECT.md §9 "Amount". */
val HazmnyAmountStyle = TextStyle(
    fontSize = 24.sp,
    fontWeight = FontWeight.Medium,
)
