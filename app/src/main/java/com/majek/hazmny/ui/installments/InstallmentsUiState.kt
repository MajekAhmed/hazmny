package com.majek.hazmny.ui.installments

import com.majek.hazmny.ui.components.PendingUndo
import java.time.LocalDate

/** One installment on the purchases card, ready to draw. */
data class InstallmentRow(
    val id: Long,
    val name: String,
    val monthlyPiastres: Long,
    /** Months still to be paid, counting the current one. */
    val monthsRemaining: Int,
    /** How many months the installment runs for in total. */
    val totalMonths: Int
) {
    val paidMonths: Int get() = (totalMonths - monthsRemaining).coerceAtLeast(0)
    val progress: Float
        get() = if (totalMonths <= 0) 0f
        else (paidMonths.toFloat() / totalMonths.toFloat()).coerceIn(0f, 1f)
}

/**
 * Screen 6 — كارت المشتريات: the installments still running, what each one costs a
 * month, and how many months are left on it.
 */
data class InstallmentsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val rows: List<InstallmentRow> = emptyList(),
    // The installment sheet: closed, creating, or editing one.
    val isSheetOpen: Boolean = false,
    val editingInstallmentId: Long? = null,
    val nameText: String = "",
    val amountText: String = "",
    val monthsText: String = "",
    /** The month the installment started counting from; the end month is derived from it. */
    val startYear: Int = 0,
    val startMonth: Int = 0,
    val sheetError: Boolean = false,
    /** A just-deleted installment that can still be put back. */
    val undo: PendingUndo? = null,
    /**
     * مرساة الشهر المفتوح: أول يوم في نافذة القبض. منها بيتحسب «الشهور المتبقية» ومنها
     * بتبدأ قايمة شهر البداية في الشيت، عشان الاتنين مايختلفوش عن باقي الشاشات.
     */
    val anchor: LocalDate = LocalDate.now().withDayOfMonth(1)
) {
    val isCreating: Boolean get() = isSheetOpen && editingInstallmentId == null

    val monthlyTotalPiastres: Long get() = rows.sumOf { it.monthlyPiastres }

    /** What the rest of the installments will take before they end. */
    val remainingTotalPiastres: Long get() = rows.sumOf { it.monthlyPiastres * it.monthsRemaining }
}
