package com.majek.hazmny.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.model.EnvelopeWarning

/**
 * The «running low» warning, moved off the progress bar.
 *
 * PROJECT.md §8 used to colour the bar by spent share. He asked for the bar to keep the
 * envelope's own colour instead, so the warning needs a carrier of its own: one small pill,
 * the same shape as the other state pills, that appears only once the envelope is 70% spent.
 * The colour says how urgent it is and the words say what it means, so the warning is never
 * colour alone. The money figure keeps its §8 colour; nothing was dropped, it moved.
 */
@Composable
fun EnvelopeWarningPill(warning: EnvelopeWarning, modifier: Modifier = Modifier) {
    val labelRes: Int
    val textColor: androidx.compose.ui.graphics.Color
    when (warning) {
        EnvelopeWarning.NEAR_LIMIT -> {
            labelRes = R.string.envelope_warning_near
            textColor = HazmnyColors.Amber
        }
        EnvelopeWarning.CRITICAL -> {
            labelRes = R.string.envelope_warning_critical
            textColor = HazmnyColors.RedAlert
        }
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(textColor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
