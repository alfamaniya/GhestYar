package com.alfamaniya.ghestyar.platform.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.cash.sqldelight.db.SqlDriver
import com.alfamaniya.ghestyar.database.BackupRestoreTriggerInstaller
import com.alfamaniya.ghestyar.database.FinancialLedgerTriggerInstaller
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Creates the SQLDelight Android driver backed by SQLCipher.
 *
 * The in-memory passphrase copy is cleared as soon as the helper opens its first connection,
 * and again when the helper closes.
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
            val cipherFactory = SupportOpenHelperFactory(passphrase)
            val wipingFactory = object : SupportSQLiteOpenHelper.Factory {
                override fun create(
                    configuration: SupportSQLiteOpenHelper.Configuration
                ): SupportSQLiteOpenHelper {
                    val delegate = cipherFactory.create(configuration)
                    return object : SupportSQLiteOpenHelper by delegate {
                        override val writableDatabase: SupportSQLiteDatabase
                            get() = try {
                                delegate.writableDatabase
                            } finally {
                                passphrase.fill(0)
                            }

                        override val readableDatabase: SupportSQLiteDatabase
                            get() = try {
                                delegate.readableDatabase
                            } finally {
                                passphrase.fill(0)
                            }

                        override fun close() {
                            try {
                                delegate.close()
                            } finally {
                                passphrase.fill(0)
                            }
                        }
                    }
                }
            }

            val driver = AndroidSqliteDriver(
                schema = GhestYarDatabase.Schema,
                context = context.applicationContext,
                name = databaseName,
                factory = wipingFactory,
                callback = object : AndroidSqliteDriver.Callback(GhestYarDatabase.Schema) {
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        db.setForeignKeyConstraintsEnabled(true)
                    }
                }
            )
            FinancialLedgerTriggerInstaller.install(driver)
            BackupRestoreTriggerInstaller.install(driver)
            driver
        } catch (failure: Exception) {
            passphrase.fill(0)
            throw failure
        }
    }

    private const val DATABASE_KEY_SIZE_BYTES = 32
    private const val SQLCIPHER_NATIVE_LIBRARY = "sqlcipher"
}
