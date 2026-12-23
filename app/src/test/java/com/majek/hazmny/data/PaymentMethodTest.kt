package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.backup.BackupDocument
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * How a spend was paid is remembered, and it never changes a total.
 *
 * A spend he never labelled stays null: nothing is guessed about money already recorded.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PaymentMethodTest {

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
    fun aSpendKeepsTheWayItWasPaidAndTheTotalsDoNotMove() = runBlocking {
        repository.createEnvelope("ظرف مصروف البيت", icon = "home", color = "blue")
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        val monthEnvelopeId = repository.getEnvelopeBalances(monthId).first().monthEnvelopeId

        val before = repository.getMonthSummary(monthId)

        repository.addEnvelopeEntry(
            monthEnvelopeId, "سوبر ماركت", 85_000L, LocalDate.of(2026, 11, 18), PaymentMethod.CARD
        )
        repository.addExtraExpense(
            monthId, "تصليح المصعد", 30_000L, LocalDate.of(2026, 11, 12), PaymentMethod.CASH
        )
        // A key the app does not know is not stored as if it did.
        repository.addEnvelopeEntry(
            monthEnvelopeId, "حاجة قديمة", 5_000L, LocalDate.of(2026, 11, 19), "bitcoin"
        )

        val entries = repository.getEnvelopeEntries(monthEnvelopeId)
        assertEquals("card", entries.first { it.description == "سوبر ماركت" }.paymentMethod)
        assertNull(entries.first { it.description == "حاجة قديمة" }.paymentMethod)
        assertEquals(
            "cash",
            repository.getExtraExpenses(monthId).single().paymentMethod
        )

        // The label is a label: the month's own figures move only by the money that was
        // spent, never by how it was paid.
        val after = repository.getMonthSummary(monthId)
        // 85,000 labelled card and 5,000 with a key the app does not know: both are money
        // that left the envelope, and only the label is dropped.
        assertEquals(before.cashSpent + 90_000L, after.cashSpent)
        assertEquals(before.extraSpent + 30_000L, after.extraSpent)
        assertEquals(
            after.income - after.onlineDue - after.cashAllocated - after.extraSpent,
            after.remaining
        )

        // And the backup file carries it, so a restore does not lose it.
        val json = JSONObject(BackupDocument.build(repository.backupSnapshot()))
        val month = json.getJSONArray("months").getJSONObject(0)
        val entry = month.getJSONArray("envelopes").getJSONObject(0)
            .getJSONArray("entries")
        val cardRow = (0 until entry.length())
            .map { entry.getJSONObject(it) }
            .first { it.getString("description") == "سوبر ماركت" }
        assertEquals("card", cardRow.getString("paymentMethod"))
        assertEquals(
            "cash",
            month.getJSONArray("extras").getJSONObject(0).getString("paymentMethod")
        )
    }

    @Test
    fun markingABillPaidCanSayHowItWasPaid() = runBlocking {
        val obligationId = repository.createOnlineObligation(
            name = "الإنترنت", amountPiastres = 19_000L, category = "utilities", paymentTool = "card"
        )
        val monthId = repository.createMonth(2026, 11, salaryPiastres = 800_000L, payday = 25)
        val payment = repository.getOnlinePaymentsWithNames(monthId)
            .first { it.obligationId == obligationId }

        repository.markOnlinePaid(payment.id, paid = true, paymentMethod = PaymentMethod.CARD)

        val paid = repository.getOnlinePaymentsWithNames(monthId).first { it.id == payment.id }
        assertEquals("card", paid.paymentMethod)
    }
}
