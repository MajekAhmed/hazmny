package com.majek.hazmny.startup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.backup.DatabaseBackup
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The backup is only worth having if it comes back. Seed a month, take a copy, wipe
 * everything, put the copy back, and the month must be there with its money intact.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [31])
class BackupTest {

    private fun freshDatabase(context: Context): AppDatabase {
        AppDatabase.destroyInstance()
        HazmnyRepository.destroyInstance()
        context.getDatabasePath("hazmny_database").delete()
        return AppDatabase.getDatabase(context)
    }

    @Test
    fun aBackupRestoresEverythingItTook() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = freshDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            repository.seedDemoDataIfEmpty()

            val db = database.openHelper.writableDatabase
            val json = DatabaseBackup.export(
                db,
                appVersion = "1.1.4",
                createdAt = "2026-12-08T07:00:00"
            )
            // What the backup itself says it holds: the counts the restore has to reproduce.
            val carried = counts(json)
            assertTrue("the backup must carry the seeded envelopes", carried["Envelope"]!! > 0)
            assertTrue("and the month", carried["Month"]!! > 0)

            database.clearAllTables()
            assertTrue("the wipe must really empty it", countRows(db, "Envelope") == 0L)

            DatabaseBackup.restore(db, json)

            carried.forEach { (table, expected) ->
                assertEquals("every row of $table must come back", expected, countRows(db, table))
            }
            assertTrue("the month's salary must survive", repository.getLatestMonth()?.salaryAmount ?: 0L > 0L)
        }
    }

    @Test
    fun aBackupFromAnOlderSchemaComesForward() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = freshDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            repository.seedDemoDataIfEmpty()
            val db = database.openHelper.writableDatabase
            val json = DatabaseBackup.export(db, appVersion = "1.1.4", createdAt = "2026-12-08T07:00:00")
            val carried = counts(json)

            // An older file: a lower schema version, and a table this build no longer has.
            val older = JSONObject(json)
                .put("schemaVersion", 4)
                .put(
                    "tables",
                    JSONObject(json).getJSONObject("tables").put(
                        "OldLedger",
                        org.json.JSONArray().put(JSONObject().put("id", 1).put("note", "من النسخة القديمة"))
                    )
                )
                .toString()

            database.clearAllTables()
            val report = DatabaseBackup.restore(db, older)

            assertEquals("the file's version must be reported", 4, report.fromVersion)
            assertEquals("and the database's", db.version, report.toVersion)
            assertTrue("the restore must say it migrated", report.migrated)
            assertEquals("a table this build lacks is skipped, not fatal", listOf("OldLedger"), report.skippedTables)
            carried.forEach { (table, expected) ->
                assertEquals("every row of $table must still come back", expected, countRows(db, table))
            }
            assertTrue("the month's salary must survive", repository.getLatestMonth()?.salaryAmount ?: 0L > 0L)
        }
    }

    @Test
    fun aBackupFromANewerSchemaIsRefused() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = freshDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            repository.seedDemoDataIfEmpty()
            val db = database.openHelper.writableDatabase
            val json = DatabaseBackup.export(db, appVersion = "1.1.4", createdAt = "2026-12-08T07:00:00")
            val newer = JSONObject(json).put("schemaVersion", db.version + 1).toString()

            var refused = false
            try {
                DatabaseBackup.restore(db, newer)
            } catch (error: IllegalArgumentException) {
                refused = true
            }
            assertTrue("a backup from a newer app must be refused", refused)
            assertTrue("and the data must still be there", snapshot(repository)["envelopes"]!! > 0)
        }
    }

    @Test
    fun aRowMissingARequiredColumnIsRefusedAndChangesNothing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = freshDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            repository.seedDemoDataIfEmpty()
            val db = database.openHelper.writableDatabase
            val json = DatabaseBackup.export(db, appVersion = "1.1.4", createdAt = "2026-12-08T07:00:00")
            val before = snapshot(repository)

            // A row that lost a column the current table requires and gives no default for.
            val root = JSONObject(json)
            root.getJSONObject("tables").getJSONArray("Envelope").getJSONObject(0).remove("created_at")
            val damaged = root.put("schemaVersion", 4).toString()

            var refused = false
            var message = ""
            try {
                DatabaseBackup.restore(db, damaged)
            } catch (error: IllegalArgumentException) {
                refused = true
                message = error.message.orEmpty()
            }
            assertTrue("a row missing a required column must be refused", refused)
            assertTrue("and the reason must name it: $message", message.contains("Envelope.created_at"))
            assertEquals("nothing may be half-applied", before, snapshot(repository))
            assertEquals("and every row must still be there", before["envelopes"], countRows(db, "Envelope"))
        }
    }

    private fun counts(json: String): Map<String, Long> {
        val tables = JSONObject(json).getJSONObject("tables")
        val result = mutableMapOf<String, Long>()
        val iterator = tables.keys()
        while (iterator.hasNext()) {
            val table = iterator.next()
            result[table] = tables.getJSONArray(table).length().toLong()
        }
        return result
    }

    private fun countRows(db: androidx.sqlite.db.SupportSQLiteDatabase, table: String): Long =
        db.query("SELECT COUNT(*) FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            cursor.getLong(0)
        }

    private suspend fun snapshot(repository: HazmnyRepository): Map<String, Long> {
        val month = repository.getLatestMonth()
        return mapOf(
            "envelopes" to repository.getEnvelopeTemplates().size.toLong(),
            "obligations" to repository.getOnlineObligations().size.toLong(),
            "months" to if (month == null) 0L else 1L,
            "salary" to (month?.salaryAmount ?: 0L)
        )
    }
}
