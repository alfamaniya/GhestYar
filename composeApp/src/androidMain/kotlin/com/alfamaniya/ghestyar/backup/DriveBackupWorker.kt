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
            preferences.setLastError("پشتیبان‌گیری انجام نشد. اتصال اینترنت و مجوز Google Drive را بررسی کنید.")
            if (error is IOException) Result.retry() else Result.failure()
        }
    }
}
