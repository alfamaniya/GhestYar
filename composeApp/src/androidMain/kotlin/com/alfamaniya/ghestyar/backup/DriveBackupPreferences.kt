package com.alfamaniya.ghestyar.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class DriveBackupPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("drive_backup", Context.MODE_PRIVATE)

    val connected: Boolean get() = preferences.getBoolean("connected", false)
    val automaticEnabled: Boolean get() = preferences.getBoolean("automatic_enabled", false)
    val lastBackupAt: Long get() = preferences.getLong("last_backup_at", 0L)
    val lastError: String? get() = preferences.getString("last_error", null)
    val backupFileId: String? get() = preferences.getString("backup_file_id", null)

    fun setConnected(value: Boolean) {
        preferences.edit().putBoolean("connected", value).apply()
    }

    fun setAutomaticEnabled(value: Boolean) {
        preferences.edit().putBoolean("automatic_enabled", value).apply()
    }

    fun setLastBackupAt(value: Long) {
        preferences.edit().putLong("last_backup_at", value).remove("last_error").apply()
    }

    fun setLastError(value: String?) {
        preferences.edit().putString("last_error", value).apply()
    }

    fun setBackupFileId(value: String) {
        preferences.edit().putString("backup_file_id", value).apply()
    }

    fun clearConnection() {
        preferences.edit()
            .putBoolean("connected", false)
            .putBoolean("automatic_enabled", false)
            .remove("backup_file_id")
            .remove("last_backup_at")
            .remove("last_error")
            .apply()
    }
}

object DriveBackupScheduler {
    private const val UNIQUE_WORK_NAME = "ghestyar-drive-backup-on-data-change"

    fun schedule(context: Context) {
        val preferences = DriveBackupPreferences(context)
        if (!preferences.connected || !preferences.automaticEnabled) return

        val request = OneTimeWorkRequestBuilder<DriveBackupWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setInitialDelay(15, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
