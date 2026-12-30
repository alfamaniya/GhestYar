package com.alfamaniya.ghestyar.feature.help.data.articles

import com.alfamaniya.ghestyar.feature.help.data.HelpArticle
import com.alfamaniya.ghestyar.feature.help.data.HelpSection
import com.alfamaniya.ghestyar.ui.navigation.AppScreen

/** Backup and privacy guidance is kept separate from the screen renderer. */
internal val backupHelpArticles = listOf(
    HelpArticle(
        id = "backup-restore",
        category = "پشتیبان‌گیری",
        title = "پشتیبان‌گیری و بازیابی اطلاعات",
        summary = "اتصال Google Drive، تهیهٔ نسخهٔ پشتیبان و برگرداندن اطلاعات.",
        keywords = listOf("بکاپ", "پشتیبان", "بازیابی", "ریستور", "گوگل درایو", "اتصال", "خودکار"),
        destination = AppScreen.BACKUP,
        relatedArticleIds = listOf("data-security", "getting-started"),
        sections = listOf(
            HelpSection(
                "connect-drive",
                "اتصال حساب Google",
                "در صفحهٔ پشتیبان‌گیری، «اتصال به حساب Google» را بزن و حساب موردنظر را انتخاب کن. قسط‌یار برای ذخیرهٔ نسخهٔ پشتیبان به فضای اختصاصی خودش در Google Drive دسترسی می‌گیرد؛ این مجوز برای مرور یا مدیریت فایل‌های عادی Drive نیست."
            ),
            HelpSection(
                "automatic-backup",
                "پشتیبان‌گیری خودکار",
                "پس از اتصال، کلید «پشتیبان‌گیری خودکار» را روشن کن. در این حالت با تغییر اطلاعات برنامه، نسخهٔ پشتیبان به‌روزرسانی می‌شود. خاموش‌کردن این گزینه، پشتیبان‌گیری خودکار را متوقف می‌کند اما به‌تنهایی اطلاعات محلی را حذف نمی‌کند."
            ),
            HelpSection(
                "manual-backup",
                "پشتیبان‌گیری دستی",
                "با دکمهٔ «پشتیبان‌گیری» می‌توانی هر زمان که لازم است نسخهٔ تازه‌ای بسازی. وضعیت آخرین پشتیبان موفق یا خطای آخرین عملیات در همین صفحه نمایش داده می‌شود."
            ),
            HelpSection(
                "restore-backup",
                "بازیابی نسخهٔ پشتیبان",
                "برای بازیابی، همان حساب Googleای را متصل کن که نسخهٔ پشتیبان را ساخته است و دکمهٔ «بازیابی» را بزن. بازیابی با تأیید تو انجام می‌شود و اطلاعات فعلی اقساط روی این دستگاه را با اطلاعات نسخهٔ پشتیبان جایگزین می‌کند. اگر اطلاعات جدیدی داری، قبل از بازیابی از آن‌ها نسخهٔ پشتیبان بگیر."
            ),
            HelpSection(
                "disconnect-drive",
                "مدیریت یا قطع اتصال",
                "از «مدیریت حساب» می‌توانی حساب دیگری انتخاب کنی. «قطع اتصال» دسترسی قسط‌یار به Google Drive و پشتیبان‌گیری خودکار را متوقف می‌کند؛ اطلاعات محلی برنامه حذف نمی‌شوند."
            ),
            HelpSection(
                "old-backups",
                "نسخه‌های پشتیبان قدیمی",
                "ساختار فایل پشتیبان در نسخه‌های جدید تغییر کرده است و فایل‌های ساخته‌شده با قالب رمزنگاری قدیمی قابل بازیابی با قالب فعلی نیستند. پس از نصب نسخهٔ جدید، یک پشتیبان تازه بساز."
            )
        )
    ),
    HelpArticle(
        id = "data-security",
        category = "امنیت و حریم خصوصی",
        title = "امنیت اطلاعات و محل نگهداری آن‌ها",
        summary = "تفاوت محافظت از دیتابیس روی گوشی با فایل پشتیبان Google Drive.",
        keywords = listOf("امنیت", "حریم خصوصی", "رمزنگاری", "SQLCipher", "Android Keystore", "JSON", "اطلاعات محلی", "فضای ابری"),
        destination = AppScreen.BACKUP,
        relatedArticleIds = listOf("backup-restore"),
        sections = listOf(
            HelpSection(
                "local-database",
                "اطلاعات روی گوشی",
                "دیتابیس محلی قسط‌یار با SQLCipher رمزنگاری می‌شود و کلید آن با Android Keystore محافظت می‌شود. این محافظت مربوط به دیتابیس ذخیره‌شده روی دستگاه است."
            ),
            HelpSection(
                "cloud-backup",
                "فایل پشتیبان در Google Drive",
                "نسخهٔ پشتیبان ابری به‌صورت فایل JSON ذخیره می‌شود و خود قسط‌یار آن را با رمزنگاری سرتاسری یا رمز جداگانه محافظت نمی‌کند. بنابراین محتوای فایل از نظر قالب، خوانا است و امنیت حساب Google و دستگاهی که به آن دسترسی دارد اهمیت دارد."
            ),
            HelpSection(
                "safe-practices",
                "چند نکتهٔ مهم",
                "از حساب Google خود با قفل صفحه و روش‌های امنیتی مناسب محافظت کن. گوشی و حساب خود را در اختیار افراد نامطمئن نگذار. هنگام بازیابی نیز دقت کن؛ چون اطلاعات فعلی اقساط جایگزین نسخهٔ پشتیبان می‌شود."
            ),
            HelpSection(
                "backup-is-optional",
                "پشتیبان‌گیری اختیاری است",
                "اطلاعات در استفادهٔ عادی روی دستگاه ذخیره می‌شوند و اتصال Google Drive برای کار با بخش‌های اصلی برنامه الزامی نیست. با این حال، بدون نسخهٔ پشتیبان، حذف برنامه یا پاک‌شدن داده‌های آن می‌تواند باعث ازدست‌رفتن اطلاعات شود."
            )
        )
    )
)
