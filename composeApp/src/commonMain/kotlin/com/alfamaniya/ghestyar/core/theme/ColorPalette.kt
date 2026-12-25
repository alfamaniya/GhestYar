package com.alfamaniya.ghestyar.core.theme

data class AppColorPreset(
    val name: String,
    val hex: String
)

object AppColorPalette {
    val presets = listOf(
        AppColorPreset("سبز زمردی", "#176B58"),
        AppColorPreset("آبی اقیانوسی", "#176BCE"),
        AppColorPreset("بنفش", "#7952B3"),
        AppColorPreset("کهربایی", "#C47720"),
        AppColorPreset("صورتی", "#C34E76"),
        AppColorPreset("سرمه‌ای", "#374C70")
    )
}
