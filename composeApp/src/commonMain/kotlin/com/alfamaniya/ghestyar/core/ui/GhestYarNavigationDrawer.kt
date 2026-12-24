package com.alfamaniya.ghestyar.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Drawer content is isolated from the app's navigation state. */
@Composable
fun GhestYarNavigationDrawerContent(onReportsClick: () -> Unit) {
    ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("منوی برنامه", modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        NavigationDrawerItem(label = { Text("گزارش‌ها") }, selected = false,
            onClick = onReportsClick, modifier = Modifier.padding(horizontal = 12.dp))
    }
}
