package com.protonvibes.dailyverse

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("daily_verse", Context.MODE_PRIVATE)

    var youVersionKey: String
        get() = sp.getString("yv_key", "")!!.trim()
        set(v) = sp.edit().putString("yv_key", v.trim()).apply()

    var unsplashKey: String
        get() = sp.getString("unsplash_key", "")!!.trim()
        set(v) = sp.edit().putString("unsplash_key", v.trim()).apply()

    /** 111 is NIV in the YouVersion catalog. Can be changed in the app. */
    var bibleId: Int
        get() = sp.getInt("bible_id", 111)
        set(v) = sp.edit().putInt("bible_id", v).apply()

    var bibleLabel: String
        get() = sp.getString("bible_label", "NIV")!!
        set(v) = sp.edit().putString("bible_label", v).apply()

    var photoThemes: String
        get() = sp.getString("themes", DEFAULT_THEMES)!!
        set(v) = sp.edit().putString("themes", v).apply()

    var alsoHomeScreen: Boolean
        get() = sp.getBoolean("also_home", false)
        set(v) = sp.edit().putBoolean("also_home", v).apply()

    /** Hour of the day (0-23) after which a new wallpaper is made. */
    var updateHour: Int
        get() = sp.getInt("update_hour", 4)
        set(v) = sp.edit().putInt("update_hour", v).apply()

    /** ISO date (yyyy-MM-dd) of the last successful update. */
    var lastUpdatedDate: String
        get() = sp.getString("last_date", "")!!
        set(v) = sp.edit().putString("last_date", v).apply()

    var lastStatus: String
        get() = sp.getString("last_status", "")!!
        set(v) = sp.edit().putString("last_status", v).apply()

    var screenWidth: Int
        get() = sp.getInt("screen_w", 1440)
        set(v) = sp.edit().putInt("screen_w", v).apply()

    var screenHeight: Int
        get() = sp.getInt("screen_h", 3088)
        set(v) = sp.edit().putInt("screen_h", v).apply()

    fun themeList(): List<String> =
        photoThemes.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { DEFAULT_THEMES.split(",").map { it.trim() } }

    companion object {
        // Picked from what's popular for verse lock screens: misty mountains,
        // still water, soft skies, sunrise over the sea, gentle florals, quiet forests.
        const val DEFAULT_THEMES =
            "misty mountains sunrise, calm lake reflection, ocean sunrise, soft pastel clouds, " +
            "foggy forest morning, snowy mountain peaks, golden hour meadow, quiet beach waves, " +
            "sunlight through trees, wildflower field, mountain lake mist, peaceful sky sunset"
    }
}
