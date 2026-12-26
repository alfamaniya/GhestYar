package com.alfamaniya.ghestyar.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Owns the selected top-level destination and the return destination for editing.
 * UI rendering remains in MainScreen; this class only coordinates navigation state.
 */
class AppNavigationState {
    var currentScreen by mutableStateOf(AppScreen.HOME)
        private set

    private var editReturnScreen by mutableStateOf(AppScreen.ROWS)

    fun navigateTo(destination: AppScreen) {
        currentScreen = destination
    }

    fun openEditor(returnTo: AppScreen) {
        editReturnScreen = returnTo
        currentScreen = AppScreen.EDIT
    }

    fun finishEditing() {
        currentScreen = editReturnScreen
    }

    fun goBack() {
        currentScreen = if (currentScreen == AppScreen.EDIT) {
            editReturnScreen
        } else {
            currentScreen.backTarget()
        }
    }
}
