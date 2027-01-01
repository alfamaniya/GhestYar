# نمایه وضعیت مستندات و کارهای باز قسط‌یار

- **تاریخ بازبینی:** ۲۰۲۷-۰۱-۰۱
- **شاخه مبنای بررسی:** `main`
- **Commit کد بررسی‌شده پیش از این بازنگری مستندات:** `fe7df8a9d1282a311d573dcea6626d94a758df56`
- **مبنای صحت‌سنجی:** README، Workflowهای سه‌گانه، Gradle و نسخه برنامه، SQLDelight و Migrationها، Repositoryهای مالی، BackupData، آزمون‌های مالی و نتایج جاری GitHub Actions.
- **نقش این سند:** نمایه وضعیت فعلی و مرجع اولویت کارهای باز؛ گزارش‌های قدیمی فقط در آرشیو نگهداری می‌شوند.

## ۱. وضعیت فعلی تأییدشده

| حوزه | وضعیت مبتنی بر شواهد |
|---|---|
| Android | برنامه Android با Kotlin و Compose Multiplatform؛ در Gradle فعلی فقط `androidTarget()` فعال است |
| Gradle | Gradle Wrapper در مخزن موجود است؛ نسخه نصب‌شده در CI برابر 8.14.3 است |
| نسخه برنامه | `versionName=0.1.0` و `versionCode=2` |
| دیتابیس | SQLDelight تا نسخه ۸؛ SQLCipher در Android؛ کلید با Android Keystore محافظت می‌شود |
| دفتر مالی | Payment، Allocation، Refund، Reversal و Charge، Viewهای مانده، Triggerهای کنترل و Repositoryهای مالی پیاده‌سازی شده‌اند |
| UI مالی | صفحه دفتر مالی و اتصال بخشی از Dashboard، همه اقساط، مدیریت اقساط و وضعیت تسویه تقویم به Ledger پیاده‌سازی شده است |
| Backup | خروجی JSON نسخه ۵ شامل Plan، Installment و داده‌های هسته مالی؛ Import نسخه‌های ۱ تا ۵ |
| امنیت بکاپ | JSON در Google Drive بدون رمزنگاری مستقل برنامه ذخیره می‌شود؛ این تصمیم محصول حفظ شده است |
| Signing | Guard همه Taskهای `assemble*` و `bundle*` را به Keystore رسمی محدود می‌کند؛ SHA-1 مورد انتظار `15814ffd344e272549c4c31830fbc6aa5e6c2ebf` است |
| Sync | جداول پایه وجود دارند، اما همگام‌سازی واقعی چنددستگاهی، ACK و حل تعارض پیاده‌سازی نشده‌اند |

## ۲. شواهد جاری CI و انتشار

| اجرا | نتیجه | آنچه واقعاً اثبات می‌کند |
|---|---|---|
| [CI روی PR شماره ۸](https://github.com/alfamaniya/GhestYar/actions/runs/53156417004) | موفق | Shared Unit و هر دو Android Unit برای تغییر مسیر Artifactهای Release موفق شدند؛ این اجرا روی Commit شاخه PR و پیش از ادغام بود |
| [CI پس از Push به main](https://github.com/alfamaniya/GhestYar/actions/runs/53156884874) | `skipped` | Commit پیام `[run ci]` نداشت؛ شرط Workflow اجرای Push را رد کرده است. این نتیجه شکست آزمون نیست |
| [Android Test APK](https://github.com/alfamaniya/GhestYar/actions/runs/53157050491) | موفق | Keystore رسمی آماده شد؛ Shared Unit اجرا شد؛ Staging Debug APK ساخته، بررسی و به‌عنوان Artifact بارگذاری شد |
| [Android Signed Draft Release](https://github.com/alfamaniya/GhestYar/actions/runs/53157069981) | موفق | Shared Unit موفق شد؛ Production Release APK و AAB ساخته و از نظر هویت، گواهی و امضا بررسی شدند؛ Draft Release و فایل SHA256SUMS ایجاد شدند |

### وضعیت Draft Release

- اجرای موفق: `53157069981` روی Commit `fe7df8a9d1282a311d573dcea6626d94a758df56`.
- Tag تنظیم‌شده در Draft: `v0.1.0`.
- [Draft جدید با Artifactهای APK/AAB و SHA256SUMS](https://github.com/alfamaniya/GhestYar/releases/tag/untagged-91d697c2bf08651116ad).
- Draft عمومی/منتشرشده نیست؛ فایل‌ها فقط در همان Draft قرار دارند.
- یک Draft قدیمی دیگر با Tag نمایشی `v0.1.0` از ۲۸ دسامبر ۲۰۲۶ نیز باقی است. پیش از انتشار عمومی باید Draft نهایی انتخاب و از ایجاد/انتشار نسخه تکراری جلوگیری شود.
- Workflow انتشار فقط `:shared:testDebugUnitTest` را اجرا می‌کند؛ Android Unit هر دو Flavor در CI مربوط به Pull Request اجرا شده‌اند، نه در همان Workflow انتشار.
- موفقیت ساخت Release، آزمون SQLCipher روی دستگاه واقعی، بازبینی دستی UI یا آمادگی انتشار عمومی را ثابت نمی‌کند.

### تفسیر Triggerهای CI

- `.github/workflows/ci.yml` تغییرات صرفاً مستنداتی را با `paths-ignore` از Trigger خودکار خارج می‌کند.
- روی Push به `main` و `develop`، شرط Job بررسی وجود `[run ci]` در پیام Commit است.
- Pull Requestهای دارای تغییر کد به‌طور خودکار Shared Unit و Android Unit هر دو Flavor را اجرا می‌کنند.
- ساخت APK امضاشده در CI فقط پس از موفقیت آزمون‌ها و روی Pushهای مورداعتماد به `main` یا `develop` انجام می‌شود؛ در Pull Request اجرا نمی‌شود.
- اجرای دستی CI برای بررسی یک شاخه مستنداتی نیز امکان‌پذیر است؛ در این حالت Job آزمون اجرا می‌شود، اما Job ساخت APK امضاشده به دلیل شرط شاخه/رویداد اجرا نمی‌شود.

## ۳. وضعیت آزمون‌های مرجع

- `FinancialLedgerDatabaseTest.kt`: اکنون **۲۸** تابع دارای `@Test` دارد.
- `BackupDataTest.kt`: اکنون **۵** تابع دارای `@Test` دارد.
- CI شماره ۳۳۴، در زمان خود، Shared Unit، هر دو Android Unit و ساخت/بررسی APKهای Staging و Production Debug را موفق اجرا کرده است.
- CI مربوط به PR شماره ۸ نیز Shared و هر دو Android Unit را موفق اجرا کرده است.
- آزمون Instrumented مهاجرت SQLCipher نسخه ۶ به ۸ در `composeApp/src/androidInstrumentedTest` نگهداری می‌شود؛ اجرای موفق آن روی دستگاه Android واقعی هنوز ثبت نشده است.
- آزمون UI دستی، آزمون رقابت چند writer و Sync چنددستگاهی تأیید نشده‌اند.

## ۴. کارهای باقیمانده به ترتیب اولویت

### P0 — ایمنی داده و مهاجرت
1. اجرای `connectedStagingDebugAndroidTest` روی دستگاه Android واقعی؛ حفظ داده، Migration SQLCipher، Triggerها و Foreign Keyها باید تأیید شوند.
2. اجرای Restore نسخه ۵ روی دیتابیس SQLCipher واقعی و بررسی Rollback و بازیابی داده قبلی در صورت شکست.
3. بررسی مسیر واقعی ارتقای نصب قدیمی و بکاپ Google Drive روی دستگاه، جدا از آزمون‌های JVM/Android Unit.

### P1 — صحت و تکمیل تجربه مالی
1. تکمیل UI اصلاح/جابجایی تخصیص و تاریخچه تفصیلی Payment/Allocation/Reversal.
2. تعیین تکلیف LegacyInstallmentPaymentState با نمایش، تأیید یا رد صریح؛ بدون ساخت Payment یا تاریخ پرداخت جعلی.
3. افزودن آزمون رقابت چند writer، retry و idempotency برای Payment، Allocation، Refund و Charge.
4. بازبینی دستی جریان‌های مالی روی دستگاه و اندازه‌های مختلف صفحه.
5. تکمیل نگاشت فیلدهای کاربرمحور وام/برنامه به فرم‌ها، نگاشت مبلغ پیش‌فرض به مدل و مسیر ساخت قسط، و آزمون ذخیره/خواندن مجدد آن‌ها طبق [راهنمای تطبیق مدل وام، اقساط و UI](design/loan-data-ui-implementation-guide.md).

### P2 — تقویم و تجربه محصول
1. تکمیل صفحه مستقل جزئیات روز، انتخاب ماه/سال و نشانگرهای پیشرفته تقویم.
2. اتصال همه نمایش‌های مالی و مسیرهای Reminder به منبع حقیقت Ledger؛ تغییر مستقیم `isPaid` نباید به‌عنوان ثبت پرداخت استفاده شود.
3. تکمیل UI و بازبینی RTL، دسترس‌پذیری و متن‌های طولانی.

### P3 — همگام‌سازی و انتشار
1. پیاده‌سازی Sync واقعی شامل Outbox، Tombstone، شناسه دستگاه، ACK و حل تعارض.
2. پیش از انتشار عمومی `v0.1.0`، Draftهای تکراری را تعیین تکلیف و فقط یک Draft نهایی را پس از بررسی Artifactها منتشر کنید. انتشار عمومی هنوز انجام نشده است.

## ۵. فهرست اسناد فعال

| سند | محدوده و مرجعیت |
|---|---|
| [README](../README.md) | معرفی، معماری، امنیت خلاصه‌شده، Build، CI و Release |
| [طراحی دیتابیس](design/database-schema-design.md) | مرجع معماری داده، DDL، Migration و قواعد Ledger |
| [راهنمای تطبیق مدل وام، اقساط و UI](design/loan-data-ui-implementation-guide.md) | مدل ساده محصول، نگاشت به SQLDelight/Ledger، فرم‌ها، وضعیت پرداخت، مراحل اجرایی و معیارهای پذیرش |
| [ممیزی ماژولار بودن دیتابیس](design/database-modularity-audit.md) | ارزیابی تفکیک SQLDelight، Gradle، Repositoryها، Triggerها و پیشنهاد مسیر بهبود؛ بدون تغییر Schema |
| [وضعیت دفتر مالی](finance/financial-ledger-current-state.md) | وضعیت جاری UI، Repository، عملیات مالی و کارهای باز |
| [سناریوهای مالی](testing/database-financial-scenarios.md) | Fixture، قواعد مثبت/منفی، آزمون‌های واقعی و شواهد اجرای آن‌ها |
| [امنیت و Backup/Restore](security/encryption.md) | SQLCipher، Android Keystore، Google Drive و Signing |
| [بازطراحی تقویم](design/calendar-redesign-spec.md) | نیازمندی‌های تقویم؛ طرح کامل هنوز پیاده نشده است |
| [نقشه راه UI اقساط](design/installments-roadmap.md) | محدوده سه مرحله UI اقساط |
| [کارت کلی اقساط](design/installment-overview-card-spec.md) | رفتار و معیار پذیرش کارت کلی |
| [صفحه مدیریت اقساط](design/installment-management-screen-spec.md) | رفتار صفحه و معیارهای بازبینی |
| [کارت جزئیات اقساط](design/installment-details-card-spec.md) | ویرایش فیلدهای قسط و مرزهای دفتر مالی |

## ۶. آرشیو و سیاست نگهداری

گزارش‌های ممیزی قدیمی و گزارش‌های تک‌مرحله‌ای CI/پیاده‌سازی از مسیر فعال خارج شده‌اند و در [آرشیو](archive/README.md) نگهداری می‌شوند. آن‌ها تاریخچه و شواهد زمان خود هستند و منبع وضعیت فعلی محسوب نمی‌شوند. برای تصمیم‌گیری جاری، ابتدا همین نمایه و سپس سند فعال همان حوزه را بخوانید.

پس از هر تغییر مهم در نسخه دیتابیس، BackupData، رفتار مالی، Workflow یا Release، این نمایه و سند حوزه مربوط باید با شواهد جدید به‌روزرسانی شوند.
