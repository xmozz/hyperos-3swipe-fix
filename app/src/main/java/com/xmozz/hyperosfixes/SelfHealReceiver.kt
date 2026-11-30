package com.xmozz.hyperosfixes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Periodic self-heal: if HyperOS killed our accessibility service and marked it
 * as "crashed" (disabled), re-enable it automatically via Shizuku.
 */
class SelfHealReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try {
                Watchdog.schedule(context)
                heal(context)
            } catch (t: Throwable) {
                Log.e(HomeFixService.TAG, "self-heal failed", t)
            } finally {
                pending.finish()
            }
        }.apply { isDaemon = true }.start()
    }

    private fun heal(context: Context) {
        // Wait briefly for the Shizuku binder in case we just restarted the process.
        var tries = 0
        while (!ShizukuShell.available() && tries < 20) {
            Thread.sleep(200)
            tries++
        }
        if (!ShizukuShell.available() || !ShizukuShell.granted()) {
            Log.d(HomeFixService.TAG, "self-heal: shizuku not ready")
            return
        }
        val comp = context.packageName + "/" + HomeFixService::class.java.name
        val script = "comp=\"$comp\"; " +
            "list=\$(settings get secure enabled_accessibility_services); " +
            "crashed=\$(dumpsys accessibility 2>/dev/null | grep 'Crashed services' | grep -c 'hyperosfixes'); " +
            "enabled=\$(echo \"\$list\" | grep -c 'hyperosfixes'); " +
            "if [ \"\$crashed\" -gt 0 ] || [ \"\$enabled\" -eq 0 ]; then " +
            "new=\$(echo \"\$list\" | sed \"s#\$comp##g; s/::*/:/g; s/^://; s/:\$//\"); " +
            "settings put secure enabled_accessibility_services \"\$new\"; " +
            "sleep 0.5; " +
            "settings put secure enabled_accessibility_services \"\$new:\$comp\"; " +
            "settings put secure accessibility_enabled 1; " +
            "echo healed; " +
            "fi"
        val result = ShizukuShell.run(script)
        Log.d(HomeFixService.TAG, "self-heal check: ${result.trim()}")
    }
}
