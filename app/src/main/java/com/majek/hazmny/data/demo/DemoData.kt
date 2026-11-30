package com.majek.hazmny.data.demo

/**
 * Demo data taken verbatim from the owner's tracking sheet
 * (Google Sheets: "قاعدة بيانات المصروفات" + "الاظرف" + "الرئيسية", December 2026).
 *
 * It exists only to make the app usable while building it, and is seeded in
 * debug builds only. It is deleted before release (see STATUS.md → Decisions).
 *
 * Amounts are piastres: 1 EGP = 100.
 */
object DemoData {

    const val YEAR = 2026
    const val MONTH = 12
    const val SALARY_PIASTRES = 1_509_500L // 15,095 EGP
    const val PAYDAY = 22

    data class EnvelopeSeed(
        val name: String,
        val allocation: Long,
        val isActive: Boolean,
        val sortOrder: Int,
    )

    data class ObligationSeed(
        val name: String,
        val amount: Long,
        val category: String,
        val paymentTool: String,
        val paidThisMonth: Boolean,
    )

    /** "الاظرف" sheet — 7 active envelopes + 1 inactive. Total active = 8,550 EGP. */
    val envelopes = listOf(
        EnvelopeSeed("ظرف مصروف البيت", 400_000L, true, 1),
        EnvelopeSeed("ظرف المرافق", 40_000L, true, 2),
        EnvelopeSeed("ظرف عليا", 210_000L, true, 3),
        EnvelopeSeed("ظرف يونس", 75_000L, true, 4),
        EnvelopeSeed("ظرف الطوارئ", 20_000L, true, 5),
        EnvelopeSeed("ظرف الخروج", 40_000L, true, 6),
        EnvelopeSeed("ظرف السيارة", 100_000L, false, 7),
        EnvelopeSeed("ظرف العمارة", 70_000L, true, 8),
    )

    /**
     * "قاعدة بيانات المصروفات" sheet — rows whose payment method is أون لاين
     * and whose status is نشط. Total = 2,170 EGP, matching "الرئيسية".
     * paidThisMonth comes from the True/False column of the same month.
     */
    val obligations = listOf(
        ObligationSeed("قسط المراوح العربي", 15_500L, "مشتريات منزلية", "كارت المشتريات", true),
        ObligationSeed("باقة الموبايل", 21_500L, "اتصالات", "حساب بنكي", false),
        ObligationSeed("وثيقة التأمين", 24_000L, "تأمين", "حساب بنكي", true),
        ObligationSeed("إنترنت ADSL", 45_000L, "اتصالات", "حساب بنكي", false),
        ObligationSeed("قسط التكييف كارت نغم", 56_000L, "مشتريات منزلية", "حساب بنكي", true),
        ObligationSeed("خطوط محمول", 10_000L, "اتصالات", "حساب بنكي", true),
        ObligationSeed("أسماء الشاطر", 30_000L, "صدقة", "حساب بنكي", true),
        ObligationSeed("جمعية نغم", 0L, "جمعية", "حساب بنكي", true),
        ObligationSeed("غاز", 10_000L, "مرافق", "حساب بنكي", true),
        ObligationSeed("إسلام نظافة", 5_000L, "صدقة", "نقدي", false),
    )
}
