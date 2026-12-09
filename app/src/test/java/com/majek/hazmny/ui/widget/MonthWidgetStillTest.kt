package com.majek.hazmny.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.R
import com.majek.hazmny.data.lock.AppLock
import com.majek.hazmny.ui.format.formatPiastres
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * الشهر على الشاشة الرئيسية, drawn from the same RemoteViews the launcher hosts, at the
 * size a 4x2 cell gets. The figures here are a fixture; what is being checked is the tree
 * the widget actually inflates and the text it actually sets.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class MonthWidgetStillTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /**
     * The app runs Arabic RTL by default, and the launcher inflates the widget with the
     * app's own configuration. A plain test context is LTR, so the still would show a
     * direction his phone never shows; this context is the app's.
     */
    private val rtlContext: Context = run {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = android.content.res.Configuration(base.resources.configuration)
        val arabic = java.util.Locale("ar")
        config.setLocale(arabic)
        config.setLayoutDirection(arabic)
        base.createConfigurationContext(config)
    }

    private val figures = WidgetFigures(
        monthLabel = "ديسمبر 2026",
        remainingPiastres = 292_000L,
        spentPiastres = 558_000L
    )

    private fun inflate(figures: WidgetFigures): View {
        val parent = FrameLayout(rtlContext)
        val view = MonthWidget.render(rtlContext, figures).apply(rtlContext, parent)
        val density = rtlContext.resources.displayMetrics.density
        val width = (320 * density).toInt()
        val height = (140 * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
        return view
    }

    @Test
    fun theWidgetShowsTheMonthsOwnFigures() {
        val view = inflate(figures)

        assertEquals("ديسمبر 2026", view.findViewById<TextView>(R.id.widget_month).text.toString())
        assertEquals(
            formatPiastres(figures.remainingPiastres),
            view.findViewById<TextView>(R.id.widget_remaining).text.toString()
        )
        assertEquals(
            rtlContext.getString(R.string.widget_spent, formatPiastres(figures.spentPiastres)),
            view.findViewById<TextView>(R.id.widget_spent).text.toString()
        )
    }

    @Test
    fun theWidgetFollowsTheAppsOwnDirection() {
        val view = inflate(figures)

        assertEquals(View.LAYOUT_DIRECTION_RTL, view.layoutDirection)
    }

    @Test
    fun theMonthLabelUsesTheAppsLanguageAndLatinDigits() {
        val label = MonthWidget.monthLabel(rtlContext, 12, 2026)

        assertTrue(label, label.contains("ديسمبر"))
        assertTrue(label, label.contains("2026"))
    }

    @Test
    fun whileTheAppIsLockedTheWidgetShowsNoFigureAtAll() {
        AppLock.setPin(rtlContext, "4821")

        val view = inflate(figures)
        val texts = (0 until (view as android.view.ViewGroup).childCount)
            .map { view.getChildAt(it) }
            .filterIsInstance<TextView>()
            .map { it.text.toString() }

        assertTrue("the locked widget must draw something", texts.isNotEmpty())
        texts.forEach { line ->
            assertFalse("no figure may be readable on the home screen: $line", line.any { it.isDigit() })
        }
    }

    @Test
    fun theLockedWidgetAsItLooks() {
        AppLock.setPin(rtlContext, "4821")
        val view = inflate(figures)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val file = File("build/screenshots/widget-month-locked-ar.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun theWidgetAsItLooks() {
        val view = inflate(figures)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))

        val file = File("build/screenshots/widget-month-ar.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
