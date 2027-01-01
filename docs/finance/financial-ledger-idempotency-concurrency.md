# تکرارپذیری و هم‌زمانی دفتر مالی

**تاریخ:** ۲۰۲۷-۰۱-۰۱  
**شاخه:** `feat/financial-ledger-idempotency-concurrency-2027-01-01`  
**مبنای تغییر:** `main` در Commit `7dc5248d4340477ddb1e6dd7ba8615aee91516f4`  
**Commit ادغام PR #26:** `593327900394bdd9dc1c2002dfe3663510a3ba3f`

## ۱. هدف

ثبت مالی ممکن است به‌دلیل قطع ارتباط، خروج برنامه یا نامشخص‌بودن نتیجه درخواست دوباره ارسال شود. ثبت دوباره نباید Payment، Allocation، Refund/Reversal یا Charge تکراری بسازد. هم‌زمان، چند اتصال دیتابیس نباید بتوانند مانده پرداخت/قسط/هزینه را منفی کنند.

## ۲. قرارداد Replay و Idempotency

در این مرحله، شناسه پایدار هر رکورد کلید replay برای همان عملیات است؛ درخواست تکراری فقط زمانی موفقِ بدون اثر محسوب می‌شود که رکورد ذخیره‌شده با درخواست تکراری مطابقت داشته باشد. استفاده مجدد از شناسه با payload متفاوت، وضعیت غیرفعال/باطل‌شده یا مجموعه معکوس‌سازی متفاوت رد می‌شود.

| عملیات | کلید تکرار | شرط موفقیت Replay |
|---|---|---|
| ثبت Payment عمومی | `Payment.id` و در صورت نیاز `idempotencyScope + idempotencyKey` | شناسه، مبلغ، ارز، تاریخ، اطلاعات روش/مرجع، زمان ثبت، وضعیت تأیید و مقادیر Idempotency همسان باشند |
| ثبت Payment از جزئیات قسط | Payment ID/Idempotency key به‌همراه Allocation ID | Payment و Allocation قبلی هر دو موجود و با payload اصلی یکسان باشند؛ نبود Allocation اتمیک مورد انتظار خطا است |
| تخصیص Payment | `PaymentAllocation.id` | پرداخت، Plan، قسط/Charge مقصد، مبلغ و زمان ایجاد همسان باشند |
| Refund از مانده آزاد | `PaymentRefund.id` | داده Refund همسان باشد و هیچ Reversal به آن Refund متصل نشده باشد |
| Refund ترکیبی | Refund ID به‌همراه مجموعه شناسه‌های Reversal | داده Refund و کل مجموعه Reversalها (شناسه، Allocation، مبلغ، دستگاه و زمان) دقیقاً همسان باشند |
| Repository مستقل Refund | Refund ID به‌همراه مجموعه Reversalها | همان کنترل‌های Refund ترکیبی اعمال می‌شود |
| Charge | `InstallmentCharge.id` | تمام فیلدهای تجاری و وضعیت ACTIVE همسان باشند |
| اصلاح/انتقال Allocation | `PaymentAllocationReversal.id`؛ در انتقال، Replacement Allocation ID نیز بررسی می‌شود | Reversal و Allocation جایگزین مورد انتظار موجود و همسان باشند |

### کلید Idempotency پرداخت

Schema فعلی Payment از قبل ستون‌های nullable `idempotencyScope` و `idempotencyKey` و Unique Partial Index روی ترکیب آن‌ها را دارد. این تغییر آن‌ها را به `NewPayment` متصل می‌کند؛ هر دو مقدار باید با هم ارائه شوند یا هر دو `null` باشند. Scope و Key غیرخالی لازم‌اند. هیچ Migration یا تغییر Schema Version لازم نشد.

## ۳. حفاظت در برابر نویسندگان هم‌زمان

کنترل‌های Repository برای اعتبارسنجی اولیه و پیام‌های خطای قابل‌فهم حفظ شده‌اند؛ Triggerهای SQLite مرجع نهایی قواعد تجمیعی‌اند. در این مرحله آزمون‌های file-backed با دو اتصال JDBC مستقل و دیتابیس WAL اضافه شده‌اند:

- دو درخواست هم‌زمان با Payment Idempotency Key یکسان: پس از replay فقط یک Payment باقی می‌ماند.
- دو Allocation که جمع آن‌ها از مانده قسط بیشتر است: مجموع تخصیص ثبت‌شده از مانده قسط فراتر نمی‌رود.
- دو Refund که جمع آن‌ها از مبلغ پرداخت بیشتر است: مجموع بازپرداخت تأییدشده از مبلغ Payment فراتر نمی‌رود.
- دو تخفیف REDUCE هم‌زمان که جمع آن‌ها از مبلغ پایه قسط بیشتر است: Trigger اجازه منفی‌شدن مانده قسط را نمی‌دهد.

آزمون‌های file-backed دو اتصال مستقل می‌سازند، Foreign Key و Busy Timeout را روی هر اتصال فعال می‌کنند و شروع عملیات را با latch هم‌زمان می‌سازند. این تست‌ها رقابت واقعی چند اتصال SQLite را در JVM بررسی می‌کنند؛ جایگزین تست چنددستگاهی یا Sync نیستند.

## ۴. محدودیت Retry

Repository اکنون Replay همان شناسه/کلید و payload را پس از مشخص‌شدن نتیجه عملیات به‌صورت no-op موفق می‌پذیرد؛ این برای حالتی مفید است که کلاینت از نتیجه Commit مطمئن نیست و همان درخواست را دوباره می‌فرستد.

**Retry خودکار و داخلی برای خطاهای گذرای SQLite مانند `SQLITE_BUSY` یا `SQLITE_BUSY_SNAPSHOT` در این مرحله پیاده‌سازی نشده است.** در رقابت هم‌زمان، یک نویسنده ممکن است موقتاً شکست بخورد؛ caller باید درخواست را با همان شناسه‌ها/کلیدها و همان payload دوباره ارسال کند. شناسه جدید برای Retry همان عملیات نسازید. تشخیص قابل‌حمل خطاهای قفل و سیاست backoff به لایه اتصال/Driver مناسب هر پلتفرم نیاز دارد و باید جداگانه طراحی و آزمون شود.

## ۵. آزمون‌ها

- `FinancialLedgerIdempotencyRepositoryTest.kt`: یازده سناریوی replay موفق و payload متعارض برای Payment و Idempotency Key، نیمه‌ارائه‌شدن کلید، Payment متصل به قسط، Allocation، Refund آزاد/ترکیبی، Charge، اصلاح/انتقال و Repository مستقل Refund.
- `FinancialLedgerConcurrencyTest.kt`: چهار سناریوی چندنویسنده با اتصالات مستقل برای Payment، Allocation، Refund و تخفیف REDUCE.
- آزمون‌های قبلی Trigger، مانده دفتر مالی، Rollback تراکنش Payment+Allocation و Refund/Reversal دست‌نخورده مانده‌اند.

## ۶. سازگاری و محدوده

- هیچ جدول، ستون، Trigger موجود، Migration یا Schema Version جدیدی برای این قابلیت اضافه نشده است؛ فقط Queryهای خواندن رکورد موجود به SQLDelight اضافه شده‌اند.
- ستون‌های Idempotency Payment و Unique Index آن از Schema v8 استفاده می‌شوند.
- Ledger همچنان append-only باقی می‌ماند؛ Replay موفق هیچ رکورد مالی جدیدی ایجاد نمی‌کند.
- Payment چندمقصدی، تخصیص چندمرحله‌ای، Refund ترکیبی و اصلاح/انتقال تخصیص حفظ شده‌اند.
- SQLCipher، Android Keystore، Backup JSON v5، Google Drive، Sync و Signing Guard تغییر نکرده‌اند.
- PR شماره ۲۶ با Commit `593327900394bdd9dc1c2002dfe3663510a3ba3f` در `main` ادغام شد.
- [CI نهایی شماره 53187765483](https://github.com/alfamaniya/GhestYar/actions/runs/53187765483) موفق شد: Shared Unit و Android Unit هر دو موفق بودند؛ Job ساخت APK امضاشده در Pull Request طبق سیاست Workflow اجرا نشد.
- [CI اولیه شماره 53187534281](https://github.com/alfamaniya/GhestYar/actions/runs/53187534281) یک assertion با انتظار مانده نادرست بعد از انتقال تخصیص را رد کرد. محاسبه تست اصلاح شد؛ منطق مالی تغییر نکرد و اجرای نهایی موفق شد.
- تست دستگاهی SQLCipher و بازبینی دستی UI همچنان مستقل هستند.
