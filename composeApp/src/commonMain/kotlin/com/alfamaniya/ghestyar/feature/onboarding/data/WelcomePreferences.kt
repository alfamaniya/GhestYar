package com.alfamaniya.ghestyar.feature.onboarding.data

/** Stores whether the one-time welcome screen has been completed. */
interface WelcomePreferences {
    fun hasCompletedWelcome(): Boolean
    fun markWelcomeCompleted()
}
