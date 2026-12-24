package com.majek.hazmny.ui.components

import androidx.compose.foundation.background
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import com.majek.hazmny.R
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors
import kotlin.math.abs
import kotlin.math.roundToInt

/** One slot in the bar: where it goes, what it draws and what it is called. */
data class NavTab(
    val route: String,
    val icon: ImageVector,
    @StringRes val labelRes: Int
)

/**
 * The bottom bar, after the reference he sent: a full-bleed white bar whose top
 * edge swells into a bubble carrying the active icon, with the page background
 * showing through the gap around it.
 *
 * The silhouette is one path - the bar, the two valleys beside the bubble and
 * the bubble itself - so the neck is a real neck rather than a circle parked on
 * a rectangle. When the active slot changes the path is rebuilt from an animated
 * position, so the bar's edge travels with the bubble instead of the bubble
 * sliding across a still bar.
 *
 * [showLabels] draws the Arabic tab names under the icons; the reference has
 * none, he asked for them to stay.
 */
/**
 * The bar's own geometry, in one place: the shell has to reserve exactly the height the bar
 * draws, or a list's last row ends up under it. [totalHeight] is what a screen's content
 * area must clear; the bar uses the same numbers to lay itself out.
 */
object GooeyNavGeometry {

    /** The surface's height as a share of the screen width, so it scales with the phone. */
    const val WIDTH_FRACTION = 0.155f

    /** How far the selected tab's bubble rises above the surface. */
    val Raise = 17.dp

    fun surfaceHeight(screenWidth: Dp): Dp = screenWidth * WIDTH_FRACTION

    /** Everything the bar occupies, from the top of the bubble to the bottom of the window. */
    fun totalHeight(screenWidth: Dp, systemInset: Dp): Dp =
        surfaceHeight(screenWidth) + Raise + systemInset
}

@Composable
fun GooeyNavBar(
    tabs: List<NavTab>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    bottomInset: Dp? = null,
    onAdd: (() -> Unit)? = null
) {
    // No early return: a composable that returns before its content leaves Compose's
    // group stack unbalanced, and the next recomposition dies at endRoot with
    // IndexOutOfBoundsException. An empty tab list draws nothing; the content
    // composable still opens and closes its own group.
    if (tabs.isNotEmpty()) {
        GooeyNavBarContent(
            tabs = tabs,
            currentRoute = currentRoute,
            onNavigate = onNavigate,
            modifier = modifier,
            showLabels = showLabels,
            bottomInset = bottomInset,
            onAdd = onAdd
        )
    }
}

@Composable
private fun GooeyNavBarContent(
    tabs: List<NavTab>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    /**
     * Height of the system navigation area the bar must clear. Defaults to the
     * real inset; a still passes a number so the clearance can be checked
     * without a device.
     */
    bottomInset: Dp? = null,
    /**
     * When set, the bar carries one action in its middle: the four tabs move outwards to
     * leave a slot for it, and the bubble travels across that slot rather than through it.
     */
    onAdd: (() -> Unit)? = null
) {
    val addLabel = stringResource(R.string.dashboard_add_action)
    // A route that is not a tab (الإعدادات, for one) has nothing to raise.
    val activeIndex = tabs.indexOfFirst { it.route == currentRoute }
    val hasActive = activeIndex >= 0
    val selectedIndex = activeIndex.coerceAtLeast(0)
    val position by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "bar-position"
    )

    val density = LocalDensity.current
    val insetPx = if (bottomInset != null) {
        with(density) { bottomInset.toPx() }
    } else {
        with(density) {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx()
        }
    }
    val raisePx = with(density) { 17.dp.toPx() }
    val iconPx = with(density) { 23.dp.toPx() }
    // The label's box follows the text it holds: labelSmall's line height at the current
    // density, which already includes the phone's font scale. A fixed dp box is what cuts
    // the names on a phone whose owner reads at a larger size.
    val labelStyle = MaterialTheme.typography.labelSmall
    val labelLinePx = if (labelStyle.lineHeight.isSp) {
        with(density) { labelStyle.lineHeight.toPx() }
    } else {
        0f
    }
    val labelHeightPx = maxOf(
        labelLinePx + with(density) { 2.dp.toPx() },
        with(density) { 18.dp.toPx() }
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom-bar")
    ) {
        val width = constraints.maxWidth.toFloat()
        val barHeight = with(density) { GooeyNavGeometry.surfaceHeight(width.toDp()).toPx() }
        val radius = width * 0.065f
        // The white surface runs to the very bottom of the window, under the
        // system navigation area, while everything drawn on it stays above that
        // area: gesture navigation would otherwise sit on the labels.
        val totalHeight = barHeight + raisePx + insetPx
        // The action takes a slot of its own, so the tabs sit at 0,1 and 3,4 of five.
        val hasAdd = onAdd != null
        val slotCount = tabs.size + if (hasAdd) 1 else 0
        fun slotOf(position: Float): Float =
            if (!hasAdd) position else if (position <= 1.5f) position else position + 1f
        val slotWidth = width / slotCount
        val barTop = raisePx

        // Distance from a resting slot: 0 at rest, 1 halfway between two slots.
        val bulge = (abs(position - position.roundToInt()) / 0.5f).coerceIn(0f, 1f)
        val path = if (!hasActive) {
            // No tab is current, so the bar is a plain surface: no bubble, no neck.
            Path().apply {
                moveTo(0f, barTop)
                lineTo(width, barTop)
                lineTo(width, totalHeight)
                lineTo(0f, totalHeight)
                close()
            }
        } else buildBarPath(
            width = width,
            height = totalHeight,
            barTop = barTop,
            radius = radius,
            // The canvas is not mirrored the way layout is, so the path's centre
            // is the mirror image of the slot's centre.
            centerX = width - slotCenterLtr(slotOf(position), slotCount, width),
            bulge = bulge
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { totalHeight.toDp() })
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // The bar is a raised layer, so it casts a little: a few copies of the same
                // silhouette lifted off the surface, each fainter than the last. A blurred
                // native shadow would be one call, but this draws identically everywhere,
                // stills included.
                listOf(1.dp, 2.dp, 3.dp).forEach { lift ->
                    translate(top = -lift.toPx()) {
                        drawPath(path = path, color = BarShadow.copy(alpha = 0.05f))
                    }
                }
                drawPath(path = path, color = HazmnyColors.BarSurface)
                // A hairline along the silhouette: the bar reads as its own layer instead
                // of melting into the cards above it.
                drawPath(
                    path = path,
                    color = HazmnyColors.BarEdge,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            tabs.forEachIndexed { index, tab ->
                val isActive = hasActive && index == selectedIndex
                val centerX = slotCenterLtr(slotOf(index.toFloat()), slotCount, width)

                if (!isActive) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = stringResource(tab.labelRes),
                        // 0.55 read as grey haze on the light surface; the icons are
                        // still quiet, but now they are legible.
                        tint = HazmnyColors.TextSecondary.copy(alpha = 0.75f),
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (centerX - iconPx / 2f).roundToInt(),
                                    y = (barTop + barHeight * 0.20f - iconPx / 2f).roundToInt()
                                )
                            }
                            .size(with(density) { 23.dp })
                    )
                }

                if (showLabels) {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = HazmnyColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (centerX - slotWidth / 2f).roundToInt(),
                                    y = (barTop + barHeight - labelHeightPx - with(density) { 4.dp.toPx() }).roundToInt()
                                )
                            }
                            .size(with(density) { slotWidth.toDp() }, with(density) { labelHeightPx.toDp() })
                    )
                }
            }

            // The active icon rides the bubble, on the same animated position the
            // path is built from, so the two can never drift apart.
            val activeCenter = slotCenterLtr(slotOf(position), slotCount, width)
            if (hasActive) {
                // The whole of the selection cue: this disc changes colour.
                Canvas(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                // Same coordinates as the icon, so offset mirrors both
                                // together in RTL and the disc can never leave its tab.
                                x = (activeCenter - radius).roundToInt(),
                                y = 0
                            )
                        }
                        .size(with(density) { (radius * 2f).toDp() })
                ) {
                    // Inside the bubble, not filling it: the rim of bar surface is what
                    // makes the silhouette read as the bar swelling, not a disc parked on it.
                    drawCircle(color = SelectionCircle, radius = radius * 0.84f)
                }
            }
            if (hasActive) Icon(
                imageVector = tabs[selectedIndex].icon,
                contentDescription = stringResource(tabs[selectedIndex].labelRes),
                tint = SelectionIcon,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (activeCenter - iconPx / 2f).roundToInt(),
                            y = (radius - iconPx / 2f).roundToInt()
                        )
                    }
                    .size(with(density) { 23.dp })
            )

            // The action sits in the middle slot, above the bar's surface: one button, in
            // the place his thumb expects it, and it never covers a row of content.
            if (onAdd != null) {
                val button = with(density) { 56.dp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (width / 2f - button / 2f).roundToInt(),
                                // Above the bar, not on it: parked half-in it covered the
                                // tab label underneath, which is what he saw on the phone.
                                y = (barTop - button + with(density) { 6.dp.toPx() }).roundToInt()
                            )
                        }
                        .size(with(density) { 56.dp })
                        .clip(CircleShape)
                        .background(HazmnyColors.NavyPrimary)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAdd
                        )
                        .semantics { contentDescription = addLabel },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = SelectionIcon
                    )
                }
            }

            // One tap target per slot, covering the bubble's air above the bar too.
            tabs.forEachIndexed { index, tab ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (slotCenterLtr(slotOf(index.toFloat()), slotCount, width) - slotWidth / 2f).roundToInt(),
                                y = 0
                            )
                        }
                        .size(
                            width = with(density) { slotWidth.toDp() },
                            height = with(density) { totalHeight.toDp() }
                        )
                                                // No ripple and no square hover: the only feedback for a tap is
                        // the circle changing colour.
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onNavigate(tab.route) }
                        )
                )
            }
        }
    }
}

/** The selected tab's disc, and the icon sitting on it. */
private val SelectionCircle = HazmnyColors.NavyPrimary
private val SelectionIcon = Color.White

/** The bar's shadow: the app's navy, dark and quiet, never black. */
private val BarShadow = Color(0xFF0E1B33)

/**
 * Center of a slot in left-to-right coordinates. The bar is laid out in RTL, and
 * `offset` mirrors in RTL, so tab 0 lands on the right where the Arabic reading
 * starts without any special case here.
 */
private fun slotCenterLtr(position: Float, count: Int, width: Float): Float {
    val slotWidth = width / count
    return (position + 0.5f) * slotWidth
}

/**
 * One path: bottom edge, right edge, the top edge with its valley and neck, the
 * bubble, then the same in reverse on the other side.
 */
private fun buildBarPath(
    width: Float,
    height: Float,
    barTop: Float,
    radius: Float,
    centerX: Float,
    bulge: Float
): Path {
    // Mid-move the bubble stretches along the travel direction and flattens a
    // little: that is the blob the reference morphs through.
    val rx = radius * (1f + 0.22f * bulge)
    val ry = radius * (1f - 0.08f * bulge)
    val cy = ry

    // Where the bubble's circle crosses the bar's flat edge. The silhouette is the
    // union of the bar and the disc, so its boundary leaves the edge exactly here and
    // follows the circle over the top. Anything drawn below this line is inside the
    // bar already, and drawing it was what put a stray wedge across the surface.
    val crossing = kotlin.math.sqrt(
        (barTop * (2f * ry - barTop)).coerceAtLeast(0f)
    ).coerceAtMost(rx)
    val shoulder = 0.55f * rx
    // The circle's crossing points, as angles around its centre.
    val startAngle = Math.toDegrees(
        kotlin.math.atan2((barTop - cy).toDouble(), (-crossing).toDouble())
    ).toFloat()
    val endAngle = Math.toDegrees(
        kotlin.math.atan2((barTop - cy).toDouble(), crossing.toDouble())
    ).toFloat()
    val sweep = (360f + endAngle - startAngle) % 360f

    return Path().apply {
        moveTo(0f, height)
        lineTo(0f, barTop)
        lineTo(centerX - crossing - shoulder, barTop)
        // The shoulder: the flat edge turns up and hands over to the bubble. It stays
        // above the edge, so the bar keeps its surface and the page never shows through
        // a notch.
        cubicTo(
            centerX - crossing - shoulder * 0.45f, barTop,
            centerX - crossing - 0.10f * rx, barTop - 0.30f * ry,
            centerX - crossing, barTop
        )
        // Over the top of the bubble, from the left crossing to the right one.
        arcTo(
            rect = Rect(centerX - rx, cy - ry, centerX + rx, cy + ry),
            startAngleDegrees = startAngle,
            sweepAngleDegrees = sweep,
            forceMoveTo = false
        )
        // The right shoulder, mirroring the left.
        cubicTo(
            centerX + crossing + 0.10f * rx, barTop - 0.30f * ry,
            centerX + crossing + shoulder * 0.45f, barTop,
            centerX + crossing + shoulder, barTop
        )
        lineTo(width, barTop)
        lineTo(width, height)
        close()
    }
}
