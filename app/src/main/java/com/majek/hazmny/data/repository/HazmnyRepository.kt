package com.majek.hazmny.data.repository

import androidx.room.withTransaction
import com.majek.hazmny.data.ReconcileMath
import com.majek.hazmny.data.backup.DatabaseBackup
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.ActivityRow
import com.majek.hazmny.data.database.dao.DatedActivityRow
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.EnvelopeItemDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthOnlinePaymentDao
import com.majek.hazmny.data.database.dao.OnlineObligationDao
import com.majek.hazmny.data.PaymentMethod
import com.majek.hazmny.data.database.entities.BillConversionLog
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.EnvelopeItem
import com.majek.hazmny.data.database.dao.IncomeSourceDao
import com.majek.hazmny.data.database.dao.LegacyImportDao
import com.majek.hazmny.data.database.dao.MonthIncomeDao
import com.majek.hazmny.data.database.dao.MonthIncomeRow
import com.majek.hazmny.data.database.entities.IncomeSource
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.database.entities.MonthIncome
import com.majek.hazmny.data.backup.BackupDocument
import com.majek.hazmny.data.database.entities.LegacyImportRow
import com.majek.hazmny.data.legacy.LegacyImportPlan
import com.majek.hazmny.data.legacy.LegacyPlanner
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.WalletTransfer
import com.majek.hazmny.data.database.entities.WalletOpening
import com.majek.hazmny.data.WalletMath
import com.majek.hazmny.data.Wallet
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import com.majek.hazmny.data.demo.DemoData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private val envelopeItemDao: EnvelopeItemDao = appDatabase.envelopeItemDao()
    private val billConversionLogDao = appDatabase.billConversionLogDao()
    private val extraExpenseDao: ExtraExpenseDao = appDatabase.extraExpenseDao()
    private val incomeSourceDao: IncomeSourceDao = appDatabase.incomeSourceDao()
    private val monthIncomeDao: MonthIncomeDao = appDatabase.monthIncomeDao()
    private val profileDao = appDatabase.profileDao()
    private val cardDao = appDatabase.cardDao()
    private val walletDao = appDatabase.walletDao()
    private val legacyImportDao: LegacyImportDao = appDatabase.legacyImportDao()

    // ==================== Months ====================

    suspend fun getMonthById(id: Long): Month? = monthDao.getById(id)

    suspend fun getMonthByMonthYear(month: Int, year: Int): Month? =
        monthDao.getByMonthYear(month, year)

    suspend fun getLatestMonth(): Month? = monthDao.getLatestMonth()

    /**
     * الشهر اللي النهارده جوه فترته — الشهر اللي التطبيق بيفتحه.
     *
     * الشهر بيتحسب من التاريخ مش من «الأحدث»: شهر اتعمل بالغلط في المستقبل مايحجبش الشهر
     * اللي هو عايش فيه. لو مفيش شهر فترته شغالة (شهر أول مرة، أو بيانات قديمة)، بنرجع
     * للأحدث زي الأول.
     */
    suspend fun getCurrentMonth(today: LocalDate = LocalDate.now()): Month? {
        val months = monthDao.getAll()
        return months.firstOrNull {
            PaydayCalendar.isRunning(today, it.year, it.month, it.salaryDay)
        } ?: months.firstOrNull()
    }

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
        copyFromPrevious: Boolean = true
    ): Long {
        require(salaryPiastres > 0) { "salary must be positive" }
        require(PaydayCalendar.isValid(payday)) { "payday must be 1..31" }
        require(month in 1..12) { "month must be between 1 and 12" }

        monthDao.getByMonthYear(month, year)?.let { return it.id }

        // The name the month goes by is decided once, here, and stored: «the month it is spent
        // in» (PaydayCalendar.LABEL_MODE), so a payday on 25 December opens يناير.
        val label = PaydayCalendar.labelOf(year, month, payday)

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
                    labelMonth = label.monthValue,
                    labelYear = label.year
                )
            )

            // The salary is one income item among the sources, so the month opens with it
            // already recorded instead of a second figure the income page would not know.
            val salarySource = salarySource()
            monthIncomeDao.insert(
                MonthIncome(
                    monthId = monthId,
                    incomeSourceId = salarySource.id,
                    amount = salaryPiastres,
                    createdAt = now,
                    updatedAt = now
                )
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
                            updatedAt = now
                        )
                    }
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
                            updatedAt = now
                        )
                    }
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
        require(PaydayCalendar.isValid(payday)) { "payday must be 1..31" }
        monthDao.updateSalary(monthId, salaryPiastres, payday, LocalDate.now())
    }

    /**
     * Moves the payday of the month he is in. He could not set the day he was really paid on
     * while the app only accepted 21..31 and the 1st, so the running month may carry a day that
     * is not his; this is where he fixes it.
     *
     * The month's name is decided by the same rule as ever - the month the money is spent in -
     * and it is recomputed here because the start moved with the day. Only this month is
     * touched: a closed month keeps the title it went out with.
     */
    suspend fun updatePayday(monthId: Long, payday: Int) {
        require(PaydayCalendar.isValid(payday)) { "payday must be 1..31" }
        val month = requireNotNull(monthDao.getById(monthId)) { "month $monthId not found" }
        require(!month.isClosed) { "a closed month keeps its payday" }
        val label = PaydayCalendar.labelOf(month.year, month.month, payday)
        monthDao.updatePayday(monthId, payday, label.monthValue, label.year, LocalDate.now())
    }

    /** Aggregated numbers the dashboard needs, in piastres. */
    /**
     * آخر يوم بيتحسب في الشهر ده: الشهر اللي إحنا فيه بيتحسب لحد النهارده (اللي لسه ما
     * حصلش مش منصرف)، وأي شهر تاني بيتحسب بكامله — الشهور اللي فاتت خلصت، والجايّة
     * بتعرض تخطيطها زي ما هي.
     */
    private fun spendCutoff(month: Month): java.time.LocalDate {
        val start = PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
        val end = PaydayCalendar.startOfNext(month.year, month.month, month.salaryDay)
            .minusDays(1)
        val today = java.time.LocalDate.now()
        return if (!today.isBefore(start) && !today.isAfter(end)) today else end
    }

    /**
     * التزامات الشهر زي ما الشاشات بتحسبها: كل التزام لسه شغال في الشهر ده، مستحق كام،
     * واتدفع منه إيه، ومن فين بيتخصم. المنتهي واللي على صفر بره الحساب (MonthObligations).
     */
    suspend fun getMonthObligations(monthId: Long): MonthObligations.Totals {
        val month = requireNotNull(monthDao.getById(monthId)) { "month $monthId not found" }
        val start = PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
        val end = PaydayCalendar.startOfNext(month.year, month.month, month.salaryDay).minusDays(1)
        val payments = monthOnlinePaymentDao.getByMonth(monthId).associateBy { it.obligationId }
        val envelopeNames = envelopeDao.getAll().associate { it.id to it.name }
        return MonthObligations.of(
            obligations = onlineObligationDao.getActive(),
            payments = payments,
            envelopeNames = envelopeNames,
            periodStart = start,
            periodEnd = end
        )
    }

    /**
     * رصيد الكارت: اللي عليه فعلاً — متبقي الأقساط اللي على الكارت + الفواتير اللي على
     * الكارت ولسه ما اتدفعتش الشهر ده. نفس الرقم اللي شاشة تفاصيل الكارت بتعرضه.
     */
    suspend fun getCardBalancePiastres(monthId: Long, cardName: String = MonthObligations.CARD): Long =
        getMonthObligations(monthId).rows
            // وسيلة الدفع هي اللي بتحدد الكارت، مش الظرف: الالتزام اللي بيتدفع من الكارت
            // بيفضل على الكارت لحد ما يتسدد، سواء اتوزّع على ظرف في الميزانية أو لأ.
            .filter { it.paymentTool == cardName }
            .sumOf { if (it.remainingCount != null) it.remainingPiastres else if (it.isPaid) 0L else it.duePiastres }

    suspend fun getMonthSummary(monthId: Long): MonthSummary {
        val month = requireNotNull(monthDao.getById(monthId)) { "month $monthId not found" }
        // الفواتير اللي من غير ظرف بس: اللي متحوّلة على ظرف بتتخصم جوه الظرف، ومخصصه
        // متخصوم من الدخل أصلًا، فحسابها هنا كمان بيخرج نفس الفلوس مرتين.
        val onlineDue = monthOnlinePaymentDao.getTotalDueOutsideEnvelopes(monthId)
        val cutoff = spendCutoff(month)
        val onlinePaid = monthOnlinePaymentDao.getTotalPaidOutsideEnvelopes(monthId, cutoff)
        // The cash figures come from the same rows the screens draw, so a month detail can
        // never say 9,760 while its own envelope rows add up to something else.
        val balances = getEnvelopeBalances(monthId)
        val cashAllocated = balances.sumOf { it.allocatedPiastres }
        // A deleted envelope's rows leave the month, but the money it spent does not: it
        // stays in المنصرف under «بدون ظرف» so the totals still match the ledger.
        val cashSpent = balances.sumOf { it.spentPiastres } + getOrphanEnvelopeSpend(monthId)
        val extraSpent = extraExpenseDao.getTotalSpent(monthId, cutoff)
        // What came in: the month's own income rows, the same rows the income page sums.
        // A month with none keeps its stored salary figure, so an older month shows what it
        // was given instead of a zero.
        val income = monthIncomeDao.getTotalForMonth(monthId).takeIf { it > 0L }
            ?: month.salaryAmount

        return MonthSummary(
            month = month,
            salary = month.salaryAmount,
            income = income,
            onlineDue = onlineDue,
            onlinePaid = onlinePaid,
            cashAllocated = cashAllocated,
            cashSpent = cashSpent,
            extraSpent = extraSpent,
            remaining = income - onlineDue - cashAllocated - extraSpent,
            onlinePaidCount = monthOnlinePaymentDao.countPaidOutsideEnvelopes(monthId),
            onlineTotalCount = monthOnlinePaymentDao.countOutsideEnvelopes(monthId),
            isClosed = month.isClosed
        )
    }

    // ==================== Envelope entries ====================

    /** Adds an expense inside an envelope. Closed months are read-only. */
    suspend fun addEnvelopeEntry(
        monthEnvelopeId: Long,
        description: String,
        amountPiastres: Long,
        date: LocalDate = LocalDate.now(),
        paymentMethod: String? = null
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
                paymentMethod = PaymentMethod.normalize(paymentMethod)
            )
        )
    }

    suspend fun getEnvelopeEntries(monthEnvelopeId: Long): List<EnvelopeEntry> =
        envelopeEntryDao.getByMonthEnvelope(monthEnvelopeId)

    suspend fun softDeleteEnvelopeEntry(id: Long) {
        if (envelopeEntryDao.getById(id) == null) return
        val now = LocalDate.now()
        envelopeEntryDao.softDelete(id, now, now)
    }

    /** Undo for a deleted entry: the row comes back as it was, in its own envelope. */
    suspend fun restoreEnvelopeEntry(id: Long) {
        if (envelopeEntryDao.getById(id) == null) return
        envelopeEntryDao.restore(id, LocalDate.now())
    }

    /**
     * Makes the envelope's remaining match what he counted. The difference goes in as its own
     * تسوية row, so the history keeps saying what happened and a wrong count can be corrected
     * by counting again. Returns the row it wrote, or null when the numbers already agree.
     */
    suspend fun reconcileEnvelope(
        monthEnvelopeId: Long,
        realRemainingPiastres: Long,
        date: LocalDate = LocalDate.now(),
        description: String = "تسوية"
    ): Long? {
        val monthEnvelope = requireNotNull(monthEnvelopeDao.getById(monthEnvelopeId)) {
            "envelope row not found"
        }
        requireEditable(monthEnvelope.monthId)
        val cutoff = monthDao.getById(monthEnvelope.monthId)?.let { spendCutoff(it) }
            ?: LocalDate.now()
        val spent = envelopeEntryDao.getTotalSpent(monthEnvelopeId, cutoff)
        val adjustments = envelopeEntryDao.getTotalAdjustments(monthEnvelopeId)
        val delta = ReconcileMath.delta(
            currentRemainingPiastres = monthEnvelope.allocatedAmount - spent - adjustments,
            realRemainingPiastres = realRemainingPiastres
        )
        if (delta == 0L) return null
        return envelopeEntryDao.insert(
            EnvelopeEntry(
                monthEnvelopeId = monthEnvelopeId,
                description = description,
                amount = delta,
                date = date,
                paymentMethod = null,
                isAdjustment = true
            )
        )
    }

    /**
     * «كمّل الفرق من المتاح»: التخصيص بيزيد بالمبلغ الناقص، والمتاح بيقل بنفس المبلغ —
     * نفس رقمين، ومجموعهم ثابت. لو المتاح مش كفاية مفيش حاجة بتتغيّر، والشاشة بتقول ليه.
     */
    suspend fun coverEnvelopeShortfall(monthEnvelopeId: Long): Boolean {
        val monthEnvelope = monthEnvelopeDao.getById(monthEnvelopeId) ?: return false
        requireEditable(monthEnvelope.monthId)
        val detail = getEnvelopeDetail(monthEnvelopeId) ?: return false
        val shortfall = detail.shortfallPiastres
        if (shortfall <= 0L) return false
        if (detail.availablePiastres < shortfall) return false
        setEnvelopeAllocation(monthEnvelopeId, monthEnvelope.allocatedAmount + shortfall)
        return true
    }

    /** What is left: the allocation, minus what he bought, minus what تسوية moved. */
    suspend fun getEnvelopeRemaining(monthEnvelopeId: Long, allocatedAmount: Long): Long {
        val cutoff = monthEnvelopeDao.getById(monthEnvelopeId)
            ?.let { monthDao.getById(it.monthId) }
            ?.let { spendCutoff(it) }
            ?: LocalDate.now()
        val spent = envelopeEntryDao.getTotalSpent(monthEnvelopeId, cutoff)
        val adjustments = envelopeEntryDao.getTotalAdjustments(monthEnvelopeId)
        return allocatedAmount - spent - adjustments
    }

    // ==================== Envelopes ====================

    suspend fun getActiveEnvelopes(): List<Envelope> = envelopeDao.getActive()

    fun observeActiveEnvelopes(): Flow<List<Envelope>> = envelopeDao.observeActive()

    suspend fun getMonthEnvelopes(monthId: Long) = monthEnvelopeDao.getByMonth(monthId)

    suspend fun getMonthEnvelopesWithNames(monthId: Long) =
        monthEnvelopeDao.getMonthEnvelopesWithNames(monthId)

    /** Envelope rows of one month with their spent total, for the dashboard. */
    suspend fun getEnvelopeBalances(monthId: Long): List<EnvelopeBalance> {
        val cutoff = monthDao.getById(monthId)?.let { spendCutoff(it) } ?: LocalDate.now()
        // One query for every envelope's بنود, then one per envelope for its
        // entries: the list screen must not run a query per card.
        val itemTotals = envelopeItemDao.getTotalsByMonth(monthId)
            .associate { it.monthEnvelopeId to it.total }
        // What he marked مسدد is money that left: it counts as spent, so المنصرف and
        // المتبقي on every screen follow the same number.
        val paidItemTotals = envelopeItemDao.getPaidTotalsByMonth(monthId, cutoff)
            .associate { it.monthEnvelopeId to it.total }
        // فاتورة الأون لاين اللي متحوّلة على ظرف: مصروفه هو، مش مصروف الشهر.
        // المحذوف ظرفها بيروح لـ«بدون ظرف» مع باقي مصروف الظرف المحذوف.
        val chargedByEnvelope = monthOnlinePaymentDao.getPaidByEnvelope(monthId, cutoff)
            .filter { it.envelopeDeleted == 0 }
            .associate { it.envelopeId to it.total }
        // والبنود المتكررة كلها، مدفوعة أو لأ: دي بنود الظرف زي أي بند تاني.
        val recurringByEnvelope = monthOnlinePaymentDao.getChargedTotalsByEnvelope(monthId)
            .associate { it.envelopeId to it.total }
        return monthEnvelopeDao.getMonthEnvelopesWithNames(monthId).map { row ->
            val itemTotal = (itemTotals[row.id] ?: 0L) + (recurringByEnvelope[row.envelopeId] ?: 0L)
            EnvelopeBalance(
                monthEnvelopeId = row.id,
                name = row.envelopeName,
                // المبلغ المخصص is his to set now, for both kinds of envelope: what he typed
                // wins, and the sum of the بنود is only offered as a one-tap fill. A month
                // that predates the field has 0 stored, so it keeps reading its بنود sum
                // instead of showing an allocation of zero.
                allocatedPiastres = if (row.allocatedAmount > 0L) row.allocatedAmount else itemTotal,
                manualAllocatedPiastres = row.allocatedAmount,
                itemTotalPiastres = itemTotal,
                spentPiastres = envelopeEntryDao.getTotalSpent(row.id, cutoff) +
                    (paidItemTotals[row.id] ?: 0L) +
                    (chargedByEnvelope[row.envelopeId] ?: 0L),
                adjustmentPiastres = envelopeEntryDao.getTotalAdjustments(row.id),
                isStopped = row.envelopeDeletedAt != null,
                templateId = row.envelopeId,
                iconKey = row.envelopeIcon,
                colorKey = row.envelopeColor
            )
        }
    }

    /**
     * Spending of envelopes he deleted, in one month. It is money that left, so it stays in
     * المنصرف under «بدون ظرف» - the same idea as a spend with no payment method: the totals
     * keep adding up to the ledger while no list draws the deleted envelope again.
     */
    suspend fun getOrphanEnvelopeSpend(monthId: Long): Long =
        monthEnvelopeDao.orphanEnvelopeSpend(monthId) +
            envelopeItemDao.orphanPaidItems(monthId) +
            // فاتورة ظرفها اتحذف: الفلوس خرجت برضه، فبتتحسب تحت «بدون ظرف».
            monthOnlinePaymentDao.getPaidByEnvelope(
                monthId,
                monthDao.getById(monthId)?.let { spendCutoff(it) } ?: LocalDate.now()
            )
                .filter { it.envelopeDeleted != 0 }
                .sumOf { it.total }

    /** Which month the comparison is against, and what each envelope spent in it. */
    data class PreviousEnvelopeSpend(
        val month: Int,
        val year: Int,
        /** Envelope template id -> what it spent that month. */
        val spentByEnvelope: Map<Long, Long>
    )

    /**
     * What each envelope spent in the month before [monthId]'s.
     *
     * Null when there is no earlier month: comparing against a month that does not exist
     * would read as "he spent nothing last month", which is a claim about his money that
     * nothing supports. The figures come from [getEnvelopeBalances] for that month, the same
     * rows its own screen draws, so the comparison cannot disagree with the month it names.
     */
    suspend fun getPreviousEnvelopeSpend(monthId: Long): PreviousEnvelopeSpend? {
        val month = monthDao.getById(monthId) ?: return null
        val previous = monthDao.getPreviousMonth(month.month, month.year) ?: return null
        val rows = getEnvelopeBalances(previous.id)
        return PreviousEnvelopeSpend(
            month = previous.month,
            year = previous.year,
            spentByEnvelope = rows.associate { it.templateId to it.spentPiastres }
        )
    }

    /**
     * What each envelope of a month spent, keyed by the envelope, in one query. تسوية rows are
     * left out: a correction is not a purchase.
     */
    suspend fun getEnvelopeSpentTotals(monthId: Long): Map<Long, Long> {
        val totals = mutableMapOf<Long, Long>()
        envelopeEntryDao.getSpentByEnvelope(monthId).forEach { row ->
            totals[row.envelopeId] = (totals[row.envelopeId] ?: 0L) + row.spent
        }
        // بنود marked مسدد are spending too, so الترحيل carries what the card shows.
        envelopeItemDao.getPaidByEnvelope(monthId).forEach { row ->
            totals[row.envelopeId] = (totals[row.envelopeId] ?: 0L) + row.spent
        }
        return totals
    }

    /** What تسوية moved in each envelope of a month, keyed by the envelope. */
    suspend fun getEnvelopeAdjustmentTotals(monthId: Long): Map<Long, Long> =
        envelopeEntryDao.getAdjustmentsByEnvelope(monthId).associate { it.envelopeId to it.spent }

    /** The month that came before this one, if it was ever opened. */
    suspend fun getPreviousMonth(monthId: Long): Month? {
        val month = monthDao.getById(monthId) ?: return null
        return monthDao.getPreviousMonth(month.month, month.year)
    }

    /**
     * Everything a month spent: inside the envelopes, outside them, and the bills he marked
     * paid. The same sum the dashboard and the widget call «المنصرف», so the comparison line
     * and the figure above it can never disagree.
     */
    suspend fun getMonthSpentTotal(monthId: Long): Long {
        val summary = getMonthSummary(monthId)
        return summary.cashSpent + summary.extraSpent + summary.onlinePaid
    }

    /** One month's spend, oldest first, for التقارير's chart. */
    data class MonthlySpend(
        val year: Int,
        val month: Int,
        val spentPiastres: Long
    )

    /**
     * What each of the last [months] months spent in total - envelope spends, extras and
     * paid online bills - oldest first. Every figure is the same summary the month itself
     * reports, so the chart cannot disagree with the month it draws.
     */
    suspend fun getMonthlySpendSeries(months: Int): List<MonthlySpend> =
        monthDao.getAll()
            .take(months)
            .reversed()
            .map { month ->
                val summary = getMonthSummary(month.id)
                MonthlySpend(
                    year = month.displayYear,
                    month = month.displayMonth,
                    spentPiastres = summary.onlinePaid + summary.cashSpent + summary.extraSpent
                )
            }

    /**
     * What each envelope spent over the last [months] months, ending with the month
     * [monthId] belongs to. The dashboard's ring reads this when the period it shows is
     * longer than the month on screen.
     */
    suspend fun getEnvelopeSpendOverMonths(
        monthId: Long,
        months: Int
    ): List<MonthEnvelopeDao.EnvelopePeriodSpend> {
        val month = monthDao.getById(monthId) ?: return emptyList()
        val end = java.time.YearMonth.of(month.year, month.month)
        val start = end.minusMonths((months - 1).toLong())
        val fromKey = start.year * 100 + start.monthValue
        val toKey = end.year * 100 + end.monthValue
        return mergePeriodSpend(
            monthEnvelopeDao.getSpentByEnvelopeBetween(fromKey, toKey),
            // مصروف الظرف على مدى شهور = صفوفه + بنوده المدفوعة + فواتيره المدفوعة.
            envelopeItemDao.getPaidByEnvelopeBetween(fromKey, toKey) +
                monthOnlinePaymentDao.getPaidByEnvelopeBetween(fromKey, toKey),
            orphan = monthEnvelopeDao.orphanEnvelopeSpendBetween(fromKey, toKey) +
                envelopeItemDao.orphanPaidItemsBetween(fromKey, toKey) +
                monthOnlinePaymentDao.orphanPaidBillsBetween(fromKey, toKey)
        )
    }

    /**
     * Spending per envelope over a window: the expense rows plus the بنود he marked مسدد,
     * summed by name so one envelope is one slice.
     */
    private fun mergePeriodSpend(
        entries: List<MonthEnvelopeDao.EnvelopePeriodSpend>,
        paidItems: List<MonthEnvelopeDao.EnvelopePeriodSpend>,
        orphan: Long = 0L
    ): List<MonthEnvelopeDao.EnvelopePeriodSpend> {
        val totals = LinkedHashMap<String, Long>()
        (entries + paidItems).forEach { row ->
            totals[row.name] = (totals[row.name] ?: 0L) + row.spent
        }
        if (orphan > 0L) {
            totals[ORPHAN_ENVELOPE_LABEL] = (totals[ORPHAN_ENVELOPE_LABEL] ?: 0L) + orphan
        }
        return totals.map { (name, spent) -> MonthEnvelopeDao.EnvelopePeriodSpend(name, spent) }
    }

    /**
     * What each envelope spent across a whole year, for the yearly report. Same rows the
     * months draw, summed over the twelve months of that year.
     */
    suspend fun getYearEnvelopeTotals(year: Int): List<MonthEnvelopeDao.EnvelopePeriodSpend> =
        mergePeriodSpend(
            monthEnvelopeDao.getSpentByEnvelopeBetween(year * 100 + 1, year * 100 + 12),
            envelopeItemDao.getPaidByEnvelopeBetween(year * 100 + 1, year * 100 + 12),
            orphan = monthEnvelopeDao.orphanEnvelopeSpendBetween(year * 100 + 1, year * 100 + 12) +
                envelopeItemDao.orphanPaidItemsBetween(year * 100 + 1, year * 100 + 12)
        )

    /** One envelope of a month with its expenses, for the detail screen. */
    suspend fun getEnvelopeDetail(monthEnvelopeId: Long): EnvelopeDetail? {
        val monthEnvelope = monthEnvelopeDao.getById(monthEnvelopeId) ?: return null
        val envelope = envelopeDao.getById(monthEnvelope.envelopeId)
        val month = monthDao.getById(monthEnvelope.monthId)
        val items = envelopeItemDao.getByMonthEnvelope(monthEnvelopeId)
        // بنود الظرف المتكررة (فواتير متحوّلة عليه): بتظهر في نفس القايمة، وبندها بيتولد
        // كل شهر لوحده غير مدفوع.
        val recurring = month?.let {
            monthOnlinePaymentDao.getChargedToEnvelope(it.id, monthEnvelope.envelopeId)
        }.orEmpty()
        val cutoff = month?.let { spendCutoff(it) } ?: java.time.LocalDate.now()
        val itemTotal = items.sumOf { it.amount } + recurring.sumOf { it.amountPaid }
        // ناقص: بنود الظرف أكتر من مخصصاته. مفيش فلوس بتتنقل لوحدها — الزرار هو اللي بيحرّك.
        val allocated = monthEnvelope.allocatedAmount
        val shortfall = if (allocated > 0L) (itemTotal - allocated).coerceAtLeast(0L) else 0L
        val available = month?.let { getMonthSummary(it.id).remaining } ?: 0L
        return EnvelopeDetail(
            monthEnvelopeId = monthEnvelope.id,
            templateId = monthEnvelope.envelopeId,
            name = envelope?.name.orEmpty(),
            icon = envelope?.icon,
            color = envelope?.color,
            allocatedPiastres = if (monthEnvelope.allocatedAmount > 0L) monthEnvelope.allocatedAmount
            else itemTotal,
            manualAllocatedPiastres = monthEnvelope.allocatedAmount,
            month = month?.month ?: 1,
            year = month?.year ?: 2026,
            labelMonth = month?.displayMonth ?: 1,
            labelYear = month?.displayYear ?: 2026,
            isMonthClosed = month?.isClosed == true,
            kind = envelope?.kind ?: Envelope.KIND_ITEMS,
            items = items,
            shortfallPiastres = shortfall,
            availablePiastres = available,
            recurringItems = recurring.map {
                RecurringItem(
                    paymentId = it.id,
                    obligationId = it.obligationId,
                    name = it.name,
                    amountPiastres = it.amountPaid,
                    isPaid = it.isPaid
                )
            },
            entries = envelopeEntryDao.getByMonthEnvelope(monthEnvelopeId)
        )
    }

    suspend fun setEnvelopeAllocation(monthEnvelopeId: Long, amountPiastres: Long) {
        require(amountPiastres >= 0) { "allocation cannot be negative" }
        monthEnvelopeDao.updateAllocatedAmount(monthEnvelopeId, amountPiastres, LocalDate.now())
    }

    // ==================== بنود الظرف ====================

    suspend fun getEnvelopeItems(monthEnvelopeId: Long): List<EnvelopeItem> =
        envelopeItemDao.getByMonthEnvelope(monthEnvelopeId)

    /**
     * The amount an envelope is measured against: the sum of its بنود when it has
     * any, its manual allocation otherwise (his rule, Telegram 74874254). The
     * paid mark never enters this number.
     */
    suspend fun getEffectiveAllocation(monthEnvelopeId: Long, manualAmount: Long): Long {
        val itemTotal = envelopeItemDao.getTotal(monthEnvelopeId)
        return if (itemTotal > 0L) itemTotal else manualAmount
    }

    suspend fun addEnvelopeItem(
        monthEnvelopeId: Long,
        name: String,
        amountPiastres: Long,
        isPaid: Boolean = false,
        paymentMethod: String? = null
    ): Long {
        require(amountPiastres >= 0) { "item amount cannot be negative" }
        val monthEnvelope = monthEnvelopeDao.getById(monthEnvelopeId)
            ?: throw IllegalArgumentException("no such envelope")
        requireEditable(monthEnvelope.monthId)
        val order = envelopeItemDao.getByMonthEnvelope(monthEnvelopeId).size
        return envelopeItemDao.insert(
            EnvelopeItem(
                monthEnvelopeId = monthEnvelopeId,
                name = validItemName(name),
                amount = amountPiastres,
                isPaid = isPaid,
                paidDate = if (isPaid) LocalDate.now() else null,
                paymentMethod = PaymentMethod.normalize(paymentMethod),
                sortOrder = order
            )
        )
    }

    suspend fun updateEnvelopeItem(id: Long, name: String, amountPiastres: Long) {
        require(amountPiastres >= 0) { "item amount cannot be negative" }
        val item = envelopeItemDao.getById(id) ?: return
        requireItemEditable(item)
        envelopeItemDao.update(
            item.copy(
                name = validItemName(name),
                amount = amountPiastres,
                updatedAt = LocalDate.now()
            )
        )
    }

    /**
     * تم الدفع means the money left: a paid بند counts in المنصرف and drops المتبقي, and
     * unpaying it takes the amount back out. The mark writes no expense row, so the same
     * amount can never be counted twice.
     */
    suspend fun setEnvelopeItemPaid(id: Long, paid: Boolean) {
        val item = envelopeItemDao.getById(id) ?: return
        requireItemEditable(item)
        envelopeItemDao.setPaid(
            id = id,
            paid = paid,
            paidDate = if (paid) LocalDate.now() else null,
            updatedAt = LocalDate.now()
        )
    }

    suspend fun softDeleteEnvelopeItem(id: Long) {
        val item = envelopeItemDao.getById(id) ?: return
        requireItemEditable(item)
        val now = LocalDate.now()
        envelopeItemDao.softDelete(id, now, now)
    }

    /** Undo for a deleted بند. A closed month refuses it, the same as the delete itself. */
    suspend fun restoreEnvelopeItem(id: Long) {
        val item = envelopeItemDao.getById(id) ?: return
        requireItemEditable(item)
        envelopeItemDao.restore(id, LocalDate.now())
    }

    private suspend fun requireItemEditable(item: EnvelopeItem) {
        val monthEnvelope = monthEnvelopeDao.getById(item.monthEnvelopeId) ?: return
        requireEditable(monthEnvelope.monthId)
    }

    private fun validItemName(name: String): String {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "item name cannot be blank" }
        return trimmed
    }

    // ==================== Envelope templates ====================

    suspend fun getEnvelopeTemplates(): List<Envelope> = envelopeDao.getAll()

    /** Templates with the deleted ones included, for the settings list. */
    suspend fun getAllEnvelopeTemplates(): List<Envelope> = envelopeDao.getAllIncludingDeleted()

    /**
     * Brings a stopped envelope back, and back into the month he is in: an envelope that
     * was stopped before this month opened has no row here to reappear in.
     */
    suspend fun restoreEnvelope(id: Long) {
        val now = LocalDate.now()
        appDatabase.withTransaction {
            envelopeDao.restore(id, now)
            joinOpenMonth(id, now)
        }
    }

    /**
     * A new envelope template, plus the row that puts it in the month he is in.
     *
     * The template is a setting: renaming one changes how history is labelled, which is a
     * separate question from editing a closed month's money. But a template on its own
     * draws nothing - every screen reads the month's [MonthEnvelope] rows - so an envelope
     * he adds while a month is open joins that month at once, at zero, which the screens
     * show as غير مفعّل until he gives it an amount. Without that row an envelope added
     * after the month exists could never appear anywhere: on a fresh install إعداد الشهر
     * has no envelopes to offer, so the month is always created first.
     */
    suspend fun createEnvelope(
        name: String,
        icon: String? = null,
        color: String? = null,
        kind: String = Envelope.KIND_ITEMS,
        /**
         * False while he is setting up the month that is not open yet: the envelope belongs to
         * that month, and joining the open one would put a card he never allocated into a month
         * he already lived. The month being set up picks it up when it is created.
         */
        attachToOpenMonth: Boolean = true
    ): Long {
        val clean = validEnvelopeName(name)
        require(Envelope.isValidKind(kind)) { "unknown envelope kind" }
        val now = LocalDate.now()
        return appDatabase.withTransaction {
            val order = (envelopeDao.getAll().maxOfOrNull { it.sortOrder } ?: 0) + 1
            val id = envelopeDao.insert(
                Envelope(name = clean, icon = icon, color = color, kind = kind, sortOrder = order)
            )
            if (attachToOpenMonth) joinOpenMonth(id, now)
            id
        }
    }

    /**
     * Puts an envelope into the month he is in - the latest one - unless that month is
     * closed: a closed month is read-only everywhere else, and a new envelope is no
     * exception. Past months never gain one; they are history.
     */
    private suspend fun joinOpenMonth(envelopeId: Long, now: LocalDate) {
        val month = monthDao.getLatestMonth() ?: return
        if (month.isClosed) return
        if (monthEnvelopeDao.getByMonthAndEnvelope(month.id, envelopeId) != null) return
        monthEnvelopeDao.insert(
            MonthEnvelope(
                monthId = month.id,
                envelopeId = envelopeId,
                allocatedAmount = 0L,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    /**
     * المبلغ المخصص for the month he is in, for either kind of envelope.
     *
     * The amount belongs to the month's row, not to the template: last month keeps the
     * amount it was given, and a closed month keeps what it has. For an envelope with بنود
     * this is his own number, which may sit above the بنود or equal them; nothing here
     * touches spending, paid marks or the carry.
     */
    suspend fun setEnvelopeAmountForLatestMonth(templateId: Long, amountPiastres: Long) {
        require(amountPiastres >= 0) { "allocation cannot be negative" }
        val month = monthDao.getLatestMonth() ?: return
        if (month.isClosed) return
        joinOpenMonth(templateId, LocalDate.now())
        val row = monthEnvelopeDao.getByMonthAndEnvelope(month.id, templateId) ?: return
        monthEnvelopeDao.updateAllocatedAmount(row.id, amountPiastres, LocalDate.now())
    }

    /**
     * Puts every active envelope the month is missing into it.
     *
     * [createMonth] seeds the envelopes that exist when it opens, and [createEnvelope] adds
     * one the moment he makes it. What this repairs is the envelope made by a build that
     * wrote no row - 1.3.0 did exactly that - or made while no month was open. It is
     * idempotent, and it only ever touches the open month: a closed month is read-only and
     * past months are history.
     */
    suspend fun joinMissingEnvelopesIntoLatestMonth() {
        val month = monthDao.getLatestMonth() ?: return
        if (month.isClosed) return
        val present = monthEnvelopeDao.getByMonth(month.id).map { it.envelopeId }.toHashSet()
        val now = LocalDate.now()
        envelopeDao.getActive()
            .filter { it.id !in present }
            .forEach { joinOpenMonth(it.id, now) }
    }

    /**
     * Writes a planned 1.2 import. Additive only: a month that already exists keeps every
     * row it has and gains the imported ones beside them, and a row whose 1.2 id is already
     * here is skipped, so running the same backup twice cannot double his money.
     *
     * A month he has closed is left alone and its rows are reported instead: the app treats
     * a closed month as read-only everywhere else, and an import is no exception.
     *
     * Rows land as spends without an envelope: the file carries a category, not an envelope,
     * and the category is kept in the description.
     */
    /**
     * What an import would do, month by month, before a single row is written.
     *
     * The write reports what it did, but by then it is done. This is the half he sees first:
     * which months are new, which already exist and would gain rows beside the ones he has
     * already seen - with the total that month would then show - which months are closed and
     * left alone, and which rows are here already from an earlier run.
     */
    suspend fun previewLegacyImport(plan: LegacyImportPlan): LegacyImportPreview {
        val seen = legacyImportDao.allLegacyIds().toHashSet()
        val months = plan.months.map { monthPlan ->
            val existing = monthDao.getByMonthYear(monthPlan.month, monthPlan.year)
            val fresh = monthPlan.rows.filter { it.id !in seen }
            val existingSpend = existing?.let { month ->
                val summary = getMonthSummary(month.id)
                summary.cashSpent + summary.extraSpent
            } ?: 0L
            LegacyMonthPreview(
                year = monthPlan.year,
                month = monthPlan.month,
                exists = existing != null,
                isClosed = existing?.isClosed == true,
                rowsToAdd = fresh.size,
                rowsAlreadyImported = monthPlan.rows.size - fresh.size,
                addedPiastres = fresh.sumOf { it.amountPiastres },
                existingSpendPiastres = existingSpend
            )
        }
        return LegacyImportPreview(
            months = months,
            rowsUnreadable = plan.droppedRows,
            demoRows = plan.demoRows
        )
    }

    suspend fun importLegacy(plan: LegacyImportPlan, payday: Int = 25): LegacyImportResult {
        val seen = legacyImportDao.allLegacyIds().toHashSet()
        var created = 0
        var touched = 0
        var closedMonths = 0
        var written = 0
        var alreadyImported = 0
        var closedRows = 0
        var total = 0L

        for (monthPlan in plan.months) {
            val existing = monthDao.getByMonthYear(monthPlan.month, monthPlan.year)
            if (existing?.isClosed == true) {
                closedMonths++
                closedRows += monthPlan.rows.count { it.id !in seen }
                continue
            }
            val monthId = if (existing != null) existing.id else {
                created++
                monthDao.insert(
                    Month(
                        month = monthPlan.month,
                        year = monthPlan.year,
                        // His 1.2 rows carry no salary, and inventing one would put a number
                        // on the month he never had. The payday is the app's own default and
                        // is his to change.
                        salaryAmount = 0L,
                        salaryDay = PaydayCalendar.validOrDefault(payday),
                        // An imported month is history: it keeps the name it had in his 1.2 app.
                        labelMonth = monthPlan.month,
                        labelYear = monthPlan.year
                    )
                )
            }
            touched++
            for (tx in monthPlan.rows) {
                if (!seen.add(tx.id)) {
                    alreadyImported++
                    continue
                }
                extraExpenseDao.insert(
                    ExtraExpense(
                        monthId = monthId,
                        description = LegacyPlanner.descriptionOf(tx),
                        amount = tx.amountPiastres,
                        date = tx.date
                    )
                )
                legacyImportDao.insert(LegacyImportRow(legacyId = tx.id, monthId = monthId))
                written++
                total += tx.amountPiastres
            }
        }

        return LegacyImportResult(
            monthsCreated = created,
            monthsTouched = touched,
            monthsClosed = closedMonths,
            rowsWritten = written,
            rowsAlreadyImported = alreadyImported,
            rowsInClosedMonths = closedRows,
            rowsUnreadable = plan.droppedRows,
            totalPiastres = total
        )
    }

    /** One envelope template, as stored: its name, its colours and its kind. */
    suspend fun envelopeTemplate(id: Long): Envelope? = envelopeDao.getById(id)

    /**
     * Switches an envelope between fixed بنود and variable spends.
     *
     * The dangerous direction is ببنود -> متغير while بنود exist, and it is refused rather
     * than resolved: deleting them to make the switch possible would destroy something he
     * entered, and keeping them hidden would leave rows the screen no longer shows. He
     * clears them himself, and then the switch is one tap.
     */
    suspend fun setEnvelopeKind(templateId: Long, kind: String) {
        require(Envelope.isValidKind(kind)) { "unknown envelope kind" }
        val current = requireNotNull(envelopeDao.getById(templateId)) { "envelope not found" }
        if (current.kind == kind) return
        if (current.kind == Envelope.KIND_ITEMS && kind == Envelope.KIND_VARIABLE) {
            val items = envelopeItemDao.countForTemplate(templateId)
            require(items == 0) { "ظرف فيه بنود مينفعش يبقى متغير: امسح بنوده الأول" }
        }
        envelopeDao.setKind(templateId, kind, LocalDate.now())
    }

    suspend fun updateEnvelope(
        id: Long,
        name: String,
        icon: String?,
        color: String?,
        isActive: Boolean? = null
    ) {
        val current = requireNotNull(envelopeDao.getById(id)) { "envelope not found" }
        val clean = validEnvelopeName(name)
        envelopeDao.update(
            current.copy(
                name = clean,
                icon = icon,
                color = color,
                isActive = isActive ?: current.isActive,
                updatedAt = LocalDate.now()
            )
        )
    }

    /** Renames an envelope without touching its icon, its colour or whether it is stopped. */
    suspend fun renameEnvelope(id: Long, name: String) {
        val current = requireNotNull(envelopeDao.getById(id)) { "envelope not found" }
        envelopeDao.update(current.copy(name = validEnvelopeName(name), updatedAt = LocalDate.now()))
    }

    /** Soft delete: financial history keeps pointing at the envelope. */
    suspend fun deleteEnvelope(id: Long) {
        val now = LocalDate.now()
        envelopeDao.softDelete(id, now, now)
    }

    /** Moves an envelope one place up or down by swapping sort orders. */
    suspend fun moveEnvelope(id: Long, up: Boolean) {
        val ordered = envelopeDao.getAll()
        val index = ordered.indexOfFirst { it.id == id }
        if (index < 0) return
        val swapWith = if (up) index - 1 else index + 1
        if (swapWith !in ordered.indices) return
        val a = ordered[index]
        val b = ordered[swapWith]
        val now = LocalDate.now()
        envelopeDao.updateSortOrder(a.id, b.sortOrder, now)
        envelopeDao.updateSortOrder(b.id, a.sortOrder, now)
    }

    private fun validEnvelopeName(name: String): String {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "name is required" }
        require(clean.length <= 30) { "name is too long" }
        return clean
    }

    // ==================== Wallets ====================

    /**
     * الأرصدة الافتتاحية وتاريخ السريان، بيتكتبوا مع بعض في معاملة واحدة.
     *
     * التاريخ واحد لكل المحافظ عمدًا: لو كل محفظة ليها تاريخ، أي جملة عن «الفلوس اللي
     * معاك» بتبقى مستحيلة تتقرأ. والرصيد ده صحيح **لحد آخر يوم** في [asOf]، فأي حركة
     * بتاريخ أحدث منه بتحرّكه، وأي حركة في نفس اليوم أو قبله جوّه الرقم اللي كتبه.
     */
    suspend fun setWalletOpenings(amounts: Map<Wallet, Long>, asOf: LocalDate) {
        require(amounts.keys.isNotEmpty()) { "no wallets given" }
        appDatabase.withTransaction {
            walletDao.clearOpenings()
            val now = LocalDate.now()
            amounts.forEach { (wallet, amount) ->
                walletDao.saveOpening(
                    WalletOpening(
                        wallet = wallet.key,
                        openingPiastres = amount,
                        asOf = asOf,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }

    /** تاريخ سريان الأرصدة، أو null لو مفيش أرصدة افتتاحية اتكتبت لسه. */
    suspend fun walletCutOff(): LocalDate? = walletDao.openings().firstOrNull()?.asOf

    /**
     * أرصدة المحافظ كلها. كل رقم بيتجمع من الصفوف نفسها، فمفيش رقم مخزّن يقدر يختلف
     * عن السجل: الافتتاحي + المرتبات اللي بدأت بعد تاريخ السريان + التحويلات الداخلة
     * − مصاريف الأظرف والإضافي والفواتير المسددة اللي دُفعت من المحفظة − التحويلات الخارجة.
     */
    suspend fun walletBalances(): List<WalletMath.Balance> {
        val openings = walletDao.openings().associateBy { it.wallet }
        val asOf = openings.values.firstOrNull()?.asOf ?: return Wallet.entries.map {
            WalletMath.balance(it, opening = 0L, inflow = 0L, outflow = 0L)
        }

        val out = mutableMapOf<Wallet, Long>()
        fun addOut(rows: List<com.majek.hazmny.data.database.dao.WalletFlowRow>) {
            rows.forEach { row ->
                val wallet = Wallet.ofKey(row.wallet) ?: return@forEach
                out[wallet] = (out[wallet] ?: 0L) + row.total
            }
        }
        addOut(walletDao.envelopeSpendAfter(asOf))
        addOut(walletDao.paidItemsAfter(asOf))
        addOut(walletDao.extraSpendAfter(asOf))
        addOut(walletDao.transfersOutAfter(asOf))
        addOut(
            walletDao.billsPaidAfter(
                asOf.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            )
        )

        val inflow = mutableMapOf<Wallet, Long>()
        walletDao.transfersInAfter(asOf).forEach { row ->
            val wallet = Wallet.ofKey(row.wallet) ?: return@forEach
            inflow[wallet] = (inflow[wallet] ?: 0L) + row.total
        }
        // المرتب بينزل البنك في أول يوم من نافذة الشهر (يوم القبض).
        walletDao.allMonths().forEach { month ->
            val start = com.majek.hazmny.data.PaydayCalendar.startOf(
                month.year, month.month, com.majek.hazmny.data.PaydayCalendar.validOrDefault(month.salaryDay)
            )
            if (start > asOf) {
                inflow[Wallet.BANK] = (inflow[Wallet.BANK] ?: 0L) + month.salaryAmount
            }
        }

        return Wallet.entries.map { wallet ->
            WalletMath.balance(
                wallet = wallet,
                opening = openings[wallet.key]?.openingPiastres ?: 0L,
                inflow = inflow[wallet] ?: 0L,
                outflow = out[wallet] ?: 0L
            )
        }
    }

    /** حركة محفظة واحدة، للعرض: الوصف والمبلغ والتاريخ. */
    data class WalletMovement(
        val description: String,
        val piastres: Long,
        val date: LocalDate
    )

    /**
     * آخر حركة في كل محفظة، من كل المصادر اللي بتحرّك رصيد: مصاريف الأظرف، الإضافي،
     * والتحويلات. الصفوف بتيجي مرتبة، وأول صف لكل محفظة هو الأحدث.
     */
    suspend fun lastWalletMovements(): Map<Wallet, WalletMovement> {
        val asOf = walletCutOff() ?: return emptyMap()
        val rows = walletDao.lastEnvelopeMovementsAfter(asOf) +
            walletDao.lastExtraMovementsAfter(asOf) +
            walletDao.lastTransfersAfter(asOf)
        val latest = mutableMapOf<Wallet, WalletMovement>()
        rows.sortedByDescending { it.date }.forEach { row ->
            val wallet = Wallet.ofKey(row.wallet) ?: return@forEach
            if (latest[wallet] == null && row.description.isNotBlank()) {
                latest[wallet] = WalletMovement(
                    description = row.description,
                    piastres = row.amount,
                    date = row.date
                )
            }
        }
        return latest
    }

    /** اللي مالوش طريقة دفع: بيتعرض ومابيدخلش أي رصيد. */
    suspend fun unspecifiedWalletSpend(): Pair<Int, Long> {
        val asOf = walletCutOff() ?: return 0 to 0L
        val count = walletDao.unspecifiedEnvelopeCountAfter(asOf) +
            walletDao.unspecifiedPaidItemsCountAfter(asOf)
        val total = walletDao.unspecifiedEnvelopeTotalAfter(asOf) +
            walletDao.unspecifiedExtraTotalAfter(asOf) +
            walletDao.unspecifiedPaidItemsTotalAfter(asOf)
        return count to total
    }

    /**
     * تحويل بين محفظتين: بيحرّك فلوس، ومابيخصمش من أي ظرف. [monthEnvelopeId] وسم
     * اختياري بيقول الفلوس دي من مخصص أنهي ظرف.
     */
    suspend fun addWalletTransfer(
        from: Wallet,
        to: Wallet,
        amountPiastres: Long,
        date: LocalDate = LocalDate.now(),
        note: String? = null,
        monthEnvelopeId: Long? = null
    ): Long {
        require(from != to) { "transfer needs two different wallets" }
        require(amountPiastres > 0) { "transfer amount must be positive" }
        return walletDao.insertTransfer(
            WalletTransfer(
                fromWallet = from.key,
                toWallet = to.key,
                amount = amountPiastres,
                date = date,
                note = note,
                monthEnvelopeId = monthEnvelopeId
            )
        )
    }

    // ==================== Online obligations ====================

    suspend fun getActiveOnlineObligations(): List<OnlineObligation> = onlineObligationDao.getActive()

    fun observeActiveOnlineObligations(): Flow<List<OnlineObligation>> =
        onlineObligationDao.observeActive()

    suspend fun getOnlinePaymentsWithNames(monthId: Long) =
        monthOnlinePaymentDao.getPaymentsWithObligationNames(monthId)

    suspend fun markOnlinePaid(
        paymentId: Long,
        paid: Boolean = true,
        paymentMethod: String? = null
    ) {
        val now = LocalDate.now()
        if (paid) {
            monthOnlinePaymentDao.markPaid(paymentId, now, now, PaymentMethod.normalize(paymentMethod))
        } else {
            monthOnlinePaymentDao.markUnpaid(paymentId, now)
        }
    }

    /**
     * تعليم التزام مدفوع في شهر معيّن من غير ما تحتاج صف الدفع يكون موجود.
     *
     * الشاشات كانت بتضغط على الصف وترجع من غير أي حاجة لو مفيش صف دفع للشهر (التزام
     * اتعمل قبل الشهر ده، أو شهر جديد ما اتعملوش صف)، فالعلامة كانت بتضيع بصمت.
     */
    suspend fun setObligationPaid(
        monthId: Long,
        obligationId: Long,
        paid: Boolean
    ): Boolean {
        val now = LocalDate.now()
        val existing = monthOnlinePaymentDao.getByMonthAndObligation(monthId, obligationId)
        val paymentId = existing?.id ?: run {
            val obligation = onlineObligationDao.getById(obligationId) ?: return false
            monthOnlinePaymentDao.insert(
                MonthOnlinePayment(
                    monthId = monthId,
                    obligationId = obligationId,
                    amountPaid = obligation.amount,
                    isPaid = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        markOnlinePaid(paymentId, paid)
        return true
    }

    // ==================== Online obligations ====================

    suspend fun getOnlineObligations(): List<OnlineObligation> = onlineObligationDao.getAll()

    // ==================== Cards ====================

    suspend fun getCards(): List<com.majek.hazmny.data.database.entities.Card> = cardDao.getActive()

    suspend fun saveCard(
        id: Long?,
        name: String,
        lastFour: String?,
        limitPiastres: Long?
    ): Long {
        val now = LocalDate.now()
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "card name is required" }
        require(limitPiastres == null || limitPiastres >= 0) { "card limit cannot be negative" }
        val digits = lastFour?.trim()?.takeIf { it.isNotEmpty() }
        require(digits == null || (digits.length <= 4 && digits.all { it.isDigit() })) {
            "only the last four digits are kept"
        }
        val existing = id?.let { cardDao.getById(it) }
        return if (existing == null) {
            cardDao.insert(
                com.majek.hazmny.data.database.entities.Card(
                    name = cleanName,
                    lastFour = digits,
                    limitPiastres = limitPiastres,
                    sortOrder = cardDao.count(),
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            cardDao.update(
                existing.copy(
                    name = cleanName,
                    lastFour = digits,
                    limitPiastres = limitPiastres,
                    updatedAt = now
                )
            )
            existing.id
        }
    }

    suspend fun deleteCard(id: Long) {
        if (cardDao.getById(id) == null) return
        cardDao.softDelete(id, LocalDate.now())
    }

    /**
     * What went on the cards in a month: envelope spends and extra expenses labelled card,
     * plus the online bills that are due on a card.
     */
    suspend fun getCardSpending(monthId: Long): Long =
        envelopeEntryDao.getTotalByPaymentMethod(monthId, PaymentMethod.CARD) +
            extraExpenseDao.getTotalByPaymentMethod(monthId, PaymentMethod.CARD) +
            monthOnlinePaymentDao.getTotalDueByPaymentMethod(monthId, PaymentMethod.CARD)

    /**
     * Everything about the purchase card for one month, in one place, so the strip on
     * الرئيسية and the card's own screen can never say two different things.
     *
     * «مستخدم» is what the card carries this month: purchases charged to it, the bills due on
     * it, and the installments due this month that those bills do not already include. An
     * installment already marked paid by card sits inside the bills figure, so it is not
     * added again - the same money is never counted twice.
     */
    data class CardSummary(
        val card: com.majek.hazmny.data.database.entities.Card?,
        val usedThisMonthPiastres: Long,
        val limitPiastres: Long?,
        /** What is left of the ceiling, or null when he has not set one. */
        val availablePiastres: Long?,
        /** What the installments take every month, and what is left of them all. */
        val installmentsMonthlyPiastres: Long,
        val installmentsRemainingPiastres: Long,
        val installmentsCount: Int
    )

    /**
     * مرساة الشهر المفتوح: أول يوم في نافذة القبض (٢٥ ← ٢٤)، مش أول الشهر الميلادي.
     *
     * كل حساب للشهور المتبقية في التطبيق بيمشي على المرساة دي. قبل كده «كارت المشتريات»
     * كان بيحسب من نافذة القبض، والرئيسية وشاشة الكروت من أول الشهر الميلادي، فنفس القسط
     * كان يقول رقمين مختلفين في أول أيام النافذة.
     */
    suspend fun openMonthAnchor(today: LocalDate = LocalDate.now()): LocalDate {
        val month = monthDao.getLatestMonth() ?: return today.withDayOfMonth(1)
        return PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
    }

    suspend fun getCardSummary(monthId: Long, today: LocalDate? = null): CardSummary {
        val card = cardDao.getActive().firstOrNull()
        val purchases = envelopeEntryDao.getTotalByPaymentMethod(monthId, PaymentMethod.CARD) +
            extraExpenseDao.getTotalByPaymentMethod(monthId, PaymentMethod.CARD)
        val billsDueOnCard = monthOnlinePaymentDao.getTotalDueByPaymentMethod(monthId, PaymentMethod.CARD)

        // التاريخ اللي الشاشة واقفة عليه بيتحوّل لمرساة الشهر المفتوح، مش لأول الشهر الميلادي.
        val anchor = openMonthAnchor(today ?: LocalDate.now())
        val installments = getInstallments(today = anchor)
        val monthly = installments.sumOf { it.amount }
        val remaining = installments.sumOf { obligation ->
            val end = obligation.endDate ?: return@sumOf 0L
            // نفس دالة الشاشة بالحرف: الشهور من مرساة القبض، ومحدودة بعدد شهور الخطة،
            // عشان رقم الكارت ورقم «كارت المشتريات» مايختلفوش أبدًا.
            val monthsLeft = com.majek.hazmny.ui.installments.InstallmentMath.monthsRemaining(
                start = obligation.startDate ?: anchor,
                end = end,
                today = anchor
            )
            obligation.amount * monthsLeft
        }
        // An installment already counted in the card's bills is not counted again.
        val inBillsByCard = getOnlinePaymentsWithNames(monthId)
            .filter { it.paymentMethod == PaymentMethod.CARD }
            .map { it.obligationId }
            .toSet()
        val installmentsNotInBills = installments
            .filter { it.id !in inBillsByCard }
            .sumOf { it.amount }

        val used = purchases + billsDueOnCard + installmentsNotInBills
        val limit = card?.limitPiastres?.takeIf { it > 0L }
        return CardSummary(
            card = card,
            usedThisMonthPiastres = used,
            limitPiastres = limit,
            availablePiastres = limit?.let { (it - used).coerceAtLeast(0L) },
            installmentsMonthlyPiastres = monthly,
            installmentsRemainingPiastres = remaining,
            installmentsCount = installments.size
        )
    }

    /** The month's bills that are due on a card, on their own: they are not a purchase. */
    suspend fun getCardBills(monthId: Long): Long =
        monthOnlinePaymentDao.getTotalDueByPaymentMethod(monthId, PaymentMethod.CARD)

    // ==================== His own details ====================

    suspend fun getProfile(): com.majek.hazmny.data.database.entities.Profile? =
        profileDao.get()

    /** Writes the one profile row. The backup carries it, so a restore brings it back. */
    suspend fun saveProfile(name: String, avatarBase64: String?, updatedAt: Long = System.currentTimeMillis()) {
        profileDao.save(
            com.majek.hazmny.data.database.entities.Profile(
                id = 1,
                name = name.trim(),
                avatarBase64 = avatarBase64,
                updatedAt = updatedAt
            )
        )
    }

    /**
     * What is still owed on installments, counted in months from today.
     *
     * The monthly figure is the obligation's amount; the months left are the ones from this
     * month to its end date inclusive. An installment that ended already owes nothing.
     */
    suspend fun getInstallmentsOutstanding(today: LocalDate? = null): InstallmentsOutstanding {
        val anchor = openMonthAnchor(today ?: LocalDate.now())
        val running = onlineObligationDao.getActive().filter { it.endDate != null }
        val lastDate = running.mapNotNull { it.endDate }.maxOrNull()
        val total = running.sumOf { obligation ->
            val end = obligation.endDate ?: return@sumOf 0L
            // نفس دالة الشاشة: من مرساة القبض ومحدودة بشهور الخطة.
            val monthsLeft = com.majek.hazmny.ui.installments.InstallmentMath.monthsRemaining(
                start = obligation.startDate ?: anchor,
                end = end,
                today = anchor
            )
            obligation.amount * monthsLeft
        }
        return InstallmentsOutstanding(
            totalPiastres = total,
            count = running.count { obligation ->
                val end = obligation.endDate ?: return@count false
                !end.isBefore(anchor.withDayOfMonth(1))
            },
            lastDate = lastDate
        )
    }

    /**
     * Creates an obligation and its row for the open month in one step, so it
     * appears where he can mark it paid. Editing it later only changes the
     * template: a month that already recorded an amount keeps that snapshot.
     */
    suspend fun createOnlineObligation(
        name: String,
        amountPiastres: Long,
        category: String,
        paymentTool: String,
        reminderAtMillis: Long? = null,
        /** The envelope it is charged to, or null when it is charged to the month itself. */
        envelopeId: Long? = null
    ): Long {
        require(amountPiastres >= 0) { "obligation amount cannot be negative" }
        val now = LocalDate.now()
        val id = onlineObligationDao.insert(
            OnlineObligation(
                name = validObligationName(name),
                amount = amountPiastres,
                category = category.trim(),
                paymentTool = paymentTool.trim(),
                reminderAtMillis = reminderAtMillis,
                envelopeId = envelopeId,
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        )
        val month = monthDao.getLatestMonth()
        if (month != null && !month.isClosed) {
            monthOnlinePaymentDao.insert(
                MonthOnlinePayment(
                    monthId = month.id,
                    obligationId = id,
                    amountPaid = amountPiastres,
                    isPaid = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        return id
    }

    suspend fun updateOnlineObligation(
        id: Long,
        name: String,
        amountPiastres: Long,
        category: String,
        paymentTool: String,
        reminderAtMillis: Long? = null,
        envelopeId: Long? = null
    ) {
        require(amountPiastres >= 0) { "obligation amount cannot be negative" }
        val obligation = onlineObligationDao.getById(id) ?: return
        onlineObligationDao.update(
            obligation.copy(
                name = validObligationName(name),
                amount = amountPiastres,
                category = category.trim(),
                paymentTool = paymentTool.trim(),
                envelopeId = envelopeId,
                reminderAtMillis = reminderAtMillis,
                updatedAt = LocalDate.now()
            )
        )
    }

    /**
     * Deleting the obligation leaves every month that already recorded it alone:
     * the history of what was paid stays true, and the row keeps its name.
     */
    suspend fun softDeleteOnlineObligation(id: Long) {
        val now = LocalDate.now()
        onlineObligationDao.softDelete(id, now, now)
    }

    suspend fun restoreOnlineObligation(id: Long) {
        onlineObligationDao.restore(id, LocalDate.now())
    }

    private fun validObligationName(name: String): String {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "obligation name cannot be blank" }
        return trimmed
    }

    // ==================== كارت المشتريات (installments) ====================

    /**
     * An installment is an obligation with an end month (PROJECT.md §7); a fixed bill
     * has none. So the purchases-card screen is this filter, not a second table.
     */
    /**
     * قايمة «الالتزامات»: كل فواتير الشهر، ومعاها الظرف اللي كل واحدة بتتخصم منه.
     * اللي من غير ظرف بيرجع بـnull، وهو اللي بيظهر في «محتاج قرار».
     */
    suspend fun getBillsWithEnvelopeNames(monthId: Long): List<BillWithEnvelope> =
        monthOnlinePaymentDao.getAllWithEnvelopeNames(monthId).map { row ->
            BillWithEnvelope(
                paymentId = row.id,
                obligationId = row.obligationId,
                name = row.name,
                amountPiastres = row.amountPaid,
                isPaid = row.isPaid,
                envelopeName = row.envelopeName
            )
        }

    /**
     * توزيع ماجيك: كل التزام بند جوه ظرفه. بيتنفّذ على كل تشغيل، وهو آمن لأنه بياخد
     * اللي لسه بره الأظرف بس — أول ما الالتزام ياخد ظرفه مبيتلمسش تاني.
     *
     * ولو الشهر فيه بند بنفس الاسم والمبلغ جوه نفس الظرف، الفاتورة بتبقى هي البند: البند
     * بيتشال (soft delete) وحالة الدفع بتنتقل للفاتورة، عشان الفلوس تتحسب مرة واحدة.
     * وكل تحويل بيتكتب في BillConversionLog برقمه وظرفه.
     */
    suspend fun applyEnvelopeDistribution(): Int {
        val pending = onlineObligationDao.getActive().filter { obligation ->
            obligation.envelopeId == null &&
                EnvelopeDistribution.byBillName.containsKey(obligation.name)
        }
        if (pending.isEmpty()) return 0
        var converted = 0
        appDatabase.withTransaction {
            val now = LocalDate.now()
            val month = monthDao.getLatestMonth()
            pending.forEach { obligation ->
                val envelopeName = EnvelopeDistribution.byBillName[obligation.name]
                    ?: return@forEach
                val envelopeId = ensureEnvelope(envelopeName, now)
                onlineObligationDao.update(
                    obligation.copy(envelopeId = envelopeId, updatedAt = now)
                )

                var foldedItemId: Long? = null
                if (month != null && !month.isClosed) {
                    val monthEnvelope = monthEnvelopeDao
                        .getByMonthAndEnvelope(month.id, envelopeId)
                        ?: monthEnvelopeDao.insert(
                            MonthEnvelope(
                                monthId = month.id,
                                envelopeId = envelopeId,
                                allocatedAmount = 0L,
                                createdAt = now,
                                updatedAt = now
                            )
                        ).let { monthEnvelopeDao.getById(it) }
                    if (monthEnvelope != null) {
                        val duplicate = envelopeItemDao.getByMonthEnvelope(monthEnvelope.id)
                            .firstOrNull {
                                it.deletedAt == null &&
                                    it.name == obligation.name &&
                                    it.amount == obligation.amount
                            }
                        if (duplicate != null) {
                            val payment = monthOnlinePaymentDao
                                .getByMonthAndObligation(month.id, obligation.id)
                            if (payment != null && duplicate.isPaid && !payment.isPaid) {
                                markOnlinePaid(payment.id, true, duplicate.paymentMethod)
                            }
                            envelopeItemDao.softDelete(duplicate.id, now, now)
                            foldedItemId = duplicate.id
                        }
                    }
                }

                billConversionLogDao.insert(
                    BillConversionLog(
                        obligationId = obligation.id,
                        obligationName = obligation.name,
                        amount = obligation.amount,
                        envelopeId = envelopeId,
                        envelopeName = envelopeName,
                        monthId = month?.id ?: 0L,
                        foldedItemId = foldedItemId,
                        createdAt = now
                    )
                )
                converted++
            }
        }
        return converted
    }

    /** الظرف بالاسم، وبيتعمل لو مش موجود: التوزيع بيضمن إن ظرفه موجود. */
    private suspend fun ensureEnvelope(name: String, now: LocalDate): Long =
        envelopeDao.getAll().firstOrNull { it.name == name }?.id
            ?: envelopeDao.insert(
                Envelope(
                    name = name,
                    sortOrder = envelopeDao.getAll().size + 1,
                    isActive = true
                )
            )

    /**
     * الفواتير اللي محتاجة قرار: اسمها زي بند جوه ظرف في الشهر ده، والمبلغ مختلف.
     * الترقية بتسيبها زي ما هي، والشاشة بتعرضها بالرقمين.
     */
    suspend fun getMergeDecisions(monthId: Long): List<MergeDecision> =
        onlineObligationDao.getMergeDecisions(monthId).map { row ->
            MergeDecision(
                obligationId = row.obligationId,
                name = row.name,
                onlineAmountPiastres = row.onlineAmount,
                envelopeAmountPiastres = row.envelopeAmount,
                envelopeName = row.envelopeName
            )
        }

    suspend fun getInstallments(today: LocalDate? = null): List<OnlineObligation> {
        // القسط الشغال بس هو اللي عليه فلوس جاية: اللي تاريخ انتهائه عدّى بقى تاريخ على
        // كارت المشتريات، مش التزام شهري مستحق.
        val monthStart = (today ?: openMonthAnchor()).withDayOfMonth(1)
        return onlineObligationDao.getActive().filter { obligation ->
            val end = obligation.endDate
            end != null && !end.isBefore(monthStart)
        }
    }

    /** الأقساط اللي خلصت: تاريخ، مش استحقاق. */
    suspend fun getFinishedInstallments(today: LocalDate? = null): List<OnlineObligation> {
        val monthStart = (today ?: openMonthAnchor()).withDayOfMonth(1)
        return onlineObligationDao.getActive().filter { obligation ->
            val end = obligation.endDate
            end != null && end.isBefore(monthStart)
        }
    }

    /**
     * Adds an installment that runs from this month for [months] months. It also lands in
     * the open month's online list right away (US-08), so it can be marked paid there.
     */
    suspend fun createInstallment(
        name: String,
        amountPiastres: Long,
        months: Int,
        paymentTool: String,
        category: String = "",
        start: LocalDate? = null
    ): Long {
        require(months in 1..120) { "installment months must be between 1 and 120" }
        // لما محدش يبعت تاريخ: الشهر المفتوح (نافذة القبض)، مش الشهر الميلادي — نفس
        // المرساة اللي كل الشاشات بتحسب بيها، عشان القسط مايبدأش شهر متأخر.
        val start = (start ?: openMonthAnchor()).withDayOfMonth(1)
        val end = com.majek.hazmny.ui.installments.InstallmentMath.endFor(start, months)
        val id = createOnlineObligation(name, amountPiastres, category, paymentTool)
        val obligation = onlineObligationDao.getById(id) ?: return id
        onlineObligationDao.update(
            obligation.copy(startDate = start, endDate = end, updatedAt = LocalDate.now())
        )
        // قسط خلص من شهور: مفيش صف في الشهر المفتوح، لأنه مش استحقاق — تاريخ على الكارت.
        val month = monthDao.getLatestMonth()
        if (month != null) {
            val monthStart = PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
            if (end.isBefore(monthStart)) {
                monthOnlinePaymentDao.deleteForMonth(month.id, id)
            }
        }
        return id
    }

    /** Editing an installment re-counts its end month; past months keep their own rows. */
    suspend fun updateInstallment(
        id: Long,
        name: String,
        amountPiastres: Long,
        months: Int,
        start: LocalDate? = null
    ) {
        require(months in 1..120) { "installment months must be between 1 and 120" }
        val obligation = onlineObligationDao.getById(id) ?: return
        val start = (start ?: obligation.startDate ?: openMonthAnchor()).withDayOfMonth(1)
        onlineObligationDao.update(
            obligation.copy(
                name = validObligationName(name),
                amount = amountPiastres,
                startDate = start,
                endDate = com.majek.hazmny.ui.installments.InstallmentMath.endFor(start, months),
                updatedAt = LocalDate.now()
            )
        )
    }

    // ==================== Extra expenses ====================

    suspend fun addExtraExpense(
        monthId: Long,
        description: String,
        amountPiastres: Long,
        date: LocalDate = LocalDate.now(),
        paymentMethod: String? = null
    ): Long {
        require(amountPiastres > 0) { "amount must be positive" }
        requireEditable(monthId)
        return extraExpenseDao.insert(
            ExtraExpense(
                monthId = monthId,
                description = description,
                amount = amountPiastres,
                date = date,
                paymentMethod = PaymentMethod.normalize(paymentMethod)
            )
        )
    }

    /** Editing an extra expense keeps its month and its date; only the words and the amount change. */
    /**
     * تعديل حركة اتسجلت جوّه ظرف: الاسم والمبلغ.
     *
     * الشهر المقفول بيرفض التعديل زي أي كتابة تانية. وكل الأرقام اللي بتتبع الحركة
     * (مجموع الشهر، رصيد الظرف، استخدام الكارت، السجل) بتتحسب من الصف نفسه وقت القراءة،
     * فبتتغير معاه من غير ما حد يلمسها لوحده — وده اللي بيخلي التعديل آمن.
     */
    suspend fun updateEnvelopeEntry(
        id: Long,
        description: String,
        amountPiastres: Long
    ): Boolean {
        require(amountPiastres > 0) { "amount must be positive" }
        val entry = envelopeEntryDao.getById(id) ?: return false
        val monthEnvelope = monthEnvelopeDao.getById(entry.monthEnvelopeId) ?: return false
        requireEditable(monthEnvelope.monthId)
        envelopeEntryDao.update(
            entry.copy(
                description = description.trim().ifEmpty { entry.description },
                amount = amountPiastres,
                updatedAt = LocalDate.now()
            )
        )
        return true
    }

    /**
     * تعديل مبلغ فاتورة أون لاين في الشهر ده بس. الالتزام نفسه (الاسم والمبلغ المتكرر)
     * بيفضل زي ما هو، عشان تعديل حركة في يناير مايغيّرش فبراير.
     */
    suspend fun updateMonthBillAmount(paymentId: Long, amountPiastres: Long): Boolean {
        require(amountPiastres > 0) { "amount must be positive" }
        val payment = monthOnlinePaymentDao.getById(paymentId) ?: return false
        requireEditable(payment.monthId)
        monthOnlinePaymentDao.update(
            payment.copy(amountPaid = amountPiastres, updatedAt = LocalDate.now())
        )
        return true
    }

    suspend fun updateExtraExpense(id: Long, description: String, amountPiastres: Long) {
        require(amountPiastres > 0) { "amount must be positive" }
        val expense = extraExpenseDao.getById(id) ?: return
        requireEditable(expense.monthId)
        extraExpenseDao.update(
            expense.copy(
                description = description.trim().ifEmpty { expense.description },
                amount = amountPiastres,
                updatedAt = LocalDate.now()
            )
        )
    }

    suspend fun getExtraExpenses(monthId: Long): List<ExtraExpense> = extraExpenseDao.getByMonth(monthId)

    suspend fun getTotalExtraExpenses(monthId: Long): Long = extraExpenseDao.getTotalSpent(monthId, LocalDate.now())

    suspend fun softDeleteExtraExpense(id: Long) {
        val now = LocalDate.now()
        extraExpenseDao.softDelete(id, now, now)
    }

    suspend fun restoreExtraExpense(id: Long) {
        extraExpenseDao.restore(id, LocalDate.now())
    }

    // ==================== Totals ====================

    /**
     * Cash spent inside the envelopes only. Extra expenses are counted separately
     * ([getTotalExtraExpenses]); the two are added together where a total is shown.
     */
    suspend fun getTotalCashSpent(monthId: Long): Long {
        val cutoff = monthDao.getById(monthId)?.let { spendCutoff(it) } ?: LocalDate.now()
        var total = 0L
        monthEnvelopeDao.getByMonth(monthId).forEach { monthEnvelope ->
            total += envelopeEntryDao.getTotalSpent(monthEnvelope.id, cutoff)
        }
        return total
    }

    suspend fun getTotalOnlinePaid(monthId: Long): Long = monthOnlinePaymentDao.getTotalPaid(monthId)

    suspend fun getRemainingBalance(month: Month): Long {
        val onlineDue = monthOnlinePaymentDao.getTotalDueOutsideEnvelopes(month.id)
        val cashAllocated = monthEnvelopeDao.getTotalAllocated(month.id)
        val extra = extraExpenseDao.getTotalSpent(month.id, spendCutoff(month))
        return month.salaryAmount - onlineDue - cashAllocated - extra
    }

    suspend fun getOnlinePaidProgress(monthId: Long): Pair<Int, Int> {
        // بره الأظرف بس: الفاتورة المتحوّلة بقت بند جوه الظرف ومش من القايمة دي.
        val paid = monthOnlinePaymentDao.countPaidOutsideEnvelopes(monthId)
        val total = monthOnlinePaymentDao.countOutsideEnvelopes(monthId)
        return paid to total
    }

    // ==================== Demo seed ====================

    /**
     * Seeds the owner's sheet data once, for debug builds only.
     * Safe to call on every launch: it does nothing when data already exists.
     */
    /** The month's newest spends, envelope spends and extra expenses together. */
    suspend fun getRecentActivity(monthId: Long, limit: Int = 6): List<ActivityRow> =
        (
            envelopeEntryDao.getActivityForMonth(monthId) +
                extraExpenseDao.getActivityForMonth(monthId) +
                monthOnlinePaymentDao.getActivityForMonth(monthId)
            )
            .sortedWith(compareByDescending<ActivityRow> { it.date }.thenByDescending { it.id })
            .take(limit)

    /**
     * Every spend in every month, newest first: what البحث reads so a word typed today can
     * find an expense from a month that closed long ago.
     */
    suspend fun getAllActivity(limit: Int = 1000): List<DatedActivityRow> =
        (
            envelopeEntryDao.getActivityAll(limit) +
                extraExpenseDao.getActivityAll(limit) +
                monthOnlinePaymentDao.getActivityAll(limit)
            )
            .sortedWith(compareByDescending<DatedActivityRow> { it.date }.thenByDescending { it.id })
            .take(limit)

    // ==================== Backup ====================

    /** Every row as JSON, ready to be written wherever he wants to keep it. */
    suspend fun exportBackup(appVersion: String, createdAt: String): String =
        withContext(Dispatchers.IO) {
            DatabaseBackup.export(appDatabase.openHelper.writableDatabase, appVersion, createdAt)
        }

    /** Replaces everything with the backup. Throws with a readable reason if it cannot. */
    suspend fun restoreBackup(json: String): DatabaseBackup.Report =
        withContext(Dispatchers.IO) {
            DatabaseBackup.restore(appDatabase.openHelper.writableDatabase, json)
        }

    suspend fun seedDemoDataIfEmpty() {
        if (envelopeDao.count() > 0 || onlineObligationDao.count() > 0) return

        // One transaction, parents before children: envelopes and obligations first,
        // then the month, then the rows that point at them. If any insert fails the whole
        // thing rolls back, so a half-seeded database can never be left behind and the
        // next launch simply tries again.
        appDatabase.withTransaction {
            envelopeDao.insertAll(
                *DemoData.envelopes.map { seed ->
                    Envelope(
                        name = seed.name,
                        sortOrder = seed.sortOrder,
                        isActive = seed.isActive
                    )
                }.toTypedArray()
            )

            // توزيع ماجيك: كل التزام على ظرفه، من أول لحظة.
            val envelopeIdByName = envelopeDao.getAll().associate { it.name to it.id }
            val obligationIds = DemoData.obligations.map { seed ->
                onlineObligationDao.insert(
                    OnlineObligation(
                        name = seed.name,
                        amount = seed.amount,
                        category = seed.category,
                        paymentTool = seed.paymentTool,
                        priority = 1,
                        isActive = true,
                        envelopeId = seed.envelope?.let { envelopeIdByName[it] }
                    )
                )
            }

            // فواتير الظرف المتكررة (غاز، كهرباء): التزامات متحوّلة على ظرف المرافق.
            // createMonth بيولّد لها بند كل شهر غير مدفوع، ومش بتظهر في الأون لاين.
            val envelopeBillIds = DemoData.envelopeBills.mapNotNull { seed ->
                val envelopeId = envelopeIdByName[seed.envelope] ?: return@mapNotNull null
                onlineObligationDao.insert(
                    OnlineObligation(
                        name = seed.name,
                        amount = seed.amount,
                        category = seed.category,
                        paymentTool = seed.paymentTool,
                        priority = 1,
                        isActive = true,
                        envelopeId = envelopeId
                    )
                )
            }

            // Three months before the open one, so التقارير has a shape: different totals
            // each month and two of the three closed. They are created and filled first, so
            // the month that stays open is the last one the app sees.
            DemoData.history.forEach historyLoop@{ past ->
                val pastId = createMonth(
                    year = past.year,
                    month = past.month,
                    salaryPiastres = DemoData.SALARY_PIASTRES,
                    payday = DemoData.PAYDAY,
                    copyFromPrevious = false
                )
                val pastRows = monthEnvelopeDao.getByMonth(pastId)
                DemoData.envelopes.forEach envelopeLoop@{ seed ->
                    val envelopeId = envelopeIdByName[seed.name] ?: return@envelopeLoop
                    val row = pastRows.firstOrNull { it.envelopeId == envelopeId }
                        ?: return@envelopeLoop
                    monthEnvelopeDao.updateAllocatedAmount(row.id, seed.allocation, LocalDate.now())
                }
                val start = PaydayCalendar.startOf(past.year, past.month, DemoData.PAYDAY)
                past.spends.forEach spendLoop@{ spend ->
                    val envelopeId = envelopeIdByName[spend.envelope] ?: return@spendLoop
                    val row = pastRows.firstOrNull { it.envelopeId == envelopeId }
                        ?: return@spendLoop
                    addEnvelopeEntry(
                        monthEnvelopeId = row.id,
                        description = spend.description,
                        amountPiastres = spend.amount,
                        date = start.plusDays(spend.dayOffset.toLong())
                    )
                }
                // A closed month reads as settled: its bills are paid, and the screen that
                // shows it as closed has nothing left hanging.
                if (past.isClosed) {
                    (obligationIds + envelopeBillIds).forEach paidLoop@{ id ->
                        val payment = monthOnlinePaymentDao
                            .getByMonthAndObligation(pastId, id)
                            ?: return@paidLoop
                        val now = LocalDate.now()
                        monthOnlinePaymentDao.markPaid(payment.id, now, now)
                    }
                    closeMonth(pastId)
                }
            }

            val monthId = createMonth(
                year = DemoData.YEAR,
                month = DemoData.MONTH,
                salaryPiastres = DemoData.SALARY_PIASTRES,
                payday = DemoData.PAYDAY,
                copyFromPrevious = false
            )

            // Two installments, so «الأقساط» and the purchases card show a real figure:
            // an installment is an obligation with an end month, created by its own call.
            DemoData.installments.forEach { seed ->
                val start = PaydayCalendar
                    .startOf(DemoData.YEAR, DemoData.MONTH, DemoData.PAYDAY)
                    .minusMonths(seed.startedMonthsAgo.toLong())
                createInstallment(
                    name = seed.name,
                    amountPiastres = seed.amount,
                    months = seed.months,
                    paymentTool = seed.paymentTool,
                    category = seed.category,
                    start = start
                )
            }

            // مصاريف بره الأظرف: اللابتوب اتدفع مرة واحدة، مش قسط.
            val openMonthStart = PaydayCalendar.startOf(DemoData.YEAR, DemoData.MONTH, DemoData.PAYDAY)
            DemoData.extraExpenses.forEach { seed ->
                addExtraExpense(
                    monthId = monthId,
                    description = seed.description,
                    amountPiastres = seed.amount,
                    // تاريخ النهارده نفسه: مصروف بتاريخ في المستقبل بيخلي «مصروف الشهر»
                    // و«متوسط اليوم» يقولوا رقم مش حقيقي.
                    date = openMonthStart
                )
            }

            // بند الغاز والكهرباء في الشهر المفتوح بيفضل غير مدفوع: ده اللي ماجيك بيعمله بنفسه.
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

    // ==================== Income ====================

    /**
     * مصادر الدخل: the salary first, then the sources he added, in his order.
     *
     * The salary row is permanent - created once, never renamed and never removed - because
     * every month needs one and the rest of the app still reads the month's salary figure.
     */
    suspend fun getIncomeSources(): List<IncomeSource> =
        incomeSourceDao.getActive().sortedWith(
            compareByDescending<IncomeSource> { it.isSalary }.thenBy { it.sortOrder }
        )

    /** The permanent salary source, created on first use so a fresh install has one. */
    suspend fun salarySource(): IncomeSource {
        incomeSourceDao.getSalarySource()?.let { return it }
        val now = LocalDate.now()
        val id = incomeSourceDao.insert(
            IncomeSource(name = SALARY_SOURCE_NAME, isSalary = true, createdAt = now, updatedAt = now)
        )
        return requireNotNull(incomeSourceDao.getById(id)) { "salary source could not be created" }
    }

    suspend fun getMonthIncome(monthId: Long): List<MonthIncomeRow> =
        monthIncomeDao.getRowsForMonth(monthId)

    suspend fun getMonthIncomeTotal(monthId: Long): Long = monthIncomeDao.getTotalForMonth(monthId)

    /**
     * What one source brought into one month. Setting the salary keeps the month's own
     * salary figure in step, so the hero and the income page can never disagree.
     */
    suspend fun setMonthIncome(monthId: Long, incomeSourceId: Long, amountPiastres: Long) {
        require(amountPiastres >= 0L) { "amount cannot be negative" }
        requireEditable(monthId)
        val now = LocalDate.now()
        if (monthIncomeDao.getAmount(monthId, incomeSourceId) == null) {
            monthIncomeDao.insert(
                MonthIncome(
                    monthId = monthId,
                    incomeSourceId = incomeSourceId,
                    amount = amountPiastres,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            monthIncomeDao.updateAmount(monthId, incomeSourceId, amountPiastres, now)
        }
        val source = incomeSourceDao.getById(incomeSourceId)
        if (source?.isSalary == true) {
            val month = monthDao.getById(monthId) ?: return
            monthDao.updateSalary(monthId, amountPiastres, month.salaryDay, now)
        }
    }

    /** A source he adds: named by him, carries an amount in whichever months he fills in. */
    suspend fun addIncomeSource(name: String): Long {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "name is required" }
        require(clean.length <= 30) { "name is too long" }
        val now = LocalDate.now()
        val order = incomeSourceDao.getActive().size
        return incomeSourceDao.insert(
            IncomeSource(name = clean, sortOrder = order, createdAt = now, updatedAt = now)
        )
    }

    /** The salary row is fixed: its name cannot change, so the app never loses track of it. */
    suspend fun renameIncomeSource(id: Long, name: String) {
        val source = requireNotNull(incomeSourceDao.getById(id)) { "source not found" }
        require(!source.isSalary) { "the salary source cannot be renamed" }
        val clean = name.trim()
        require(clean.isNotEmpty()) { "name is required" }
        require(clean.length <= 30) { "name is too long" }
        incomeSourceDao.rename(id, clean, LocalDate.now())
    }

    /** Removing a source keeps every month it appeared in; only the list stops showing it. */
    suspend fun removeIncomeSource(id: Long) {
        val source = requireNotNull(incomeSourceDao.getById(id)) { "source not found" }
        require(!source.isSalary) { "the salary source cannot be removed" }
        incomeSourceDao.softDelete(id, LocalDate.now())
    }

    /** The month before this one, for the copy option when a month opens. */
    suspend fun previousMonthSalary(monthId: Long): Long? {
        val month = monthDao.getById(monthId) ?: return null
        val previous = monthDao.getPreviousMonth(month.month, month.year) ?: return null
        val total = monthIncomeDao.getTotalForMonth(previous.id)
        return if (total > 0L) total else null
    }

    private suspend fun requireEditable(monthId: Long) {
        val month = monthDao.getById(monthId)
        require(month == null || !month.isClosed) { "month is closed and read-only" }
    }

    /**
     * Every row the app holds, for the backup file. Nothing is filtered, totalled or
     * rounded here: the file he keeps has to be the rows themselves, or a restore would
     * put back a different app than the one he had.
     */
    suspend fun backupSnapshot(): BackupDocument.Snapshot = BackupDocument.Snapshot(
        months = monthDao.getAll(),
        envelopeTemplates = envelopeDao.getAllForBackup(),
        monthEnvelopes = monthEnvelopeDao.getAllForBackup(),
        envelopeItems = envelopeItemDao.getAllForBackup(),
        envelopeEntries = envelopeEntryDao.getAllForBackup(),
        onlineObligations = onlineObligationDao.getAllForBackup(),
        onlinePayments = monthOnlinePaymentDao.getAllForBackup(),
        extraExpenses = extraExpenseDao.getAllForBackup(),
        incomeSources = incomeSourceDao.getAllForBackup(),
        monthIncome = monthIncomeDao.getAllForBackup()
    )

    companion object {
        /** The one name the migration also uses for the salary carried out of v5. */
        const val SALARY_SOURCE_NAME = "الراتب"

        @Volatile
        private var INSTANCE: HazmnyRepository? = null

        /** Test-only helper: drops the singleton so a fresh database can be handed in. */
        fun destroyInstance() {
            INSTANCE = null
        }

        fun getInstance(appDatabase: AppDatabase): HazmnyRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HazmnyRepository(appDatabase).also { INSTANCE = it }
            }
        }
    }
}

/** One envelope inside a month with its allocation and spending, in piastres. */
/**
 * The bucket a deleted envelope's spending is counted under. The screens show this name,
 * so it is one string in one place: no screen may draw a deleted envelope's own name again.
 */
const val ORPHAN_ENVELOPE_LABEL = "بدون ظرف"

data class EnvelopeBalance(
    val monthEnvelopeId: Long,
    val name: String,
    /** What the envelope is measured against: بنود sum, else the manual amount. */
    val allocatedPiastres: Long,
    /** What he typed into إعداد الشهر, kept so the UI can say where the number came from. */
    val manualAllocatedPiastres: Long = 0L,
    /** Sum of the envelope's بنود; 0 when it has none. */
    val itemTotalPiastres: Long = 0L,
    val spentPiastres: Long,
    /** What تسوية moved: it corrects the balance and is not part of what he spent. */
    val adjustmentPiastres: Long = 0L,
    /** The template was deleted, but this month still carries its money. */
    val isStopped: Boolean = false,
    val templateId: Long = 0L,
    val iconKey: String? = null,
    val colorKey: String? = null
)

/** One envelope of a month with its expenses, for the detail screen. */
data class EnvelopeDetail(
    val monthEnvelopeId: Long,
    /** The envelope template behind this month's row: what a rename writes to. */
    val templateId: Long = 0L,
    val name: String,
    val icon: String? = null,
    val color: String? = null,
    val allocatedPiastres: Long,
    val manualAllocatedPiastres: Long = 0L,
    /** The cycle's first calendar month (the month it starts in). */
    val month: Int,
    val year: Int,
    /**
     * The month it is called by, which is the month the money is spent in: a cycle running
     * 25 November to 24 December is «ديسمبر». Every header prints this one, never [month].
     */
    val labelMonth: Int = month,
    val labelYear: Int = year,
    val isMonthClosed: Boolean = false,
    /** ببنود or متغير: what the detail screen is allowed to draw. */
    val kind: String = Envelope.KIND_ITEMS,
    val items: List<EnvelopeItem> = emptyList(),
    /** بنود متكررة: فواتير الشهر المتحوّلة على الظرف ده. */
    val recurringItems: List<RecurringItem> = emptyList(),
    /** بنود الظرف ناقصة كام عن مخصصاته. صفر يعني مغطّي. */
    val shortfallPiastres: Long = 0L,
    /** المتاح في الشهر دلوقتي: هو مصدر التغطية الوحيد، ومفيش تحويل من غير قرار. */
    val availablePiastres: Long = 0L,
    val entries: List<EnvelopeEntry>
)

/**
 * بند جوه ظرف بيتكرر كل شهر: هو نفسه التزام متحوّل على الظرف، وده صف الشهر بتاعه.
 * [paymentId] هو اللي بيتعلم مدفوع، و[obligationId] هو التعريف اللي بيتعدّل.
 */
data class RecurringItem(
    val paymentId: Long,
    val obligationId: Long,
    val name: String,
    val amountPiastres: Long,
    val isPaid: Boolean
)

/**
 * التزام الشهر وظرفه: صف قايمة «الالتزامات». [envelopeName] فاضي يعني لسه محتاج قرار.
 */
data class BillWithEnvelope(
    val paymentId: Long,
    val obligationId: Long,
    val name: String,
    val amountPiastres: Long,
    val isPaid: Boolean,
    val envelopeName: String?
)

/**
 * فاتورة أون لاين محتاجة قرار: اسمها زي بند جوه ظرف، والمبلغ مختلف.
 * [onlineAmountPiastres] هو اللي في الالتزامات، و[envelopeAmountPiastres] هو اللي في البند.
 */
data class MergeDecision(
    val obligationId: Long,
    val name: String,
    val onlineAmountPiastres: Long,
    val envelopeAmountPiastres: Long,
    val envelopeName: String
)

/** What an import did, in numbers he can read: written, skipped, and why. */
data class LegacyImportResult(
    val monthsCreated: Int,
    val monthsTouched: Int,
    /** Months he closed: their rows are reported, never written. */
    val monthsClosed: Int,
    val rowsWritten: Int,
    /** Rows already imported on an earlier run. */
    val rowsAlreadyImported: Int,
    val rowsInClosedMonths: Int,
    /** Rows the file had that could not be read at all. */
    val rowsUnreadable: Int,
    val totalPiastres: Long
) {
    val isEmpty: Boolean get() = rowsWritten == 0 && rowsAlreadyImported == 0
}

/**
 * One month as the dry run sees it: what is already there, what would be added, and what the
 * month would then add up to. Nothing here has been written.
 */
data class LegacyMonthPreview(
    val year: Int,
    val month: Int,
    /** The month is already in the app. */
    val exists: Boolean,
    /** The month is closed, so the import would leave it alone and report its rows instead. */
    val isClosed: Boolean,
    val rowsToAdd: Int,
    val rowsAlreadyImported: Int,
    val addedPiastres: Long,
    /** What the month shows as spent today, before anything is added. */
    val existingSpendPiastres: Long
) {
    /** What the month would show as spent after the import. */
    val spendAfterPiastres: Long get() = existingSpendPiastres + addedPiastres

    /**
     * True when this month already exists and would end up with a different number than the
     * one he has already seen there. That is the case the dry run has to say out loud.
     */
    val changesSeenNumbers: Boolean
        get() = exists && !isClosed && addedPiastres > 0L
}

/** The whole dry run: every month it would touch, and the rows it could not use at all. */
data class LegacyImportPreview(
    val months: List<LegacyMonthPreview>,
    /** Rows in the file that could not be read. */
    val rowsUnreadable: Int,
    /** Sample rows in the file, left out unless he asks for them. */
    val demoRows: Int
) {
    val newMonths: Int get() = months.count { !it.exists }

    /** Existing months whose numbers would change: the ones the dry run must name. */
    val monthsThatChange: List<LegacyMonthPreview> get() = months.filter { it.changesSeenNumbers }

    val closedMonths: List<LegacyMonthPreview> get() = months.filter { it.isClosed }

    val rowsToAdd: Int get() = months.sumOf { it.rowsToAdd }

    val rowsAlreadyImported: Int get() = months.sumOf { it.rowsAlreadyImported }

    val totalPiastres: Long get() = months.sumOf { it.addedPiastres }

    val isEmpty: Boolean get() = rowsToAdd == 0 && rowsAlreadyImported == 0
}

/** Everything the dashboard needs about one month, in piastres. */
data class MonthSummary(
    val month: Month,
    /** The month's stored salary figure, kept for the month's own record. */
    val salary: Long,
    /**
     * What came into the month: the sum of its income sources, which is what the income
     * page draws. Equal to [salary] only while the salary is the only source.
     */
    val income: Long = salary,
    val onlineDue: Long,
    val onlinePaid: Long,
    val cashAllocated: Long,
    val cashSpent: Long,
    val extraSpent: Long,
    val remaining: Long,
    val onlinePaidCount: Int,
    val onlineTotalCount: Int,
    val isClosed: Boolean
)
