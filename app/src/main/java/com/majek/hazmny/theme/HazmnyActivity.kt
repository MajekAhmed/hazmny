package com.majek.hazmny.theme

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.majek.hazmny.data.crash.CrashLog
import com.majek.hazmny.data.crash.CrashReportActivity
import com.majek.hazmny.data.prefs.LanguagePrefs
import com.majek.hazmny.navigation.HazmnyNavHost
import com.majek.hazmny.ui.splash.HazmnySplashScreen
import com.majek.hazmny.ui.splash.rememberAnimationsEnabled
import java.util.Locale

/**
 * Single activity that hosts the whole Compose tree.
 * Navigation lives in [HazmnyNavHost]; this class only wires the theme.
 */
class HazmnyActivity : ComponentActivity() {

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    if (showSplash) {
                        HazmnySplashScreen(
                            animated = animationsEnabled,
                            onFinished = {
                                // The app got this far, so the old note has served its purpose.
                                CrashLog.clear(this@HazmnyActivity)
                                showSplash = false
                            }
                        )
                    } else {
                        HazmnyNavHost()
                    }
                }
            }
        }
    }
}
