package com.alfamaniya.ghestyar.backup

import android.accounts.Account
import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.tasks.Tasks
import java.io.IOException
import java.util.concurrent.TimeUnit

class DriveBackupWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val status = BackupStatus(applicationContext)
        if (!status.connected || !status.automatic) return Result.success()
        val accountName = status.googleAccountName?.takeIf { it.isNotBlank() }
            ?: run {
                status.error = "حساب Google برای پشتیبان‌گیری خودکار مشخص نیست؛ دوباره متصل شوید."
                status.connected = false
                status.automatic = false
                return Result.failure()
            }
        return try {
            val authorization = Tasks.await(
                Identity.getAuthorizationClient(applicationContext).authorize(
                    driveAuthorizationRequest(Account(accountName, "com.google"))
                )
            )
            val token = authorization.accessToken
            if (authorization.hasResolution() || token == null) {
                status.error = "برای ادامه پشتیبان‌گیری، اتصال Google Drive را دوباره تأیید کنید."
                status.connected = false
                return Result.failure()
            }
            DriveBackupService(applicationContext).backup(token)
            Result.success()
        } catch (error: Exception) {
            status.error = describeDriveError("پشتیبان‌گیری خودکار ناموفق بود.", error)
            val temporary = if (error is DriveHttpException) {
                error.statusCode == 429 || error.statusCode >= 500
            } else error is IOException
            if (temporary) Result.retry() else Result.failure()
        }
    }
}

object DriveBackupScheduler {
    private const val WORK_NAME = "ghestyar-drive-backup-on-data-change"

    fun schedule(context: Context) {
        val status = BackupStatus(context)
        if (!status.connected || !status.automatic) return
        val request = OneTimeWorkRequestBuilder<DriveBackupWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
