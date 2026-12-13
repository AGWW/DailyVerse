package com.protonvibes.dailyverse

import android.annotation.SuppressLint
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.protonvibes.dailyverse.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        prefs = Prefs(this)

        saveScreenSize()

        b.yvKey.setText(prefs.youVersionKey)
        b.unsplashKey.setText(prefs.unsplashKey)
        b.themes.setText(prefs.photoThemes)
        b.alsoHome.isChecked = prefs.alsoHomeScreen
        refreshLabels()
        showPreview()

        b.yvLink.setOnClickListener { open("https://platform.youversion.com") }
        b.unsplashLink.setOnClickListener { open("https://unsplash.com/developers") }
        b.alsoHome.setOnCheckedChangeListener { _, on -> prefs.alsoHomeScreen = on }
        b.bibleButton.setOnClickListener { pickBible() }
        b.hourButton.setOnClickListener { pickHour() }
        b.batteryButton.setOnClickListener { askBatteryExemption() }
        b.updateNow.setOnClickListener { updateNow() }

        VerseWorker.schedule(this)
    }

    override fun onPause() {
        super.onPause()
        saveFields()
    }

    private fun saveFields() {
        prefs.youVersionKey = b.yvKey.text?.toString().orEmpty()
        prefs.unsplashKey = b.unsplashKey.text?.toString().orEmpty()
        val t = b.themes.text?.toString().orEmpty().trim()
        prefs.photoThemes = t.ifEmpty { Prefs.DEFAULT_THEMES }
    }

    @Suppress("DEPRECATION")
    private fun saveScreenSize() {
        val w: Int
        val h: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            w = bounds.width(); h = bounds.height()
        } else {
            val dm = DisplayMetrics()
            windowManager.defaultDisplay.getRealMetrics(dm)
            w = dm.widthPixels; h = dm.heightPixels
        }
        // always portrait. Samsung often runs at FHD+ by default, so render at least
        // at the panel's full width to keep text crisp when you switch to WQHD+.
        val pw = min(w, h)
        val ph = max(w, h)
        val scale = max(1f, 1440f / pw)
        prefs.screenWidth = (pw * scale).toInt()
        prefs.screenHeight = (ph * scale).toInt()
    }

    private fun refreshLabels() {
        b.bibleButton.text = "Bible version:  ${prefs.bibleLabel}"
        val h = prefs.updateHour
        val pretty = when {
            h == 0 -> "12 AM"
            h < 12 -> "$h AM"
            h == 12 -> "12 PM"
            else -> "${h - 12} PM"
        }
        b.hourButton.text = "New wallpaper each day after:  $pretty"
        b.status.text = prefs.lastStatus.ifBlank { "Not set yet" }.let {
            if (prefs.lastUpdatedDate.isNotBlank()) "${prefs.lastUpdatedDate}  ·  $it" else it
        }
    }

    private fun showPreview() {
        val f = Updater.previewFile(this)
        if (f.exists()) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            b.preview.setImageBitmap(BitmapFactory.decodeFile(f.absolutePath, opts))
            b.previewEmpty.visibility = View.GONE
        }
    }

    private fun busy(on: Boolean) {
        b.progress.visibility = if (on) View.VISIBLE else View.GONE
        b.updateNow.isEnabled = !on
    }

    private fun updateNow() {
        saveFields()
        if (prefs.youVersionKey.isBlank()) {
            toast("Add your YouVersion app key first")
            return
        }
        busy(true)
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { Updater.run(applicationContext) } }
            busy(false)
            result.onSuccess {
                toast("Lock screen updated")
                showPreview()
            }.onFailure {
                prefs.lastStatus = "Failed: ${it.message}"
                toast("Couldn't update: ${it.message}")
            }
            refreshLabels()
        }
    }

    private fun pickBible() {
        saveFields()
        if (prefs.youVersionKey.isBlank()) {
            toast("Add your YouVersion app key first")
            return
        }
        busy(true)
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { VerseRepo.englishBibles(prefs.youVersionKey) } }
            busy(false)
            result.onSuccess { list ->
                if (list.isEmpty()) { toast("No Bibles available for this key"); return@onSuccess }
                MaterialAlertDialogBuilder(this@MainActivity)
                    .setTitle("Choose a Bible version")
                    .setItems(list.map { it.label }.toTypedArray()) { _, i ->
                        prefs.bibleId = list[i].id
                        prefs.bibleLabel = list[i].abbreviation
                        refreshLabels()
                    }
                    .show()
            }.onFailure { toast("Couldn't load versions: ${it.message}") }
        }
    }

    private fun pickHour() {
        TimePickerDialog(this, { _, hour, _ ->
            prefs.updateHour = hour
            refreshLabels()
        }, prefs.updateHour, 0, false).show()
    }

    @SuppressLint("BatteryLife")
    private fun askBatteryExemption() {
        val pm = getSystemService(PowerManager::class.java)
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            toast("Already allowed. You're all set.")
            return
        }
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun open(url: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
