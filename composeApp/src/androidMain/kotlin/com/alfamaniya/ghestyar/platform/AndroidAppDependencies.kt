package com.alfamaniya.ghestyar.platform

import android.content.Context
import com.alfamaniya.ghestyar.AndroidThemePreferences
import com.alfamaniya.ghestyar.AndroidWelcomePreferences
import com.alfamaniya.ghestyar.AndroidReminderPreferences
import com.alfamaniya.ghestyar.data.local.InstallmentLocalDataSource
import com.alfamaniya.ghestyar.data.repository.SqlDelightInstallmentRepository
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.FinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.feature.onboarding.data.WelcomePreferences
import com.alfamaniya.ghestyar.feature.settings.data.ThemePreferences
import com.alfamaniya.ghestyar.feature.reminders.data.ReminderPreferences

/**
 * Creates Android-specific dependencies required by the shared application UI.
 *
 * Keeps database driver setup, repository construction and package metadata
 * outside MainActivity while leaving lifecycle-bound Google Drive flows there.
 */
data class AndroidAppDependencies(
    val installmentRepository: InstallmentRepository,
    val financialLedgerRepository: FinancialLedgerRepository,
    val themePreferences: ThemePreferences,
    val welcomePreferences: WelcomePreferences,
    val reminderPreferences: ReminderPreferences,
    val appVersion: String
) {
    companion object {
        fun create(context: Context): AndroidAppDependencies {
            val appContext = context.applicationContext
            val database = AndroidDatabase.get(appContext)
            val repository = SqlDelightInstallmentRepository(
                InstallmentLocalDataSource(database)
            )
            val financialRepository = SqlDelightFinancialLedgerRepository(database)
            val version = appContext.packageManager
                .getPackageInfo(appContext.packageName, 0)
                .versionName ?: "نامشخص"

            return AndroidAppDependencies(
                installmentRepository = repository,
                financialLedgerRepository = financialRepository,
                themePreferences = AndroidThemePreferences(appContext),
                welcomePreferences = AndroidWelcomePreferences(appContext),
                reminderPreferences = AndroidReminderPreferences(appContext),
                appVersion = version
            )
        }
    }
}
