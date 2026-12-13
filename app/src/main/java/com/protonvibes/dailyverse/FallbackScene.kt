package com.protonvibes.dailyverse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Painted misty-mountain scene, used when no photo can be downloaded
 * (no Unsplash key, or offline). Changes palette and ridges every day.
 */
object FallbackScene {
    private class Pal(val skyTop: Int, val skyBottom: Int, val glow: Int, val far: Int, val near: Int)

    private val palettes = listOf(
        Pal(Color.rgb(176, 196, 222), Color.rgb(247, 214, 190), Color.rgb(255, 236, 210), Color.rgb(196, 186, 205), Color.rgb(70, 78, 104)),
        Pal(Color.rgb(120, 132, 178), Color.rgb(232, 186, 196), Color.rgb(255, 220, 214), Color.rgb(170, 150, 180), Color.rgb(56, 54, 86)),
        Pal(Color.rgb(150, 190, 214), Color.rgb(226, 238, 240), Color.rgb(255, 250, 236), Color.rgb(170, 196, 206), Color.rgb(46, 76, 90)),
        Pal(Color.rgb(170, 196, 180), Color.rgb(240, 232, 206), Color.rgb(255, 244, 220), Color.rgb(160, 184, 164), Color.rgb(48, 72, 62)),
    )

    private fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt(),
    )

    private fun withAlpha(c: Int, a: Int) = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    fun paint(w: Int, h: Int, seed: Int): Bitmap {
        val rnd = Random(seed)
        val p = palettes[Math.floorMod(seed, palettes.size)]
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wf = w.toFloat()
        val hf = h.toFloat()

        c.drawRect(0f, 0f, wf, hf, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, hf * 0.62f, p.skyTop, p.skyBottom, Shader.TileMode.CLAMP)
        })

        val sx = wf * (0.3f + rnd.nextFloat() * 0.4f)
        val sy = hf * 0.40f
        c.drawCircle(sx, sy, wf * 0.55f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(sx, sy, wf * 0.55f, withAlpha(p.glow, 230), withAlpha(p.glow, 0), Shader.TileMode.CLAMP)
        })

        val layers = 6
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until layers) {
            val t = i / (layers - 1f)
            fill.color = mix(p.far, p.near, t.toDouble().pow(1.3).toFloat())
            val base = hf * (0.42f + 0.085f * i)
            val amp = hf * (0.05f + 0.02f * i)
            val ph = FloatArray(4) { rnd.nextFloat() * 6.28f }
            val fr = floatArrayOf(
                1.2f + rnd.nextFloat(), 2.7f + rnd.nextFloat() * 2, 6f + rnd.nextFloat() * 4, 13f + rnd.nextFloat() * 6,
            )
            val path = Path()
            var x = 0f
            path.moveTo(0f, hf)
            while (x <= wf + 8f) {
                val u = x / wf
                val n = sin(u * fr[0] * PI + ph[0]) * 0.55 + sin(u * fr[1] * PI + ph[1]) * 0.28 +
                    sin(u * fr[2] * PI + ph[2]) * 0.12 + sin(u * fr[3] * PI + ph[3]) * 0.05
                path.lineTo(x, (base - n * amp).toFloat())
                x += 8f
            }
            path.lineTo(wf, hf)
            path.close()
            c.drawPath(path, fill)

            // mist drifting between ridges
            val fogA = (110 * (1 - t)).toInt()
            val fTop = base - amp * 0.2f
            val fBot = base + amp * 1.6f
            c.drawRect(0f, fTop, wf, fBot, Paint().apply {
                shader = LinearGradient(
                    0f, fTop, 0f, fBot,
                    intArrayOf(withAlpha(p.skyBottom, 0), withAlpha(p.skyBottom, fogA), withAlpha(p.skyBottom, 0)),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            })
        }
        return bmp
    }
}
