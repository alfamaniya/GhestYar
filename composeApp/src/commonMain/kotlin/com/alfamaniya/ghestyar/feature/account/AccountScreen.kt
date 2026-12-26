package com.alfamaniya.ghestyar.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard

@Composable
fun AccountScreen(
    onGoogleSignIn: () -> Unit,
    onContinueLocally: () -> Unit,
    googleAccountName: String?,
    googleAccountEmail: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("👤", style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(18.dp))
        Text(
            if (!googleAccountEmail.isNullOrBlank()) "حساب گوگل متصل است" else "به قسط‌یار خوش آمدید",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        if (!googleAccountEmail.isNullOrBlank()) {
            Text(
                googleAccountName?.takeIf { it.isNotBlank() } ?: "کاربر گوگل",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                googleAccountEmail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "ورود شما با موفقیت انجام شده و این حساب برای قسط‌یار فعال است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                "روش استفاده از برنامه را انتخاب کنید.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("ورود با حساب گوگل", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "برای اتصال حساب و استفاده از قابلیت‌های ابری و همگام‌سازی.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = onGoogleSignIn, modifier = Modifier.fillMaxWidth()) {
                    Text("ادامه با گوگل")
                }
            }
            Spacer(Modifier.height(14.dp))
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("استفاده بدون حساب گوگل", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "اطلاعات فقط روی همین گوشی و در پایگاه داده محلی ذخیره می‌شوند. برای استفاده روزمره نیازی به اینترنت ندارید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onContinueLocally, modifier = Modifier.fillMaxWidth()) {
                    Text("ادامه بدون گوگل")
                }
            }
        }
    }
}
