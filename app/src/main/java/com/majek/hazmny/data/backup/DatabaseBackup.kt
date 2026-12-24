package com.majek.hazmny.data.backup

import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject

/**
 * A backup of every row in the database, as plain JSON.
 *
 * The dump is generic on purpose: it walks the tables the database actually has, so a
 * table added later is carried without anyone remembering to add it here. Each value keeps
 * its SQLite type, so a restore puts back integers as integers and text as text.
 */
object DatabaseBackup {

    const val FORMAT = 1

    /**
     * What a restore did, so the screen can say it plainly: which version the file came
     * from, and anything the current schema could not take.
     */
    data class Report(
        val fromVersion: Int,
        val toVersion: Int,
        val skippedTables: List<String> = emptyList(),
        val droppedColumns: Map<String, List<String>> = emptyMap(),
        /** How many rows of each table came back, so the screen can say what was restored. */
        val rowCounts: Map<String, Int> = emptyMap()
    ) {
        val migrated: Boolean get() = fromVersion != toVersion
    }

    /**
     * What a backup file holds, table by table, without writing anything: the export message
     * uses it to say «فيه كذا شهر وكذا عملية» instead of «تم التصدير».
     */
    fun counts(json: String): Map<String, Int> {
        val tables = JSONObject(json).optJSONObject("tables") ?: return emptyMap()
        val counts = mutableMapOf<String, Int>()
        tables.keys().forEach { table ->
            val rows = tables.optJSONArray(table) ?: return@forEach
            if (rows.length() > 0) counts[table] = rows.length()
        }
        return counts
    }

    /**
     * Steps that carry an older file forward after its rows are back. Each one runs inside
     * the restore's transaction, so a failure leaves the database as it was. A new schema
     * version adds its step here; the 5→6 step that seeds income from the old salary column
     * belongs here when that migration lands.
     */
    private val FORWARD: Map<Int, (SupportSQLiteDatabase) -> Unit> = emptyMap()

    /**
     * An عمود جدّده مخطط أحدث، والقيمة اللي معناها لصفوف أقدم منه.
     *
     * A backup taken before the column existed cannot carry it, and the column is required,
     * so the restore refuses the whole file. That refusal is right for a value nobody can
     * know - but not for one the schema change itself decided: v14 added `is_adjustment`
     * to every entry, and every entry written before v14 is a spend, never a تسوية. Filling
     * it here is the same answer the migration gives an existing file (DEFAULT 0), so a
     * backup taken on 1.6.0 restores on the new build without losing a row.
     *
     * Keyed by the version the column arrived in, so the fill only applies to files older
     * than it.
     */
    private data class FilledColumn(val table: String, val column: String, val value: Any)

    private val FILL_ON_UPGRADE: Map<Int, List<FilledColumn>> = mapOf(
        14 to listOf(FilledColumn("EnvelopeEntry", "is_adjustment", 0))
    )

    /** Tables SQLite and Room keep for themselves; they are not the owner's data. */
    private val INTERNAL = setOf("room_master_table", "sqlite_sequence", "android_metadata")

    fun export(db: SupportSQLiteDatabase, appVersion: String, createdAt: String): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("schemaVersion", db.version)
        root.put("appVersion", appVersion)
        root.put("createdAt", createdAt)

        val tables = JSONObject()
        tableNames(db).forEach { table ->
            tables.put(table, dumpTable(db, table))
        }
        root.put("tables", tables)
        return root.toString()
    }

    /**
     * Replaces everything with the backup's rows, in one transaction: either the whole
     * backup lands or nothing changes.
     *
     * A file from an older schema version is accepted and carried forward. A file from a
     * newer one is refused: this build cannot know what it does not have.
     */
    fun restore(db: SupportSQLiteDatabase, json: String): Report {
        val root = JSONObject(json)
        val format = root.optInt("format", 0)
        require(format == FORMAT) { "نسخة احتياطية بصيغة غير معروفة: $format" }

        val backupVersion = root.optInt("schemaVersion", 0)
        require(backupVersion > 0) { "النسخة الاحتياطية من غير رقم إصدار" }
        require(backupVersion <= db.version) {
            "النسخة الاحتياطية من إصدار أحدث ($backupVersion) من التطبيق (${db.version}). حدّث التطبيق الأول."
        }

        val tables = root.getJSONObject("tables")
        val present = tableNames(db).toSet()
        val older = backupVersion < db.version
        if (!older) {
            tables.keys().forEach { table ->
                require(table in present) { "النسخة الاحتياطية فيها جدول مش موجود: $table" }
            }
        }

        val skippedTables = mutableListOf<String>()
        val droppedColumns = mutableMapOf<String, List<String>>()
        val rowCounts = mutableMapOf<String, Int>()
        val columns = present.associateWith { columnsOf(db, it) }

        // الأعمدة اللي المخطط الجديد ضافها ومعناها معروف بتتحط قبل الفحص، عشان ملف
        // من إصدار أقدم يترجع من غير ما يترفض كله بسبب عمود محدش كان بيعرفه.
        for (version in (backupVersion + 1)..db.version) {
            FILL_ON_UPGRADE[version]?.forEach { fill ->
                val rows = tables.optJSONArray(fill.table)
                if (rows != null) {
                    for (index in 0 until rows.length()) {
                        val row = rows.getJSONObject(index)
                        if (!row.has(fill.column)) row.put(fill.column, fill.value)
                    }
                }
            }
        }

        // Every row is checked before a single write. A refused restore must leave the
        // database exactly as it was, and that has to hold whatever the driver does with the
        // transaction, not only because the transaction is there.
        validateRows(tables, present, columns)

        db.execSQL("PRAGMA foreign_keys = OFF")
        db.beginTransaction()
        try {
            present.forEach { table -> db.execSQL("DELETE FROM `$table`") }

            tables.keys().forEach { table ->
                if (table !in present) {
                    // A table this build no longer has: its rows cannot land anywhere.
                    skippedTables += table
                    return@forEach
                }
                val allowed = columns.getValue(table)
                val rows = tables.getJSONArray(table)
                if (rows.length() > 0) rowCounts[table] = rows.length()
                for (index in 0 until rows.length()) {
                    val row = rows.getJSONObject(index)
                    val dropped = row.keys().asSequence().filter { it !in allowed.map(Column::name) }.toList()
                    if (dropped.isNotEmpty()) droppedColumns[table] = dropped
                    insertRow(db, table, row, allowed)
                }
            }

            for (version in (backupVersion + 1)..db.version) {
                FORWARD[version]?.invoke(db)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            db.execSQL("PRAGMA foreign_keys = ON")
        }
        return Report(
            fromVersion = backupVersion,
            toVersion = db.version,
            skippedTables = skippedTables,
            droppedColumns = droppedColumns,
            rowCounts = rowCounts
        )
    }

    /**
     * The same checks [insertRow] makes, run over the whole backup first: a row that would be
     * refused must be refused before the existing data is deleted.
     */
    private fun validateRows(
        tables: JSONObject,
        present: Set<String>,
        columns: Map<String, List<Column>>
    ) {
        tables.keys().forEach { table ->
            if (table !in present) return@forEach
            val allowed = columns.getValue(table)
            val rows = tables.getJSONArray(table)
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val supplied = row.keys().asSequence().toSet()
                require(supplied.isNotEmpty()) { "صف فاضي في $table" }
                allowed.filter { it.notNull && !it.hasDefault && it.name !in supplied }.forEach { column ->
                    require(false) {
                        "النسخة الاحتياطية ناقصة عمود مطلوب: $table.${column.name}. محتاج ترحيل مخصص للنسخة دي."
                    }
                }
            }
        }
    }

    /** One column as the current table declares it. */
    private data class Column(val name: String, val notNull: Boolean, val hasDefault: Boolean)

    private fun columnsOf(db: SupportSQLiteDatabase, table: String): List<Column> {
        val columns = mutableListOf<Column>()
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameAt = cursor.getColumnIndex("name")
            val notNullAt = cursor.getColumnIndex("notnull")
            val defaultAt = cursor.getColumnIndex("dflt_value")
            while (cursor.moveToNext()) {
                columns += Column(
                    name = cursor.getString(nameAt),
                    notNull = cursor.getInt(notNullAt) != 0,
                    hasDefault = !cursor.isNull(defaultAt)
                )
            }
        }
        return columns
    }

    private fun tableNames(db: SupportSQLiteDatabase): List<String> {
        val names = mutableListOf<String>()
        db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                if (name !in INTERNAL) names += name
            }
        }
        return names
    }

    private fun dumpTable(db: SupportSQLiteDatabase, table: String): JSONArray {
        val rows = JSONArray()
        db.query("SELECT * FROM `$table`").use { cursor ->
            while (cursor.moveToNext()) {
                val row = JSONObject()
                cursor.columnNames.forEachIndexed { index, column ->
                    when (cursor.getType(index)) {
                        android.database.Cursor.FIELD_TYPE_NULL -> row.put(column, JSONObject.NULL)
                        android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(column, cursor.getLong(index))
                        android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(column, cursor.getDouble(index))
                        else -> row.put(column, cursor.getString(index))
                    }
                }
                rows.put(row)
            }
        }
        return rows
    }

    private fun insertRow(
        db: SupportSQLiteDatabase,
        table: String,
        row: JSONObject,
        declared: List<Column>
    ) {
        val keys = row.keys().asSequence().toList()
        require(keys.isNotEmpty()) { "صف فاضي في $table" }

        // A row from an older schema may be missing a column this build added. That is fine
        // when the table gives it a default; it is not fine to invent a value for a required
        // one, so say exactly which column is missing and leave the database untouched.
        val supplied = keys.toSet()
        declared.filter { it.notNull && !it.hasDefault && it.name !in supplied }.forEach { column ->
            require(false) {
                "النسخة الاحتياطية ناقصة عمود مطلوب: $table.${column.name}. محتاج ترحيل مخصص للنسخة دي."
            }
        }

        val placeholders = keys.joinToString(", ") { "?" }
        val columnList = keys.joinToString(", ") { "`$it`" }
        val values = keys.map { column ->
            val value = row.get(column)
            if (value == JSONObject.NULL) null else value
        }.toTypedArray()
        db.execSQL("INSERT INTO `$table` ($columnList) VALUES ($placeholders)", values)
    }
}
