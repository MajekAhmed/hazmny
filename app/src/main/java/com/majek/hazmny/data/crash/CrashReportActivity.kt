package com.majek.hazmny.data.crash

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.majek.hazmny.theme.HazmnyActivity

/**
 * Shows the last crash in plain Android views. It is built from nothing but the
 * framework, so it still works when Compose, Room or the theme are the reason the
 * app fell over.
 */
class CrashReportActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = CrashLog.read(this) ?: "مفيش خطأ مسجل."

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(48, 72, 48, 48)
        }

        root.addView(TextView(this).apply {
            this.text = "التطبيق قفل. دي تفاصيل الخطأ"
            setTextColor(Color.parseColor("#1C1C1E"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })

        root.addView(TextView(this).apply {
            this.text = "صوّر الشاشة دي وابعتها."
            setTextColor(Color.parseColor("#6B7280"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, 12, 0, 24)
        })

        val scroller = ScrollView(this)
        scroller.addView(TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#1C1C1E"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = android.graphics.Typeface.MONOSPACE
            textDirection = TextView.TEXT_DIRECTION_LTR
            gravity = Gravity.START
            setTextIsSelectable(true)
        }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroller, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        root.addView(Button(this).apply {
            this.text = "جرّب تفتح التطبيق تاني"
            setOnClickListener {
                // The note stays until the app reaches the shell, so a repeated crash
                // keeps its evidence.
                startActivity(
                    Intent(this@CrashReportActivity, HazmnyActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
                finish()
            }
        })

        setContentView(root)
    }
}
