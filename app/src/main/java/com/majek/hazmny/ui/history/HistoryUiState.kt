package com.majek.hazmny.ui.history

/** One month in the history list. */
data class HistoryMonthRow(
    val monthId: Long,
    val month: Int,
    val year: Int,
    val salaryPiastres: Long,
    val remainingPiastres: Long,
    val onlinePaidCount: Int,
    val onlineTotalCount: Int,
    val isClosed: Boolean,
    val isCurrent: Boolean
)

/** Screen 8 — السجل: every month he has run, newest first. */
data class HistoryUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val rows: List<HistoryMonthRow> = emptyList()
)

/** One envelope as the month detail shows it: read-only, with what it was given and what it took. */
data class HistoryEnvelopeRow(
    val monthEnvelopeId: Long,
    val name: String,
    val allocatedPiastres: Long,
    val spentPiastres: Long,
    /** تسوية moves the balance without counting as spending. */
    val adjustmentPiastres: Long = 0L
) {
    val remainingPiastres: Long
        get() = allocatedPiastres - spentPiastres - adjustmentPiastres
}

/**
 * The month detail: everything the month held, read-only. A past month is history, and a
 * closed one is read-only by the owner's rule, so nothing here edits anything.
 */
data class MonthDetailUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    val salaryPiastres: Long = 0L,
    val onlineDuePiastres: Long = 0L,
    val onlinePaidPiastres: Long = 0L,
    val onlinePaidCount: Int = 0,
    val onlineTotalCount: Int = 0,
    val extraSpentPiastres: Long = 0L,
    val isClosed: Boolean = false,
    val envelopes: List<HistoryEnvelopeRow> = emptyList()
) {
    /** The block is the sum of the rows under it, by construction, not by luck. */
    val cashAllocatedPiastres: Long get() = envelopes.sumOf { it.allocatedPiastres }

    val cashSpentPiastres: Long get() = envelopes.sumOf { it.spentPiastres }

    /** Everything that left the cash side: what the envelopes took plus the extra expenses. */
    val cashTotalPiastres: Long get() = cashSpentPiastres + extraSpentPiastres

    val remainingPiastres: Long
        get() = salaryPiastres - onlineDuePiastres - cashAllocatedPiastres - extraSpentPiastres
}
