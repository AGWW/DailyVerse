package com.protonvibes.dailyverse

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int, message: String) : IOException("HTTP $code: $message")

object Http {
    private fun open(url: String, headers: Map<String, String>): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "DailyVerseWallpaper/1.0 (Android)")
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        return c
    }

    fun getText(url: String, headers: Map<String, String> = emptyMap()): String {
        val c = open(url, headers)
        try {
            val code = c.responseCode
            if (code !in 200..299) {
                val err = c.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                throw HttpException(code, err.take(300))
            }
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    fun getJson(url: String, headers: Map<String, String> = emptyMap()): JSONObject =
        JSONObject(getText(url, headers))

    fun getBitmap(url: String, headers: Map<String, String> = emptyMap()): Bitmap {
        val c = open(url, headers)
        try {
            val code = c.responseCode
            if (code !in 200..299) throw HttpException(code, "image download failed")
            return c.inputStream.use { BitmapFactory.decodeStream(it) }
                ?: throw IOException("Could not decode image")
        } finally {
            c.disconnect()
        }
    }
}
