package com.majek.hazmny.startup

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.backup.DatabaseBackup
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.HAZMNY_SCHEMA_VERSION
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A file written by an older build of the app, opened by this one.
 *
 * Both files here were written by the older build's own exporter, not typed by hand: the
 * 1.6.0 file by the code at 429a9a4, and the 15 one by the code at 1c54203. The restore has
 * to bring back every row the file carries, in the tables the dashboard and the month screens
 * read: the months, the envelopes, the envelope entries, the obligations and the card.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [31])
class LegacyBackupRestoreTest {

    private companion object {
        const val OWN_DATABASE = "legacy_restore_test"
    }

    private lateinit var database: AppDatabase

    @After
    fun tearDown() {
        // Close the connection before letting go of the instance: a database left open here
        // locks the file for whatever test runs next.
        if (::database.isInitialized) database.close()
        HazmnyRepository.destroyInstance()
        val context = ApplicationProvider.getApplicationContext<Context>()
        listOf("", "-wal", "-shm").forEach { suffix ->
            java.io.File(context.getDatabasePath(OWN_DATABASE).path + suffix).delete()
        }
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("legacy/$name")) {
            "missing test resource legacy/$name"
        }.bufferedReader().readText()

    /**
     * A database of this test's own, on the release path. It never touches the app's file,
     * so the schema-history test that runs after it finds nothing of ours to trip over.
     */
    private fun freshDatabase(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        HazmnyRepository.destroyInstance()
        listOf("", "-wal", "-shm").forEach { suffix ->
            java.io.File(context.getDatabasePath(OWN_DATABASE).path + suffix).delete()
        }
        return AppDatabase.buildWithMigrationsAt(context, OWN_DATABASE)
    }

    private fun countRows(db: SupportSQLiteDatabase, table: String): Long =
        db.query("SELECT COUNT(*) FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            cursor.getLong(0)
        }

    private fun restore(name: String, writtenBySchema: Int) {
        val json = fixture(name)
        assertEquals(
            "the file must say which schema wrote it",
            writtenBySchema,
            JSONObject(json).getInt("schemaVersion")
        )

        // What the file itself says it holds, table by table, zeros included.
        val carried = mutableMapOf<String, Int>()
        val tables = JSONObject(json).getJSONObject("tables")
        tables.keys().forEach { table ->
            carried[table] = tables.optJSONArray(table)?.length() ?: 0
        }

        database = freshDatabase()
        val db = database.openHelper.writableDatabase
        // Room refuses to touch the database on the test's own thread.
        runBlocking(Dispatchers.IO) { database.clearAllTables() }
        assertEquals("the wipe must really empty it", 0L, countRows(db, "Month"))

        val report = runBlocking(Dispatchers.IO) { DatabaseBackup.restore(db, json) }

        assertEquals("the file's own version", writtenBySchema, report.fromVersion)
        assertEquals("it comes up to this build's schema", HAZMNY_SCHEMA_VERSION, report.toVersion)
        assertTrue("nothing the app still has may be dropped", report.skippedTables.isEmpty())

        carried.forEach { (table, rows) ->
            val actual = runBlocking(Dispatchers.IO) { countRows(db, table) }
            assertEquals("$table: every row in the file must come back", rows.toLong(), actual)
        }

        // And the rows are readable the way the app reads them, not just present in SQLite.
        // Constructed on this test's own database: the app-wide singleton would hand back
        // a repository still pointing at a database another test has already closed.
        val repository = HazmnyRepository(database)
        runBlocking(Dispatchers.IO) {
            val months = repository.getAllMonths()
            assertEquals("months the app can list", carried["Month"] ?: 0, months.size)
            val entries = carried["EnvelopeEntry"] ?: 0
            if (entries > 0) {
                assertTrue(
                    "envelope entries the app can read",
                    repository.getEnvelopeBalances(months.first().id).isNotEmpty()
                )
            }
        }
    }

    @Test
    fun theFileThe160BuildWroteComesBackWhole() = restore("hazmny-backup-1.6.0.json", 10)

    @Test
    fun theFileABuildOnSchema15WroteComesBackWhole() = restore("hazmny-backup-schema-15.json", 15)
}
