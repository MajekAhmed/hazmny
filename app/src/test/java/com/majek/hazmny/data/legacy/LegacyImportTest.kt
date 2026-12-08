package com.majek.hazmny.data.legacy

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The import write, on a real database and the synthetic 1.2 file.
 *
 * Three rules are what this is really testing: nothing of his is overwritten, running the
 * same backup twice cannot double his money, and a month he closed is reported rather than
 * changed.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LegacyImportTest {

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

    private fun plan(): LegacyImportPlan {
        val text = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("legacy/hazmny-backup-1.2.json")
        ).bufferedReader().use { it.readText() }
        return LegacyPlanner.plan(LegacyBackupReader.parse(text))
    }

    @Test
    fun hisOldMonthsArriveAsSpendsWithoutAnEnvelope() = runBlocking {
        val result = repository.importLegacy(plan())

        assertEquals(3, result.monthsCreated)
        assertEquals(3, result.monthsTouched)
        assertEquals(6, result.rowsWritten)
        assertEquals(0, result.rowsAlreadyImported)
        assertEquals(2, result.rowsUnreadable)
        assertEquals(106_075L, result.totalPiastres)

        // His periods, not calendar months: September, October, November 2026.
        assertEquals(3, database.monthDao().getAll().size)
        val october = database.monthDao().getByMonthYear(10, 2026)!!
        val octoberRows = database.extraExpenseDao().getByMonth(october.id)
        assertEquals(2, octoberRows.size)
        assertTrue(octoberRows.any { it.description == "أكل وشرب · سوبر ماركت" })
        assertEquals(38_550L, octoberRows.first { it.description.contains("سوبر ماركت") }.amount)

        // No salary was invented for a month that never had one.
        assertEquals(0L, october.salaryAmount)
        assertEquals(6, database.legacyImportDao().count())
    }

    @Test
    fun runningTheSameBackupTwiceDoesNotDoubleHisMoney() = runBlocking {
        repository.importLegacy(plan())
        val before = database.extraExpenseDao().getAllForBackup().sumOf { it.amount }

        val second = repository.importLegacy(plan())

        assertEquals(0, second.rowsWritten)
        assertEquals(6, second.rowsAlreadyImported)
        assertEquals(0L, second.totalPiastres)
        assertEquals(before, database.extraExpenseDao().getAllForBackup().sumOf { it.amount })
    }

    @Test
    fun aMonthHeAlreadyHasKeepsItsRowsAndGainsTheImportedOnes() = runBlocking {
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        database.extraExpenseDao().insert(
            ExtraExpense(
                monthId = monthId,
                description = "تصليح المصعد",
                amount = 30_000L,
                date = LocalDate.of(2026, 11, 20)
            )
        )

        val result = repository.importLegacy(plan())

        val month = database.monthDao().getById(monthId)!!
        assertEquals("the salary he entered is untouched", 800_000L, month.salaryAmount)
        val rows = database.extraExpenseDao().getByMonth(monthId)
        assertEquals(4, rows.size)   // his own row plus the three that belong to November
        assertTrue(rows.any { it.description == "تصليح المصعد" && it.amount == 30_000L })
        assertEquals(2, result.monthsCreated)
    }

    @Test
    fun aClosedMonthIsReportedRatherThanChanged() = runBlocking {
        val closed = database.monthDao().insert(
            Month(month = 10, year = 2026, salaryAmount = 750_000L, salaryDay = 25, isClosed = true)
        )

        val result = repository.importLegacy(plan())

        assertEquals(1, result.monthsClosed)
        assertEquals(2, result.rowsInClosedMonths)
        assertTrue(database.extraExpenseDao().getByMonth(closed).isEmpty())
        assertEquals(4, result.rowsWritten)
    }
}
