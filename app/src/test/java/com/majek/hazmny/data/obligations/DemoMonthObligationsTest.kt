package com.majek.hazmny.data.obligations

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * على داتا ماجيك التجريبية: الالتزامات اللي خلصت واللي على صفر مش بتضخّم الإجمالي.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [31])
class DemoMonthObligationsTest {

    private lateinit var database: AppDatabase

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
    }

    @Test
    fun theMonthTotalIsWhatIsStillRunning() = runBlocking(Dispatchers.IO) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = AppDatabase.buildWithMigrationsAt(context, "demo_month_obligations")
        val repository = HazmnyRepository(database)
        repository.seedDemoDataIfEmpty()

        val month = repository.getAllMonths().first()
        val totals = repository.getMonthObligations(month.id)

        assertTrue("فيه التزامات مستحقة", totals.count > 0)
        assertTrue(
            "مفيش قسط منتهي في الشهر: " + totals.rows.map { it.name },
            totals.rows.none { it.name == "قسط الأجهزة" || it.name == "قسط الثلاجة" }
        )
        assertTrue(
            "جمعية العائلة على صفر مش التزام شهري",
            totals.rows.none { it.name == "جمعية العائلة" }
        )
        assertEquals("إجمالي مستحق الشهر", 116_000L, totals.duePiastres)
        assertEquals("عدد الالتزامات", 8, totals.count)
    }
}
