package com.majek.hazmny.theme

import androidx.compose.ui.graphics.Color

/**
 * Colour tokens from BRAND.md §3. Composables must reference these tokens,
 * never raw hex values (AGENTS.md §8).
 */
/**
 * The chart's own palette. These are read as a set, never as meaning: a wedge's colour says
 * only "a different envelope from the last one", so the order is fixed and the colours stay
 * apart from each other on white.
 */
val ChartPalette = listOf(
    Color(0xFF2A7BE4),
    Color(0xFF27B87A),
    Color(0xFFF0A500),
    Color(0xFF7C5CD6),
    Color(0xFF30B0C7),
    Color(0xFFE8722C),
    Color(0xFFD6538C),
    Color(0xFF6B7280)
)

object HazmnyColors {

    // Brand
    val NavyPrimary = Color(0xFF1B3F72)

    /** The header gradient: navy at the reading start, deeper at the far edge. */
    val NavyDeep = Color(0xFF12294C)
    val BlueAccent = Color(0xFF2A7BE4)
    val EmeraldGreen = Color(0xFF27B87A)

    /** Money in and money out: one green, one orange, used as marks and text only. */
    val IncomeGreen = Color(0xFF1E9E63)
    val ExpenseOrange = Color(0xFFE8722C)
    val Amber = Color(0xFFF0A500)
    val RedAlert = Color(0xFFE84040)

    // Surfaces
    val AppBackground = Color(0xFFF5F7FA)
    val SurfaceWhite = Color(0xFFFFFFFF)
    /**
     * The nav bar's own surface: a light tint of the navy, so the bar reads as a layer of
     * its own rather than one more white card on the background.
     */
    val BarSurface = Color(0xFFE6ECF6)
    /** The hairline along the bar's top edge. */
    val BarEdge = Color(0xFFCFD9E8)

    // Tinted "chip" backgrounds (BRAND.md §3.1)
    val OnlineLight = Color(0xFFE8F0FD)
    val EnvelopeLight = Color(0xFFE6F9F1)
    val RemainingLight = Color(0xFFFFF8E6)
    val UnpaidLight = Color(0xFFFDEAEA)
    val InstallmentLight = Color(0xFFF0ECFF)

    // Disabled / muted surfaces (DESIGN-MOTION.md §3)
    val Disabled = Color(0xFFC9CDD4)
    val PressedOverlay = Color(0xFFF0F2F5)

    // Text (BRAND.md §3.2)
    val TextPrimary = Color(0xFF1C1C1E)
    val TextSecondary = Color(0xFF6B7280)
}

// Flat aliases kept for readability inside the theme and screens.
val NavyPrimary = HazmnyColors.NavyPrimary
val BlueAccent = HazmnyColors.BlueAccent
val EmeraldGreen = HazmnyColors.EmeraldGreen
val Amber = HazmnyColors.Amber
val RedAlert = HazmnyColors.RedAlert
val Background = HazmnyColors.AppBackground
val SurfaceWhite = HazmnyColors.SurfaceWhite
