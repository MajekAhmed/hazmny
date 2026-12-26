package com.majek.hazmny.ui.obligations

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.data.repository.HazmnyRepository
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
    var start by remember { mutableStateOf(LocalDate.now()) }
    var end by remember { mutableStateOf(LocalDate.now()) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        withContext(Dispatchers.IO) {
            val month = repository.getAllMonths().firstOrNull() ?: return@withContext
            val periodStart = com.majek.hazmny.data.PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
            val periodEnd = com.majek.hazmny.data.PaydayCalendar
                .startOfNext(month.year, month.month, month.salaryDay).minusDays(1)
            start = periodStart
            end = periodEnd
            totals = repository.getMonthObligations(month.id)
        }
    }

    val current = totals ?: return
    MonthObligationsScreen(
        totals = current,
        periodStart = start,
        periodEnd = end,
        locale = locale,
        onBack = onBack,
        onTogglePaid = { row ->
            val paymentId = row.paymentId ?: return@MonthObligationsScreen
            scope.launch {
                withContext(Dispatchers.IO) { repository.markOnlinePaid(paymentId, paid = !row.isPaid) }
                reload++
            }
        }
    )
}
