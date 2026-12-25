package com.alfamaniya.ghestyar.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

object AppColors {
    val defaultPrimary = Color(0xFF176B58)

    fun parseHex(value: String): Color? {
        val normalized = value.trim().removePrefix("#")
        if (normalized.length != 6 || normalized.any { it.digitToIntOrNull(16) == null }) return null
        return runCatching { Color(0xFF000000.toInt() or normalized.toInt(16)) }.getOrNull()
    }

    fun toHex(color: Color): String {
        fun channel(value: Float): String = (value.coerceIn(0f, 1f) * 255f)
            .toInt().toString(16).uppercase().padStart(2, '0')
        return "#${channel(color.red)}${channel(color.green)}${channel(color.blue)}"
    }

    private fun blend(start: Color, end: Color, fraction: Float): Color {
        val t = fraction.coerceIn(0f, 1f)
        return Color(
            red = start.red + (end.red - start.red) * t,
            green = start.green + (end.green - start.green) * t,
            blue = start.blue + (end.blue - start.blue) * t,
            alpha = start.alpha + (end.alpha - start.alpha) * t
        )
    }

    fun scheme(primary: Color): ColorScheme {
        val lightPrimary = blend(Color.White, primary, 0.13f)
        val lighterPrimary = blend(Color.White, primary, 0.07f)
        val darkPrimary = blend(primary, Color.Black, 0.22f)
        val luminance = 0.2126f * primary.red + 0.7152f * primary.green + 0.0722f * primary.blue
        val onPrimary = if (luminance > 0.58f) Color(0xFF17212B) else Color.White
        return lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = lightPrimary,
            onPrimaryContainer = darkPrimary,
            secondary = darkPrimary,
            onSecondary = Color.White,
            secondaryContainer = lighterPrimary,
            onSecondaryContainer = darkPrimary,
            background = Color(0xFFF6F8FB),
            onBackground = Color(0xFF17212B),
            surface = Color(0xFFFCFDFE),
            onSurface = Color(0xFF17212B),
            surfaceVariant = lightPrimary,
            onSurfaceVariant = Color(0xFF536171),
            outline = Color(0xFF8995A3),
            outlineVariant = Color(0xFFD8DEE6)
        )
    }
}
