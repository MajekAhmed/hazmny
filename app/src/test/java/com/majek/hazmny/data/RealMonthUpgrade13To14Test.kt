package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.backup.DatabaseBackup
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.HAZMNY_SCHEMA_VERSION
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * الترقية من ١٣ لآخر إصدار على شهر كامل بشكل حقيقي، وبالأرقام قبل وبعد.
 *
 * The file is built by the app itself - a month with a salary, four envelopes with their
 * allocations and bills, spends on cash/online/card with real dates, an extra expense, an
 * online obligation, an installment and a card - and then rewound to the exact v13 shape
 * (EnvelopeEntry without `is_adjustment`, user_version 13). It is opened again the way the
 * release build opens his file, and every number has to come out identical.
 *
 * The same v13 file is exported as a backup, and that backup is restored into a fresh
 * database at the current schema: nothing may be lost on the way back either.
 *
 * The before/after table is written to build/reports/tests/upgrade-13-14-evidence.txt so it
 * travels with the run instead of living only in a log.
 */
@RunWith(AndroidJUnit4::class)
class RealMonthUpgrade13To14Test {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val databaseName = "hazmny-real-month-13-14.db"
    private val restoredName = "hazmny-real-month-restored.db"

    private val evidence = StringBuilder()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        context.deleteDatabase(restoredName)
        database = open(databaseName)
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(databaseName)
        context.deleteDatabase(restoredName)
    }

    private fun open(name: String = databaseName): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*AppDatabase.allMigrations)
            .allowMainThreadQueries()
            .build()

    private fun raw(): SupportSQLiteDatabase = database.openHelper.writableDatabase

    /** كل صف في كل جدول، عشان المقارنة تبقى صف صف مش مجموع. */
    private fun dumpTables(
        db: SupportSQLiteDatabase,
        skipColumns: Set<String> = emptySet()
    ): Map<String, List<String>> {
        val tables = mutableListOf<String>()
        db.query(
            "SELECT name FROM sqlite_master WHERE type='table' " +
                "AND name NOT LIKE 'sqlite_%' AND name != 'room_master_table' ORDER BY name"
        ).use { cursor ->
            while (cursor.moveToNext()) tables += cursor.getString(0)
        }
        val out = LinkedHashMap<String, List<String>>()
        tables.forEach { table ->
            val rows = mutableListOf<String>()
            db.query("SELECT * FROM `$table` ORDER BY rowid").use { cursor ->
                val columns = cursor.getColumnNames()
                while (cursor.moveToNext()) {
                    val values = columns.mapIndexedNotNull { index, column ->
                        if (column in skipColumns) null else "$column=${cursor.getString(index)}"
                    }
                    rows += values.joinToString("|")
                }
            }
            out[table] = rows
        }
        return out
    }

    private fun count(db: SupportSQLiteDatabase, table: String): Int =
        db.query("SELECT COUNT(*) FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private fun scalar(db: SupportSQLiteDatabase, sql: String): Long =
        db.query(sql).use { cursor ->
            cursor.moveToFirst()
            cursor.getLong(0)
        }

    private data class Figures(
        val salary: Long,
        val payday: Int,
        val isClosed: Boolean,
        val envelopeAllocated: Map<String, Long>,
        val envelopeSpent: Map<String, Long>,
        val envelopeRemaining: Map<String, Long>,
        val totalSpent: Long,
        val cardSpending: Long,
        val cardBills: Long,
        val extraTotal: Long,
        val paidBills: Long,
        val entries: Int,
        val adjustments: Int,
        val rows: Map<String, Int>
    )

    private val tables = listOf(
        "Month", "MonthEnvelope", "EnvelopeEntry", "EnvelopeItem", "Envelope",
        "ExtraExpense", "OnlineObligation", "MonthOnlinePayment", "Card", "Profile"
    )

    private fun figures(): Figures = runBlocking {
        val month = requireNotNull(repository.getLatestMonth())
        val balances = repository.getEnvelopeBalances(month.id)
        Figures(
            salary = month.salaryAmount,
            payday = month.salaryDay,
            isClosed = month.isClosed,
            envelopeAllocated = balances.associate { it.name to it.allocatedPiastres },
            envelopeSpent = balances.associate { it.name to it.spentPiastres },
            envelopeRemaining = balances.associate {
                it.name to (it.allocatedPiastres - it.spentPiastres - it.adjustmentPiastres)
            },
            totalSpent = repository.getMonthSpentTotal(month.id),
            cardSpending = repository.getCardSpending(month.id),
            cardBills = repository.getCardBills(month.id),
            extraTotal = scalar(
                raw(),
                "SELECT COALESCE(SUM(amount), 0) FROM ExtraExpense WHERE deleted_at IS NULL"
            ),
            paidBills = scalar(
                raw(),
                "SELECT COALESCE(SUM(amount_paid), 0) FROM MonthOnlinePayment WHERE is_paid = 1"
            ),
            entries = count(raw(), "EnvelopeEntry"),
            adjustments = scalar(raw(), "SELECT COUNT(*) FROM EnvelopeEntry WHERE is_adjustment = 1")
                .toInt(),
            rows = tables.associateWith { count(raw(), it) }
        )
    }

    /** شهر كامل بكل أنواع البيانات اللي الملف الحقيقي فيها. */
    private fun seedRealisticMonth(): Figures = runBlocking {
        repository.saveProfile(name = "أحمد", avatarBase64 = null)
        val home = repository.createEnvelope("ظرف البيت", kind = "variable")
        val transport = repository.createEnvelope("ظرف المواصلات", kind = "variable")
        val food = repository.createEnvelope("ظرف الأكل", kind = "variable")
        val extras = repository.createEnvelope("ظرف الكماليات", kind = "variable")
        val monthId = repository.createMonth(
            year = 2027,
            month = 1,
            salaryPiastres = 1_200_000L,
            payday = 25
        )
        val rows = repository.getMonthEnvelopes(monthId).associateBy { it.envelopeId }

        repository.setEnvelopeAllocation(rows.getValue(home).id, 400_000L)
        repository.setEnvelopeAllocation(rows.getValue(transport).id, 150_000L)
        repository.setEnvelopeAllocation(rows.getValue(food).id, 300_000L)
        repository.setEnvelopeAllocation(rows.getValue(extras).id, 100_000L)

        repository.addEnvelopeEntry(
            rows.getValue(home).id, "بقالة الشهر", 62_000L,
            LocalDate.of(2027, 2, 3), "CASH"
        )
        repository.addEnvelopeEntry(
            rows.getValue(home).id, "فاتورة الكهرباء", 48_000L,
            LocalDate.of(2027, 2, 5), "ONLINE"
        )
        repository.addEnvelopeEntry(
            rows.getValue(transport).id, "بنزين", 30_000L,
            LocalDate.of(2027, 2, 7), "CARD"
        )
        repository.addEnvelopeEntry(
            rows.getValue(food).id, "عشاء بره", 25_000L,
            LocalDate.of(2027, 2, 10), "CASH"
        )
        repository.addEnvelopeEntry(
            rows.getValue(extras).id, "هدوم", 18_000L,
            LocalDate.of(2027, 2, 11), "CARD"
        )

        repository.addEnvelopeItem(
            monthEnvelopeId = rows.getValue(food).id,
            name = "مطعم",
            amountPiastres = 40_000L
        )

        repository.addExtraExpense(
            monthId = monthId,
            description = "هدية",
            amountPiastres = 35_000L,
            date = LocalDate.of(2027, 2, 12),
            paymentMethod = "CARD"
        )

        repository.createOnlineObligation(
            name = "الإنترنت",
            amountPiastres = 30_000L,
            category = "فواتير",
            paymentTool = "أونلاين"
        )
        repository.createInstallment(
            name = "اللابتوب",
            amountPiastres = 90_000L,
            months = 6,
            paymentTool = "كارت",
            start = LocalDate.of(2027, 2, 1)
        )
        repository.saveCard(id = null, name = "فيزا", lastFour = "1234", limitPiastres = 500_000L)

        // الفاتورة الأولى اتسددت، زي ما بيعمل في الشهر. التاريخ مخزّن كملّي ثانية
        // في بداية اليوم (HazmnyTypeConverters)، مش نص ISO.
        val paidAt = LocalDate.of(2027, 2, 6)
            .atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        raw().execSQL(
            "UPDATE MonthOnlinePayment SET is_paid = 1, paid_date = ?, payment_method = 'ONLINE' " +
                "WHERE id = (SELECT MIN(id) FROM MonthOnlinePayment)",
            arrayOf<Any>(paidAt)
        )

        figures()
    }

    /** يرجّع الملف لشكل ١٣ بالحرف: EnvelopeEntry من غير is_adjustment، ورقم المخطط ١٣. */
    private fun rewindToVersion13() {
        val db = raw()
        db.execSQL("PRAGMA foreign_keys=OFF")
        db.execSQL(
            "CREATE TABLE `EnvelopeEntry_v13` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`month_envelope_id` INTEGER NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`amount` INTEGER NOT NULL, " +
                "`date` INTEGER NOT NULL, " +
                "`payment_method` TEXT, " +
                "`created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, " +
                "`deleted_at` INTEGER, " +
                "FOREIGN KEY(`month_envelope_id`) REFERENCES `MonthEnvelope`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `EnvelopeEntry_v13` " +
                "SELECT id, month_envelope_id, description, amount, date, payment_method, " +
                "created_at, updated_at, deleted_at FROM `EnvelopeEntry`"
        )
        db.execSQL("DROP TABLE `EnvelopeEntry`")
        db.execSQL("ALTER TABLE `EnvelopeEntry_v13` RENAME TO `EnvelopeEntry`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_EnvelopeEntry_month_envelope_id` " +
                "ON `EnvelopeEntry` (`month_envelope_id`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_EnvelopeEntry_date` " +
                "ON `EnvelopeEntry` (`date`)"
        )
        db.execSQL("PRAGMA foreign_keys=ON")
        db.execSQL("PRAGMA user_version = 13")
        assertEquals(13, db.version)
    }

    private fun writeEvidence(before: Figures, after: Figures, note: String) {
        evidence.appendLine("== ترقية ١٣→$HAZMNY_SCHEMA_VERSION على شهر كامل ==")
        evidence.appendLine("إصدار المخطط قبل: 13 · بعد: ${raw().version}")
        evidence.appendLine("الراتب (باليش): ${before.salary} → ${after.salary}")
        evidence.appendLine("يوم القبض: ${before.payday} → ${after.payday}")
        evidence.appendLine("الشهر مقفول؟ ${before.isClosed} → ${after.isClosed}")
        evidence.appendLine("إجمالي المصروف: ${before.totalSpent} → ${after.totalSpent}")
        evidence.appendLine("مصروف الكروت: ${before.cardSpending} → ${after.cardSpending}")
        evidence.appendLine("فواتير الكروت: ${before.cardBills} → ${after.cardBills}")
        evidence.appendLine("إضافي: ${before.extraTotal} → ${after.extraTotal}")
        evidence.appendLine("فواتير مسددة: ${before.paidBills} → ${after.paidBills}")
        evidence.appendLine("صفوف الحركات: ${before.entries} → ${after.entries}")
        evidence.appendLine("صفوف تسوية: ${before.adjustments} → ${after.adjustments}")
        evidence.appendLine("")
        evidence.appendLine("الظرف | مخصص | منصرف | متبقي  (قبل → بعد)")
        before.envelopeAllocated.keys.forEach { name ->
            evidence.appendLine(
                "$name | ${before.envelopeAllocated[name]}→${after.envelopeAllocated[name]} | " +
                    "${before.envelopeSpent[name]}→${after.envelopeSpent[name]} | " +
                    "${before.envelopeRemaining[name]}→${after.envelopeRemaining[name]}"
            )
        }
        evidence.appendLine("")
        evidence.appendLine("صفوف الجداول (قبل → بعد):")
        before.rows.forEach { (table, n) -> evidence.appendLine("$table: $n → ${after.rows[table]}") }
        evidence.appendLine("")
        evidence.appendLine(note)
        // المكانين مع بعض: مجلد التقارير ومجلد الصور اللي الـCI بيرفعه، عشان الجدول
        // يوصل مع الـrun مهما كان مجلد شغل Gradle.
        listOf("build/reports/tests", "app/build/screenshots", "build/screenshots").forEach { path ->
            val dir = File(path)
            dir.mkdirs()
            File(dir, "upgrade-13-14-evidence.txt").writeText(evidence.toString())
        }
    }

    @Test
    fun aRealisticMonthSurvivesTheUpgradeAndTheBackup() = runBlocking {
        val before = seedRealisticMonth()
        assertFalse("الشهر بدأ مفتوح", before.isClosed)
        assertTrue("فيه صرف مسجل", before.totalSpent > 0)
        assertEquals("الشهر فيه أربع أظرف", 4, before.envelopeAllocated.size)

        // باك أب من الملف وهو بشكل ١٣، قبل الترقية.
        rewindToVersion13()
        val backupJson = DatabaseBackup.export(
            raw(),
            appVersion = "1.6.0",
            createdAt = "2027-02-20T10:00:00"
        )
        assertEquals(
            "الباك أب مأخوذ من ملف إصداره ١٣",
            13,
            JSONObject(backupJson).optInt("schemaVersion")
        )
        val rowsBefore = dumpTables(raw())

        database.close()
        database = open()
        repository = HazmnyRepository(database)

        assertEquals(
            "الترقية وصلت آخر إصدار ($HAZMNY_SCHEMA_VERSION)",
            HAZMNY_SCHEMA_VERSION,
            raw().version
        )
        val after = figures()

        // ١. نفس الأرقام بالحرف.
        assertEquals(before.salary, after.salary)
        assertEquals(before.payday, after.payday)
        assertEquals(before.isClosed, after.isClosed)
        assertEquals(before.totalSpent, after.totalSpent)
        assertEquals(before.cardSpending, after.cardSpending)
        assertEquals(before.cardBills, after.cardBills)
        assertEquals(before.extraTotal, after.extraTotal)
        assertEquals(before.paidBills, after.paidBills)
        assertEquals(before.entries, after.entries)
        assertEquals(before.envelopeAllocated, after.envelopeAllocated)
        assertEquals(before.envelopeSpent, after.envelopeSpent)
        assertEquals(before.envelopeRemaining, after.envelopeRemaining)
        assertEquals(before.rows, after.rows)

        // ٢. كل صف قديم بقى مصروف عادي، مش تسوية.
        assertEquals("مفيش أي تسوية في ملف جاي من ١٣", 0, after.adjustments)
        val monthId = requireNotNull(repository.getLatestMonth()).id
        repository.getMonthEnvelopes(monthId).forEach { row ->
            val entries = repository.getEnvelopeEntries(row.id)
            assertTrue("كل الحركات القديمة is_adjustment = 0", entries.none { it.isAdjustment })
        }

        // ٣. الصفوف نفسها، والفرق الوحيد عمود جديد بقيمة صفر وجداول جديدة فاضية.
        val rowsAfter = dumpTables(raw(), skipColumns = setOf("is_adjustment"))
            .filterKeys { it in rowsBefore.keys }
        assertEquals(rowsBefore, rowsAfter)

        // ٤. الباك أب اللي اتاخد من ملف ١٣ يترجع على ١٤ من غير فقد.
        val restored = open(restoredName)
        val report = DatabaseBackup.restore(restored.openHelper.writableDatabase, backupJson)
        assertEquals("الباك أب جاي من ١٣", 13, report.fromVersion)
        assertEquals(
            "والملف اللي استقبله $HAZMNY_SCHEMA_VERSION",
            HAZMNY_SCHEMA_VERSION,
            report.toVersion
        )
        assertTrue("مفيش جدول اتساب", report.skippedTables.isEmpty())
        assertTrue("مفيش عمود اتشال", report.droppedColumns.isEmpty())
        before.rows.filterValues { it > 0 }.forEach { (table, n) ->
            assertEquals("جدول $table رجع بنفس عدد صفوفه", n, report.rowCounts[table] ?: 0)
        }
        val restoredDump = dumpTables(
            restored.openHelper.writableDatabase,
            skipColumns = setOf("is_adjustment")
        )
        rowsBefore.forEach { (table, rows) ->
            assertEquals("جدول $table رجع زي ما كان", rows, restoredDump[table])
        }
        restored.close()

        val note = "الباك أب: من إصدار ${report.fromVersion} إلى ${report.toVersion} · " +
            "جداول رجعت: ${report.rowCounts.size} · جداول اتسابت: ${report.skippedTables.size}"
        writeEvidence(before, after, note)

        // وقيم الشهر الحالي تتقرأ تاني بنفس الأرقام من غير ما يتقفل.
        val month = requireNotNull(repository.getLatestMonth())
        assertFalse("الشهر لسه مفتوح بعد الترقية", month.isClosed)
        assertEquals(1_200_000L, month.salaryAmount)
        assertEquals(25, month.salaryDay)
        assertNotNull(repository.getMonthSummary(month.id))
    }
}
