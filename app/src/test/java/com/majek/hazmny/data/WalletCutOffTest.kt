package com.majek.hazmny.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * تاريخ سريان الأرصدة: اللي قبله جوّه الرقم اللي كتبه، واللي بعده هو اللي بيحرّك المحفظة.
 *
 * Real rows in a real database: an opening balance as of today, an expense dated inside
 * that day (must not move a wallet), an expense dated after it (must move the wallet and
 * the envelope), a transfer (moves money, never the envelope), and a wallet that goes
 * negative because he spent money that was not there.
 */
@RunWith(AndroidJUnit4::class)
class WalletCutOffTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private lateinit var context: Context

    private val today = LocalDate.of(2027, 1, 20)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun balance(wallet: Wallet): Long = runBlocking {
        repository.walletBalances().first { it.wallet == wallet }.piastres
    }

    private suspend fun seedMonth(): Long {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 500_000L)
        return row.id
    }

    @Test
    fun anExpenseInsideTheOpeningBalanceMovesTheEnvelopeAndNotTheWallet() = runBlocking {
        val monthEnvelopeId = seedMonth()
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 200_000L, Wallet.BANK to 1_000_000L, Wallet.CARD to 0L),
            asOf = today
        )

        // مصروف بتاريخ النهاردة نفسه: جوّه الرصيد اللي كتبه.
        repository.addEnvelopeEntry(monthEnvelopeId, "بقالة", 50_000L, today, PaymentMethod.CASH)

        assertEquals("الكاش مامشيش، المصروف جوّه الرصيد", 200_000L, balance(Wallet.CASH))
        assertEquals(
            "بس الظرف اتحمّل بيه",
            450_000L,
            repository.getEnvelopeRemaining(monthEnvelopeId, 500_000L)
        )
    }

    @Test
    fun anExpenseAfterTheCutOffMovesBothTheWalletAndTheEnvelope() = runBlocking {
        val monthEnvelopeId = seedMonth()
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 200_000L, Wallet.BANK to 1_000_000L, Wallet.CARD to 0L),
            asOf = today
        )

        repository.addEnvelopeEntry(
            monthEnvelopeId, "خضار", 50_000L, today.plusDays(1), PaymentMethod.CASH
        )

        assertEquals(150_000L, balance(Wallet.CASH))
        assertEquals(450_000L, repository.getEnvelopeRemaining(monthEnvelopeId, 500_000L))
    }

    @Test
    fun aTransferMovesMoneyAndNeverTouchesTheEnvelope() = runBlocking {
        val monthEnvelopeId = seedMonth()
        // السريان بعد بداية الشهر (٢٥ يناير)، فالمرتب جوّه الرصيد الافتتاحي
        // ومابيتحسبش تاني — عشان الاختبار يقيس أثر التحويل لوحده.
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 0L, Wallet.BANK to 1_000_000L, Wallet.CARD to 0L),
            asOf = LocalDate.of(2027, 1, 26)
        )

        repository.addWalletTransfer(
            from = Wallet.BANK,
            to = Wallet.CASH,
            amountPiastres = 500_00L,
            date = LocalDate.of(2027, 1, 27),
            note = "سحب للصرف",
            monthEnvelopeId = monthEnvelopeId
        )

        assertEquals(500_00L, balance(Wallet.CASH))
        assertEquals(950_000L, balance(Wallet.BANK))
        assertEquals(
            "التحويل مابيخصمش من الظرف",
            500_000L,
            repository.getEnvelopeRemaining(monthEnvelopeId, 500_000L)
        )
    }

    @Test
    fun aWalletGoesNegativeInsteadOfBlockingTheExpense() = runBlocking {
        val monthEnvelopeId = seedMonth()
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 10_000L, Wallet.BANK to 0L, Wallet.CARD to 0L),
            asOf = today
        )

        repository.addEnvelopeEntry(
            monthEnvelopeId, "عشاء", 15_000L, today.plusDays(1), PaymentMethod.CASH
        )

        val cash = repository.walletBalances().first { it.wallet == Wallet.CASH }
        assertEquals(-5_000L, cash.piastres)
        assertTrue("المحفظة بتقول إنها بالسالب", cash.isNegative)
    }

    @Test
    fun theSalaryLandsInTheBankOnlyAfterTheCutOff() = runBlocking {
        seedMonth()
        // الشهر بدأ ٢٥ يناير: الراتب قبل تاريخ السريان (٢٠ يناير)؟ لأ، بعده — فبيتحسب.
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 0L, Wallet.BANK to 0L, Wallet.CARD to 0L),
            asOf = LocalDate.of(2027, 1, 24)
        )
        assertEquals(1_000_000L, balance(Wallet.BANK))

        // ولو السريان بعد بداية الشهر، الراتب ده جوّه الرصيد ومابيتحسبش تاني.
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 0L, Wallet.BANK to 100_000L, Wallet.CARD to 0L),
            asOf = LocalDate.of(2027, 1, 26)
        )
        assertEquals(100_000L, balance(Wallet.BANK))
    }

    @Test
    fun spendingWithNoPaymentMethodStaysVisibleAndOutOfEveryWallet() = runBlocking {
        val monthEnvelopeId = seedMonth()
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 200_000L, Wallet.BANK to 0L, Wallet.CARD to 0L),
            asOf = today
        )
        repository.addEnvelopeEntry(
            monthEnvelopeId, "مش فاكر", 30_000L, today.plusDays(1), paymentMethod = null
        )

        assertEquals(200_000L, balance(Wallet.CASH))
        val (count, total) = repository.unspecifiedWalletSpend()
        assertEquals(1, count)
        assertEquals(30_000L, total)
    }
}
