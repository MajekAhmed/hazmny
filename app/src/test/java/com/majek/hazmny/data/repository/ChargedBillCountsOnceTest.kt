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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * قاعدة التوحيد: كل بند ثابت بيتحسب مرة واحدة، في المكان اللي بيتخصم منه.
 *
 * الفاتورة إما بتتخصم من مخصص ظرف (وهو متخصوم من الدخل أصلًا)، أو من الدخل مباشرة.
 * الاختبار ده بيثبت الحالتين على داتا حقيقية وقاعدة حقيقية.
 */
@RunWith(AndroidJUnit4::class)
class ChargedBillCountsOnceTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** فاتورة متحوّلة على ظرف: بتتخصم جوه الظرف، ومابتظهرش تاني في فواتير الشهر. */
    @Test
    fun aBillChargedToAnEnvelopeIsDeductedInsideItOnly() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف المرافق", kind = Envelope.KIND_ITEMS)
        )
        val envelopeId = repository.getActiveEnvelopes().first().id
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_00L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 600_00L)

        val obligationId = repository.createOnlineObligation(
            name = "غاز",
            amountPiastres = 100_00L,
            category = "مرافق",
            paymentTool = "نقدي",
            envelopeId = envelopeId
        )
        // الفاتورة بتتولد لصف الشهر زي أي التزام.
        // الفاتورة المتحوّلة مش في قايمة الأون لاين بقصد: بنقراها من قايمة الالتزامات.
        val payment = repository.getBillsWithEnvelopeNames(monthId)
            .first { it.obligationId == obligationId }

        // قبل الدفع: مفيش حاجة خرجت من الدخل، والمخصص لسه هو اللي متخصوم.
        var summary = repository.getMonthSummary(monthId)
        assertEquals("الفاتورة مش من فواتير الشهر", 0L, summary.onlineDue)
        assertEquals(400_00L, summary.remaining)

        repository.markOnlinePaid(payment.paymentId, paid = true)

        summary = repository.getMonthSummary(monthId)
        // مرة واحدة: مصروف الظرف زاد، والمنصرف زاد، والمتبقي ماتغيرش تاني.
        assertEquals("المدفوع بره الأظرف لسه صفر", 0L, summary.onlinePaid)
        assertEquals(100_00L, summary.cashSpent)
        assertEquals(100_00L, repository.getMonthSpentTotal(monthId))
        assertEquals(400_00L, summary.remaining)
        val balance = repository.getEnvelopeBalances(monthId).first()
        assertEquals(100_00L, balance.spentPiastres)
        // نفس الرقم اللي شاشة الظرف بترسمه: المخصص ناقص المصروف ناقص التسويات.
        assertEquals(
            500_00L,
            balance.allocatedPiastres - balance.spentPiastres - balance.adjustmentPiastres
        )
    }

    /** فاتورة من غير ظرف: سلوكها زي ما هو بالحرف، بتتخصم من الدخل مباشرة. */
    @Test
    fun aBillOutsideEnvelopesIsDeductedFromTheSalaryOnce() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف المرافق", kind = Envelope.KIND_ITEMS)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_00L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 600_00L)

        val obligationId = repository.createOnlineObligation(
            name = "إنترنت",
            amountPiastres = 100_00L,
            category = "اتصالات",
            paymentTool = "حساب بنكي"
        )
        // الفاتورة المتحوّلة مش في قايمة الأون لاين بقصد: بنقراها من قايمة الالتزامات.
        val payment = repository.getBillsWithEnvelopeNames(monthId)
            .first { it.obligationId == obligationId }

        var summary = repository.getMonthSummary(monthId)
        assertEquals(100_00L, summary.onlineDue)
        assertEquals(300_00L, summary.remaining)

        repository.markOnlinePaid(payment.paymentId, paid = true)

        summary = repository.getMonthSummary(monthId)
        assertEquals(100_00L, summary.onlinePaid)
        assertEquals("مصروف الأظرف ماتغيرش", 0L, summary.cashSpent)
        assertEquals(100_00L, repository.getMonthSpentTotal(monthId))
        assertEquals(300_00L, summary.remaining)
    }

    /** ظرف اتحذف: فاتورته المدفوعة تفضل محسوبة تحت «بدون ظرف»، مش تختفي. */
    @Test
    fun aPaidBillOnADeletedEnvelopeStaysSpentUnderNoEnvelope() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف المرافق", kind = Envelope.KIND_ITEMS)
        )
        val envelopeId = repository.getActiveEnvelopes().first().id
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_00L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 600_00L)

        val obligationId = repository.createOnlineObligation(
            name = "غاز",
            amountPiastres = 100_00L,
            category = "مرافق",
            paymentTool = "نقدي",
            envelopeId = envelopeId
        )
        // الفاتورة المتحوّلة مش في قايمة الأون لاين بقصد: بنقراها من قايمة الالتزامات.
        val payment = repository.getBillsWithEnvelopeNames(monthId)
            .first { it.obligationId == obligationId }
        repository.markOnlinePaid(payment.paymentId, paid = true)

        repository.deleteEnvelope(envelopeId)

        assertEquals(100_00L, repository.getOrphanEnvelopeSpend(monthId))
        assertEquals(100_00L, repository.getMonthSummary(monthId).cashSpent)
    }
}
