# باگ‌ها، آزمون‌ها و شواهد فنی

> این فایل دفتر شواهد است، نه فهرست حدس‌ها. هر نتیجه باید به workflow، commit، تست یا گزارش قابل بررسی متصل باشد. آخرین snapshot: ۲۰۲۶-۱۲-۲۹.

## موارد باز و شکست‌های شناخته‌شده

### ۱. نام flavor آزمایشی نامعتبر (رفع شد)
- شاخه: `develop`
- خطا در CI #101، ID `52545846720`، commit `e65426e65c3f38b6d3ebacd31ef083497fc5a355`: `ProductFlavor names cannot start with 'test'`.
- اقدام: تغییر نام flavor به `staging` و هماهنگ‌سازی taskها و Workflowها، با حفظ شناسه بسته آزمایشی `.test`.
- نتیجه: CI #102، ID `52547456589`، روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد. Unit Test مشترک و ساخت هر دو Debug APK تأیید شدند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52545846720
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589

### ۲. شکست Android Instrumentation — اجرای قدیمی
- شاخه: `main`
- run #2، ID `52533626140`.
- تست: `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched`.
- خطا: `SecurityException: Not allowed to stop service` هنگام پاک‌سازی تست.
- تغییر Manifest به `android:exported=true` برای رفع دسترسی اعمال شده بود، اما اجرای بعدی نشان داد این تغییر خطای دیگری را حل نمی‌کند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52533626140

### ۳. Android 14 از شروع سرویس پس‌زمینه APK آزمون جلوگیری می‌کند
- شاخه: `main`
- run #3، ID `52550162666`، commit `aa9b5ee801b7654e140620699b6999847cd2b665`.
- اجرای ثبت‌شده از task قدیمی `:composeApp:connectedDebugAndroidTest` استفاده کرده است؛ بنابراین این اجرا، variant جدید `stagingDebug` در `develop` را اعتبارسنجی نکرد.
- هر ۱۲ تست شروع شدند؛ ۱۱ تست موفق و تست `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched` ناموفق شد.
- خطا: `BackgroundServiceStartNotAllowedException` هنگام `testContext.startService()`؛ APK آزمون در وضعیت پس‌زمینه Android 14 اجازه شروع سرویس عادی را نداشت.
- اقدام اصلاحی در `develop`: سرویس آزمون bound شده و فرمان‌ها با `Messenger` از طریق IPC به فرایند `:migration_worker` ارسال می‌شوند؛ تست از `bindService(..., BIND_AUTO_CREATE)` و در پایان `unbindService()` استفاده می‌کند. Manifest آزمون به `android:exported=false` برگشته است.
- Workflow اجرای اشتباه روی شاخه `main` را با guard متوقف می‌کند. CI نیز task کامپایل سورس تست‌های instrumentation برای `stagingDebug` را اجرا می‌کند.
- **وضعیت اصلاح:** کد و Workflow ثبت شده‌اند؛ نتیجه CI و اجرای واقعی Emulator روی `develop/stagingDebug` هنوز باید تأیید شوند.
- مستند فنی: `docs/testing/android-instrumentation.md`.
- شواهد اجرای ناموفق: https://github.com/alfamaniya/GhestYar/actions/runs/52550162666

### ۴. لغو اجراهای پیاپی CI
- در بررسی قبلی، اجراهای CI شماره ۸۹ تا ۹۶ روی `develop` همگی `cancelled` بودند.
- علت عملیاتی ثبت‌شده: commitهای جدید پیش از پایان اجراهای قبلی trigger شده‌اند.
- اقدام پیشگیرانه: تغییرات مرتبط را در یک commit تجمیع کن و تا پایان اجرای فعال، workflow جدید هم‌گروه را فعال نکن.

## مواردی که هنوز تأیید نشده‌اند
- اجرای موفق Instrumentation روی `develop` و variant `stagingDebug` پس از اصلاح Messenger.
- آزمون روی گوشی فیزیکی برای تغییرات اخیر flavor و تست.
- Google OAuth در flavor آزمایشی: package ID و SHA-1 گواهی همان flavor باید در Google Cloud ثبت و login واقعی آزمایش شود.
- Release signing: Keystore انتشار و چهار GitHub Actions Secret هنوز ایجاد/ثبت نشده‌اند.

## سوابق موفقیت/محدودیت مهم
- CI قدیمی run #88 روی `main` موفق بوده، اما جایگزین Instrumentation نیست و وضعیت فعلی `develop` را اثبات نمی‌کند.
- موفقیت Build، Unit Test، Instrumentation و اجرای دستگاه وضعیت‌های جداگانه‌اند و فقط برای commit مشخص معتبرند.
- وضعیت دیتابیس Android: SQLite عادی؛ SQLCipher به production متصل نشده است.

## قالب ثبت آزمون جدید
برای هر اجرای جدید این موارد ثبت شوند:
- تاریخ و ساعت اجرا
- شاخه و SHA دقیق commit
- نام Workflow و شماره/شناسه run
- task یا تست‌های اجراشده
- وضعیت نهایی هرکدام (success/failure/cancelled/skipped)
- پیام خطا یا خلاصه نتیجه واقعی
- لینک مستقیم شواهد
- اقدام اصلاحی و وضعیت تأیید پس از اصلاح

هیچ آزمون یا Build اجرا نشده‌ای را به‌عنوان موفق اعلام نکن.


## ۵. اجرای CI با تغییرات مستنداتی و اصلاح فیلتر مسیر
- در `.github/workflows/ci.yml` برای رویدادهای `push` و `pull_request`، `paths-ignore` برای `**/*.md`، `**/*.mdx`، `docs/**`، `project-memory/**` و `.agents/**` تنظیم شده است.
- تغییرات صرفاً مستنداتی اجرا را skip می‌کنند؛ وجود فایل غیرمستنداتی در همان commit باعث اجرای CI می‌شود.
- آزمون عملی Push صرفاً مستنداتی: commit `36a99e0e5bee57949f687c1b1f845169079960df`؛ GitHub برای SHA و رویداد `push` تعداد run برابر صفر برگرداند.
- این تغییر هیچ نتیجه‌ای درباره Build یا Unit Test کد برنامه ایجاد نمی‌کند.

### ۶. اصلاح نام Product Flavor آزمایشی
- شاخه: `develop`
- نام flavor از `test` به `staging` تغییر کرد؛ شناسه برنامه `com.alfamaniya.ghestyar.test`، `applicationIdSuffix = ".test"` و `versionNameSuffix = "-test"` حفظ شدند.
- taskها: `:composeApp:assembleStagingDebug` و `:composeApp:connectedStagingDebugAndroidTest`.
- APK دستی: Artifact با نام `GhestYar-Staging`.
- Build و Unit Test بعد از تغییر در CI #102 موفق شدند.

### ۷. CI شماره ۱۰۲ پس از اصلاح flavor
- شاخه: `develop`
- commit: `5ea00627f89d93424a23d0898ad8d4eee0051e7f`
- run #102، ID `52547456589`
- نتیجه: `success`.
- taskها: `:shared:testDebugUnitTest`، `:composeApp:assembleStagingDebug` و `:composeApp:assembleProductionDebug`.
- لاگ Gradle عبارت `BUILD SUCCESSFUL` را ثبت کرد.
- محدودیت: این اجرا Instrumentation یا اجرای دستگاه را پوشش نداد.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589
