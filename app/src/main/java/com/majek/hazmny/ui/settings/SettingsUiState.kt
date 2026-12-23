package com.majek.hazmny.ui.settings

import com.majek.hazmny.ui.components.PendingUndo

/** One envelope template as الإعدادات manages it. */
data class SettingsEnvelopeRow(
    val id: Long,
    val name: String,
    val isActive: Boolean
)

/**
 * الإعدادات: the language, the envelopes themselves (add, rename, stop, reorder, delete)
 * and closing the month.
 */
data class SettingsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val envelopes: List<SettingsEnvelopeRow> = emptyList(),
    val hasMonth: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    val isMonthClosed: Boolean = false,
    /** The day he was paid on in the month he is in: it moves the month's start and its name. */
    val payday: Int = 25,
    val isPaydayOpen: Boolean = false,
    val paydayDraft: Int = 25,
    // The envelope sheet.
    val isSheetOpen: Boolean = false,
    val editingEnvelopeId: Long? = null,
    val nameText: String = "",
    val activeText: Boolean = true,
    val sheetError: Boolean = false,
    // Closing the month asks first: it is the one action here that locks a whole month.
    val isCloseConfirmOpen: Boolean = false,
    /** A just-deleted envelope that can still be put back. */
    val undo: PendingUndo? = null,
    /** One line about the last backup action: done, or why it failed. */
    val backupMessage: String? = null
) {
    val isCreating: Boolean get() = isSheetOpen && editingEnvelopeId == null
}
