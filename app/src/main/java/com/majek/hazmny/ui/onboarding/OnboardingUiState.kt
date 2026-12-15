package com.majek.hazmny.ui.onboarding

import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.ui.monthsetup.parsePiastres

/**
 * State of the onboarding wizard: four steps, each one writing into the same tables the rest of
 * the app uses. Everything the screen draws lives here, so the screen stays stateless.
 */
data class OnboardingUiState(
    val step: Int = 1,
    val salaryText: String = "",
    val payday: Int = PaydayCalendar.DEFAULT,
    val envelopes: List<OnboardingEnvelopeRow> = emptyList(),
    val obligations: List<OnboardingObligationRow> = emptyList(),
    val installments: List<OnboardingInstallmentRow> = emptyList(),
    val monthId: Long? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
    val finished: Boolean = false
) {
    val salaryPiastres: Long get() = parsePiastres(salaryText)
    val allocatedPiastres: Long get() = envelopes.sumOf { it.amountPiastres }
    val obligationsTotalPiastres: Long get() = obligations.sumOf { it.amountPiastres }
    val installmentsTotalPiastres: Long get() = installments.sumOf { it.amountPiastres }

    /** The month can only exist once it has a salary; without it there is nothing to budget. */
    val canSaveSalary: Boolean get() = !isSaving && salaryPiastres > 0L
    val splitBalanced: Boolean get() = salaryPiastres > 0L && allocatedPiastres == salaryPiastres
}

data class OnboardingEnvelopeRow(
    val envelopeId: Long,
    val name: String,
    val amountText: String = "",
    /** The icon the envelope was saved with, so the row shows the envelope, not its position. */
    val icon: String? = null
) {
    val amountPiastres: Long get() = parsePiastres(amountText)
}

data class OnboardingObligationRow(
    val name: String,
    val amountText: String = ""
) {
    val amountPiastres: Long get() = parsePiastres(amountText)
    val isComplete: Boolean get() = name.isNotBlank() && amountPiastres > 0L
}

data class OnboardingInstallmentRow(
    val name: String,
    val amountText: String = "",
    val monthsText: String = ""
) {
    val amountPiastres: Long get() = parsePiastres(amountText)
    val months: Int get() = monthsText.filter { it.isDigit() }.toIntOrNull() ?: 0
    val isComplete: Boolean get() = name.isNotBlank() && amountPiastres > 0L && months in 1..120
}

/** The chips the obligations step offers: a name and a nudge, never a made-up amount. */
val OBLIGATION_SUGGESTIONS: List<String> = listOf(
    "غاز", "مياه", "جمعية", "صيانة العربية", "مدرسين", "اشتراك تطبيقات", "تأمين طبي", "كهربا", "نت", "موبايل"
)

const val ONBOARDING_STEPS = 4
