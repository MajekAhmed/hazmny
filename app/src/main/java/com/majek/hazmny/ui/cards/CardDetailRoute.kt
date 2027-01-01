package com.majek.hazmny.ui.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * تفاصيل الكارت: اللي عليه، ومستحق الشهر ده، والالتزامات اللي بتتدفع منه.
 *
 * كل الأرقام من نفس حساب الشهر: رصيد الكارت = متبقي الالتزامات اللي وسيلة دفعها الكارت،
 * ومستحق الشهر = اللي لسه ما اتدفعش منها الشهر ده.
 *
 * والعلامة بتتكتب من هنا: قبل كده الشاشة دي كانت بتعرض الالتزامات ومافيش فيها أي طريق
 * يعلّم واحد مسدد — لا الكارت بيتضغط ولا «سداد» كان موصّل بحاجة.
 */
@Composable
fun CardDetailRoute(
    onBack: () -> Unit = {},
    onAddObligation: () -> Unit = {},
    onAddInstallment: () -> Unit = {},
    onSettle: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<CardDetailUiState?>(null) }
    var monthId by remember { mutableStateOf<Long?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        withContext(Dispatchers.IO) {
            // خطأ في التحميل مايسقّطش الشاشة: runCatching زي الداشبورد.
            runCatching {
                val month = repository.getCurrentMonth() ?: return@runCatching
                monthId = month.id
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

    /**
     * بيكتب العلامة في الداتا وبعدها بيقرا الشهر تاني، فالكارت اللي عليه والمستحق
     * بيتغيروا مع العلامة بدل ما يفضلوا زي ما هما.
     */
    fun writePaid(rows: List<MonthObligations.Row>, paid: Boolean) {
        val id = monthId ?: return
        if (rows.isEmpty()) return
        scope.launch {
            withContext(Dispatchers.IO) {
                rows.forEach { row ->
                    // الالتزام اللي ملوش صف دفع في الشهر بيتعمل له صف، مش يتساب من غير أثر.
                    runCatching { repository.setObligationPaid(id, row.obligationId, paid) }
                }
            }
            reload++
        }
    }

    state?.let { current ->
        CardDetailScreen(
            state = current,
            onBack = onBack,
            onAddObligation = onAddObligation,
            onAddInstallment = onAddInstallment,
            onSettle = {
                writePaid(current.obligations.filter { row -> !row.isPaid }, true)
                onSettle()
            },
            onTogglePaid = { row -> writePaid(listOf(row), !row.isPaid) }
        )
    }
}
