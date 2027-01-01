package com.alfamaniya.ghestyar.ui.navigation

/** Top-level destinations and their presentation metadata. */
enum class AppScreen {
    HOME, PLANS, ADD, ROWS, EDIT, ABOUT, CONTACT, SETTINGS, MANAGEMENT,
    REMINDER_SETTINGS, COLOR_SETTINGS, CALENDAR, CALENDAR_DAY, ALL_INSTALLMENTS, BACKUP,
    ARCHIVED_INSTALLMENTS, HELP, FINANCE;

    fun title(planTitle: String?): String = when (this) {
        HOME -> "قسط‌یار"
        PLANS -> "مجموعه‌های اقساط"
        ADD -> "افزودن اقساط"
        ROWS -> planTitle ?: "فهرست اقساط"
        EDIT -> "ویرایش قسط"
        ABOUT -> "درباره برنامه"
        CONTACT -> "ارتباط با توسعه‌دهنده"
        SETTINGS -> "تنظیمات"
        MANAGEMENT -> "مدیریت اقساط"
        REMINDER_SETTINGS -> "تنظیمات یادآور اقساط"
        COLOR_SETTINGS -> "رنگ‌بندی رابط کاربری"
        CALENDAR -> "تقویم اقساط"
        CALENDAR_DAY -> "جزئیات روز"
        ALL_INSTALLMENTS -> "مشاهده اقساط"
        BACKUP -> "پشتیبان‌گیری و بازیابی"
        ARCHIVED_INSTALLMENTS -> "مدیریت اقساط بایگانی‌شده"
        HELP -> "راهنمای قسط‌یار"
        FINANCE -> "دفتر مالی"
    }

    fun bottomTab(): String = when (this) {
        HOME, PLANS, ROWS, EDIT, ABOUT, CONTACT, ALL_INSTALLMENTS, ARCHIVED_INSTALLMENTS, HELP, FINANCE -> "home"
        ADD -> "add"
        CALENDAR, CALENDAR_DAY -> "calendar"
        SETTINGS, REMINDER_SETTINGS, COLOR_SETTINGS -> "settings"
        MANAGEMENT -> "management"
        BACKUP -> "backup"
    }

    fun backTarget(): AppScreen = when (this) {
        ROWS -> PLANS
        COLOR_SETTINGS, REMINDER_SETTINGS, ARCHIVED_INSTALLMENTS, BACKUP, MANAGEMENT -> HOME
        CALENDAR, SETTINGS, ABOUT, CONTACT, HELP, FINANCE -> HOME
        CALENDAR_DAY -> CALENDAR
        else -> HOME
    }
}
