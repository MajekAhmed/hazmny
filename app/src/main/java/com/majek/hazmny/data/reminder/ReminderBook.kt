package com.majek.hazmny.data.reminder

import android.content.Context
import com.majek.hazmny.data.database.entities.OnlineObligation
import com.majek.hazmny.data.prefs.NotificationPrefs

/**
 * Reconciles the booked alarms with what he asked for.
 *
 * The rule is one line: an alarm exists only while the notifications switch is on and the
 * moment he picked is still ahead. Muting drops every alarm and leaves every stored moment
 * where it is, so unmuting books the ones still ahead again. A moment that passed while
 * muted is not posted late: it already went by.
 */
object ReminderBook {

    fun sync(context: Context, obligations: List<OnlineObligation>) {
        val enabled = NotificationPrefs.isEnabled(context)
        val now = System.currentTimeMillis()
        obligations.forEach { obligation ->
            val at = obligation.reminderAtMillis
            if (enabled && at != null && at > now) {
                OnlineReminders.schedule(
                    context,
                    obligation.id,
                    obligation.name,
                    obligation.amount,
                    at
                )
            } else {
                OnlineReminders.cancel(context, obligation.id)
            }
        }
    }
}
