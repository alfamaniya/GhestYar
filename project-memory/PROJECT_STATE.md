# وضعیت فعلی پروژه قسط‌یار

> آخرین بازبینی: ۲۰۲۶-۱۲-۲۹

## مخزن و شاخه‌ها
- مخزن: alfamaniya/GhestYar
- توسعه: develop؛ تولید: main.
- انتقال تغییرات develop به main بنا به دستور صریح مدیر پروژه انجام شد.
- PR شماره ۴ با وضعیت merged بسته شد: https://github.com/alfamaniya/GhestYar/pull/4
- Merge commit: e3abe6d07c3892aa20a776ef788beb89d5e93296؛ والد اول main قبلی و والد دوم HEAD شاخه develop است.
- دو commit مستقل main حفظ شدند؛ تعارض سه فایل Android Instrumentation با انتخاب نسخه‌های develop حل شد.
- پس از Merge، اصلاح SHA اکشن CI در main ثبت شد: 6349ad2bac213fc3904f369099e848f00206cbdf.
- develop روی 40996582917d89bc9534405701f96cca3ede7056 است؛ تغییرات آن در تاریخچه main ادغام شده‌اند.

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
- سورس تست‌های Instrumentation و Manifest مخصوص تست در مخزن باقی مانده‌اند، اما در CI اجرا یا کامپایل نمی‌شوند.
- CI شماره ۱۰۸ روی Merge commit شکست خورد؛ علت، SHA اشتباه actions/setup-java در ci.yml بود و هیچ task مربوط به Gradle اجرا نشد.
- SHA اکشن setup-java در main اصلاح شد: v6.3.0 با SHA رسمی d1374f8ac74474200d16ef8ecee22c7ae7a51880.
- CI شماره ۱۰۹، ID 52581885182، روی commit 6349ad2bac213fc3904f369099e848f00206cbdf با نتیجه success پایان یافت.
- در CI #109، Shared Unit Test و ساخت stagingDebug و productionDebug موفق شدند.
- شواهد CI #109: https://github.com/alfamaniya/GhestYar/actions/runs/52581885182
- CI #102، ID 52547456589، روی commit 5ea00627f89d93424a23d0898ad8d4eee0051e7f نیز موفق بود.
- CI #103 و #108 به دلیل خطاهای Setup/resolve اکشن پیش از اجرای Gradle شکست خوردند؛ هیچ نتیجه منفی درباره سورس از آن دو اجرا قابل استنتاج نیست.

## Flavor و انتشار
- flavor آزمایشی staging با شناسه com.alfamaniya.ghestyar.test است.
- main مرجع تولید است.
- Release Keystore و چهار GitHub Actions Secret مربوط هنوز آماده نشده‌اند.
- OAuth آزمایشی نیازمند package ID و SHA-1 گواهی همان flavor است.

## تغییر اخیر — حذف Android Instrumentation از CI
- در develop، task compileStagingDebugAndroidTestKotlinAndroid از ci.yml حذف شد.
- Workflow مستقل .github/workflows/android-instrumentation.yml حذف شد.
- راهنمای docs/testing/android-instrumentation.md حذف و فهرست docs/README.md اصلاح شد.
- سورس تست Instrumentation حذف نشده؛ فقط از گردش CI خارج شده است.
- CI #109 پس از این تغییر با موفقیت Shared Unit Test و دو APK دیباگ را ساخت؛ تست Instrumentation همچنان در CI اجرا نمی‌شود.

## قواعد
- قبل از هر تغییر، HEAD و فایل‌های جاری از GitHub خوانده شوند.
- نتیجه Build، Unit Test، Instrumentation و اجرای دستگاه جداگانه گزارش شود.
- اطلاعات محرمانه و مالی وارد مخزن نشوند.
- پس از تغییر معنادار، این سند، DECISIONS، BUGS_AND_TESTS و NEXT_STEPS به‌روز شوند.
