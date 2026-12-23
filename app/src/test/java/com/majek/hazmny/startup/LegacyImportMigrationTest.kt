package com.majek.hazmny.startup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The v7 -> v8 migration: the table that remembers each 1.2 row by its own id.
 *
 * A v7 file is built from the exported schema, opened by today's code, and checked for the
 * new table and its unique index - the index is what makes a second import skip a row
 * instead of doubling his money.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LegacyImportMigrationTest {

    private val databaseName = "legacy-import-migration-test"
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun aVersionSevenFileGainsTheTableThatRemembersImportedRows() {
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        val schema = JSONObject(
            javaClass.classLoader!!
                .getResourceAsStream("com.majek.hazmny.data.database.AppDatabase/7.json")!!
                .bufferedReader()
                .readText()
        ).getJSONObject("database")
        val raw = SQLiteDatabase.openOrCreateDatabase(path, null)
        val entities = schema.getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val table = entity.getString("tableName")
            raw.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (i in 0 until indices.length()) {
                raw.execSQL(
                    indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", table)
                )
            }
        }
        raw.execSQL("PRAGMA user_version = 7")
        raw.close()

        val database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9,
                AppDatabase.MIGRATION_9_10,
                AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12
            )
            .build()
        try {
            val db = database.openHelper.writableDatabase
            assertEquals(12, db.version)

            db.execSQL(
                "INSERT INTO `LegacyImportRow` (`legacy_id`, `month_id`, `imported_at`) " +
                    "VALUES ('t1', 1, 1763000000000)"
            )
            // The unique index is the guard: the same 1.2 row cannot be recorded twice.
            var refused = false
            try {
                db.execSQL(
                    "INSERT INTO `LegacyImportRow` (`legacy_id`, `month_id`, `imported_at`) " +
                        "VALUES ('t1', 1, 1763000000000)"
                )
            } catch (conflict: android.database.sqlite.SQLiteConstraintException) {
                refused = true
            }
            assertTrue("a repeated 1.2 id must be refused", refused)

            db.query("SELECT COUNT(*) FROM `LegacyImportRow`").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        } finally {
            database.close()
        }
    }
}
