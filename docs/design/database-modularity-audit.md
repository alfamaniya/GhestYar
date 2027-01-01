# ممیزی ماژولار بودن دیتابیس قسط‌یار

- **تاریخ بررسی:** ۲۰۲۷-۰۱-۰۱
- **شاخه مبنا:** `main`
- **Commit مبنای بررسی:** `c056359f58c62d4be76d3d6d369954e5526a370d`
- **روش بررسی:** خواندن ایستای Gradle، SQLDelight، Migrationها، Driver، Trigger Installerها، Repositoryها، Dependency Wiring و آزمون‌ها
- **محدوده تغییر:** فقط این سند و پیوندهای مستندات؛ هیچ کد یا Schema دیتابیس در این ممیزی تغییر نکرده است.

## ۱. نتیجه مدیریتی

**نتیجه: دیتابیس از نظر تفکیک فایل‌ها و لایه‌های نرم‌افزاری تا حدی ماژولار است، اما هنوز یک ماژول مستقل دیتابیس در سطح Gradle یا یک مرز اجرایی مستقل ندارد.**

دو مفهوم باید از هم جدا بمانند:

1. **ماژولار بودن منطقی:** جدول‌ها، Queryها، Migrationها و Repositoryها در فایل‌ها و بسته‌های جدا تقسیم شده‌اند. این تفکیک در مخزن وجود دارد.
2. **ماژولار بودن فیزیکی/ساختاری:** دیتابیس به‌صورت یک Gradle module مستقل با مالکیت روشن Schema، Migration، قرارداد دسترسی و چرخه عمر ساخته شود. چنین ماژولی در ساختار فعلی وجود ندارد.

تمام فایل‌های SQLDelight در یک تعریف دیتابیس به نام `GhestYarDatabase` و در ماژول Gradle به نام `shared` تولید می‌شوند. اتصال SQLCipher، کلیدگذاری Android و ساخت Driver در `composeApp` قرار دارد. بنابراین معماری فعلی یک **دیتابیس واحد با تفکیک داخلی** است، نه چند دیتابیس یا چند ماژول مستقل.

این ساختار برای محدوده فعلی Android قابل استفاده است؛ اما اگر قرار باشد دیتابیس مستقل از UI توسعه یابد، چند برنامه به آن متصل شوند یا Target جدیدی اضافه شود، مرزهای فعلی باید تقویت شوند.

## ۲. ساختار واقعی ماژول‌ها

### ۲.۱. مرز Gradle

در `settings.gradle.kts` فقط دو ماژول ثبت شده‌اند:

~~~kotlin
include(":composeApp", ":shared")
~~~

- `shared` افزونه Kotlin Multiplatform، Android Library و SQLDelight را دارد.
- `shared/build.gradle.kts` فقط `androidTarget()` تعریف می‌کند؛ بنابراین نام Multiplatform به معنی فعال بودن Target مستقل iOS، Desktop یا Web نیست.
- SQLDelight در `shared` یک Database واحد با نام `GhestYarDatabase` و package برابر `com.alfamaniya.ghestyar.database` می‌سازد.
- `composeApp` به `project(":shared")` وابسته است و کتابخانه‌های Android SQLDelight، SQLCipher و Android SQLite را نیز در پیکربندی Android خود دارد.
- در ساختار Gradle ماژولی مثل `database`، `persistence` یا `storage` وجود ندارد.

**نتیجه:** تفکیک در سطح source set و package انجام شده، نه در سطح artifact یا dependency graph مستقل.

## ۳. تفکیک Schema و Queryها

فایل‌های SQLDelight فعلی در مسیر زیر قرار دارند:

~~~text
shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/
~~~

| فایل | مسئولیت فعلی | ارزیابی تفکیک |
|---|---|---|
| `Plan.sq` | InstallmentPlan، Installment و Queryهای طرح/قسط | هسته طرح و قسط مشخص است؛ اما جدول‌ها و Queryهای Sync هم در همین فایل قرار گرفته‌اند |
| `FinancialLedger.sq` | Payment، PaymentAllocation، PaymentRefund، PaymentAllocationReversal، InstallmentCharge، Viewهای مانده و Queryهای مالی | حوزه مالی به‌صورت مستقل از Plan تفکیک شده است؛ فایل بزرگ و چندمسئولیتی است |
| `BackupRestore.sq` | جدول/نشانگر داخلی Restore و شروع/پایان Restore | مرز Restore از جدول‌های عملیاتی جدا شده است |
| `BackupRestoreGuard.sq` | Queryهای تشخیص وابستگی‌های مالی هنگام Restore قدیمی | مسئولیت محافظ Restore جداست |
| `BackupValidation.sq` | Queryهای اعتبارسنجی مالی بعد از Restore | مسئولیت اعتبارسنجی جداست |
| `migrations/1.sqm` تا `migrations/7.sqm` | تغییرات افزایشی Schema و Triggerها | تاریخچه تغییرات حفظ شده و نسخه فعلی Schema در اسناد پروژه ۸ گزارش شده است |

وجود چند فایل SQLDelight به‌معنی چند دیتابیس نیست؛ این فایل‌ها همگی در یک Database تولیدی ادغام می‌شوند.

### نکته درباره Sync

جدول‌های `SyncOutbox` و `SyncTombstone` و Queryهای مربوط به آن‌ها در `Plan.sq` قرار گرفته‌اند. این دو جدول از نظر مسئولیت به حوزه همگام‌سازی تعلق دارند، نه طرح و قسط. این ترکیب در سطح فایل، مرزبندی دامنه را ناقص می‌کند. خود Sync واقعی هنوز پیاده‌سازی نشده است؛ وجود این جدول‌ها به معنی فعال بودن همگام‌سازی نیست.

## ۴. لایه داده و Repositoryها

تفکیک مفهومی زیر در کد قابل مشاهده است:

~~~text
UI در composeApp
      |
      v
Domain Repository Contracts در shared
      |
      v
Data Repositories / Local Data Source در shared
      |
      v
SQLDelight Generated Database (GhestYarDatabase)
      |
      v
Android SQLDelight Driver + SQLCipher در composeApp
      |
      v
SQLite Database File
~~~

### نقاط مثبت

- قراردادهای `InstallmentRepository` و `FinancialLedgerRepository` در بسته Domain تعریف شده‌اند.
- پیاده‌سازی SQLDelight در بسته Data قرار دارد؛ Generated SQLDelight types به‌طور عمده در Data Layer نگه داشته شده‌اند.
- مسیر اقساط از `SqlDelightInstallmentRepository` و `InstallmentLocalDataSource` عبور می‌کند.
- عملیات مالی در `SqlDelightFinancialLedgerRepository` به Queryهای SQLDelight دسترسی دارد و عملیات مرکب را در transaction قرار می‌دهد.
- ساخت Driver و جزئیات SQLCipher به Android platform محدود شده‌اند و به رابط‌های Domain منتقل نشده‌اند.

### ناهمگونی مرز دسترسی

دو سبک دسترسی در کنار هم وجود دارد:

- مسیر Plan/Installment: قرارداد Domain ← Repository ← LocalDataSource ← SQLDelight.
- مسیر Financial Ledger: قرارداد Domain ← Repository مالی ← SQLDelight مستقیم.

این تفاوت لزوماً خطای عملکردی نیست، اما مرز دسترسی به دیتابیس را در کل پروژه یکنواخت نمی‌کند. افزودن لایه واسط جدید فقط وقتی ارزش دارد که مسئولیت مشخصی مثل تجمیع Queryها، تست‌پذیری یا کنترل transaction را بهبود دهد؛ ایجاد UseCase یا DataSource صرفاً برای افزایش تعداد لایه‌ها توصیه نمی‌شود.

### مسیر ایجاد وابستگی‌های Android

در `AndroidAppDependencies.create` یک نمونه دیتابیس از `AndroidDatabase.get` گرفته می‌شود و Repositoryهای Plan و مالی با همان نمونه ساخته می‌شوند. این کار باعث می‌شود در مسیر اصلی برنامه، Repositoryها از یک اتصال/نمونه مشترک استفاده کنند.

یک کلاس دیگر به نام `SqlDelightFinancialRefundRepository` نیز وجود دارد که عملیات Refund اتمیک را جداگانه پیاده می‌کند. اما Wiring فعلی `AndroidAppDependencies` آن را ایجاد نمی‌کند و آزمون جاری بازپرداخت، مسیر `recordRefund` در `SqlDelightFinancialLedgerRepository` را استفاده می‌کند. پیش از حذف یا ادغام این کلاس باید تمام Referenceها و تست‌های آن جداگانه بررسی شوند؛ صرف وجود آن برای اعلام بلااستفاده بودن کافی نیست.

## ۵. مرز پلتفرم و امنیت ذخیره‌سازی

مسئولیت‌های Android در `composeApp/src/androidMain` قرار گرفته‌اند:

- `AndroidDatabase`: Singleton دیتابیس، دریافت کلید و هماهنگی مهاجرت دیتابیس plaintext قدیمی.
- `DatabaseKeyManager`: دریافت/ساخت کلید محافظت‌شده با Android Keystore.
- `SqlCipherDriverFactory`: ساخت Android SQLDelight Driver مبتنی بر SQLCipher، فعال‌سازی Foreign Key و پاک‌سازی نسخه‌های موقت کلید.
- `PlaintextDatabaseMigrator`: آماده‌سازی و فعال‌سازی نسخه رمزنگاری‌شده دیتابیس قدیمی.
- Trigger Installerها در بسته مشترک قرار دارند و هنگام ساخت Driver توسط Factory نصب می‌شوند.

این تفکیک از نظر مسئولیت کلی منطقی است: کلید Android و SQLCipher در لایه پلتفرم می‌مانند، در حالی که Schema و Repositoryها در `shared` هستند. با این حال، چرخه عمر دیتابیس، ترتیب Migration و نصب Triggerها از طریق چند کلاس هماهنگ می‌شود و باید به‌عنوان یک فرآیند واحد مستند و آزموده شود.

## ۶. مهم‌ترین شکاف ماژولار بودن: منبع تعریف Triggerها

تعریف Triggerهای مالی در چند محل تکرار شده است:

1. Migration شماره ۵، تعریف اولیه Triggerهای Ledger را ایجاد می‌کند.
2. Migration شماره ۶ بعضی Triggerها را برای کنترل مانده مقصد، REDUCE و وضعیت terminal بازتعریف می‌کند.
3. Migration شماره ۷ Trigger درج Allocation را برای پشتیبانی از Restore تراکنشی تغییر می‌دهد.
4. `FinancialLedgerTriggerInstaller.kt` بخشی از همین Triggerها را به‌صورت Stringهای SQL نگه می‌دارد و با `invariantRevisionStatements` چند Trigger را Drop/Create می‌کند.
5. `BackupRestoreTriggerInstaller.kt` Trigger درج Allocation را دوباره Drop/Create می‌کند تا در زمان Restore، اعتبارسنجی مرحله‌ای Allocation با نشانگر تراکنشی کنترل شود.

در `SqlCipherDriverFactory.create` ابتدا `FinancialLedgerTriggerInstaller.install` و سپس `BackupRestoreTriggerInstaller.install` فراخوانی می‌شود.

### پیامد معماری

این تکرار چند نسخه از منطق یکسان یا نزدیک به هم ایجاد می‌کند. اگر یک قاعده مالی فقط در Migration یا فقط در Installer اصلاح شود، امکان تفاوت بین موارد زیر به وجود می‌آید:

- دیتابیس تازه‌ای که از Schema جاری ساخته می‌شود؛
- دیتابیسی که از نسخه قدیمی به نسخه جدید Migration می‌شود؛
- دیتابیسی که Driver آن مجدداً باز و Triggerهای Installer روی آن اجرا می‌شوند؛
- دیتابیسی که در حین Restore از محافظ ویژه استفاده می‌کند.

این مورد **ریسک نگهداری و احتمال Drift** است؛ از بررسی ایستا به‌تنهایی نمی‌توان نتیجه گرفت که اکنون دو مسیر واقعاً رفتار متفاوت دارند. برای اثبات برابری باید تست مقایسه‌ای روی دیتابیس تازه، دیتابیس ارتقایافته و مسیر Restore اجرا شود.

### اقدام معماری پیشنهادی

- برای هر Trigger، یک مالک و نام پایدار تعیین شود.
- مشخص شود کدام تعریف برای ساخت دیتابیس تازه، کدام برای Migration و کدام برای Restore لازم است.
- تغییرات نسخه‌بندی‌شده در Migrationهای قدیمی بازنویسی نشوند؛ Migration جدید برای تغییرات آینده اضافه شود.
- تعریف Installer و Migration با تست برابری رفتار/DDL کنترل شود.
- Trigger ویژه Restore فقط در همان تراکنش و تحت نشانگر داخلی فعال بماند و پس از پایان یا Rollback، Trigger نهایی عادی برقرار باشد.

این اقدام باید پیش از جابه‌جایی فایل‌ها یا ایجاد Gradle module جدید طراحی و تست شود.

## ۷. وضعیت آزمون و پوشش مرزها

- آزمون‌های Shared/SQLite در ماژول `shared` از Driver آزمون SQLite استفاده می‌کنند و Trigger Installer را برای دیتابیس تازه نصب می‌کنند.
- `FinancialLedgerDatabaseTest.kt` اکنون ۲۸ آزمون دارد.
- `BackupRestoreGuardTest.kt` و `FinancialRefundRepositoryTest.kt` سناریوهای محافظ Restore و جریان‌های مالی را بررسی می‌کنند.
- `BackupDataTest.kt` در `composeApp/src/androidUnitTest` پنج آزمون Backup/Restore دارد.
- `SqlCipherSchemaMigrationTest.kt` در `composeApp/src/androidInstrumentedTest` مسیر مهاجرت واقعی SQLCipher را روی Android بررسی می‌کند؛ اجرای موفق روی دستگاه واقعی هنوز تأیید نشده است.

پوشش تست در سطح Schema/Repository وجود دارد؛ اما برای ممیزی ماژولار بودن کافی نیست که فقط تست‌های هر لایه جداگانه سبز شوند. باید سازگاری سه مسیر «ایجاد تازه»، «ارتقای Migration» و «Restore» نیز با قواعد یکسان سنجیده شود.

## ۸. جمع‌بندی ارزیابی

| بُعد | وضعیت فعلی | نتیجه |
|---|---|---|
| تفکیک فایل‌های SQLDelight | Plan، Ledger و Backup/Restore جدا هستند؛ Sync داخل Plan قرار دارد | تا حدی ماژولار |
| تفکیک دامنه و Data Layer | قرارداد Repository و پیاده‌سازی‌ها از هم جدا هستند | مناسب، با ناهمگونی در مسیر دسترسی |
| استقلال Gradle | تمام Schema در یک Database داخل ماژول `shared` تولید می‌شود | مستقل نیست |
| جداسازی پلتفرم | SQLCipher و Android Keystore در Android source set قرار دارند | مرزبندی منطقی |
| مدیریت Migration | تاریخچه نسخه‌بندی شده و افزایشی است | ساختارمند |
| مالکیت Triggerها | تعریف‌ها بین Migration و Installer تکرار شده‌اند | نیازمند سامان‌دهی |
| Backup/Restore | فایل‌های SQL و Guard جدا هستند؛ BackupData در Android app است | مرز مشترک/پلتفرمی دارد |
| Sync | جدول‌ها ایجاد شده‌اند ولی رفتار واقعی Sync وجود ندارد | دامنه ناتمام |

## ۹. پیشنهاد مرحله‌ای برای بهبود

### مرحله ۱ — تثبیت مالکیت Schema و Trigger

- فهرست Triggerها و محل تعریف هرکدام تهیه شود.
- تفاوت مورد انتظار میان Trigger عادی و Trigger زمان Restore ثبت شود.
- تستی اضافه شود که قواعد مالی در دیتابیس تازه و دیتابیس ارتقایافته تا نسخه ۸ یکسان باشند.
- سناریوی Restore موفق، Restore ناموفق و Rollback در همان مجموعه بررسی شود.

### مرحله ۲ — تکمیل مرزبندی فایل‌های SQL

- Queryها و جدول‌های Sync در صورت شروع پیاده‌سازی واقعی Sync به فایل مستقل `Sync.sq` منتقل شوند.
- Queryهای Backup/Restore در فایل‌های حوزه‌ای فعلی باقی بمانند یا با یک ساختار واحد و نام‌گذاری منظم دسته‌بندی شوند.
- `FinancialLedger.sq` فقط در صورت افزایش پیچیدگی بیشتر به فایل‌های منطقی Payment، Allocation، Refund و Charge تقسیم شود؛ تقسیم فایل به‌تنهایی نباید موجب چند منبع حقیقت شود.

### مرحله ۳ — یکنواخت‌سازی Repositoryها

- قرارداد Domain مرز عمومی باقی بماند.
- تصمیم گرفته شود آیا مسیر مالی نیز مانند Plan به LocalDataSource نیاز دارد یا دسترسی مستقیم Repository به SQLDelight برای این پروژه کافی است.
- کلاس Refund موازی بررسی و در صورت تأیید هم‌پوشانی، یک مسیر اجرایی مرجع نگهداری شود.
- transactionهای مرکب در یک مالک مشخص باقی بمانند.

### مرحله ۴ — ایجاد Gradle module مستقل، فقط در صورت نیاز واقعی

در وضعیت فعلی، ایجاد فوری `database` module توصیه نمی‌شود؛ زیرا فقط یک برنامه Android و یک Driver پلتفرمی فعال است و خود Schema هم‌اکنون در `shared` از UI جدا شده است.

ایجاد ماژول مستقل زمانی توجیه پیدا می‌کند که یکی از نیازهای زیر قطعی شود:

- چند ماژول یا برنامه مستقل باید از همان Schema و قراردادهای دیتابیس استفاده کنند؛
- دیتابیس باید مستقل از ماژول `shared` منتشر، نسخه‌بندی یا تست شود؛
- پشتیبانی واقعی iOS/Desktop/Web نیازمند Driverهای مستقل باشد؛
- تیم یا چرخه انتشار به مالکیت مستقل Schema و Migration نیاز داشته باشد.

در آن صورت، مالکیت SQLDelight Schema، Generated Database، Migration و Queryها به ماژول مستقل منتقل شود و Driver/SQLCipher/KeyStore در لایه پلتفرم باقی بماند. انتقال باید بدون تغییر معنای Migrationها و همراه با آزمون ارتقای داده واقعی انجام شود.

## ۱۰. تصمیم فعلی و موارد خارج از این ممیزی

- ساختار اجرایی دیتابیس در این تغییر دست‌نخورده می‌ماند.
- هیچ جدول، نام ستون، Query، Migration یا Trigger تغییر نکرده است.
- هیچ داده‌ای حذف، تبدیل یا بازنویسی نشده است.
- این سند پیشنهاد معماری را ثبت می‌کند؛ اجرای مراحل اصلاحی باید در تغییرات جداگانه، با آزمون و Migration مناسب انجام شود.
- نتیجه این ممیزی ایستا است؛ اجرای آزمون جدید یا تست روی دستگاه Android بخشی از این کار نبوده است.

## ۱۱. فایل‌های اصلی بررسی‌شده

- `settings.gradle.kts`
- `shared/build.gradle.kts`
- `composeApp/build.gradle.kts`
- `shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/Plan.sq`
- `shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/FinancialLedger.sq`
- `shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupRestore.sq`
- `shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupRestoreGuard.sq`
- `shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/BackupValidation.sq`
- `shared/src/commonMain/sqldelight/com/alfamaniya/ghestyar/database/migrations/1.sqm` تا `7.sqm`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/FinancialLedgerTriggerInstaller.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/BackupRestoreTriggerInstaller.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/database/BackupRestoreGuard.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/local/InstallmentLocalDataSource.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightInstallmentRepository.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightFinancialLedgerRepository.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/data/repository/SqlDelightFinancialRefundRepository.kt`
- `shared/src/commonMain/kotlin/com/alfamaniya/ghestyar/domain/repository/FinancialLedgerRepository.kt`
- `composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidDatabase.kt`
- `composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/AndroidAppDependencies.kt`
- `composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/database/SqlCipherDriverFactory.kt`
- `composeApp/src/androidMain/kotlin/com/alfamaniya/ghestyar/platform/database/PlaintextDatabaseMigrator.kt`
- `shared/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/database/FinancialLedgerDatabaseTest.kt`
- `shared/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/database/FinancialRefundRepositoryTest.kt`
- `composeApp/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/backup/BackupDataTest.kt`
- `composeApp/src/androidInstrumentedTest/kotlin/com/alfamaniya/ghestyar/platform/database/SqlCipherSchemaMigrationTest.kt`
