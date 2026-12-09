package com.majek.hazmny.data.prefs

import android.content.Context

/**
 * حجم الخط: one choice for the whole app, kept as a multiplier on the type scale.
 *
 * Only the text grows. Spacing, radii and the sizes of tiles stay where they are, so a
 * bigger font never turns a card into a different card.
 */
object FontScalePrefs {

    private const val FILE = "hazmny_prefs"
    private const val KEY = "font_scale"

    const val SMALL = 0.9f
    const val NORMAL = 1.0f
    const val LARGE = 1.15f
    const val LARGEST = 1.3f

    /** The four he can pick, smallest first. */
    val options = listOf(SMALL, NORMAL, LARGE, LARGEST)

    fun read(context: Context): Float {
        val stored = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getFloat(KEY, NORMAL)
        return if (stored in SMALL..LARGEST) stored else NORMAL
    }

    fun write(context: Context, scale: Float) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY, scale)
            .apply()
    }
}
