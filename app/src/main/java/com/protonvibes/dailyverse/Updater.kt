package com.protonvibes.dailyverse

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

object Updater {
    private const val TAG = "DailyVerse"

    fun previewFile(context: Context) = File(context.filesDir, "today.jpg")

    /** True when today's wallpaper hasn't been made yet and it's past the chosen hour. */
    fun isDue(context: Context): Boolean {
        val prefs = Prefs(context)
        val today = LocalDate.now().toString()
        return prefs.lastUpdatedDate != today && LocalTime.now().hour >= prefs.updateHour
    }

    /**
     * Fetches the verse, gets a photo, draws the wallpaper and applies it.
     * Throws on failures the worker should retry (network etc).
     */
    fun run(context: Context): String {
        val prefs = Prefs(context)
        val key = prefs.youVersionKey
        require(key.isNotBlank()) { "Add your YouVersion app key first." }

        val today = LocalDate.now()
        val usfm = VerseRepo.todaysPassageId(key, today)
        var label = prefs.bibleLabel
        val verse = try {
            VerseRepo.passage(key, prefs.bibleId, usfm)
        } catch (e: HttpException) {
            // Version not available for this key: fall back to the first English Bible it allows.
            if (e.code !in 400..404) throw e
            val alt = VerseRepo.englishBibles(key).firstOrNull() ?: throw e
            Log.w(TAG, "Bible ${prefs.bibleId} unavailable, using ${alt.abbreviation}")
            label = alt.abbreviation
            VerseRepo.passage(key, alt.id, usfm)
        }

        val w = prefs.screenWidth
        val h = prefs.screenHeight
        val themes = prefs.themeList()
        val theme = themes[Math.floorMod(today.toEpochDay().toInt(), themes.size)]

        var credit: String? = null
        val background: Bitmap = if (prefs.unsplashKey.isNotBlank()) {
            try {
                PhotoRepo.fetch(prefs.unsplashKey, theme, w, h).also { credit = it.credit }.bitmap
            } catch (e: Exception) {
                Log.w(TAG, "Photo fetch failed, using painted scene", e)
                FallbackScene.paint(w, h, today.dayOfYear)
            }
        } else {
            FallbackScene.paint(w, h, today.dayOfYear)
        }

        val wallpaper = WallpaperRenderer(context).render(background, verse, label, credit, w, h)
        val wm = WallpaperManager.getInstance(context)
        wm.setBitmap(wallpaper, null, true, WallpaperManager.FLAG_LOCK)
        if (prefs.alsoHomeScreen) {
            wm.setBitmap(wallpaper, null, true, WallpaperManager.FLAG_SYSTEM)
        }

        previewFile(context).outputStream().use {
            wallpaper.compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        prefs.lastUpdatedDate = today.toString()
        val status = "${verse.reference} ($label)" + if (credit == null) "  ·  painted scene" else "  ·  $theme"
        prefs.lastStatus = status
        return status
    }
}
