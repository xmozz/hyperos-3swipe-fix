package com.xmozz.hyperosfixes

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Schedules the periodic self-heal check.
 *
 * Uses an inexact, doze-allowed one-shot alarm (re-armed on each fire) so the
 * system can batch it with other wakeups. One brief check per hour is
 * negligible for battery (~24 short wakeups/day, each a few hundred ms).
 */
object Watchdog {
    private const val INTERVAL_MS = 60 * 60 * 1000L
    private const val REQUEST_CODE = 2001

    fun schedule(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                context, REQUEST_CODE,
                Intent(context, SelfHealReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // Inexact but allowed during Doze; no exact-alarm permission needed.
            am.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + INTERVAL_MS,
                pi
            )
        } catch (_: Throwable) {
        }
    }
}
