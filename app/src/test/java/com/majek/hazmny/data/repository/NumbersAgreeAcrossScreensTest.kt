package com.majek.hazmny.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.Wallet
import com.majek.hazmny.data.WalletMath
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.ui.installments.InstallmentMath
import com.majek.hazmny.data.database.entities.Envelope
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * شرط الإصدار الجديد: الأرقام لازم تتطابق بين كل الشاشات، مش الشاشات تفتح بس.
 *
 * البيانات بتتضاف زي ما شخص بيعملها: شهر، أظرف، مصاريف، بند متعلّم مسدد، مصروف إضافي،
 * فاتورة أون لاين مدفوعة، وظرف بيتحذف. بعدها كل رقم بيتقرا من نفس الاستدعاء اللي الشاشة
 * بتقرا منه، ويتقارن بالباقي:
 *
 *  - كارت الظرف (تبويب الأظرف والتاريخ) = تفاصيل الظرف = الترحيل.
 *  - منصرف الشهر (الرئيسية) = مجموع شرايح الدونات = تقرير السنة لنفس الشهر.
 *  - «بدون ظرف» بيدخل في المنصرف، فالمجموع بيساوي اللي في السجل.
 *  - استخدام الكارت بيتحسب من صفوف الكارت بس، مش من كل مصروف.
 */
@RunWith(AndroidJUnit4::class)
class NumbersAgreeAcrossScreensTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    private var monthId = 0L
    private var houseId = 0L
    private var utilitiesId = 0L
    private var belovedId = 0L
    private var houseRowId = 0L
    private var utilitiesRowId = 0L
    private var belovedRowId = 0L
    private var electricityItemId = 0L

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun seedTheMonth() {
        monthId = repository.createMonth(2026, 12, salaryPiastres = 3_000_000L, payday = 25)

        houseId = repository.createEnvelope("ظرف البيت", kind = Envelope.KIND_VARIABLE)
        utilitiesId = repository.createEnvelope("ظرف المرافق", kind = Envelope.KIND_ITEMS)
        belovedId = repository.createEnvelope("محبوبة", kind = Envelope.KIND_VARIABLE)

        val rows = repository.getMonthEnvelopes(monthId).associateBy { it.envelopeId }
        houseRowId = rows.getValue(houseId).id
        utilitiesRowId = rows.getValue(utilitiesId).id
        belovedRowId = rows.getValue(belovedId).id

        repository.setEnvelopeAllocation(houseRowId, 500_000L)
        repository.setEnvelopeAllocation(belovedRowId, 200_000L)

        // ظرف البيت: مصروف كاش ١٢٠٠ ومصروف على الكارت ٣٠٠.
        repository.addEnvelopeEntry(houseRowId, "بقالة", 120_000L, LocalDate.of(2026, 12, 22), "cash")
        repository.addEnvelopeEntry(houseRowId, "مفك", 30_000L, LocalDate.of(2026, 12, 23), "card")

        // ظرف المرافق: ٤٠٠ على ٣ بنود، كهرباء ٢٠٠ متعلّمة مسدد.
        electricityItemId = repository.addEnvelopeItem(utilitiesRowId, "كهرباء", 200_00L, isPaid = true)
        repository.addEnvelopeItem(utilitiesRowId, "مياه", 100_00L)
        repository.addEnvelopeItem(utilitiesRowId, "غاز", 100_00L)

        // ظرف بيتحذف بعد ما اتصرف جوّه ٩٠٠.
        repository.addEnvelopeEntry(belovedRowId, "هدية", 90_000L, LocalDate.of(2026, 12, 24), "cash")

        // مصروف إضافي وفاتورة أون لاين مدفوعة على الكارت.
        repository.addExtraExpense(monthId, "هدية العيد", 40_000L, LocalDate.of(2026, 12, 25), "cash")
        val obligationId = repository.createOnlineObligation(
            name = "النت",
            amountPiastres = 60_000L,
            category = "بيت",
            paymentTool = "card"
        )
        val payment = repository.getOnlinePaymentsWithNames(monthId)
            .first { it.obligationId == obligationId }
        repository.markOnlinePaid(payment.id, true, "card")

        // قسط شهري على الكارت: ١٥٥ جنيه لمدة ١٤ شهر، بيتحسب مرة واحدة بس في «مستخدم».
        repository.createInstallment(
            name = "قسط المروحة العربي",
            amountPiastres = 155_00L,
            months = 14,
            paymentTool = "card"
        )

        repository.deleteEnvelope(belovedId)
    }

    /**
     * المحافظ: الرئيسية وشاشة المحافظ بيقروا نفس الاستدعاء (`walletBalances`)، فالإجمالي
     * اللي على الكارت هو مجموع المحافظ التلاتة بالظبط. والتحويل بين محفظتين بيحرّك فلوس
     * من واحدة للتانية ومابيغيّرش الإجمالي — لو غيّره، يبقى التحويل اتخصم مرتين.
     */
    @Test
    fun walletTotalIsOneFigureAndATransferMovesMoneyWithoutChangingIt() = runBlocking {
        seedTheMonth()
        repository.setWalletOpenings(
            amounts = mapOf(Wallet.CASH to 100_000L, Wallet.BANK to 500_000L, Wallet.CARD to 0L),
            asOf = LocalDate.now().minusDays(1)
        )

        val before = repository.walletBalances()
        val beforeTotal = WalletMath.total(before)
        assertEquals(
            "الإجمالي لازم يبقى مجموع المحافظ التلاتة",
            before.sumOf { it.piastres },
            beforeTotal
        )

        repository.addWalletTransfer(from = Wallet.BANK, to = Wallet.CASH, amountPiastres = 50_000L)

        val after = repository.walletBalances()
        assertEquals("التحويل مابيغيّرش إجمالي اللي معاه", beforeTotal, WalletMath.total(after))
        assertEquals(
            "الكاش زاد بالمبلغ المحوّل",
            before.first { it.wallet == Wallet.CASH }.piastres + 50_000L,
            after.first { it.wallet == Wallet.CASH }.piastres
        )
        assertEquals(
            "البنك قل بالمبلغ المحوّل",
            before.first { it.wallet == Wallet.BANK }.piastres - 50_000L,
            after.first { it.wallet == Wallet.BANK }.piastres
        )
    }

    @Test
    fun theEnvelopeCardTheDetailAndTheCarrySayTheSameNumber() = runBlocking {
        seedTheMonth()
        val cards = repository.getEnvelopeBalances(monthId).associateBy { it.name }

        // ظرف البيت: ١٢٠٠ كاش + ٣٠٠ كارت.
        assertEquals(150_000L, cards.getValue("ظرف البيت").spentPiastres)
        // ظرف المرافق: البند المسدد بس، والمخصص مجموع البنود.
        assertEquals(400_00L, cards.getValue("ظرف المرافق").allocatedPiastres)
        assertEquals(200_00L, cards.getValue("ظرف المرافق").spentPiastres)

        // تفاصيل الظرف = الكارت.
        val utilitiesDetail = requireNotNull(repository.getEnvelopeDetail(utilitiesRowId))
        assertEquals(
            cards.getValue("ظرف المرافق").spentPiastres,
            utilitiesDetail.items.filter { it.isPaid }.sumOf { it.amount }
        )

        // الترحيل للشهر الجاي بيشوف نفس المدفوع.
        val carrySpend = repository.getEnvelopeSpentTotals(monthId)
        assertEquals(150_000L, carrySpend[houseId])
        assertEquals(200_00L, carrySpend[utilitiesId])

        // والظرف المحذوف مابقاش له صف في الشهر.
        assertTrue(cards.keys.none { it == "محبوبة" })
    }

    @Test
    fun theMonthTotalTheDonutAndTheYearReportAgree() = runBlocking {
        seedTheMonth()

        val summary = repository.getMonthSummary(monthId)
        val orphan = repository.getOrphanEnvelopeSpend(monthId)
        val cards = repository.getEnvelopeBalances(monthId)

        // شرايح الدونات للشهر: كروت الأظرف + «بدون ظرف».
        val donutTotal = cards.sumOf { it.spentPiastres } + orphan
        assertEquals(
            "الدونات لازم تساوي المنصرف في الرئيسية",
            summary.cashSpent,
            donutTotal
        )
        assertEquals("والظرف المحذوف بيتحسب تحت بدون ظرف", 90_000L, orphan)

        // تقرير السنة لنفس الشهر.
        val year = repository.getYearEnvelopeTotals(2026)
        assertEquals(
            "تقرير السنة لنفس الشهر",
            summary.cashSpent,
            year.sumOf { it.spent }
        )
        assertEquals(90_000L, year.first { it.name == ORPHAN_ENVELOPE_LABEL }.spent)

        // دونات آخر ٣ شهور كمان.
        val quarter = repository.getEnvelopeSpendOverMonths(monthId, 3)
        assertEquals(summary.cashSpent, quarter.sumOf { it.spent })

        // المصروف الكلي = منصرف الأظرف (١٥٠ + ٢٠ + ٩٠ بدون ظرف) + الإضافي ٤٠ + الأون لاين ٦٠.
        assertEquals(
            360_000L,
            repository.getMonthSpentTotal(monthId)
        )
        assertEquals(
            360_000L,
            summary.cashSpent + summary.extraSpent + summary.onlinePaid
        )

        // الكارت: صفوف الكارت بس (٣٠٠ ظرف + ٦٠٠ فاتورة)، من غير الكاش.
        assertEquals(90_000L, repository.getCardSpending(monthId))
    }

    @Test
    fun theCardSaysTheSameThingOnTheDashboardAndOnItsOwnScreen() = runBlocking {
        seedTheMonth()
        val summary = repository.getCardSummary(monthId)

        // القسط الشهري والمتبقي على الأقساط — نفس الرقمين اللي الشاشتين بيعرضوه.
        assertEquals(155_00L, summary.installmentsMonthlyPiastres)
        // المتبقي = الشهري × الشهور المتبقية، والشهور بتتحسب من مرساة الشهر المفتوح
        // (نافذة القبض ٢٥ ← ٢٤) مش من أول الشهر الميلادي. الرقم بقى ١٥ مش ١٤ في أول
        // أيام النافذة، وده المقصود من توحيد المرساة.
        val anchor = repository.openMonthAnchor()
        val installment = repository.getInstallments(today = anchor).single()
        val monthsLeft = InstallmentMath.monthsRemaining(
            installment.startDate ?: anchor,
            installment.endDate ?: anchor,
            anchor
        )
        assertEquals(
            "المتبقي = الشهري × الشهور المتبقية من مرساة القبض",
            155_00L * monthsLeft,
            summary.installmentsRemainingPiastres
        )
        assertEquals(1, summary.installmentsCount)

        // «مستخدم» = مشتريات الكارت ٣٠٠ + الفواتير المستحقة على الكارت ٦٠٠ + القسط ١٥٥
        // اللي مش محسوب فيهم. كل واحد مرة واحدة.
        assertEquals(30_000L + 60_000L + 155_00L, summary.usedThisMonthPiastres)

        // ولما القسط يتدفع بكارت بيدخل جوه الفواتير، فمايتضافش تاني.
        val installmentPayment = repository.getOnlinePaymentsWithNames(monthId)
            .first { it.obligationName == "قسط المروحة العربي" }
        repository.markOnlinePaid(installmentPayment.id, true, "card")

        val afterPaid = repository.getCardSummary(monthId)
        assertEquals(
            "مفيش ازدواج: القسط دخل الفواتير وخرج من الإضافة",
            30_000L + 60_000L + 155_00L,
            afterPaid.usedThisMonthPiastres
        )
        assertEquals(
            "والمتبقي على الأقساط زي ما هو",
            summary.installmentsRemainingPiastres,
            afterPaid.installmentsRemainingPiastres
        )
    }

    @Test
    fun unpayingTheItemMovesEveryOneOfThoseNumbersBack() = runBlocking {
        seedTheMonth()
        val before = repository.getMonthSummary(monthId).cashSpent

        repository.setEnvelopeItemPaid(electricityItemId, false)

        val after = repository.getMonthSummary(monthId)
        assertEquals("المنصرف نزل بمقدار البند", before - 200_00L, after.cashSpent)
        assertEquals(
            "والدونات نزلت معاه",
            after.cashSpent,
            repository.getEnvelopeBalances(monthId).sumOf { it.spentPiastres } +
                repository.getOrphanEnvelopeSpend(monthId)
        )
        assertEquals(
            "وتقرير السنة كمان",
            after.cashSpent,
            repository.getYearEnvelopeTotals(2026).sumOf { it.spent }
        )
    }
}
