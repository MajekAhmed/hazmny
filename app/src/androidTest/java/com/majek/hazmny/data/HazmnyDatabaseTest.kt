package com.majek.hazmny.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.FixedObligation
import com.majek.hazmny.data.database.entities.PaymentMethod
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
            AppDatabase::class.java,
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
            Envelope(name = "ظرف الخروج", sortOrder = 2),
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
            copied.first { it.envelopeId == envelopes.first().envelopeId }.allocatedAmount,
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

        failed = false
        try {
            repository.createMonth(2026, 11, salaryPiastres = 100_000L, payday = 30)
        } catch (expected: IllegalArgumentException) {
            failed = true
        }
        assertTrue("payday outside 21..28 must be rejected", failed)
    }

    @Test
    fun endedInstallmentsAreNotCarriedOver() = runBlocking {
        val ended = repository.createMonth(2026, 11, 1_000_000L, 25)
        val months = repository.getAllMonths()
        assertNotNull(ended)
        assertEquals(1, months.size)

        // An obligation that ended before December must be skipped there.
        val obligationDao = database.fixedObligationDao()
        obligationDao.insert(
            FixedObligation(
                name = "قسط منتهي",
                amount = 50_000L,
                category = "اقساط",
                paymentTool = "كارت",
                endDate = LocalDate.of(2026, 10, 1),
            ),
        )
        val decemberId = repository.createMonth(2026, 12, 1_000_000L, 25)

        assertTrue(
            "an installment that ended in October must not appear in December",
            repository.getOnlinePaymentsWithNames(decemberId).isEmpty(),
        )
    }

    @Test
    fun cashFixedObligationIsPaidOnceAndIsNotAnEnvelope() = runBlocking {
        database.fixedObligationDao().insert(
            FixedObligation(
                name = "جمعية العمرة",
                amount = 250_000L,
                category = "جمعية",
                paymentTool = "نقدي",
                paymentMethod = PaymentMethod.CASH,
            ),
        )
        val monthId = repository.createMonth(2026, 12, 1_509_500L, 22)

        // No envelope row was created for the cash payment.
        assertTrue(repository.getMonthEnvelopes(monthId).isEmpty())

        val cashPayments = repository.getCashPaymentsWithNames(monthId)
        assertEquals(1, cashPayments.size)
        assertEquals(250_000L, cashPayments.first().obligationAmount)

        repository.markObligationPaid(cashPayments.first().id, paid = true)

        val summary = repository.getMonthSummary(monthId)
        assertEquals(250_000L, summary.cashFixedDue)
        assertEquals(250_000L, summary.cashFixedPaid)
        assertEquals(1 to 1, repository.getCashFixedPaidProgress(monthId))
        assertEquals(1_509_500L - 250_000L, summary.remaining)
    }

    @Test
    fun summaryRollsUpOnlineAndCash() = runBlocking {
        database.envelopeDao().insert(Envelope(name = "ظرف البيت", sortOrder = 1))
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 1_000_000L, payday = 25)
        val monthEnvelope = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(monthEnvelope.id, 300_000L)

        repository.addEnvelopeEntry(monthEnvelope.id, "بقالة", 120_000L)
        repository.addExtraExpense(monthId, "حلاق", 30_000L)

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
        database.fixedObligationDao().insert(
            FixedObligation(
                name = "إنترنت",
                amount = 40_000L,
                category = "اتصالات",
                paymentTool = "حساب بنكي",
            ),
        )
        val monthId = repository.createMonth(2026, 11, 1_000_000L, 25)
        val monthEnvelope = repository.getMonthEnvelopes(monthId).first()
        val entryId = repository.addEnvelopeEntry(monthEnvelope.id, "مشتريات", 10_000L)
        val paymentId = repository.getOnlinePaymentsWithNames(monthId).first().id

        repository.closeMonth(monthId)

        var rejected = false
        try {
            repository.addEnvelopeEntry(monthEnvelope.id, "متأخر", 10_000L)
        } catch (expected: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("a closed month must reject new expenses", rejected)

        rejected = false
        try {
            repository.softDeleteEnvelopeEntry(entryId)
        } catch (expected: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("a closed month must reject deleting expenses", rejected)

        rejected = false
        try {
            repository.markObligationPaid(paymentId, paid = true)
        } catch (expected: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("a closed month must reject toggling fixed payments", rejected)
    }

    @Test
    fun markObligationPaidUpdatesCounterAndTotals() = runBlocking {
        database.fixedObligationDao().insertAll(
            FixedObligation(
                name = "إنترنت",
                amount = 45_000L,
                category = "اتصالات",
                paymentTool = "حساب بنكي",
            ),
            FixedObligation(
                name = "موبايل",
                amount = 20_000L,
                category = "اتصالات",
                paymentTool = "حساب بنكي",
            ),
        )
        val monthId = repository.createMonth(2026, 11, 1_000_000L, 25)
        val payments = repository.getOnlinePaymentsWithNames(monthId)
        assertEquals(0 to 2, repository.getOnlinePaidProgress(monthId))

        val firstPayment = payments.first { it.obligationName == "إنترنت" }
        repository.markObligationPaid(firstPayment.id, paid = true)
        assertEquals(1 to 2, repository.getOnlinePaidProgress(monthId))
        assertEquals(45_000L, repository.getTotalOnlinePaid(monthId))

        repository.markObligationPaid(firstPayment.id, paid = false)
        assertEquals(0 to 2, repository.getOnlinePaidProgress(monthId))
        assertEquals(0L, repository.getTotalOnlinePaid(monthId))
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
        assertEquals(0L, database.envelopeEntryDao().getTotalSpent(monthEnvelope.id))
    }

    @Test
    fun seedingDemoDataIsSafeToRunTwice() = runBlocking {
        repository.seedDemoDataIfEmpty()
        repository.seedDemoDataIfEmpty()

        assertEquals(9, database.envelopeDao().getAll().size)
        assertEquals(11, database.fixedObligationDao().getAll().size)
        assertEquals(2, repository.getAllMonths().size)

        val month = repository.getLatestMonth()
        assertNotNull(month)
        assertEquals(12, month!!.month)
        val summary = repository.getMonthSummary(month.id)
        assertEquals(1_509_500L, summary.salary)
        assertEquals(161_000L, summary.onlineDue) // 2,170 − ended تكييف 560
        assertEquals(89_500L, summary.onlinePaid)
        assertEquals(5, summary.onlinePaidCount)
        assertEquals(8, summary.onlineTotalCount)
        assertEquals(250_000L, summary.cashFixedDue)
        assertEquals(0L, summary.cashFixedPaid)
        assertEquals(0, summary.cashFixedPaidCount)
        assertEquals(1, summary.cashFixedTotalCount)
        assertEquals(955_000L, summary.cashAllocated)
        assertEquals(310_000L, summary.cashSpent)
        assertEquals(8_000L, summary.extraSpent)
        assertEquals(135_500L, summary.remaining)
    }
}
