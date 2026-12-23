package com.majek.hazmny.data.prefs

import android.content.Context

/**
 * The ترحيل الفايض switch. Off until he turns it on, and it stays where he left it, so the
 * month after the month after behaves the way he chose without him setting it again.
 */
interface RolloverStore {
    fun isEnabled(): Boolean
    fun setEnabled(enabled: Boolean)

    object None : RolloverStore {
        override fun isEnabled(): Boolean = false
        override fun setEnabled(enabled: Boolean) = Unit
    }
}

class PrefsRolloverStore(context: Context) : RolloverStore {

    private val prefs =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun isEnabled(): Boolean = prefs.getBoolean(KEY, false)

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    private companion object {
        const val FILE = "hazmny_prefs"
        const val KEY = "carry_over_envelope_leftovers"
    }
}
