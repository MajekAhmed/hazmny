package com.majek.hazmny.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * الضغط المطوّل على أيقونة التطبيق: the launcher reads this file, so the test reads the
 * same file and checks what the launcher will be told.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rEG")
class QuickAddShortcutTest {

    private val android = "http://schemas.android.com/apk/res/android"

    @Test
    fun theLauncherShortcutOpensQuickAdd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parser = context.resources.getXml(R.xml.shortcuts)

        var labelRes = 0
        var action: String? = null
        var targetClass: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "shortcut" -> {
                        assertEquals("quick_add", parser.getAttributeValue(android, "shortcutId"))
                        labelRes = parser.getAttributeResourceValue(android, "shortcutShortLabel", 0)
                    }
                    "intent" -> {
                        action = parser.getAttributeValue(android, "action")
                        targetClass = parser.getAttributeValue(android, "targetClass")
                    }
                }
            }
            event = parser.next()
        }

        assertNotNull("the shortcut must carry a label", labelRes)
        assertEquals(context.getString(R.string.shortcut_quick_add), context.getString(labelRes))
        assertEquals("com.majek.hazmny.action.QUICK_ADD", action)
        assertEquals("com.majek.hazmny.theme.HazmnyActivity", targetClass)
    }

    @Test
    fun theShortcutLabelIsArabic() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val label = context.getString(R.string.shortcut_quick_add)
        assertTrue(label, label.contains("إضافة"))
    }
}
