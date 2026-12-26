package com.alfamaniya.ghestyar.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Owns the selected destination and the return destination for editing. */
class AppNavigationState(initialScreen: AppScreen = AppScreen.HOME) {
    var currentScreen by mutableStateOf(initialScreen)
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
        currentScreen = if (currentScreen == AppScreen.EDIT) editReturnScreen
        else currentScreen.backTarget()
    }
}
