package com.majek.hazmny.ui.addtransaction

import com.majek.hazmny.ui.format.AmountMath
import java.time.LocalDate

/** One envelope he can spend from, with what is left in it. */
data class EnvelopeChoiceUi(
    val monthEnvelopeId: Long,
    val name: String,
    val remainingPiastres: Long
)

/** Where the money comes out of: an envelope, or the month itself. */
enum class AddTarget { Envelope, Extra }

/** Which day the spend belongs to: today, yesterday, or a day he picked himself. */
enum class DateChoice { TODAY, YESTERDAY, PICKED }

/** The add sheet's whole state. Nothing is written until [canSave] and he taps حفظ. */
data class AddTransactionUiState(
    val isLoading: Boolean = true,
    val hasMonth: Boolean = false,
    val isMonthClosed: Boolean = false,
    val envelopes: List<EnvelopeChoiceUi> = emptyList(),
    val target: AddTarget = AddTarget.Envelope,
    val selectedEnvelopeId: Long? = null,
    val amountText: String = "",
    val descriptionText: String = "",
    /** PaymentMethod.CASH / ONLINE / CARD, or null while he has not said. */
    val paymentMethod: String? = null,
    val dateChoice: DateChoice = DateChoice.TODAY,
    /** The day he picked, when [dateChoice] is PICKED. */
    val pickedDate: LocalDate? = null,
    /** Today, carried in the state so the sheet and its tests agree on what «النهاردة» is. */
    val today: LocalDate = LocalDate.now(),
    /** The first day of the open month's own window (a payday month starts on the payday). */
    val monthStart: LocalDate = LocalDate.now().withDayOfMonth(1),
    val showError: Boolean = false,
    /** The reason behind [showError], when there is one to show. */
    val errorDetail: String? = null,
    val isSaving: Boolean = false,
    /** Bumped after a save so the caller can refresh and close. */
    val savedCount: Int = 0
) {
    val amountPiastres: Long get() = AmountMath.evaluate(amountText) ?: 0L

    /** The result of a sum he typed, so the sheet can show «= 75» under the field. */
    val amountPreviewPiastres: Long?
        get() = if (AmountMath.hasOperator(amountText)) AmountMath.evaluate(amountText) else null

    val selectedEnvelope: EnvelopeChoiceUi?
        get() = envelopes.firstOrNull { it.monthEnvelopeId == selectedEnvelopeId }

    /** Yesterday is only offered inside this month: a spend cannot be written into a closed one. */
    val canPickYesterday: Boolean
        get() = !today.minusDays(1).isBefore(monthStart)

    val chosenDate: LocalDate
        get() = when (dateChoice) {
            DateChoice.TODAY -> today
            DateChoice.YESTERDAY -> if (canPickYesterday) today.minusDays(1) else today
            DateChoice.PICKED -> pickedDate ?: today
        }

    val canSave: Boolean
        get() = !isSaving && amountPiastres > 0L && descriptionText.isNotBlank() &&
            (target == AddTarget.Extra || selectedEnvelopeId != null)
}

/**
 * The envelope the sheet opens on: the one he used last, if it is still in this month's list,
 * otherwise the first. Never null while the month has envelopes.
 */
fun resolveInitialEnvelope(
    choices: List<EnvelopeChoiceUi>,
    lastName: String?
): EnvelopeChoiceUi? =
    choices.firstOrNull { it.name == lastName } ?: choices.firstOrNull()
