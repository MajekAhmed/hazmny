package com.majek.hazmny.ui.style

import androidx.compose.ui.graphics.Color
import com.majek.hazmny.theme.EmeraldGreen
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.ui.model.EnvelopeWarning

/**
 * واحد للاتنين: لون الشريط وكلمة الشارة من نفس الأرقام، فمستحيل يقولوا حاجتين متضادتين.
 *
 * - أقل من ٧٠٪: أخضر، ومفيش شارة أصلاً.
 * - من ٧٠٪ لأقل من ١٠٠٪: برتقالي، والشارة «قرب يخلص».
 * - ١٠٠٪ بالظبط: أحمر، والشارة «خلص».
 * - أكتر من ١٠٠٪: أحمر، والشارة «متجاوز».
 */
object EnvelopeStatus {

    const val NEAR_LIMIT = 0.70f
    const val FULL = 1.00f

    fun warning(ratio: Float): EnvelopeWarning? = when {
        ratio >= FULL -> EnvelopeWarning.CRITICAL
        ratio >= NEAR_LIMIT -> EnvelopeWarning.NEAR_LIMIT
        else -> null
    }

    fun color(ratio: Float): Color = when {
        ratio >= FULL -> RedAlert
        ratio >= NEAR_LIMIT -> HazmnyColors.Amber
        else -> EmeraldGreen
    }
}
