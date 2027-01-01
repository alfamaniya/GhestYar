# نمایه وضعیت مستندات و کارهای باز قسط‌یار

- **تاریخ بازبینی:** ۲۰۲۷-۰۱-۰۱
- **شاخه مبنای بررسی:** `main` به‌علاوه تغییرات پیاده‌سازی شاخه `feature/add-installments-to-existing-plan-2027-01-01`
- **Commit کد بررسی‌شده:** `54b3ec1f88e9f92a30b223acf9a0c84e1df59f5f` (سرشاخه کد پیش از تغییرات مستندات)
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
| UI مالی | صفحه دفتر مالی، ثبت دریافت وجه عمومی، نمایش روش/شماره پیگیری، تخصیص به قسط/هزینه، بازپرداخت و ابطال Payment وجود دارند؛ تاریخچه تفصیلی هر قسط و اصلاح کامل Allocation در UI هنوز کامل نیست |
| UI برنامه و اقساط | فرم ایجاد برنامه و تولید اقساط اولیه، کارت خلاصه با شمارش واقعی، ویرایش مشخصات Plan و فهرست همه اقساط وجود دارند. جریان افزودن قسط به برنامه موجود در شاخه پیاده‌سازی به UI، State، UseCase و Repository متصل شده؛ CI و بازبینی دستگاه هنوز در انتظارند |
| نگاشت Plan | فیلدهای قابل ویرایش Plan در مدل، DataSource و Query به‌روزرسانی می‌شوند؛ تغییر `installmentCount` فقط مشخصات برنامه‌ریزی Plan را تغییر می‌دهد و ردیف‌های واقعی را نمی‌سازد/حذف نمی‌کند. افزودن قسط جدید نیز این فیلد را تغییر نمی‌دهد |
| مبلغ پیش‌فرض | `defaultAmountMinor` در Plan و فرم ویرایش وجود دارد؛ فرم ایجاد مبلغ را در ردیف‌های اقساط اولیه می‌نویسد، نه در `defaultAmountMinor`. جریان افزودن قسط جدید از مقدار پیش‌فرض استفاده می‌کند، مگر آنکه مبلغ دیگری در فرم وارد شود |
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
| [CI روی PR شماره ۱۳](https://github.com/alfamaniya/GhestYar/actions/runs/53170833188) | موفق | Shared Unit و Android Unit هر دو Flavor روی Commit سرشاخه PR `1c9174b9340d573597e158de9384690690e76bf4` موفق شدند؛ PR سپس با Commit ادغام `eccd2e93861462dbf1438f740aec08f711e6a07f` در main ادغام شد |
| پیاده‌سازی افزودن قسط به برنامه موجود | در انتظار PR/CI | آزمون‌های دامنه برای ادامه شماره‌گذاری، سررسید ماهانه، مبلغ پیش‌فرض/جایگزین، برنامه بایگانی‌شده و سقف ۶۰۰ اضافه شده‌اند؛ نتیجه کامپایل و اجرای CI هنوز ثبت نشده است |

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
- آزمون Instrumented مهاجرت SQLCipher نسخه ۶ به ۸ در `composeApp/src/androidInstrumentedTest` نگهداری می‌شود؛ اجرای موفق آن روی دستگاه Android واقعی هنوز ثبت نشده است.
- در `InstallmentUseCasesTest`، Fake Repository در `updatePlan` هنوز فقط عنوان و بانک را کپی می‌کند؛ بنابراین آزمون‌های موجود، ذخیره/بازخوانی کامل فیلدهای تازه قابل ویرایش Plan را اثبات نمی‌کنند.
- آزمون‌های جدید `AddInstallmentsToPlan` در `InstallmentUseCasesTest` اضافه شده‌اند؛ تا زمان تکمیل CI، نتیجه آن‌ها موفق اعلام نمی‌شود.
- آزمون UI دستی، آزمون رقابت چند writer و Sync چنددستگاهی تأیید نشده‌اند.

## ۴. کارهای باقیمانده به ترتیب اولویت

### P0 — ایمنی داده و مهاجرت
1. اجرای `connectedStagingDebugAndroidTest` روی دستگاه Android واقعی؛ حفظ داده، Migration SQLCipher، Triggerها و Foreign Keyها باید تأیید شوند.
2. اجرای Restore نسخه ۵ روی دیتابیس SQLCipher واقعی و بررسی Rollback و بازیابی داده قبلی در صورت شکست.
3. بررسی مسیر واقعی ارتقای نصب قدیمی و بکاپ Google Drive روی دستگاه، جدا از آزمون‌های JVM/Android Unit.

### P1 — صحت و تکمیل تجربه مالی و اقساط
1. **افزودن قسط به برنامه موجود:** مسیر UI، State، UseCase و Repository در شاخه `feature/add-installments-to-existing-plan-2027-01-01` پیاده‌سازی شده است؛ نتیجه CI و بازبینی دستگاه برای تأیید نهایی باقی است. سیاست فعلی: ادامه از بزرگ‌ترین شماره، سررسید ماهانه، استفاده از `defaultAmountMinor` در صورت خالی‌بودن مبلغ، سقف ۶۰۰ و عدم تغییر اقساط/سوابق مالی موجود.
2. یکپارچه‌کردن مسیر «ثبت پرداخت این قسط» با Payment و Allocation مقصد، بدون از دست دادن مسیر ثبت دریافت وجه عمومی و پرداخت تخصیص‌نیافته.
3. افزودن تاریخچه تفصیلی Payment/Allocation/Refund/Reversal برای هر قسط و UI اصلاح/معکوس‌سازی تخصیص.
4. رفع ناسازگاری معنایی `installmentCount`: تغییر آن نباید بدون ایجاد/حذف امن ردیف‌های واقعی به کاربر به‌عنوان تعداد واقعی معرفی شود.
5. تعیین سیاست و تکمیل نگاشت `defaultAmountMinor` در فرم ایجاد؛ مبلغ اولیه اقساط و مبلغ پیش‌فرض Plan باید روشن و جدا بمانند.
6. به‌روزرسانی Fake Repository و آزمون‌های UpdatePlan برای پوشش تمام فیلدهای ویرایش، اعتبارسنجی تاریخ/تعداد/مبلغ و ذخیره/بازخوانی واقعی.
7. enforce کردن اعتبارسنجی تاریخ Payment و Refund در Repository/UseCase، نه فقط در UI.
8. تعیین تکلیف LegacyInstallmentPaymentState با نمایش، تأیید یا رد صریح؛ بدون ساخت Payment یا تاریخ پرداخت جعلی.
9. افزودن آزمون رقابت چند writer، retry و idempotency برای Payment، Allocation، Refund و Charge.
10. بازبینی دستی جریان‌های مالی روی دستگاه و اندازه‌های مختلف صفحه.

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
| [راهنمای تطبیق مدل وام، اقساط و UI](design/loan-data-ui-implementation-guide.md) | مدل ساده محصول، وضعیت UI/Repository/SQLDelight، شکاف‌ها، نقشه اجرا و معیارهای پذیرش |
| [گزارش پیاده‌سازی افزودن قسط به برنامه موجود](design/loan-data-ui-append-installments-implementation.md) | تصمیم‌ها، رفتار و محدوده نخستین مورد P1؛ وضعیت آزمون و محدودیت شواهد |
| [ممیزی ماژولار بودن دیتابیس](design/database-modularity-audit.md) | ارزیابی تفکیک SQLDelight، Gradle، Repositoryها، Triggerها و پیشنهاد مسیر بهبود؛ بدون تغییر Schema |
| [وضعیت دفتر مالی](finance/financial-ledger-current-state.md) | وضعیت جاری UI، Repository، عملیات مالی و کارهای باز |
| [سناریوها و نتایج آزمون دیتابیس](testing/database-financial-scenarios.md) | Fixture، قواعد مثبت/منفی، آزمون‌های واقعی و شواهد اجرای آن‌ها |
| [امنیت و Backup/Restore](security/encryption.md) | SQLCipher، Android Keystore، Google Drive و Signing |
| [بازطراحی تقویم](design/calendar-redesign-spec.md) | نیازمندی‌های تقویم؛ طرح کامل هنوز پیاده نشده است |
| [نقشه راه UI اقساط](design/installments-roadmap.md) | محدوده سه مرحله UI اقساط |
| [کارت کلی اقساط](design/installment-overview-card-spec.md) | رفتار و معیار پذیرش کارت کلی |
| [صفحه مدیریت اقساط](design/installment-management-screen-spec.md) | رفتار صفحه و معیارهای بازبینی |
| [کارت جزئیات اقساط](design/installment-details-card-spec.md) | ویرایش فیلدهای قسط و مرزهای دفتر مالی |

## ۶. آرشیو و سیاست نگهداری

گزارش‌های ممیزی قدیمی و گزارش‌های تک‌مرحله‌ای CI/پیاده‌سازی از مسیر فعال خارج شده‌اند و در [آرشیو](archive/README.md) نگهداری می‌شوند. آن‌ها تاریخچه و شواهد زمان خود هستند و منبع وضعیت فعلی محسوب نمی‌شوند. برای تصمیم‌گیری جاری، ابتدا همین نمایه و سپس سند فعال همان حوزه را بخوانید.

پس از هر تغییر مهم در نسخه دیتابیس، BackupData، رفتار مالی، Workflow یا Release، این نمایه و سند حوزه مربوط باید با شواهد جدید به‌روزرسانی شوند.
