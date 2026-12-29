package com.alfamaniya.ghestyar.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.core.ui.LiquidGlassCard

@Composable
fun BackupScreen(
    state: DriveBackupUiState,
    onConnect: () -> Unit,
    onBackupNow: () -> Unit,
    onRestore: (String) -> Unit,
    onSetAutomatic: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConsent by remember { mutableStateOf(false) }
    var showAccountManager by remember { mutableStateOf(false) }
    var showRestoreConfirmation by remember { mutableStateOf(false) }
    var showDisconnectConfirmation by remember { mutableStateOf(false) }
    var showRecoveryCode by remember { mutableStateOf(false) }
    var recoveryCodeInput by remember { mutableStateOf("") }
    var showError by remember(state.error) { mutableStateOf(state.error != null) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "پشتیبان‌گیری و بازیابی",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (!state.connected) {
            LiquidGlassCard(Modifier.fillMaxWidth().heightIn(min = 190.dp), contentPadding = 0.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Google Drive متصل نیست", fontWeight = FontWeight.SemiBold)
                    Text(
                        "برای اتصال، حساب Google را انتخاب و دسترسی محدود قسط‌یار را تأیید کنید.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showConsent = true },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("اتصال به حساب Google") }
                }
            }
        } else {
            LiquidGlassCard(Modifier.fillMaxWidth().heightIn(min = 132.dp), contentPadding = 0.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "پشتیبان‌گیری خودکار",
                            fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            "پس از تغییر اطلاعات برنامه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    Switch(
                        checked = state.automaticEnabled,
                        onCheckedChange = onSetAutomatic,
                        enabled = !state.busy
                    )
                }
            }

            LiquidGlassCard(Modifier.fillMaxWidth().heightIn(min = 220.dp), contentPadding = 0.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "پشتیبان‌گیری و بازیابی",
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    val backupStatus = when {
                        state.busy -> "در حال انجام پشتیبان‌گیری…"
                        state.error != null -> "آخرین عملیات ناموفق بوده است"
                        state.lastBackupLabel != null -> "آخرین پشتیبان موفق: ${state.lastBackupLabel}"
                        else -> "هنوز نسخه پشتیبان موفقی ثبت نشده است"
                    }
                    Text(
                        backupStatus,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            state.error != null -> MaterialTheme.colorScheme.error
                            state.lastBackupLabel != null -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onBackupNow,
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("پشتیبان‌گیری") }
                        OutlinedButton(
                            onClick = { showRestoreConfirmation = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("بازیابی") }
                    }
                    if (state.busy) {
                        Text("در حال انجام عملیات…", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    if (state.error != null) {
                        TextButton(onClick = { showError = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("نمایش خطا", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (state.recoveryCode != null) {
                        TextButton(
                            onClick = { showRecoveryCode = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("مشاهده و کپی رمز بازیابی") }
                    }
                                    }
            }

            LiquidGlassCard(Modifier.fillMaxWidth().heightIn(min = 180.dp), contentPadding = 0.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "حساب Google متصل است",
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Text(
                        state.googleAccountName ?: "حساب متصل‌شده شناسایی نشد",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAccountManager = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("مدیریت حساب", maxLines = 1) }
                        OutlinedButton(
                            onClick = { showDisconnectConfirmation = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("قطع اتصال", maxLines = 1) }
                    }
                }
            }
        }
    }

    val error = state.error
    if (showError && error != null) {
        AlertDialog(
            onDismissRequest = { showError = false },
            title = { Text("پیام خطا") },
            text = {
                SelectionContainer(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text(error, style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
                }
            },
            confirmButton = {
                Button(onClick = { clipboard.setText(AnnotatedString(error)) }) { Text("کپی") }
            },
            dismissButton = {
                TextButton(onClick = { showError = false }) { Text("بستن") }
            }
        )
    }

    if (showAccountManager) {
        AlertDialog(
            onDismissRequest = { showAccountManager = false },
            title = { Text("حساب Google") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card {
                        Text(
                            "G",
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("حساب متصل‌شده", fontWeight = FontWeight.SemiBold)
                    Text(
                        state.googleAccountName ?: "حساب متصل‌شده شناسایی نشد",
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        softWrap = true
                    )
                    Text(
                        "برای انتخاب حساب دیگر، انتخابگر امن حساب‌های Google باز می‌شود.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAccountManager = false; onConnect() },
                    enabled = !state.busy
                ) { Text("انتخاب حساب دیگر") }
            },
            dismissButton = {
                TextButton(onClick = { showAccountManager = false }) { Text("بستن") }
            }
        )
    }

    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("فعال‌سازی پشتیبان‌گیری خودکار") },
            text = { Text("با تأیید شما، قسط‌یار به فضای اختصاصی خودش در Google Drive دسترسی می‌گیرد و پس از هر تغییر اطلاعات، نسخه پشتیبان را خودکار به‌روزرسانی می‌کند. این دسترسی شامل فایل‌های عادی Drive شما نیست.") },
            confirmButton = {
                Button(onClick = { showConsent = false; onConnect() }) { Text("تأیید و اتصال") }
            },
            dismissButton = {
                TextButton(onClick = { showConsent = false }) { Text("فعلاً نه") }
            }
        )
    }

    if (showRestoreConfirmation) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmation = false },
            title = { Text("بازیابی اطلاعات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بازیابی، اطلاعات فعلی اقساط روی این دستگاه را با اطلاعات نسخه پشتیبان جایگزین می‌کند.")
                    OutlinedTextField(
                        value = recoveryCodeInput,
                        onValueChange = { recoveryCodeInput = it.uppercase() },
                        label = { Text("رمز بازیابی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = recoveryCodeInput.trim()
                        if (code.isNotBlank()) {
                            showRestoreConfirmation = false
                            onRestore(code)
                        }
                    },
                    enabled = recoveryCodeInput.trim().isNotBlank()
                ) { Text("جایگزینی و بازیابی") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmation = false }) { Text("انصراف") }
            }
        )
    }

    if (showRecoveryCode) {
        val recoveryCode = state.recoveryCode
        if (recoveryCode != null) {
            AlertDialog(
                onDismissRequest = { showRecoveryCode = false },
                title = { Text("رمز بازیابی") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("این رمز را در جای امن نگه دارید. بدون آن بازیابی پشتیبان روی دستگاه جدید ممکن نیست.")
                        SelectionContainer {
                            Text(recoveryCode, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { clipboard.setText(AnnotatedString(recoveryCode)) }) { Text("کپی") }
                },
                dismissButton = {
                    TextButton(onClick = { showRecoveryCode = false }) { Text("بستن") }
                }
            )
        }
    }

    if (showDisconnectConfirmation) {
        AlertDialog(
            onDismissRequest = { showDisconnectConfirmation = false },
            title = { Text("قطع اتصال Google Drive") },
            text = { Text("پشتیبان‌گیری خودکار متوقف و دسترسی قسط‌یار به Google Drive لغو می‌شود. اطلاعات محلی برنامه حذف نخواهد شد.") },
            confirmButton = {
                Button(onClick = { showDisconnectConfirmation = false; onDisconnect() }) { Text("قطع اتصال") }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectConfirmation = false }) { Text("انصراف") }
            }
        )
    }
}
