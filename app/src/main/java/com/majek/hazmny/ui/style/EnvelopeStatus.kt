package com.majek.hazmny.ui.style

import androidx.compose.ui.graphics.Color
import com.majek.hazmny.theme.EmeraldGreen
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.ui.model.EnvelopeWarning

/**
 * واحد للاتنين: لون الشريط وكلمة الشارة من نفس الرقم، فمستحيل يقولوا حاجتين متضادتين.
 *
 * القاعدة اللي ماجيك قالها، ومبنية على الرصيد نفسه مش على النسبة:
 * - الرصيد لسه موجب وأقل من ٣٠٪ من المخصص: برتقالي، والشارة «قرب يخلص».
 * - الرصيد صفر بالظبط: الشريط أحمر، ومفيش كلمة «تخطى» لأنه لسه ماتخطاش.
 * - الرصيد بالسالب: أحمر، والشارة «تخطى المسموح».
 */
object EnvelopeStatus {

    const val NEAR_LIMIT = 0.70f
    const val FULL = 1.00f

    fun warning(remainingPiastres: Long, ratio: Float): EnvelopeWarning? = when {
        remainingPiastres < 0L -> EnvelopeWarning.OVER
        // Exactly zero is «خلص» but not «تخطى»: he spent what was there, no more.
        remainingPiastres == 0L -> null
        ratio >= NEAR_LIMIT -> EnvelopeWarning.NEAR_LIMIT
        else -> null
    }

    fun color(remainingPiastres: Long, ratio: Float): Color = when {
        remainingPiastres <= 0L -> RedAlert
        ratio >= NEAR_LIMIT -> HazmnyColors.Amber
        else -> EmeraldGreen
    }
}
