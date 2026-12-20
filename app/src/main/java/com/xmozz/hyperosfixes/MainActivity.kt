package com.xmozz.hyperosfixes

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.method.ScrollingMovementMethod
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import rikka.shizuku.Shizuku
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var toggle: MaterialSwitch
    private lateinit var status: TextView
    private lateinit var homeFixSettings: View
    private lateinit var reactionSlider: Slider
    private lateinit var reactionLabel: TextView
    private lateinit var secondSlider: Slider
    private lateinit var secondLabel: TextView
    private lateinit var debugSwitch: MaterialSwitch
    private lateinit var debugSection: View
    private lateinit var logView: TextView
    private lateinit var shizukuStatus: TextView
    private lateinit var grantShizuku: Button
    private lateinit var appPickerSection: View
    private lateinit var appButtons: Map<String, Button>
    private lateinit var aiSingle: Spinner
    private lateinit var aiDouble: Spinner
    private lateinit var aiTriple: Spinner
    private lateinit var aiLong: Spinner
    private lateinit var betterPrivacySlider: Slider
    private lateinit var betterPrivacyLabel: TextView

    private val actions = listOf(
        "none" to R.string.action_none,
        "open_app" to R.string.action_open_app,
        "flashlight" to R.string.action_flashlight,
        "dnd" to R.string.action_dnd,
        "silent" to R.string.action_silent,
        "privacy_display" to R.string.action_privacy_display,
        "better_privacy_display" to R.string.action_better_privacy_display,
        "home" to R.string.action_home,
        "back" to R.string.action_back,
        "recents" to R.string.action_recents,
        "screenshot" to R.string.action_screenshot,
        "play_pause" to R.string.action_play_pause,
        "wifi" to R.string.action_wifi,
        "bluetooth" to R.string.action_bluetooth,
    )

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result == PackageManager.PERMISSION_GRANTED) updateShizukuStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        toggle = findViewById(R.id.toggle)
        status = findViewById(R.id.status)
        homeFixSettings = findViewById(R.id.homeFixSettings)
        reactionSlider = findViewById(R.id.reactionSlider)
        reactionLabel = findViewById(R.id.reactionLabel)
        secondSlider = findViewById(R.id.secondSlider)
        secondLabel = findViewById(R.id.secondLabel)
        debugSwitch = findViewById(R.id.debugSwitch)
        debugSection = findViewById(R.id.debugSection)
        logView = findViewById(R.id.logView)
        logView.movementMethod = ScrollingMovementMethod()
        shizukuStatus = findViewById(R.id.shizukuStatus)
        grantShizuku = findViewById(R.id.grantShizuku)
        appPickerSection = findViewById(R.id.appPickerSection)
        appButtons = mapOf(
            "single" to findViewById(R.id.pickAppSingle),
            "double" to findViewById(R.id.pickAppDouble),
            "triple" to findViewById(R.id.pickAppTriple),
            "long" to findViewById(R.id.pickAppLong),
        )
        aiSingle = findViewById(R.id.aiSingle)
        aiDouble = findViewById(R.id.aiDouble)
        aiTriple = findViewById(R.id.aiTriple)
        aiLong = findViewById(R.id.aiLong)
        betterPrivacySlider = findViewById(R.id.betterPrivacySlider)
        betterPrivacyLabel = findViewById(R.id.betterPrivacyLabel)

        val openAccessibility: Button = findViewById(R.id.openAccessibility)
        val openBattery: Button = findViewById(R.id.openBattery)
        val refresh: Button = findViewById(R.id.refresh)
        val share: Button = findViewById(R.id.share)

        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }

        // ---- 3 Swipe home fix ----
        toggle.isChecked = Prefs.isEnabled(this)
        applyToggle(toggle.isChecked)
        toggle.setOnCheckedChangeListener { _, checked ->
            Prefs.setEnabled(this, checked)
            HomeFixService.enabled = checked
            applyToggle(checked)
            updateStatus()
        }

        reactionSlider.valueFrom = 0f
        reactionSlider.valueTo = 1000f
        reactionSlider.stepSize = 50f
        reactionSlider.value = Prefs.getReactionMs(this).toFloat()
        updateReactionLabel(reactionSlider.value)
        reactionSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                Prefs.setReactionMs(this, value.toLong())
                HomeFixService.reactionMs = value.toLong()
            }
            updateReactionLabel(value)
        }

        secondSlider.valueFrom = 300f
        secondSlider.valueTo = 2000f
        secondSlider.stepSize = 50f
        secondSlider.value = Prefs.getSecondDelayMs(this).toFloat()
        updateSecondLabel(secondSlider.value)
        secondSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                Prefs.setSecondDelayMs(this, value.toLong())
                HomeFixService.secondDelayMs = value.toLong()
            }
            updateSecondLabel(value)
        }

        // ---- AI button ----
        grantShizuku.setOnClickListener { requestShizukuPermission() }
        appButtons.forEach { (clickType, button) ->
            button.setOnClickListener { showAppPicker(clickType) }
        }
        setupSpinner(aiSingle, "single")
        setupSpinner(aiDouble, "double")
        setupSpinner(aiTriple, "triple")
        setupSpinner(aiLong, "long")
        updateAppLabels()

        betterPrivacySlider.valueFrom = 5f
        betterPrivacySlider.valueTo = 100f
        betterPrivacySlider.stepSize = 5f
        betterPrivacySlider.value = Prefs.getBetterPrivacyBrightnessPercent(this)
            .coerceIn(5, 100).toFloat()
        updateBetterPrivacyLabel(betterPrivacySlider.value)
        betterPrivacySlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                Prefs.setBetterPrivacyBrightnessPercent(this, value.toInt())
            }
            updateBetterPrivacyLabel(value)
        }

        // ---- debug + setup ----
        debugSwitch.isChecked = Prefs.isDebug(this)
        applyDebug(debugSwitch.isChecked)
        debugSwitch.setOnCheckedChangeListener { _, checked ->
            Prefs.setDebug(this, checked)
            HomeFixService.debug = checked
            applyDebug(checked)
        }

        openAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        openBattery.setOnClickListener {
            val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                .setData(Uri.parse("package:$packageName"))
            try {
                startActivity(i)
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        refresh.setOnClickListener { logView.text = readLog() }
        share.setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, readLog())
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_log)))
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
        updateShizukuStatus()
        if (debugSection.visibility == View.VISIBLE) logView.text = readLog()
    }

    override fun onDestroy() {
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    private fun applyToggle(enabled: Boolean) {
        homeFixSettings.visibility = if (enabled) View.VISIBLE else View.GONE
    }

    private fun setupSpinner(spinner: Spinner, clickType: String) {
        val labels = actions.map { getString(it.second) }
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        val current = actions.indexOfFirst { it.first == Prefs.getAiAction(this, clickType) }
        spinner.setSelection(if (current >= 0) current else 0, false)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                Prefs.setAiAction(this@MainActivity, clickType, actions[position].first)
                updateAppLabels()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun showAppPicker(clickType: String) {
        AppPicker.show(this) { pkg ->
            Prefs.setAiAppPackage(this, clickType, pkg)
            updateAppLabels()
        }
    }

    private fun updateAppLabels() {
        var anyVisible = false
        for ((clickType, button) in appButtons) {
            val isOpenApp = Prefs.getAiAction(this, clickType) == "open_app"
            button.visibility = if (isOpenApp) View.VISIBLE else View.GONE
            if (!isOpenApp) continue
            anyVisible = true
            val pkg = Prefs.getAiAppPackage(this, clickType)
            val appLabel = if (pkg != null) {
                try {
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(pkg, 0)
                    ).toString()
                } catch (_: Exception) {
                    pkg
                }
            } else {
                getString(R.string.ai_app_not_set)
            }
            val pressLabel = when (clickType) {
                "single" -> getString(R.string.ai_single)
                "double" -> getString(R.string.ai_double)
                "triple" -> getString(R.string.ai_triple)
                else -> getString(R.string.ai_long)
            }
            button.text = getString(R.string.ai_app_button, pressLabel, appLabel)
        }
        appPickerSection.visibility = if (anyVisible) View.VISIBLE else View.GONE
    }

    private fun requestShizukuPermission() {
        if (ShizukuShell.available() && !ShizukuShell.granted()) {
            try {
                Shizuku.requestPermission(1)
            } catch (_: Throwable) {
            }
        }
        updateShizukuStatus()
    }

    private fun updateShizukuStatus() {
        val available = ShizukuShell.available()
        val granted = ShizukuShell.granted()
        shizukuStatus.text = when {
            !available -> getString(R.string.shizuku_unavailable)
            granted -> getString(R.string.shizuku_granted)
            else -> getString(R.string.shizuku_denied)
        }
    }

    private fun applyDebug(debug: Boolean) {
        debugSection.visibility = if (debug) View.VISIBLE else View.GONE
    }

    private fun updateReactionLabel(value: Float) {
        reactionLabel.text = getString(R.string.reaction_label, value.toInt())
    }

    private fun updateSecondLabel(value: Float) {
        secondLabel.text = getString(R.string.second_label, value.toInt())
    }

    private fun updateBetterPrivacyLabel(value: Float) {
        betterPrivacyLabel.text = getString(R.string.better_privacy_brightness_label, value.toInt())
    }

    private fun updateStatus() {
        val enabled = HomeFixApplication.isAccessibilityEnabled(this)
        status.text = if (enabled) getString(R.string.status_on) else getString(R.string.status_off)
    }

    private fun readLog(): String {
        return try {
            val f = File(filesDir, HomeFixService.LOG_FILE)
            if (!f.exists() || f.length() == 0L) {
                getString(R.string.no_log)
            } else {
                val lines = f.readLines()
                val tail = if (lines.size > 500) lines.takeLast(500) else lines
                tail.joinToString("\n")
            }
        } catch (e: Exception) {
            "error reading log: ${e.message}"
        }
    }
}
