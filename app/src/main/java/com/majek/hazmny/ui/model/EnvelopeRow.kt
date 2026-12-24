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
    /** تسوية moves the balance without counting as spending. */
    val adjustmentPiastres: Long = 0L,
    /** True when the envelope template was deleted but this month still used it. */
    val isStopped: Boolean = false,
    val templateId: Long = 0L,
    val iconKey: String? = null,
    val colorKey: String? = null,
    /** What the same envelope spent last month; null when there was no month to compare. */
    val previousSpentPiastres: Long? = null
) {
    val remainingPiastres: Long
        get() = allocatedPiastres - spentPiastres - adjustmentPiastres

    /** More (+) or less (-) than last month, in piastres; null when there is nothing to compare. */
    val spendDeltaPiastres: Long?
        get() = previousSpentPiastres?.let { spentPiastres - it }

    /** 0f..1f, clamped, for the progress bar's width. */
    val progress: Float
        get() = if (allocatedPiastres <= 0L) 0f
        else (spentPiastres.toFloat() / allocatedPiastres.toFloat()).coerceIn(0f, 1f)

    /**
     * The unclamped share, so «غطّى المخصص» and «عدّاه» can be told apart. 1.15 means he
     * spent 15% more than the envelope had, which a clamped 1.0f would hide.
     */
    val ratio: Float
        get() = if (allocatedPiastres <= 0L) 0f
        else (spentPiastres + adjustmentPiastres).toFloat() / allocatedPiastres.toFloat()

    /** PROJECT.md §8: a zero allocation is shown as غير مفعّل. */
    val isEnabled: Boolean get() = allocatedPiastres > 0L
}

/** How close an envelope is to its allocation, for the «running low» pill. */
enum class EnvelopeWarning { NEAR_LIMIT, OVER }

/**
 * 70% spent or more is worth saying, and 100% or more means the allocation is covered.
 * Null when nothing is allocated, because such an envelope is already labelled غير مفعّل.
 * The thresholds live in [com.majek.hazmny.ui.style.EnvelopeStatus] so the bar and the
 * words can never disagree.
 */
val EnvelopeRow.warning: EnvelopeWarning?
    get() = if (!isEnabled) null
    else com.majek.hazmny.ui.style.EnvelopeStatus.warning(remainingPiastres, ratio)
