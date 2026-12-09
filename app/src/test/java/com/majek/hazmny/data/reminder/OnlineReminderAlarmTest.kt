package com.majek.hazmny.data.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
 * The reminder alarm itself: one alarm at the moment he picked, gone when the reminder
 * is dropped, and the notification it raises when it comes due.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OnlineReminderAlarmTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun alarms(): AlarmManager = context.getSystemService(AlarmManager::class.java)

    @Test
    fun aReminderIsBookedAtTheMomentHePicked() {
        val at = System.currentTimeMillis() + 3_600_000L
        OnlineReminders.schedule(context, 7L, "الإنترنت", 19_000L, at)

        val alarm = shadowOf(alarms()).nextScheduledAlarm
        assertNotNull("the reminder must be booked", alarm)
        assertEquals(at, alarm!!.triggerAtTime)
    }

    @Test
    fun aMomentThatHasPassedIsNotBooked() {
        OnlineReminders.schedule(
            context, 8L, "النت", 19_000L, System.currentTimeMillis() - 60_000L
        )
        assertNull(shadowOf(alarms()).nextScheduledAlarm)
    }

    @Test
    fun droppingTheReminderClearsItsAlarm() {
        OnlineReminders.schedule(context, 9L, "النت", 19_000L, System.currentTimeMillis() + 3_600_000L)
        assertNotNull(shadowOf(alarms()).nextScheduledAlarm)

        OnlineReminders.cancel(context, 9L)
        assertNull(shadowOf(alarms()).nextScheduledAlarm)
    }

    @Test
    fun theReceiverPostsTheReminderHeAskedFor() {
        // A real phone asks him before any notification can appear; the test grants it.
        shadowOf(context as android.app.Application)
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(OnlineReminders.EXTRA_ID, 11L)
            .putExtra(OnlineReminders.EXTRA_NAME, "الإنترنت")
            .putExtra(OnlineReminders.EXTRA_AMOUNT, 19_000L)

        ReminderReceiver().onReceive(context, intent)

        val posted = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(1, posted.size())
        val notification = posted.allNotifications.first()
        val title = notification.extras.getCharSequence("android.title").toString()
        val text = notification.extras.getCharSequence("android.text").toString()
        assertTrue(title, title.contains("الإنترنت"))
        // His choice: the name is there, the amount is not.
        assertFalse("the amount must not sit in the notification", text.contains("190"))
    }

    @Test
    fun withoutThePermissionNothingIsPosted() {
        shadowOf(context as android.app.Application)
            .denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(OnlineReminders.EXTRA_ID, 12L)
            .putExtra(OnlineReminders.EXTRA_NAME, "الإنترنت")
            .putExtra(OnlineReminders.EXTRA_AMOUNT, 19_000L)

        ReminderReceiver().onReceive(context, intent)

        assertEquals(0, shadowOf(context.getSystemService(NotificationManager::class.java)).size())
    }
}
