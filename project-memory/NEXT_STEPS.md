# مراحل بعدی پروژه قسط‌یار

> فهرست اجرایی اولویت‌دار. هر مورد پس از انجام و بررسی شواهد به‌روزرسانی شود. آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## اولویت ۱ — رفع خطای شناخته‌شده Gradle flavor
- [x] HEAD شاخه `develop` و فایل‌های Gradle/Workflow مرتبط بررسی شدند.
- [x] نام Product Flavor آزمایشی از `test` به `staging` تغییر کرد؛ شناسه بسته `.test` حفظ شد.
- [x] taskهای Gradle، مسیر Artifactها، نام APK، Workflowهای CI/APK/Instrumentation و سند قابلیت هماهنگ شدند.
- [x] تغییرات کد، Workflow و مستندات در یک commit تجمیع می‌شوند.
- [x] اجرای CI کنترل‌شده شماره ۱۰۲ روی commit اصلاح بررسی شد و با نتیجه success پایان یافت.
- [x] Unit Test مشترک و Build هر دو flavor در CI شماره ۱۰۲ موفق شدند.

## اولویت ۲ — Instrumentation
- [x] پس از تثبیت نام flavor، task و Workflow Instrumentation با variant جدید `staging` و مسیر گزارش‌های `stagingDebug` تطبیق داده شدند.
- [ ] خطای قبلی `SecurityException: Not allowed to stop service` با اجرای تازه Instrumentation بررسی شود.
- [ ] Workflow دستی Instrumentation روی commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` اجرا و نتیجه با SHA دقیق ثبت شود.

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
- [x] بررسی نتیجه CI روی commit اصلاح Workflow: run #101 با خطای flavor نامعتبر شکست خورد؛ Unit Test/Build اجرا نشدند.
- [x] در commit صرفاً مستنداتی `36a99e0e5bee57949f687c1b1f845169079960df` رفتار Skip بررسی شد؛ برای SHA و رویداد Push هیچ Workflow run ایجاد نشد.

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


### وضعیت آزمون عملی فیلتر مسیر
- [x] Push کنترل‌شده فقط Markdown ثبت شد و فهرست Workflow runs بررسی شد.
- [x] نتیجه با SHA دقیق در حافظه پروژه ثبت شد: `36a99e0e5bee57949f687c1b1f845169079960df`؛ تعداد runها صفر بود.


> **وضعیت اجرای دستی:** Workflow مستقل `.github/workflows/android-instrumentation.yml` فعال و روی variant جدید تنظیم شده است؛ اجرای `workflow_dispatch` برای commit فعلی هنوز ثبت نشده است. برای آغاز آن باید در GitHub Actions، Workflow «Android Instrumentation» و شاخه `develop` انتخاب و گزینه «Run workflow» اجرا شود. پس از آن باید گزارش ۱۲ تست و diagnostics بررسی شود.
