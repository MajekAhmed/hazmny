package com.majek.hazmny.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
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
 * The snapshot the backup file is built from, taken from a real database: it has to hold
 * every row, including one he deleted, because a copy that quietly leaves rows out would
 * restore a different app than the one he had.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupSnapshotTest {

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
    fun theSnapshotHoldsEveryRowIncludingADeletedOne() = runBlocking {
        repository.createEnvelope("ظرف مصروف البيت", icon = "home", color = "blue")
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        val monthEnvelopeId = repository.getEnvelopeBalances(monthId).first().monthEnvelopeId

        repository.addEnvelopeEntry(monthEnvelopeId, "سوبر ماركت", 85_000L, LocalDate.of(2026, 11, 18))
        repository.addExtraExpense(monthId, "تصليح المصعد", 30_000L, LocalDate.of(2026, 11, 12))
        val itemId = repository.addEnvelopeItem(monthEnvelopeId, "بقالة", 120_000L)
        repository.setEnvelopeItemPaid(itemId, true)
        // He deleted a بند: the screens must stop drawing it, the backup must keep it.
        repository.softDeleteEnvelopeItem(itemId)

        val snapshot = repository.backupSnapshot()

        assertEquals(1, snapshot.months.size)
        assertEquals(1, snapshot.envelopeTemplates.size)
        assertEquals(1, snapshot.monthEnvelopes.size)
        assertEquals(1, snapshot.envelopeEntries.size)
        assertEquals(1, snapshot.extraExpenses.size)
        assertEquals(1, snapshot.envelopeItems.size)
        assertEquals(1, snapshot.incomeSources.size)          // the salary source createMonth records
        assertEquals(1, snapshot.monthIncome.size)

        assertEquals(800_000L, snapshot.months.single().salaryAmount)
        assertEquals(85_000L, snapshot.envelopeEntries.single().amount)
        assertEquals(30_000L, snapshot.extraExpenses.single().amount)
        assertTrue(snapshot.envelopeItems.single().isPaid)

        // And the file built from it says the same thing.
        val json = org.json.JSONObject(BackupDocument.build(snapshot))
        assertEquals(1, json.getJSONArray("months").length())
        assertEquals(
            85_000L,
            json.getJSONArray("months").getJSONObject(0)
                .getJSONArray("envelopes").getJSONObject(0)
                .getJSONArray("entries").getJSONObject(0).getLong("amount")
        )
    }
}
