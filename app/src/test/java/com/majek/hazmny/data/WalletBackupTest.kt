package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.backup.DatabaseBackup
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.HAZMNY_SCHEMA_VERSION
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * الباك أب في الاتجاهين مع مخطط ١٥:
 * - ملف من ١٣ وملف من ١٤ يترجعوا على ١٥ من غير فقد.
 * - ملف من إصدار أحدث من التطبيق بيترفض (نفس الحارس اللي ١.٦.٠ بيستخدمه لملف ١٥).
 */
@RunWith(AndroidJUnit4::class)
class WalletBackupTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val sourceName = "hazmny-wallet-backup-source.db"
    private val targetName = "hazmny-wallet-backup-target.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(sourceName)
        context.deleteDatabase(targetName)
        database = open(sourceName)
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(sourceName)
        context.deleteDatabase(targetName)
    }

    private fun open(name: String): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*AppDatabase.allMigrations)
            .allowMainThreadQueries()
            .build()

    private suspend fun seed() {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 500_000L)
        repository.addEnvelopeEntry(row.id, "بقالة", 120_000L, LocalDate.of(2027, 2, 3), "cash")
        repository.addExtraExpense(monthId, "هدية", 35_000L, LocalDate.of(2027, 2, 4), "card")
    }

    private fun rewindTo(version: Int) {
        val raw = database.openHelper.writableDatabase
        if (version <= 14) {
            raw.execSQL("DROP TABLE IF EXISTS `WalletTransfer`")
            raw.execSQL("DROP TABLE IF EXISTS `WalletOpening`")
        }
        if (version <= 13) {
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
            raw.execSQL("PRAGMA foreign_keys=ON")
        }
        raw.execSQL("PRAGMA user_version = $version")
    }

    private fun restoreIntoFresh(json: String): DatabaseBackup.Report {
        val target = open(targetName)
        return try {
            DatabaseBackup.restore(target.openHelper.writableDatabase, json)
        } finally {
            target.close()
        }
    }

    @Test
    fun aVersion14BackupRestoresOntoTheCurrentSchema() = runBlocking {
        seed()
        rewindTo(14)
        val json = DatabaseBackup.export(database.openHelper.writableDatabase, "1.7.0", "2027-02-05T10:00:00")
        database.close()

        val report = restoreIntoFresh(json)
        assertEquals(14, report.fromVersion)
        assertEquals(HAZMNY_SCHEMA_VERSION, report.toVersion)
        assertTrue(report.skippedTables.isEmpty())
        assertTrue("كل جدول رجع بصفوفه", report.rowCounts.getValue("EnvelopeEntry") == 1)
        assertEquals(1, report.rowCounts.getValue("ExtraExpense"))
        assertEquals(1, report.rowCounts.getValue("Month"))
    }

    @Test
    fun aVersion13BackupRestoresOntoTheCurrentSchema() = runBlocking {
        seed()
        rewindTo(13)
        val json = DatabaseBackup.export(database.openHelper.writableDatabase, "1.6.0", "2027-02-05T10:00:00")
        database.close()

        val report = restoreIntoFresh(json)
        assertEquals(13, report.fromVersion)
        assertEquals(HAZMNY_SCHEMA_VERSION, report.toVersion)
        assertTrue(report.skippedTables.isEmpty())
        assertEquals(1, report.rowCounts.getValue("EnvelopeEntry"))
    }

    @Test
    fun aBackupFromANewerAppIsRefused() = runBlocking {
        seed()
        val json = DatabaseBackup.export(database.openHelper.writableDatabase, "1.8.0", "2027-02-05T10:00:00")
        database.close()

        // ملف من إصدار أحدث من التطبيق: نفس الحارس اللي ١.٦.٠ بيستخدمه مع ملف ١٥.
        val newer = JSONObject(json).put("schemaVersion", HAZMNY_SCHEMA_VERSION + 1).toString()
        try {
            restoreIntoFresh(newer)
            fail("الاسترجاع كان لازم يترفض")
        } catch (expected: IllegalArgumentException) {
            assertTrue(
                "الرسالة بتقول إن الملف أحدث",
                expected.message.orEmpty().contains("أحدث")
            )
        }
    }
}
