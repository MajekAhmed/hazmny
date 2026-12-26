package com.majek.hazmny.ui.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * تفاصيل الكارت: اللي عليه، ومستحق الشهر ده، والالتزامات اللي بتتدفع منه.
 *
 * كل الأرقام من نفس حساب الشهر: رصيد الكارت = متبقي الالتزامات اللي وسيلة دفعها الكارت،
 * ومستحق الشهر = اللي لسه ما اتدفعش منها الشهر ده.
 */
@Composable
fun CardDetailRoute(
    onBack: () -> Unit = {},
    onAddObligation: () -> Unit = {},
    onSettle: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    var state by remember { mutableStateOf<CardDetailUiState?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            // خطأ في التحميل مايسقّطش الشاشة: runCatching زي الداشبورد.
            runCatching {
            val month = repository.getCurrentMonth() ?: return@runCatching
            val totals = repository.getMonthObligations(month.id)
            val cardRows = totals.rows.filter { it.paymentTool == MonthObligations.CARD }
            val card = repository.getCardSummary(month.id).card
            state = CardDetailUiState(
                cardName = card?.name?.takeIf { it.isNotBlank() } ?: MonthObligations.CARD,
                balancePiastres = cardRows.sumOf {
                    if (it.remainingCount != null) it.remainingPiastres
                    else if (it.isPaid) 0L else it.duePiastres
                },
                dueThisMonthPiastres = cardRows.filter { !it.isPaid }.sumOf { it.duePiastres },
                limitPiastres = card?.limitPiastres,
                obligations = cardRows
            )
            }.onFailure {
                // الشاشة بتفتح فاضية بدل ما التطبيق يقع؛ الأرقام بترجع أول تحميل ناجح.
                state = state ?: CardDetailUiState(cardName = MonthObligations.CARD)
            }
        }
    }

    state?.let {
        CardDetailScreen(
            state = it,
            onBack = onBack,
            onAddObligation = onAddObligation,
            onSettle = onSettle
        )
    }
}
