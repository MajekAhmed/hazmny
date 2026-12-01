package com.majek.hazmny.data.repository

import androidx.room.withTransaction
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.FixedObligationDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthObligationPaymentDao
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.FixedObligation
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthObligationPayment
import com.majek.hazmny.data.database.entities.PaymentMethod
import com.majek.hazmny.data.demo.DemoDataSeeder
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single source of truth for business logic (AGENTS.md §4).
 * Every write that touches more than one table runs inside one Room transaction.
 *
 * Money leaving the salary has three shapes (owner decision, 2026-11-30):
 * - a fixed obligation paid once, online or cash ([FixedObligation]);
 * - an envelope reserved for spending during the month ([MonthEnvelope]);
 * - an extra expense paid from what is left ([ExtraExpense]).
 */
class HazmnyRepository(private val appDatabase: AppDatabase) {

    private val monthDao: MonthDao = appDatabase.monthDao()
    private val fixedObligationDao: FixedObligationDao = appDatabase.fixedObligationDao()
    private val monthObligationPaymentDao: MonthObligationPaymentDao =
        appDatabase.monthObligationPaymentDao()
    private val envelopeDao: EnvelopeDao = appDatabase.envelopeDao()
    private val monthEnvelopeDao: MonthEnvelopeDao = appDatabase.monthEnvelopeDao()
    private val envelopeEntryDao: EnvelopeEntryDao = appDatabase.envelopeEntryDao()
    private val extraExpenseDao: ExtraExpenseDao = appDatabase.extraExpenseDao()

    // ==================== Months ====================

    suspend fun getMonthById(id: Long): Month? = monthDao.getById(id)

    suspend fun getMonthByMonthYear(month: Int, year: Int): Month? =
        monthDao.getByMonthYear(month, year)

    suspend fun getLatestMonth(): Month? = monthDao.getLatestMonth()

    suspend fun getAllMonths(): List<Month> = monthDao.getAll()

    fun observeMonths(): Flow<List<Month>> = monthDao.observeAll()

    /**
     * Creates a month and seeds it from the previous one:
     * - one [MonthEnvelope] per active envelope, with last month's allocation
     * - one [MonthObligationPayment] per active obligation (online or cash), unpaid
     * - installments that already ended before the month are skipped (PROJECT.md §6)
     *
     * Returns the new month id, or the existing id when the month already exists.
     */
    suspend fun createMonth(
        year: Int,
        month: Int,
        salaryPiastres: Long,
        payday: Int,
        copyFromPrevious: Boolean = true,
    ): Long {
        require(salaryPiastres > 0) { "salary must be positive" }
        require(payday in 21..28) { "payday must be between 21 and 28" }
        require(month in 1..12) { "month must be between 1 and 12" }

        monthDao.getByMonthYear(month, year)?.let { return it.id }

        return appDatabase.withTransaction {
            val now = LocalDate.now()
            val monthId = monthDao.insert(
                Month(
                    month = month,
                    year = year,
                    salaryAmount = salaryPiastres,
                    salaryDay = payday,
                    createdAt = now,
                    updatedAt = now,
                ),
            )

            val previous = if (copyFromPrevious) monthDao.getPreviousMonth(month, year) else null
            copyActiveEnvelopes(monthId, previous, now)
            seedObligationPayments(monthId, year, month, now)

            monthId
        }
    }

    /** Opens the month with one row per active envelope, copying last month's allocation. */
    private suspend fun copyActiveEnvelopes(
        monthId: Long,
        previous: Month?,
        now: LocalDate,
    ) {
        val previousAllocations = previous
            ?.let { monthEnvelopeDao.getByMonth(it.id) }
            ?.associate { it.envelopeId to it.allocatedAmount }
            ?: emptyMap()

        val activeEnvelopes = envelopeDao.getActive()
        if (activeEnvelopes.isEmpty()) return

        monthEnvelopeDao.insertAll(
            activeEnvelopes.map { envelope ->
                MonthEnvelope(
                    monthId = monthId,
                    envelopeId = envelope.id,
                    allocatedAmount = previousAllocations[envelope.id] ?: 0L,
                    createdAt = now,
                    updatedAt = now,
                )
            },
        )
    }

    /** Creates the unpaid payment row of every fixed obligation still running this month. */
    private suspend fun seedObligationPayments(
        monthId: Long,
        year: Int,
        month: Int,
        now: LocalDate,
    ) {
        val monthStart = LocalDate.of(year, month, 1)
        val activeObligations = fixedObligationDao.getActive()
            .filter { obligation ->
                // An installment that ended before this month is not carried over.
                val end = obligation.endDate
                end == null || !end.isBefore(monthStart)
            }
        if (activeObligations.isEmpty()) return

        monthObligationPaymentDao.insertAll(
            activeObligations.map { obligation ->
                MonthObligationPayment(
                    monthId = monthId,
                    obligationId = obligation.id,
                    amountPaid = obligation.amount,
                    isPaid = false,
                    paymentMethod = obligation.paymentMethod,
                    createdAt = now,
                    updatedAt = now,
                )
            },
        )
    }

    /** Closes a month, which makes it read-only (PROJECT.md §6). */
    suspend fun closeMonth(id: Long) {
        monthDao.closeMonth(id, LocalDate.now())
    }

    suspend fun updateSalary(monthId: Long, salaryPiastres: Long, payday: Int) {
        require(salaryPiastres > 0) { "salary must be positive" }
        require(payday in 21..28) { "payday must be between 21 and 28" }
        requireEditable(monthId)
        monthDao.updateSalary(monthId, salaryPiastres, payday, LocalDate.now())
    }

    /** Aggregated numbers the dashboard needs, in piastres. */
    suspend fun getMonthSummary(monthId: Long): MonthSummary {
        val month = requireNotNull(monthDao.getById(monthId)) { "month $monthId not found" }
        val onlineDue = monthObligationPaymentDao.getTotalDue(monthId, PaymentMethod.ONLINE)
        val onlinePaid = monthObligationPaymentDao.getTotalPaid(monthId, PaymentMethod.ONLINE)
        val cashFixedDue = monthObligationPaymentDao.getTotalDue(monthId, PaymentMethod.CASH)
        val cashFixedPaid = monthObligationPaymentDao.getTotalPaid(monthId, PaymentMethod.CASH)
        val cashAllocated = monthEnvelopeDao.getTotalAllocated(monthId)
        val cashSpent = getTotalCashSpent(monthId)
        val extraSpent = extraExpenseDao.getTotalSpent(monthId)

        return MonthSummary(
            month = month,
            salary = month.salaryAmount,
            onlineDue = onlineDue,
            onlinePaid = onlinePaid,
            cashFixedDue = cashFixedDue,
            cashFixedPaid = cashFixedPaid,
            cashAllocated = cashAllocated,
            cashSpent = cashSpent,
            extraSpent = extraSpent,
            remaining = month.salaryAmount - onlineDue - cashFixedDue - cashAllocated - extraSpent,
            onlinePaidCount = monthObligationPaymentDao.countPaid(monthId, PaymentMethod.ONLINE),
            onlineTotalCount = monthObligationPaymentDao.countByMonth(monthId, PaymentMethod.ONLINE),
            cashFixedPaidCount = monthObligationPaymentDao.countPaid(monthId, PaymentMethod.CASH),
            cashFixedTotalCount = monthObligationPaymentDao.countByMonth(monthId, PaymentMethod.CASH),
            isClosed = month.isClosed,
        )
    }

    // ==================== Envelope entries ====================

    /** Adds an expense inside an envelope. Closed months are read-only. */
    suspend fun addEnvelopeEntry(
        monthEnvelopeId: Long,
        description: String,
        amountPiastres: Long,
        date: LocalDate = LocalDate.now(),
    ): Long {
        require(amountPiastres > 0) { "amount must be positive" }
        require(description.isNotBlank()) { "description is required" }
        require(description.length <= 50) { "description is too long" }

        val monthEnvelope = requireNotNull(monthEnvelopeDao.getById(monthEnvelopeId)) {
            "envelope row not found"
        }

        requireEditable(monthEnvelope.monthId)

        return envelopeEntryDao.insert(
            EnvelopeEntry(
                monthEnvelopeId = monthEnvelopeId,
                description = description,
                amount = amountPiastres,
                date = date,
            ),
        )
    }

    suspend fun getEnvelopeEntries(monthEnvelopeId: Long): List<EnvelopeEntry> =
        envelopeEntryDao.getByMonthEnvelope(monthEnvelopeId)

    suspend fun softDeleteEnvelopeEntry(id: Long) {
        val entry = envelopeEntryDao.getById(id) ?: return
        val monthEnvelope = monthEnvelopeDao.getById(entry.monthEnvelopeId)
        if (monthEnvelope != null) {
            requireEditable(monthEnvelope.monthId)
        }
        val now = LocalDate.now()
        envelopeEntryDao.softDelete(id, now, now)
    }

    suspend fun getEnvelopeRemaining(monthEnvelopeId: Long, allocatedAmount: Long): Long {
        val spent = envelopeEntryDao.getTotalSpent(monthEnvelopeId)
        return allocatedAmount - spent
    }

    // ==================== Envelopes ====================

    suspend fun getActiveEnvelopes(): List<Envelope> = envelopeDao.getActive()

    fun observeActiveEnvelopes(): Flow<List<Envelope>> = envelopeDao.observeActive()

    suspend fun getMonthEnvelopes(monthId: Long) = monthEnvelopeDao.getByMonth(monthId)

    suspend fun getMonthEnvelopesWithNames(monthId: Long) =
        monthEnvelopeDao.getMonthEnvelopesWithNames(monthId)

    /** One row per envelope of the month, including its spent total. */
    suspend fun getMonthEnvelopesWithSpending(monthId: Long) =
        monthEnvelopeDao.getMonthEnvelopesWithSpending(monthId)

    suspend fun setEnvelopeAllocation(monthEnvelopeId: Long, amountPiastres: Long) {
        require(amountPiastres >= 0) { "allocation cannot be negative" }
        val monthEnvelope = monthEnvelopeDao.getById(monthEnvelopeId)
        if (monthEnvelope != null) {
            requireEditable(monthEnvelope.monthId)
        }
        monthEnvelopeDao.updateAllocatedAmount(monthEnvelopeId, amountPiastres, LocalDate.now())
    }

    // ==================== Fixed obligations ====================

    suspend fun getActiveObligations(): List<FixedObligation> = fixedObligationDao.getActive()

    suspend fun getActiveObligations(method: PaymentMethod): List<FixedObligation> =
        fixedObligationDao.getActiveByMethod(method)

    suspend fun getActiveOnlineObligations(): List<FixedObligation> =
        getActiveObligations(PaymentMethod.ONLINE)

    suspend fun getActiveCashObligations(): List<FixedObligation> =
        getActiveObligations(PaymentMethod.CASH)

    fun observeActiveOnlineObligations(): Flow<List<FixedObligation>> =
        fixedObligationDao.observeActiveByMethod(PaymentMethod.ONLINE)

    fun observeActiveCashObligations(): Flow<List<FixedObligation>> =
        fixedObligationDao.observeActiveByMethod(PaymentMethod.CASH)

    suspend fun getOnlinePaymentsWithNames(monthId: Long) =
        monthObligationPaymentDao.getPaymentsWithObligationNames(monthId, PaymentMethod.ONLINE)

    suspend fun getCashPaymentsWithNames(monthId: Long) =
        monthObligationPaymentDao.getPaymentsWithObligationNames(monthId, PaymentMethod.CASH)

    /** Marks a fixed payment (online or cash) as paid or unpaid. */
    suspend fun markObligationPaid(paymentId: Long, paid: Boolean = true) {
        val payment = monthObligationPaymentDao.getById(paymentId) ?: return
        requireEditable(payment.monthId)
        val now = LocalDate.now()
        if (paid) {
            monthObligationPaymentDao.markPaid(paymentId, now, now)
        } else {
            monthObligationPaymentDao.markUnpaid(paymentId, now)
        }
    }

    // ==================== Extra expenses ====================

    suspend fun addExtraExpense(
        monthId: Long,
        description: String,
        amountPiastres: Long,
        date: LocalDate = LocalDate.now(),
    ): Long {
        require(amountPiastres > 0) { "amount must be positive" }
        requireEditable(monthId)
        return extraExpenseDao.insert(
            ExtraExpense(
                monthId = monthId,
                description = description,
                amount = amountPiastres,
                date = date,
            ),
        )
    }

    suspend fun getExtraExpenses(monthId: Long): List<ExtraExpense> =
        extraExpenseDao.getByMonth(monthId)

    suspend fun getTotalExtraExpenses(monthId: Long): Long = extraExpenseDao.getTotalSpent(monthId)

    suspend fun softDeleteExtraExpense(id: Long) {
        val expense = extraExpenseDao.getById(id) ?: return
        requireEditable(expense.monthId)
        val now = LocalDate.now()
        extraExpenseDao.softDelete(id, now, now)
    }

    // ==================== Totals ====================

    /** Cash spent inside envelopes (extra expenses are tracked separately). */
    suspend fun getTotalCashSpent(monthId: Long): Long {
        var total = 0L
        monthEnvelopeDao.getByMonth(monthId).forEach { monthEnvelope ->
            total += envelopeEntryDao.getTotalSpent(monthEnvelope.id)
        }
        return total
    }

    suspend fun getTotalOnlinePaid(monthId: Long): Long =
        monthObligationPaymentDao.getTotalPaid(monthId, PaymentMethod.ONLINE)

    suspend fun getTotalCashFixedPaid(monthId: Long): Long =
        monthObligationPaymentDao.getTotalPaid(monthId, PaymentMethod.CASH)

    suspend fun getRemainingBalance(month: Month): Long {
        val onlineDue = monthObligationPaymentDao.getTotalDue(month.id, PaymentMethod.ONLINE)
        val cashFixedDue = monthObligationPaymentDao.getTotalDue(month.id, PaymentMethod.CASH)
        val cashAllocated = monthEnvelopeDao.getTotalAllocated(month.id)
        val extra = extraExpenseDao.getTotalSpent(month.id)
        return month.salaryAmount - onlineDue - cashFixedDue - cashAllocated - extra
    }

    suspend fun getOnlinePaidProgress(monthId: Long): Pair<Int, Int> {
        val paid = monthObligationPaymentDao.countPaid(monthId, PaymentMethod.ONLINE)
        val total = monthObligationPaymentDao.countByMonth(monthId, PaymentMethod.ONLINE)
        return paid to total
    }

    suspend fun getCashFixedPaidProgress(monthId: Long): Pair<Int, Int> {
        val paid = monthObligationPaymentDao.countPaid(monthId, PaymentMethod.CASH)
        val total = monthObligationPaymentDao.countByMonth(monthId, PaymentMethod.CASH)
        return paid to total
    }

    // ==================== Demo seed ====================

    /**
     * Seeds the owner's sheet data once, for debug builds only.
     * Safe to call on every launch: it does nothing when data already exists.
     */
    suspend fun seedDemoDataIfEmpty() {
        DemoDataSeeder(appDatabase, this).seedIfEmpty()
    }

    private suspend fun requireEditable(monthId: Long) {
        val month = monthDao.getById(monthId)
        require(month == null || !month.isClosed) { "month is closed and read-only" }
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

/** Everything the dashboard needs about one month, in piastres. */
data class MonthSummary(
    val month: Month,
    val salary: Long,
    val onlineDue: Long,
    val onlinePaid: Long,
    val cashFixedDue: Long,
    val cashFixedPaid: Long,
    val cashAllocated: Long,
    val cashSpent: Long,
    val extraSpent: Long,
    val remaining: Long,
    val onlinePaidCount: Int,
    val onlineTotalCount: Int,
    val cashFixedPaidCount: Int,
    val cashFixedTotalCount: Int,
    val isClosed: Boolean,
) {
    /** Cash reserved in envelopes plus fixed cash payments due this month. */
    val cashTotal: Long get() = cashAllocated + cashFixedDue
}
