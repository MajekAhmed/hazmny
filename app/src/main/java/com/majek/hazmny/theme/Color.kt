package com.majek.hazmny.theme

import androidx.compose.ui.graphics.Color

/**
 * Colour tokens from BRAND.md §3. Composables must reference these tokens,
 * never raw hex values (AGENTS.md §8).
 */
object HazmnyColors {

    // Brand
    val NavyPrimary = Color(0xFF1B3F72)
    val BlueAccent = Color(0xFF2A7BE4)
    val EmeraldGreen = Color(0xFF27B87A)
    val Amber = Color(0xFFF0A500)
    val RedAlert = Color(0xFFE84040)

    // Surfaces
    val AppBackground = Color(0xFFF5F7FA)
    val SurfaceWhite = Color(0xFFFFFFFF)

    // Tinted "chip" backgrounds (BRAND.md §3.1)
    val OnlineLight = Color(0xFFE8F0FD)
    val EnvelopeLight = Color(0xFFE6F9F1)
    val RemainingLight = Color(0xFFFFF8E6)
    val UnpaidLight = Color(0xFFFDEAEA)
    val InstallmentLight = Color(0xFFF0ECFF)

    // Text (BRAND.md §3.2)
    val TextPrimary = Color(0xFF1C1C1E)
    val TextSecondary = Color(0xFF6B7280)

    // Neutral track behind progress bars (DESIGN.md dashboard mockup)
    val TrackGray = Color(0xFFE6E9EF)
}

// Flat aliases kept for readability inside the theme and screens.
val NavyPrimary = HazmnyColors.NavyPrimary
val BlueAccent = HazmnyColors.BlueAccent
val EmeraldGreen = HazmnyColors.EmeraldGreen
val Amber = HazmnyColors.Amber
val RedAlert = HazmnyColors.RedAlert
val Background = HazmnyColors.AppBackground
val SurfaceWhite = HazmnyColors.SurfaceWhite
