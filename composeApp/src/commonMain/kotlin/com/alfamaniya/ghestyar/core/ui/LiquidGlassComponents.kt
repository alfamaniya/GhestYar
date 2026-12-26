package com.alfamaniya.ghestyar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun LiquidGlassCard(\n    modifier: Modifier = Modifier,\n    contentPadding: Dp = 18.dp,\n    content: @Composable ColumnScope.() -> Unit\n) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.surface.copy(alpha = 0.96f),
                        colors.primaryContainer.copy(alpha = 0.72f),
                        colors.secondaryContainer.copy(alpha = 0.78f)
                    )
                )
            )
            .border(1.dp, colors.surface.copy(alpha = 0.92f), RoundedCornerShape(26.dp))
            .padding(contentPadding),
        content = content
    )
}
