package com.alfamaniya.ghestyar.backup

import android.accounts.Account
import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.alfamaniya.ghestyar.feature.backup.DriveBackupUiState
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Drives the backup screen. Must be created in Activity.onCreate. */
class DriveBackupController(
    private val activity: ComponentActivity,
    savedState: Bundle?
) {
    private enum class Action { CONNECT, BACKUP, RESTORE, DISCONNECT }

    private val status = BackupStatus(activity)
    private val client = Identity.getAuthorizationClient(activity)
    private var pending: Action? = savedState?.getString(PENDING)?.let { Action.valueOf(it) }
    private var busy = false
    private var restoreGeneration = 0

    var state by mutableStateOf(DriveBackupUiState())
        private set

    private val launcher = activity.registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pending ?: return@registerForActivityResult
        pending = null
        try {
            // Parse even when cancelled: Google puts the failure code in the intent.
            val data = result.data
            if (data == null) {
                resumeBackupAfterCancelledDisconnect(action)
                fail("اتصال Google Drive تکمیل نشد. (resultCode=${result.resultCode})")
            } else {
                val authorization = client.getAuthorizationResultFromIntent(data)
                if (result.resultCode == Activity.RESULT_OK) run(action, authorization)
                else {
                    resumeBackupAfterCancelledDisconnect(action)
                    fail("اتصال Google Drive لغو شد.")
                }
            }
        } catch (error: Exception) {
            resumeBackupAfterCancelledDisconnect(action)
            fail(describeDriveError("دریافت مجوز Google ناموفق بود.", error))
        }
    }

    init {
        refresh()
    }

    fun save(outState: Bundle) {
        outState.putString(PENDING, pending?.name)
    }

    fun connect() = authorize(Action.CONNECT)
    fun backupNow() = authorize(Action.BACKUP)
    fun restore() = authorize(Action.RESTORE)

    fun setAutomatic(enabled: Boolean) {
        status.automatic = enabled
        if (enabled) DriveBackupScheduler.schedule(activity) else DriveBackupScheduler.cancel(activity)
        refresh()
    }

    fun disconnect() {
        if (busy) return
        DriveBackupScheduler.cancel(activity)
        val accountName = status.googleAccountName
        if (accountName.isNullOrBlank()) {
            // Older installations did not persist the selected Google account.
            // Resolve it through AuthorizationClient before constructing the revoke request.
            authorize(Action.DISCONNECT)
        } else {
            revokeAccess(accountName)
        }
    }

    private fun revokeAccess(accountName: String) {
        val request = RevokeAccessRequest.builder()
            .setAccount(Account(accountName, GOOGLE_ACCOUNT_TYPE))
            .setScopes(DRIVE_SCOPES)
            .build()
        busy = true
        status.error = null
        refresh()
        client.revokeAccess(request)
            .addOnSuccessListener {
                status.clear()
                busy = false
                refresh()
            }
            .addOnFailureListener {
                // Local disconnection remains effective even if Google's remote revoke fails.
                status.clear()
                fail(describeDriveError("اتصال در برنامه قطع شد، ولی لغو مجوز گوگل ناموفق بود.", it))
            }
    }

    fun refresh() {
        val last = status.lastBackupAt
        state = DriveBackupUiState(
            connected = status.connected,
            automaticEnabled = status.automatic,
            lastBackupLabel = if (last > 0L) {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(last))
            } else null,
            error = status.error,
            busy = busy,
            restoreGeneration = restoreGeneration
        )
    }

    private fun authorize(action: Action) {
        if (busy) return
        busy = true
        status.error = null
        refresh()
        client.authorize(driveAuthorizationRequest())
            .addOnSuccessListener { authorization ->
                if (!authorization.hasResolution()) {
                    run(action, authorization)
                    return@addOnSuccessListener
                }
                try {
                    val intent = checkNotNull(authorization.pendingIntent)
                    pending = action
                    launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
                } catch (error: Exception) {
                    pending = null
                    fail(describeDriveError("پنجره تأیید گوگل باز نشد.", error))
                }
            }
            .addOnFailureListener {
                resumeBackupAfterCancelledDisconnect(action)
                fail(describeDriveError("اتصال به گوگل ناموفق بود.", it))
            }
    }

    private fun resumeBackupAfterCancelledDisconnect(action: Action) {
        if (action == Action.DISCONNECT && status.connected && status.automatic) {
            DriveBackupScheduler.schedule(activity)
        }
    }

    private fun run(action: Action, authorization: AuthorizationResult) {
        // AuthorizationResult exposes the selected account through this compatibility
        // accessor; persist only its account name so revoke can target the same account.
        val accountName = authorization.toGoogleSignInAccount()?.email
            ?.takeIf { it.isNotBlank() }
        if (accountName != null) status.googleAccountName = accountName

        if (action == Action.DISCONNECT) {
            val selectedAccount = accountName ?: status.googleAccountName
            if (selectedAccount.isNullOrBlank()) {
                status.clear()
                fail("اتصال در برنامه قطع شد، اما حساب گوگل برای لغو مجوز شناسایی نشد. دوباره حساب را متصل کنید.")
            } else {
                revokeAccess(selectedAccount)
            }
            return
        }

        val token = authorization.accessToken
        if (token == null) {
            fail("گوگل توکن دسترسی برنگرداند.")
            return
        }
        busy = true
        refresh()
        activity.lifecycleScope.launch {
            try {
                if (action == Action.CONNECT) {
                    status.connected = true
                    status.automatic = true
                }
                withContext(Dispatchers.IO) {
                    val service = DriveBackupService(activity)
                    when (action) {
                        // Connecting never overwrites an existing backup, e.g. after a reinstall.
                        Action.CONNECT -> if (DriveApi(token).findBackupId() == null) service.backup(token)
                        Action.BACKUP -> service.backup(token)
                        Action.RESTORE -> service.restore(token)
                        Action.DISCONNECT -> Unit
                    }
                }
                if (action == Action.RESTORE) restoreGeneration++
                busy = false
                refresh()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                fail(describeDriveError("عملیات Google Drive ناموفق بود.", error))
            }
        }
    }

    private fun fail(message: String) {
        busy = false
        status.error = message
        refresh()
    }

    private companion object {
        const val PENDING = "drive_pending_action"
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}
