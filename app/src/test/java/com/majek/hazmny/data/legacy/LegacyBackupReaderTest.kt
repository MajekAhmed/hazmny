package com.majek.hazmny.data.legacy

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The reader and the plan against a file shaped like the one 1.2 writes: the wrapper
 * object, decimal pounds, the demo flag, a bad date, a month start that is not the 1st, and
 * the sheet-era category keys. Nothing here touches a database: a plan is worked out and
 * read, which is what he will be shown before anything is written.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LegacyBackupReaderTest {

    private fun sample(): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("legacy/hazmny-backup-1.2.json"))
            .bufferedReader().use { it.readText() }

    @Test
    fun theWrapperObjectIsReadRowByRow() {
        val backup = LegacyBackupReader.parse(sample())

        assertEquals(7, backup.txs.size)
        assertEquals(2, backup.droppedRows)          // the bad date and the row with no date
        assertEquals(1, backup.demoRows)              // the seeded row, kept but marked
        assertEquals(21, backup.settings.monthStart)
        assertEquals("EGP", backup.settings.currency)
        assertEquals("2026-11-28T19:41:00.000Z", backup.exportedAt)

        val grocery = backup.txs.first { it.id == "t1" }
        assertEquals(38_550L, grocery.amountPiastres) // 385.5 pounds, not 385
        assertEquals(LocalDate.of(2026, 11, 5), grocery.date)
        assertEquals("أكل وشرب", grocery.categoryLabel)
    }

    @Test
    fun aBareArrayIsAccepted() {
        val bare = """[{"id":"a","amount":12.34,"cat":"food","note":"","date":"2026-11-02","ts":1}]"""
        val backup = LegacyBackupReader.parse(bare)

        assertEquals(1, backup.txs.size)
        assertEquals(1_234L, backup.txs.single().amountPiastres)
        // No settings in a bare array: 1.2's own defaults.
        assertEquals(1, backup.settings.monthStart)
    }

    @Test
    fun theOlderCategoryKeysKeepTheirOwnNames() {
        assertEquals("مصروف البيت", LegacyCategories.labelOf("house"))
        assertEquals("كارد المشتريات", LegacyCategories.labelOf("card"))
        assertEquals("مصاريف شخصية", LegacyCategories.labelOf("personal"))
        assertEquals("مصاريف اضافية", LegacyCategories.labelOf("extra"))
        // An unknown key is named, not dropped.
        assertEquals("أخرى", LegacyCategories.labelOf("something-new"))
    }

    @Test
    fun hisPeriodsAreKeptWhenHisMonthStartsOnThe21st() {
        val plan = LegacyPlanner.plan(LegacyBackupReader.parse(sample()))

        assertEquals(3, plan.months.size)
        assertEquals(listOf(9 to 2026, 10 to 2026, 11 to 2026), plan.months.map { it.month to it.year })

        // The 5th of November falls in the period that started on 21 October, so it is
        // October's row, which is the month it was spent in as far as he was concerned.
        val october = plan.months.first { it.month == 10 }
        assertEquals(listOf("t5", "t1"), october.rows.map { it.id })
        // The 21st itself starts the new period.
        assertEquals(listOf("t6", "t2", "t3"), plan.months.first { it.month == 11 }.rows.map { it.id })

        assertEquals(6, plan.importedRows)            // the demo row is not imported
        assertEquals(106_075L, plan.totalPiastres)
        assertEquals(1, plan.demoRows)
        assertEquals(2, plan.droppedRows)
        assertFalse(plan.isEmpty)
    }

    @Test
    fun theDemoRowsComeInOnlyWhenAskedFor() {
        val backup = LegacyBackupReader.parse(sample())
        val withDemo = LegacyPlanner.plan(backup, includeDemo = true)

        assertEquals(7, withDemo.importedRows)
        assertTrue(withDemo.months.flatMap { it.rows }.any { it.isDemo })
    }

    @Test
    fun aRowSaysWhatItWasWhenItLandsWithoutAnEnvelope() {
        val backup = LegacyBackupReader.parse(sample())

        val noted = backup.txs.first { it.id == "t1" }
        val bare = backup.txs.first { it.id == "t2" }

        assertEquals("أكل وشرب · سوبر ماركت", LegacyPlanner.descriptionOf(noted))
        assertEquals("مواصلات", LegacyPlanner.descriptionOf(bare))
    }

    @Test
    fun aFileThatIsNotABackupIsRefusedWithAReason() {
        try {
            LegacyBackupReader.parse("هذا مش ملف")
            fail("a file with no transactions should be refused")
        } catch (error: LegacyBackupException) {
            assertNotNull(error.message)
        }

        try {
            LegacyBackupReader.parse("""{"app":"hazmny","kind":"backup"}""")
            fail("a backup with no txs should be refused")
        } catch (error: LegacyBackupException) {
            assertNotNull(error.message)
        }
    }

    @Test
    fun thisAppsOwnBackupIsSentToTheRestoreScreenInsteadOfBeingCalledAForeignFile() {
        // Version 2 of this app's own backup: a Hazmny file with no «txs» anywhere.
        val own = """{"app":"hazmny","kind":"hazmny-backup","version":2,"currency":"EGP","months":[]}"""
        try {
            LegacyBackupReader.parse(own)
            fail("a version 2 backup has no txs and cannot come through this screen")
        } catch (error: LegacyBackupException) {
            val message = error.message ?: ""
            assertTrue("لازم يدله على الاسترجاع: $message", message.contains("استرجاع من نسخة احتياطية"))
            assertFalse("مش صح نقول له إن الملف مش من حزمني: $message", message.contains("مش نسخة احتياطية"))
            assertTrue("لازم يقول قريت كام حرف: $message", message.contains("حرف مقروء"))
        }
    }

    @Test
    fun eachMonthSaysWhereItsMoneyWent() {
        val plan = LegacyPlanner.plan(LegacyBackupReader.parse(sample()))
        val november = plan.months.first { it.month == 11 }

        assertEquals(55_525L, november.totalPiastres)
        assertEquals(
            listOf("مواصلات" to 40_000L, "مصروف البيت" to 9_525L, "مصاريف اضافية" to 6_000L),
            november.byCategory
        )
    }
}
