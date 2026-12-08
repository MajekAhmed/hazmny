package com.majek.hazmny.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.style.MoneyText
import kotlin.math.atan2

/** One wedge: an envelope's name, what was spent in it, and the colour it keeps everywhere. */
data class DonutSlice(
    val label: String,
    val amount: String,
    val value: Float,
    val color: Color,
    /** The share of the total, already formatted, so the legend can print it. */
    val percent: String = ""
)

/**
 * Spending by envelope, as a ring. The centre holds the total, and tapping a wedge or its
 * legend row puts that envelope in the centre instead. Nothing is inferred: the caller says
 * what each wedge is and what colour it carries.
 */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerLabel: String,
    centerAmount: String,
    modifier: Modifier = Modifier,
    thickness: Dp = 26.dp,
    selected: Int = -1,
    onSelect: (Int) -> Unit = {}
) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat()
    Box(
        modifier = modifier.size(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(200.dp)
                .pointerInput(slices) {
                    detectTapGestures { offset ->
                        val side = size.width.coerceAtMost(size.height).toFloat()
                        val radius = side / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                        if (distance < radius * 0.45f || distance > radius) return@detectTapGestures
                        // -90 so the first wedge starts at the top, clockwise like a clock.
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                        if (angle < 0f) angle += 360f
                        var running = 0f
                        slices.forEachIndexed { index, slice ->
                            val sweep = if (total > 0f) slice.value / total * 360f else 0f
                            if (angle >= running && angle < running + sweep) {
                                onSelect(if (selected == index) -1 else index)
                                return@detectTapGestures
                            }
                            running += sweep
                        }
                    }
                }
        ) {
            val stroke = thickness.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            if (total <= 0f) {
                drawArc(
                    color = HazmnyColors.PressedOverlay,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                return@Canvas
            }
            var start = -90f
            slices.forEachIndexed { index, slice ->
                val sweep = slice.value / total * 360f
                // A hair of space between wedges, taken from the sweep, never from the total.
                val gap = if (slices.size > 1) 2f else 0f
                drawArc(
                    color = if (selected == -1 || selected == index) slice.color
                    else slice.color.copy(alpha = 0.35f),
                    startAngle = start + gap / 2f,
                    sweepAngle = (sweep - gap).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (selected >= 0 && selected < slices.size) slices[selected].label else centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(HazmnySpacing.xxs))
            MoneyText(
                text = if (selected >= 0 && selected < slices.size) slices[selected].amount else centerAmount,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = HazmnyColors.TextPrimary
            )
        }
    }
}

/** The ring's key: one row per wedge, tappable, so a wedge can be read without aiming at it. */
@Composable
fun DonutLegend(
    slices: List<DonutSlice>,
    selected: Int = -1,
    onSelect: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
        slices.forEachIndexed { index, slice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .clickable { onSelect(if (selected == index) -1 else index) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // A small rounded square, the same shape language as the icon tiles.
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                        .background(slice.color)
                )
                Spacer(Modifier.width(HazmnySpacing.xs))
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected == -1 || selected == index) HazmnyColors.TextPrimary
                    else HazmnyColors.TextSecondary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (slice.percent.isNotEmpty()) {
                    Text(
                        text = slice.percent,
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                    Spacer(Modifier.width(HazmnySpacing.xs))
                }
                MoneyText(
                    text = slice.amount,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextPrimary
                )
            }
        }
    }
}
