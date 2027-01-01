package com.alfamaniya.ghestyar.platform.database

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteFullException
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase as CipherSQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class PlaintextDatabaseMigratorTest {
    private lateinit var context: Context
    private lateinit var source: File
    private lateinit var staging: File

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().context
        source = context.getDatabasePath(DATABASE_NAME)
        staging = File(source.parentFile, source.name + STAGING_SUFFIX)
        deleteDatabaseFiles(source)
        deleteDatabaseFiles(staging)
    }

    @After
    fun tearDown() {
        deleteDatabaseFiles(source)
        deleteDatabaseFiles(staging)
    }

    @Test
    fun missingDatabaseReturnsNull() {
        assertNull(PlaintextDatabaseMigrator.prepareEncryptedCopy(context, validKey()))
    }

    @Test
    fun rejectsKeysWithInvalidLength() {
        try {
            PlaintextDatabaseMigrator.prepareEncryptedCopy(context, ByteArray(31))
            fail("A key with an invalid length must be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test
    fun migratesAllRowsAndSchemaWithoutReplacingPlaintextSource() {
        createLegacyDatabase()
        val key = validKey()
        val originalHeader = readHeader(source)

        val encryptedCopy = PlaintextDatabaseMigrator.prepareEncryptedCopy(context, key)

        assertNotNull(encryptedCopy)
        assertEquals(staging.absolutePath, encryptedCopy!!.absolutePath)
        assertTrue(source.exists())
        assertTrue(readHeader(source).contentEquals(originalHeader))
        assertTrue(originalHeader.contentEquals(SQLITE_HEADER))
        assertFalse(readHeader(staging).contentEquals(SQLITE_HEADER))
        SQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        ).use { legacy ->
            assertEquals(2L, frameworkScalar(legacy, "SELECT COUNT(*) FROM Installment"))
            assertEquals(9L, frameworkScalar(legacy, "PRAGMA user_version"))
            assertEquals("قسط آزمایشی O'Brien", frameworkText(legacy,
                "SELECT title FROM InstallmentPlan WHERE id = 'plan-1'"))
        }

        CipherSQLiteDatabase.openDatabase(
            staging.absolutePath,
            key.copyOf(),
            null,
            CipherSQLiteDatabase.OPEN_READONLY,
            null
        ).use { database ->
            assertEquals(1L, scalar(database, "SELECT COUNT(*) FROM InstallmentPlan"))
            assertEquals(2L, scalar(database, "SELECT COUNT(*) FROM Installment"))
            assertEquals(1L, scalar(database, "SELECT COUNT(*) FROM SyncOutbox"))
            assertEquals(1L, scalar(database, "SELECT COUNT(*) FROM SyncTombstone"))
            assertEquals(9L, scalar(database, "PRAGMA user_version"))
            assertEquals("قسط آزمایشی O'Brien", text(database,
                "SELECT title FROM InstallmentPlan WHERE id = 'plan-1'"))
            assertEquals("خطای شبکه", text(database,
                "SELECT lastError FROM SyncOutbox WHERE id = 'outbox-1'"))
            assertEquals(1L, scalar(database, "PRAGMA cipher_status"))
            database.rawQuery("PRAGMA cipher_integrity_check", null).use { cursor ->
                assertFalse("SQLCipher page authentication must pass.", cursor.moveToFirst())
            }
            database.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
                assertFalse("Migrated foreign keys must be valid.", cursor.moveToFirst())
            }
        }
    }

    @Test
    fun checkpointsPendingWalAndMigratesLatestCommittedRows() {
        createLegacyDatabase()
        val walDatabase = SQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE
        )
        try {
            assertTrue("WAL mode must be enabled for this scenario.", walDatabase.enableWriteAheadLogging())
            walDatabase.rawQuery("PRAGMA wal_autocheckpoint = 0", null).use { }
            walDatabase.execSQL(
                "UPDATE InstallmentPlan SET title = 'WAL committed title' WHERE id = 'plan-1'"
            )

            val walFile = File(source.parentFile, source.name + "-wal")
            assertTrue("The fixture must contain pending WAL data.", walFile.exists())
            assertTrue("The fixture must contain non-empty WAL data.", walFile.length() > 0L)

            val key = validKey()
            val encryptedCopy = PlaintextDatabaseMigrator.prepareEncryptedCopy(context, key)

            assertNotNull(encryptedCopy)
            assertTrue("The original database must remain present.", source.exists())
            assertEquals(
                "WAL committed title",
                frameworkText(walDatabase, "SELECT title FROM InstallmentPlan WHERE id = 'plan-1'")
            )
            CipherSQLiteDatabase.openDatabase(
                staging.absolutePath,
                key.copyOf(),
                null,
                CipherSQLiteDatabase.OPEN_READONLY,
                null
            ).use { encrypted ->
                assertEquals(
                    "WAL committed title",
                    text(encrypted, "SELECT title FROM InstallmentPlan WHERE id = 'plan-1'")
                )
                assertEquals(1L, scalar(encrypted, "PRAGMA cipher_status"))
            }
        } finally {
            walDatabase.close()
        }
    }

    @Test
    fun failedForeignKeyVerificationRollsBackStagingAndPreservesSource() {
        createLegacyDatabase()
        SQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE
        ).use { legacy ->
            // Foreign-key enforcement is connection-local and defaults to OFF here.
            legacy.execSQL(
                "INSERT INTO Installment(id, planId, sequenceNumber, dueDate, amountMinor) " +
                    "VALUES ('orphan-installment', 'missing-plan', 3, '1405/03/01', 500)"
            )
        }
        val originalHeader = readHeader(source)

        try {
            PlaintextDatabaseMigrator.prepareEncryptedCopy(context, validKey())
            fail("A source containing foreign-key violations must not be accepted.")
        } catch (_: IllegalStateException) {
            // Expected: staging validation detects the orphan row.
        }

        assertTrue("The original database must remain present.", source.exists())
        assertTrue(readHeader(source).contentEquals(originalHeader))
        assertFalse("Failed staging output must be removed.", staging.exists())
        assertFalse(File(staging.parentFile, staging.name + "-wal").exists())
        assertFalse(File(staging.parentFile, staging.name + "-shm").exists())
        SQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        ).use { legacy ->
            assertEquals(
                1L,
                frameworkScalar(
                    legacy,
                    "SELECT COUNT(*) FROM Installment WHERE id = 'orphan-installment'"
                )
            )
            assertEquals(3L, frameworkScalar(legacy, "SELECT COUNT(*) FROM Installment"))
        }
    }

    @Test
    fun simulatedStorageExhaustionDuringExportRemovesStagingAndPreservesSource() {
        createLegacyDatabase()
        val originalHeader = readHeader(source)

        try {
            PlaintextDatabaseMigrator.prepareEncryptedCopyForTest(context, validKey()) { checkpoint ->
                if (checkpoint == PlaintextDatabaseMigrator.MigrationCheckpoint.EXPORT_STARTED) {
                    throw SQLiteFullException("Injected ENOSPC at the SQLCipher export boundary.")
                }
            }
            fail("The injected storage failure must abort migration.")
        } catch (_: SQLiteFullException) {
            // Expected: the failure is injected at the export boundary.
        }

        assertTrue("The plaintext source must remain present.", source.exists())
        assertTrue(readHeader(source).contentEquals(originalHeader))
        assertFalse("Failed staging output must be removed.", staging.exists())
        SQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        ).use { legacy ->
            assertEquals(2L, frameworkScalar(legacy, "SELECT COUNT(*) FROM Installment"))
            assertEquals(
                "قسط آزمایشی O'Brien",
                frameworkText(legacy, "SELECT title FROM InstallmentPlan WHERE id = 'plan-1'")
            )
        }
    }

    @Test
    fun killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched() {
        val testContext = InstrumentationRegistry.getInstrumentation().context
        val testSource = testContext.getDatabasePath(DATABASE_NAME)
        val testStaging = File(testSource.parentFile, testSource.name + STAGING_SUFFIX)
        deleteDatabaseFiles(testSource)
        deleteDatabaseFiles(testStaging)
        createLegacyDatabase(testSource)

        val originalHeader = readHeader(testSource)
        val key = validKey()
        val connected = CountDownLatch(1)
        val startAccepted = CountDownLatch(1)
        val checkpointReached = CountDownLatch(1)
        val workerFailure = AtomicReference<String?>()
        val callbackMessenger = Messenger(object : Handler(Looper.getMainLooper()) {
            override fun handleMessage(message: Message) {
                when (message.what) {
                    MigrationProcessDeathService.MESSAGE_START_ACCEPTED -> startAccepted.countDown()
                    MigrationProcessDeathService.MESSAGE_CHECKPOINT_REACHED -> checkpointReached.countDown()
                    MigrationProcessDeathService.MESSAGE_MIGRATION_FAILED -> {
                        val type =
                            message.data.getString(MigrationProcessDeathService.EXTRA_ERROR_TYPE)
                        val detail =
                            message.data.getString(MigrationProcessDeathService.EXTRA_ERROR_MESSAGE)
                        workerFailure.set(listOfNotNull(type, detail).joinToString(": "))
                        startAccepted.countDown()
                        checkpointReached.countDown()
                    }
                    else -> super.handleMessage(message)
                }
            }
        })
        var workerMessenger: Messenger? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?) {
                workerMessenger = Messenger(service)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                workerMessenger = null
            }
        }
        var serviceBound = false

        try {
            serviceBound = testContext.bindService(
                Intent(testContext, MigrationProcessDeathService::class.java),
                connection,
                Context.BIND_AUTO_CREATE
            )
            assertTrue("Migration worker service could not be bound.", serviceBound)
            assertTrue(
                "Migration worker service did not connect.",
                connected.await(PROCESS_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            )

            val worker = requireNotNull(workerMessenger) {
                "Migration worker Messenger was not provided."
            }
            val startMessage = Message.obtain(
                null,
                MigrationProcessDeathService.MESSAGE_START
            ).apply {
                replyTo = callbackMessenger
                data = Bundle().apply {
                    putByteArray(MigrationProcessDeathService.EXTRA_KEY, key)
                    putString(MigrationProcessDeathService.EXTRA_SOURCE_PATH, testSource.absolutePath)
                }
            }
            worker.send(startMessage)

            assertTrue(
                "Worker did not acknowledge MESSAGE_START. Failure: ${workerFailure.get()}",
                startAccepted.await(PROCESS_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            )
            assertNull("Migration worker failed: ${workerFailure.get()}", workerFailure.get())
            assertTrue(
                "Worker did not reach the encrypted staging checkpoint. Failure: ${workerFailure.get()}",
                checkpointReached.await(PROCESS_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            )
            assertNull("Migration worker failed: ${workerFailure.get()}", workerFailure.get())
            assertTrue("The staging file should exist before the worker is killed.", testStaging.exists())

            worker.send(Message.obtain(null, MigrationProcessDeathService.MESSAGE_KILL))

            val processDeadline = SystemClock.elapsedRealtime() + PROCESS_TIMEOUT_MS
            var workerStillRunning = true
            while (workerStillRunning && SystemClock.elapsedRealtime() < processDeadline) {
                workerStillRunning = (testContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
                    .runningAppProcesses
                    ?.any { it.processName == testContext.packageName + ":migration_worker" } == true
                if (workerStillRunning) SystemClock.sleep(50)
            }
            assertFalse("Dedicated migration worker process must terminate.", workerStillRunning)

            assertTrue("The original database must survive process death.", testSource.exists())
            assertTrue(readHeader(testSource).contentEquals(originalHeader))
            SQLiteDatabase.openDatabase(
                testSource.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            ).use { legacy ->
                assertEquals(2L, frameworkScalar(legacy, "SELECT COUNT(*) FROM Installment"))
                assertEquals(
                    "قسط آزمایشی O'Brien",
                    frameworkText(legacy, "SELECT title FROM InstallmentPlan WHERE id = 'plan-1'")
                )
            }
        } finally {
            if (serviceBound) {
                testContext.unbindService(connection)
            }
            deleteDatabaseFiles(testSource)
            deleteDatabaseFiles(testStaging)
        }
    }

    @Test
    fun sqlDelightDriverFactoryCreatesAnEncryptedDatabase() {
        val databaseName = "sqlcipher-factory-instrumentation.db"
        context.deleteDatabase(databaseName)
        val key = validKey()
        val driver = SqlCipherDriverFactory.create(context, databaseName, key)
        try {
            val database = GhestYarDatabase(driver)
            assertTrue(database.planQueries.selectPlans().executeAsList().isEmpty())
        } finally {
            driver.close()
        }

        val databaseFile = context.getDatabasePath(databaseName)
        assertTrue(databaseFile.exists())
        assertFalse(readHeader(databaseFile).contentEquals(SQLITE_HEADER))
        CipherSQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            key.copyOf(),
            null,
            CipherSQLiteDatabase.OPEN_READONLY,
            null
        ).use { encrypted ->
            assertEquals(0L, scalar(encrypted, "SELECT COUNT(*) FROM InstallmentPlan"))
            assertEquals(1L, scalar(encrypted, "PRAGMA cipher_status"))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun encryptedCopyCannotBeOpenedWithAnotherKey() {
        createLegacyDatabase()
        val key = validKey()
        assertNotNull(PlaintextDatabaseMigrator.prepareEncryptedCopy(context, key))

        val wrongKey = validKey()
        try {
            CipherSQLiteDatabase.openDatabase(
                staging.absolutePath,
                wrongKey,
                null,
                CipherSQLiteDatabase.OPEN_READONLY,
                null
            ).use {
                fail("Encrypted database must reject an unrelated key.")
            }
        } catch (_: Exception) {
            // Expected: SQLCipher cannot authenticate/decrypt the database with a wrong key.
        }
    }

    @Test
    fun refusesToOverwriteAnExistingStagingFile() {
        createLegacyDatabase()
        staging.parentFile?.mkdirs()
        FileOutputStream(staging).use { it.write(STAGING_SENTINEL) }

        try {
            PlaintextDatabaseMigrator.prepareEncryptedCopy(context, validKey())
            fail("An existing staging file must not be overwritten.")
        } catch (_: IllegalStateException) {
            // Expected.
        }

        assertTrue(staging.readBytes().contentEquals(STAGING_SENTINEL))
        assertTrue(readHeader(source).contentEquals(SQLITE_HEADER))
    }

    @Test
    fun rejectsCorruptSQLiteSourceWithoutCreatingStagingCopy() {
        source.parentFile?.mkdirs()
        FileOutputStream(source).use { it.write(SQLITE_HEADER) }
        val originalBytes = source.readBytes()

        try {
            PlaintextDatabaseMigrator.prepareEncryptedCopy(context, validKey())
            fail("A truncated SQLite database must be rejected.")
        } catch (_: Exception) {
            // Expected: SQLite cannot open a header-only database.
        }

        assertTrue(source.readBytes().contentEquals(originalBytes))
        assertFalse(staging.exists())
    }

    @Test
    fun rejectsUnexpectedSourceAndLeavesItUntouched() {
        source.parentFile?.mkdirs()
        val unexpected = "not a SQLite database".toByteArray()
        FileOutputStream(source).use { it.write(unexpected) }

        try {
            PlaintextDatabaseMigrator.prepareEncryptedCopy(context, validKey())
            fail("An unexpected database format must be rejected.")
        } catch (_: IllegalStateException) {
            // Expected.
        }

        assertTrue(source.readBytes().contentEquals(unexpected))
        assertFalse(staging.exists())
    }

    private fun createLegacyDatabase(targetFile: File = source) {
        val databaseDirectory = requireNotNull(targetFile.parentFile)
        check(databaseDirectory.isDirectory || databaseDirectory.mkdirs()) {
            "Could not create the test database directory."
        }
        SQLiteDatabase.openOrCreateDatabase(targetFile.absolutePath, null).use { database ->
            database.execSQL("PRAGMA foreign_keys = ON")
            database.execSQL(
                "CREATE TABLE InstallmentPlan (" +
                    "id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, bankName TEXT, " +
                    "accountIdentifier TEXT, firstDueDate TEXT NOT NULL, currencyCode TEXT NOT NULL, " +
                    "installmentCount INTEGER, defaultAmountMinor INTEGER, " +
                    "isArchived INTEGER NOT NULL DEFAULT 0, modifiedAt INTEGER NOT NULL DEFAULT 0, " +
                    "modifiedByDeviceId TEXT NOT NULL DEFAULT '', createdDate TEXT)"
            )
            database.execSQL(
                "CREATE TABLE Installment (" +
                    "id TEXT NOT NULL PRIMARY KEY, planId TEXT NOT NULL " +
                    "REFERENCES InstallmentPlan(id) ON DELETE CASCADE, " +
                    "sequenceNumber INTEGER NOT NULL, dueDate TEXT NOT NULL, " +
                    "amountMinor INTEGER NOT NULL, isPaid INTEGER NOT NULL DEFAULT 0, " +
                    "modifiedAt INTEGER NOT NULL DEFAULT 0, modifiedByDeviceId TEXT NOT NULL DEFAULT '')"
            )
            database.execSQL(
                "CREATE TABLE SyncOutbox (" +
                    "id TEXT NOT NULL PRIMARY KEY, entityType TEXT NOT NULL, entityId TEXT NOT NULL, " +
                    "parentId TEXT, operation TEXT NOT NULL, modifiedAt INTEGER NOT NULL, " +
                    "modifiedByDeviceId TEXT NOT NULL, createdAt INTEGER NOT NULL, " +
                    "attemptCount INTEGER NOT NULL DEFAULT 0, nextAttemptAt INTEGER, lastError TEXT)"
            )
            database.execSQL(
                "CREATE TABLE SyncTombstone (" +
                    "entityType TEXT NOT NULL, entityId TEXT NOT NULL, parentId TEXT, " +
                    "deletedAt INTEGER NOT NULL, deletedByDeviceId TEXT NOT NULL, acknowledgedAt INTEGER, " +
                    "PRIMARY KEY(entityType, entityId))"
            )
            database.execSQL(
                "CREATE INDEX SyncOutbox_nextAttemptAt_createdAt " +
                    "ON SyncOutbox(nextAttemptAt, createdAt)"
            )
            database.execSQL(
                "CREATE INDEX SyncTombstone_acknowledgedAt ON SyncTombstone(acknowledgedAt)"
            )
            database.execSQL(
                "INSERT INTO InstallmentPlan(id, title, firstDueDate, currencyCode, installmentCount, defaultAmountMinor) " +
                    "VALUES ('plan-1', 'قسط آزمایشی O''Brien', '1405/01/01', 'IRR', 2, 1250000)"
            )
            database.execSQL(
                "INSERT INTO Installment(id, planId, sequenceNumber, dueDate, amountMinor) " +
                    "VALUES ('installment-1', 'plan-1', 1, '1405/01/01', 1250000)"
            )
            database.execSQL(
                "INSERT INTO Installment(id, planId, sequenceNumber, dueDate, amountMinor, isPaid) " +
                    "VALUES ('installment-2', 'plan-1', 2, '1405/02/01', 1250000, 1)"
            )
            database.execSQL(
                "INSERT INTO SyncOutbox(id, entityType, entityId, operation, modifiedAt, " +
                    "modifiedByDeviceId, createdAt, lastError) " +
                    "VALUES ('outbox-1', 'plan', 'plan-1', 'update', 100, 'device-1', 101, 'خطای شبکه')"
            )
            database.execSQL(
                "INSERT INTO SyncTombstone(entityType, entityId, deletedAt, deletedByDeviceId) " +
                    "VALUES ('installment', 'deleted-1', 200, 'device-1')"
            )
            database.execSQL("PRAGMA user_version = 9")
        }
    }

    private fun frameworkScalar(database: SQLiteDatabase, query: String): Long =
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getLong(0)
        }

    private fun frameworkText(database: SQLiteDatabase, query: String): String =
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getString(0)
        }

    private fun scalar(database: CipherSQLiteDatabase, query: String): Long =
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getLong(0)
        }

    private fun text(database: CipherSQLiteDatabase, query: String): String =
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getString(0)
        }

    private fun validKey(): ByteArray = ByteArray(KEY_SIZE).also(SecureRandom()::nextBytes)

    private fun readHeader(file: File): ByteArray {
        val bytes = ByteArray(SQLITE_HEADER.size)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < bytes.size) {
                val count = input.read(bytes, offset, bytes.size - offset)
                check(count > 0)
                offset += count
            }
        }
        return bytes
    }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        File(file.parentFile, file.name + "-wal").delete()
        File(file.parentFile, file.name + "-shm").delete()
        File(file.parentFile, file.name + "-journal").delete()
    }

    private companion object {
        const val DATABASE_NAME = "ghestyar.db"
        const val STAGING_SUFFIX = ".sqlcipher-staging"
        const val KEY_SIZE = 32
        val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        val STAGING_SENTINEL = "do-not-overwrite".toByteArray()
        const val PROCESS_TIMEOUT_MS = 15_000L
    }
}
