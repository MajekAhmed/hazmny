package com.majek.hazmny.ui.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.prefs.AddSheetDefaults
import com.majek.hazmny.data.repository.HazmnyRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * One sheet for every spend: inside an envelope it is an envelope entry, outside them it is
 * an extra expense. Both are the repository's existing writes, so the totals a screen shows
 * afterwards are the same sums they always were.
 */
class AddTransactionViewModel(
    private val repository: HazmnyRepository,
    private val defaults: AddSheetDefaults = AddSheetDefaults.None
) : ViewModel() {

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
                // كل أظرف الشهر. اللي اتحذف قالبه بيتشال من القايمة، لكن لو ده ساب القايمة
                // فاضية والفلوس لسه في الشهر، بنعرضها زي ما هي: شاشة فاضية معناها إنه مش
                // قادر يحدد ظرف خالص، وده اللي حصل على تليفونه.
                // الشهر اللي بيتفتح تلقائي بعد يوم القبض ممكن يبقى من غير صفوف أظرف، فالشيت
                // كان بيقول «مفيش أظرف في الشهر ده» والرئيسية في نفس اللحظة بتقول «أظرف 7,160».
                // نفس الإصلاح اللي تاب الأظرف بيعمله بيتعمل هنا قبل ما نقول مفيش.
                val allEnvelopes = repository.getEnvelopeBalances(month.id).ifEmpty {
                    repository.joinMissingEnvelopesIntoLatestMonth()
                    repository.getEnvelopeBalances(month.id)
                }
                val choices = allEnvelopes.filterNot { it.isStopped }.ifEmpty { allEnvelopes }
                    .map {
                        EnvelopeChoiceUi(
                            monthEnvelopeId = it.monthEnvelopeId,
                            name = it.name,
                            remainingPiastres = it.allocatedPiastres - it.spentPiastres -
                                it.adjustmentPiastres
                        )
                    }
                _state.value.copy(
                    isLoading = false,
                    hasMonth = true,
                    isMonthClosed = month.isClosed,
                    envelopes = choices,
                    // الترتيب (سنة، شهر، يوم القبض): بالعكس بيرمي DateTimeException والشيت بيفضل فاضي.
                    monthStart = PaydayCalendar.startOf(month.year, month.month, month.salaryDay),
                    // Opens on the envelope and the payment method he used last, so a spend
                    // he records the same way every day takes no choosing at all.
                    selectedEnvelopeId = _state.value.selectedEnvelopeId
                        ?: resolveInitialEnvelope(choices, defaults.lastEnvelopeName())
                            ?.monthEnvelopeId,
                    paymentMethod = _state.value.paymentMethod ?: defaults.lastPaymentMethod()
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
    /**
     * The sheet can outlive midnight: the ViewModel is kept while the screen is in the back
     * stack, so the day it saves to is read fresh instead of from the day it was built.
     */
    fun refreshToday() {
        val today = LocalDate.now()
        if (today != _state.value.today) {
            _state.value = _state.value.copy(today = today)
        }
    }

    fun selectDateChoice(choice: DateChoice) {
        _state.value = _state.value.copy(dateChoice = choice, showError = false)
    }

    /** A day he picked himself. It never leaves the open month's own window. */
    fun pickDate(date: LocalDate) {
        val current = _state.value
        val safe = when {
            date.isAfter(current.today) -> current.today
            date.isBefore(current.monthStart) -> current.monthStart
            else -> date
        }
        _state.value = current.copy(
            dateChoice = DateChoice.PICKED,
            pickedDate = safe,
            showError = false
        )
    }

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
                val today = LocalDate.now()
                val yesterday = today.minusDays(1)
                val date = when (current.dateChoice) {
                    DateChoice.TODAY -> today
                    DateChoice.YESTERDAY ->
                        if (yesterday.isBefore(current.monthStart)) today else yesterday
                    DateChoice.PICKED -> {
                        val picked = current.pickedDate ?: today
                        when {
                            picked.isBefore(current.monthStart) -> current.monthStart
                            picked.isAfter(today) -> today
                            else -> picked
                        }
                    }
                }
                if (current.target == AddTarget.Extra) {
                    val month = repository.getLatestMonth()
                    if (month == null) {
                        _state.value = _state.value.copy(isSaving = false, hasMonth = false)
                        return@launch
                    }
                    repository.addExtraExpense(
                        month.id, description, amount, date = date,
                        paymentMethod = current.paymentMethod
                    )
                } else {
                    repository.addEnvelopeEntry(
                        monthEnvelopeId = requireNotNull(current.selectedEnvelopeId),
                        description = description,
                        amountPiastres = amount,
                        date = date,
                        paymentMethod = current.paymentMethod
                    )
                }
                // Remembered only after the write landed, so a failed save teaches nothing.
                defaults.remember(
                    envelopeName = if (current.target == AddTarget.Envelope) {
                        current.selectedEnvelope?.name
                    } else {
                        defaults.lastEnvelopeName()
                    },
                    paymentMethod = current.paymentMethod
                )
                _state.value = _state.value.copy(
                    isSaving = false,
                    amountText = "",
                    descriptionText = "",
                    paymentMethod = null,
                    dateChoice = DateChoice.TODAY,
                    pickedDate = null,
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

    class Factory(
        private val repository: HazmnyRepository,
        private val defaults: AddSheetDefaults = AddSheetDefaults.None
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddTransactionViewModel(repository, defaults) as T
        }
    }
}
