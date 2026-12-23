package com.majek.hazmny.data.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.majek.hazmny.R
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.prefs.NotificationPrefs
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyActivity
import com.majek.hazmny.ui.format.formatMonthYear
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * The payday came: the month he is in is over, and a new one is his to open.
 *
 * The month is read here rather than trusted from the alarm: the alarm was booked up to a month
 * earlier, and he may have opened the month in the meantime. Closed or still open makes no
 * difference — closing a month is not starting the next one.
 */
class PaydayReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        if (!NotificationPrefs.isEnabled(app) || !NotificationPrefs.isPaydayEnabled(app)) return
        if (!PaydayReminders.canNotify(app)) return
        PaydayReminders.ensureChannel(app)

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(app))
                val month = repository.getLatestMonth()
                if (month != null) {
                    val next = PaydayCalendar.startOfNext(month.year, month.month, month.salaryDay)
                    val alreadyOpen = repository.getMonthByMonthYear(next.monthValue, next.year) != null
                    // A moment still ahead means the alarm came early: nothing to say yet.
                    if (!alreadyOpen && !LocalDate.now().isBefore(next)) {
                        post(app, month.displayMonth, month.displayYear)
                    }
                }
                // Either way the alarm is booked again from what the database says now.
                PaydayBook.sync(app, repository)
            } catch (error: Exception) {
                // A notice that cannot be posted is not worth crashing the alarm for.
            } finally {
                pending.finish()
            }
        }
    }

    private fun post(context: Context, month: Int, year: Int) {
        val locale = context.resources.configuration.locales[0]
        val open = PendingIntent.getActivity(
            context,
            PaydayReminders.CHANNEL_ID.hashCode(),
            Intent(context, HazmnyActivity::class.java)
                .putExtra(PaydayReminders.EXTRA_OPEN_MONTH_SHEET, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PaydayReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder_bell)
            .setContentTitle(context.getString(R.string.payday_notice_title))
            .setContentText(
                context.getString(
                    R.string.payday_notice_body,
                    formatMonthYear(month, year, locale)
                )
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(PaydayReminders.CHANNEL_ID.hashCode(), notification)
        }
    }
}
