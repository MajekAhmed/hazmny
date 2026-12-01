package com.majek.hazmny.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Documented Room migrations (AGENTS.md §4).
 *
 * ## v1 → v2 (fixed obligations can be paid in cash)
 * The owner's model has three kinds of money leaving the salary: a fixed
 * obligation paid once (online *or* cash), an envelope reserved for spending
 * during the month, and an extra expense paid from what is left.
 *
 * v2 adds `payment_method` (TEXT, `ONLINE` / `CASH`) to:
 * - `OnlineObligation`: the default of the standing item.
 * - `MonthOnlinePayment`: a snapshot per month, so changing an obligation later
 *   never rewrites history (PROJECT.md §6).
 *
 * Table names stay `OnlineObligation` / `MonthOnlinePayment`: renaming a parent
 * table on the SQLite shipped with API 26 does not rewrite child foreign keys.
 * Both statements are additive, so no financial data is touched.
 */
object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE OnlineObligation ADD COLUMN payment_method TEXT NOT NULL DEFAULT 'ONLINE'",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_OnlineObligation_payment_method " +
                    "ON OnlineObligation (payment_method)",
            )
            db.execSQL(
                "ALTER TABLE MonthOnlinePayment ADD COLUMN payment_method TEXT NOT NULL DEFAULT 'ONLINE'",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_MonthOnlinePayment_payment_method " +
                    "ON MonthOnlinePayment (payment_method)",
            )
        }
    }
}
