package com.majek.hazmny.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.ui.model.EnvelopeWarning

/**
 * كبسولة التنبيه، بشكل واحد في التطبيق كله (اختيار ماجيك، ٢٤ ديسمبر): كلمة واحدة،
 * بنفس لون الشريط الجانبي اللي على حرف الكارت، فالاتنين مايقولوش حاجتين مختلفين.
 *
 * اللون جاي من [EnvelopeStatus] ومابيتحددش هنا، عشان الشريط والكلمة والأرقام
 * يفضلوا من قرار واحد.
 */
@Composable
fun EnvelopeStatusBadge(
    warning: EnvelopeWarning,
    color: Color,
    modifier: Modifier = Modifier
) {
    val labelRes = when (warning) {
        EnvelopeWarning.NEAR_LIMIT -> R.string.envelope_warning_near
        EnvelopeWarning.OVER -> R.string.envelope_warning_over
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/**
 * شريط الحالة على حرف الكارت من ناحية البداية: ٤dp، يمين في العربي ويسار في الإنجليزي.
 * بيتنده من [drawBehind] جوه الكارت نفسه، فمابياخدش مكان ومابيغطيش أي محتوى.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEnvelopeStrip(
    color: Color,
    isRtl: Boolean,
    widthPx: Float
) {
    val x = if (isRtl) size.width - widthPx else 0f
    drawRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
        size = androidx.compose.ui.geometry.Size(widthPx, size.height)
    )
}
