package com.majek.hazmny.ui.reports

/** One envelope over a whole year. */
data class YearEnvelopeRow(
    val name: String,
    val spentPiastres: Long
)

/**
 * The yearly report: what each envelope took across one year.
 *
 * Every figure is derived from [rows], so the year total, the biggest envelope and each
 * row's share cannot disagree with one another.
 */
data class YearReportUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val hasMonth: Boolean = false,
    val year: Int = 2026,
    /** How many months of that year the app actually holds. */
    val monthsCounted: Int = 0,
    val rows: List<YearEnvelopeRow> = emptyList()
) {
    val totalPiastres: Long get() = rows.sumOf { it.spentPiastres }

    val biggest: YearEnvelopeRow? get() = rows.maxByOrNull { it.spentPiastres }

    /** A whole-pound average over the months that exist, never a fraction on a card. */
    val monthlyAveragePiastres: Long
        get() = if (monthsCounted <= 0) 0L else (totalPiastres / monthsCounted / 100) * 100

    /** This row's share of the year, 0..1, for the bar under it. */
    fun share(row: YearEnvelopeRow): Float =
        if (totalPiastres <= 0L) 0f else (row.spentPiastres.toFloat() / totalPiastres.toFloat())
}
