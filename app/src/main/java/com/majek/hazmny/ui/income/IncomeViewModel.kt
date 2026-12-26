package com.majek.hazmny.ui.income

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
 * مصادر الدخل: the salary row and the sources he adds, with what each brought into the
 * month he is looking at. Every figure here is one of the month's own rows.
 */
class IncomeViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(IncomeUiState())
    val state: StateFlow<IncomeUiState> = _state.asStateFlow()

    private var monthId: Long = 0L

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorDetail = null)
            try {
                val month = repository.getLatestMonth()
                if (month == null) {
                    _state.value = _state.value.copy(isLoading = false, hasMonth = false)
                    return@launch
                }
                monthId = month.id
                repository.salarySource()
                // المصدر اللي اتحذف بيختفي من الشاشة: صف الشهر بيفضل في الداتا للتاريخ،
                // بس الشاشة دي للشهر المفتوح — واللي اتحذف مالوش مكان في قايمته.
                val activeIds = repository.getIncomeSources().map { it.id }.toHashSet()
                val rows = repository.getMonthIncome(month.id)
                    .filter { it.incomeSourceId in activeIds }
                    .map {
                        IncomeRowUi(it.incomeSourceId, it.name, it.amount, it.isSalary)
                    }
                _state.value = _state.value.copy(
                    isLoading = false,
                    hasMonth = true,
                    isMonthClosed = month.isClosed,
                    month = month.displayMonth,
                    year = month.displayYear,
                    rows = rows
                )
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorDetail = CrashLog.describe(error)
                )
            }
        }
    }

    fun openAdd() {
        if (_state.value.isMonthClosed) return
        _state.value = _state.value.copy(sheet = IncomeSheetState(isOpen = true))
    }

    fun openEdit(row: IncomeRowUi) {
        if (_state.value.isMonthClosed) return
        _state.value = _state.value.copy(
            sheet = IncomeSheetState(
                isOpen = true,
                editingId = row.incomeSourceId,
                isSalaryRow = row.isSalary,
                nameText = if (row.isSalary) "" else row.name,
                amountText = (row.amountPiastres / 100).toString()
            )
        )
    }

    fun dismissSheet() {
        _state.value = _state.value.copy(sheet = IncomeSheetState())
    }

    fun onNameChange(value: String) {
        _state.value = _state.value.copy(sheet = _state.value.sheet.copy(nameText = value, showError = false))
    }

    fun onAmountChange(value: String) {
        _state.value = _state.value.copy(sheet = _state.value.sheet.copy(amountText = value, showError = false))
    }

    fun save() {
        val sheet = _state.value.sheet
        if (!sheet.canSave) {
            _state.value = _state.value.copy(sheet = sheet.copy(showError = true))
            return
        }
        viewModelScope.launch {
            try {
                val editingId = sheet.editingId
                if (editingId == null) {
                    val id = repository.addIncomeSource(sheet.nameText)
                    repository.setMonthIncome(monthId, id, sheet.amountPiastres)
                } else {
                    if (!sheet.isSalaryRow) repository.renameIncomeSource(editingId, sheet.nameText)
                    repository.setMonthIncome(monthId, editingId, sheet.amountPiastres)
                }
                _state.value = _state.value.copy(sheet = IncomeSheetState())
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    sheet = sheet.copy(showError = true),
                    errorDetail = CrashLog.describe(error)
                )
            }
        }
    }

    fun remove(incomeSourceId: Long) {
        viewModelScope.launch {
            try {
                repository.removeIncomeSource(incomeSourceId)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorDetail = CrashLog.describe(error))
            }
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IncomeViewModel(repository) as T
        }
    }
}
