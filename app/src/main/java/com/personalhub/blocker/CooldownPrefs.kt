package com.personalhub.blocker

import android.content.Context

object CooldownPrefs {
    private const val PREF_NAME = "blocker_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_COOLDOWN_UNTIL = "cooldown_until"
    private const val COOLDOWN_MS = 2L * 60L * 60L * 1000L // 2 hours

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_ENABLED, true)

    fun setEnabled(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, value).apply()
    }

    fun getCooldownUntil(ctx: Context): Long = prefs(ctx).getLong(KEY_COOLDOWN_UNTIL, 0L)

    fun startCooldown(ctx: Context): Long {
        val until = System.currentTimeMillis() + COOLDOWN_MS
        prefs(ctx).edit().putLong(KEY_COOLDOWN_UNTIL, until).apply()
        return until
    }

    fun clearCooldown(ctx: Context) {
        prefs(ctx).edit().putLong(KEY_COOLDOWN_UNTIL, 0L).apply()
    }

    fun canDisableNow(ctx: Context): Boolean {
        val until = getCooldownUntil(ctx)
        return until > 0L && System.currentTimeMillis() >= until
    }
}
