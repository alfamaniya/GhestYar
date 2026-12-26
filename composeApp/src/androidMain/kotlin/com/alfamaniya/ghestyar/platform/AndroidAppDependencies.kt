package com.alfamaniya.ghestyar.platform

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.AndroidThemePreferences
import com.alfamaniya.ghestyar.backup.DriveBackupStore
import com.alfamaniya.ghestyar.data.local.InstallmentLocalDataSource
import com.alfamaniya.ghestyar.data.repository.SqlDelightInstallmentRepository
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.feature.settings.data.ThemePreferences

/**
 * Creates Android-specific dependencies required by the shared application UI.
 *
 * Keeps database driver setup, repository construction and package metadata
 * outside MainActivity while leaving lifecycle-bound Google Drive flows there.
 */
data class AndroidAppDependencies(
    val installmentRepository: InstallmentRepository,
    val themePreferences: ThemePreferences,
    val appVersion: String
) {
    companion object {
        fun create(context: Context): AndroidAppDependencies {
            val appContext = context.applicationContext
            val driver = AndroidSqliteDriver(
                GhestYarDatabase.Schema,
                appContext,
                DriveBackupStore.DATABASE_NAME
            )
            val repository = SqlDelightInstallmentRepository(
                InstallmentLocalDataSource(GhestYarDatabase(driver))
            )
            val version = appContext.packageManager
                .getPackageInfo(appContext.packageName, 0)
                .versionName ?: "نامشخص"

            return AndroidAppDependencies(
                installmentRepository = repository,
                themePreferences = AndroidThemePreferences(appContext),
                appVersion = version
            )
        }
    }
}
