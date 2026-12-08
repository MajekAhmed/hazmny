package com.majek.hazmny.startup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/**
 * Every version of the database the app has ever shipped, rebuilt from its exported
 * schema and migrated forward through the release path.
 *
 * This is the guard that would have caught tonight's fault before a phone did: the file on
 * his phone was a version the code claimed to handle and did not. If a future build changes
 * a table without a migration, this test stops the release instead of his month.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [31])
class SchemaHistoryTest {

    private val recorded = listOf(1, 2, 3, 4)

    @Test
    fun everyRecordedVersionOpensOnTheCurrentSchema() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        recorded.forEach { version ->
            AppDatabase.destroyInstance()
            val file = context.getDatabasePath(DATABASE_NAME)
            file.delete()
            buildVersionAt(file, version)

            val database = AppDatabase.buildWithMigrations(context)
            try {
                runBlocking(Dispatchers.IO) {
                    // Touching a table proves Room validated the migrated schema: a
                    // mismatch throws before any row comes back.
                    database.onlineObligationDao().getAll()
                    database.envelopeDao().getAll()
                    database.monthDao().getAll()
                }
                val current = database.openHelper.readableDatabase.version
                val onDisk = SQLiteDatabase.openDatabase(
                    file.path,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                )
                try {
                    assertTrue(
                        "version $version must migrate to the current one ($current), was ${onDisk.version}",
                        onDisk.version == current
                    )
                } finally {
                    onDisk.close()
                }
            } finally {
                database.close()
            }
        }
    }

    /** Lays down the database exactly as that version's exported schema describes it. */
    private fun buildVersionAt(file: File, version: Int) {
        file.parentFile?.mkdirs()
        val schema = readSchema(version).getJSONObject("database")
        val database = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (i in 0 until indices.length()) {
                    database.execSQL(
                        indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", table)
                    )
                }
            }
            val setup = schema.optJSONArray("setupQueries")
            if (setup != null) {
                for (i in 0 until setup.length()) database.execSQL(setup.getString(i))
            }
            database.version = version
        } finally {
            database.close()
        }
    }

    private fun readSchema(version: Int): JSONObject {
        val path = "com.majek.hazmny.data.database.AppDatabase/$version.json"
        val text = javaClass.classLoader!!.getResourceAsStream(path)!!
            .bufferedReader()
            .use { it.readText() }
        return JSONObject(text)
    }

    private companion object {
        const val DATABASE_NAME = "hazmny_database"
    }
}
