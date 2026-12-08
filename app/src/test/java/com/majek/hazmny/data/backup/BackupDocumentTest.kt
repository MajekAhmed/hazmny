package com.majek.hazmny.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.EnvelopeItem
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.IncomeSource
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthIncome
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * The app's own backup file: every row, in piastres as stored, with nothing recomputed.
 * These tests read the file back with a JSON parser, so a file that is not valid JSON, or
 * that has lost a month's children, fails here rather than on the day he needs it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupDocumentTest {

    private val snapshot = BackupDocument.Snapshot(
        months = listOf(
            Month(id = 7L, month = 11, year = 2026, salaryAmount = 800_000L, salaryDay = 25),
            Month(id = 8L, month = 10, year = 2026, salaryAmount = 750_000L, salaryDay = 25, isClosed = true)
        ),
        envelopeTemplates = listOf(
            Envelope(id = 1L, name = "ظرف مصروف البيت", icon = "home", color = "blue", sortOrder = 0)
        ),
        monthEnvelopes = listOf(
            MonthEnvelope(id = 11L, monthId = 7L, envelopeId = 1L, allocatedAmount = 300_000L)
        ),
        envelopeItems = listOf(
            EnvelopeItem(id = 1L, monthEnvelopeId = 11L, name = "بقالة", amount = 120_000L, isPaid = true,
                paidDate = LocalDate.of(2026, 11, 3))
        ),
        envelopeEntries = listOf(
            EnvelopeEntry(id = 1L, monthEnvelopeId = 11L, description = "سوبر ماركت", amount = 85_000L,
                date = LocalDate.of(2026, 11, 18))
        ),
        onlineObligations = listOf(
            OnlineObligation(id = 3L, name = "الإنترنت", amount = 19_000L, category = "bills", paymentTool = "card")
        ),
        onlinePayments = listOf(
            MonthOnlinePayment(id = 1L, monthId = 7L, obligationId = 3L, amountPaid = 19_000L, isPaid = true)
        ),
        extraExpenses = listOf(
            ExtraExpense(id = 1L, monthId = 7L, description = "تصليح المصعد", amount = 30_000L,
                date = LocalDate.of(2026, 11, 12))
        ),
        incomeSources = listOf(
            IncomeSource(id = 1L, name = "الراتب", isSalary = true),
            IncomeSource(id = 2L, name = "عمل حر")
        ),
        monthIncome = listOf(
            MonthIncome(id = 1L, monthId = 7L, incomeSourceId = 1L, amount = 800_000L),
            MonthIncome(id = 2L, monthId = 7L, incomeSourceId = 2L, amount = 50_000L)
        )
    )

    private fun built(at: LocalDateTime = LocalDateTime.of(2026, 11, 28, 21, 40)): JSONObject =
        JSONObject(BackupDocument.build(snapshot, at))

    @Test
    fun theFileSaysWhatItIsAndWhenItWasMade() {
        val root = built()

        assertEquals("hazmny", root.getString("app"))
        assertEquals("hazmny-backup", root.getString("kind"))
        assertEquals(2, root.getInt("version"))
        assertEquals("2026-11-28T21:40", root.getString("at"))
        assertEquals("EGP", root.getString("currency"))
    }

    @Test
    fun everyRowIsThereAndAmountsArePiastresAsStored() {
        val root = built()
        val months = root.getJSONArray("months")
        assertEquals(2, months.length())

        // Oldest first, so a restored file reads like a history.
        val october = months.getJSONObject(0)
        assertEquals(10, october.getInt("month"))
        assertTrue(october.getBoolean("isClosed"))

        val november = months.getJSONObject(1)
        assertEquals(7L, november.getLong("id"))
        assertEquals(800_000L, november.getLong("salaryAmount"))
        assertEquals(25, november.getInt("salaryDay"))

        val income = november.getJSONArray("income")
        assertEquals(2, income.length())
        assertEquals(850_000L, income.getJSONObject(0).getLong("amount") + income.getJSONObject(1).getLong("amount"))

        val envelope = november.getJSONArray("envelopes").getJSONObject(0)
        assertEquals(300_000L, envelope.getLong("allocatedAmount"))

        val item = envelope.getJSONArray("items").getJSONObject(0)
        assertEquals("بقالة", item.getString("name"))
        assertEquals(120_000L, item.getLong("amount"))
        assertTrue(item.getBoolean("isPaid"))
        assertEquals("2026-11-03", item.getString("paidDate"))

        val entry = envelope.getJSONArray("entries").getJSONObject(0)
        assertEquals(85_000L, entry.getLong("amount"))
        assertEquals("2026-11-18", entry.getString("date"))

        assertEquals(19_000L, november.getJSONArray("online").getJSONObject(0).getLong("amountPaid"))
        assertEquals(30_000L, november.getJSONArray("extras").getJSONObject(0).getLong("amount"))
    }

    @Test
    fun theTemplatesComeTooSoANameSurvivesARestore() {
        val root = built()
        val template = root.getJSONArray("envelopeTemplates").getJSONObject(0)

        assertEquals("ظرف مصروف البيت", template.getString("name"))
        assertEquals("home", template.getString("icon"))
        assertEquals(2, root.getJSONArray("incomeSources").length())
        assertEquals("الإنترنت", root.getJSONArray("onlineObligations").getJSONObject(0).getString("name"))
    }

    @Test
    fun anEmptyAppStillWritesAValidFile() {
        val root = JSONObject(BackupDocument.build(BackupDocument.Snapshot()))

        assertEquals(0, root.getJSONArray("months").length())
        assertEquals(0, root.getJSONArray("envelopeTemplates").length())
        assertFalse(root.isNull("at"))
    }

    @Test
    fun theFileNameIsDatedToTheMinute() {
        assertEquals(
            "hazmny-backup-2026-11-28-21-40.json",
            BackupDocument.fileName(LocalDateTime.of(2026, 11, 28, 21, 40))
        )
    }
}
