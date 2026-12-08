package com.majek.hazmny.ui.extra

import com.majek.hazmny.ui.components.PendingUndo

/** One extra expense paid from what is left of the salary, with no envelope behind it. */
data class ExtraRow(
    val id: Long,
    val description: String,
    val amountPiastres: Long
)

/**
 * Screen 7 — المصاريف الإضافية. What is left of the salary after the online bills and the
 * envelopes are set aside, what has been spent out of that leftover, and what remains of it.
 */
data class ExtraUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val hasMonth: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    val isMonthClosed: Boolean = false,
    /** What the month left free before anything extra was spent. */
    val availablePiastres: Long = 0L,
    val rows: List<ExtraRow> = emptyList(),
    // The sheet: closed, creating, or editing one.
    val isSheetOpen: Boolean = false,
    val editingExtraId: Long? = null,
    val descriptionText: String = "",
    val amountText: String = "",
    val sheetError: Boolean = false,
    /** A just-deleted row that can still be put back. */
    val undo: PendingUndo? = null
) {
    val isCreating: Boolean get() = isSheetOpen && editingExtraId == null

    val spentPiastres: Long get() = rows.sumOf { it.amountPiastres }

    /** What is still free after the extra expenses. Negative means he went over it. */
    val remainingPiastres: Long get() = availablePiastres - spentPiastres

    val progress: Float
        get() = if (availablePiastres <= 0L) 0f
        else (spentPiastres.toFloat() / availablePiastres.toFloat()).coerceIn(0f, 1f)
}
