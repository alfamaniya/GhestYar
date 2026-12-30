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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard

private const val TELEGRAM_CHANNEL_URL = "https://t.me/GhestYarApp"
private const val EITAA_CHANNEL_URL = "https://eitaa.com/GhestYarApp"
private const val BALE_CHANNEL_URL = "https://ble.ir/GhestYarApp"

@Composable
fun ContactDeveloperScreen(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("✉", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text(
            "ارتباط با توسعه‌دهنده",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            "پیشنهاد، انتقاد یا مشکلی داری؟ خوشحال می‌شوم ازت بشنوم.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("کانال‌های رسمی قسط‌یار", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(
                    "برای دنبال‌کردن اخبار، اطلاعیه‌ها و دریافت آخرین نسخه‌های قسط‌یار، ما را در شبکه‌های اجتماعی دنبال کن.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                ChannelAction("تلگرام", onClick = { uriHandler.openUri(TELEGRAM_CHANNEL_URL) }, primary = true)
                ChannelAction("ایتا", onClick = { uriHandler.openUri(EITAA_CHANNEL_URL) })
                ChannelAction("بله", onClick = { uriHandler.openUri(BALE_CHANNEL_URL) })
            }
        }

        Text(
            "توسعه‌دهنده قسط‌یار\nعلیرضا ممقانیان",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            "قسط‌یار؛ مدیریت آسان اقساط",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ChannelActionRow(first: String, second: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChannelAction(first, onClick = {}, modifier = Modifier.weight(1f))
        ChannelAction(second, onClick = {}, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ChannelAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    if (primary) {
        Button(onClick = onClick, modifier = modifier.fillMaxWidth()) {
            Text(label, textAlign = TextAlign.Center)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
            Text(label, textAlign = TextAlign.Center)
        }
    }
}
