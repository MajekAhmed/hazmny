package com.majek.hazmny.ui.income

import com.majek.hazmny.ui.monthsetup.parsePiastres

/** One source as the income page lists it. */
data class IncomeRowUi(
    val incomeSourceId: Long,
    val name: String,
    val amountPiastres: Long,
    /** The salary row: always in the list, never renamed, never removed. */
    val isSalary: Boolean
)

/** The sheet is either adding a source or editing one that is already there. */
data class IncomeSheetState(
    val isOpen: Boolean = false,
    val editingId: Long? = null,
    val isSalaryRow: Boolean = false,
    val nameText: String = "",
    val amountText: String = "",
    val showError: Boolean = false
) {
    val amountPiastres: Long get() = parsePiastres(amountText)
    val canSave: Boolean
        get() = amountPiastres > 0L && (isSalaryRow || nameText.isNotBlank())
}

data class IncomeUiState(
    val isLoading: Boolean = true,
    val hasMonth: Boolean = false,
    val isMonthClosed: Boolean = false,
    val month: Int = 0,
    val year: Int = 0,
    val rows: List<IncomeRowUi> = emptyList(),
    val sheet: IncomeSheetState = IncomeSheetState(),
    val errorDetail: String? = null
) {
    /** The month's income: the sum of its own rows, never a figure typed elsewhere. */
    val totalPiastres: Long get() = rows.sumOf { it.amountPiastres }
}
