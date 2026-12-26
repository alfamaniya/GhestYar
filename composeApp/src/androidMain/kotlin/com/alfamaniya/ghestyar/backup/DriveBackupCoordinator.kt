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

    fun recordFailure(action: DriveBackupAction) {
        if (action == DriveBackupAction.CONNECT) {
            preferences.setConnected(true)
            preferences.setAutomaticEnabled(true)
            DriveBackupScheduler.schedule(appContext)
        }
        preferences.setLastError(
            "عملیات Google Drive انجام نشد. اینترنت و دسترسی حساب را بررسی کنید."
        )
    }
}
