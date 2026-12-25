package com.alfamaniya.ghestyar.feature.settings.data

interface ThemePreferences {
    fun getPrimaryColorHex(): String?
    fun savePrimaryColorHex(hex: String)
}
