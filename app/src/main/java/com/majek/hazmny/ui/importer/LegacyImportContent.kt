package com.majek.hazmny.ui.importer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.data.repository.LegacyImportPreview
import com.majek.hazmny.data.repository.LegacyMonthPreview
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import java.util.Locale

/**
 * The dry run, drawn: what importing his 1.2 backup would do, before anything is written.
 *
 * The one thing this screen exists for is the middle card. A month he already has would keep
 * every row it has and gain his old ones beside them, so its total would change - and that
 * has to be said before he taps, not discovered afterwards. A closed month is named too, but
 * as something that will not be touched.
 */
@Composable
fun LegacyImportContent(
    preview: LegacyImportPreview,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(HazmnyColors.AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HazmnySpacing.lg, vertical = HazmnySpacing.lg)
    ) {
        Text(
            text = stringResource(R.string.import_dry_run_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.import_dry_run_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = HazmnyColors.TextSecondary
        )

        Spacer(Modifier.height(16.dp))
        Card {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(
                        value = preview.newMonths.toString(),
                        label = stringResource(R.string.import_stat_new_months),
                        modifier = Modifier.weight(1f)
                    )
                    Stat(
                        value = preview.rowsToAdd.toString(),
                        label = stringResource(R.string.import_stat_rows),
                        modifier = Modifier.weight(1f)
                    )
                    Stat(
                        value = formatPiastres(preview.totalPiastres),
                        label = stringResource(R.string.import_stat_total),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (preview.monthsThatChange.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Warning {
                Text(
                    text = stringResource(R.string.import_change_warning),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                preview.monthsThatChange.forEach { month ->
                    MonthLine(month, beforeAfter = true)
                }
            }
        }

        if (preview.closedMonths.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Card {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = stringResource(R.string.import_closed_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = HazmnyColors.TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    preview.closedMonths.forEach { month -> MonthLine(month, beforeAfter = false) }
                }
            }
        }

        if (preview.rowsUnreadable > 0 || preview.rowsAlreadyImported > 0) {
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                if (preview.rowsAlreadyImported > 0) {
                    Text(
                        text = stringResource(R.string.import_already, preview.rowsAlreadyImported.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = HazmnyColors.TextSecondary
                    )
                }
                if (preview.rowsUnreadable > 0) {
                    Text(
                        text = stringResource(R.string.import_unreadable, preview.rowsUnreadable.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = HazmnyColors.RedAlert
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HazmnyRadii.card))
                .background(HazmnyColors.NavyDeep)
                .clickable(enabled = preview.rowsToAdd > 0, onClick = onConfirm)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.import_confirm),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HazmnyRadii.card))
                .background(HazmnyColors.SurfaceWhite)
                .clickable(onClick = onCancel)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.import_cancel),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.NavyDeep
            )
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.NavyDeep,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MonthLine(month: LegacyMonthPreview, beforeAfter: Boolean) {
    val label = formatMonthYear(month.month, month.year, Locale("ar", "EG"))
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = HazmnyColors.TextPrimary
        )
        Text(
            text = if (beforeAfter) {
                stringResource(
                    R.string.import_month_change,
                    formatPiastres(month.existingSpendPiastres),
                    formatPiastres(month.spendAfterPiastres)
                )
            } else {
                stringResource(R.string.import_month_closed_rows, month.rowsToAdd.toString())
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (beforeAfter) HazmnyColors.Amber else HazmnyColors.TextSecondary
        )
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, shape)
            .clip(shape)
            .background(HazmnyColors.SurfaceWhite)
    ) {
        content()
    }
}

@Composable
private fun Warning(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    // An opaque cream, not a translucent tint over a shadow: on Android builds that draw
    // the elevation shadow as a filled shape, the 10% amber sat on top of that grey and
    // the card came out as a grey ring around a cream centre instead of a cream card.
    val cream = lerp(SurfaceWhite, HazmnyColors.Amber, 0.10f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cream)
            .border(1.dp, HazmnyColors.Amber.copy(alpha = 0.30f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column { content() }
    }
}
