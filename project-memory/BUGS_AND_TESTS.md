# باگ‌ها، آزمون‌ها و شواهد فنی

> این فایل دفتر شواهد است، نه فهرست حدس‌ها. هر نتیجه باید به workflow، commit، تست یا گزارش قابل بررسی متصل باشد. آخرین snapshot: ۲۰۲۶-۱۲-۲۹.

## موارد باز و شکست‌های شناخته‌شده

### ۱. نام flavor آزمایشی نامعتبر (رفع شد)
- شاخه: `develop`
- CI: run #97، ID `52538225580`
- commit: `a51db3f46d5371a34118295897be17625162c216`
- وضعیت پیش از اصلاح: شکست قطعی در مرحله پیکربندی Gradle؛ نام flavor در سورس در این تغییر به `staging` اصلاح شده است، اما Build پس از اصلاح هنوز در انتظار CI است.
- خطا: `ProductFlavor names cannot start with 'test'`.
- اثر: Unit Test و assemble در این اجرا اجرا نشدند؛ هیچ APK از این run تأیید نشده است.
- اقدام انجام‌شده: تغییر نام Product Flavor به `staging` و هماهنگ‌سازی taskها، مسیر خروجی APK، Workflowهای CI/APK/Instrumentation و سند قابلیت. شناسه بسته با suffix `.test` حفظ شده است.
- نتیجه تأیید: CI شماره ۱۰۲ روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد؛ Unit Test مشترک و هر دو assemble آزمایشی و تولیدی با موفقیت اجرا شدند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52538225580

### ۲. شکست Android Instrumentation
- شاخه: `main`
- run: #2، ID `52533626140`
- وضعیت: ناموفق؛ از ۱۲ تست، یک تست شکست خورده است.
- تست: `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched`.
- خطا: `SecurityException: Not allowed to stop service`.
- نکته: این اجرا پیش از تغییر Manifest تست با `android:exported="true"` بوده است؛ پس از آن هنوز اجرای موفق instrumentation برای تأیید اصلاح ثبت نشده است.
- اقدام لازم: پس از تثبیت flavor و مسیر CI، اجرای مجدد instrumentation روی نسخه/شاخه مناسب و بررسی نتیجه واقعی.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52533626140

### ۳. لغو اجراهای پیاپی CI
- در بررسی قبلی، اجراهای CI شماره ۸۹ تا ۹۶ روی `develop` همگی `cancelled` بودند.
- علت عملیاتی ثبت‌شده: commitهای جدید پیش از پایان اجراهای قبلی trigger شده‌اند.
- اقدام پیشگیرانه: تغییرات مرتبط را پیش از push در یک commit جمع کن؛ تا پایان اجرای فعال، commit یا workflow جدیدی که همان گروه اجرا را لغو کند ایجاد نکن.

## مواردی که هنوز تأیید نشده‌اند
- Google OAuth در flavor آزمایشی: package ID و SHA-1 گواهی امضای همان flavor باید در تنظیمات Google Cloud ثبت و login واقعی آزمایش شود.
- Release signing: Keystore انتشار و چهار GitHub Actions Secret هنوز ایجاد/ثبت نشده‌اند.
- Instrumentation پس از اصلاح Manifest: نتیجه موفق هنوز موجود نیست.
- Build و تست پس از اصلاح نام flavor: هنوز اجرا نشده‌اند.
- آزمون روی گوشی برای تغییرات اخیر flavor و CI: شواهدی ثبت نشده است.

## سوابق موفقیت/محدودیت مهم
- CI قدیمی run #88 روی `main` موفق بوده، اما جایگزین آزمون‌های instrumentation نیست و وضعیت فعلی `develop` را اثبات نمی‌کند.
- موفقیت‌های تاریخی Build یا اجرای دستگاه فقط برای commitهای مشخص معتبرند و به commitهای بعدی تعمیم داده نمی‌شوند.
- وضعیت دیتابیس Android در کد جاریِ snapshot: SQLite عادی؛ SQLCipher به production متصل نشده است.

## قالب ثبت آزمون جدید
برای هر اجرای جدید این موارد را ثبت کن:
- تاریخ و ساعت اجرا
- شاخه و SHA دقیق commit
- نام workflow و شماره/شناسه run
- task یا تست‌های اجراشده
- وضعیت نهایی هرکدام (success/failure/cancelled/skipped)
- پیام خطا یا خلاصه نتیجه واقعی
- لینک مستقیم شواهد
- اقدام اصلاحی و وضعیت تأیید پس از اصلاح

هیچ آزمون یا Build اجرا نشده‌ای را به‌عنوان موفق ثبت نکن.


## ۴. اجرای CI با تغییرات مستنداتی و اصلاح فیلتر مسیر
- علت: Workflow `.github/workflows/ci.yml` برای Push و Pull Request به `main` و `develop` هیچ فیلتر مسیری نداشت؛ بنابراین تغییر صرفاً Markdown نیز job تست و Build را فعال می‌کرد.
- اصلاح ثبت‌شده در `develop`: افزودن `paths-ignore` برای `**/*.md`، `**/*.mdx`، `docs/**`، `project-memory/**` و `.agents/**` در هر دو رویداد.
- رفتار مورد انتظار: تغییرات صرفاً مستنداتی اجرا را skip می‌کنند؛ اگر commit فایل غیرمستنداتی هم داشته باشد، CI اجرا می‌شود. تغییر فایل Workflow خارج از الگوهای ignore است و CI را اجرا می‌کند.
- Workflowهای دستی APK و Instrumentation در این اصلاح تغییر نکرده‌اند.
- **اعتبارسنجی پیکربندی:** فایل Workflow پس از ثبت از GitHub بازخوانی شد. اجرای #101 به‌علت خطای مستقل flavor شکست خورد؛ آزمون عملی docs-only در بخش ۶ ثبت شده است.
- این اصلاح هیچ نتیجه تازه‌ای درباره موفقیت Build، Unit Test یا Instrumentation برنامه ایجاد نمی‌کند.


### ۵. CI شماره ۱۰۱ پس از اصلاح فیلتر Workflow
- شاخه: `develop`
- commit: `e65426e65c3f38b6d3ebacd31ef083497fc5a355`
- run: #101، ID `52545846720`
- وضعیت: `failure`.
- علت ثبت‌شده در log: پیکربندی Gradle در `composeApp/build.gradle.kts:106` با پیام `ProductFlavor names cannot start with 'test'` متوقف شد.
- اثر: taskهای Unit Test و assemble به مرحله اجرا نرسیدند؛ Build و تست این commit موفق نیستند.
- این شکست مربوط به نام flavor بود؛ خطا در commit بعدی با تغییر flavor به `staging` رفع و در CI #102 تأیید شد.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52545846720


## ۶. آزمون عملی Skip برای Push صرفاً مستنداتی
- شاخه: `develop`
- commit آزمایشی: `36a99e0e5bee57949f687c1b1f845169079960df`
- تغییرات commit: فقط چهار فایل Markdown مستندات/حافظه؛ هیچ سورس، فایل Gradle یا Workflow تغییر نکرد.
- بررسی GitHub Actions با فیلتر همان SHA و رویداد `push`: پاسخ `total_count: 0`؛ هیچ workflow run برای این commit ایجاد نشد.
- **نتیجه:** `paths-ignore` برای Push صرفاً مستنداتی در عمل تأیید شد.
- این آزمون درباره Build/Test کد برنامه نتیجه‌ای نمی‌دهد. CI #101 همچنان به علت نام نامعتبر flavor شکست خورده است.


## ۷. اصلاح نام Product Flavor آزمایشی
- شاخه: `develop`
- مبنای تغییر: `4ad557268b91821cb083e967c641f94a00511bed`
- نام flavor در `composeApp/build.gradle.kts` از `test` به `staging` تغییر داده شد تا خطای Gradle `ProductFlavor names cannot start with 'test'` رفع شود.
- شناسه برنامه آزمایشی `com.alfamaniya.ghestyar.test`، `applicationIdSuffix = ".test"` و `versionNameSuffix = "-test"` حفظ شدند.
- CI با `:composeApp:assembleStagingDebug`، Workflow دستی APK با همین task و Artifact `GhestYar-Staging`، و Instrumentation با `:composeApp:connectedStagingDebugAndroidTest` هماهنگ شدند. مسیر گزارش‌های Instrumentation نیز از `testDebug` به `stagingDebug` تغییر کرد.
- **وضعیت اعتبارسنجی:** Build و Unit Test پس از اصلاح در CI #102 موفق شدند. اجرای Instrumentation جداگانه و دستی است و هنوز برای variant جدید انجام نشده است.


## ۸. CI شماره ۱۰۲ پس از اصلاح نام flavor
- شاخه: `develop`
- commit: `5ea00627f89d93424a23d0898ad8d4eee0051e7f`
- run: #102، ID `52547456589`
- وضعیت نهایی: `success`.
- taskها: `:shared:testDebugUnitTest`، `:composeApp:assembleStagingDebug` و `:composeApp:assembleProductionDebug`.
- لاگ Gradle عبارت `BUILD SUCCESSFUL` را ثبت کرد؛ job و run هر دو موفق پایان یافتند.
- **تفسیر:** خطای پیکربندی مربوط به Product Flavor با تغییر نام به `staging` برطرف شد؛ Unit Testهای مشترک و ساخت هر دو Debug APK تأیید شدند.
- **محدودیت:** Instrumentation، نصب/اجرای دستگاه و ورود Google Drive در این اجرا پوشش داده نشدند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589
