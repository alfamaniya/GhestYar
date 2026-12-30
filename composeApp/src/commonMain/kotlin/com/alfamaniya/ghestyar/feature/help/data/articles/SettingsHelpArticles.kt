package com.alfamaniya.ghestyar.feature.help.data.articles

import com.alfamaniya.ghestyar.feature.help.data.HelpArticle
import com.alfamaniya.ghestyar.feature.help.data.HelpSection
import com.alfamaniya.ghestyar.ui.navigation.AppScreen

/** Settings, notification and support guides. */
internal val settingsHelpArticles = listOf(
    HelpArticle(
        id = "reminders",
        category = "یادآوری‌ها",
        title = "تنظیم یادآور و اعلان اقساط",
        summary = "فعال‌سازی اعلان‌ها، فاصلهٔ یادآوری و ساعت نمایش آن‌ها.",
        keywords = listOf("اعلان", "نوتیفیکیشن", "یادآور", "سررسید", "معوق", "تعویق", "ساعت", "مجوز"),
        destination = AppScreen.REMINDER_SETTINGS,
        relatedArticleIds = listOf("calendar", "all-installments"),
        sections = listOf(
            HelpSection(
                "enable-reminders",
                "فعال‌کردن یادآورها",
                "ابتدا کلید «فعال‌سازی یادآورها» را روشن کن. در صورت درخواست برنامه، مجوز اعلان‌ها را به قسط‌یار بده. اگر مجوز رد شود، باید آن را از تنظیمات اعلان‌های گوشی فعال کنی."
            ),
            HelpSection(
                "before-due",
                "یادآوری پیش از سررسید",
                "می‌توانی مشخص کنی یادآوری از چند روز قبل شروع شود. در فاصلهٔ انتخاب‌شده، برای قسط‌های سررسیدنشده هر روز در ساعت تعیین‌شده اعلان دریافت می‌کنی. گزینهٔ «یادآوری در روز سررسید» اعلان همان روز را کنترل می‌کند."
            ),
            HelpSection(
                "overdue-reminders",
                "یادآوری اقساط معوق",
                "با فعال‌بودن یادآوری روزانهٔ اقساط معوق، قسط پرداخت‌نشده پس از سررسید نیز یادآوری می‌شود. مدت تعویق را می‌توانی از ۱ تا ۱۰ روز انتخاب کنی؛ در این مدت یادآوری همان قسط متوقف و پس از آن دوباره از سر گرفته می‌شود."
            ),
            HelpSection(
                "reminder-time",
                "انتخاب ساعت اعلان",
                "در بخش «زمان اعلان»، ساعت پیش‌فرض موردنظرت را تنظیم کن. همهٔ زمان‌های یادآوری بر اساس همین ساعت برنامه‌ریزی می‌شوند."
            ),
            HelpSection(
                "android-notification-timing",
                "چرا ممکن است اعلان کمی دیرتر برسد؟",
                "اعلان‌ها به‌صورت محلی روی گوشی زمان‌بندی می‌شوند. محدودیت‌های مصرف باتری و اجرای پس‌زمینه در Android ممکن است زمان نمایش را کمی جابه‌جا کنند؛ بنابراین زمان اعلان را دقیقاً تضمین‌شده در نظر نگیر."
            )
        )
    ),
    HelpArticle(
        id = "appearance",
        category = "شخصی‌سازی",
        title = "تغییر رنگ و ظاهر برنامه",
        summary = "انتخاب رنگ آماده یا ساخت رنگ دلخواه با کد HEX و کانال‌های RGB.",
        keywords = listOf("ظاهر", "رنگ", "بنفش", "تم", "شخصی سازی", "HEX", "RGB", "پس زمینه"),
        destination = AppScreen.COLOR_SETTINGS,
        relatedArticleIds = listOf("getting-started"),
        sections = listOf(
            HelpSection(
                "preset-colors",
                "رنگ‌های آماده",
                "در بالای صفحه، یکی از رنگ‌های آماده را انتخاب کن. رنگ انتخاب‌شده در پیش‌نمایش مشخص می‌شود و تا زمانی که آن را اعمال نکنی، تغییر نهایی در کل برنامه ثبت نخواهد شد."
            ),
            HelpSection(
                "custom-color",
                "ساخت رنگ دلخواه",
                "با لغزنده‌های قرمز، سبز و آبی می‌توانی رنگ دلخواه بسازی؛ یا کد HEX را مستقیماً وارد کنی. کد باید یک رنگ معتبر شش‌رقمی باشد و با علامت # شروع شود."
            ),
            HelpSection(
                "apply-color",
                "اعمال رنگ",
                "پیش‌نمایش را بررسی کن و «اعمال رنگ در کل برنامه» را بزن. انتخاب رنگ ذخیره می‌شود و در اجراهای بعدی نیز باقی می‌ماند. رنگ پیش‌فرض نصب‌های جدید قسط‌یار بنفش است."
            )
        )
    ),
    HelpArticle(
        id = "support",
        category = "پشتیبانی",
        title = "ارتباط با توسعه‌دهنده و کانال‌های رسمی",
        summary = "راه‌های ارتباطی و پیگیری اطلاعیه‌های قسط‌یار.",
        keywords = listOf("پشتیبانی", "ارتباط", "توسعه دهنده", "تلگرام", "ایتا", "بله", "کانال", "شبکه اجتماعی"),
        destination = AppScreen.CONTACT,
        sections = listOf(
            HelpSection(
                "contact-page",
                "صفحهٔ ارتباط با توسعه‌دهنده",
                "از منوی کشویی، «ارتباط با توسعه‌دهنده» را باز کن. راه‌های ارتباطی و پیوندهای رسمی برنامه در این صفحه قرار دارند."
            ),
            HelpSection(
                "official-channels",
                "کانال‌های رسمی",
                "برای دنبال‌کردن اطلاعیه‌ها و خبرهای قسط‌یار از پیوندهای رسمی زیر استفاده کن:\nتلگرام: https://t.me/GhestYarApp\nایتا: https://eitaa.com/GhestYarApp\nبله: https://ble.ir/GhestYarApp"
            ),
            HelpSection(
                "report-issue",
                "هنگام گزارش مشکل چه بنویسی؟",
                "برای بررسی سریع‌تر، نام صفحه‌ای که در آن مشکل رخ داده، کاری که انجام دادی، متن دقیق پیام خطا و نسخهٔ برنامه را بنویس. اطلاعات محرمانه، رمزها یا محتوای خصوصی حساب Google را ارسال نکن."
            )
        )
    )
)
