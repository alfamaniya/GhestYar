package com.alfamaniya.ghestyar

import android.os.Bundle
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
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
import com.alfamaniya.ghestyar.account.AccountPreferences
import com.alfamaniya.ghestyar.backup.DriveBackupPreferences
import com.alfamaniya.ghestyar.backup.DriveBackupScheduler
import com.alfamaniya.ghestyar.backup.DriveBackupStore
import com.alfamaniya.ghestyar.backup.DriveBackupAction
import com.alfamaniya.ghestyar.backup.DriveBackupCoordinator
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.alfamaniya.ghestyar.ui.MainScreen
import com.alfamaniya.ghestyar.platform.AndroidAppDependencies
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var accountPreferences: AccountPreferences
    private lateinit var credentialManager: CredentialManager
    private lateinit var firebaseAuth: FirebaseAuth
    private val accountModeState = mutableStateOf<String?>(null)
    private lateinit var backupPreferences: DriveBackupPreferences
    private lateinit var driveBackupCoordinator: DriveBackupCoordinator
    private val backupUiState = mutableStateOf(DriveBackupUiState())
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
        val appDependencies = AndroidAppDependencies.create(this)
        accountPreferences = AccountPreferences(this)
        credentialManager = CredentialManager.create(this)
        firebaseAuth = FirebaseAuth.getInstance()
        accountModeState.value = if (firebaseAuth.currentUser != null && accountPreferences.accessMode == "google") {
            "google"
        } else accountPreferences.accessMode?.takeIf { it == "local" }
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
                    initialAccountMode = accountModeState.value,
                    onSelectLocalMode = accountPreferences::selectLocalMode,
                    onGoogleSignIn = { signInWithGoogle() },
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

    private fun signInWithGoogle() {
        lifecycleScope.launch {
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(getString(com.google.android.gms.R.string.default_web_client_id))
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(this@MainActivity, request)
                val credential = result.credential
                if (credential !is CustomCredential ||
                    credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    Toast.makeText(this@MainActivity, "اطلاعات ورود گوگل معتبر نیست.", Toast.LENGTH_LONG).show()
                    return@launch
                }
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(googleToken, null)
                firebaseAuth.signInWithCredential(firebaseCredential)
                    .addOnCompleteListener(this@MainActivity) { task ->
                        if (task.isSuccessful && firebaseAuth.currentUser != null) {
                            accountPreferences.selectGoogleMode()
                            accountModeState.value = "google"
                            Toast.makeText(this@MainActivity, "ورود با حساب گوگل موفق بود.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "ورود به قسط‌یار ناموفق بود. تنظیمات Firebase و اتصال اینترنت را بررسی کنید.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            } catch (e: GetCredentialException) {
                Toast.makeText(
                    this@MainActivity,
                    if (e is androidx.credentials.exceptions.GetCredentialCancellationException) {
                        "ورود گوگل لغو شد."
                    } else "دریافت حساب گوگل ناموفق بود. دوباره تلاش کنید.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: GoogleIdTokenParsingException) {
                Toast.makeText(this@MainActivity, "پاسخ حساب گوگل قابل خواندن نبود.", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                Toast.makeText(this@MainActivity, "خطا در ورود با حساب گوگل.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::backupPreferences.isInitialized) refreshBackupState()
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
            } catch (_: Exception) {
                driveBackupCoordinator.recordFailure(action)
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
