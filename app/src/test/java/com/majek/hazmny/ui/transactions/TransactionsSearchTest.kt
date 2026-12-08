package com.majek.hazmny.ui.transactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * البحث في المعاملات: a word he types finds the spend by what it says or by the envelope it
 * came from, and the chips keep working at the same time.
 */
class TransactionsSearchTest {

    private val electricity = TransactionRow(
        id = 1,
        description = "فاتورة الكهربا",
        envelopeName = "ظرف المرافق",
        date = LocalDate.of(2026, 11, 4),
        amountPiastres = 45_000,
        kind = TransactionKind.Envelope
    )

    private val coffee = TransactionRow(
        id = 2,
        description = "قهوة",
        envelopeName = null,
        date = LocalDate.of(2026, 11, 5),
        amountPiastres = 5_000,
        kind = TransactionKind.Extra
    )

    private val net = TransactionRow(
        id = 3,
        description = "النت",
        envelopeName = null,
        date = LocalDate.of(2026, 11, 6),
        amountPiastres = 30_000,
        kind = TransactionKind.Online
    )

    private fun state(query: String, filter: TransactionFilter = TransactionFilter.All) =
        TransactionsUiState(
            isLoading = false,
            filter = filter,
            query = query,
            rows = listOf(electricity, coffee, net)
        )

    @Test
    fun anEmptySearchShowsEverything() {
        assertEquals(3, state("").visibleRows.size)
        assertEquals(3, state("   ").visibleRows.size)
    }

    @Test
    fun aWordFromTheDescriptionFindsIt() {
        val visible = state("الكهربا").visibleRows
        assertEquals(listOf(electricity), visible)
        assertEquals(45_000L, state("الكهربا").totalPiastres)
    }

    @Test
    fun theEnvelopeNameFindsItsRows() {
        assertEquals(listOf(electricity), state("المرافق").visibleRows)
    }

    @Test
    fun diacriticsDoNotHaveToBeTyped() {
        // "الكهربا" without the alef that the stored description may carry
        val stored = electricity.copy(description = "فاتورة الكَهْرَبَاء")
        val rows = TransactionsUiState(rows = listOf(stored), query = "الكهرباء").visibleRows
        assertEquals(1, rows.size)
    }

    @Test
    fun aSearchWithNoMatchSaysSo() {
        val empty = state("سفر")
        assertTrue(empty.visibleRows.isEmpty())
        assertTrue(empty.noSearchResults)
        assertEquals(0L, empty.totalPiastres)
    }

    @Test
    fun theChipsAndTheSearchNarrowTogether() {
        assertEquals(listOf(electricity), state("ا", TransactionFilter.Envelopes).visibleRows)
        assertTrue(state("قهوة", TransactionFilter.Online).visibleRows.isEmpty())
        assertFalse(state("قهوة", TransactionFilter.Extras).visibleRows.isEmpty())
    }
}
