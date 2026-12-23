package com.majek.hazmny.data.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.majek.hazmny.R

/**
 * The notice on the day the next month starts: the payday came, so the month he is in is over
 * and a new one is his to open.
 *
 * It is its own channel on purpose. «تذكيرات الفواتير» is about a bill he chose a moment for;
 * this one is about the month itself, and Android's own switch can silence one without the other.
 * Like the bill reminders it is an ordinary inexact alarm: a few minutes either way changes
 * nothing, and the app never asks for the exact-alarm permission.
 */
object PaydayReminders {

    const val CHANNEL_ID = "payday_notice"

    /** The tap lands on الرئيسية with the month sheet open, which is where a month starts. */
    const val EXTRA_OPEN_MONTH_SHEET = "open_month_sheet"

    /** One alarm for the month, so the request code is a constant and never collides. */
    private const val REQUEST_CODE = 7_101

    /** Called before anything is posted: a channel that does not exist silences a notification. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.payday_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.payday_channel_description)
            }
        )
    }

    fun canNotify(context: Context): Boolean = OnlineReminders.canNotify(context)

    /**
     * Books the notice for [atMillis]. A moment that has already gone by cancels instead of
     * scheduling: a notice in the past would ring the moment he opened the app, and by then
     * the banner on الرئيسية is already saying it.
     */
    fun schedule(context: Context, atMillis: Long) {
        if (atMillis <= System.currentTimeMillis()) {
            cancel(context)
            return
        }
        ensureChannel(context)
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            atMillis,
            pendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, PaydayReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
