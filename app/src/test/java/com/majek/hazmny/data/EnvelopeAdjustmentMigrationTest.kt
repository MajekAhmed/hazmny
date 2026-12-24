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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الترقية ١٣→١٤ على ملف بشكل ١٣ بالحرف: عمود `is_adjustment` مش موجود، والصفوف موجودة.
 *
 * This is the path his own file takes when he installs the next build: the column is added
 * in place, every recorded expense keeps its amount and its date, and each one comes out as
 * a normal spend (not a تسوية). The real file from his phone still has to be opened once
 * before any APK ships; this test is what proves the migration itself is not the risk.
 */
@RunWith(AndroidJUnit4::class)
class EnvelopeAdjustmentMigrationTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val databaseName = "hazmny-migration-13-14.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = open()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    private fun open(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.allMigrations)
            .allowMainThreadQueries()
            .build()

    @Test
    fun aVersion13FileKeepsEveryExpenseAndGainsTheColumn() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 800_00L)
        repository.addEnvelopeEntry(row.id, "بقالة", 200_00L)

        // Rewind EnvelopeEntry to the exact shape v13 shipped: no is_adjustment column.
        val raw = database.openHelper.writableDatabase
        raw.execSQL("PRAGMA foreign_keys=OFF")
        raw.execSQL(
            "CREATE TABLE `EnvelopeEntry_v13` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`month_envelope_id` INTEGER NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`amount` INTEGER NOT NULL, " +
                "`date` INTEGER NOT NULL, " +
                "`payment_method` TEXT, " +
                "`created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, " +
                "`deleted_at` INTEGER, " +
                "FOREIGN KEY(`month_envelope_id`) REFERENCES `MonthEnvelope`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        raw.execSQL(
            "INSERT INTO `EnvelopeEntry_v13` " +
                "SELECT id, month_envelope_id, description, amount, date, payment_method, " +
                "created_at, updated_at, deleted_at FROM `EnvelopeEntry`"
        )
        raw.execSQL("DROP TABLE `EnvelopeEntry`")
        raw.execSQL("ALTER TABLE `EnvelopeEntry_v13` RENAME TO `EnvelopeEntry`")
        raw.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_EnvelopeEntry_month_envelope_id` " +
                "ON `EnvelopeEntry` (`month_envelope_id`)"
        )
        raw.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_EnvelopeEntry_date` " +
                "ON `EnvelopeEntry` (`date`)"
        )
        raw.execSQL("PRAGMA foreign_keys=ON")
        raw.execSQL("PRAGMA user_version = 13")
        database.close()

        // Open it again the way the release build does.
        database = open()
        repository = HazmnyRepository(database)

        val entries = repository.getEnvelopeEntries(row.id)
        assertEquals(1, entries.size)
        assertEquals("بقالة", entries.first().description)
        assertEquals(200_00L, entries.first().amount)
        assertFalse("مصروف قديم مابقاش تسوية", entries.first().isAdjustment)
        assertEquals(600_00L, repository.getEnvelopeRemaining(row.id, 800_00L))

        // والعمود الجديد شغال: تسوية بتتكتب وتتحسب.
        val adjustment = repository.reconcileEnvelope(row.id, realRemainingPiastres = 450_00L)
        assertNotNull(adjustment)
        assertEquals(450_00L, repository.getEnvelopeRemaining(row.id, 800_00L))
    }
}
