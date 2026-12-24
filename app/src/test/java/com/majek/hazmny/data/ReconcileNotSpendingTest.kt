package com.majek.hazmny.data

import android.content.Context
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * التسوية تصحّح الرصيد، ومش شراء: لازم تفضل في سجل الظرف، وتفضل برّة «المنصرف» وكل مقياس
 * بيتبني عليه (الدونات، المقارنة الشهرية، استخدام الكارت).
 *
 * Real data, real database: a dated purchase, then one تسوية up and one تسوية down.
 */
@RunWith(AndroidJUnit4::class)
class ReconcileNotSpendingTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun correctionsMoveTheBalanceAndNeverTheSpending() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 800_00L)

        val purchaseDate = LocalDate.of(2027, 1, 10)
        repository.addEnvelopeEntry(
            monthEnvelopeId = row.id,
            description = "بقالة",
            amountPiastres = 200_00L,
            date = purchaseDate,
            paymentMethod = PaymentMethod.CARD
        )
        assertEquals(600_00L, repository.getEnvelopeRemaining(row.id, 800_00L))
        assertEquals(200_00L, repository.getMonthSpentTotal(monthId))

        // تسوية لفوق: عدّ 450 في إيده بدل 600. الفرق 150 تصحيح، مش مصروف.
        repository.reconcileEnvelope(row.id, realRemainingPiastres = 450_00L)
        assertEquals(450_00L, repository.getEnvelopeRemaining(row.id, 800_00L))

        // وتسوية لتحت: عدّ 400 بدل 450.
        repository.reconcileEnvelope(row.id, realRemainingPiastres = 400_00L)
        assertEquals(400_00L, repository.getEnvelopeRemaining(row.id, 800_00L))

        // الرصيد اتظبط، لكن اللي اتصرف فعلاً فضل 200 زي ما هو في كل مقياس.
        val balance = repository.getEnvelopeBalances(monthId).first()
        assertEquals("المنصرف مابيتغيّرش بالتصحيحات", 200_00L, balance.spentPiastres)
        assertEquals("التسويات متجمّعة لوحدها", 200_00L, balance.adjustmentPiastres)
        assertEquals(400_00L, balance.allocatedPiastres - balance.spentPiastres - balance.adjustmentPiastres)
        assertEquals("إجمالي الشهر للمنصرف زي ما هو", 200_00L, repository.getMonthSpentTotal(monthId))

        // واستخدام الكارت برضه مابيتغيّرش: التسوية مش ليها طريقة دفع.
        assertEquals(200_00L, repository.getCardSpending(monthId))

        // والسجل فيه التلاتة: الشراء بتاريخه، والتسويتين.
        val entries = repository.getEnvelopeEntries(row.id)
        assertEquals(3, entries.size)
        val purchase = entries.first { !it.isAdjustment }
        assertEquals(purchaseDate, purchase.date)
        assertEquals(200_00L, purchase.amount)
        assertTrue(entries.count { it.isAdjustment } == 2)
        assertFalse(entries.filter { it.isAdjustment }.any { it.paymentMethod != null })
    }
}
