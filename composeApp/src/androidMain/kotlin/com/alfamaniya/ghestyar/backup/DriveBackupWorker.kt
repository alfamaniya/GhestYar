package com.alfamaniya.ghestyar.backup

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import java.io.IOException

class DriveBackupWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : Worker(appContext, workerParameters) {

    override fun doWork(): Result {
        val preferences = DriveBackupPreferences(applicationContext)
        if (!preferences.connected || !preferences.automaticEnabled) return Result.success()

        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DriveBackupStore.DRIVE_SCOPE)))
                .build()
            val authorization = Tasks.await(
                Identity.getAuthorizationClient(applicationContext).authorize(request)
            )
            if (authorization.hasResolution()) {
                preferences.setLastError("برای ادامه پشتیبان‌گیری، قسط‌یار را باز و اتصال Google Drive را دوباره تأیید کنید.")
                return Result.failure()
            }
            val token = authorization.accessToken
                ?: throw IOException("دریافت مجوز معتبر Google Drive ممکن نشد.")
            DriveBackupStore(applicationContext).createBackup(token)
            Result.success()
        } catch (error: Exception) {
            preferences.setLastError(
                if (error is DriveBackupHttpException && error.statusCode in listOf(401, 403)) {
                    error.apiMessage?.let { "خطای Google Drive (HTTP ${error.statusCode}): $it" }
                        ?: "مجوز Google Drive معتبر نیست؛ قسط‌یار را باز و اتصال را دوباره تأیید کنید."
                } else {
                    "پشتیبان‌گیری انجام نشد. اتصال اینترنت را بررسی کنید."
                }
            )
            when {
                error is DriveBackupHttpException && (error.statusCode == 429 || error.statusCode >= 500) -> Result.retry()
                error is IOException && error !is DriveBackupHttpException -> Result.retry()
                else -> Result.failure()
            }
        }
    }
}
