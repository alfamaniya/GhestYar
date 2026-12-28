package com.alfamaniya.ghestyar

import android.content.Context
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderSettings

class AndroidReminderPreferences(context: Context) : ReminderPreferences {
    private val preferences = context.getSharedPreferences("ghestyar_reminders", Context.MODE_PRIVATE)

    override fun getSettings(): ReminderSettings {
        val legacyDaysBefore = when {
            preferences.getBoolean("days_before_1", false) -> 1
            preferences.getBoolean("days_before_3", true) -> 3
            else -> 3
        }
        return ReminderSettings(
            enabled = preferences.getBoolean("enabled", true),
            daysBeforeDue = preferences.getInt("days_before_due", legacyDaysBefore).coerceIn(1, 10),
            onDueDate = preferences.getBoolean("on_due_date", true),
            overdueEnabled = preferences.getBoolean("overdue_enabled", true),
            reminderTime = preferences.getString("reminder_time", "09:00") ?: "09:00",
            snoozeDays = preferences.getInt("snooze_days", 3).coerceIn(1, 10),
            soundEnabled = preferences.getBoolean("sound_enabled", true),
            vibrationEnabled = preferences.getBoolean("vibration_enabled", true)
        )
    }

    override fun saveSettings(settings: ReminderSettings) {
        preferences.edit()
            .putBoolean("enabled", settings.enabled)
            .putInt("days_before_due", settings.daysBeforeDue.coerceIn(1, 10))
            .putBoolean("on_due_date", settings.onDueDate)
            .putBoolean("overdue_enabled", settings.overdueEnabled)
            .putString("reminder_time", settings.reminderTime)
            .putInt("snooze_days", settings.snoozeDays.coerceIn(1, 10))
            .putBoolean("sound_enabled", settings.soundEnabled)
            .putBoolean("vibration_enabled", settings.vibrationEnabled)
            .apply()
    }
}
