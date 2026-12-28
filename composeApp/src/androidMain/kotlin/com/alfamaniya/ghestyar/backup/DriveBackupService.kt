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
        val content = BackupData(AndroidDatabase.get(appContext)).export()
        val fileId = api.findBackupId()
        if (fileId == null) api.create(content) else api.update(fileId, content)
        BackupStatus(appContext).apply {
            lastBackupAt = System.currentTimeMillis()
            error = null
        }
    }

    fun restore(accessToken: String) = synchronized(lock) {
        val api = DriveApi(accessToken)
        val fileId = api.findBackupId() ?: throw IOException("هیچ نسخه پشتیبانی پیدا نشد.")
        BackupData(AndroidDatabase.get(appContext)).import(api.download(fileId))
        BackupStatus(appContext).error = null
    }

    private companion object {
        val lock = Any()
    }
}
