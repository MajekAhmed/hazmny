package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.HAZMNY_SCHEMA_VERSION
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الترقية ١٥→١٦: عمود `envelope_id` بيتضاف على `OnlineObligation`، وكل صف موجود بياخده
 * NULL — يعني التزام بره الأظرف زي ما هو بالحرف. مفيش رقم بيتغيّر لوحده، والتحويل بيحصل
 * بقرار صف صف بعدين.
 *
 * The file is built by the app, then rewound to the v15 shape (the column does not exist,
 * user_version 15) and opened again the way the release build opens his file.
 */
@RunWith(AndroidJUnit4::class)
class ChargedBillMigration16Test {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val databaseName = "hazmny-charged-bill-15-16.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = open()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(databaseName)
    }

    private fun open(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.allMigrations)
            .allowMainThreadQueries()
            .build()

    @Test
    fun aVersion15FileKeepsEveryBillAndGainsTheColumnAsNull() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف المرافق", kind = Envelope.KIND_ITEMS)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_00L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 600_00L)
        repository.createOnlineObligation(
            name = "غاز",
            amountPiastres = 100_00L,
            category = "مرافق",
            paymentTool = "نقدي"
        )
        val beforeDue = repository.getMonthSummary(monthId).onlineDue
        val beforeRemaining = repository.getMonthSummary(monthId).remaining
        assertEquals("الفاتورة محسوبة قبل الترقية", 100_00L, beforeDue)

        // شكل ١٥: نفس الجدول من غير العمود الجديد. الجدول بيتعاد بناه بنفس الأعمدة
        // ونفس الفهارس اللي Room بيعرفها، عشان الفحص بعد الترقية يبقى حقيقي.
        val raw = database.openHelper.writableDatabase
        // المفتاح الأجنبي بيخلّي DROP TABLE يمسح صفوف الدفع المرتبطة (CASCADE)، فالملف
        // كان بيتمسح بدل ما يترجّع لشكل ١٥. بيتقفل هنا وبيترجع بعده.
        raw.execSQL("PRAGMA foreign_keys = OFF")
        raw.execSQL(
            "CREATE TABLE `OnlineObligation_v15` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `amount` INTEGER NOT NULL, `category` TEXT NOT NULL, " +
                "`payment_tool` TEXT NOT NULL, `start_date` INTEGER, `end_date` INTEGER, " +
                "`priority` INTEGER NOT NULL, `reminder_at` INTEGER, " +
                "`is_active` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, `deleted_at` INTEGER)"
        )
        raw.execSQL(
            "INSERT INTO `OnlineObligation_v15` SELECT `id`, `name`, `amount`, `category`, " +
                "`payment_tool`, `start_date`, `end_date`, `priority`, `reminder_at`, " +
                "`is_active`, `created_at`, `updated_at`, `deleted_at` FROM `OnlineObligation`"
        )
        raw.execSQL("DROP TABLE `OnlineObligation`")
        raw.execSQL("ALTER TABLE `OnlineObligation_v15` RENAME TO `OnlineObligation`")
        raw.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_OnlineObligation_is_active` " +
                "ON `OnlineObligation` (`is_active`)"
        )
        raw.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_OnlineObligation_deleted_at` " +
                "ON `OnlineObligation` (`deleted_at`)"
        )
        raw.execSQL("PRAGMA foreign_keys = ON")
        raw.execSQL("PRAGMA user_version = 15")
        assertEquals(15, raw.version)
        database.close()

        database = open()
        repository = HazmnyRepository(database)
        assertEquals(
            "الترقية وصلت آخر إصدار",
            HAZMNY_SCHEMA_VERSION,
            database.openHelper.writableDatabase.version
        )

        // الصف فضل زي ما هو، والعمود الجديد NULL، والأرقام ماتغيرتش.
        val obligations = repository.getOnlineObligations()
        assertEquals(1, obligations.size)
        assertEquals("غاز", obligations.first().name)
        assertNull("العمود الجديد بيبدأ NULL", obligations.first().envelopeId)
        val summary = repository.getMonthSummary(monthId)
        assertEquals("الفاتورة لسه بره الأظرف", beforeDue, summary.onlineDue)
        assertEquals("المتبقي زي ما هو", beforeRemaining, summary.remaining)
        assertTrue("مصروف الأظرف لسه صفر", summary.cashSpent == 0L)
    }
}
