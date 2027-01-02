package com.majek.hazmny.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.ui.installments.InstallmentMath
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * مرساة الشهر واحدة في كل الشاشات: نافذة القبض (٢٥ ← ٢٤)، مش أول الشهر الميلادي.
 *
 * الشهر المفتوح هنا بيتدفع يوم ٢٥، فهو من ٢٥ ديسمبر لـ٢٤ يناير. النهارده ٥ يناير: أول
 * الشهر الميلادي ١ يناير، لكن الشهر اللي هو فيه فعلًا بدأ ٢٥ ديسمبر. قبل التوحيد،
 * «كارت المشتريات» كان بيقول ٧ شهور متبقية (نافذة القبض) والرئيسية تقول ٦ (الميلادي)،
 * على نفس القسط. الاختبار ده بيثبّت إن الاتنين بقوا ٧.
 */
@RunWith(AndroidJUnit4::class)
class PaydayAnchorConsistencyTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    private val payday = 25
    private var monthId = 0L

    /**
     * القسط: ١,٢٨٨٫٣٣ في الشهر، ١٢ شهر بدأت أكتوبر ٢٠٢٦، فآخرها سبتمبر ٢٠٢٧.
     * بدايته قبل نافذة القبض، فمفيش حد أقصى بيمسح الفرق بين المرساتين.
     */
    private val monthlyPiastres = 128_833L
    private val start = LocalDate.of(2026, 10, 1)
    private val end = LocalDate.of(2027, 9, 1)

    /** يوم جوه نافذة القبض لكنه في الشهر الميلادي اللي بعده: هنا كان الفرق. */
    private val todayInsideWindow = LocalDate.of(2027, 1, 5)

    @Before
    fun setUp() {
        runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
        monthId = repository.createMonth(2026, 12, salaryPiastres = 3_000_000L, payday = payday)
        repository.createInstallment(
            name = "تكييف اسكندرية",
            amountPiastres = monthlyPiastres,
            months = 12,
            paymentTool = "كارت المشتريات",
            start = start
        )
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun anInstallmentWithNoStartBeginsInTheOpenMonth() = runBlocking {
        // الواجهة بتبعت الشهر، لكن أي كود بينادي الدالة من غير تاريخ لازم يبدأ من نفس
        // الشهر المفتوح، مش من أول الشهر الميلادي.
        val id = repository.createInstallment(
            name = "قسط من غير تاريخ",
            amountPiastres = 100_00L,
            months = 3,
            paymentTool = "كارت المشتريات"
        )
        val obligation = repository.getOnlineObligations().first { it.id == id }
        assertEquals(
            "بداية القسط من غير تاريخ = أول شهر نافذة القبض",
            repository.openMonthAnchor().withDayOfMonth(1),
            obligation.startDate
        )
        assertNotEquals(
            "مش أول الشهر الميلادي",
            LocalDate.now().withDayOfMonth(1),
            obligation.startDate
        )
    }

    @Test
    fun theAnchorIsThePaydayWindowNotTheCalendarMonth() = runBlocking {
        assertEquals(
            "المرساة أول يوم في نافذة القبض",
            LocalDate.of(2026, 12, 25),
            repository.openMonthAnchor(todayInsideWindow)
        )
        assertNotEquals(
            "المرساة مش أول الشهر الميلادي",
            todayInsideWindow.withDayOfMonth(1),
            repository.openMonthAnchor(todayInsideWindow)
        )
    }

    @Test
    fun theCardSummaryCountsFromThePaydayWindow() = runBlocking {
        val anchor = repository.openMonthAnchor(todayInsideWindow)
        val card = repository.getCardSummary(monthId, today = todayInsideWindow)

        // ٢٥ ديسمبر ← ٢٤ يناير، والقسط آخره سبتمبر ٢٠٢٧: ١٠ شهور من ديسمبر.
        val monthsFromAnchor = InstallmentMath.monthsRemaining(start, end, anchor)
        assertEquals("الشهور المتبقية من نافذة القبض", 10, monthsFromAnchor)
        assertEquals(
            "المتبقي على الكارت = الشهري × الشهور المتبقية",
            monthlyPiastres * monthsFromAnchor,
            card.installmentsRemainingPiastres
        )

        // الحساب القديم (أول الشهر الميلادي) كان هيقول ٦، وده اللي اتغيّر.
        val monthsFromCalendar = InstallmentMath.monthsRemaining(start, end, todayInsideWindow)
        assertEquals(9, monthsFromCalendar)
        assertNotEquals(
            "الرقم القديم مش هو اللي على الشاشة دلوقتي",
            monthlyPiastres * monthsFromCalendar,
            card.installmentsRemainingPiastres
        )
    }

    @Test
    fun everyScreenReadsTheSameMonthsRemaining() = runBlocking {
        val anchor = repository.openMonthAnchor(todayInsideWindow)

        // كارت المشتريات بيبني صفوفه من نفس المرساة.
        val screenMonths = repository.getInstallments(today = anchor).map { obligation ->
            InstallmentMath.rowFor(
                id = obligation.id,
                name = obligation.name,
                monthlyPiastres = obligation.amount,
                start = obligation.startDate ?: anchor,
                end = obligation.endDate ?: anchor,
                today = anchor
            ).monthsRemaining
        }
        // الرئيسية بتقرا من getInstallmentsOutstanding، والكروت من getCardSummary.
        val outstanding = repository.getInstallmentsOutstanding(today = anchor)
        val card = repository.getCardSummary(monthId, today = anchor)

        assertEquals("قسط واحد شغال", 1, screenMonths.size)
        assertEquals("كارت المشتريات", 10, screenMonths.first())
        assertEquals(
            "الرئيسية بنفس رقم كارت المشتريات",
            monthlyPiastres * screenMonths.first(),
            outstanding.totalPiastres
        )
        assertEquals(
            "شاشة الكروت بنفس رقم كارت المشتريات",
            monthlyPiastres * screenMonths.first(),
            card.installmentsRemainingPiastres
        )
    }

    @Test
    fun theAnchorAndTheCalendarAgreeOnTheFirstDayOfTheWindow() = runBlocking {
        // ٢٧ ديسمبر: لسه في نفس الشهر الميلادي اللي بدأت فيه النافذة، فالرقمين واحد.
        val sameMonthDay = LocalDate.of(2026, 12, 27)
        val anchor = repository.openMonthAnchor(sameMonthDay)
        assertEquals(
            "بره منطقة الفرق الحسابين بيتفقوا",
            InstallmentMath.monthsRemaining(start, end, sameMonthDay),
            InstallmentMath.monthsRemaining(start, end, anchor)
        )
        assertEquals(PaydayCalendar.startOf(2026, 12, payday), anchor)
    }
}
