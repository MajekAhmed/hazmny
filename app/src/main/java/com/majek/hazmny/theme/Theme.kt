package com.majek.hazmny.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Light colour scheme — every value comes from BRAND.md §3.
 * No raw hex values are allowed inside Composables (AGENTS.md §8).
 */
private val HazmnyLightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = BlueAccent,
    onPrimaryContainer = Color.White,
    secondary = BlueAccent,
    onSecondary = Color.White,
    tertiary = EmeraldGreen,
    onTertiary = Color.White,
    background = Background,
    onBackground = Color(0xFF1C1C1E),
    surface = SurfaceWhite,
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF6B7280),
    error = RedAlert,
    onError = Color.White
)

/** Dark scheme keeps the same brand hues and only swaps surfaces. */
private val HazmnyDarkColors = darkColorScheme(
    primary = BlueAccent,
    onPrimary = Color.White,
    secondary = EmeraldGreen,
    onSecondary = Color.White,
    tertiary = Amber,
    onTertiary = Color.Black,
    background = Color(0xFF121212),
    onBackground = Color(0xFFECECEC),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFECECEC),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB0B0B0),
    error = RedAlert,
    onError = Color.White
)

@Composable
fun HazmnyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // حجم الخط is his choice in الإعدادات; the type scale follows it everywhere.
    val scale = com.majek.hazmny.data.prefs.FontScalePrefs.read(
        androidx.compose.ui.platform.LocalContext.current
    )
    MaterialTheme(
        colorScheme = if (darkTheme) HazmnyDarkColors else HazmnyLightColors,
        typography = scaledTypography(scale),
        content = content
    )
}
