package com.majek.hazmny.ui.addtransaction

import com.majek.hazmny.ui.monthsetup.parsePiastres

/** One envelope he can spend from, with what is left in it. */
data class EnvelopeChoiceUi(
    val monthEnvelopeId: Long,
    val name: String,
    val remainingPiastres: Long
)

/** Where the money comes out of: an envelope, or the month itself. */
enum class AddTarget { Envelope, Extra }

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
    val showError: Boolean = false,
    /** The reason behind [showError], when there is one to show. */
    val errorDetail: String? = null,
    val isSaving: Boolean = false,
    /** Bumped after a save so the caller can refresh and close. */
    val savedCount: Int = 0
) {
    val amountPiastres: Long get() = parsePiastres(amountText)

    val selectedEnvelope: EnvelopeChoiceUi?
        get() = envelopes.firstOrNull { it.monthEnvelopeId == selectedEnvelopeId }

    val canSave: Boolean
        get() = !isSaving && amountPiastres > 0L && descriptionText.isNotBlank() &&
            (target == AddTarget.Extra || selectedEnvelopeId != null)
}
