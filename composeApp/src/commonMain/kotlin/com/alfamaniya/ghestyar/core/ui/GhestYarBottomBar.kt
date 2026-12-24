package com.alfamaniya.ghestyar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Five-slot navigation: the primary add action is always centered.
 * In RTL, Home and Calendar appear to its right; Backup and Settings to its left.
 */
@Composable
fun GhestYarBottomBar(onHome: () -> Unit, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xDDEAF5FF), Color(0xE2DDE7FF), Color(0xDDEAF5FF))))
            .border(1.dp, Color.White, RoundedCornerShape(30.dp))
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
                    containerColor = Color(0xFF086BFA), contentColor = Color.White
                )
            ) { Text("+", fontSize = 38.sp, fontWeight = FontWeight.Light) }
            Text("افزودن اقساط", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                color = Color(0xFF092A72), maxLines = 1)
        }
        BottomItem("☁", "پشتیبان", Modifier.weight(1f))
        BottomItem("⚙", "تنظیمات", Modifier.weight(1f))
    }
}

@Composable
private fun BottomItem(icon: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 23.sp, color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
        Text(label, fontSize = 10.sp, color = Color(0xFF092A72), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
