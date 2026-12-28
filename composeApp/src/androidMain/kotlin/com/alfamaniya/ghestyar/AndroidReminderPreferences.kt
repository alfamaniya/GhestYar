package com.alfamaniya.ghestyar

import android.content.Context
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderSettings

class AndroidReminderPreferences(context: Context) : ReminderPreferences {
    private val preferences = context.getSharedPreferences("ghestyar_reminders", Context.MODE_PRIVATE)

    override fun getSettings(): ReminderSettings = ReminderSettings(
        enabled = preferences.getBoolean("enabled", true),
        daysBefore3 = preferences.getBoolean("days_before_3", true),
        daysBefore1 = preferences.getBoolean("days_before_1", true),
        onDueDate = preferences.getBoolean("on_due_date", true),
        overdueEnabled = preferences.getBoolean("overdue_enabled", true),
        reminderTime = preferences.getString("reminder_time", "09:00") ?: "09:00",
        snoozeDays = preferences.getInt("snooze_days", 3),
        soundEnabled = preferences.getBoolean("sound_enabled", true),
        vibrationEnabled = preferences.getBoolean("vibration_enabled", true)
    )

    override fun saveSettings(settings: ReminderSettings) {
        preferences.edit()
            .putBoolean("enabled", settings.enabled)
            .putBoolean("days_before_3", settings.daysBefore3)
            .putBoolean("days_before_1", settings.daysBefore1)
            .putBoolean("on_due_date", settings.onDueDate)
            .putBoolean("overdue_enabled", settings.overdueEnabled)
            .putString("reminder_time", settings.reminderTime)
            .putInt("snooze_days", settings.snoozeDays)
            .putBoolean("sound_enabled", settings.soundEnabled)
            .putBoolean("vibration_enabled", settings.vibrationEnabled)
            .apply()
    }
}
