package com.protonvibes.dailyverse

import android.graphics.Bitmap
import java.net.URLEncoder

data class Photo(val bitmap: Bitmap, val credit: String?)

/** Pulls a peaceful portrait photo from Unsplash for today's theme. */
object PhotoRepo {
    private const val API = "https://api.unsplash.com"

    fun fetch(accessKey: String, theme: String, width: Int, height: Int): Photo {
        val auth = mapOf("Authorization" to "Client-ID $accessKey", "Accept-Version" to "v1")
        val q = URLEncoder.encode(theme, "UTF-8")
        val json = Http.getJson(
            "$API/photos/random?query=$q&orientation=portrait&content_filter=high",
            auth,
        )
        val raw = json.getJSONObject("urls").getString("raw")
        val sep = if (raw.contains("?")) "&" else "?"
        val url = "$raw${sep}w=$width&h=$height&fit=crop&crop=entropy&q=85&fm=jpg"
        val bmp = Http.getBitmap(url)

        // Unsplash asks apps to ping this when a photo is actually used.
        json.optJSONObject("links")?.optString("download_location")?.takeIf { it.isNotBlank() }?.let {
            runCatching { Http.getText(it, auth) }
        }
        val name = json.optJSONObject("user")?.optString("name")?.takeIf { it.isNotBlank() }
        return Photo(bmp, name?.let { "Photo by $it on Unsplash" })
    }
}
