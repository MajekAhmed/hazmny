package com.majek.hazmny.data.legacy

import java.time.YearMonth

/**
 * The shape an imported 1.2 row takes in the new app.
 *
 * 1.2 knew a row as a category, an amount, a note and a date. The new app's spending lives
 * in envelopes he names, so a row has to land somewhere. [WithoutEnvelope] puts it in the
 * بدون ظرف bucket the dashboard already draws and keeps 1.2's category in the description;
 * [EnvelopePerCategory] would make one envelope per category, which is structure he never
 * created. The choice is his, so it is a parameter and not a decision taken here.
 */
enum class LegacySpendShape { WithoutEnvelope, EnvelopePerCategory }

/** One month as the import would create it: its rows, oldest first. */
data class LegacyMonthPlan(
    val year: Int,
    val month: Int,
    val rows: List<LegacyTx>
) {
    val totalPiastres: Long get() = rows.sumOf { it.amountPiastres }

    /** Where this month's money went, by 1.2's own category, largest first. */
    val byCategory: List<Pair<String, Long>>
        get() = rows.groupBy { it.categoryKey }
            .map { (key, list) -> LegacyCategories.labelOf(key) to list.sumOf { it.amountPiastres } }
            .sortedByDescending { it.second }
}

/**
 * Everything an import would do, worked out before anything is written: the months it
 * creates, the rows that go in them, and the rows it leaves out and why. Nothing here
 * touches a database, so a plan can be shown to him before he agrees to it.
 */
data class LegacyImportPlan(
    val months: List<LegacyMonthPlan>,
    val shape: LegacySpendShape,
    val monthStart: Int,
    val currency: String,
    /** Rows the file had that could not be read. */
    val droppedRows: Int,
    /** Sample rows in the file that are left out. */
    val demoRows: Int
) {
    val importedRows: Int get() = months.sumOf { it.rows.size }
    val totalPiastres: Long get() = months.sumOf { it.totalPiastres }
    val isEmpty: Boolean get() = importedRows == 0

    /** "نوفمبر 2026": the month a period starts in, which is how 1.2 named it. */
    fun labelOf(month: LegacyMonthPlan): YearMonth = YearMonth.of(month.year, month.month)
}

object LegacyPlanner {

    /**
     * Turns a read backup into a plan.
     *
     * A month is the one his 1.2 month started in: when his month starts on the 21st, a row
     * on the 5th belongs to the month before, because that is the month it was spent in as
     * far as he was concerned. With the default start of the 1st this is the calendar month.
     */
    fun plan(
        backup: LegacyBackup,
        shape: LegacySpendShape = LegacySpendShape.WithoutEnvelope,
        includeDemo: Boolean = false
    ): LegacyImportPlan {
        val monthStart = backup.settings.monthStart
        val usable = backup.txs.filter { includeDemo || !it.isDemo }

        val months = usable
            .groupBy { monthOf(it, monthStart) }
            .toSortedMap()
            .map { (month, rows) ->
                LegacyMonthPlan(
                    year = month.year,
                    month = month.monthValue,
                    rows = rows.sortedWith(compareBy({ it.date }, { it.timestamp }))
                )
            }

        return LegacyImportPlan(
            months = months,
            shape = shape,
            monthStart = monthStart,
            currency = backup.settings.currency,
            droppedRows = backup.droppedRows,
            demoRows = backup.txs.count { it.isDemo }
        )
    }

    /** The month a row belongs to, given the day his month starts. */
    fun monthOf(tx: LegacyTx, monthStart: Int): YearMonth {
        val start = monthStart.coerceIn(1, 28)
        val calendar = YearMonth.from(tx.date)
        return if (start <= 1 || tx.date.dayOfMonth >= start) calendar else calendar.minusMonths(1)
    }

    /**
     * What the row says once it is in the new app. 1.2's category is kept, because it is
     * the only structure his old rows had; the note follows it when there was one.
     */
    fun descriptionOf(tx: LegacyTx): String =
        if (tx.note.isBlank()) tx.categoryLabel else "${tx.categoryLabel} · ${tx.note}"
}
