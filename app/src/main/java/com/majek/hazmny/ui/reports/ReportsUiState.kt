package com.majek.hazmny.ui.reports

/** One month in the reports chart. */
data class MonthlySpendUi(
    val year: Int,
    val month: Int,
    /** Everything spent that month: envelope spends, extras and online bills. */
    val spentPiastres: Long
)

/** One envelope's total over the report's window. */
data class WindowSpendUi(
    val name: String,
    val spentPiastres: Long
)

/**
 * Everything التقارير draws. Every figure here is derived from [series] and
 * [byEnvelope], so the three cards, the chart and the ring cannot disagree.
 */
data class ReportsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val hasMonth: Boolean = false,
    /** 3 or 6 months. */
    val windowMonths: Int = 6,
    val series: List<MonthlySpendUi> = emptyList(),
    val byEnvelope: List<WindowSpendUi> = emptyList()
) {
    val totalPiastres: Long get() = series.sumOf { it.spentPiastres }

    /** Rounded to whole pounds: an average in piastres reads as noise on a card. */
    val averagePiastres: Long
        get() = if (series.isEmpty()) 0L else (totalPiastres / series.size / 100) * 100

    /** The month that spent the most, for the card that names it. */
    val biggest: MonthlySpendUi? get() = series.maxByOrNull { it.spentPiastres }

    val envelopeTotalPiastres: Long get() = byEnvelope.sumOf { it.spentPiastres }
}
