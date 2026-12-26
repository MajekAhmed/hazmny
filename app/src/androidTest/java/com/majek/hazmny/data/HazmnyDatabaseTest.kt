package com.majek.hazmny.data

import com.majek.hazmny.data.demo.DemoData

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Integration tests for the data layer on a real SQLite in-memory database.
 * They cover the month engine rules from PROJECT.md §3/§6:
 * copying a month, installments that already ended, closing a month,
 * and the money roll-ups.
 */
@RunWith(AndroidJUnit4::class)
class HazmnyDatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createMonthCopiesEnvelopesAndObligations() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", sortOrder = 1),
            Envelope(name = "ظرف الخروج", sortOrder = 2)
        )
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 1_500_000L, payday = 25)

        val envelopes = repository.getMonthEnvelopes(monthId)
        assertEquals(2, envelopes.size)
        assertEquals(0L, envelopes.first().allocatedAmount)

        repository.setEnvelopeAllocation(envelopes.first().id, 400_000L)
        val nextMonthId = repository.createMonth(2026, 12, salaryPiastres = 1_600_000L, payday = 25)

        val copied = repository.getMonthEnvelopes(nextMonthId)
        assertEquals(2, copied.size)
        assertEquals(
            "the new month copies last month's allocation",
            400_000L,
            copied.first { it.envelopeId == envelopes.first().envelopeId }.allocatedAmount
        )
    }

    @Test
    fun createMonthIsIdempotent() = runBlocking {
        val first = repository.createMonth(2026, 11, 1_000_000L, 25)
        val second = repository.createMonth(2026, 11, 2_000_000L, 25)

        assertEquals(first, second)
        assertEquals(1, repository.getAllMonths().size)
    }

    @Test
    fun createMonthRejectsInvalidSalaryAndPayday() = runBlocking {
        var failed = false
        try {
            repository.createMonth(2026, 11, salaryPiastres = 0L, payday = 25)
        } catch (expected: IllegalArgumentException) {
            failed = true
        }
        assertTrue("zero salary must be rejected", failed)

        // Paydays are 21..31 and 1 now (PaydayCalendar), so 30 is a real payday and only a day
        // outside that set is refused.
        failed = false
        try {
            repository.createMonth(2026, 11, salaryPiastres = 100_000L, payday = 30)
        } catch (expected: IllegalArgumentException) {
            failed = true
        }
        assertTrue("payday 30 must be accepted now", !failed)
        assertTrue(
            "and the month it opened uses that payday",
            repository.getAllMonths().any { it.salaryDay == 30 }
        )

        // 20 is a real payday now: every day from 1 to 31 is, and only 0 and 32 are outside it.
        listOf(0, 32).forEach { invalid ->
            var refused = false
            try {
                repository.createMonth(2027, 1, salaryPiastres = 100_000L, payday = invalid)
            } catch (expected: IllegalArgumentException) {
                refused = true
            }
            assertTrue("payday $invalid must be refused", refused)
        }
    }

    @Test
    fun endedInstallmentsAreNotCarriedOver() = runBlocking {
        val ended = repository.createMonth(2026, 11, 1_000_000L, 25)
        val months = repository.getAllMonths()
        assertNotNull(ended)
        assertEquals(1, months.size)

        // An obligation that ended before December must be skipped there.
        val obligationDao = database.onlineObligationDao()
        obligationDao.insert(
            com.majek.hazmny.data.database.entities.OnlineObligation(
                name = "قسط منتهي",
                amount = 50_000L,
                category = "اقساط",
                paymentTool = "كارت",
                endDate = LocalDate.of(2026, 10, 1)
            )
        )
        val decemberId = repository.createMonth(2026, 12, 1_000_000L, 25)

        assertTrue(
            "an installment that ended in October must not appear in December",
            repository.getOnlinePaymentsWithNames(decemberId).isEmpty()
        )
    }

    @Test
    fun summaryRollsUpOnlineAndCash() = runBlocking {
        database.envelopeDao().insert(Envelope(name = "ظرف البيت", sortOrder = 1))
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 1_000_000L, payday = 25)
        val monthEnvelope = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(monthEnvelope.id, 300_000L)

        // تاريخ جوه الشهر نفسه: الحركة اللي بعد آخر الشهر مش من مصروفه.
        repository.addEnvelopeEntry(
            monthEnvelope.id, "بقالة", 120_000L, java.time.LocalDate.of(2026, 11, 10)
        )
        repository.addExtraExpense(monthId, "حلاق", 30_000L, java.time.LocalDate.of(2026, 11, 10))

        val summary = repository.getMonthSummary(monthId)
        assertEquals(1_000_000L, summary.salary)
        assertEquals(300_000L, summary.cashAllocated)
        assertEquals(120_000L, summary.cashSpent)
        assertEquals(30_000L, summary.extraSpent)
        assertEquals(1_000_000L - 300_000L - 30_000L, summary.remaining)
        assertFalse(summary.isClosed)
    }

    @Test
    fun closedMonthBecomesReadOnly() = runBlocking {
        database.envelopeDao().insert(Envelope(name = "ظرف البيت", sortOrder = 1))
        val monthId = repository.createMonth(2026, 11, 1_000_000L, 25)
        val monthEnvelope = repository.getMonthEnvelopes(monthId).first()

        repository.closeMonth(monthId)

        var rejected = false
        try {
            repository.addEnvelopeEntry(monthEnvelope.id, "متأخر", 10_000L)
        } catch (expected: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("a closed month must reject new expenses", rejected)
    }

    @Test
    fun softDeleteKeepsTheRow() = runBlocking {
        database.envelopeDao().insert(Envelope(name = "ظرف البيت", sortOrder = 1))
        val monthId = repository.createMonth(2026, 11, 1_000_000L, 25)
        val monthEnvelope = repository.getMonthEnvelopes(monthId).first()
        val entryId = repository.addEnvelopeEntry(monthEnvelope.id, "بقالة", 50_000L)

        repository.softDeleteEnvelopeEntry(entryId)

        assertTrue(repository.getEnvelopeEntries(monthEnvelope.id).isEmpty())
        assertNotNull("the row must still exist", database.envelopeEntryDao().getById(entryId))
        assertEquals(0L, database.envelopeEntryDao().getTotalSpent(monthEnvelope.id, java.time.LocalDate.now()))
    }

    @Test
    fun seedingDemoDataIsSafeToRunTwice() = runBlocking {
        repository.seedDemoDataIfEmpty()
        repository.seedDemoDataIfEmpty()

        // من الداتا نفسها مش رقم مكتوب بإيد: الأرقام القديمة بقت قديمة على المجموعة الجديدة.
        assertEquals(DemoData.envelopes.size, database.envelopeDao().getAll().size)
        assertEquals(
            DemoData.obligations.size + DemoData.envelopeBills.size + DemoData.installments.size,
            database.onlineObligationDao().getAll().size
        )
        // الشهر المفتوح + شهور التاريخ اللي الداتا بتزرعها للتقارير.
        assertEquals(DemoData.history.size + 1, repository.getAllMonths().size)

        val month = repository.getLatestMonth()
        assertNotNull(month)
        val summary = repository.getMonthSummary(month!!.id)
        assertEquals(DemoData.SALARY_PIASTRES, summary.salary)
        // Derived from DemoData instead of typed in: the figures below were hardcoded
        // against an older sample set and quietly stopped matching it.
        // onlineDue is everything due online this month, paid or not - the same figure
        // the dashboard's "أون لاين" card and the online tab's total show.
        // بعد التوزيع: الأون لاين هو اللي لسه بره الأظرف بس (الأقساط اللي من غير ظرف)،
        // وكل التزام ليه ظرف بقى بيتحسب جوه ظرفه.
        val outside = DemoData.obligations.filter { it.envelope == null }
        assertEquals(outside.sumOf { it.amount }, summary.onlineDue)
        assertEquals(outside.filter { it.paidThisMonth }.sumOf { it.amount }, summary.onlinePaid)
        assertEquals(outside.count { it.paidThisMonth }, summary.onlinePaidCount)
        assertEquals(outside.size, summary.onlineTotalCount)
        assertEquals(
            DemoData.envelopes.filter { it.isActive }.sumOf { it.allocation },
            summary.cashAllocated
        )
        // الداتا التجريبية فيها حركة على ظرف، فالمصروف بيتقارن بمجموع الأظرف نفسها
        // بدل ما نفترض إنه صفر.
        assertEquals(
            repository.getEnvelopeBalances(month.id).sumOf { it.spentPiastres },
            summary.cashSpent
        )
        // المصاريف برّه الأظرف (اللابتوب) بتتخصم من المتبقي زي الالتزامات: الفلوس خرجت
        // فعلًا، فالمتبقي لازم يقلّها. التوقع القديم مكانش بيعمل كده، فكان بيقول 484,000
        // والتطبيق 459,000 — والتطبيق هو الصح.
        assertEquals(
            DemoData.SALARY_PIASTRES - outside.sumOf { it.amount } -
                DemoData.envelopes.filter { it.isActive }.sumOf { it.allocation } -
                DemoData.extraExpenses.sumOf { it.amount },
            summary.remaining
        )
    }
    /**
     * تسوية: the balance follows what he counted, and the difference is its own row.
     * Nothing already recorded is rewritten, and counting again with the same number
     * writes nothing at all.
     */
    @Test
    fun reconcileWritesTheDifferenceAsItsOwnRow() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف المواصلات", kind = Envelope.KIND_VARIABLE, sortOrder = 1)
        )
        val monthId = repository.createMonth(2026, 11, 1_000_000L, 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 800_00L)
        repository.addEnvelopeEntry(row.id, "تاكسي", 200_00L, java.time.LocalDate.of(2026, 11, 10))
        assertEquals(600_00L, repository.getEnvelopeRemaining(row.id, 800_00L))

        // عدّ 450 في إيده، والتطبيق فاكر 600: الفرق 150 بيتسجل كحركة تسوية.
        val adjustmentId = repository.reconcileEnvelope(row.id, realRemainingPiastres = 450_00L)
        assertNotNull(adjustmentId)
        assertEquals(450_00L, repository.getEnvelopeRemaining(row.id, 800_00L))
        val entries = repository.getEnvelopeEntries(row.id)
        assertTrue(entries.any { it.id == adjustmentId && it.isAdjustment })
        assertEquals("المصروف الأصلي زي ما هو", 1, entries.count { !it.isAdjustment })

        // نفس العدّ تاني: مفيش صف جديد.
        assertNull(repository.reconcileEnvelope(row.id, realRemainingPiastres = 450_00L))
        assertEquals(2, repository.getEnvelopeEntries(row.id).size)

        // ولو عدّ أكتر من اللي فاضل، الفرق بيرجع بالعكس.
        repository.reconcileEnvelope(row.id, realRemainingPiastres = 500_00L)
        assertEquals(500_00L, repository.getEnvelopeRemaining(row.id, 800_00L))
    }

}
