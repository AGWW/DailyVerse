package com.protonvibes.dailyverse

import androidx.core.text.HtmlCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDate

data class Verse(val text: String, val reference: String, val usfm: String)

data class BibleVersion(val id: Int, val abbreviation: String, val title: String) {
    val label: String get() = if (title.isNotBlank()) "$abbreviation  ·  $title" else abbreviation
}

/** Talks to the YouVersion Platform API (https://api.youversion.com/v1). */
object VerseRepo {
    private const val BASE = "https://api.youversion.com/v1"

    private fun headers(key: String) = mapOf(
        "X-YVP-App-Key" to key,
        "Accept" to "application/json",
    )

    /** USFM id of today's YouVersion Verse of the Day, e.g. "ISA.12.2". */
    fun todaysPassageId(key: String, date: LocalDate = LocalDate.now()): String {
        val json = Http.getJson("$BASE/verse_of_the_days/${date.dayOfYear}", headers(key))
        return json.getString("passage_id")
    }

    fun passage(key: String, bibleId: Int, usfm: String): Verse {
        val ref = URLEncoder.encode(usfm, "UTF-8")
        val json = Http.getJson("$BASE/bibles/$bibleId/passages/$ref?format=text", headers(key))
        val text = clean(json.optString("content"))
        if (text.isBlank()) throw IllegalStateException("Empty passage text for $usfm")
        return Verse(text, json.optString("reference", usfm).ifBlank { usfm }, usfm)
    }

    /** English Bibles this app key is allowed to use. */
    fun englishBibles(key: String): List<BibleVersion> {
        val raw = Http.getText("$BASE/bibles?language_ranges%5B%5D=eng", headers(key)).trim()
        val arr: JSONArray = if (raw.startsWith("[")) JSONArray(raw) else {
            val o = JSONObject(raw)
            o.optJSONArray("data") ?: o.optJSONArray("bibles") ?: JSONArray()
        }
        val out = ArrayList<BibleVersion>()
        for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            val id = b.optInt("id", -1)
            if (id < 0) continue
            val abbr = firstNonBlank(b, "abbreviation", "local_abbreviation", "abbr").ifBlank { "#$id" }
            val title = firstNonBlank(b, "title", "local_title", "name")
            out += BibleVersion(id, abbr, title)
        }
        return out.sortedBy { it.abbreviation }
    }

    private fun firstNonBlank(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.optString(k, "")
            if (v.isNotBlank() && v != "null") return v
        }
        return ""
    }

    /** Strips HTML, verse numbers and stray whitespace from passage content. */
    fun clean(content: String): String {
        var s = HtmlCompat.fromHtml(content, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
        s = s.replace(' ', ' ').replace(Regex("\\s+"), " ").trim()
        s = s.replace(Regex("^\\d{1,3}\\s+"), "")
        // inline verse numbers in multi-verse passages: "...afraid. 3 With joy" -> "...afraid. With joy"
        s = s.replace(Regex("(?<=[.;:,!?”\"'])\\s*\\d{1,3}\\s+(?=[A-Z“\"'])"), " ")
        return s.trim()
    }
}
