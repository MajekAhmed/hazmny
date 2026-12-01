package com.majek.hazmny.data.repository

import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.FixedObligationDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthObligationPaymentDao
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthObligationPayment
import com.majek.hazmny.data.database.entities.PaymentMethod
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Fast JVM unit tests for [HazmnyRepository] validation and aggregation logic.
 */
class HazmnyRepositoryTest {

    private lateinit var appDatabase: AppDatabase
    private lateinit var monthDao: MonthDao
    private lateinit var fixedObligationDao: FixedObligationDao
    private lateinit var monthObligationPaymentDao: MonthObligationPaymentDao
    private lateinit var envelopeDao: EnvelopeDao
    private lateinit var monthEnvelopeDao: MonthEnvelopeDao
    private lateinit var envelopeEntryDao: EnvelopeEntryDao
    private lateinit var extraExpenseDao: ExtraExpenseDao
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        appDatabase = mockk()
        monthDao = mockk(relaxed = true)
        fixedObligationDao = mockk(relaxed = true)
        monthObligationPaymentDao = mockk(relaxed = true)
        envelopeDao = mockk(relaxed = true)
        monthEnvelopeDao = mockk(relaxed = true)
        envelopeEntryDao = mockk(relaxed = true)
        extraExpenseDao = mockk(relaxed = true)

        every { appDatabase.monthDao() } returns monthDao
        every { appDatabase.fixedObligationDao() } returns fixedObligationDao
        every { appDatabase.monthObligationPaymentDao() } returns monthObligationPaymentDao
        every { appDatabase.envelopeDao() } returns envelopeDao
        every { appDatabase.monthEnvelopeDao() } returns monthEnvelopeDao
        every { appDatabase.envelopeEntryDao() } returns envelopeEntryDao
        every { appDatabase.extraExpenseDao() } returns extraExpenseDao

        repository = HazmnyRepository(appDatabase)
    }

    @Test
    fun getMonthSummaryCalculatesRemainingAndPaymentCounters() = runBlocking {
        val month = Month(id = 1L, month = 12, year = 2026, salaryAmount = 1_509_500L, salaryDay = 22)
        coEvery { monthDao.getById(1L) } returns month
        coEvery { monthObligationPaymentDao.getTotalDue(1L, PaymentMethod.ONLINE) } returns 161_000L
        coEvery { monthObligationPaymentDao.getTotalPaid(1L, PaymentMethod.ONLINE) } returns 89_500L
        coEvery { monthObligationPaymentDao.getTotalDue(1L, PaymentMethod.CASH) } returns 250_000L
        coEvery { monthObligationPaymentDao.getTotalPaid(1L, PaymentMethod.CASH) } returns 0L
        coEvery { monthObligationPaymentDao.countPaid(1L, PaymentMethod.ONLINE) } returns 5
        coEvery { monthObligationPaymentDao.countByMonth(1L, PaymentMethod.ONLINE) } returns 8
        coEvery { monthObligationPaymentDao.countPaid(1L, PaymentMethod.CASH) } returns 0
        coEvery { monthObligationPaymentDao.countByMonth(1L, PaymentMethod.CASH) } returns 1
        coEvery { monthEnvelopeDao.getTotalAllocated(1L) } returns 955_000L
        coEvery { monthEnvelopeDao.getByMonth(1L) } returns listOf(
            MonthEnvelope(id = 10L, monthId = 1L, envelopeId = 1L, allocatedAmount = 955_000L),
        )
        coEvery { envelopeEntryDao.getTotalSpent(10L) } returns 310_000L
        coEvery { extraExpenseDao.getTotalSpent(1L) } returns 8_000L

        val summary = repository.getMonthSummary(1L)

        assertEquals(1_509_500L, summary.salary)
        assertEquals(161_000L, summary.onlineDue)
        assertEquals(89_500L, summary.onlinePaid)
        assertEquals(250_000L, summary.cashFixedDue)
        assertEquals(0L, summary.cashFixedPaid)
        assertEquals(955_000L, summary.cashAllocated)
        assertEquals(310_000L, summary.cashSpent)
        assertEquals(8_000L, summary.extraSpent)
        assertEquals(1_509_500L - 161_000L - 250_000L - 955_000L - 8_000L, summary.remaining)
        assertEquals(5, summary.onlinePaidCount)
        assertEquals(8, summary.onlineTotalCount)
        assertEquals(0, summary.cashFixedPaidCount)
        assertEquals(1, summary.cashFixedTotalCount)
        // Cash on the dashboard = reserved envelopes + fixed cash payments due.
        assertEquals(955_000L + 250_000L, summary.cashTotal)
    }

    @Test
    fun closedMonthRejectsSoftDeleteAndPaymentToggle() = runBlocking {
        val closedMonth = Month(
            id = 2L,
            month = 11,
            year = 2026,
            salaryAmount = 1_000_000L,
            salaryDay = 25,
            isClosed = true,
        )
        coEvery { monthDao.getById(2L) } returns closedMonth
        coEvery { envelopeEntryDao.getById(5L) } returns EnvelopeEntry(
            id = 5L,
            monthEnvelopeId = 9L,
            description = "بقالة",
            amount = 10_000L,
            date = LocalDate.of(2026, 11, 25),
        )
        coEvery { monthEnvelopeDao.getById(9L) } returns MonthEnvelope(
            id = 9L,
            monthId = 2L,
            envelopeId = 1L,
            allocatedAmount = 100_000L,
        )
        coEvery { monthObligationPaymentDao.getById(7L) } returns MonthObligationPayment(
            id = 7L,
            monthId = 2L,
            obligationId = 3L,
            amountPaid = 40_000L,
        )

        var deleteRejected = false
        try {
            repository.softDeleteEnvelopeEntry(5L)
        } catch (expected: IllegalArgumentException) {
            deleteRejected = true
        }
        assertTrue(deleteRejected)
        coVerify(exactly = 0) { envelopeEntryDao.softDelete(any(), any(), any()) }

        var toggleRejected = false
        try {
            repository.markObligationPaid(7L, paid = true)
        } catch (expected: IllegalArgumentException) {
            toggleRejected = true
        }
        assertTrue(toggleRejected)
        coVerify(exactly = 0) { monthObligationPaymentDao.markPaid(any(), any(), any()) }
    }
}
