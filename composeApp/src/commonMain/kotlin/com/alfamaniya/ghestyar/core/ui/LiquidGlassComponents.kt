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

@Composable
fun LiquidGlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xDDF7FBFF), Color(0xBBD8E8FF), Color(0xCCD9D8FF))))
            .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(26.dp))
            .padding(18.dp),
        content = content
    )
}

@Composable
fun GhestYarBottomBar(onHome: () -> Unit, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xDDEAF5FF), Color(0xE2DDE7FF), Color(0xDDEAF5FF))))
            .border(1.dp, Color.White, RoundedCornerShape(30.dp)).padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomItem("⚙", "تنظیمات", Modifier.weight(1f))
        BottomItem("☁", "پشتیبان", Modifier.weight(1f))
        BottomItem("▦", "تقویم", Modifier.weight(1f))
        Column(Modifier.weight(1.35f), horizontalAlignment = Alignment.CenterHorizontally) {
            FilledIconButton(onClick = onAdd, modifier = Modifier.size(58.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF086BFA), contentColor = Color.White)) {
                Text("+", fontSize = 38.sp, fontWeight = FontWeight.Light)
            }
            Text("افزودن اقساط", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF092A72), maxLines = 1)
        }
        BottomItem("▥", "گزارش‌ها", Modifier.weight(1f))
        Column(Modifier.weight(1f).clickable { onHome() }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⌂", fontSize = 25.sp, color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
            Text("خانه", fontSize = 10.sp, color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BottomItem(icon: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(icon, fontSize = 23.sp, color = Color(0xFF092A72), fontWeight = FontWeight.Bold)
        Text(label, fontSize = 10.sp, color = Color(0xFF092A72), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
