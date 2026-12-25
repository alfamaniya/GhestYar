package com.alfamaniya.ghestyar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.backup.DriveBackupPreferences
import com.alfamaniya.ghestyar.backup.DriveBackupScheduler
import com.alfamaniya.ghestyar.backup.DriveBackupStore
import com.alfamaniya.ghestyar.data.local.InstallmentLocalDataSource
import com.alfamaniya.ghestyar.data.repository.SqlDelightInstallmentRepository
import com.alfamaniya.ghestyar.domain.repository.InstallmentRepository
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.ui.MainScreen
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private enum class DriveAction { CONNECT, BACKUP, RESTORE }

    private lateinit var repository: InstallmentRepository
    private lateinit var backupPreferences: DriveBackupPreferences
    private val backupUiState = mutableStateOf(DriveBackupUiState())
    private var pendingDriveAction: DriveAction? = null

    private val authorizationLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            val action = pendingDriveAction
            pendingDriveAction = null
            if (result.resultCode != RESULT_OK || result.data == null || action == null) {
                updateBackupState(error = "اتصال یا مجوز Google Drive تکمیل نشد.")
                return@registerForActivityResult
            }
            try {
                val authorization = Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(result.data!!)
                completeDriveAction(action, authorization.accessToken)
            } catch (_: Exception) {
                updateBackupState(error = "دریافت مجوز Google Drive ناموفق بود.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val driver = AndroidSqliteDriver(GhestYarDatabase.Schema, this, DriveBackupStore.DATABASE_NAME)
        repository = SqlDelightInstallmentRepository(
            InstallmentLocalDataSource(GhestYarDatabase(driver))
        )
        val themePreferences = AndroidThemePreferences(this)
        val installedVersion = packageManager.getPackageInfo(packageName, 0).versionName ?: "نامشخص"
        backupPreferences = DriveBackupPreferences(this)
        refreshBackupState()
        WorkManager.getInstance(this)
            .getWorkInfosForUniqueWorkLiveData(DriveBackupScheduler.UNIQUE_WORK_NAME)
            .observe(this) { workInfos ->
                val running = workInfos.any { it.state == WorkInfo.State.RUNNING }
                refreshBackupState(busy = running)
            }

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MainScreen(
                    repository = repository,
                    themePreferences = themePreferences,
                    appVersion = installedVersion,
                    driveBackupState = backupUiState.value,
                    onConnectDrive = { authorizeDrive(DriveAction.CONNECT) },
                    onBackupNow = { authorizeDrive(DriveAction.BACKUP) },
                    onRestoreDrive = { authorizeDrive(DriveAction.RESTORE) },
                    onSetAutomaticBackup = ::setAutomaticBackup,
                    onDisconnectDrive = ::disconnectDrive,
                    onLocalDataChanged = { DriveBackupScheduler.schedule(this) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::backupPreferences.isInitialized) refreshBackupState()
    }

    private fun authorizeDrive(action: DriveAction) {
        pendingDriveAction = action
        updateBackupState(busy = true, error = null)
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveBackupStore.DRIVE_SCOPE)))
            .build()

        Identity.getAuthorizationClient(this)
            .authorize(request)
            .addOnSuccessListener { authorization ->
                if (authorization.hasResolution()) {
                    val pendingIntent = authorization.pendingIntent
                    if (pendingIntent == null) {
                        pendingDriveAction = null
                        updateBackupState(error = "درخواست تأیید Google Drive آماده نشد.")
                    } else {
                        authorizationLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    }
                } else {
                    val selectedAction = pendingDriveAction ?: action
                    pendingDriveAction = null
                    completeDriveAction(selectedAction, authorization.accessToken)
                }
            }
            .addOnFailureListener {
                pendingDriveAction = null
                updateBackupState(error = "اتصال به Google Drive ناموفق بود. دوباره تلاش کنید.")
            }
    }

    private fun completeDriveAction(action: DriveAction, accessToken: String?) {
        if (accessToken.isNullOrBlank()) {
            updateBackupState(error = "مجوز دسترسی به Google Drive معتبر نیست.")
            return
        }

        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    when (action) {
                        DriveAction.CONNECT -> {
                            backupPreferences.setConnected(true)
                            backupPreferences.setAutomaticEnabled(true)
                            DriveBackupStore(this@MainActivity).createBackup(accessToken)
                        }
                        DriveAction.BACKUP -> DriveBackupStore(this@MainActivity).createBackup(accessToken)
                        DriveAction.RESTORE -> DriveBackupStore(this@MainActivity).restoreLatestBackup(accessToken)
                    }
                }
                if (action == DriveAction.CONNECT || action == DriveAction.BACKUP) {
                    backupPreferences.setLastBackupAt(System.currentTimeMillis())
                } else {
                    backupPreferences.setLastError(null)
                }
                val nextGeneration = if (action == DriveAction.RESTORE) {
                    backupUiState.value.restoreGeneration + 1
                } else backupUiState.value.restoreGeneration
                refreshBackupState(busy = false, restoreGeneration = nextGeneration)
            } catch (_: Exception) {
                if (action == DriveAction.CONNECT) {
                    backupPreferences.setConnected(true)
                    backupPreferences.setAutomaticEnabled(true)
                    DriveBackupScheduler.schedule(this@MainActivity)
                }
                backupPreferences.setLastError("عملیات Google Drive انجام نشد. اینترنت و دسترسی حساب را بررسی کنید.")
                refreshBackupState(busy = false)
            }
        }
    }

    private fun setAutomaticBackup(enabled: Boolean) {
        backupPreferences.setAutomaticEnabled(enabled)
        if (enabled) DriveBackupScheduler.schedule(this)
        else DriveBackupScheduler.cancel(this)
        refreshBackupState()
    }

    private fun disconnectDrive() {
        val request = RevokeAccessRequest.builder()
            .setScopes(listOf(Scope(DriveBackupStore.DRIVE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(this).revokeAccess(request)
            .addOnCompleteListener {
                DriveBackupScheduler.cancel(this)
                backupPreferences.clearConnection()
                refreshBackupState(error = null)
            }
    }

    private fun updateBackupState(
        busy: Boolean = false,
        error: String? = backupPreferencesOrNull()?.lastError
    ) {
        refreshBackupState(busy = busy, error = error)
    }

    private fun refreshBackupState(
        busy: Boolean = false,
        error: String? = backupPreferencesOrNull()?.lastError,
        restoreGeneration: Int = backupUiState.value.restoreGeneration
    ) {
        if (!::backupPreferences.isInitialized) return
        val lastBackup = backupPreferences.lastBackupAt
        val label = if (lastBackup > 0L) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(lastBackup))
        } else null
        backupUiState.value = DriveBackupUiState(
            connected = backupPreferences.connected,
            automaticEnabled = backupPreferences.automaticEnabled,
            lastBackupLabel = label,
            error = error,
            busy = busy,
            restoreGeneration = restoreGeneration
        )
    }

    private fun backupPreferencesOrNull(): DriveBackupPreferences? =
        if (::backupPreferences.isInitialized) backupPreferences else null
}
