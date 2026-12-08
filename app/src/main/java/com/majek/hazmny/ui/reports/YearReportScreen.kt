package com.majek.hazmny.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.MoneyText
import java.util.Locale

/**
 * تقرير السنة: what each envelope took over one whole year.
 *
 * The year is the one the latest month belongs to. The rows are the same envelope spends
 * the months themselves report, added up, so a figure here can be traced back to a month.
 */
@Composable
fun YearReportScreen(
    state: YearReportUiState,
    locale: Locale = Locale("ar"),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("year-report")
    ) {
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HazmnyStyle.HeroRadius))
                .background(HazmnyStyle.AnchorGradient)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.year_report_hero, state.year.toString()),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
            MoneyText(
                text = formatPiastres(state.totalPiastres),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.year_report_average,
                    formatPiastres(state.monthlyAveragePiastres),
                    state.monthsCounted.toString()
                ),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.year_report_note),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        Spacer(Modifier.height(14.dp))
        if (state.rows.isEmpty()) {
            Text(
                text = stringResource(R.string.year_report_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.rows.forEach { row ->
                    YearEnvelopeCard(row = row, share = state.share(row))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun YearEnvelopeCard(row: YearEnvelopeRow, share: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodyLarge,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            MoneyText(
                text = formatPiastres(row.spentPiastres),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = HazmnyColors.NavyPrimary
            )
        }
        Spacer(Modifier.height(8.dp))
        // The share of the year, as a bar: one glance says which envelope carries it.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(HazmnyColors.AppBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(share.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(HazmnyColors.NavyPrimary)
            )
        }
    }
}
