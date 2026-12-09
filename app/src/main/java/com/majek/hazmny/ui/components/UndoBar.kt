package com.majek.hazmny.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors

/**
 * A delete that can be taken back: the row is gone from the screen and the bar says so,
 * with one word to put it back. The ViewModel clears it after a few seconds; the row
 * itself is only soft-deleted, so nothing is lost either way.
 */
data class PendingUndo(
    val id: Long,
    @StringRes val messageRes: Int
)

@Composable
fun UndoBar(
    undo: PendingUndo?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    // No early return: a composable that returns before its content leaves Compose's
    // group stack unbalanced, and the next recomposition crashes at endRoot with
    // IndexOutOfBoundsException. The guard is a branch instead.
    if (undo != null) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = HazmnyColors.NavyPrimary,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(undo.messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onUndo,
                modifier = Modifier.testTag("undo-action")
            ) {
                Text(
                    text = stringResource(R.string.undo),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.Amber
                )
            }
        }
    }
    }
}