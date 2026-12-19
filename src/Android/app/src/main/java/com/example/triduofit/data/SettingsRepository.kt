package com.example.triduofit.data

import android.content.Context
import android.content.SharedPreferences

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("triduofit_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TECHNO_ENABLED = "techno_enabled"
        private const val KEY_TECHNO_BPM = "techno_bpm"
        private const val KEY_USER_STREAK = "user_streak"
        private const val KEY_USER_XP = "user_xp"
        private const val KEY_DAILY_REMINDER_ENABLED = "daily_reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
    }

    fun isDailyReminderEnabled(): Boolean {
        return prefs.getBoolean(KEY_DAILY_REMINDER_ENABLED, true)
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DAILY_REMINDER_ENABLED, enabled).apply()
    }

    fun getReminderHour(): Int {
        return prefs.getInt(KEY_REMINDER_HOUR, 9)
    }

    fun setReminderHour(hour: Int) {
        prefs.edit().putInt(KEY_REMINDER_HOUR, hour).apply()
    }

    fun getReminderMinute(): Int {
        return prefs.getInt(KEY_REMINDER_MINUTE, 0)
    }

    fun setReminderMinute(minute: Int) {
        prefs.edit().putInt(KEY_REMINDER_MINUTE, minute).apply()
    }

    fun isTechnoEnabled(): Boolean {
        return prefs.getBoolean(KEY_TECHNO_ENABLED, true)
    }

    fun setTechnoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TECHNO_ENABLED, enabled).apply()
    }

    fun getTechnoBpm(): Int {
        return prefs.getInt(KEY_TECHNO_BPM, 135)
    }

    fun setTechnoBpm(bpm: Int) {
        prefs.edit().putInt(KEY_TECHNO_BPM, bpm).apply()
    }

    fun getUserStreak(): Int {
        return prefs.getInt(KEY_USER_STREAK, 0)
    }

    fun incrementStreak() {
        val today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Paris"))
        val previous = prefs.getString("last_completed_date", null)?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
        if (previous == today) return
        val current = if (previous == today.minusDays(1)) getUserStreak() + 1 else 1
        prefs.edit().putInt(KEY_USER_STREAK, current).putString("last_completed_date", today.toString()).apply()
    }

    fun getUserXp(): Int {
        return prefs.getInt(KEY_USER_XP, 0)
    }

    fun addXp(amount: Int) {
        val current = getUserXp()
        prefs.edit().putInt(KEY_USER_XP, current + amount).apply()
    }
}
