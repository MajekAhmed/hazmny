package com.majek.hazmny.data.backup

/**
 * Turns the row counts of a backup into the one line he reads: «٣ شهور · ٧ عمليات · ٣ بنود».
 *
 * The counts come from the file itself, so the line can never promise more than the backup
 * holds. Tables the app does not know about are left out rather than printed as raw names.
 */
object BackupSummary {

    /** The order he thinks in: months first, then what lives inside them. */
    private val LABELS: List<Pair<String, String>> = listOf(
        "Month" to "شهور",
        "MonthEnvelope" to "أظرف",
        "EnvelopeEntry" to "عمليات",
        "EnvelopeItem" to "بنود",
        "ExtraExpense" to "مصاريف إضافية",
        "OnlineObligation" to "التزامات",
        "MonthOnlinePayment" to "دفعات",
        "IncomeSource" to "مصادر دخل",
        "MonthIncome" to "دخول الشهر",
        "Envelope" to "أظرف محفوظة"
    )

    /** "" when nothing is counted, so the caller can fall back to a plain sentence. */
    fun describe(counts: Map<String, Int>): String =
        LABELS.mapNotNull { (table, label) ->
            val count = counts[table] ?: 0
            if (count <= 0) null else "$count $label"
        }.joinToString(" · ")

    /** The name the safety copy and the shared file carry. */
    fun fileName(date: java.time.LocalDate): String = "hazmny-backup-$date.json"
}
