package com.majek.hazmny.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The dashboard's ring asks for spending across a run of months. This seeds two real
 * months in a real database and checks the query adds them up the way the ring assumes,
 * rather than trusting the still's preview numbers.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EnvelopePeriodSpendTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun spendingAddsUpAcrossTheWindowAndNotBefore() = runBlocking {
        val home = db.envelopeDao().insert(Envelope(name = "مصروف البيت"))
        val alia = db.envelopeDao().insert(Envelope(name = "التعليم"))

        val october = db.monthDao().insert(
            Month(month = 10, year = 2026, salaryAmount = 0L, salaryDay = 25)
        )
        val november = db.monthDao().insert(
            Month(month = 11, year = 2026, salaryAmount = 0L, salaryDay = 25)
        )

        val homeOctober = db.monthEnvelopeDao().insert(
            MonthEnvelope(monthId = october, envelopeId = home)
        )
        val homeNovember = db.monthEnvelopeDao().insert(
            MonthEnvelope(monthId = november, envelopeId = home)
        )
        val aliaNovember = db.monthEnvelopeDao().insert(
            MonthEnvelope(monthId = november, envelopeId = alia)
        )

        db.envelopeEntryDao().insert(entry(homeOctober, 50_000L, LocalDate.of(2026, 10, 4)))
        db.envelopeEntryDao().insert(entry(homeNovember, 30_000L, LocalDate.of(2026, 11, 6)))
        db.envelopeEntryDao().insert(entry(aliaNovember, 20_000L, LocalDate.of(2026, 11, 9)))

        // Three months back from November: October is inside the window, so the two
        // months add up per envelope.
        val threeMonths = repository.getEnvelopeSpendOverMonths(november, 3)
            .associate { it.name to it.spent }
        assertEquals(80_000L, threeMonths["مصروف البيت"])
        assertEquals(20_000L, threeMonths["التعليم"])

        // The month alone: only November's rows, and the same envelope still appears once.
        val oneMonth = repository.getEnvelopeSpendOverMonths(november, 1)
            .associate { it.name to it.spent }
        assertEquals(30_000L, oneMonth["مصروف البيت"])
        assertEquals(20_000L, oneMonth["التعليم"])

        // A window that starts after October must not reach back into it.
        val sixMonths = repository.getEnvelopeSpendOverMonths(november, 6)
            .associate { it.name to it.spent }
        assertEquals(80_000L, sixMonths["مصروف البيت"])
    }

    private fun entry(monthEnvelopeId: Long, amount: Long, date: LocalDate) = EnvelopeEntry(
        monthEnvelopeId = monthEnvelopeId,
        description = "test",
        amount = amount,
        date = date
    )
}
