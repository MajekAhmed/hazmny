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
 * الترقية ١٤→١٥ على ملف بشكل ١٤: جدولين جداد بس، ومفيش صف قديم بيتغيّر.
 *
 * The file is built by the app, then rewound to the v14 shape (the two wallet tables do
 * not exist, user_version 14) and opened again the way the release build opens his file.
 */
@RunWith(AndroidJUnit4::class)
class WalletMigration15Test {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val databaseName = "hazmny-wallet-14-15.db"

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
    fun aVersion14FileKeepsEveryRowAndGainsTheWallets() = runBlocking {
        database.envelopeDao().insertAll(
            Envelope(name = "ظرف البيت", kind = Envelope.KIND_VARIABLE)
        )
        val monthId = repository.createMonth(2027, 1, salaryPiastres = 1_000_000L, payday = 25)
        val row = repository.getMonthEnvelopes(monthId).first()
        repository.setEnvelopeAllocation(row.id, 500_000L)
        repository.addEnvelopeEntry(row.id, "بقالة", 120_000L, LocalDate.of(2027, 2, 3), "cash")

        val beforeRemaining = repository.getEnvelopeRemaining(row.id, 500_000L)
        val beforeEntries = repository.getEnvelopeEntries(row.id).size

        // شكل ١٤: مفيش جداول محافظ.
        val raw = database.openHelper.writableDatabase
        raw.execSQL("DROP TABLE IF EXISTS `WalletTransfer`")
        raw.execSQL("DROP TABLE IF EXISTS `WalletOpening`")
        raw.execSQL("PRAGMA user_version = 14")
        assertEquals(14, raw.version)
        database.close()

        database = open()
        repository = HazmnyRepository(database)
        assertEquals("الترقية وصلت ١٥", 15, database.openHelper.writableDatabase.version)

        assertEquals(beforeEntries, repository.getEnvelopeEntries(row.id).size)
        assertEquals(beforeRemaining, repository.getEnvelopeRemaining(row.id, 500_000L))

        // والجداول الجديدة شغالة. السريان بعد مصروف «بقالة» (٣ فبراير) عشان يبقى
        // جوّه الرصيد الافتتاحي، والتحويل بعده عشان يتحسب.
        repository.setWalletOpenings(
            mapOf(Wallet.CASH to 100_000L, Wallet.BANK to 0L, Wallet.CARD to 0L),
            asOf = LocalDate.of(2027, 2, 4)
        )
        repository.addWalletTransfer(
            Wallet.BANK, Wallet.CASH, 50_000L, LocalDate.of(2027, 2, 5)
        )
        val cash = repository.walletBalances().first { it.wallet == Wallet.CASH }
        assertTrue("المحفظة بتتحسب بعد الترقية", cash.piastres == 150_000L)
    }
}
