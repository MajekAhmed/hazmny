package com.majek.hazmny.ui.installments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * الرقمين اللي كارت المشتريات بيعرضهم: «إجمالي الأقساط شهرياً» و«متبقي على الأقساط كلها».
 *
 * الحالة اللي جت من تليفون ماجيك: تلات أقساط مكررة «تكييف اسكندرية»، كل واحد ١,٢٨٨٫٣٣
 * في الشهر وفاضل له ٦ شهور. الشاشة قالت ٣,٨٦٥ للاتنين، واللي المفروض يطلع ٣,٨٦٥ شهريًا
 * و٢٣,١٩٠ متبقي. الاختبار ده بيثبّت الفرق: المتبقي = الشهري × الشهور المتبقية، مش
 * مجموع الشهري.
 */
class InstallmentsTotalsTest {

    /** نفس أرقامه بالقرش: ١,٢٨٨٫٣٣ + ١,٢٨٨٫٣٣ + ١,٢٨٨٫٣٤ = ٣,٨٦٥٫٠٠ */
    private fun threeDuplicates(monthsRemaining: Int) = listOf(
        InstallmentRow(
            id = 1L, name = "تكييف اسكندرية", monthlyPiastres = 128_833L,
            monthsRemaining = monthsRemaining, totalMonths = 18
        ),
        InstallmentRow(
            id = 2L, name = "تكييف اسكندرية", monthlyPiastres = 128_833L,
            monthsRemaining = monthsRemaining, totalMonths = 12
        ),
        InstallmentRow(
            id = 3L, name = "تكييف اسكندرية", monthlyPiastres = 128_834L,
            monthsRemaining = monthsRemaining, totalMonths = 12
        )
    )

    @Test
    fun theRemainingIsNotTheMonthlySumWhenMoreThanOneMonthIsLeft() {
        val state = InstallmentsUiState(isLoading = false, rows = threeDuplicates(monthsRemaining = 6))

        assertEquals("الشهري: ٣,٨٦٥", 386_500L, state.monthlyTotalPiastres)
        assertEquals("المتبقي: ٣,٨٦٥ × ٦ = ٢٣,١٩٠", 2_319_000L, state.remainingTotalPiastres)
        assertNotEquals(
            "المتبقي مايساويش الشهري وفيه أكتر من شهر فاضل",
            state.monthlyTotalPiastres,
            state.remainingTotalPiastres
        )
    }

    @Test
    fun theyAreEqualOnlyWhenEveryInstallmentHasOneMonthLeft() {
        val state = InstallmentsUiState(isLoading = false, rows = threeDuplicates(monthsRemaining = 1))

        assertEquals(386_500L, state.monthlyTotalPiastres)
        assertEquals(
            "شهر واحد فاضل: المتبقي = الشهري، وده مش باج",
            386_500L,
            state.remainingTotalPiastres
        )
    }

    @Test
    fun anEmptyCardSaysZeroForBoth() {
        val state = InstallmentsUiState(isLoading = false, rows = emptyList())
        assertEquals(0L, state.monthlyTotalPiastres)
        assertEquals(0L, state.remainingTotalPiastres)
    }
}
