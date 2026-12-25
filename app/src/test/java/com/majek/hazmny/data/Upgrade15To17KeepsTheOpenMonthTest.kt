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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الترقية من ١٥ (اللي على موبايل ماجيك) لآخر إصدار: **الشهر المفتوح ما بيتغيّرش**.
 *
 * ده الشرط الوحيد اللي ماجيك قال إنه مهم: التحديث مبيغيّرش حاجة في الشهر اللي هو فيه.
 * الاختبار بيبني شهر حقيقي بأرقامه، بيرجّع الملف لشكل ١٥ بالحرف (من غير عمود الظرف ومن
 * غير جدول السجل)، بيفتحه تاني زي ما التطبيق بيفتحه، وبعدين بيقارن كل رقم قبل وبعد.
 */
@RunWith(AndroidJUnit4::class)
class Upgrade15To17KeepsTheOpenMonthTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val databaseName = "hazmny-upgrade-15-17.db"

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
    fun theOpenMonthSurvivesTheUpgradeUnchanged() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف المرافق", kind = Envelope.KIND_ITEMS)
        )
        val envelopeId = repository.getActiveEnvelopes().first().id
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_00L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 880_00L)
        repository.addEnvelopeItem(monthEnvelopeId = row.id, name = "بند قديم", amountPiastres = 50_00L)

        val gasId = repository.createOnlineObligation(
            name = "غاز",
            amountPiastres = 100_00L,
            category = "مرافق",
            paymentTool = "نقدي"
        )
        val internetId = repository.createOnlineObligation(
            name = "إنترنت",
            amountPiastres = 200_00L,
            category = "اتصالات",
            paymentTool = "حساب بنكي"
        )
        // فاتورة الغاز مدفوعة الشهر ده: الحالة دي لازم تفضل زي ما هي بعد الترقية.
        val gasPayment = repository.getOnlinePaymentsWithNames(monthId)
            .first { it.obligationId == gasId }
        repository.markOnlinePaid(gasPayment.id, paid = true)

        val before = repository.getMonthSummary(monthId)
        val beforeItems = repository.getEnvelopeDetail(row.id)!!.items.map { it.name to it.amount }
        val beforeAllocation = repository.getEnvelopeDetail(row.id)!!.manualAllocatedPiastres
        assertEquals(300_00L, before.onlineDue)
        assertEquals(100_00L, before.onlinePaid)

        rewindToVersion15()
        database.close()

        database = open()
        repository = HazmnyRepository(database)
        assertEquals(
            "الترقية وصلت آخر إصدار",
            HAZMNY_SCHEMA_VERSION,
            database.openHelper.writableDatabase.version
        )

        val after = repository.getMonthSummary(monthId)
        val detail = repository.getEnvelopeDetail(row.id)!!
        assertEquals("نفس التخصيص", beforeAllocation, detail.manualAllocatedPiastres)
        assertEquals("نفس البنود", beforeItems, detail.items.map { it.name to it.amount })
        assertEquals("نفس المستحق", before.onlineDue, after.onlineDue)
        assertEquals("نفس المدفوع", before.onlinePaid, after.onlinePaid)
        assertEquals("نفس المخصص على الشهر", before.cashAllocated, after.cashAllocated)
        assertEquals("نفس المنصرف", before.cashSpent, after.cashSpent)
        assertEquals("نفس المتاح على الرئيسية", before.remaining, after.remaining)
        assertEquals("نفس عدد الالتزامات المدفوعة", before.onlinePaidCount, after.onlinePaidCount)
        assertEquals("نفس عدد الالتزامات", before.onlineTotalCount, after.onlineTotalCount)
        assertEquals("الراتب زي ما هو", before.income, after.income)
        assertEquals(
            "مفيش تحويل اتكتب في السجل من غير سبب",
            0,
            database.billConversionLogDao().count()
        )
        assertEquals(
            "الالتزامات فضلت بره الأظرف زي ما كانت",
            null,
            repository.getOnlineObligations().first { it.id == internetId }.envelopeId
        )
    }

    /**
     * شكل ١٥ بالحرف: مفيش عمود `envelope_id` على الالتزامات، ومفيش جدول سجل تحويل.
     * الجداول بتتعاد بنفس أعمدة Room ونفس الفهارس، والملف بيتقفل ويفتح تاني.
     */
    private fun rewindToVersion15() {
        val raw = database.openHelper.writableDatabase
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
        raw.execSQL("DROP TABLE IF EXISTS `BillConversionLog`")
        raw.execSQL("PRAGMA foreign_keys = ON")
        raw.execSQL("PRAGMA user_version = 15")
        assertEquals(15, raw.version)
    }
}
