package com.xmozz.hyperosfixes

import android.content.Context

object Prefs {
    private const val NAME = "home_fix_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_TIMEOUT_MS = "timeout_ms"
    private const val KEY_REACTION_MS = "reaction_ms"
    private const val KEY_SECOND_DELAY_MS = "second_delay_ms"
    private const val KEY_DEBUG = "debug"
    private const val KEY_BETTER_PRIVACY_ON = "better_privacy_on"
    private const val KEY_BETTER_PRIVACY_PREV_BRIGHTNESS = "better_privacy_prev_brightness"
    private const val KEY_BETTER_PRIVACY_BRIGHTNESS = "better_privacy_brightness"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, value).apply()
    }

    fun getTimeoutMs(context: Context): Long =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getLong(KEY_TIMEOUT_MS, 3000L)

    fun setTimeoutMs(context: Context, value: Long) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_TIMEOUT_MS, value).apply()
    }

    fun getReactionMs(context: Context): Long =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getLong(KEY_REACTION_MS, 0L)

    fun setReactionMs(context: Context, value: Long) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_REACTION_MS, value).apply()
    }

    fun getSecondDelayMs(context: Context): Long =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getLong(KEY_SECOND_DELAY_MS, 600L)

    fun setSecondDelayMs(context: Context, value: Long) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_SECOND_DELAY_MS, value).apply()
    }

    fun isDebug(context: Context): Boolean =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(KEY_DEBUG, false)

    fun setDebug(context: Context, value: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DEBUG, value).apply()
    }

    fun getAiAction(context: Context, clickType: String): String {
        val def = when (clickType) {
            "single" -> "dnd"
            "double" -> "flashlight"
            "long" -> "silent"
            else -> "none"
        }
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString("ai_action_$clickType", def) ?: def
    }

    fun setAiAction(context: Context, clickType: String, action: String) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putString("ai_action_$clickType", action).apply()
    }

    fun getAiAppPackage(context: Context, clickType: String): String? {
        val prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        return prefs.getString("ai_app_package_$clickType", null)
            ?: prefs.getString("ai_app_package", null)
    }

    fun setAiAppPackage(context: Context, clickType: String, pkg: String) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putString("ai_app_package_$clickType", pkg).apply()
    }

    fun isBetterPrivacyOn(context: Context): Boolean =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BETTER_PRIVACY_ON, false)

    fun setBetterPrivacyOn(context: Context, value: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_BETTER_PRIVACY_ON, value).apply()
    }

    fun getBetterPrivacyPrevBrightness(context: Context): Int =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BETTER_PRIVACY_PREV_BRIGHTNESS, -1)

    fun setBetterPrivacyPrevBrightness(context: Context, value: Int) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_BETTER_PRIVACY_PREV_BRIGHTNESS, value).apply()
    }

    fun getBetterPrivacyBrightnessPercent(context: Context): Int =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BETTER_PRIVACY_BRIGHTNESS, 20)

    fun setBetterPrivacyBrightnessPercent(context: Context, value: Int) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_BETTER_PRIVACY_BRIGHTNESS, value).apply()
    }
}
