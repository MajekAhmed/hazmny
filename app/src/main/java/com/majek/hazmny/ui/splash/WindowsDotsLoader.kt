package com.majek.hazmny.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Windows-style loader: dots around a circle light up one after another and fade behind,
 * never a Material spinner and never a progress bar.
 *
 * It runs on its own frame clock rather than the animation APIs. Those are scaled by the
 * phone's animator duration scale, so a phone with animations turned off freezes an infinite
 * animation into a still: a spinner that does not spin. A frame loop keeps turning whatever
 * the system setting says.
 *
 * A still image cannot show the sequence, so [staticPhase] pins one phase for screenshots;
 * the app always animates.
 */
@Composable
fun WindowsDotsLoader(
    modifier: Modifier = Modifier,
    color: Color = HazmnyColors.NavyPrimary,
    dotCount: Int = 8,
    dotSize: Dp = 7.dp,
    radius: Dp = 20.dp,
    animated: Boolean = true,
    staticPhase: Int = 0
) {
    val density = LocalDensity.current
    val boxSize = radius * 2 + dotSize * 2
    val phase = if (animated) rememberLoaderPhase(dotCount) else staticPhase

    Box(modifier = modifier.size(boxSize), contentAlignment = Alignment.Center) {
        for (index in 0 until dotCount) {
            // Brightest dot first, the rest fading behind it: one full lap every dotCount steps.
            val step = ((phase - index) % dotCount + dotCount) % dotCount
            val alpha = Ramp[step]

            val angle = (index.toFloat() / dotCount) * 2f * PI.toFloat()
            val dx = cos(angle) * with(density) { radius.toPx() }
            val dy = sin(angle) * with(density) { radius.toPx() }

            Box(
                modifier = Modifier
                    .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
                    .size(dotSize)
                    .background(color = color.copy(alpha = alpha), shape = CircleShape)
            )
        }
    }
}

/**
 * One step every [StepMillis], counted from the loader's first frame. [withFrameNanos] keeps
 * asking for the next frame, so this loop is the loader's own clock and nothing else stops it.
 */
@Composable
private fun rememberLoaderPhase(dotCount: Int): Int {
    var phase by remember(dotCount) { mutableIntStateOf(0) }
    LaunchedEffect(dotCount) {
        var startedAt = 0L
        while (true) {
            withFrameNanos { now ->
                if (startedAt == 0L) startedAt = now
                val elapsedMillis = (now - startedAt) / 1_000_000L
                phase = ((elapsedMillis / StepMillis).toInt()) % dotCount
            }
        }
    }
    return phase
}

/** Brightest dot first, fading behind it: one full lap every 8 steps. */
private val Ramp = floatArrayOf(1f, 0.78f, 0.6f, 0.46f, 0.34f, 0.26f, 0.2f, 0.15f)

private const val StepMillis = 110L
