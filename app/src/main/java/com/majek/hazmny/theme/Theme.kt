package com.majek.hazmny.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimary,
    secondary = BlueAccent,
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E)
)

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    secondary = BlueAccent,
    background = Background,
    surface = SurfaceWhite
)

@Composable
fun HazmnyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    SideEffect {
        // تعيين لون شريط الحالة والتنقل حسب الثيم
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HazmnyTypography,
        content = content
    )
}