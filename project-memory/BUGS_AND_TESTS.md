# باگ‌ها، آزمون‌ها و شواهد فنی

> این فایل دفتر شواهد است، نه فهرست حدس‌ها. آخرین بازبینی: ۲۰۲۶-۱۲-۲۹.

## موارد باز و شکست‌های شناخته‌شده

### ۱. نام flavor آزمایشی نامعتبر — رفع شد
- نام flavor از test به staging تغییر کرد و شناسه بسته com.alfamaniya.ghestyar.test حفظ شد.
- CI #102، ID 52547456589، روی commit 5ea00627f89d93424a23d0898ad8d4eee0051e7f موفق شد؛ Shared Unit Test و ساخت هر دو Debug APK تأیید شدند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589

### ۲. Android 14 و سرویس تست — حل‌نشده/تأییدنشده
- تست killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched در اجرای قدیمی main با BackgroundServiceStartNotAllowedException شکست خورد.
- در develop، کد تست به bound service و Messenger IPC تغییر یافت؛ اما اجرای واقعی پس از اصلاح موفقیت‌آمیز تأیید نشد.
- CI #103، ID 52566163090، پیش از Checkout به علت resolve نشدن actions/setup-java شکست خورد و هیچ task Gradle اجرا نکرد.
- به دستور مدیر پروژه در ۲۰۲۶-۱۲-۲۹، اجرای Android Instrumentation از CI حذف شد. بنابراین این تست دیگر در CI کامپایل یا اجرا نمی‌شود.

### ۳. SHA نامعتبر actions/setup-java در CI — اصلاح شد؛ اجرای مجدد در حال بررسی
- پس از انتقال develop به main، CI #108، ID 52581742900، با خطای Unable to resolve action actions/setup-java شکست خورد.
- خطا به SHA اشتباه اکشن در .github/workflows/ci.yml مربوط بود؛ Job فقط در مرحله آماده‌سازی متوقف شد و هیچ task Gradle اجرا نشد.
- SHA به مقدار رسمی تگ v6.3.0 اصلاح شد: d1374f8ac74474200d16ef8ecee22c7ae7a51880.
- commit اصلاح: 6349ad2bac213fc3904f369099e848f00206cbdf.
- CI #109، ID 52581885182، روی همین commit ایجاد شد. در آخرین بررسی، آماده‌سازی Job، Checkout و Setup Java موفق بودند و Setup Gradle در حال اجرا بود؛ نتیجه نهایی هنوز ثبت نشده است.
- شواهد CI #108: https://github.com/alfamaniya/GhestYar/actions/runs/52581742900
- شواهد CI #109: https://github.com/alfamaniya/GhestYar/actions/runs/52581885182

## وضعیت فعلی تست‌ها
- CI خودکار: Shared Unit Test و assembleStagingDebug و assembleProductionDebug.
- Android Instrumentation: Workflow مستقل و مرحله compile در CI حذف شده‌اند.
- سورس تست‌ها در androidInstrumentedTest باقی مانده، ولی اجرای آن در CI پوشش داده نمی‌شود.
- تست واقعی گوشی یا Emulator پس از اصلاح Messenger هنوز تأیید نشده است.
- Google OAuth در flavor آزمایشی هنوز نیازمند ثبت package ID و SHA-1 و آزمون login واقعی است.
- Release signing: Keystore و چهار GitHub Actions Secret هنوز آماده نشده‌اند.
- SQLCipher در production فعال نیست؛ دیتابیس Android SQLite عادی است.

## شواهد قبلی
- CI #102: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589
- CI #103 (شکست Runner پیش از Gradle): https://github.com/alfamaniya/GhestYar/actions/runs/52566163090
- Instrumentation قدیمی (۱۱ از ۱۲): https://github.com/alfamaniya/GhestYar/actions/runs/52550162666

## قالب ثبت آزمون جدید
برای هر اجرا، تاریخ، شاخه و SHA، نام Workflow، taskها، نتیجه، خطا و لینک شواهد ثبت شود. هیچ آزمون یا Build اجرا نشده‌ای را موفق اعلام نکن.

## CI مستندات
- paths-ignore برای Markdown/MDX و مسیرهای docs، project-memory و .agents فعال است.
- Push صرفاً مستنداتی در commit 36a99e0e5bee57949f687c1b1f845169079960df بدون Workflow run تأیید شد.
