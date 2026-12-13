package com.protonvibes.dailyverse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.max

/**
 * Lays the verse over the photo.
 * Design notes (from looking at popular verse lock screens):
 *  - keep the top third clear for the clock, verse sits in the lower middle
 *  - stay above the bottom shortcuts / fingerprint area
 *  - elegant serif for the verse, small spaced-out sans for labels
 *  - soft darkening only where text sits, so the photo still breathes
 */
class WallpaperRenderer(private val context: Context) {

    private fun font(file: String, weight: Int): Typeface =
        try {
            Typeface.Builder(context.assets, "fonts/$file")
                .setFontVariationSettings("'wght' $weight")
                .build()
        } catch (e: Exception) {
            Typeface.SERIF
        }

    private val verseFace by lazy { font("cormorant.ttf", 500) }
    private val labelFace by lazy { font("montserrat.ttf", 500) }
    private val refFace by lazy { font("montserrat.ttf", 600) }
    private val creditFace by lazy { font("montserrat.ttf", 400) }

    fun render(background: Bitmap, verse: Verse, versionLabel: String, credit: String?, w: Int, h: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val k = w / 1440f // scale everything off the S22 Ultra's 1440px width

        // 1. photo, center-cropped
        val s = max(w / background.width.toFloat(), h / background.height.toFloat())
        val m = Matrix().apply {
            postScale(s, s)
            postTranslate((w - background.width * s) / 2f, (h - background.height * s) / 2f)
        }
        c.drawBitmap(background, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))

        // 2. gentle shade: a little at the top for the clock, more behind the verse
        val base = Color.rgb(8, 10, 18)
        fun a(x: Float) = Color.argb((x * 255).toInt(), Color.red(base), Color.green(base), Color.blue(base))
        val shade = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(a(0.28f), a(0.10f), a(0.10f), a(0.52f), a(0.58f)),
                floatArrayOf(0f, 0.22f, 0.40f, 0.66f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), shade)

        // 3. verse text, shrinking until it fits its zone
        val maxW = (w * 0.78f).toInt()
        val zone = h * 0.30f
        var size = 92f * k
        val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = verseFace
            color = Color.argb(250, 255, 255, 255)
            setShadowLayer(16f * k, 0f, 3f * k, Color.argb(150, 0, 0, 0))
        }
        var layout: StaticLayout
        while (true) {
            vp.textSize = size
            layout = StaticLayout.Builder.obtain(verse.text, 0, verse.text.length, vp, maxW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.08f)
                .setIncludePad(false)
                .build()
            if (layout.height <= zone || size <= 48f * k) break
            size -= 2f * k
        }
        val block = layout.height.toFloat()
        val top = h * 0.64f - block / 2f

        // label + small divider above
        val lp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = labelFace
            textSize = 30f * k
            letterSpacing = 0.32f
            color = Color.argb(205, 255, 255, 255)
            textAlign = Paint.Align.CENTER
            setShadowLayer(10f * k, 0f, 2f * k, Color.argb(120, 0, 0, 0))
        }
        c.drawText("VERSE OF THE DAY", w / 2f, top - 125f * k, lp)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 255, 255, 255)
            strokeWidth = 3f * k
        }
        c.drawLine(w / 2f - 60f * k, top - 75f * k, w / 2f + 60f * k, top - 75f * k, line)

        c.save()
        c.translate((w - maxW) / 2f, top)
        layout.draw(c)
        c.restore()

        // reference below
        val rp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = refFace
            textSize = 36f * k
            letterSpacing = 0.2f
            color = Color.argb(228, 255, 255, 255)
            textAlign = Paint.Align.CENTER
            setShadowLayer(10f * k, 0f, 2f * k, Color.argb(130, 0, 0, 0))
        }
        val ref = (verse.reference + if (versionLabel.isNotBlank()) "  ·  $versionLabel" else "").uppercase()
        c.drawText(ref, w / 2f, top + block + 95f * k, rp)

        // tiny photo credit near the bottom
        if (!credit.isNullOrBlank()) {
            val cp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = creditFace
                textSize = 22f * k
                color = Color.argb(115, 255, 255, 255)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(credit, w / 2f, h * 0.965f, cp)
        }
        return out
    }
}
