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
    val colorKey: String? = null
)

/** Everything المعاملات draws. */
data class TransactionsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** Type, message and stack top of whatever failed. */
    val errorDetail: String? = null,
    val hasMonth: Boolean = false,
    val monthLabel: String = "",
    val filter: TransactionFilter = TransactionFilter.All,
    val rows: List<TransactionRow> = emptyList()
) {
    /** The rows the chips leave visible. */
    val visibleRows: List<TransactionRow>
        get() = when (filter) {
            TransactionFilter.All -> rows
            TransactionFilter.Envelopes -> rows.filter { it.kind == TransactionKind.Envelope }
            TransactionFilter.Extras -> rows.filter { it.kind == TransactionKind.Extra }
            TransactionFilter.Online -> rows.filter { it.kind == TransactionKind.Online }
        }

    val totalPiastres: Long get() = visibleRows.sumOf { it.amountPiastres }
}
