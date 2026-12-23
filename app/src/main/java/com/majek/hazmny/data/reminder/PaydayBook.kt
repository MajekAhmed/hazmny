package com.majek.hazmny.data.reminder

import android.content.Context
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.prefs.NotificationPrefs
import com.majek.hazmny.data.repository.HazmnyRepository
import java.time.ZoneId

/**
 * Reconciles the one payday alarm with the month he is in.
 *
 * The rule is one line: a notice is booked for the day the next month starts, unless that month
 * has already been opened. It is re-read rather than remembered, so a month he opened in the
 * meantime, a payday he moved, a switch he turned off and a reboot all end in the same state.
 */
object PaydayBook {

    suspend fun sync(context: Context, repository: HazmnyRepository) {
        val app = context.applicationContext
        if (!NotificationPrefs.isEnabled(app) || !NotificationPrefs.isPaydayEnabled(app)) {
            PaydayReminders.cancel(app)
            return
        }
        val month = repository.getLatestMonth()
        if (month == null) {
            PaydayReminders.cancel(app)
            return
        }
        val next = PaydayCalendar.startOfNext(month.year, month.month, month.salaryDay)
        // He opened the month that starts there: there is nothing left to ask him.
        if (repository.getMonthByMonthYear(next.monthValue, next.year) != null) {
            PaydayReminders.cancel(app)
            return
        }
        val at = next.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        PaydayReminders.schedule(app, at)
    }
}
