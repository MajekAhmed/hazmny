package com.majek.hazmny.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads one year: the year the latest month belongs to, and what each envelope took in it.
 * The figures are the months' own rows summed, never a separate query with its own rules.
 */
class YearReportViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(YearReportUiState())
    val state: StateFlow<YearReportUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val latest = repository.getCurrentMonth()
                if (latest == null) {
                    _state.value = _state.value.copy(isLoading = false, hasMonth = false)
                    return@launch
                }
                val months = repository.getAllMonths().count { it.year == latest.year }
                val rows = repository.getYearEnvelopeTotals(latest.year)
                    .map { YearEnvelopeRow(it.name, it.spent) }
                    .sortedByDescending { it.spentPiastres }
                YearReportUiState(
                    isLoading = false,
                    hasMonth = true,
                    year = latest.year,
                    monthsCounted = months,
                    rows = rows
                )
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return YearReportViewModel(repository) as T
        }
    }
}
