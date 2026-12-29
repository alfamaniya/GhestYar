# وضعیت فعلی پروژه قسط‌یار

> آخرین بازبینی: ۲۰۲۶-۱۲-۲۹

## مخزن و شاخه‌ها
- مخزن: alfamaniya/GhestYar
- توسعه: develop؛ تولید: main.
- این تغییر فقط روی develop انجام شده؛ main دست‌نخورده است.
- مبنای این تغییر: HEAD برابر 0f6dbe461f7b3bca78b250de4609d57783727d36.

## محصول و فناوری
- اپلیکیشن فارسی مدیریت مجموعه‌های اقساط، سررسیدها و یادآوری‌ها.
- Kotlin Multiplatform و Compose Multiplatform؛ ماژول‌های Gradle: composeApp و shared.
- نسخه اجرایی فعلی Android است؛ iOS هنوز پیکربندی اجرایی تأییدشده ندارد.
- SQLDelight برای ذخیره‌سازی محلی و Google Drive برای پشتیبان‌گیری/بازیابی Android.
- SQLCipher به دیتابیس production متصل نیست؛ هیچ تغییر بدون مجوز انجام نشود.

## CI و آزمون‌ها
- CI خودکار فقط Shared Unit Test و ساخت Debug APKهای staging و production را اجرا می‌کند.
- task کامپایل Android Instrumentation از CI حذف شده است.
- Workflow مستقل Android Instrumentation و راهنمای اجرای Emulator حذف شده‌اند.
- سورس تست‌های Instrumentation و Manifest مخصوص تست فعلاً در مخزن باقی مانده‌اند، اما دیگر در CI اجرا یا کامپایل نمی‌شوند.
- حذف این Workflow به‌خودی‌خود کد تولیدی، دیتابیس کاربران یا رفتار برنامه را تغییر نمی‌دهد؛ پوشش آزمون وابسته به Android/فرایند چندپردازه از CI خارج شده است.
- CI #102، ID 52547456589، روی commit 5ea00627f89d93424a23d0898ad8d4eee0051e7f موفق بود: Shared Unit Test و ساخت stagingDebug و productionDebug.
- CI #103، ID 52566163090، پیش از Checkout و اجرای Gradle به علت resolve نشدن actions/setup-java شکست خورد؛ هیچ نتیجه‌ای درباره سورس نداد.

## Flavor و انتشار
- flavor آزمایشی staging با شناسه com.alfamaniya.ghestyar.test است.
- main مرجع تولید است؛ بدون دستور صریح مدیر پروژه merge یا تغییر نده.
- PR یا Release بدون درخواست صریح ساخته نشود.
- Release Keystore و چهار GitHub Actions Secret مربوط هنوز آماده نشده‌اند.
- OAuth آزمایشی نیازمند package ID و SHA-1 گواهی همان flavor است.

## تغییر اخیر — حذف Android Instrumentation از CI
- در develop، task compileStagingDebugAndroidTestKotlinAndroid از ci.yml حذف شد.
- Workflow مستقل .github/workflows/android-instrumentation.yml حذف شد.
- راهنمای docs/testing/android-instrumentation.md حذف و فهرست docs/README.md اصلاح شد.
- سورس تست Instrumentation حذف نشده؛ فقط از گردش CI خارج شده است.
- Build و Unit Test پس از این تغییر هنوز اجرا و تأیید نشده‌اند.

## قواعد
- قبل از هر تغییر، HEAD و فایل‌های جاری از GitHub خوانده شوند.
- نتیجه Build، Unit Test، Instrumentation و اجرای دستگاه جداگانه گزارش شود.
- اطلاعات محرمانه و مالی وارد مخزن نشوند.
- پس از تغییر معنادار، این سند، BUGS_AND_TESTS و NEXT_STEPS به‌روز شوند.
