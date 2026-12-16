package com.majek.hazmny.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Loads the month's spends for المعاملات. The filter is a property of the state, so the
 * chips change what is shown without another read from the database.
 */
class TransactionsViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(TransactionsUiState())
    val state: StateFlow<TransactionsUiState> = _state.asStateFlow()

    private val filter = MutableStateFlow(TransactionFilter.All)

    init {
        refresh()
    }

    /** What he typed in the search field. Filtering is a property of the state, like the chips. */
    fun setQuery(text: String) {
        _state.value = _state.value.copy(query = text)
    }

    fun setFilter(next: TransactionFilter) {
        filter.value = next
        _state.value = _state.value.copy(filter = next)
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                buildState()
            } catch (error: Exception) {
                _state.value.copy(
                    isLoading = false,
                    hasError = true,
                    errorDetail = CrashLog.describe(error)
                )
            }
        }
    }

    private suspend fun buildState(): TransactionsUiState {
        val month = repository.getLatestMonth()
            ?: return TransactionsUiState(isLoading = false, hasMonth = false)
        // Every month, not just this one: a word typed today has to find an expense from a
        // month that closed months ago. Each row carries its own month for the headers.
        val activity = repository.getAllActivity(limit = 1000)
        val locale = Locale("ar")
        return TransactionsUiState(
            isLoading = false,
            hasMonth = true,
            monthLabel = com.majek.hazmny.ui.format.formatMonthYear(
                month.displayMonth,
                month.displayYear,
                Locale("ar")
            ),
            filter = filter.value,
            rows = activity.map {
                TransactionRow(
                    id = it.id,
                    description = it.description,
                    envelopeName = it.envelopeName,
                    date = it.date,
                    amountPiastres = it.amountPiastres,
                    kind = when {
                        it.isOnline -> TransactionKind.Online
                        it.isExtra -> TransactionKind.Extra
                        else -> TransactionKind.Envelope
                    },
                    monthLabel = com.majek.hazmny.ui.format.formatMonthYear(
                        it.labelMonth,
                        it.labelYear,
                        locale
                    )
                )
            }
        )
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionsViewModel(repository) as T
        }
    }
}
