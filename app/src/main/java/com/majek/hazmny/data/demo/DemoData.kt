package com.majek.hazmny.data.demo

import com.majek.hazmny.data.database.entities.PaymentMethod
import java.time.LocalDate

/**
 * Demo data taken from the owner's tracking sheet
 * (Google Sheets: "قاعدة بيانات المصروفات" + "الاظرف" + "الشهر", December 2026).
 *
 * It exists only to make the app usable while building it, and is seeded in
 * debug builds only. It is deleted before release (see STATUS.md → Decisions).
 *
 * Rules taken from the owner (2026-11-30):
 * - An envelope is reserved cash spent in parts during the month.
 * - A fixed obligation is paid once per month, online or cash, and never
 *   belongs to an envelope (e.g. جمعية العمرة).
 *
 * Amounts are piastres: 1 EGP = 100.
 */
object DemoData {

    const val YEAR = 2026
    const val MONTH = 12
    const val PREVIOUS_MONTH = 11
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
        val paymentMethod: PaymentMethod,
        val paidThisMonth: Boolean,
        val startDate: LocalDate? = null,
        val endDate: LocalDate? = null,
    )

    data class EntrySeed(
        val envelopeName: String,
        val description: String,
        val amount: Long,
        val day: Int,
    )

    data class ExtraSeed(
        val description: String,
        val amount: Long,
        val day: Int,
    )

    /**
     * "الاظرف" sheet — 8 active envelopes + 1 inactive.
     * Active total = 9,550 EGP, including the personal-money envelope.
     */
    val envelopes = listOf(
        EnvelopeSeed("ظرف مصروف البيت", 400_000L, true, 1),
        EnvelopeSeed("ظرف المرافق", 40_000L, true, 2),
        EnvelopeSeed("ظرف عليا", 210_000L, true, 3),
        EnvelopeSeed("ظرف يونس", 75_000L, true, 4),
        EnvelopeSeed("ظرف الطوارئ", 20_000L, true, 5),
        EnvelopeSeed("ظرف الخروج", 40_000L, true, 6),
        EnvelopeSeed("ظرف السيارة", 100_000L, false, 7),
        EnvelopeSeed("ظرف العمارة", 70_000L, true, 8),
        EnvelopeSeed("ظرف مصاريف شخصية", 100_000L, true, 9),
    )

    /**
     * "قاعدة بيانات المصروفات" sheet — active rows, December 2026.
     * Online rows ended before December (التكييف، جمعية نغم) are kept in the
     * dataset with their end date: the month engine must skip them, and the
     * demo proves it. Cash rows that are paid once are fixed obligations too.
     */
    val obligations = listOf(
        ObligationSeed(
            name = "قسط المراوح العربي",
            amount = 15_500L,
            category = "مشتريات منزلية",
            paymentTool = "كارت المشتريات",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
            startDate = LocalDate.of(2026, 4, 1),
            endDate = LocalDate.of(2027, 10, 31),
        ),
        ObligationSeed(
            name = "باقة الموبايل",
            amount = 21_500L,
            category = "اتصالات",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = false,
        ),
        ObligationSeed(
            name = "وثيقة التأمين",
            amount = 24_000L,
            category = "تأمين",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
        ),
        ObligationSeed(
            name = "إنترنت ADSL",
            amount = 45_000L,
            category = "اتصالات",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = false,
        ),
        ObligationSeed(
            name = "قسط التكييف كارت نغم",
            amount = 56_000L,
            category = "مشتريات منزلية",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
            startDate = LocalDate.of(2024, 5, 1),
            endDate = LocalDate.of(2026, 5, 31),
        ),
        ObligationSeed(
            name = "خطوط محمول",
            amount = 10_000L,
            category = "اتصالات",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
        ),
        ObligationSeed(
            name = "أسماء الشاطر",
            amount = 30_000L,
            category = "صدقة",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
        ),
        ObligationSeed(
            name = "جمعية نغم",
            amount = 0L,
            category = "جمعية",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
            startDate = LocalDate.of(2024, 7, 1),
            endDate = LocalDate.of(2026, 9, 30),
        ),
        ObligationSeed(
            name = "غاز",
            amount = 10_000L,
            category = "مرافق",
            paymentTool = "حساب بنكي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = true,
        ),
        ObligationSeed(
            name = "إسلام نظافة",
            amount = 5_000L,
            category = "صدقة",
            paymentTool = "نقدي",
            paymentMethod = PaymentMethod.ONLINE,
            paidThisMonth = false,
        ),
        // A fixed cash payment paid once a month: it must never become an envelope.
        ObligationSeed(
            name = "جمعية العمرة",
            amount = 250_000L,
            category = "جمعية",
            paymentTool = "نقدي",
            paymentMethod = PaymentMethod.CASH,
            paidThisMonth = false,
        ),
    )

    /** Expenses inside envelopes for the open demo month (December). */
    val entries = listOf(
        EntrySeed("ظرف مصروف البيت", "بقالة الأسبوع", 150_000L, 2),
        EntrySeed("ظرف مصروف البيت", "خضار وفاكهة", 45_000L, 3),
        EntrySeed("ظرف مصروف البيت", "فراخ ولحمة", 30_000L, 5),
        EntrySeed("ظرف عليا", "مصاريف مدرسة", 20_000L, 4),
        EntrySeed("ظرف يونس", "مصاريف يونس", 15_000L, 6),
        EntrySeed("ظرف الخروج", "خروجة الويكند", 20_000L, 7),
        EntrySeed("ظرف مصاريف شخصية", "مواصلات وشخصي", 30_000L, 8),
    )

    /** Expenses inside envelopes for the closed previous month (November). */
    val previousMonthEntries = listOf(
        EntrySeed("ظرف مصروف البيت", "بقالة الشهر", 380_000L, 3),
        EntrySeed("ظرف عليا", "مصاريف مدرسة", 120_000L, 5),
        EntrySeed("ظرف الخروج", "خروجة العيد", 30_000L, 9),
    )

    /** Extra expenses paid from the remaining balance of the demo month. */
    val extraExpenses = listOf(
        ExtraSeed("حلاق", 8_000L, 9),
    )
}
