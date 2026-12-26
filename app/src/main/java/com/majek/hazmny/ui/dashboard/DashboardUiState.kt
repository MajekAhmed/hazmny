package com.majek.hazmny.ui.dashboard

import com.majek.hazmny.ui.model.EnvelopeWarning
import com.majek.hazmny.ui.style.EnvelopeStatus

/**
 * Everything the dashboard draws, already reduced to display values.
 * The screen stays stateless so it can be rendered off-device (see
 * DashboardScreenshotTest) and previewed without a database.
 */
data class DashboardUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** Type, message, stack top, device and Android version of whatever failed. */
    val errorDetail: String? = null,
    val hasMonth: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    /** What came into the month: the sum of its income sources, not the salary alone. */
    val incomePiastres: Long = 0L,
    val payday: Int = 25,
    val onlineDuePiastres: Long = 0L,
    val onlinePaidPiastres: Long = 0L,
    val cashAllocatedPiastres: Long = 0L,
    val cashSpentPiastres: Long = 0L,
    val remainingPiastres: Long = 0L,
    val extraSpentPiastres: Long = 0L,
    /**
     * How this month's spending compares with the month before, in percent. Null when there
     * is no previous month, or when it spent nothing to compare against.
     */
    val comparisonPercent: Int? = null,
    val envelopes: List<EnvelopeBalanceUi> = emptyList(),
    /**
     * Spending that belongs to an envelope he deleted. It is not a row in [envelopes] - a
     * deleted envelope is gone from every list - but the money is still spent, so the ring
     * counts it under «بدون ظرف» and its total matches المنصرف.
     */
    val orphanSpentPiastres: Long = 0L,

    /** رصيد الكارت اللي عليه — نفس رقم شاشة تفاصيل الكارت، مش رقم تاني. */
    val cardBalancePiastres: Long = 0L,

    /** مستحق الشهر ده من التزامات الكارت، اللي بيتكتب تحت الرصيد. */
    val cardDueThisMonthPiastres: Long = 0L,

    /**
     * عدد الالتزامات اللي على الكارت: أقساط شغالة وفواتير شهرية، من غير تفريق —
     * عشان الكابشن مايقولش «أقساط» على فاتورة، و«أقساط الشهر» في الستريب تفضل للأقساط بس.
     */
    val cardObligationsCount: Int = 0,

    /** التزامات الشهر: مستحق، مدفوع، وعددهم — نفس حساب صفحة «التزامات الشهر». */
    val obligationsDueThisMonthPiastres: Long = 0L,
    val obligationsPaidThisMonthPiastres: Long = 0L,
    val obligationsCount: Int = 0,
    val obligationsPaidCount: Int = 0,

    /** كارت تذكير أول الشهر: بيظهر أول ٧ أيام، وبيفضل طول ما فيه التزام متعلمش. */
    val obligationsReminderVisible: Boolean = false,

    /** What is still owed on installments, and how many of them are running. */
    val installmentsOutstandingPiastres: Long = 0L,
    /** إجمالي اللي معاه في المحافظ: كاش + بنك − اللي على الكارت. */
    val walletsTotalPiastres: Long = 0L,
    /** مفيش محافظ متسجلة لسه، فالكارت مايظهرش برقم صفر مضلل. */
    val hasWallets: Boolean = false,
    val installmentsCount: Int = 0,
    /**
     * أقرب قسط: the installment that finishes soonest. An installment carries an end date and
     * no due day, so «أقرب» means the nearest end - the next one that will stop.
     * Null when nothing is running, which is the card's empty state.
     */
    val nearestInstallmentName: String? = null,
    val nearestInstallmentAmountPiastres: Long = 0L,
    val nearestInstallmentLastDate: java.time.LocalDate? = null,

    /** What went on the cards this month, and the bills due on them. */
    val cardSpentPiastres: Long = 0L,
    val cardBillsPiastres: Long = 0L,
    /**
     * The two figures the card's own screen shows: what the installments take every month and
     * what is left of them all. Same source, so the strip and the screen cannot disagree.
     */
    val cardInstallmentsMonthlyPiastres: Long = 0L,
    val cardInstallmentsRemainingPiastres: Long = 0L,
    /** His card, when he has set one up. Nothing is shown as a ceiling until he does. */
    val cardName: String = "",
    val cardLastFour: String? = null,
    val cardLimitPiastres: Long? = null,
    /** The month's newest spends, envelope spends and extra expenses together. */
    val recent: List<RecentActivityUi> = emptyList(),
    /**
     * What is left across every envelope this month, the figure he asked for
     * first. Derived from [envelopes] by default so a caller cannot hand the
     * screen a total that disagrees with the rows under it.
     */
    val envelopesRemainingPiastres: Long =
        envelopes.sumOf { it.remainingPiastres },
    /** The window the ring covers: 1, 3 or 6 months, ending with the month on screen. */
    val periodMonths: Int = 1,
    /**
     * Spending per envelope over [periodMonths]. Empty when the period is the month
     * itself, where [envelopes] already holds the figures.
     */
    val periodSpending: List<PeriodSpendUi> = emptyList(),

    /** The setup checklist under the salary card, in whichever of its states it is in. */
    val setup: SetupChecklistUi = SetupChecklistUi(),

    /**
     * The banner above the salary card: only after the payday has gone by, and only while the
     * next month has not been started yet.
     */
    val paydayBannerVisible: Boolean = false,

    /** جاري إنشاء الشهر الجديد: الزرار بيتقفل لحد ما يخلص، فمفيش ضغطتين. */
    val isStartingMonth: Boolean = false,
    val daysSincePayday: Int = 0,
    /** The days the month on screen covers: payday to the day before the next one. */
    val periodStart: java.time.LocalDate? = null,
    val periodEnd: java.time.LocalDate? = null,
    /**
     * Where today sits inside that window: day 3 of 31, say. Zero when today is outside it,
     * which is also when the two chips under the amount stay away.
     */
    val dayOfPeriod: Int = 0,
    val periodLengthDays: Int = 0,
    /** Days left until the next payday; -1 when the month has no window on screen. */
    val daysToPayday: Int = -1,
    /**
     * نبض الشهر، بالأرقام اللي الديزاين المعتمد بيرسمها: اللي خرج النهارده وعدد حركاته،
     * ومتوسط اليوم، وأكبر حركة في اليوم واسمها.
     */
    val todaySpentPiastres: Long = 0L,
    val todayCount: Int = 0,
    val averagePerDayPiastres: Long = 0L,
    val topTodayPiastres: Long = 0L,
    val topTodayName: String = "",
    /** وقت آخر قراءة للداتا: «آخر تحديث 2:20 ص» في راس الكارت. */
    val lastUpdatedAt: java.time.LocalTime? = null,
    val nextMonth: Int = 1,
    val nextYear: Int = 2026,

    /** The months behind this one, newest first, for the month sheet. */
    val closedMonths: List<ClosedMonthUi> = emptyList()
)

/**
 * The five things that make a month complete. Four are the onboarding steps and the fifth is the
 * first expense, which is the only one the app cannot do for him.
 */
data class SetupChecklistUi(
    val salaryDone: Boolean = false,
    val envelopesDone: Boolean = false,
    val obligationsDone: Boolean = false,
    val installmentsDone: Boolean = false,
    /**
     * الأقساط خطوة بس لما فيه قسط شغال. مفيش أقساط شغالة = مفيش حاجة تتضاف، فالخطوة
     * مش موجودة أصلًا بدل ما تفضل ناقصة للأبد والكارت يقف على «٤ من ٥».
     */
    val installmentsApplicable: Boolean = true,
    val firstExpenseDone: Boolean = false,
    val dismissed: Boolean = false
) {
    val doneCount: Int
        get() = listOfNotNull(
            salaryDone,
            envelopesDone,
            obligationsDone,
            if (installmentsApplicable) installmentsDone else null,
            firstExpenseDone
        ).count { it }

    val total: Int get() = if (installmentsApplicable) 5 else 4

    val allDone: Boolean get() = doneCount == total

    /** The card is only worth its space while something is left to do and he has not closed it. */
    val visible: Boolean get() = !dismissed
}

/** One closed month as the month sheet lists it. */
data class ClosedMonthUi(
    val id: Long,
    val month: Int,
    val year: Int,
    /** The days this month actually covered, shown small under its name. */
    val periodStart: java.time.LocalDate,
    val periodEnd: java.time.LocalDate
)

/** One envelope's total spend over the ring's period. */
data class PeriodSpendUi(
    val name: String,
    val spentPiastres: Long
)

/** One envelope row: allocated, spent and what is left, in piastres. */
data class EnvelopeBalanceUi(
    val monthEnvelopeId: Long,
    val name: String,
    val allocatedPiastres: Long,
    val spentPiastres: Long,
    /** تسوية moves the balance without counting as spending. */
    val adjustmentPiastres: Long = 0L,
    /** His chosen icon and colour, if he set any; null means the initial and a stable tint. */
    val iconKey: String? = null,
    val colorKey: String? = null,
    /** What the same envelope spent last month; null when there is no month to compare. */
    val previousSpentPiastres: Long? = null
) {
    val remainingPiastres: Long
        get() = allocatedPiastres - spentPiastres - adjustmentPiastres

    /** More (+) or less (-) than last month, in piastres; null when nothing to compare. */
    val spendDeltaPiastres: Long?
        get() = previousSpentPiastres?.let { spentPiastres - it }

    /** Same thresholds as the bar and the pill: one rule for the whole app. */
    val warning: EnvelopeWarning?
        get() = if (!isEnabled) null else EnvelopeStatus.warning(remainingPiastres, ratio)

    /** Unclamped share spent, so «غطّى» and «عدّى» are different states. */
    val ratio: Float
        get() = if (allocatedPiastres <= 0L) 0f
        else (spentPiastres + adjustmentPiastres).toFloat() / allocatedPiastres.toFloat()

    /** 0f..1f, clamped, for the progress bar. */
    val progress: Float
        get() = if (allocatedPiastres <= 0L) 0f
        else ((spentPiastres + adjustmentPiastres).toFloat() / allocatedPiastres.toFloat())
            .coerceIn(0f, 1f)

    /** PROJECT.md §8: an envelope with a zero allocation is shown as not enabled. */
    val isEnabled: Boolean get() = allocatedPiastres > 0L
}

/** One row under آخر الحركات: what was spent, where, and when. */
data class RecentActivityUi(
    val description: String,
    /** The envelope's name, or null when it was an extra expense. */
    val envelopeName: String?,
    val date: java.time.LocalDate,
    val amountPiastres: Long,
    val isExtra: Boolean,
    /** How it was paid, when he said; null draws no chip at all. */
    val paymentMethod: String? = null
)
