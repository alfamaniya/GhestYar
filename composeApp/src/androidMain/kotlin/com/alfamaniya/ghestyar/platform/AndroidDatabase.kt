package com.alfamaniya.ghestyar.platform

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.database.GhestYarDatabase

/** One database connection shared by the UI and the backup code. */
object AndroidDatabase {
    private var instance: GhestYarDatabase? = null

    @Synchronized
    fun get(context: Context): GhestYarDatabase = instance ?: GhestYarDatabase(
        AndroidSqliteDriver(GhestYarDatabase.Schema, context.applicationContext, "ghestyar.db")
    ).also { instance = it }
}
