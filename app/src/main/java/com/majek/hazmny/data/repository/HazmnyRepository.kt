package com.majek.hazmny.data.repository

import androidx.room.withTransaction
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
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import com.majek.hazmny.data.demo.DemoData
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single source of truth for business logic (AGENTS.md §4).
 * Every write that touches more than one table runs inside one Room transaction.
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

    suspend fun getMonthById(id: Long): Month? = monthDao.getById(id)

    suspend fun getMonthByMonthYear(month: Int, year: Int): Month? =
        monthDao.getByMonthYear(month, year)

    suspend fun getLatestMonth(): Month? = monthDao.getLatestMonth()

    suspend fun getAllMonths(): List<Month> = monthDao.getAll()

    fun observeMonths(): Flow<List<Month>> = monthDao.observeAll()

    /**
     * Creates a month and seeds it from the previous one:
     * - one [MonthEnvelope] per active envelope, with last month's allocation
     * - one [MonthOnlinePayment] per active obligation, unpaid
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
            val previousAllocations = previous
                ?.let { monthEnvelopeDao.getByMonth(it.id) }
                ?.associate { it.envelopeId to it.allocatedAmount }
                ?: emptyMap()

            val activeEnvelopes = envelopeDao.getActive()
            if (activeEnvelopes.isNotEmpty()) {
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

            val monthStart = LocalDate.of(year, month, 1)
            val activeObligations = onlineObligationDao.getActive()
                .filter { obligation ->
                    // An installment that ended before this month is not carried over.
                    val end = obligation.endDate
                    end == null || !end.isBefore(monthStart)
                }
            if (activeObligations.isNotEmpty()) {
                monthOnlinePaymentDao.insertAll(
                    activeObligations.map { obligation ->
                        MonthOnlinePayment(
                            monthId = monthId,
                            obligationId = obligation.id,
                            amountPaid = obligation.amount,
                            isPaid = false,
                            createdAt = now,
                            updatedAt = now,
                        )
                    },
                )
            }

            monthId
        }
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
        val onlineDue = monthOnlinePaymentDao.getTotalDue(monthId)
        val onlinePaid = monthOnlinePaymentDao.getTotalPaid(monthId)
        val cashAllocated = monthEnvelopeDao.getTotalAllocated(monthId)
        val cashSpent = getTotalCashSpent(monthId)
        val extraSpent = extraExpenseDao.getTotalSpent(monthId)

        return MonthSummary(
            month = month,
            salary = month.salaryAmount,
            onlineDue = onlineDue,
            onlinePaid = onlinePaid,
            cashAllocated = cashAllocated,
            cashSpent = cashSpent,
            extraSpent = extraSpent,
            remaining = month.salaryAmount - onlineDue - cashAllocated - extraSpent,
            onlinePaidCount = monthOnlinePaymentDao.countPaid(monthId),
            onlineTotalCount = monthOnlinePaymentDao.countByMonth(monthId),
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

    suspend fun setEnvelopeAllocation(monthEnvelopeId: Long, amountPiastres: Long) {
        require(amountPiastres >= 0) { "allocation cannot be negative" }
        val monthEnvelope = monthEnvelopeDao.getById(monthEnvelopeId)
        if (monthEnvelope != null) {
            requireEditable(monthEnvelope.monthId)
        }
        monthEnvelopeDao.updateAllocatedAmount(monthEnvelopeId, amountPiastres, LocalDate.now())
    }

    // ==================== Online obligations ====================

    suspend fun getActiveOnlineObligations(): List<OnlineObligation> = onlineObligationDao.getActive()

    fun observeActiveOnlineObligations(): Flow<List<OnlineObligation>> =
        onlineObligationDao.observeActive()

    suspend fun getOnlinePaymentsWithNames(monthId: Long) =
        monthOnlinePaymentDao.getPaymentsWithObligationNames(monthId)

    suspend fun markOnlinePaid(paymentId: Long, paid: Boolean = true) {
        val payment = monthOnlinePaymentDao.getById(paymentId) ?: return
        requireEditable(payment.monthId)
        val now = LocalDate.now()
        if (paid) {
            monthOnlinePaymentDao.markPaid(paymentId, now, now)
        } else {
            monthOnlinePaymentDao.markUnpaid(paymentId, now)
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

    suspend fun getExtraExpenses(monthId: Long): List<ExtraExpense> = extraExpenseDao.getByMonth(monthId)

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

    suspend fun getTotalOnlinePaid(monthId: Long): Long = monthOnlinePaymentDao.getTotalPaid(monthId)

    suspend fun getRemainingBalance(month: Month): Long {
        val onlineDue = monthOnlinePaymentDao.getTotalDue(month.id)
        val cashAllocated = monthEnvelopeDao.getTotalAllocated(month.id)
        val extra = extraExpenseDao.getTotalSpent(month.id)
        return month.salaryAmount - onlineDue - cashAllocated - extra
    }

    suspend fun getOnlinePaidProgress(monthId: Long): Pair<Int, Int> {
        val paid = monthOnlinePaymentDao.countPaid(monthId)
        val total = monthOnlinePaymentDao.countByMonth(monthId)
        return paid to total
    }

    // ==================== Demo seed ====================

    /**
     * Seeds the owner's sheet data once, for debug builds only.
     * Safe to call on every launch: it does nothing when data already exists.
     */
    suspend fun seedDemoDataIfEmpty() {
        if (envelopeDao.count() > 0 || onlineObligationDao.count() > 0) return

        appDatabase.withTransaction {
            envelopeDao.insertAll(
                DemoData.envelopes.map { seed ->
                    Envelope(
                        name = seed.name,
                        sortOrder = seed.sortOrder,
                        isActive = seed.isActive,
                    )
                },
            )

            val obligationIds = DemoData.obligations.map { seed ->
                onlineObligationDao.insert(
                    OnlineObligation(
                        name = seed.name,
                        amount = seed.amount,
                        category = seed.category,
                        paymentTool = seed.paymentTool,
                        priority = 1,
                        isActive = true,
                    ),
                )
            }

            val monthId = createMonth(
                year = DemoData.YEAR,
                month = DemoData.MONTH,
                salaryPiastres = DemoData.SALARY_PIASTRES,
                payday = DemoData.PAYDAY,
                copyFromPrevious = false,
            )

            // Mark the obligations the sheet shows as paid this month.
            DemoData.obligations.forEachIndexed { index, seed ->
                if (!seed.paidThisMonth) return@forEachIndexed
                val payment = monthOnlinePaymentDao
                    .getByMonthAndObligation(monthId, obligationIds[index])
                    ?: return@forEachIndexed
                val now = LocalDate.now()
                monthOnlinePaymentDao.markPaid(payment.id, now, now)
            }

            // Allocations from the "الاظرف" sheet for this month.
            val monthEnvelopes = monthEnvelopeDao.getByMonth(monthId)
            val envelopes = envelopeDao.getAll().associateBy { it.name }
            DemoData.envelopes.forEach { seed ->
                val envelope = envelopes[seed.name] ?: return@forEach
                val row = monthEnvelopes.firstOrNull { it.envelopeId == envelope.id } ?: return@forEach
                monthEnvelopeDao.updateAllocatedAmount(row.id, seed.allocation, LocalDate.now())
            }
        }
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
    val cashAllocated: Long,
    val cashSpent: Long,
    val extraSpent: Long,
    val remaining: Long,
    val onlinePaidCount: Int,
    val onlineTotalCount: Int,
    val isClosed: Boolean,
)
