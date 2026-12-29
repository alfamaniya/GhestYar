# باگ‌ها، آزمون‌ها و شواهد فنی

> این فایل دفتر شواهد است، نه فهرست حدس‌ها. هر نتیجه باید به workflow، commit، تست یا گزارش قابل بررسی متصل باشد. آخرین snapshot: ۲۰۲۶-۱۲-۲۹.

## موارد باز و شکست‌های شناخته‌شده

### ۱. نام flavor آزمایشی نامعتبر (رفع شد)
- شاخه: `develop`
- خطا در CI #101، ID `52545846720`: `ProductFlavor names cannot start with 'test'`.
- اقدام: تغییر نام flavor به `staging` و هماهنگ‌سازی taskها و Workflowها، با حفظ شناسه بسته آزمایشی `.test`.
- نتیجه: CI #102، ID `52547456589`، روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد. Unit Test مشترک و ساخت هر دو Debug APK تأیید شدند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589

### ۲. Instrumentation قدیمی — دسترسی به سرویس
- شاخه: `main`
- run #2، ID `52533626140`.
- تست: `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched`.
- خطا: `SecurityException: Not allowed to stop service` در پاک‌سازی تست.
- تغییر Manifest به `android:exported=true` اعمال شد، اما خطای بعدی نشان داد این تغییر محدودیت شروع سرویس پس‌زمینه را برطرف نمی‌کند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52533626140

### ۳. Android 14 و شروع سرویس پس‌زمینه APK آزمون
- شاخه: `main`
- run #3، ID `52550162666`، commit `aa9b5ee801b7654e140620699b6999847cd2b665`.
- task ثبت‌شده `:composeApp:connectedDebugAndroidTest` بود؛ این اجرا variant جدید `stagingDebug` در `develop` را اعتبارسنجی نکرد.
- ۱۱ تست از ۱۲ تست موفق شدند. تست `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched` هنگام `testContext.startService()` با `BackgroundServiceStartNotAllowedException` شکست خورد.
- علت: APK آزمون در وضعیت پس‌زمینه Android 14 اجازه شروع سرویس عادی را نداشت.
- اصلاح در `develop`: سرویس آزمون bound شده و فرمان‌ها با `Messenger` از طریق IPC به فرایند `:migration_worker` ارسال می‌شوند؛ تست از `bindService(..., BIND_AUTO_CREATE)` و در پایان `unbindService()` استفاده می‌کند. Manifest آزمون `android:exported=false` است.
- Workflow فقط اجرای شاخه `develop` را می‌پذیرد. CI برای کامپایل سورس تست‌های instrumentation در `stagingDebug` گسترش یافت.
- **وضعیت اصلاح:** commit `a855070a4d77169b0ecbf3242c91a1ebc0aa3e55` روی `develop` ثبت شد؛ اجرای واقعی Instrumentation هنوز تأیید نشده است.
- مستند فنی: `docs/testing/android-instrumentation.md`.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52550162666

### ۴. CI #103 — شکست زیرساخت Runner، نه Build
- شاخه: `develop`
- commit: `a855070a4d77169b0ecbf3242c91a1ebc0aa3e55`
- run #103، ID `52566163090`.
- هر دو تلاش در مرحله `Set up job` و پیش از Checkout شکست خوردند.
- خطا: `Unable to resolve action actions/setup-java@d1374f8ac74474200d16ef8ecee22c7ae7a51880`.
- شناسه commit با API مخزن رسمی `actions/setup-java` تطبیق داده شد و وجود دارد؛ اجرای مجدد همان خطای resolve را تکرار کرد.
- هیچ task مربوط به کامپایل، Unit Test یا assemble اجرا نشد؛ بنابراین این run هیچ نتیجه‌ای درباره صحت کد یا workflowهای Gradle نمی‌دهد.
- **وضعیت:** نیازمند اجرای مجدد پس از رفع/پایدارشدن resolve Action در Runner.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52566163090

### ۵. لغو اجراهای پیاپی CI
- در بررسی قبلی، اجراهای CI شماره ۸۹ تا ۹۶ روی `develop` همگی `cancelled` بودند.
- علت عملیاتی ثبت‌شده: commitهای جدید پیش از پایان اجراهای قبلی trigger شده‌اند.
- اقدام پیشگیرانه: تغییرات مرتبط را در یک commit تجمیع کن و تا پایان اجرای فعال، workflow جدید هم‌گروه را فعال نکن.

## مواردی که هنوز تأیید نشده‌اند
- عبور CI از مرحله Setup و اجرای موفق کامپایل تست‌های `stagingDebug`، Unit Test و assemble روی commit اصلاح.
- اجرای موفق هر ۱۲ تست Instrumentation روی `develop/stagingDebug`.
- آزمون روی گوشی فیزیکی برای تغییرات اخیر flavor و تست.
- Google OAuth در flavor آزمایشی: package ID و SHA-1 گواهی همان flavor باید در Google Cloud ثبت و login واقعی آزمایش شود.
- Release signing: Keystore انتشار و چهار GitHub Actions Secret هنوز ایجاد/ثبت نشده‌اند.

## سوابق مهم
- CI #102 روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد و Unit Test مشترک و هر دو Debug APK را تأیید کرد.
- موفقیت Build، Unit Test، Instrumentation و اجرای دستگاه وضعیت‌های جداگانه‌اند و فقط برای commit مشخص معتبرند.
- وضعیت دیتابیس Android: SQLite عادی؛ SQLCipher به production متصل نشده است.

## قالب ثبت آزمون جدید
برای هر اجرای جدید ثبت شود:
- تاریخ و ساعت اجرا
- شاخه و SHA دقیق commit
- نام Workflow و شماره/شناسه run
- task یا تست‌های اجراشده
- وضعیت نهایی هرکدام (success/failure/cancelled/skipped)
- پیام خطا یا خلاصه نتیجه واقعی
- لینک مستقیم شواهد
- اقدام اصلاحی و وضعیت تأیید پس از اصلاح

هیچ آزمون یا Build اجرا نشده‌ای را به‌عنوان موفق اعلام نکن.


## ۶. اجرای CI با تغییرات مستنداتی و اصلاح فیلتر مسیر
- در `.github/workflows/ci.yml` برای رویدادهای `push` و `pull_request`، `paths-ignore` برای `**/*.md`، `**/*.mdx`، `docs/**`، `project-memory/**` و `.agents/**` تنظیم شده است.
- تغییرات صرفاً مستنداتی اجرا را skip می‌کنند؛ وجود فایل غیرمستنداتی در همان commit باعث اجرای CI می‌شود.
- آزمون عملی Push صرفاً مستنداتی: commit `36a99e0e5bee57949f687c1b1f845169079960df`؛ تعداد workflow run برابر صفر بود.

### ۷. اصلاح نام Product Flavor آزمایشی
- نام flavor از `test` به `staging` تغییر کرد؛ شناسه برنامه `com.alfamaniya.ghestyar.test` و suffixهای `.test` و `-test` حفظ شدند.
- taskها: `:composeApp:assembleStagingDebug` و `:composeApp:connectedStagingDebugAndroidTest`.
- APK دستی: Artifact با نام `GhestYar-Staging`.
- Build و Unit Test بعد از تغییر در CI #102 موفق شدند.
