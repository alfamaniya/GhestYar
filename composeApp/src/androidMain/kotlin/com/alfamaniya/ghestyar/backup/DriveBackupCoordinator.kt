package com.alfamaniya.ghestyar.backup

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class DriveBackupAction { CONNECT, BACKUP, RESTORE }

/**
 * Executes Google Drive operations after Activity has obtained an access token.
 * OAuth resolution and Activity Result handling intentionally remain in MainActivity.
 */
internal class DriveBackupCoordinator(
    context: Context,
    private val preferences: DriveBackupPreferences
) {
    private val appContext = context.applicationContext

    suspend fun execute(action: DriveBackupAction, accessToken: String) {
        withContext(Dispatchers.IO) {
            when (action) {
                DriveBackupAction.CONNECT -> {
                    preferences.setConnected(true)
                    preferences.setAutomaticEnabled(true)
                    DriveBackupStore(appContext).createBackup(accessToken)
                }
                DriveBackupAction.BACKUP ->
                    DriveBackupStore(appContext).createBackup(accessToken)
                DriveBackupAction.RESTORE ->
                    DriveBackupStore(appContext).restoreLatestBackup(accessToken)
            }
        }

        if (action == DriveBackupAction.CONNECT || action == DriveBackupAction.BACKUP) {
            preferences.setLastBackupAt(System.currentTimeMillis())
        } else {
            preferences.setLastError(null)
        }
    }

    fun recordFailure(action: DriveBackupAction, error: Throwable) {
        if (action == DriveBackupAction.CONNECT) {
            preferences.setConnected(true)
            preferences.setAutomaticEnabled(true)
            DriveBackupScheduler.schedule(appContext)
        }
        val driveError = error as? DriveBackupHttpException
        val diagnostic = driveError?.let {
            it.apiMessage?.let { message -> "HTTP ${it.statusCode}: $message" }
                ?: "HTTP ${it.statusCode}"
        }
        preferences.setLastError(
            diagnostic?.let { "خطای Google Drive — $it" }
                ?: "عملیات Google Drive انجام نشد. نوع خطا: ${error::class.simpleName ?: "نامشخص"}"
        )
    }
}
