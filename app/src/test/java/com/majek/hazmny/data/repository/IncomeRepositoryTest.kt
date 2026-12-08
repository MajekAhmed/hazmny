package com.majek.hazmny.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * مصادر الدخل's data rules, on a real database in memory.
 *
 * The salary is permanent; extra sources come and go; and every month's income is the sum
 * of its own rows, so the hero cannot show a figure the income page does not.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IncomeRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun aNewMonthOpensWithItsSalaryAlreadyRecorded() {
        runBlocking {
        val monthId = repository.createMonth(2026, 11, 850_000L, 25)

        val sources = repository.getIncomeSources()
        assertEquals(1, sources.size)
        assertTrue("the salary row is the one that is fixed", sources.single().isSalary)
        assertEquals(HazmnyRepository.SALARY_SOURCE_NAME, sources.single().name)

        val rows = repository.getMonthIncome(monthId)
        assertEquals(1, rows.size)
        assertEquals(850_000L, rows.single().amount)
        assertEquals(850_000L, repository.getMonthIncomeTotal(monthId))
        }
    }

    @Test
    fun theSalaryAmountCanChangeAndTheMonthFollowsIt() {
        runBlocking {
        val monthId = repository.createMonth(2026, 11, 850_000L, 25)
        val salary = repository.getIncomeSources().single()

        repository.setMonthIncome(monthId, salary.id, 900_000L)

        assertEquals(900_000L, repository.getMonthIncomeTotal(monthId))
        // The month's own figure is kept in step, so the dashboard cannot disagree.
        assertEquals(900_000L, database.monthDao().getById(monthId)!!.salaryAmount)
        }
    }

    @Test
    fun extraSourcesAddUpAndSurviveBeingRemovedFromTheList() {
        runBlocking {
        val monthId = repository.createMonth(2026, 11, 850_000L, 25)
        val extraId = repository.addIncomeSource("عمل إضافي")
        repository.setMonthIncome(monthId, extraId, 150_000L)

        assertEquals(1_000_000L, repository.getMonthIncomeTotal(monthId))
        val rows = repository.getMonthIncome(monthId)
        assertEquals("the salary comes first", HazmnyRepository.SALARY_SOURCE_NAME, rows.first().name)
        assertEquals(2, rows.size)

        repository.removeIncomeSource(extraId)

        assertEquals(1, repository.getIncomeSources().size)
        assertEquals(
            "a month that already happened keeps what it was given",
            1_000_000L,
            repository.getMonthIncomeTotal(monthId)
        )
        assertEquals(2, repository.getMonthIncome(monthId).size)
        }
    }

    @Test
    fun theSalaryRowCannotBeRenamedOrRemoved() {
        runBlocking {
        repository.createMonth(2026, 11, 850_000L, 25)
        val salary = repository.getIncomeSources().single()

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.renameIncomeSource(salary.id, "مرتب") }
        }
        Unit
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.removeIncomeSource(salary.id) }
        }
        Unit
        }
    }

    @Test
    fun thePreviousMonthTotalIsThereForTheCopyOption() {
        runBlocking {
        repository.createMonth(2026, 10, 800_000L, 25)
        val november = repository.createMonth(2026, 11, 850_000L, 25)

        assertEquals(800_000L, repository.previousMonthSalary(november))
        }
    }
}
