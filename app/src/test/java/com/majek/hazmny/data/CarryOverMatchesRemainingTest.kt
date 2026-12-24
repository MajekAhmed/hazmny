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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * المترحّل للشهر الجديد = نفس الرقم اللي الظرف بيعرضه «متبقي»، بالحرف، في الحالتين:
 * تسوية زوّدت المتبقي، وتسوية قلّلته.
 *
 * This runs on real rows through the same repository calls the month setup makes, so it
 * proves the wiring and not only the formula: if the spending query ever starts counting
 * تسوية rows again, or the adjustments query stops being passed, this test fails.
 */
@RunWith(AndroidJUnit4::class)
class CarryOverMatchesRemainingTest {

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

    private suspend fun carryFor(monthId: Long, monthEnvelopeId: Long, allocation: Long): Long {
        val spent = repository.getEnvelopeSpentTotals(monthId)
        val adjustments = repository.getEnvelopeAdjustmentTotals(monthId)
        val templateId = repository.getMonthEnvelopes(monthId)
            .first { it.id == monthEnvelopeId }
            .envelopeId
        return CarryOver.allocation(
            previousAllocationPiastres = allocation,
            previousSpentPiastres = spent[templateId] ?: 0L,
            previousAdjustmentPiastres = adjustments[templateId] ?: 0L,
            enabled = true
        )
    }

    @Test
    fun findingMoreThanRecordedCarriesTheRemainingHeSees() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 1_000_00L)
        repository.addEnvelopeEntry(row.id, "بقالة", 200_00L)
        // التطبيق فاكر ٨٠٠، ولقى في الظرف ٩٠٠: المتبقي بيزيد ١٠٠.
        repository.reconcileEnvelope(row.id, realRemainingPiastres = 900_00L)

        val remaining = repository.getEnvelopeRemaining(row.id, 1_000_00L)
        assertEquals("الظرف بيعرض ٩٠٠", 900_00L, remaining)
        assertEquals(
            "المترحّل = المخصص + المتبقي اللي على الشاشة",
            1_900_00L,
            carryFor(monthId, row.id, 1_000_00L)
        )
    }

    @Test
    fun findingLessThanRecordedCarriesTheRemainingHeSees() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 1_000_00L)
        repository.addEnvelopeEntry(row.id, "بقالة", 200_00L)
        // التطبيق فاكر ٨٠٠، ولقى ٥٠٠: المتبقي بيقل ٣٠٠.
        repository.reconcileEnvelope(row.id, realRemainingPiastres = 500_00L)

        val remaining = repository.getEnvelopeRemaining(row.id, 1_000_00L)
        assertEquals("الظرف بيعرض ٥٠٠", 500_00L, remaining)
        assertEquals(
            "المترحّل = المخصص + المتبقي اللي على الشاشة",
            1_500_00L,
            carryFor(monthId, row.id, 1_000_00L)
        )
    }

    @Test
    fun anOverspentEnvelopeStillStopsAtZeroWithAdjustments() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 100_00L)
        repository.addEnvelopeEntry(row.id, "بقالة", 400_00L)

        val remaining = repository.getEnvelopeRemaining(row.id, 100_00L)
        assertEquals(-300_00L, remaining)
        assertEquals(0L, carryFor(monthId, row.id, 100_00L))
    }
}
