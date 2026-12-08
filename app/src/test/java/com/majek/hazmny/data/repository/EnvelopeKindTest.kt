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
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The two kinds of envelope, and the one direction that could lose his data.
 *
 * ببنود envelopes hold fixed بنود; متغير ones hold spends he enters as they happen. Turning
 * a ببنود envelope variable while its بنود are still there is refused rather than resolved:
 * he clears them himself, and then the switch is one tap.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EnvelopeKindTest {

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
    fun aNewEnvelopeCanBeVariableFromTheStart() = runBlocking {
        val id = repository.createEnvelope("مصروف البيت", kind = Envelope.KIND_VARIABLE)

        assertEquals(Envelope.KIND_VARIABLE, repository.envelopeTemplate(id)?.kind)
    }

    @Test
    fun aVariableEnvelopeIsNeverGivenItems() = runBlocking {
        val id = repository.createEnvelope("مصروف البيت", kind = Envelope.KIND_VARIABLE)
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        val monthEnvelopeId = repository.getEnvelopeBalances(monthId)
            .first { it.templateId == id }.monthEnvelopeId

        // Nothing in the data layer stops a caller; the screen is what must not offer it,
        // and the detail it reads says which shape to draw.
        assertEquals(Envelope.KIND_VARIABLE, repository.getEnvelopeDetail(monthEnvelopeId)?.kind)
        assertTrue(repository.getEnvelopeDetail(monthEnvelopeId)!!.items.isEmpty())
    }

    @Test
    fun switchingToVariableWithItemsStillThereIsRefused() = runBlocking {
        val id = repository.createEnvelope("ظرف المرافق", kind = Envelope.KIND_ITEMS)
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        val monthEnvelopeId = repository.getEnvelopeBalances(monthId)
            .first { it.templateId == id }.monthEnvelopeId
        repository.addEnvelopeItem(monthEnvelopeId, "كهرباء", 100_000L)

        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setEnvelopeKind(id, Envelope.KIND_VARIABLE) }
        }
        assertTrue(error.message!!.isNotBlank())
        assertEquals(Envelope.KIND_ITEMS, repository.envelopeTemplate(id)?.kind)
    }

    @Test
    fun onceHeClearsTheItemsTheSwitchGoesThrough() = runBlocking {
        val id = repository.createEnvelope("ظرف المرافق", kind = Envelope.KIND_ITEMS)
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        val monthEnvelopeId = repository.getEnvelopeBalances(monthId)
            .first { it.templateId == id }.monthEnvelopeId
        val itemId = repository.addEnvelopeItem(monthEnvelopeId, "كهرباء", 100_000L)
        repository.softDeleteEnvelopeItem(itemId)

        repository.setEnvelopeKind(id, Envelope.KIND_VARIABLE)

        assertEquals(Envelope.KIND_VARIABLE, repository.envelopeTemplate(id)?.kind)
    }
}
