package com.alfamaniya.ghestyar.ui.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.format.toPersianDigits

@Composable
fun AboutScreen(appVersion: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        AboutBrandCard()
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("اطلاعات برنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            AboutInfoItem(icon = "📱", title = "نسخه برنامه", value = toPersianDigits(appVersion))
            AboutInfoItem(icon = "👨‍💻", title = "توسعه‌دهنده", value = "علیرضا ممقانیان")
            AboutInfoItem(
                icon = "🧾",
                title = "کاربرد قسط‌یار",
                value = "مدیریت مجموعه‌های اقساط، پیگیری پرداخت‌ها و یادآوری سررسیدها"
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "ساخته‌شده برای مدیریت ساده‌تر اقساط",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
