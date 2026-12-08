package com.majek.hazmny.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.majek.hazmny.R
import com.majek.hazmny.ui.format.formatPiastres
import kotlin.math.max

/** One envelope line on the shared image. */
data class ShareEnvelopeRow(
    val name: String,
    val spentPiastres: Long,
    val allocatedPiastres: Long
)

/** Everything the shared month image says, worked out before it is drawn. */
data class MonthSummaryShare(
    val monthLabel: String,
    val incomePiastres: Long,
    val spentPiastres: Long,
    val remainingPiastres: Long,
    val envelopes: List<ShareEnvelopeRow>
)

/**
 * The month, as a picture he can send to anyone.
 *
 * Drawn with the platform canvas rather than captured from a screen, so what he shares does
 * not depend on his phone's size, scroll position or theme: the same 1080x1350 card every
 * time, in the app's own navy and its own font. The figures are the ones he is looking at,
 * passed in, never recomputed here.
 */
object MonthSummaryImage {

    const val WIDTH = 1080
    const val HEIGHT = 1350

    private const val PAD = 72f
    private const val HEADER_HEIGHT = 560f

    fun render(context: Context, share: MonthSummaryShare): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val regular = typeface(context, R.font.cairo_regular)
        val semibold = typeface(context, R.font.cairo_semibold)
        val bold = typeface(context, R.font.cairo_bold)

        canvas.drawColor(Color.WHITE)

        // The header: the app's own navy, the same gradient the dashboard wears.
        val header = Paint().apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEADER_HEIGHT,
                Color.parseColor("#12294C"), Color.parseColor("#1B3F72"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, WIDTH.toFloat(), HEADER_HEIGHT + 48f), 0f, 0f, header)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            typeface = bold
        }

        paint.color = Color.WHITE
        paint.textSize = 44f
        canvas.drawText("حزمني", WIDTH - PAD, 116f, paint)

        paint.typeface = semibold
        paint.textSize = 40f
        paint.color = Color.parseColor("#C9D6EA")
        canvas.drawText(share.monthLabel, WIDTH - PAD, 180f, paint)

        paint.typeface = semibold
        paint.textSize = 34f
        paint.color = Color.parseColor("#C9D6EA")
        canvas.drawText("الباقي من الشهر", WIDTH - PAD, 280f, paint)

        paint.typeface = bold
        paint.textSize = 96f
        paint.color = Color.WHITE
        canvas.drawText(money(share.remainingPiastres), WIDTH - PAD, 390f, paint)

        // In and out, side by side, because one without the other says nothing.
        drawSmallFigure(canvas, "الدخل", share.incomePiastres, WIDTH - PAD, 480f, regular, semibold, Color.parseColor("#7FE3B4"))
        drawSmallFigure(canvas, "المصروف", share.spentPiastres, WIDTH / 2f - 24f, 480f, regular, semibold, Color.parseColor("#FFC9A8"))

        // The envelopes: what each one took, against what it was given.
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }
        var y = HEADER_HEIGHT + 130f
        body.typeface = bold
        body.textSize = 40f
        body.color = Color.parseColor("#12294C")
        canvas.drawText("أكتر الأظرف صرفاً", WIDTH - PAD, y, body)

        y += 46f
        share.envelopes.take(4).forEach { row ->
            y += 34f
            body.typeface = semibold
            body.textSize = 34f
            body.color = Color.parseColor("#12294C")
            canvas.drawText(row.name, WIDTH - PAD, y, body)

            body.typeface = regular
            body.textSize = 30f
            body.color = Color.parseColor("#6B7A90")
            canvas.drawText(
                "${money(row.spentPiastres)} من ${money(row.allocatedPiastres)}",
                WIDTH - PAD,
                y + 40f,
                body
            )

            val trackTop = y + 58f
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EDF1F7") }
            canvas.drawRoundRect(
                RectF(PAD, trackTop, WIDTH - PAD, trackTop + 16f),
                8f, 8f, track
            )
            val ratio = if (row.allocatedPiastres > 0L) {
                (row.spentPiastres.toFloat() / row.allocatedPiastres.toFloat()).coerceIn(0f, 1f)
            } else 0f
            if (ratio > 0f) {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        ratio >= 0.9f -> Color.parseColor("#E84040")
                        ratio >= 0.7f -> Color.parseColor("#F0A500")
                        else -> Color.parseColor("#27B87A")
                    }
                }
                val width = max(16f, (WIDTH - 2 * PAD) * ratio)
                canvas.drawRoundRect(
                    RectF(WIDTH - PAD - width, trackTop, WIDTH - PAD, trackTop + 16f),
                    8f, 8f, fill
                )
            }
            y += 106f
        }

        // The foot: the app's name again, small, so a screenshot in a group still says where it came from.
        body.typeface = regular
        body.textSize = 26f
        body.color = Color.parseColor("#93A1B5")
        body.textAlign = Paint.Align.CENTER
        canvas.drawText("حزمني · تطبيق مصاريف البيت", WIDTH / 2f, HEIGHT - 54f, body)

        return bitmap
    }

    private fun drawSmallFigure(
        canvas: Canvas,
        label: String,
        piastres: Long,
        x: Float,
        y: Float,
        regular: Typeface,
        semibold: Typeface,
        color: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }
        paint.typeface = regular
        paint.textSize = 28f
        paint.color = Color.parseColor("#C9D6EA")
        canvas.drawText(label, x, y, paint)
        paint.typeface = semibold
        paint.textSize = 44f
        paint.color = color
        canvas.drawText(money(piastres), x, y + 52f, paint)
    }

    private fun money(piastres: Long): String = "${formatPiastres(piastres)} ج.م"

    private fun typeface(context: Context, id: Int): Typeface =
        ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT
}
