# اجرای آزمون‌های Android Instrumentation

> راهنمای فنی اجرای آزمون‌های instrumentation روی Emulator؛ جزئیات عمومی ساخت و نسخه‌بندی در سند [پلتفرم و ساخت نسخه‌ها](../features/platform-build.md) نگهداری می‌شود.

## تنظیمات اجرای معتبر

- مخزن: `alfamaniya/GhestYar`
- شاخه توسعه و آزمون: `develop`
- Workflow: `.github/workflows/android-instrumentation.yml`
- variant مورد انتظار: `stagingDebug`
- task مورد انتظار: `:composeApp:connectedStagingDebugAndroidTest`
- محیط فعلی: Android Emulator API 34
- این Workflow باید فقط روی شاخه `develop` اجرا شود؛ اجرای `main` نسخه قدیمی و variant متفاوتی را آزمایش می‌کند.

## رخداد ۲۰۲۶-۱۲-۲۹: سرویس پس‌زمینه Android 14

اجرای شماره ۳ با شناسه `52550162666` روی شاخه `main` و commit برابر `aa9b5ee801b7654e140620699b6999847cd2b665` انجام شد؛ بنابراین این اجرا اعتبارسنجی variant جدید staging نیست.

در این اجرا هر ۱۲ تست شروع شدند و ۱۱ تست عبور کردند. تست زیر شکست خورد:

`killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched`

علت ثبت‌شده در لاگ، `BackgroundServiceStartNotAllowedException` هنگام فراخوانی `startService()` از APK آزمون در وضعیت پس‌زمینه Android 14 بود. تغییر `android:exported` به `true` این محدودیت شروع سرویس پس‌زمینه را برطرف نمی‌کند. هشدارهای deprecated در Gradle/Kotlin و پیام strip نشدن کتابخانه‌های بومی علت این شکست نبودند.

## اصلاح ثبت‌شده در develop

- سرویس مخصوص APK آزمون به‌جای دریافت فرمان با `startService()`، به‌صورت bound service در فرایند جداگانه `:migration_worker` در دسترس قرار می‌گیرد.
- ارتباط بین فرایند تست و سرویس از طریق `Messenger` و پیام‌های IPC انجام می‌شود؛ Binder محلی برای این دو فرایند مناسب نیست.
- تست با `bindService(..., BIND_AUTO_CREATE)` متصل می‌شود، شروع مهاجرت و فرمان توقف فرایند را با پیام می‌فرستد و پس از پایان، اتصال را آزاد می‌کند.
- چون سرویس فقط از داخل APK آزمون فراخوانی می‌شود، مقدار `android:exported` در Manifest آزمون به `false` برمی‌گردد.
- Workflow پیش از ساخت Emulator شاخه `develop` را کنترل می‌کند تا اجرای اشتباه روی `main` زودتر متوقف شود.
- CI خودکار علاوه بر Unit Test و assemble، کامپایل سورس Android Instrumentation برای variant آزمایشی را نیز بررسی می‌کند؛ این مرحله جای اجرای واقعی روی Emulator را نمی‌گیرد.

## نتیجه CI شماره ۱۰۳ پس از ثبت اصلاح

- شاخه: `develop`
- commit: `a855070a4d77169b0ecbf3242c91a1ebc0aa3e55`
- run: #103، ID `52566163090`
- هر دو تلاش اجرا در مرحله آماده‌سازی job و پیش از Checkout شکست خوردند.
- خطای ثبت‌شده: `Unable to resolve action actions/setup-java@d1374f8ac74474200d16ef8ecee22c7ae7a51880`.
- شناسه commit یادشده با API مخزن رسمی `actions/setup-java` تطبیق داده شد و وجود دارد؛ اجرای مجدد نیز همان خطای resolve را تکرار کرد.
- بنابراین این run به کامپایل تست‌های instrumentation، Unit Test، Gradle یا assemble نرسید و هیچ نتیجه‌ای درباره صحت کد اصلاح‌شده نمی‌دهد.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52566163090

## وضعیت اعتبارسنجی و معیار پذیرش

اصلاح سورس و Workflow به‌تنهایی موفقیت تست را اثبات نمی‌کند. CI باید از مرحله آماده‌سازی Action عبور کند و سورس تست‌ها را کامپایل کند؛ سپس Workflow دستی از صفحه [Android Instrumentation در GitHub Actions](https://github.com/alfamaniya/GhestYar/actions/workflows/android-instrumentation.yml) با انتخاب شاخه `develop` اجرا شود.

معیار پذیرش: هر ۱۲ تست در `stagingDebug` موفق شوند و گزارش HTML/XML اجرای Emulator بررسی شود. تا ثبت چنین نتیجه‌ای، Instrumentation موفق اعلام نمی‌شود.

## محدودیت‌های مستقل

- موفقیت Unit Test مشترک یا ساخت APK، جایگزین Instrumentation نیست.
- این آزمون‌ها SQLCipher و مهاجرت آزمایشی را بررسی می‌کنند؛ SQLCipher همچنان به دیتابیس production وصل نیست و این کار به‌تنهایی مجوز فعال‌سازی آن نیست.
- اجرای Emulator، آزمون روی گوشی فیزیکی و آزمون واقعی Google Drive/OAuth سه اعتبارسنجی مستقل هستند.
