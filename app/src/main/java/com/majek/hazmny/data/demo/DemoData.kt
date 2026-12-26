package com.majek.hazmny.data.demo

/**
 * Sample data for debug builds only, so every screen has something to show
 * while the app is being built.
 *
 * The numbers are illustrative, not anybody's real budget: a round salary,
 * generic envelope names and round amounts. One envelope is deliberately left
 * at zero so the غير مفعّل state is visible in renders, and one is inactive so
 * the "kept but not used" case is covered too.
 *
 * Release builds never seed (STATUS.md → Decisions). Amounts are piastres:
 * 1 EGP = 100.
 */
object DemoData {

    const val YEAR = 2026
    const val MONTH = 12
    const val SALARY_PIASTRES = 1_200_000L // 12,000 EGP — a round sample salary
    const val PAYDAY = 25

    data class EnvelopeSeed(
        val name: String,
        val allocation: Long,
        val isActive: Boolean,
        val sortOrder: Int
    )

    data class ObligationSeed(
        val name: String,
        val amount: Long,
        val category: String,
        val paymentTool: String,
        val paidThisMonth: Boolean,
        /** الظرف اللي بيتخصم منه، بتوزيع ماجيك. null = لسه محتاج قرار. */
        val envelope: String? = null
    )

    /**
     * الأظرف اللي ماجيك وزّع عليها التزاماته: المرافق، تكنولوجيا، الصحة، السيارة،
     * صدقة جارية، جمعيات. الأربعة الأخيرة اتعملوا في التوزيع ده، و«ظرف جمعيات» سايبه
     * على صفر عشان حالة «غير مفعّل» تفضل ظاهرة في الرندر.
     */
    val envelopes = listOf(
        EnvelopeSeed("ظرف مصروف البيت", 300_000L, true, 1),
        EnvelopeSeed("ظرف المرافق", 88_000L, true, 2),
        EnvelopeSeed("ظرف المواصلات", 80_000L, true, 3),
        EnvelopeSeed("ظرف الطعام خارج المنزل", 50_000L, true, 4),
        EnvelopeSeed("ظرف الطوارئ", 40_000L, true, 5),
        EnvelopeSeed("ظرف التعليم", 70_000L, true, 6),
        EnvelopeSeed("ظرف الصحة", 25_000L, true, 7),
        EnvelopeSeed("ظرف السفر", 50_000L, false, 8),
        EnvelopeSeed("ظرف تكنولوجيا", 41_000L, true, 9),
        EnvelopeSeed("ظرف السيارة", 12_000L, true, 10),
        EnvelopeSeed("ظرف جمعيات", 0L, true, 11),
        EnvelopeSeed("ظرف صدقة جارية", 10_000L, true, 12)
    )

    /**
     * الالتزامات الثابتة، كل واحد على ظرفه بتوزيع ماجيك. «قسط الأجهزة» هو الوحيد اللي
     * ماجيك مبعش له ظرف لحد الآن، فبيظهر في «محتاج قرار» برقمه.
     */
    val obligations = listOf(
        ObligationSeed("اشتراك الإنترنت", 20_000L, "اتصالات", "حساب بنكي", true, "ظرف تكنولوجيا"),
        ObligationSeed("باقة الموبايل", 15_000L, "اتصالات", "حساب بنكي", true, "ظرف تكنولوجيا"),
        ObligationSeed("تأمين طبي", 25_000L, "تأمين", "حساب بنكي", true, "ظرف الصحة"),
        ObligationSeed("اشتراك تطبيقات", 6_000L, "اشتراكات", "كارت المشتريات", false, "ظرف تكنولوجيا"),
        ObligationSeed("صدقة شهرية", 10_000L, "صدقة", "حساب بنكي", true, "ظرف صدقة جارية"),
        ObligationSeed("جمعية العائلة", 0L, "جمعية", "حساب بنكي", true, "ظرف جمعيات"),
        ObligationSeed("صيانة السيارة", 12_000L, "صيانة", "نقدي", false, "ظرف السيارة")
    )

    /**
     * فواتير متكررة بتتخصم من ظرف، زي ما ماجيك وصف: الغاز والكهرباء جوه ظرف المرافق.
     *
     * مش من الأون لاين: بيتولّد لها بند جوه الظرف كل شهر غير مدفوع، وهو بيعلمه مسدد لما
     * يدفع. ونفس الشيء ينطبق على أي بند متكرر جوه ظرفه.
     */
    data class EnvelopeBillSeed(
        val name: String,
        val amount: Long,
        val category: String,
        val paymentTool: String,
        /** The envelope it is charged to, by the name the envelopes list uses. */
        val envelope: String
    )

    val envelopeBills = listOf(
        EnvelopeBillSeed("غاز", 10_000L, "مرافق", "نقدي", "ظرف المرافق"),
        EnvelopeBillSeed("كهرباء", 18_000L, "مرافق", "حساب بنكي", "ظرف المرافق")
    )

    /**
     * One spend inside a past month: which envelope, what he wrote, how much, and how many
     * days after the month started. Days, not dates: a month runs from the payday to the day
     * before the next one, so the offset keeps every row inside its own window whatever the
     * payday is.
     */
    data class HistorySpend(
        val envelope: String,
        val description: String,
        val amount: Long,
        val dayOffset: Int
    )

    /** A month before the open one, with its own spends and whether it was closed. */
    data class HistoryMonth(
        val year: Int,
        val month: Int,
        val isClosed: Boolean,
        val spends: List<HistorySpend>
    ) {
        val totalSpent: Long get() = spends.sumOf { it.amount }
    }

    /**
     * Three months before the open one, so التقارير has a shape instead of a single point:
     * the totals rise, fall and dip (5,055 then 6,930 then 4,340 EGP), and two of the three
     * are closed so «مقفول» is visible in the screens that show it.
     *
     * The amounts are sample money, not anybody's: round figures on generic envelope names,
     * the same eight envelopes the current month uses.
     */
    val history = listOf(
        HistoryMonth(
            year = 2026,
            month = 9,
            isClosed = true,
            spends = listOf(
                HistorySpend("ظرف مصروف البيت", "سوبر ماركت", 120_000L, 2),
                HistorySpend("ظرف مصروف البيت", "خضار وفاكهة", 60_000L, 9),
                HistorySpend("ظرف المرافق", "كهرباء", 35_000L, 6),
                HistorySpend("ظرف المرافق", "غاز", 20_000L, 12),
                HistorySpend("ظرف المواصلات", "بنزين", 52_000L, 4),
                HistorySpend("ظرف المواصلات", "تاكسي", 20_000L, 18),
                HistorySpend("ظرف الطعام خارج المنزل", "عشاء برّه", 130_000L, 21),
                HistorySpend("ظرف الطوارئ", "صيدلية", 30_000L, 25),
                HistorySpend("ظرف الصحة", "دكتور", 38_500L, 27)
            )
        ),
        HistoryMonth(
            year = 2026,
            month = 10,
            isClosed = true,
            spends = listOf(
                HistorySpend("ظرف مصروف البيت", "سوبر ماركت", 150_000L, 1),
                HistorySpend("ظرف مصروف البيت", "لحوم", 60_000L, 11),
                HistorySpend("ظرف المرافق", "كهرباء", 40_000L, 5),
                HistorySpend("ظرف المرافق", "مياه", 20_000L, 13),
                HistorySpend("ظرف المواصلات", "بنزين", 60_000L, 3),
                HistorySpend("ظرف المواصلات", "صيانة", 20_000L, 16),
                HistorySpend("ظرف الطعام خارج المنزل", "مطعم", 165_000L, 20),
                HistorySpend("ظرف الطوارئ", "إصلاح", 45_000L, 22),
                HistorySpend("ظرف التعليم", "كتب", 70_000L, 8),
                HistorySpend("ظرف الصحة", "تحاليل", 63_000L, 26)
            )
        ),
        HistoryMonth(
            year = 2026,
            month = 11,
            isClosed = false,
            spends = listOf(
                HistorySpend("ظرف مصروف البيت", "سوبر ماركت", 110_000L, 2),
                HistorySpend("ظرف مصروف البيت", "منظفات", 40_000L, 14),
                HistorySpend("ظرف المرافق", "كهرباء", 38_000L, 6),
                HistorySpend("ظرف المرافق", "غاز", 20_000L, 15),
                HistorySpend("ظرف المواصلات", "بنزين", 56_000L, 4),
                HistorySpend("ظرف المواصلات", "مترو", 20_000L, 19),
                HistorySpend("ظرف الطعام خارج المنزل", "فطار برّه", 95_000L, 23),
                HistorySpend("ظرف الطوارئ", "قطع غيار", 20_000L, 24),
                HistorySpend("ظرف التعليم", "كورس", 35_000L, 10)
            )
        )
    )

    /**
     * Two installments: obligations with an end month, so «الأقساط» and the purchases card
     * have real figures instead of the empty state. They are seeded apart from [obligations]
     * because an installment is created by its own call, and the fixed bills keep their own
     * list.
     */
    data class InstallmentSeed(
        val name: String,
        val amount: Long,
        val months: Int,
        val paymentTool: String,
        val category: String,
        /** How many months before the open month it started. */
        val startedMonthsAgo: Int
    )

    /**
     * الأقساط اللي خلصت خلاص: تاريخ على كارت المشتريات، مش استحقاق شهري. الأرقام من
     * ماجيك: أجهزة ٣,٠٠٠ (٥٠٠ × ٦)، ثلاجة ٤,٠٠٠ (٥٠٠ × ٨). مفيش قسط شغال.
     */
    val installments = listOf(
        InstallmentSeed("قسط الأجهزة", 50_000L, 6, "كارت المشتريات", "مشتريات منزلية", 6),
        InstallmentSeed("قسط الثلاجة", 50_000L, 8, "كارت المشتريات", "مشتريات منزلية", 8)
    )

    /** مصروف واحد اتدفع مرة: اللابتوب ٢٥٠، مش قسط. */
    val extraExpenses = listOf(
        ExtraExpenseSeed("لابتوب", 25_000L)
    )

    data class ExtraExpenseSeed(
        val description: String,
        val amount: Long
    )
}
