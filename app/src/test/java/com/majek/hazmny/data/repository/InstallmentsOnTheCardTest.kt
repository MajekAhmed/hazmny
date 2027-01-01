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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * القسط التاني على كارت المشتريات.
 *
 * ماجيك سجّل قسط، وبعدها سجّل تاني، والتاني مبانش على شاشة كارت المشتريات. الاختبار ده
 * بيعمل اللي عمله بالظبط على الداتا الحقيقية (Room مش وهمي) وبيسأل نفس السؤالين:
 *  ١. القسطين الاتنين بيرجعوا من نفس الاستدعاء اللي الشاشة بتقرا منه؟
 *  ٢. الشاشتين بيقولوا نفس عدد الأشهر المتبقية لنفس القسط؟
 *
 * والاختبار التاني بيغطي العلامة: التزام ملوش صف دفع في الشهر لازم يتعلّم مسدد، مش
 * الضغطة تضيع من غير أثر.
 */
@RunWith(AndroidJUnit4::class)
class InstallmentsOnTheCardTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    /** الشهر المفتوح: بيتدفع يوم ٢٥، فهو من ٢٥ ديسمبر لـ٢٤ يناير. */
    private val payday = 25
    private var monthId = 0L

    @Before
    fun setUp() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
        monthId = repository.createMonth(2026, 12, salaryPiastres = 3_000_000L, payday = payday)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun anchor(): LocalDate = PaydayCalendar.startOf(2026, 12, payday)

    @Test
    fun theSecondInstallmentIsOnTheCardToo() = runBlocking {
        val first = repository.createInstallment(
            name = "قسط أول",
            amountPiastres = 15_500L,
            months = 18,
            paymentTool = "كارت المشتريات",
            start = LocalDate.of(2026, 4, 1)
        )
        val second = repository.createInstallment(
            name = "قسط تاني",
            amountPiastres = 128_500L,
            months = 12,
            paymentTool = "كارت المشتريات",
            start = LocalDate.of(2027, 1, 1)
        )

        val card = repository.getInstallments(today = anchor())
        val names = card.map { it.name }
        assertTrue("القسط الأول لازم يظهر على الكارت، اللي رجع: $names", names.contains("قسط أول"))
        assertTrue("القسط التاني لازم يظهر على الكارت، اللي رجع: $names", names.contains("قسط تاني"))
        assertEquals("مفيش قسط زيادة أو ناقص", 2, card.size)
        assertNotNull(repository.getOnlineObligations().firstOrNull { it.id == first })
        assertNotNull(repository.getOnlineObligations().firstOrNull { it.id == second })
    }

    @Test
    fun theTwoScreensSayTheSameMonthsLeft() = runBlocking {
        repository.createInstallment(
            name = "قسط أول",
            amountPiastres = 15_500L,
            months = 18,
            paymentTool = "كارت المشتريات",
            start = LocalDate.of(2026, 4, 1)
        )
        val anchor = anchor()

        val cardRow = repository.getInstallments(today = anchor)
            .first { it.name == "قسط أول" }
        val cardRowMath = InstallmentMath.rowFor(
            id = cardRow.id,
            name = cardRow.name,
            monthlyPiastres = cardRow.amount,
            start = cardRow.startDate ?: anchor,
            end = cardRow.endDate ?: anchor,
            today = anchor
        )
        val obligationsRow = repository.getMonthObligations(monthId)
            .rows
            .first { it.name == "قسط أول" }

        assertEquals(
            "كارت المشتريات وتفاصيل الكارت لازم يقولوا نفس عدد الأقساط المتبقية",
            obligationsRow.remainingCount,
            cardRowMath.monthsRemaining
        )
        assertEquals(
            "ونفس المتبقي بالقرش",
            obligationsRow.remainingPiastres,
            cardRowMath.monthlyPiastres * cardRowMath.monthsRemaining
        )
    }

    @Test
    fun anObligationWithNoPaymentRowThisMonthStillGetsMarked() = runBlocking {
        // التزام اتعمل والشهر ده كان عدّى خلاص: مفيش له صف دفع في الشهر ده، والضغطة
        // كانت بترجع من غير أي حاجة. الشهر الجديد بيتعمل الأول عشان الصف بيتعمل للأحدث بس.
        repository.createMonth(2027, 1, salaryPiastres = 3_000_000L, payday = payday)
        val obligationId = repository.createOnlineObligation(
            name = "تكييف",
            amountPiastres = 128_500L,
            category = "بيت",
            paymentTool = "كارت المشتريات"
        )
        val rowBefore = repository.getMonthObligations(monthId)
            .rows
            .first { it.obligationId == obligationId }
        assertEquals("مفيش صف دفع في الشهر ده", null, rowBefore.paymentId)
        assertEquals("قبل العلامة: مش مدفوع", false, rowBefore.isPaid)

        val wrote = repository.setObligationPaid(monthId, obligationId, true)

        assertTrue("العلامة لازم تتكتب حتى لو مفيش صف دفع للشهر", wrote)
        val rowAfter = repository.getMonthObligations(monthId)
            .rows
            .first { it.obligationId == obligationId }
        assertEquals("بعد العلامة: مدفوع", true, rowAfter.isPaid)
    }
}
