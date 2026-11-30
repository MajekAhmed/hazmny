package com.majek.hazmny.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthOnlinePaymentDao
import com.majek.hazmny.data.database.dao.OnlineObligationDao
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.HazmnyTypeConverters
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation

/**
 * The single Room database of the app: seven tables, 100% offline.
 * The schema JSON is exported to `app/schemas` so every migration is reviewable
 * (AGENTS.md §4: schema changes only via documented migrations).
 */
@Database(
    entities = [
        Month::class,
        OnlineObligation::class,
        MonthOnlinePayment::class,
        Envelope::class,
        MonthEnvelope::class,
        EnvelopeEntry::class,
        ExtraExpense::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(HazmnyTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun monthDao(): MonthDao

    abstract fun onlineObligationDao(): OnlineObligationDao

    abstract fun monthOnlinePaymentDao(): MonthOnlinePaymentDao

    abstract fun envelopeDao(): EnvelopeDao

    abstract fun monthEnvelopeDao(): MonthEnvelopeDao

    abstract fun envelopeEntryDao(): EnvelopeEntryDao

    abstract fun extraExpenseDao(): ExtraExpenseDao

    companion object {
        private const val DATABASE_NAME = "hazmny_database"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { INSTANCE = it }
            }
        }

        /** Test-only helper: drops the singleton so a fresh file can be created. */
        fun destroyInstance() {
            INSTANCE = null
        }
    }
}
