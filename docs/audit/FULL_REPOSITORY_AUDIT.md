# ممیزی مخزن GhestYar — گزارش مستقل

- تاریخ ممیزی اصلی: ۲۰۲۷-۰۱-۰۱
- تاریخ بازنگری سند: ۲۰۲۷-۰۱-۰۱
- مخزن: https://github.com/alfamaniya/GhestYar
- شاخه مبنای گزارش: main
- Commit مبنای گزارش اصلی: 3c9e2e3798566d7e151629b1f647bdaf0ba73ba7
- Commit فعلی مخزن محلی در بازنگری: 7a7111d6fe73858218705dac9839f76f43e1bd6a
- روش بازنگری: تطبیق سند با Git و فایل‌های جاری مخزن؛ بررسی ادعاهای سخت، شمارش‌ها و طبقه‌بندی‌ها
- نوع ممیزی: بازبینی ایستای کد، معماری، داده، امنیت، مستندات، تست و CI/CD
- وضعیت: این سند بازنگری‌شده است؛ هیچ تستی دوباره اجرا نشده و هیچ نتیجه‌ای از اجرای زنده تلقی نمی‌شود.

> **محدودیت مهم دامنه:** درخت مخزن به‌طور کامل فهرست‌برداری شده است (۱۴۳ فایل). بازبینی عمیق خط‌به‌خط بر مسیرهای پرریسک دیتابیس، مهاجرت، دفتر مالی، بکاپ، امنیت، راه‌اندازی Android و CI/CD متمرکز بوده است. در این نوبت نمی‌توانم ادعا کنم که تک‌تک ۱۴۳ فایل، از جمله تمام منابع ظاهری و محتوای راهنما، به‌صورت مستقل و خط‌به‌خط تأیید شده‌اند. بنابراین این سند یافته‌های مستند و محدودیت‌های پوشش را ثبت می‌کند و **گواهی تکمیل ممیزی خط‌به‌خط همه فایل‌ها نیست**. فایل‌هایی که پوشش محتوایی کامل آن‌ها احراز نشده، در بخش ۶ به‌عنوان «نیازمند بازبینی تکمیلی» در نظر گرفته می‌شوند؛ از ارائه عدد ساختگی برای آن‌ها خودداری شده است.

---

## ۱. مشخصات مخزن

| مورد | مقدار |
|---|---|
| نام | GhestYar |
| مالک/مخزن | alfamaniya/GhestYar |
| شاخه مبنا | main |
| Commit مبنا | 3c9e2e3798566d7e151629b1f647bdaf0ba73ba7 |
| Commit گزارش اصلی | 3c9e2e3798566d7e151629b1f647bdaf0ba73ba7 |
| Commit محلی بازنگری‌شده | 7a7111d6fe73858218705dac9839f76f43e1bd6a |
| وضعیت | مخزن عمومی و غیرآرشیوی |
| ماژول‌های Gradle | composeApp و shared |
| پایگاه داده | SQLDelight / SQLite با SQLCipher در Android |
| پشتیبان ابری | Google Drive API v3، فضای appDataFolder |

### فناوری‌ها و وابستگی‌های اصلی

- Kotlin Multiplatform 2.1.21 و Compose Multiplatform 1.8.2
- Android Gradle Plugin 8.10.1
- SQLDelight 2.0.2
- SQLCipher Android 4.22.0
- AndroidX Activity Compose، Lifecycle، WorkManager و SQLite
- OkHttp 4.12.0
- Google Play Services Auth 22.0.0
- kotlinx-datetime 0.7.1
- Gradle مورد استفاده در CI: نسخه 8.14.3 و Java 17

هر دو ماژول در فایل‌های Gradle فقط androidTarget تعریف کرده‌اند؛ وجود commonMain به‌تنهایی به معنی تولید خروجی iOS، Web یا Desktop نیست.

## ۲. تاریخ، محدوده و روش ممیزی

مبنای گزارش اصلی، snapshot شاخه main در Commit 3c9e2e3798566d7e151629b1f647bdaf0ba73ba7 است. این سند در بازنگری با وضعیت Git محلی Commit 7a7111d6fe73858218705dac9839f76f43e1bd6a تطبیق داده شده است. شمارش ۱۴۳ فایل به snapshot گزارش اصلی تعلق دارد و نباید به‌عنوان شمارش قطعی درخت فعلی با تغییرات بعدی تفسیر شود.

روش بررسی:
1. بررسی ساختار مخزن، README، Gradle، Manifestها و Workflowها.
2. بررسی مسیرهای داده و معماری: مدل‌ها، Repositoryها، SQLDelight، Migrationها و Triggerها.
3. بررسی مسیرهای مالی: Payment، Allocation، Refund، Reversal و Charge.
4. بررسی SQLCipher، کلید دیتابیس، مهاجرت plaintext و Backup/Restore.
5. بررسی مسیرهای UI مرتبط با وضعیت مالی، حذف، تقویم و یادآوری.
6. بررسی تست‌ها و نتایج واقعی GitHub Actions؛ تفکیک نتیجه تاریخی CI از وضعیت Commit فعلی.
7. مقایسه مستندات با رفتار قابل مشاهده در کد.
8. عدم اجرای Build، تست، نصب پکیج یا دستور تغییردهنده وضعیت.

### کارهایی که عمداً اجرا نشدند

- هیچ Gradle task، Build، Unit Test یا Instrumented Test در این ممیزی اجرا نشد؛ اجرای Gradle می‌تواند cache و پوشه‌های build ایجاد کند یا وابستگی دریافت کند.
- هیچ تستی روی Emulator یا دستگاه Android اجرا نشد.
- هیچ درخواست تغییر در فایل‌های موجود، حذف، جابه‌جایی، بازنویسی، Commit کد یا Push کد انجام نشد.
- وضعیت Branch Protection و تنظیمات خصوصی Repository Secrets از سطح دسترسی عمومی قابل تأیید نبود.

## ۳. خلاصه وضعیت کلی

**وضعیت کلی: نیازمند اصلاح چند ریسک مهم پیش از انتشار عمومی و تکمیل پوشش ممیزی.**

هسته دفتر مالی از نظر مدل داده و Triggerهای SQLite نسبتاً غنی است. تست‌های دیتابیس سناریوهای مهمی مانند تخصیص بیش از مانده، ارز ناسازگار، Refund، Reversal، Charge و وضعیت VOIDED را پوشش می‌دهند. استفاده از SQLCipher، Android Keystore، محدودکردن Scope گوگل به drive.appdata و غیرفعال‌بودن cleartext نیز نقاط مثبت امنیتی هستند.

با این حال، چند مشکل مهم وجود دارد:
- Workflow اصلی CI، در Pull Requestهای داخل همان مخزن، اسرار امضای Release را در اختیار کد قابل‌تغییر PR قرار می‌دهد.
- مهاجرت دیتابیس قدیمی plaintext به دیتابیس SQLCipher در مسیر راه‌اندازی برنامه فعال نشده است.
- Restore نسخه ۵ برخی Triggerهای قواعد کسب‌وکار را دور می‌زند، ولی اعتبارسنجی پس از Restore همه همان قواعد را بازبینی نمی‌کند.
- بعضی صفحات و سیستم یادآوری هنوز به isPaid قدیمی متکی‌اند و با Financial Ledger هم‌منبع نیستند.
- مسیرهای حذف با وجود محدودیت Foreign Key، خطا را در UI مدیریت نمی‌کنند.
- اعتبارسنجی و قالب یکنواخت تاریخ شمسی در چند مسیر مالی ناقص است.
- آخرین اجرای موفق CI روی Commit قدیمی‌تر از Commit فعلی است.

### شمارش یافته‌ها

| اولویت | تعداد |
|---|---:|
| Critical | ۰ |
| High | ۴ |
| Medium | ۹ |
| Low | ۵ |
| Informational | ۱ |
| **مجموع** | **۱۹** |

این تعداد، تعداد یافته‌های ثبت‌شده در این سند است؛ به معنی شمارش تمام مشکلات ممکن در فایل‌هایی که بازبینی خط‌به‌خط آن‌ها تکمیل نشده نیست.

## ۴. ساختار و معماری

### ۴.۱ ماژول‌ها

- **composeApp:** رابط Compose، Activity اندروید، تنظیمات، اعلان‌ها، Backup/Drive و کدهای پلتفرم.
- **shared:** مدل‌های دامنه، Repositoryها، UseCaseهای Plan/Installment، SQLDelight و Migrationها.
- **docs:** طراحی، وضعیت معماری، امنیت، نقشه راه و سناریوهای آزمون.
- **.github/workflows:** CI، ساخت APK تست و آماده‌سازی Draft Release.

### ۴.۲ معماری داده

- InstallmentPlan و Installment در Plan.sq تعریف شده‌اند.
- هسته مالی شامل Payment، PaymentAllocation، PaymentRefund، PaymentAllocationReversal، InstallmentCharge و LegacyInstallmentPaymentState است.
- محاسبات مانده با Viewهای SQL انجام می‌شوند.
- قواعد بین‌ردیفی با Triggerهای نصب‌شونده توسط FinancialLedgerTriggerInstaller و BackupRestoreTriggerInstaller اعمال می‌شوند.
- دسترسی پلتفرمی به دیتابیس از AndroidDatabase و SqlCipherDriverFactory انجام می‌شود.
- Repository مالی در حال حاضر مستقیماً از UI فراخوانی می‌شود؛ UseCaseهای موجود عمدتاً مربوط به Plan و Installment هستند. این تصمیم در مستندات نیز ثبت شده و به‌تنهایی نقص قطعی محسوب نمی‌شود، اما مرز مسئولیت UI و عملیات مالی را باریک می‌کند.

### ۴.۳ محدودیت چندسکویی

README پروژه را چندسکویی معرفی می‌کند، اما در هر دو فایل shared/build.gradle.kts و composeApp/build.gradle.kts فقط androidTarget تعریف شده است. در snapshot فعلی، خروجی عملیاتی iOS، Web یا Desktop پیکربندی نشده است. اگر دامنه محصول فعلاً Android-only باشد، این موضوع محدودیت اعلام‌شده است؛ در غیر این صورت README بیش از قابلیت واقعی ادعا می‌کند.

## ۵. یافته‌ها و نواقص

### AUDIT-001 — افشای اسرار امضای Release به کد Pull Request داخلی

- **وضعیت:** ضعف پیکربندی امنیتی تأییدشده
- **اولویت:** High
- **فایل:** .github/workflows/ci.yml
- **خطوط:** 14–24، 64–75، 78–89
- **شرح:** Workflow روی pull_request اجرا می‌شود. شرط مرحله آماده‌سازی Keystore و Build اجازه می‌دهد اگر PR از شاخه‌ای در همان Repository آمده باشد، چهار Secret مربوط به Keystore و رمزهای امضا در اختیار Job قرار گیرند. Gradle و اسکریپت‌های Build از کد PR اجرا می‌شوند؛ بنابراین تغییر مخرب در build.gradle.kts یا کد Gradle می‌تواند متغیرهای محیطی یا Keystore آماده‌شده را بخواند و به بیرون ارسال کند.
- **شواهد:** شرط head.repo.full_name == github.repository در خطوط 64 و 79، Secretهای RELEASE_KEYSTORE_BASE64 و سه رمز امضا در خطوط 66 و 81–83 و اجرای Gradle در خط 89.
- **تأثیر:** افشای کلید امضای Release و امکان امضای APK/AAB خارج از کنترل انتشار رسمی.
- **راهکار پیشنهادی:** Jobهای PR باید بدون هیچ Secret اجرا شوند. ساخت امضاشده فقط در Workflow مورداعتماد، پس از تأیید انسانی یا از طریق Environment محافظت‌شده انجام شود. تست PR و Build امضاشده از هم جدا شوند.

### AUDIT-002 — مهاجرت دیتابیس plaintext به SQLCipher در راه‌اندازی فعال نشده است

- **وضعیت:** ریسک سازگاری ارتقا با شواهد مستقیم؛ نتیجه روی دستگاه اجرا نشده است
- **اولویت:** High
- **فایل‌ها:** PlaintextDatabaseMigrator.kt، AndroidDatabase.kt، AndroidAppDependencies.kt
- **خطوط:** PlaintextDatabaseMigrator.kt: 10–16 و 22–32؛ AndroidDatabase.kt: 13–20؛ AndroidAppDependencies.kt: 31–37
- **شرح:** PlaintextDatabaseMigrator فقط نسخه رمزنگاری‌شده staging را آماده و اعتبارسنجی می‌کند. مستندات خود کلاس تصریح می‌کند که Activation مرحله‌ای جداگانه و آینده است. در مقابل AndroidDatabase.get مستقیماً DatabaseKeyManager را فراخوانی و SqlCipherDriverFactory را برای فایل ghestyar.db باز می‌کند؛ مسیر تشخیص دیتابیس قدیمی و جایگزینی کنترل‌شده staging در این مسیر دیده نمی‌شود.
- **شواهد:** ثابت DATABASE_NAME در هر دو مسیر یکسان است؛ PlaintextDatabaseMigrator در خطوط 13–15 فعال‌سازی را به آینده موکول می‌کند؛ AndroidDatabase در خطوط 17–20 مستقیماً SQLCipher را باز می‌کند.
- **تأثیر:** نصب‌هایی که از نسخه قدیمی با SQLite بدون رمزنگاری ارتقا می‌یابند ممکن است نتوانند دیتابیس موجود را باز کنند و داده‌های قبلی در دسترس برنامه قرار نگیرد.
- **راهکار پیشنهادی:** قبل از بازکردن دیتابیس، فرمت فایل موجود تشخیص داده شود؛ مهاجرت staging، تأیید داده‌ها، جابه‌جایی اتمیک، بازیابی در صورت شکست و تست ارتقای واقعی از نسخه قدیمی تا نسخه جاری در مسیر Production فعال شوند. تا قبل از آن، انتشار ارتقایی برای کاربران دارای دیتابیس قدیمی پرریسک است.

### AUDIT-003 — اعتبارسنجی Backup/Restore همه قواعد مالی را پوشش نمی‌دهد

- **وضعیت:** شکاف اعتبارسنجی تأییدشده؛ سوءاستفاده نیازمند فایل پشتیبان ناسازگار یا دست‌کاری‌شده است
- **اولویت:** High
- **فایل‌ها:** BackupRestoreTriggerInstaller.kt، BackupData.kt، BackupValidation.sq
- **خطوط:** BackupRestoreTriggerInstaller.kt: 16–42؛ BackupData.kt: 181–187 و 306–316؛ BackupValidation.sq: 1–10
- **شرح:** هنگام Restore، وجود BackupRestoreState باعث می‌شود Trigger درج PaymentAllocation اجرا نشود. این Trigger در حالت عادی تأیید می‌کند Payment تأییدشده باشد، ارز Payment با Plan برابر باشد، مقصد Charge از نوع ADD و فعال باشد و محدودیت مانده رعایت شود. اعتبارسنجی پس از Restore فقط سه شمارنده مانده منفی Payment، Installment و Charge را بررسی می‌کند.
- **شواهد:** شرط WHEN NOT EXISTS در Trigger خطوط 18–19 و قواعد خطوط 21–42؛ کوئری BackupValidation فقط سه شمارنده مانده منفی را می‌شمارد.
- **تأثیر:** فایل JSON ناسازگار می‌تواند Allocation با ارز ناسازگار یا Allocation به Charge نامعتبر/کاهشی را وارد کند، در حالی که مانده‌های محاسبه‌شده الزاماً منفی نمی‌شوند. در نتیجه ممکن است مبلغی از اعتبار Payment کم شود ولی به تعهد معتبر مقصد منتقل نشود.
- **راهکار پیشنهادی:** اعتبارسنجی پس از Restore باید تمام invariantهای Trigger را با درنظرگرفتن تاریخچه VOIDED و Reversal بررسی کند؛ از جمله تطبیق ارز، تطبیق Plan و مقصد، نوع/effect/status مقصد، وضعیت Payment، جمع Reversalها و مانده خالص هر Payment و مقصد. تست BackupData برای هر invariant bypassشده اضافه شود.

### AUDIT-004 — وضعیت قدیمی isPaid همچنان در مسیرهای فعال UI و Reminder استفاده می‌شود

- **وضعیت:** ناهماهنگی رفتاری تأییدشده
- **اولویت:** High
- **فایل‌ها:** InstallmentManagementPages.kt، InstallmentLocalDataSource.kt، AppScreenContent.kt، AndroidReminderScheduler.kt
- **خطوط:** InstallmentManagementPages.kt: 58–70، 409–411 و 638–652؛ InstallmentLocalDataSource.kt: 73–80؛ AppScreenContent.kt: 181–186؛ AndroidReminderScheduler.kt: 46–48، 94–103 و 164–168
- **شرح:** پرداخت واقعی در Financial Ledger ثبت می‌شود و مسیر جدید وضعیت را از مانده محاسبه می‌کند؛ اما PlansPage تعداد پرداخت‌شده را از item.isPaid می‌شمارد، RowsPage همان Flag را نمایش می‌دهد و AndroidReminderScheduler فقط Installmentهای دارای isPaid=false را زمان‌بندی می‌کند. EditPage نیز همچنان اجازه تغییر مستقیم isPaid را می‌دهد و از مسیر AllInstallments قابل دسترسی است.
- **شواهد:** Repository مالی هنگام ثبت Payment، جدول Installment.isPaid را به‌روزرسانی نمی‌کند؛ EditPage در خطوط 646 و 651 مستقیماً Flag را تغییر می‌دهد؛ Scheduler در خطوط 46–48 و 96–103 به همان Flag وابسته است.
- **تأثیر:** قسطی که با Payment واقعی تسویه شده ممکن است در RowsPage پرداخت‌نشده بماند و همچنان یادآوری بگیرد. برعکس، تغییر دستی isPaid می‌تواند یادآوری را متوقف کند، در حالی که مانده مالی هنوز باز است.
- **راهکار پیشنهادی:** همه صفحات و Reminderها فقط از یک منبع محاسبه‌شده مبتنی بر Financial Ledger استفاده کنند. EditPage نباید امکان ثبت پرداخت با تغییر مستقیم Flag قدیمی را ارائه دهد. Legacy state باید به‌صورت وضعیت مستقل و صریح نمایش داده شود.

### AUDIT-005 — خطاهای Foreign Key در عملیات حذف در UI مدیریت نمی‌شوند

- **وضعیت:** مسیر شکست قابل اثبات از روی کد؛ اجرای UI انجام نشده است
- **اولویت:** Medium
- **فایل‌ها:** AllInstallmentsScreen.kt، ArchivedInstallmentsScreen.kt، AppScreenContent.kt، InstallmentManagementState.kt، Plan.sq و FinancialLedger.sq
- **خطوط:** AllInstallmentsScreen.kt: 155–165؛ ArchivedInstallmentsScreen.kt: 80–89؛ AppScreenContent.kt: 91 و 140–145؛ InstallmentManagementState.kt: 121–123 و 140–147؛ Plan.sq: 15–24 و 93–97
- **شرح:** UI حذف دائمی قسط و Plan را ارائه می‌کند. اما Allocation، Charge و Legacy state می‌توانند با Foreign Key مانع حذف شوند. تست FinancialLedgerDatabaseTest نیز صریحاً جلوگیری از حذف Plan دارای سابقه مالی را تأیید می‌کند. فراخوانی‌های delete در State/UI بدون try/catch یا پیام قابل‌فهم انجام می‌شوند.
- **تأثیر:** تلاش برای حذف رکورد دارای سابقه مالی می‌تواند Exception را تا UI بالا ببرد و برنامه را از مسیر تعامل خارج کند؛ کاربر نیز دلیل عدم حذف را نمی‌بیند.
- **راهکار پیشنهادی:** قبل از نمایش حذف دائمی، وابستگی‌های مالی بررسی و حذف مسدود شود؛ یا Exception در لایه State مدیریت و پیام روشن نمایش داده شود. در صورت وجود سابقه مالی، Archive باید مسیر پیش‌فرض باشد.

### AUDIT-006 — تاریخ شمسی غیر canonical می‌تواند ترتیب زمانی را خراب کند

- **وضعیت:** نقص اعتبارسنجی/نرمال‌سازی تأییدشده
- **اولویت:** Medium
- **فایل‌ها:** JalaliDate.kt، InstallmentManagementPages.kt، AllInstallmentsScreen.kt، FinancialHomeScreen.kt
- **خطوط:** JalaliDate.kt: 31–33 و 35–42؛ InstallmentManagementPages.kt: 638–652؛ AllInstallmentsScreen.kt: 56–59 و 90–95؛ FinancialHomeScreen.kt: 84–87
- **شرح:** isValidJalaliDate قالب‌های بدون صفر ابتدایی مانند 1405/2/3 را معتبر می‌پذیرد. normalizeJalaliDate فقط رقم و جداکننده را تبدیل می‌کند و روز/ماه را به دو رقم ثابت تبدیل نمی‌کند. EditPage تاریخ را از TextField آزاد می‌گیرد و همان مقدار را ذخیره می‌کند. در چند صفحه، مقایسه و مرتب‌سازی تاریخ با مقایسه String انجام می‌شود.
- **تأثیر:** تاریخ معتبر ولی بدون padding می‌تواند در مقایسه لغوی قبل/بعد از تاریخ واقعی قرار گیرد و در فهرست سررسیدها، تشخیص معوق‌بودن و ترتیب نمایش خطا ایجاد کند.
- **راهکار پیشنهادی:** یک parser واحد تاریخ را به JalaliDate تبدیل کند و ذخیره‌سازی همیشه به YYYY/MM/DD با padding ثابت انجام شود. مقایسه و sort بر اساس epochDay یا اجزای عددی باشد، نه String خام.

### AUDIT-007 — عملیات مالی از کلید idempotency برای جلوگیری از ثبت تکراری استفاده نمی‌کنند

- **وضعیت:** ریسک احتمالی؛ بازتولید عملی انجام نشده است
- **اولویت:** Medium
- **فایل‌ها:** FinancialLedgerScreen.kt، SqlDelightFinancialLedgerRepository.kt، FinancialLedger.sq
- **خطوط:** FinancialLedgerScreen.kt: 143–169 و 173–215؛ SqlDelightFinancialLedgerRepository.kt: 60–71 و 131–174؛ FinancialLedger.sq: 5–35
- **شرح:** جدول Payment فیلدهای idempotencyScope و idempotencyKey دارد، اما Repository هنگام درج Payment هر دو را null می‌فرستد. UI برای Payment، Refund و Allocation شناسه جدید مبتنی بر زمان و Random می‌سازد و کنترل in-flight یا busy برای جلوگیری از ثبت دوباره در کلیک‌های سریع ندارد.
- **تأثیر:** در صورت دوبار اجراشدن callback یا retry در زمان نامناسب، ممکن است دو رکورد مستقل و معتبر ایجاد شود؛ چون شناسه‌ها متفاوت‌اند، قید یکتایی ID مانع آن نمی‌شود.
- **راهکار پیشنهادی:** برای هر عملیات UI یک operation ID پایدار تا پایان درخواست ساخته شود؛ دکمه تا اتمام عملیات غیرفعال بماند و Repository/Database کلید idempotency را اعمال کند. برای عملیات دستی نیز سیاست retry مشخص شود.

### AUDIT-008 — Worker پشتیبان‌گیری خطای 401 را به‌صورت قابل بازیابی مدیریت نمی‌کند

- **وضعیت:** شکاف مدیریت خطا تأییدشده
- **اولویت:** Medium
- **فایل:** DriveBackupWorker.kt
- **خطوط:** 28–47
- **شرح:** Worker در خطای HTTP فقط 429 و 5xx را موقت تلقی می‌کند. خطای 401 باعث Result.failure می‌شود، اما connected و automatic را پاک یا وضعیت را برای دریافت توکن تازه آماده نمی‌کند. در حالی که مسیر دستی DriveBackupController برای 401 توکن را clear و مجدداً authorize می‌کند.
- **تأثیر:** پشتیبان‌گیری خودکار می‌تواند با وضعیت connected=true باقی بماند ولی هر بار با توکن نامعتبر شکست بخورد؛ WorkManager نیز برای این خطا retry نمی‌کند.
- **راهکار پیشنهادی:** رفتار Worker برای 401/403 با مسیر دستی یکسان شود؛ وضعیت اتصال ناسالم به UI منعکس و فرایند reauthorization کاربرپسند تعریف شود.

### AUDIT-009 — اجرای دستی Release می‌تواند از شاخه‌ای غیر از main ساخته شود

- **وضعیت:** ضعف کنترل انتشار تأییدشده
- **اولویت:** Medium
- **فایل:** .github/workflows/android-release.yml
- **خطوط:** 7–13، 26–30 و 131–149
- **شرح:** workflow_dispatch ورودی tag می‌گیرد و Checkout بدون ref صریح انجام می‌دهد؛ در نتیجه SHA مربوط به ref انتخاب‌شده در اجرای دستی checkout می‌شود. سپس Release با --target "$GITHUB_SHA" ساخته می‌شود. شرطی برای الزام refs/heads/main یا تأیید اینکه Commit هدف از main آمده وجود ندارد.
- **تأثیر:** اپراتور می‌تواند ناخواسته Draft Release را از شاخه آزمایشی یا Commit تأییدنشده بسازد.
- **راهکار پیشنهادی:** اجرای دستی به main محدود شود یا ورودی SHA/Tag موجود دریافت و ancestry آن نسبت به main اعتبارسنجی شود. SHA هدف، tag و versionName باید در یک مرحله واحد و صریح تأیید شوند.

### AUDIT-010 — Commit فعلی پس از آخرین CI موفق، CI سبز ندارد

- **وضعیت:** وضعیت CI قابل تأیید از GitHub Actions
- **اولویت:** Medium
- **فایل:** .github/workflows/ci.yml و تاریخچه Actions
- **شواهد:** CI شماره ۳۳۴ روی Commit 4d18e71d0b314448176ed52988079927ac368b43 موفق است. اجرای شماره ۳۳۹ روی Commit فعلی 3c9e2e3798566d7e151629b1f647bdaf0ba73ba7 با نتیجه skipped پایان یافته است. مقایسه دو Commit نشان می‌دهد ۹ Commit جدید وجود دارد و علاوه بر مستندات، composeApp/build.gradle.kts، Manifestهای Android و MigrationProcessDeathService.kt نیز تغییر کرده‌اند.
- **شرح:** شرط CI در Push فقط زمانی Job را اجرا می‌کند که پیام Commit شامل [run ci] باشد. آخرین Commit فعلی این شرط را فعال نکرده است.
- **تأثیر:** تغییرات فعلی Gradle و Manifest با آخرین نتیجه سبز CI پوشش داده نشده‌اند.
- **راهکار پیشنهادی:** پس از مجموعه تغییرات فعلی، اجرای CI روی دقیقاً SHA فعلی الزامی و نتیجه آن در مستندات ثبت شود. برای تغییرات حساس build/manifest بهتر است کنترل CI به‌جای اتکا به متن Commit، با سیاست شاخه یا PR تضمین شود.

### AUDIT-011 — پوشش تست UI و اجرای تست‌های Instrumented کافی نیست

- **وضعیت:** شکاف پوشش تست تأییدشده
- **اولویت:** Medium
- **فایل‌ها:** مجموعه تست‌ها و Workflowهای CI/Release
- **شواهد شمارشی:** ۱۰ فایل تست Kotlin و ۸۱ تابع آزمون شناسایی شد: ۶۸ تست Unit/Common و ۱۳ تست Instrumented. CI شماره ۳۳۴ تست‌های Shared و هر دو Android Unit flavor را روی Commit قدیمی‌تر اجرا کرده است. تست‌های Instrumented شامل ۱۲ آزمون PlaintextDatabaseMigrator و یک آزمون SqlCipherSchemaMigration هستند و در CI عادی اجرا نمی‌شوند. تست UI Compose در مخزن شناسایی نشد.
- **شرح:** جریان‌های تعاملی پرداخت، Refund، حذف، یادآوری، چرخنده تاریخ و Restore واقعی روی دستگاه تست UI/Instrumented ندارند. Workflow انتشار نیز فقط :shared:testDebugUnitTest را اجرا می‌کند و Android Unit تست‌های composeApp را اجرا نمی‌کند.
- **تأثیر:** خطاهای اتصال UI به Ledger، خطاهای چرخه Activity و مشکلات واقعی SQLCipher/Android ممکن است بدون شکست CI باقی بمانند.
- **راهکار پیشنهادی:** تست‌های UI برای عملیات مالی و حذف، تست دستگاهی مهاجرت/Restore و اجرای هر دو Android Unit flavor در مسیر Release اضافه شوند. تست‌های Instrumented باید روی دستگاه واقعی یا محیط تأییدشده اجرا و نتیجه ثبت شود.

### AUDIT-012 — عملیات دیتابیس و محاسبات متعدد به‌صورت synchronous در مسیر UI اجرا می‌شوند

- **وضعیت:** ریسک عملکردی؛ اندازه‌گیری زمان اجرا انجام نشده است
- **اولویت:** Medium
- **فایل‌ها:** MainActivity.kt، AndroidReminderScheduler.kt، FinancialHomeScreen.kt، FinancialLedgerScreen.kt و InstallmentManagementState.kt
- **خطوط:** MainActivity.kt: 60–75 و 130–134؛ AndroidReminderScheduler.kt: 32–48؛ FinancialHomeScreen.kt: 62–82؛ FinancialLedgerScreen.kt: 50–53؛ InstallmentManagementState.kt: 71–75
- **شرح:** خواندن داده‌ها و برخی عملیات SQLDelight به‌صورت مستقیم و synchronous از Compose یا MainActivity انجام می‌شود. برخی مسیرها برای هر Plan جداگانه query می‌زنند و در نتیجه الگوی N+1 دارند. Reminder reschedule نیز در onCreate و onResume اجرا می‌شود.
- **تأثیر:** با افزایش تعداد Plan، Installment و تراکنش‌ها، احتمال کندی UI، فریم ازدست‌رفته و ANR افزایش می‌یابد.
- **راهکار پیشنهادی:** خواندن/نوشتن دیتابیس در لایه async یا background انجام شود؛ queryهای تجمیعی برای چند Plan جایگزین حلقه‌های N+1 شوند و زمان پاسخ با داده حجیم اندازه‌گیری شود.

### AUDIT-013 — الگوریتم کبیسه ۳۳ ساله با بازه مجاز تاریخ و تست‌ها پوشش کافی ندارد

- **وضعیت:** ریسک دقت تقویمی؛ خطای مشخص در تاریخ جاری اثبات نشده است
- **اولویت:** Medium
- **فایل:** JalaliDate.kt و JalaliDateTest.kt
- **خطوط:** JalaliDate.kt: 5–14؛ JalaliDateTest.kt: 14–61؛ AddInstallmentsScreen.kt: محدوده سال چرخنده
- **شرح:** تعیین سال کبیسه بر اساس یک چرخه ثابت ۳۳ ساله انجام می‌شود، در حالی که برنامه تاریخ‌های ۱۳۰۰ تا ۱۵۰۰ را می‌پذیرد. تست‌ها عمدتاً سال‌های نزدیک ۱۴۰۰ را پوشش می‌دهند.
- **تأثیر:** اگر چرخه تقریبی در بخشی از بازه پشتیبانی‌شده با تقویم رسمی اختلاف پیدا کند، اعتبار روزهای اسفند، تبدیل epoch day، سررسید و اعلان می‌تواند اشتباه شود.
- **راهکار پیشنهادی:** الگوریتم تقویم با مرجع رسمی و fixtureهای مرزی برای کل بازه پشتیبانی‌شده تطبیق داده شود؛ در صورت استفاده از تقریب، دامنه معتبر آن صریح و محدود شود.

### AUDIT-014 — نبود Gradle Wrapper قابلیت بازتولید Build را کاهش می‌دهد

- **وضعیت:** محدودیت Build تأییدشده و در README نیز ذکر شده است
- **اولویت:** Low
- **فایل‌ها:** README.md، build.gradle.kts، settings.gradle.kts
- **شواهد:** README در خطوط 182–184 اعلام می‌کند gradlew در مخزن وجود ندارد. CI نسخه 8.14.3 را جداگانه نصب می‌کند.
- **تأثیر:** توسعه‌دهنده محلی به نصب Gradle سازگار وابسته است؛ نسخه ابزار در محیط‌های مختلف می‌تواند متفاوت باشد.
- **راهکار پیشنهادی:** Gradle Wrapper با نسخه ثابت و checksum مناسب به مخزن اضافه و دستورات مستندات بر اساس آن یکسان شوند؛ این مورد در این ممیزی عمداً اجرا یا اصلاح نشده است.

### AUDIT-015 — ادعای چندسکویی README با Targetهای Gradle فعلی هم‌خوان نیست

- **وضعیت:** مغایرت مستندات/دامنه
- **اولویت:** Low
- **فایل‌ها:** README.md، shared/build.gradle.kts، composeApp/build.gradle.kts
- **خطوط:** README.md: 5؛ هر دو فایل Gradle در بخش kotlin targets
- **شرح:** README برنامه را چندسکویی معرفی می‌کند، اما فقط androidTarget در هر دو ماژول تعریف شده است.
- **تأثیر:** برداشت نادرست از پشتیبانی واقعی iOS/Web/Desktop.
- **راهکار پیشنهادی:** اگر دامنه فعلی Android-only است، متن README صریحاً این محدودیت را بگوید؛ اگر چندسکویی هدف است، Targetها و Buildهای متناظر اضافه و CI جداگانه تعریف شوند.

### AUDIT-016 — تعداد تست‌های مستندشده با کد فعلی تطبیق ندارد

- **وضعیت:** مغایرت مستندات تأییدشده
- **اولویت:** Low
- **فایل:** docs/testing/database-financial-scenarios.md و FinancialLedgerDatabaseTest.kt
- **خطوط:** database-financial-scenarios.md: 270–297
- **شرح:** مستندات ۲۴ آزمون در FinancialLedgerDatabaseTest فهرست می‌کند، در حالی که فایل فعلی ۲۸ annotation از نوع @Test دارد. چهار آزمون Repository در انتهای فایل در فهرست مستندات منعکس نشده‌اند.
- **تأثیر:** مستندات پوشش واقعی تست را کمتر از مقدار فعلی نشان می‌دهند و پیگیری تغییرات را دشوار می‌کنند.
- **راهکار پیشنهادی:** فهرست تست‌ها و شمارش CI با فایل فعلی همگام شود.

### AUDIT-017 — کدهای قدیمی/تکراری در کنار مسیر اجرایی جدید باقی مانده‌اند

- **وضعیت:** مورد نگهداری و احتمال کد بلااستفاده
- **اولویت:** Low
- **فایل‌ها:** HomeScreen.kt، SqlDelightFinancialRefundRepository.kt، FinancialRefundRepositoryTest.kt و مسیرهای مرتبط
- **شرح:** مسیر فعلی AppScreenContent از FinancialHomeScreen استفاده می‌کند، نه HomeScreen. Dependency injection نیز SqlDelightFinancialLedgerRepository را می‌سازد؛ SqlDelightFinancialRefundRepository به‌عنوان پیاده‌سازی جداگانه در مسیر Production تزریق نمی‌شود، اما تست مستقل خود را دارد.
- **تأثیر:** وجود پیاده‌سازی‌های قدیمی/تکراری احتمال سردرگمی توسعه‌دهنده و اصلاح اشتباه مسیر غیرواقعی را افزایش می‌دهد.
- **راهکار پیشنهادی:** با جست‌وجوی کامل Referenceها، فایل‌های بدون مصرف شناسایی و سپس در مأموریت اصلاحی مستقل حذف یا با توضیح deprecation علامت‌گذاری شوند. در این مأموریت هیچ فایلی حذف نشده است.

### AUDIT-018 — نبود پیکربندی آشکار برای اسکن امنیت وابستگی‌ها و SBOM

- **وضعیت:** شکاف فرایند امنیت زنجیره تأمین
- **اولویت:** Low
- **فایل‌ها:** .github/workflows و فایل‌های Gradle
- **شرح:** Workflowهای موجود تست و Build را انجام می‌دهند، اما Workflow مشخص CodeQL، Dependency Review، تولید SBOM یا Dependabot در درخت بررسی‌شده دیده نشد. فایل Lock وابستگی Gradle نیز در درخت وجود ندارد.
- **تأثیر:** کشف خودکار آسیب‌پذیری نسخه‌های وابستگی و ردیابی زنجیره تأمین محدود است. در این ممیزی هیچ CVE مشخصی برای نسخه‌های وابستگی تأیید نشده است.
- **راهکار پیشنهادی:** Dependabot/Dependency Review، اسکن کد و گزارش SBOM اضافه شود؛ وضعیت آسیب‌پذیری هر وابستگی با ابزار مناسب بررسی شود.

### AUDIT-019 — Backup ابری به‌صورت JSON خوانا ذخیره می‌شود

- **وضعیت:** محدودیت امنیتی شناخته‌شده و مستند؛ نه نقص پنهان
- **اولویت:** Informational
- **فایل‌ها:** README.md، docs/security/encryption.md، BackupData.kt و DriveBackupService.kt
- **شرح:** SQLCipher فقط دیتابیس محلی را رمزنگاری می‌کند. فایل JSON در Google Drive appDataFolder بدون رمزنگاری مستقل برنامه ذخیره می‌شود. مستندات این تصمیم و مسئولیت امنیت حساب Google را صریحاً اعلام کرده‌اند.
- **تأثیر:** در صورت دسترسی غیرمجاز به حساب Google یا فایل بکاپ، داده‌های مالی داخل JSON قابل خواندن‌اند.
- **راهکار پیشنهادی:** این مورد به‌عنوان ریسک پذیرفته‌شده محصول حفظ و در UI اتصال/بازیابی به‌روشنی اعلام شود. هیچ کلید یا رمز بکاپی در این ممیزی ایجاد یا تغییر داده نشده است.

## ۶. فهرست فایل‌ها و وضعیت پوشش

### شمارش درخت مخزن

| نوع | تعداد |
|---|---:|
| Kotlin | ۱۰۱ |
| Gradle Kotlin DSL | ۴ |
| SQLDelight و Migration | ۱۲ |
| YAML | ۳ |
| XML | ۷ |
| Markdown | ۱۴ |
| سایر (از جمله .gitignore و gradle.properties) | ۲ |
| **مجموع** | **۱۴۳** |

### فایل‌های تست

- ۱۰ فایل تست Kotlin
- ۸۱ تابع آزمون شناسایی‌شده
- ۶۸ Unit/Common Test
- ۱۳ Instrumented Test
- هیچ تست UI Compose در درخت شناسایی نشد.

### فهرست کامل مسیرهای موجود در snapshot

فهرست زیر Inventory کامل درخت است؛ وجود مسیر در این فهرست به‌تنهایی به معنی تأیید خط‌به‌خط محتوای آن نیست.

#### ریشه، Build و CI

- .github/workflows/android-apk.yml
- .github/workflows/android-release.yml
- .github/workflows/ci.yml
- .gitignore
- README.md
- build.gradle.kts
- composeApp/build.gradle.kts
- gradle.properties
- settings.gradle.kts
- shared/build.gradle.kts

#### Android Manifest و منابع

- composeApp/src/androidMain/AndroidManifest.xml
- composeApp/src/androidInstrumentedTest/AndroidManifest.xml
- composeApp/src/androidMain/res/drawable/ic_launcher_foreground.xml
- composeApp/src/androidMain/res/mipmap-anydpi-v26/ic_launcher.xml
- composeApp/src/androidMain/res/mipmap/ic_launcher.xml
- composeApp/src/androidMain/res/values/colors.xml
- composeApp/src/androidMain/res/xml/network_security_config.xml

#### Android Main و Platform

- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/MainActivity.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/AndroidReminderPreferences.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/AndroidThemePreferences.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/AndroidWelcomePreferences.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/core/time/CurrentEpochMillis.android.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidAppDependencies.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidDatabase.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidReminderScheduler.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/InstallmentReminderReceiver.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/database/PlaintextDatabaseMigrator.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/database/SqlCipherDriverFactory.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/security/DatabaseKeyManager.kt

#### Backup و Google Drive

- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/BackupData.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/BackupStatus.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveApi.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveBackupController.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveBackupService.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveBackupWorker.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveErrors.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/backup/BackupScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/backup/DriveBackupUiState.kt

#### Android Instrumented و Unit Tests

- composeApp/src/androidInstrumentedTest/kotlin/com/alfamaniya/ghestyar/platform/database/MigrationProcessDeathService.kt
- composeApp/src/androidInstrumentedTest/kotlin/com/alfamaniya/ghestyar/platform/database/PlaintextDatabaseMigratorTest.kt
- composeApp/src/androidInstrumentedTest/kotlin/com/alfamaniya/ghestyar/platform/database/SqlCipherSchemaMigrationTest.kt
- composeApp/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/backup/BackupDataTest.kt

#### Compose Common UI

- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/format/NumberFormatting.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/theme/AppColors.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/theme/AppTheme.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/theme/ColorPalette.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/time/CurrentEpochMillis.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/ui/GhestYarBottomBar.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/ui/GhestYarNavigationDrawer.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/core/ui/LiquidGlassComponents.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/calendar/CalendarScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/calendar/FinancialCalendarScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/finance/AllocatedRefundDialog.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/finance/ChargeAllocationDialog.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/finance/FinancialChargeSection.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/finance/FinancialLedgerScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/HelpScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/HelpArticle.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/HelpCatalog.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/articles/BackupHelpArticles.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/articles/CalendarArchiveHelpArticles.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/articles/CoreHelpArticles.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/articles/SettingsHelpArticles.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/home/FinancialHomeScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/home/HomeScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/installments/AllInstallmentsScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/installments/InstallmentManagementScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/onboarding/WelcomeScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/onboarding/data/WelcomePreferences.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/reminders/ReminderSettingsScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/reminders/data/ReminderPreferences.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/settings/SettingsCategory.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/settings/SettingsCategoryCard.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/settings/SettingsScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/settings/color/ColorSettingsScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/settings/data/ThemePreferences.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/MainScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/feature/about/AboutBrandCard.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/feature/about/AboutInfoItem.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/feature/about/AboutScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/feature/add/AddInstallmentsScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/feature/contact/ContactDeveloperScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/navigation/AppNavigationState.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/navigation/AppScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/navigation/AppScreenContent.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/screen/ArchivedInstallmentsScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/screen/InstallmentManagementPages.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/state/InstallmentManagementState.kt

#### Shared Kotlin

- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/InstallmentRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/local/InstallmentLocalDataSource.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightFinancialLedgerRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightFinancialRefundRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightInstallmentRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/BackupRestoreGuard.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/BackupRestoreTriggerInstaller.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/FinancialLedgerTriggerInstaller.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/date/JalaliDate.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/model/InstallmentDescription.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/model/InstallmentItem.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/model/InstallmentPlanSummary.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/model/PlanItem.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/repository/FinancialLedgerRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/repository/InstallmentRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/AddPlan.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/ArchivePlan.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/DeleteInstallment.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/DeletePlan.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/GetInstallments.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/GetPlans.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/UpdateInstallment.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/usecase/UpdatePlan.kt

#### SQLDelight و Migration

- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupRestore.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupRestoreGuard.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupValidation.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/FinancialLedger.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/Plan.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/1.sqm
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/2.sqm
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/3.sqm
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/4.sqm
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/5.sqm
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/6.sqm
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/7.sqm

#### Shared Tests

- shared/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/database/BackupRestoreGuardTest.kt
- shared/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/database/FinancialLedgerDatabaseTest.kt
- shared/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/database/FinancialRefundRepositoryTest.kt
- shared/src/commonTest/kotlin/com/alfamaniya/ghestyar/domain/date/JalaliDateTest.kt
- shared/src/commonTest/kotlin/com/alfamaniya/ghestyar/domain/model/InstallmentDescriptionTest.kt
- shared/src/commonTest/kotlin/com/alfamaniya/ghestyar/domain/model/InstallmentPlanSummaryTest.kt
- shared/src/commonTest/kotlin/com/alfamaniya/ghestyar/domain/usecase/InstallmentUseCasesTest.kt

#### ریشه و مستندات فنی

- .gitignore
- README.md
- build.gradle.kts
- gradle.properties
- settings.gradle.kts
- docs/design/calendar-redesign-spec.md
- docs/design/database-schema-design.md
- docs/design/installment-details-card-spec.md
- docs/design/installment-management-screen-spec.md
- docs/design/installment-overview-card-spec.md
- docs/design/installments-roadmap.md
- docs/documentation-status.md
- docs/finance/financial-ledger-current-state.md
- docs/security/encryption.md
- docs/testing/ci-272-finance-follow-up.md
- docs/testing/ci-275-finance-clock-fix.md
- docs/testing/database-financial-scenarios.md
- docs/testing/financial-refund-ui-follow-up.md

## ۷. گزارش ممیزی امنیتی

### کنترل‌های مثبت مشاهده‌شده

- SQLCipher برای دیتابیس محلی استفاده می‌شود.
- کلید دیتابیس با AES-GCM و Android Keystore محافظت می‌شود؛ نسخه‌های موقت ByteArray کلید در مسیرهای مشاهده‌شده پاک می‌شوند.
- AndroidManifest، cleartext را غیرفعال کرده و network_security_config نیز cleartextTrafficPermitted=false دارد.
- Android backup خودکار سیستم با allowBackup=false غیرفعال است.
- Receiver یادآوری exported=false است.
- سرویس Process Death فقط در Manifest تست export شده و با signature permission محافظت می‌شود.
- Scope Google Drive به drive.appdata محدود شده است.
- در کد مشاهده‌شده Secret ثابت یا رمز عبور Release hard-code نشده؛ CI از GitHub Secrets استفاده می‌کند.

### ریسک‌های امنیتی

1. AUDIT-001 مهم‌ترین ریسک زنجیره تأمین CI و افشای کلید امضا است.
2. AUDIT-003 یکپارچگی داده در Restore را در برابر JSON ناسازگار کامل تضمین نمی‌کند.
3. بکاپ ابری JSON بدون رمزنگاری مستقل است؛ این تصمیم در README و سند امنیت اعلام شده، اما همچنان ریسک محرمانگی محسوب می‌شود.
4. Workflowهای اسکن وابستگی/کد و SBOM در مخزن دیده نشدند.
5. وضعیت Branch Protection، دسترسی واقعی افراد به Secrets و تنظیمات خصوصی GitHub در این ممیزی قابل مشاهده نبود؛ درباره فعال یا غیرفعال‌بودن آن‌ها ادعایی نمی‌شود.

هیچ آسیب‌پذیری CVE مشخصی برای نسخه‌های وابستگی در این گزارش تأیید نشده است؛ بررسی CVE به اسکن نسخه‌های واقعی و داده به‌روز آسیب‌پذیری نیاز دارد.

## ۸. کیفیت کدنویسی و معماری

### نقاط مثبت
- جداسازی نسبی data/domain و پنهان‌ماندن Generated SQLDelight types در Data layer.
- استفاده از Repository contract.
- استفاده از transaction برای عملیات مالی مرکب و Backup/Restore.
- Triggerهای append-only و کنترل وضعیت terminal برای Payment/Refund/Charge.
- تست‌های متعدد برای محدودیت مانده و Refund.
- مستندات معماری نسبتاً دقیق و تفکیک تصمیم‌های قطعی از کارهای آینده.

### موارد قابل بهبود
- مسیرهای قدیمی مبتنی بر isPaid در کنار Ledger باقی مانده‌اند.
- کدهای قدیمی/تکراری و فایل‌های بدون مصرف احتمالی وجود دارند.
- عملیات مالی مستقیماً از Composable به Repository متصل است؛ تست واحد UI و مدیریت async محدود است.
- بخشی از خواندن‌های دیتابیس در مسیر اصلی UI و به‌صورت N+1 انجام می‌شود.
- برخی ورودی‌های تاریخ مالی فقط non-blank بررسی می‌شوند، نه معتبر و canonical.
- وضعیت ناوبری و فرم‌ها عمدتاً با remember نگهداری می‌شود؛ حفظ همه draftها در بازسازی Activity/چرخش صفحه در این ممیزی تأیید نشده است.

## ۹. عملکرد و بهینه‌سازی

- عملیات DB synchronous در MainActivity و Composableها ریسک کندی UI دارد.
- ReminderScheduler برای هر Plan جداگانه Installmentها را می‌خواند.
- صفحه Home برای هر Plan query مانده می‌زند.
- محدودیت اندازه JSON دانلودی و سقف حافظه برای Backup/Restore در مسیر Drive به‌صورت صریح مشاهده نشد؛ بکاپ بسیار بزرگ می‌تواند مصرف حافظه را افزایش دهد.
- هیچ Benchmark یا تست بار/عملکرد در مخزن شناسایی نشد.

این موارد ریسک‌اند و بدون اندازه‌گیری زمان اجرا، ادعای کندی قطعی مطرح نمی‌شود.

## ۱۰. تست‌ها و Build

### موجودی تست

| نوع | تعداد تست |
|---|---:|
| Shared Android Unit | ۳۹ |
| Shared Common Test | ۲۴ |
| composeApp Android Unit | ۵ |
| **Unit/Common مجموع** | **۶۸** |
| Android Instrumented | ۱۳ |
| **کل توابع آزمون** | **۸۱** |

### وضعیت CI

- CI شماره ۳۳۴ روی Commit 4d18e71d0b314448176ed52988079927ac368b43 موفق بوده است.
- تست‌های Shared، دو Task Android Unit مربوط به Staging/Production و ساخت APKهای Debug در آن اجرا شده‌اند.
- اجرای شماره ۳۳۹ روی Commit فعلی 3c9e2e3798566d7e151629b1f647bdaf0ba73ba7 با نتیجه skipped پایان یافته است.
- تست‌های Instrumented در CI عادی اجرا نمی‌شوند و اجرای موفق آن‌ها روی دستگاه در این ممیزی تأیید نشده است.
- هیچ Build یا Test جدیدی در این ممیزی اجرا نشده است.

### محدودیت‌های Build/Release

- Gradle Wrapper در مخزن وجود ندارد.
- Workflow انتشار فقط تست Shared را اجرا می‌کند و composeApp Android Unit را اجرا نمی‌کند.
- Draft Release به‌معنی انتشار عمومی نیست؛ وضعیت انتشار واقعی باید جداگانه بررسی شود.
- امضای staging و production Application ID یکسان دارد؛ مطابق README، دو flavor هم‌زمان قابل نصب نیستند.

## ۱۱. تطابق کد و مستندات

- README درباره نبود Gradle Wrapper، عدم رمزنگاری مستقل بکاپ و محدودیت تست دستگاهی توضیح می‌دهد.
- docs/security/encryption.md مهاجرت staging را از فعال‌سازی نهایی جدا می‌کند؛ کد نیز همین وضعیت را دارد.
- docs/documentation-status.md هشدار می‌دهد isPaid منبع حقیقت مالی نیست؛ با این حال مسیرهای فعال UI/Reminder هنوز از آن استفاده می‌کنند.
- docs/testing/database-financial-scenarios.md تعداد ۲۴ تست را فهرست کرده، در حالی که فایل تست ۲۸ تابع آزمون دارد.
- README پروژه را چندسکویی معرفی می‌کند، ولی Gradle فقط Android target دارد.
- مستندات صریحاً اعلام می‌کنند Backup JSON بدون رمزنگاری مستقل است؛ این مورد مغایرت پنهان نیست.

## ۱۲. قابلیت‌های ناقص یا نیازمند تکمیل

- فعال‌سازی مهاجرت دیتابیس plaintext به SQLCipher در مسیر ارتقای واقعی.
- تست Instrumented واقعی روی دستگاه Android.
- تکمیل Legacy state و حذف مسیرهای تغییر مستقیم isPaid.
- هماهنگی کامل Reminder و تمام صفحات با Financial Ledger.
- اعتبارسنجی کامل invariantها در Backup/Restore.
- UI برای جریان‌های اصلاحی Payment و تاریخچه تفصیلی؛ Repository متد voidPayment دارد، اما در صفحه مالی دکمه/جریان واضحی برای باطل‌کردن Payment مشاهده نشد.
- تست UI و سناریوهای رقابت چند writer/retry.
- Sync واقعی چنددستگاهی؛ جدول‌های Outbox/Tombstone فعلاً به معنی پیاده‌سازی Sync نیستند.
- بازبینی بصری روی دستگاه واقعی و اندازه‌های مختلف.

## ۱۳. اولویت‌بندی اصلاحات پیشنهادی

1. **P0 امنیت CI:** حذف دسترسی Secrets از Pull Requestها و جداسازی Build امضاشده.
2. **P0 ایمنی داده:** تکمیل مسیر مهاجرت plaintext به SQLCipher پیش از هر انتشار ارتقایی.
3. **P0 یکپارچگی مالی:** اعتبارسنجی همه invariantهای Allocation در Restore.
4. **P1 وضعیت مالی واحد:** حذف وابستگی مسیرهای فعال به isPaid و اتصال Reminder/صفحات قدیمی به Ledger.
5. **P1 مدیریت خطا:** مدیریت FK در حذف قسط/Plan و نمایش خطای امن.
6. **P1 تاریخ:** canonical کردن تاریخ شمسی و جایگزینی مقایسه String با مقایسه عددی/epoch.
7. **P1 عملیات مالی:** idempotency و کنترل دوبارکلیک/Retry.
8. **P1 انتشار:** محدودکردن workflow_dispatch به main و اجرای تست‌های composeApp در Release.
9. **P1 CI:** اجرای CI روی SHA فعلی و الزام نتیجه سبز برای تغییرات Build/Manifest.
10. **P2 تست:** افزودن UI tests، اجرای Instrumented روی دستگاه و تست Restore واقعی SQLCipher.
11. **P2 عملکرد:** انتقال عملیات DB از Main Thread و حذف queryهای N+1.
12. **P2 نگهداری:** همگام‌سازی تعداد تست‌های مستندشده، بررسی کدهای قدیمی، افزودن Wrapper و اسکن وابستگی‌ها.

## ۱۴. مواردی که در این ممیزی تأیید نشدند

- Build فعلی Commit مبنا اجرا نشد.
- Unit Testها در همین ممیزی اجرا نشدند؛ فقط نتیجه تاریخی GitHub Actions بررسی شد.
- ۱۳ تست Instrumented روی دستگاه اجرا نشدند.
- هیچ تست UI یا تست عملکرد اجرا نشد.
- امنیت عملیاتی GitHub Secrets، Branch Protection و دسترسی اعضا قابل مشاهده نبود.
- آسیب‌پذیری CVE مشخصی برای وابستگی‌ها تأیید نشد.
- صحت الگوریتم تقویم شمسی در کل بازه ۱۳۰۰ تا ۱۵۰۰ با مرجع رسمی مستقل تطبیق داده نشد.
- رفتار حذف دارای سابقه مالی، خطای 401 Worker و ثبت دوباره عملیات از طریق اجرای زنده بازتولید نشدند؛ یافته‌ها بر اساس مسیرهای کد و قیود DB ثبت شده‌اند.

## ۱۵. جمع‌بندی نهایی

GhestYar دارای هسته مالی نسبتاً ساخت‌یافته، SQLDelight، Triggerهای محافظ، SQLCipher و مسیر Backup/Restore است. با این وجود، در وضعیت فعلی چند ریسک مهم پیش از انتشار باید رفع شوند: افشای Secrets در CI برای PRهای داخلی، فعال‌نبودن مهاجرت دیتابیس plaintext، اعتبارسنجی ناکافی Restore و دوگانگی isPaid در برابر Financial Ledger.

نتیجه CI شماره ۳۳۴ برای Commit قدیمی‌تر موفق بوده، اما Commit فعلی نتیجه سبز CI ندارد. تست‌های Instrumented و UI نیز هنوز شواهد اجرایی کافی ندارند.

**حکم ممیزی:** انتشار ارتقایی برای کاربران دارای دیتابیس قدیمی و انتشار عمومی با Workflow فعلی بدون رسیدگی به موارد High توصیه نمی‌شود. این حکم توصیه فنی مبتنی بر شواهد فوق است، نه نتیجه اجرای زنده یا تست نفوذ.

## ۱۶. تأیید محدودیت عدم تغییر

در جریان ممیزی:
- هیچ فایل کد، SQL، Gradle، Manifest، Workflow یا تنظیمات موجود تغییر نکرد.
- هیچ فایل حذف یا جابه‌جا نشد.
- هیچ پکیج نصب، حذف یا به‌روزرسانی نشد.
- هیچ Build/Test یا دستور تغییردهنده وضعیت مخزن اجرا نشد.
- تنها تغییر مجاز این مأموریت، ایجاد همین سند در مسیر docs/audit/FULL_REPOSITORY_AUDIT.md است.

این سند با تأیید صریح کاربر بازنگری شده است. تغییرات این بازنگری فقط مستندات ممیزی را اصلاح می‌کنند؛ تغییر فایل کد یا تنظیمات بخشی از این سند نیست.

## ۱۷. منابع اصلی شواهد

- README.md
- docs/documentation-status.md
- docs/design/database-schema-design.md
- docs/design/calendar-redesign-spec.md
- docs/finance/financial-ledger-current-state.md
- docs/security/encryption.md
- docs/testing/database-financial-scenarios.md
- .github/workflows/ci.yml
- .github/workflows/android-apk.yml
- .github/workflows/android-release.yml
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidDatabase.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/database/PlaintextDatabaseMigrator.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/security/DatabaseKeyManager.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/BackupData.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/backup/DriveBackupWorker.kt
- composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidReminderScheduler.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/finance/FinancialLedgerScreen.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/screen/InstallmentManagementPages.kt
- composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/ui/navigation/AppScreenContent.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightFinancialLedgerRepository.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/BackupRestoreTriggerInstaller.kt
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/FinancialLedgerTriggerInstaller.kt
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupValidation.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/FinancialLedger.sq
- shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/Plan.sq
- shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/date/JalaliDate.kt
