package com.majek.hazmny.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads the report's window: a month-by-month series and the same window broken down by
 * envelope. Both come from the repository, so a figure here matches the screen it came from.
 */
class ReportsViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private val window = MutableStateFlow(6)

    init {
        refresh()
    }

    fun setWindow(months: Int) {
        if (months == window.value) return
        window.value = months
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                buildState()
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    private suspend fun buildState(): ReportsUiState {
        val latest = repository.getCurrentMonth()
            ?: return ReportsUiState(isLoading = false, hasMonth = false)
        val series = repository.getMonthlySpendSeries(window.value).map {
            MonthlySpendUi(it.year, it.month, it.spentPiastres)
        }
        val byEnvelope = repository.getEnvelopeSpendOverMonths(latest.id, window.value)
            .map { WindowSpendUi(it.name, it.spent) }
        return ReportsUiState(
            isLoading = false,
            hasMonth = true,
            windowMonths = window.value,
            series = series,
            byEnvelope = byEnvelope
        )
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(repository) as T
        }
    }
}
