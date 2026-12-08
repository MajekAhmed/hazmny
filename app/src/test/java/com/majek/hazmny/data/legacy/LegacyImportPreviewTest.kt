package com.majek.hazmny.data.legacy

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The dry run: what the import would do, worked out before it writes anything.
 *
 * The point of the dry run is the month he already has. If adding his old rows would make a
 * month show a different total than the one he has already seen there, the preview has to say
 * so - and a closed month is never one of those, because the import leaves it alone.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LegacyImportPreviewTest {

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
    fun aFreshAppSeesEveryMonthAsNewAndNothingToChange() = runBlocking {
        val preview = repository.previewLegacyImport(plan())

        assertEquals(preview.months.size, preview.newMonths)
        assertTrue(preview.months.none { it.exists })
        assertTrue(preview.months.all { it.existingSpendPiastres == 0L })
        assertTrue(preview.monthsThatChange.isEmpty())
        assertTrue(preview.rowsToAdd > 0)
    }

    @Test
    fun aMonthHeAlreadyHasIsReportedWithTheTotalItWouldThenShow() = runBlocking {
        val plan = plan()
        val first = plan.months.first()
        val monthId = repository.createMonth(
            year = first.year,
            month = first.month,
            salaryPiastres = 1_000_000L,
            payday = 25,
            copyFromPrevious = false
        )
        repository.addExtraExpense(monthId, "قهوة", 5_000L, LocalDate.of(first.year, first.month, 3))

        val preview = repository.previewLegacyImport(plan)
        val month = preview.months.first { it.year == first.year && it.month == first.month }

        assertTrue(month.exists)
        assertEquals(5_000L, month.existingSpendPiastres)
        assertTrue(month.rowsToAdd > 0)
        assertEquals(month.existingSpendPiastres + month.addedPiastres, month.spendAfterPiastres)
        assertTrue(month.changesSeenNumbers)
        assertEquals(1, preview.monthsThatChange.size)
    }

    @Test
    fun runningTheSameBackupTwicePreviewsNothingToAdd() = runBlocking {
        val plan = plan()
        repository.importLegacy(plan)

        val preview = repository.previewLegacyImport(plan)

        assertEquals(0, preview.rowsToAdd)
        assertEquals(plan.importedRows, preview.rowsAlreadyImported)
        assertTrue(preview.monthsThatChange.isEmpty())
    }

    @Test
    fun aClosedMonthIsReportedAndNeverCountedAsChanged() = runBlocking {
        val plan = plan()
        val first = plan.months.first()
        val monthId = repository.createMonth(
            year = first.year,
            month = first.month,
            salaryPiastres = 1_000_000L,
            payday = 25,
            copyFromPrevious = false
        )
        repository.closeMonth(monthId)

        val preview = repository.previewLegacyImport(plan)
        val month = preview.months.first { it.year == first.year && it.month == first.month }

        assertTrue(month.isClosed)
        assertFalse(month.changesSeenNumbers)
        assertEquals(1, preview.closedMonths.size)
        assertTrue(preview.monthsThatChange.isEmpty())
    }
}
