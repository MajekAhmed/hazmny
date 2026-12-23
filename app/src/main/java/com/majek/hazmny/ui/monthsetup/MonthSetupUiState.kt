package com.majek.hazmny.ui.monthsetup

import com.majek.hazmny.data.PaydayCalendar

/**
 * State of screen 2 — إعداد الشهر. Everything the screen draws lives here so the
 * screen stays stateless and can be rendered off-device.
 */
data class MonthSetupUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val month: Int = 1,
    val year: Int = 2026,
    val salaryText: String = "",
    val payday: Int = 25,
    val envelopes: List<EnvelopeAllocationUi> = emptyList(),
    val isSaving: Boolean = false,
    val savedMonthId: Long? = null,
    val showSalaryError: Boolean = false,
    // Adding or renaming an envelope without leaving the month he is setting up.
    val isEnvelopeSheetOpen: Boolean = false,
    val editingEnvelopeId: Long? = null,
    val envelopeNameText: String = "",
    val envelopeNameError: Boolean = false,
    /** A save is in flight: a second tap on حفظ must not make a second envelope. */
    val isEnvelopeSaving: Boolean = false,
    /** ترحيل فايض الشهر اللي فات: مقفول افتراضياً، وبيتحفظ زي ما اختاره. */
    val carryOver: Boolean = false
) {
    val salaryPiastres: Long get() = parsePiastres(salaryText)

    /**
     * The name this month will carry, by the same rule the rest of the app uses: the month it is
     * spent in. A month starting on 25 December is «يناير», so the setup screen and the dashboard
     * can never disagree about what the month is called.
     */
    val label: java.time.YearMonth get() = PaydayCalendar.labelOf(year, month, payday)

    val totalAllocatedPiastres: Long get() = envelopes.sumOf { it.amountPiastres }

    val canStart: Boolean get() = !isSaving && salaryPiastres > 0L
}

/** One editable envelope row: the envelope and the amount typed for this month. */
data class EnvelopeAllocationUi(
    val envelopeId: Long,
    val name: String,
    val amountText: String
) {
    val amountPiastres: Long get() = parsePiastres(amountText)
}

/** Paydays are any day 1..31: the month runs from the payday to the day before the next one. */
val PAYDAY_OPTIONS: List<Int> = PaydayCalendar.OPTIONS
const val MIN_PAYDAY = 1
const val MAX_PAYDAY = 31

/**
 * "8,500" / "8500" / "8,500.50" -> piastres. Anything unparsable counts as zero,
 * which the screen treats as "not entered yet" rather than an error.
 */
fun parsePiastres(text: String): Long {
    val cleaned = text.replace("٬", "").replace(",", "").replace("٫", ".").trim()
    if (cleaned.isEmpty()) return 0L
    val value = cleaned.toDoubleOrNull() ?: return 0L
    if (value <= 0.0) return 0L
    return Math.round(value * 100.0)
}
