# مراحل بعدی پروژه قسط‌یار

> فهرست اجرایی اولویت‌دار. هر مورد پس از انجام و بررسی شواهد به‌روزرسانی شود. آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## اولویت ۱ — رفع خطای شناخته‌شده Gradle flavor
- [x] HEAD شاخه `develop` و فایل‌های Gradle/Workflow مرتبط بررسی شدند.
- [x] نام Product Flavor آزمایشی از `test` به `staging` تغییر کرد؛ شناسه بسته `.test` حفظ شد.
- [x] taskهای Gradle، مسیر Artifactها، نام APK، Workflowهای CI/APK/Instrumentation و سند قابلیت هماهنگ شدند.
- [x] CI شماره ۱۰۲ با نتیجه موفق پایان یافت؛ Unit Test مشترک و Build هر دو flavor تأیید شدند.

## اولویت ۲ — Instrumentation
- [x] task و Workflow Instrumentation با variant جدید `stagingDebug` هماهنگ شدند.
- [x] اجرای #3 روی `main` بررسی شد: run ID `52550162666`، commit `aa9b5ee801b7654e140620699b6999847cd2b665`، task قدیمی `:composeApp:connectedDebugAndroidTest` و نتیجه ۱۱ موفق از ۱۲ تست.
- [x] علت Android 14 مشخص شد: شروع سرویس پس‌زمینه از APK آزمون با `BackgroundServiceStartNotAllowedException` رد می‌شود.
- [x] کد تست به `bindService()` و IPC مبتنی بر `Messenger` منتقل شد؛ Manifest سرویس آزمون به `exported=false` برگشت.
- [x] Workflow فقط اجرای شاخه `develop` را می‌پذیرد.
- [x] CI برای کامپایل `compileStagingDebugAndroidTestKotlinAndroid` اضافه شد تا سورس Instrumentation نیز بررسی شود.
- [ ] نتیجه CI روی commit اصلاح بررسی و ثبت شود.
- [ ] Workflow دستی از شاخه `develop` اجرا شود؛ هر ۱۲ تست `stagingDebug` باید موفق شوند.
- [ ] گزارش HTML/XML و diagnostics اجرای Emulator بررسی و نتیجه نهایی ثبت شود.

## اولویت ۳ — تنظیم Google OAuth آزمایشی
- [ ] package ID نهایی flavor آزمایشی از Gradle تأیید شود.
- [ ] SHA-1 گواهی امضای همان flavor در تنظیمات Google Cloud ثبت شود.
- [ ] login واقعی Drive در flavor آزمایشی بررسی شود.
- [ ] هیچ credential یا secret در Git ثبت نشود.

## اولویت ۴ — آماده‌سازی امضای Release
- [ ] ساخت Release Keystore با راهنمایی ساده و مرحله‌ای به کاربر.
- [ ] تبدیل امن فایل Keystore به Base64.
- [ ] ثبت چهار GitHub Actions Secrets مورد نیاز workflow امضا، بدون نمایش مقادیر محرمانه.
- [ ] وجود secretها و workflow بدون افشای مقدار بررسی شود.
- [ ] Release یا Draft Release بدون دستور صریح کاربر ساخته یا تغییر نکند.

## اولویت ۵ — ادامه معماری و ممیزی
- [ ] پس از رفع موانع Build و آزمون، مرحله‌های باز معماری طبق `MODULARIZATION_GUIDE.md` ادامه یابند.
- [ ] هر ممیزی امنیتی جداگانه اجرا و شواهد آن در سند امنیت ثبت شود.
- [ ] SQLCipher به production وصل نشود و دیتابیس تولیدی بدون اجازه صریح تغییر نکند.

## کنترل اجرای CI برای مستندات
- [x] افزودن `paths-ignore` برای تغییرات صرفاً Markdown/MDX و مسیرهای `docs/**`، `project-memory/**` و `.agents/**` به رویدادهای Push و Pull Request در CI.
- [x] رفتار Skip برای Push صرفاً مستنداتی در commit `36a99e0e5bee57949f687c1b1f845169079960df` به‌صورت عملی تأیید شد.

## نگهداری مستندات
- [x] پنج سند تکراری/یک‌بارمصرف از مسیر فعال حذف شدند.
- [x] دو سند تاریخی به `docs/archive/` منتقل شدند.
- [x] README، فهرست مستندات، نقشه راه و دفتر ممیزی با ساختار جدید همگام شدند.
- [ ] ارجاع‌های قدیمی به نام/مسیر اسناد حذف‌شده در اسناد دیگر، در بازبینی‌های بعدی جست‌وجو و اصلاح شوند.

## قواعد اجرا
- هر بار فقط یک اقدام؛ نتیجه ابزار را دریافت و بررسی کن، سپس اقدام بعدی.
- از اجرای موازی یا commitهای متعدد پیاپی که باعث لغو CI می‌شوند پرهیز کن.
- پیش از هر تغییر، وضعیت واقعی مخزن را از GitHub بخوان؛ این فایل جایگزین بررسی HEAD نیست.
- پس از هر کار، `PROJECT_STATE.md`، `BUGS_AND_TESTS.md` و این فایل را با شواهد جدید هماهنگ کن.
- `main`، Pull Request و Release بدون درخواست صریح کاربر دست‌نخورده بمانند.

