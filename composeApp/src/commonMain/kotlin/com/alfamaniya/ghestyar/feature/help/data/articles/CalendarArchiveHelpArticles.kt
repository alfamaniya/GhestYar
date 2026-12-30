package com.alfamaniya.ghestyar.feature.help.data.articles

import com.alfamaniya.ghestyar.feature.help.data.HelpArticle
import com.alfamaniya.ghestyar.feature.help.data.HelpSection
import com.alfamaniya.ghestyar.ui.navigation.AppScreen

/** Date-oriented and archive workflows. */
internal val calendarArchiveHelpArticles = listOf(
    HelpArticle(
        id = "calendar",
        category = "تقویم",
        title = "کار با تقویم اقساط",
        summary = "پیداکردن سررسیدها در تقویم شمسی و بررسی اقساط هر روز.",
        keywords = listOf("تقویم", "شمسی", "ماه", "سال", "سررسید", "نقطه", "روز"),
        destination = AppScreen.CALENDAR,
        relatedArticleIds = listOf("all-installments", "reminders"),
        sections = listOf(
            HelpSection(
                "calendar-navigation",
                "جابجایی بین ماه‌ها",
                "تقویم با ماه و سال شمسی نمایش داده می‌شود. با «ماه قبل» و «ماه بعد» بین ماه‌ها حرکت کن. با لمس عنوان ماه و سال می‌توانی ماه و سال دلخواه را انتخاب کنی."
            ),
            HelpSection(
                "calendar-markers",
                "معنی نشانگرهای روزها",
                "نقطهٔ اصلی زیر یک روز نشان‌دهندهٔ وجود قسط فعال در آن تاریخ است. نقطه با رنگ متفاوت وجود قسط بایگانی‌شده را نشان می‌دهد. ممکن است یک روز هر دو نوع قسط را داشته باشد."
            ),
            HelpSection(
                "calendar-day",
                "مشاهدهٔ اقساط یک ماه",
                "فهرست پایین تقویم، اقساط ماه انتخاب‌شده را همراه با نام مجموعه، شمارهٔ قسط، مبلغ و وضعیت پرداخت نشان می‌دهد. برای دیدن ماه دیگر، از کنترل‌های بالای تقویم استفاده کن."
            ),
            HelpSection(
                "calendar-payment-status",
                "وضعیت پرداخت",
                "در فهرست ماه، وضعیت هر قسط به‌صورت پرداخت‌شده یا پرداخت‌نشده مشخص است. برای تغییر وضعیت یا ویرایش جزئیات، از بخش «مشاهده اقساط» استفاده کن."
            )
        )
    ),
    HelpArticle(
        id = "archive",
        category = "بایگانی",
        title = "بایگانی و بازگردانی مجموعه‌ها",
        summary = "خارج‌کردن مجموعه از فهرست فعال بدون حذف دائمی اطلاعات.",
        keywords = listOf("بایگانی", "آرشیو", "بازگردانی", "حذف دائمی", "مجموعه"),
        destination = AppScreen.ARCHIVED_INSTALLMENTS,
        relatedArticleIds = listOf("plans", "backup-restore"),
        sections = listOf(
            HelpSection(
                "archive-purpose",
                "بایگانی چه زمانی مفید است؟",
                "وقتی مجموعه‌ای دیگر فعال نیست اما می‌خواهی سوابقش باقی بماند، آن را بایگانی کن. مجموعهٔ بایگانی‌شده از فهرست فعال کنار می‌رود و در صفحهٔ بایگانی قابل مشاهده است."
            ),
            HelpSection(
                "restore-archived",
                "بازگرداندن به فهرست فعال",
                "در صفحهٔ «اقساط بایگانی‌شده»، مجموعه را پیدا کن و «بازگردانی» را بزن. مجموعه دوباره به فهرست فعال برمی‌گردد و اقساط آن حفظ می‌شوند."
            ),
            HelpSection(
                "permanent-delete",
                "حذف دائمی",
                "گزینهٔ «حذف دائمی» مجموعه و تمام اقساط وابسته به آن را برای همیشه پاک می‌کند. این عملیات قابل بازگشت نیست؛ پیش از تأیید، نام مجموعه را بررسی کن و در صورت نیاز ابتدا نسخهٔ پشتیبان بگیر."
            )
        )
    )
)
