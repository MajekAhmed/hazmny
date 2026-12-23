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
 * The v6 -> v7 migration against a file that already holds his envelopes.
 *
 * A v6 file is built from the schema Room exported at version 6 - the tables a phone has
 * today - with two envelopes in it, then opened by today's code. Every existing envelope
 * has to come out as ببنود, because that is the shape it was already drawn in: a migration
 * that turned his envelopes variable would take their بنود off the screen.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EnvelopeKindMigrationTest {

    private val databaseName = "envelope-kind-migration-test"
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
    fun aVersionSixFileKeepsItsEnvelopesAndTheyBecomeItems() {
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        val schema = JSONObject(
            javaClass.classLoader!!
                .getResourceAsStream("com.majek.hazmny.data.database.AppDatabase/6.json")!!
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
            "INSERT INTO `Envelope` (`id`, `name`, `icon`, `color`, `sort_order`, `is_active`, " +
                "`created_at`, `updated_at`, `deleted_at`) " +
                "VALUES (1, 'ظرف المرافق', 'bolt', 'amber', 0, 1, 1763000000000, 1763000000000, NULL)"
        )
        raw.execSQL(
            "INSERT INTO `Envelope` (`id`, `name`, `icon`, `color`, `sort_order`, `is_active`, " +
                "`created_at`, `updated_at`, `deleted_at`) " +
                "VALUES (2, 'ظرف مصروف البيت', 'home', 'blue', 1, 1, 1763000000000, 1763000000000, NULL)"
        )
        raw.execSQL("PRAGMA user_version = 6")
        raw.close()

        val database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9, AppDatabase.MIGRATION_9_10,
                AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12
            )
            .build()
        try {
            val db = database.openHelper.writableDatabase
            assertEquals(12, db.version)

            db.query("SELECT `name`, `kind` FROM `Envelope` ORDER BY `id`").use { cursor ->
                assertEquals(2, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals("ظرف المرافق", cursor.getString(0))
                assertEquals("items", cursor.getString(1))
                assertTrue(cursor.moveToNext())
                assertEquals("ظرف مصروف البيت", cursor.getString(0))
                assertEquals("items", cursor.getString(1))
            }
        } finally {
            database.close()
        }
    }
}
