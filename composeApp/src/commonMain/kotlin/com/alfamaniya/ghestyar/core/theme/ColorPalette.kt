package com.alfamaniya.ghestyar.core.theme

data class AppColorPreset(
    val name: String,
    val hex: String
)

object AppColorPalette {
    // Keep the brand color first so it is presented as the primary preset.
    val presets = listOf(
        AppColorPreset("بنفش قسط‌یار", "#7952B3"),
        AppColorPreset("سبز زمردی", "#176B58"),
        AppColorPreset("آبی اقیانوسی", "#176BCE"),
        AppColorPreset("کهربایی", "#C47720"),
        AppColorPreset("صورتی", "#C34E76"),
        AppColorPreset("سرمه‌ای", "#374C70")
    )
}
