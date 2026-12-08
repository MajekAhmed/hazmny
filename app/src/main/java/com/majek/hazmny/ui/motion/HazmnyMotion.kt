package com.majek.hazmny.ui.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * The single source of motion values for the whole app (DESIGN-MOTION.md §2).
 * Screens reference these instead of inventing their own durations.
 */
object HazmnyMotion {

    /** Cards and primary buttons shrink slightly while pressed (iOS-like). */
    const val PressScale = 0.97f

    /** Icon buttons shrink a little more. */
    const val IconPressScale = 0.92f

    /** Spring back after a press: quick, no wobble. */
    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.75f,
        stiffness = Spring.StiffnessMediumLow
    )

    /** Appearance of cards and list items. */
    fun <T> enterSpring() = spring<T>(
        dampingRatio = 0.9f,
        stiffness = Spring.StiffnessLow
    )

    const val ScreenDuration = 320
    const val SheetDuration = 280
    const val Stagger = 40
}

/**
 * Clickable modifier with a spring-based press scale and no ripple, so a card
 * feels pressed rather than tapped. RTL-safe: it never moves horizontally.
 */
fun Modifier.pressable(
    enabled: Boolean = true,
    scale: Float = HazmnyMotion.PressScale,
    forcedPressed: Boolean = false,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && enabled) scale else 1f,
        animationSpec = HazmnyMotion.pressSpring(),
        label = "pressScale"
    )
    // A still image cannot show motion, so screenshots may pin the pressed end
    // state (DESIGN-MOTION.md §7). Never used by the running app.
    val currentScale = if (forcedPressed) scale else animatedScale

    this
        .graphicsLayer {
            scaleX = currentScale
            scaleY = currentScale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}
