package com.majek.hazmny.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.MoneyText
import java.util.Locale

/**
 * Screen 8 — السجل. Every month he has run, newest first; tapping one opens it read-only.
 */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    locale: Locale,
    onRetry: () -> Unit = {},
    onOpenMonth: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
        when {
            state.isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            state.hasError -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.error_occurred),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HazmnyColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = FabInsets.Margin,
                    end = FabInsets.Margin,
                    top = 14.dp,
                    bottom = FabInsets.ListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.history),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = HazmnyColors.TextPrimary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                if (state.rows.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }
                items(state.rows, key = { it.monthId }) { row ->
                    MonthCard(row = row, locale = locale, onClick = { onOpenMonth(row.monthId) })
                }
            }
        }
    }
}

@Composable
private fun MonthCard(row: HistoryMonthRow, locale: Locale, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatMonthYear(row.month, row.year, locale),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HazmnyColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            MonthStatePill(isClosed = row.isClosed, isCurrent = row.isCurrent)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.history_salary) + " " +
                        formatPiastres(row.salaryPiastres),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.online_paid_count,
                        row.onlinePaidCount,
                        row.onlinePaidCount.toString(),
                        row.onlineTotalCount.toString()
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.remaining_month_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                MoneyText(
                    text = formatPiastres(row.remainingPiastres),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (row.remainingPiastres < 0L) HazmnyColors.RedAlert else HazmnyColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun MonthStatePill(isClosed: Boolean, isCurrent: Boolean) {
    val label = when {
        isCurrent -> stringResource(R.string.history_current)
        isClosed -> stringResource(R.string.history_closed)
        else -> stringResource(R.string.history_open)
    }
    val background = when {
        isCurrent -> HazmnyColors.NavyPrimary.copy(alpha = 0.10f)
        isClosed -> HazmnyColors.AppBackground
        else -> HazmnyColors.EmeraldGreen.copy(alpha = 0.12f)
    }
    val ink = when {
        isCurrent -> HazmnyColors.NavyPrimary
        isClosed -> HazmnyColors.TextSecondary
        else -> HazmnyColors.EmeraldGreen
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = ink,
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

/** The read-only month detail: everything the month held, nothing to change. */
@Composable
fun MonthDetailScreen(
    state: MonthDetailUiState,
    locale: Locale,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
        when {
            state.isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            state.hasError -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.error_occurred),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HazmnyColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("month-detail-list"),
                contentPadding = PaddingValues(
                    start = FabInsets.Margin,
                    end = FabInsets.Margin,
                    top = 14.dp,
                    bottom = FabInsets.ListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(bottom = 4.dp)) {
                        Text(
                            text = formatMonthYear(state.month, state.year, locale),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = HazmnyColors.TextPrimary
                        )
                        if (state.isClosed) {
                            Text(
                                text = stringResource(R.string.history_read_only),
                                style = MaterialTheme.typography.labelSmall,
                                color = HazmnyColors.TextSecondary
                            )
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HazmnyStyle.HeroRadius))
                            .background(HazmnyStyle.AnchorGradient)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.remaining_month_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                        MoneyText(
                            text = formatPiastres(state.remainingPiastres),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.history_salary) + " " +
                                formatPiastres(state.salaryPiastres),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
                item {
                    DetailSection(
                        title = stringResource(R.string.online),
                        rows = listOf(
                            stringResource(R.string.online_due) to formatPiastres(state.onlineDuePiastres),
                            stringResource(R.string.history_paid) to formatPiastres(state.onlinePaidPiastres),
                            stringResource(R.string.history_paid_count_label) to
                                state.onlinePaidCount.toString() + " / " +
                                state.onlineTotalCount.toString()
                        )
                    )
                }
                item {
                    DetailSection(
                        title = stringResource(R.string.cash),
                        rows = listOf(
                            stringResource(R.string.history_allocated) to
                                formatPiastres(state.cashAllocatedPiastres),
                            stringResource(R.string.history_spent_envelopes) to
                                formatPiastres(state.cashSpentPiastres),
                            stringResource(R.string.extra_screen_title) to
                                formatPiastres(state.extraSpentPiastres),
                            stringResource(R.string.history_cash_total) to
                                formatPiastres(state.cashTotalPiastres)
                        )
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.envelopes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HazmnyColors.TextPrimary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                items(state.envelopes, key = { it.monthEnvelopeId }) { envelope ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
                            .background(HazmnyColors.SurfaceWhite)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = envelope.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = HazmnyColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.history_allocated_short) + " " +
                                    formatPiastres(envelope.allocatedPiastres) + "  ·  " +
                                    stringResource(R.string.history_spent_short) + " " +
                                    formatPiastres(envelope.spentPiastres),
                                style = MaterialTheme.typography.labelSmall,
                                color = HazmnyColors.TextSecondary
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        MoneyText(
                            text = formatPiastres(envelope.remainingPiastres),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (envelope.remainingPiastres < 0L) HazmnyColors.RedAlert
                            else HazmnyColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSection(title: String, rows: List<Pair<String, String>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        rows.forEach { (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                MoneyText(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = HazmnyColors.TextPrimary
                )
            }
        }
    }
}
