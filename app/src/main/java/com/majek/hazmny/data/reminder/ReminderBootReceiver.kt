package com.majek.hazmny.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * A reboot clears every alarm, so the reminders still ahead of him are booked again
 * from what the database already holds. Nothing new is decided here.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(app))
                ReminderBook.sync(app, repository.getOnlineObligations())
                // The payday notice is one alarm of its own, booked from the month he is in.
                PaydayBook.sync(app, repository)
            } catch (error: Exception) {
                // A reminder that cannot be booked again is not worth crashing the boot for.
            } finally {
                pending.finish()
            }
        }
    }
}
