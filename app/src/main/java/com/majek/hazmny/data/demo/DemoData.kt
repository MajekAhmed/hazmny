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
        val paidThisMonth: Boolean
    )

    /** Seven active envelopes, one of them at zero, plus one inactive. */
    val envelopes = listOf(
        EnvelopeSeed("ظرف مصروف البيت", 300_000L, true, 1),
        EnvelopeSeed("ظرف المرافق", 60_000L, true, 2),
        EnvelopeSeed("ظرف المواصلات", 80_000L, true, 3),
        EnvelopeSeed("ظرف الطعام خارج المنزل", 50_000L, true, 4),
        EnvelopeSeed("ظرف الطوارئ", 40_000L, true, 5),
        EnvelopeSeed("ظرف التعليم", 70_000L, true, 6),
        EnvelopeSeed("ظرف الصحة", 0L, true, 7),
        EnvelopeSeed("ظرف السفر", 50_000L, false, 8)
    )

    /** Sample online obligations: generic names, round amounts. */
    val obligations = listOf(
        ObligationSeed("اشتراك الإنترنت", 20_000L, "اتصالات", "حساب بنكي", true),
        ObligationSeed("باقة الموبايل", 15_000L, "اتصالات", "حساب بنكي", true),
        ObligationSeed("قسط الأجهزة", 40_000L, "مشتريات منزلية", "كارت المشتريات", false),
        ObligationSeed("تأمين طبي", 25_000L, "تأمين", "حساب بنكي", true),
        ObligationSeed("اشتراك تطبيقات", 6_000L, "اشتراكات", "كارت المشتريات", false),
        ObligationSeed("غاز", 10_000L, "مرافق", "نقدي", true),
        ObligationSeed("كهرباء", 18_000L, "مرافق", "حساب بنكي", false),
        ObligationSeed("صدقة شهرية", 10_000L, "صدقة", "حساب بنكي", true),
        ObligationSeed("جمعية العائلة", 0L, "جمعية", "حساب بنكي", true),
        ObligationSeed("صيانة السيارة", 12_000L, "صيانة", "نقدي", false)
    )
}
