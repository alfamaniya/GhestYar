package com.alfamaniya.ghestyar.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Drawer content is isolated from the app's navigation state. */
@Composable
fun GhestYarNavigationDrawerContent(
    onBackupClick: () -> Unit,
    onReminderSettingsClick: () -> Unit,
    onArchivedInstallmentsClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onAboutClick: () -> Unit,
    onReportsClick: () -> Unit,
    onContactClick: () -> Unit
) {
    ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
        Spacer(Modifier.height(28.dp))
        Text(
            "منوی برنامه",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        NavigationDrawerItem(
            icon = { Text("☁") },
            label = { Text("پشتیبان‌گیری و بازیابی") },
            selected = false,
            onClick = onBackupClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("🔔") },
            label = { Text("یادآوری‌ها و اعلان‌ها") },
            selected = false,
            onClick = onReminderSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("📦") },
            label = { Text("اقساط بایگانی‌شده") },
            selected = false,
            onClick = onArchivedInstallmentsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("🎨") },
            label = { Text("ظاهر و شخصی‌سازی") },
            selected = false,
            onClick = onAppearanceClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("🌐") },
            label = { Text("زبان و واحد پول") },
            selected = false,
            enabled = false,
            onClick = {},
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("🗂️") },
            label = { Text("مدیریت اطلاعات") },
            selected = false,
            enabled = false,
            onClick = {},
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

        NavigationDrawerItem(
            icon = { Text("▤") },
            label = { Text("گزارش‌ها") },
            selected = false,
            onClick = onReportsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("✉", style = MaterialTheme.typography.titleMedium) },
            label = { Text("ارتباط با توسعه‌دهنده") },
            selected = false,
            onClick = onContactClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("ⓘ", style = MaterialTheme.typography.titleMedium) },
            label = { Text("درباره برنامه") },
            selected = false,
            onClick = onAboutClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}
