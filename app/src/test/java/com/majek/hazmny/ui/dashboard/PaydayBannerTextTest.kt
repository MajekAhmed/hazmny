package com.majek.hazmny.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class PaydayBannerTextTest {

    @Test
    fun sameDaySaysToday() {
        assertEquals("يوم القبض النهاردة", paydayBannerText(0))
        assertEquals("يوم القبض النهاردة", paydayBannerText(-3))
    }

    @Test
    fun oneDayIsSingularNotPlural() {
        assertEquals("يوم القبض عدّى من يوم واحد", paydayBannerText(1))
    }

    @Test
    fun twoDaysIsDual() {
        assertEquals("يوم القبض عدّى من يومين", paydayBannerText(2))
    }

    @Test
    fun threeToTenTakesPlural() {
        assertEquals("يوم القبض عدّى من 3 أيام", paydayBannerText(3))
        assertEquals("يوم القبض عدّى من 10 أيام", paydayBannerText(10))
    }

    @Test
    fun elevenAndAboveTakesSingular() {
        assertEquals("يوم القبض عدّى من 11 يوم", paydayBannerText(11))
        assertEquals("يوم القبض عدّى من 30 يوم", paydayBannerText(30))
    }
}
