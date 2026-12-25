package com.majek.hazmny.ui.online

import com.majek.hazmny.ui.components.PendingUndo

/** One online obligation in one month, ready to draw. */
data class OnlineRow(
    val paymentId: Long,
    /** The obligation behind this month's row; the sheet edits that, not the payment. */
    val obligationId: Long,
    val name: String,
    val amountPiastres: Long,
    val category: String,
    val paymentTool: String,
    val isPaid: Boolean,
    /** الظرف اللي بيتخصم منه، أو null لو لسه محتاج قرار. */
    val envelopeName: String? = null
)

/**
 * فاتورة محتاجة قرار: اسمها زي بند جوه ظرف في الشهر ده، والمبلغ مختلف.
 * الرقمين مع بعض عشان السطر يقول الحقيقة كلها من غير ما يفتح حاجة.
 */
data class MergeDecisionRow(
    val obligationId: Long,
    val name: String,
    val onlineAmountPiastres: Long,
    val envelopeAmountPiastres: Long,
    val envelopeName: String
)

/** Screen 5 — الأون لاين: what is due online this month and what is already paid. */
data class OnlineUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val hasMonth: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    val isMonthClosed: Boolean = false,
    val rows: List<OnlineRow> = emptyList(),
    /** صفوف محتاجة قرار: نفس الاسم في ظرف، ومبلغ مختلف. بتظهر بس لما يكون فيه اختلاف. */
    val decisions: List<MergeDecisionRow> = emptyList(),
    /** The purchases-card entry: how many installments run and what they take a month. */
    val installmentCount: Int = 0,
    val installmentMonthlyPiastres: Long = 0,
    // The obligation sheet: closed, creating, or editing one.
    val isSheetOpen: Boolean = false,
    val editingObligationId: Long? = null,
    val nameText: String = "",
    val amountText: String = "",
    val categoryText: String = "",
    val toolText: String = "",
    val sheetError: Boolean = false,
    /** The reminder: off, or on with the exact moment he picked. */
    /** «يفكرني أول الشهر»: سويتش واحد بدل تاريخ وساعة. */
    val reminderOn: Boolean = true,
    /** الظرف اللي الالتزام بيتحمّله في الميزانية، أو null لمن غير ظرف. */
    val envelopeId: Long? = null,
    val envelopeOptions: List<Pair<Long, String>> = emptyList(),
    val reminderAtMillis: Long? = null,
    /** He picked a moment that has already gone by; the sheet says so instead of saving it. */
    val reminderPastError: Boolean = false,
    /** A just-deleted obligation that can still be put back. */
    val undo: PendingUndo? = null
) {
    val isCreatingObligation: Boolean get() = isSheetOpen && editingObligationId == null
    /** اللي لسه بره الأظرف: هو اللي بيتدفع من هنا، والباقي بيتدفع من جوه ظرفه. */
    val outsideRows: List<OnlineRow> get() = rows.filter { it.envelopeName == null }

    val totalDuePiastres: Long get() = outsideRows.sumOf { it.amountPiastres }

    val totalPaidPiastres: Long get() = outsideRows.filter { it.isPaid }.sumOf { it.amountPiastres }

    val remainingPiastres: Long get() = totalDuePiastres - totalPaidPiastres

    val paidCount: Int get() = outsideRows.count { it.isPaid }

    val progress: Float
        get() = if (totalDuePiastres <= 0L) 0f
        else (totalPaidPiastres.toFloat() / totalDuePiastres.toFloat()).coerceIn(0f, 1f)
}
