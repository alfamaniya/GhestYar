package com.alfamaniya.ghestyar.backup

import android.accounts.Account
import android.accounts.AccountManager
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
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.AccountPicker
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
    private var pendingAccountAction: Action? = savedState?.getString(PENDING_ACCOUNT_ACTION)?.let { Action.valueOf(it) }
    private var selectedAccountName: String? = savedState?.getString(SELECTED_ACCOUNT)
    private var busy = false
    private var restoreGeneration = 0

    var state by mutableStateOf(DriveBackupUiState())
        private set

    private val accountLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val action = pendingAccountAction ?: return@registerForActivityResult
        pendingAccountAction = null
        val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            ?.takeIf { it.isNotBlank() }
        val accountType = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE)
        if (result.resultCode != Activity.RESULT_OK || accountName == null ||
            (accountType != null && accountType != GOOGLE_ACCOUNT_TYPE)
        ) {
            resumeBackupAfterCancelledDisconnect(action)
            fail("انتخاب حساب گوگل لغو شد.")
            return@registerForActivityResult
        }
        selectedAccountName = accountName
        busy = false
        if (action == Action.DISCONNECT) revokeAccess(accountName)
        else authorizeWithAccount(action, Account(accountName, GOOGLE_ACCOUNT_TYPE))
    }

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
                fail("اتصال Google Drive تکمیل نشد. لطفاً دوباره تلاش کنید.")
            } else {
                val authorization = client.getAuthorizationResultFromIntent(data)
                if (result.resultCode == Activity.RESULT_OK) run(action, authorization, selectedAccountName ?: status.googleAccountName)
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
        outState.putString(PENDING_ACCOUNT_ACTION, pendingAccountAction?.name)
        outState.putString(SELECTED_ACCOUNT, selectedAccountName)
    }

    fun connect() = chooseAccount(Action.CONNECT)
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
        if (accountName.isNullOrBlank()) chooseAccount(Action.DISCONNECT)
        else revokeAccess(accountName)
    }

    private fun chooseAccount(action: Action) {
        if (busy) return
        busy = true
        status.error = null
        refresh()

        val preferredAccountName = selectedAccountName ?: status.googleAccountName
        val title = if (action == Action.DISCONNECT) {
            "انتخاب حساب متصل برای قطع دسترسی"
        } else {
            "انتخاب حساب Google برای پشتیبان‌گیری قسط‌یار"
        }
        val options = AccountPicker.AccountChooserOptions.Builder()
            .setAllowableAccountsTypes(listOf(GOOGLE_ACCOUNT_TYPE))
            .setAlwaysShowAccountPicker(true)
            .setSelectedAccount(
                preferredAccountName?.let { Account(it, GOOGLE_ACCOUNT_TYPE) }
            )
            .setTitleOverrideText(title)
            .build()

        // Use the Google Play services picker rather than the legacy Android
        // framework chooser. This keeps the account-selection UI consistent
        // with current Google services and lets us provide a clear Persian title.
        val intent = AccountPicker.newChooseAccountIntent(options)
        pendingAccountAction = action
        try {
            accountLauncher.launch(intent)
        } catch (error: Exception) {
            pendingAccountAction = null
            resumeBackupAfterCancelledDisconnect(action)
            fail(describeDriveError("باز کردن انتخابگر حساب گوگل ناموفق بود.", error))
        }
    }

    private fun authorizeWithAccount(action: Action, account: Account, allowTokenRefresh: Boolean = true) {
        if (busy) return
        busy = true
        status.error = null
        refresh()
        client.authorize(driveAuthorizationRequest(account))
            .addOnSuccessListener { authorization ->
                if (!authorization.hasResolution()) {
                    run(action, authorization, account.name, allowTokenRefresh)
                    return@addOnSuccessListener
                }
                try {
                    val intent = checkNotNull(authorization.pendingIntent)
                    pending = action
                    selectedAccountName = account.name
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
            googleAccountName = status.googleAccountName,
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
        val accountName = status.googleAccountName
        if (accountName.isNullOrBlank()) {
            busy = false
            chooseAccount(action)
            return
        }
        selectedAccountName = accountName
        client.authorize(driveAuthorizationRequest(Account(accountName, GOOGLE_ACCOUNT_TYPE)))
            .addOnSuccessListener { authorization ->
                if (!authorization.hasResolution()) {
                    run(action, authorization, accountName)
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

    private fun run(
        action: Action,
        authorization: AuthorizationResult,
        accountName: String?,
        allowTokenRefresh: Boolean = true
    ) {
        if (action == Action.DISCONNECT) {
            val selectedAccount = accountName ?: status.googleAccountName
            if (selectedAccount.isNullOrBlank()) {
                fail("حساب Google برای لغو مجوز مشخص نیست. دوباره حساب را انتخاب کنید.")
            } else revokeAccess(selectedAccount)
            return
        }

        if (!accountName.isNullOrBlank()) status.googleAccountName = accountName

        val token = authorization.accessToken
        if (token == null) {
            fail("گوگل توکن دسترسی برنگرداند.")
            return
        }
        busy = true
        refresh()
        activity.lifecycleScope.launch {
            try {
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
                if (action == Action.CONNECT) {
                    status.connected = true
                    status.automatic = true
                }
                if (action == Action.RESTORE) {
                    restoreGeneration++
                }
                busy = false
                refresh()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error is DriveHttpException &&
                    error.statusCode == 401 &&
                    allowTokenRefresh &&
                    !accountName.isNullOrBlank()
                ) {
                    // Google may return a locally cached token that was revoked outside the app.
                    // Evict that exact token, then ask AuthorizationClient for a fresh one once.
                    client.clearToken(
                        ClearTokenRequest.builder().setToken(token).build()
                    ).addOnSuccessListener {
                        busy = false
                        authorizeWithAccount(
                            action,
                            Account(accountName, GOOGLE_ACCOUNT_TYPE),
                            allowTokenRefresh = false
                        )
                    }.addOnFailureListener { clearError ->
                        fail(
                            describeDriveError(
                                "توکن نامعتبر بود و پاک‌سازی اعتبارنامه ذخیره‌شده گوگل ناموفق شد.",
                                clearError
                            )
                        )
                    }
                    return@launch
                }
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
        const val PENDING_ACCOUNT_ACTION = "drive_pending_account_action"
        const val SELECTED_ACCOUNT = "drive_selected_account"
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}
