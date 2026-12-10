package com.majek.hazmny.ui.share

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The shared month image: drawn at a fixed size, and its figures are the ones handed in. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class MonthSummaryImageTest {

    private val share = MonthSummaryShare(
        monthLabel = "نوفمبر 2026",
        incomePiastres = 850_000L,
        spentPiastres = 558_000L,
        remainingPiastres = 292_000L,
        envelopes = listOf(
            ShareEnvelopeRow("ظرف مصروف البيت", 1_490_00L, 3_000_00L),
            ShareEnvelopeRow("ظرف التعليم", 240_00L, 600_00L),
            ShareEnvelopeRow("ظرف المواصلات", 200_00L, 500_00L),
            ShareEnvelopeRow("ظرف المرافق", 60_00L, 600_00L)
        )
    )

    @Test
    fun theImageIsTheSizeItSaysAndHasTheAppsColours() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = MonthSummaryImage.render(context, share)

        assertEquals(MonthSummaryImage.WIDTH, bitmap.width)
        assertEquals(MonthSummaryImage.HEIGHT, bitmap.height)
        // The header is navy (a gradient, so a range rather than one value), the body white:
        // both were actually painted.
        val headerPixel = bitmap.getPixel(40, 40)
        val red = android.graphics.Color.red(headerPixel)
        val blue = android.graphics.Color.blue(headerPixel)
        assertTrue("header should be navy, was $headerPixel", blue > red + 30 && blue > 60)
        assertEquals(0xFFFFFFFF.toInt(), bitmap.getPixel(40, MonthSummaryImage.HEIGHT - 200))

        val out = File("build/screenshots/month-summary-share.png").apply { parentFile?.mkdirs() }
        out.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(out.length() > 10_000L)
    }
}
