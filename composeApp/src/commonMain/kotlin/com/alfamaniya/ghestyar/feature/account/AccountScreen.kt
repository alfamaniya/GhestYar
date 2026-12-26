package com.alfamaniya.ghestyar.feature.account

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun AccountScreen(
    onGoogleSignIn: () -> Unit,
    onContinueLocally: () -> Unit,
    onSignOut: () -> Unit,
    isGoogleAccountActive: Boolean,
    googleAccountName: String?,
    googleAccountEmail: String?,
    modifier: Modifier = Modifier
) {
    var showSignOutConfirmation by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    if (showSignOutConfirmation) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmation = false },
            title = { Text("خروج از حساب گوگل") },
            text = {
                Text(
                    "با تأیید، از حساب گوگل در قسط‌یار خارج می‌شوی؛ حساب گوگل از گوشی حذف نمی‌شود. برنامه در حالت محلی قابل استفاده می‌ماند، اطلاعات اقساط پاک نمی‌شوند و دسترسی Google Drive نیز جداگانه مدیریت می‌شود."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirmation = false
                        onSignOut()
                    }
                ) {
                    Text("خروج از حساب", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmation = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.primary.copy(alpha = 0.08f), colors.background, colors.background)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isGoogleAccountActive) {
            SignedInAccountContent(
                name = googleAccountName,
                email = googleAccountEmail,
                onSignOut = { showSignOutConfirmation = true }
            )
        } else {
            SignInContent(
                onGoogleSignIn = onGoogleSignIn,
                onContinueLocally = onContinueLocally
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "قسط‌یار • مدیریت ساده‌تر تعهدات مالی",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SignInContent(
    onGoogleSignIn: () -> Unit,
    onContinueLocally: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    BrandMark()
    Spacer(Modifier.height(22.dp))
    Text(
        "مدیریت اقساط،\nبا خیال آسوده",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = colors.onBackground
    )
    Spacer(Modifier.height(10.dp))
    Text(
        "سررسیدها و پرداخت‌هایت را منظم نگه دار و هیچ قسطی را از یاد نبر.",
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(28.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(22.dp)) {
            Text("ورود و اتصال حساب", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text(
                "با حساب گوگل وارد شو تا هویت حساب کاربری‌ات در قسط‌یار ثبت شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onGoogleSignIn,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("ادامه با حساب Google", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onContinueLocally,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f))
            ) {
                Text("استفاده بدون حساب گوگل")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "برای استفاده محلی نیازی به ورود یا اتصال اینترنت نیست.",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Spacer(Modifier.height(18.dp))
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BenefitRow("✓", "مدیریت یکپارچه اقساط", "اطلاعات و وضعیت پرداخت‌ها را در یک محل دنبال کن.")
        BenefitRow("◷", "یادآوری سررسیدها", "برای پرداخت‌های پیش‌رو آماده بمان.")
        BenefitRow("☁", "پشتیبان‌گیری با Google Drive", "اتصال و اجازه پشتیبان‌گیری جداگانه و با تأیید خودت انجام می‌شود.")
    }
}

@Composable
private fun SignedInAccountContent(
    name: String?,
    email: String?,
    onSignOut: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val displayName = name?.takeIf { it.isNotBlank() } ?: "کاربر قسط‌یار"
    val initial = displayName.firstOrNull()?.toString() ?: "ق"

    Text(
        "حساب کاربری",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = colors.onBackground
    )
    Spacer(Modifier.height(8.dp))
    Text(
        "اطلاعات و وضعیت اتصال حساب خود را مدیریت کن.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(24.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        Brush.linearGradient(listOf(colors.primary, colors.secondary)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initial,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                email?.takeIf { it.isNotBlank() } ?: "نشانی ایمیل در دسترس نیست",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("●", color = colors.primary, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.size(7.dp))
                    Text(
                        "حساب گوگل متصل است",
                        color = colors.onPrimaryContainer,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("وضعیت حساب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            InfoRow("روش ورود", "حساب Google")
            Spacer(Modifier.height(12.dp))
            InfoRow("وضعیت برنامه", "فعال")
            Spacer(Modifier.height(12.dp))
            InfoRow("ذخیره اطلاعات اقساط", "روی همین دستگاه")
        }
    }

    Spacer(Modifier.height(18.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Text(
            "خروج از حساب گوگل، اطلاعات اقساط ذخیره‌شده روی گوشی را پاک نمی‌کند. مجوز Google Drive نیز مستقل از ورود به حساب برنامه است.",
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Start
        )
    }

    Spacer(Modifier.height(24.dp))
    OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.65f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
    ) {
        Text("خروج از حساب در قسط‌یار", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BrandMark() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(92.dp)
            .background(
                Brush.linearGradient(listOf(colors.primary, colors.secondary)),
                RoundedCornerShape(30.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "ق",
            style = MaterialTheme.typography.displayMedium,
            color = colors.onPrimary,
            fontWeight = FontWeight.Bold
        )
    }
    Spacer(Modifier.height(12.dp))
    Text("قسط‌یار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text("همراه مطمئن مدیریت اقساط", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
}

@Composable
private fun BenefitRow(
    symbol: String,
    title: String,
    description: String
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(symbol, color = colors.primary, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
    }
}
