package com.majek.hazmny.data.repository

import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthOnlinePaymentDao
import com.majek.hazmny.data.database.dao.OnlineObligationDao
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.OnlineObligation
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single source of truth for business logic (AGENTS.md §4).
 * Composables never talk to a DAO directly.
 */
class HazmnyRepository(private val appDatabase: AppDatabase) {

    private val monthDao: MonthDao = appDatabase.monthDao()
    private val onlineObligationDao: OnlineObligationDao = appDatabase.onlineObligationDao()
    private val monthOnlinePaymentDao: MonthOnlinePaymentDao = appDatabase.monthOnlinePaymentDao()
    private val envelopeDao: EnvelopeDao = appDatabase.envelopeDao()
    private val monthEnvelopeDao: MonthEnvelopeDao = appDatabase.monthEnvelopeDao()
    private val envelopeEntryDao: EnvelopeEntryDao = appDatabase.envelopeEntryDao()
    private val extraExpenseDao: ExtraExpenseDao = appDatabase.extraExpenseDao()

    // ==================== Months ====================

    suspend fun insertMonth(month: Month): Long = monthDao.insert(month)

    suspend fun getMonthById(id: Long): Month? = monthDao.getById(id)

    suspend fun getMonthByMonthYear(month: Int, year: Int): Month? =
        monthDao.getByMonthYear(month, year)

    suspend fun getLatestMonth(): Month? = monthDao.getLatestMonth()

    suspend fun getAllMonths(): List<Month> = monthDao.getAll()

    suspend fun closeMonth(id: Long) = monthDao.closeMonth(id, LocalDate.now())

    fun observeMonths(): Flow<List<Month>> = monthDao.observeAll()

    // ==================== Envelope entries ====================

    /**
     * Adds an expense to an envelope. The remaining balance is always derived
     * from the entries (allocated - sum(entries)), so there is no counter to
     * drift out of sync.
     */
    suspend fun addEnvelopeEntry(
        monthEnvelopeId: Long,
        description: String,
        amount: Long,
        date: LocalDate
    ): Long {
        require(amount > 0) { "amount must be positive" }
        val entry = EnvelopeEntry(
            monthEnvelopeId = monthEnvelopeId,
            description = description,
            amount = amount,
            date = date
        )
        return envelopeEntryDao.insert(entry)
    }

    suspend fun getEnvelopeEntries(monthEnvelopeId: Long): List<EnvelopeEntry> =
        envelopeEntryDao.getByMonthEnvelope(monthEnvelopeId)

    suspend fun getEnvelopeEntryById(id: Long): EnvelopeEntry? = envelopeEntryDao.getById(id)

    suspend fun softDeleteEnvelopeEntry(id: Long) {
        val now = LocalDate.now()
        envelopeEntryDao.softDelete(id, now, now)
    }

    /** Remaining money in one envelope for one month. */
    suspend fun getEnvelopeRemaining(monthEnvelopeId: Long, allocatedAmount: Long): Long {
        val spent = envelopeEntryDao.getTotalSpent(monthEnvelopeId)
        return allocatedAmount - spent
    }

    // ==================== Envelopes (templates) ====================

    suspend fun getActiveEnvelopes(): List<Envelope> = envelopeDao.getActive()

    fun observeActiveEnvelopes(): Flow<List<Envelope>> = envelopeDao.observeActive()

    // ==================== Online obligations ====================

    suspend fun getActiveOnlineObligations(): List<OnlineObligation> =
        onlineObligationDao.getActive()

    fun observeActiveOnlineObligations(): Flow<List<OnlineObligation>> =
        onlineObligationDao.observeActive()

    suspend fun markOnlinePaymentPaid(paymentId: Long) {
        val now = LocalDate.now()
        monthOnlinePaymentDao.markPaid(paymentId, now, now)
    }

    // ==================== Extra expenses ====================

    suspend fun insertExtraExpense(expense: ExtraExpense): Long =
        extraExpenseDao.insert(expense)

    suspend fun getExtraExpenses(monthId: Long): List<ExtraExpense> =
        extraExpenseDao.getByMonth(monthId)

    suspend fun getTotalExtraExpenses(monthId: Long): Long = extraExpenseDao.getTotalSpent(monthId)

    suspend fun softDeleteExtraExpense(id: Long) {
        val now = LocalDate.now()
        extraExpenseDao.softDelete(id, now, now)
    }

    // ==================== Monthly totals ====================

    /**
     * Cash spent = everything recorded inside the month's envelopes
     * plus the extra expenses paid from the remaining salary.
     */
    suspend fun getTotalCashSpent(monthId: Long): Long {
        val envelopes = monthEnvelopeDao.getByMonth(monthId)
        var total = 0L
        envelopes.forEach { monthEnvelope ->
            total += envelopeEntryDao.getTotalSpent(monthEnvelope.id)
        }
        total += extraExpenseDao.getTotalSpent(monthId)
        return total
    }

    /** Online money actually paid in a month. */
    suspend fun getTotalOnlinePaid(monthId: Long): Long =
        monthOnlinePaymentDao.getTotalPaid(monthId)

    /**
     * Remaining = salary - (online paid + cash spent).
     * See PROJECT.md §3.
     */
    suspend fun getRemainingBalance(month: Month): Long {
        val onlinePaid = getTotalOnlinePaid(month.id)
        val cashSpent = getTotalCashSpent(month.id)
        return month.salaryAmount - onlinePaid - cashSpent
    }

    /** Paid / total online obligations for the dashboard counter. */
    suspend fun getOnlinePaidProgress(monthId: Long): Pair<Int, Int> {
        val paid = monthOnlinePaymentDao.countPaid(monthId)
        val total = monthOnlinePaymentDao.countByMonth(monthId)
        return paid to total
    }

    companion object {
        @Volatile
        private var INSTANCE: HazmnyRepository? = null

        fun getInstance(appDatabase: AppDatabase): HazmnyRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HazmnyRepository(appDatabase).also { INSTANCE = it }
            }
        }
    }
}
