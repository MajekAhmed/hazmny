package com.majek.hazmny.startup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A database from a build that shipped the same version number with a different shape.
 *
 * This is the fault that closed the app on his phone: the file said version 3, the
 * OnlineObligation table had no `is_active`, and the first query died with
 * `no such column`. The test builds exactly that file and opens it with today's code.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MigrationTest {

    @Test
    fun aVersionThreeFileWithoutIsActiveIsRepaired() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = AppDatabase.getDatabase(context)

        runBlocking(Dispatchers.IO) {
            val db = database.openHelper.writableDatabase
            db.execSQL("DELETE FROM OnlineObligation")
            db.execSQL("DROP TABLE IF EXISTS OnlineObligation")

            // Rewind the table to the shape the broken build left behind.
            db.execSQL(
                "CREATE TABLE `OnlineObligation_old` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, `amount` INTEGER NOT NULL, `category` TEXT NOT NULL, " +
                    "`payment_tool` TEXT NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL)"
            )
            db.execSQL(
                "INSERT INTO `OnlineObligation_old` (id, name, amount, category, payment_tool, created_at, updated_at) " +
                    "VALUES (1, 'النت', 50000, 'بيت', 'فيزا', 20000, 20000)"
            )
            db.execSQL("ALTER TABLE `OnlineObligation_old` RENAME TO `OnlineObligation`")
            db.execSQL("PRAGMA user_version = 3")

            // The release path's migration, applied to exactly that file.
            AppDatabase.MIGRATION_3_4.migrate(db)
        }

        val repaired = database
        val repository = HazmnyRepository.getInstance(repaired)

        runBlocking(Dispatchers.IO) {
            val db = repaired.openHelper.writableDatabase
            val columns = mutableSetOf<String>()
            db.query("PRAGMA table_info(`OnlineObligation`)").use { cursor ->
                while (cursor.moveToNext()) {
                    columns += cursor.getString(cursor.getColumnIndexOrThrow("name"))
                }
            }
            assertTrue("is_active must be back after the migration", "is_active" in columns)
            assertTrue("deleted_at must be back after the migration", "deleted_at" in columns)

            // The query that used to die on his phone.
            val obligations = repository.getOnlineObligations()
            assertTrue("the row that was there must still be readable", obligations.isNotEmpty())
        }
    }
}
