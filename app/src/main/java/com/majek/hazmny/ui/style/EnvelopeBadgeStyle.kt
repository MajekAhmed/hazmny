package com.majek.hazmny.ui.style

import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * شكل تنبيه الظرف، والاتنين بياخدوا نفس الألوان ونفس الكلمات من [EnvelopeStatus].
 *
 * ماجيك لسه ماختارش، فالاتنين موجودين مؤقتًا والافتراضي [STATUS_LINE] (شكل ١).
 * أول ما يختار، الشكل التاني بيتشال والاختيار بيتحول لكود ثابت.
 */
enum class EnvelopeBadgeStyle {
    /** شكل ١: نقطة وكلمتين في سطر صغير تحت الأرقام. */
    STATUS_LINE,

    /** شكل ٢: شريط ٤dp على حرف الكارت، وكلمة واحدة في كبسولة آخر سطر الأرقام. */
    SIDE_STRIP;

    companion object {
        /** بيتغيّر من اختبار الجولة بس، عشان الصورتين يطلعوا من نفس البيانات. */
        @VisibleForTesting
        var current: EnvelopeBadgeStyle by mutableStateOf(STATUS_LINE)
    }
}
