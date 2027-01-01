package com.alfamaniya.ghestyar.platform.database

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase as CipherSQLiteDatabase
import java.io.File
import java.io.FileInputStream

/**
 * Builds and verifies an encrypted staging copy of the legacy plaintext database.
 *
 * The copy operation never replaces or deletes the source database. Activation is performed
 * separately, only after the staging database has been checkpointed and verified.
 */
object PlaintextDatabaseMigrator {
    private const val DATABASE_NAME = "ghestyar.db"
    private const val STAGING_SUFFIX = ".sqlcipher-staging"
    private const val PLAINTEXT_ALIAS = "plaintext"

    @Synchronized
    fun prepareEncryptedCopy(context: Context, databaseKey: ByteArray): File? =
        prepareEncryptedCopyInternal(context, databaseKey, null)

    @Synchronized
    fun hasLegacyPlaintextDatabase(context: Context): Boolean {
        val source = context.getDatabasePath(DATABASE_NAME)
        return source.exists() && source.length() > 0L && isPlaintextSQLite(source)
    }

    /** Atomically activates a verified staging copy and retains the plaintext source for recovery. */
    @Synchronized
    fun activateEncryptedCopy(context: Context, staging: File): Boolean {
        val source = context.getDatabasePath(DATABASE_NAME)
        check(staging.exists() && staging.length() > 0L) {
            "Encrypted database staging copy is missing."
        }
        check(staging.parentFile == source.parentFile) {
            "Encrypted database staging copy is outside the application database directory."
        }

        val backup = File(source.parentFile, source.name + ".plaintext-backup")
        check(!backup.exists()) {
            "An earlier plaintext backup already exists; refusing to activate again."
        }

        if (!source.renameTo(backup)) {
            throw IllegalStateException("Could not preserve the plaintext database before activation.")
        }

        return try {
            if (!staging.renameTo(source)) {
                throw IllegalStateException("Could not activate the encrypted database staging copy.")
            }
            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                File(source.absolutePath + suffix).delete()
            }
            true
        } catch (failure: Exception) {
            if (backup.exists() && !source.exists()) {
                check(backup.renameTo(source)) {
                    "Could not restore the plaintext database after activation failure."
                }
            }
            staging.delete()
            throw failure
        }
    }

    /** Internal fault-injection seam used only by instrumentation tests. */
    @Synchronized
    internal fun prepareEncryptedCopyForTest(
        context: Context,
        databaseKey: ByteArray,
        checkpoint: (MigrationCheckpoint) -> Unit
    ): File? = prepareEncryptedCopyInternal(context, databaseKey, checkpoint)

    private fun prepareEncryptedCopyInternal(
        context: Context,
        databaseKey: ByteArray,
        checkpoint: ((MigrationCheckpoint) -> Unit)?
    ): File? {
        require(databaseKey.size == DATABASE_KEY_SIZE_BYTES) {
            "Invalid database encryption key."
        }

        System.loadLibrary(SQLCIPHER_NATIVE_LIBRARY)

        val source = context.getDatabasePath(DATABASE_NAME)
        if (!source.exists() || source.length() == 0L) return null

        check(isPlaintextSQLite(source)) {
            "Database format is not the expected legacy plaintext SQLite format."
        }

        val staging = File(source.parentFile, source.name + STAGING_SUFFIX)
        check(!staging.exists()) {
            "An earlier encrypted staging file exists; refusing to overwrite it."
        }

        try {
            checkpointSource(source)
            exportToEncryptedStaging(source, staging, databaseKey, checkpoint)
            verifyEncryptedStaging(source, staging, databaseKey)
            check(!isPlaintextSQLite(staging)) {
                "Encrypted staging database still has a plaintext SQLite header."
            }
            return staging
        } catch (failure: Exception) {
            CipherSQLiteDatabase.deleteDatabase(staging)
            throw failure
        }
    }

    private fun isPlaintextSQLite(file: File): Boolean {
        val header = ByteArray(SQLITE_HEADER.size)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < header.size) {
                val count = input.read(header, offset, header.size - offset)
                if (count < 0) return false
                offset += count
            }
        }
        return header.contentEquals(SQLITE_HEADER)
    }

    private fun checkpointSource(source: File) {
        FrameworkSQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            FrameworkSQLiteDatabase.OPEN_READWRITE,
            DatabaseErrorHandler {
                // Never let SQLite's default corruption handler delete the user's source file.
            }
        ).use { database ->
            database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                check(
                    cursor.moveToFirst() &&
                        cursor.getInt(0) == 0 &&
                        cursor.getInt(1) == cursor.getInt(2)
                ) {
                    "Could not fully checkpoint the existing database safely."
                }
            }
            database.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                check(cursor.moveToFirst() && cursor.getString(0) == "ok") {
                    "The existing database failed its integrity check."
                }
            }
        }
    }

    private fun exportToEncryptedStaging(
        source: File,
        staging: File,
        databaseKey: ByteArray,
        checkpoint: ((MigrationCheckpoint) -> Unit)?
    ) {
        val stagingKey = databaseKey.copyOf()
        val encryptedDatabase = try {
            CipherSQLiteDatabase.openOrCreateDatabase(
                staging,
                stagingKey,
                null,
                null,
                null
            )
        } finally {
            stagingKey.fill(0)
        }

        encryptedDatabase.use { encrypted ->
            checkpoint?.invoke(MigrationCheckpoint.STAGING_DATABASE_OPENED)
            encrypted.execSQL(
                "ATTACH DATABASE ? AS $PLAINTEXT_ALIAS KEY ''",
                arrayOf<Any>(source.absolutePath)
            )
            try {
                checkpoint?.invoke(MigrationCheckpoint.EXPORT_STARTED)
                encrypted.rawQuery(
                    "SELECT sqlcipher_export('main', '$PLAINTEXT_ALIAS')",
                    null
                ).use { cursor ->
                    check(cursor.moveToFirst() && cursor.getInt(0) == 0) {
                        "SQLCipher could not export the plaintext database."
                    }
                }

                val sourceVersion = readInt(encrypted, "PRAGMA $PLAINTEXT_ALIAS.user_version")
                encrypted.execSQL("PRAGMA main.user_version = $sourceVersion")
                verifyIntegrity(encrypted, "main")
                verifyForeignKeys(encrypted, "main")
                verifyMatchingTablesAndRows(encrypted)
            } finally {
                encrypted.execSQL("DETACH DATABASE $PLAINTEXT_ALIAS")
            }
        }
    }

    private fun verifyEncryptedStaging(
        source: File,
        staging: File,
        databaseKey: ByteArray
    ) {
        val verificationKey = databaseKey.copyOf()
        val encryptedDatabase = try {
            CipherSQLiteDatabase.openDatabase(
                staging.absolutePath,
                verificationKey,
                null,
                CipherSQLiteDatabase.OPEN_READONLY,
                null
            )
        } finally {
            verificationKey.fill(0)
        }

        encryptedDatabase.use { encrypted ->
            verifyIntegrity(encrypted, "main")
            verifyForeignKeys(encrypted, "main")
            encrypted.execSQL(
                "ATTACH DATABASE ? AS $PLAINTEXT_ALIAS KEY ''",
                arrayOf<Any>(source.absolutePath)
            )
            try {
                verifyMatchingTablesAndRows(encrypted)
                val sourceVersion = readInt(encrypted, "PRAGMA $PLAINTEXT_ALIAS.user_version")
                val encryptedVersion = readInt(encrypted, "PRAGMA main.user_version")
                check(sourceVersion == encryptedVersion) {
                    "Database schema version changed during encryption export."
                }
            } finally {
                encrypted.execSQL("DETACH DATABASE $PLAINTEXT_ALIAS")
            }
        }
    }

    private fun verifyIntegrity(database: CipherSQLiteDatabase, schema: String) {
        database.rawQuery("PRAGMA $schema.integrity_check", null).use { cursor ->
            check(cursor.moveToFirst() && cursor.getString(0) == "ok") {
                "Encrypted database failed its integrity check."
            }
        }
        if (schema == "main") {
            database.rawQuery("PRAGMA main.cipher_status", null).use { cursor ->
                check(cursor.moveToFirst() && cursor.getInt(0) == 1) {
                    "Database connection is not confirmed as SQLCipher-encrypted."
                }
            }
            database.rawQuery("PRAGMA main.cipher_integrity_check", null).use { cursor ->
                check(!cursor.moveToFirst()) {
                    "Encrypted database page authentication failed."
                }
            }
        }
    }

    private fun verifyForeignKeys(database: CipherSQLiteDatabase, schema: String) {
        database.rawQuery("PRAGMA $schema.foreign_key_check", null).use { cursor ->
            check(!cursor.moveToFirst()) {
                "Database contains foreign-key violations."
            }
        }
    }

    private fun verifyMatchingTablesAndRows(database: CipherSQLiteDatabase) {
        val sourceTables = readTableNames(database, PLAINTEXT_ALIAS)
        val encryptedTables = readTableNames(database, "main")
        check(sourceTables == encryptedTables) {
            "Database table definitions differ after encryption export."
        }

        sourceTables.forEach { table ->
            val safeTable = table.replace("\"", "\"\"")
            val sourceTable = "$PLAINTEXT_ALIAS.\"$safeTable\""
            val encryptedTable = "main.\"$safeTable\""
            val sourceCount = readLong(database, "SELECT COUNT(*) FROM $sourceTable")
            val encryptedCount = readLong(database, "SELECT COUNT(*) FROM $encryptedTable")
            check(sourceCount == encryptedCount) {
                "Database row counts differ after encryption export."
            }
            check(
                readLong(
                    database,
                    "SELECT EXISTS(SELECT * FROM $sourceTable EXCEPT SELECT * FROM $encryptedTable)"
                ) == 0L &&
                    readLong(
                        database,
                        "SELECT EXISTS(SELECT * FROM $encryptedTable EXCEPT SELECT * FROM $sourceTable)"
                    ) == 0L
            ) {
                "Database row contents differ after encryption export."
            }
        }

        val sourceSchema = "$PLAINTEXT_ALIAS.sqlite_master"
        val encryptedSchema = "main.sqlite_master"
        check(
            readLong(
                database,
                "SELECT EXISTS(" +
                    "SELECT type, name, tbl_name, sql FROM $sourceSchema " +
                    "WHERE name NOT LIKE 'sqlite_%' " +
                    "EXCEPT " +
                    "SELECT type, name, tbl_name, sql FROM $encryptedSchema " +
                    "WHERE name NOT LIKE 'sqlite_%'" +
                    ")"
            ) == 0L &&
                readLong(
                    database,
                    "SELECT EXISTS(" +
                        "SELECT type, name, tbl_name, sql FROM $encryptedSchema " +
                        "WHERE name NOT LIKE 'sqlite_%' " +
                        "EXCEPT " +
                        "SELECT type, name, tbl_name, sql FROM $sourceSchema " +
                        "WHERE name NOT LIKE 'sqlite_%'" +
                        ")"
                ) == 0L
        ) {
            "Database schema objects differ after encryption export."
        }
    }

    private fun readTableNames(database: CipherSQLiteDatabase, schema: String): List<String> {
        val names = mutableListOf<String>()
        database.rawQuery(
            "SELECT name FROM $schema.sqlite_master " +
                "WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) names += cursor.getString(0)
        }
        return names
    }

    private fun readInt(database: CipherSQLiteDatabase, query: String): Int =
        readLong(database, query).toInt()

    private fun readLong(database: CipherSQLiteDatabase, query: String): Long {
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst()) { "Database verification query returned no result." }
            return cursor.getLong(0)
        }
    }

    internal enum class MigrationCheckpoint {
        STAGING_DATABASE_OPENED,
        EXPORT_STARTED
    }

    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private const val DATABASE_KEY_SIZE_BYTES = 32
    private const val SQLCIPHER_NATIVE_LIBRARY = "sqlcipher"
}
