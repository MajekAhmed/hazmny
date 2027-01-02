package com.majek.hazmny.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.WalletMath
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Loads the current month summary and the envelope balances for the dashboard.
 * All business logic stays in [HazmnyRepository] (AGENTS.md §4); this class only
 * maps repository results to display state.
 */
class DashboardViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())

    /** The window the ring shows: 1, 3 or 6 months. */
    private val periodMonths = MutableStateFlow(1)
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun setPeriod(months: Int) {
        if (months == periodMonths.value) return
        periodMonths.value = months
        refresh()
    }

    fun refresh() = load(showLoading = true)

    /**
     * بيفتح الشهر اللي بعد المفتوح: نفس الأظرف ونفس التوزيعة بالظبط، ومعاملاته صفر —
     * مفيش حركات ولا مدفوعات بتتنقل. الشهر مابيتعملش غير لما هو يدوس.
     */
    private var startingMonth = false

    fun startNextMonth() {
        // ضغطتين ورا بعض كانوا بيعملوا شهرين (واحد ورا التاني) ويقفزوا شهر.
        if (startingMonth) return
        startingMonth = true
        _state.value = _state.value.copy(isStartingMonth = true)
        viewModelScope.launch {
            try {
                val month = repository.getLatestMonth() ?: return@launch
                // الشهر اللي النهارده جواه، مش «اللي على الشاشة + ١».
                val current = PaydayCalendar.periodContaining(LocalDate.now(), month.salaryDay)
                val currentMonth = repository.getMonthByMonthYear(current.monthValue, current.year)
                val target = when {
                    // مفيش شهر للنهارده: يتعمل هو.
                    currentMonth == null -> current
                    // موجود ومفتوح: مفيش حاجة تتعمل — ده اللي بيمنع شهر زيادة بضغطتين.
                    !currentMonth.isClosed -> return@launch
                    // موجود بس مقفول (قفل الشهر بدري): اللي بعده هو المطلوب.
                    else -> java.time.YearMonth.of(current.year, current.monthValue).plusMonths(1)
                }
                if (repository.getMonthByMonthYear(target.monthValue, target.year) == null) {
                    repository.createMonth(
                        year = target.year,
                        month = target.monthValue,
                        salaryPiastres = month.salaryAmount,
                        payday = month.salaryDay,
                        copyFromPrevious = true
                    )
                }
                load(showLoading = false)
            } finally {
                startingMonth = false
                _state.value = _state.value.copy(isStartingMonth = false)
            }
        }
    }

    /**
     * Re-reads everything without putting the screen back into its loading state.
     *
     * The dashboard is a tab: coming back to it reuses the same ViewModel, so a month that
     * was created while it was off screen would never appear. This is the reload for that,
     * and it keeps the numbers that are already there on screen while it runs.
     */
    fun refreshSilently() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = showLoading, hasError = false)
            _state.value = try {
                buildState()
            } catch (error: Exception) {
                // Never a bare «حدث خطأ»: the reason travels with the state.
                _state.value.copy(
                    isLoading = false,
                    hasError = true,
                    errorDetail = CrashLog.describe(error)
                )
            }
        }
    }

    private suspend fun buildState(): DashboardUiState {
        // الشهر اللي فترته فيها النهارده، مش «الأحدث»: شهر اتعمل بالغلط في المستقبل مايحجبش
        // الشهر اللي هو عايش فيه. لو مفيش، بنرجع للأحدث زي الأول.
        val month = repository.getCurrentMonth()
            ?: return DashboardUiState(isLoading = false, hasMonth = false)

        val summary = repository.getMonthSummary(month.id)
        val balances = repository.getEnvelopeBalances(month.id)
        // The same comparison الأظرف shows, so a tile and the envelope's own card can
        // never disagree about last month.
        val previousSpend = repository.getPreviousEnvelopeSpend(month.id)?.spentByEnvelope
        // The comparison line under the ring: this month against the one before, same sum
        // the المصروف figure uses.
        val previousMonth = repository.getPreviousMonth(month.id)
        val previousSpentTotal = previousMonth?.let { repository.getMonthSpentTotal(it.id) }
        val comparison = MonthComparison.percentChange(
            current = summary.cashSpent + summary.extraSpent + summary.onlinePaid,
            previous = previousSpentTotal
        )
        // اليوم مرة واحدة: نبض الشهر والحسابات اللي تحت كلهم بيقروا منه.
        val today = LocalDate.now()
        val recent = repository.getRecentActivity(month.id)
        // حركات النهارده كلها: القايمة اللي تحت بتاخد آخر ٦، والكارت محتاج اليوم كله.
        val todayRows = repository.getRecentActivity(month.id, limit = 200)
            .filter { it.date == today }
        val installments = repository.getInstallmentsOutstanding()
        // نفس الصفوف اللي الخطوة الرابعة بتقراها، عشان كارت «أقرب قسط» مايخالفش الشاشة.
        val installmentRows = repository.getInstallments()
        // نفس الحساب اللي شاشة المحافظ بتقراه: مصدر واحد، فالكارت والرقم مايختلفوش.
        val wallets = repository.walletBalances()
        val walletsTotal = WalletMath.total(wallets)
        // One source for the card: the strip and the card's own screen read the same summary.
        val cardSummary = repository.getCardSummary(month.id)
        val card = cardSummary.card
        val cardSpent = cardSummary.usedThisMonthPiastres
        val cardBills = repository.getCardBills(month.id)
        // التزامات الشهر من حساب واحد: نفس اللي صفحة «التزامات الشهر» وتفاصيل الكارت بيقراه.
        val monthObligations = repository.getMonthObligations(month.id)
        // الكارت بيتحدد بوسيلة الدفع، مش بالظرف: التزام جوه ظرف وبيتدفع من الكارت بيفضل عليه.
        val cardObligationRows = monthObligations.rows.filter {
            it.paymentTool == com.majek.hazmny.data.obligations.MonthObligations.CARD
        }
        // الأقساط الشغالة = اللي لسه على الكارت ومتبقيه أكبر من صفر، مش أي التزام له تاريخ نهاية.
        val runningInstallments = monthObligations.rows.filter {
            it.remainingCount != null && it.remainingPiastres > 0L
        }
        // Only the ring needs the longer window, and only when it is longer than the month.
        val periodSpending = if (periodMonths.value == 1) emptyList() else
            repository.getEnvelopeSpendOverMonths(month.id, periodMonths.value)
                .map { PeriodSpendUi(it.name, it.spent) }

        val orphanSpent = repository.getOrphanEnvelopeSpend(month.id)
        val setup = SetupChecklistUi(
            salaryDone = month.salaryAmount > 0L,
            // من نفس الصفوف اللي الشاشة بترسمها: ظرف محذوف مايخليش الخطوة «خلصت».
            envelopesDone = balances.any { it.allocatedPiastres > 0L },
            obligationsDone = repository.getOnlineObligations().any { it.isActive },
            installmentsDone = installmentRows.isNotEmpty(),
            installmentsApplicable = installmentRows.isNotEmpty(),
            firstExpenseDone = recent.isNotEmpty()
        )

        // The next month begins the day the payday comes round again. Until that day the banner
        // stays away; after it, and while that month does not exist yet, it offers to start it.
        // أقرب قسط = اللي تاريخ نهايته أقرب. القسط مالوش يوم استحقاق في الموديل،
        // فماينفعش نقول «مستحق يوم كام»؛ بنقول آخر قسط إمتى.
        // أقرب قسط من نفس الأقساط الشغالة اللي فوق: اللي نهايته أقرب، ومش منتهي.
        // مرساة الشهر نافذة القبض، مش أول الشهر الميلادي: نفس اللي كارت المشتريات
        // وشاشة الالتزامات بيحسبوا بيها، عشان «أقرب قسط» مايخالفش الشاشة التانية.
        val periodStart = PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
        val nextStart = PaydayCalendar.startOfNext(month.year, month.month, month.salaryDay)
        val nearestInstallment = runningInstallments
            .mapNotNull { row -> row.endsOn?.let { row to it } }
            .filter { (_, end) -> !end.isBefore(periodStart.withDayOfMonth(1)) }
            .minByOrNull { (_, end) -> end }
        val periodEnd = nextStart.minusDays(1)
        val nextYearMonth = PaydayCalendar.nextMonth(month.year, month.month)
        val nextExists = repository.getMonthByMonthYear(nextYearMonth.second, nextYearMonth.first) != null
        val paydayGone = today >= nextStart
        val banner = paydayGone && !nextExists && !month.isClosed

        return DashboardUiState(
            isLoading = false,
            hasMonth = true,
            month = month.displayMonth,
            year = month.displayYear,
            periodStart = periodStart,
            periodEnd = periodEnd,
            dayOfPeriod = if (today < periodStart || today >= nextStart) 0
            else java.time.temporal.ChronoUnit.DAYS.between(periodStart, today).toInt() + 1,
            periodLengthDays = java.time.temporal.ChronoUnit.DAYS.between(periodStart, nextStart).toInt(),
            // «فاضل كام يوم للقبض» = الأيام اللي لسه في الشهر، مش المسافة ليوم القبض:
            // يوم ١ من ٣١ معناها فاضل ٣٠.
            daysToPayday = if (today < periodStart) -1
            else java.time.temporal.ChronoUnit.DAYS.between(today, periodEnd).toInt().coerceAtLeast(0),
            // نبض الشهر من حركات النهارده نفسها: نفس الصفوف اللي «آخر الحركات» بترسمها،
            // فالكارت مايقولش رقم غير اللي تحتيه في الصفحة.
            todaySpentPiastres = todayRows.sumOf { it.amountPiastres },
            todayCount = todayRows.size,
            topTodayPiastres = todayRows.maxOfOrNull { it.amountPiastres } ?: 0L,
            topTodayName = todayRows.maxByOrNull { it.amountPiastres }?.description.orEmpty(),
            lastUpdatedAt = java.time.LocalTime.now(),
            averagePerDayPiastres = if (today < periodStart) 0L else {
                val elapsed =
                    java.time.temporal.ChronoUnit.DAYS.between(periodStart, today).toInt() + 1
                val spent = summary.cashSpent + summary.extraSpent + summary.onlinePaid
                if (elapsed <= 0) 0L else spent / elapsed
            },
            incomePiastres = summary.income,
            payday = month.salaryDay,
            onlineDuePiastres = summary.onlineDue,
            onlinePaidPiastres = summary.onlinePaid,
            cashAllocatedPiastres = summary.cashAllocated,
            cashSpentPiastres = summary.cashSpent,
            remainingPiastres = summary.remaining,
            extraSpentPiastres = summary.extraSpent,
            comparisonPercent = comparison,
            envelopesRemainingPiastres = balances.sumOf {
                it.allocatedPiastres - it.spentPiastres - it.adjustmentPiastres
            },
            installmentsOutstandingPiastres = runningInstallments.sumOf { it.remainingPiastres },
            walletsTotalPiastres = walletsTotal,
            hasWallets = repository.walletCutOff() != null || wallets.any { it.piastres != 0L },
            installmentsCount = runningInstallments.size,
            nearestInstallmentName = nearestInstallment?.first?.name,
            nearestInstallmentAmountPiastres = nearestInstallment?.first?.duePiastres ?: 0L,
            nearestInstallmentLastDate = nearestInstallment?.second,
            cardBalancePiastres = cardObligationRows.sumOf {
                if (it.remainingCount != null) it.remainingPiastres else if (it.isPaid) 0L else it.duePiastres
            },
            cardDueThisMonthPiastres = cardObligationRows.filter { !it.isPaid }.sumOf { it.duePiastres },
            cardObligationsCount = cardObligationRows.size,
            obligationsDueThisMonthPiastres = monthObligations.duePiastres,
            obligationsPaidThisMonthPiastres = monthObligations.paidPiastres,
            obligationsCount = monthObligations.count,
            obligationsPaidCount = monthObligations.paidCount,
            // تذكير أول الشهر: أول ٧ أيام من الشهر، وطول ما فيه التزام لسه ما اتعلمش.
            obligationsReminderVisible = monthObligations.count > 0 &&
                monthObligations.paidCount < monthObligations.count &&
                java.time.temporal.ChronoUnit.DAYS.between(periodStart, today).toInt() in 0..6,
            cardSpentPiastres = cardSpent,
            cardBillsPiastres = cardBills,
            cardInstallmentsMonthlyPiastres = cardSummary.installmentsMonthlyPiastres,
            cardInstallmentsRemainingPiastres = cardSummary.installmentsRemainingPiastres,
            cardName = card?.name.orEmpty(),
            cardLastFour = card?.lastFour,
            cardLimitPiastres = card?.limitPiastres,
            setup = setup,
            paydayBannerVisible = banner,
            daysSincePayday = ChronoUnit.DAYS.between(nextStart, today).toInt(),
            nextMonth = PaydayCalendar.labelOf(nextYearMonth.first, nextYearMonth.second, month.salaryDay).monthValue,
            nextYear = PaydayCalendar.labelOf(nextYearMonth.first, nextYearMonth.second, month.salaryDay).year,
            closedMonths = repository.getAllMonths()
                .filter { it.isClosed }
                .sortedWith(compareByDescending<com.majek.hazmny.data.database.entities.Month> { it.year }
                    .thenByDescending { it.month })
                .take(6)
                .map {
                    ClosedMonthUi(
                        id = it.id,
                        month = it.displayMonth,
                        year = it.displayYear,
                        periodStart = PaydayCalendar.startOf(it.year, it.month, it.salaryDay),
                        periodEnd = PaydayCalendar.startOfNext(it.year, it.month, it.salaryDay).minusDays(1)
                    )
                },
            periodMonths = periodMonths.value,
            periodSpending = periodSpending,
            recent = recent.map {
                RecentActivityUi(
                    description = it.description,
                    envelopeName = it.envelopeName,
                    date = it.date,
                    amountPiastres = it.amountPiastres,
                    isExtra = it.isExtra,
                    paymentMethod = it.paymentMethod
                )
            },
            orphanSpentPiastres = orphanSpent,
            envelopes = balances.map {
                EnvelopeBalanceUi(
                    monthEnvelopeId = it.monthEnvelopeId,
                    name = it.name,
                    allocatedPiastres = it.allocatedPiastres,
                    spentPiastres = it.spentPiastres,
                    adjustmentPiastres = it.adjustmentPiastres,
                    iconKey = it.iconKey,
                    colorKey = it.colorKey,
                    previousSpentPiastres = previousSpend?.get(it.templateId)
                )
            }
        )
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository) as T
        }
    }
}
