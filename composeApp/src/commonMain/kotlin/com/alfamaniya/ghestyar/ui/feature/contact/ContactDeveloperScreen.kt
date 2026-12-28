package com.alfamaniya.ghestyar.ui.feature.contact

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Contact destinations stay disabled until verified usernames, channel links and email are supplied. */
@Composable
fun ContactDeveloperScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("✉", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text("ارتباط با توسعه‌دهنده", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("پیشنهاد، انتقاد یا مشکلی داری؟ خوشحال می‌شوم ازت بشنوم.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

        Card(modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("راه‌های ارتباطی", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                ContactActionRow("تلگرام", "واتساپ")
                ContactActionRow("بله", "ایتا")
                ContactAction("ایمیل")
                Text("دکمه‌های ارتباطی پس از ثبت شناسه‌ها و نشانی ایمیل فعال می‌شوند.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center)
            }
        }

        Card(modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("دریافت آخرین نسخه قسط‌یار", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("برای دریافت نسخه‌های جدید و اطلاع از به‌روزرسانی‌ها، کانال‌های رسمی قسط‌یار را دنبال کن.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                ContactAction("دانلود نسخه جدید از تلگرام", primary = true)
                ContactAction("دانلود نسخه جدید از بله", primary = true)
                Text("پیوند کانال‌ها پس از دریافت لینک رسمی فعال می‌شوند.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center)
            }
        }

        Text("توسعه‌دهنده قسط‌یار\nعلی‌رضا ممقانیان", style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ContactActionRow(first: String, second: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ContactAction(first, modifier = Modifier.weight(1f))
        ContactAction(second, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ContactAction(label: String, modifier: Modifier = Modifier, primary: Boolean = false) {
    if (primary) {
        Button(onClick = {}, enabled = false, modifier = modifier.fillMaxWidth()) {
            Text(label, textAlign = TextAlign.Center)
        }
    } else {
        OutlinedButton(onClick = {}, enabled = false, modifier = modifier.fillMaxWidth()) {
            Text(label, textAlign = TextAlign.Center)
        }
    }
}
