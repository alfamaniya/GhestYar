# نمایه وضعیت مستندات و کارهای باز قسط‌یار

- **تاریخ بازبینی:** ۲۰۲۷-۰۱-۰۱
- **شاخه مبنای بررسی:** `main`
- **Commit فعلی main:** `593327900394bdd9dc1c2002dfe3663510a3ba3f` (ادغام PR #26)
- **مبنای صحت‌سنجی:** README، Workflowها، Gradle و نسخه برنامه، SQLDelight و Migrationها، Repositoryهای مالی، UI برنامه/اقساط/دفتر مالی، BackupData، آزمون‌های مالی و نتایج GitHub Actions.
- **نقش این سند:** نمایه وضعیت فعلی و مرجع اولویت کارهای باز؛ گزارش‌های قدیمی فقط در آرشیو نگهداری می‌شوند.

## ۱. وضعیت فعلی تأییدشده

| حوزه | وضعیت مبتنی بر شواهد |
|---|---|
| Android | برنامه Android با Kotlin و Compose Multiplatform؛ در Gradle فعلی فقط `androidTarget()` فعال است |
| Gradle | Gradle Wrapper در مخزن موجود است؛ نسخه نصب‌شده در CI برابر 8.14.3 است |
| نسخه برنامه | `versionName=0.1.0` و `versionCode=2` |
| دیتابیس | SQLDelight تا نسخه ۸؛ SQLCipher در Android؛ کلید با Android Keystore محافظت می‌شود |
| دفتر مالی | Payment، Allocation، Refund، Reversal و Charge، Viewهای مانده، Triggerهای کنترل و Repositoryهای مالی پیاده‌سازی شده‌اند |
| UI مالی | صفحه دفتر مالی و ثبت دریافت وجه عمومی، تخصیص، بازپرداخت و ابطال Payment حفظ شده‌اند. صفحه جزئیات هر قسط تاریخچه Payment/Allocation/Refund/Reversal/Charge و وضعیت ابطال را از Ledger نمایش می‌دهد؛ اصلاح تخصیص و انتقال اتمیک به قسط دیگر نیز در همان صفحه فراهم شده است. CI مربوط به PR #19 موفق است؛ بازبینی دستی دستگاه همچنان انجام نشده است |
| UI برنامه و اقساط | فرم ایجاد برنامه و تولید اقساط اولیه، کارت خلاصه با شمارش واقعی، ویرایش مشخصات Plan، فهرست همه اقساط و جریان افزودن قسط به برنامه موجود در صفحه جزئیات، State، UseCase و Repository پیاده‌سازی و در PR شماره ۱۵ ادغام شده‌اند |
| نگاشت Plan | `installmentCount` تعداد برنامه‌ریزی‌شده است، نه تعداد واقعی. فرم ویرایش تعداد برنامه‌ریزی‌شده و تعداد واقعی ثبت‌شده را جدا نمایش می‌دهد؛ تغییر هدف برنامه‌ریزی هیچ ردیف قسطی ایجاد/حذف نمی‌کند. این رفتار در PR #20 ادغام شده است؛ DataSource و Schema تغییری نکرده‌اند |
| مبلغ پیش‌فرض | PR #21 با Commit ادغام `0bf7d9f9118a75b5c169f56c7d5aa34850949d41` در `main` قرار دارد. فرم ایجاد مبلغ اقساط اولیه و `defaultAmountMinor` را جدا می‌گیرد؛ مقدار پیش‌فرض در Plan ذخیره و هنگام افزودن قسط جدید پیشنهاد می‌شود. CI شماره `53180497405` موفق است |
| تاریخ‌های مالی | PR #22 با Commit ادغام `5aa14dd9b8abb13a92a25cf9d86ea90fa81fa002` در `main` قرار دارد. تاریخ اختیاری Payment و Refund در تمام مسیرهای Repository اعتبارسنجی و نرمال می‌شود؛ تاریخ نامعتبر پیش از تراکنش رد می‌شود و مقدار خالی `NULL` می‌ماند. CI شماره `53184224990` موفق است |
| نشانگر پرداخت قدیمی | PR #24 با Commit `a758ff349733a3d7a670f2b71cc05be7a5004b1e` در `main` ادغام شد. وضعیت PENDING/CONFIRMED/REJECTED در جزئیات قسط نمایش داده می‌شود؛ تأیید فقط با Payment تأییدشده و از قبل تخصیص‌یافته به همان قسط و مانده صفر ممکن است. رد نشانگر هیچ رخداد مالی ایجاد یا حذف نمی‌کند. CI شماره `53185836136` موفق است |
| تکرارپذیری دفتر مالی | PR #26 با Commit `593327900394bdd9dc1c2002dfe3663510a3ba3f` در `main` ادغام شد. replay همان شناسه و payload برای Payment، Allocation، Refund/Reversal، Charge و اصلاح تخصیص بدون درج مجدد پذیرفته می‌شود؛ Payment کلید Idempotency اختیاری نیز دارد. CI شماره `53187765483` موفق است. Retry خودکار خطاهای SQLITE_BUSY هنوز پیاده نشده است |
| پرداخت متصل به قسط | `FinancialLedgerRepository.recordPaymentForInstallment`، پرداخت و تخصیص کامل آن به قسط انتخاب‌شده را در یک تراکنش ثبت می‌کند. مسیر عمومی Payment و تخصیص جداگانه/چندمقصدی حفظ شده است |
| Backup | خروجی JSON نسخه ۵ شامل Plan، Installment و داده‌های هسته مالی؛ Import نسخه‌های ۱ تا ۵ |
| امنیت بکاپ | JSON در Google Drive بدون رمزنگاری مستقل برنامه ذخیره می‌شود؛ این تصمیم محصول حفظ شده است |
| Signing | Guard همه Taskهای `assemble*` و `bundle*` را به Keystore رسمی محدود می‌کند؛ SHA-1 مورد انتظار `15814ffd344e272549c4c31830fbc6aa5e6c2ebf` است |
| Sync | جداول پایه وجود دارند، اما همگام‌سازی واقعی چنددستگاهی، ACK و حل تعارض پیاده‌سازی نشده‌اند |

## ۲. شواهد جاری CI و انتشار

| اجرا | نتیجه | آنچه واقعاً اثبات می‌کند |
|---|---|---|
| [CI روی PR شماره ۸](https://github.com/alfamaniya/GhestYar/actions/runs/53156417004) | موفق | Shared Unit و هر دو Android Unit برای تغییر مسیر Artifactهای Release موفق شدند؛ این اجرا روی Commit شاخه PR و پیش از ادغام بود |
| [CI پس از Push به main](https://github.com/alfamaniya/GhestYar/actions/runs/53156884874) | `skipped` | پیام Commit شامل `[run ci]` نبود؛ شرط Workflow اجرای Push را رد کرد. این نتیجه شکست آزمون نیست |
| [Android Test APK](https://github.com/alfamaniya/GhestYar/actions/runs/53157050491) | موفق | Keystore رسمی آماده شد؛ Shared Unit اجرا شد؛ Staging Debug APK ساخته، بررسی و به‌عنوان Artifact بارگذاری شد |
| [Android Signed Draft Release](https://github.com/alfamaniya/GhestYar/actions/runs/53157069981) | موفق | Shared Unit موفق شد؛ Production Release APK و AAB ساخته و از نظر هویت، گواهی و امضا بررسی شدند؛ Draft Release و فایل SHA-256 ایجاد شدند |
| [CI روی PR شماره ۱۳](https://github.com/alfamaniya/GhestYar/actions/runs/53170833188) | موفق | Shared Unit و Android Unit هر دو Flavor روی Commit سرشاخه PR `1c9174b9340d573597e158de9384690690e76bf4` موفق شدند؛ PR با Commit `eccd2e93861462dbf1438f740aec08f711e6a07f` در main ادغام شد |
| [CI روی PR شماره ۱۵](https://github.com/alfamaniya/GhestYar/actions/runs/53173125957) | موفق | Shared Unit و Android Unit هر دو Flavor روی سرشاخه PR موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد |
| [CI روی PR شماره ۱۷](https://github.com/alfamaniya/GhestYar/actions/runs/53174556786) | موفق | Shared Unit و Android Unit هر دو Flavor روی Commit نهایی PR موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد |
| [CI روی PR شماره ۱۹](https://github.com/alfamaniya/GhestYar/actions/runs/53178050187) | موفق | Shared Unit و Android Unit هر دو موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد. PR #19 با Commit `1755dc474745dc0233a5f8d42b27a429a6a3a674` ادغام شد |
| [CI روی PR شماره ۲۰](https://github.com/alfamaniya/GhestYar/actions/runs/53179441965) | موفق | Shared Unit و Android Unit هر دو موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد. PR #20 با Commit `413778a58bf688a331e9049b663968ebb9724c85` ادغام شد |
| [CI روی PR شماره ۲۱](https://github.com/alfamaniya/GhestYar/actions/runs/53180497405) | موفق | Shared Unit و Android Unit موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد. PR #21 با Commit `0bf7d9f9118a75b5c169f56c7d5aa34850949d41` ادغام شد |
| [CI روی PR شماره ۲۲](https://github.com/alfamaniya/GhestYar/actions/runs/53184224990) | موفق | Shared Unit و Android Unit هر دو موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد. PR #22 با Commit `5aa14dd9b8abb13a92a25cf9d86ea90fa81fa002` در `main` ادغام شد |
| [CI اولیه PR شماره ۲۴](https://github.com/alfamaniya/GhestYar/actions/runs/53185621567) | ناموفق | Shared Unit موفق بود؛ Android Unit خطای کامپایل در پاس‌ندادن state از RowsPage به InstallmentTimelineRow را گزارش کرد. قبل از Merge رفع شد و اجرای بعدی موفق شد |
| [CI نهایی PR شماره ۲۴](https://github.com/alfamaniya/GhestYar/actions/runs/53185836136) | موفق | Shared Unit و Android Unit هر دو موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد. PR #24 با Commit `a758ff349733a3d7a670f2b71cc05be7a5004b1e` در `main` ادغام شد |
| [CI اولیه PR شماره ۲۶](https://github.com/alfamaniya/GhestYar/actions/runs/53187534281) | ناموفق | Shared Unit یک assertion جدید در آزمون انتقال تخصیص را رد کرد؛ کد مالی کامپایل شد و انتظار نادرست مانده قسط در تست تصحیح شد |
| [CI نهایی PR شماره ۲۶](https://github.com/alfamaniya/GhestYar/actions/runs/53187765483) | موفق | Shared Unit و Android Unit هر دو موفق شدند؛ Job ساخت APK امضاشده طبق سیاست PR اجرا نشد. PR #26 با Commit `593327900394bdd9dc1c2002dfe3663510a3ba3f` در `main` ادغام شد |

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
- CI مربوط به PR شماره ۱۳ نیز Shared و هر دو Android Unit را موفق اجرا کرده است؛ این اجرا پیش از ادغام PR انجام شد.
- CI مربوط به PR شماره ۱۵ نیز Shared Unit و Android Unit هر دو Flavor را موفق اجرا کرده است؛ ساخت APK امضاشده در Pull Request عمداً اجرا نشده است.
- CI مربوط به PR شماره ۱۷ نیز Shared Unit و Android Unit هر دو Flavor را موفق اجرا کرده است؛ این اجرا شامل آزمون جدید Repository پرداخت اتمیک و کامپایل UI جدید بود.
- `InstallmentPaymentRepositoryTest.kt` سناریوهای ثبت موفق Payment+Allocation، رد بیش‌پرداخت، Rollback کامل هنگام شکست درج Allocation، عدم تطابق مبلغ، اختلاف ارز و تاریخ شمسی نامعتبر را پوشش می‌دهد. CI شماره `53178050187` آزمون‌های تاریخچه رویدادهای قسط، نمایش Refund/Charge/ابطال Payment، اصلاح تخصیص، انتقال اتمیک و رد انتقال بین‌برنامه‌ای را موفق اجرا کرده است.
- PR #20، CI شماره `53179441965`، Fake Repository و آزمون‌های `UpdatePlan` را برای همه فیلدهای قابل ویرایش، پاک‌کردن مقادیر اختیاری و اعتبارسنجی تاریخ/تعداد/مبلغ با موفقیت اجرا کرد.
- PR #21، CI شماره `53180497405`، آزمون Android Unit `InstallmentPlanRepositoryTest` را برای ذخیره و بازخوانی SQLDelight مبلغ پیش‌فرض مستقل از مقادیر اقساط اولیه و حالت NULL با موفقیت اجرا کرد.
- `FinancialDateValidationRepositoryTest.kt` پنج آزمون جدید برای مسیر عمومی Payment، پرداخت متصل به قسط، بازپرداخت مانده آزاد، Refund ترکیبی و Repository مستقل Refund دارد. CI شماره `53184224990` همه آزمون‌های Shared و Android Unit را با موفقیت اجرا کرد؛ رد تاریخ نامعتبر بدون mutation، نرمال‌سازی ارقام فارسی/عربی و حفظ مقدار NULL پوشش داده شده‌اند.
- `LegacyInstallmentPaymentReconciliationRepositoryTest.kt` پنج آزمون برای تطبیق با Payment موجود، رد نشانگر، رد تأیید با مانده مثبت، رد Payment نامرتبط و جلوگیری از تعیین تکلیف مجدد اضافه کرده است؛ CI نهایی PR #24 آن‌ها را همراه Shared Unit و Android Unit با موفقیت اجرا کرد. آزمون مهاجرت موجود نیز همچنان ثابت می‌کند مهاجرت legacy بدون ساخت Payment انجام می‌شود.
- `FinancialLedgerIdempotencyRepositoryTest.kt` یازده سناریوی replay موفق و payload متعارض برای Payment، Allocation، Refund/Reversal، Charge و اصلاح تخصیص دارد. `FinancialLedgerConcurrencyTest.kt` چهار آزمون دو اتصال مستقل SQLite برای رقابت Payment key، Allocation، Refund و تخفیف REDUCE دارد؛ CI نهایی شماره `53187765483` همه آزمون‌های Shared و Android را با موفقیت اجرا کرد.
- آزمون‌های `AddInstallmentsToPlan` برای ادامه شماره‌گذاری، تولید سررسید ماهانه، مبلغ پیش‌فرض/مبلغ جایگزین، برنامه بایگانی‌شده، نبود مبلغ و سقف ۶۰۰ اضافه شده‌اند و CI آن‌ها را با موفقیت اجرا کرده است.
- آزمون تراکنش `InstallmentLocalDataSource.addInstallments` به‌صورت مستقل و بازبینی دستی UI روی دستگاه Android هنوز انجام نشده‌اند.
- بازبینی دستی UI برای مسیر پرداخت مستقیم روی دستگاه Android نیز هنوز انجام نشده است.
- آزمون‌های چندنویسنده برای Payment، Allocation، Refund و Charge از نوع REDUCE با چهار سناریوی دواتصالی SQLite در CI موفق شده‌اند؛ Sync چنددستگاهی واقعی همچنان پیاده‌سازی و تأیید نشده است.

## ۴. کارهای باقیمانده به ترتیب اولویت

### P0 — ایمنی داده و مهاجرت
1. اجرای `connectedStagingDebugAndroidTest` روی دستگاه Android واقعی؛ حفظ داده، Migration SQLCipher، Triggerها و Foreign Keyها باید تأیید شوند.
2. اجرای Restore نسخه ۵ روی دیتابیس SQLCipher واقعی و بررسی Rollback و بازیابی داده قبلی در صورت شکست.
3. بررسی مسیر واقعی ارتقای نصب قدیمی و بکاپ Google Drive روی دستگاه، جدا از آزمون‌های JVM/Android Unit.

### P1 — صحت و تکمیل تجربه مالی و اقساط

**انجام‌شده در این دوره — افزودن قسط به برنامه موجود:** PR شماره ۱۵ با Commit `ca3d9565a3d41a2d034e49e3d1c9e7bb2163c2ea` در `main` ادغام شد. CI شماره `53173125957` برای Shared و Android Unit هر دو Flavor موفق بود. سیاست اجرا: ادامه از بزرگ‌ترین شماره، سررسید ماهانه، استفاده از `defaultAmountMinor` در صورت خالی‌بودن مبلغ، سقف ۶۰۰ و عدم تغییر اقساط/سوابق مالی موجود. جزئیات در [گزارش پیاده‌سازی](design/loan-data-ui-append-installments-implementation.md) ثبت شده است.

**انجام‌شده در این دوره — ثبت پرداخت از جزئیات قسط:** PR شماره ۱۷ با Commit `1464059d7cb0e865b06c78b27df0263933b8fce7` در `main` ادغام شد. CI شماره `53174556786` برای Shared Unit و Android Unit هر دو Flavor موفق بود. Payment و Allocation قسط انتخاب‌شده در یک تراکنش ثبت می‌شوند؛ پرداخت می‌تواند جزئی باشد و چند Payment برای یک قسط مجاز است. مسیر عمومی دفتر مالی و تخصیص چندمقصدی حفظ شده‌اند. جزئیات در [گزارش ثبت پرداخت از جزئیات قسط](finance/installment-linked-payment-implementation.md) آمده است.

1. **تکمیل‌شده — معنای تعداد اقساط:** PR #20 با Commit `413778a58bf688a331e9049b663968ebb9724c85` ادغام شد. UI تعداد برنامه‌ریزی‌شده و تعداد واقعی را جدا نشان می‌دهد و آزمون‌های UpdatePlan برای فیلدهای قابل ویرایش و اعتبارسنجی کامل شدند. CI شماره `53179441965` برای Shared و Android Unit موفق بود.
2. **تکمیل‌شده — مبلغ پیش‌فرض هنگام ایجاد:** PR #21 با Commit `0bf7d9f9118a75b5c169f56c7d5aa34850949d41` ادغام شد. فرم ایجاد، مبلغ اقساط اولیه و مبلغ پیش‌فرض اقساط بعدی را جدا می‌گیرد؛ مقدار دوم در Plan ذخیره و هنگام افزودن قسط پیشنهاد می‌شود. CI شماره `53180497405` برای Shared و Android Unit موفق بود.
3. **تکمیل‌شده — اعتبارسنجی تاریخ Payment و Refund:** PR #22 با Commit `5aa14dd9b8abb13a92a25cf9d86ea90fa81fa002` ادغام شد. CI شماره `53184224990` Shared Unit و Android Unit هر دو Flavor را موفق اجرا کرد. تاریخ نامعتبر پیش از تراکنش رد و ورودی معتبر نرمال می‌شود؛ تاریخ خالی همچنان NULL باقی می‌ماند.
4. **تکمیل‌شده — تعیین تکلیف LegacyInstallmentPaymentState:** PR #24 با Commit `a758ff349733a3d7a670f2b71cc05be7a5004b1e` ادغام شد. CI نهایی شماره `53185836136` Shared Unit و Android Unit را موفق اجرا کرد؛ پنج آزمون Repository رفتار تطبیق/رد و ممنوعیت ساخت داده مالی جعلی را پوشش می‌دهند. بازبینی دستی UI روی دستگاه همچنان باقی است.
5. **تکمیل‌شده — تکرارپذیری و هم‌زمانی دفتر مالی:** PR #26 با Commit `593327900394bdd9dc1c2002dfe3663510a3ba3f` ادغام شد. CI شماره `53187765483` Shared و Android Unit را موفق اجرا کرد؛ یازده آزمون Repository و چهار آزمون دو‌اتصالی SQLite موفق شدند. Retry خودکار خطای گذرای قفل SQLite خارج از محدوده این مرحله است و همچنان به‌عنوان محدودیت ثبت شده است.
6. بازبینی دستی جریان‌های مالی و اقساط روی دستگاه و اندازه‌های مختلف صفحه؛ آزمون Instrumented SQLCipher و Restore واقعی نیز مستقل باقی می‌مانند.

### P2 — تقویم و تجربه محصول
1. **در انتظار CI PR جاری — جزئیات روز و انتخاب ماه/سال:** مسیر مستقل روز، حفظ تاریخ انتخابی در بازگشت، خلاصه تاشوی چند قسط، دو فهرست پیمایشی ماه/سال و نشانگرهای مجزای قسط فعال/بایگانی‌شده پیاده شده‌اند. تقویم و جزئیات روز مانده را مستقیم از Ledger می‌خوانند؛ `isPaid` در UI تقویم مصرف نمی‌شود.
2. اتصال همه مسیرهای Reminder به منبع حقیقت Ledger، صفحه جزئیات Reminder و فیلترهای پیشرفته تقویم.
3. تکمیل UI و بازبینی RTL، دسترس‌پذیری و متن‌های طولانی روی دستگاه واقعی.

### P3 — همگام‌سازی و انتشار
1. پیاده‌سازی Sync واقعی شامل Outbox، Tombstone، شناسه دستگاه، ACK و حل تعارض.
2. پیش از انتشار عمومی `v0.1.0`، Draftهای تکراری را تعیین تکلیف و فقط یک Draft نهایی را پس از بررسی Artifactها منتشر کنید. انتشار عمومی هنوز انجام نشده است.

## ۵. فهرست اسناد فعال

| سند | محدوده و مرجعیت |
|---|---|
| [README](../README.md) | معرفی، معماری، امنیت خلاصه‌شده، Build، CI و Release |
| [طراحی دیتابیس](design/database-schema-design.md) | مرجع معماری داده، DDL، Migration و قواعد Ledger |
| [راهنمای تطبیق مدل وام، اقساط و UI](design/loan-data-ui-implementation-guide.md) | مدل ساده محصول، وضعیت UI/Repository/SQLDelight، شکاف‌ها، نقشه اجرا و معیارهای پذیرش |
| [گزارش تعیین تکلیف تعداد برنامه‌ریزی‌شده اقساط](design/installment-count-semantics-implementation.md) | معنای `installmentCount`، نمایش جداگانه تعداد واقعی، آزمون‌های UpdatePlan و محدودیت‌های QA |
| [گزارش ذخیره مبلغ پیش‌فرض هنگام ایجاد برنامه](design/plan-default-amount-creation-implementation.md) | تفکیک مبلغ اقساط اولیه و مبلغ پیش‌فرض آینده، نگاشت Plan و آزمون SQLDelight |
| [گزارش پیاده‌سازی افزودن قسط به برنامه موجود](design/loan-data-ui-append-installments-implementation.md) | تصمیم‌ها، رفتار اجراشده، شواهد CI و محدودیت آزمون‌های باقی‌مانده نخستین مورد P1 |
| [گزارش ثبت پرداخت از جزئیات قسط](finance/installment-linked-payment-implementation.md) | رفتار UI، مرز تراکنش Payment/Allocation، اعتبارسنجی و شواهد CI برای پرداخت اتمیک قسط |
| [گزارش تاریخچه مالی اختصاصی هر قسط](finance/installment-financial-history-implementation.md) | Query تاریخچه، نمایش رویدادهای Ledger، اصلاح و انتقال اتمیک تخصیص، آزمون‌ها و محدودیت‌های QA |
| [گزارش اعتبارسنجی تاریخ Payment و Refund](finance/payment-refund-date-validation-implementation.md) | قرارداد تاریخ اختیاری، مسیرهای Repository، نرمال‌سازی، رد ورودی نامعتبر و آزمون‌ها |
| [گزارش تعیین تکلیف نشانگر پرداخت قدیمی](finance/legacy-installment-payment-reconciliation.md) | تطبیق صریح با Payment موجود، رد نشانگر قدیمی، مرزهای Repository و آزمون‌های عدم ساخت Payment جعلی |
| [گزارش تکرارپذیری و هم‌زمانی دفتر مالی](finance/financial-ledger-idempotency-concurrency.md) | قرارداد Replay، کلید Idempotency Payment، تست چنداتصالی SQLite و محدودیت Retry خودکار قفل |
| [ممیزی ماژولار بودن دیتابیس](design/database-modularity-audit.md) | ارزیابی تفکیک SQLDelight، Gradle، Repositoryها، Triggerها و پیشنهاد مسیر بهبود؛ بدون تغییر Schema |
| [وضعیت دفتر مالی](finance/financial-ledger-current-state.md) | وضعیت جاری UI، Repository، عملیات مالی و کارهای باز |
| [سناریوها و نتایج آزمون دیتابیس](testing/database-financial-scenarios.md) | Fixture، قواعد مثبت/منفی، آزمون‌های واقعی و شواهد اجرای آن‌ها |
| [امنیت و Backup/Restore](security/encryption.md) | SQLCipher، Android Keystore، Google Drive و Signing |
| [بازطراحی تقویم](design/calendar-redesign-spec.md) | نیازمندی‌ها و وضعیت اجرای صفحه جزئیات روز، انتخاب ماه/سال و نشانگرهای Ledger؛ برخی بخش‌های Reminder/فیلتر هنوز باز هستند |
| [نقشه راه UI اقساط](design/installments-roadmap.md) | محدوده سه مرحله UI اقساط |
| [کارت کلی اقساط](design/installment-overview-card-spec.md) | رفتار و معیار پذیرش کارت کلی |
| [صفحه مدیریت اقساط](design/installment-management-screen-spec.md) | رفتار صفحه و معیارهای بازبینی |
| [کارت جزئیات اقساط](design/installment-details-card-spec.md) | ویرایش فیلدهای قسط و مرزهای دفتر مالی |

## ۶. آرشیو و سیاست نگهداری

گزارش‌های ممیزی قدیمی و گزارش‌های تک‌مرحله‌ای CI/پیاده‌سازی از مسیر فعال خارج شده‌اند و در [آرشیو](archive/README.md) نگهداری می‌شوند. آن‌ها تاریخچه و شواهد زمان خود هستند و منبع وضعیت فعلی محسوب نمی‌شوند. برای تصمیم‌گیری جاری، ابتدا همین نمایه و سپس سند فعال همان حوزه را بخوانید.

پس از هر تغییر مهم در نسخه دیتابیس، BackupData، رفتار مالی، Workflow یا Release، این نمایه و سند حوزه مربوط باید با شواهد جدید به‌روزرسانی شوند.
