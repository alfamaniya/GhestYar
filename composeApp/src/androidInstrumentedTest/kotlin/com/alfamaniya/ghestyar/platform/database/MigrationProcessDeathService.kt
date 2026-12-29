package com.alfamaniya.ghestyar.platform.database

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.Process
import android.os.Build
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Test APK service isolated in a dedicated process so instrumentation can terminate it
 * while the SQLCipher staging database is open. Never included in the production APK.
 */
class MigrationProcessDeathService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START) {
            startForeground(NOTIFICATION_ID, createNotification())
        }
        when (intent?.action) {
            ACTION_START -> {
                val key = intent.getByteArrayExtra(EXTRA_KEY) ?: return START_NOT_STICKY
                Thread {
                    try {
                        PlaintextDatabaseMigrator.prepareEncryptedCopyForTest(
                            createPackageContext(
                                intent.getStringExtra(EXTRA_TARGET_PACKAGE) ?: packageName,
                                Context.CONTEXT_IGNORE_SECURITY
                            ),
                            key
                        ) { checkpoint ->
                            if (checkpoint ==
                                PlaintextDatabaseMigrator.MigrationCheckpoint.EXPORT_STARTED
                            ) {
                                getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
                                    .edit()
                                    .putBoolean(KEY_CHECKPOINT_REACHED, true)
                                    .commit()
                                CountDownLatch(1).await(60, TimeUnit.SECONDS)
                            }
                        }
                    } catch (_: Throwable) {
                        // Process-death test observes source and staging files from the parent.
                    }
                }.start()
            }

            ACTION_KILL -> Process.killProcess(Process.myPid())
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Migration worker test",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            return Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Migration worker test")
                .setContentText("Running process-death migration test")
                .build()
        }
        return Notification.Builder(this)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Migration worker test")
            .setContentText("Running process-death migration test")
            .build()
    }

    companion object {
        const val ACTION_START = "com.alfamaniya.ghestyar.test.MIGRATION_START"
        const val ACTION_KILL = "com.alfamaniya.ghestyar.test.MIGRATION_KILL"
        const val EXTRA_KEY = "database_key"
        const val EXTRA_TARGET_PACKAGE = "target_package"
        const val PREFERENCES_NAME = "migration_process_test"
        const val KEY_CHECKPOINT_REACHED = "checkpoint_reached"
        private const val NOTIFICATION_CHANNEL_ID = "migration_worker_test"
        private const val NOTIFICATION_ID = 93457
    }
}
