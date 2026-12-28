package com.alfamaniya.ghestyar

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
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
import com.alfamaniya.ghestyar.platform.AndroidReminderScheduler
import com.alfamaniya.ghestyar.ui.MainScreen

class MainActivity : ComponentActivity() {
    private lateinit var drive: DriveBackupController
    private lateinit var reminderScheduler: AndroidReminderScheduler
    private var notificationPermissionCallback: ((Boolean) -> Unit)? = null
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationPermissionCallback?.invoke(granted)
            notificationPermissionCallback = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appDependencies = AndroidAppDependencies.create(this)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val reminderSettings = appDependencies.reminderPreferences.getSettings()
            if (reminderSettings.enabled) {
                appDependencies.reminderPreferences.saveSettings(reminderSettings.copy(enabled = false))
            }
        }
        drive = DriveBackupController(this, savedInstanceState)
        reminderScheduler = AndroidReminderScheduler(
            this, appDependencies.installmentRepository, appDependencies.reminderPreferences
        )
        reminderScheduler.rescheduleAll()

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
                    onLocalDataChanged = {
                        DriveBackupScheduler.schedule(this)
                        reminderScheduler.rescheduleAll()
                    },
                    onReminderSettingsChanged = reminderScheduler::rescheduleAll,
                    hasInternetConnection = { hasValidatedInternetConnection() },
                    onRequestNotificationPermission = { onResult ->
                        if (
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        ) {
                            onResult(true)
                        } else {
                            notificationPermissionCallback = onResult
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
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
        if (::reminderScheduler.isInitialized) reminderScheduler.rescheduleAll()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        drive.save(outState)
    }
}
