package com.majek.hazmny.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * تعديل حركة من «الحركات».
 *
 * ماجيك قال إن الضغط على أي حركة المفروض يفتح تعديلها، وإن التعديل لازم يعدّل اللي
 * بيتبعها. الاختبار ده بيثبت الاتنين على الداتا الحقيقية: الصف بيتغيّر، ومجموع الشهر
 * ورصيد الظرف بيتغيّروا معاه لوحدهم، والشهر المقفول بيرفض.
 */
@RunWith(AndroidJUnit4::class)
class EditTransactionTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private var monthId = 0L
    private var monthEnvelopeId = 0L
    private var entryId = 0L

    @Before
    fun setUp() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
        monthId = repository.createMonth(2026, 12, salaryPiastres = 3_000_000L, payday = 25)
        val envelopeId = repository.createEnvelope("ظرف البيت", kind = Envelope.KIND_VARIABLE)
        monthEnvelopeId = repository.getMonthEnvelopes(monthId)
            .first { it.envelopeId == envelopeId }
            .id
        repository.setEnvelopeAllocation(monthEnvelopeId, 500_000L)
        entryId = repository.addEnvelopeEntry(
            monthEnvelopeId,
            "بقالة",
            30_000L,
            LocalDate.of(2026, 12, 26),
            "cash"
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun editingTheAmountMovesTheRowAndTheTotalsWithIt() = runBlocking {
        val before = repository.getEnvelopeBalances(monthId).first { it.monthEnvelopeId == monthEnvelopeId }
        assertEquals(30_000L, before.spentPiastres)

        val saved = repository.updateEnvelopeEntry(entryId, "بقالة الشهر", 45_000L)

        assertTrue("التعديل لازم يتحفظ", saved)
        val row = repository.getAllActivity(limit = 50).first { it.id == entryId && !it.isExtra && !it.isOnline }
        assertEquals("الاسم الجديد", "بقالة الشهر", row.description)
        assertEquals("المبلغ الجديد", 45_000L, row.amountPiastres)
        val after = repository.getEnvelopeBalances(monthId).first { it.monthEnvelopeId == monthEnvelopeId }
        assertEquals("رصيد الظرف بيتحرك مع الصف من غير ما حد يلمسه", 45_000L, after.spentPiastres)
    }

    @Test
    fun aClosedMonthRefusesTheEdit() = runBlocking {
        repository.closeMonth(monthId)

        val error = runCatching { repository.updateEnvelopeEntry(entryId, "بقالة", 10_000L) }
            .exceptionOrNull()

        assertTrue("الشهر المقفول لازم يرفض التعديل", error is IllegalArgumentException)
        val row = repository.getAllActivity(limit = 50).first { it.id == entryId && !it.isExtra && !it.isOnline }
        assertEquals("والصف بيفضل زي ما هو", 30_000L, row.amountPiastres)
    }

    @Test
    fun anOnlineBillEditsThisMonthOnly() = runBlocking {
        val obligationId = repository.createOnlineObligation(
            name = "النت",
            amountPiastres = 60_000L,
            category = "بيت",
            paymentTool = "كارت المشتريات"
        )
        val payment = repository.getOnlinePaymentsWithNames(monthId)
            .first { it.obligationId == obligationId }

        val saved = repository.updateMonthBillAmount(payment.id, 75_000L)

        assertTrue("مبلغ الفاتورة بيتعدل", saved)
        val updated = repository.getOnlinePaymentsWithNames(monthId)
            .first { it.obligationId == obligationId }
        assertEquals(75_000L, updated.amountPaid)
        val obligation = repository.getOnlineObligations().first { it.id == obligationId }
        assertEquals("والالتزام نفسه ما اتلمسش", 60_000L, obligation.amount)
    }
}
