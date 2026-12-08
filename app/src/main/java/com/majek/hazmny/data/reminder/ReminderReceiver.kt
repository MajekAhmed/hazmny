package com.majek.hazmny.data.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.majek.hazmny.R
import com.majek.hazmny.data.prefs.NotificationPrefs
import com.majek.hazmny.theme.HazmnyActivity
import com.majek.hazmny.ui.format.formatPiastres

/** The moment he picked has come: put the reminder on the lock screen. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(OnlineReminders.EXTRA_NAME) ?: return
        val amount = intent.getLongExtra(OnlineReminders.EXTRA_AMOUNT, 0L)
        val id = intent.getLongExtra(OnlineReminders.EXTRA_ID, 0L)

        // Muted in الإعدادات: the alarm should not even have been booked, and if one
        // slipped through, nothing is posted.
        if (!NotificationPrefs.isEnabled(context)) return

        OnlineReminders.ensureChannel(context)
        if (!OnlineReminders.canNotify(context)) return

        val open = PendingIntent.getActivity(
            context,
            id.toInt(),
            Intent(context, HazmnyActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, OnlineReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder_bell)
            .setContentTitle(context.getString(R.string.reminder_title, name))
            .setContentText(context.getString(R.string.reminder_body, formatPiastres(amount)))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id.toInt(), notification)
        }
    }
}
