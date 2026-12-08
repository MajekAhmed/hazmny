package com.majek.hazmny.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors

/**
 * تم الدفع as a pill: green with a tick when paid, grey when not. One component
 * for every place a paid mark appears - a بند inside an envelope and an online
 * obligation - so the same state never looks like two different things.
 */
@Composable
fun PaidPill(isPaid: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val background = if (isPaid) HazmnyColors.EnvelopeLight else HazmnyColors.AppBackground
    val content = if (isPaid) HazmnyColors.EmeraldGreen else HazmnyColors.TextSecondary
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPaid) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = stringResource(if (isPaid) R.string.item_paid else R.string.item_unpaid),
            style = MaterialTheme.typography.labelMedium,
            color = content
        )
    }
}
