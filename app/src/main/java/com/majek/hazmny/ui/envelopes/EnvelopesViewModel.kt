package com.majek.hazmny.ui.envelopes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.model.EnvelopeRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Screen 3 — الأظرف: every envelope of the current month with its balance. */
class EnvelopesViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(EnvelopesUiState())
    val state: StateFlow<EnvelopesUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = load(showSpinner = true)

    /** The same read without the spinner: used when he comes back to a screen already drawn. */
    fun refreshSilently() = load(showSpinner = false)

    private fun load(showSpinner: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = showSpinner && _state.value.envelopes.isEmpty(),
                hasError = false
            )
            _state.value = try {
                val month = repository.getLatestMonth()
                if (month == null) {
                    EnvelopesUiState(isLoading = false, hasMonth = false)
                } else {
                    // An envelope made before this build could exist as a template with no row
                    // in the month, which is exactly what «مبقدرش أضيف أظرف» was: repair it
                    // before drawing, so the list and the month agree.
                    repository.joinMissingEnvelopesIntoLatestMonth()
                    // Last month, for the "up or down" line on each row. Null when there is
                    // no earlier month, so no row claims a comparison it cannot make.
                    val previous = repository.getPreviousEnvelopeSpend(month.id)
                    EnvelopesUiState(
                        isLoading = false,
                        hasMonth = true,
                        month = month.displayMonth,
                        year = month.displayYear,
                        previousMonth = previous?.month,
                        previousYear = previous?.year,
                        // A deleted envelope is deleted: the month row survives (the money
                        // it held is history) but the card has no business on the tab. Its
                        // restore lives in الإعدادات, next to the other stopped envelopes.
                        // Without this filter حذف الظرف looked like it did nothing at all.
                        envelopes = repository.getEnvelopeBalances(month.id)
                            .filterNot { it.isStopped }
                            .map { row ->
                            EnvelopeRow(
                                monthEnvelopeId = row.monthEnvelopeId,
                                name = row.name,
                                allocatedPiastres = row.allocatedPiastres,
                                spentPiastres = row.spentPiastres,
                                adjustmentPiastres = row.adjustmentPiastres,
                                isStopped = row.isStopped,
                                templateId = row.templateId,
                                iconKey = row.iconKey,
                                colorKey = row.colorKey,
                                previousSpentPiastres =
                                    previous?.spentByEnvelope?.get(row.templateId)
                            )
                        }
                    )
                }
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    // ==================== تعديل الأظرف ====================

    fun toggleEditMode() {
        val next = !_state.value.isEditMode
        _state.value = _state.value.copy(isEditMode = next, isSheetOpen = false)
        if (next) loadTemplates()
    }

    private fun loadTemplates() {
        viewModelScope.launch {
            val templates = repository.getAllEnvelopeTemplates().map {
                EnvelopeTemplateUi(
                    id = it.id,
                    name = it.name,
                    iconKey = it.icon,
                    colorKey = it.color,
                    kind = it.kind,
                    isStopped = it.deletedAt != null
                )
            }
            _state.value = _state.value.copy(templates = templates)
        }
    }

    fun openAddSheet() {
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingTemplateId = null,
            nameText = "",
            iconKey = null,
            colorKey = null,
            kind = Envelope.KIND_ITEMS,
            amountText = "",
            sheetItemTotalPiastres = 0L,
            sheetError = null
        )
    }

    fun openEditSheet(templateId: Long) {
        val template = _state.value.templates.firstOrNull { it.id == templateId } ?: return
        // The amount this sheet can change is this month's, so it comes from this month's
        // row rather than from the template.
        val row = _state.value.envelopes.firstOrNull { it.templateId == templateId }
        val currentAmount = row?.allocatedPiastres ?: 0L
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingTemplateId = templateId,
            nameText = template.name,
            iconKey = template.iconKey,
            colorKey = template.colorKey,
            kind = template.kind,
            amountText = if (currentAmount > 0L) formatPiastres(currentAmount) else "",
            // Offered as a one-tap fill under the field, never written on its own.
            sheetItemTotalPiastres = row?.itemTotalPiastres ?: 0L,
            sheetError = null
        )
    }

    fun onNameChange(text: String) {
        _state.value = _state.value.copy(nameText = text.take(30), sheetError = null)
    }

    fun onIconSelect(key: String?) {
        _state.value = _state.value.copy(iconKey = key)
    }

    fun onColorSelect(key: String?) {
        _state.value = _state.value.copy(colorKey = key)
    }

    /** ببنود or متغير. Changing it on an existing envelope is guarded by the repository. */
    fun onKindSelect(kind: String) {
        _state.value = _state.value.copy(kind = kind, sheetError = null)
    }

    fun onAmountChange(text: String) {
        _state.value = _state.value.copy(amountText = text, sheetError = null)
    }

    /** The بنود total as the amount, in one tap. He can still type over it. */
    fun useItemSum() {
        val total = _state.value.sheetItemTotalPiastres
        if (total <= 0L) return
        _state.value = _state.value.copy(amountText = formatPiastres(total), sheetError = null)
    }

    fun dismissSheet() {
        _state.value = _state.value.copy(isSheetOpen = false, sheetError = null)
    }

    fun saveTemplate() {
        val current = _state.value
        if (!current.canSaveTemplate) return
        viewModelScope.launch {
            try {
                val templateId = if (current.editingTemplateId == null) {
                    repository.createEnvelope(
                        name = current.nameText,
                        icon = current.iconKey,
                        color = current.colorKey,
                        kind = current.kind
                    )
                } else {
                    val id = current.editingTemplateId
                    repository.updateEnvelope(
                        id = id,
                        name = current.nameText,
                        icon = current.iconKey,
                        color = current.colorKey
                    )
                    // The kind is its own setting; the repository refuses the one direction
                    // that could lose his بنود, and its reason lands in the sheet.
                    val before = _state.value.templates.firstOrNull { it.id == id }
                    if (before != null && before.kind != current.kind) {
                        repository.setEnvelopeKind(id, current.kind)
                    }
                    id
                }
                // المبلغ المخصص is his number for this month, for either kind of envelope:
                // the بنود total is only a suggestion he can accept in one tap.
                repository.setEnvelopeAmountForLatestMonth(templateId, current.amountPiastres)
                _state.value = _state.value.copy(isSheetOpen = false, sheetError = null)
                loadTemplates()
                refresh()
            } catch (invalid: IllegalArgumentException) {
                _state.value = _state.value.copy(sheetError = invalid.message)
            }
        }
    }

    fun deleteTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.deleteEnvelope(templateId)
            _state.value = _state.value.copy(isSheetOpen = false)
            loadTemplates()
            refresh()
        }
    }

    fun restoreTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.restoreEnvelope(templateId)
            loadTemplates()
            refresh()
        }
    }

    fun moveTemplate(templateId: Long, up: Boolean) {
        viewModelScope.launch {
            repository.moveEnvelope(templateId, up)
            loadTemplates()
            refresh()
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EnvelopesViewModel(repository) as T
        }
    }
}
