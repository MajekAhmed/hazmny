package com.majek.hazmny.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * سطر الالتزام زي ما الديزين المعتمد بيرسمه: الاسم، وشارة «مستحق» لو لسه ما اتدفعش،
 * وسطر المدة، وشبكة ٢×٢: إجمالي · شهريًا · متبقي · باقي.
 *
 * «باقي» للقسط والجمعية رقم أقساط (المتبقي ÷ الشهري، مقرّب)، والفاتورة الشهرية «مستمر».
 * ومتبقي صفر أو شهري صفر يعني «٠ قسط»، مش قسمة على صفر.
 */
@Composable
fun ObligationCard(
    row: MonthObligations.Row,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    /**
     * تعليم الالتزام مدفوع أو رجوعه، أو null لو الشاشة للعرض بس. الكارت كله بيتضغط،
     * مش شارة صغيرة، عشان الإصبع مايحتاجش دقة.
     */
    onTogglePaid: (() -> Unit)? = null
) {
    val monthly = row.duePiastres
    val remainingCount = row.remainingCount
    val isMonthly = remainingCount == null
    val firstLabel = if (isMonthly) "اتدفع" else "إجمالي"
    val firstValue = if (isMonthly) {
        formatPiastres(row.paidPiastres)
    } else {
        formatPiastres(row.totalPiastres ?: row.remainingPiastres)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(Color.White)
            .clickable(enabled = onTogglePaid != null) { onTogglePaid?.invoke() }
            .padding(HazmnySpacing.md)
            .testTag("obligation-card-${row.obligationId}"),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!row.isPaid) {
                Text(
                    text = "مستحق",
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.RemainingLight)
                        .padding(horizontal = HazmnySpacing.sm, vertical = 2.dp)
                        .testTag("obligation-due-badge-${row.obligationId}")
                )
            } else {
                // الحالة لازم تبان على الكارت نفسه: قبل كده كان بيختفي «مستحق» وبس،
                // فماجيك ماقدرش يعرف إذا العلامة اتسجلت ولا لأ.
                Text(
                    text = "مسدد ✓",
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.EmeraldGreen,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.EnvelopeLight)
                        .padding(horizontal = HazmnySpacing.sm, vertical = 2.dp)
                        .testTag("obligation-paid-badge-${row.obligationId}")
                )
            }
            Text(
                text = row.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = HazmnySpacing.sm)
                    .testTag("obligation-name-${row.obligationId}")
            )
        }

        Text(
            text = periodLine(row, today),
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier.testTag("obligation-period-${row.obligationId}")
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HazmnyRadii.chip))
                .background(HazmnyColors.PressedOverlay)
                .padding(HazmnySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
        ) {
            Row(Modifier.fillMaxWidth()) {
                GridCell(
                    label = firstLabel,
                    value = firstValue,
                    modifier = Modifier.weight(1f),
                    tag = "obligation-total-${row.obligationId}"
                )
                GridCell(
                    label = "شهريًا",
                    value = formatPiastres(monthly),
                    modifier = Modifier.weight(1f),
                    tag = "obligation-monthly-${row.obligationId}"
                )
            }
            Row(Modifier.fillMaxWidth()) {
                GridCell(
                    label = "متبقي",
                    value = formatPiastres(row.remainingPiastres),
                    modifier = Modifier.weight(1f),
                    tag = "obligation-remaining-${row.obligationId}"
                )
                GridCell(
                    label = "باقي",
                    value = remainingLabel(remainingCount, monthly),
                    modifier = Modifier.weight(1f),
                    tag = "obligation-left-${row.obligationId}"
                )
            }
        }
    }
}

/** «باقي»: عدد أقساط للقسط والجمعية، و«مستمر» للفاتورة الشهرية. */
internal fun remainingLabel(remainingCount: Int?, monthlyPiastres: Long): String = when {
    remainingCount == null -> "مستمر"
    monthlyPiastres <= 0L -> "٠ قسط"
    remainingCount <= 0 -> "٠ قسط"
    else -> "$remainingCount قسط"
}

/** سطر المدة: «من 25 أكتوبر 2026 · لحد 25 يناير 2027»، والفاتورة الشهرية «مستمر». */
internal fun periodLine(row: MonthObligations.Row, today: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar"))
    val start = row.startsOn ?: today
    val from = "من ${start.format(formatter)}"
    val end = row.endsOn ?: return "$from · مستمر"
    return "$from · لحد ${end.format(formatter)}"
}

@Composable
private fun GridCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    tag: String
) {
    Column(modifier = modifier.testTag(tag)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
    }
}
