package com.majek.hazmny.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.majek.hazmny.R
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.lock.AppLock
import com.majek.hazmny.data.prefs.LanguagePrefs
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyActivity
import com.majek.hazmny.ui.format.formatPiastres
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

/** What the widget draws: the month's own figures, the same rows the screens read. */
data class WidgetFigures(
    val monthLabel: String,
    val remainingPiastres: Long,
    val spentPiastres: Long
)

/**
 * الشهر على الشاشة الرئيسية.
 *
 * The figures come from [HazmnyRepository.getMonthSummary], the same summary the screens
 * are built from, so the widget can never disagree with the app. Tapping it opens حزمني.
 */
object MonthWidget {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Builds the widget's tree. Kept separate from loading so a still can render it.
     *
     * While the app has a lock, the home screen shows no figure at all: the locked face is
     * the logo, the name and one line. The numbers are only ever inside the app, behind
     * the PIN, which is what he chose.
     */
    fun render(context: Context, figures: WidgetFigures): RemoteViews =
        if (AppLock.isEnabled(context)) lockedViews(context)
        else figuresViews(context, figures)

    /** The face shown while the app is locked: nothing to read over his shoulder. */
    fun lockedViews(context: Context): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_month_locked).apply {
            setInt(
                R.id.widget_root,
                "setLayoutDirection",
                if (LanguagePrefs.read(context) == LanguagePrefs.ARABIC) {
                    View.LAYOUT_DIRECTION_RTL
                } else {
                    View.LAYOUT_DIRECTION_LTR
                }
            )
            setOnClickPendingIntent(R.id.widget_root, openApp(context))
        }

    private fun figuresViews(context: Context, figures: WidgetFigures): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_month).apply {
            // The launcher inflates this with its own direction, which would put the
            // Arabic lines on one side and the figure on the other. The app's own language
            // decides it instead, exactly as it does for the screens inside the app.
            setInt(
                R.id.widget_root,
                "setLayoutDirection",
                if (LanguagePrefs.read(context) == LanguagePrefs.ARABIC) {
                    View.LAYOUT_DIRECTION_RTL
                } else {
                    View.LAYOUT_DIRECTION_LTR
                }
            )
            setTextViewText(R.id.widget_month, figures.monthLabel)
            setTextViewText(R.id.widget_remaining, formatPiastres(figures.remainingPiastres))
            setTextViewText(
                R.id.widget_spent,
                context.getString(R.string.widget_spent, formatPiastres(figures.spentPiastres))
            )
            setOnClickPendingIntent(R.id.widget_root, openApp(context))
            // «+» على الودجت: نفس اختصار الشاشة الرئيسية، بيفتح شيت الإضافة على طول.
            setOnClickPendingIntent(R.id.widget_add, quickAdd(context))
        }

    /** Reads the latest month and paints every widget on the home screen. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        scope.launch {
            val figures = runCatching {
                val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(app))
                val month = repository.getLatestMonth() ?: return@runCatching null
                val summary = repository.getMonthSummary(month.id)
                WidgetFigures(
                    monthLabel = monthLabel(app, month.displayMonth, month.displayYear),
                    remainingPiastres = summary.remaining,
                    spentPiastres = summary.cashSpent + summary.extraSpent + summary.onlinePaid
                )
            }.getOrNull() ?: return@launch
            updateAll(app, figures)
        }
    }

    fun updateAll(context: Context, figures: WidgetFigures) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, MonthWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = render(context, figures)
        manager.updateAppWidget(ids, views)
    }

    /** "ديسمبر 2026", in the app's own language and with Latin digits like every figure. */
    fun monthLabel(context: Context, month: Int, year: Int): String {
        val locale = Locale(LanguagePrefs.read(context))
        return DateTimeFormatter.ofPattern("MMMM yyyy", locale)
            .withDecimalStyle(DecimalStyle.STANDARD)
            .format(YearMonth.of(year, month))
    }

    /** Opens حزمني straight on شيت الإضافة, the same way the launcher shortcut does. */
    private fun quickAdd(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        1,
        Intent(context, HazmnyActivity::class.java)
            .setAction(QuickAdd.ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, HazmnyActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
