package com.alfamaniya.ghestyar.feature.reminders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettingsScreen(
    preferences: ReminderPreferences,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit,
    onSettingsChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    var settings by remember { mutableStateOf(preferences.getSettings()) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showPermissionMessage by remember { mutableStateOf(false) }

    fun update(transform: (ReminderSettings) -> ReminderSettings) {
        settings = transform(settings)
        preferences.saveSettings(settings)
        onSettingsChanged()
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "مدیریت اعلان‌های سررسید و اقساط معوق",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall
        )

        ReminderSettingsCard("یادآور کلی", "فعال یا غیرفعال‌کردن تمام یادآوری‌های قسط‌یار") {
            ReminderSwitchRow("فعال‌سازی یادآورها", settings.enabled) { value ->
                if (!value) {
                    update { it.copy(enabled = false) }
                } else {
                    onRequestNotificationPermission { granted ->
                        if (granted) update { it.copy(enabled = true) }
                        else showPermissionMessage = true
                    }
                }
            }
        }

        ReminderSettingsCard(
            "یادآوری قبل از سررسید",
            "با انتخاب " + settings.daysBeforeDue.toPersianDigits() + " روز، از همین فاصله تا سررسید هر روز در ساعت انتخاب‌شده اعلان دریافت می‌کنی.",
            enabled = settings.enabled
        ) {
            ReminderDayPicker(
                title = "فاصله تا سررسید",
                selectedDay = settings.daysBeforeDue,
                suffix = "روز قبل از سررسید",
                enabled = settings.enabled,
                onDaySelected = { day -> update { it.copy(daysBeforeDue = day) } }
            )
            ReminderSwitchRow("یادآوری در روز سررسید", settings.onDueDate, settings.enabled) { value ->
                update { it.copy(onDueDate = value) }
            }
        }

        ReminderSettingsCard(
            "یادآوری اقساط معوق",
            "پس از سررسید، تا زمان پرداخت هر روز در ساعت انتخاب‌شده یادآوری می‌شود. با تعویق، اعلان همان قسط برای مدت انتخابی متوقف و سپس دوباره از سر گرفته می‌شود.",
            enabled = settings.enabled
        ) {
            ReminderSwitchRow("یادآوری روزانه اقساط معوق", settings.overdueEnabled, settings.enabled) { value ->
                update { it.copy(overdueEnabled = value) }
            }
            ReminderDayPicker(
                title = "مدت تعویق یادآوری",
                selectedDay = settings.snoozeDays,
                suffix = "روز توقف یادآوری",
                enabled = settings.enabled,
                onDaySelected = { day -> update { it.copy(snoozeDays = day) } }
            )
        }

        ReminderSettingsCard("زمان اعلان", "ساعت پیش‌فرض نمایش یادآوری‌ها", enabled = settings.enabled) {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable(enabled = settings.enabled) { showTimePicker = true },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = "انتخاب ساعت  ·  ${settings.reminderTime.toPersianDigits()}",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.large
        ) {
            Text(
                "یادآوری‌ها با اعلان محلی قسط‌یار زمان‌بندی می‌شوند. به‌دلیل محدودیت‌های مصرف باتری و اجرای پس‌زمینه در Android، زمان نمایش اعلان ممکن است کمی جابه‌جا شود.",
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showTimePicker) {
        val parts = settings.reminderTime.split(":")
        val initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = {
                Text(
                    "انتخاب ساعت یادآوری",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                TimePicker(
                    state = timeState,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    update {
                        it.copy(
                            reminderTime = "${timeState.hour.toString().padStart(2, '0')}:${timeState.minute.toString().padStart(2, '0')}"
                        )
                    }
                    showTimePicker = false
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("لغو") }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface
        )
    }

    if (showPermissionMessage) {
        AlertDialog(
            onDismissRequest = { showPermissionMessage = false },
            title = { Text("مجوز اعلان‌ها فعال نشد", textAlign = TextAlign.Center) },
            text = {
                Text(
                    "برای دریافت یادآوری‌های قسط‌یار، مجوز نمایش اعلان‌ها را از تنظیمات گوشی فعال کن.",
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                TextButton(onClick = { showPermissionMessage = false }) { Text("متوجه شدم") }
            }
        )
    }
}

@Composable
private fun ReminderDayPicker(
    title: String,
    selectedDay: Int,
    suffix: String,
    enabled: Boolean,
    onDaySelected: (Int) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { showPicker = true },
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                text = "${selectedDay.toPersianDigits()} $suffix  ▾",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = {
                Text(
                    "انتخاب تعداد روز",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..10).chunked(2).forEach { days ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            days.forEach { day ->
                                val selected = day == selectedDay
                                Surface(
                                    modifier = Modifier.weight(1f).clickable {
                                        onDaySelected(day)
                                        showPicker = false
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                ) {
                                    Text(
                                        text = "${day.toPersianDigits()} روز",
                                        modifier = Modifier.padding(vertical = 13.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("بستن") }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun Int.toPersianDigits(): String = toString().toPersianDigits()

private fun String.toPersianDigits(): String =
    map { digit ->
        if (digit in '0'..'9') ('۰'.code + (digit.code - '0'.code)).toChar() else digit
    }.joinToString("")

@Composable
private fun ReminderSettingsCard(
    title: String,
    description: String,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            content()
        }
    }
}

@Composable
private fun ReminderSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
        Text(title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
    }
}
