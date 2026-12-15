package com.majek.hazmny.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.StarterEnvelopes
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.format.formatPiastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * The four onboarding steps. Each step writes into the tables the rest of the app already reads,
 * so leaving the wizard at any point leaves a working app rather than half a setup:
 *
 * 1. salary and payday → the month itself (a dashboard needs nothing else)
 * 2. envelope split → the month's allocations
 * 3. monthly obligations → the obligation list and this month's rows
 * 4. installments → the installment list, which is the same table with an end month
 */
class OnboardingViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private var loaded = false

    fun load(startStep: Int = 1) {
        if (loaded) {
            _state.value = _state.value.copy(step = startStep.coerceIn(1, ONBOARDING_STEPS))
            return
        }
        viewModelScope.launch {
            _state.value = try {
                val latest = repository.getLatestMonth()
                loaded = true
                // A brand-new install has no envelopes at all, and the split step is useless
                // without them: the app starts the set the mockup draws, once, and only while
                // there is nothing else to protect (no month, no envelope).
                if (StarterEnvelopes.shouldSeed(
                        envelopeCount = repository.getActiveEnvelopes().size,
                        monthCount = repository.getAllMonths().size
                    )
                ) {
                    StarterEnvelopes.SET.forEach { starter ->
                        repository.createEnvelope(name = starter.name, icon = starter.icon)
                    }
                }
                OnboardingUiState(
                    step = startStep.coerceIn(1, ONBOARDING_STEPS),
                    salaryText = latest?.let { formatPiastres(it.salaryAmount) } ?: "",
                    payday = latest?.salaryDay ?: PaydayCalendar.DEFAULT,
                    envelopes = repository.getActiveEnvelopes().map {
                        OnboardingEnvelopeRow(envelopeId = it.id, name = it.name, icon = it.icon)
                    }
                )
            } catch (error: Exception) {
                OnboardingUiState(error = error.message)
            }
        }
    }

    fun onSalaryChange(text: String) {
        _state.value = _state.value.copy(salaryText = text, error = null)
    }

    fun onPaydayChange(payday: Int) {
        if (PaydayCalendar.isValid(payday)) _state.value = _state.value.copy(payday = payday)
    }

    fun onEnvelopeAmount(envelopeId: Long, text: String) {
        _state.value = _state.value.copy(
            envelopes = _state.value.envelopes.map { row ->
                if (row.envelopeId == envelopeId) row.copy(amountText = text) else row
            }
        )
    }

    /**
     * One tap fills every envelope and lands exactly on the salary: the weights are shares of the
     * whole, each row is floored to the piastre, and the remainder goes to the biggest row so the
     * total is the salary to the piastre, never a pound over or under.
     */
    fun suggestSplit() {
        val salary = _state.value.salaryPiastres
        val rows = _state.value.envelopes
        if (salary <= 0L || rows.isEmpty()) return

        val weights = listOf(42, 10, 11, 9, 11, 7, 10)
        val used = weights.take(rows.size)
        val total = used.sum().toLong().coerceAtLeast(1L)

        val amounts = used.map { (salary * it) / total }.toMutableList()
        val remainder = salary - amounts.sum()
        val biggest = amounts.indices.maxByOrNull { amounts[it] } ?: 0
        amounts[biggest] = amounts[biggest] + remainder

        val extra = rows.size - used.size
        val filled = rows.mapIndexed { index, row ->
            val piastres = if (index < amounts.size) amounts[index] else 0L
            row.copy(amountText = if (piastres > 0) formatPiastres(piastres) else "")
        }
        _state.value = _state.value.copy(envelopes = filled)
        if (extra > 0) {
            _state.value = _state.value.copy(
                error = "الأظرف الزيادة سبتها فاضية — وزّع عليها اللي تحبه"
            )
        }
    }

    fun addObligation(name: String = "") {
        _state.value = _state.value.copy(
            obligations = _state.value.obligations + OnboardingObligationRow(name = name)
        )
    }

    fun onObligationName(index: Int, text: String) {
        _state.value = _state.value.copy(
            obligations = _state.value.obligations.mapIndexed { i, row ->
                if (i == index) row.copy(name = text) else row
            }
        )
    }

    fun onObligationAmount(index: Int, text: String) {
        _state.value = _state.value.copy(
            obligations = _state.value.obligations.mapIndexed { i, row ->
                if (i == index) row.copy(amountText = text) else row
            }
        )
    }

    fun removeObligation(index: Int) {
        _state.value = _state.value.copy(
            obligations = _state.value.obligations.filterIndexed { i, _ -> i != index }
        )
    }

    fun addInstallment() {
        _state.value = _state.value.copy(
            installments = _state.value.installments + OnboardingInstallmentRow(name = "")
        )
    }

    fun onInstallmentName(index: Int, text: String) {
        _state.value = _state.value.copy(
            installments = _state.value.installments.mapIndexed { i, row ->
                if (i == index) row.copy(name = text) else row
            }
        )
    }

    fun onInstallmentAmount(index: Int, text: String) {
        _state.value = _state.value.copy(
            installments = _state.value.installments.mapIndexed { i, row ->
                if (i == index) row.copy(amountText = text) else row
            }
        )
    }

    fun onInstallmentMonths(index: Int, text: String) {
        _state.value = _state.value.copy(
            installments = _state.value.installments.mapIndexed { i, row ->
                if (i == index) row.copy(monthsText = text.filter { ch -> ch.isDigit() }.take(3)) else row
            }
        )
    }

    fun removeInstallment(index: Int) {
        _state.value = _state.value.copy(
            installments = _state.value.installments.filterIndexed { i, _ -> i != index }
        )
    }

    /** «التالي»: saves the step it is leaving, then moves on. */
    fun next() {
        val current = _state.value
        viewModelScope.launch {
            _state.value = current.copy(isSaving = true, error = null)
            val saved = when (current.step) {
                1 -> saveSalary()
                2 -> saveSplit()
                3 -> saveObligations()
                else -> saveInstallments()
            }
            if (saved) {
                if (current.step >= ONBOARDING_STEPS) {
                    _state.value = _state.value.copy(isSaving = false, finished = true)
                } else {
                    _state.value = _state.value.copy(isSaving = false, step = current.step + 1)
                }
            } else {
                _state.value = _state.value.copy(isSaving = false)
            }
        }
    }

    /** «تخطي الخطوة»: leaves this step as it is and moves on. */
    fun skipStep() {
        val current = _state.value
        if (current.step >= ONBOARDING_STEPS) {
            _state.value = current.copy(finished = true)
        } else {
            _state.value = current.copy(step = current.step + 1, error = null)
        }
    }

    /**
     * «تخطي الكل»: the month is the one thing the app cannot work without, so it is saved if the
     * form holds a salary; everything else is left for the checklist on the dashboard.
     */
    fun skipAll() {
        val current = _state.value
        viewModelScope.launch {
            _state.value = current.copy(isSaving = true, error = null)
            if (current.monthId == null && current.salaryPiastres > 0L) saveSalary()
            _state.value = _state.value.copy(isSaving = false, finished = true)
        }
    }

    private suspend fun saveSalary(): Boolean {
        val current = _state.value
        if (current.salaryPiastres <= 0L) {
            _state.value = current.copy(error = "اكتب الراتب الأول — من غيره مفيش شهر يبدأ")
            return false
        }
        return try {
            val target = targetMonth()
            val id = repository.createMonth(
                year = target.year,
                month = target.monthValue,
                salaryPiastres = current.salaryPiastres,
                payday = current.payday,
                copyFromPrevious = true
            )
            _state.value = _state.value.copy(monthId = id)
            true
        } catch (error: Exception) {
            _state.value = _state.value.copy(error = error.message)
            false
        }
    }

    private suspend fun saveSplit(): Boolean {
        val monthId = _state.value.monthId ?: saveSalary().let { if (it) _state.value.monthId else null }
            ?: return false
        return try {
            val rows = repository.getMonthEnvelopes(monthId)
            _state.value.envelopes.forEach { row ->
                val target = rows.firstOrNull { it.envelopeId == row.envelopeId } ?: return@forEach
                repository.setEnvelopeAllocation(target.id, row.amountPiastres)
            }
            true
        } catch (error: Exception) {
            _state.value = _state.value.copy(error = error.message)
            false
        }
    }

    private suspend fun saveObligations(): Boolean = try {
        _state.value.obligations.filter { it.isComplete }.forEach { row ->
            repository.createOnlineObligation(
                name = row.name,
                amountPiastres = row.amountPiastres,
                category = "",
                paymentTool = ""
            )
        }
        true
    } catch (error: Exception) {
        _state.value = _state.value.copy(error = error.message)
        false
    }

    private suspend fun saveInstallments(): Boolean = try {
        _state.value.installments.filter { it.isComplete }.forEach { row ->
            repository.createInstallment(
                name = row.name,
                amountPiastres = row.amountPiastres,
                months = row.months,
                paymentTool = ""
            )
        }
        true
    } catch (error: Exception) {
        _state.value = _state.value.copy(error = error.message)
        false
    }

    /** The month being set up: the one the label rule points at for today. */
    private fun targetMonth(): YearMonth {
        val today = LocalDate.now()
        val payday = _state.value.payday
        val thisMonthStart = PaydayCalendar.startOf(today.year, today.monthValue, payday)
        return if (today >= thisMonthStart) {
            YearMonth.of(today.year, today.monthValue)
        } else {
            YearMonth.of(today.year, today.monthValue).minusMonths(1)
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            OnboardingViewModel(repository) as T
    }
}
