package com.majek.hazmny.startup

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The v10 -> v11 migration: every spend can say how it was paid.
 *
 * A v10 file is built from the exported schema - the shape a phone has today - with one
 * spend, one extra and one online bill in it, then opened by today's code. The rows must
 * survive with no payment method set: nobody said how money already spent was paid, and a
 * migration that guessed would put a wrong figure on the card screen.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PaymentMethodMigrationTest {

    private val databaseName = "payment-method-migration-test"
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun aVersionTenFileKeepsItsSpendsAndLeavesTheirPaymentMethodEmpty() {
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        val schema = JSONObject(
            javaClass.classLoader!!
                .getResourceAsStream("com.majek.hazmny.data.database.AppDatabase/10.json")!!
                .bufferedReader()
                .readText()
        ).getJSONObject("database")
        val raw = SQLiteDatabase.openOrCreateDatabase(path, null)
        val entities = schema.getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val table = entity.getString("tableName")
            raw.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (i in 0 until indices.length()) {
                raw.execSQL(
                    indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", table)
                )
            }
        }
        // The smallest month that can hold a spend: a closed month, its envelope and its rows.
        raw.execSQL(
            "INSERT INTO `Month` (`id`, `month`, `year`, `salary_amount`, `salary_day`, " +
                "`is_closed`, `created_at`, `updated_at`) VALUES " +
                "(1, 11, 2026, 800000, 25, 1, 1763000000000, 1763000000000)"
        )
        raw.execSQL(
            "INSERT INTO `MonthEnvelope` (`id`, `month_id`, `envelope_id`, `allocated_amount`, " +
                "`created_at`, `updated_at`) VALUES " +
                "(1, 1, 1, 200000, 1763000000000, 1763000000000)"
        )
        raw.execSQL(
            "INSERT INTO `EnvelopeEntry` (`id`, `month_envelope_id`, `description`, `amount`, " +
                "`date`, `created_at`, `updated_at`) VALUES " +
                "(1, 1, 'سوبر ماركت', 85000, 1794873600000, 1794873600000, 1794873600000)"
        )
        raw.execSQL(
            "INSERT INTO `EnvelopeItem` (`id`, `month_envelope_id`, `name`, `amount`, " +
                "`is_paid`, `sort_order`, `created_at`, `updated_at`) VALUES " +
                "(1, 1, 'بقالة', 120000, 0, 0, 1794873600000, 1794873600000)"
        )
        raw.execSQL(
            "INSERT INTO `ExtraExpense` (`id`, `month_id`, `description`, `amount`, `date`, " +
                "`created_at`, `updated_at`) VALUES " +
                "(1, 1, 'تصليح المصعد', 30000, 1794873600000, 1794873600000, 1794873600000)"
        )
        raw.execSQL(
            "INSERT INTO `OnlineObligation` (`id`, `name`, `amount`, `category`, " +
                "`payment_tool`, `priority`, `is_active`, `created_at`, `updated_at`) VALUES " +
                "(1, 'الإنترنت', 19000, 'utilities', 'card', 0, 1, 1763000000000, 1763000000000)"
        )
        raw.execSQL(
            "INSERT INTO `MonthOnlinePayment` (`id`, `month_id`, `obligation_id`, `amount_paid`, " +
                "`is_paid`, `created_at`, `updated_at`) VALUES " +
                "(1, 1, 1, 19000, 1, 1763000000000, 1763000000000)"
        )
        raw.execSQL("PRAGMA user_version = 10")
        raw.close()

        val database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                AppDatabase.MIGRATION_10_11,
                AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12
            )
            .build()
        try {
            val db = database.openHelper.readableDatabase
            listOf("EnvelopeEntry", "ExtraExpense", "MonthOnlinePayment", "EnvelopeItem")
                .forEach { table ->
                db.query("SELECT `payment_method` FROM `$table`").use { cursor: Cursor ->
                    assertEquals("$table must keep its row", 1, cursor.count)
                    cursor.moveToFirst()
                    assertNull(
                        "$table must not guess a payment method for money already spent",
                        cursor.getString(0)
                    )
                }
            }
        } finally {
            database.close()
        }
    }
}
