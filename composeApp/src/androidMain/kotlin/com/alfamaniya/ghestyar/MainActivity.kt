package com.alfamaniya.ghestyar

import android.content.Intent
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
import com.alfamaniya.ghestyar.backup.DriveBackupPreferences
import com.alfamaniya.ghestyar.backup.DriveBackupScheduler
import com.alfamaniya.ghestyar.backup.DriveBackupStore
import com.alfamaniya.ghestyar.backup.DriveBackupAction
import com.alfamaniya.ghestyar.backup.DriveBackupCoordinator
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.feature.account.AccountUiState
import com.alfamaniya.ghestyar.feature.account.SupabaseAuthClient
import com.alfamaniya.ghestyar.ui.MainScreen
import com.alfamaniya.ghestyar.platform.AndroidAppDependencies
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var backupPreferences: DriveBackupPreferences
    private lateinit var driveBackupCoordinator: DriveBackupCoordinator
    private val backupUiState = mutableStateOf(DriveBackupUiState())
    private val accountUiState = mutableStateOf(AccountUiState())
    private val supabaseAuthClient by lazy { SupabaseAuthClient.client }
    private var pendingDriveAction: DriveBackupAction? = null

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
        supabaseAuthClient.handleDeeplinks(intent)
        lifecycleScope.launch {
            supabaseAuthClient.auth.sessionStatus.collect { status ->
                accountUiState.value = when (status) {
                    is SessionStatus.Authenticated -> AccountUiState(
                        isLoading = false,
                        email = status.session.user?.email
                    )
                    is SessionStatus.NotAuthenticated -> AccountUiState(isLoading = false)
                    SessionStatus.Initializing -> AccountUiState(isLoading = true)
                    is SessionStatus.RefreshFailure -> accountUiState.value.copy(
                        isLoading = false,
                        isBusy = false,
                        error = "تمدید نشست حساب گوگل انجام نشد. اتصال اینترنت را بررسی کنید."
                    )
                    else -> AccountUiState(isLoading = false)
                }
            }
        }
        val appDependencies = AndroidAppDependencies.create(this)
        backupPreferences = DriveBackupPreferences(this)
        driveBackupCoordinator = DriveBackupCoordinator(this, backupPreferences)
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
                    repository = appDependencies.installmentRepository,
                    themePreferences = appDependencies.themePreferences,
                    appVersion = appDependencies.appVersion,
                    driveBackupState = backupUiState.value,
                    accountUiState = accountUiState.value,
                    onSignInWithGoogle = ::signInWithGoogle,
                    onSignOut = ::signOutFromAccount,
                    onConnectDrive = { authorizeDrive(DriveBackupAction.CONNECT) },
                    onBackupNow = { authorizeDrive(DriveBackupAction.BACKUP) },
                    onRestoreDrive = { authorizeDrive(DriveBackupAction.RESTORE) },
                    onSetAutomaticBackup = ::setAutomaticBackup,
                    onDisconnectDrive = ::disconnectDrive,
                    onLocalDataChanged = { DriveBackupScheduler.schedule(this) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        supabaseAuthClient.handleDeeplinks(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::backupPreferences.isInitialized) refreshBackupState()
    }

    private fun signInWithGoogle() {
        lifecycleScope.launch {
            accountUiState.value = accountUiState.value.copy(isBusy = true, error = null)
            try {
                supabaseAuthClient.auth.signInWith(Google)
                accountUiState.value = accountUiState.value.copy(isBusy = false)
            } catch (error: Exception) {
                accountUiState.value = accountUiState.value.copy(
                    isBusy = false,
                    error = authErrorMessage(error)
                )
            }
        }
    }

    private fun signOutFromAccount() {
        lifecycleScope.launch {
            accountUiState.value = accountUiState.value.copy(isBusy = true, error = null)
            try {
                supabaseAuthClient.auth.signOut()
            } catch (_: Exception) {
                accountUiState.value = accountUiState.value.copy(
                    isBusy = false,
                    error = "خروج از حساب انجام نشد. دوباره تلاش کنید."
                )
            }
        }
    }

    private fun authErrorMessage(error: Exception): String {
        val message = error.message.orEmpty()
        return if (message.contains("provider", ignoreCase = true) &&
            message.contains("not enabled", ignoreCase = true)
        ) {
            "ورود با گوگل هنوز در تنظیمات Supabase فعال نشده است."
        } else {
            "ورود با گوگل ناموفق بود. اتصال اینترنت و تنظیمات ورود را بررسی کنید."
        }
    }

    private fun authorizeDrive(action: DriveBackupAction) {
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

    private fun completeDriveAction(action: DriveBackupAction, accessToken: String?) {
        if (accessToken.isNullOrBlank()) {
            updateBackupState(error = "مجوز دسترسی به Google Drive معتبر نیست.")
            return
        }

        lifecycleScope.launch {
            try {
                driveBackupCoordinator.execute(action, accessToken)
                val nextGeneration = if (action == DriveBackupAction.RESTORE) {
                    backupUiState.value.restoreGeneration + 1
                } else backupUiState.value.restoreGeneration
                refreshBackupState(busy = false, restoreGeneration = nextGeneration)
            } catch (error: Exception) {
                driveBackupCoordinator.recordFailure(action, error)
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
