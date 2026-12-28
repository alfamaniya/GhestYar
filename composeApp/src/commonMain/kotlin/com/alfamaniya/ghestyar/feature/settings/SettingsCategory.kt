package com.alfamaniya.ghestyar.feature.settings

data class SettingsCategory(
    val id: String,
    val icon: String,
    val title: String,
    val description: String,
    val status: String,
    val enabled: Boolean
)

object SettingsCategories {
    val all = listOf(
        SettingsCategory(
            id = "appearance",
            icon = "🎨",
            title = "ظاهر و شخصی‌سازی",
            description = "رنگ‌بندی و تنظیمات نمایشی برنامه",
            status = "۱ قابلیت فعال",
            enabled = true
        ),
        SettingsCategory(
            id = "language_currency",
            icon = "🌐",
            title = "زبان و واحد پول",
            description = "زبان رابط کاربری و تنظیمات ارز",
            status = "به‌زودی",
            enabled = false
        ),
        SettingsCategory(
            id = "notifications",
            icon = "🔔",
            title = "یادآوری‌ها و اعلان‌ها",
            description = "وضعیت اعلان‌ها و تنظیمات یادآوری اقساط",
            status = "تنظیمات فعال",
            enabled = true
        ),
        SettingsCategory(
            id = "backup",
            icon = "☁️",
            title = "پشتیبان‌گیری و بازیابی",
            description = "مدیریت نسخه پشتیبان و بازیابی اطلاعات",
            status = "فعال",
            enabled = true
        ),
        SettingsCategory(
            id = "archived_installments",
            icon = "📦",
            title = "مدیریت اقساط بایگانی‌شده",
            description = "مشاهده، بازگردانی یا حذف دائمی مجموعه‌های بایگانی‌شده",
            status = "فعال",
            enabled = true
        ),
        SettingsCategory(
            id = "data",
            icon = "🗂️",
            title = "مدیریت اطلاعات",
            description = "ورود، خروجی و مدیریت داده‌های برنامه",
            status = "به‌زودی",
            enabled = false
        ),
        SettingsCategory(
            id = "about",
            icon = "ⓘ",
            title = "درباره قسط‌یار",
            description = "اطلاعات برنامه، نسخه و توسعه‌دهنده",
            status = "فعال",
            enabled = true
        )
    )
}
