package com.majek.hazmny.ui.monthsetup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * حذف ظرف من إعداد الشهر: الظرف اللي اتحذف يختفي من الداتا، واللي جنبه يفضل.
 *
 * The live walkthrough reports «الظرف اتحذف من الشاشة بس لسه شغال», so this test drives the
 * ViewModel and the repository that sit under that screen — open the sheet on one envelope,
 * delete it, read the data back — and pins that the delete lands on the envelope it was given
 * and leaves the others alone. Two look-alike names on purpose: a delete that goes by name
 * instead of by id would take the wrong one.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MonthSetupEnvelopeDeleteTest {

    private val databaseName = "month-setup-delete-test"
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.allMigrations)
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    @Test
    fun deletingTheLookAlikeEnvelopeLeavesTheOtherOneActive() {
        val ids = runBlocking {
            repository.createEnvelope("ظرف اختبار")
            repository.createEnvelope("ظرف اختبار ٢")
            repository.getActiveEnvelopes().associate { it.name to it.id }
        }
        val first = requireNotNull(ids["ظرف اختبار"])
        val second = requireNotNull(ids["ظرف اختبار ٢"])

        val viewModel = MonthSetupViewModel(repository)
        // load() runs on the ViewModel's coroutine: the rows are what the screen shows, so the
        // sheet can only open on a row that is actually there.
        val deadline = System.currentTimeMillis() + 5_000
        while (viewModel.state.value.envelopes.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
        viewModel.openEnvelopeSheet(second)
        assertEquals("the sheet opens on the envelope it was given", second, viewModel.state.value.editingEnvelopeId)
        assertEquals("ظرف اختبار ٢", viewModel.state.value.envelopeNameText)

        viewModel.deleteEnvelope(second)

        val active = runBlocking { repository.getActiveEnvelopes() }
        assertFalse(
            "the deleted envelope must leave the data, not just the list: ${active.map { it.name }}",
            active.any { it.id == second }
        )
        assertTrue(
            "the envelope next to it must stay: ${active.map { it.name }}",
            active.any { it.id == first }
        )
        assertTrue("the sheet closes after the delete", !viewModel.state.value.isEnvelopeSheetOpen)
    }
}
