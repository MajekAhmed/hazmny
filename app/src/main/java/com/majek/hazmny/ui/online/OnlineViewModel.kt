package com.majek.hazmny.ui.online

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.R
import com.majek.hazmny.data.reminder.OnlineReminders
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.components.PendingUndo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.majek.hazmny.ui.monthsetup.parsePiastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Screen 5 — الأون لاين. The paid state is per month, so this loads the month's
 * payment rows rather than the obligation list: the same obligation appears once
 * per month, with its own mark.
 */
class OnlineViewModel(
    private val repository: HazmnyRepository,
    /** Only to book the reminder alarm; a test builds the ViewModel without it. */
    private val appContext: Context? = null
) : ViewModel() {

    /** The obligation a delete can still be taken back from, and its timer. */
    private var undoJob: Job? = null

    private val _state = MutableStateFlow(OnlineUiState())
    val state: StateFlow<OnlineUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val month = repository.getLatestMonth()
                if (month == null) {
                    OnlineUiState(isLoading = false, hasMonth = false)
                } else {
                    // كل التزامات الشهر ومعاها ظرفها: الالتزام بند جوه ظرفه، والشاشة دي
                    // بقت مكان إدارة الالتزام نفسه.
                    val rows = repository.getBillsWithEnvelopeNames(month.id).map { row ->
                        OnlineRow(
                            paymentId = row.paymentId,
                            obligationId = row.obligationId,
                            name = row.name,
                            amountPiastres = row.amountPiastres,
                            category = "",
                            paymentTool = "",
                            isPaid = row.isPaid,
                            envelopeName = row.envelopeName
                        )
                    }
                    val decisions = repository.getMergeDecisions(month.id).map { row ->
                        MergeDecisionRow(
                            obligationId = row.obligationId,
                            name = row.name,
                            onlineAmountPiastres = row.onlineAmountPiastres,
                            envelopeAmountPiastres = row.envelopeAmountPiastres,
                            envelopeName = row.envelopeName
                        )
                    }
                    val installments = repository.getInstallments()
                    // قايمة الأظرف للاختيار في الشيت: الظرف اختياري، واللي مش مختار بيتحمل
                    // على الشهر نفسه.
                    val envelopeOptions = repository.getActiveEnvelopes().map { it.id to it.name }
                    OnlineUiState(
                        isLoading = false,
                        hasMonth = true,
                        month = month.displayMonth,
                        year = month.displayYear,
                        isMonthClosed = month.isClosed,
                        rows = rows,
                        decisions = decisions,
                        installmentCount = installments.size,
                        installmentMonthlyPiastres = installments.sumOf { it.amount },
                        envelopeOptions = envelopeOptions
                    )
                }
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    // ==================== الالتزام نفسه ====================

    fun openNewObligation() {
        if (_state.value.isMonthClosed) return
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingObligationId = null,
            nameText = "",
            amountText = "",
            categoryText = "",
            toolText = "",
            sheetError = false,
            reminderOn = true,
            reminderAtMillis = null,
            reminderPastError = false,
            envelopeId = null
        )
    }

    /** Opens the sheet on the obligation behind one of this month's rows. */
    fun openObligation(obligationId: Long) {
        if (_state.value.isMonthClosed) return
        viewModelScope.launch {
            val obligation = repository.getOnlineObligations()
                .firstOrNull { it.id == obligationId } ?: return@launch
            _state.value = _state.value.copy(
                isSheetOpen = true,
                editingObligationId = obligation.id,
                nameText = obligation.name,
                amountText = (obligation.amount / 100L).toString(),
                categoryText = obligation.category,
                toolText = obligation.paymentTool,
                sheetError = false,
                reminderOn = obligation.reminderAtMillis != null,
                reminderAtMillis = obligation.reminderAtMillis,
                reminderPastError = false,
                envelopeId = obligation.envelopeId
            )
        }
    }

    /** الظرف اختياري: «من غير ظرف» معناها null. */
    fun onEnvelopeChange(envelopeId: Long?) {
        _state.value = _state.value.copy(envelopeId = envelopeId)
    }

    private fun monthStartReminder(): Long {
        val firstOfNextMonth = java.time.LocalDate.now().withDayOfMonth(1).plusMonths(1)
        return firstOfNextMonth.atTime(9, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun dismissSheet() {
        _state.value = _state.value.copy(isSheetOpen = false, editingObligationId = null, sheetError = false)
    }

    fun onNameChange(text: String) {
        _state.value = _state.value.copy(nameText = text, sheetError = false)
    }

    fun onAmountChange(text: String) {
        _state.value = _state.value.copy(amountText = text, sheetError = false)
    }

    fun onCategoryChange(text: String) {
        _state.value = _state.value.copy(categoryText = text)
    }

    fun onToolChange(text: String) {
        _state.value = _state.value.copy(toolText = text)
    }

    /**
     * The reminder switch. Turning it on starts at nine in the evening, today if that
     * has not gone by yet and tomorrow if it has, so the field never opens on a moment
     * that already passed; every part of it stays his to change.
     */
    fun toggleReminder() {
        val current = _state.value
        _state.value = if (current.reminderOn) {
            current.copy(reminderOn = false, reminderAtMillis = null, reminderPastError = false)
        } else {
            current.copy(
                reminderOn = true,
                reminderAtMillis = current.reminderAtMillis ?: defaultReminderMillis(),
                reminderPastError = false
            )
        }
    }

    fun setReminderDate(year: Int, month: Int, day: Int) {
        val current = _state.value
        val zone = ZoneId.systemDefault()
        val time = Instant.ofEpochMilli(current.reminderAtMillis ?: defaultReminderMillis())
            .atZone(zone)
        val at = LocalDate.of(year, month, day).atTime(time.hour, time.minute)
        _state.value = current.copy(
            reminderAtMillis = at.atZone(zone).toInstant().toEpochMilli(),
            reminderPastError = false
        )
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val current = _state.value
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(current.reminderAtMillis ?: defaultReminderMillis())
            .atZone(zone)
            .toLocalDate()
        val at = date.atTime(hour, minute)
        _state.value = current.copy(
            reminderAtMillis = at.atZone(zone).toInstant().toEpochMilli(),
            reminderPastError = false
        )
    }

    private fun defaultReminderMillis(): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var at = now.toLocalDate().atTime(21, 0)
        if (!at.isAfter(now)) at = at.plusDays(1)
        return at.atZone(zone).toInstant().toEpochMilli()
    }

    fun saveObligation() {
        val current = _state.value
        val amount = parsePiastres(current.amountText)
        if (current.nameText.isBlank() || amount <= 0L) {
            _state.value = current.copy(sheetError = true)
            return
        }
        // «يفكرني أول الشهر»: أول يوم في الشهر الجاي الساعة ٩. مش تاريخ وساعة بيختارهم.
        val reminderAt = if (current.reminderOn) monthStartReminder() else null
        viewModelScope.launch {
            try {
                val savedId = if (current.editingObligationId == null) {
                    repository.createOnlineObligation(
                        name = current.nameText,
                        amountPiastres = amount,
                        category = current.categoryText,
                        paymentTool = current.toolText,
                        reminderAtMillis = reminderAt,
                        envelopeId = current.envelopeId
                    )
                } else {
                    repository.updateOnlineObligation(
                        id = current.editingObligationId,
                        name = current.nameText,
                        amountPiastres = amount,
                        category = current.categoryText,
                        paymentTool = current.toolText,
                        reminderAtMillis = reminderAt,
                        envelopeId = current.envelopeId
                    )
                    current.editingObligationId
                }
                bookReminder(savedId, current.nameText, amount, reminderAt)
                _state.value = _state.value.copy(isSheetOpen = false, editingObligationId = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    fun deleteObligation(id: Long) {
        viewModelScope.launch {
            try {
                repository.softDeleteOnlineObligation(id)
                appContext?.let { OnlineReminders.cancel(it, id) }
                _state.value = _state.value.copy(
                    isSheetOpen = false,
                    editingObligationId = null,
                    undo = PendingUndo(id, R.string.undo_deleted_obligation)
                )
                refresh()
                holdUndo()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    /** Puts the deleted obligation back, with its payment rows where they were. */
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

    /** Books, or drops, the alarm that goes with one saved obligation. */
    private fun bookReminder(id: Long, name: String, amountPiastres: Long, atMillis: Long?) {
        val context = appContext ?: return
        if (atMillis == null) {
            OnlineReminders.cancel(context, id)
        } else {
            OnlineReminders.schedule(context, id, name.trim(), amountPiastres, atMillis)
        }
    }

    /** The obligation already holds its reminder; this only books it again. */
    private suspend fun bookStoredReminder(obligationId: Long) {
        val context = appContext ?: return
        val obligation = repository.getOnlineObligations().firstOrNull { it.id == obligationId }
        val at = obligation?.reminderAtMillis
        if (obligation == null || at == null) {
            OnlineReminders.cancel(context, obligationId)
        } else {
            OnlineReminders.schedule(context, obligation.id, obligation.name, obligation.amount, at)
        }
    }

    private fun holdUndo() {
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(UNDO_MILLIS)
            _state.value = _state.value.copy(undo = null)
        }
    }

    companion object {
        private const val UNDO_MILLIS = 6_000L
    }

    /** Marking is per month: last month's payment does not mark this month's. */
    fun togglePaid(paymentId: Long) {
        val row = _state.value.rows.firstOrNull { it.paymentId == paymentId } ?: return
        viewModelScope.launch {
            try {
                repository.markOnlinePaid(paymentId, !row.isPaid)
                if (appContext != null) {
                    if (!row.isPaid) {
                        // Paid: nothing left to be reminded about this month.
                        OnlineReminders.cancel(appContext, row.obligationId)
                    } else {
                        // Taken back to unpaid: the reminder he set comes back with it.
                        bookStoredReminder(row.obligationId)
                    }
                }
                refresh()
            } catch (error: Exception) {
                // A closed month refuses the write; the screen already shows it read-only.
            }
        }
    }

    class Factory(
        private val repository: HazmnyRepository,
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnlineViewModel(repository, appContext) as T
        }
    }
}
