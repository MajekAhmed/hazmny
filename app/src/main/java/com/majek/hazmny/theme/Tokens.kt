package com.majek.hazmny.theme

import androidx.compose.ui.unit.dp

/**
 * The design tokens the redesign is built from. Every screen takes its spacing, corners and
 * elevation from here, so a change lands everywhere at once and no screen keeps a literal.
 *
 * Nothing in this file changes how the app looks today: the existing screens still use their
 * own values until each one is moved over in its own step.
 */
object HazmnySpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Screen edge padding: one value, used by every screen. */
    val screen = md

    /** Between a section title and the cards under it. */
    val section = xs
}

object HazmnyRadii {
    val chip = 14.dp
    val card = 20.dp
    val sheet = 26.dp
    val pill = 28.dp
}

object HazmnyElevation {
    /** Flat on the cool background: the default for cards and rows. */
    val flat = 0.dp

    /** Only the hero card and sheets leave the surface. */
    val raised = 10.dp

    /** Cards sit just off the background: a soft shadow, never a hard edge. */
    val card = 3.dp
}
