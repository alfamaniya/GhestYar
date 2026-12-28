package com.alfamaniya.ghestyar.feature.settings.color

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.theme.AppColors
import com.alfamaniya.ghestyar.core.theme.AppColorPalette

@Composable
fun ColorSettingsScreen(
    currentColorHex: String,
    onApplyColor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialColor = AppColors.parseHex(currentColorHex) ?: AppColors.defaultPrimary
    var selectedHex by remember(currentColorHex) { mutableStateOf(currentColorHex) }
    val selectedColor = AppColors.parseHex(selectedHex) ?: AppColors.defaultPrimary
    var red by remember(currentColorHex) { mutableFloatStateOf(initialColor.red) }
    var green by remember(currentColorHex) { mutableFloatStateOf(initialColor.green) }
    var blue by remember(currentColorHex) { mutableFloatStateOf(initialColor.blue) }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Text("رنگ‌های آماده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppColorPalette.presets.chunked(3).forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowPresets.forEach { preset ->
                        val color = AppColors.parseHex(preset.hex) ?: AppColors.defaultPrimary
                        Card(
                            modifier = Modifier.weight(1f).clickable {
                                selectedHex = preset.hex
                                red = color.red
                                green = color.green
                                blue = color.blue
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = if (selectedHex.equals(preset.hex, true))
                                androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Spacer(
                                    Modifier.fillMaxWidth().height(35.dp)
                                        .background(color, RoundedCornerShape(10.dp))
                                )
                                Text(preset.name, style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    repeat(3 - rowPresets.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Text("ساخت رنگ دلخواه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ColorChannelSlider("قرمز", red) {
                    red = it
                    selectedHex = AppColors.toHex(Color(it, green, blue))
                }
                ColorChannelSlider("سبز", green) {
                    green = it
                    selectedHex = AppColors.toHex(Color(red, it, blue))
                }
                ColorChannelSlider("آبی", blue) {
                    blue = it
                    selectedHex = AppColors.toHex(Color(red, green, it))
                }
                OutlinedTextField(
                    value = selectedHex,
                    onValueChange = { input ->
                        val normalized = if (input.startsWith("#")) input else "#$input"
                        if (normalized.length <= 7) {
                            selectedHex = normalized.uppercase()
                            AppColors.parseHex(selectedHex)?.let {
                                red = it.red
                                green = it.green
                                blue = it.blue
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("کد رنگ HEX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("پیش‌نمایش رنگ انتخابی", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().background(
                        selectedColor, RoundedCornerShape(16.dp)
                    ).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("قسط‌یار", color = AppColors.scheme(selectedColor).onPrimary, fontWeight = FontWeight.Bold)
                    Text("دکمه نمونه", color = AppColors.scheme(selectedColor).onPrimaryContainer,
                        modifier = Modifier.background(Color.White, RoundedCornerShape(10.dp)).padding(9.dp))
                }
                Text(selectedHex, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        }
        Button(
            onClick = { if (AppColors.parseHex(selectedHex) != null) onApplyColor(selectedHex.uppercase()) },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            enabled = AppColors.parseHex(selectedHex) != null,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("اعمال رنگ در کل برنامه", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ColorChannelSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text((value * 255f).toInt().toString(), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = 0f..1f)
    }
}
