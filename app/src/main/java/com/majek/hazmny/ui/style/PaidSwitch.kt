package com.majek.hazmny.ui.style

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors

/**
 * A بند's paid state, as one pill that says where it stands: «مسدد» in white on green when
 * the money is out, «غير مسدد» in grey on the page's own background when it is not.
 *
 * It used to be a two-label track with a thumb sliding between them. The labels were each
 * given half a fixed width, and «غير مسدد» is wider than half of it, so the two words were
 * drawn on top of each other on his phone (1.7.0 bug report). One label cannot overlap
 * another, and its width follows the text at whatever font size he reads at.
 *
 * The whole pill is the target: one tap flips it, which is also what a screen reader needs.
 */
@Composable
fun PaidSwitch(
    isPaid: Boolean,
    enabled: Boolean = true,
    onToggle: () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (isPaid) HazmnyColors.EmeraldGreen else HazmnyColors.AppBackground,
        label = "paidPillBackground"
    )
    val content by animateColorAsState(
        targetValue = if (isPaid) androidx.compose.ui.graphics.Color.White else HazmnyColors.TextSecondary,
        label = "paidPillContent"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .clickable(
                enabled = enabled,
                onClickLabel = stringResource(
                    if (isPaid) R.string.item_unpaid else R.string.item_paid
                ),
                role = Role.Switch,
                onClick = onToggle
            )
            // A pill, not a fixed box: the words decide the width, so a long label or a
            // larger font scale grows the pill instead of pushing into anything beside it.
            .defaultMinSize(minWidth = 76.dp)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(if (isPaid) R.string.item_paid_switch else R.string.item_unpaid_switch),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isPaid) FontWeight.Bold else FontWeight.Normal,
            color = content,
            maxLines = 1,
            softWrap = false
        )
    }
}
