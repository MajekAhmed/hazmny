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

        // Nothing heavy on the main thread at launch. Opening the database runs the
        // migrations and the first read of the schema, and in a debug build the seed then
        // writes rows; both belong on IO, after the first frame is on its way. The open is
        // still warmed here, so the screens' own getDatabase() call finds it ready.
        appScope.launch {
            // A failure in here is on a background thread, where it would kill the process
            // with nothing on screen; write it down instead.
            try {
                val repository =
                    HazmnyRepository.getInstance(AppDatabase.getDatabase(this@HazmnyApp))
                if (BuildConfig.DEBUG) {
                    repository.seedDemoDataIfEmpty()
                }
                // توزيع ماجيك: كل التزام بند جوه ظرفه. آمن على كل تشغيل، وبياخد اللي لسه
                // بره الأظرف بس.
                repository.applyEnvelopeDistribution()
                // His name and photo go into the data once, so a backup carries them.
                com.majek.hazmny.data.prefs.ProfileStore.seedIfMissing(this@HazmnyApp, repository)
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
}
