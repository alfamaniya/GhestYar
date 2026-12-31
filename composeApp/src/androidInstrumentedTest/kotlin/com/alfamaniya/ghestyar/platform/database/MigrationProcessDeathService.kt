package com.alfamaniya.ghestyar.platform.database

import android.app.Service
import android.content.Context
import android.os.Binder
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Test APK service isolated in a dedicated process so instrumentation can terminate it
 * while the SQLCipher staging database is open. Never included in the production APK.
 *
 * The instrumentation test binds to this service and communicates through Messenger.
 * It does not call startService(), which Android 14 rejects for a background test APK.
 */
class MigrationProcessDeathService : Service() {
    private val messenger = Messenger(IncomingHandler())

    override fun onBind(intent: Intent?): IBinder? {
        val hasPermission = checkCallingPermission(BIND_PERMISSION) == PackageManager.PERMISSION_GRANTED
        val callerPackages = packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
        val allowedCaller = callerPackages.any { packageName ->
            packageName == TEST_APPLICATION_PACKAGE
        }
        return if (hasPermission && allowedCaller) messenger.binder else null
    }

    private inner class IncomingHandler : Handler(Looper.getMainLooper()) {
        override fun handleMessage(message: Message) {
            when (message.what) {
                MESSAGE_START -> {
                    val key = message.data.getByteArray(EXTRA_KEY) ?: return
                    val targetPackage = message.data.getString(EXTRA_TARGET_PACKAGE) ?: return
                    startMigration(key.copyOf(), targetPackage)
                }

                MESSAGE_KILL -> {
                    // Return the IPC response before terminating this dedicated process.
                    postDelayed({ Process.killProcess(Process.myPid()) }, PROCESS_KILL_DELAY_MS)
                }

                else -> super.handleMessage(message)
            }
        }
    }

    private fun startMigration(key: ByteArray, targetPackage: String) {
        if (targetPackage != TARGET_APPLICATION_PACKAGE) return

        Thread {
            try {
                PlaintextDatabaseMigrator.prepareEncryptedCopyForTest(
                    createPackageContext(
                        targetPackage,
                        Context.CONTEXT_IGNORE_SECURITY
                    ),
                    key
                ) { checkpoint ->
                    if (checkpoint == PlaintextDatabaseMigrator.MigrationCheckpoint.EXPORT_STARTED) {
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

    companion object {
        const val MESSAGE_START = 1
        const val MESSAGE_KILL = 2
        const val EXTRA_KEY = "database_key"
        const val EXTRA_TARGET_PACKAGE = "target_package"
        const val PREFERENCES_NAME = "migration_process_test"
        const val KEY_CHECKPOINT_REACHED = "checkpoint_reached"
        private const val PROCESS_KILL_DELAY_MS = 100L
        private const val TARGET_APPLICATION_PACKAGE = "com.alfamaniya.ghestyar"
        private const val TEST_APPLICATION_PACKAGE = "com.alfamaniya.ghestyar.test"
        private const val BIND_PERMISSION = "com.alfamaniya.ghestyar.test.permission.BIND_MIGRATION_PROCESS_DEATH_SERVICE"
    }
}
