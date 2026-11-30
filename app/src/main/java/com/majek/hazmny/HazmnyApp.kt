package com.majek.hazmny

import android.app.Application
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
        super.onCreate()

        val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(this))
        if (BuildConfig.DEBUG) {
            appScope.launch { repository.seedDemoDataIfEmpty() }
        }
    }
}
