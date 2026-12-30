package com.alfamaniya.ghestyar.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.ui.navigation.AppScreen

/** Drawer content is isolated from the app's navigation state. */
@Composable
fun GhestYarNavigationDrawerContent(
    currentScreen: AppScreen,
    onBackupClick: () -> Unit,
    onReminderSettingsClick: () -> Unit,
    onArchivedInstallmentsClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onAboutClick: () -> Unit,
    onReportsClick: () -> Unit,
    onContactClick: () -> Unit,
    onHelpClick: () -> Unit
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
            selected = currentScreen == AppScreen.BACKUP,
            colors = drawerItemColors(),
            onClick = onBackupClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("🔔") },
            label = { Text("یادآوری‌ها و اعلان‌ها") },
            selected = currentScreen == AppScreen.REMINDER_SETTINGS,
            colors = drawerItemColors(),
            onClick = onReminderSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("📦") },
            label = { Text("اقساط بایگانی‌شده") },
            selected = currentScreen == AppScreen.ARCHIVED_INSTALLMENTS,
            colors = drawerItemColors(),
            onClick = onArchivedInstallmentsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("🎨") },
            label = { Text("ظاهر و شخصی‌سازی") },
            selected = currentScreen == AppScreen.COLOR_SETTINGS,
            colors = drawerItemColors(),
            onClick = onAppearanceClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        DisabledDrawerItem(icon = "🌐", label = "زبان و واحد پول")
        DisabledDrawerItem(icon = "🗂️", label = "مدیریت اطلاعات")

        HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

        NavigationDrawerItem(
            icon = { Text("▤") },
            label = { Text("گزارش‌ها") },
            selected = false,
            onClick = onReportsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("❔", style = MaterialTheme.typography.titleMedium) },
            label = { Text("راهنما") },
            selected = currentScreen == AppScreen.HELP,
            colors = drawerItemColors(),
            onClick = onHelpClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("✉", style = MaterialTheme.typography.titleMedium) },
            label = { Text("ارتباط با توسعه‌دهنده") },
            selected = currentScreen == AppScreen.CONTACT,
            colors = drawerItemColors(),
            onClick = onContactClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Text("ⓘ", style = MaterialTheme.typography.titleMedium) },
            label = { Text("درباره برنامه") },
            selected = currentScreen == AppScreen.ABOUT,
            colors = drawerItemColors(),
            onClick = onAboutClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun drawerItemColors() = NavigationDrawerItemDefaults.colors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.onPrimary,
    selectedIconColor = MaterialTheme.colorScheme.onPrimary
)

@Composable
private fun DisabledDrawerItem(
    icon: String,
    label: String
) {
    val disabledColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, color = disabledColor)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = disabledColor,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
