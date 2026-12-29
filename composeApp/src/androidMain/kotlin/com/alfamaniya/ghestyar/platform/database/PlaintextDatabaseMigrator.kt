package com.alfamaniya.ghestyar.platform.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase as CipherSQLiteDatabase
import java.io.File
import java.io.FileInputStream

/**
 * Builds and verifies an encrypted staging copy of the legacy plaintext database.
 *
 * This operation intentionally never replaces or deletes the source database. The caller must
 * keep the application database closed while preparing the copy. Activation is a separate,
 * future step after instrumentation tests prove data preservation and rollback behaviour.
 */
object PlaintextDatabaseMigrator {
    private const val DATABASE_NAME = "ghestyar.db"
    private const val STAGING_SUFFIX = ".sqlcipher-staging"
    private const val PLAINTEXT_ALIAS = "plaintext"

    @Synchronized
    fun prepareEncryptedCopy(context: Context, databaseKey: ByteArray): File? {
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
            exportToEncryptedStaging(source, staging, databaseKey)
            verifyEncryptedStaging(source, staging, databaseKey)
            return staging
        } catch (failure: Exception) {
            CipherSQLiteDatabase.deleteDatabase(staging)
            throw failure
        }
    }

    private fun isPlaintextSQLite(file: File): Boolean {
        val header = ByteArray(SQLITE_HEADER.size)
        FileInputStream(file).use { input ->
            if (input.read(header) != header.size) return false
        }
        return header.contentEquals(SQLITE_HEADER)
    }

    private fun checkpointSource(source: File) {
        FrameworkSQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            FrameworkSQLiteDatabase.OPEN_READWRITE
        ).use { database ->
            database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                check(cursor.moveToFirst() && cursor.getInt(0) == 0) {
                    "Could not checkpoint the existing database safely."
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
        databaseKey: ByteArray
    ) {
        CipherSQLiteDatabase.openOrCreateDatabase(
            staging,
            databaseKey.copyOf(),
            null,
            null,
            null
        ).use { encrypted ->
            encrypted.execSQL(
                "ATTACH DATABASE ? AS $PLAINTEXT_ALIAS KEY ''",
                arrayOf<Any>(source.absolutePath)
            )
            try {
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
        CipherSQLiteDatabase.openDatabase(
            staging.absolutePath,
            databaseKey.copyOf(),
            null,
            CipherSQLiteDatabase.OPEN_READONLY,
            null
        ).use { encrypted ->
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
            val sourceCount = readLong(
                database,
                "SELECT COUNT(*) FROM $PLAINTEXT_ALIAS.\"$safeTable\""
            )
            val encryptedCount = readLong(
                database,
                "SELECT COUNT(*) FROM main.\"$safeTable\""
            )
            check(sourceCount == encryptedCount) {
                "Database row counts differ after encryption export."
            }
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

    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private const val DATABASE_KEY_SIZE_BYTES = 32
    private const val SQLCIPHER_NATIVE_LIBRARY = "sqlcipher"
}
