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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderSettings

@Composable
fun ReminderSettingsScreen(
    preferences: ReminderPreferences,
    modifier: Modifier = Modifier
) {
    var settings by remember { mutableStateOf(preferences.getSettings()) }
    var timeInput by remember(settings.reminderTime) { mutableStateOf(settings.reminderTime) }

    fun update(transform: (ReminderSettings) -> ReminderSettings) {
        settings = transform(settings)
        preferences.saveSettings(settings)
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
                update { it.copy(enabled = value) }
            }
        }

        ReminderSettingsCard(
            "یادآوری قبل از سررسید",
            "مشخص کن چند روز پیش از تاریخ سررسید اعلان دریافت کنی."
        ) {
            ReminderDayPicker(
                title = "فاصله تا سررسید",
                selectedDay = settings.daysBeforeDue,
                suffix = "روز قبل از سررسید",
                onDaySelected = { day -> update { it.copy(daysBeforeDue = day) } }
            )
            ReminderSwitchRow("یادآوری در روز سررسید", settings.onDueDate) { value ->
                update { it.copy(onDueDate = value) }
            }
        }

        ReminderSettingsCard(
            "یادآوری اقساط معوق",
            "یادآوری روزانه تا زمان پرداخت؛ می‌توانی یادآوری هر قسط را موقتاً به تعویق بیندازی."
        ) {
            ReminderSwitchRow("یادآوری روزانه اقساط معوق", settings.overdueEnabled) { value ->
                update { it.copy(overdueEnabled = value) }
            }
            ReminderDayPicker(
                title = "مدت تعویق یادآوری",
                selectedDay = settings.snoozeDays,
                suffix = "روز توقف یادآوری",
                onDaySelected = { day -> update { it.copy(snoozeDays = day) } }
            )
        }

        ReminderSettingsCard("زمان اعلان", "ساعت پیش‌فرض نمایش یادآوری‌ها") {
            OutlinedTextField(
                value = timeInput,
                onValueChange = { value ->
                    timeInput = value
                    if (value.matches(Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$"))) {
                        val normalized = if (value.length == 4) "0$value" else value
                        update { it.copy(reminderTime = normalized) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("ساعت (مثلاً ۰۹:۰۰)") },
                supportingText = {
                    Text("قالب ساعت ۲۴ ساعته؛ مقدار معتبر پس از ویرایش ذخیره می‌شود.")
                }
            )
        }

        ReminderSettingsCard("صدای اعلان و لرزش", "نحوه اطلاع‌رسانی روی گوشی") {
            ReminderSwitchRow("پخش صدای اعلان", settings.soundEnabled) { value ->
                update { it.copy(soundEnabled = value) }
            }
            ReminderSwitchRow("لرزش گوشی", settings.vibrationEnabled) { value ->
                update { it.copy(vibrationEnabled = value) }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.large
        ) {
            Text(
                "تنظیمات این صفحه روی گوشی ذخیره می‌شوند. موتور ارسال اعلان‌های محلی هنوز جداگانه باید پیاده‌سازی و آزمایش شود؛ بنابراین فعلاً تغییر این گزینه‌ها به‌تنهایی اعلان واقعی زمان‌بندی نمی‌کند.",
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ReminderDayPicker(
    title: String,
    selectedDay: Int,
    suffix: String,
    onDaySelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { expanded = true },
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
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                (1..10).forEach { day ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${day.toPersianDigits()} روز",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        },
                        onClick = {
                            onDaySelected(day)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun Int.toPersianDigits(): String =
    toString().map { digit ->
        if (digit in '0'..'9') ('۰'.code + (digit.code - '0'.code)).toChar() else digit
    }.joinToString("")

@Composable
private fun ReminderSettingsCard(
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
    }
}
