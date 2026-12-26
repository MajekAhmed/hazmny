package com.majek.hazmny.theme

import android.app.KeyguardManager
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.majek.hazmny.R
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.lock.AppLock
import com.majek.hazmny.data.lock.LockSession
import com.majek.hazmny.data.crash.CrashReportActivity
import com.majek.hazmny.data.prefs.LanguagePrefs
import com.majek.hazmny.navigation.HazmnyNavHost
import com.majek.hazmny.ui.lock.LockScreen
import com.majek.hazmny.ui.splash.HazmnySplashScreen
import com.majek.hazmny.ui.splash.rememberAnimationsEnabled
import kotlinx.coroutines.launch
import java.util.Locale

/** The launcher shortcut's action: open the app on إضافة حركة. */
private const val ACTION_QUICK_ADD = com.majek.hazmny.ui.widget.QuickAdd.ACTION

/**
 * Single activity that hosts the whole Compose tree.
 * Navigation lives in [HazmnyNavHost]; this class only wires the theme.
 */
class HazmnyActivity : ComponentActivity() {

    /**
     * Whether the lock screen is in front of the app. It is re-raised every time the app
     * leaves the foreground, and the PIN itself is never held here for longer than the
     * moment it takes to check it.
     */
    private val locked = mutableStateOf(false)

    /** Bumped when the app is opened from the launcher's quick-add shortcut. */
    private val quickAddSignal = mutableIntStateOf(0)

    /** Bumped when the payday notice is tapped: الرئيسية opens on the sheet that starts a month. */
    private val monthSheetSignal = mutableIntStateOf(0)

    override fun onStop() {
        super.onStop()
        // He just left the app, so the home-screen widget is repainted from the same
        // figures he was looking at.
        com.majek.hazmny.ui.widget.MonthWidget.refresh(this)
        // The month he is in may have changed while he was here (a month opened, one closed,
        // a payday moved), so the payday notice is reconciled from the database as he leaves.
        syncPaydayNotice()
        if (AppLock.isEnabled(this)) {
            LockSession.unlocked = false
            locked.value = true
        }
    }

    /**
     * The app runs in its own language, not the phone's: Arabic unless someone
     * chose English in الإعدادات.
     */
    override fun attachBaseContext(newBase: Context) {
        val language = LanguagePrefs.read(newBase)
        val locale = Locale(language)
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_QUICK_ADD) quickAddSignal.intValue += 1
        if (intent.getBooleanExtra(
                com.majek.hazmny.data.reminder.PaydayReminders.EXTRA_OPEN_MONTH_SHEET,
                false
            )
        ) {
            monthSheetSignal.intValue += 1
        }
    }

    /**
     * Books or drops the payday notice from what the database says right now. It is read here
     * rather than remembered, so every way into and out of the app ends in the same state.
     */
    private fun syncPaydayNotice() {
        val app = applicationContext
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
        ).launch {
            runCatching {
                val repository = com.majek.hazmny.data.repository.HazmnyRepository.getInstance(
                    com.majek.hazmny.data.database.AppDatabase.getDatabase(app)
                )
                com.majek.hazmny.data.reminder.PaydayBook.sync(app, repository)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == ACTION_QUICK_ADD) quickAddSignal.intValue += 1
        if (intent?.getBooleanExtra(
                com.majek.hazmny.data.reminder.PaydayReminders.EXTRA_OPEN_MONTH_SHEET,
                false
            ) == true
        ) {
            monthSheetSignal.intValue += 1
        }
        syncPaydayNotice()

        // The last run ended in a crash: show its note before any Compose is built.
        if (CrashLog.read(this) != null) {
            startActivity(android.content.Intent(this, CrashReportActivity::class.java))
            finish()
            return
        }
        // The app bar is navy, so the status bar needs light icons in both themes.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        // توزيع ماجيك: كل التزام بند جوه ظرفه. بيشتغل لما الشاشة تفتح فعلًا، مش في
        // Application.onCreate: ده بيتعمل في اختبارات الوحدة كمان، فالبيانات بتتغيّر جوه
        // عالم الاختبار من غير ما حد طلبها (وده اللي كان بيكسر NewFlowsScreenshotsTest
        // عند الخطوة ١→٢ في الـwizard). آمن على كل تشغيل: بياخد اللي لسه بره الأظرف بس.
        lifecycleScope.launch {
            runCatching {
                com.majek.hazmny.data.repository.HazmnyRepository
                    .getInstance(
                        com.majek.hazmny.data.database.AppDatabase.getDatabase(applicationContext)
                    )
                    .applyEnvelopeDistribution()
            }
        }
        locked.value = AppLock.isEnabled(this) && !LockSession.unlocked
        setContent {
            HazmnyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Background
                ) {
                    // The OS splash hands over to this, same background colour,
                    // so there is no white frame in between.
                    var showSplash by remember { mutableStateOf(true) }
                    val animationsEnabled = rememberAnimationsEnabled()
                    var pin by remember { mutableStateOf("") }
                    var wrongPin by remember { mutableStateOf(false) }
                    val keyguard = remember { getSystemService(KeyguardManager::class.java) }
                    val hasDeviceLock = keyguard?.isDeviceSecure == true
                    // The phone's own screen lock, fingerprint included, is a second way
                    // in: the app never sees the fingerprint, the system does the checking.
                    val deviceLock = rememberLauncherForActivityResult(
                        ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        if (result.resultCode == RESULT_OK) {
                            LockSession.unlocked = true
                            locked.value = false
                            pin = ""
                            wrongPin = false
                        }
                    }
                    // The shell composes underneath the splash, so the dashboard is already
                    // reading the database while the logo is on screen: the wait is the longer
                    // of the two, not their sum. Nothing behind the lock is composed at all.
                    Box(modifier = Modifier.fillMaxSize()) {
                    if (!locked.value) {
                        HazmnyNavHost(
                            quickAddSignal = quickAddSignal.intValue,
                            openMonthSheetSignal = monthSheetSignal.intValue
                        )
                    }
                    if (showSplash) {
                        HazmnySplashScreen(
                            animated = animationsEnabled,
                            onFinished = {
                                // The app got this far, so the old note has served its purpose.
                                CrashLog.clear(this@HazmnyActivity)
                                showSplash = false
                            }
                        )
                    } else if (locked.value) {
                        LockScreen(
                            pin = pin,
                            hasError = wrongPin,
                            onDigit = { digit ->
                                if (pin.length < AppLock.PIN_LENGTH) {
                                    val next = pin + digit
                                    pin = next
                                    if (next.length == AppLock.PIN_LENGTH) {
                                        if (AppLock.verify(this@HazmnyActivity, next)) {
                                            LockSession.unlocked = true
                                            locked.value = false
                                            pin = ""
                                            wrongPin = false
                                        } else {
                                            // The digits go, the dots empty, and the line
                                            // under them says it was wrong.
                                            pin = ""
                                            wrongPin = true
                                        }
                                    }
                                }
                            },
                            onBackspace = {
                                pin = pin.dropLast(1)
                                wrongPin = false
                            },
                            onDeviceLock = if (hasDeviceLock) {
                                {
                                    val intent = keyguard?.createConfirmDeviceCredentialIntent(
                                        getString(R.string.lock_settings_title),
                                        getString(R.string.lock_subtitle)
                                    )
                                    if (intent != null) deviceLock.launch(intent)
                                }
                            } else {
                                null
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}
