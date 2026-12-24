package com.majek.hazmny.ui.style

import androidx.compose.ui.graphics.Color
import com.majek.hazmny.theme.EmeraldGreen
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.ui.model.EnvelopeWarning

/**
 * واحد للاتنين: لون الشريط وكلمة الشارة من نفس الرقم، فمستحيل يقولوا حاجتين متضادتين.
 *
 * القاعدة النهائية اللي ماجيك قالها (٢٤ ديسمبر، ٧:٥٣ ص):
 * - الصرف أقل من ٨٠٪ من قيمة الظرف: أخضر، ومفيش شارة خالص.
 * - من ٨٠٪ لحد ما الرصيد يوصل صفر: برتقالي، والشارة «أوشك على النفاد».
 * - الرصيد صفر أو بالسالب: أحمر، والشارة «تخطى المسموح».
 */
object EnvelopeStatus {

    const val NEAR_LIMIT = 0.80f
    const val FULL = 1.00f

    fun warning(remainingPiastres: Long, ratio: Float): EnvelopeWarning? = when {
        // Zero counts as covered, so it is «تخطى المسموح» like any negative balance.
        remainingPiastres <= 0L -> EnvelopeWarning.OVER
        ratio >= NEAR_LIMIT -> EnvelopeWarning.NEAR_LIMIT
        else -> null
    }

    fun color(remainingPiastres: Long, ratio: Float): Color = when {
        remainingPiastres <= 0L -> RedAlert
        ratio >= NEAR_LIMIT -> HazmnyColors.Amber
        else -> EmeraldGreen
    }
}
