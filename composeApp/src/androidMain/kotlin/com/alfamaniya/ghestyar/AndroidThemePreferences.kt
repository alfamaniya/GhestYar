package com.alfamaniya.ghestyar

import android.content.Context
import com.alfamaniya.ghestyar.feature.settings.data.ThemePreferences

class AndroidThemePreferences(context: Context) : ThemePreferences {
    private val preferences = context.getSharedPreferences("ghestyar_theme", Context.MODE_PRIVATE)

    override fun getPrimaryColorHex(): String? = preferences.getString(KEY_PRIMARY_COLOR, null)

    override fun savePrimaryColorHex(hex: String) {
        preferences.edit().putString(KEY_PRIMARY_COLOR, hex).apply()
    }

    private companion object {
        const val KEY_PRIMARY_COLOR = "primary_color_hex"
    }
}
