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

@Composable
fun BackupScreen(
    state: DriveBackupUiState,
    onConnect: () -> Unit,
    onBackupNow: () -> Unit,
    onRestore: () -> Unit,
    onSetAutomatic: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConsent by remember { mutableStateOf(false) }
    var showAccountManager by remember { mutableStateOf(false) }
    var showRestoreConfirmation by remember { mutableStateOf(false) }
    var showDisconnectConfirmation by remember { mutableStateOf(false) }
    var showError by remember(state.error) { mutableStateOf(state.error != null) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("پشتیبان‌گیری و بازیابی", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("نسخه پشتیبان اطلاعات قسط‌یار در فضای اختصاصی برنامه در Google Drive نگهداری می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (state.connected) "اتصال Google Drive برقرار است" else "Google Drive متصل نیست",
                    fontWeight = FontWeight.Bold)
                Text(
                    if (state.connected) "قسط‌یار مجوز دسترسی به فضای اختصاصی پشتیبان خود را دارد."
                    else "برای اتصال، حساب Google را انتخاب و دسترسی محدود قسط‌یار را تأیید کنید.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.connected) {
                    OutlinedButton(
                        onClick = { showAccountManager = true },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("مدیریت حساب Google") }
                }
                if (!state.connected) {
                    Button(onClick = { showConsent = true }, enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth()) {
                        Text("اتصال و فعال‌سازی پشتیبان‌گیری")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("پشتیبان‌گیری خودکار", fontWeight = FontWeight.SemiBold)
                            Text("فقط پس از تغییر اطلاعات برنامه",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.automaticEnabled,
                            onCheckedChange = onSetAutomatic,
                            enabled = !state.busy
                        )
                    }
                    OutlinedButton(onClick = { showDisconnectConfirmation = true },
                        enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                        Text("قطع اتصال حساب Google")
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("وضعیت نسخه پشتیبان", fontWeight = FontWeight.Bold)
                Text(
                    state.lastBackupLabel?.let { "آخرین پشتیبان موفق: $it" }
                        ?: "هنوز نسخه پشتیبان موفقی ثبت نشده است.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onBackupNow, enabled = state.connected && !state.busy,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("پشتیبان‌گیری اکنون")
                }
                OutlinedButton(onClick = { showRestoreConfirmation = true },
                    enabled = state.connected && !state.busy,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("بازیابی نسخه پشتیبان")
                }
                if (state.busy) Text("در حال انجام عملیات…", color = MaterialTheme.colorScheme.primary)
                if (state.error != null) {
                    TextButton(onClick = { showError = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("نمایش خطا", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Text(
            "اطلاعات اصلی همیشه روی دستگاه ذخیره می‌شوند. اتصال اینترنت فقط برای پشتیبان‌گیری و بازیابی لازم است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            text = { Text("بازیابی، اطلاعات فعلی اقساط روی این دستگاه را با اطلاعات نسخه پشتیبان جایگزین می‌کند. پیش از ادامه مطمئن شوید که نسخه پشتیبان موردنظر درست است.") },
            confirmButton = {
                Button(onClick = { showRestoreConfirmation = false; onRestore() }) { Text("جایگزینی و بازیابی") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmation = false }) { Text("انصراف") }
            }
        )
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
