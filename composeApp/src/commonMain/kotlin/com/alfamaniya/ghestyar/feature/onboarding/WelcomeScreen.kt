package com.alfamaniya.ghestyar.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard

@Composable
fun WelcomeScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.background)
            )
        ).padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("💳", fontSize = 28.sp)
            Text("به قسط‌یار خوش آمدید!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
            Text("مدیریت آسان اقساط، با خیال آسوده", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
            Text("اقساط را ثبت کنید، سررسیدها را دنبال کنید و از وضعیت پرداخت‌ها باخبر باشید.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)

            WelcomeInfoCard("📱", "اطلاعات شما روی گوشی ذخیره می‌شوند", "اطلاعات اقساط در پایگاه داده داخلی همین دستگاه نگهداری می‌شوند؛ برای ثبت و مدیریت آن‌ها به اینترنت نیاز ندارید.")
            WelcomeInfoCard("☁️", "پشتیبان‌گیری Google Drive اختیاری است", "در صورت تمایل، حساب گوگل را متصل کنید تا نسخه پشتیبان در فضای اختصاصی قسط‌یار ذخیره شود. پشتیبان‌گیری خودکار با تغییر اطلاعات و دسترسی به شبکه انجام می‌شود.")
            WelcomeInfoCard("🛡️", "اتصال به Google Drive اجباری نیست", "هر زمان خواستید از بخش پشتیبان‌گیری و بازیابی اقدام کنید. قطع اتصال، اطلاعات محلی گوشی را حذف نمی‌کند.")

            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("نکته امنیتی نسخه پشتیبان", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                    Text("فایل پشتیبان در فضای اختصاصی برنامه و با HTTPS منتقل می‌شود؛ اما در نسخه فعلی، قسط‌یار رمزنگاری سرتاسری اختصاصی انجام نمی‌دهد.", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text("شروع استفاده از قسط‌یار", fontWeight = FontWeight.SemiBold)
            }
            Text("می‌توانید بعداً درباره پشتیبان‌گیری تصمیم بگیرید.", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(1.dp))
            Text("توسعه‌دهنده: علیرضا ممقانیان", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("با همکاری هوش مصنوعی", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WelcomeInfoCard(icon: String, title: String, description: String) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(icon, fontSize = 22.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start, color = MaterialTheme.colorScheme.onSurface)
                Text(description, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
