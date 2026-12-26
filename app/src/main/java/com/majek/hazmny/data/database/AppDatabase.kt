package com.majek.hazmny.data.database

import android.content.Context
import com.majek.hazmny.BuildConfig
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.TypeConverters
import com.majek.hazmny.data.database.dao.BillConversionLogDao
import com.majek.hazmny.data.database.dao.CardDao
import com.majek.hazmny.data.database.dao.WalletDao
import com.majek.hazmny.data.database.dao.EnvelopeDao
import com.majek.hazmny.data.database.dao.EnvelopeEntryDao
import com.majek.hazmny.data.database.dao.EnvelopeItemDao
import com.majek.hazmny.data.database.dao.ProfileDao
import com.majek.hazmny.data.database.dao.ExtraExpenseDao
import com.majek.hazmny.data.database.dao.IncomeSourceDao
import com.majek.hazmny.data.database.dao.LegacyImportDao
import com.majek.hazmny.data.database.dao.MonthIncomeDao
import com.majek.hazmny.data.database.dao.MonthDao
import com.majek.hazmny.data.database.dao.MonthEnvelopeDao
import com.majek.hazmny.data.database.dao.MonthOnlinePaymentDao
import com.majek.hazmny.data.database.dao.OnlineObligationDao
import com.majek.hazmny.data.database.entities.BillConversionLog
import com.majek.hazmny.data.database.entities.Card
import com.majek.hazmny.data.database.entities.WalletOpening
import com.majek.hazmny.data.database.entities.WalletTransfer
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.data.database.entities.LegacyImportRow
import com.majek.hazmny.data.database.entities.EnvelopeEntry
import com.majek.hazmny.data.database.entities.EnvelopeItem
import com.majek.hazmny.data.database.entities.ExtraExpense
import com.majek.hazmny.data.database.entities.IncomeSource
import com.majek.hazmny.data.database.entities.MonthIncome
import com.majek.hazmny.data.database.entities.HazmnyTypeConverters
import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.MonthEnvelope
import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import com.majek.hazmny.data.database.entities.Profile

/** The schema version this build writes. Tests compare against it instead of a literal. */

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
        LegacyImportRow::class,
        MonthEnvelope::class,
        EnvelopeEntry::class,
        EnvelopeItem::class,
        ExtraExpense::class,
        IncomeSource::class,
        MonthIncome::class,
        Profile::class,
        Card::class,
        WalletOpening::class,
        WalletTransfer::class,
        BillConversionLog::class
    ],
    version = HAZMNY_SCHEMA_VERSION,
    exportSchema = true
)
@TypeConverters(HazmnyTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun monthDao(): MonthDao

    abstract fun onlineObligationDao(): OnlineObligationDao

    abstract fun monthOnlinePaymentDao(): MonthOnlinePaymentDao

    abstract fun billConversionLogDao(): BillConversionLogDao

    abstract fun envelopeDao(): EnvelopeDao

    abstract fun monthEnvelopeDao(): MonthEnvelopeDao

    abstract fun envelopeEntryDao(): EnvelopeEntryDao

    abstract fun envelopeItemDao(): EnvelopeItemDao

    abstract fun extraExpenseDao(): ExtraExpenseDao

    abstract fun incomeSourceDao(): IncomeSourceDao

    abstract fun monthIncomeDao(): MonthIncomeDao

    abstract fun legacyImportDao(): LegacyImportDao

    abstract fun profileDao(): ProfileDao

    abstract fun cardDao(): CardDao

    abstract fun walletDao(): WalletDao

    companion object {
        private const val DATABASE_NAME = "hazmny_database"

        /**
         * v1 -> v2: envelopes carry the owner's own icon and colour.
         * Both columns are nullable, so every existing envelope keeps working and
         * falls back to the icon and colour inferred from its name.
         */
        /**
         * v2 -> v3: بنود inside each envelope, each with its own value and a paid
         * mark. Additive: existing envelopes simply have no items yet.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `EnvelopeItem` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`month_envelope_id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`is_paid` INTEGER NOT NULL, " +
                        "`paid_date` INTEGER, " +
                        "`sort_order` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER, " +
                        "FOREIGN KEY(`month_envelope_id`) REFERENCES `MonthEnvelope`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_EnvelopeItem_month_envelope_id` ON `EnvelopeItem` (`month_envelope_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_EnvelopeItem_deleted_at` ON `EnvelopeItem` (`deleted_at`)")
            }
        }

        /**
         * v3 -> v4: a repair migration.
         *
         * A debug build shipped a schema whose OnlineObligation table had no `is_active`
         * column while still calling itself version 3, so a database made by it opens
         * "successfully" and then the first query dies with `no such column`. Nothing
         * here can change that file's past, but this adds whatever the table is missing
         * so the app works again without wiping his data.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                repairOnlineObligation(db)
                repairEnvelopeItem(db)
            }

            /**
             * A build shipped this table without `is_active` while still calling itself
             * version 3, so the first query died with `no such column`. Rebuilt in exactly
             * the shape the entity declares, keeping the rows that are there.
             */
            private fun repairOnlineObligation(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(`OnlineObligation`)").use { cursor ->
                    while (cursor.moveToNext()) {
                        columns += cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    }
                }
                if ("is_active" in columns && "deleted_at" in columns) return

                fun column(name: String, fallback: String): String =
                    if (name in columns) "`$name`" else "$fallback AS `$name`"

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `OnlineObligation_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `amount` INTEGER NOT NULL, `category` TEXT NOT NULL, " +
                        "`payment_tool` TEXT NOT NULL, `start_date` INTEGER, `end_date` INTEGER, " +
                        "`priority` INTEGER NOT NULL, `is_active` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `deleted_at` INTEGER)"
                )
                db.execSQL(
                    "INSERT INTO `OnlineObligation_new` " +
                        "(id, name, amount, category, payment_tool, start_date, end_date, priority, is_active, created_at, updated_at, deleted_at) " +
                        "SELECT `id`, `name`, `amount`, `category`, `payment_tool`, " +
                        column("start_date", "NULL") + ", " +
                        column("end_date", "NULL") + ", " +
                        column("priority", "0") + ", " +
                        column("is_active", "1") + ", " +
                        "`created_at`, `updated_at`, " +
                        column("deleted_at", "NULL") +
                        " FROM `OnlineObligation`"
                )
                db.execSQL("DROP TABLE `OnlineObligation`")
                db.execSQL("ALTER TABLE `OnlineObligation_new` RENAME TO `OnlineObligation`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_OnlineObligation_is_active` ON `OnlineObligation` (`is_active`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_OnlineObligation_deleted_at` ON `OnlineObligation` (`deleted_at`)")
            }

            /**
             * The shipped 2->3 migration created بنود without the foreign key and index the
             * entity declares, so every file that came through it disagrees with Room and
             * fails validation. Rebuilt in the declared shape, rows and all.
             */
            private fun repairEnvelopeItem(db: SupportSQLiteDatabase) {
                val hasForeignKey = db.query("PRAGMA foreign_key_list(`EnvelopeItem`)").use {
                    it.count > 0
                }
                if (hasForeignKey) return

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `EnvelopeItem_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`month_envelope_id` INTEGER NOT NULL, `name` TEXT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, `is_paid` INTEGER NOT NULL, `paid_date` INTEGER, " +
                        "`sort_order` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, `deleted_at` INTEGER, " +
                        "FOREIGN KEY(`month_envelope_id`) REFERENCES `MonthEnvelope`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "INSERT INTO `EnvelopeItem_new` " +
                        "(id, month_envelope_id, name, amount, is_paid, paid_date, sort_order, created_at, updated_at, deleted_at) " +
                        "SELECT id, month_envelope_id, name, amount, is_paid, paid_date, sort_order, created_at, updated_at, deleted_at " +
                        "FROM `EnvelopeItem`"
                )
                db.execSQL("DROP TABLE `EnvelopeItem`")
                db.execSQL("ALTER TABLE `EnvelopeItem_new` RENAME TO `EnvelopeItem`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_EnvelopeItem_month_envelope_id` ON `EnvelopeItem` (`month_envelope_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_EnvelopeItem_deleted_at` ON `EnvelopeItem` (`deleted_at`)")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Envelope ADD COLUMN icon TEXT")
                db.execSQL("ALTER TABLE Envelope ADD COLUMN color TEXT")
            }
        }

        /**
         * v4 -> v5: no shape change. The version moves so a debug install can start from
         * a clean file while the release path keeps a version to migrate into.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) = Unit
        }

        /**
         * v5 -> v6: income becomes a table of its own, and بنود get their own icon.
         *
         * Two things, one migration, because they are one schema change and a phone should
         * not have to migrate twice.
         *
         * The بند icon columns are nullable, so every بند already there keeps working and
         * falls back to the icon inferred from its name, exactly as envelopes did in v2.
         *
         * The income tables are new. Every month that already carries a salary keeps it:
         * the salary becomes one income source named with the word the app already used
         * for it, and one row per month carries the amount across. `Month.salary_amount`
         * is left exactly as it was, so this migration only ever adds. Rolling the app
         * back loses nothing he has entered; it only stops showing the new tables.
         */
        /**
         * v6 -> v7: an envelope knows whether it works with بنود or with spends he adds.
         *
         * Every existing envelope becomes [Envelope.KIND_ITEMS], which is the shape it was
         * already drawn in, so nothing he has changes meaning. Only a column is added.
         */
        /**
         * v7 -> v8: the table that remembers each 1.2 row by the id it came with, so
         * importing the same backup twice skips what is already here instead of doubling it.
         * Nothing existing is touched.
         */
        /** v8 -> v9: the moment he wants to be reminded about an online obligation. */
        /**
         * v9 -> v10: a month records the name it is called, next to the month it starts in.
         *
         * Every row that exists gets its own stored month as the label, which is exactly the
         * title he has been reading until now: nothing in his history is renamed. Only new
         * months get a label from PaydayCalendar, and that label stays put when the month closes.
         */
        /**
         * v14 -> v15: المحافظ. جدولين جديدين بس، ومفيش صف قديم بيتغير: الأرصدة
         * الافتتاحية بتتكتب أول مرة من الشاشة، والتحويلات بتبدأ فاضية.
         */
        /**
         * v16 -> v17: الفاتورة اللي هي أصلاً بند جوه ظرف بترجع مكانها.
         *
         * القاعدة: الفاتورة اللي هي أصلًا بند جوه ظرف بترجع مكانها. فالفاتورة بتتحوّل على
         * الظرف، وبندها بيتولد لوحده كل شهر غير مدفوع، وهو بيعلمه مسدد لما يدفع.
         *
         * الشروط صارمة بقصده: نفس الاسم بالحرف، والبند موجود في نفس الشهر، ومن غير تاريخ
         * انتهاء، وبالفلوس نفسه. اللي مبلغه مختلف مبيتلمسش خالص، والشاشة بتعرضه في
         * «محتاج قرار» بأرقامه.
         *
         * وفيه خطوة تانية مهمة: لو البند كان موجود في الشهر أصلاً، الفاتورة بتبقى هي البند —
         * فالبند بيتشال (soft delete، رجوعه ممكن) وحالة الدفع بتنتقل للفاتورة، عشان الفلوس
         * تتحسب مرة واحدة. وكل حاجة اتحوّلت بتتكتب في BillConversionLog.
         */
        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `BillConversionLog` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`obligation_id` INTEGER NOT NULL, " +
                        "`obligation_name` TEXT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`envelope_id` INTEGER NOT NULL, " +
                        "`envelope_name` TEXT NOT NULL, " +
                        "`month_id` INTEGER NOT NULL, " +
                        "`folded_item_id` INTEGER, " +
                        "`created_at` INTEGER NOT NULL)"
                )

                val today = HazmnyTypeConverters.fromLocalDate(java.time.LocalDate.now()) ?: 0L
                val latestMonth = "SELECT id FROM Month ORDER BY year DESC, month DESC LIMIT 1"

                // البند اللي بيثبت التحويل: في الشهر المفتوح، نفس الاسم، نفس المبلغ، وظرف موجود.
                // اسم الجدول الخارجي لازم يتكتب بالطريقة اللي الاستعلام بيستخدمها: في UPDATE
                // الجدول من غير alias، وفي INSERT الجدول متسمّى o.
                fun matchingItem(item: String, outer: String): String =
                    "SELECT me.envelope_id AS envelope_id, e.name AS envelope_name, " +
                        item + ".id AS item_id FROM EnvelopeItem " + item +
                        " INNER JOIN MonthEnvelope me ON me.id = " + item + ".month_envelope_id" +
                        " INNER JOIN Envelope e ON e.id = me.envelope_id AND e.deleted_at IS NULL" +
                        " WHERE " + item + ".deleted_at IS NULL" +
                        " AND " + item + ".name = " + outer + ".name" +
                        " AND " + item + ".amount = " + outer + ".amount" +
                        " AND me.month_id = (" + latestMonth + ") ORDER BY " + item + ".id LIMIT 1"

                fun scalar(item: String, column: String, outer: String): String =
                    "(SELECT " + column + " FROM (" + matchingItem(item, outer) + "))"

                val eligible = "envelope_id IS NULL AND deleted_at IS NULL " +
                    "AND end_date IS NULL AND is_active = 1"

                // ١) السجل الأول، قبل أي تعديل: صف بيتكتب بس لو التحويل فعلًا هيلاقي بنده.
                db.execSQL(
                    "INSERT INTO BillConversionLog (obligation_id, obligation_name, amount, " +
                        "envelope_id, envelope_name, month_id, folded_item_id, created_at) " +
                        "SELECT o.id, o.name, o.amount, " +
                        scalar("i", "envelope_id", "o") + ", " + scalar("j", "envelope_name", "o") +
                        ", (" + latestMonth + "), " + scalar("k", "item_id", "o") + ", ? " +
                        "FROM OnlineObligation o WHERE o." + eligible +
                        " AND EXISTS (" + matchingItem("m", "o") + ")",
                    arrayOf<Any>(today)
                )

                // ٢) التحويل نفسه.
                db.execSQL(
                    "UPDATE OnlineObligation SET envelope_id = " +
                        scalar("i", "envelope_id", "OnlineObligation") +
                        " WHERE " + eligible + " AND EXISTS (" +
                        matchingItem("m", "OnlineObligation") + ")"
                )

                // ٣) البند القديم اللي بيقول نفس الكلام: حالته بتنتقل للفاتورة، وبعدها بيتشال.
                //    الشرط إن الشهر ده له صف فاتورة أصلاً — من غيره البند بيتشال والفلوس تضيع.
                val sameItemInSameMonth =
                    "FROM EnvelopeItem i" +
                        " INNER JOIN MonthEnvelope me ON me.id = i.month_envelope_id" +
                        " INNER JOIN OnlineObligation o ON o.id = MonthOnlinePayment.obligation_id" +
                        " INNER JOIN BillConversionLog l ON l.obligation_id = o.id" +
                        " WHERE i.deleted_at IS NULL" +
                        " AND me.month_id = MonthOnlinePayment.month_id" +
                        " AND me.envelope_id = o.envelope_id" +
                        " AND i.name = o.name AND i.amount = o.amount"

                db.execSQL(
                    "UPDATE MonthOnlinePayment SET is_paid = 1, " +
                        "paid_date = COALESCE(paid_date, " +
                        "(SELECT i.paid_date " + sameItemInSameMonth +
                        " AND i.is_paid = 1 LIMIT 1)), " +
                        "payment_method = COALESCE(payment_method, " +
                        "(SELECT i.payment_method " + sameItemInSameMonth + " LIMIT 1)) " +
                        "WHERE is_paid = 0 AND EXISTS (SELECT 1 " + sameItemInSameMonth +
                        " AND i.is_paid = 1)"
                )

                db.execSQL(
                    "UPDATE EnvelopeItem SET deleted_at = ?, updated_at = ? " +
                        "WHERE deleted_at IS NULL AND EXISTS (" +
                        "SELECT 1 FROM OnlineObligation o " +
                        "INNER JOIN BillConversionLog l ON l.obligation_id = o.id " +
                        "INNER JOIN MonthEnvelope me ON me.id = EnvelopeItem.month_envelope_id " +
                        "WHERE o.deleted_at IS NULL AND o.envelope_id = me.envelope_id " +
                        "AND o.name = EnvelopeItem.name AND o.amount = EnvelopeItem.amount " +
                        "AND EXISTS (SELECT 1 FROM MonthOnlinePayment p " +
                        "WHERE p.month_id = me.month_id AND p.obligation_id = o.id))",
                    arrayOf<Any>(today, today)
                )
            }
        }

        /**
         * v15 -> v16: فاتورة الأون لاين تعرف تتخصم من ظرف.
         *
         * العمود nullable، وكل صف موجود بياخده NULL = التزام بره الأظرف زي ما هو بالحرف:
         * مفيش رقم بيتغيّر لوحده، والتحويل بيحصل بقرار (صف صف) مش بترقية.
         */
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "OnlineObligation", "envelope_id", "INTEGER")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `WalletOpening` (" +
                        "`wallet` TEXT NOT NULL, " +
                        "`opening_piastres` INTEGER NOT NULL, " +
                        "`as_of` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`wallet`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `WalletTransfer` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`from_wallet` TEXT NOT NULL, " +
                        "`to_wallet` TEXT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`date` INTEGER NOT NULL, " +
                        "`note` TEXT, " +
                        "`month_envelope_id` INTEGER, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_WalletTransfer_date` ON `WalletTransfer` (`date`)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_WalletTransfer_from_wallet` " +
                        "ON `WalletTransfer` (`from_wallet`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_WalletTransfer_to_wallet` " +
                        "ON `WalletTransfer` (`to_wallet`)"
                )
            }
        }

        /**
         * v13 -> v14: تسوية. Every envelope entry can now be a reconciliation row, which is
         * the one row whose amount may be negative. Existing rows are all real spends, so
         * they migrate as 0 and nothing about his history changes.
         */
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Defensive on purpose: the rewind tests rebuild older shapes out of today's
                // file, so the column can already be there when this step replays.
                addColumnIfMissing(
                    db = db,
                    table = "EnvelopeEntry",
                    column = "is_adjustment",
                    type = "INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * v12 -> v13: the cards he spends from, with their own ceiling when he sets one.
         */
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `Card` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`last_four` TEXT, " +
                        "`limit_piastres` INTEGER, " +
                        "`sort_order` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER)"
                )
            }
        }

        /**
         * v11 -> v12: his own name and photo become part of the data, so the backup carries
         * them the way it carries a month or an envelope.
         */
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `Profile` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`avatar_base64` TEXT, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }

        /**
         * v10 -> v11: every spend can say how it was paid.
         *
         * Old rows stay null on purpose - nothing is guessed about money already recorded.
         */
        /**
         * Adds a column only when the table does not have it yet.
         *
         * The rewind test in LedgerUpgradeV14Test rebuilds an old version out of today's file,
         * so a column added later can already be there when the step runs. Real phones never
         * see that, and this keeps the replay honest instead of failing on its own fixture.
         */
        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            type: String
        ) {
            val exists = db.query("PRAGMA table_info(`$table`)").use { cursor ->
                var found = false
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == column) {
                        found = true
                        break
                    }
                }
                found
            }
            if (!exists) db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $type")
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "EnvelopeEntry", "payment_method", "TEXT")
                addColumnIfMissing(db, "ExtraExpense", "payment_method", "TEXT")
                addColumnIfMissing(db, "MonthOnlinePayment", "payment_method", "TEXT")
                addColumnIfMissing(db, "EnvelopeItem", "payment_method", "TEXT")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `Month` ADD COLUMN `label_month` INTEGER")
                db.execSQL("ALTER TABLE `Month` ADD COLUMN `label_year` INTEGER")
                db.execSQL("UPDATE `Month` SET `label_month` = `month`, `label_year` = `year`")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `OnlineObligation` ADD COLUMN `reminder_at` INTEGER")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `LegacyImportRow` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`legacy_id` TEXT NOT NULL, " +
                        "`month_id` INTEGER NOT NULL, " +
                        "`imported_at` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_LegacyImportRow_legacy_id` " +
                        "ON `LegacyImportRow` (`legacy_id`)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `Envelope` ADD COLUMN `kind` TEXT NOT NULL DEFAULT 'items'"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `EnvelopeItem` ADD COLUMN `icon_key` TEXT")
                db.execSQL("ALTER TABLE `EnvelopeItem` ADD COLUMN `color_key` TEXT")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `IncomeSource` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`is_salary` INTEGER NOT NULL, " +
                        "`sort_order` INTEGER NOT NULL, " +
                        "`is_active` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_IncomeSource_deleted_at` " +
                        "ON `IncomeSource` (`deleted_at`)"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `MonthIncome` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`month_id` INTEGER NOT NULL, " +
                        "`income_source_id` INTEGER NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`month_id`) REFERENCES `Month`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`income_source_id`) REFERENCES `IncomeSource`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_MonthIncome_month_id` " +
                        "ON `MonthIncome` (`month_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_MonthIncome_income_source_id` " +
                        "ON `MonthIncome` (`income_source_id`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_MonthIncome_month_id_income_source_id` " +
                        "ON `MonthIncome` (`month_id`, `income_source_id`)"
                )

                // Dates in this database are epoch millis at the start of the day.
                val now = "CAST(strftime('%s','now') AS INTEGER) * 1000"
                db.execSQL(
                    "INSERT INTO `IncomeSource` " +
                        "(`name`, `is_salary`, `sort_order`, `is_active`, `created_at`, `updated_at`) " +
                        "SELECT 'الراتب', 1, 0, 1, $now, $now " +
                        "WHERE EXISTS (SELECT 1 FROM `Month` WHERE `salary_amount` > 0)"
                )
                db.execSQL(
                    "INSERT INTO `MonthIncome` " +
                        "(`month_id`, `income_source_id`, `amount`, `created_at`, `updated_at`) " +
                        "SELECT m.`id`, (SELECT `id` FROM `IncomeSource` ORDER BY `id` LIMIT 1), " +
                        "m.`salary_amount`, $now, $now " +
                        "FROM `Month` m WHERE m.`salary_amount` > 0"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun build(context: Context): AppDatabase {
            val builder = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
            return if (BuildConfig.DEBUG) {
                // Debug only, and on purpose: builds shipped tonight left files whose shape
                // does not match the entities, and no migration can guess what drifted.
                // A debug install has nothing worth keeping, so an old file is dropped and
                // rebuilt from the current schema instead of failing at the first query.
                // The release path keeps real migrations; it does not ship until a test
                // opens every historical version against the current one.
                builder.fallbackToDestructiveMigration().build()
            } else {
                buildWithMigrations(context)
            }
        }

        /**
         * The release path: real migrations, no destructive fallback. The schema-history
         * test opens every recorded version through this same function, so the release
         * path is the one under test rather than a copy of it.
         */
        internal fun buildWithMigrations(context: Context): AppDatabase =
            buildWithMigrationsAt(context, DATABASE_NAME)

        /**
         * The release path, on a file of its own. A test that needs a database to itself
         * takes a name here instead of borrowing the app's file: two tests sharing one
         * database leave each other locks and half-written journals.
         */
        internal fun buildWithMigrationsAt(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                name
            )
                .addMigrations(*allMigrations)
                .build()

        /**
         * Every step of the release path, in order.
         *
         * One list, used by the app and by every migration test: adding a version used to mean
         * editing seven lists, and the one that was missed failed a test that had nothing to do
         * with the change.
         */
        val allMigrations: Array<Migration> = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
            MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
            MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17
        )

        /**
         * Test-only helper: closes the open connection and drops the singleton, so the file can
         * be deleted and a fresh one created. Dropping the reference alone was not enough: the
         * connection stayed open, the delete silently did nothing, and the app kept reading the
         * rows the test was trying to remove.
         */
        fun destroyInstance() {
            runCatching { INSTANCE?.close() }
            INSTANCE = null
        }
    }
}
