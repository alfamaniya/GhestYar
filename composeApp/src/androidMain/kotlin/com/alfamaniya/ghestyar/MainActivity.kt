package com.alfamaniya.ghestyar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val driver = AndroidSqliteDriver(GhestYarDatabase.Schema, this, "ghestyar.db")
        val repository = AndroidInstallmentRepository(GhestYarDatabase(driver))
        val themePreferences = AndroidThemePreferences(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MainScreen(repository, themePreferences, packageManager.getPackageInfo(packageName, 0).versionName ?: "نامشخص")
            }
        }
    }
}
