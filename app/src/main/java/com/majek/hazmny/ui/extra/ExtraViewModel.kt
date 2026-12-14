package com.majek.hazmny.ui.extra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.R
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.components.PendingUndo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.majek.hazmny.ui.monthsetup.parsePiastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Screen 7 — المصاريف الإضافية. The month's leftover is the salary minus the online bills
 * and the envelope allocations (PROJECT.md §3); these expenses come out of that leftover.
 */
class ExtraViewModel(private val repository: HazmnyRepository) : ViewModel() {

    /** The row a delete can still be taken back from, and its timer. */
    private var undoJob: Job? = null

    private val _state = MutableStateFlow(ExtraUiState())
    val state: StateFlow<ExtraUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val month = repository.getLatestMonth()
                if (month == null) {
                    ExtraUiState(isLoading = false, hasMonth = false)
                } else {
                    val rows = repository.getExtraExpenses(month.id).map { expense ->
                        ExtraRow(expense.id, expense.description, expense.amount)
                    }
                    val spent = rows.sumOf { it.amountPiastres }
                    // getRemainingBalance already subtracts what was spent here, so the
                    // month's free money is that figure plus what has been spent.
                    val remaining = repository.getRemainingBalance(month)
                    ExtraUiState(
                        isLoading = false,
                        hasMonth = true,
                        month = month.displayMonth,
                        year = month.displayYear,
                        isMonthClosed = month.isClosed,
                        availablePiastres = remaining + spent,
                        rows = rows
                    )
                }
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    fun openNew() {
        if (_state.value.isMonthClosed) return
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingExtraId = null,
            descriptionText = "",
            amountText = "",
            sheetError = false
        )
    }

    fun open(id: Long) {
        if (_state.value.isMonthClosed) return
        val row = _state.value.rows.firstOrNull { it.id == id } ?: return
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingExtraId = id,
            descriptionText = row.description,
            amountText = (row.amountPiastres / 100).toString(),
            sheetError = false
        )
    }

    fun dismissSheet() {
        _state.value = _state.value.copy(isSheetOpen = false, editingExtraId = null, sheetError = false)
    }

    fun onDescriptionChange(value: String) {
        _state.value = _state.value.copy(descriptionText = value, sheetError = false)
    }

    fun onAmountChange(value: String) {
        _state.value = _state.value.copy(amountText = value, sheetError = false)
    }

    fun save() {
        val current = _state.value
        val amount = parsePiastres(current.amountText)
        if (amount == null || amount <= 0L || current.descriptionText.isBlank()) {
            _state.value = current.copy(sheetError = true)
            return
        }
        viewModelScope.launch {
            try {
                val month = repository.getLatestMonth()
                if (month == null) {
                    _state.value = current.copy(sheetError = true)
                    return@launch
                }
                val editingId = current.editingExtraId
                if (editingId == null) {
                    repository.addExtraExpense(month.id, current.descriptionText, amount)
                } else {
                    repository.updateExtraExpense(editingId, current.descriptionText, amount)
                }
                _state.value = _state.value.copy(isSheetOpen = false, editingExtraId = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            try {
                repository.softDeleteExtraExpense(id)
                _state.value = _state.value.copy(
                    isSheetOpen = false,
                    editingExtraId = null,
                    undo = PendingUndo(id, R.string.undo_deleted_extra)
                )
                refresh()
                holdUndo()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    /** Puts the deleted expense back exactly where it was. */
    fun undoDelete() {
        val undo = _state.value.undo ?: return
        undoJob?.cancel()
        viewModelScope.launch {
            try {
                repository.restoreExtraExpense(undo.id)
                _state.value = _state.value.copy(undo = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(undo = null)
            }
        }
    }

    /** The bar is not a second screen: it goes away on its own. */
    private fun holdUndo() {
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(UNDO_MILLIS)
            _state.value = _state.value.copy(undo = null)
        }
    }

    companion object {
        private const val UNDO_MILLIS = 6_000L
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExtraViewModel(repository) as T
        }
    }
}
