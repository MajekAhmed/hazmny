package com.majek.hazmny.ui.dashboard

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.majek.hazmny.theme.ChartPalette
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.components.KpiCard
import com.majek.hazmny.ui.components.DonutChart
import com.majek.hazmny.ui.components.DonutLegend
import com.majek.hazmny.ui.components.DonutSlice
import com.majek.hazmny.ui.splash.HazmnyLoadingScreen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R
import com.majek.hazmny.theme.Amber
import com.majek.hazmny.theme.BlueAccent
import com.majek.hazmny.theme.EmeraldGreen
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.MoneyText
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.ui.preview.PreviewMonth
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.EnvelopeWarningPill
import com.majek.hazmny.ui.style.envelopeVisuals
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.theme.NavyPrimary
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.motion.HazmnyMotion
import com.majek.hazmny.ui.motion.pressable
import java.util.Locale
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable

/**
 * Screen 1 — الرئيسية. Stateless on purpose: the ViewModel supplies
 * [DashboardUiState] and this file only draws it, so the whole screen can be
 * rendered off-device by DashboardScreenshotTest.
 */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onEnvelopeClick: (Long) -> Unit,
    onSeeAllEnvelopes: () -> Unit,
    onAddMonth: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
    /** The leftover opens المصاريف الإضافية: that is where it gets spent from. */
    onOpenExtra: () -> Unit = {},
    /** The ring's window: 1, 3 or 6 months. */
    onPeriodChange: (Int) -> Unit = {},
    onOpenReports: () -> Unit = {},
    /** Opens one onboarding step from the setup card; the step number is the checklist row. */
    onOpenSetupStep: (Int) -> Unit = {},
    /** The fifth row: record the first expense. */
    onRecordFirstExpense: () -> Unit = {},
    onDismissSetup: () -> Unit = {},
    /** The month chip in the salary card opens the month sheet. */
    onOpenMonthSheet: () -> Unit = {}
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            // Only the first load takes the whole screen. A period change or a refresh keeps
            // the figures on screen instead of replacing them with a loader.
            state.isLoading && !state.hasMonth -> LoadingState()
            state.hasError -> ErrorState(detail = state.errorDetail, onRetry = onRetry)
            !state.hasMonth -> EmptyState(onAddMonth = onAddMonth)
            else -> DashboardContent(
                onOpenExtra = onOpenExtra,
                onPeriodChange = onPeriodChange,
                onOpenReports = onOpenReports,
                state = state,
                onEnvelopeClick = onEnvelopeClick,
                onSeeAllEnvelopes = onSeeAllEnvelopes,
                locale = locale,
                onOpenSetupStep = onOpenSetupStep,
                onRecordFirstExpense = onRecordFirstExpense,
                onDismissSetup = onDismissSetup,
                onOpenMonthSheet = onOpenMonthSheet
            )
        }

    }
}

@Composable
private fun DashboardContent(
    state: DashboardUiState,
    onEnvelopeClick: (Long) -> Unit,
    onSeeAllEnvelopes: () -> Unit,
    locale: Locale,
    onOpenExtra: () -> Unit = {},
    onPeriodChange: (Int) -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenSetupStep: (Int) -> Unit = {},
    onRecordFirstExpense: () -> Unit = {},
    onDismissSetup: () -> Unit = {},
    onOpenMonthSheet: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = HazmnySpacing.screen,
            end = HazmnySpacing.screen,
            top = HazmnySpacing.screen,
            // The same figure every list under a floating button uses, so the last
            // row cannot end up under it.
            bottom = FabInsets.ListBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
    ) {
        if (state.paydayBannerVisible) {
            item {
                PaydayBanner(
                    daysSincePayday = state.daysSincePayday,
                    nextMonth = state.nextMonth,
                    nextYear = state.nextYear,
                    locale = locale,
                    onStartMonth = onOpenMonthSheet
                )
            }
        }
        item { SalaryCard(state = state, locale = locale, onOpenMonthSheet = onOpenMonthSheet) }
        if (state.setup.visible) {
            item {
                SetupChecklistCard(
                    setup = state.setup,
                    onOpenStep = onOpenSetupStep,
                    onRecordExpense = onRecordFirstExpense,
                    onDismiss = onDismissSetup
                )
            }
        }
        item { SummaryCounters(state = state, locale = locale, onOpenExtra = onOpenExtra) }
        item {
            SpendingDonut(
                state = state,
                onPeriodChange = onPeriodChange,
                onRecordExpense = onRecordFirstExpense
            )
        }
        item { ReportsEntry(onClick = onOpenReports) }
        item { RecentTransactions(state = state, locale = locale) }
        item { EnvelopesHeader(onSeeAllEnvelopes = onSeeAllEnvelopes) }
        item {
            EnvelopeTiles(
                envelopes = state.envelopes,
                onEnvelopeClick = onEnvelopeClick,
                onAddEnvelope = onSeeAllEnvelopes
            )
        }
    }
}

/** The navy salary card: month, salary, payday line and a spending bar. */
@Composable
private fun SalaryCard(state: DashboardUiState, locale: Locale, onOpenMonthSheet: () -> Unit = {}) {
    val spent = state.onlinePaidPiastres + state.cashSpentPiastres + state.extraSpentPiastres
    val progress = if (state.incomePiastres > 0L) {
        (spent.toFloat() / state.incomePiastres.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val heroShape = RoundedCornerShape(HazmnyRadii.sheet)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // The hero is the one card that leaves the surface.
            .shadow(HazmnyElevation.raised, heroShape)
            .clip(heroShape)
            // The gradient, then a soft light behind the illustration so the card has a
            // near side and a far side instead of one flat navy.
            .drawBehind {
                drawRect(HazmnyStyle.AnchorGradient)
                val r = size.minDimension * 0.95f
                val c = androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height * 0.45f)
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color(0x3DFFFFFF),
                            androidx.compose.ui.graphics.Color(0x00FFFFFF)
                        ),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
            }
            .padding(HazmnySpacing.lg)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
        // The month alone. Income will have more than one source, so naming the figure
        // a salary would be wrong the moment the second source exists.
        // The month is a chip, not a label: it opens the months behind this one and the way to
        // the next one.
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(onClickLabel = "الشهر") { onOpenMonthSheet() }
                .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
                .testTag("month-chip"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = SurfaceWhite.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = com.majek.hazmny.ui.format.formatMonthYear(state.month, state.year, locale),
                color = SurfaceWhite.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            MoneyText(
                text = formatPiastres(state.incomePiastres),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = SurfaceWhite
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.currency_egp),
                color = SurfaceWhite.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SurfaceWhite.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.dashboard_spent_pill,
                        (progress * 100).toInt().toString()
                    ),
                    color = SurfaceWhite,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.width(8.dp))
            // The figure alone: the salary is already the big number above, so the
            // "from 8,500" wording only made this line wrap beside the pill.
            MoneyText(
                text = formatPiastres(spent),
                style = MaterialTheme.typography.labelMedium,
                color = SurfaceWhite
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.currency_egp),
                color = SurfaceWhite.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(Modifier.height(6.dp))
        // المتبقي across the envelopes, inside the text block: the two remaining
        // figures are different numbers and each label says which is which.
        Text(
            text = stringResource(
                R.string.dashboard_envelopes_remaining,
                formatPiastres(state.envelopesRemainingPiastres),
                stringResource(R.string.currency_egp)
            ),
            color = SurfaceWhite.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelMedium
        )
        }
        Spacer(Modifier.width(12.dp))
        // The hero's illustration: 128dp, in the card's far corner, and the card
        // supplies the shadow and the gradient behind it.
        Image(
            painter = painterResource(R.drawable.hazmny_hero_3d),
            contentDescription = null,
            modifier = Modifier.size(128.dp)
        )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(
                R.string.dashboard_payday_line,
                state.payday.toString(),
                formatPiastres(state.remainingPiastres),
                stringResource(R.string.currency_egp)
            ),
            color = SurfaceWhite.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(SurfaceWhite.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(SurfaceWhite)
            )
        }
    }
}

/**
 * The ring's window as one segmented control: this month, three months, six months.
 * One control, one row, so the choice reads as a mode of the same chart.
 */
@Composable
private fun PeriodControl(selected: Int, onSelect: (Int) -> Unit) {
    val options = listOf(
        1 to stringResource(R.string.dashboard_period_month),
        3 to stringResource(R.string.dashboard_period_3),
        6 to stringResource(R.string.dashboard_period_6)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.chip))
            .background(HazmnyColors.AppBackground)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { (months, label) ->
            val isSelected = selected == months
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(HazmnyRadii.chip - 3.dp))
                    .background(if (isSelected) SurfaceWhite else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(months) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) HazmnyColors.NavyPrimary else HazmnyColors.TextSecondary
                )
            }
        }
    }
}

/** The way into التقارير from the screen he opens first. */
@Composable
private fun ReportsEntry(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(HazmnySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(
            icon = Icons.Rounded.Insights,
            color = HazmnyHues.Violet.base,
            size = 36.dp,
            radius = 12.dp
        )
        Spacer(Modifier.width(HazmnySpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.reports_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = stringResource(R.string.reports_entry_caption),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = null,
            tint = HazmnyColors.TextSecondary
        )
    }
}

/** Where the month's money went, envelope by envelope. */
@Composable
private fun SpendingDonut(
    state: DashboardUiState,
    onPeriodChange: (Int) -> Unit = {},
    onRecordExpense: () -> Unit = {}
) {
    // The ring's figures: this month's envelopes, or the totals over the chosen window.
    val periodRows: List<Pair<String, Long>> = if (state.periodMonths == 1) {
        state.envelopes.filter { it.spentPiastres > 0L }.map { it.name to it.spentPiastres }
    } else {
        state.periodSpending.map { it.name to it.spentPiastres }.filter { it.second > 0L }
    }
    val total = periodRows.sumOf { it.second }
    val slices = periodRows
        .sortedByDescending { it.second }
        .mapIndexed { index, (name, spent) ->
            DonutSlice(
                // The legend has one line per envelope, so the name loses the "ظرف"
                // prefix the tiles also drop; otherwise the ellipsis eats what tells
                // one envelope from the next.
                label = name.removePrefix("ظرف "),
                amount = formatPiastres(spent),
                value = spent.toFloat(),
                // Chart colours are read as a set, so neighbouring wedges never collide.
                color = ChartPalette[index % ChartPalette.size],
                percent = if (total > 0L) "${spent * 100 / total}%" else ""
            )
        }
    var selected by remember { mutableStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .padding(HazmnySpacing.md)
    ) {
        Text(
            text = stringResource(R.string.dashboard_spending_by_envelope),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(HazmnySpacing.sm))
        PeriodControl(selected = state.periodMonths, onSelect = onPeriodChange)
        Spacer(Modifier.height(HazmnySpacing.sm))
        if (total <= 0L) {
            // Nothing spent is a state, not an empty card: the ring is drawn as an outline and
            // the way to put something in it is right there.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .border(3.dp, HazmnyColors.BarEdge, CircleShape)
                        .testTag("spending-empty-ring")
                )
                Spacer(Modifier.width(HazmnySpacing.md))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = "لسه مفيش مصاريف",
                        style = MaterialTheme.typography.titleSmall,
                        color = HazmnyColors.TextPrimary
                    )
                    Text(
                        text = "سجّل أول مصروف، وهتلاقي هنا فين راح فلوسك — ظرف ظرف.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HazmnyColors.TextSecondary
                    )
                }
                Spacer(Modifier.width(HazmnySpacing.sm))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.OnlineLight)
                        .clickable(onClickLabel = "سجّل") { onRecordExpense() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("spending-empty-record")
                ) {
                    Text(
                        text = "سجّل",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.BlueAccent
                    )
                }
            }
        } else {
            // The ring sits above the legend rather than beside it: side by side, the
            // legend lost the width its longest envelope name needs.
            DonutChart(
                slices = slices,
                centerLabel = stringResource(R.string.dashboard_total_spent),
                centerAmount = formatPiastres(total),
                selected = selected,
                onSelect = { selected = it },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(180.dp)
            )
            Spacer(Modifier.height(HazmnySpacing.sm))
            DonutLegend(
                slices = slices,
                selected = selected,
                onSelect = { selected = it }
            )
            // Spending that sits outside every envelope - the online bills and the extras.
            // Without it the ring and the المصروف card would show two different totals on
            // one screen, and both would be right.
            val outside = state.onlinePaidPiastres + state.extraSpentPiastres
            if (outside > 0L) {
                Spacer(Modifier.height(HazmnySpacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.dashboard_outside_envelopes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HazmnyColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    MoneyText(
                        text = formatPiastres(outside),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HazmnyColors.TextPrimary
                    )
                }
            }
        }
    }
}

/** آخر الحركات: the newest spends, under the donut. */
@Composable
private fun RecentTransactions(state: DashboardUiState, locale: Locale) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .padding(HazmnySpacing.md)
    ) {
        Text(
            text = stringResource(R.string.dashboard_recent),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(HazmnySpacing.sm))
        if (state.recent.isEmpty()) {
            Text(
                text = stringResource(R.string.dashboard_no_activity),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        } else {
            val dayFormat = java.time.format.DateTimeFormatter.ofPattern("d MMMM", locale)
            state.recent.forEachIndexed { index, row ->
                if (index > 0) {
                    Spacer(Modifier.height(HazmnySpacing.sm))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // A circle with the kind of spend in it: the envelope's own icon when he
                    // gave it one, a plain receipt when he did not, and the extra mark for
                    // an expense that belongs to no envelope.
                    // The same rounded tile as an envelope card, so a row of spending
                    // reads as one family rather than a circle here and a square there.
                    IconTile(
                        icon = if (row.isExtra) Icons.Rounded.AddCircle else Icons.Rounded.ReceiptLong,
                        color = if (row.isExtra) HazmnyHues.Orange.base else HazmnyHues.Blue.base,
                        size = 36.dp,
                        radius = 12.dp
                    )
                    Spacer(Modifier.width(HazmnySpacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary
                        )
                        Text(
                            text = row.envelopeName
                                ?: stringResource(R.string.dashboard_extra_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        MoneyText(
                            text = formatPiastres(row.amountPiastres),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (row.isExtra) HazmnyColors.ExpenseOrange else HazmnyColors.TextPrimary
                        )
                        Text(
                            text = row.date.format(dayFormat),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/** المصروف / الكاش / أون لاين — three different figures, each on its own card. */
@Composable
private fun SummaryCounters(
    state: DashboardUiState,
    locale: Locale,
    onOpenExtra: () -> Unit = {}
) {
    // The hero already carries what is left of the month, so this row never repeats it.
    val spent = state.onlinePaidPiastres + state.cashSpentPiastres + state.extraSpentPiastres
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
            KpiCard(
                label = stringResource(R.string.dashboard_spent_label),
                amount = formatPiastres(spent),
                tint = HazmnyHues.Orange.tint,
                accent = HazmnyHues.Orange.base,
                icon = Icons.Rounded.Payments,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = stringResource(R.string.cash),
                amount = formatPiastres(state.cashAllocatedPiastres),
                tint = HazmnyHues.Green.tint,
                accent = HazmnyHues.Green.base,
                icon = Icons.Rounded.AccountBalanceWallet,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = stringResource(R.string.online),
                amount = formatPiastres(state.onlineDuePiastres),
                tint = HazmnyHues.Blue.tint,
                accent = HazmnyHues.Blue.base,
                icon = Icons.Rounded.ShoppingCart,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(HazmnySpacing.xs))
        // مصروف إضافي used to be reached through the remaining card; it keeps its way in.
        Text(
            text = stringResource(R.string.dashboard_extras_link),
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.BlueAccent,
            modifier = Modifier
                .clip(RoundedCornerShape(HazmnyRadii.chip))
                .clickable(onClick = onOpenExtra)
                .padding(horizontal = HazmnySpacing.xs, vertical = HazmnySpacing.xxs)
        )
    }
}
/**
 * The envelopes as a row of tiles he can swipe, with the way to add one at the end - the
 * shape the reference uses. The full rows, with every number, stay on the الأظرف tab.
 */
@Composable
private fun EnvelopeTiles(
    envelopes: List<EnvelopeBalanceUi>,
    onEnvelopeClick: (Long) -> Unit,
    onAddEnvelope: () -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(envelopes, key = { it.monthEnvelopeId }) { envelope ->
            Column(
                modifier = Modifier
                    .width(140.dp)
                    .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
                    .background(SurfaceWhite)
                    .pressable(onClick = { onEnvelopeClick(envelope.monthEnvelopeId) })
                    .padding(HazmnySpacing.sm)
            ) {
                // The tile's own colour: the bar underneath uses the same hue, so the
                // card is one colour rather than a neutral card with a status bar.
                val visuals = envelopeVisuals(envelope.name, envelope.iconKey, envelope.colorKey)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        icon = visuals.first,
                        color = if (envelope.isEnabled) visuals.second else HazmnyColors.TextSecondary,
                        letter = envelope.name.removePrefix("ظرف ").take(1),
                        size = 28.dp,
                        radius = 9.dp
                    )
                    Spacer(Modifier.width(HazmnySpacing.xs))
                    Text(
                        text = envelope.name.removePrefix("ظرف "),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextPrimary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(HazmnySpacing.xs))
                Text(
                    text = stringResource(R.string.remaining_month_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                MoneyText(
                    text = formatPiastres(envelope.remainingPiastres),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        !envelope.isEnabled -> HazmnyColors.TextSecondary
                        envelope.remainingPiastres < 0L -> RedAlert
                        else -> progressColor(envelope.progress, true)
                    }
                )
                Spacer(Modifier.height(HazmnySpacing.xs))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(HazmnyColors.PressedOverlay)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(envelope.progress)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (envelope.isEnabled) visuals.second else HazmnyColors.TextSecondary)
                    )
                }
                // Month over month, compact: the arrow and the amount, so a 140dp tile
                // keeps one line. The full sentence lives on الأظرف.
                envelope.spendDeltaPiastres?.takeIf { it != 0L }?.let { delta ->
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (delta > 0L) Icons.Rounded.ArrowUpward
                            else Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = HazmnyColors.TextSecondary,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        MoneyText(
                            text = formatPiastres(if (delta < 0L) -delta else delta),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .width(140.dp)
                    .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
                    .background(HazmnyColors.PressedOverlay)
                    .pressable(onClick = onAddEnvelope)
                    .padding(HazmnySpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = HazmnyColors.NavyPrimary
                )
                Spacer(Modifier.height(HazmnySpacing.xxs))
                Text(
                    text = stringResource(R.string.dashboard_add_envelope),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.NavyPrimary
                )
            }
        }
    }
}

@Composable
private fun EnvelopesHeader(onSeeAllEnvelopes: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.envelopes),
            style = MaterialTheme.typography.titleLarge,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onSeeAllEnvelopes) {
            Text(
                text = stringResource(R.string.see_all),
                color = BlueAccent,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** One envelope: name, what is left, the allocation and a coloured bar. */
@Composable
private fun EnvelopeRow(
    envelope: EnvelopeBalanceUi,
    onClick: () -> Unit,
    locale: Locale
) {
    // Same colour rule as the envelope screen: green under 70% spent, amber to 90,
    // red beyond, and red once the envelope is overspent.
    val remainingColor = when {
        !envelope.isEnabled -> HazmnyColors.TextSecondary
        envelope.remainingPiastres < 0L -> RedAlert
        else -> progressColor(envelope.progress, true)
    }
    // The bar keeps the envelope's own colour (his answer: the warning moves off the
    // bar). Same hue the tile's icon uses, so the card is one colour, not two.
    val visuals = envelopeVisuals(envelope.name, envelope.iconKey, envelope.colorKey)
    val barColor = if (envelope.isEnabled) visuals.second else MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .pressable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val visuals = envelopeVisuals(envelope.name, envelope.iconKey, envelope.colorKey)
            IconTile(
                icon = visuals.first,
                color = if (envelope.isEnabled) visuals.second else HazmnyColors.TextSecondary,
                letter = envelope.name.removePrefix("ظرف ").take(1)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = envelope.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.weight(1f, fill = false)
            )
            // The «running low» warning, in words, where the bar used to say it in colour.
            envelope.warning?.let { warning ->
                Spacer(Modifier.width(6.dp))
                EnvelopeWarningPill(warning)
            }
            Spacer(Modifier.weight(1f))
            if (envelope.isEnabled) {
                // Compact, but named: a bare number here does not say whether it is
                // what is left or what was allocated.
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.remaining_balance),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                    MoneyText(
                        text = formatPiastres(envelope.remainingPiastres),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                        color = remainingColor
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.envelope_not_enabled),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        if (envelope.isEnabled) {
            Text(
                text = stringResource(
                    R.string.dashboard_allocated,
                    formatPiastres(envelope.allocatedPiastres)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(HazmnyColors.SurfaceWhite.copy(alpha = 1f).let { HazmnyColors.AppBackground })
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(envelope.progress)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        if (envelope.isEnabled) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.dashboard_spent,
                        formatPiastres(envelope.spentPiastres)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                // The month-over-month comparison, compact: an arrow and the amount, so a
                // half-width tile stays one line. The full sentence is on الأظرف.
                envelope.spendDeltaPiastres?.takeIf { it != 0L }?.let { delta ->
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (delta > 0L) Icons.Rounded.ArrowUpward
                        else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = HazmnyColors.TextSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    MoneyText(
                        text = formatPiastres(if (delta < 0L) -delta else delta),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                }
            }
        }
    }
}

/** PROJECT.md §8: under 70% green, 70-90% amber, 90% and over red. Figures only, not the bar. */
private fun progressColor(progress: Float, isEnabled: Boolean) = when {
    !isEnabled -> HazmnyColors.TextSecondary
    progress >= 0.9f -> RedAlert
    progress >= 0.7f -> Amber
    else -> EmeraldGreen
}

@Composable
private fun AddMonthButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.add_month)
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(BlueAccent)
            .pressable(scale = HazmnyMotion.IconPressScale, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = SurfaceWhite
        )
    }
}

@Composable
internal fun LoadingState(animated: Boolean = true) {
    HazmnyLoadingScreen(animated = animated)
}

@Composable
private fun ErrorState(detail: String?, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.error_occurred),
            style = MaterialTheme.typography.titleLarge,
            color = RedAlert,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.retry), color = BlueAccent)
        }
        if (detail != null) {
            // He cannot send a logcat, so the reason sits on the screen for a screenshot.
            Spacer(Modifier.height(4.dp))
            Text(
                text = "صوّر الشاشة دي وابعتها",
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = HazmnyColors.SurfaceWhite,
                shape = RoundedCornerShape(HazmnyStyle.CardRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextPrimary,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyState(onAddMonth: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.no_data),
            style = MaterialTheme.typography.titleLarge,
            color = HazmnyColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onAddMonth) {
            Text(text = stringResource(R.string.add_month), color = BlueAccent)
        }
    }
}

/** Preview data: the numbers of the approved design (8,500 / 1,190 / 5,850 / 1,460). */
val DashboardPreviewState = DashboardUiState(
    isLoading = false,
    hasMonth = true,
    month = PreviewMonth.month,
    year = PreviewMonth.year,
    incomePiastres = PreviewMonth.incomePiastres,
    payday = PreviewMonth.payday,
    onlineDuePiastres = PreviewMonth.onlinePaidPiastres,
    onlinePaidPiastres = PreviewMonth.onlinePaidPiastres,
    cashAllocatedPiastres = PreviewMonth.cashAllocatedPiastres,
    cashSpentPiastres = PreviewMonth.envelopeSpentPiastres,
    extraSpentPiastres = PreviewMonth.extrasPiastres,
    remainingPiastres = PreviewMonth.remainingPiastres,
    // Every figure above is a sum of PreviewMonth's rows, so the hero, the three cards,
    // the ring and المعاملات cannot disagree about the same November.
    envelopes = PreviewMonth.envelopes.map { envelope ->
        EnvelopeBalanceUi(
            monthEnvelopeId = envelope.id,
            name = envelope.name,
            allocatedPiastres = envelope.allocatedPiastres,
            spentPiastres = PreviewMonth.spentByEnvelope()[envelope.name] ?: 0L,
            // The preview month's own prior-month figures, so the still shows the
            // month-over-month arrow instead of hiding it behind missing data.
            previousSpentPiastres =
                PreviewMonth.spentByEnvelopeIn(PreviewMonth.month - 1)[envelope.name]
        )
    },
    recent = PreviewMonth.entries.take(5).map {
        RecentActivityUi(
            description = it.description,
            envelopeName = it.envelopeName,
            date = it.date,
            amountPiastres = it.amountPiastres,
            isExtra = it.kind != PreviewMonth.Kind.Envelope
        )
    }
)
val DashboardPreviewStateSixMonths = DashboardPreviewState.copy(
    periodMonths = 6,
    periodSpending = listOf(
        PeriodSpendUi("مصروف البيت", 10_800_00L),
        PeriodSpendUi("التعليم", 7_440_00L),
        PeriodSpendUi("الأقساط", 4_200_00L),
        PeriodSpendUi("المواصلات", 1_200_00L),
        PeriodSpendUi("العمارة", 900_00L)
    )
)

@Preview(name = "الرئيسية — عربي", locale = "ar", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DashboardPreview() {
    HazmnyTheme {
        DashboardScreen(
            state = DashboardPreviewState,
            onEnvelopeClick = {},
            onSeeAllEnvelopes = {},
            onAddMonth = {},
            onRetry = {},
            locale = Locale("ar")
        )
    }
}
