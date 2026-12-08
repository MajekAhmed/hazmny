package com.majek.hazmny.data.reminder

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.database.entities.OnlineObligation
import com.majek.hazmny.data.prefs.NotificationPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The notifications switch, at the level where it matters: what happens to an alarm that
 * was already booked when he mutes, and to the moments that come due while muted.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReminderBookTest {

    private lateinit var context: Context
    private val ahead = System.currentTimeMillis() + 3_600_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        NotificationPrefs.setEnabled(context, true)
    }

    private fun obligation(id: Long, at: Long?) = OnlineObligation(
        id = id,
        name = "الإنترنت",
        amount = 19_000L,
        category = "اتصالات",
        paymentTool = "حساب بنكي",
        reminderAtMillis = at
    )

    private fun alarmCount(): Int =
        shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.size

    @Test
    fun theSwitchStartsOnAndHeCanMuteIt() {
        assertTrue(NotificationPrefs.isEnabled(context))

        NotificationPrefs.setEnabled(context, false)

        assertFalse(NotificationPrefs.isEnabled(context))
    }

    @Test
    fun aReminderAheadIsBooked() {
        ReminderBook.sync(context, listOf(obligation(1L, ahead)))

        assertEquals(1, alarmCount())
    }

    @Test
    fun mutingDropsTheAlarmThatWasAlreadyBooked() {
        ReminderBook.sync(context, listOf(obligation(1L, ahead)))
        assertEquals(1, alarmCount())

        NotificationPrefs.setEnabled(context, false)
        ReminderBook.sync(context, listOf(obligation(1L, ahead)))

        assertEquals("a muted app keeps no alarm at all", 0, alarmCount())
    }

    @Test
    fun unmutingBooksTheMomentsStillAhead() {
        NotificationPrefs.setEnabled(context, false)
        ReminderBook.sync(context, listOf(obligation(1L, ahead)))
        assertEquals(0, alarmCount())

        NotificationPrefs.setEnabled(context, true)
        ReminderBook.sync(context, listOf(obligation(1L, ahead)))

        assertEquals(1, alarmCount())
        assertNotNull(shadowOf(context.getSystemService(AlarmManager::class.java)).nextScheduledAlarm)
    }

    @Test
    fun aMomentThatPassedWhileMutedIsNotPostedLate() {
        val passed = System.currentTimeMillis() - 60_000L
        NotificationPrefs.setEnabled(context, true)

        ReminderBook.sync(context, listOf(obligation(1L, passed)))

        assertNull(shadowOf(context.getSystemService(AlarmManager::class.java)).nextScheduledAlarm)
    }
}
