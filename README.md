# قسط‌یار (GhestYar)

برای مشاهده وضعیت صحت‌سنجی‌شده همه مستندات و کارهای باز هر سند، [نمایه وضعیت مستندات](docs/documentation-status.md) را ببینید.

قسط‌یار یک برنامه چندسکویی مبتنی بر Kotlin Multiplatform و Compose Multiplatform برای مدیریت برنامه‌ها و اقساط است.

## ساختار اصلی مخزن

~~~text
GhestYar/
├── .github/workflows/
│   ├── android-apk.yml
│   ├── android-release.yml
│   └── ci.yml
├── composeApp/
│   ├── build.gradle.kts
│   └── src/
│       ├── androidMain/kotlin/com/alfamaniya/ghestyar/
│       │   ├── backup/
│       │   ├── platform/
│       │   └── MainActivity.kt
│       ├── androidInstrumentedTest/
│       └── commonMain/kotlin/com/alfamaniya/ghestyar/
│           ├── feature/
│           │   ├── help/
│           │   │   ├── HelpScreen.kt
│           │   │   └── data/
│           │   │       ├── HelpArticle.kt
│           │   │       ├── HelpCatalog.kt
│           │   │       └── articles/
│           │   └── onboarding/WelcomeScreen.kt
│           └── ui/
├── shared/
│   └── src/
│       ├── commonMain/
│       └── commonTest/
├── docs/
│   ├── design/
│   ├── testing/
│   └── security/
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
~~~

## ماژول‌ها

- **composeApp:** رابط کاربری Compose و پیاده‌سازی‌های مخصوص Android، از جمله اتصال و پشتیبان‌گیری Google Drive.
- **shared:** مدل‌های دامنه، منطق برنامه‌ها و اقساط، Repository و پایگاه داده SQLDelight.
- **پایگاه داده محلی:** با SQLCipher رمزنگاری می‌شود و کلید آن با Android Keystore محافظت می‌شود. توضیح اختیاری قسط با Migration شماره ۴ و هسته دفتر مالی تا Migration نسخه ۸ پیاده‌سازی شده‌اند. هفت جدول هسته مالی، Viewهای مانده، کنترل‌های تخصیص و تخفیف، وضعیت terminal برای VOIDED و Repository اتمیک Refund/Reversal در کد وجود دارند. صفحه دفتر مالی ثبت Payment، تخصیص به قسط/Charge، Chargeهای ADD/REDUCE و بازپرداخت آزاد یا تخصیص‌یافته را پوشش می‌دهد. Dashboard، صفحه همه اقساط، مدیریت اقساط و تقویم بخشی از مانده‌های Ledger را نمایش می‌کنند. تکمیل Legacy، تقویم مستقل جزئیات روز، اصلاح تخصیص، همگام‌سازی و آزمون واقعی SQLCipher روی دستگاه هنوز باقی‌اند.
- **پشتیبان Google Drive:** داده‌های منتخب از طریق BackupData به JSON تبدیل می‌شوند و DriveBackupService آن را در فضای اختصاصی برنامه در Google Drive ذخیره یا بازیابی می‌کند.

## مرکز راهنمای برنامه

گزینهٔ «راهنما» از منوی کشویی باز می‌شود. مرکز راهنما برای قابل‌گسترش‌بودن طراحی شده و محتوای آن از رابط نمایشی جداست.

- **مدل محتوا:** feature/help/data/HelpArticle.kt مدل مقاله و بخش‌های آموزشی را تعریف می‌کند.
- **ثبت و جست‌وجو:** HelpCatalog.kt ماژول‌های مقاله را ثبت می‌کند و جست‌وجوی فارسی را روی عنوان، دسته‌بندی، خلاصه، کلیدواژه‌ها و متن بخش‌ها انجام می‌دهد. حروف عربی/فارسی رایج و نیم‌فاصله در جست‌وجو یکسان‌سازی می‌شوند.
- **ماژول‌های محتوا:** مقاله‌های شروع کار و مدیریت اقساط، تقویم و بایگانی، پشتیبان‌گیری و امنیت، و تنظیمات و پشتیبانی در فایل‌های مستقل زیر data/articles نگهداری می‌شوند.
- **پیوند به بخش‌های برنامه:** هر مقاله می‌تواند یک مقصد از نوع AppScreen داشته باشد تا کاربر مستقیماً از راهنما به قابلیت مربوط برود. شناسهٔ مقاله و شناسهٔ هر بخش نیز پایدار هستند؛ فهرست پرش درون مقاله و پیوند مقاله‌های مرتبط از همین شناسه‌ها استفاده می‌کنند.
- **رابط مستقل:** HelpScreen.kt فقط مدل مقاله را نمایش می‌دهد؛ برای افزودن محتوای معمولی لازم نیست صفحهٔ راهنما یا منوی اصلی تغییر کند.

### افزودن یک مقالهٔ جدید

۱. یک HelpArticle جدید در فایل ماژول محتوایی مرتبط یا فایل جدید همان حوزه بساز.

۲. برای مقاله id یکتا و پایدار، دسته‌بندی، عنوان، خلاصه و کلیدواژه‌های مناسب تعیین کن. برای هر HelpSection نیز شناسهٔ یکتای پایدار، عنوان و متن روشن بنویس.

۳. فهرست مقالهٔ ماژول را در HelpCatalog.articles ثبت کن. پس از ثبت، مقاله به‌صورت خودکار در فهرست، فیلتر دسته‌بندی و نتایج جست‌وجو نمایش داده می‌شود.

۴. در صورت نیاز، destination را روی یکی از مقصدهای موجود AppScreen قرار بده و شناسهٔ مقاله‌های مرتبط را در relatedArticleIds معرفی کن. برای مقصد جدید، ابتدا مسیر آن را به مسیریابی برنامه اضافه کن.

شناسه‌های منتشرشده را تغییر نده؛ ممکن است پیوندهای داخلی یا ارجاع‌های آینده به آن‌ها وابسته شوند.

## اسناد طراحی و وضعیت فعلی

- **[نمایه وضعیت مستندات](docs/documentation-status.md):** وضعیت صحت‌سنجی و کارهای باقیمانده در هر سند.
- **[مشخصات بازطراحی تقویم اقساط](docs/design/calendar-redesign-spec.md):** تقویم فعلی وضعیت تسویه را از Ledger می‌گیرد؛ بازطراحی جزئیات روز، ثبت جریان‌های مالی کامل و چرخنده‌های پیشرفته هنوز پیاده‌سازی نشده‌اند.
- **[طراحی بازنگری‌شده ساختار دیتابیس](docs/design/database-schema-design.md):** مرجع معماری هسته مالی (بازنگری ۵). هفت جدول هسته، Viewهای مانده، Migration نسخه ۵→۸، Backup/Restore مالی نسخه ۵ و کنترل مانده مقصد، جلوگیری از مانده منفی پس از تخفیف، وضعیت terminal برای VOIDED و Repository اتمیک Refund/Reversal مستند شده‌اند. عملیات مالی فعلی مستقیماً از UI از طریق `FinancialLedgerRepository` به `SqlDelightFinancialLedgerRepository` اجرا می‌شوند؛ هیچ UseCase مالی در پوشه `domain/usecase` وجود ندارد. UseCaseهای فعلی فقط Plan و Installment را پوشش می‌دهند. Backup/Sync مالی و آزمون هم‌زمانی باقی‌اند؛ آزمون Instrumented مهاجرت SQLCipher نسخه ۶ به ۸ روی دستگاه نگهداری می‌شود و جزو CI عادی نیست.
- **[سناریوهای مالی و آزمون مرجع دیتابیس](docs/testing/database-financial-scenarios.md):** Fixture مرجع شامل قسط‌ها، Payment، Allocation، Refund، Reversal و Charge تعریف می‌کند. CI شماره ۳۳۴ آزمون‌های Shared و هر دو Task Android Unit `testStagingDebugUnitTest` و `testProductionDebugUnitTest` را موفق کرده و APKهای Staging/Production Debug را همراه بررسی هویت و گواهی امضا ساخته است. suite BackupData شامل round-trip، JSON خراب، شناسه تکراری، مرجع نامعتبر و مانده منفی است؛ اجرای واقعی SQLCipher روی دستگاه Android هنوز تأیید جداگانه می‌خواهد.
- **[نقشه راه یکپارچه اقساط](docs/design/installments-roadmap.md):** سه مرحله UI اقساط پیاده‌سازی شده‌اند؛ بازبینی دستی دستگاه و اتصال خلاصه‌ها به دفتر مالی باقی است. این نقشه، نقشه راه کل محصول نیست.
- **[کارت کلی اقساط](docs/design/installment-overview-card-spec.md):** پیاده‌سازی شده؛ خلاصه مدیریت اقساط اکنون تعداد و مانده اقساط را از Financial Ledger می‌خواند و Chargeهای ADD را جدا نمایش می‌دهد؛ بازبینی دستگاه واقعی ادامه دارد.
- **[صفحه مدیریت اقساط](docs/design/installment-management-screen-spec.md):** پیاده‌سازی شده؛ ویرایش نام برنامه و نام بانک فعال است. بازبینی دستی اندازه‌های مختلف و ناوبری میزبان باقی است.
- **[کارت جزئیات اقساط](docs/design/installment-details-card-spec.md):** ویرایش توضیح، مبلغ و تاریخ و بازگردانی تغییر پیاده‌سازی شده است. بازبینی دستی و آزمون اتصال کامل تغییر مبلغ با قوانین Ledger باقی است.
- **[امنیت دیتابیس و پشتیبان‌گیری](docs/security/encryption.md):** مرجع وضعیت واقعی SQLCipher و Google Drive؛ بکاپ فعلی نسخه ۵ است و Plan، Installment و شش جدول مالی را پوشش می‌دهد. Restore نسخه‌های ۱ تا ۴ در حضور هر رکورد مالی متوقف می‌شود؛ نسخه ۵ همه جدول‌های مالی را بازیابی می‌کند.

اسناد مشخصات، رفتار هر قابلیت را توضیح می‌دهند؛ نقشه راه UI فقط اولویت و وضعیت همان سه مرحله را نگهداری می‌کند. کارهای دفتر مالی و امنیت بکاپ در اسناد مستقل پیگیری می‌شوند.

## هویت بصری، آیکون و تم

- رنگ اصلی برند قسط‌یار بنفش با مقدار #7952B3 است.
- نصب‌های جدید به‌صورت پیش‌فرض از تم بنفش استفاده می‌کنند؛ رنگی که کاربر در تنظیمات ظاهر انتخاب کند، ذخیره و در اجراهای بعدی حفظ می‌شود.
- بنفش قسط‌یار نخستین گزینه در پالت رنگ برنامه است.
- آیکون لانچر از نماد تقویم، نشان انجام‌شدن و سکه‌های طلایی تشکیل شده است.
- اندروید ۸ و بالاتر از Adaptive Icon استفاده می‌کند؛ نسخه جایگزین آیکون نیز برای نسخه‌های قدیمی‌تر در منابع mipmap قرار دارد.
- منابع اصلی آیکون در composeApp/src/androidMain/res/drawable و composeApp/src/androidMain/res/mipmap-anydpi-v26 نگهداری می‌شوند و در AndroidManifest.xml ثبت شده‌اند.
- هنگام هر بار اجرای Activity اندروید، صفحه آغازین برندشده با لوگوی تقویم، عنوان قسط‌یار، شعار «مدیریت آسان اقساط» و نام «علیرضا ممقانیان» برای حدود ۱٫۸ ثانیه نمایش داده می‌شود.
- صفحه خوش‌آمدگویی اولین اجرا فشرده‌سازی شده و بدون اسکرول طراحی شده است تا نکات ذخیره‌سازی محلی، پشتیبان‌گیری اختیاری و محدودیت امنیتی بکاپ در یک نگاه قابل مشاهده باشند.

## کانال‌های رسمی و شبکه‌های اجتماعی

پیوندهای زیر در صفحه «ارتباط با توسعه‌دهنده» به‌صورت دکمه‌های فعال در دسترس هستند:

- تلگرام: https://t.me/GhestYarApp
- ایتا: https://eitaa.com/GhestYarApp
- بله: https://ble.ir/GhestYarApp

## هویت و امضای نسخه‌های Android

نسخه‌های تست و تولیدی عمداً هویت نصب یکسانی دارند:

| ویژگی | نسخه تستی (staging) | نسخه اصلی (production) |
|---|---|---|
| نام نمایشی | قسط‌یار (تست) | قسط‌یار |
| Application ID | com.alfamaniya.ghestyar | com.alfamaniya.ghestyar |
| versionName / versionCode | مشترک | مشترک |
| کلید امضا | Keystore انتشار پروژه | همان Keystore |

نسخه تستی و اصلی هم‌زمان نصب نمی‌شوند؛ نصب یکی، نسخه قبلی را جایگزین/به‌روزرسانی می‌کند. تنها تفاوت عمدی دو flavor نام نمایشی برنامه است.

تمام APKها و AABهای Android باید با Keystore پروژه امضا شوند. فایل زیر را در محیط محلی قرار بده و آن را به Git اضافه نکن:

~~~text
composeApp/ghestyar-release.keystore
~~~

Gradle برای ساخت APK/AAB به این متغیرهای محیطی نیاز دارد:

~~~text
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
~~~

در GitHub Actions، هر چهار مقدار باید به‌صورت **Environment Secrets** در Environment با نام دقیق `ghestyar-release` ذخیره شوند؛ این Environment در هر سه Workflow ساخت APK و انتشار استفاده می‌شود. از ثبت این مقادیر در Repository Secrets، فایل‌های مخزن یا خروجی لاگ خودداری کن:

~~~text
GHESYAR_RELEASE_KEYSTORE_BASE64
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
~~~

## پشتیبان‌گیری و بازیابی Google Drive

- قسط‌یار از Scope محدود https://www.googleapis.com/auth/drive.appdata استفاده می‌کند.
- انتخاب حساب با Account Picker متعلق به Google Play Services انجام می‌شود؛ عنوان فارسی اختصاصی نمایش داده می‌شود، فقط حساب‌های Google در فهرست مجازند و حساب قبلی در صورت وجود از پیش انتخاب می‌شود. ظاهر و جزئیات نهایی این پنجره همچنان تحت کنترل Google Play Services است.
- فایل ghestyar-backup.json در پوشه اختصاصی برنامه appDataFolder ذخیره می‌شود.
- بکاپ به‌صورت JSON و بدون رمز جداگانه ذخیره می‌شود؛ این تصمیم حفظ شده و رمزنگاری موازی به برنامه اضافه نمی‌شود. مسئولیت نگهداری حساب Google بر عهده کاربر است. قالب فعلی نسخهٔ ۵ است و Plan، Installment و شش جدول مالی Payment، PaymentAllocation، PaymentRefund، PaymentAllocationReversal، InstallmentCharge و LegacyInstallmentPaymentState را همراه روابط و شناسه‌ها نگهداری می‌کند. خواندن نسخه‌های JSON شماره ۱ تا ۴ حفظ شده است.
- Import نسخه‌های ۱ تا ۴ اگر هر نوع رکورد دفتر مالی روی دستگاه وجود داشته باشد، پیش از نخستین تغییر متوقف می‌شود. Import نسخهٔ ۵ همه جدول‌های مالی را در یک تراکنش جایگزین می‌کند، روابط و قیود Foreign Key را حفظ می‌کند و مانده‌های منفی را پیش از Commit رد می‌کند.
- برای بازیابی، فقط اتصال به همان حساب Google که بکاپ را ساخته است لازم است؛ کاربر نیازی به حفظ یا واردکردن کد بازیابی ندارد.
- بازیابی نسخهٔ ۵ اطلاعات Plan، Installment و دفتر مالی را به‌صورت یکپارچه جایگزین می‌کند؛ در صورت شکست هر مرحله، کل تراکنش Rollback می‌شود.
- **محدودیت امنیتی:** فایل ابری از طرف خود قسط‌یار رمزنگاری سرتاسری نمی‌شود و محتوای JSON خوانا است. محرمانگی آن به امنیت حساب Google، دستگاه و مجوز برنامه وابسته است. رمزنگاری SQLCipher فقط از دیتابیس محلی محافظت می‌کند و شامل فایل JSON ابری نیست.
- قالب رمزنگاری‌شده قدیمی با مسیر فعلی سازگار نیست؛ برای جایگزینی آن باید پس از نصب نسخه جدید، بکاپ تازه ایجاد شود. Import فعلی نسخه‌های JSON شماره ۱ تا ۵ را می‌پذیرد.

جزئیات معماری امنیت و محدودیت‌ها در docs/security/encryption.md آمده است.

## اجرای CI پس از تکمیل مجموعه تغییرات

برای جلوگیری از اجرای چندباره CI هنگام ثبت چند Commit پشت سر هم، گردش‌کار CI فقط زمانی روی Push اجرا می‌شود که پیام Commit نهایی شامل نشانگر زیر باشد:

~~~text
[run ci]
~~~

- Commitهای میانی را بدون این نشانگر ثبت کن؛ در نتیجه Job آزمون و Build اجرا نمی‌شود.
- روی آخرین Commit مجموعه، نشانگر [run ci] را در پیام Commit قرار بده تا CI یک بار برای وضعیت نهایی اجرا شود.
- Pull Requestها همچنان به‌طور خودکار CI را اجرا می‌کنند.
- Job آزمون CI مستقل از Secrets است و فقط آزمون‌های Shared و Android Unit هر دو flavor را اجرا می‌کند. Job جداگانه ساخت APK امضاشده فقط پس از موفقیت آزمون‌ها و روی Push شاخه‌های `main`/`develop` یا اجرای دستی روی همین شاخه‌ها فعال می‌شود؛ هر دو APK Staging و Production را با Keystore رسمی می‌سازد و SHA-1 گواهی را کنترل می‌کند. در تمام Pull Requestها، از جمله Forkها، ساخت APK امضاشده Skip می‌شود و علت در گزارش Job آزمون اعلام می‌شود. Unit Testها به Keystore نیاز ندارند. Guard Gradle برای همه Taskهای `assemble*` و `bundle*` همچنان فعال است و هیچ fallback به Debug key وجود ندارد.
- آزمون Instrumented واقعی SQLCipher در `composeApp/src/androidInstrumentedTest` نگهداری می‌شود و با اتصال دستگاه Android از طریق ADB قابل اجراست؛ این آزمون جزو CI عادی نیست و نتیجه آن تا اجرای موفق روی دستگاه، تأییدشده محسوب نمی‌شود. تست Process Death از `MigrationProcessDeathService` test-only استفاده می‌کند؛ signature permission توسط manifest برنامه اصلی تعریف و توسط androidTest manifest با همان نام درخواست می‌شود، سرویس فقط در manifest تست export شده و در APK تولیدی وجود ندارد.
- اجرای دستی از بخش Actions و گردش‌کار CI با گزینه Run workflow نیز فعال است.
- اگر اجرای جدیدی برای همان شاخه آغاز شود، اجرای قبلی لغو می‌شود و اجرای جدید اولویت می‌گیرد.

نمونه پیام Commit نهایی:

~~~text
feat: complete backup restore guard [run ci]
~~~

این قاعده فقط برای .github/workflows/ci.yml است؛ گردش‌کارهای مستقل APK یا Release سیاست Trigger خودشان را دارند.

## دستورات متداول

مخزن فایل Gradle Wrapper دارد؛ در محیط محلی از `./gradlew` (یا `gradlew.bat` در Windows) استفاده کن. برای ساخت هر APK/AAB، فایل `composeApp/ghestyar-release.keystore` و سه متغیر محیطی امضا باید حاضر باشند. GitHub Actions فایل Keystore را از Environment Secret با نام `GHESYAR_RELEASE_KEYSTORE_BASE64` در Environment `ghestyar-release` بازسازی می‌کند.

اجرای آزمون‌های واحد ماژول مشترک:

~~~bash
./gradlew :shared:testDebugUnitTest
~~~

اجرای آزمون‌های Android Unit ماژول composeApp برای هر دو flavor Debug، بدون Emulator:

~~~bash
gradle :composeApp:testStagingDebugUnitTest :composeApp:testProductionDebugUnitTest
~~~

این Taskها مجموعه `composeApp/src/androidUnitTest` را اجرا می‌کنند، از جمله `BackupDataTest.kt`.

اجرای آزمون Instrumented SQLCipher با دستگاه Android متصل و فعال بودن USB debugging:

~~~bash
gradle :composeApp:connectedStagingDebugAndroidTest
~~~

ساخت APK تست با نام نمایشی «قسط‌یار (تست)»:

~~~bash
gradle :composeApp:assembleStagingDebug
~~~

ساخت APK نسخه تولیدی در حالت Debug:

~~~bash
gradle :composeApp:assembleProductionDebug
~~~

ساخت APK و AAB امضاشده نسخه انتشار:

~~~bash
gradle :composeApp:assembleRelease :composeApp:bundleRelease
~~~

گردش‌کار دستی Android Test APK آزمون‌های واحد را اجرا و APK تست را به‌عنوان Artifact بارگذاری می‌کند. گردش‌کار انتشار APK/AAB را می‌سازد و Release را به‌صورت Draft آماده می‌کند؛ انتشار نهایی باید جداگانه و با درخواست صریح انجام شود.
