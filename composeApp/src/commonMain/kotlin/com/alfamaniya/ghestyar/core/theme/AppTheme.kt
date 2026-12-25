package com.alfamaniya.ghestyar.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun GhestYarTheme(
    primaryColor: Color,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppColors.scheme(primaryColor),
        content = content
    )
}
