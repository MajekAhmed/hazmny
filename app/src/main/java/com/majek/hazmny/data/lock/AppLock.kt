package com.majek.hazmny.data.lock

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The app lock: four digits he chooses, kept as a salted PBKDF2 hash.
 *
 * The digits themselves are never stored, never logged, and cannot be read back out -
 * not by the app, not by anyone holding the file. Losing them means setting a new one,
 * which is the only honest trade for a lock that is worth anything.
 */
object AppLock {

    /** Four digits: long enough to be a lock, short enough to type at a till. */
    const val PIN_LENGTH = 4

    private const val FILE = "hazmny_lock"
    private const val KEY_HASH = "pin_hash"
    private const val KEY_SALT = "pin_salt"
    private const val ITERATIONS = 120_000
    private const val KEY_BYTES = 256

    fun isEnabled(context: Context): Boolean = storedHash(context) != null

    /** Turns the lock on, or replaces the digits with new ones. */
    fun setPin(context: Context, pin: String) {
        require(isValidPin(pin)) { "the PIN must be $PIN_LENGTH digits" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt, ITERATIONS)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    /** True only for the digits he set. */
    fun verify(context: Context, pin: String): Boolean {
        val stored = storedHash(context) ?: return false
        val salt = storedSalt(context) ?: return false
        if (!isValidPin(pin)) return false
        return MessageDigest.isEqual(stored, hash(pin, salt, ITERATIONS))
    }

    /** Turns the lock off. The digits go with it. */
    fun clear(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
        LockSession.unlocked = false
    }

    fun isValidPin(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    private fun storedHash(context: Context): ByteArray? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_HASH, null)
            ?.let { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() }

    private fun storedSalt(context: Context): ByteArray? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_SALT, null)
            ?.let { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() }

    internal fun hash(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BYTES)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
}
