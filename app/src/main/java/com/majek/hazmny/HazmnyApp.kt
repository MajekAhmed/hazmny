package com.majek.hazmny

import android.app.Application
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point.
 *
 * Debug builds seed the owner's spreadsheet data once so the screens have
 * something real to show. Release builds never seed (STATUS.md → Decisions).
 */
class HazmnyApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        // First, before anything that can throw: a crash writes itself down.
        CrashLog.install(this)
        super.onCreate()

        try {
            val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(this))
            if (BuildConfig.DEBUG) {
                appScope.launch {
                    // A failure in here is on a background thread, where it would kill the
                    // process with nothing on screen; write it down instead.
                    try {
                        repository.seedDemoDataIfEmpty()
                    } catch (error: Throwable) {
                        // Loudly, and without taking the app down: the note goes on screen.
                        CrashLog.write(this@HazmnyApp, error)
                        runCatching {
                            startActivity(
                                android.content.Intent(
                                    this@HazmnyApp,
                                    com.majek.hazmny.data.crash.CrashReportActivity::class.java
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            }
        } catch (error: Throwable) {
            // The database could not even be built. Write it down and put it on screen
            // instead of dying before the first frame, where nobody can see why.
            CrashLog.write(this, error)
            runCatching {
                startActivity(
                    android.content.Intent(this, com.majek.hazmny.data.crash.CrashReportActivity::class.java)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
