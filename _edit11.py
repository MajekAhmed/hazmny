import re

# ---------- DAO: remove a month row for an installment that already ended ----------
p='app/src/main/java/com/majek/hazmny/data/database/dao/MonthOnlinePaymentDao.kt'
s=open(p,encoding='utf-8').read()
anchor='''    /** عدد الفواتير المدفوعة اللي بره الأظرف — نفس اللي قايمة الأون لاين بترسمه. */'''
assert s.count(anchor)==1
s=s.replace(anchor,'''    /**
     * قسط خلص قبل الشهر ده: صف الشهر بتاعه بيتشال، لأنه مش استحقاق. التاريخ بيفضل على
     * كارت المشتريات، والشهر مبيطلبش فلوسه.
     */
    @Query("DELETE FROM MonthOnlinePayment WHERE month_id = :monthId AND obligation_id = :obligationId")
    suspend fun deleteForMonth(monthId: Long, obligationId: Long)

''' + anchor,1)
open(p,'w',encoding='utf-8').write(s)

# ---------- createInstallment: an ended installment leaves no month row ----------
p='app/src/main/java/com/majek/hazmny/data/repository/HazmnyRepository.kt'
s=open(p,encoding='utf-8').read()
old='''        val id = createOnlineObligation(name, amountPiastres, category, paymentTool)
        val obligation = onlineObligationDao.getById(id) ?: return id
        onlineObligationDao.update(
            obligation.copy(startDate = start, endDate = end, updatedAt = LocalDate.now())
        )
        return id
    }'''
assert s.count(old)==1
s=s.replace(old,'''        val id = createOnlineObligation(name, amountPiastres, category, paymentTool)
        val obligation = onlineObligationDao.getById(id) ?: return id
        onlineObligationDao.update(
            obligation.copy(startDate = start, endDate = end, updatedAt = LocalDate.now())
        )
        // قسط خلص من شهور: مفيش صف في الشهر المفتوح، لأنه مش استحقاق — تاريخ على الكارت.
        val month = monthDao.getLatestMonth()
        if (month != null) {
            val monthStart = PaydayCalendar.startOf(month.year, month.month, month.salaryDay)
            if (end.isBefore(monthStart)) {
                monthOnlinePaymentDao.deleteForMonth(month.id, id)
            }
        }
        return id
    }''',1)
open(p,'w',encoding='utf-8').write(s)

# ---------- demo data: the three purchases are history ----------
p='app/src/main/java/com/majek/hazmny/data/demo/DemoData.kt'
s=open(p,encoding='utf-8').read()

old='''        ObligationSeed("قسط الأجهزة", 40_000L, "مشتريات منزلية", "كارت المشتريات", false, null),
'''
assert s.count(old)==1
s=s.replace(old,'',1)

old='''    val installments = listOf(
        InstallmentSeed("قسط الثلاجة", 40_000L, 5, "كارت المشتريات", "مشتريات منزلية", 2),
        InstallmentSeed("قسط اللابتوب", 25_000L, 3, "كارت المشتريات", "مشتريات منزلية", 1)
    )'''
assert s.count(old)==1
s=s.replace(old,'''    /**
     * الأقساط اللي خلصت خلاص: تاريخ على كارت المشتريات، مش استحقاق شهري. ماجيك قال
     * الأرقام دي بنفسه: أجهزة ٣,٠٠٠ (٥٠٠ × ٦)، ثلاجة ٤,٠٠٠ (٥٠٠ × ٨). مفيش قسط شغال.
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
    )''',1)
open(p,'w',encoding='utf-8').write(s)
print('ok')
