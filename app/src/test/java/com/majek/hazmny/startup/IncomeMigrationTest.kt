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
 * The v5 -> v6 migration against a file that already holds his data.
 *
 * The file is built from the schema Room exported at version 5 - the same tables a phone
 * running 1.2 has - then filled with a month that carries a salary, opened by today's
 * code, and checked. Room validates the migrated shape against the entities when the
 * database opens, so a migration that disagrees with the entities fails here rather than
 * on his phone.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IncomeMigrationTest {

    private val databaseName = "income-migration-test"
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
    fun aVersionFiveFileKeepsItsSalaryAndGainsIncome() {
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        // 1. A v5 file: every table the exported v5 schema declares, at that version.
        val schema = JSONObject(
            javaClass.classLoader!!
                .getResourceAsStream("com.majek.hazmny.data.database.AppDatabase/5.json")!!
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
        // Two months: one that carries a salary, one that never got one.
        raw.execSQL(
            "INSERT INTO `Month` (`id`, `month`, `year`, `salary_amount`, `salary_day`, " +
                "`is_closed`, `created_at`, `updated_at`) " +
                "VALUES (1, 11, 2026, 850000, 25, 0, 1763000000000, 1763000000000)"
        )
        raw.execSQL(
            "INSERT INTO `Month` (`id`, `month`, `year`, `salary_amount`, `salary_day`, " +
                "`is_closed`, `created_at`, `updated_at`) " +
                "VALUES (2, 10, 2026, 0, 25, 1, 1760000000000, 1760000000000)"
        )
        raw.execSQL("PRAGMA user_version = 5")
        raw.close()

        // 2. Today's code opens it: the migration runs and Room validates the result.
        val database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9,
                AppDatabase.MIGRATION_9_10,
                AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12
            )
            .build()
        try {
            val db = database.openHelper.writableDatabase
            assertEquals(12, db.version)

            // The salary is still where it was.
            db.query("SELECT `salary_amount` FROM `Month` WHERE `id` = 1").use { cursor ->
                assertTrue("the month must still be there", cursor.moveToFirst())
                assertEquals(850_000L, cursor.getLong(0))
            }

            // It also became income: one source, one row for the month that had money.
            db.query("SELECT `name` FROM `IncomeSource`").use { cursor ->
                assertEquals("exactly one source is created", 1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals("الراتب", cursor.getString(0))
            }
            db.query(
                "SELECT `month_id`, `amount` FROM `MonthIncome` ORDER BY `month_id`"
            ).use { cursor ->
                assertEquals("only the month with a salary gets a row", 1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
                assertEquals(850_000L, cursor.getLong(1))
            }

            // بنود can carry their own icon now, and the rows that were there are untouched.
            val itemColumns = mutableSetOf<String>()
            db.query("PRAGMA table_info(`EnvelopeItem`)").use { cursor ->
                while (cursor.moveToNext()) itemColumns += cursor.getString(1)
            }
            assertTrue("icon_key must exist", "icon_key" in itemColumns)
            assertTrue("color_key must exist", "color_key" in itemColumns)
        } finally {
            database.close()
        }
    }
}
