# قسط‌یار (GhestYar)

قسط‌یار برنامه‌ای برای مدیریت برنامه اقساط و جریان‌های مالی مرتبط با آن است. رابط کاربری با Kotlin و Compose Multiplatform توسعه داده شده؛ در تنظیمات Gradle فعلی فقط هدف Android فعال است و خروجی iOS، Desktop یا Web پیکربندی نشده است.

برای دیدن وضعیت تأییدشده قابلیت‌ها، نتایج CI، کارهای باقی‌مانده و فهرست اسناد فعال، [نمایه وضعیت مستندات](docs/documentation-status.md) را ببینید.

## معماری و داده

- **composeApp:** برنامه Android، رابط Compose، اعلان‌ها و اتصال/پشتیبان‌گیری Google Drive.
- **shared:** مدل‌های دامنه، Repositoryها، منطق اقساط و دفتر مالی، SQLDelight و Migrationها.
- **دیتابیس محلی:** در Android با SQLCipher رمزنگاری می‌شود؛ کلید دیتابیس با Android Keystore محافظت می‌شود.
- **تقویم اقساط:** وضعیت تسویه در نشانگرهای روز و فهرست ماه از مانده Repository مالی خوانده می‌شود؛ `Installment.isPaid` منبع وضعیت تقویم نیست. انتخاب روزهای دارای قسط به صفحه مستقل جزئیات همان روز می‌رود، ماه/سال با دو فهرست پیمایشی قابل انتخاب است و تاریخ انتخابی هنگام بازگشت حفظ می‌شود.
- **دفتر مالی:** Payment، Allocation، Refund، Reversal و Charge رویدادهای مستقل‌اند. مانده و وضعیت تسویه از Ledger محاسبه می‌شود؛ مقدار قدیمی `isPaid` نباید منبع حقیقت پرداخت یا مبنای ساخت Payment جعلی باشد. نشانگرهای پرداخت‌شده قدیمی که هنگام مهاجرت حفظ شده‌اند، فقط با انتخاب پرداخت تأییدشده و از قبل تخصیص‌یافته به همان قسط و پس از صفرشدن مانده دفتر مالی قابل تطبیق‌اند؛ در غیر این صورت کاربر می‌تواند آن نشانگر را صریحاً رد کند. این فرایند هیچ Payment، تاریخ یا Allocation جدیدی نمی‌سازد. ثبت پرداخت از صفحه جزئیات قسط با `recordPaymentForInstallment`، Payment و Allocation همان قسط را در یک تراکنش ثبت می‌کند. تاریخ‌های اختیاری Payment و Refund در همه مسیرهای ثبت Repository اعتبارسنجی می‌شوند؛ تاریخ خالی `NULL` می‌ماند و تاریخ معتبر با ارقام فارسی/عربی یا جداکننده خط تیره به قالب استاندارد شمسی نرمال می‌شود. تاریخچه مالی هر قسط نیز Payment/Allocation، بازپرداخت، اصلاح/انتقال تخصیص، هزینه و ابطال را از رویدادهای دفتر مالی نمایش می‌دهد؛ اصلاح و انتقال تخصیص به‌صورت append-only و اتمیک ثبت می‌شوند. عملیات ثبت Payment، Allocation، Refund/Reversal و Charge در Repository نسبت به تکرار دقیق همان شناسه و payload ایمن‌اند؛ Payment علاوه بر شناسه، کلید اختیاری `idempotencyScope`/`idempotencyKey` نیز می‌پذیرد و استفاده مجدد از شناسه با محتوای متفاوت رد می‌شود. Triggerهای SQLite آخرین لایه کنترل مجموع مانده در برابر نویسندگان هم‌زمان‌اند. این رفتارها retry مجدد درخواست را پس از نتیجه نامشخص ایمن می‌کند، اما Retry خودکار خطاهای گذرای قفل SQLite در این نسخه پیاده‌سازی نشده است. مسیر ثبت دریافت وجه عمومی و تخصیص چندمقصدی دفتر مالی نیز حفظ شده است.
- **مدل ساده محصول:** وام، قسط و پرداخت به‌ترتیب با InstallmentPlan، Installment و Payment نمایش داده می‌شوند؛ اتصال پرداخت به قسط از PaymentAllocation عبور می‌کند. `InstallmentPlan.installmentCount` فقط تعداد برنامه‌ریزی‌شده است و تعداد واقعی از ردیف‌های Installment محاسبه می‌شود؛ تغییر مقدار برنامه‌ریزی‌شده هیچ قسطی نمی‌سازد یا حذف نمی‌کند. مبلغ اقساط اولیه و `defaultAmountMinor` نیز دو ورودی مستقل‌اند؛ مقدار پیش‌فرض Plan هنگام افزودن اقساط جدید پیشنهاد می‌شود و مبلغ اقساط موجود را تغییر نمی‌دهد. جزئیات در [راهنمای تطبیق مدل وام، اقساط و UI](docs/design/loan-data-ui-implementation-guide.md) آمده است.
- **پشتیبان Google Drive:** فایل `ghestyar-backup.json` در `appDataFolder` ذخیره می‌شود. خروجی فعلی JSON نسخه ۵ است و خود فایل بکاپ رمزنگاری مستقل برنامه ندارد. محدودیت‌ها و سازگاری نسخه‌ها در [سند امنیت](docs/security/encryption.md) تشریح شده‌اند.

## اسناد مرجع

- [نمایه وضعیت و اولویت کارهای باز](docs/documentation-status.md)
- [معماری و طرح دیتابیس](docs/design/database-schema-design.md)
- [راهنمای تطبیق مدل وام، اقساط و UI](docs/design/loan-data-ui-implementation-guide.md)
- [گزارش تعیین تکلیف تعداد برنامه‌ریزی‌شده اقساط](docs/design/installment-count-semantics-implementation.md)
- [گزارش ذخیره مبلغ پیش‌فرض هنگام ایجاد برنامه](docs/design/plan-default-amount-creation-implementation.md)
- [گزارش پیاده‌سازی ثبت پرداخت از جزئیات قسط](docs/finance/installment-linked-payment-implementation.md)
- [گزارش پیاده‌سازی تاریخچه مالی و اصلاح تخصیص هر قسط](docs/finance/installment-financial-history-implementation.md)
- [گزارش اعتبارسنجی تاریخ Payment و Refund](docs/finance/payment-refund-date-validation-implementation.md)
- [گزارش تعیین تکلیف نشانگر پرداخت قدیمی اقساط](docs/finance/legacy-installment-payment-reconciliation.md)
- [گزارش تکرارپذیری و هم‌زمانی دفتر مالی](docs/finance/financial-ledger-idempotency-concurrency.md)
- [گزارش تکمیل صفحه جزئیات روز تقویم](docs/design/calendar-day-details-implementation.md)
- [ممیزی ماژولار بودن دیتابیس](docs/design/database-modularity-audit.md)
- [وضعیت فعلی دفتر مالی](docs/finance/financial-ledger-current-state.md)
- [سناریوها و نتایج آزمون دیتابیس](docs/testing/database-financial-scenarios.md)
- [امنیت دیتابیس و Backup/Restore](docs/security/encryption.md)
- [مشخصات بازطراحی تقویم](docs/design/calendar-redesign-spec.md)
- [نقشه راه UI اقساط](docs/design/installments-roadmap.md)
- [کارت کلی اقساط](docs/design/installment-overview-card-spec.md)
- [صفحه مدیریت اقساط](docs/design/installment-management-screen-spec.md)
- [کارت جزئیات اقساط](docs/design/installment-details-card-spec.md)
- گزارش‌های تاریخی از وضعیت جاری جدا شده‌اند و در [آرشیو مستندات](docs/archive/README.md) نگهداری می‌شوند.

## مرکز راهنمای داخل برنامه

گزینه «راهنما» از منوی کشویی باز می‌شود و رابط نمایش از مدل و محتوای مقاله‌ها جداست.

- مدل مقاله و بخش‌ها در `composeApp/src/commonMain/kotlin/com/alfamaniya/ghestyar/feature/help/data/HelpArticle.kt` قرار دارد.
- ثبت مقاله‌ها و جست‌وجوی فارسی در `HelpCatalog.kt` انجام می‌شود.
- محتوای هر حوزه در `feature/help/data/articles/` نگهداری می‌شود.
- شناسه مقاله و بخش‌های منتشرشده باید پایدار بمانند؛ تغییر آن‌ها می‌تواند پیوندهای داخلی و ارجاع‌ها را بشکند.

## هویت بصری و راه‌های ارتباطی

- رنگ اصلی برند و تم پیش‌فرض: بنفش `#7952B3`.
- نام نمایشی Staging: «قسط‌یار (تست)»؛ نام نمایشی Production: «قسط‌یار».
- لینک‌های رسمی: [تلگرام](https://t.me/GhestYarApp)، [ایتا](https://eitaa.com/GhestYarApp)، [بله](https://ble.ir/GhestYarApp).

## هویت نصب و امضای Android

هر دو Flavor شناسه نصب یکسان دارند؛ بنابراین نسخه Staging و Production هم‌زمان نصب نمی‌شوند و نصب یکی، دیگری را جایگزین می‌کند.

| ویژگی | Staging | Production |
|---|---|---|
| نام نمایشی | قسط‌یار (تست) | قسط‌یار |
| Application ID | `com.alfamaniya.ghestyar` | `com.alfamaniya.ghestyar` |
| کلید امضا | Keystore رسمی پروژه | همان Keystore |

تمام Taskهای ساخت APK/AAB از نوع `assemble*` یا `bundle*` به Keystore رسمی پروژه نیاز دارند؛ Guard امضا عمداً فعال است و کلید Debug یا Keystore جایگزین مجاز نیست. فایل محلی را در مسیر زیر قرار دهید و هرگز Commit نکنید:

```text
composeApp/ghestyar-release.keystore
```

در محیط محلی سه متغیر زیر نیز باید تنظیم شوند:

```text
GHESYAR_RELEASE_STORE_PASSWORD
GHESYAR_RELEASE_KEY_ALIAS
GHESYAR_RELEASE_KEY_PASSWORD
```

در GitHub Actions، هر چهار مقدار شامل `GHESYAR_RELEASE_KEYSTORE_BASE64` باید به‌صورت **Environment Secrets** در Environment با نام دقیق `ghestyar-release` قرار گیرند. مقادیر محرمانه را در کد، فایل مخزن یا لاگ قرار ندهید.

SHA-1 گواهی رسمی مورد انتظار:

```text
15814ffd344e272549c4c31830fbc6aa5e6c2ebf
```

## CI و انتشار

### CI

فایل `.github/workflows/ci.yml` این رفتار را دارد:

- Pull Requestهای دارای تغییر کد، آزمون‌های Shared و Android Unit هر دو Flavor را اجرا می‌کنند؛ تغییرات صرفاً مستنداتی با `paths-ignore` از اجرای خودکار مستثنا هستند.
- روی Push به `main` یا `develop`، Job بررسی فقط وقتی اجرا می‌شود که پیام Commit شامل `[run ci]` باشد.
- ساخت APKهای Debug امضاشده فقط پس از موفقیت آزمون‌ها، روی Push مورداعتماد به `main` یا `develop` انجام می‌شود؛ Job ساخت امضاشده در Pull Request اجرا نمی‌شود.
- اجرای دستی Workflow نیز در دسترس است.

### APK تست

Workflow با نام **Android Test APK** فقط دستی و از شاخه `main` اجرا می‌شود. این Workflow آزمون Shared را اجرا می‌کند، APK امضاشده Staging Debug را می‌سازد، هویت و گواهی آن را بررسی و Artifact را با مهلت نگهداری ۱۴ روز بارگذاری می‌کند. این Workflow جایگزین Android Unit یا آزمون دستگاهی SQLCipher نیست.

### Release

Workflow با نام **Android Signed Draft Release** با Tag از الگوی `v*` یا اجرای دستی فعال می‌شود. نسخه Tag باید با `ghestyar.versionName` در `gradle.properties` یکسان باشد و Commit انتشار باید در `main` قرار گرفته باشد. Workflow آزمون Shared را اجرا می‌کند، سپس فقط Flavor تولیدی را می‌سازد و APK/AAB را از نظر هویت، گواهی، چیدمان و امضا بررسی می‌کند. خروجی به‌صورت **Draft Release** همراه فایل SHA-256 آماده می‌شود؛ این مرحله آن را عمومی منتشر نمی‌کند. جزئیات آخرین اجرا در [نمایه وضعیت مستندات](docs/documentation-status.md) ثبت می‌شود.

## دستورات متداول

مخزن Gradle Wrapper دارد. در Windows از `gradlew.bat` و در Linux/macOS از `./gradlew` استفاده کنید.

اجرای آزمون‌های Shared:

```bash
./gradlew :shared:testDebugUnitTest
```

اجرای Android Unit هر دو Flavor:

```bash
./gradlew :composeApp:testStagingDebugUnitTest :composeApp:testProductionDebugUnitTest
```

اجرای آزمون Instrumented SQLCipher با دستگاه Android واقعی و ADB فعال:

```bash
./gradlew :composeApp:connectedStagingDebugAndroidTest
```

ساخت APK/AAB امضاشده Production Release:

```bash
./gradlew :composeApp:assembleProductionRelease :composeApp:bundleProductionRelease
```

مسیر خروجی‌های این دو Task:

```text
composeApp/build/outputs/apk/production/release/composeApp-production-release.apk
composeApp/build/outputs/bundle/productionRelease/composeApp-production-release.aab
```

ساخت APK/AAB بدون Keystore رسمی باید به‌واسطه Guard امضا متوقف شود. جزئیات آماده‌سازی کلید و کنترل Artifactها در [سند امنیت](docs/security/encryption.md) آمده است.
