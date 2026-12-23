package com.majek.hazmny.ui.addtransaction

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
 * One sheet for every spend: inside an envelope it is an envelope entry, outside them it is
 * an extra expense. Both are the repository's existing writes, so the totals a screen shows
 * afterwards are the same sums they always were.
 */
class AddTransactionViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(AddTransactionUiState())
    val state: StateFlow<AddTransactionUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, showError = false)
            val month = try {
                repository.getLatestMonth()
            } catch (error: Exception) {
                _state.value = _state.value.copy(isLoading = false, showError = true)
                return@launch
            }
            if (month == null) {
                _state.value = _state.value.copy(isLoading = false, hasMonth = false)
                return@launch
            }
            _state.value = try {
                val choices = repository.getEnvelopeBalances(month.id)
                    .filterNot { it.isStopped }
                    .map {
                        EnvelopeChoiceUi(
                            monthEnvelopeId = it.monthEnvelopeId,
                            name = it.name,
                            remainingPiastres = it.allocatedPiastres - it.spentPiastres
                        )
                    }
                _state.value.copy(
                    isLoading = false,
                    hasMonth = true,
                    isMonthClosed = month.isClosed,
                    envelopes = choices,
                    selectedEnvelopeId = _state.value.selectedEnvelopeId
                        ?: choices.firstOrNull()?.monthEnvelopeId
                )
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, showError = true, errorDetail = CrashLog.describe(error))
            }
        }
    }

    /**
     * Clears the "just saved" signal. The sheet closes itself when savedCount goes up,
     * and this ViewModel outlives the sheet, so without clearing it the next time the
     * sheet opens it reads the old count and closes again before a field is typed.
     */
    fun consumeSaved() {
        if (_state.value.savedCount > 0) {
            _state.value = _state.value.copy(savedCount = 0)
        }
    }

    /**
     * Opens the sheet already pointed at one envelope. Called when the add starts from
     * that envelope's own screen, so he does not have to pick it again and the entry is
     * counted against the envelope whose button he pressed.
     */
    fun preselectEnvelope(monthEnvelopeId: Long) {
        _state.value = _state.value.copy(
            selectedEnvelopeId = monthEnvelopeId,
            target = AddTarget.Envelope,
            showError = false
        )
    }

    fun setTarget(target: AddTarget) {
        _state.value = _state.value.copy(target = target, showError = false)
    }

    fun selectEnvelope(monthEnvelopeId: Long) {
        _state.value = _state.value.copy(
            selectedEnvelopeId = monthEnvelopeId,
            target = AddTarget.Envelope,
            showError = false
        )
    }

    fun onAmountChange(value: String) {
        _state.value = _state.value.copy(amountText = value, showError = false)
    }

    fun onDescriptionChange(value: String) {
        _state.value = _state.value.copy(descriptionText = value, showError = false)
    }

    /**
     * Picks how this spend was paid. Tapping the chosen one again clears it: the sheet never
     * keeps a method he did not pick for this spend.
     */
    fun selectPaymentMethod(value: String) {
        val next = if (_state.value.paymentMethod == value) null else value
        _state.value = _state.value.copy(paymentMethod = next, showError = false)
    }

    fun save() {
        val current = _state.value
        // A closed month is read-only. The sheet hides its fields, but a stale state must
        // never be able to write into a month that has already been closed.
        if (current.isMonthClosed) {
            _state.value = current.copy(showError = true)
            return
        }
        if (!current.canSave) {
            _state.value = current.copy(showError = true)
            return
        }
        val amount = current.amountPiastres
        val description = current.descriptionText.trim()
        _state.value = current.copy(isSaving = true, showError = false)
        viewModelScope.launch {
            try {
                // Asked fresh, not from the cached flag: the month can be closed in الإعدادات
                // while this sheet's ViewModel still remembers it as open.
                if (repository.getLatestMonth()?.isClosed == true) {
                    _state.value = _state.value.copy(isSaving = false, isMonthClosed = true)
                    return@launch
                }
                if (current.target == AddTarget.Extra) {
                    val month = repository.getLatestMonth()
                    if (month == null) {
                        _state.value = _state.value.copy(isSaving = false, hasMonth = false)
                        return@launch
                    }
                    repository.addExtraExpense(
                        month.id, description, amount, paymentMethod = current.paymentMethod
                    )
                } else {
                    repository.addEnvelopeEntry(
                        monthEnvelopeId = requireNotNull(current.selectedEnvelopeId),
                        description = description,
                        amountPiastres = amount,
                        paymentMethod = current.paymentMethod
                    )
                }
                _state.value = _state.value.copy(
                    isSaving = false,
                    amountText = "",
                    descriptionText = "",
                    paymentMethod = null,
                    savedCount = _state.value.savedCount + 1
                )
                load()
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isSaving = false,
                    showError = true,
                    errorDetail = CrashLog.describe(error)
                )
            }
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddTransactionViewModel(repository) as T
        }
    }
}
