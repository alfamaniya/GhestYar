# قسط‌یار (GhestYar)

قسط‌یار یک برنامه چندسکویی مبتنی بر Kotlin Multiplatform و Compose Multiplatform برای مدیریت برنامه‌ها و اقساط است.

## ساختار اصلی مخزن

```text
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
│   ├── design/calendar-redesign-spec.md
│   ├── design/installments-roadmap.md
│   ├── design/installment-overview-card-spec.md
│   ├── design/installment-management-screen-spec.md
│   ├── design/installment-details-card-spec.md
│   └── security/encryption.md
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## ماژول‌ها

- **composeApp:** رابط کاربری Compose و پیاده‌سازی‌های مخصوص Android، از جمله اتصال و پشتیبان‌گیری Google Drive.
- **shared:** مدل‌های دامنه، منطق برنامه‌ها و اقساط، Repository و پایگاه داده SQLDelight.
- **پایگاه داده محلی:** با SQLCipher رمزنگاری می‌شود و کلید آن با Android Keystore محافظت می‌شود.
- **پشتیبان Google Drive:** داده‌ها از طریق `BackupData` به JSON تبدیل می‌شوند و `DriveBackupService` آن را در فضای اختصاصی برنامه در Google Drive ذخیره یا بازیابی می‌کند.

## مرکز راهنمای برنامه

گزینهٔ «راهنما» از منوی کشویی باز می‌شود. مرکز راهنما برای قابل‌گسترش‌بودن طراحی شده و محتوای آن از رابط نمایشی جداست.

- **مدل محتوا:** `feature/help/data/HelpArticle.kt` مدل مقاله و بخش‌های آموزشی را تعریف می‌کند.
- **ثبت و جست‌وجو:** `HelpCatalog.kt` ماژول‌های مقاله را ثبت می‌کند و جست‌وجوی فارسی را روی عنوان، دسته‌بندی، خلاصه، کلیدواژه‌ها و متن بخش‌ها انجام می‌دهد. حروف عربی/فارسی رایج و نیم‌فاصله در جست‌وجو یکسان‌سازی می‌شوند.
- **ماژول‌های محتوا:** مقاله‌های شروع کار و مدیریت اقساط، تقویم و بایگانی، پشتیبان‌گیری و امنیت، و تنظیمات و پشتیبانی در فایل‌های مستقل زیر `data/articles` نگهداری می‌شوند.
- **پیوند به بخش‌های برنامه:** هر مقاله می‌تواند یک مقصد از نوع `AppScreen` داشته باشد تا کاربر مستقیماً از راهنما به قابلیت مربوط برود. شناسهٔ مقاله و شناسهٔ هر بخش نیز پایدار هستند؛ فهرست پرش درون مقاله و پیوند مقاله‌های مرتبط از همین شناسه‌ها استفاده می‌کنند.
- **رابط مستقل:** `HelpScreen.kt` فقط مدل مقاله را نمایش می‌دهد؛ برای افزودن محتوای معمولی لازم نیست صفحهٔ راهنما یا منوی اصلی تغییر کند.

### افزودن یک مقالهٔ جدید

۱. یک `HelpArticle` جدید در فایل ماژول محتوایی مرتبط یا فایل جدید همان حوزه بساز.

۲. برای مقاله `id` یکتا و پایدار، دسته‌بندی، عنوان، خلاصه و کلیدواژه‌های مناسب تعیین کن. برای هر `HelpSection` نیز شناسهٔ یکتای پایدار، عنوان و متن روشن بنویس.

۳. فهرست مقالهٔ ماژول را در `HelpCatalog.articles` ثبت کن. پس از ثبت، مقاله به‌صورت خودکار در فهرست، فیلتر دسته‌بندی و نتایج جست‌وجو نمایش داده می‌شود.

۴. در صورت نیاز، `destination` را روی یکی از مقصدهای موجود `AppScreen` قرار بده و شناسهٔ مقاله‌های مرتبط را در `relatedArticleIds` معرفی کن. برای مقصد جدید، ابتدا مسیر آن را به مسیریابی برنامه اضافه کن.

شناسه‌های منتشرشده را تغییر نده؛ ممکن است پیوندهای داخلی یا ارجاع‌های آینده به آن‌ها وابسته شوند.

## اسناد طراحی و تصمیم‌های آینده

- **[مشخصات بازطراحی تقویم اقساط](docs/design/calendar-redesign-spec.md):** مرجع مستقل طراحی تقویم؛ هنوز پیاده‌سازی نشده است.
- **[نقشه راه یکپارچه اقساط](docs/design/installments-roadmap.md):** مرجع اولویت‌بندی سه مرحله پیاده‌سازی اقساط و وضعیت هر مرحله.
- **[کارت کلی اقساط](docs/design/installment-overview-card-spec.md):** جزئیات محتوای کارت خلاصه، قواعد سررسید، محاسبات پرداخت و نوار پیشرفت.
- **[صفحه مدیریت اقساط](docs/design/installment-management-screen-spec.md):** جزئیات ساختار صفحه، حفظ ناوبری و ویرایش نام وام و بانک.
- **[کارت جزئیات اقساط](docs/design/installment-details-card-spec.md):** جزئیات فهرست اقساط و ویرایش توضیح، مبلغ، تاریخ و قواعد یکپارچگی داده.

اسناد جزئیات، مرجع طراحی هر مرحله هستند؛ نقشه راه فقط اولویت و وضعیت را نگهداری می‌کند.

## هویت بصری، آیکون و تم

- رنگ اصلی برند قسط‌یار بنفش با مقدار `#7952B3` است.
- نصب‌های جدید به‌صورت پیش‌فرض از تم بنفش استفاده می‌کنند؛ رنگی که کاربر در تنظیمات ظاهر انتخاب کند، ذخیره و در اجراهای بعدی حفظ می‌شود.
- بنفش قسط‌یار نخستین گزینه در پالت رنگ برنامه است.
- آیکون لانچر از نماد تقویم، نشان انجام‌شدن و سکه‌های طلایی تشکیل شده است.
- اندروید ۸ و بالاتر از Adaptive Icon استفاده می‌کند؛ نسخه جایگزین آیکون نیز برای نسخه‌های قدیمی‌تر در منابع `mipmap` قرار دارد.
- منابع اصلی آیکون در `composeApp/src/androidMain/res/drawable` و `composeApp/src/androidMain/res/mipmap-anydpi-v26` نگهداری می‌شوند و در `AndroidManifest.xml` ثبت شده‌اند.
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
| Application ID | `com.alfamaniya.ghestyar` | `com.alfamaniya.ghestyar` |
| versionName / versionCode | مشترک | مشترک |
| کلید امضا | Keystore انتشار پروژه | همان Keystore |

نسخه تستی و اصلی هم‌زمان نصب نمی‌شوند؛ نصب یکی، نسخه قبلی را جایگزین/به‌روزرسانی می‌کند. تنها تفاوت عمدی دو flavor نام نمایشی برنامه است.

تمام APKها و AABهای Android باید با Keystore پروژه امضا شوند. فایل زیر را در محیط محلی قرار بده و آن را به Git اضافه نکن:

```text
composeApp/ghestyar-release.keystore
```

Gradle برای ساخت APK/AAB به این متغیرهای محیطی نیاز دارد:

```text
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
```

در GitHub Actions نیز این چهار Repository Secret باید تنظیم باشند؛ مقادیر آن‌ها نباید در مخزن یا فایل متنی ثبت شوند:

```text
GHESYAR_RELEASE_KEYSTORE_BASE64
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
```

## پشتیبان‌گیری و بازیابی Google Drive

- قسط‌یار از Scope محدود `https://www.googleapis.com/auth/drive.appdata` استفاده می‌کند.
- انتخاب حساب با Account Picker متعلق به Google Play Services انجام می‌شود؛ عنوان فارسی اختصاصی نمایش داده می‌شود، فقط حساب‌های Google در فهرست مجازند و حساب قبلی در صورت وجود از پیش انتخاب می‌شود. ظاهر و جزئیات نهایی این پنجره همچنان تحت کنترل Google Play Services است.
- فایل `ghestyar-backup.json` در پوشه اختصاصی برنامه `appDataFolder` ذخیره می‌شود.
- بکاپ به‌صورت JSON و بدون رمز جداگانه ذخیره می‌شود.
- برای بازیابی، فقط اتصال به همان حساب Google که بکاپ را ساخته است لازم است؛ کاربر نیازی به حفظ یا واردکردن کد بازیابی ندارد.
- بازیابی، اطلاعات فعلی اقساط را با اطلاعات فایل بکاپ جایگزین می‌کند.
- **محدودیت امنیتی:** فایل ابری از طرف خود قسط‌یار رمزنگاری سرتاسری نمی‌شود و محتوای JSON خوانا است. محرمانگی آن به امنیت حساب Google، دستگاه و مجوز برنامه وابسته است. رمزنگاری SQLCipher فقط از دیتابیس محلی محافظت می‌کند و شامل فایل JSON ابری نیست.
- فایل‌های بکاپ قدیمی با پوشش رمزنگاری قبلی سازگار نیستند؛ برای جایگزینی آن‌ها باید پس از نصب نسخه جدید، یک بکاپ جدید ایجاد شود.

جزئیات معماری امنیت و محدودیت‌ها در [docs/security/encryption.md](docs/security/encryption.md) آمده است.

## دستورات متداول

مخزن در حال حاضر فایل Gradle Wrapper (`gradlew`) ندارد؛ دستورات زیر به نصب Gradle در محیط اجرا نیاز دارند. برای ساخت APK/AAB باید Keystore و متغیرهای محیطی امضا در همان محیط حاضر باشند.

اجرای آزمون‌های واحد ماژول مشترک:

```bash
gradle :shared:testDebugUnitTest
```

ساخت APK تست با نام نمایشی «قسط‌یار (تست)»:

```bash
gradle :composeApp:assembleStagingDebug
```

ساخت APK نسخه تولیدی در حالت Debug:

```bash
gradle :composeApp:assembleProductionDebug
```

ساخت APK و AAB امضاشده نسخه انتشار:

```bash
gradle :composeApp:assembleRelease :composeApp:bundleRelease
```

گردش‌کار دستی `Android Test APK` آزمون‌های واحد را اجرا و APK تست را به‌عنوان Artifact بارگذاری می‌کند. گردش‌کار انتشار APK/AAB را می‌سازد و Release را به‌صورت Draft آماده می‌کند؛ انتشار نهایی باید جداگانه و با درخواست صریح انجام شود.
