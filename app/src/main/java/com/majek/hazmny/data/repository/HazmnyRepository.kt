package com.majek.hazmny.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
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
import com.majek.hazmny.data.database.entities.TypeConverters
import java.time.LocalDate

/**
 * طبقة مصدر الحقيقة الواحدة (Single Source of Truth).
 * كل المنطق التجاري يعيش هنا، وليس في شاشات Compose.
 */
class HazmnyRepository(private val appDatabase: AppDatabase) {

    private val monthDao: MonthDao = appDatabase.monthDao()
    private val onlineObligationDao: OnlineObligationDao = appDatabase.onlineObligationDao()
    private val monthOnlinePaymentDao: MonthOnlinePaymentDao = appDatabase.monthOnlinePaymentDao()
    private val envelopeDao: EnvelopeDao = appDatabase.envelopeDao()
    private val monthEnvelopeDao: MonthEnvelopeDao = appDatabase.monthEnvelopeDao()
    private val envelopeEntryDao: EnvelopeEntryDao = appDatabase.envelopeEntryDao()
    private val extraExpenseDao: ExtraExpenseDao = appDatabase.extraExpenseDao()

    // ==================== Month ====================

    suspend fun insertMonth(month: Month): Long {
        return monthDao.insert(month)
    }

    suspend fun getMonthById(id: Long): Month? {
        return monthDao.getById(id)
    }

    suspend fun getMonthByMonthYear(month: Int, year: Int): Month? {
        return monthDao.getByMonthYear(month, year)
    }

    suspend fun getLatestMonth(): Month? {
        return monthDao.getLatestMonth()
    }

    suspend fun getAllMonths(): List<Month> {
        return monthDao.getAll()
    }

    suspend fun closeMonth(id: Long) {
        monthDao.closeMonth(id, LocalDate.now())
    }

    // ==================== Envelope Entries (المصاريف داخل الظرف) ====================

    /**
     * إضافة مصروف لظروف وخصم المبلغ تلقائياً من رصيد الظرف.
     * يرجع ID الإدخال الجديد.
     */
    suspend fun addEnvelopeEntry(
        monthEnvelopeId: Long,
        description: String,
        amount: Long,
        date: LocalDate
    ): Long {
        val entry = EnvelopeEntry(
            monthEnvelopeId = monthEnvelopeId,
            description = description,
            amount = amount,
            date = date
        )
        return envelopeEntryDao.insert(entry)
    }

    suspend fun getEnvelopeEntries(monthEnvelopeId: Long): List<EnvelopeEntry> {
        return envelopeEntryDao.getByMonthEnvelope(monthEnvelopeId)
    }

    suspend fun getEnvelopeEntryById(id: Long): EnvelopeEntry? {
        return envelopeEntryDao.getById(id)
    }

    suspend fun softDeleteEnvelopeEntry(id: Long) {
        envelopeEntryDao.softDelete(id, LocalDate.now(), LocalDate.now())
    }

    /**
     * المبلغ المتبقي في الظرف = المخصص - مجموع المصاريف المسجلة.
     */
    suspend fun getEnvelopeRemaining(monthEnvelopeId: Long, allocatedAmount: Long): Long {
        val spent = envelopeEntryDao.getTotalSpent(monthEnvelopeId)
        return allocatedAmount - spent
    }

    // ==================== Extra Expenses ====================

    suspend fun insertExtraExpense(expense: ExtraExpense): Long {
        return extraExpenseDao.insert(expense)
    }

    suspend fun getExtraExpenses(monthId: Long): List<ExtraExpense> {
        return extraExpenseDao.getByMonth(monthId)
    }

    suspend fun getTotalExtraExpenses(monthId: Long): Long {
        return extraExpenseDao.getTotalSpent(monthId)
    }

    suspend fun softDeleteExtraExpense(id: Long) {
        extraExpenseDao.softDelete(id, LocalDate.now(), LocalDate.now())
    }

    // ==================== LiveData (مراقبة التغييرات) ====================

    fun watchAllMonths(): LiveData<List<Month>> {
        return monthDao.getAll().asLiveData()
    }

    fun watchActiveEnvelopes(): LiveData<List<Envelope>> {
        return envelopeDao.getActive().asLiveData()
    }

    fun watchActiveOnlineObligations(): LiveData<List<OnlineObligation>> {
        return onlineObligationDao.getActive().asLiveData()
    }

    /**
     * إجمالي ما صُرف ككاش (مجموع جميع الأظرف في شهر) + المصاريف الإضافية.
     */
    suspend fun getTotalCashSpent(monthId: Long): Long {
        val envelopes = monthEnvelopeDao.getByMonth(monthId)
        var total = 0L
        envelopes.forEach { me ->
            total += envelopeEntryDao.getTotalSpent(me.id)
        }
        total += extraExpenseDao.getTotalSpent(monthId)
        return total
    }

    /**
     * المتبقي من الراتب = الراتب - (إجمالي الأون لاين المدفوع + إجمالي الكاش المنصرف).
     */
    suspend fun getRemainingBalance(month: Month): Long {
        val onlinePaid = getTotalOnlinePaid(month.id)
        val cashSpent = getTotalCashSpent(month.id)
        return month.salaryAmount - onlinePaid - cashSpent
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