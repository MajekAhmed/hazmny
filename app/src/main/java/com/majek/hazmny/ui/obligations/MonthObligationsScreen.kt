package com.majek.hazmny.ui.obligations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.format.formatPiastres
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * التزامات الشهر: مستحق الشهر ده كام، اتدفع منه كام، وكل التزام بمصدره وعلامته.
 *
 * الحالة الفاضية مش شاشة فاضية: لما الكل يتعلم بتقول إن الشهر خلص، وإن الكارت اختفى من
 * الرئيسية وهيرجع أول الشهر الجاي.
 */
@Composable
fun MonthObligationsScreen(
    totals: MonthObligations.Totals,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    locale: Locale = Locale("ar", "EG"),
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onTogglePaid: (MonthObligations.Row) -> Unit = {}
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .testTag("month-obligations"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = HazmnySpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.horizontalGradient(listOf(HazmnyColors.NavyPrimary, HazmnyColors.NavyDeep))
                    )
                    .padding(HazmnySpacing.md)
            ) {
                Text(
                    text = "‹",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClickLabel = "رجوع", onClick = onBack)
                        .padding(horizontal = HazmnySpacing.sm)
                        .testTag("month-obligations-back")
                )
                Spacer(Modifier.height(HazmnySpacing.sm))
                Text(
                    text = "التزامات الشهر",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("month-obligations-title")
                )
                Text(
                    text = periodLine(periodStart, periodEnd, locale),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.testTag("month-obligations-period")
                )
                Spacer(Modifier.height(HazmnySpacing.sm))
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen)
                    .clip(RoundedCornerShape(HazmnyRadii.card))
                    .background(HazmnyColors.SurfaceWhite)
                    .padding(HazmnySpacing.md)
                    .testTag("month-obligations-summary"),
                verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${totals.paidCount} من ${totals.count} متعلم",
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(HazmnyColors.OnlineLight)
                            .padding(horizontal = HazmnySpacing.sm, vertical = 2.dp)
                            .testTag("month-obligations-paid-chip")
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "مستحق الشهر ده",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary
                    )
                }
                Text(
                    text = "${formatPiastres(totals.remainingPiastres)} من ${formatPiastres(totals.duePiastres)} ج.م",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.testTag("month-obligations-remaining")
                )
                val progress = if (totals.duePiastres > 0L) {
                    (totals.paidPiastres.toFloat() / totals.duePiastres).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.BarSurface)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(HazmnyColors.NavyPrimary)
                    )
                }
            }
        }

        if (totals.allPaid) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HazmnySpacing.screen)
                        .clip(RoundedCornerShape(HazmnyRadii.card))
                        .background(HazmnyColors.SurfaceWhite)
                        .padding(HazmnySpacing.xl)
                        .testTag("month-obligations-empty"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .height(72.dp)
                            .fillMaxWidth(0.2f)
                            .clip(CircleShape)
                            .background(HazmnyColors.EnvelopeLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "✓", style = MaterialTheme.typography.headlineSmall, color = HazmnyColors.IncomeGreen)
                    }
                    Spacer(Modifier.height(HazmnySpacing.sm))
                    Text(
                        text = "كل التزامات الشهر اتدفعت",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HazmnyColors.TextPrimary
                    )
                    Spacer(Modifier.height(HazmnySpacing.xxs))
                    Text(
                        text = "الكارت اختفى من الرئيسية.\nهيرجع تاني أول الشهر الجاي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HazmnyColors.TextSecondary
                    )
                }
            }
        } else {
            items(totals.rows, key = { it.obligationId }) { row ->
                ObligationRow(row = row, onTogglePaid = onTogglePaid)
            }
        }
    }
}

@Composable
private fun ObligationRow(
    row: MonthObligations.Row,
    onTogglePaid: (MonthObligations.Row) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HazmnySpacing.screen)
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClickLabel = "علّم اللي اتدفع") { onTogglePaid(row) }
            .padding(HazmnySpacing.md)
            .testTag("month-obligation-${row.obligationId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .height(24.dp)
                .fillMaxWidth(0.07f)
                .clip(CircleShape)
                .background(if (row.isPaid) HazmnyColors.EmeraldGreen else HazmnyColors.SurfaceWhite),
            contentAlignment = Alignment.Center
        ) {
            if (row.isPaid) {
                Text(text = "✓", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
        Text(
            text = row.name,
            style = MaterialTheme.typography.bodyLarge,
            color = HazmnyColors.TextPrimary,
            textDecoration = if (row.isPaid) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = sourceLabel(row.source),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    if (row.source is MonthObligations.Source.Envelope) {
                        HazmnyColors.EnvelopeLight
                    } else {
                        HazmnyColors.OnlineLight
                    }
                )
                .padding(horizontal = HazmnySpacing.sm, vertical = 2.dp)
        )
        Text(
            text = formatPiastres(row.duePiastres),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
    }
}

/** المصدر زي ما الشاشة بتسميه: الكارت باسمه، والظرف باسمه، والباقي وسيلة الدفع. */
internal fun sourceLabel(source: MonthObligations.Source): String = when (source) {
    is MonthObligations.Source.Card -> source.name
    is MonthObligations.Source.Envelope -> source.name
    is MonthObligations.Source.Tool -> source.name
}

/** «25 ديسمبر ← 24 يناير · 2026 ديسمبر» — المدة اللي الشهر واقف عليها. */
internal fun periodLine(start: LocalDate, end: LocalDate, locale: Locale): String {
    val formatter = DateTimeFormatter.ofPattern("d MMMM", locale)
    return "${start.format(formatter)} ← ${end.format(formatter)} · ${end.year} ${formatterOfMonth(start, locale)}"
}

private fun formatterOfMonth(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("MMMM", locale))
