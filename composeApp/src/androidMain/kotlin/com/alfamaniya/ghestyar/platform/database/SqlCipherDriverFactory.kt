package com.alfamaniya.ghestyar.platform.database

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.cash.sqldelight.db.SqlDriver
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Creates the SQLDelight Android driver backed by SQLCipher.
 *
 * The production database is not switched to this driver until the staged migration has
 * instrumentation coverage and a verified activation/rollback path.
 */
object SqlCipherDriverFactory {
    @Synchronized
    fun create(
        context: Context,
        databaseName: String,
        databaseKey: ByteArray
    ): SqlDriver {
        require(databaseKey.size == DATABASE_KEY_SIZE_BYTES) {
            "Invalid database encryption key."
        }
        System.loadLibrary(SQLCIPHER_NATIVE_LIBRARY)

        val passphrase = databaseKey.copyOf()
        return try {
            val openHelperFactory = SupportOpenHelperFactory(passphrase)
            AndroidSqliteDriver(
                schema = GhestYarDatabase.Schema,
                context = context.applicationContext,
                name = databaseName,
                factory = openHelperFactory
            )
        } catch (failure: Exception) {
            passphrase.fill(0)
            throw failure
        }
    }

    private const val DATABASE_KEY_SIZE_BYTES = 32
    private const val SQLCIPHER_NATIVE_LIBRARY = "sqlcipher"
}
