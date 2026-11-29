package com.majek.hazmny.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val HazmnyTypography = Typography(
    h1 = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium),
    h2 = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium),
    body1 = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    caption = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    amount = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Medium)
)