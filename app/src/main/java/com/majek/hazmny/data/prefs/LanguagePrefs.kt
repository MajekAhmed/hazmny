package com.majek.hazmny.data.prefs

import android.content.Context

/**
 * The app's language, chosen in الإعدادات.
 *
 * Arabic is the app's own default, whatever the phone is set to (his rule,
 * Telegram 74854203). The setting exists so someone who does not read Arabic can
 * switch, and it overrides the device language in both directions - including
 * the layout direction, which is why the language lives in one place.
 */
object LanguagePrefs {

    const val ARABIC = "ar"
    const val ENGLISH = "en"

    private const val FILE = "hazmny_prefs"
    private const val KEY = "language"

    /** The stored language, or Arabic when nothing has been chosen yet. */
    fun read(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, ARABIC)
            ?: ARABIC

    fun write(context: Context, language: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, language)
            .apply()
    }
}
