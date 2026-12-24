package com.majek.hazmny.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * المبلغ المخصص بقى حاجة بيكتبها بنفسه، لكل نوع ظرف.
 *
 * ماجيك: بيفتح «تعديل الظرف» مابيلاقيش مكان يغيّر بيه مبلغ الظرف. القاعدة القديمة كانت
 * إن ظرف البنود بياخد مبلغه من مجموع بنوده، فمكانش فيه رقم يتكتب. القاعدة الجديدة:
 * اللي بيكتبه هو المبلغ، ومجموع البنود بيتعرض جنبه كاقتراح بضغطة، ومابيتغيّرش لوحده أبداً.
 *
 * الشهر اللي اتخلق قبل الحقل ده مخزّن صفر، فبيفضل يقرا مجموع بنوده بدل ما يبان مخصصه صفر.
 */
@RunWith(AndroidJUnit4::class)
class AllocationEditTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    private var monthId = 0L
    private var itemsId = 0L
    private var variableId = 0L

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun seed() {
        monthId = repository.createMonth(2027, 2, salaryPiastres = 3_000_000L, payday = 25)
        itemsId = repository.createEnvelope("ظرف المرافق", kind = Envelope.KIND_ITEMS)
        variableId = repository.createEnvelope("ظرف الأكل", kind = Envelope.KIND_VARIABLE)
        val row = repository.getMonthEnvelopes(monthId).first { it.envelopeId == itemsId }
        repository.addEnvelopeItem(row.id, "كهرباء", 200_00L, isPaid = true)
        repository.addEnvelopeItem(row.id, "مياه", 100_00L)
    }

    @Test
    fun anItemsEnvelopeReadsItsItemsUntilHeSetsHisOwnAmount() = runBlocking {
        seed()
        val before = repository.getEnvelopeBalances(monthId).first { it.name == "ظرف المرافق" }
        assertEquals("من غير رقم مكتوب: مجموع البنود", 300_00L, before.allocatedPiastres)

        // بيزوّد فوق البنود: ٤٠٠ بدل ٣٠٠.
        repository.setEnvelopeAmountForLatestMonth(itemsId, 400_00L)

        val after = repository.getEnvelopeBalances(monthId).first { it.name == "ظرف المرافق" }
        assertEquals("المبلغ اللي كتبه هو المبلغ", 400_00L, after.allocatedPiastres)
        assertEquals("والمصروف زي ما هو", 200_00L, after.spentPiastres)
        assertEquals(
            "والمتبقي بيتحرك مع المبلغ",
            200_00L,
            after.allocatedPiastres - after.spentPiastres - after.adjustmentPiastres
        )
        // وشريط الظرف بيقرا نفس الرقم: ٢٠٠ من ٤٠٠.
        assertEquals(0.5f, after.spentPiastres.toFloat() / after.allocatedPiastres.toFloat(), 0.001f)
    }

    @Test
    fun aVariableEnvelopeTakesHisAmountToo() = runBlocking {
        seed()
        repository.setEnvelopeAmountForLatestMonth(variableId, 250_00L)
        val row = repository.getEnvelopeBalances(monthId).first { it.name == "ظرف الأكل" }
        assertEquals(250_00L, row.allocatedPiastres)
        assertEquals(
            250_00L,
            row.allocatedPiastres - row.spentPiastres - row.adjustmentPiastres
        )
    }

    @Test
    fun addingAnItemDoesNotMoveTheAmountOnItsOwn() = runBlocking {
        seed()
        repository.setEnvelopeAmountForLatestMonth(itemsId, 400_00L)
        val row = repository.getMonthEnvelopes(monthId).first { it.envelopeId == itemsId }

        repository.addEnvelopeItem(row.id, "غاز", 100_00L)

        val after = repository.getEnvelopeBalances(monthId).first { it.name == "ظرف المرافق" }
        assertEquals("المبلغ زي ما هو", 400_00L, after.allocatedPiastres)
        assertEquals("والبنود بقت ٤٠٠", 400_00L, after.itemTotalPiastres)
    }

    @Test
    fun aClosedMonthKeepsItsAmount() = runBlocking {
        seed()
        repository.setEnvelopeAmountForLatestMonth(itemsId, 400_00L)
        repository.closeMonth(monthId)

        repository.setEnvelopeAmountForLatestMonth(itemsId, 900_00L)

        assertEquals(
            400_00L,
            repository.getEnvelopeBalances(monthId).first { it.name == "ظرف المرافق" }.allocatedPiastres
        )
    }

    @Test
    fun changingTheAmountLeavesSpendingAndPaidItemsAlone() = runBlocking {
        seed()
        val row = repository.getMonthEnvelopes(monthId).first { it.envelopeId == itemsId }
        val detailBefore = requireNotNull(repository.getEnvelopeDetail(row.id))

        repository.setEnvelopeAmountForLatestMonth(itemsId, 500_00L)

        val detailAfter = requireNotNull(repository.getEnvelopeDetail(row.id))
        assertEquals(detailBefore.items.count { it.isPaid }, detailAfter.items.count { it.isPaid })
        assertEquals(
            detailBefore.items.filter { it.isPaid }.sumOf { it.amount },
            detailAfter.items.filter { it.isPaid }.sumOf { it.amount }
        )
        assertEquals(
            detailBefore.entries.size,
            detailAfter.entries.size
        )
        // والمصروف الكلي زي ما هو.
        assertEquals(
            repository.getMonthSummary(monthId).cashSpent,
            repository.getEnvelopeBalances(monthId).sumOf { it.spentPiastres } +
                repository.getOrphanEnvelopeSpend(monthId)
        )
    }
}
