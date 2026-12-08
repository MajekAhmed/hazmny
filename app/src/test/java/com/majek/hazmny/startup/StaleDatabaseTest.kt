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
 * A file left behind by an older debug build, whose tables do not match the entities.
 *
 * His phone holds one of these: version 3, an OnlineObligation with no is_active, and an
 * EnvelopeItem with no foreign key. The debug build must throw that file away and build a
 * working database, because a debug install has nothing worth keeping.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [31])
class StaleDatabaseTest {

    @Test
    fun aStaleFileIsDroppedAndRebuilt() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Build the stale file by hand, then hand the app the same path.
        val stale = context.getDatabasePath("hazmny_database")
        stale.parentFile?.mkdirs()
        stale.delete()
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(stale, null).use { db ->
            db.execSQL("CREATE TABLE `OnlineObligation` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
            db.execSQL("INSERT INTO `OnlineObligation` (name) VALUES ('قديم')")
            db.version = 3
        }

        AppDatabase.destroyInstance()
        HazmnyRepository.destroyInstance()
        val database = AppDatabase.getDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            // The queries that used to die on the stale file.
            val obligations = repository.getOnlineObligations()
            assertTrue("the rebuilt database must answer queries", obligations.isEmpty())

            repository.seedDemoDataIfEmpty()
            assertTrue("and it must seed", repository.getOnlineObligations().isNotEmpty())
        }
    }
}
