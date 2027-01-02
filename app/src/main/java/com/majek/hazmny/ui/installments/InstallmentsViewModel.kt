package com.majek.hazmny.ui.installments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.R
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.components.PendingUndo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.majek.hazmny.ui.monthsetup.parsePiastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Screen 6 — كارت المشتريات. An installment is an obligation with an end month
 * (PROJECT.md §7): it repeats every month until that month, then it stops on its
 * own and stops being carried into new months.
 */
class InstallmentsViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private var undoJob: Job? = null

    private val _state = MutableStateFlow(InstallmentsUiState())
    val state: StateFlow<InstallmentsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                // نفس مرساة شاشة الالتزامات وشاشة تفاصيل الكارت: الشهر بيبدأ يوم القبض،
                // مش أول الشهر الميلادي. قبل كده الشاشة دي كانت بتحسب من النهارده،
                // فكان نفس القسط يقول «٩ من ١٨» هنا و«١٠ أقساط» في الشاشة التانية.
                val month = repository.getCurrentMonth()
                val anchor = month
                    ?.let { PaydayCalendar.startOf(it.year, it.month, it.salaryDay) }
                    ?: LocalDate.now().withDayOfMonth(1)
                val rows = repository.getInstallments(today = anchor).map { obligation ->
                    InstallmentMath.rowFor(
                        id = obligation.id,
                        name = obligation.name,
                        monthlyPiastres = obligation.amount,
                        start = obligation.startDate ?: anchor,
                        end = obligation.endDate ?: anchor,
                        today = anchor
                    )
                }
                InstallmentsUiState(isLoading = false, rows = rows, anchor = anchor)
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    fun openNew() {
        // شهر البداية الافتراضي هو الشهر المفتوح نفسه (نافذة القبض)، مش الشهر الميلادي:
        // قسط بيتسجل يوم ٢٧ لازم يبدأ من الشهر اللي هو فيه فعلًا.
        val thisMonth = _state.value.anchor
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingInstallmentId = null,
            nameText = "",
            amountText = "",
            monthsText = "",
            startYear = thisMonth.year,
            startMonth = thisMonth.monthValue,
            sheetError = false
        )
    }

    fun open(id: Long) {
        viewModelScope.launch {
            val obligation = repository.getInstallments().firstOrNull { it.id == id } ?: return@launch
            val months = obligation.startDate?.let { start ->
                obligation.endDate?.let { end -> InstallmentMath.totalMonths(start, end) }
            } ?: 1
            _state.value = _state.value.copy(
                isSheetOpen = true,
                editingInstallmentId = id,
                nameText = obligation.name,
                amountText = (obligation.amount / 100).toString(),
                monthsText = months.toString(),
                startYear = (obligation.startDate ?: LocalDate.now()).year,
                startMonth = (obligation.startDate ?: LocalDate.now()).monthValue,
                sheetError = false
            )
        }
    }

    fun dismissSheet() {
        _state.value = _state.value.copy(isSheetOpen = false, editingInstallmentId = null, sheetError = false)
    }

    fun onNameChange(value: String) {
        _state.value = _state.value.copy(nameText = value, sheetError = false)
    }

    fun onAmountChange(value: String) {
        _state.value = _state.value.copy(amountText = value, sheetError = false)
    }

    fun onMonthsChange(value: String) {
        _state.value = _state.value.copy(monthsText = value, sheetError = false)
    }

    fun onStartMonthChange(year: Int, month: Int) {
        _state.value = _state.value.copy(startYear = year, startMonth = month, sheetError = false)
    }

    fun save(paymentTool: String) {
        val current = _state.value
        val amount = parsePiastres(current.amountText)
        val months = current.monthsText.trim().toIntOrNull()
        if (amount == null || amount <= 0L || months == null || months !in 1..120 ||
            current.startMonth !in 1..12 || current.startYear < 2000
        ) {
            _state.value = current.copy(sheetError = true)
            return
        }
        val start = LocalDate.of(current.startYear, current.startMonth, 1)
        viewModelScope.launch {
            try {
                // قسط نهايته قبل الشهر اللي إحنا فيه مش بيتحسب مستحق، فالشاشة كانت بتحفظه
                // وتخفيه في نفس اللحظة — وده اللي خلّى ماجيك يسأل «البيانات راحت فين».
                // دلوقتي بيقول له بدل ما يختفي بصمت.
                val month = repository.getCurrentMonth()
                val openStart = month
                    ?.let { PaydayCalendar.startOf(it.year, it.month, it.salaryDay) }
                    ?: LocalDate.now().withDayOfMonth(1)
                if (InstallmentMath.endFor(start, months).isBefore(openStart)) {
                    _state.value = _state.value.copy(sheetError = true)
                    return@launch
                }
                val editingId = current.editingInstallmentId
                if (editingId == null) {
                    repository.createInstallment(
                        name = current.nameText,
                        amountPiastres = amount,
                        months = months,
                        paymentTool = paymentTool,
                        start = start
                    )
                } else {
                    repository.updateInstallment(
                        editingId, current.nameText, amount, months, start
                    )
                }
                _state.value = _state.value.copy(isSheetOpen = false, editingInstallmentId = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            try {
                repository.softDeleteOnlineObligation(id)
                _state.value = _state.value.copy(
                    isSheetOpen = false,
                    editingInstallmentId = null,
                    undo = PendingUndo(id, R.string.undo_deleted_obligation)
                )
                refresh()
                holdUndo()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    /** Puts the deleted installment back where it was. */
    fun undoDelete() {
        val undo = _state.value.undo ?: return
        undoJob?.cancel()
        viewModelScope.launch {
            try {
                repository.restoreOnlineObligation(undo.id)
                _state.value = _state.value.copy(undo = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(undo = null)
            }
        }
    }

    private fun holdUndo() {
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(6_000L)
            _state.value = _state.value.copy(undo = null)
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InstallmentsViewModel(repository) as T
        }
    }
}
