package com.majek.hazmny.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.monthsetup.parsePiastres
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
                    monthId = it.monthId,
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

    /**
     * شيت تعديل الحركة: بيفتح باللي الحركة بتقوله، والحفظ بيرجع يقرا القايمة كلها عشان
     * مجموع الشهر ورصيد الظرف والكارت والسجل يتغيروا مع الصف نفسه.
     */
    fun openEdit(row: TransactionRow) {
        _state.value = _state.value.copy(
            editing = row,
            editDescription = row.description,
            editAmountText = amountTextOf(row.amountPiastres),
            editError = false
        )
    }

    fun dismissEdit() {
        _state.value = _state.value.copy(editing = null, editError = false)
    }

    fun onEditDescription(text: String) {
        _state.value = _state.value.copy(editDescription = text, editError = false)
    }

    fun onEditAmount(text: String) {
        _state.value = _state.value.copy(editAmountText = text, editError = false)
    }

    fun saveEdit() {
        val current = _state.value
        val row = current.editing ?: return
        val amount = parsePiastres(current.editAmountText)
        if (amount <= 0L) {
            _state.value = current.copy(editError = true)
            return
        }
        viewModelScope.launch {
            try {
                val saved = when (row.kind) {
                    TransactionKind.Envelope ->
                        repository.updateEnvelopeEntry(row.id, current.editDescription, amount)
                    TransactionKind.Extra -> {
                        repository.updateExtraExpense(row.id, current.editDescription, amount)
                        true
                    }
                    // فاتورة الأون لاين: المبلغ بيتعدل في الشهر ده بس، والالتزام ما بيتلمسش.
                    TransactionKind.Online -> repository.updateMonthBillAmount(row.id, amount)
                }
                _state.value = _state.value.copy(
                    editing = if (saved) null else _state.value.editing,
                    editError = !saved
                )
                if (saved) refresh()
            } catch (error: Exception) {
                // شهر مقفول أو مبلغ مرفوض: الشيت بيفضل مفتوح وبقول السبب.
                _state.value = _state.value.copy(editError = true)
            }
        }
    }

    private fun amountTextOf(piastres: Long): String =
        if (piastres % 100L == 0L) (piastres / 100L).toString()
        else String.format(Locale.US, "%.2f", piastres / 100.0)

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionsViewModel(repository) as T
        }
    }
}
