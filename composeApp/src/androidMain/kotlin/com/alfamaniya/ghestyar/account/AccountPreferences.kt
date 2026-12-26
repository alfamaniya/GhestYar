package com.alfamaniya.ghestyar.account

import android.content.Context

/** Persists the user's selected access mode independently from installment data. */
class AccountPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    val accessMode: String?
        get() = preferences.getString(KEY_ACCESS_MODE, null)

    fun selectLocalMode() {
        preferences.edit().putString(KEY_ACCESS_MODE, MODE_LOCAL).apply()
    }

    fun selectGoogleMode() {
        preferences.edit().putString(KEY_ACCESS_MODE, MODE_GOOGLE).apply()
    }

    private companion object {
        const val FILE_NAME = "ghestyar_account"
        const val KEY_ACCESS_MODE = "access_mode"
        const val MODE_LOCAL = "local"
        const val MODE_GOOGLE = "google"
    }
}
