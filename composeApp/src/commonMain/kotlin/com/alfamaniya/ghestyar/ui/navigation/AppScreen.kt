package com.alfamaniya.ghestyar.ui.navigation

/**
 * Top-level destinations and their presentation metadata.
 *
 * Kept independent from MainScreen so navigation labels and bottom-tab grouping
 * have one owner without changing the existing navigation behavior.
 */
enum class AppScreen {
    HOME, PLANS, ADD, ROWS, EDIT, ABOUT, SETTINGS, COLOR_SETTINGS, CALENDAR, ALL_INSTALLMENTS, BACKUP;

    fun title(planTitle: String?): String = when (this) {
        HOME -> "قسط‌یار"
        PLANS -> "مجموعه‌های اقساط"
        ADD -> "افزودن اقساط"
        ROWS -> planTitle ?: "فهرست اقساط"
        EDIT -> "ویرایش قسط"
        ABOUT -> "درباره برنامه"
        SETTINGS -> "تنظیمات"
        COLOR_SETTINGS -> "رنگ‌بندی رابط کاربری"
        CALENDAR -> "تقویم اقساط"
        ALL_INSTALLMENTS -> "مشاهده اقساط"
        BACKUP -> "پشتیبان‌گیری و بازیابی"
    }

    fun bottomTab(): String = when (this) {
        HOME, PLANS, ROWS, EDIT, ABOUT, ALL_INSTALLMENTS -> "home"
        ADD -> "add"
        CALENDAR -> "calendar"
        SETTINGS, COLOR_SETTINGS, BACKUP -> "settings"
    }

    fun backTarget(): AppScreen = when (this) {
        ROWS -> PLANS
        COLOR_SETTINGS -> SETTINGS
        CALENDAR, SETTINGS, ABOUT -> HOME
        BACKUP -> SETTINGS
        else -> HOME
    }
}
