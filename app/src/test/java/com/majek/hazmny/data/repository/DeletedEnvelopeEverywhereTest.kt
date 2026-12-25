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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * حذف ظرف واحد بيشيله من **كل** مكان بيرسم أظرف، مش من تبويب الأظرف بس.
 *
 * ماجيك حذف ظرف «محبوبة» في ١.٧.٠، واختفى من تبويب الأظرف وفضل ظاهر في شريط الأظرف
 * على الرئيسية. السبب إن الإخفاء كان في الـViewModel بتاع شاشة واحدة، والاستعلام اللي
 * بيقرا صفوف الشهر كان بيرجّع الظرف المحذوف زي أي ظرف. الاختبار ده بيقيس الأماكن
 * كلها من الداتابيز نفسها، مش من شاشة واحدة.
 *
 * الفلوس مابتهربش: الظرف بيخرج من كل قايمة ومن مخصص الشهر، لكن اللي اتصرف جوّه
 * بيتحسب في منصرف الشهر تحت «بدون ظرف» — نفس فكرة المصروف اللي من غير طريقة دفع.
 * يعني الإجماليات لسه بتساوي اللي في السجل، ومفيش شاشة بترسم اسمه تاني. صفوفه في
 * الداتابيز مابتتمسحش: مصاريفه لسه في السجل والبحث، واسترجاعه بيرجّع صف الشهر
 * ومخصصه ومصروفه زي ما كانوا بالحرف.
 */
@RunWith(AndroidJUnit4::class)
class DeletedEnvelopeEverywhereTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    private val house = "ظرف البيت"
    private val beloved = "محبوبة"
    private val transport = "ظرف المواصلات"

    private var novemberId = 0L
    private var decemberId = 0L
    private var belovedId = 0L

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

    /**
     * شهرين حقيقيين: نوفمبر مقفول وفيه صرف على الظروف التلاتة، وديسمبر مفتوح وفيه صرف
     * كمان. بعد كده «محبوبة» بيتحذف.
     */
    private suspend fun seedTwoMonthsThenDelete() {
        novemberId = repository.createMonth(2026, 11, salaryPiastres = 2_000_000L, payday = 25)
        repository.createEnvelope(house, kind = Envelope.KIND_VARIABLE)
        belovedId = repository.createEnvelope(beloved, kind = Envelope.KIND_VARIABLE)
        repository.createEnvelope(transport, kind = Envelope.KIND_VARIABLE)

        spend(monthId = novemberId, envelopeName = house, description = "بقالة نوفمبر", amount = 300_000L)
        spend(monthId = novemberId, envelopeName = beloved, description = "هدية نوفمبر", amount = 120_000L)
        spend(monthId = novemberId, envelopeName = transport, description = "بنزين نوفمبر", amount = 60_000L)
        repository.closeMonth(novemberId)

        decemberId = repository.createMonth(2026, 12, salaryPiastres = 2_000_000L, payday = 25)
        spend(monthId = decemberId, envelopeName = house, description = "بقالة ديسمبر", amount = 250_000L)
        spend(monthId = decemberId, envelopeName = beloved, description = "هدية ديسمبر", amount = 90_000L)
        spend(monthId = decemberId, envelopeName = transport, description = "بنزين ديسمبر", amount = 40_000L)

        repository.deleteEnvelope(belovedId)
    }

    private suspend fun spend(monthId: Long, envelopeName: String, description: String, amount: Long) {
        val row = repository.getEnvelopeBalances(monthId).first { it.name == envelopeName }
        repository.setEnvelopeAllocation(row.monthEnvelopeId, 500_000L)
        repository.addEnvelopeEntry(
            monthEnvelopeId = row.monthEnvelopeId,
            description = description,
            amountPiastres = amount,
            date = LocalDate.of(2026, if (monthId == novemberId) 11 else 12, 25),
            paymentMethod = "cash"
        )
    }

    @Test
    fun aDeletedEnvelopeIsGoneFromEveryListThatDrawsEnvelopes() = runBlocking {
        seedTwoMonthsThenDelete()

        // ١. الشهر المفتوح: الشريط على الرئيسية، وتبويب الأظرف، والتاريخ، وشاشة الإضافة.
        assertEquals(
            "شريط الرئيسية وتبويب الأظرف",
            listOf(house, transport).sorted(),
            repository.getEnvelopeBalances(decemberId).map { it.name }.sorted()
        )
        assertEquals(
            "قايمة الأظرف اللي شاشة الإضافة بتعرضها",
            listOf(house, transport).sorted(),
            repository.getActiveEnvelopes().map { it.name }.sorted()
        )

        // ٢. الشهر المقفول: التاريخ مايعرضوش كمان.
        assertEquals(
            "تاريخ نوفمبر",
            listOf(house, transport).sorted(),
            repository.getEnvelopeBalances(novemberId).map { it.name }.sorted()
        )

        // ٣. الدونات لشهر واحد وللتلات شهور.
        assertEquals(
            "دونات الشهر",
            listOf(house, transport).sorted(),
            repository.getEnvelopeBalances(decemberId)
                .filter { it.spentPiastres > 0L }
                .map { it.name }
                .sorted()
        )
        assertFalse(
            "دونات آخر ٣ شهور",
            repository.getEnvelopeSpendOverMonths(decemberId, 3).any { it.name == beloved }
        )
        assertEquals(
            "ومصروفه بيتحسب تحت «بدون ظرف»",
            210_000L,
            repository.getEnvelopeSpendOverMonths(decemberId, 3)
                .first { it.name == ORPHAN_ENVELOPE_LABEL }.spent
        )

        // ٤. تقرير السنة.
        assertFalse(
            "تقرير السنة",
            repository.getYearEnvelopeTotals(2026).any { it.name == beloved }
        )
        assertEquals(
            "وسنة ٢٠٢٦ فيها نفس الـ٢١٠ تحت «بدون ظرف»",
            210_000L,
            repository.getYearEnvelopeTotals(2026)
                .first { it.name == ORPHAN_ENVELOPE_LABEL }.spent
        )

        // ٥. المقارنة بالشهر اللي فات: مفيش صف للظرف المحذوف.
        val previous = repository.getPreviousEnvelopeSpend(decemberId)
        assertEquals("المقارنة بترجع نوفمبر", 11, previous?.month)
        assertFalse(
            "المقارنة مافيهاش الظرف المحذوف",
            previous?.spentByEnvelope?.containsKey(belovedId) == true
        )

        // ٦. إعداد الشهر: الترحيل للشهر الجاي مايشيلش فلوس ظرف محذوف.
        assertEquals(
            "صفوف إعداد الشهر",
            listOf(house, transport).sorted(),
            repository.getMonthEnvelopesWithNames(decemberId).map { it.envelopeName }.sorted()
        )
    }

    @Test
    fun theMonthKeepsTheMoneyButDropsTheEnvelopeRow() = runBlocking {
        seedTwoMonthsThenDelete()

        val summary = repository.getMonthSummary(decemberId)
        // صف الشهر خرج، فمفيش مخصص ليه.
        assertEquals("المخصص = الحي بس", 1_000_000L, summary.cashAllocated)
        assertEquals(
            "والفرق بينهم هو اللي في الشريط",
            1_000_000L,
            repository.getEnvelopeBalances(decemberId).sumOf { it.allocatedPiastres }
        )
        // لكن الفلوس اللي اتصرفت جوّه لسه محسوبة: الحي ٢٩٠٬٠٠٠ + ٩٠٬٠٠٠ بدون ظرف.
        assertEquals("المنصرف = الحي + بدون ظرف", 380_000L, summary.cashSpent)
        assertEquals(
            "و«بدون ظرف» بالظبط اللي اتصرف جوّه الظرف المحذوف",
            90_000L,
            repository.getOrphanEnvelopeSpend(decemberId)
        )
    }

    @Test
    fun theMoneyHeSpentStaysInTheLedger() = runBlocking {
        seedTwoMonthsThenDelete()

        // المصاريف نفسها مابتتمسحش: السجل والبحث بيلاقوها باسمها زي ما اتسجلت.
        val all = repository.getAllActivity(limit = 100)
        assertTrue(
            "مصروف «هدية ديسمبر» لسه في السجل",
            all.any { it.description == "هدية ديسمبر" && it.amountPiastres == 90_000L }
        )
        assertTrue(
            "ومصروف نوفمبر كمان",
            all.any { it.description == "هدية نوفمبر" }
        )
    }

    @Test
    fun restoringTheEnvelopeBringsBackItsRowItsAmountAndItsSpends() = runBlocking {
        seedTwoMonthsThenDelete()

        repository.restoreEnvelope(belovedId)

        val december = repository.getEnvelopeBalances(decemberId).firstOrNull { it.name == beloved }
        assertEquals("الظرف رجع للشهر", beloved, december?.name)
        assertEquals("بمخصصه", 500_000L, december?.allocatedPiastres)
        assertEquals("وبمصروفه", 90_000L, december?.spentPiastres)
        assertEquals(
            "ومصروف نوفمبر رجع معاه",
            120_000L,
            repository.getEnvelopeBalances(novemberId).first { it.name == beloved }.spentPiastres
        )
    }
}
