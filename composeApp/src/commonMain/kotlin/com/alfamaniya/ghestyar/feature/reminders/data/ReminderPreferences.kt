package com.alfamaniya.ghestyar.feature.reminders.data

data class ReminderSettings(
    val enabled: Boolean = true,
    val daysBefore3: Boolean = true,
    val daysBefore1: Boolean = true,
    val onDueDate: Boolean = true,
    val overdueEnabled: Boolean = true,
    val reminderTime: String = "09:00",
    val snoozeDays: Int = 3,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)

interface ReminderPreferences {
    fun getSettings(): ReminderSettings
    fun saveSettings(settings: ReminderSettings)
}
