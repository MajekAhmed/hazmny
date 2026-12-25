package com.majek.hazmny.ui.envelopedetail

import com.majek.hazmny.ui.components.PendingUndo
import com.majek.hazmny.ui.envelopes.EnvelopesUiState

import java.time.LocalDate

/** One expense row inside the envelope detail screen. */
data class ExpenseRow(
    val id: Long,
    val description: String,
    val amountPiastres: Long,
    val date: LocalDate,
    /** True for تسوية: a correction of the balance, not something he bought. */
    val isAdjustment: Boolean = false
)

/** One بند inside the envelope: its own value and its own paid mark. */
data class ItemRow(
    val id: Long,
    val name: String,
    val amountPiastres: Long,
    val isPaid: Boolean
)

/**
 * بند بيتكرر كل شهر جوه الظرف: هو نفسه التزام متحوّل على الظرف.
 * [id] هو صف الشهر اللي بيتعلم مدفوع.
 */
data class RecurringRow(
    val id: Long,
    val name: String,
    val amountPiastres: Long,
    val isPaid: Boolean
)

/** State of screen 4 — تفاصيل الظرف. */
data class EnvelopeDetailUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val hasEnvelope: Boolean = false,
    val name: String = "",
    val month: Int = 1,
    val year: Int = 2026,
    /** What he typed into إعداد الشهر; ignored once the envelope has بنود. */
    val manualAllocatedPiastres: Long = 0L,
    val isMonthClosed: Boolean = false,
    /**
     * ببنود or متغير. A variable envelope has no بنود by design, so the screen leaves the
     * section out entirely rather than showing an empty one with an add button.
     */
    val kind: String = "items",
    val items: List<ItemRow> = emptyList(),
    /** بنود متكررة: فواتير متحوّلة على الظرف، بتتولد كل شهر غير مدفوعة. */
    val recurringItems: List<RecurringRow> = emptyList(),
    /** بنود الظرف ناقصة كام عن مخصصاته، والمتاح اللي ممكن يغطّي الفرق. */
    val shortfallPiastres: Long = 0L,
    val availablePiastres: Long = 0L,
    val entries: List<ExpenseRow> = emptyList(),
    // The بند sheet: closed, creating, or editing one row.
    val isItemSheetOpen: Boolean = false,
    val editingItemId: Long? = null,
    val itemNameText: String = "",
    val itemAmountText: String = "",
    val itemError: Boolean = false,
    // The expense sheet: closed, or showing one expense with its delete action.
    val isExpenseSheetOpen: Boolean = false,
    val editingExpenseId: Long? = null,
    /** A just-deleted بند or مصروف that can still be put back. */
    val undo: PendingUndo? = null,
    // تسوية: he counted what is left, and the dialog is open to take the number.
    val isReconcileOpen: Boolean = false,
    val reconcileAmountText: String = "",
    val reconcileError: Boolean = false,
    // ==================== تعديل الظرف ====================
    /** The envelope template behind this month's row: what the edit sheet writes to. */
    val templateId: Long = 0L,
    val iconKey: String? = null,
    val colorKey: String? = null,
    val isEditSheetOpen: Boolean = false,
    val editNameText: String = "",
    val editIconKey: String? = null,
    val editColorKey: String? = null,
    val editKind: String = "items",
    /** المبلغ المخصص typed in the edit sheet, for either kind of envelope. */
    val editAmountText: String = "",
    val editError: String? = null
) {
    /**
     * Newest entered date first, creation order as the tie-break. The screen
     * draws this, never the raw list, so a caller cannot hand it an unordered
     * list by mistake.
     */
    val sortedEntries: List<ExpenseRow>
        get() = entries.sortedWith(
            compareByDescending<ExpenseRow> { it.date }.thenByDescending { it.id }
        )

    val isCreatingItem: Boolean get() = isItemSheetOpen && editingItemId == null

    /** The expense the sheet is showing, if it is open on one. */
    val editingExpense: ExpenseRow?
        get() = editingExpenseId?.let { id -> entries.firstOrNull { it.id == id } }

    /** Whether this envelope works with بنود at all. */
    val showsItems: Boolean get() = kind != "variable"

    /** Sum of the بنود; 0 when the envelope has none. */
    val itemTotalPiastres: Long get() = items.sumOf { it.amountPiastres }

    /**
     * المبلغ المخصص: what he set on the month's row, for either kind of envelope. A month
     * that predates the field stores 0, so it keeps reading its بنود sum rather than
     * showing an allocation of zero.
     */
    val allocatedPiastres: Long
        get() = if (manualAllocatedPiastres > 0L) manualAllocatedPiastres else itemTotalPiastres

    /**
     * What he actually spent: the expenses plus the بنود he marked مسدد. تسوية rows are
     * corrections and are counted separately. A paid بند writes no expense row, so the
     * two lists never describe the same money twice.
     */
    val spentPiastres: Long
        get() = entries.filterNot { it.isAdjustment }.sumOf { it.amountPiastres } +
            items.filter { it.isPaid }.sumOf { it.amountPiastres }

    /** What تسوية moved in this envelope: positive took money out, negative put it back. */
    val adjustmentPiastres: Long get() = entries.filter { it.isAdjustment }.sumOf { it.amountPiastres }

    val remainingPiastres: Long get() = allocatedPiastres - spentPiastres - adjustmentPiastres

    val paidCount: Int get() = items.count { it.isPaid }

    val progress: Float
        get() = if (allocatedPiastres <= 0L) 0f
        else ((spentPiastres + adjustmentPiastres).toFloat() / allocatedPiastres.toFloat())
            .coerceIn(0f, 1f)

    /**
     * The list's own sheet state, so الأظرف and تفاصيل الظرف change an envelope through one
     * sheet: whatever can be changed on the list can be changed inside the envelope, and the
     * two can never drift apart.
     */
    val editSheetState: EnvelopesUiState
        get() = EnvelopesUiState(
            isLoading = false,
            isSheetOpen = isEditSheetOpen,
            editingTemplateId = templateId,
            nameText = editNameText,
            iconKey = editIconKey,
            colorKey = editColorKey,
            kind = editKind,
            amountText = editAmountText,
            sheetItemTotalPiastres = itemTotalPiastres,
            sheetError = editError
        )

    val canSaveEdit: Boolean get() = editNameText.isNotBlank()
}
