package com.majek.hazmny.data.repository

import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthOnlinePaymentDao
import com.majek.hazmny.data.database.dao.OnlineObligationDao
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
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
    private lateinit var onlineObligationDao: OnlineObligationDao
    private lateinit var monthOnlinePaymentDao: MonthOnlinePaymentDao
    private lateinit var envelopeDao: EnvelopeDao
    private lateinit var monthEnvelopeDao: MonthEnvelopeDao
    private lateinit var envelopeEntryDao: EnvelopeEntryDao
    private lateinit var extraExpenseDao: ExtraExpenseDao
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        appDatabase = mockk()
        monthDao = mockk(relaxed = true)
        onlineObligationDao = mockk(relaxed = true)
        monthOnlinePaymentDao = mockk(relaxed = true)
        envelopeDao = mockk(relaxed = true)
        monthEnvelopeDao = mockk(relaxed = true)
        envelopeEntryDao = mockk(relaxed = true)
        extraExpenseDao = mockk(relaxed = true)

        every { appDatabase.monthDao() } returns monthDao
        every { appDatabase.onlineObligationDao() } returns onlineObligationDao
        every { appDatabase.monthOnlinePaymentDao() } returns monthOnlinePaymentDao
        every { appDatabase.envelopeDao() } returns envelopeDao
        every { appDatabase.monthEnvelopeDao() } returns monthEnvelopeDao
        every { appDatabase.envelopeEntryDao() } returns envelopeEntryDao
        every { appDatabase.extraExpenseDao() } returns extraExpenseDao

        repository = HazmnyRepository(appDatabase)
    }

    @Test
    fun getMonthSummaryCalculatesRemainingAndOnlineCounters() = runBlocking {
        val month = Month(id = 1L, month = 12, year = 2026, salaryAmount = 1_509_500L, salaryDay = 22)
        coEvery { monthDao.getById(1L) } returns month
        coEvery { monthOnlinePaymentDao.getTotalDue(1L) } returns 217_000L
        coEvery { monthOnlinePaymentDao.getTotalPaid(1L) } returns 145_500L
        coEvery { monthOnlinePaymentDao.countPaid(1L) } returns 7
        coEvery { monthOnlinePaymentDao.countByMonth(1L) } returns 10
        coEvery { monthEnvelopeDao.getTotalAllocated(1L) } returns 855_000L
        coEvery { monthEnvelopeDao.getByMonth(1L) } returns listOf(
            MonthEnvelope(id = 10L, monthId = 1L, envelopeId = 1L, allocatedAmount = 855_000L),
        )
        coEvery { envelopeEntryDao.getTotalSpent(10L) } returns 120_000L
        coEvery { extraExpenseDao.getTotalSpent(1L) } returns 30_000L

        val summary = repository.getMonthSummary(1L)

        assertEquals(1_509_500L, summary.salary)
        assertEquals(217_000L, summary.onlineDue)
        assertEquals(145_500L, summary.onlinePaid)
        assertEquals(855_000L, summary.cashAllocated)
        assertEquals(120_000L, summary.cashSpent)
        assertEquals(30_000L, summary.extraSpent)
        assertEquals(1_509_500L - 217_000L - 855_000L - 30_000L, summary.remaining)
        assertEquals(7, summary.onlinePaidCount)
        assertEquals(10, summary.onlineTotalCount)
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
        coEvery { monthOnlinePaymentDao.getById(7L) } returns MonthOnlinePayment(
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
            repository.markOnlinePaid(7L, paid = true)
        } catch (expected: IllegalArgumentException) {
            toggleRejected = true
        }
        assertTrue(toggleRejected)
        coVerify(exactly = 0) { monthOnlinePaymentDao.markPaid(any(), any(), any()) }
    }
}
