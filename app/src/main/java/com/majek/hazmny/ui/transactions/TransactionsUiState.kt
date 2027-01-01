package com.majek.hazmny.ui.transactions

import java.time.LocalDate

/** Which rows المعاملات shows: everything, envelope spends, extras, or online bills. */
enum class TransactionFilter { All, Envelopes, Extras, Online }

/** Where a row came from: an envelope, an extra expense, or an online bill. */
enum class TransactionKind { Envelope, Extra, Online }

/** One row in المعاملات: a spend inside an envelope, or an extra expense. */
data class TransactionRow(
    val id: Long,
    val description: String,
    /** The envelope's name; null for an extra expense, which belongs to no envelope. */
    val envelopeName: String?,
    val date: LocalDate,
    val amountPiastres: Long,
    val kind: TransactionKind,
    val iconKey: String? = null,
    val colorKey: String? = null,
    /** الشهر اللي الحركة بتاعته: التعديل بيمشي عليه عشان يعرف الشهر مقفول ولا لأ. */
    val monthId: Long = 0L,
    /** The month this spend belongs to, printed as a header when the list spans months. */
    val monthLabel: String = ""
)

/** One month's slice of the list, with its own total. */
data class TransactionMonthGroup(
    val label: String,
    val rows: List<TransactionRow>
) {
    val totalPiastres: Long get() = rows.sumOf { it.amountPiastres }
}

/** Everything المعاملات draws. */
data class TransactionsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** Type, message and stack top of whatever failed. */
    val errorDetail: String? = null,
    val hasMonth: Boolean = false,
    val monthLabel: String = "",
    val filter: TransactionFilter = TransactionFilter.All,
    /** What he typed in the search field; empty means everything. */
    val query: String = "",
    val rows: List<TransactionRow> = emptyList(),
    /** الحركة اللي بيتعدّل عليها، أو null والشيت مقفول. */
    val editing: TransactionRow? = null,
    val editDescription: String = "",
    val editAmountText: String = "",
    val editError: Boolean = false
) {
    /** The rows the chips and the search leave visible. */
    val visibleRows: List<TransactionRow>
        get() {
            val byKind = when (filter) {
                TransactionFilter.All -> rows
                TransactionFilter.Envelopes -> rows.filter { it.kind == TransactionKind.Envelope }
                TransactionFilter.Extras -> rows.filter { it.kind == TransactionKind.Extra }
                TransactionFilter.Online -> rows.filter { it.kind == TransactionKind.Online }
            }
            val needle = query.trim()
            if (needle.isEmpty()) return byKind
            return byKind.filter { it.matches(needle) }
        }

    val totalPiastres: Long get() = visibleRows.sumOf { it.amountPiastres }

    /**
     * [visibleRows] broken into months, newest first. A single-month list comes back as one
     * group, so the screen draws the same way whether or not the rows span months.
     */
    val monthGroups: List<TransactionMonthGroup>
        get() {
            val groups = LinkedHashMap<String, MutableList<TransactionRow>>()
            visibleRows.forEach { row ->
                groups.getOrPut(row.monthLabel) { mutableListOf() }.add(row)
            }
            return groups.map { (label, rows) -> TransactionMonthGroup(label, rows) }
        }

    /** True while he is looking for something and nothing matched it. */
    val noSearchResults: Boolean get() = query.isNotBlank() && visibleRows.isEmpty()
}

/**
 * A row matches when the words he typed are in its description or in the envelope it came
 * from, because that is how he thinks of a spend: "كهربا" is the description, "البيت" is the
 * envelope. Diacritics are ignored so a word typed without them still finds one written with.
 */
private fun TransactionRow.matches(needle: String): Boolean {
    val haystack = (description + " " + (envelopeName ?: "")).stripArabicDiacritics()
    return haystack.contains(needle.stripArabicDiacritics(), ignoreCase = true)
}

private val ARABIC_DIACRITICS = Regex("[\\u064B-\\u0652\\u0670\\u0640]")

private fun String.stripArabicDiacritics(): String = replace(ARABIC_DIACRITICS, "")
