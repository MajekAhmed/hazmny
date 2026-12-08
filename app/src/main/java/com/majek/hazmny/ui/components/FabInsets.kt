package com.majek.hazmny.ui.components

import androidx.compose.ui.unit.dp

/**
 * Geometry for a screen that has a floating + button. One source, so a
 * scrolling list can never hide its last item under the FAB on one screen and
 * not another.
 */
object FabInsets {

    /** Distance of the FAB from the screen edges. */
    val Margin = 20.dp

    /** Material FAB diameter. */
    val Size = 56.dp

    /** Air kept between the last list item and the FAB. */
    val Gap = 20.dp

    /** Bottom content padding for every scrolling list that sits under a FAB. */
    val ListBottomPadding = Margin + Size + Gap
}
