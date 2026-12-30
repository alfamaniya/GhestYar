# قسط‌یار (GhestYar)

قسط‌یار یک برنامه چندسکویی مبتنی بر Kotlin Multiplatform و Compose Multiplatform برای مدیریت برنامه‌ها و اقساط است. توضیحات و درخت زیر از فایل‌ها و کدهای موجود در همین شاخه `main` استخراج شده‌اند؛ این README مرجع وضعیت فعلی مخزن است و ادعایی درباره قابلیت‌های حذف‌شده یا برنامه‌های آینده ندارد.

## ساختار مخزن

```text
GhestYar/
├── .github/
│   └── workflows/
│       ├── android-apk.yml                 # اجرای دستی تست‌ها و ساخت APK تست با امضای مشترک
│       ├── android-release.yml             # اعتبارسنجی نسخه، امضای APK/AAB و ساخت Draft Release
│       └── ci.yml                          # تست واحد و ساخت APKهای امضاشده staging و production در CI
├── composeApp/
│   ├── build.gradle.kts                    # تنظیمات Compose Multiplatform، پیکربندی Android و امضای مشترک خروجی‌ها
│   └── src/
│       ├── androidInstrumentedTest/
│       │   ├── AndroidManifest.xml         # مانیفست مخصوص تست‌های ابزاری Android
│       │   └── kotlin/com/alfamaniya/ghestyar/platform/database/
│       │       ├── MigrationProcessDeathService.kt # سرویس کمکی برای آزمون قطع فرایند هنگام مهاجرت پایگاه داده
│       │       └── PlaintextDatabaseMigratorTest.kt # آزمون‌های ابزاری مهاجرت پایگاه داده موجود
│       ├── androidMain/
│       │   ├── AndroidManifest.xml         # مانیفست برنامه Android و اجزای ثبت‌شده آن
│       │   ├── kotlin/com/alfamaniya/ghestyar/
│       │   │   ├── MainActivity.kt         # نقطه ورود Android؛ تزریق وابستگی‌ها، مجوز اعلان و اتصال UI
│       │   │   ├── AndroidReminderPreferences.kt # پیاده‌سازی Android برای ذخیره تنظیمات یادآورها
│       │   │   ├── AndroidThemePreferences.kt    # ذخیره ترجیح پوسته/رنگ در Android
│       │   │   ├── AndroidWelcomePreferences.kt  # ذخیره وضعیت نمایش خوشامدگویی
│       │   │   ├── backup/
│       │   │   │   ├── BackupData.kt       # مدل و تبدیل داده‌های پشتیبان
│       │   │   │   ├── BackupStatus.kt     # وضعیت‌های عملیات پشتیبان‌گیری و بازیابی
│       │   │   │   ├── DriveApi.kt         # ارتباط با API گوگل درایو
│       │   │   │   ├── DriveBackupController.kt # کنترل اتصال، پشتیبان‌گیری، بازیابی و وضعیت Drive
│       │   │   │   ├── DriveBackupService.kt # سرویس اجرای عملیات پشتیبان‌گیری
│       │   │   │   ├── DriveBackupWorker.kt # کار پس‌زمینه پشتیبان‌گیری زمان‌بندی‌شده
│       │   │   │   └── DriveErrors.kt      # تعریف و تبدیل خطاهای Google Drive
│       │   │   └── platform/
│       │   │       ├── AndroidAppDependencies.kt # ساخت وابستگی‌های مخصوص پلتفرم Android
│       │   │       ├── AndroidDatabase.kt  # راه‌اندازی اتصال رمزنگاری‌شده‌ی پایگاه داده Android با SQLCipher
│       │   │       ├── AndroidReminderScheduler.kt # زمان‌بندی و لغو یادآورهای اقساط در Android
│       │   │       ├── InstallmentReminderReceiver.kt # دریافت رویدادهای سیستم مربوط به یادآورها
│       │   │       ├── database/
│       │   │       │   ├── PlaintextDatabaseMigrator.kt # مهاجرت فایل پایگاه داده متنی موجود
│       │   │       │   └── SqlCipherDriverFactory.kt # کارخانه ساخت درایور SQLCipher برای SQLDelight
│       │   │       └── security/
│       │   │           └── DatabaseKeyManager.kt # مدیریت کلید موردنیاز مسیر SQLCipher
│       │   └── res/xml/
│       │       └── network_security_config.xml # سیاست امنیتی اتصال شبکه Android
│       └── commonMain/kotlin/com/alfamaniya/ghestyar/
│           ├── core/
│           │   ├── format/NumberFormatting.kt # قالب‌بندی اعداد و مقادیر قابل نمایش
│           │   ├── theme/
│           │   │   ├── AppColors.kt        # رنگ‌های معنایی رابط کاربری
│           │   │   ├── AppTheme.kt         # ترکیب و اعمال تم برنامه
│           │   │   └── ColorPalette.kt     # تعریف پالت‌های رنگی
│           │   └── ui/
│           │       ├── GhestYarBottomBar.kt # نوار پیمایش پایین برنامه
│           │       ├── GhestYarNavigationDrawer.kt # منوی کناری و گزینه‌های پیمایش
│           │       └── LiquidGlassComponents.kt # اجزای بصری با سبک Liquid Glass
│           ├── feature/
│           │   ├── backup/
│           │   │   ├── BackupScreen.kt     # صفحه پشتیبان‌گیری و بازیابی
│           │   │   └── DriveBackupUiState.kt # وضعیت رابط کاربری پشتیبان‌گیری Drive
│           │   ├── calendar/CalendarScreen.kt # صفحه تقویم اقساط
│           │   ├── home/HomeScreen.kt      # صفحه اصلی و نمای خلاصه
│           │   ├── installments/
│           │   │   ├── AllInstallmentsScreen.kt # فهرست همه اقساط
│           │   │   └── InstallmentManagementScreen.kt # رابط مدیریت برنامه‌ها/اقساط
│           │   ├── onboarding/
│           │   │   ├── WelcomeScreen.kt    # صفحه خوشامدگویی اولیه
│           │   │   └── data/WelcomePreferences.kt # قرارداد ذخیره ترجیح خوشامدگویی
│           │   ├── reminders/
│           │   │   ├── ReminderSettingsScreen.kt # صفحه تنظیم یادآورها
│           │   │   └── data/ReminderPreferences.kt # قرارداد تنظیمات یادآور
│           │   └── settings/
│           │       ├── SettingsCategory.kt # مدل دسته‌بندی تنظیمات
│           │       ├── SettingsCategoryCard.kt # کارت نمایش دسته تنظیمات
│           │       ├── SettingsScreen.kt   # صفحه اصلی تنظیمات
│           │       ├── color/ColorSettingsScreen.kt # تنظیم رنگ و ظاهر برنامه
│           │       └── data/ThemePreferences.kt # قرارداد ذخیره ترجیح تم
│           └── ui/
│               ├── MainScreen.kt           # پوسته اصلی رابط کاربری و اتصال صفحه‌ها
│               ├── feature/
│               │   ├── about/
│               │   │   ├── AboutBrandCard.kt # کارت معرفی برند
│               │   │   ├── AboutInfoItem.kt # ردیف اطلاعات صفحه درباره برنامه
│               │   │   └── AboutScreen.kt  # صفحه درباره برنامه
│               │   ├── add/AddInstallmentsScreen.kt # فرم افزودن برنامه/اقساط
│               │   └── contact/ContactDeveloperScreen.kt # صفحه تماس با توسعه‌دهنده
│               ├── navigation/
│               │   ├── AppNavigationState.kt # وضعیت انتخاب و پیمایش صفحه‌ها
│               │   ├── AppScreen.kt        # شناسه‌ها/تعریف صفحه‌های برنامه
│               │   └── AppScreenContent.kt # نگاشت صفحه انتخاب‌شده به محتوای UI
│               ├── screen/
│               │   ├── ArchivedInstallmentsScreen.kt # نمایش اقساط بایگانی‌شده
│               │   └── InstallmentManagementPages.kt # صفحه‌ها و اجزای مدیریت اقساط
│               └── state/InstallmentManagementState.kt # وضعیت و رویدادهای مدیریت اقساط
├── shared/
│   ├── build.gradle.kts                    # تنظیمات ماژول مشترک منطق و داده؛ هدف Android و SQLDelight
│   └── src/
│       ├── commonMain/kotlin/com/alfamaniya/ghestyar/
│       │   ├── data/
│       │   │   ├── InstallmentRepository.kt # قرارداد/لایه دسترسی داده اقساط
│       │   │   ├── local/InstallmentLocalDataSource.kt # منبع داده محلی مبتنی بر SQLDelight
│       │   │   └── repository/SqlDelightInstallmentRepository.kt # پیاده‌سازی Repository با SQLDelight
│       │   └── domain/
│       │       ├── date/JalaliDate.kt       # مدل و عملیات تاریخ شمسی
│       │       ├── model/
│       │       │   ├── InstallmentItem.kt  # مدل یک قسط
│       │       │   └── PlanItem.kt         # مدل یک برنامه اقساط
│       │       ├── repository/InstallmentRepository.kt # قرارداد مخزن در لایه دامنه
│       │       └── usecase/
│       │           ├── AddPlan.kt          # افزودن برنامه اقساط
│       │           ├── ArchivePlan.kt      # بایگانی برنامه
│       │           ├── DeleteInstallment.kt # حذف قسط
│       │           ├── DeletePlan.kt       # حذف برنامه
│       │           ├── GetInstallments.kt  # دریافت اقساط
│       │           ├── GetPlans.kt         # دریافت برنامه‌ها
│       │           └── UpdateInstallment.kt # به‌روزرسانی قسط
│       ├── commonMain/sqldelight/com/alfamaniya/ghestyar/database/
│       │   ├── Plan.sq                    # تعریف جداول، کوئری‌ها و عملیات SQLDelight
│       │   └── migrations/
│       │       ├── 1.sqm                  # مهاجرت نسخه اول پایگاه داده
│       │       ├── 2.sqm                  # مهاجرت نسخه دوم پایگاه داده
│       │       └── 3.sqm                  # مهاجرت نسخه سوم پایگاه داده
│       └── commonTest/kotlin/com/alfamaniya/ghestyar/
│           ├── domain/date/JalaliDateTest.kt # آزمون محاسبات و تبدیل‌های تاریخ شمسی
│           └── domain/usecase/InstallmentUseCasesTest.kt # آزمون موارد کاربرد اقساط
├── .gitignore                              # الگوهای فایل‌ها و پوشه‌های نادیده‌گرفته‌شده توسط Git
├── build.gradle.kts                        # تنظیمات Gradle در سطح ریشه
├── gradle.properties                       # ویژگی‌ها و گزینه‌های سراسری Gradle
└── settings.gradle.kts                     # نام پروژه و فهرست ماژول‌های Gradle
```

## ماژول‌ها و جریان کلی کد

- **composeApp**: رابط کاربری Compose و کدهای وابسته به Android را در بر می‌گیرد. کدهای `commonMain` بین پلتفرم‌ها مشترک‌اند و `androidMain` امکانات اختصاصی Android مانند اعلان و Google Drive را پیاده‌سازی می‌کند.
- **shared**: مدل‌های دامنه، موارد کاربرد، قراردادهای مخزن داده، پیاده‌سازی SQLDelight و آزمون‌های واحد منطق مشترک را نگه می‌دارد. در پیکربندی فعلی این ماژول، هدف Android تعریف شده است.
- **پایگاه داده**: طرح و کوئری‌ها در `Plan.sq` و تغییرات نسخه‌ای در پوشه `migrations` تعریف شده‌اند. اتصال تولیدی در `AndroidDatabase.kt` از SQLCipher و کلید حفاظت‌شده‌ی Android Keystore استفاده می‌کند.
- **CI و بسته‌بندی**: گردش‌کارهای `.github/workflows` تست و ساخت را خودکار می‌کنند. APK تست، APK نسخه تولیدی و APK/AAB انتشار همگی با Keystore اختصاصی پروژه امضا می‌شوند؛ هیچ‌کدام به کلید پیش‌فرض Debug اندروید برنمی‌گردند.

## هویت و امضای نسخه‌های Android

نسخه‌های تست و تولیدی عمداً هویت نصب یکسانی دارند:

| ویژگی | نسخه تستی (staging) | نسخه اصلی (production) |
|---|---|---|
| نام نمایشی | قسط‌یار (تست) | قسط‌یار |
| Application ID | `com.alfamaniya.ghestyar` | `com.alfamaniya.ghestyar` |
| versionName / versionCode | مشترک | مشترک |
| کلید امضا | Keystore انتشار پروژه | همان Keystore |

به همین دلیل نسخه تستی و اصلی هم‌زمان نصب نمی‌شوند؛ نصب یکی، نسخه قبلی را جایگزین/به‌روزرسانی می‌کند. Android برای پذیرش به‌روزرسانی، امضای معتبر یکسان و `versionCode` برابر یا بالاتر می‌خواهد. تنها تفاوت عمدی دو flavor، نام نمایشی برنامه است.

**تمام APKها و AABهای Android باید با Keystore پروژه امضا شوند.** فایل زیر را در محیط محلی قرار بده و آن را به Git اضافه نکن؛ الگوی `*.keystore` در `.gitignore` قرار دارد:

```text
composeApp/ghestyar-release.keystore
```

Gradle برای ساخت APK/AAB این متغیرهای محیطی را لازم دارد:

```text
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
```

در GitHub Actions نیز چهار Repository Secret زیر باید تنظیم باشند. مقادیر آن‌ها نباید در مخزن یا فایل‌های متنی ثبت شوند:

```text
GHESYAR_RELEASE_KEYSTORE_BASE64
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
```

## دستورات متداول

مخزن در حال حاضر فایل Gradle Wrapper (`gradlew`) ندارد؛ بنابراین دستورات زیر به نصب و در دسترس بودن Gradle در محیط اجرا نیاز دارند. برای ساخت APK/AAB باید Keystore و سه متغیر محیطی امضا در همان محیط Gradle حاضر باشند.

اجرای آزمون‌های واحد ماژول مشترک (بدون ساخت APK):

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

گردش‌کار دستی `Android Test APK` پس از اجرای آزمون‌های واحد، APK تست را با همان Keystore امضا و به‌عنوان Artifact با نام `GhestYar-Test` بارگذاری می‌کند. در PRهای ساخته‌شده از fork، CI آزمون‌های واحد را اجرا می‌کند و مراحل ساخت امضاشده را به دلیل در دسترس نبودن Secrets رد می‌کند.

> این README صرفاً ساختار و مسئولیت فایل‌های موجود در شاخه `main` را توصیف می‌کند. اگر فایل جدیدی اضافه، حذف یا جابه‌جا شود، درخت و توضیحات باید با کد واقعی به‌روزرسانی شوند.

## امنیت اطلاعات

دیتابیس محلی با SQLCipher و کلید حفاظت‌شده با Android Keystore رمزنگاری می‌شود. پشتیبان‌های Google Drive نیز با AES-256-GCM و یک رمز بازیابی مستقل رمزنگاری می‌شوند تا بازیابی روی دستگاه جدید بدون وابستگی به کلید Keystore دستگاه قبلی ممکن باشد.

معماری کلیدها، فرمت‌های رمزنگاری، خطاها، محدودیت‌ها و دستورهای تست در سند [docs/security/encryption.md](docs/security/encryption.md) مستند شده است.
