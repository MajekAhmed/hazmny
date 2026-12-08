package com.majek.hazmny.data.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.majek.hazmny.R

/**
 * The reminder on an online obligation: one alarm at the moment he picked, and the
 * notification it raises.
 *
 * A reminder a few minutes late is fine, so this is an ordinary inexact alarm
 * (`setAndAllowWhileIdle`), not an exact one: the app never asks for the exact-alarm
 * permission and never gets thrown out of Doze for being a few minutes off.
 */
object OnlineReminders {

    const val CHANNEL_ID = "online_reminders"
    const val EXTRA_ID = "obligation_id"
    const val EXTRA_NAME = "obligation_name"
    const val EXTRA_AMOUNT = "obligation_amount"

    /** Called before anything is posted: a channel that does not exist silences a notification. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_description)
            }
        )
    }

    /** Whether the phone will actually let a notification through. */
    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Books the alarm for one obligation. A moment that has already gone by cancels
     * instead of scheduling: an alarm in the past would ring the moment he saved.
     */
    fun schedule(
        context: Context,
        obligationId: Long,
        name: String,
        amountPiastres: Long,
        atMillis: Long
    ) {
        if (atMillis <= System.currentTimeMillis()) {
            cancel(context, obligationId)
            return
        }
        ensureChannel(context)
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            atMillis,
            pendingIntent(context, obligationId, name, amountPiastres)
        )
    }

    /** Drops the alarm: the reminder was switched off, paid, or the obligation is gone. */
    fun cancel(context: Context, obligationId: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.cancel(
            PendingIntent.getBroadcast(
                context,
                requestCode(obligationId),
                Intent(context, ReminderReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
    }

    private fun pendingIntent(
        context: Context,
        obligationId: Long,
        name: String,
        amountPiastres: Long
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode(obligationId),
        Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, obligationId)
            putExtra(EXTRA_NAME, name)
            putExtra(EXTRA_AMOUNT, amountPiastres)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** One alarm per obligation, so the id itself is the request code. */
    private fun requestCode(obligationId: Long): Int = (obligationId % Int.MAX_VALUE).toInt()
}
