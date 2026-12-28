package com.alfamaniya.ghestyar

import android.content.Context
import com.alfamaniya.ghestyar.feature.onboarding.data.WelcomePreferences

/** Persists the first-run welcome completion locally on Android. */
class AndroidWelcomePreferences(context: Context) : WelcomePreferences {
    private val preferences = context.getSharedPreferences("ghestyar_app", Context.MODE_PRIVATE)

    override fun hasCompletedWelcome(): Boolean =
        preferences.getBoolean(KEY_WELCOME_COMPLETED, false)

    override fun markWelcomeCompleted() {
        preferences.edit().putBoolean(KEY_WELCOME_COMPLETED, true).apply()
    }

    private companion object {
        const val KEY_WELCOME_COMPLETED = "welcome_completed"
    }
}
