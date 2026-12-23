package com.majek.hazmny.data.prefs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.majek.hazmny.data.repository.HazmnyRepository
import java.io.ByteArrayOutputStream

/**
 * His name and photo, kept in two places on purpose.
 *
 * The phone's copy is what the header and الإعدادات read, so they draw instantly. The
 * database row is what a backup carries: a restored file on a new phone brings his name and
 * his photo back with the months. Every save writes both, and a restore puts the database's
 * copy back on the phone.
 */
object ProfileStore {

    /** The largest side of the stored photo, in pixels. A header disc is 40dp. */
    private const val MAX_SIDE = 512

    /** Writes what is on the phone into the database, so the next backup carries it. */
    suspend fun mirrorIntoDatabase(context: Context, repository: HazmnyRepository) {
        val name = ProfilePrefs.readName(context)
        val avatar = ProfilePrefs.readAvatarPath(context)?.let { path ->
            runCatching { encodeSmall(path) }.getOrNull()
        }
        repository.saveProfile(name, avatar)
    }

    /**
     * A phone that already had a name or a photo before this version has no row yet, and a
     * backup taken then would leave him out. This fills the row once, from what is on the phone.
     */
    suspend fun seedIfMissing(context: Context, repository: HazmnyRepository) {
        if (repository.getProfile() != null) return
        if (ProfilePrefs.readName(context).isBlank() && ProfilePrefs.readAvatarPath(context) == null) return
        mirrorIntoDatabase(context, repository)
    }

    /** Puts the database's copy back on the phone, after a restore. */
    suspend fun restoreFromDatabase(context: Context, repository: HazmnyRepository) {
        val profile = repository.getProfile() ?: return
        ProfilePrefs.writeName(context, profile.name)
        val bytes = profile.avatarBase64?.let { encoded ->
            runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull()
        }
        val file = ProfilePrefs.avatarFile(context)
        if (bytes == null || bytes.isEmpty()) {
            file.delete()
            ProfilePrefs.writeAvatarPath(context, null)
            return
        }
        runCatching { file.outputStream().use { it.write(bytes) } }
        ProfilePrefs.writeAvatarPath(context, file.absolutePath)
    }

    /** Downscales to a small JPEG: a 12MP photo has no place inside a month's backup. */
    private fun encodeSmall(path: String): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > MAX_SIDE * 2 || bounds.outHeight / sample > MAX_SIDE * 2) {
            sample *= 2
        }
        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val scaled = scaleToFit(bitmap, MAX_SIDE)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== bitmap) bitmap.recycle()
        scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun scaleToFit(bitmap: Bitmap, maxSide: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
