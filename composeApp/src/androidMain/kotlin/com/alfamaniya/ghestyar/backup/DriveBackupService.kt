package com.alfamaniya.ghestyar.backup

import android.content.Context
import com.alfamaniya.ghestyar.platform.AndroidDatabase
import android.accounts.Account
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.common.api.Scope
import java.io.IOException

val DRIVE_SCOPES = listOf(Scope("https://www.googleapis.com/auth/drive.appdata"))

fun driveAuthorizationRequest(account: Account? = null): AuthorizationRequest {
    val builder = AuthorizationRequest.builder().setRequestedScopes(DRIVE_SCOPES)
    if (account != null) builder.setAccount(account)
    return builder.build()
}

/** Blocking backup and restore. Call from a background thread. */
class DriveBackupService(context: Context) {
    private val appContext = context.applicationContext

    fun backup(accessToken: String) = synchronized(lock) {
        val api = DriveApi(accessToken)
        val recoveryManager = BackupRecoveryManager(appContext)
        val plaintext = BackupData(AndroidDatabase.get(appContext)).export()
        val recoverySecret = recoveryManager.getOrCreateRecoverySecret()
        val encrypted = try {
            BackupCrypto.encrypt(plaintext, recoverySecret)
        } finally {
            recoverySecret.fill(0)
        }
        val fileId = api.findBackupId()
        if (fileId == null) api.create(encrypted) else api.update(fileId, encrypted)
        BackupStatus(appContext).apply {
            lastBackupAt = System.currentTimeMillis()
            error = null
        }
    }

    fun restore(accessToken: String, recoveryCode: String? = null) = synchronized(lock) {
        val api = DriveApi(accessToken)
        val fileId = api.findBackupId() ?: throw IOException("هیچ نسخه پشتیبانی پیدا نشد.")
        val recoveryManager = BackupRecoveryManager(appContext)
        val recoverySecret = if (recoveryCode == null) {
            recoveryManager.getOrCreateRecoverySecret()
        } else {
            recoveryManager.decodeRecoveryCode(recoveryCode)
        }
        val encrypted = api.download(fileId)
        val plaintext = try {
            BackupCrypto.decrypt(encrypted, recoverySecret)
        } finally {
            recoverySecret.fill(0)
        }
        try {
            BackupData(AndroidDatabase.get(appContext)).import(plaintext)
            if (recoveryCode != null) {
                val importedSecret = recoveryManager.setRecoveryCode(recoveryCode)
                importedSecret.fill(0)
            }
        } finally {
            recoverySecret.fill(0)
        }
        BackupStatus(appContext).error = null
    }

    private companion object {
        val lock = Any()
    }
}
