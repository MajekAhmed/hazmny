package com.majek.hazmny.ui.model

/**
 * One envelope inside a month, ready to draw: allocation, spent and what is
 * left, all in piastres. Shared by every screen that lists envelopes
 * (الرئيسية، الأظرف) so the maths and the colour rules stay in one place.
 */
data class EnvelopeRow(
    val monthEnvelopeId: Long,
    val name: String,
    /** What the envelope is measured against: its بنود sum, else the manual amount. */
    val allocatedPiastres: Long,
    /** Sum of the envelope's بنود; 0 when it has none. */
    val itemTotalPiastres: Long = 0L,
    val spentPiastres: Long,
    /** True when the envelope template was deleted but this month still used it. */
    val isStopped: Boolean = false,
    val templateId: Long = 0L,
    val iconKey: String? = null,
    val colorKey: String? = null,
    /** What the same envelope spent last month; null when there was no month to compare. */
    val previousSpentPiastres: Long? = null
) {
    val remainingPiastres: Long get() = allocatedPiastres - spentPiastres

    /** More (+) or less (-) than last month, in piastres; null when there is nothing to compare. */
    val spendDeltaPiastres: Long?
        get() = previousSpentPiastres?.let { spentPiastres - it }

    /** 0f..1f, clamped, for the progress bar. */
    val progress: Float
        get() = if (allocatedPiastres <= 0L) 0f
        else (spentPiastres.toFloat() / allocatedPiastres.toFloat()).coerceIn(0f, 1f)

    /** PROJECT.md §8: a zero allocation is shown as غير مفعّل. */
    val isEnabled: Boolean get() = allocatedPiastres > 0L
}

/** How close an envelope is to its allocation, for the «running low» pill. */
enum class EnvelopeWarning { NEAR_LIMIT, CRITICAL }

/**
 * PROJECT.md §8's warning, moved off the progress bar: 70% spent or more is worth
 * saying, 90% or more is urgent. Null when nothing is allocated, because such an
 * envelope is already labelled غير مفعّل.
 */
val EnvelopeRow.warning: EnvelopeWarning?
    get() = when {
        !isEnabled -> null
        progress >= 0.9f -> EnvelopeWarning.CRITICAL
        progress >= 0.7f -> EnvelopeWarning.NEAR_LIMIT
        else -> null
    }
