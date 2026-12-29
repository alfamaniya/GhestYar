# وضعیت فعلی پروژه قسط‌یار

> سند مرجع وضعیت جاری پروژه. آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## شناسه مخزن و مبنای Git
- مخزن: `alfamaniya/GhestYar`
- شاخه توسعه: `develop`
- شاخه تولید: `main`
- HEAD مبنای شروع اصلاح instrumentation: `645afb5ce66188c88bd394bfa909ea9454070165`؛ اصلاح سرویس آزمون و Workflow در همین شاخه ثبت می‌شود.
- آخرین CI موفق قبل از اصلاح instrumentation: run شماره ۱۰۲ روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f`.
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
- نام Product Flavor آزمایشی `staging` است؛ شناسه بسته `com.alfamaniya.ghestyar.test` و suffixهای `.test` و `-test` حفظ شده‌اند.
- CI شماره ۱۰۲ روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق شد؛ Unit Test مشترک و ساخت `stagingDebug` و `productionDebug` تأیید شده‌اند.
- در اصلاح جاری، CI علاوه بر این موارد، کامپایل سورس Instrumentation برای `stagingDebug` را نیز اجرا می‌کند. این کامپایل جایگزین اجرای Emulator نیست.

## شواهد CI و آزمون شناخته‌شده
- CI #102، ID `52547456589`، روی `develop` و commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` موفق بود: `:shared:testDebugUnitTest`، `:composeApp:assembleStagingDebug` و `:composeApp:assembleProductionDebug`.
- اجرای Instrumentation شماره ۳، ID `52550162666`، روی شاخه `main` و commit `aa9b5ee801b7654e140620699b6999847cd2b665` شکست خورد؛ task قدیمی `:composeApp:connectedDebugAndroidTest` اجرا شد، پس این اجرا staging را اعتبارسنجی نکرد.
- در همان run، ۱۱ تست از ۱۲ تست موفق شدند. تست `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched` هنگام `startService()` با `BackgroundServiceStartNotAllowedException` در Android 14 شکست خورد؛ علت، شروع سرویس پس‌زمینه از APK آزمون بود.
- اصلاح در `develop`: ارتباط test با سرویس فرایند مجزا از `bindService()` و `Messenger` استفاده می‌کند؛ Manifest آزمون سرویس را `exported=false` می‌کند. Workflow فقط اجرای شاخه `develop` را می‌پذیرد.
- اصلاح instrumentation هنوز نیازمند CI و اجرای واقعی Emulator روی variant `stagingDebug` است؛ تا دریافت شواهد، تست موفق اعلام نشود.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52550162666
- آخرین CI موفق قبلی: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589

## موارد امنیتی و انتشار باز
- ساخت Release Keystore و ثبت چهار GitHub Actions Secret مربوط به امضای Release هنوز انجام نشده است.
- مقادیر keystore، کلید خصوصی، رمزها و secrets هرگز نباید در مخزن، اسناد، گفتگو یا logها افشا شوند.
- Google OAuth برای flavor آزمایشی نیازمند package ID و SHA-1 گواهی امضای همان flavor در Google Cloud Console است؛ تنظیم و تأیید آن هنوز باز است.
- SQLCipher در production فعال نیست و نباید بدون مجوز و برنامه migration/آزمون فعال شود.

## مستندات
- فهرست جاری اسناد در `docs/README.md` نگهداری می‌شود.
- اسناد تکراری/یک‌بارمصرف از مسیر فعال حذف شدند و دو سند تاریخی به `docs/archive/` منتقل شدند؛ جزئیات در `docs/DOCUMENTATION_AUDIT.md` ثبت شده است.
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
- تغییراتی که فقط شامل فایل‌های Markdown/MDX یا مسیرهای `docs/**`، `project-memory/**` و `.agents/**` باشند، از اجرای این CI مستثنا هستند.
- اگر commit تغییر غیرمستنداتی هم داشته باشد، CI اجرا می‌شود. تغییر خود فایل Workflow نیز CI را trigger می‌کند.
- آزمون عملی برای Push صرفاً مستنداتی در commit `36a99e0e5bee57949f687c1b1f845169079960df` انجام شد؛ فهرست Actions برای همان SHA مقدار `total_count: 0` برگرداند.


## اصلاح flavor آزمایشی — ۲۰۲۶-۱۲-۲۹
- نام Gradle Product Flavor از `test` به `staging` تغییر یافته است؛ `test` نام نامعتبر برای ProductFlavor بود.
- شناسه بسته آزمایشی `com.alfamaniya.ghestyar.test` برای حفظ سازگاری نصب و OAuth بدون تغییر مانده است.
- taskهای variant: `:composeApp:assembleStagingDebug` و `:composeApp:connectedStagingDebugAndroidTest`.
- نام Artifact APK دستی: `GhestYar-Staging`.
- CI #102، ID `52547456589` با نتیجه موفق پایان یافت و Unit Test مشترک و هر دو Debug APK را تأیید کرد.


## اصلاح خطای شروع سرویس Instrumentation — ۲۰۲۶-۱۲-۲۹
- اجرای #3 روی `main`، ID `52550162666`، اجرای صحیح نسخه توسعه نبود؛ task ثبت‌شده `:composeApp:connectedDebugAndroidTest` بود.
- خطای تازه Android 14 از `startService()` در APK آزمون ناشی شد؛ تغییر `android:exported=true` به‌تنهایی محدودیت شروع سرویس پس‌زمینه را رفع نمی‌کند.
- در `develop`، سرویس آزمون به bound service با IPC از نوع `Messenger` تغییر کرد؛ تست از `bindService()` استفاده می‌کند و پس از پایان `unbindService()` را فراخوانی می‌کند.
- دسترسی سرویس تست به `android:exported=false` محدود شد. Workflow اجرای اشتباه از `main` را با guard متوقف می‌کند.
- CI برای کامپایل `compileStagingDebugAndroidTestKotlinAndroid` گسترش یافت تا سورس تست پیش از اجرای Emulator بررسی شود.
- **وضعیت:** کد و تنظیمات ثبت‌شده در انتظار نتیجه CI و اجرای دستی واقعی روی `develop/stagingDebug` هستند.
