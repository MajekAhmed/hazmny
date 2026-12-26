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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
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
import com.majek.hazmny.ui.style.paymentMethodAccent
import com.majek.hazmny.ui.style.paymentMethodLabel
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HueFamily
import com.majek.hazmny.ui.preview.PreviewMonth
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.EnvelopeStatus
import com.majek.hazmny.ui.style.EnvelopeStatusBadge
import com.majek.hazmny.ui.style.drawEnvelopeStrip
import com.majek.hazmny.ui.style.envelopeVisuals
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.theme.NavyPrimary
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatClock
import com.majek.hazmny.ui.format.formatDayMonth
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatNumber
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.motion.HazmnyMotion
import com.majek.hazmny.ui.motion.pressable
import java.util.Locale
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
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
    /** Opens one onboarding step from the setup card; the step number is the checklist row. */
    onOpenSetupStep: (Int) -> Unit = {},
    /** The fifth row: record the first expense. */
    onRecordFirstExpense: () -> Unit = {},
    /** الشريط السريع: إضافة مصروف. نفس اللي الزرار العايم بيعمله. */
    onAddExpense: () -> Unit = onRecordFirstExpense,
    /** بحث: الحركات هي اللي فيها خانة البحث. */
    onOpenSearch: () -> Unit = {},
    /** نسخة احتياطية: بيفتح الإعدادات على قسم النسخة. */
    onOpenBackup: () -> Unit = {},
    onDismissSetup: () -> Unit = {},
    /** The month chip in the salary card opens the month sheet. */
    onOpenMonthSheet: () -> Unit = {},
    /** كارت المشتريات: the strip opens the card screen. */
    onOpenCard: () -> Unit = {},
    /** كارت المحافظ: بيفتح شاشة المحافظ. */
    onOpenWallets: () -> Unit = {},
    /** كارت الأقساط: بيفتح شاشة الأقساط والجمعيات. */
    onOpenInstallments: () -> Unit = {},
    /** كارت المصروف: بيفتح المعاملات على الشهر الحالي. */
    onOpenTransactions: () -> Unit = {},
    /** تذكير أول الشهر: بيفتح صفحة «التزامات الشهر». */
    onOpenMonthObligations: () -> Unit = {},
    /** الشهر خلص: بيفتح شهر جديد بأظرف الشهر اللي فات ونفس التوزيعة. */
    onStartNewMonth: () -> Unit = {}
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
                state = state,
                onEnvelopeClick = onEnvelopeClick,
                onSeeAllEnvelopes = onSeeAllEnvelopes,
                locale = locale,
                onOpenSetupStep = onOpenSetupStep,
                onRecordFirstExpense = onRecordFirstExpense,
                onAddExpense = onAddExpense,
                onOpenSearch = onOpenSearch,
                onOpenBackup = onOpenBackup,
                onDismissSetup = onDismissSetup,
                onOpenMonthSheet = onOpenMonthSheet,
                onOpenCard = onOpenCard,
                onOpenWallets = onOpenWallets,
                onOpenInstallments = onOpenInstallments,
                onOpenMonthObligations = onOpenMonthObligations,
                onOpenTransactions = onOpenTransactions
            )
        }
        // الشهر مابيتعملش تلقائي: لما يخلص، ده بوب اب بيتقفل بالزرار بس — مفيش إلغاء.
        if (state.paydayBannerVisible) {
            StartNewMonthDialog(
                isStarting = state.isStartingMonth,
                monthName = formatMonthYear(state.month, state.year, locale),
                nextMonthName = formatMonthYear(
                    if (state.month == 12) 1 else state.month + 1,
                    if (state.month == 12) state.year + 1 else state.year,
                    locale
                ),
                onStartNewMonth = onStartNewMonth
            )
        }
    }
}

/**
 * «خلص شهر … / تحب نبدأ …؟» — الشكل المعتمد: شيت من تحت على شاشة مظللة، أيقونة تقويم،
 * عنوان، سطر سؤال، سطر مساعد باهت، وزرار واحد بعرض الشيت. مفيش قفل غير الزرار.
 */
@Composable
private fun StartNewMonthDialog(
    monthName: String,
    nextMonthName: String,
    isStarting: Boolean = false,
    onStartNewMonth: () -> Unit
) {
    Dialog(
        onDismissRequest = { /* مفيش إلغاء: الطريقة الوحيدة للخروج هي الزرار */ },
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        // شيت من تحت على الشاشة المظللة، زي الديزين المعتمد.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(SurfaceWhite)
                .padding(horizontal = HazmnySpacing.lg)
                .padding(top = HazmnySpacing.lg, bottom = HazmnySpacing.md)
                .testTag("new-month-sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(HazmnyColors.OnlineLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = HazmnyColors.NavyPrimary
                )
            }
            Spacer(Modifier.height(10.dp))
            // ١) العنوان: الشهر اللي خلص.
            Text(
                text = "خلص شهر $monthName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.NavyPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            // ٢) سطر دافي تحت العنوان مباشرة.
            Text(
                text = "تعيش وتصرف",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HazmnyColors.NavyPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            // ٣) السؤال.
            Text(
                text = "تحب نبدأ $nextMonthName؟",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.NavyPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            // ٤) تذكير الصدقة.
            Text(
                text = "متنساش تخصص جزء للصدقة",
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            // ٥) أبهت سطر: اللي هيحصل لما يدوس.
            Text(
                text = "هيتعمل بنفس أظرف الشهر اللي فات ونفس التوزيعة",
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onStartNewMonth,
                // ضغطة واحدة بس: الزرار بيتقفل وهو بيعمل الشهر.
                enabled = !isStarting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start-new-month"),
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = HazmnyColors.NavyPrimary
                )
            ) {
                Text(
                    text = "ابدأ شهر جديد",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
            }
        }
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
    onOpenSetupStep: (Int) -> Unit = {},
    onRecordFirstExpense: () -> Unit = {},
    onAddExpense: () -> Unit = onRecordFirstExpense,
    onOpenSearch: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onDismissSetup: () -> Unit = {},
    onOpenMonthSheet: () -> Unit = {},
    onOpenCard: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenInstallments: () -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    onOpenMonthObligations: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard-list"),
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
        item { AvailableHero(state = state, locale = locale, onOpenMonthSheet = onOpenMonthSheet) }
        item { MonthPulse(state = state, locale = locale) }
        if (state.obligationsReminderVisible) {
            item {
                MonthObligationsReminder(
                    duePiastres = state.obligationsDueThisMonthPiastres,
                    paidPiastres = state.obligationsPaidThisMonthPiastres,
                    remainingPiastres = state.obligationsDueThisMonthPiastres -
                        state.obligationsPaidThisMonthPiastres,
                    onClick = onOpenMonthObligations
                )
            }
        }
        // ترتيب الديزاين المعتمد بالحرف: كارت الشهر ← نبض الشهر ← الأزرار السريعة ←
        // خلص إعداد الشهر ← الأربع كروت ← أقرب قسط ← عرض المصاريف الإضافية ← الدونات.
        item {
            QuickActions(
                onAddExpense = onAddExpense,
                onSearch = onOpenSearch,
                onBackup = onOpenBackup
            )
        }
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
        item {
            // Tagged so the inset test can scroll the two KPI cards into full view: in a
            // screenshot of the top of the list they sit half under the bar.
            Box(modifier = Modifier.testTag("dashboard-kpi-cards")) {
                SummaryCounters(
                    state = state,
                    onOpenWallets = onOpenWallets,
                    onOpenEnvelopes = onSeeAllEnvelopes,
                    onOpenInstallments = onOpenInstallments,
                    onOpenTransactions = onOpenTransactions,
                    onOpenCard = onOpenCard
                )
            }
        }
        // مفيش قسط شغال = مفيش «أقرب قسط»: الكارت الفاضي بيتشال مش بيتعرض.
        if (state.nearestInstallmentName != null) {
            item {
                NearestInstallmentCard(
                    state = state,
                    locale = locale,
                    onOpenInstallments = onOpenInstallments
                )
            }
        }
        item { ExtrasLink(amountPiastres = state.extraSpentPiastres, onClick = onOpenExtra) }
        item {
            SpendingDonut(
                state = state,
                onPeriodChange = onPeriodChange,
                onRecordExpense = onRecordFirstExpense
            )
        }
        item {
            CardStrip(
                state = state,
                onOpenCard = onOpenCard
            )
        }
        item { RecentTransactions(state = state, locale = locale) }
        item { EnvelopesHeader(onSeeAllEnvelopes = onSeeAllEnvelopes) }
        item {
            Box(modifier = Modifier.testTag("dashboard-last-card")) {
                EnvelopeTiles(
                    envelopes = state.envelopes,
                    onEnvelopeClick = onEnvelopeClick,
                    onAddEnvelope = onSeeAllEnvelopes
                )
            }
        }
    }
}

/**
 * What is actually his to spend, and where the salary went.
 *
 * He approved this shape on 23 December: one figure for المتاح للصرف, then the bar that
 * splits the salary into its four parts and the legend that names each part. The month
 * chip stays at the top of it, because it is the way into the months behind this one.
 */
@Composable
private fun AvailableHero(
    state: DashboardUiState,
    locale: Locale,
    onOpenMonthSheet: () -> Unit = {}
) {
    val shape = RoundedCornerShape(HazmnyRadii.sheet)
    val salary = state.incomePiastres.coerceAtLeast(0L)
    val available = state.remainingPiastres.coerceAtLeast(0L)
    val freePercent = if (salary > 0L) ((available * 100) / salary).toInt() else 0

    // أجزاء الراتب. الجزء اللي عدده صفر مش بيتحسب ومش بيتكتب: بعد ما كل التزام بقى جوه
    // ظرفه، «التزامات» بقى صفر في الشهور اللي كل حاجة فيها متوزّعة، والأسطورة بتقرأ
    // «أظرف + إضافي + متاح» زي ما ماجيك وصف.
    val parts = buildList {
        val envelopes = state.cashAllocatedPiastres.coerceAtLeast(0L)
        val online = state.onlineDuePiastres.coerceAtLeast(0L)
        val extra = state.extraSpentPiastres.coerceAtLeast(0L)
        if (envelopes > 0L) {
            add(
                Triple(
                    HazmnyHues.Navy.base,
                    stringResource(R.string.dashboard_legend_envelopes),
                    envelopes
                )
            )
        }
        if (online > 0L) {
            add(
                Triple(
                    HazmnyHues.Blue.base,
                    stringResource(R.string.dashboard_legend_online),
                    online
                )
            )
        }
        if (extra > 0L) {
            add(
                Triple(
                    HazmnyHues.Orange.base,
                    stringResource(R.string.dashboard_legend_extra),
                    extra
                )
            )
        }
        add(
            Triple(
                HazmnyHues.Green.base,
                stringResource(R.string.dashboard_legend_available),
                available
            )
        )
    }
    val total = parts.sumOf { it.third }.coerceAtLeast(1L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.raised, shape)
            .clip(shape)
            .background(SurfaceWhite)
            .padding(horizontal = HazmnySpacing.lg, vertical = HazmnySpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The month is a chip, not a label: it opens the months behind this one.
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(HazmnyColors.AppBackground)
                    .clickable(onClickLabel = "الشهر") { onOpenMonthSheet() }
                    .padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                    .testTag("month-chip"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = HazmnyColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = com.majek.hazmny.ui.format.formatMonthYear(state.month, state.year, locale),
                    color = HazmnyColors.TextSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.dashboard_available_label),
                color = HazmnyColors.TextSecondary,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.height(HazmnySpacing.sm))
        Row(verticalAlignment = Alignment.Bottom) {
            MoneyText(
                text = formatPiastres(available),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.currency_egp),
                color = HazmnyColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Text(
            text = stringResource(
                R.string.dashboard_available_caption,
                formatPiastres(salary),
                freePercent.toString()
            ),
            color = HazmnyColors.TextSecondary,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(2.dp))
        // سطر الفترة: الشهر دورة من يوم القبض للي قبله، فالسطر بيقول الأيام اللي بيغطيها.
        // حلّ محل سطر «يوم القبض · متبقي الشهر» لأنه كان بيكرّر الرقم الكبير فوقه.
        val periodStart = state.periodStart
        val periodEnd = state.periodEnd
        if (periodStart != null && periodEnd != null) {
            Text(
                text = stringResource(
                    R.string.dashboard_period_line,
                    formatDayMonth(periodStart, locale),
                    formatDayMonth(periodEnd, locale)
                ),
                color = HazmnyColors.TextSecondary,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.testTag("period-line")
            )
        }
        // Where the month stands, in two chips: the day of the cycle and the days left to
        // the next payday. Both come from the same window the bar is drawn from.
        if (state.dayOfPeriod > 0 && state.periodLengthDays > 0) {
            Spacer(Modifier.height(HazmnySpacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
                PeriodChip(
                    text = stringResource(
                        R.string.dashboard_day_of_period,
                        formatNumber(state.dayOfPeriod),
                        formatNumber(state.periodLengthDays)
                    ),
                    tint = HazmnyHues.Navy.tint,
                    textColor = HazmnyHues.Navy.deep,
                    tag = "period-day-chip"
                )
                if (state.daysToPayday >= 0) {
                    PeriodChip(
                        text = if (state.daysToPayday == 0) {
                            stringResource(R.string.dashboard_payday_today)
                        } else {
                            stringResource(
                                R.string.dashboard_days_to_payday,
                                formatNumber(state.daysToPayday)
                            )
                        },
                        tint = HazmnyHues.Amber.tint,
                        textColor = HazmnyHues.Amber.deep,
                        tag = "period-payday-chip"
                    )
                }
            }
        }
        Spacer(Modifier.height(HazmnySpacing.sm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(HazmnyColors.AppBackground)
                .testTag("available-bar")
        ) {
            parts.forEach { part ->
                if (part.third > 0L) {
                    Box(
                        modifier = Modifier
                            .weight(part.third.toFloat() / total.toFloat())
                            .fillMaxHeight()
                            .background(part.first)
                    )
                }
            }
        }
        Spacer(Modifier.height(HazmnySpacing.sm))
        // Two to a line: four labels on one line ellipsized on a 360dp phone.
        parts.chunked(2).forEach { rowParts ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.md)
            ) {
                rowParts.forEach { part ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(part.first)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${part.second} ${formatPiastres(part.third)}",
                            color = HazmnyColors.TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

/**
 * The ring's window as one segmented control: this month, three months, six months.
 * One control, one row, so the choice reads as a mode of the same chart.
 */
/** One small pill of the month's own arithmetic: the day it is, or the days left to payday. */

/**
 * نبض الشهر: three figures that say how the month is going rather than how big it is —
 * what left today, what an average day has cost, and how many days are left in it.
 */
@Composable
private fun MonthPulse(state: DashboardUiState, locale: Locale) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    // اللي خرج الشهر كله: السطر الصغير تحت «متوسط اليوم» بيقول المتوسط محسوب من كام.
    val monthSpent = state.cashSpentPiastres + state.extraSpentPiastres + state.onlinePaidPiastres
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceWhite)
            .padding(horizontal = HazmnySpacing.md, vertical = HazmnySpacing.sm)
            .testTag("month-pulse")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.dashboard_pulse_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            // «آخر تحديث 2:20 ص»: السطر بيقول إمتى الداتا اتقرأت، مش كلمة من غير وقت.
            val updatedAt = state.lastUpdatedAt
            Text(
                text = if (updatedAt == null) {
                    stringResource(R.string.dashboard_pulse_updated)
                } else {
                    stringResource(
                        R.string.dashboard_pulse_updated_at,
                        formatClock(updatedAt, locale)
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(Modifier.height(HazmnySpacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulseStat(
                label = stringResource(R.string.dashboard_pulse_today),
                value = formatPiastres(state.todaySpentPiastres),
                // عدد الحركات بيتصرّف: «حركة واحدة»، «حركتين»، «٥ حركات».
                caption = pluralStringResource(
                    R.plurals.dashboard_pulse_today_count,
                    state.todayCount,
                    formatNumber(state.todayCount)
                ),
                tag = "pulse-today",
                modifier = Modifier.weight(1f)
            )
            PulseDivider()
            PulseStat(
                label = stringResource(R.string.dashboard_pulse_average),
                value = formatPiastres(state.averagePerDayPiastres),
                caption = stringResource(
                    R.string.dashboard_pulse_average_from,
                    formatPiastres(monthSpent)
                ),
                tag = "pulse-average",
                modifier = Modifier.weight(1f)
            )
            PulseDivider()
            PulseStat(
                label = stringResource(R.string.dashboard_pulse_top),
                value = if (state.todayCount == 0) "—" else formatPiastres(state.topTodayPiastres),
                caption = state.topTodayName.ifBlank {
                    stringResource(R.string.dashboard_pulse_top_empty)
                },
                tag = "pulse-top",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** الفاصل الرأسي بين أرقام الكارت: خط رفيع، مش مسافة. */
@Composable
private fun PulseDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(HazmnyColors.AppBackground)
    )
}

@Composable
private fun PulseStat(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
    caption: String? = null
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        Spacer(Modifier.height(2.dp))
        MoneyText(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier.testTag(tag)
        )
        if (!caption.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * التلات أزرار السريعة تحت «نبض الشهر»: إضافة مصروف، بحث، نسخة احتياطية.
 * تلات كروت بنفس العرض، كل واحد بأيقونة على تينت هويته والاسم تحتها.
 */
@Composable
private fun QuickActions(
    onAddExpense: () -> Unit,
    onSearch: () -> Unit,
    onBackup: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
        QuickAction(
            label = stringResource(R.string.dashboard_quick_add),
            icon = Icons.Rounded.Add,
            hue = HazmnyHues.Blue,
            tag = "quick-add",
            onClick = onAddExpense,
            modifier = Modifier.weight(1f)
        )
        QuickAction(
            label = stringResource(R.string.dashboard_quick_search),
            icon = Icons.Rounded.Search,
            hue = HazmnyHues.Green,
            tag = "quick-search",
            onClick = onSearch,
            modifier = Modifier.weight(1f)
        )
        QuickAction(
            label = stringResource(R.string.dashboard_quick_backup),
            icon = Icons.Rounded.FileDownload,
            hue = HazmnyHues.Violet,
            tag = "quick-backup",
            onClick = onBackup,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    hue: HueFamily,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(vertical = HazmnySpacing.sm, horizontal = HazmnySpacing.xxs)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(icon = icon, color = hue.base, size = 40.dp, radius = HazmnyRadii.chip)
        Spacer(Modifier.height(HazmnySpacing.xxs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * أقرب قسط: القسط اللي بيخلص قبل الكل، وجنبه زرار «أضف قسط».
 * القسط مالوش يوم استحقاق في الموديل (عنده تاريخ نهاية بس)، فالكارت بيقول آخر قسط
 * إمتى بدل ما يخترع تاريخ مستحق.
 */
@Composable
private fun NearestInstallmentCard(
    state: DashboardUiState,
    locale: Locale,
    onOpenInstallments: () -> Unit
) {
    val name = state.nearestInstallmentName
    val lastDate = state.nearestInstallmentLastDate
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .clickable(onClick = onOpenInstallments)
            .padding(horizontal = HazmnySpacing.md, vertical = HazmnySpacing.sm)
            .testTag("nearest-installment"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(
            icon = Icons.Rounded.CalendarMonth,
            color = HazmnyHues.Violet.base,
            size = 40.dp,
            radius = HazmnyRadii.chip
        )
        Spacer(Modifier.width(HazmnySpacing.sm))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                text = stringResource(R.string.dashboard_nearest_installment),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (name == null || lastDate == null) {
                    stringResource(R.string.dashboard_nearest_installment_empty)
                } else {
                    stringResource(
                        R.string.dashboard_nearest_installment_line,
                        name,
                        formatPiastres(state.nearestInstallmentAmountPiastres),
                        stringResource(R.string.currency_egp),
                        formatMonthYear(lastDate.monthValue, lastDate.year, locale)
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.testTag("nearest-installment-line")
            )
        }
    }
}

/** «عرض المصاريف الإضافية»: الطريق لصفحة الإضافي، سطر لوحده تحت كارت أقرب قسط. */
@Composable
private fun ExtrasLink(amountPiastres: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.chip))
            .clickable(onClick = onClick)
            .padding(vertical = HazmnySpacing.xxs)
            .testTag("dashboard-extras-link"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (amountPiastres > 0L) {
                stringResource(
                    R.string.dashboard_extras_link_amount,
                    formatPiastres(amountPiastres),
                    stringResource(R.string.currency_egp)
                )
            } else {
                stringResource(R.string.dashboard_extras_link)
            },
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyHues.Orange.base
        )
    }
}

@Composable
private fun PeriodChip(text: String, tint: Color, textColor: Color, tag: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint)
            .padding(horizontal = HazmnySpacing.xs, vertical = 4.dp)
            .testTag(tag)
    )
}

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

/** Where the month's money went, envelope by envelope. */
@Composable
private fun SpendingDonut(
    state: DashboardUiState,
    onPeriodChange: (Int) -> Unit = {},
    onRecordExpense: () -> Unit = {}
) {
    // The ring's figures: this month's envelopes, or the totals over the chosen window.
    val periodRows: List<Pair<String, Long>> = if (state.periodMonths == 1) {
        state.envelopes.filter { it.spentPiastres > 0L }.map { it.name to it.spentPiastres } +
            // Money spent inside a deleted envelope keeps its place in the total, under a
            // name that is not the one he removed.
            if (state.orphanSpentPiastres > 0L) {
                listOf(
                    stringResource(R.string.dashboard_no_envelope) to state.orphanSpentPiastres
                )
            } else {
                emptyList()
            }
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
            // الشهر ده مقابل اللي فات، بنفس مجموع «المنصرف» اللي فوق.
            if (state.periodMonths == 1) {
                state.comparisonPercent?.let { percent ->
                    Spacer(Modifier.height(HazmnySpacing.xs))
                    Text(
                        text = when {
                            percent == 0 -> stringResource(R.string.dashboard_comparison_same)
                            percent < 0 -> stringResource(
                                R.string.dashboard_comparison_less,
                                "${-percent}%"
                            )
                            else -> stringResource(
                                R.string.dashboard_comparison_more,
                                "$percent%"
                            )
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (percent <= 0) HazmnyColors.EmeraldGreen else HazmnyColors.RedAlert,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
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

/**
 * كارت المشتريات: what went on the card this month, how much of its ceiling is left, and the
 * bills that are due on it. A card he has not set up says so instead of drawing a limit.
 */
@Composable
private fun CardStrip(state: DashboardUiState, onOpenCard: () -> Unit = {}) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    val limit = state.cardLimitPiastres
    // نفس رقم كارت «على الكروت» وتفاصيل الكارت: اللي عليه، مش مصروف الشهر على الكارت.
    val used = state.cardBalancePiastres
    val progress = if (limit != null && limit > 0L) {
        (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, shape)
            .clip(shape)
            .background(SurfaceWhite)
            .clickable(onClick = onOpenCard)
            .padding(HazmnySpacing.md)
            .testTag("card-strip")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.card_strip_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (limit != null) {
                    stringResource(R.string.card_strip_limit, formatPiastres(limit))
                } else {
                    stringResource(R.string.card_strip_no_limit)
                },
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(Modifier.height(HazmnySpacing.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The card itself, small: the last four digits are the only ones the app keeps.
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HazmnyStyle.AnchorGradient)
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.cardName.ifBlank { stringResource(R.string.card_strip_add) },
                    style = MaterialTheme.typography.labelSmall,
                    color = SurfaceWhite,
                    maxLines = 1
                )
                Text(
                    text = "•••• ${state.cardLastFour ?: "----"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SurfaceWhite.copy(alpha = 0.9f)
                )
            }
            Spacer(Modifier.width(HazmnySpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    MoneyText(
                        text = formatPiastres(used),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = HazmnyHues.Violet.deep
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.card_strip_used),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                }
                Text(
                    text = if (limit != null) {
                        stringResource(
                            R.string.card_strip_available,
                            formatPiastres((limit - used).coerceAtLeast(0L))
                        )
                    } else {
                        stringResource(
                            R.string.card_strip_bills,
                            formatPiastres(state.cardBillsPiastres)
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(HazmnyColors.AppBackground)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(HazmnyHues.Violet.base)
                    )
                }
                // The two figures the card's own screen shows, from the same summary: he saw
                // «مستخدم ٠» here while ١٬٤٤٠ of installments was owed there.
                if (state.cardInstallmentsMonthlyPiastres > 0L) {
                    Spacer(Modifier.height(HazmnySpacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.installments_monthly),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatPiastres(state.cardInstallmentsMonthlyPiastres),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HazmnyColors.TextPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.installments_remaining),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatPiastres(state.cardInstallmentsRemainingPiastres),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HazmnyColors.TextPrimary
                        )
                    }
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = row.envelopeName
                                    ?: stringResource(R.string.dashboard_extra_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = HazmnyColors.TextSecondary
                            )
                            // How it was paid, on the row itself: a spend with no method
                            // says nothing rather than guessing one.
                            row.paymentMethod?.let { method ->
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(paymentMethodLabel(method)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paymentMethodAccent(method),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(paymentMethodAccent(method).copy(alpha = 0.12f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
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
    onOpenWallets: () -> Unit = {},
    onOpenEnvelopes: () -> Unit = {},
    onOpenInstallments: () -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    onOpenCard: () -> Unit = {}
) {
    val spent = state.onlinePaidPiastres + state.cashSpentPiastres + state.extraSpentPiastres
    val income = state.incomePiastres.coerceAtLeast(1L)
    val allocated = state.cashAllocatedPiastres.coerceAtLeast(0L)
    val due = state.onlineDuePiastres.coerceAtLeast(0L)
    val envelopeProgress = if (allocated > 0L) {
        (state.cashSpentPiastres.toFloat() / allocated.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val cardsProgress = if (due > 0L) {
        (state.onlinePaidPiastres.toFloat() / due.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val spentProgress = (spent.toFloat() / income.toFloat()).coerceIn(0f, 1f)
    val spentPercent = (spentProgress * 100).toInt()

    // الكارت اللي مفيش فيه رقم بيتشال خالص، والشبكة بتتظبط على اللي فاضل: بعد ما كل
    // التزام بقى جوه ظرفه والأقساط خلصت، «الالتزامات» و«الأقساط» بيبقوا صفر ومش بيتعرضوا.
    val cards = buildList {
        add(
            KpiSpec(
                label = stringResource(R.string.dashboard_kpi_envelopes),
                amount = formatPiastres(state.envelopesRemainingPiastres),
                caption = stringResource(
                    R.string.dashboard_kpi_envelopes_caption,
                    formatPiastres(state.envelopesRemainingPiastres),
                    formatPiastres(allocated)
                ),
                tint = HazmnyHues.Navy.tint,
                accent = HazmnyHues.Navy.base,
                progress = envelopeProgress,
                onClick = onOpenEnvelopes,
                tag = "kpi-envelopes"
            )
        )
        // «على الكروت» = رصيد الكارت اللي عليه، نفس رقم تفاصيل الكارت — مش مستحق الأون لاين.
        if (state.cardBalancePiastres > 0L) {
            add(
                KpiSpec(
                    label = stringResource(R.string.dashboard_kpi_cards),
                    amount = formatPiastres(state.cardBalancePiastres),
                    // «التزامات» مش «أقساط»: الفاتورة الشهرية اللي على الكارت التزام وليست قسط،
                    // و«أقساط الشهر» في الستريب بيفضل عدّاد الأقساط الشغالة بس.
                    caption = "منهم مستحق الشهر ده ${formatPiastres(state.cardDueThisMonthPiastres)} · التزامات ${state.cardObligationsCount}",
                    tint = HazmnyHues.Blue.tint,
                    accent = HazmnyHues.Blue.base,
                    progress = cardsProgress,
                    onClick = onOpenCard,
                    tag = "kpi-cards"
                )
            )
        }
        if (state.installmentsCount > 0) {
            add(
                KpiSpec(
                    label = stringResource(R.string.dashboard_kpi_installments),
                    amount = formatPiastres(state.installmentsOutstandingPiastres),
                    caption = stringResource(
                        R.string.dashboard_kpi_installments_caption,
                        state.installmentsCount.toString()
                    ),
                    tint = HazmnyHues.Violet.tint,
                    accent = HazmnyHues.Violet.base,
                    onClick = onOpenInstallments,
                    tag = "kpi-installments"
                )
            )
        }
        add(
            KpiSpec(
                label = stringResource(R.string.dashboard_kpi_spend),
                amount = stringResource(
                    R.string.dashboard_kpi_spend_percent,
                    spentPercent.toString()
                ),
                caption = stringResource(
                    R.string.dashboard_kpi_spend_caption,
                    formatPiastres(spent),
                    formatPiastres(state.incomePiastres)
                ),
                tint = HazmnyHues.Orange.tint,
                accent = HazmnyHues.Orange.base,
                progress = spentProgress,
                onClick = onOpenTransactions,
                tag = "kpi-spend"
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
                pair.forEach { card ->
                    KpiCard(
                        label = card.label,
                        amount = card.amount,
                        caption = card.caption,
                        tint = card.tint,
                        accent = card.accent,
                        progress = card.progress,
                        showChevron = true,
                        onClick = card.onClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(card.tag)
                    )
                }
            }
        }
        // إجمالي اللي معاك: نفس الرقم اللي في شاشة المحافظ، وضغطة عليه بتفتحها.
        if (state.hasWallets) {
            KpiCard(
                label = stringResource(R.string.dashboard_kpi_wallets),
                amount = formatPiastres(state.walletsTotalPiastres),
                caption = stringResource(R.string.dashboard_kpi_wallets_caption),
                tint = HazmnyHues.Navy.tint,
                accent = HazmnyHues.Navy.base,
                showChevron = true,
                onClick = onOpenWallets,
                modifier = Modifier.fillMaxWidth()
            )
        }
        // مصروف إضافي بقى سطره لوحده تحت كارت «أقرب قسط» (ExtrasLink)، عشان الترتيب
        // اللي في الديزاين: الأربعة كروت، أقرب قسط، الرابط، وبعده الدونات.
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
        modifier = Modifier.testTag("dashboard-envelope-tiles"),
        horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(envelopes, key = { it.monthEnvelopeId }) { envelope ->
            // نفس شكل تبويب الأظرف على كارت الداشبورد: شريط على الحرف وكبسولة
            // بالكلمة، من نفس دالة اللون، فالتطبيق كله بيقول الحكاية بنفس الشكل.
            val alertColor = EnvelopeStatus.color(envelope.remainingPiastres, envelope.ratio)
            val showStrip = envelope.isEnabled &&
                (envelope.remainingPiastres <= 0L || envelope.ratio >= EnvelopeStatus.NEAR_LIMIT)
            val layoutDirection = LocalLayoutDirection.current
            Column(
                modifier = Modifier
                    .width(140.dp)
                    .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
                    .background(SurfaceWhite)
                    .drawBehind {
                        if (!showStrip) return@drawBehind
                        drawEnvelopeStrip(
                            color = alertColor,
                            isRtl = layoutDirection == LayoutDirection.Rtl,
                            widthPx = 4.dp.toPx()
                        )
                    }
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
                        else -> EnvelopeStatus.color(
                            envelope.remainingPiastres,
                            envelope.ratio
                        )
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
                            .background(
                                if (envelope.isEnabled) alertColor else HazmnyColors.TextSecondary
                            )
                    )
                }
                envelope.warning?.let { warning ->
                    Spacer(Modifier.height(HazmnySpacing.xxs))
                    EnvelopeStatusBadge(warning = warning, color = alertColor)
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
    // نفس قاعدة تبويب الأظرف بالظبط: الرصيد موجب وقرب النهاية برتقالي، والصفر
    // أو السالب أحمر. الرقم والشارة والشريط كلهم من الدالة الواحدة.
    val remainingColor = when {
        !envelope.isEnabled -> HazmnyColors.TextSecondary
        else -> EnvelopeStatus.color(envelope.remainingPiastres, envelope.ratio)
    }
    // The bar keeps the envelope's own colour (his answer: the warning moves off the
    // bar). Same hue the tile's icon uses, so the card is one colour, not two.
    val visuals = envelopeVisuals(envelope.name, envelope.iconKey, envelope.colorKey)
    // نفس الشكل اللي ماجيك اختاره: شريط ٤dp على حرف الكارت وكبسولة في سطر الأرقام،
    // ونفس الألوان بالظبط: أخضر، برتقالي، أحمر.
    val alertColor = EnvelopeStatus.color(envelope.remainingPiastres, envelope.ratio)
    val showStrip = envelope.isEnabled &&
        (envelope.remainingPiastres <= 0L || envelope.ratio >= EnvelopeStatus.NEAR_LIMIT)
    val layoutDirection = LocalLayoutDirection.current
    val barColor = if (envelope.isEnabled) alertColor else MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .drawBehind {
                if (!showStrip) return@drawBehind
                drawEnvelopeStrip(
                    color = alertColor,
                    isRtl = layoutDirection == LayoutDirection.Rtl,
                    widthPx = 4.dp.toPx()
                )
            }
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
                envelope.warning?.let { warning ->
                    Spacer(Modifier.weight(1f))
                    EnvelopeStatusBadge(warning = warning, color = alertColor)
                }
            }
        }
    }
}

/** PROJECT.md §8: under 70% green, 70-90% amber, 90% and over red. Figures only, not the bar. */
private fun progressColor(progress: Float, isEnabled: Boolean) = when {
    !isEnabled -> HazmnyColors.TextSecondary
    progress >= 1f -> RedAlert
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
    // المعاينة فيها أقساط شغالة: الشكل المعتمد أربع كروت، والكارت اللي ملهوش رقم
    // بيتشال. فالرقم هنا مش صفر عشان المعاينة تفضل على الشكل المعتمد.
    installmentsOutstandingPiastres = 170_000L,
    installmentsCount = 2,
    cardObligationsCount = 2,
    cardBalancePiastres = 86_000L,
    cardDueThisMonthPiastres = 46_000L,
    obligationsDueThisMonthPiastres = 156_000L,
    obligationsPaidThisMonthPiastres = 60_000L,
    obligationsCount = 9,
    obligationsPaidCount = 4,
    obligationsReminderVisible = true,
    cashAllocatedPiastres = PreviewMonth.cashAllocatedPiastres,
    cashSpentPiastres = PreviewMonth.envelopeSpentPiastres,
    extraSpentPiastres = PreviewMonth.extrasPiastres,
    remainingPiastres = PreviewMonth.remainingPiastres,
    // نبض الشهر في المعاينة: نفس أرقام الشهر، مش أصفار جانب رقم كبير.
    todaySpentPiastres = PreviewMonth.todaySpentPiastres,
    todayCount = PreviewMonth.todayEntries.size,
    topTodayPiastres = PreviewMonth.topTodayEntry?.amountPiastres ?: 0L,
    topTodayName = PreviewMonth.topTodayEntry?.description.orEmpty(),
    // المتوسط في المعاينة من نفس مجموع الشهر اللي تحتيه مكتوب، مش من رقم تاني.
    averagePerDayPiastres = (
        PreviewMonth.envelopeSpentPiastres + PreviewMonth.extrasPiastres + PreviewMonth.onlinePaidPiastres
        ) / PreviewMonth.dayOfPeriod.coerceAtLeast(1),
    periodStart = PreviewMonth.periodStart,
    periodEnd = PreviewMonth.periodEnd,
    dayOfPeriod = PreviewMonth.dayOfPeriod,
    periodLengthDays = PreviewMonth.periodLengthDays,
    // «فاضل كام يوم للقبض» = الأيام اللي لسه، مش طول الشهر: يوم ١ من ٣١ معناها فاضل ٣٠.
    daysToPayday = java.time.temporal.ChronoUnit.DAYS
        .between(PreviewMonth.today, PreviewMonth.periodEnd).toInt().coerceAtLeast(0),
    lastUpdatedAt = java.time.LocalTime.of(14, 20),
    // إعداد الشهر من نفس أرقامه: كل خطوة بتتحقق من الصفوف اللي في PreviewMonth.
    // الشهر ده مكتمل، فالكارت مش بيظهر خالص.
    setup = SetupChecklistUi(
        salaryDone = PreviewMonth.incomePiastres > 0L,
        envelopesDone = PreviewMonth.cashAllocatedPiastres > 0L,
        obligationsDone = PreviewMonth.onlinePaidPiastres > 0L,
        installmentsDone = PreviewMonth.entries.any { it.envelopeName == "ظرف الأقساط" },
        firstExpenseDone = PreviewMonth.entries.isNotEmpty()
    ),
    // كارت المحافظ في المعاينة: نفس الرقم اللي شاشة المحافظ بتعرضه (10,450).
    walletsTotalPiastres = 1_045_000L,
    hasWallets = true,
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

/** One figure on the four-card grid: what it says and where it goes. */
private data class KpiSpec(
    val label: String,
    val amount: String,
    val caption: String,
    val tint: androidx.compose.ui.graphics.Color,
    val accent: androidx.compose.ui.graphics.Color,
    val progress: Float = 0f,
    val onClick: () -> Unit,
    val tag: String
)


/**
 * تذكير التزامات الشهر: كارت مضغوط على الرئيسية، ٣ سطور بس — العنوان، والمستحق، وشريط
 * التقدّم. أي ضغطة عليه تفتح صفحة «التزامات الشهر».
 */
@Composable
private fun MonthObligationsReminder(
    duePiastres: Long,
    paidPiastres: Long,
    remainingPiastres: Long,
    onClick: () -> Unit
) {
    val progress = if (duePiastres > 0L) {
        (paidPiastres.toFloat() / duePiastres).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(HazmnySpacing.md)
            .testTag("month-obligations-reminder"),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "تذكير التزامات الشهر",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "‹",
                style = MaterialTheme.typography.titleMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        Text(
            text = "مستحق الشهر ده ${formatPiastres(remainingPiastres)} من ${formatPiastres(duePiastres)}",
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier.testTag("month-obligations-reminder-due")
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(HazmnyColors.BarSurface)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(HazmnyColors.NavyPrimary)
            )
        }
    }
}
