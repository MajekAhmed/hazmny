package com.majek.hazmny.data.crash

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The app's own crash note.
 *
 * He is not a developer and cannot hand us a logcat, so a crash writes itself to a
 * file in plain text, and the next launch shows that text on screen for a screenshot.
 * Everything here is deliberately dependency-free: no Compose, no Room, no resources,
 * because those are exactly what may have failed.
 */
object CrashLog {

    private const val FILE_NAME = "last-crash.txt"

    /** Installs the handler once, at the very top of [android.app.Application.onCreate]. */
    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(appContext, error) }
            // The platform handler still runs, so the process ends the way Android expects.
            previous?.uncaughtException(thread, error)
        }
    }

    /**
     * The same text, for a screen that catches its own failure and wants to show why
     * instead of a bare «حدث خطأ». No Context, so any layer can call it.
     */
    fun describe(error: Throwable): String = buildString {
        appendLine("النوع: ${error.javaClass.name}")
        appendLine("الرسالة: ${error.message ?: "(بدون رسالة)"}")
        appendLine("الجهاز: ${Build.MANUFACTURER} ${Build.MODEL} — أندرويد ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("الشاشة: ${ScreenTrace.route ?: "(لسه ماوصلتش)"}")
        appendLine()
        appendLine(error.stackTraceToString().take(2_500))
    }

    fun write(context: Context, error: Throwable) {
        val whenItHappened = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val text = buildString {
            appendLine("وقت الخطأ: $whenItHappened")
            appendLine("الجهاز: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("أندرويد: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("الإصدار: ${context.packageName}")
            appendLine("الشاشة: ${ScreenTrace.route ?: "(لسه ماوصلتش)"}")
            appendLine()
            appendLine("النوع: ${error.javaClass.name}")
            appendLine("الرسالة: ${error.message ?: "(بدون رسالة)"}")
            appendLine()
            appendLine("مكان الخطأ:")
            appendLine(error.stackTraceToString().take(4_000))
        }
        runCatching { file(context).writeText(text) }
    }

    fun read(context: Context): String? {
        val f = file(context)
        if (!f.exists()) return null
        val text = runCatching { f.readText() }.getOrNull().orEmpty()
        return text.ifBlank { null }
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)
}
