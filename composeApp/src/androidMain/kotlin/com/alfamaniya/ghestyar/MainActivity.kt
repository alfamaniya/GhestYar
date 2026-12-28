package com.alfamaniya.ghestyar

import android.os.Bundle
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.alfamaniya.ghestyar.backup.DriveBackupController
import com.alfamaniya.ghestyar.backup.DriveBackupScheduler
import com.alfamaniya.ghestyar.platform.AndroidAppDependencies
import com.alfamaniya.ghestyar.ui.MainScreen

class MainActivity : ComponentActivity() {
    private lateinit var drive: DriveBackupController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appDependencies = AndroidAppDependencies.create(this)
        drive = DriveBackupController(this, savedInstanceState)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MainScreen(
                    repository = appDependencies.installmentRepository,
                    themePreferences = appDependencies.themePreferences,
                    welcomePreferences = appDependencies.welcomePreferences,
                    reminderPreferences = appDependencies.reminderPreferences,
                    appVersion = appDependencies.appVersion,
                    driveBackupState = drive.state,
                    onConnectDrive = drive::connect,
                    onBackupNow = drive::backupNow,
                    onRestoreDrive = drive::restore,
                    onSetAutomaticBackup = drive::setAutomatic,
                    onDisconnectDrive = drive::disconnect,
                    onLocalDataChanged = { DriveBackupScheduler.schedule(this) },
                    hasInternetConnection = { hasValidatedInternetConnection() }
                )
            }
        }
    }

    private fun hasValidatedInternetConnection(): Boolean {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun onResume() {
        super.onResume()
        drive.refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        drive.save(outState)
    }
}
