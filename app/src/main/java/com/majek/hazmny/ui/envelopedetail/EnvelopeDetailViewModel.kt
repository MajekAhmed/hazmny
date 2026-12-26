package com.majek.hazmny.ui.envelopedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.R
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.format.AmountMath
import com.majek.hazmny.ui.components.PendingUndo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.majek.hazmny.ui.monthsetup.parsePiastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Screen 4 — تفاصيل الظرف: one envelope, its بنود and every expense inside it. */
class EnvelopeDetailViewModel(
    private val repository: HazmnyRepository,
    private val monthEnvelopeId: Long
) : ViewModel() {

    private var undoJob: Job? = null

    private val _state = MutableStateFlow(EnvelopeDetailUiState())
    val state: StateFlow<EnvelopeDetailUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = load(showLoading = true)

    /**
     * Re-reads without blanking the screen. Coming back to a screen that is still in the back
     * stack should not flash a spinner: the numbers are already there, they only need to catch
     * up with a month that may have been closed meanwhile.
     */
    fun refreshSilently() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = showLoading, hasError = false)
            _state.value = try {
                val detail = repository.getEnvelopeDetail(monthEnvelopeId)
                if (detail == null) {
                    EnvelopeDetailUiState(isLoading = false, hasEnvelope = false)
                } else {
                    _state.value.copy(
                        isLoading = false,
                        hasError = false,
                        hasEnvelope = true,
                        name = detail.name,
                        templateId = detail.templateId,
                        iconKey = detail.icon,
                        colorKey = detail.color,
                        // The header says what the month is called (the month it is spent in),
                        // not the calendar month its cycle happens to start in.
                        month = detail.labelMonth,
                        year = detail.labelYear,
                        manualAllocatedPiastres = detail.manualAllocatedPiastres,
                        isMonthClosed = detail.isMonthClosed,
                        kind = detail.kind,
                        items = detail.items.map { item ->
                            ItemRow(
                                id = item.id,
                                name = item.name,
                                amountPiastres = item.amount,
                                isPaid = item.isPaid
                            )
                        },
                        shortfallPiastres = detail.shortfallPiastres,
                        availablePiastres = detail.availablePiastres,
                        recurringItems = detail.recurringItems.map {
                            RecurringRow(
                                id = it.paymentId,
                                name = it.name,
                                amountPiastres = it.amountPiastres,
                                isPaid = it.isPaid
                            )
                        },
                        entries = detail.entries.map { entry ->
                            ExpenseRow(
                                id = entry.id,
                                description = entry.description,
                                amountPiastres = entry.amount,
                                date = entry.date,
                                isAdjustment = entry.isAdjustment
                            )
                        }
                    )
                }
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    // ==================== بنود ====================

    /**
     * «مسدد» على بند متكرر: بيتكتب على صف الشهر (نفس علامة فاتورة الأون لاين)، مش على
     * التعريف — عشان الشهر اللي بعده يبدأ غير مدفوع زي ما ماجيك بيوصف.
     */
    fun toggleRecurringPaid(id: Long) {
        if (_state.value.isMonthClosed) return
        val row = _state.value.recurringItems.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            repository.markOnlinePaid(row.id, !row.isPaid)
            load(showLoading = false)
        }
    }

    /**
     * «كمّل الفرق من المتاح»: بيزوّد تخصيص الظرف بالمبلغ الناقص وينقص المتاح بنفس الرقم.
     * لو المتاح مش كفاية مفيش حاجة بتتغيّر — الشاشة بتقول السبب.
     */
    fun coverShortfall() {
        if (_state.value.isMonthClosed) return
        viewModelScope.launch {
            repository.coverEnvelopeShortfall(monthEnvelopeId)
            load(showLoading = false)
        }
    }

    fun openNewItem() {
        if (_state.value.isMonthClosed) return
        _state.value = _state.value.copy(
            isItemSheetOpen = true,
            editingItemId = null,
            itemNameText = "",
            itemAmountText = "",
            itemError = false
        )
    }

    fun openItem(id: Long) {
        if (_state.value.isMonthClosed) return
        val item = _state.value.items.firstOrNull { it.id == id } ?: return
        _state.value = _state.value.copy(
            isItemSheetOpen = true,
            editingItemId = item.id,
            itemNameText = item.name,
            itemAmountText = (item.amountPiastres / 100L).toString(),
            itemError = false
        )
    }

    fun dismissItemSheet() {
        _state.value = _state.value.copy(isItemSheetOpen = false, editingItemId = null, itemError = false)
    }

    fun onItemNameChange(text: String) {
        _state.value = _state.value.copy(itemNameText = text, itemError = false)
    }

    fun onItemAmountChange(text: String) {
        _state.value = _state.value.copy(itemAmountText = text, itemError = false)
    }

    /** Saves the open sheet: a new بند or the one being edited. */
    fun saveItem() {
        val current = _state.value
        val amount = parsePiastres(current.itemAmountText)
        if (amount <= 0L) {
            _state.value = current.copy(itemError = true)
            return
        }
        val name = current.itemNameText.trim()
        viewModelScope.launch {
            try {
                if (current.editingItemId == null) {
                    repository.addEnvelopeItem(monthEnvelopeId, name, amount)
                } else {
                    repository.updateEnvelopeItem(current.editingItemId, name, amount)
                }
                _state.value = _state.value.copy(isItemSheetOpen = false, editingItemId = null)
                refresh()
            } catch (error: Exception) {
                // A closed month refuses the write; keep what he typed and say so.
                _state.value = _state.value.copy(itemError = true)
            }
        }
    }

    /** تم الدفع is a status only: it never changes the بند's value or the total. */
    fun toggleItemPaid(id: Long) {
        val item = _state.value.items.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            try {
                repository.setEnvelopeItemPaid(id, !item.isPaid)
                refresh()
            } catch (error: Exception) {
                // Closed month: nothing to do, the screen already shows it read-only.
            }
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            try {
                repository.softDeleteEnvelopeItem(id)
                _state.value = _state.value.copy(
                    isItemSheetOpen = false,
                    editingItemId = null,
                    undo = PendingUndo(id, R.string.undo_deleted_item)
                )
                refresh()
                holdUndo()
            } catch (error: Exception) {
                _state.value = _state.value.copy(itemError = true)
            }
        }
    }

    /**
     * Puts back whatever was deleted last: a بند or a مصروف. The undo carries the message
     * it was created with, and that is what says which of the two it is.
     */
    fun undoDelete() {
        val undo = _state.value.undo ?: return
        undoJob?.cancel()
        viewModelScope.launch {
            try {
                if (undo.messageRes == R.string.undo_deleted_extra) {
                    repository.restoreEnvelopeEntry(undo.id)
                } else {
                    repository.restoreEnvelopeItem(undo.id)
                }
                _state.value = _state.value.copy(undo = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(undo = null)
            }
        }
    }

    // ==================== المصروفات ====================

    /** Opens one expense: its amount, its date, and the only place it can be removed from. */
    fun openExpense(id: Long) {
        val current = _state.value
        if (current.isMonthClosed) return
        if (current.entries.none { it.id == id }) return
        _state.value = current.copy(isExpenseSheetOpen = true, editingExpenseId = id)
    }

    fun dismissExpenseSheet() {
        _state.value = _state.value.copy(isExpenseSheetOpen = false, editingExpenseId = null)
    }

    /** Soft-deletes the expense the sheet is showing, and offers to put it back. */
    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            try {
                repository.softDeleteEnvelopeEntry(id)
                _state.value = _state.value.copy(
                    isExpenseSheetOpen = false,
                    editingExpenseId = null,
                    undo = PendingUndo(id, R.string.undo_deleted_extra)
                )
                refresh()
                holdUndo()
            } catch (error: Exception) {
                _state.value = _state.value.copy(isExpenseSheetOpen = false, editingExpenseId = null)
            }
        }
    }

    // ==================== تسوية ====================

    /** Opens the dialog on the figure he is looking at, so he only corrects the difference. */
    fun openReconcile() {
        val current = _state.value
        if (current.isMonthClosed) return
        _state.value = current.copy(
            isReconcileOpen = true,
            reconcileAmountText = poundsText(current.remainingPiastres),
            reconcileError = false
        )
    }

    fun dismissReconcile() {
        _state.value = _state.value.copy(isReconcileOpen = false, reconcileError = false)
    }

    fun onReconcileAmountChange(text: String) {
        _state.value = _state.value.copy(reconcileAmountText = text, reconcileError = false)
    }

    /** Writes the difference as its own تسوية row, then re-reads the screen from the database. */
    fun saveReconcile() {
        val current = _state.value
        val real = AmountMath.evaluate(current.reconcileAmountText)
        if (real == null) {
            _state.value = current.copy(reconcileError = true)
            return
        }
        viewModelScope.launch {
            try {
                repository.reconcileEnvelope(monthEnvelopeId, real)
                _state.value = _state.value.copy(isReconcileOpen = false, reconcileError = false)
                refresh()
            } catch (error: Exception) {
                // A closed month refuses the write; keep what he typed and say so.
                _state.value = _state.value.copy(reconcileError = true)
            }
        }
    }

    /** Piastres as pounds for a text field: 850000 -> "8500", -30000 -> "-300". */
    private fun poundsText(piastres: Long): String =
        if (piastres % 100L == 0L) (piastres / 100L).toString()
        else java.math.BigDecimal(piastres).movePointLeft(2).stripTrailingZeros().toPlainString()

    // ==================== تعديل الظرف ====================

    /**
     * Opens the sheet الأظرف edits an envelope with. Renaming used to exist only on the
     * envelopes list, so tapping into one envelope left no way to change its name.
     */
    fun openEditSheet() {
        val current = _state.value
        if (current.isMonthClosed || current.templateId == 0L) return
        _state.value = current.copy(
            isEditSheetOpen = true,
            editNameText = current.name,
            editIconKey = current.iconKey,
            editColorKey = current.colorKey,
            editKind = current.kind,
            editAmountText = if (current.allocatedPiastres > 0L) {
                poundsText(current.allocatedPiastres)
            } else {
                ""
            },
            editError = null
        )
    }

    fun dismissEditSheet() {
        _state.value = _state.value.copy(isEditSheetOpen = false, editError = null)
    }

    fun onEditNameChange(text: String) {
        _state.value = _state.value.copy(editNameText = text.take(30), editError = null)
    }

    fun onEditIconSelect(key: String?) {
        _state.value = _state.value.copy(editIconKey = key)
    }

    fun onEditColorSelect(key: String?) {
        _state.value = _state.value.copy(editColorKey = key)
    }

    fun onEditAmountChange(text: String) {
        _state.value = _state.value.copy(editAmountText = text, editError = null)
    }

    /** The بنود total as the amount, in one tap; he can still type over it. */
    fun useEditItemSum() {
        val total = _state.value.itemTotalPiastres
        if (total <= 0L) return
        _state.value = _state.value.copy(editAmountText = poundsText(total), editError = null)
    }

    /** ببنود or متغير. The repository refuses the direction that would hide بنود he entered. */
    fun onEditKindSelect(kind: String) {
        _state.value = _state.value.copy(editKind = kind, editError = null)
    }

    fun saveEdit() {
        val current = _state.value
        if (!current.canSaveEdit || current.templateId == 0L) return
        viewModelScope.launch {
            try {
                repository.updateEnvelope(
                    id = current.templateId,
                    name = current.editNameText,
                    icon = current.editIconKey,
                    color = current.editColorKey
                )
                // The kind is its own setting; the repository's refusal reason lands in the
                // sheet instead of closing it on a change that did not happen.
                if (current.editKind != current.kind) {
                    repository.setEnvelopeKind(current.templateId, current.editKind)
                }
                // المبلغ المخصص, written to this month's row: spending, paid marks and the
                // carry are untouched, and a closed month refuses it in the repository.
                repository.setEnvelopeAmountForLatestMonth(
                    current.templateId,
                    parsePiastres(current.editAmountText)
                )
                _state.value = _state.value.copy(isEditSheetOpen = false, editError = null)
                refresh()
            } catch (invalid: IllegalArgumentException) {
                _state.value = _state.value.copy(editError = invalid.message)
            }
        }
    }

    /** Soft-deletes the envelope and leaves the screen: there is nothing left to show here. */
    fun deleteEnvelope(onDeleted: () -> Unit) {
        val current = _state.value
        if (current.templateId == 0L) return
        viewModelScope.launch {
            repository.deleteEnvelope(current.templateId)
            _state.value = _state.value.copy(isEditSheetOpen = false)
            onDeleted()
        }
    }

    private fun holdUndo() {
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(6_000L)
            _state.value = _state.value.copy(undo = null)
        }
    }

    class Factory(
        private val repository: HazmnyRepository,
        private val monthEnvelopeId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EnvelopeDetailViewModel(repository, monthEnvelopeId) as T
        }
    }
}
