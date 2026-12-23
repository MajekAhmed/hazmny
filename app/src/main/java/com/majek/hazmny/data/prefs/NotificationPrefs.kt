package com.majek.hazmny.data.prefs

import android.content.Context

/**
 * The app's notifications as a whole: one switch in الإعدادات, on unless he mutes it.
 *
 * The per-item reminder is untouched by this: an obligation keeps the moment he chose
 * for it. The switch only decides whether the app is allowed to book alarms and post.
 */
object NotificationPrefs {

    private const val FILE = "hazmny_prefs"
    private const val KEY = "notifications_enabled"
    private const val KEY_PAYDAY = "payday_notice_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, enabled)
            .apply()
    }

    /**
     * The payday notice has its own switch under the master one: a bill reminder and «الشهر خلص»
     * are different kinds of news, and one of them can be silenced without losing the other.
     */
    fun isPaydayEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_PAYDAY, true)

    fun setPaydayEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PAYDAY, enabled)
            .apply()
    }
}
