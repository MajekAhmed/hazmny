package com.majek.hazmny.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.components.DonutChart
import com.majek.hazmny.ui.components.DonutLegend
import com.majek.hazmny.ui.components.DonutSlice
import com.majek.hazmny.ui.components.KpiCard
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.preview.PreviewMonth
import com.majek.hazmny.theme.ChartPalette
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * التقارير: the last three or six months as a line, the same window broken down by
 * envelope, and three figures over it. Every number comes from the state, and the state
 * comes from the same repository calls the other screens use.
 */
@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onWindowChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale("ar"),
    onOpenYearReport: () -> Unit = {}
) {
    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = HazmnyColors.NavyPrimary)
        }
        state.hasError || !state.hasMonth -> Box(
            modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.reports_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HazmnySpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reports_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                WindowChips(selected = state.windowMonths, onSelect = onWindowChange)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
                KpiCard(
                    label = stringResource(R.string.reports_total),
                    amount = formatPiastres(state.totalPiastres),
                    tint = HazmnyHues.Orange.tint,
                    accent = HazmnyHues.Orange.base,
                    showChevron = false,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = stringResource(R.string.reports_average),
                    amount = formatPiastres(state.averagePiastres),
                    tint = HazmnyHues.Blue.tint,
                    accent = HazmnyHues.Blue.base,
                    showChevron = false,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = stringResource(R.string.reports_biggest),
                    amount = formatPiastres(state.biggest?.spentPiastres ?: 0L),
                    tint = HazmnyHues.Green.tint,
                    accent = HazmnyHues.Green.base,
                    showChevron = false,
                    modifier = Modifier.weight(1f)
                )
            }
            SpendLineChart(series = state.series, locale = locale)
            EnvelopeRing(state = state)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HazmnyRadii.pill))
                    .background(SurfaceWhite)
                    .clickable(onClick = onOpenYearReport)
                    .padding(vertical = 14.dp)
                    .testTag("reports-year"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.year_report_open),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.NavyPrimary
                )
            }
            Spacer(Modifier.height(HazmnySpacing.xl))
        }
    }
}

/** Three months or six, as one small control. */
@Composable
private fun WindowChips(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(HazmnyRadii.pill))
            .background(SurfaceWhite)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        listOf(3, 6).forEach { months ->
            val isSelected = selected == months
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(HazmnyRadii.pill))
                    .background(if (isSelected) HazmnyColors.NavyPrimary else Color.Transparent)
                    .clickable { onSelect(months) }
                    .padding(horizontal = HazmnySpacing.sm, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(
                        if (months == 3) R.string.reports_window_3 else R.string.reports_window_6
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) SurfaceWhite else HazmnyColors.TextSecondary
                )
            }
        }
    }
}

/** The window as a line: one point per month, the last month marked. */
@Composable
private fun SpendLineChart(series: List<MonthlySpendUi>, locale: Locale) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .padding(HazmnySpacing.md)
    ) {
        Text(
            text = stringResource(R.string.reports_spending_line),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(HazmnySpacing.sm))
        // مفيش return بدري جوه Column: الـ composition لازم يمشي في نفس المسار كل مرة،
        // وإلا الـ group stack بيختل والتطبيق بيقع (IndexOutOfBounds في ComposerImpl.exitGroup).
        if (series.isEmpty()) {
            Text(
                text = stringResource(R.string.reports_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        } else {
        val max = series.maxOf { it.spentPiastres }.coerceAtLeast(1L)
        // The labels are a Row, so in Arabic the first month lands on the right. The line has to
        // run the same way or every point sits over the wrong month: oldest at the start edge,
        // newest at the end edge, and each point centred over its own label.
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val cell = size.width / series.size
            val stepX = if (series.size > 1) (size.width - cell) / (series.size - 1) else 0f
            val usable = size.height - 8.dp.toPx()
            val points = series.mapIndexed { index, month ->
                val fromStart = cell / 2f + stepX * index
                Offset(
                    x = if (rtl) size.width - fromStart else fromStart,
                    y = usable - (month.spentPiastres.toFloat() / max) * usable
                )
            }
            // The area under the line, so the shape reads at a glance.
            val area = Path().apply {
                moveTo(points.first().x, size.height)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, size.height)
                close()
            }
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    listOf(HazmnyColors.NavyPrimary.copy(alpha = 0.16f), Color.Transparent)
                )
            )
            val line = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = line,
                color = HazmnyColors.NavyPrimary,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { drawCircle(HazmnyColors.NavyPrimary, radius = 3.5.dp.toPx(), center = it) }
            // The window's last month is the one he is looking at, so it gets the open marker.
            drawCircle(HazmnyColors.NavyPrimary, radius = 5.5.dp.toPx(), center = points.last())
            drawCircle(SurfaceWhite, radius = 2.5.dp.toPx(), center = points.last())
        }
        Spacer(Modifier.height(HazmnySpacing.xs))
        Row(modifier = Modifier.fillMaxWidth()) {
            series.forEach { month ->
                Text(
                    text = Month.of(month.month).getDisplayName(TextStyle.SHORT, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        }
    }
}

/** The window by envelope, with the same ring the dashboard uses. */
@Composable
private fun EnvelopeRing(state: ReportsUiState) {
    val rows = state.byEnvelope.filter { it.spentPiastres > 0L }.sortedByDescending { it.spentPiastres }
    val total = rows.sumOf { it.spentPiastres }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .padding(HazmnySpacing.md)
    ) {
        Text(
            text = stringResource(R.string.reports_by_envelope),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(HazmnySpacing.sm))
        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.reports_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        } else {
        val slices = rows.mapIndexed { index, row ->
            DonutSlice(
                label = row.name.removePrefix("ظرف "),
                amount = formatPiastres(row.spentPiastres),
                value = row.spentPiastres.toFloat(),
                color = ChartPalette[index % ChartPalette.size],
                percent = if (total > 0L) "${row.spentPiastres * 100 / total}%" else ""
            )
        }
        DonutChart(
            slices = slices,
            centerLabel = stringResource(R.string.reports_envelope_total),
            centerAmount = formatPiastres(total),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(180.dp)
        )
        Spacer(Modifier.height(HazmnySpacing.sm))
        DonutLegend(slices = slices)
        }
    }
}

/** Preview for the still: the same window a phone would load, from the shared month. */
val ReportsPreviewState = ReportsUiState(
    isLoading = false,
    hasMonth = true,
    windowMonths = 6,
    series = PreviewMonth.monthlySeries(6).map {
        MonthlySpendUi(it.year, it.month, it.spentPiastres)
    },
    byEnvelope = PreviewMonth.spentByEnvelopeOverMonths(6).map { (name, spent) ->
        WindowSpendUi(name, spent)
    }
)
