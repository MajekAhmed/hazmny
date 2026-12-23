package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.dashboard.MonthComparison
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The chain behind «أقل/أكتر من الشهر اللي فات»: the previous month is found, its spend is
 * summed the same way the المصروف figure is, and the percentage comes out of the two.
 *
 * The screen only draws the line when that chain answers, so this is what decides whether he
 * ever sees it.
 */
@RunWith(AndroidJUnit4::class)
class DashboardComparisonTest {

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
    fun thePreviousMonthIsFoundAndItsSpendIsTheSameFigureTheDashboardUses() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val january = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val januaryRow = repository.getMonthEnvelopes(january).first()
        repository.setEnvelopeAllocation(januaryRow.id, 500_00L)
        repository.addEnvelopeEntry(januaryRow.id, "بقالة", 500_00L)

        val february = repository.createMonth(2027, 2, salaryPiastres = 1_000_000L, payday = 25)

        val previous = repository.getPreviousMonth(february)
        assertNotNull("لازم يلاقي يناير", previous)
        assertEquals(january, previous!!.id)
        assertEquals(500_00L, repository.getMonthSpentTotal(january))

        // الشهر الجديد لسه مفيش فيه صرف: الفرق كله، فالخط بيقول «أقل ١٠٠٪».
        val newMonthSpent = repository.getMonthSpentTotal(february)
        assertEquals(0L, newMonthSpent)
        assertEquals(-100, MonthComparison.percentChange(newMonthSpent, 500_00L))
    }

    @Test
    fun theFirstMonthHasNothingToCompareWith() = runBlocking {
        val first = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        assertNull(repository.getPreviousMonth(first))
    }
}
