package com.majek.hazmny.data.lock

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The lock's own rules: only his four digits open it, the digits are never stored as
 * they were typed, and turning the lock off really does forget them.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AppLockTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AppLock.clear(context)
    }

    @Test
    fun offUntilHeSetsDigits() {
        assertFalse(AppLock.isEnabled(context))

        AppLock.setPin(context, "4821")

        assertTrue(AppLock.isEnabled(context))
    }

    @Test
    fun onlyHisDigitsOpenIt() {
        AppLock.setPin(context, "4821")

        assertTrue(AppLock.verify(context, "4821"))
        assertFalse(AppLock.verify(context, "4822"))
        assertFalse(AppLock.verify(context, "482"))
        assertFalse(AppLock.verify(context, ""))
    }

    @Test
    fun theDigitsAreNotStoredAsTyped() {
        AppLock.setPin(context, "4821")

        val stored = context.getSharedPreferences("hazmny_lock", Context.MODE_PRIVATE).all.values
            .joinToString("|") { it.toString() }
        assertFalse("the PIN must never sit in the file as typed", stored.contains("4821"))
    }

    @Test
    fun theSameDigitsTwiceDoNotHashTheSame() {
        val salt = ByteArray(16) { it.toByte() }
        val otherSalt = ByteArray(16) { (it + 1).toByte() }

        val first = AppLock.hash("4821", salt, 1_000)
        val second = AppLock.hash("4821", salt, 1_000)
        val salted = AppLock.hash("4821", otherSalt, 1_000)

        assertTrue(first.contentEquals(second))
        assertNotEquals(first.toList(), salted.toList())
    }

    @Test
    fun turningItOffForgetsTheDigits() {
        AppLock.setPin(context, "4821")
        AppLock.clear(context)

        assertFalse(AppLock.isEnabled(context))
        assertFalse(AppLock.verify(context, "4821"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aShortPinIsRefused() {
        AppLock.setPin(context, "48")
    }
}
