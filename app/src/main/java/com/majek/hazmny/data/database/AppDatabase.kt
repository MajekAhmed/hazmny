package com.majek.hazmny.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import com.majek.hazmny.data.database.entities.TypeConverters
import java.time.LocalDate

@Database(
    entities = [
        Month::class,
        OnlineObligation::class,
        MonthOnlinePayment::class,
        Envelope::class,
        MonthEnvelope::class,
        EnvelopeEntry::class,
        ExtraExpense::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun monthDao(): MonthDao
    abstract fun onlineObligationDao(): OnlineObligationDao
    abstract fun monthOnlinePaymentDao(): MonthOnlinePaymentDao
    abstract fun envelopeDao(): EnvelopeDao
    abstract fun monthEnvelopeDao(): MonthEnvelopeDao
    abstract fun envelopeEntryDao(): EnvelopeEntryDao
    abstract fun extraExpenseDao(): ExtraExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hazmny_database"
                )
                    .addTypeConverter(TypeConverters::class.java)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // يمكن إضافة البيانات الأولية هنا مستقبلاً
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun destroyInstance() {
            INSTANCE = null
        }
    }

    //igrations مستقبلاً تُضاف هنا عند تغيير المخطط
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // لا شيء في الإصدار 1
        }
    }
}

/**
 *कारी 클래스로 تمرير التاريخ بين Repository و DAOs.
 */
sealed class MonthResult {
    data class Success(val month: Month) : MonthResult()
    data class Error(val exception: Exception) : MonthResult()
    object NotFound : MonthResult()
}