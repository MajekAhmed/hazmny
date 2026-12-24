package com.majek.hazmny.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Screen 8 — السجل. Every month he has run, newest first. */
class HistoryViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val today = LocalDate.now()
                val rows = repository.getAllMonths().map { month ->
                    val summary = repository.getMonthSummary(month.id)
                    HistoryMonthRow(
                        monthId = month.id,
                        month = month.displayMonth,
                        year = month.displayYear,
                        salaryPiastres = summary.income,
                        remainingPiastres = summary.remaining,
                        onlinePaidCount = summary.onlinePaidCount,
                        onlineTotalCount = summary.onlineTotalCount,
                        isClosed = summary.isClosed,
                        isCurrent = month.month == today.monthValue && month.year == today.year
                    )
                }
                HistoryUiState(isLoading = false, rows = rows)
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository) as T
        }
    }
}

/** The read-only detail of one month. */
class MonthDetailViewModel(
    private val repository: HazmnyRepository,
    private val monthId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(MonthDetailUiState())
    val state: StateFlow<MonthDetailUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val month = repository.getMonthById(monthId)
                if (month == null) {
                    MonthDetailUiState(isLoading = false, hasError = true)
                } else {
                    val summary = repository.getMonthSummary(monthId)
                    MonthDetailUiState(
                        isLoading = false,
                        month = month.displayMonth,
                        year = month.displayYear,
                        salaryPiastres = summary.income,
                        onlineDuePiastres = summary.onlineDue,
                        onlinePaidPiastres = summary.onlinePaid,
                        onlinePaidCount = summary.onlinePaidCount,
                        onlineTotalCount = summary.onlineTotalCount,
                        extraSpentPiastres = summary.extraSpent,
                        isClosed = summary.isClosed,
                        envelopes = repository.getEnvelopeBalances(monthId).map { balance ->
                            HistoryEnvelopeRow(
                                monthEnvelopeId = balance.monthEnvelopeId,
                                name = balance.name,
                                allocatedPiastres = balance.allocatedPiastres,
                                spentPiastres = balance.spentPiastres,
                                adjustmentPiastres = balance.adjustmentPiastres
                            )
                        }
                    )
                }
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    class Factory(
        private val repository: HazmnyRepository,
        private val monthId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MonthDetailViewModel(repository, monthId) as T
        }
    }
}
