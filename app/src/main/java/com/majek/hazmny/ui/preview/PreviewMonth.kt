package com.majek.hazmny.ui.preview

import java.time.LocalDate
import java.time.YearMonth

/**
 * One month's numbers, in one place, for every still.
 *
 * Screens used to carry their own preview fixtures, which is how the dashboard could say
 * 5,580 spent while the transactions list said 3,990 for the same month. Every figure here
 * is derived from [entries] and [envelopes], so any total any screen shows is a sum of the
 * same rows, and a screen that disagrees with this is wrong rather than merely different.
 */
object PreviewMonth {

    const val month = 11
    const val year = 2026
    const val payday = 25

    /** One source of the month's income: the salary, and anything else that came in. */
    data class IncomeSource(
        val id: Long,
        val name: String,
        val amountPiastres: Long,
        val isSalary: Boolean
    )

    /**
     * What came in this month, one row per source, the salary first. The hero, the income
     * page and every remaining figure read this list, so a second source moves all of them
     * at once instead of leaving one screen on the salary alone.
     */
    val incomeSources = listOf(
        IncomeSource(1L, "الراتب", 800_000L, true),
        IncomeSource(2L, "عمل حر", 50_000L, false)
    )

    /** What came in: the sum of the rows above, never a figure typed here. */
    val incomePiastres: Long get() = incomeSources.sumOf { it.amountPiastres }

    /**
     * What the month was given to spend: the envelope allocations themselves, the rows the
     * الأظرف screen draws. A figure typed here instead would let the الكاش card and متبقي
     * الأظرف disagree by subtraction on the same screen, which is what happened when this
     * was a constant borrowed from a mockup.
     */
    val cashAllocatedPiastres: Long get() = envelopes.sumOf { it.allocatedPiastres }

    /** Online bills paid this month: spending that belongs to no envelope. */
    const val onlinePaidPiastres = 119_000L

    data class Envelope(
        val id: Long,
        val name: String,
        val allocatedPiastres: Long
    )

    enum class Kind { Envelope, Extra, Online }

    data class Entry(
        val id: Long,
        val date: LocalDate,
        val description: String,
        /** The envelope it was spent from; null for an extra or an online bill. */
        val envelopeName: String?,
        val amountPiastres: Long,
        val kind: Kind
    )

    val envelopes = listOf(
        Envelope(1L, "ظرف مصروف البيت", 300_000L),
        Envelope(2L, "ظرف التعليم", 155_000L),
        Envelope(3L, "ظرف المواصلات", 50_000L),
        Envelope(4L, "ظرف المرافق", 30_000L),
        Envelope(5L, "ظرف الأقساط", 70_000L),
        Envelope(6L, "ظرف الطوارئ", 0L),
        Envelope(7L, "ظرف العمارة", 40_000L)
    )

    /** Newest first. Every spend in the month is one row here, nothing is summarised. */
    val entries = listOf(
        Entry(1, LocalDate.of(2026, 11, 18), "بقالة الشهر", "ظرف مصروف البيت", 85_000L, Kind.Envelope),
        Entry(2, LocalDate.of(2026, 11, 16), "صيدلية", "ظرف التعليم", 24_000L, Kind.Envelope),
        Entry(3, LocalDate.of(2026, 11, 15), "إنترنت", null, 19_000L, Kind.Online),
        Entry(4, LocalDate.of(2026, 11, 14), "كتب المدرسة", "ظرف المواصلات", 20_000L, Kind.Envelope),
        Entry(5, LocalDate.of(2026, 11, 12), "تصليح المصعد", null, 30_000L, Kind.Extra),
        Entry(6, LocalDate.of(2026, 11, 10), "عشاء بره", "ظرف مصروف البيت", 45_000L, Kind.Envelope),
        Entry(7, LocalDate.of(2026, 11, 9), "كهرباء", null, 100_000L, Kind.Online),
        Entry(8, LocalDate.of(2026, 11, 8), "قسط الشهر", "ظرف الأقساط", 70_000L, Kind.Envelope),
        Entry(9, LocalDate.of(2026, 11, 6), "بنزين", "ظرف العمارة", 15_000L, Kind.Envelope),
        Entry(10, LocalDate.of(2026, 11, 5), "كوافير", "ظرف التعليم", 100_000L, Kind.Envelope),
        Entry(11, LocalDate.of(2026, 11, 3), "مشتريات", "ظرف مصروف البيت", 50_000L, Kind.Envelope)
    )

    // ---- Totals, all of them sums of the rows above ----

    /** What each envelope spent: the ring's wedges. */
    fun spentByEnvelope(): Map<String, Long> =
        entries.filter { it.kind == Kind.Envelope }
            .groupBy { it.envelopeName ?: "" }
            .mapValues { (_, rows) -> rows.sumOf { it.amountPiastres } }

    fun allocatedFor(name: String): Long =
        envelopes.firstOrNull { it.name == name }?.allocatedPiastres ?: 0L

    /** Every spend in the month: envelope spends, extras and online bills. */
    val spentPiastres: Long get() = entries.sumOf { it.amountPiastres }

    /** Envelope spends only: what the ring's centre says. */
    val envelopeSpentPiastres: Long
        get() = entries.filter { it.kind == Kind.Envelope }.sumOf { it.amountPiastres }

    /** Spending that belongs to no envelope: online bills and extras. */
    val withoutEnvelopePiastres: Long
        get() = entries.filter { it.kind != Kind.Envelope }.sumOf { it.amountPiastres }

    val extrasPiastres: Long
        get() = entries.filter { it.kind == Kind.Extra }.sumOf { it.amountPiastres }

    // ---- نبض الشهر: نفس اليوم اللي الشهر واقف عليه ----
    //
    // المعاينة كانت بتسيب أرقام النهارده والمتوسط صفر، فالكارت كان يقول «متوسط اليوم 0»
    // وتحته «من 5,580». كل رقم هنا مشتق من الصفوف، زي أي رقم تاني في الملف.

    /** اليوم اللي المعاينة واقفة عليه: أحدث حركة في الشهر. */
    val today: LocalDate get() = entries.first().date

    /** حركات اليوم ده. */
    val todayEntries: List<Entry> get() = entries.filter { it.date == today }

    val todaySpentPiastres: Long get() = todayEntries.sumOf { it.amountPiastres }

    val topTodayEntry: Entry? get() = todayEntries.maxByOrNull { it.amountPiastres }

    /**
     * نافذة الشهر: من يوم القبض ليوم القبض اللي بعده.
     *
     * الشهر هنا معروض بالاسم اللي بيتصرف فيه (نوفمبر)، والمخزّن اللي بيبدأ الدورة هو اللي
     * قبله (أكتوبر): نفس قاعدة PaydayCalendar اللي الشاشة الحقيقية بتستخدمها، عشان
     * المعاينة ماتحطش حركات نوفمبر قبل بداية النافذة.
     */
    private val storedMonth: YearMonth get() = YearMonth.of(year, month).minusMonths(1)

    val periodStart: LocalDate
        get() = com.majek.hazmny.data.PaydayCalendar
            .startOf(storedMonth.year, storedMonth.monthValue, payday)

    val periodEnd: LocalDate
        get() = com.majek.hazmny.data.PaydayCalendar
            .startOfNext(storedMonth.year, storedMonth.monthValue, payday)
            .minusDays(1)

    val dayOfPeriod: Int
        get() = java.time.temporal.ChronoUnit.DAYS.between(periodStart, today).toInt() + 1

    val periodLengthDays: Int
        get() = java.time.temporal.ChronoUnit.DAYS.between(periodStart, periodEnd).toInt() + 1

    /** المتوسط على الأيام اللي عدّت من الشهر، مش على حركات النهارده. */
    val averagePerDayPiastres: Long
        get() = if (dayOfPeriod <= 0) 0L else spentPiastres / dayOfPeriod

    /** What is left across every envelope. */
    val envelopesRemainingPiastres: Long
        get() = envelopes.sumOf { it.allocatedPiastres } - envelopeSpentPiastres

    /**
     * المتاح للصرف بعد اللي اتخصص: الدخل ناقص المخصص للأظرف ناقص فواتير الشهر ناقص الإضافي.
     *
     * نفس معادلة MonthSummary.remaining في الريبو بالحرف، عشان أسطورة الكارت تجمع للدخل
     * بالظبط. كانت هنا income − كل المصروف، وده رقم تاني (اللي فاضل بعد الصرف) فكان
     * الأسطورة بتجمع 10,860 على شهر دخله 8,500.
     */
    val remainingPiastres: Long
        get() = incomePiastres - onlinePaidPiastres - cashAllocatedPiastres - extrasPiastres

    // ---- The months before November, so التقارير can chart a window ----
    //
    // Same rule as above: each month's envelope spends are the rows, and its total is those
    // rows plus what it spent outside the envelopes. Nothing here is a figure I typed to make
    // a card look right; every total is a sum of the map below.

    /** Envelope spend per month, for the five months before [month]. */
    private val priorEnvelopeSpend: Map<Int, Map<String, Long>> = mapOf(
        6 to mapOf(
            "ظرف مصروف البيت" to 200_000L,
            "ظرف التعليم" to 110_000L,
            "ظرف المواصلات" to 20_000L,
            "ظرف المرافق" to 30_000L,
            "ظرف الأقساط" to 70_000L,
            "ظرف العمارة" to 15_000L
        ),
        7 to mapOf(
            "ظرف مصروف البيت" to 215_000L,
            "ظرف التعليم" to 125_000L,
            "ظرف المواصلات" to 25_000L,
            "ظرف المرافق" to 32_000L,
            "ظرف الأقساط" to 70_000L,
            "ظرف العمارة" to 18_000L
        ),
        8 to mapOf(
            "ظرف مصروف البيت" to 190_000L,
            "ظرف التعليم" to 140_000L,
            "ظرف المواصلات" to 30_000L,
            "ظرف المرافق" to 35_000L,
            "ظرف الأقساط" to 70_000L,
            "ظرف العمارة" to 20_000L
        ),
        9 to mapOf(
            "ظرف مصروف البيت" to 240_000L,
            "ظرف التعليم" to 150_000L,
            "ظرف المواصلات" to 40_000L,
            "ظرف المرافق" to 30_000L,
            "ظرف الأقساط" to 70_000L,
            "ظرف العمارة" to 25_000L
        ),
        10 to mapOf(
            "ظرف مصروف البيت" to 205_000L,
            "ظرف التعليم" to 115_000L,
            "ظرف المواصلات" to 22_000L,
            "ظرف المرافق" to 28_000L,
            "ظرف الأقساط" to 70_000L,
            "ظرف العمارة" to 16_000L
        )
    )

    /** What each of those months spent outside the envelopes: extras and paid online bills. */
    private val priorWithoutEnvelope: Map<Int, Long> = mapOf(
        6 to 55_000L,
        7 to 45_000L,
        8 to 40_000L,
        9 to 65_000L,
        10 to 60_000L
    )

    /** One month as التقارير charts it. */
    data class MonthSpend(
        val year: Int,
        val month: Int,
        /** Everything spent that month. */
        val spentPiastres: Long,
        /** The part of it that came out of an envelope. */
        val envelopeSpentPiastres: Long
    )

    /** The months a window covers, oldest first, ending with [month]. */
    fun windowMonths(months: Int): List<YearMonth> =
        (months - 1 downTo 0).map { YearMonth.of(year, month).minusMonths(it.toLong()) }

    fun spentByEnvelopeIn(monthNumber: Int): Map<String, Long> =
        if (monthNumber == month) spentByEnvelope() else priorEnvelopeSpend[monthNumber].orEmpty()

    fun spentWithoutEnvelopeIn(monthNumber: Int): Long =
        if (monthNumber == month) withoutEnvelopePiastres else priorWithoutEnvelope[monthNumber] ?: 0L

    /** The chart's series: one row per month in the window. */
    fun monthlySeries(months: Int): List<MonthSpend> = windowMonths(months).map { ym ->
        val byEnvelope = spentByEnvelopeIn(ym.monthValue)
        val envelope = byEnvelope.values.sum()
        MonthSpend(ym.year, ym.monthValue, envelope + spentWithoutEnvelopeIn(ym.monthValue), envelope)
    }

    /** The ring's wedges for the whole window, not for one month of it. */
    fun spentByEnvelopeOverMonths(months: Int): Map<String, Long> =
        windowMonths(months)
            .flatMap { spentByEnvelopeIn(it.monthValue).entries }
            .groupBy({ it.key }, { it.value })
            .mapValues { (_, spends) -> spends.sum() }
}
