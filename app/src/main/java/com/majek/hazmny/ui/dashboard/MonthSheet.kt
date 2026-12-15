package com.majek.hazmny.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.format.formatDayMonth
import com.majek.hazmny.ui.format.formatMonthYear
import java.util.Locale

/**
 * The banner that appears above the salary card once the payday has gone by and the next month
 * has not been started yet.
 */
@Composable
fun PaydayBanner(
    daysSincePayday: Int,
    nextMonth: Int,
    nextYear: Int,
    locale: Locale,
    onStartMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(HazmnyColors.RemainingLight)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("payday-banner"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(HazmnyColors.Amber),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.CalendarToday,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(
                text = paydayBannerText(daysSincePayday),
                style = MaterialTheme.typography.titleSmall,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = "تبدأ ${formatMonthYear(nextMonth, nextYear, locale)} جديد؟",
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(HazmnyColors.NavyPrimary)
                .clickable(onClickLabel = "ابدأ الشهر") { onStartMonth() }
                .padding(horizontal = 16.dp, vertical = 9.dp)
                .testTag("payday-banner-start")
        ) {
            Text(
                text = "ابدأ الشهر",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

/**
 * The days a month covered, right under its name: «25 ديسمبر – 24 يناير». Small and light on
 * purpose — it is context for the name, not a second title. Latin digits, like every other
 * number in the app (his own sheet and the approved design both use them).
 */
@Composable
private fun PeriodLine(
    start: java.time.LocalDate,
    end: java.time.LocalDate,
    locale: Locale,
    tag: String
) {
    Text(
        text = formatDayMonth(start, locale) + " – " + formatDayMonth(end, locale),
        style = MaterialTheme.typography.labelSmall,
        color = HazmnyColors.TextSecondary.copy(alpha = 0.75f),
        // Absolute right, not Start/End: this line begins with a digit, and the alignment that
        // follows the paragraph direction put it under the opposite edge from its month name.
        textAlign = TextAlign.Right,
        modifier = Modifier.testTag(tag)
    )
}

/**
 * «الشهر»: the month on screen, the months that are closed behind it, and the one action that
 * moves the app forward — starting a new month, which copies the previous one's settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthSheet(
    currentMonth: Int,
    currentYear: Int,
    currentPeriodStart: java.time.LocalDate?,
    currentPeriodEnd: java.time.LocalDate?,
    closedMonths: List<ClosedMonthUi>,
    locale: Locale,
    onOpenClosedMonth: (Long) -> Unit,
    onStartNewMonth: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HazmnyColors.SurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("month-sheet")
        ) {
            Text(
                text = "الشهر",
                style = MaterialTheme.typography.headlineSmall,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(formatMonthYear(currentMonth, currentYear, locale))
                    append(" مفتوح")
                    closedMonths.firstOrNull()?.let {
                        append(" · ")
                        append(formatMonthYear(it.month, it.year, locale))
                        append(" آخر شهر مقفول")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("month-row-current"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.OnlineLight)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "الحالي",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.BlueAccent
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatMonthYear(currentMonth, currentYear, locale),
                        style = MaterialTheme.typography.titleSmall,
                        color = HazmnyColors.TextPrimary
                    )
                    if (currentPeriodStart != null && currentPeriodEnd != null) {
                        PeriodLine(currentPeriodStart, currentPeriodEnd, locale, "month-row-current-period")
                    }
                }
            }

            closedMonths.forEach { month ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HazmnyColors.BarEdge.copy(alpha = 0.5f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(onClickLabel = "افتح الشهر") { onOpenClosedMonth(month.id) }
                        .testTag("month-row-${month.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = HazmnyColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatMonthYear(month.month, month.year, locale),
                            style = MaterialTheme.typography.titleSmall,
                            color = HazmnyColors.TextPrimary
                        )
                        PeriodLine(month.periodStart, month.periodEnd, locale, "month-row-${month.id}-period")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(HazmnyColors.NavyPrimary)
                    .clickable(onClickLabel = "ابدأ شهر جديد") { onStartNewMonth() }
                    .testTag("month-sheet-start-new"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ابدأ شهر جديد",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "هتنسخ توزيع آخر شهر وتعدّله قبل ما تبدأ.",
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * «عدّى من يوم واحد» مش «من 1 أيام»: العربي بيجمع بعد 3، وبيستخدم المثنى لاتنين، والمفرد من 11.
 */
internal fun paydayBannerText(daysSincePayday: Int): String {
    if (daysSincePayday <= 0) return "يوم القبض النهاردة"
    val passed = when {
        daysSincePayday == 1 -> "يوم واحد"
        daysSincePayday == 2 -> "يومين"
        daysSincePayday <= 10 -> "$daysSincePayday أيام"
        else -> "$daysSincePayday يوم"
    }
    return "يوم القبض عدّى من $passed"
}
