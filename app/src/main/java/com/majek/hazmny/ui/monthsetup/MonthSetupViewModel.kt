package com.majek.hazmny.ui.monthsetup

import com.majek.hazmny.data.PaydayCalendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.CarryOver
import com.majek.hazmny.data.prefs.RolloverStore
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.format.formatPiastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * Screen 2 — إعداد الشهر. Creates a month and its envelope allocations through
 * [HazmnyRepository]; no business logic lives here beyond mapping input to calls.
 */
class MonthSetupViewModel(
    private val repository: HazmnyRepository,
    private val rollover: RolloverStore = RolloverStore.None
) : ViewModel() {

    private val _state = MutableStateFlow(MonthSetupUiState())
    val state: StateFlow<MonthSetupUiState> = _state.asStateFlow()

    private var previousAllocations: Map<Long, Long> = emptyMap()

    /** What each envelope actually spent last month, for ترحيل الفايض. */
    private var previousSpent: Map<Long, Long> = emptyMap()

    /** What تسوية moved in each envelope last month: the carry has to include it. */
    private var previousAdjustments: Map<Long, Long> = emptyMap()

    init {
        load()
    }

    /** Suggests the month after the latest one, pre-filled from its settings. */
    /**
     * Clears the "month saved" signal after it has been acted on. The ViewModel is kept
     * while the destination sits in the back stack, so a stale id here sends the next
     * visit straight back to the dashboard without letting a month be created.
     */
    fun consumeSavedMonth() {
        if (_state.value.savedMonthId != null) {
            _state.value = _state.value.copy(savedMonthId = null)
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val latest = repository.getLatestMonth()
                val target = if (latest != null) {
                    YearMonth.of(latest.year, latest.month).plusMonths(1)
                } else {
                    YearMonth.from(LocalDate.now())
                }

                previousAllocations = latest
                    ?.let { month -> repository.getMonthEnvelopesWithNames(month.id) }
                    ?.associate { it.envelopeId to it.allocatedAmount }
                    ?: emptyMap()
                previousSpent = latest
                    ?.let { month -> repository.getEnvelopeSpentTotals(month.id) }
                    ?: emptyMap()
                previousAdjustments = latest
                    ?.let { month -> repository.getEnvelopeAdjustmentTotals(month.id) }
                    ?: emptyMap()

                val carryOver = rollover.isEnabled()
                val rows = repository.getActiveEnvelopes().map { envelope ->
                    EnvelopeAllocationUi(
                        envelopeId = envelope.id,
                        name = envelope.name,
                        amountText = poundsText(
                            CarryOver.allocation(
                                previousAllocationPiastres =
                                    previousAllocations[envelope.id] ?: 0L,
                                previousSpentPiastres = previousSpent[envelope.id] ?: 0L,
                                previousAdjustmentPiastres =
                                    previousAdjustments[envelope.id] ?: 0L,
                                enabled = carryOver
                            )
                        )
                    )
                }

                MonthSetupUiState(
                    isLoading = false,
                    month = target.monthValue,
                    year = target.year,
                    salaryText = latest?.let { poundsText(it.salaryAmount) } ?: "",
                    payday = latest?.salaryDay ?: 25,
                    envelopes = rows,
                    carryOver = carryOver
                )
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    fun onSalaryChange(text: String) {
        _state.value = _state.value.copy(salaryText = text, showSalaryError = false)
    }

    /** Steps one place through the payday options, wrapping from 31 to 1 and back. */
    fun onPaydayStep(delta: Int) {
        val options = PaydayCalendar.OPTIONS
        val current = options.indexOf(_state.value.payday).takeIf { it >= 0 } ?: 0
        val next = Math.floorMod(current + delta, options.size)
        _state.value = _state.value.copy(payday = options[next])
    }

    fun onPaydayChange(payday: Int) {
        // Steps through the real options, so 31 is followed by 1 rather than clamped at 31.
        val options = PaydayCalendar.OPTIONS
        val next = if (payday in options) payday else options.first()
        _state.value = _state.value.copy(payday = next)
    }

    fun onAllocationChange(envelopeId: Long, text: String) {
        _state.value = _state.value.copy(
            envelopes = _state.value.envelopes.map { row ->
                if (row.envelopeId == envelopeId) row.copy(amountText = text) else row
            }
        )
    }

    // ==================== الأظرف ====================

    /** Opens the sheet on an envelope, or on a new one when [envelopeId] is null. */
    fun openEnvelopeSheet(envelopeId: Long? = null) {
        val row = _state.value.envelopes.firstOrNull { it.envelopeId == envelopeId }
        _state.value = _state.value.copy(
            isEnvelopeSheetOpen = true,
            editingEnvelopeId = envelopeId,
            envelopeNameText = row?.name ?: "",
            envelopeNameError = false
        )
    }

    fun dismissEnvelopeSheet() {
        _state.value = _state.value.copy(
            isEnvelopeSheetOpen = false,
            editingEnvelopeId = null,
            envelopeNameError = false
        )
    }

    fun onEnvelopeNameChange(text: String) {
        _state.value = _state.value.copy(envelopeNameText = text, envelopeNameError = false)
    }

    /**
     * Adds an envelope or renames one without leaving إعداد الشهر. The amounts he already typed
     * stay exactly where they are: only the list of envelopes changes under them.
     */
    fun saveEnvelope() {
        val current = _state.value
        // A tap that lands while the first save is still writing used to make a second
        // envelope with the same name.
        if (current.isEnvelopeSaving) return
        val name = current.envelopeNameText.trim()
        if (name.isEmpty()) {
            _state.value = current.copy(envelopeNameError = true)
            return
        }
        _state.value = current.copy(isEnvelopeSaving = true)
        viewModelScope.launch {
            try {
                val typed = current.envelopes.associate { it.envelopeId to it.amountText }
                val editing = current.editingEnvelopeId
                if (editing == null) {
                    // It belongs to the month being set up, not to the one that is open.
                    repository.createEnvelope(name, attachToOpenMonth = false)
                } else {
                    repository.renameEnvelope(editing, name)
                }
                _state.value = _state.value.copy(
                    envelopes = reloadRows(typed),
                    isEnvelopeSheetOpen = false,
                    editingEnvelopeId = null,
                    envelopeNameError = false,
                    isEnvelopeSaving = false
                )
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    envelopeNameError = true,
                    isEnvelopeSaving = false
                )
            }
        }
    }

    /** Takes an envelope out of the month being set up. The history keeps pointing at it. */
    fun deleteEnvelope(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteEnvelope(id)
                _state.value = _state.value.copy(
                    envelopes = _state.value.envelopes.filterNot { it.envelopeId == id },
                    isEnvelopeSheetOpen = false,
                    editingEnvelopeId = null
                )
            } catch (error: Exception) {
                _state.value = _state.value.copy(envelopeNameError = true)
            }
        }
    }

    /** The active envelopes, with whatever he had already typed for each of them. */
    private suspend fun reloadRows(typed: Map<Long, String>): List<EnvelopeAllocationUi> =
        repository.getActiveEnvelopes().map { envelope ->
            EnvelopeAllocationUi(
                envelopeId = envelope.id,
                name = envelope.name,
                amountText = typed[envelope.id] ?: ""
            )
        }

    /** Fills every envelope with what it had last month. */
    fun copyPreviousSettings() {
        _state.value = _state.value.copy(
            envelopes = _state.value.envelopes.map { row ->
                row.copy(
                    amountText = poundsText(
                        CarryOver.allocation(
                            previousAllocationPiastres =
                                previousAllocations[row.envelopeId] ?: 0L,
                            previousSpentPiastres = previousSpent[row.envelopeId] ?: 0L,
                            previousAdjustmentPiastres = previousAdjustments[row.envelopeId] ?: 0L,
                            enabled = _state.value.carryOver
                        )
                    )
                )
            }
        )
    }

    /**
     * Turns ترحيل الفايض on or off and refills the rows from the previous month on the spot,
     * so what he sees is what the switch does before he starts the month.
     */
    fun setCarryOver(enabled: Boolean) {
        rollover.setEnabled(enabled)
        _state.value = _state.value.copy(
            carryOver = enabled,
            envelopes = _state.value.envelopes.map { row ->
                row.copy(
                    amountText = poundsText(
                        CarryOver.allocation(
                            previousAllocationPiastres =
                                previousAllocations[row.envelopeId] ?: 0L,
                            previousSpentPiastres = previousSpent[row.envelopeId] ?: 0L,
                            previousAdjustmentPiastres = previousAdjustments[row.envelopeId] ?: 0L,
                            enabled = enabled
                        )
                    )
                )
            }
        )
    }

    /** Creates the month, then writes each envelope's allocation. */
    fun startMonth() {
        val current = _state.value
        if (current.salaryPiastres <= 0L) {
            _state.value = current.copy(showSalaryError = true)
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(isSaving = true, hasError = false)
            _state.value = try {
                val monthId = repository.createMonth(
                    year = current.year,
                    month = current.month,
                    salaryPiastres = current.salaryPiastres,
                    payday = current.payday,
                    copyFromPrevious = false
                )
                val monthRows = repository.getMonthEnvelopes(monthId)
                current.envelopes.forEach { row ->
                    val target = monthRows.firstOrNull { it.envelopeId == row.envelopeId }
                    if (target != null) {
                        repository.setEnvelopeAllocation(target.id, row.amountPiastres)
                    }
                }
                _state.value.copy(isSaving = false, savedMonthId = monthId)
            } catch (error: Exception) {
                _state.value.copy(isSaving = false, hasError = true)
            }
        }
    }

    private fun poundsText(piastres: Long): String =
        if (piastres <= 0L) "" else formatPiastres(piastres)

    class Factory(
        private val repository: HazmnyRepository,
        private val rollover: RolloverStore = RolloverStore.None
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MonthSetupViewModel(repository, rollover) as T
        }
    }
}
