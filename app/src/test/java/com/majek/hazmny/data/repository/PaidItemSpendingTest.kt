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
import java.time.LocalDate

/**
 * بند متعلّم «مسدد» = فلوس خرجت.
 *
 * ماجيك لاحظ في ١.٧.٠ إن ظرف المرافق: مخصص ٤٠٠ (كهرباء ٢٠٠، مياه ١٠٠، غاز ١٠٠)، وكهرباء
 * متعلّم مسدد، وبرضه المنصرف ٠ والمتبقي ٤٠٠. القاعدة بقت: المدفوع بيدخل في المنصرف
 * وبيقلل المتبقي، وإلغاء الدفع بيرجّعه بالحرف، وكل رقم في التطبيق بيقرا نفس الحسبة.
 *
 * المبلغ بيتحسب مرة واحدة: تعليم «مسدد» مابيكتبش صف مصروف، فمفيش مصدرين لنفس الفلوس.
 */
@RunWith(AndroidJUnit4::class)
class PaidItemSpendingTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    private var monthId = 0L
    private var envelopeId = 0L
    private var rowId = 0L
    private var electricityId = 0L
    private var waterId = 0L
    private var gasId = 0L

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** ظرف المرافق بالأرقام اللي في شكواه: ٤٠٠ مخصص على ٣ بنود. */
    private suspend fun seedUtilities() {
        monthId = repository.createMonth(2027, 2, salaryPiastres = 3_000_000L, payday = 25)
        envelopeId = repository.createEnvelope("ظرف المرافق", kind = Envelope.KIND_ITEMS)
        rowId = repository.getMonthEnvelopes(monthId).first { it.envelopeId == envelopeId }.id
        electricityId = repository.addEnvelopeItem(rowId, "كهرباء", 200_00L)
        waterId = repository.addEnvelopeItem(rowId, "مياه", 100_00L)
        gasId = repository.addEnvelopeItem(rowId, "غاز", 100_00L)
    }

    private suspend fun balance() = repository.getEnvelopeBalances(monthId).first { it.name == "ظرف المرافق" }

    @Test
    fun markingAnItemPaidMovesSpentUpAndRemainingDown() = runBlocking {
        seedUtilities()
        assertEquals("قبل الدفع", 0L, balance().spentPiastres)
        assertEquals(400_00L, balance().allocatedPiastres - balance().spentPiastres)

        repository.setEnvelopeItemPaid(electricityId, true)

        val row = balance()
        assertEquals("المخصص زي ما هو", 400_00L, row.allocatedPiastres)
        assertEquals("المدفوع بقى مصروف", 200_00L, row.spentPiastres)
        assertEquals("والمتبقي نزل بمقداره", 200_00L, row.allocatedPiastres - row.spentPiastres)

        // ونفس الرقم في ملخص الشهر اللي الرئيسية بتقرا منه.
        val summary = repository.getMonthSummary(monthId)
        assertEquals(200_00L, summary.cashSpent)
    }

    @Test
    fun unpayingItReversesTheNumberExactly() = runBlocking {
        seedUtilities()
        repository.setEnvelopeItemPaid(electricityId, true)
        repository.setEnvelopeItemPaid(electricityId, false)

        val row = balance()
        assertEquals(0L, row.spentPiastres)
        assertEquals(400_00L, row.allocatedPiastres - row.spentPiastres)
        assertEquals(0L, repository.getMonthSummary(monthId).cashSpent)
    }

    @Test
    fun aMixOfPaidAndUnpaidItemsTotalsCorrectly() = runBlocking {
        seedUtilities()
        repository.setEnvelopeItemPaid(electricityId, true)
        repository.setEnvelopeItemPaid(waterId, true)

        val row = balance()
        assertEquals("كهرباء + مياه", 300_00L, row.spentPiastres)
        assertEquals("وغاز لسه متسددش", 100_00L, row.allocatedPiastres - row.spentPiastres)

        repository.setEnvelopeItemPaid(gasId, true)
        assertEquals(400_00L, balance().spentPiastres)
        assertEquals(0L, balance().allocatedPiastres - balance().spentPiastres)
    }

    @Test
    fun anExpenseAndAPaidItemAreCountedOnceEach() = runBlocking {
        seedUtilities()
        repository.setEnvelopeItemPaid(electricityId, true)
        repository.addEnvelopeEntry(rowId, "مفك", 50_00L, LocalDate.of(2027, 2, 26), "cash")

        val row = balance()
        assertEquals("٢٠٠ بند مدفوع + ٥٠ مصروف", 250_00L, row.spentPiastres)
        assertEquals(150_00L, row.allocatedPiastres - row.spentPiastres)
        // تعليم «مسدد» مابيكتبش صف مصروف: صف واحد بس في السجل.
        assertEquals(1, repository.getEnvelopeDetail(rowId)!!.entries.size)
    }

    @Test
    fun everyPlaceThatReadsSpendingSeesThePaidItem() = runBlocking {
        seedUtilities()
        repository.setEnvelopeItemPaid(electricityId, true)

        // تفاصيل الظرف: نفس الرقم اللي الكارت بيعرضه.
        val detail = requireNotNull(repository.getEnvelopeDetail(rowId))
        assertEquals(200_00L, detail.items.filter { it.isPaid }.sumOf { it.amount })

        // الترحيل للشهر الجاي: المتبقي اللي الكارت بيعرضه.
        assertEquals(200_00L, repository.getEnvelopeSpentTotals(monthId)[envelopeId])

        // الدونات وتقرير السنة.
        assertEquals(
            200_00L,
            repository.getEnvelopeSpendOverMonths(monthId, 1).first { it.name == "ظرف المرافق" }.spent
        )
        assertEquals(
            200_00L,
            repository.getYearEnvelopeTotals(2027).first { it.name == "ظرف المرافق" }.spent
        )
    }
}
