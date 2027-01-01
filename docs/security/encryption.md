# امنیت دیتابیس و پشتیبان‌گیری قسط‌یار

- **وضعیت:** دیتابیس محلی Android با SQLCipher رمزنگاری می‌شود؛ کلید آن با Android Keystore محافظت می‌شود. فایل Google Drive یک JSON خوانا و بدون رمزنگاری مستقل برنامه است.
- **نسخه فعلی بکاپ در کد:** ۵
- **نسخه فعلی دیتابیس در کد:** ۸
- **محدوده بکاپ:** Plan، Installment و شش جدول دفتر مالی.
- **تصمیم محصول:** رمز جداگانه یا لایه رمزنگاری اختصاصی برای فایل بکاپ اضافه نمی‌شود. مسئولیت نگهداری و امنیت حساب Google با کاربر است.
- **وضعیت CI/Release در ۲۰۲۷-۰۱-۰۱:** ساخت و اعتبارسنجی Production Release APK/AAB و ایجاد Draft نسخه v0.1.0 موفق بوده است؛ آزمون SQLCipher روی دستگاه Android و انتشار عمومی هنوز انجام نشده‌اند.

این سند رفتار پیاده‌سازی فعلی مخزن را توضیح می‌دهد. موفقیت هر Build یا آزمون فقط بر اساس اجرای واقعی و شواهد ثبت‌شده اعلام می‌شود.

## ۱. معماری کلی

قسط‌یار دو مسیر جداگانه دارد:

1. **دیتابیس محلی:** فایل دیتابیس Android با SQLCipher رمزنگاری می‌شود و کلید تصادفی آن با کلید AES ذخیره‌شده در Android Keystore محافظت می‌شود.
2. **پشتیبان Google Drive:** داده‌های انتخاب‌شده از دیتابیس به JSON تبدیل و در فضای اختصاصی برنامه یعنی appDataFolder ذخیره می‌شوند. خود فایل JSON رمزنگاری مستقل قسط‌یار ندارد.

رمزنگاری دیتابیس محلی مستقل از فرمت بکاپ است. حفاظت SQLCipher شامل فایل JSON ذخیره‌شده در Drive نمی‌شود. قسط‌یار رمز عبور یا رمزنگاری موازی برای بکاپ اضافه نمی‌کند؛ امنیت حساب و تنظیمات آن بر عهده کاربر و سازوکارهای Google است.

## ۲. دیتابیس محلی

مسیرهای اصلی:

- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidDatabase.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/security/DatabaseKeyManager.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/database/SqlCipherDriverFactory.kt

رفتار پیاده‌سازی‌شده:

- کلید دیتابیس از DatabaseKeyManager دریافت و به Factory درایور SQLCipher داده می‌شود.
- درایور از کتابخانه native SQLCipher و SupportOpenHelperFactory استفاده می‌کند.
- نسخه موقت کلید در حافظه پس از بازشدن اتصال و هنگام بسته‌شدن Helper پاک می‌شود.
- Foreign Key در درایور فعال است.
- FinancialLedgerTriggerInstaller و سپس BackupRestoreTriggerInstaller پس از ساخت Driver اجرا می‌شوند.
- Migrationهای SQLDelight دیتابیس را تا نسخه ۸ ارتقا می‌دهند. Migration شماره ۷، جدول داخلی BackupRestoreState و Trigger مخصوص بازیابی را اضافه می‌کند.

از دست‌رفتن کلید Android Keystore یا حذف داده‌های برنامه می‌تواند دسترسی به دیتابیس محلی همان دستگاه را غیرممکن کند؛ به همین دلیل تهیه بکاپ مستقل اهمیت دارد.

### آزمون SQLCipher روی Android

آزمون Instrumented SqlCipherSchemaMigrationTest مسیر مهاجرت واقعی دیتابیس رمزنگاری‌شده نسخه ۶ تا نسخه فعلی ۸ را از طریق Android SQLDelight Driver و SQLCipher بررسی می‌کند. این آزمون از CI عادی جداست و برای اجرای آن باید دستگاه Android واقعی با ADB متصل باشد. تا اجرای موفق روی دستگاه، نتیجه آزمون Instrumented تأییدشده محسوب نمی‌شود.

آزمون Process Death از `MigrationProcessDeathService` استفاده می‌کند که فقط توسط `androidInstrumentedTest/AndroidManifest.xml` تعریف می‌شود و در manifest تولیدی نیست. Signature permission در manifest برنامه اصلی تعریف شده و از آن برنامه و APK تست درخواست می‌شود؛ owner permission برنامه اصلی است و requester APK تست است. دسترسی به سرویس از طریق `android:permission` signature در Manifest enforce می‌شود؛ `onBind` دیگر UID/package را تکراری بررسی نمی‌کند و پیام migration فقط target package مجاز را می‌پذیرد. Kotlin Standard Library در runtime Android Instrumented Test بسته می‌شود تا سرویس dedicated process نیازهای Kotlin runtime را داشته باشد.

## ۳. پشتیبان Google Drive

کدهای اصلی:

- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/BackupData.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveBackupService.kt

| ویژگی | مقدار |
|---|---|
| نام فایل | ghestyar-backup.json |
| محل ذخیره | appDataFolder |
| مقدار format | ghestyar-backup |
| نسخه خروجی | 5 |
| قالب فایل | JSON خوانا، بدون رمزنگاری مستقل |

### داده‌های نسخه ۵

نسخه ۵ داده‌های زیر را با شناسه‌ها و روابطشان صادر و بازیابی می‌کند:

- InstallmentPlan
- Installment
- Payment
- PaymentRefund
- InstallmentCharge
- PaymentAllocation
- PaymentAllocationReversal
- LegacyInstallmentPaymentState

جدول‌های SyncOutbox و SyncTombstone در این قالب نیستند؛ همگام‌سازی واقعی چنددستگاهی هنوز پیاده‌سازی نشده است.

### سازگاری نسخه‌های قدیمی

- Export جدید همیشه نسخه ۵ تولید می‌کند.
- Import نسخه‌های JSON شماره ۱ تا ۵ را می‌پذیرد.
- فایل‌های نسخه ۱ تا ۴ فقط Plan و Installment را دارند. اگر روی دستگاه مقصد حتی یک رکورد از دفتر مالی وجود داشته باشد، بازیابی نسخه قدیمی پیش از نخستین تغییر متوقف می‌شود.
- این محدودیت مانع حذف یا باقی‌ماندن ناقص تاریخچه مالی در زمان بازیابی بکاپ قدیمی می‌شود.
- قالب رمزنگاری‌شده قدیمی ghestyar-encrypted-backup و جریان رمز بازیابی در مسیر فعلی Import پشتیبانی نمی‌شوند.

## ۴. ایمنی بازیابی نسخه ۵

بازیابی نسخه ۵ در یک تراکنش دیتابیس انجام می‌شود:

1. ساختار کلی JSON، نسخه و ارتباط اقساط با طرح‌ها بررسی می‌شود.
2. نشانگر داخلی BackupRestoreState در همان تراکنش فعال می‌شود.
3. رکوردهای مالی فعلی با ترتیب وابستگی حذف می‌شوند.
4. طرح‌ها و اقساط درج می‌شوند.
5. Payment، Charge، Allocation، Refund، Reversal و Legacy state درج می‌شوند.
6. Trigger درج Allocation فقط در زمان وجود نشانگر بازیابی از اعتبارسنجی مرحله‌ای Allocation صرف‌نظر می‌کند؛ این کار برای حفظ تخصیص‌های تاریخی لازم است که بعداً برگشت خورده‌اند یا به Payment/Charge باطل‌شده متصل‌اند.
7. Foreign Key و CHECK constraintهای SQLite در تمام مدت فعال می‌مانند.
8. پس از درج همه رکوردها، مانده تخصیص‌نیافته Payment، مانده اقساط و مانده Charge بررسی می‌شوند. هر مانده منفی باعث خطا و Rollback کامل می‌شود.
9. نشانگر بازیابی پیش از پایان تراکنش حذف می‌شود.

اگر هر مرحله شکست بخورد، تراکنش کامل Rollback می‌شود و داده‌های قبلی باید بدون تغییر باقی بمانند. نشانگر داخلی نیز به‌علت قرارگرفتن در همان تراکنش، در صورت Rollback باقی نمی‌ماند.

## ۵. محافظت نسخه‌های ۱ تا ۴

BackupRestoreGuard تعداد رکوردهای موجود در Payment، PaymentRefund، PaymentAllocation، InstallmentCharge و LegacyInstallmentPaymentState را بررسی می‌کند. وجود هرکدام باعث رد بازیابی نسخه‌های ۱ تا ۴ می‌شود؛ حتی اگر رکورد وضعیت VOIDED داشته باشد.

این محافظ درون تراکنش و پیش از نخستین تغییر اجرا می‌شود. در صورت ردشدن عملیات، پیام فارسی اعلام می‌کند که هیچ داده‌ای تغییر نکرده است.

## ۶. محدوده دسترسی Google Drive

قسط‌یار از Scope محدود زیر استفاده می‌کند:

~~~text
https://www.googleapis.com/auth/drive.appdata
~~~

- این Scope برای فضای اختصاصی داده برنامه است و دسترسی عمومی به فایل‌ها و پوشه‌های عادی Drive درخواست نمی‌کند.
- ارتباط شبکه با Google Drive از HTTPS استفاده می‌کند.
- قطع اتصال یا لغو مجوز برنامه لزوماً فایل ذخیره‌شده در Drive را حذف نمی‌کند.
- دسترسی غیرمجاز به حساب Google یا مجوز معتبر برنامه می‌تواند محتوای JSON خوانا را در معرض افشا قرار دهد.
- حفاظت از حساب Google و انتخاب تنظیمات امنیتی آن بر عهده کاربر است؛ برنامه رمز جداگانه یا سامانه امنیتی موازی برای بکاپ ارائه نمی‌کند.

## ۷. وضعیت اعتبارسنجی و کارهای باقیمانده

### شواهد جاری

- [Android Test APK run 53157050491](https://github.com/alfamaniya/GhestYar/actions/runs/53157050491) موفق بوده است؛ Shared Unit اجرا، APK امضاشده Staging Debug ساخته و بررسی هویت/گواهی شده و Artifact بارگذاری شده است.
- [Android Signed Draft Release run 53157069981](https://github.com/alfamaniya/GhestYar/actions/runs/53157069981) موفق بوده است؛ Shared Unit، ساخت Production Release APK/AAB، بررسی هویت، SHA-1 گواهی رسمی، zipalign و امضای AAB موفق شده‌اند و Draft همراه SHA256SUMS ایجاد شده است.
- [CI مربوط به PR شماره ۸](https://github.com/alfamaniya/GhestYar/actions/runs/53156417004) Shared Unit و هر دو Android Unit Task را موفق اجرا کرده است.
- CI Push شماره 53156884874 روی main به‌دلیل نبودن نشانگر `[run ci]` در پیام Commit به‌صورت `skipped` پایان یافت؛ این نتیجه شکست آزمون نیست.
- Draft Release برابر انتشار عمومی نیست. در مخزن دو Draft با نام نسخه v0.1.0 وجود دارند؛ قبل از انتشار باید یک Draft نهایی انتخاب و از انتشار تکراری جلوگیری شود.

### کارهای باز

1. **آزمون Instrumented:** مهاجرت SQLCipher نسخه ۶ تا ۸ و مسیر واقعی Restore روی دستگاه Android واقعی اجرا شود.
2. **Restore روی دستگاه:** round-trip و Rollback نسخه ۵ با SQLCipher و داده واقعی روی دستگاه آزموده شود؛ سناریوهای خارجی Google Drive نیز بررسی شوند.
3. **آزمون‌های UI:** بازبینی تعاملی Backup/Restore، خطاها و جریان‌های مالی روی دستگاه واقعی انجام شود.
4. **آزمون‌های مالی:** تست رقابت چند writer، retry و Sync چنددستگاهی همچنان باقی است.

## ۸. اجرای آزمون Instrumented روی دستگاه واقعی

شبیه‌ساز برای این پروژه لازم نیست. برای اجرای آزمون SQLCipher، یک دستگاه Android واقعی را با USB debugging به محیط توسعه متصل و سپس دستور زیر را اجرا کنید:

~~~bash
./gradlew :composeApp:connectedStagingDebugAndroidTest
~~~

این آزمون به‌صورت خودکار در CI عادی اجرا نمی‌شود؛ نتیجه آن باید جداگانه از گزارش آزمون دستگاه ثبت شود.

## ۹. امضای Android و Secrets در GitHub Actions

تمام Variantهای Android، شامل Staging/Production و Debug/Release، با یک Keystore رسمی پروژه امضا می‌شوند. کنترل اجباری موجود در `composeApp/build.gradle.kts` عمداً حفظ شده است: هر Task با نام `assemble*` یا `bundle*` در نبود هر سه متغیر امضا و فایل `composeApp/ghestyar-release.keystore` با خطا متوقف می‌شود؛ هیچ امضای Debug پیش‌فرض یا کلید جایگزینی مجاز نیست.

در مخزن GitHub، Environment با نام دقیق `ghestyar-release` باید ساخته شود و چهار مقدار زیر به‌عنوان **Environment Secrets** در همان Environment ذخیره شوند:

- `GHESYAR_RELEASE_KEYSTORE_BASE64`: محتوای فایل Keystore رسمی به‌صورت Base64.
- `GHESYAR_RELEASE_STORE_PASSWORD`: رمز مخزن Keystore.
- `GHESYAR_RELEASE_KEY_ALIAS`: نام Alias کلید رسمی.
- `GHESYAR_RELEASE_KEY_PASSWORD`: رمز کلید Alias.

هر سه متغیر رمز/alias در مرحله Gradle Build به محیط تزریق می‌شوند. Workflowهای `android-apk.yml` و `android-release.yml` و Job ساخت امضاشده در `ci.yml` از همین Environment استفاده می‌کنند. فایل Keystore فقط حین Job بازسازی می‌شود، مجوز فایل محدود می‌شود و در پایان Job حذف می‌شود؛ هیچ مقدار محرمانه‌ای چاپ یا Commit نمی‌شود.

SHA-1 گواهی مورد انتظار پروژه `15814ffd344e272549c4c31830fbc6aa5e6c2ebf` است و Workflowهای ساخت APK/Release آن را روی Artifact خروجی کنترل می‌کنند.

CI آزمون‌های Shared و Android Unit را بدون Secrets اجرا می‌کند. ساخت APK امضاشده در Pull Requestها عمداً Skip می‌شود، زیرا Secrets نباید در اختیار کد PR، به‌ویژه Forkها، قرار گیرند. APKهای Debug مربوط به هر دو Flavor فقط پس از موفقیت آزمون‌ها و در Push به `main` یا `develop`، یا اجرای دستی روی همین شاخه‌ها، با Environment رسمی ساخته می‌شوند. در نتیجه Fork PR بدون Secret می‌تواند آزمون‌ها را اجرا کند، اما Artifact امضاشده تولید نمی‌کند.

### مسیر artifactهای Production Release

Workflow انتشار فقط Variant تولیدی را می‌سازد:

~~~bash
./gradlew :composeApp:assembleProductionRelease :composeApp:bundleProductionRelease
~~~

خروجی‌های مورد انتظار:

~~~text
composeApp/build/outputs/apk/production/release/composeApp-production-release.apk
composeApp/build/outputs/bundle/productionRelease/composeApp-production-release.aab
~~~

این مسیرها با اجرای موفق Workflow شماره 53157069981 در ۱ ژانویه ۲۰۲۷ تأیید شده‌اند.
