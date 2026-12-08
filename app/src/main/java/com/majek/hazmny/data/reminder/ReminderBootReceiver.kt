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
                val now = System.currentTimeMillis()
                repository.getOnlineObligations()
                    .filter { (it.reminderAtMillis ?: 0L) > now }
                    .forEach {
                        OnlineReminders.schedule(
                            app,
                            it.id,
                            it.name,
                            it.amount,
                            it.reminderAtMillis ?: return@forEach
                        )
                    }
            } catch (error: Exception) {
                // A reminder that cannot be booked again is not worth crashing the boot for.
            } finally {
                pending.finish()
            }
        }
    }
}
