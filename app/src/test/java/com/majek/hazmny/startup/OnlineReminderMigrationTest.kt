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
 * The v8 -> v9 migration: the reminder moment on an online obligation.
 *
 * A v8 file is built from the exported schema - the shape a phone has today - with one
 * obligation in it, then opened by today's code. The obligation must survive, and it must
 * come out with no reminder set: nobody asked to be reminded of it, and a migration that
 * invented a time would fire a notification he never chose.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OnlineReminderMigrationTest {

    private val databaseName = "online-reminder-migration-test"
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
    fun aVersionEightFileKeepsItsObligationAndGainsAnEmptyReminder() {
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        val schema = JSONObject(
            javaClass.classLoader!!
                .getResourceAsStream("com.majek.hazmny.data.database.AppDatabase/8.json")!!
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
        raw.execSQL(
            "INSERT INTO `OnlineObligation` (`id`, `name`, `amount`, `category`, " +
                "`payment_tool`, `priority`, `is_active`, `created_at`, `updated_at`) " +
                "VALUES (1, 'الإنترنت', 19000, 'utilities', 'card', 0, 1, " +
                "1763000000000, 1763000000000)"
        )
        raw.execSQL("PRAGMA user_version = 8")
        raw.close()

        val database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                AppDatabase.MIGRATION_8_9, AppDatabase.MIGRATION_9_10,
                AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12
            )
            .build()
        try {
            val db = database.openHelper.writableDatabase
            assertEquals(12, db.version)

            db.query("SELECT `name`, `reminder_at` FROM `OnlineObligation` WHERE `id` = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("الإنترنت", cursor.getString(0))
                assertTrue("a reminder nobody set must stay empty", cursor.isNull(1))
            }

            db.execSQL("UPDATE `OnlineObligation` SET `reminder_at` = 1764000000000 WHERE `id` = 1")
            db.query("SELECT `reminder_at` FROM `OnlineObligation` WHERE `id` = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1764000000000L, cursor.getLong(0))
            }
        } finally {
            database.close()
        }
    }
}
