# وضعیت فعلی پروژه قسط‌یار

> سند مرجع وضعیت جاری پروژه. آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## شناسه مخزن و مبنای Git
- مخزن: `alfamaniya/GhestYar`
- شاخه توسعه: `develop`
- شاخه تولید: `main`
- آخرین commit بررسی‌شده: `a855070a4d77169b0ecbf3242c91a1ebc0aa3e55`.
- شاخه `main` در این کار تغییر نکرده است.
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
- نام Product Flavor آزمایشی `staging` است؛ شناسه بسته `com.alfamaniya.ghestyar.test` و suffixهای `.test` و `-test` حفظ شده‌اند.
- CI شماره ۱۰۲ روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد؛ Unit Test مشترک و ساخت `stagingDebug` و `productionDebug` تأیید شده‌اند.
- commit `a855070a4d77169b0ecbf3242c91a1ebc0aa3e55` اصلاح سرویس تست Android 14، Workflow و کامپایل تست instrumentation را شامل می‌شود؛ نتیجه Build آن هنوز از CI تأیید نشده است.

## شواهد CI و آزمون شناخته‌شده
- CI #102، ID `52547456589`، روی `develop` و commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق بود: Unit Test مشترک و ساخت هر دو Debug APK.
- CI #103، ID `52566163090`، روی commit `a855070a4d77169b0ecbf3242c91a1ebc0aa3e55` دو بار در مرحله `Set up job` شکست خورد؛ Runner نتوانست action مرجع `actions/setup-java@d1374f8ac74474200d16ef8ecee22c7ae7a51880` را resolve کند.
- commit مرجع setup-java با API مخزن رسمی بررسی شد و وجود دارد؛ هر دو تلاش پیش از Checkout و پیش از اجرای Gradle شکست خوردند. در نتیجه CI #103 هیچ کامپایل، Unit Test یا assemble انجام نداد.
- اجرای Instrumentation شماره ۳، ID `52550162666`، روی شاخه `main` و commit `aa9b5ee801b7654e140620699b6999847cd2b665` شکست خورد؛ task قدیمی `:composeApp:connectedDebugAndroidTest` اجرا شد و staging را اعتبارسنجی نکرد.
- در run شماره ۳، یازده تست از دوازده تست موفق شدند؛ تست `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched` هنگام `startService()` با `BackgroundServiceStartNotAllowedException` در Android 14 شکست خورد.
- اصلاح در `develop`: تست با bound service و IPC از نوع `Messenger` به فرایند `:migration_worker` متصل می‌شود؛ Manifest آزمون `exported=false` است. Workflow فقط شاخه `develop` را می‌پذیرد و CI کامپایل سورس instrumentation را نیز هدف قرار می‌دهد.
- اجرای واقعی Instrumentation روی `develop/stagingDebug` هنوز انجام/تأیید نشده است.
- شواهد CI #103: https://github.com/alfamaniya/GhestYar/actions/runs/52566163090
- شواهد Instrumentation قدیمی: https://github.com/alfamaniya/GhestYar/actions/runs/52550162666
- شواهد CI موفق #102: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589

## موارد امنیتی و انتشار باز
- ساخت Release Keystore و ثبت چهار GitHub Actions Secret مربوط به امضای Release هنوز انجام نشده است.
- مقادیر keystore، کلید خصوصی، رمزها و secrets هرگز نباید در مخزن، اسناد، گفتگو یا logها افشا شوند.
- Google OAuth برای flavor آزمایشی نیازمند package ID و SHA-1 گواهی امضای همان flavor در Google Cloud Console است؛ تنظیم و تأیید آن هنوز باز است.
- SQLCipher در production فعال نیست و نباید بدون مجوز و برنامه migration/آزمون فعال شود.

## مستندات
- فهرست جاری اسناد در `docs/README.md` نگهداری می‌شود.
- راهنمای اختصاصی اجرای Instrumentation در `docs/testing/android-instrumentation.md` قرار دارد.
- README ریشه خلاصه پروژه است؛ Roadmap فقط وضعیت کلان را نشان می‌دهد و Backlog جزئیات کارهای باز را نگه می‌دارد.

## قواعد به‌روزرسانی
1. ابتدا HEAD و وضعیت واقعی مخزن/CI را بررسی کن.
2. وضعیت را با تاریخ و SHA مبنا ثبت کن.
3. موارد انجام‌شده، در انتظار، شکست‌خورده و تأییدنشده را جدا نگه دار.
4. اطلاعات قدیمی را اصلاح کن؛ snapshotهای متناقض یا ادعاهای منسوخ را روی هم انباشته نکن.
5. جزئیات تصمیم‌ها، باگ‌ها و کارهای بعدی در فایل‌های هم‌نام این پوشه نگهداری شوند.


## رفتار CI برای تغییرات مستنداتی — ۲۰۲۶-۱۲-۲۹
- Workflow خودکار `.github/workflows/ci.yml` برای رویدادهای `push` و `pull_request` روی هر دو شاخه، `paths-ignore` دارد.
- تغییرات صرفاً مستنداتی در الگوهای ثبت‌شده از CI صرف‌نظر می‌کنند؛ وجود فایل غیرمستنداتی در همان commit باعث اجرای CI می‌شود.
- آزمون عملی Push صرفاً مستنداتی در commit `36a99e0e5bee57949f687c1b1f845169079960df` تعداد run برابر صفر داشت.


## اصلاح flavor آزمایشی — ۲۰۲۶-۱۲-۲۹
- نام Gradle Product Flavor از `test` به `staging` تغییر یافت؛ شناسه بسته آزمایشی `com.alfamaniya.ghestyar.test` حفظ شد.
- taskهای variant: `:composeApp:assembleStagingDebug` و `:composeApp:connectedStagingDebugAndroidTest`.
- APK دستی: Artifact با نام `GhestYar-Staging`.
- CI #102، ID `52547456589` با نتیجه موفق پایان یافت و Unit Test مشترک و هر دو Debug APK را تأیید کرد.


## اصلاح خطای شروع سرویس Instrumentation — ۲۰۲۶-۱۲-۲۹
- خطای Android 14 از `startService()` در APK آزمون ناشی شد؛ `android:exported=true` این محدودیت را رفع نمی‌کرد.
- در `develop`، سرویس آزمون به bound service با IPC مبتنی بر `Messenger` تغییر کرد؛ تست از `bindService()` و در پایان `unbindService()` استفاده می‌کند.
- دسترسی سرویس تست به `android:exported=false` محدود شد. Workflow اجرای اشتباه از `main` را با guard متوقف می‌کند.
- CI برای کامپایل `compileStagingDebugAndroidTestKotlinAndroid` گسترش یافت.
- CI #103 به علت resolve نشدن Action در مرحله آماده‌سازی Runner، پیش از اجرای هر task متوقف شد؛ صحت compile و build هنوز نامشخص است.
