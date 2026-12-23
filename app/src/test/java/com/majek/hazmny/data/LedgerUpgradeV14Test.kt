package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.onboarding.OnboardingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * The v13 → v14 upgrade, proved on a ledger shaped like his restored history.
 *
 * v13 stored a month as (month, year) and showed that as its name. v14 changes what a month
 * *means*: it starts on the payday and it is named after the month it is spent in. That is a
 * change to how existing rows are read, so the thing to prove is that nothing he already has
 * moves: no renamed month, no entry that changes month, no total that shifts.
 *
 * Every test below runs the release code paths: the real [AppDatabase] and its real migrations,
 * the real [HazmnyRepository], the real [PaydayCalendar], and the real title formatter the
 * screens use. Nothing here re-implements the rule it is checking.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LedgerUpgradeV14Test {

    private val databaseName = "ledger-upgrade-v14-test"
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    private val arabic = Locale("ar", "EG")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = openWithMigrations()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    /** The wizard and the repository hop to other threads, so wait for them instead of racing. */
    private fun await(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(20)
        }
        throw AssertionError("timed out waiting for $what")
    }

    private fun openWithMigrations(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9,
                AppDatabase.MIGRATION_9_10,
                AppDatabase.MIGRATION_10_11,
                AppDatabase.MIGRATION_11_12
            )
            .build()

    /**
     * A month exactly as v13 left it: no label columns, name taken from the stored month.
     * Inserted through the DAO with the labels null, which is the shape the migration sees.
     */
    private fun insertV13Month(
        month: Int,
        year: Int,
        salary: Long,
        payday: Int,
        closed: Boolean
    ): Long = runBlocking(Dispatchers.IO) {
        database.monthDao().insert(
            Month(
                month = month,
                year = year,
                salaryAmount = salary,
                salaryDay = payday,
                isClosed = closed,
                labelMonth = null,
                labelYear = null
            )
        )
    }

    // ---------------------------------------------------------------------------------------
    // 1. The migration itself: the release path opens a v9 file and every existing month keeps
    //    the exact title it already had.
    // ---------------------------------------------------------------------------------------

    @Test
    fun theV9ToV10MigrationFreezesTheTitleEveryExistingMonthAlreadyHad() {
        val november = insertV13Month(month = 11, year = 2025, salary = 900_000L, payday = 21, closed = true)
        val december = insertV13Month(month = 12, year = 2025, salary = 950_000L, payday = 21, closed = true)
        val january = insertV13Month(month = 1, year = 2026, salary = 1_000_000L, payday = 21, closed = false)

        // Rewind the file to the shape and version v13 shipped, keeping its rows: the v9 table
        // had no label columns, so it is rebuilt with the v9 columns and its index.
        val raw = database.openHelper.writableDatabase
        raw.execSQL("PRAGMA foreign_keys=OFF")
        raw.execSQL(
            "CREATE TABLE `Month_v9` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`month` INTEGER NOT NULL, `year` INTEGER NOT NULL, " +
                "`salary_amount` INTEGER NOT NULL, `salary_day` INTEGER NOT NULL, " +
                "`is_closed` INTEGER NOT NULL, " +
                "`created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL)"
        )
        raw.execSQL(
            "INSERT INTO `Month_v9` (id, month, year, salary_amount, salary_day, is_closed, created_at, updated_at) " +
                "SELECT id, month, year, salary_amount, salary_day, is_closed, created_at, updated_at FROM `Month`"
        )
        raw.execSQL("DROP TABLE `Month`")
        raw.execSQL("ALTER TABLE `Month_v9` RENAME TO `Month`")
        raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_Month_month_year` ON `Month` (`month`, `year`)")
        raw.execSQL("PRAGMA foreign_keys=ON")
        raw.version = 9
        database.close()

        // Open it again the way the release build does: real migration, no destructive fallback.
        database = openWithMigrations()
        val months = runBlocking(Dispatchers.IO) { database.monthDao().getAll() }
        assertEquals(3, months.size)

        val byId = months.associateBy { it.id }
        assertEquals(YearMonth.of(2025, 11), YearMonth.of(byId.getValue(november).displayYear, byId.getValue(november).displayMonth))
        assertEquals(YearMonth.of(2025, 12), YearMonth.of(byId.getValue(december).displayYear, byId.getValue(december).displayMonth))
        assertEquals(YearMonth.of(2026, 1), YearMonth.of(byId.getValue(january).displayYear, byId.getValue(january).displayMonth))

        // And the titles on screen are the ones he has been reading, not the spent-in month.
        assertEquals("نوفمبر 2025", formatMonthYear(byId.getValue(november).displayMonth, byId.getValue(november).displayYear, arabic))
        assertEquals("ديسمبر 2025", formatMonthYear(byId.getValue(december).displayMonth, byId.getValue(december).displayYear, arabic))
    }

    // ---------------------------------------------------------------------------------------
    // 2. A closed month keeps its title, its entries and its totals.
    // ---------------------------------------------------------------------------------------

    @Test
    fun aClosedMonthKeepsItsTitleItsEntriesAndItsTotals() {
        val monthId = insertV13Month(month = 11, year = 2025, salary = 1_000_000L, payday = 21, closed = true)
        val (envelopeId, monthEnvelopeId) = runBlocking(Dispatchers.IO) {
            val envelopeId = database.envelopeDao().insert(Envelope(name = "بيت"))
            val monthEnvelopeId = database.monthEnvelopeDao().insert(
                MonthEnvelope(monthId = monthId, envelopeId = envelopeId, allocatedAmount = 400_000L)
            )
            database.envelopeEntryDao().insert(
                EnvelopeEntry(
                    monthEnvelopeId = monthEnvelopeId,
                    description = "بقالة",
                    amount = 120_000L,
                    date = LocalDate.of(2025, 11, 5)
                )
            )
            database.envelopeEntryDao().insert(
                EnvelopeEntry(
                    monthEnvelopeId = monthEnvelopeId,
                    description = "كهربا",
                    amount = 80_000L,
                    date = LocalDate.of(2025, 11, 19)
                )
            )
            envelopeId to monthEnvelopeId
        }
        assertNotEquals(0L, envelopeId)

        val month = runBlocking(Dispatchers.IO) { database.monthDao().getById(monthId) }!!
        val summary = runBlocking(Dispatchers.IO) { repository.getMonthSummary(monthId) }
        val entries = runBlocking(Dispatchers.IO) { repository.getEnvelopeEntries(monthEnvelopeId) }

        // Title: the month he closed, under the name he closed it with.
        assertEquals("نوفمبر 2025", formatMonthYear(month.displayMonth, month.displayYear, arabic))
        assertTrue(month.isClosed)

        // Membership: both entries still belong to this month, and nothing else.
        assertEquals(2, entries.size)
        assertEquals(200_000L, entries.sumOf { it.amount })
        assertEquals(setOf("بقالة", "كهربا"), entries.map { it.description }.toSet())

        // Totals: the allocation and the spend are exactly what was written.
        assertEquals(400_000L, summary.cashAllocated)
        assertEquals(200_000L, summary.cashSpent)
        // The envelope's own remainder is allocation minus what went out of it.
        assertEquals(
            200_000L,
            runBlocking(Dispatchers.IO) { repository.getEnvelopeRemaining(monthEnvelopeId, 400_000L) }
        )
        // And the month's unallocated money is unchanged by the payday rule.
        assertEquals(600_000L, summary.remaining)
    }

    // ---------------------------------------------------------------------------------------
    // 3. An expense near a payday lands in exactly one month, never two and never zero.
    // ---------------------------------------------------------------------------------------

    @Test
    fun everyDateOfAYearFallsInExactlyOneMonth() {
        for (payday in (1..31).toList()) {
            var day = LocalDate.of(2026, 1, 1)
            val last = LocalDate.of(2026, 12, 31)
            while (!day.isAfter(last)) {
                var matches = 0
                var cursor = YearMonth.of(2025, 12)
                while (cursor.year < 2027) {
                    if (PaydayCalendar.isRunning(day, cursor.year, cursor.monthValue, payday)) matches++
                    cursor = cursor.plusMonths(1)
                }
                assertEquals("payday $payday, $day", 1, matches)
                day = day.plusDays(1)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // 4. The owner's answer: a payday on 25 December opens يناير.
    // ---------------------------------------------------------------------------------------

    @Test
    fun aPaydayOn25DecemberIsCalledJanuary() {
        val label = PaydayCalendar.labelOf(2026, 12, payday = 25)
        assertEquals(YearMonth.of(2027, 1), label)
        assertEquals("يناير 2027", formatMonthYear(label.monthValue, label.year, arabic))

        // And the label points back at the window it names: 25 Dec → 24 Jan.
        val start = PaydayCalendar.startOfLabel(label.year, label.monthValue, payday = 25)
        assertEquals(LocalDate.of(2026, 12, 25), start)
        assertEquals(LocalDate.of(2027, 1, 24), PaydayCalendar.startOfNext(start.year, start.monthValue, 25).minusDays(1))
    }

    // ---------------------------------------------------------------------------------------
    // 5. Payday 31 in a short month, and payday 1: no gaps, no overlaps, nothing empty.
    // ---------------------------------------------------------------------------------------

    @Test
    fun consecutiveMonthsLeaveNoGapAndNoOverlap() {
        for (payday in (1..31).toList()) {
            var cursor = YearMonth.of(2025, 1)
            repeat(36) {
                val start = PaydayCalendar.startOf(cursor.year, cursor.monthValue, payday)
                val nextStart = PaydayCalendar.startOfNext(cursor.year, cursor.monthValue, payday)
                val next = cursor.plusMonths(1)
                val followingStart = PaydayCalendar.startOf(next.year, next.monthValue, payday)

                // The next month starts exactly where this one ends: no gap, no overlap.
                assertEquals("payday $payday, $cursor", nextStart, followingStart)
                // And the month is never empty.
                assertTrue("payday $payday, $cursor is empty", start.isBefore(nextStart))
                cursor = next
            }
        }

        // A day a short month does not have lands on its last day instead of overflowing.
        assertEquals(LocalDate.of(2026, 4, 30), PaydayCalendar.startOf(2026, 4, payday = 31))
        assertEquals(LocalDate.of(2026, 2, 28), PaydayCalendar.startOf(2026, 2, payday = 31))
        assertEquals(LocalDate.of(2026, 3, 1), PaydayCalendar.startOf(2026, 3, payday = 1))
        // Payday 1 is the plain calendar month.
        assertEquals(LocalDate.of(2026, 3, 1), PaydayCalendar.startOf(2026, 3, payday = 1))
        assertEquals(LocalDate.of(2026, 4, 1), PaydayCalendar.startOfNext(2026, 3, payday = 1))
    }

    // ---------------------------------------------------------------------------------------
    // 6. An existing ledger is never treated as a first run, and skipping the wizard changes
    //    nothing that already exists.
    // ---------------------------------------------------------------------------------------

    @Test
    fun anExistingLedgerIsNotSentToTheWizardAndSkippingChangesNothing() {
        val monthId = insertV13Month(month = 12, year = 2025, salary = 1_000_000L, payday = 21, closed = false)
        val monthEnvelopeId = runBlocking(Dispatchers.IO) {
            val envelopeId = database.envelopeDao().insert(Envelope(name = "بيت"))
            val id = database.monthEnvelopeDao().insert(
                MonthEnvelope(monthId = monthId, envelopeId = envelopeId, allocatedAmount = 400_000L)
            )
            database.envelopeEntryDao().insert(
                EnvelopeEntry(
                    monthEnvelopeId = id,
                    description = "بقالة",
                    amount = 120_000L,
                    date = LocalDate.of(2025, 12, 5)
                )
            )
            id
        }

        val before = snapshotOf(monthId, monthEnvelopeId)

        // The dashboard opens on his ledger, not on a first run: there is a month to show.
        assertNotNull(runBlocking(Dispatchers.IO) { repository.getLatestMonth() })

        // And the wizard opens filled from that ledger rather than empty.
        val viewModel = OnboardingViewModel(repository)
        viewModel.load(1)
        await("the wizard to read his ledger") { viewModel.state.value.salaryText.isNotEmpty() }
        assertEquals("10,000", viewModel.state.value.salaryText)
        assertEquals(21, viewModel.state.value.payday)

        // «تخطي الخطوة» four times, then «تخطي الكل»: the whole wizard walked past.
        repeat(4) { viewModel.skipStep() }
        assertTrue(viewModel.state.value.finished)
        assertEquals(before, snapshotOf(monthId, monthEnvelopeId))

        viewModel.skipAll()
        await("the skip to finish") { !viewModel.state.value.isSaving }
        assertEquals(before, snapshotOf(monthId, monthEnvelopeId))

        // The ledger is still the same month, the same allocation and the same entry.
        val month = runBlocking(Dispatchers.IO) { database.monthDao().getById(monthId) }!!
        assertEquals(1_000_000L, month.salaryAmount)
        assertEquals(21, month.salaryDay)
        assertFalse(month.isClosed)
        val entries = runBlocking(Dispatchers.IO) { repository.getEnvelopeEntries(monthEnvelopeId) }
        assertEquals(1, entries.size)
        assertEquals(120_000L, entries.first().amount)
    }

    // ---------------------------------------------------------------------------------------
    // 7. «اقترح توزيع» is a suggestion until it is saved.
    // ---------------------------------------------------------------------------------------

    @Test
    fun suggestSplitDoesNotWriteAnyAllocation() {
        val monthId = insertV13Month(month = 12, year = 2025, salary = 1_000_000L, payday = 21, closed = false)
        runBlocking(Dispatchers.IO) {
            listOf("بيت" to 400_000L, "أكل" to 150_000L, "مواصلات" to 50_000L).forEach { (name, amount) ->
                val envelopeId = database.envelopeDao().insert(Envelope(name = name))
                database.monthEnvelopeDao().insert(
                    MonthEnvelope(monthId = monthId, envelopeId = envelopeId, allocatedAmount = amount)
                )
            }
        }

        val allocationsBefore = runBlocking(Dispatchers.IO) {
            database.monthEnvelopeDao().getByMonth(monthId).associate { it.envelopeId to it.allocatedAmount }
        }
        assertEquals(listOf(400_000L, 150_000L, 50_000L), allocationsBefore.values.toList())

        val viewModel = OnboardingViewModel(repository)
        viewModel.load(2)
        await("the wizard to read the envelopes") { viewModel.state.value.envelopes.isNotEmpty() }
        viewModel.onSalaryChange("10,000")
        viewModel.suggestSplit()

        // The suggestion is in the form, and the database still holds the allocations he set.
        assertTrue(viewModel.state.value.allocatedPiastres > 0L)
        val allocationsAfter = runBlocking(Dispatchers.IO) {
            database.monthEnvelopeDao().getByMonth(monthId).associate { it.envelopeId to it.allocatedAmount }
        }
        assertEquals(allocationsBefore, allocationsAfter)
    }

    /**
     * The rows that existed before the wizard ran: that month, its allocations and its entries.
     * A skip is allowed to open today's month, because that is what the wizard is for; it is not
     * allowed to change a single thing that was already there.
     */
    private fun snapshotOf(monthId: Long, monthEnvelopeId: Long): String = runBlocking(Dispatchers.IO) {
        val month = database.monthDao().getById(monthId)!!
        val allocations = database.monthEnvelopeDao().getByMonth(monthId)
            .sortedBy { it.id }
            .joinToString("|") { "${it.id},${it.envelopeId},${it.allocatedAmount}" }
        val entries = database.envelopeEntryDao().getAllForBackup()
            .filter { it.monthEnvelopeId == monthEnvelopeId }
            .sortedBy { it.id }
            .joinToString("|") { "${it.id},${it.description},${it.amount},${it.date}" }
        "${month.id},${month.month},${month.year},${month.salaryAmount},${month.salaryDay},${month.isClosed}" +
            "#$allocations#$entries"
    }
}
