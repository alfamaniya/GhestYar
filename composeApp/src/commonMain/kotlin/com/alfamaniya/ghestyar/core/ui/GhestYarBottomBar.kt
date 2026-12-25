package com.alfamaniya.ghestyar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GhestYarBottomBar(
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.horizontalGradient(listOf(
                colors.surface.copy(alpha = 0.96f),
                colors.primaryContainer.copy(alpha = 0.88f),
                colors.surface.copy(alpha = 0.96f)
            )))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(30.dp))
            .padding(horizontal = 5.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomItem("⌂", "خانه", Modifier.weight(1f), onHome)
        BottomItem("▦", "تقویم", Modifier.weight(1f))
        Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
            FilledIconButton(
                onClick = onAdd,
                modifier = Modifier.size(58.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.primary, contentColor = colors.onPrimary
                )
            ) { Text("+", fontSize = 38.sp, fontWeight = FontWeight.Light) }
            Text("افزودن اقساط", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                color = colors.onSurface, maxLines = 1)
        }
        BottomItem("☁", "پشتیبان", Modifier.weight(1f))
        BottomItem("⚙", "تنظیمات", Modifier.weight(1f), onSettings)
    }
}

@Composable
private fun BottomItem(icon: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val color = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 23.sp, color = color, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 10.sp, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
