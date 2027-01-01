package com.majek.hazmny.ui.cards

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
import androidx.compose.ui.unit.dp
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.format.formatPiastres
import java.time.LocalDate

/** كل اللي شاشة تفاصيل الكارت بترسمه، مجموع من نفس حساب الشهر. */
data class CardDetailUiState(
    val cardName: String,
    val subtitle: String = "كارت ائتماني",
    /** اللي عليه: رصيد الكارت اللي بيتنقص بالسداد ومش بيتحسب مصروف جديد. */
    val balancePiastres: Long = 0L,
    /** مستحق الشهر ده من التزامات الكارت. */
    val dueThisMonthPiastres: Long = 0L,
    val limitPiastres: Long? = null,
    val obligations: List<MonthObligations.Row> = emptyList()
) {
    val remainingToLimitPiastres: Long?
        get() = limitPiastres?.let { (it - balancePiastres).coerceAtLeast(0L) }

    val obligationsCount: Int get() = obligations.size
}

/**
 * تفاصيل الكارت زي الديزين المعتمد: اللي عليه، ومستحق الشهر ده، والسقف والمتبقي منه،
 * وتحته التزاماته — كل واحد بشبكة إجمالي · شهريًا · متبقي · باقي.
 */
@Composable
fun CardDetailScreen(
    state: CardDetailUiState,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    onBack: () -> Unit = {},
    onAddObligation: () -> Unit = {},
    onSettle: () -> Unit = {},
    /** تعليم التزام واحد مدفوع أو رجوعه — كان قبل كده مفيش أي طريقة من الشاشة دي. */
    onTogglePaid: (MonthObligations.Row) -> Unit = {},
    /** تسجيل قسط من نفس الشاشة، بدل ما يروح لصفحة تانية. */
    onAddInstallment: () -> Unit = {}
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .testTag("card-detail"),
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
                        .testTag("card-detail-back")
                )
                Spacer(Modifier.height(HazmnySpacing.md))
                Text(
                    text = state.cardName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("card-detail-title")
                )
                Text(
                    text = state.subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(HazmnySpacing.md))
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
                    .testTag("card-detail-balance"),
                verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "اللي عليه",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${state.obligationsCount} التزامات",
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(HazmnyColors.OnlineLight)
                            .padding(horizontal = HazmnySpacing.sm, vertical = 2.dp)
                            .testTag("card-detail-count")
                    )
                }
                Text(
                    text = formatPiastres(state.balancePiastres),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.testTag("card-detail-balance-value")
                )
                Text(
                    text = "منهم مستحق الشهر ده ${formatPiastres(state.dueThisMonthPiastres)} ج.م",
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.testTag("card-detail-due-this-month")
                )
                val limit = state.limitPiastres
                if (limit != null && limit > 0L) {
                    Spacer(Modifier.height(HazmnySpacing.xxs))
                    val used = (state.balancePiastres.toFloat() / limit).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(HazmnyColors.BarSurface)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(used)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(HazmnyColors.NavyPrimary)
                        )
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            text = "متبقي ${formatPiastres(state.remainingToLimitPiastres ?: 0L)} ج.م",
                            style = MaterialTheme.typography.labelMedium,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card-detail-limit-remaining")
                        )
                        Text(
                            text = "السقف ${formatPiastres(limit)} ج.م",
                            style = MaterialTheme.typography.labelMedium,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.testTag("card-detail-limit")
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen, vertical = HazmnySpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "التزاماته",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = state.obligationsCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
        }

        items(state.obligations, key = { it.obligationId }) { row ->
            ObligationCard(
                row = row,
                today = today,
                modifier = Modifier.padding(horizontal = HazmnySpacing.screen),
                onTogglePaid = { onTogglePaid(row) }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen, vertical = HazmnySpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
            ) {
                Text(
                    text = "سداد",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(HazmnyRadii.chip))
                        .background(HazmnyColors.NavyPrimary)
                        .clickable(onClickLabel = "سداد", onClick = onSettle)
                        .padding(vertical = HazmnySpacing.md)
                        .testTag("card-detail-settle"),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    text = "إضافة التزام",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.NavyPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(HazmnyRadii.chip))
                        .background(HazmnyColors.SurfaceWhite)
                        .clickable(onClickLabel = "إضافة التزام", onClick = onAddObligation)
                        .padding(vertical = HazmnySpacing.md)
                        .testTag("card-detail-add"),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        item {
            Text(
                text = "+ إضافة قسط",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.NavyPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen)
                    .clip(RoundedCornerShape(HazmnyRadii.chip))
                    .background(HazmnyColors.OnlineLight)
                    .clickable(onClickLabel = "إضافة قسط", onClick = onAddInstallment)
                    .padding(vertical = HazmnySpacing.sm)
                    .testTag("card-detail-add-installment"),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        item {
            Text(
                text = "السداد ينقص اللي عليه ومش بيتحسب مصروف جديد",
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
