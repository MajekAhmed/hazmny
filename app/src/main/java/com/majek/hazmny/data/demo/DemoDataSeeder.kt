package com.majek.hazmny.data.demo

import androidx.room.withTransaction
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.FixedObligation
import com.majek.hazmny.data.repository.HazmnyRepository
import java.time.LocalDate

/**
 * Seeds the owner's sheet data once, for debug builds only (STATUS.md → Decisions).
 *
 * Kept outside [HazmnyRepository] so the repository keeps a single responsibility
 * and stays under the Detekt function-count threshold.
 */
class DemoDataSeeder(
    private val appDatabase: AppDatabase,
    private val repository: HazmnyRepository,
) {

    /**
     * Safe to call on every launch: does nothing when data already exists.
     *
     * Creates a closed November 2026 (history) and an open December 2026 with
     * allocations, payments, envelope entries and one extra expense.
     */
    suspend fun seedIfEmpty() {
        if (appDatabase.envelopeDao().count() > 0 || appDatabase.fixedObligationDao().count() > 0) {
            return
        }

        appDatabase.withTransaction {
            seedTemplates()
            seedHistoryMonth()
            seedCurrentMonth()
        }
    }

    /** Envelope templates and fixed obligations, shared by every month. */
    private suspend fun seedTemplates() {
        DemoData.envelopes.forEach { seed ->
            appDatabase.envelopeDao().insert(
                Envelope(
                    name = seed.name,
                    sortOrder = seed.sortOrder,
                    isActive = seed.isActive,
                ),
            )
        }

        DemoData.obligations.forEach { seed ->
            appDatabase.fixedObligationDao().insert(
                FixedObligation(
                    name = seed.name,
                    amount = seed.amount,
                    category = seed.category,
                    paymentTool = seed.paymentTool,
                    paymentMethod = seed.paymentMethod,
                    startDate = seed.startDate,
                    endDate = seed.endDate,
                    priority = 1,
                    isActive = true,
                ),
            )
        }
    }

    /** November 2026, fully paid and then closed so it shows as history. */
    private suspend fun seedHistoryMonth() {
        val previousMonthId = repository.createMonth(
            year = DemoData.YEAR,
            month = DemoData.PREVIOUS_MONTH,
            salaryPiastres = DemoData.SALARY_PIASTRES,
            payday = DemoData.PAYDAY,
            copyFromPrevious = false,
        )
        applyAllocations(previousMonthId)
        seedEntries(previousMonthId, DemoData.previousMonthEntries)
        markAllPaymentsPaid(previousMonthId)
        appDatabase.monthDao().closeMonth(
            previousMonthId,
            LocalDate.of(DemoData.YEAR, DemoData.MONTH, 1),
        )
    }

    /** December 2026, still open, with the sheet's paid/unpaid statuses. */
    private suspend fun seedCurrentMonth() {
        val monthId = repository.createMonth(
            year = DemoData.YEAR,
            month = DemoData.MONTH,
            salaryPiastres = DemoData.SALARY_PIASTRES,
            payday = DemoData.PAYDAY,
            copyFromPrevious = true,
        )
        applyAllocations(monthId)
        seedEntries(monthId, DemoData.entries)
        applyPaymentStatuses(monthId)
        DemoData.extraExpenses.forEach { seed ->
            repository.addExtraExpense(
                monthId = monthId,
                description = seed.description,
                amountPiastres = seed.amount,
                date = LocalDate.of(DemoData.YEAR, DemoData.MONTH, seed.day),
            )
        }
    }

    private suspend fun applyAllocations(monthId: Long) {
        val monthEnvelopeDao = appDatabase.monthEnvelopeDao()
        val rows = monthEnvelopeDao.getByMonth(monthId)
        val envelopes = appDatabase.envelopeDao().getAll().associateBy { it.name }
        DemoData.envelopes.forEach { seed ->
            val envelope = envelopes[seed.name] ?: return@forEach
            val row = rows.firstOrNull { it.envelopeId == envelope.id } ?: return@forEach
            monthEnvelopeDao.updateAllocatedAmount(row.id, seed.allocation, LocalDate.now())
        }
    }

    private suspend fun seedEntries(monthId: Long, entries: List<DemoData.EntrySeed>) {
        val rows = appDatabase.monthEnvelopeDao().getByMonth(monthId)
        val envelopes = appDatabase.envelopeDao().getAll().associateBy { it.name }
        entries.forEach { seed ->
            val envelope = envelopes[seed.envelopeName] ?: return@forEach
            val row = rows.firstOrNull { it.envelopeId == envelope.id } ?: return@forEach
            repository.addEnvelopeEntry(
                monthEnvelopeId = row.id,
                description = seed.description,
                amountPiastres = seed.amount,
                date = LocalDate.of(DemoData.YEAR, DemoData.MONTH, seed.day),
            )
        }
    }

    private suspend fun markAllPaymentsPaid(monthId: Long) {
        val paymentDao = appDatabase.monthObligationPaymentDao()
        val now = LocalDate.now()
        paymentDao.getByMonth(monthId).forEach { payment ->
            paymentDao.markPaid(payment.id, now, now)
        }
    }

    /** Marks the obligations the sheet shows as paid in the open month. */
    private suspend fun applyPaymentStatuses(monthId: Long) {
        val paymentDao = appDatabase.monthObligationPaymentDao()
        val payments = paymentDao.getByMonth(monthId).associateBy { it.obligationId }
        val obligations = appDatabase.fixedObligationDao().getAll().associateBy { it.name }
        DemoData.obligations.forEach { seed ->
            if (!seed.paidThisMonth) return@forEach
            val obligation = obligations[seed.name] ?: return@forEach
            val payment = payments[obligation.id] ?: return@forEach
            val now = LocalDate.now()
            paymentDao.markPaid(payment.id, now, now)
        }
    }
}
