package com.majek.hazmny.ui.income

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * حذف مصدر دخل: يختفي من الداتا النشطة ومن قايمة الشاشة.
 *
 * The live walkthrough reported «المصدر لسه موجود بعد الحذف». The row in MonthIncome stays on
 * purpose (a past month keeps the money it brought in), so the screen is what has to drop it —
 * this test pins that the deleted source leaves both the active list and the screen's rows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IncomeSourceDeleteTest {

    private val databaseName = "income-delete-test"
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
    fun removingASourceTakesItOffTheScreenAndOutOfTheActiveList() {
        runBlocking { repository.createMonth(2027, 1, 1_000_000L, 25) }
        val viewModel = IncomeViewModel(repository)
        val deadline = System.currentTimeMillis() + 5_000
        while (viewModel.state.value.rows.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }

        // The sheet's own path: a source with an amount for this month.
        viewModel.openAdd()
        viewModel.onNameChange("مصدر اختبار")
        viewModel.onAmountChange("500")
        viewModel.save()
        val addDeadline = System.currentTimeMillis() + 5_000
        while (viewModel.state.value.rows.none { it.name == "مصدر اختبار" } &&
            System.currentTimeMillis() < addDeadline
        ) {
            Thread.sleep(20)
        }
        val added = viewModel.state.value.rows.firstOrNull { it.name == "مصدر اختبار" }
            ?: error("المصدر ماتضافش: ${viewModel.state.value.rows.map { it.name }}")

        viewModel.remove(added.incomeSourceId)
        val removeDeadline = System.currentTimeMillis() + 5_000
        while (viewModel.state.value.rows.any { it.name == "مصدر اختبار" } &&
            System.currentTimeMillis() < removeDeadline
        ) {
            Thread.sleep(20)
        }

        assertFalse(
            "المصدر لسه ظاهر على الشاشة بعد الحذف: ${viewModel.state.value.rows.map { it.name }}",
            viewModel.state.value.rows.any { it.name == "مصدر اختبار" }
        )
        val active = runBlocking { repository.getIncomeSources().map { it.name } }
        assertFalse("المصدر لسه نشط في الداتا: $active", active.contains("مصدر اختبار"))
        assertTrue("الراتب لازم يفضل", active.contains("الراتب"))
    }
}
