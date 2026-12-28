package com.alfamaniya.ghestyar.backup

import android.content.Context

/** Persisted connection state, so results survive activity pauses and restarts. */
class BackupStatus(context: Context) {
    private val preferences = context.getSharedPreferences("drive_backup_v2", Context.MODE_PRIVATE)

    var connected: Boolean
        get() = preferences.getBoolean("connected", false)
        set(value) { preferences.edit().putBoolean("connected", value).apply() }

    var automatic: Boolean
        get() = preferences.getBoolean("automatic", false)
        set(value) { preferences.edit().putBoolean("automatic", value).apply() }

    var googleAccountName: String?
        get() = preferences.getString("google_account_name", null)
        set(value) { preferences.edit().putString("google_account_name", value).apply() }

    var lastBackupAt: Long
        get() = preferences.getLong("last_backup_at", 0L)
        set(value) { preferences.edit().putLong("last_backup_at", value).apply() }

    var error: String?
        get() = preferences.getString("error", null)
        set(value) { preferences.edit().putString("error", value).apply() }

    fun clear() {
        preferences.edit().clear().apply()
    }
}
