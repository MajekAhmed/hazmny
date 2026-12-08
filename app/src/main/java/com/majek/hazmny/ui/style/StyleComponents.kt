package com.majek.hazmny.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.majek.hazmny.ui.style.HazmnyStyle.TabularFigures
import androidx.compose.ui.text.style.TextDirection

/** Pale square with a stronger glyph, or a letter when there is no category: STYLE.md §5. */
@Composable
fun IconTile(
    icon: ImageVector?,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = HazmnyStyle.TileSize,
    radius: Dp = HazmnyStyle.TileRadius,
    letter: String = ""
) {
    Box(
        modifier = modifier
            .size(size)
            .background(color = HazmnyStyle.tint(color), shape = RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(size / 2)
            )
        } else {
            Text(
                text = letter,
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                ),
                color = color
            )
        }
    }
}

/** A money figure: always tabular, always full-strength colour. */
@Composable
fun MoneyText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        // A minus belongs on the left of the digits, in Arabic layout too.
        style = style.copy(
            fontFeatureSettings = TabularFigures,
            textDirection = TextDirection.Ltr
        ),
        color = color,
        modifier = modifier
    )
}
