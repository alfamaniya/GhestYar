# وضعیت فعلی پروژه قسط‌یار

> سند مرجع وضعیت جاری پروژه. این فایل باید در شروع هر نشست کاری خوانده و پس از هر تغییر معنادار به‌روز شود. تاریخ آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## شناسه مخزن
- مخزن: `alfamaniya/GhestYar`
- شاخه توسعه: `develop`
- شاخه تولید: `main`
- HEAD شاخه `develop` هنگام ثبت این snapshot: `a51db3f46d5371a34118295897be17625162c216`
- عنوان آخرین commit: `Record Google OAuth requirement for test app`
- این snapshot بر اساس HEAD بالا و شواهد ثبت‌شده در GitHub تهیه شده است؛ پیش از تصمیم یا تغییر جدید، HEAD و وضعیت CI را دوباره بررسی کن.

## خلاصه محصول و فناوری
- اپلیکیشن فارسی مدیریت مجموعه‌های اقساط، سررسیدها و یادآوری‌ها.
- Kotlin Multiplatform و Compose Multiplatform؛ Gradle modules فعلی: `composeApp` و `shared`.
- نسخه اجرایی فعلی Android است؛ iOS هنوز پیکربندی اجرایی تأییدشده ندارد.
- داده‌های اصلی با SQLDelight به‌صورت محلی نگهداری می‌شوند.
- Google Drive برای پشتیبان‌گیری و بازیابی در Android وجود دارد.
- SQLCipher به مسیر دیتابیس production متصل نشده است؛ دیتابیس Android فعلاً SQLite عادی است. هیچ تغییری در دیتابیس تولیدی بدون اجازه صریح انجام نشود.

## وضعیت Git و انتشار
- کار توسعه در `develop` انجام می‌شود.
- `main` مرجع تولید است؛ بدون دستور صریح مدیر پروژه merge یا تغییر نده.
- Pull Request نساز و Release منتشر نکن، مگر کاربر صریحاً درخواست کند.
- هیچ Release جدیدی در این کار ایجاد نشده است. Draft Release `v0.1.0` نباید بدون دستور تغییر کند.

## معماری و ساخت
- دو ماژول Gradle اصلی `composeApp` و `shared` هستند.
- مدل‌ها، قرارداد Repository، Use Caseها و لایه داده مشترک در `shared` قرار دارند؛ UI و اتصال‌های Android در `composeApp`.
- معماری هنوز در حال تکمیل است؛ جزئیات مرحله‌ای در `MODULARIZATION_GUIDE.md` ثبت می‌شود.
- در آخرین وضعیت شناخته‌شده، نام flavor آزمایشی `test` باعث شکست پیکربندی Gradle شده است؛ نام flavor باید به نام مجاز مانند `testing` تغییر کند و همه taskها، مسیرهای artifact و مستندات هماهنگ شوند.
- flavor تولید با application ID اصلی `com.alfamaniya.ghestyar` تعریف شده است. تنظیم flavor آزمایشی و شناسه دقیق آن باید پس از اصلاح دوباره از فایل‌های جاری بررسی شود.

## وضعیت آخرین شواهد CI و آزمون
- CI روی `develop`: run شماره ۹۷، شناسه `52538225580`، commit `a51db3f...`، وضعیت نهایی `failure`.
- علت قطعی ثبت‌شده: `ProductFlavor names cannot start with 'test'`. خطا هنگام پیکربندی Gradle رخ داده؛ بنابراین Unit Test و ساخت APK در آن اجرا انجام نشده‌اند.
- اجراهای CI شماره ۹۶ تا ۸۹ روی `develop` در بررسی قبلی `cancelled` بودند؛ از ایجاد commitهای متعدد و triggerهای متوالی که اجرای قبلی را لغو کنند جلوگیری شود.
- Android Instrumentation run شماره ۲، شناسه `52533626140` روی `main` ناموفق بود. یک تست با `SecurityException: Not allowed to stop service` شکست خورد: `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched`.
- پس از تغییر Manifest تست، اجرای موفق instrumentation برای تأیید اصلاح هنوز در شواهد موجود ثبت نشده است.
- CI موفق قدیمی روی `main` جایگزین اجرای آزمون instrumentation نیست.
- لینک CI develop: https://github.com/alfamaniya/GhestYar/actions/runs/52538225580
- لینک instrumentation: https://github.com/alfamaniya/GhestYar/actions/runs/52533626140

## موارد امنیتی و انتشار باز
- ساخت Release Keystore و ثبت چهار GitHub Actions Secret برای امضای Release هنوز انجام نشده است.
- مقادیر keystore، کلید خصوصی، رمزها و secrets هرگز نباید در مخزن، اسناد، گفتگو یا logها افشا شوند.
- Google OAuth برای flavor آزمایشی نیازمند package ID و SHA-1 گواهی امضای همان flavor در Google Cloud Console است؛ تنظیم و تأیید آن هنوز باز است.
- SQLCipher در production فعال نیست و نباید بدون مجوز و برنامه migration/آزمون فعال شود.
- هیچ ادعای Build، تست یا اجرای دستگاه را بدون نتیجه واقعی و جدید ثبت نکن.

## قواعد به‌روزرسانی این سند
1. ابتدا HEAD و وضعیت واقعی مخزن/CI را بررسی کن.
2. وضعیت را با تاریخ و SHA مبنا ثبت کن.
3. موارد انجام‌شده، در انتظار، شکست‌خورده و تأییدنشده را جدا نگه دار.
4. اطلاعات قدیمی را اصلاح کن؛ snapshotهای متناقض یا ادعاهای منسوخ را روی هم انباشته نکن.
5. جزئیات تصمیم‌ها، باگ‌ها و کارهای بعدی در فایل‌های هم‌نام این پوشه نگهداری شوند.
