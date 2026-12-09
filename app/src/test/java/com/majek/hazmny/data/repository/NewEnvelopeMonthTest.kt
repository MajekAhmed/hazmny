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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * An envelope he adds after the month already exists.
 *
 * Every screen draws the month's rows, not the templates, so an envelope that never gets
 * a row is invisible everywhere. That is what he hit on 1.3.0: + created the template and
 * الأظرف still said «لا توجد أظرف لهذا الشهر». On a fresh install this is the only way in,
 * because إعداد الشهر can only offer the envelopes that already exist.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class NewEnvelopeMonthTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun anEnvelopeAddedAfterTheMonthExistsAppearsInIt() = runBlocking {
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        assertTrue(repository.getEnvelopeBalances(monthId).isEmpty())

        val id = repository.createEnvelope("مصاريف البيت", kind = Envelope.KIND_VARIABLE)

        val rows = repository.getEnvelopeBalances(monthId)
        assertEquals(1, rows.size)
        assertEquals(id, rows.single().templateId)
        assertEquals("مصاريف البيت", rows.single().name)
        // It arrives at zero, which every screen already draws as غير مفعّل.
        assertEquals(0L, rows.single().allocatedPiastres)
    }

    @Test
    fun theAmountHeTypesIsWhatTheMonthShows() = runBlocking {
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        val id = repository.createEnvelope("مصاريف البيت", kind = Envelope.KIND_VARIABLE)

        repository.setEnvelopeAmountForLatestMonth(id, 300_000L)

        assertEquals(300_000L, repository.getEnvelopeBalances(monthId).single().allocatedPiastres)
    }

    @Test
    fun aNewEnvelopeJoinsTheLatestMonthAndNoOther() = runBlocking {
        val november = repository.createMonth(2026, 11, salaryPiastres = 850_000L, payday = 25)
        val december = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)

        repository.createEnvelope("مصاريف البيت")

        // Past months are history: they do not gain an envelope he made today.
        assertTrue(repository.getEnvelopeBalances(november).isEmpty())
        assertEquals(1, repository.getEnvelopeBalances(december).size)
    }

    @Test
    fun aClosedMonthDoesNotGainTheEnvelope() = runBlocking {
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        repository.closeMonth(monthId)

        val id = repository.createEnvelope("مصاريف البيت")

        assertNotNull(repository.envelopeTemplate(id))
        assertTrue(repository.getEnvelopeBalances(monthId).isEmpty())
    }

    @Test
    fun aClosedMonthKeepsTheAmountItHas() = runBlocking {
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        val id = repository.createEnvelope("مصاريف البيت", kind = Envelope.KIND_VARIABLE)
        repository.setEnvelopeAmountForLatestMonth(id, 300_000L)
        repository.closeMonth(monthId)

        repository.setEnvelopeAmountForLatestMonth(id, 900_000L)

        assertEquals(300_000L, repository.getEnvelopeBalances(monthId).single().allocatedPiastres)
    }

    @Test
    fun anEnvelopeWithNoMonthYetIsStillCreated() = runBlocking {
        val id = repository.createEnvelope("مصاريف البيت")

        assertNotNull(repository.envelopeTemplate(id))
    }

    @Test
    fun restoringAStoppedEnvelopeBringsItBackIntoTheMonth() = runBlocking {
        // Stopped before this month existed, so the month opened without it.
        val id = repository.createEnvelope("ظرف العمارة")
        repository.deleteEnvelope(id)
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        assertTrue(repository.getEnvelopeBalances(monthId).isEmpty())

        repository.restoreEnvelope(id)

        assertEquals(1, repository.getEnvelopeBalances(monthId).size)
    }

    @Test
    fun anEnvelopeLeftBehindByTheOldBuildIsBroughtBackIntoTheMonth() = runBlocking {
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        // 1.3.0 wrote the template and never the row: this is the state his phone is in now.
        database.envelopeDao().insert(
            Envelope(name = "مصاريف البيت", kind = Envelope.KIND_VARIABLE, sortOrder = 1)
        )
        assertTrue(repository.getEnvelopeBalances(monthId).isEmpty())

        repository.joinMissingEnvelopesIntoLatestMonth()

        assertEquals("مصاريف البيت", repository.getEnvelopeBalances(monthId).single().name)
    }

    @Test
    fun theAmountAlsoRepairsAnEnvelopeThatWasLeftOutOfTheMonth() = runBlocking {
        val monthId = repository.createMonth(2026, 12, salaryPiastres = 850_000L, payday = 25)
        val id = database.envelopeDao().insert(
            Envelope(name = "مصاريف البيت", kind = Envelope.KIND_VARIABLE)
        )

        repository.setEnvelopeAmountForLatestMonth(id, 300_000L)

        assertEquals(300_000L, repository.getEnvelopeBalances(monthId).single().allocatedPiastres)
    }
}
