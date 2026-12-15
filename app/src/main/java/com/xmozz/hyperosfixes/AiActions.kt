package com.xmozz.hyperosfixes

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log

object AiActions {
    private const val TAG = "HomeFix"
    private const val PEEP_TILE =
        "com.miui.securitycenter/com.miui.antipeeping.v2.ui.PeepProtectionTileService"
    private const val PEEP_REMOTE_URI =
        "content://com.miui.securitycenter.peep_protection_remote"

    private val privacyLock = Any()

    /** Set by HomeFixService so we can use GLOBAL_ACTION_* (home/back/recents). */
    @Volatile var service: AccessibilityService? = null

    @Volatile private var torchOn = false

    fun run(context: Context, action: String, clickType: String? = null) {
        try {
            when (action) {
                "none" -> Unit
                "open_app" -> openApp(context, clickType)
                "flashlight" -> toggleFlashlight(context)
                "dnd" -> toggleDnd()
                "silent" -> toggleSilent()
                "privacy_display" -> togglePrivacyDisplay()
                "better_privacy_display" -> toggleBetterPrivacyDisplay(context)
                "home" -> service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                "back" -> service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                "recents" -> service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                "screenshot" -> screenshot()
                "play_pause" -> shell("input keyevent 85")
                "wifi" -> {
                    val on = ShizukuShell.run("settings get global wifi_on").trim() == "1"
                    shell("svc wifi ${if (on) "disable" else "enable"}")
                }
                "bluetooth" -> {
                    val on = ShizukuShell.run("settings get global bluetooth_on").trim() == "1"
                    shell("svc bluetooth ${if (on) "disable" else "enable"}")
                }
                else -> Log.d(TAG, "AiActions: unknown action $action")
            }
        } catch (t: Throwable) {
            Log.e(TAG, "AiActions.run($action) failed", t)
        }
    }

    private fun openApp(context: Context, clickType: String?) {
        val pkg = if (clickType != null) {
            Prefs.getAiAppPackage(context, clickType)
        } else {
            Prefs.getAiAppPackage(context, "single")
        }
        if (pkg.isNullOrEmpty()) {
            Log.d(TAG, "open_app: no package configured")
            return
        }
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun toggleFlashlight(context: Context) {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull { camId ->
            cm.getCameraCharacteristics(camId)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        torchOn = !torchOn
        cm.setTorchMode(id, torchOn)
    }

    private fun toggleDnd() {
        val current = ShizukuShell.run("settings get global zen_mode").trim().toIntOrNull() ?: 0
        shell("cmd notification set_dnd ${if (current == 0) "on" else "off"}")
        Log.d(TAG, "dnd: was zen_mode=$current -> ${if (current == 0) "on" else "off"}")
    }

    private fun toggleSilent() {
        val current = ShizukuShell.run("settings get global mode_ringer").trim()
        val newVal = if (current == "0") "2" else "0"
        shell("settings put global mode_ringer $newVal")
    }

    private fun togglePrivacyDisplay() {
        Thread {
            synchronized(privacyLock) {
                togglePrivacyDisplayBlocking()
            }
        }.start()
    }

    private fun toggleBetterPrivacyDisplay(context: Context) {
        Thread {
            synchronized(privacyLock) {
                val active = Prefs.isBetterPrivacyOn(context)
                if (!active) {
                    val prevBrightness = ShizukuShell.run(
                        "settings get system screen_brightness"
                    ).trim().toIntOrNull() ?: 128
                    Prefs.setBetterPrivacyPrevBrightness(context, prevBrightness)
                    togglePrivacyDisplayBlocking()
                    val percent = Prefs.getBetterPrivacyBrightnessPercent(context)
                        .coerceIn(5, 100)
                    val brightness = (percent * 255 / 100).coerceIn(0, 255)
                    ShizukuShell.run("settings put system screen_brightness_mode 0")
                    ShizukuShell.run(
                        "settings put system screen_brightness $brightness"
                    )
                    Prefs.setBetterPrivacyOn(context, true)
                    Log.d(TAG, "better privacy display: on (brightness=$brightness, $percent%)")
                } else {
                    togglePrivacyDisplayBlocking()
                    ShizukuShell.run("settings put system screen_brightness_mode 1")
                    val prevBrightness = Prefs.getBetterPrivacyPrevBrightness(context)
                    if (prevBrightness >= 0) {
                        ShizukuShell.run(
                            "settings put system screen_brightness $prevBrightness"
                        )
                    }
                    Prefs.setBetterPrivacyOn(context, false)
                    Log.d(TAG, "better privacy display: off (auto brightness)")
                }
            }
        }.start()
    }

    private fun togglePrivacyDisplayBlocking(): Boolean {
        // Xiaomi's own provider toggles the privacy display directly. This is the
        // same path its AI-button shortcut and QS tile use, so no QS panel needs
        // to be opened (no swipe/flash). It needs WRITE_SECURE_SETTINGS, which
        // Shizuku's shell UID has.
        val out = ShizukuShell.run(
            "content call --uri $PEEP_REMOTE_URI --method toggle_peep_protection"
        )
        Log.d(TAG, "privacy display: ${out.trim()}")
        if (out.contains("status=0")) return true
        // Fallback for devices without the provider: use the QS tile.
        ShizukuShell.run(
            "cmd statusbar expand-settings; sleep 0.5; " +
                "cmd statusbar click-tile $PEEP_TILE; sleep 0.2; " +
                "cmd statusbar collapse"
        )
        return false
    }

    private fun screenshot() {
        val path = "/sdcard/Pictures/HyperOSFixes_${System.currentTimeMillis()}.png"
        shell("screencap -p $path; am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://$path")
        Log.d(TAG, "screenshot saved: $path")
    }

    private fun shell(cmd: String) {
        try {
            ShizukuShell.start(cmd)
        } catch (t: Throwable) {
            Log.e(TAG, "shell failed: $cmd", t)
        }
    }
}
