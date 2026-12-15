package com.xmozz.hyperosfixes

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import moe.shizuku.server.IRemoteProcess
import java.io.BufferedReader
import java.io.InputStreamReader
import rikka.shizuku.Shizuku

/**
 * Reads the Xiaomi AI button directly from the kernel input device via Shizuku
 * (HyperOS blocks the accessibility FLAG_REQUEST_FILTER_KEY_EVENTS path) and
 * turns single / double / triple / long presses into configured actions.
 *
 * Long-press fires as soon as the threshold is reached (while still holding).
 */
class AiButtonHandler(private val context: Context) {

    companion object {
        private const val TAG = "HomeFix"
        private const val LONG_PRESS_MS = 450L
        private const val MULTI_CLICK_MS = 350L
        private const val DEVICE = "/dev/input/event5"

        /** Process-wide guard so we never run two readers at the same time. */
        @Volatile private var anyReaderRunning = false
    }

    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    private var thread: Thread? = null
    private var process: IRemoteProcess? = null

    private var clickCount = 0
    private var downAt = 0L
    private var longFired = false

    private val binderListener = Shizuku.OnBinderReceivedListener {
        if (!running && isShizukuAvailable() && hasPermission()) startReader()
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result == PackageManager.PERMISSION_GRANTED && !running) startReader()
    }

    private val longRunnable = Runnable {
        if (!longFired) {
            longFired = true
            handler.removeCallbacks(multiClickRunnable)
            clickCount = 0
            dispatch("long")
        }
    }

    private val multiClickRunnable = Runnable {
        if (clickCount > 0) {
            val type = when (clickCount) {
                1 -> "single"
                2 -> "double"
                else -> "triple"
            }
            clickCount = 0
            dispatch(type)
        }
    }

    fun isShizukuAvailable(): Boolean = ShizukuShell.available()

    fun hasPermission(): Boolean = ShizukuShell.granted()

    fun start() {
        if (running) return
        if (isShizukuAvailable() && hasPermission()) {
            startReader()
        } else {
            Log.d(TAG, "ai button: waiting for shizuku (available=${isShizukuAvailable()}, granted=${hasPermission()})")
            try {
                Shizuku.addBinderReceivedListenerSticky(binderListener)
                Shizuku.addRequestPermissionResultListener(permissionListener)
            } catch (_: Throwable) {
            }
        }
    }

    private fun startReader() {
        if (running || anyReaderRunning) return
        running = true
        anyReaderRunning = true
        thread = Thread {
            try {
                val p = ShizukuShell.start("getevent -lt $DEVICE") ?: return@Thread
                process = p
                Log.d(TAG, "ai button: reader started")
                val stream = ParcelFileDescriptor.AutoCloseInputStream(p.inputStream)
                val reader = BufferedReader(InputStreamReader(stream))
                while (running) {
                    val line = reader.readLine() ?: break
                    handleLine(line)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "ai button reader failed", t)
            } finally {
                anyReaderRunning = false
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        anyReaderRunning = false
        try { process?.destroy() } catch (_: Throwable) {}
        process = null
        thread = null
        handler.removeCallbacks(longRunnable)
        handler.removeCallbacks(multiClickRunnable)
        clickCount = 0
        try { Shizuku.removeBinderReceivedListener(binderListener) } catch (_: Throwable) {}
        try { Shizuku.removeRequestPermissionResultListener(permissionListener) } catch (_: Throwable) {}
        Log.d(TAG, "ai button: reader stopped")
    }

    private fun handleLine(line: String) {
        if (!line.contains("EV_KEY") || !line.contains("MACRO")) return
        val now = SystemClock.elapsedRealtime()
        if (line.contains("DOWN")) {
            downAt = now
            longFired = false
            handler.removeCallbacks(longRunnable)
            handler.postDelayed(longRunnable, LONG_PRESS_MS)
        } else if (line.trimEnd().endsWith("UP")) {
            handler.removeCallbacks(longRunnable)
            if (longFired) {
                // long action already fired while still holding
                longFired = false
                clickCount = 0
            } else {
                Log.d(TAG, "ai button: held ${now - downAt}ms")
                clickCount++
                handler.removeCallbacks(multiClickRunnable)
                handler.postDelayed(multiClickRunnable, MULTI_CLICK_MS)
            }
        }
    }

    private fun dispatch(type: String) {
        val action = Prefs.getAiAction(context, type)
        Log.d(TAG, "ai button: $type -> action $action")
        AiActions.run(context, action, type)
    }
}
