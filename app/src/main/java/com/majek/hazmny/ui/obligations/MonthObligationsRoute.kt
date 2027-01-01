package com.majek.hazmny.ui.obligations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** صفحة «التزامات الشهر»: بتقرا الشهر المفتوح، وكل علامة بتتكتب في الداتا على طول. */
@Composable
fun MonthObligationsRoute(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val scope = rememberCoroutineScope()
    var totals by remember { mutableStateOf<MonthObligations.Totals?>(null) }
    var monthId by remember { mutableStateOf<Long?>(null) }
    var start by remember { mutableStateOf(LocalDate.now()) }
    var end by remember { mutableStateOf(LocalDate.now()) }
    var reload by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reload) {
        withContext(Dispatchers.IO) {
            // نفس اللي الداشبورد بيعمله: خطأ في التحميل بيبقى حالة على الشاشة، مش
            // استثناء بيسقّط التطبيق. قبل كده الصفحة دي كانت بتقع على أي استثناء.
            runCatching {
                val month = repository.getCurrentMonth()
                if (month != null) {
                    monthId = month.id
                    start = PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
                    end = PaydayCalendar.startOfNext(month.year, month.month, month.salaryDay).minusDays(1)
                    totals = repository.getMonthObligations(month.id)
                }
                failure = null
            }.onFailure { error ->
                failure = CrashLog.describe(error)
            }
        }
    }

    // مفيش return بدري جوه composable: نفس المسار في كل composition، والانتظار ليه شاشته.
    val current = totals
    if (current == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HazmnyColors.AppBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = failure ?: "بنقرا الشهر…",
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
    } else {
        MonthObligationsScreen(
            totals = current,
            periodStart = start,
            periodEnd = end,
            locale = locale,
            onBack = onBack,
            onTogglePaid = { row ->
                // قبل كده: paymentId ?: return — يعني لو الالتزام ملوش صف دفع في الشهر،
                // الضغطة كانت بتضيع من غير أي رسالة. دلوقتي الصف بيتعمل لو مش موجود.
                val id = monthId
                if (id != null) {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            repository.setObligationPaid(id, row.obligationId, paid = !row.isPaid)
                        }
                        reload++
                    }
                }
            }
        )
    }
}
