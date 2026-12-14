package com.majek.hazmny.data.prefs

import android.content.Context

/**
 * The one bit the setup checklist cannot read from the database: whether he closed it.
 *
 * Everything else on that card is derived from the month itself, so nothing here can drift out of
 * step with the data.
 */
object SetupPrefs {

    private const val FILE = "hazmny_prefs"
    private const val DISMISSED_KEY = "setup_checklist_dismissed"

    fun isDismissed(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(DISMISSED_KEY, false)

    fun setDismissed(context: Context, dismissed: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(DISMISSED_KEY, dismissed)
            .apply()
    }
}
