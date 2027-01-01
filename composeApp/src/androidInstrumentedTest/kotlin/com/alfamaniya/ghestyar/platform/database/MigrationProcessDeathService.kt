package com.alfamaniya.ghestyar.platform.database

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import java.io.File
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

    override fun onBind(intent: Intent?): IBinder = messenger.binder

    private inner class IncomingHandler : Handler(Looper.getMainLooper()) {
        override fun handleMessage(message: Message) {
            when (message.what) {
                MESSAGE_START -> {
                    val replyTo = requireNotNull(message.replyTo) {
                        "Process-death test did not provide a callback Messenger."
                    }
                    val key = message.data.getByteArray(EXTRA_KEY)
                    if (key == null) {
                        reportFailure(replyTo, IllegalArgumentException("Missing database key."))
                        return
                    }
                    val expectedSourcePath = message.data.getString(EXTRA_SOURCE_PATH)
                    if (expectedSourcePath == null) {
                        reportFailure(replyTo, IllegalArgumentException("Missing source database path."))
                        return
                    }
                    startMigration(key.copyOf(), expectedSourcePath, replyTo)
                }

                MESSAGE_KILL -> {
                    // Return the IPC response before terminating this dedicated process.
                    postDelayed({ Process.killProcess(Process.myPid()) }, PROCESS_KILL_DELAY_MS)
                }

                else -> super.handleMessage(message)
            }
        }
    }

    private fun startMigration(key: ByteArray, expectedSourcePath: String, replyTo: Messenger) {
        try {
            val source = getDatabasePath(DATABASE_NAME)
            check(source.canonicalFile == File(expectedSourcePath).canonicalFile) {
                "Worker database path does not match the test fixture."
            }
            val databaseDirectory = requireNotNull(source.parentFile) {
                "Worker database path has no parent directory."
            }
            check(databaseDirectory.isDirectory || databaseDirectory.mkdirs()) {
                "Could not create the worker database directory."
            }
            check(source.isFile && source.length() > 0L) {
                "The test plaintext database is missing from the worker path."
            }
            replyTo.send(Message.obtain(null, MESSAGE_START_ACCEPTED))
        } catch (failure: Exception) {
            reportFailure(replyTo, failure)
            return
        } catch (failure: LinkageError) {
            reportFailure(replyTo, failure)
            return
        }

        Thread {
            try {
                PlaintextDatabaseMigrator.prepareEncryptedCopyForTest(
                    this@MigrationProcessDeathService,
                    key
                ) { checkpoint ->
                    if (checkpoint == PlaintextDatabaseMigrator.MigrationCheckpoint.EXPORT_STARTED) {
                        replyTo.send(Message.obtain(null, MESSAGE_CHECKPOINT_REACHED))
                        check(CountDownLatch(1).await(60, TimeUnit.SECONDS)) {
                            "Timed out waiting for the test to terminate the worker."
                        }
                    }
                }
            } catch (failure: Exception) {
                reportFailure(replyTo, failure)
            } catch (failure: LinkageError) {
                reportFailure(replyTo, failure)
            }
        }.start()
    }

    private fun reportFailure(replyTo: Messenger, failure: Throwable) {
        replyTo.send(
            Message.obtain(null, MESSAGE_MIGRATION_FAILED).apply {
                data = Bundle().apply {
                    putString(EXTRA_ERROR_TYPE, failure.javaClass.name)
                        putString(EXTRA_ERROR_MESSAGE, failure.message)
                    }
                }
        )
    }

    companion object {
        const val MESSAGE_START = 1
        const val MESSAGE_KILL = 2
        const val MESSAGE_START_ACCEPTED = 3
        const val MESSAGE_CHECKPOINT_REACHED = 4
        const val MESSAGE_MIGRATION_FAILED = 5
        const val EXTRA_KEY = "database_key"
        const val EXTRA_SOURCE_PATH = "source_database_path"
        const val EXTRA_ERROR_TYPE = "error_type"
        const val EXTRA_ERROR_MESSAGE = "error_message"
        private const val DATABASE_NAME = "ghestyar.db"
        private const val PROCESS_KILL_DELAY_MS = 100L
    }
}
