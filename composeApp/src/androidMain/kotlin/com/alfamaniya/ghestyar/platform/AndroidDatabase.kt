package com.alfamaniya.ghestyar.platform

import android.content.Context
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.platform.database.PlaintextDatabaseMigrator
import com.alfamaniya.ghestyar.platform.database.SqlCipherDriverFactory
import com.alfamaniya.ghestyar.platform.security.DatabaseKeyManager

/** One database connection shared by the UI and the backup code. */
object AndroidDatabase {
    private var instance: GhestYarDatabase? = null

    @Synchronized
    fun get(context: Context): GhestYarDatabase {
        instance?.let { return it }
        val appContext = context.applicationContext
        val databaseKey = DatabaseKeyManager(appContext).getOrCreateDatabaseKey()
        return try {
            if (PlaintextDatabaseMigrator.hasLegacyPlaintextDatabase(appContext)) {
                val staging = PlaintextDatabaseMigrator.prepareEncryptedCopy(appContext, databaseKey)
                    ?: throw IllegalStateException("Legacy plaintext database exists but encrypted staging copy could not be prepared.")
                PlaintextDatabaseMigrator.activateEncryptedCopy(appContext, staging)
            }
            GhestYarDatabase(
                SqlCipherDriverFactory.create(appContext, DATABASE_NAME, databaseKey)
            ).also { instance = it }
        } finally {
            databaseKey.fill(0)
        }
    }

    private const val DATABASE_NAME = "ghestyar.db"
}
