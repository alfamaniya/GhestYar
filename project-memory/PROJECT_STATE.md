# وضعیت فعلی پروژه قسط‌یار

> سند مرجع وضعیت جاری پروژه. آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## شناسه مخزن و مبنای Git
- مخزن: `alfamaniya/GhestYar`
- شاخه توسعه: `develop`
- شاخه تولید: `main`
- آخرین commit تغییر کد و مبنای CI موفق: `5ea00627f89d93424a23d0898ad8d4eee0051e7f`
- این سند باید پیش از تصمیم یا تغییر جدید با HEAD واقعی و شواهد تازه GitHub تطبیق داده شود.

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
- Draft Release `v0.1.0` بدون دستور تغییر نکند.

## معماری و ساخت
- دو ماژول Gradle اصلی `composeApp` و `shared` هستند.
- مدل‌ها، قرارداد Repository، Use Caseها و لایه داده مشترک در `shared` قرار دارند؛ UI و اتصال‌های Android در `composeApp`.
- معماری هنوز در حال تکمیل است؛ جزئیات مرحله‌ای در `MODULARIZATION_GUIDE.md` ثبت می‌شود.
- نام Product Flavor آزمایشی در سورس از `test` به `staging` تغییر داده شده است تا خطای Gradle رفع شود. شناسه بسته `com.alfamaniya.ghestyar.test` و suffixهای `.test` و `-test` عمداً حفظ شده‌اند؛ taskها، مسیر Artifactها و Workflowهای وابسته با variant جدید هماهنگ شده‌اند. CI شماره ۱۰۲ روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد؛ Unit Test مشترک و ساخت `stagingDebug` و `productionDebug` تأیید شده‌اند.

## شواهد CI و آزمون شناخته‌شده
- CI ثبت‌شده روی `develop`: run شماره ۹۷، ID `52538225580`، commit `a51db3f46d5371a34118295897be17625162c216`، وضعیت نهایی failure.
- علت: `ProductFlavor names cannot start with 'test'`. در آن اجرا Unit Test و ساخت APK اجرا نشدند.
- اجراهای CI شماره ۹۶ تا ۸۹ در بررسی قبلی cancelled بوده‌اند؛ از commitهای متوالی و triggerهای همزمان جلوگیری شود.
- Android Instrumentation run شماره ۲، ID `52533626140` روی `main` ناموفق بود؛ تست `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched` با `SecurityException: Not allowed to stop service` شکست خورد.
- پس از اصلاح Manifest تست، اجرای موفق instrumentation برای تأیید اصلاح در شواهد ثبت‌شده موجود نیست.
- لینک CI: https://github.com/alfamaniya/GhestYar/actions/runs/52538225580
- لینک instrumentation: https://github.com/alfamaniya/GhestYar/actions/runs/52533626140
- این شواهد قدیمی‌تر از HEAD مبنای پاک‌سازی مستندات‌اند؛ وضعیت CI برای HEAD فعلی باید جداگانه بررسی شود.

## موارد امنیتی و انتشار باز
- ساخت Release Keystore و ثبت چهار GitHub Actions Secret مربوط به امضای Release هنوز انجام نشده است.
- مقادیر keystore، کلید خصوصی، رمزها و secrets هرگز نباید در مخزن، اسناد، گفتگو یا logها افشا شوند.
- Google OAuth برای flavor آزمایشی نیازمند package ID و SHA-1 گواهی امضای همان flavor در Google Cloud Console است؛ تنظیم و تأیید آن هنوز باز است.
- SQLCipher در production فعال نیست و نباید بدون مجوز و برنامه migration/آزمون فعال شود.

## مستندات
- فهرست جاری اسناد در `docs/README.md` نگهداری می‌شود.
- اسناد تکراری/یک‌بارمصرف از مسیر فعال حذف شدند و دو سند تاریخی به `docs/archive/` منتقل شدند؛ جزئیات در `docs/DOCUMENTATION_AUDIT.md` ثبت شده است.
- README ریشه خلاصه پروژه است؛ Roadmap فقط وضعیت کلان را نشان می‌دهد و Backlog جزئیات کارهای باز را نگه می‌دارد.

## قواعد به‌روزرسانی
1. ابتدا HEAD و وضعیت واقعی مخزن/CI را بررسی کن.
2. وضعیت را با تاریخ و SHA مبنا ثبت کن.
3. موارد انجام‌شده، در انتظار، شکست‌خورده و تأییدنشده را جدا نگه دار.
4. اطلاعات قدیمی را اصلاح کن؛ snapshotهای متناقض یا ادعاهای منسوخ را روی هم انباشته نکن.
5. جزئیات تصمیم‌ها، باگ‌ها و کارهای بعدی در فایل‌های هم‌نام این پوشه نگهداری شوند.


## رفتار CI برای تغییرات مستنداتی — ۲۰۲۶-۱۲-۲۹
- Workflow خودکار `.github/workflows/ci.yml` برای رویدادهای `push` و `pull_request` روی هر دو شاخه، اکنون `paths-ignore` دارد.
- تغییراتی که فقط شامل فایل‌های Markdown/MDX یا مسیرهای `docs/**`، `project-memory/**` و `.agents/**` باشند، از اجرای این CI مستثنا هستند.
- اگر commit تغییر غیرمستنداتی هم داشته باشد، CI اجرا می‌شود. تغییر خود فایل Workflow نیز CI را trigger می‌کند.
- اصلاح روی `develop` انجام می‌شود؛ `main` و Workflowهای دستی APK/Instrumentation دست‌نخورده‌اند.
- CI #100 با ID `52541699590` روی commit پاک‌سازی مستندات با نتیجه `failure` پایان یافت. CI #101 با ID `52545846720` روی HEAD فعلی `e65426e65c3f38b6d3ebacd31ef083497fc5a355` نیز `failure` شد؛ Gradle به‌دلیل نام flavor شروع‌شونده با `test` در `composeApp/build.gradle.kts:106` متوقف شد و Unit Test/assemble اجرا نشدند. این خطای flavor مستقل از فیلتر مسیر CI است.


## نتیجه CI پس از اصلاح فیلتر — ۲۰۲۶-۱۲-۲۹
- پیکربندی `paths-ignore` در `.github/workflows/ci.yml` روی هر دو رویداد `push` و `pull_request` در GitHub بازخوانی و تأیید محتوایی شد.
- اجرای #101، ID `52545846720` روی commit `e65426e65c3f38b6d3ebacd31ef083497fc5a355` به‌علت خطای نام flavor شکست خورد؛ هیچ Unit Test یا assemble اجرا نشد.
- آزمون عملی: commit صرفاً مستنداتی `36a99e0e5bee57949f687c1b1f845169079960df` شامل چهار فایل Markdown بود. GitHub API برای همین SHA و رویداد `push` مقدار `total_count: 0` برگرداند؛ هیچ Workflow روی این commit اجرا نشد. فیلتر مسیر با این آزمون عملی تأیید شد.


- commit اصلاح فیلتر Workflow: `e65426e65c3f38b6d3ebacd31ef083497fc5a355`.
- commit آزمون صرفاً مستنداتی: `36a99e0e5bee57949f687c1b1f845169079960df` (چهار فایل Markdown، بدون تغییر کد یا Workflow).
- نتیجه بررسی Actions برای SHA آزمون: هیچ Push workflow run ثبت نشده است (`total_count: 0`).


## اصلاح flavor آزمایشی — ۲۰۲۶-۱۲-۲۹
- نام Gradle Product Flavor از `test` به `staging` تغییر یافته است؛ `test` نام رزروشده/نامعتبر برای ProductFlavor بود.
- شناسه بسته آزمایشی `com.alfamaniya.ghestyar.test` برای حفظ سازگاری نصب و OAuth بدون تغییر مانده است.
- taskهای variant: `:composeApp:assembleStagingDebug` و `:composeApp:connectedStagingDebugAndroidTest`.
- نام Artifact APK دستی: `GhestYar-Staging`.
- فایل‌های تغییر: `composeApp/build.gradle.kts`، `.github/workflows/ci.yml`، `.github/workflows/android-apk.yml`، `.github/workflows/android-instrumentation.yml` و سند قابلیت پلتفرم.
- وضعیت: تغییر سورس/Workflow در این کار ثبت می‌شود؛ نتیجه CI، Build و Unit Test تا دریافت اجرای واقعی تأیید نشده است.


## نتیجه CI موفق پس از اصلاح flavor — ۲۰۲۶-۱۲-۲۹
- run شماره ۱۰۲، ID `52547456589`، شاخه `develop`، commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f`.
- نتیجه نهایی: `success`. لاگ Gradle شامل `BUILD SUCCESSFUL` است.
- taskها: `:shared:testDebugUnitTest`، `:composeApp:assembleStagingDebug` و `:composeApp:assembleProductionDebug`.
- Unit Testهای مشترک و هر دو Debug APK در همین commit موفق شدند.
- Instrumentation هنوز روی variant جدید اجرا نشده است؛ Workflow مستقل `.github/workflows/android-instrumentation.yml` به task `:composeApp:connectedStagingDebugAndroidTest` تغییر کرده و فعال است، اما اجرای دستی آن جداگانه لازم است.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589
