package com.majek.hazmny.ui.envelopes

import com.majek.hazmny.ui.model.EnvelopeRow
import com.majek.hazmny.ui.monthsetup.parsePiastres

/** One envelope template as the edit sheet sees it. */
data class EnvelopeTemplateUi(
    val id: Long,
    val name: String,
    val iconKey: String?,
    val colorKey: String?,
    /** ببنود or متغير, as stored on the envelope. */
    val kind: String = "items",
    val isStopped: Boolean
)

/** State of screen 3 — الأظرف. */
data class EnvelopesUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val hasMonth: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    /** The month the per-row comparison is against; null when there is no earlier month. */
    val previousMonth: Int? = null,
    val previousYear: Int? = null,
    val envelopes: List<EnvelopeRow> = emptyList(),
    val isEditMode: Boolean = false,
    val isSheetOpen: Boolean = false,
    val editingTemplateId: Long? = null,
    val nameText: String = "",
    val iconKey: String? = null,
    val colorKey: String? = null,
    /** ببنود or متغير, chosen in the sheet and changeable later. */
    val kind: String = "items",
    /** المبلغ المخصص typed in the sheet for this month, for either kind of envelope. */
    val amountText: String = "",
    /** What the envelope's بنود add up to right now, so the sheet can offer it in one tap. */
    val sheetItemTotalPiastres: Long = 0L,
    val sheetError: String? = null,
    val templates: List<EnvelopeTemplateUi> = emptyList()
) {
    /** True when the sheet is creating rather than editing. */
    val isCreating: Boolean get() = editingTemplateId == null

    val canSaveTemplate: Boolean get() = nameText.isNotBlank()

    /** The amount he typed, in piastres; zero when he left it empty. */
    val amountPiastres: Long get() = parsePiastres(amountText)

    val stoppedTemplates: List<EnvelopeTemplateUi> get() = templates.filter { it.isStopped }

    val activeTemplates: List<EnvelopeTemplateUi> get() = templates.filter { !it.isStopped }

    val totalAllocatedPiastres: Long get() = envelopes.sumOf { it.allocatedPiastres }

    val totalSpentPiastres: Long get() = envelopes.sumOf { it.spentPiastres }
}
