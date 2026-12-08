package com.majek.hazmny.data.prefs

import android.content.Context
import java.io.File

/**
 * The owner's own details, kept on the phone with the app's data and nowhere else.
 *
 * There is no account and no network here: the name is what he types, and the photo is a
 * copy of an image he picked, stored in the app's own folder. If the file disappears - a
 * cleaned cache, a moved folder - the header falls back to the name's first letter and then
 * to the app's letter, which is why the path is checked before it is used.
 */
object ProfilePrefs {

    private const val FILE = "hazmny_prefs"
    private const val NAME_KEY = "profile_name"
    private const val AVATAR_KEY = "profile_avatar"

    fun readName(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(NAME_KEY, "")
            .orEmpty()

    fun writeName(context: Context, name: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(NAME_KEY, name.trim())
            .apply()
    }

    /** Where a chosen photo is kept, or null when he never chose one. */
    fun readAvatarPath(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(AVATAR_KEY, null)
            ?.takeIf { File(it).exists() }

    fun writeAvatarPath(context: Context, path: String?) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(AVATAR_KEY, path)
            .apply()
    }

    /** The file a picked photo is copied into. Replaced on every pick, never appended. */
    fun avatarFile(context: Context): File {
        val folder = File(context.filesDir, "profile").apply { mkdirs() }
        return File(folder, "avatar.jpg")
    }

    /** The first letter to show when there is no photo: his, or the app's. */
    fun monogram(context: Context): String {
        val name = readName(context).trim()
        return if (name.isEmpty()) "" else name.take(1)
    }
}
