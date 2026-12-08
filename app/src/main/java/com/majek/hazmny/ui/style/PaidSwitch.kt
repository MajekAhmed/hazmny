package com.majek.hazmny.ui.style

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors

private val TrackWidth = 116.dp
private val TrackHeight = 34.dp
private val Inset = 3.dp
private val ThumbWidth = (TrackWidth - Inset * 2) / 2

/**
 * A بند's paid state as a sliding switch: the thumb sits under the label it belongs to, so
 * the state is a position you can see rather than a word you have to read. مسدد is the far
 * side and غير مسدد the near one, and the thumb springs between them.
 *
 * The whole track is the target: one tap flips it, which is also what a screen reader needs.
 */
@Composable
fun PaidSwitch(
    isPaid: Boolean,
    enabled: Boolean = true,
    onToggle: () -> Unit
) {
    val travel by animateDpAsState(
        targetValue = if (isPaid) ThumbWidth else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "paidThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (isPaid) HazmnyColors.EnvelopeLight else HazmnyColors.AppBackground,
        label = "paidTrack"
    )

    Box(
        modifier = Modifier
            .width(TrackWidth)
            .height(TrackHeight)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(enabled = enabled, onClick = onToggle)
    ) {
        // The thumb, under the labels rather than beside them.
        Box(
            modifier = Modifier
                .padding(Inset)
                .offset(x = travel)
                .width(ThumbWidth)
                .height(TrackHeight - Inset * 2)
                // A white thumb on a near-white track needs its own edge to read as a thumb.
                .shadow(elevation = 1.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(if (isPaid) HazmnyColors.EmeraldGreen else Color.White)
        )
        Row(
            modifier = Modifier
                .padding(Inset)
                .fillMaxSize()
        ) {
            // First child is the start of the track: غير مسدد in Arabic, where start is right.
            PaidSwitchLabel(
                text = stringResource(R.string.item_unpaid_switch),
                active = !isPaid,
                onThumb = Color.White,
                modifier = Modifier.weight(1f)
            )
            PaidSwitchLabel(
                text = stringResource(R.string.item_paid_switch),
                active = isPaid,
                onThumb = HazmnyColors.EmeraldGreen,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PaidSwitchLabel(
    text: String,
    active: Boolean,
    onThumb: Color,
    modifier: Modifier = Modifier
) {
    val color by animateColorAsState(
        targetValue = when {
            !active -> HazmnyColors.TextSecondary
            onThumb == Color.White -> HazmnyColors.TextPrimary
            else -> Color.White
        },
        label = "paidLabel"
    )
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = color
        )
    }
}
