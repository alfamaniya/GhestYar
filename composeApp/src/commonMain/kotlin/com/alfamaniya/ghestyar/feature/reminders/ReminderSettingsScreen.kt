package com.alfamaniya.ghestyar.feature.reminders

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
        Text("مدیریت اعلان‌های سررسید و اقساط معوق", color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)

        ReminderSettingsCard("یادآور کلی", "فعال یا غیرفعال‌کردن تمام یادآوری‌های قسط‌یار") {
            ReminderSwitchRow("فعال‌سازی یادآورها", settings.enabled) { value -> update { it.copy(enabled = value) } }
        }

        ReminderSettingsCard("یادآوری قبل از سررسید", "زمان‌هایی که پیش از موعد پرداخت اعلان دریافت می‌کنی") {
            ReminderSwitchRow("۳ روز قبل از سررسید", settings.daysBefore3) { value -> update { it.copy(daysBefore3 = value) } }
            ReminderSwitchRow("۱ روز قبل از سررسید", settings.daysBefore1) { value -> update { it.copy(daysBefore1 = value) } }
            ReminderSwitchRow("روز سررسید", settings.onDueDate) { value -> update { it.copy(onDueDate = value) } }
        }

        ReminderSettingsCard("یادآوری اقساط معوق", "یادآوری روزانه تا زمان پرداخت یا خاموش‌کردن یادآور همان قسط") {
            ReminderSwitchRow("یادآوری روزانه اقساط معوق", settings.overdueEnabled) { value ->
                update { it.copy(overdueEnabled = value) }
            }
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
                supportingText = { Text("قالب ساعت ۲۴ ساعته؛ مقدار معتبر پس از ویرایش ذخیره می‌شود.") }
            )
        }

        ReminderSettingsCard("تمدید یادآور", "با تمدید، اعلان همان قسط موقتاً متوقف می‌شود؛ تاریخ سررسید تغییر نمی‌کند.") {
            listOf(1, 3, 7).forEach { days ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = settings.snoozeDays == days, onClick = { update { it.copy(snoozeDays = days) } })
                    Text("$days روز", modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
        }

        ReminderSettingsCard("صدای اعلان و لرزش", "نحوه اطلاع‌رسانی روی گوشی") {
            ReminderSwitchRow("پخش صدای اعلان", settings.soundEnabled) { value -> update { it.copy(soundEnabled = value) } }
            ReminderSwitchRow("لرزش گوشی", settings.vibrationEnabled) { value -> update { it.copy(vibrationEnabled = value) } }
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
