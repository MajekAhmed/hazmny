package com.majek.hazmny.data.legacy

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * What the 1.2 app can hand us, read from the file it writes in الإعدادات → احفظ نسخة (JSON).
 *
 * 1.2 kept everything in two keys of its own storage: a flat list of transactions and a
 * settings object. It had no envelopes, no installments, no salary and no closed months, so
 * nothing of that kind can appear in a file it writes. The reader accepts exactly the two
 * shapes the old app itself accepts (a wrapper object, or a bare array of transactions) and
 * drops a row it cannot read rather than guessing at it, the same way 1.2 did.
 */
data class LegacyTx(
    val id: String,
    /** Pounds in the file, piastres here: the new app stores integer piastres. */
    val amountPiastres: Long,
    val categoryKey: String,
    val note: String,
    val date: LocalDate,
    val timestamp: Long,
    /** True on the sample rows 1.2 could seed. Never imported unless asked for. */
    val isDemo: Boolean
) {
    val categoryLabel: String get() = LegacyCategories.labelOf(categoryKey)
}

/** The three settings of 1.2's that change what the numbers mean. */
data class LegacySettings(
    val currency: String,
    /** The day his month starts: 1..28. Anything else is clamped, as 1.2 clamped it. */
    val monthStart: Int,
    /** True when the phone was left holding 1.2's sample data rather than his own. */
    val demo: Boolean
)

data class LegacyBackup(
    val settings: LegacySettings,
    val txs: List<LegacyTx>,
    /** Rows the file had that could not be read. Reported, never silently swallowed. */
    val droppedRows: Int,
    val exportedAt: String?
) {
    val totalPiastres: Long get() = txs.sumOf { it.amountPiastres }
    val demoRows: Int get() = txs.count { it.isDemo }
}

/** A file that is not a 1.2 backup, with the reason in words he could read. */
class LegacyBackupException(message: String) : Exception(message)

object LegacyBackupReader {

    /** 1.2's own category names, in its own words, so an imported row keeps its label. */
    private val labels = mapOf(
        "food" to "أكل وشرب",
        "transport" to "مواصلات",
        "bills" to "فواتير ومرافق",
        "home" to "البيت",
        "health" to "صحة",
        "shopping" to "تسوق",
        "fun" to "ترفيه",
        "kids" to "الأولاد",
        "other" to "أخرى",
        // The sheet era's categories: no longer offered in 1.2, still on old rows.
        "house" to "مصروف البيت",
        "personal" to "مصاريف شخصية",
        "extra" to "مصاريف اضافية",
        "card" to "كارد المشتريات"
    )

    fun labelOf(key: String): String = labels[key] ?: labels.getValue("other")

    fun parse(text: String): LegacyBackup {
        val body = text.trim()
        // A file the phone handed us but that came back empty is a reading problem, not a
        // wrong file, and saying which one it is saves a round trip.
        if (body.isEmpty()) {
            throw LegacyBackupException("الملف فاضي: مقدرتش أقرا منه ولا حرف")
        }
        val root = try {
            JSONObject(if (body.startsWith("[")) "{\"txs\":$body}" else body)
        } catch (error: Exception) {
            throw LegacyBackupException("الملف مش نسخة احتياطية من حزمني: مش مقروء")
        }

        // The size goes in the message: it is the one thing that tells a wrong file in
        // التنزيلات apart from a file that was cut short on the way to the phone.
        val raw: JSONArray = root.optJSONArray("txs")
            ?: throw LegacyBackupException(noTransactionsMessage(root, body))

        val settings = readSettings(root.optJSONObject("settings"))
        var dropped = 0
        val txs = ArrayList<LegacyTx>(raw.length())
        for (index in 0 until raw.length()) {
            val row = raw.optJSONObject(index)
            val tx = row?.let { readTx(it, index) }
            if (tx == null) dropped++ else txs.add(tx)
        }

        return LegacyBackup(
            settings = settings,
            txs = txs,
            droppedRows = dropped,
            exportedAt = root.optString("at").takeIf { it.isNotBlank() }
        )
    }

    /**
     * Why a file that parsed as JSON still has no transactions in it.
     *
     * The app's own backup is a Hazmny file too: version 2 writes kind «hazmny-backup» with a
     * «months» tree and no «txs» at all. Telling him that file is «not a Hazmny backup» is
     * wrong, and it sends him looking for a fault in a file that is fine. It belongs on the
     * restore screen, so the message says which screen.
     */
    private fun noTransactionsMessage(root: JSONObject, body: String): String {
        val kind = root.optString("kind")
        val fromThisApp = kind == "hazmny-backup" || (kind.isEmpty() && root.has("months"))
        return if (fromThisApp) {
            "الملف ده نسخة احتياطية من النسخة الجديدة من حزمني، مش من النسخة القديمة. " +
                "من الإعدادات اختار «استرجاع من نسخة احتياطية». (${body.length} حرف مقروء)"
        } else {
            "الملف مش نسخة احتياطية من حزمني: مفيش حركات فيه (${body.length} حرف مقروء)"
        }
    }

    private fun readSettings(raw: JSONObject?): LegacySettings = LegacySettings(
        currency = raw?.optString("currency")?.takeIf { it.isNotBlank() } ?: "EGP",
        monthStart = (raw?.optInt("monthStart", 1) ?: 1).coerceIn(1, 28),
        demo = raw?.optBoolean("demo", false) ?: false
    )

    /**
     * One row, or null when the row cannot be read. A row needs an amount and a date, which
     * is the same bar 1.2 held its own backups to; everything else has a safe default.
     */
    private fun readTx(row: JSONObject, index: Int): LegacyTx? {
        if (!row.has("amount") || row.isNull("amount")) return null
        val amount = row.optDouble("amount", Double.NaN)
        if (amount.isNaN() || amount <= 0.0) return null

        val rawDate = row.optString("date", "")
        val date = parseDate(rawDate) ?: return null

        return LegacyTx(
            id = row.optString("id").takeIf { it.isNotBlank() } ?: "legacy-$index",
            amountPiastres = Math.round(amount * 100.0),
            categoryKey = row.optString("cat").takeIf { it.isNotBlank() } ?: "other",
            note = row.optString("note", "").trim(),
            date = date,
            timestamp = row.optLong("ts", 0L),
            isDemo = row.optBoolean("demo", false)
        )
    }

    /** 1.2 wrote "YYYY-MM-DD"; anything after the tenth character is ignored. */
    private fun parseDate(raw: String): LocalDate? {
        val head = raw.take(10)
        if (head.length != 10) return null
        return try {
            LocalDate.parse(head)
        } catch (error: Exception) {
            null
        }
    }
}

/** Kept beside the reader so a plan can name a category without importing the reader. */
object LegacyCategories {
    fun labelOf(key: String): String = LegacyBackupReader.labelOf(key)
}
