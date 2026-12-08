package com.majek.hazmny.ui.splash

import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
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
 * Windows-style loader: dots around a circle light up one after another and
 * fade behind, never a Material spinner and never a progress bar.
 *
 * A still image cannot show the sequence, so [staticPhase] pins one phase of
 * the real ramp for screenshots; the app always animates.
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
    val transition = rememberInfiniteTransition(label = "windowsDots")
    val density = LocalDensity.current
    val boxSize = radius * 2 + dotSize * 2

    Box(modifier = modifier.size(boxSize), contentAlignment = Alignment.Center) {
        for (index in 0 until dotCount) {
            val alpha = if (animated) {
                transition.animateFloat(
                    initialValue = Ramp[0],
                    targetValue = Ramp[0],
                    animationSpec = infiniteRepeatable(
                        animation = keyframes {
                            durationMillis = dotCount * StepMillis
                            Ramp.forEachIndexed { step, value ->
                                value at step * StepMillis
                            }
                        },
                        initialStartOffset = StartOffset(index * StepMillis)
                    ),
                    label = "dot$index"
                ).value
            } else {
                Ramp[(index + staticPhase) % dotCount]
            }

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

/** Brightest dot first, fading behind it: one full lap every 8 steps. */
private val Ramp = floatArrayOf(1f, 0.78f, 0.6f, 0.46f, 0.34f, 0.26f, 0.2f, 0.15f)

private const val StepMillis = 110
