package com.alfamaniya.ghestyar.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Owns the selected destination and stable selections for multi-step screens. */
class AppNavigationState(initialScreen: AppScreen = AppScreen.HOME) {
    var currentScreen by mutableStateOf(initialScreen)
        private set

    var selectedHelpArticleId by mutableStateOf<String?>(null)
        private set

    /** Persists the calendar month/day selection while opening and leaving day details. */
    var selectedCalendarDate by mutableStateOf<String?>(null)
        private set

    /** Date currently being displayed by the dedicated calendar day screen. */
    var selectedCalendarDayDate by mutableStateOf<String?>(null)
        private set

    private var editReturnScreen by mutableStateOf(AppScreen.ROWS)

    fun navigateTo(destination: AppScreen) {
        if (destination != AppScreen.HELP) selectedHelpArticleId = null
        currentScreen = destination
    }

    fun updateCalendarDate(date: String) {
        selectedCalendarDate = date
    }

    fun openCalendarDay(date: String) {
        selectedCalendarDate = date
        selectedCalendarDayDate = date
        currentScreen = AppScreen.CALENDAR_DAY
    }

    /** Opens the help index when articleId is null, or a stable article deep link otherwise. */
    fun openHelp(articleId: String? = null) {
        selectedHelpArticleId = articleId
        currentScreen = AppScreen.HELP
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
        if (currentScreen != AppScreen.HELP) selectedHelpArticleId = null
    }
}
