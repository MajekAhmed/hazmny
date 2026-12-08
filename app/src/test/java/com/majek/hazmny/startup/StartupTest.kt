package com.majek.hazmny.startup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.EnvelopeItem
import java.time.LocalDate
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The path a real phone takes and the stills never did: open a real database and seed it.
 * Everything the screens show is rendered from fixtures; this is the first-run write.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class StartupTest {

    @Test
    fun firstLaunchSeedsTheMonth() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = AppDatabase.getDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            database.clearAllTables()
            // Must not throw: on a phone this runs in Application.onCreate, where an
            // exception takes the whole process down before a frame is drawn.
            repository.seedDemoDataIfEmpty()

            assertTrue("the month must exist after seeding", repository.getLatestMonth() != null)
            assertTrue("envelopes must be seeded", repository.getEnvelopeTemplates().isNotEmpty())
            assertTrue("obligations must be seeded", repository.getOnlineObligations().isNotEmpty())
        }
    }

    @Test
    fun seedingTwiceChangesNothing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = AppDatabase.getDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            database.clearAllTables()
            repository.seedDemoDataIfEmpty()
            val first = repository.getEnvelopeTemplates().size
            repository.seedDemoDataIfEmpty()
            assertTrue(
                "a second launch must not double the data",
                repository.getEnvelopeTemplates().size == first
            )
        }
    }

    /**
     * The seed with foreign keys actually enforced, the way a phone enforces them.
     * Insert order matters here: a child written before its parent fails the whole
     * transaction, and on a device that failure used to take the process with it.
     */
    @Test
    fun theSeedSatisfiesEveryForeignKey() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = AppDatabase.getDatabase(context)
        val repository = HazmnyRepository.getInstance(database)

        runBlocking(Dispatchers.IO) {
            database.clearAllTables()
            val db = database.openHelper.writableDatabase
            db.execSQL("PRAGMA foreign_keys = ON")
            val enforced = db.query("PRAGMA foreign_keys").use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
            assertEquals("foreign keys must really be on for this test to mean anything", 1, enforced)

            repository.seedDemoDataIfEmpty()

            val orphans = db.query("PRAGMA foreign_key_check").use { it.count }
            assertEquals("no row may point at a parent that is not there", 0, orphans)
        }
    }

    /**
     * The control for the test above: if an orphan can be written here, then "no orphans"
     * proves nothing and the harness is simply not enforcing foreign keys.
     */
    @Test
    fun theHarnessReallyRefusesAnOrphan() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = AppDatabase.getDatabase(context)

        runBlocking(Dispatchers.IO) {
            val db = database.openHelper.writableDatabase
            db.execSQL("PRAGMA foreign_keys = ON")
            val now = LocalDate.now()
            var refused = false
            try {
                db.execSQL(
                    "INSERT INTO EnvelopeItem (month_envelope_id, name, amount, is_paid, sort_order, created_at, updated_at) " +
                        "VALUES (999999, 'orphan', 100, 0, 0, ${now.toEpochDay()}, ${now.toEpochDay()})"
                )
            } catch (error: Exception) {
                refused = true
            }
            assertTrue("the harness must refuse an orphan, or the seed check means nothing", refused)
        }
    }
}
