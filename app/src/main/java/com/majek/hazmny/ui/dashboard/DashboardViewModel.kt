package com.majek.hazmny.ui.dashboard

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao.MonthEnvelopeWithSpending
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.data.repository.MonthSummary
import com.majek.hazmny.ui.format.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Validation problems of the quick-expense sheet, mapped to strings in the UI. */
enum class QuickExpenseError {
    DESCRIPTION,
    AMOUNT,
    SAVE_FAILED,
}

/** Everything the dashboard renders. Months are newest first (MonthDao order). */
data class DashboardUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val months: List<Month> = emptyList(),
    val selectedIndex: Int = 0,
    val summary: MonthSummary? = null,
    val envelopes: List<MonthEnvelopeWithSpending> = emptyList(),
    val isSaving: Boolean = false,
    val quickExpenseError: QuickExpenseError? = null,
    val quickExpenseSaved: Boolean = false,
) {
    val selectedMonth: Month? get() = months.getOrNull(selectedIndex)

    /** Older months live further down the list. */
    val canGoOlder: Boolean get() = selectedIndex < months.lastIndex

    val canGoNewer: Boolean get() = selectedIndex > 0

    val isReadOnly: Boolean get() = summary?.isClosed == true
}

/**
 * Loads one month of the dashboard and adds quick extra expenses.
 * All business rules stay in [HazmnyRepository]; this only shapes UI state.
 *
 * Catches generic exceptions on purpose: Room can fail with several runtime
 * types and the screen must show its translated retry state instead of crashing.
 */
@Suppress("TooGenericExceptionCaught")
class DashboardViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        loadMonths(keepSelection = false)
    }

    fun retry() = loadMonths(keepSelection = true)

    fun showOlderMonth() = selectMonth(_state.value.selectedIndex + 1)

    fun showNewerMonth() = selectMonth(_state.value.selectedIndex - 1)

    fun selectMonth(index: Int) {
        val current = _state.value
        if (index == current.selectedIndex || index !in current.months.indices) return
        loadMonth(current.months, index)
    }

    /** Validates the input, then records an extra expense paid from the remaining cash. */
    fun addExtraExpense(description: String, amountText: String) {
        val trimmed = description.trim()
        if (trimmed.isEmpty()) {
            _state.update { it.copy(quickExpenseError = QuickExpenseError.DESCRIPTION) }
            return
        }
        val amountPiastres = MoneyFormatter.parseToPiastres(amountText)
        if (amountPiastres == null || amountPiastres <= 0L) {
            _state.update { it.copy(quickExpenseError = QuickExpenseError.AMOUNT) }
            return
        }
        val month = _state.value.selectedMonth ?: return
        if (month.isClosed) {
            _state.update { it.copy(quickExpenseError = QuickExpenseError.SAVE_FAILED) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, quickExpenseError = null) }
            try {
                repository.addExtraExpense(month.id, trimmed, amountPiastres)
                reloadSelectedMonth(month)
                _state.update { it.copy(isSaving = false, quickExpenseSaved = true) }
            } catch (error: Exception) {
                Log.e(TAG, "Could not add the extra expense", error)
                _state.update {
                    it.copy(isSaving = false, quickExpenseError = QuickExpenseError.SAVE_FAILED)
                }
            }
        }
    }

    fun clearQuickExpenseError() {
        _state.update { it.copy(quickExpenseError = null) }
    }

    fun consumeQuickExpenseSaved() {
        _state.update { it.copy(quickExpenseSaved = false) }
    }

    private fun loadMonths(keepSelection: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, hasError = false) }
            try {
                val months = repository.getAllMonths()
                if (months.isEmpty()) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            months = emptyList(),
                            selectedIndex = 0,
                            summary = null,
                            envelopes = emptyList(),
                        )
                    }
                    return@launch
                }
                val index = if (keepSelection) {
                    _state.value.selectedIndex.coerceIn(0, months.lastIndex)
                } else {
                    0
                }
                loadMonth(months, index)
            } catch (error: Exception) {
                Log.e(TAG, "Could not load the dashboard", error)
                _state.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    private fun loadMonth(months: List<Month>, index: Int) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    hasError = false,
                    months = months,
                    selectedIndex = index,
                )
            }
            val month = months[index]
            try {
                reloadSelectedMonth(month)
                _state.update { it.copy(isLoading = false) }
            } catch (error: Exception) {
                Log.e(TAG, "Could not load month ${month.month}/${month.year}", error)
                _state.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    private suspend fun reloadSelectedMonth(month: Month) {
        val summary = repository.getMonthSummary(month.id)
        val envelopes = repository.getMonthEnvelopesWithSpending(month.id)
        _state.update { it.copy(summary = summary, envelopes = envelopes) }
    }

    companion object {
        private const val TAG = "DashboardViewModel"

        fun factory(repository: HazmnyRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { DashboardViewModel(repository) }
        }
    }
}
