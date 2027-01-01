# بازنگری طراحی ساختار دیتابیس قسط‌یار

- **وضعیت:** هسته مالی در SQLDelight تا نسخه ۸ مهاجرت می‌کند. کنترل مانده مقصد، کنترل تخفیف پس از تخصیص، وضعیت terminal برای VOIDED و Repository اتمیک برگشت وجه پیاده‌سازی شده‌اند. BackupData نسخه ۵ همه رکوردهای هسته را پوشش می‌دهد و جریان‌های اصلی مالی به UI متصل شده‌اند؛ تکمیل UI اصلاحی، Legacy، تقویم کامل و همگام‌سازی چنددستگاهی باقی است.
- **نسخه سند:** بازنگری ۵
- **مسیر:** docs/design/database-schema-design.md
- **مبنای بررسی:** README، Plan.sq، FinancialLedger.sq، Installerهای Trigger، Migrationهای ۵ تا ۸، آزمون‌های SQLite/Android Unit، Repository اتمیک Refund، BackupData نسخه ۵ و سند سناریوهای مالی.
- **هدف:** مدل مالی دقیق، حداقل‌سازی جدول‌های غیرضروری، جلوگیری از دوباره‌شماری بدهی و حفظ داده‌های قدیمی.

> این سند معماری هسته مالی و وضعیت واقعی پیاده‌سازی آن را توصیف می‌کند. وجود جدول و View در دیتابیس به معنی فعال‌بودن جریان پرداخت در رابط کاربری نیست؛ توسعه‌های آینده و جدول موقت مهاجرت همچنان از هسته جدا هستند.

برای ارزیابی ساختاری تفکیک فایل‌های SQLDelight، ماژول‌های Gradle، Repositoryها و Trigger Installerها، [سند ممیزی ماژولار بودن دیتابیس](database-modularity-audit.md) را نیز ببینید.

## ۱. نتیجه بازنگری

طرح قبلی ۲۰ جدول را تقریباً هم‌سطح پیشنهاد می‌کرد؛ اما برخی جدول‌ها هم‌پوشانی داشتند و بعضی روابط مالی و قیود یکپارچگی دقیق تعریف نشده بود. در این نسخه، تمرکز از «تعداد جدول» به «درستی جریان مالی» منتقل شده است.

مهم‌ترین تغییرها:

1. PaymentMethod جدول اجباری ندارد؛ کد و عنوان روش پرداخت در Payment به‌صورت snapshot ثبت می‌شوند.
2. PlanAdjustment حذف می‌شود؛ بازچینی برنامه با ScheduleRevision، تغییر تعهد با InstallmentCharge و ممیزی تغییرات عمومی با AuditLog پوشش داده می‌شوند.
3. InstallmentTransition از هسته حذف می‌شود؛ ارتباط اقساط قدیمی و جدید فقط برای ردیابی بازچینی و در مرحله آینده پیشنهاد می‌شود.
4. PaymentRefundAllocation با PaymentAllocationReversal جایگزین می‌شود تا هم برگشت واقعی پول و هم اصلاح اشتباه تخصیص را پوشش دهد.
5. Payment به یک طرح محدود نمی‌شود؛ یک تراکنش می‌تواند بین چند قسط یا هزینه در طرح‌های هم‌ارز تقسیم شود.
6. مانده تخصیص‌نیافته روی خود Payment باقی می‌ماند و در نسخه اول اعتبار عمومیِ بدون مالک طرح است؛ تا زمان تخصیص صریح، از مانده هیچ طرحی کم نمی‌شود.
7. حذف آبشاری برای داده‌های مالی ممنوع می‌شود؛ طرح دارای سابقه باید بایگانی یا بسته شود.
8. تأیید Tombstone برای چند دستگاه باید به‌ازای هر دستگاه ثبت شود.
9. isPaid قدیمی به Payment ساختگی تبدیل نمی‌شود؛ در جدول موقت سازگاری نگهداری و با تأیید کاربر تعیین تکلیف می‌شود.
10. تاریخ روز در پروژه فعلی شمسی است و سند با قالب واقعی تاریخ هماهنگ شده است.
11. فرمول مانده اصل قسط از مانده Chargeهای افزایشی مستقل شده تا هزینه دوباره‌شماری نشود.
12. idempotencyKey فقط همراه دامنه یکتا معنا دارد و قید یکتای جزئی برای آن تعریف می‌شود.
13. کلیدهای یکتای مرکب مورد نیاز Foreign Keyها صریحاً تعیین می‌شوند تا SQLite بتواند تعلق رکوردها را enforce کند.
14. Allocation علاوه بر ظرفیت Payment، نباید از مانده باز Installment یا Charge مقصد بیشتر باشد.
15. REDUCE جدید باید هم تخفیف‌های فعال و هم تخصیص‌های خالص قبلی قسط را در نظر بگیرد؛ کاهش مبلغ پایه قسط نیز نباید مانده منفی ایجاد کند.
16. وضعیت VOIDED برای Payment، PaymentRefund و InstallmentCharge نهایی است و به CONFIRMED/ACTIVE برنمی‌گردد؛ اصلاح با رکورد جدید انجام می‌شود.
17. درج PaymentRefund و Reversalهای مرتبط باید از Repository در یک transaction اتمیک انجام شود.

## ۲. اصول قطعی مدل داده

### ۲.۱. سه مفهوم مستقل

- **Installment:** تعهد پایه‌ای که سررسید مشخص دارد.
- **Payment:** پولی که واقعاً پرداخت شده است.
- **InstallmentCharge:** جریمه، کارمزد، تخفیف یا تعدیلی که مبلغ قابل مطالبه را تغییر می‌دهد.

یک قسط می‌تواند چند پرداخت دریافت کند. یک پرداخت نیز می‌تواند بین چند قسط یا هزینه تقسیم شود. بنابراین رابطه مستقیم یک‌به‌یک بین Payment و Installment وجود ندارد.

### ۲.۲. منبع حقیقت مالی

مبلغ پرداخت‌شده و مانده قسط نباید به‌صورت دستی و مستقل در Installment نگهداری شوند. این مقادیر از مبلغ پایه، هزینه‌ها، تخصیص‌ها و معکوس‌سازی‌های معتبر محاسبه می‌شوند. در صورت نیاز به cache برای سرعت، cache فقط مقدار مشتق‌شده است و باید قابل بازسازی باشد.

### ۲.۳. مبلغ و ارز

- تمام مبالغ با INTEGER ذخیره می‌شوند؛ نه FLOAT و نه DOUBLE.
- هر مبلغ باید همراه currencyCode تفسیر شود.
- واحد ذخیره‌سازی هر currencyCode باید در کد برنامه به‌صورت ثابت و مستند تعریف شود. واحد نمایشی مانند تومان نباید با ریال یا واحد خرد دیگر مخلوط شود.
- قرارداد واحد فعلی کد برای `currencyCode = IRR`، **ریال** است: فرم افزودن اقساط عدد ورودی را مستقیم به Long تبدیل می‌کند، `InstallmentLocalDataSource` همان مقدار را بدون تبدیل ذخیره می‌کند و صفحه مدیریت برای IRR برچسب «ریال» نشان می‌دهد. بنابراین در نسخه اول هر واحد ذخیره‌شده برای IRR یک ریال است و تبدیل خودکار تومان/ریال وجود ندارد.
- برچسب فیلد ورود مبلغ اکنون به «مبلغ هر قسط (ریال، اختیاری)» اصلاح شده است. از روی کد نمی‌توان فهمید کاربر در گذشته عدد را با ذهنیت ریال وارد کرده یا تومان؛ داده قدیمی نباید خودکار در ۱۰ یا ۱۰۰۰ ضرب/تقسیم شود. هر تبدیل داده قدیمی به شواهد و تصمیم مستقل نیاز دارد.
- مبالغ اصلی مثبت یا صفرند؛ افزایش و کاهش تعهد با فیلد effect یا نوع رویداد تعیین می‌شود.
- جمع تخصیص‌ها و برگشت‌ها محدودیت بین‌ردیفی است؛ آن را باید با transaction و در صورت نیاز trigger کنترل کرد، نه فقط CHECK تک‌ستونی.

### ۲.۴. ارز در نسخه اول

هر طرح یک ارز پایه دارد. هر PaymentAllocation باید با ارز طرح مقصد و ارز Payment یکسان باشد. یک Payment می‌تواند چند طرح را پوشش دهد، به شرط اینکه همه مقصدهای آن ارز یکسان داشته باشند.

پرداخت با ارز متفاوت و تبدیل ارز فعلاً خارج از نسخه اول است. در صورت نیاز، PaymentExchange با مبلغ هر دو ارز، نرخ دقیق و سیاست گردکردن جداگانه طراحی می‌شود؛ فیلدهای نرخ تبدیل ناقص نباید به جدول‌های اصلی اضافه شوند.

### ۲.۵. شناسه و زمان

- برای بیشتر رکوردها UUID متنی و پایدار پیشنهاد می‌شود.
- تاریخ‌های روزانه فعلی قسط‌یار شمسی و با قالب ثابت **YYYY/MM/DD** هستند؛ رقم‌ها لاتین و ماه/روز دو رقمی باشند.
- اعتبارسنجی و مقایسه تاریخ باید از منطق تاریخ مشترک برنامه استفاده کند؛ ورودی نامعتبر نباید صرفاً با مرتب‌سازی رشته‌ای پذیرفته شود.
- زمان دقیق رویدادها با UTC epoch milliseconds ذخیره می‌شود.
- paymentDate تاریخ واقعی پرداخت است و می‌تواند در سابقه قدیمی نامعلوم باشد. recordedAt زمان ثبت در برنامه است و جایگزین paymentDate نیست.

### ۲.۶. حذف و سابقه

- رویداد مالی ثبت‌شده نباید با حذف یا ویرایش بی‌ردپا ناپدید شود.
- اصلاح تخصیص با معکوس‌کردن تخصیص قبلی و ایجاد تخصیص جدید انجام می‌شود.
- برگشت واقعی پول با PaymentRefund ثبت می‌شود؛ VOID کردن ثبت اشتباه با برگشت واقعی وجه متفاوت است.
- طرح دارای سوابق مالی باید بایگانی یا بسته شود؛ حذف فیزیکی فقط برای داده فاقد سابقه مالی و وابستگی مجاز است.

## ۳. فهرست جدول‌ها و کلیدهای اصلی

### ۳.۱. هسته مالی

| ردیف | جدول | کاربرد | کلید اصلی |
|---:|---|---|---|
| ۱ | InstallmentPlan | قرارداد یا برنامه اقساط | id |
| ۲ | Installment | مبلغ پایه و سررسید قسط | id |
| ۳ | Payment | تراکنش واقعی پرداخت | id |
| ۴ | PaymentAllocation | تخصیص پرداخت به قسط یا هزینه | id |
| ۵ | PaymentRefund | برگشت واقعی پول | id |
| ۶ | PaymentAllocationReversal | معکوس‌سازی تمام یا بخشی از تخصیص | id |
| ۷ | InstallmentCharge | جریمه، کارمزد، تخفیف یا تعدیل | id |

### ۳.۲. جدول‌های همگام‌سازی موجود که باید توسعه یابند

| ردیف | جدول | کاربرد | کلید اصلی |
|---:|---|---|---|
| ۸ | SyncOutbox | صف عملیات منتظر ارسال | id |
| ۹ | SyncTombstone | نشان حذف‌شدن رکورد | entityType + entityId |

### ۳.۳. توسعه‌های آینده، فقط در صورت نیاز واقعی

| ردیف | جدول | کاربرد | کلید اصلی |
|---:|---|---|---|
| ۱۰ | Lender | پروفایل بانک، فروشگاه یا شخص طرف قرارداد | id |
| ۱۱ | ScheduleRevision | نسخه‌های برنامه زمان‌بندی اقساط | id |
| ۱۲ | InstallmentReplacement | ردیابی قسط قدیمی و اقساط جایگزین | id |
| ۱۳ | PlanNote | یادداشت مستقل طرح | id |
| ۱۴ | Attachment | رسید، قرارداد و فایل پیوست | id |
| ۱۵ | AuditLog | تاریخچه ممیزی تغییرات | id |
| ۱۶ | SyncDevice | دستگاه‌های فعال در همگام‌سازی | id |
| ۱۷ | SyncTombstoneAcknowledgement | تأیید حذف به‌ازای هر دستگاه | entityType + entityId + deviceId |

### ۳.۴. جدول موقت سازگاری مهاجرت

| جدول | کاربرد | کلید اصلی |
|---|---|---|
| LegacyInstallmentPaymentState | نگهداری وضعیت پرداخت قدیمی تا تعیین تکلیف | installmentId |

این جدول جزو مدل پایدار نهایی نیست و پس از تعیین تکلیف داده‌های قدیمی می‌تواند در migration جداگانه حذف شود.

## ۴. تعریف جدول‌های هسته مالی

### ۴.۱. InstallmentPlan — طرح اقساط

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه اصلی |
| title | TEXT NOT NULL | عنوان طرح |
| bankName | TEXT nullable | نام فعلی بانک/طرف قرارداد؛ برای سازگاری |
| lenderId | TEXT nullable FK | فقط در صورت اضافه‌شدن Lender |
| accountIdentifier | TEXT nullable | شماره قرارداد یا شناسه حساب |
| currencyCode | TEXT NOT NULL | ارز پایه |
| principalAmountMinor | INTEGER nullable | اصل مبلغ، فقط اگر از قرارداد معلوم باشد |
| contractTotalMinor | INTEGER nullable | مبلغ کل قرارداد، فقط اگر معلوم باشد |
| firstDueDate | TEXT NOT NULL | اولین سررسید شمسی |
| installmentCount | INTEGER nullable | تعداد اقساط |
| defaultAmountMinor | INTEGER nullable | مبلغ پیش‌فرض برای ساخت قسط؛ نه اصل وام |
| lifecycleStatus | TEXT | ACTIVE، PAUSED، CLOSED |
| isArchived | INTEGER | بایگانی نمایشی |
| createdDate | TEXT nullable | تاریخ ایجاد قدیمی/نمایشی |
| createdAt | INTEGER | زمان دقیق ایجاد |
| modifiedAt | INTEGER | آخرین تغییر |
| modifiedByDeviceId | TEXT | دستگاه آخرین تغییر |

**کلید اصلی:** id

قواعد:
- SETTLED وضعیت محاسبه‌شده است: وقتی مانده اقساط و هزینه‌های طرح صفر باشد.
- isArchived فقط برای پنهان‌کردن از فهرست‌های عادی است و معنای تسویه ندارد.
- defaultAmountMinor مبلغ پیشنهادی قسط است، نه اصل یا کل قرارداد.
- نرخ سود و فرمول محاسبه بهره تا زمانی که نوع محاسبه و آزمون مالی مشخص نشده، وارد مدل نمی‌شوند.
- پس از ثبت تراکنش مالی، تغییر currencyCode طرح ممنوع است؛ تبدیل ارز نیازمند فرایند مستقل است.
- bankName فعلی پیش از مهاجرت داده‌ها حذف نمی‌شود.

### ۴.۲. Installment — قسط

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه قسط |
| planId | TEXT FK | طرح مربوطه |
| scheduleRevisionId | TEXT nullable FK | نسخه برنامه؛ برای قابلیت آینده |
| sequenceNumber | INTEGER | شماره قسط |
| dueDate | TEXT | تاریخ سررسید شمسی |
| amountMinor | INTEGER | مبلغ پایه قسط |
| description | TEXT nullable | توضیح کوتاه |
| createdAt | INTEGER | زمان ایجاد |
| modifiedAt | INTEGER | آخرین تغییر |
| modifiedByDeviceId | TEXT | دستگاه آخرین تغییر |

**کلید اصلی:** id

قواعد:
- مبلغ پایه شامل جریمه یا کارمزد بعدی نیست؛ آن‌ها در InstallmentCharge ثبت می‌شوند.
- isPaid پس از تکمیل مهاجرت مالی منبع حقیقت نخواهد بود.
- وضعیت UNPAID، PARTIALLY_PAID، PAID و OVERDUE از مانده و تاریخ محاسبه می‌شود.
- پیش از نسخه‌بندی، ترکیب planId + sequenceNumber یکتا باشد.
- پس از فعال‌شدن ScheduleRevision، یکتایی شماره قسط در محدوده scheduleRevisionId + sequenceNumber کنترل شود.
- اگر planId و scheduleRevisionId هم‌زمان ذخیره شوند، قید مرکب یا اعتبارسنجی اتمیک باید تعلق قسط به همان طرح را تضمین کند.

### ۴.۳. Payment — تراکنش واقعی پرداخت

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه تراکنش |
| amountMinor | INTEGER | مبلغ واقعی پرداخت‌شده، بزرگ‌تر از صفر |
| currencyCode | TEXT | ارز تراکنش |
| paymentDate | TEXT nullable | تاریخ واقعی پرداخت شمسی؛ ممکن است نامعلوم باشد |
| recordedAt | INTEGER | زمان ثبت در برنامه |
| methodCode | TEXT nullable | CASH، CARD، TRANSFER، CHEQUE، OTHER |
| methodLabel | TEXT nullable | عنوان روش در زمان ثبت |
| transactionReference | TEXT nullable | شماره پیگیری |
| status | TEXT | CONFIRMED یا VOIDED |
| source | TEXT | MANUAL، IMPORTED، LEGACY_CONFIRMED |
| voidReason | TEXT nullable | علت بی‌اعتبارکردن ثبت اشتباه |
| idempotencyScope | TEXT nullable | دامنه پایدار یکتایی؛ مانند منبع/ارائه‌دهنده یا حساب واردکننده |
| idempotencyKey | TEXT nullable | شناسه جلوگیری از ورود تکراری در همان دامنه |
| createdAt | INTEGER | زمان ایجاد |

**کلید اصلی:** id

قواعد:
- ثبت دستی کاربر به معنی تأیید پرداخت است؛ اگر پرداخت در انتظار تأیید باشد، باید وضعیت مشخص آن جداگانه تعریف شود.
- تلاش ناموفق درگاه Payment واقعی نیست؛ در صورت افزودن درگاه، PaymentAttempt جداگانه لازم است.
- VOIDED برای ثبت اشتباه است؛ برگشت واقعی پول PaymentRefund است.
- Payment به یک طرح محدود نیست و می‌تواند به چند طرح تخصیص یابد، اما همه مقصدها در نسخه اول باید ارز یکسان داشته باشند.
- مبلغ تخصیص‌نیافته روی Payment باقی می‌ماند و بعداً قابل تخصیص است.
- transactionReference الزاماً یکتا نیست؛ ایندکس یکتا فقط در صورت تعریف دامنه دقیق و شرط غیرخالی ایجاد شود.
- اگر idempotencyKey مقدار دارد، idempotencyScope نیز باید مقدار غیرخالی داشته باشد و برعکس؛ هر دو NULL یا هر دو غیر NULL هستند.
- روی (idempotencyScope, idempotencyKey) یک UNIQUE partial index با شرط `idempotencyKey IS NOT NULL` ایجاد شود. Scope باید برای یک منبع منطقی پایدار بماند تا retry یا ورود مجدد همان رویداد در اجرای بعدی نیز تکراری تشخیص داده شود.
- درج مجدد کلید در همان scope نباید Payment جدید بسازد؛ Repository باید رکورد موجود را بازیابی کند یا تکرار را با خطای مشخص رد کند.

### ۴.۴. PaymentAllocation — تخصیص پرداخت

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه تخصیص |
| paymentId | TEXT FK | Payment مبدأ |
| planId | TEXT FK | طرح مقصد |
| installmentId | TEXT nullable FK | مقصد از نوع قسط |
| chargeId | TEXT nullable FK | مقصد از نوع هزینه |
| allocatedAmountMinor | INTEGER | مبلغ تخصیص‌یافته، بزرگ‌تر از صفر |
| createdAt | INTEGER | زمان ثبت |

**کلید اصلی:** id

**کلید کاندیدای یکتا برای ارجاع مرکب:** (paymentId, id)

**قید الزامی:** دقیقاً یکی از installmentId و chargeId باید مقدار داشته باشد؛ هر دو خالی یا هر دو پر مجاز نیستند.

قواعد:
- یک Payment می‌تواند چند Allocation داشته باشد.
- یک Installment یا Charge می‌تواند از چند Payment تخصیص دریافت کند.
- روی جدول مقصد، کلیدهای یکتای دقیق `(planId, id)` تعریف می‌شوند. سپس Foreign Keyهای `(planId, installmentId)` و `(planId, chargeId)` به‌ترتیب به `(planId, id)` در Installment و InstallmentCharge ارجاع می‌دهند؛ بنابراین مقصد نمی‌تواند متعلق به طرح دیگری باشد.
- Repository باید برابری currencyCode پرداخت با ارز طرح مقصد را بررسی کند.
- مجموع تخصیص خالص یک Payment نباید از مبلغ خالص قابل استفاده آن بیشتر شود.
- تخصیص اشتباه با reversal و تخصیص جدید اصلاح می‌شود، نه با بازنویسی بی‌ردپای رکورد قبلی.

### ۴.۵. PaymentRefund — برگشت واقعی وجه

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه برگشت |
| paymentId | TEXT FK | Payment اصلی |
| amountMinor | INTEGER | مبلغ برگشتی، بزرگ‌تر از صفر |
| currencyCode | TEXT | همان ارز Payment |
| refundDate | TEXT nullable | تاریخ واقعی برگشت |
| recordedAt | INTEGER | زمان ثبت |
| referenceNumber | TEXT nullable | شماره پیگیری |
| status | TEXT | CONFIRMED یا VOIDED |
| reason | TEXT nullable | علت |
| createdAt | INTEGER | زمان ایجاد |

**کلید اصلی:** id

**کلید کاندیدای یکتا برای ارجاع مرکب:** (paymentId, id)

قواعد:
- مجموع برگشت‌های CONFIRMED نباید از مبلغ Payment بیشتر شود.
- Payment VOIDED نباید Refund تأییدشده داشته باشد.
- برگشت می‌تواند از مبلغ تخصیص‌یافته یا از مانده تخصیص‌نیافته Payment باشد.
- اگر برگشت از یک تخصیص قبلی کم می‌کند، PaymentAllocationReversal متناظر باید در همان transaction ثبت شود.
- برگشت ناموفق رویداد مالی قطعی نیست؛ در صورت نیاز، تلاش ناموفق در مدل عملیاتی جدا ثبت می‌شود.

### ۴.۶. PaymentAllocationReversal — اصلاح یا معکوس‌سازی تخصیص

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه معکوس‌سازی |
| paymentId | TEXT FK | پرداخت والد؛ برای کنترل ارتباط مرکب |
| paymentAllocationId | TEXT FK | تخصیص اصلی |
| refundId | TEXT nullable FK | برگشت واقعی مرتبط؛ برای اصلاح ساده خالی |
| amountMinor | INTEGER | مبلغ معکوس‌شده، بزرگ‌تر از صفر |
| reasonCode | TEXT | REFUND، REALLOCATION، CORRECTION |
| createdAt | INTEGER | زمان ثبت |
| createdByDeviceId | TEXT | دستگاه ثبت‌کننده |

**کلید اصلی:** id

قواعد:
- روی PaymentAllocation و PaymentRefund کلیدهای یکتای `(paymentId, id)` تعریف می‌شوند.
- Foreign Key مرکب `(paymentId, paymentAllocationId)` به `(paymentId, id)` در PaymentAllocation و در صورت non-NULL بودن refundId، Foreign Key مرکب `(paymentId, refundId)` به `(paymentId, id)` در PaymentRefund ارجاع می‌دهد. به این ترتیب تخصیص و برگشت متعلق به دو Payment متفاوت قابل اتصال نیستند.
- مجموع reversalهای مؤثر یک تخصیص نباید از مبلغ تخصیص بیشتر شود.
- برای reasonCode برابر REFUND، refundId الزامی است؛ برای REALLOCATION یا CORRECTION، refundId خالی است.
- اگر Refund مرتبط VOIDED شود، reversal ناشی از آن دیگر در محاسبات اثر ندارد.
- reversal اصلاحی بدون Refund همچنان مؤثر است؛ تخصیص جدید باید جدا ثبت شود.
- مجموع reversalهای متصل به هر Refund نباید از مبلغ همان Refund بیشتر شود.
- کنترل این محدودیت‌ها باید اتمیک و در transaction انجام شود.

### ۴.۷. InstallmentCharge — هزینه یا تعدیل تعهد

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه هزینه/تعدیل |
| planId | TEXT FK | طرح مرتبط |
| installmentId | TEXT nullable FK | قسط مرتبط؛ NULL یعنی هزینه سطح طرح |
| type | TEXT | LATE_FEE، FEE، DISCOUNT، WAIVER، OTHER |
| effect | TEXT | ADD یا REDUCE |
| title | TEXT | عنوان |
| amountMinor | INTEGER | مبلغ مثبت |
| effectiveDate | TEXT | تاریخ اثر شمسی |
| status | TEXT | ACTIVE یا VOIDED |
| description | TEXT nullable | توضیحات |
| createdAt | INTEGER | زمان ایجاد |
| modifiedAt | INTEGER | آخرین تغییر |

**کلید اصلی:** id

**کلید کاندیدای یکتا برای ارجاع مرکب:** (planId, id)

قواعد:
- effect=ADD تعهد قابل پرداخت ایجاد می‌کند و می‌تواند با PaymentAllocation از طریق chargeId تسویه شود.
- effect=REDUCE تعهد پایه را کم می‌کند و خودش مقصد پرداخت نیست. در نسخه اول تعدیل کاهنده باید به قسط مشخص متصل باشد تا معلوم باشد کدام تعهد را کم می‌کند.
- مجموع REDUCEهای ACTIVE متصل به یک قسط نباید از مبلغ پایه همان قسط بیشتر شود؛ تخفیف/بخشودگی مازاد در نسخه اول رد می‌شود و به اعتبار قابل انتقال تبدیل نمی‌شود.
- اگر installmentId مقدار دارد، آن قسط باید متعلق به planId باشد؛ Foreign Key مرکب یا اعتبارسنجی اتمیک لازم است.
- تخصیص پرداخت به Charge از نوع REDUCE مجاز نیست؛ این شرط علاوه بر Repository باید با Trigger دیتابیس نیز کنترل شود.
- لغو هزینه با VOIDED یا رویداد اصلاحی انجام می‌شود؛ رکورد حذف فیزیکی نمی‌شود.
- تخفیف/بخشودگی نباید مانده را بی‌قاعده منفی کند؛ اعتبار مازاد نیازمند سیاست مستقل است.

## ۵. جداول توسعه آینده

این جدول‌ها تا زمانی که قابلیت محصولی مشخصی به آن‌ها نیاز نداشته باشد، وارد اولین مهاجرت مالی نمی‌شوند.

### ۵.۱. Lender — طرف قرارداد

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه |
| name | TEXT | نام بانک، فروشگاه یا شخص |
| type | TEXT | BANK، STORE، COMPANY، PERSON، OTHER |
| phone | TEXT nullable | تماس |
| website | TEXT nullable | وب‌سایت |
| address | TEXT nullable | نشانی |
| description | TEXT nullable | توضیح |
| createdAt | INTEGER | زمان ایجاد |
| modifiedAt | INTEGER | آخرین تغییر |

**کلید اصلی:** id

تا زمانی که پروفایل طرف قرارداد یا استفاده مجدد از یک طرف در چند طرح لازم نباشد، bankName فعلی می‌تواند حفظ شود. تبدیل نام‌های قدیمی به Lender باید بدون از دست‌رفتن متن اصلی انجام شود.

### ۵.۲. ScheduleRevision — نسخه برنامه اقساط

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه نسخه |
| planId | TEXT FK | طرح |
| revisionNumber | INTEGER | شماره نسخه |
| effectiveDate | TEXT | تاریخ اعمال |
| reason | TEXT nullable | دلیل بازچینی |
| isCurrent | INTEGER | نسخه جاری |
| createdAt | INTEGER | زمان ثبت |
| createdByDeviceId | TEXT | دستگاه ثبت‌کننده |

**کلید اصلی:** id

قیدهای یکتا: `(planId, revisionNumber)` و `(planId, id)`؛ دومی برای Foreign Key مرکب Installment لازم است. با unique partial index باید برای هر طرح حداکثر یک نسخه جاری وجود داشته باشد.

در صورت فعال‌شدن این قابلیت، Installment به scheduleRevisionId متصل می‌شود و اقساط قدیمی حذف یا بازنویسی نمی‌شوند. فقط نسخه جاری در مانده جاری طرح مشارکت می‌کند. در زمان تغییر نسخه، مجموع تعهد جدید باید با مانده قابل انتقال نسخه قبلی تطبیق داده شود؛ هر تفاوت با Charge/تعدیل صریح و تأییدشده ثبت می‌شود.

پرداخت‌های دارای تاریخ قبل از تاریخ مؤثر می‌توانند به نسخه قدیمی تخصیص یابند. برگشت یا اصلاح دیرهنگام پرداخت قدیمی بعد از بازچینی باید اثرش بر نسخه جاری با رویداد تعدیلی روشن شود؛ این رفتار خودکار فرض نمی‌شود و نیازمند طراحی و آزمون جداگانه است.

### ۵.۳. InstallmentReplacement — ردیابی اقساط جایگزین

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه ارتباط |
| sourceInstallmentId | TEXT FK | قسط قدیمی |
| targetInstallmentId | TEXT FK | قسط جایگزین |
| mappedAmountMinor | INTEGER nullable | مبلغ نگاشت‌شده برای ردیابی توافق |
| createdAt | INTEGER | زمان ثبت |

**کلید اصلی:** id

این جدول فقط منشأ و ارتباط اقساط را نگهداری می‌کند؛ mappedAmountMinor نباید دوباره به بدهی اضافه شود. مبلغ اقساط نسخه جاری منبع تعهد جاری است.

### ۵.۴. PlanNote — یادداشت طرح

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه یادداشت |
| planId | TEXT FK | طرح |
| title | TEXT nullable | عنوان |
| content | TEXT | متن |
| createdAt | INTEGER | زمان ایجاد |
| modifiedAt | INTEGER | آخرین تغییر |

**کلید اصلی:** id

یادداشت عمومی طرح از description کوتاه قسط جداست.

### ۵.۵. Attachment — فایل پیوست

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه فایل |
| planId | TEXT nullable FK | فایل مختص طرح |
| installmentId | TEXT nullable FK | فایل مختص قسط |
| paymentId | TEXT nullable FK | فایل مختص پرداخت |
| chargeId | TEXT nullable FK | فایل مختص هزینه |
| storageKey | TEXT | شناسه ذخیره‌سازی؛ نه مسیر مطلق دستگاه |
| fileName | TEXT | نام |
| mimeType | TEXT | نوع |
| fileSize | INTEGER | حجم |
| checksum | TEXT nullable | کنترل یکپارچگی |
| createdAt | INTEGER | زمان ثبت |

**کلید اصلی:** id

قید الزامی: دقیقاً یکی از چهار ستون مالک باید مقدار داشته باشد. این طراحی از ownerType/ownerId چندریختی که Foreign Key واقعی ندارد، امن‌تر است. برای فایل مشترک، متادیتای جدا با storageKey یکسان ساخته شود.

فایل در فضای ذخیره‌سازی امن نگهداری می‌شود، نه به‌صورت BLOB در SQL. مسیر مطلق دستگاه در بکاپ ثبت نمی‌شود. رسید و قرارداد تا قبل از طراحی رمزنگاری، کلیدگذاری، حذف، بازیابی و انتقال امن، وارد بکاپ ابری نمی‌شوند.

### ۵.۶. AuditLog — تاریخچه ممیزی

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه رویداد |
| entityType | TEXT | نوع رکورد |
| entityId | TEXT | شناسه رکورد |
| action | TEXT | CREATE، UPDATE، DELETE، RESTORE، VOID، REVERSE |
| oldDataJson | TEXT nullable | وضعیت قبل |
| newDataJson | TEXT nullable | وضعیت بعد |
| deviceId | TEXT nullable | دستگاه |
| createdAt | INTEGER | زمان رویداد |

**کلید اصلی:** id

این جدول منبع اصلی رویدادهای مالی نیست؛ Payment، Refund و AllocationReversal سابقه مالی را خودشان نگهداری می‌کنند. اطلاعات حساس و فایل کامل نباید بی‌دلیل در JSON این جدول کپی شوند.

### ۵.۷. SyncDevice — دستگاه همگام‌سازی

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| id | TEXT UUID | شناسه دستگاه |
| displayName | TEXT nullable | نام نمایشی |
| platform | TEXT nullable | پلتفرم |
| createdAt | INTEGER | اولین ثبت |
| lastSyncAt | INTEGER nullable | آخرین همگام‌سازی |
| isActive | INTEGER | فعال بودن |

**کلید اصلی:** id

فقط هنگام پیاده‌سازی واقعی همگام‌سازی چنددستگاهی و مدیریت دستگاه‌های فعال/بازنشسته لازم می‌شود.

### ۵.۸. SyncTombstoneAcknowledgement — تأیید حذف به‌ازای دستگاه

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| entityType | TEXT | نوع موجودیت حذف‌شده |
| entityId | TEXT | شناسه موجودیت |
| deviceId | TEXT FK | دستگاه تأییدکننده |
| acknowledgedAt | INTEGER | زمان تأیید |

**کلید اصلی مرکب:** entityType + entityId + deviceId

یک acknowledgedAt در SyncTombstone فقط وقتی کافی است که سرور مرکزی تأیید نهایی را برای همه مقصدها اعلام کند. در همگام‌سازی مستقیم چنددستگاهی، هر دستگاه باید جداگانه تأیید شود.

## ۶. جدول موقت داده پرداخت قدیمی

### LegacyInstallmentPaymentState

| فیلد | نوع پیشنهادی | توضیح |
|---|---|---|
| installmentId | TEXT PK/FK | قسط قدیمی |
| legacyIsPaid | INTEGER | مقدار isPaid هنگام مهاجرت |
| legacyAmountMinor | INTEGER | مبلغ قسط در لحظه مهاجرت؛ فقط برای مرجع |
| resolutionStatus | TEXT | PENDING، CONFIRMED_AS_PAID، NOT_PAID، NEEDS_REVIEW |
| importedAt | INTEGER | زمان مهاجرت |
| resolvedAt | INTEGER nullable | زمان تعیین تکلیف |
| resolutionNote | TEXT nullable | توضیح کاربر/مهاجرت |

**کلید اصلی:** installmentId

legacyAmountMinor به‌تنهایی مبلغ پرداخت‌شده را ثابت نمی‌کند؛ ممکن است مبلغ قسط در گذشته ویرایش شده باشد. برای ساخت Payment از این داده، کاربر باید مبلغ را صریحاً تأیید کند. paymentDate در نبود مدرک تاریخی NULL می‌ماند و recordedAt زمان تأیید در برنامه خواهد بود. اگر کاربر تأیید نکند، وضعیت legacy فقط به‌عنوان سابقه نامطمئن نگهداری می‌شود و وارد محاسبات مالی قطعی نمی‌شود.

## ۷. جدول‌های حذف‌شده از پیشنهاد قبلی

| جدول قبلی | تصمیم | دلیل |
|---|---|---|
| PaymentMethod | فعلاً حذف | methodCode و methodLabel در Payment؛ جدول کاتالوگ فقط برای روش‌های سفارشی آینده |
| PlanAdjustment | حذف | ScheduleRevision، InstallmentCharge و AuditLog نقش‌های مشخص‌تری دارند |
| InstallmentTransition | حذف از هسته | بازچینی با نسخه جدید و جدول ردیابی آینده انجام می‌شود |
| ReminderRule | فعلاً حذف | تنظیمات فعلی یادآوری دستگاه‌محور و خارج از SQL هستند |
| AppSetting | حذف | جدول عمومی key/value نوع داده و اعتبارسنجی را مبهم می‌کند |
| Currency | حذف | currencyCode و تعریف واحد آن در برنامه فعلاً کافی است |
| PaymentRefundAllocation | تغییر نام/گسترش | PaymentAllocationReversal برگشت پول و اصلاح تخصیص را پوشش می‌دهد |

تنظیمات عمومی فعلی ظاهر، صدا، لرزش و یادآوری همچنان می‌توانند در ذخیره‌سازی محلی پلتفرم باقی بمانند. برای یادآوری اختصاصی هر طرح، ابتدا نیاز UX مشخص شود؛ سپس جدول override جداگانه طراحی شود.

## ۸. روابط و قیود یکپارچگی

1. هر Installment متعلق به یک InstallmentPlan است.
2. هر InstallmentCharge متعلق به یک طرح است و در صورت لزوم به قسطی از همان طرح متصل می‌شود.
3. Payment یک تراکنش مستقل است و می‌تواند چند PaymentAllocation داشته باشد.
4. هر PaymentAllocation دقیقاً به یک Installment یا یک InstallmentCharge متصل می‌شود.
5. PaymentAllocation باید planId مقصد را نگهداری کند تا مالکیت و سازگاری ارز کنترل شود.
6. هر Payment می‌تواند چند PaymentRefund داشته باشد.
7. هر PaymentAllocation می‌تواند چند PaymentAllocationReversal داشته باشد.
8. هر برگشت واقعی می‌تواند یک یا چند تخصیص را معکوس کند.
9. همه جدول‌های وابسته به مبلغ باید ارز و واحد مبلغ را بدون ابهام به ارث ببرند یا ذخیره کنند.
10. حذف طرح نباید با cascade سوابق مالی را پاک کند.

### قیود دیتابیس و لایه Repository

قیود زیر باید در DDL واقعی SQLDelight/SQLite تعریف و در تست دیتابیس اثبات شوند؛ صرف توضیح در Repository یا نام‌گذاری Foreign Key کافی نیست.

**کلیدهای کاندیدای یکتا برای Foreign Keyهای مرکب:**
- Installment: علاوه بر PRIMARY KEY(id)، قید UNIQUE(planId, id).
- InstallmentCharge: علاوه بر PRIMARY KEY(id)، قید UNIQUE(planId, id).
- PaymentAllocation: علاوه بر PRIMARY KEY(id)، قید UNIQUE(paymentId, id).
- PaymentRefund: علاوه بر PRIMARY KEY(id)، قید UNIQUE(paymentId, id).
- ScheduleRevision: علاوه بر PRIMARY KEY(id)، قید UNIQUE(planId, id).

**Foreign Keyهای مرکب الزامی:**
- PaymentAllocation(planId, installmentId) → Installment(planId, id).
- PaymentAllocation(planId, chargeId) → InstallmentCharge(planId, id).
- PaymentAllocationReversal(paymentId, paymentAllocationId) → PaymentAllocation(paymentId, id).
- PaymentAllocationReversal(paymentId, refundId) → PaymentRefund(paymentId, id)، هرگاه refundId مقدار داشته باشد.
- Installment(planId, scheduleRevisionId) → ScheduleRevision(planId, id)، هرگاه scheduleRevisionId مقدار داشته باشد.

در PaymentAllocation قید CHECK باید دقیقاً یکی از installmentId و chargeId را غیر NULL نگه دارد. NULL بودن ستون مقصد نامرتبط باعث می‌شود Foreign Key مرکب همان مقصد اعمال نشود. PaymentAllocation همچنان باید Foreign Key مستقل به Payment(id) داشته باشد.

**قواعد بین‌ردیفی و Trigger/Transaction:**
- PaymentAllocation فقط می‌تواند به Charge با effect=ADD و status=ACTIVE تخصیص یابد؛ تخصیص به REDUCE باید رد شود.
- currencyCode در Payment باید با currencyCode طرح مقصد برابر باشد. چون PaymentAllocation چندطرحی است، این تطبیق برای هر مقصد در Repository و Trigger بررسی شود.
- مجموع Allocation خالص هر Payment نباید از netPayment بیشتر شود.
- مجموع Refundهای CONFIRMED نباید از مبلغ Payment بیشتر شود و Payment با وضعیت VOIDED نباید Refund تأییدشده داشته باشد.
- مجموع Reversalهای مؤثر هر Allocation نباید از مبلغ Allocation بیشتر شود؛ مجموع Reversalهای متصل به یک Refund نیز نباید از مبلغ همان Refund بیشتر شود.
- مجموع REDUCEهای ACTIVE یک قسط نباید از amountMinor آن بیشتر شود.
- تغییر status در Payment یا PaymentRefund باید اثر محاسباتی تمام رکوردهای وابسته را در همان transaction معتبر نگه دارد.
- برای جلوگیری از race و دورزدن محدودیت‌ها، اعتبارسنجی و درج/تغییر رکوردهای مرتبط باید در یک transaction اتمیک انجام شود؛ Triggerها سد نهایی یکپارچگی و Repository محل ارائه خطای قابل‌فهم به UI است.
- Foreign Key در SQLite باید در تنظیم Driver فعال باشد و با آزمون runtime اثبات شود؛ تعریف رابطه در فایل schema به‌تنهایی کافی نیست.
**روش اجرای قیدها در پیاده‌سازی فعلی:**
- جدول‌ها، ایندکس‌ها، Viewها و Queryهای قابل‌شناسایی در `FinancialLedger.sq` تعریف شده‌اند.
- SQLDelight در فایل `.sq` نام‌های ویژه SQLite مانند `NEW` و `OLD` در بدنه Trigger را به‌عنوان جدول تفسیر می‌کند؛ به همین دلیل Triggerها در `migrations/5.sqm` نگهداری شده‌اند و برای دیتابیس تازه با `FinancialLedgerTriggerInstaller` نصب می‌شوند.
- `SqlCipherDriverFactory` پس از ایجاد Driver، Triggerها را نصب می‌کند و در callback بازشدن دیتابیس، Foreign Key enforcement را روشن می‌کند. هر Driver جدیدی که دیتابیس تازه می‌سازد نیز باید Installer را فراخوانی کند.
- Migration شماره ۵، دیتابیس نسخه ۵ را به نسخه ۶ می‌برد، Triggerها و جدول‌های مالی را می‌سازد و `isPaid = 1`های قدیمی را در `LegacyInstallmentPaymentState` نگه می‌دارد.
- Triggerها سد نهایی یکپارچگی هستند؛ عملیات چندمرحله‌ای مانند ثبت Refund و Reversal متناظر همچنان باید در یک transaction واحد از طریق Repository انجام شوند.
- آزمون‌های SQLite در `FinancialLedgerDatabaseTest.kt` از JDBC driver استفاده می‌کنند؛ در دیتابیس تست Foreign Keyها فعال و برای دیتابیس تازه Trigger Installer اجرا می‌شود. وضعیت CI این مجموعه در سند سناریوهای مالی ثبت می‌شود.


## ۹. محاسبات مالی و وضعیت‌ها

### ۹.۱. تخصیص خالص

فقط تخصیص متعلق به Payment با وضعیت CONFIRMED در محاسبات وارد می‌شود.

~~~text
effectiveReversals =
    reversalهای بدون refund
    + reversalهای متصل به refundهای CONFIRMED

netAllocation =
    allocatedAmountMinor
    - SUM(effectiveReversals)
~~~

اگر Payment برابر VOIDED باشد، تخصیص‌های آن در مانده اثر ندارند. اگر Refund برابر VOIDED باشد، reversal وابسته به آن نیز از محاسبه خارج می‌شود؛ reversal اصلاحی بدون Refund همچنان مؤثر است.

### ۹.۲. مبلغ خالص قابل استفاده Payment

~~~text
netPayment =
    اگر Payment برابر CONFIRMED باشد:
        amountMinor - SUM(refundهای CONFIRMED)
    در غیر این صورت:
        0

unallocatedBalance =
    netPayment - SUM(netAllocationهای Payment)
~~~

unallocatedBalance نباید منفی شود. این مبلغ به خود Payment تعلق دارد، نه به یک طرح خاص؛ چون Payment می‌تواند بین چند طرح تخصیص یابد و فیلد ownerPlanId ندارد. در نسخه اول، این اعتبار عمومی/بدون مالک طرح باقی می‌ماند و فقط با ثبت Allocation جدید مصرف می‌شود. تا پیش از آن، از مانده رسمی هیچ طرحی کم نمی‌شود و باید جدا از مانده بدهی طرح نمایش داده شود.

### ۹.۳. مانده تعهد پایه قسط و مانده Charge

Chargeهای افزایشی و کاهشی نباید در یک فرمول با هم جمع شوند. فرمول نسخه اول به‌صورت زیر است:

~~~text
installmentBaseBalance =
    installment.amountMinor
    - SUM(مبالغ Chargeهای REDUCE با status=ACTIVE متصل به همان قسط)
    - SUM(netAllocationهای مستقیم به همان Installment)

addChargeBalance =
    charge.amountMinor
    - SUM(netAllocationهای مستقیم با chargeId برابر همان Charge)
    فقط برای Chargeهایی که effect=ADD و status=ACTIVE هستند
~~~

قواعد محاسبه:
- مبلغ پایه Installment فقط تعهد پایه است و هیچ Charge از نوع ADD به آن اضافه نمی‌شود.
- Chargeهای REDUCE فقط از تعهد پایه قسط مشخص‌شده کم می‌شوند؛ برای آن‌ها Allocation ساخته نمی‌شود.
- Chargeهای ADD، چه در سطح یک قسط و چه در سطح کل طرح، مانده مستقل دارند و فقط با Allocation دارای chargeId تسویه می‌شوند.
- مجموع REDUCEهای فعال نباید از مبلغ پایه قسط بیشتر شود؛ بنابراین installmentBaseBalance و addChargeBalance نباید منفی شوند. ورودی مازاد رد یا به‌صورت اصلاح صریح ثبت می‌شود، نه اینکه خودکار به اعتبار تبدیل شود.
- Trigger درج Allocation مانده واقعی مقصد را از Viewهای `InstallmentFinancialBalance` و `ChargeFinancialBalance` می‌خواند و مبلغی بیش از مانده قسط یا Charge را رد می‌کند.
- Trigger درج REDUCE مجموع کاهش‌های فعال و تخصیص خالص موجود را با مبلغ پایه مقایسه می‌کند. Trigger جداگانه ویرایش `Installment.amountMinor` نیز کاهش مبلغ به کمتر از تخصیص‌ها و REDUCEهای فعال را رد می‌کند.
- Allocationهای محاسبه‌شده همان netAllocation بخش ۹.۱ هستند؛ Allocation متعلق به Payment باطل‌شده یا Reversal متصل به Refund باطل‌شده در آن‌ها اثر ندارد.


### ۹.۴. مانده کل طرح

مانده طرح برابر مجموع installmentBaseBalance همه اقساط جاری همان طرح، به‌علاوه addChargeBalance همه Chargeهای افزایشی ACTIVE در سطح قسط و سطح طرح است. Chargeهای REDUCE فقط در installmentBaseBalance و دقیقاً یک بار اثر دارند؛ Chargeهای ADD فقط در مانده مستقل خودشان محاسبه می‌شوند. اعتبار تخصیص‌نیافته Payment به این جمع وارد نمی‌شود. تخفیف/بخشش بیشتر از تعهد پایه در نسخه اول رد می‌شود و اعتبار مازاد تولید نمی‌کند.

### ۹.۵. وضعیت قسط

- **UNPAID:** از مبلغ پایه قسط، پرداخت خالصی تخصیص نیافته است.
- **PARTIALLY_PAID:** بخشی از مبلغ پایه پرداخت شده، اما مانده مثبت است.
- **PAID:** مانده مبلغ پایه قسط صفر شده است.
- **OVERDUE:** مانده مثبت است و سررسید گذشته است.
- **SUPERSEDED:** در صورت فعال‌شدن نسخه‌بندی، قسط به نسخه غیرجاری تعلق دارد.

OVERDUE یک وضعیت زمانی است؛ ممکن است قسط از نظر پرداخت PARTIALLY_PAID و هم‌زمان از نظر زمانی OVERDUE باشد. همچنین PAID شدن مبلغ پایه لزوماً به معنی تسویه جریمه یا کارمزدهای همان قسط نیست؛ UI باید مانده هزینه جانبی را جدا نشان دهد.

### ۹.۶. ترتیب تخصیص خودکار

ترتیب تخصیص خودکار یک سیاست محصولی است، نه قاعده ذاتی دیتابیس. نمونه پیشنهادی:
1. هزینه‌های فعال و سررسیدشده؛
2. اقساط با سررسید قدیمی‌تر؛
3. اقساط آینده.

کاربر باید قبل از ثبت نهایی، مقصد و مبلغ هر تخصیص را ببیند و امکان اصلاح داشته باشد.

## ۱۰. همگام‌سازی و تعارض داده

### وضعیت فعلی پروژه

- SyncOutbox و SyncTombstone در Plan.sq وجود دارند و queryهای SQL آن‌ها تعریف شده است.
- مسیرهای فعلی نوشتن در InstallmentLocalDataSource عملیات محلی را انجام می‌دهند و metadata/Outbox را در همان مسیرها به‌صورت کامل به‌روزرسانی نمی‌کنند.
- بنابراین وجود جدول و query به‌معنی فعال بودن همگام‌سازی کامل نیست.
- acknowledgedAt فعلی در SyncTombstone به‌تنهایی تأیید مستقل چند دستگاه را مدل نمی‌کند.

### الزامات آینده

- تغییر رکورد و ساخت Outbox در یک transaction انجام شود.
- Outbox باید payload تغییر یا نسخه مشخص و قابل بازسازی داشته باشد؛ ارسال صرف entityId بدون قرارداد نسخه/تغییر برای چند ویرایش پیاپی کافی نیست.
- شناسه عملیات باید در مقصد idempotent باشد تا retry رویداد مالی تکراری ایجاد نکند.
- رویدادهای مالی append-only یا اصلاحی باشند؛ سیاست آخرین‌نویس‌برنده نباید پرداخت یا برگشت را بی‌صدا حذف کند.
- زمان دستگاه به‌تنهایی برای حل تعارض کافی نیست؛ revision/version و deviceId باید در قرارداد همگام‌سازی تعریف شوند.
- برای چند دستگاه، SyncTombstoneAcknowledgement تأیید هر دستگاه را جدا نگه می‌دارد.
- رمز، token و داده حساس غیرضروری نباید در lastError یا payload ثبت شوند.

## ۱۱. بکاپ و بازیابی

وضعیت واقعی فعلی:
- BackupData قالب JSON نسخه ۵ را صادر می‌کند و شش جدول دفتر مالی را همراه Plan و Installment پوشش می‌دهد.
- نسخه فعلی علاوه بر Plan و Installment، Payment، PaymentRefund، InstallmentCharge، PaymentAllocation، PaymentAllocationReversal و Legacy state را نیز صادر و بازیابی می‌کند.
- بازیابی داده فعلی را با محتوای فایل جایگزین می‌کند و درج‌ها در transaction انجام می‌شوند.
- فایل JSON ابری رمزنگاری جداگانه ندارد.

الزامات آینده:
1. با ورود جدول‌های مالی، نسخه قالب بکاپ افزایش یابد و نسخه‌های ۱ تا ۴ قابل خواندن باقی بمانند.
2. Payment، Allocation، Refund، Reversal و Charge با شناسه‌ها و روابطشان صادر و بازیابی شوند.
3. پیش از جایگزینی داده محلی، کل فایل و روابط آن اعتبارسنجی شود؛ خطای یک رکورد باید کل transaction را rollback کند.
4. isPaid قدیمی به LegacyInstallmentPaymentState منتقل شود، نه Payment با تاریخ یا روش ساختگی.
5. پیوست‌ها تا قبل از طراحی رمزنگاری و انتقال امن وارد بکاپ ابری نشوند.
6. افزودن رسید، قرارداد یا شناسه‌های مالی حساس به بکاپ خوانای فعلی بدون بازنگری امنیتی مجاز نیست.
7. تست بکاپ/بازیابی باید داده خالی، نسخه قدیمی، رکورد ناقص، شناسه تکراری، مرجع ناموجود و شکست وسط transaction را پوشش دهد.

## ۱۲. مهاجرت از دیتابیس فعلی

### وضعیت واقعی schema و مدل فعلی

Plan.sq در حال حاضر چهار جدول دارد:
- InstallmentPlan
- Installment
- SyncOutbox
- SyncTombstone

مشاهدات:
- InstallmentPlan دارای bankName، accountIdentifier، firstDueDate، currencyCode، installmentCount، defaultAmountMinor، isArchived، modifiedAt، modifiedByDeviceId و createdDate است.
- defaultAmountMinor در SQL وجود دارد، اما در PlanItem دامنه نگاشت نشده و مسیر addPlan مقدار NULL برای آن می‌نویسد.
- Installment دارای amountMinor، isPaid و description است؛ InstallmentItem دامنه نیز isPaid را نگه می‌دارد.
- updateInstallment فعلی می‌تواند isPaid را تغییر دهد؛ پس از ورود ledger مالی، این مسیر باید به ثبت Payment/Allocation منتقل شود.
- حذف Plan فعلی با ON DELETE CASCADE اقساط را حذف می‌کند؛ پیش از افزودن سوابق مالی، سیاست حذف باید اصلاح شود.
- تاریخ‌های دامنه فعلی شمسی و با قالب YYYY/MM/DD هستند.
- metadata همگام‌سازی در schema وجود دارد، ولی مسیرهای نوشتن فعلی آن را کامل اعمال نمی‌کنند.

### راهبرد مهاجرت

1. migrationهای اجراشده ۱ تا ۴ بازنویسی نشوند؛ تغییرات جدید افزایشی باشند.
2. قبل از افزودن Payment، سیاست حذف Plan/Installment و Foreign Keyها اصلاح شود تا سوابق مالی با cascade پاک نشوند.
3. وضعیت قدیمی isPaid در LegacyInstallmentPaymentState حفظ شود.
4. isPaid=true به‌تنهایی تاریخ، روش، شماره پیگیری یا رویداد مستقل را ثابت نمی‌کند؛ Payment جعلی ساخته نشود.
5. داده legacy تا تعیین تکلیف با برچسب «وضعیت قدیمی؛ جزئیات پرداخت ثبت نشده» قابل تشخیص باشد.
6. فقط پس از تأیید کاربر و تأیید مبلغ، Payment با source=LEGACY_CONFIRMED ساخته شود؛ paymentDate در نبود مدرک NULL می‌ماند.
7. در صورت عدم تأیید، legacy وارد محاسبات مالی قطعی نمی‌شود.
8. bankName و defaultAmountMinor قدیمی تا تصمیم و مهاجرت مشخص حفظ شوند.
9. مدل دامنه، Repository، queryها و BackupData همراه هر مرحله به‌روزرسانی شوند؛ UseCaseهای مالی فعلاً وجود ندارند و این تغییر از معماری واقعی استفاده می‌کند.
10. تست migration، بکاپ نسخه‌های قدیمی، بازیابی و حذف/بایگانی پس از هر مرحله اجرا شود.

## ۱۳. سیاست حذف و بایگانی

- طرح فاقد پرداخت و سند وابسته می‌تواند با تأیید کاربر حذف فیزیکی شود.
- طرح دارای Payment، Refund، Allocation یا Charge باید بایگانی/بسته شود؛ سابقه مالی حذف نمی‌شود.
- قسط دارای تخصیص یا reversal نباید حذف فیزیکی شود.
- رکورد مالی VOIDED از محاسبات خارج می‌شود اما برای ممیزی باقی می‌ماند.
- حذف فایل پیوست باید سیاست جداگانه‌ای برای حذف محتوا و متادیتا داشته باشد.
- حذف همگام‌شده باید Tombstone ایجاد کند تا رکورد در دستگاه دیگر زنده نشود.

## ۱۴. ایندکس‌ها و آزمون‌های الزامی

ایندکس‌ها و قیود یکتا:
- Installment: UNIQUE(planId, id)، UNIQUE(planId, sequenceNumber) و ایندکس جست‌وجو (planId, dueDate, sequenceNumber)
- InstallmentCharge: UNIQUE(planId, id) و ایندکس (planId, installmentId, effectiveDate, status)
- Payment: UNIQUE partial (idempotencyScope, idempotencyKey) WHERE idempotencyKey IS NOT NULL
- PaymentAllocation: UNIQUE(paymentId, id) و ایندکس‌های (paymentId)، (installmentId)، (chargeId)
- PaymentRefund: UNIQUE(paymentId, id) و ایندکس (paymentId)
- PaymentAllocationReversal: ایندکس‌های (paymentAllocationId)، (refundId)
- ScheduleRevision: UNIQUE(planId, id) و UNIQUE(planId, revisionNumber)
- SyncOutbox: (nextAttemptAt, createdAt)
- SyncTombstone: (acknowledgedAt)

قید یکتای idempotency روی جدول Payment است؛

آزمون‌های مالی:
- چند پرداخت جزئی برای یک قسط؛
- یک پرداخت برای چند قسط؛
- یک پرداخت برای چند طرح با ارز یکسان؛
- پرداخت اضافه و نگهداری مانده تخصیص‌نیافته؛
- برگشت کامل/جزئی و برگشت از مبلغ تخصیص‌نیافته؛
- اصلاح مقصد تخصیص بدون برگشت وجه؛
- نادیده‌گرفتن Allocation متعلق به Payment باطل‌شده؛
- نادیده‌گرفتن Reversal متصل به Refund باطل‌شده؛
- جلوگیری از تخصیص بیش از مبلغ خالص و برگشت بیش از پرداخت؛
- جلوگیری از reversal بیش از تخصیص؛
- جریمه، کارمزد، تخفیف، بخشودگی و لغو آن‌ها؛
- جلوگیری از ارز ناسازگار؛
- جلوگیری از حذف آبشاری سوابق مالی؛
- بکاپ و بازیابی همه روابط؛
- retry همگام‌سازی بدون ایجاد رویداد تکراری؛
- تعارض تغییر دو دستگاه و پاک‌سازی Tombstone فقط پس از تأیید لازم.

## ۱۵. اولویت پیاده‌سازی اصلاح‌شده

### مرحله ۱ — هسته دیتابیس مالی و سازگاری قدیمی
**وضعیت:** DDL و Migration پیاده‌سازی شده‌اند.

- [x] جدول‌های Payment، PaymentAllocation، PaymentRefund، PaymentAllocationReversal و InstallmentCharge؛
- [x] Viewهای محاسبه مانده قسط، Charge، طرح و اعتبار تخصیص‌نیافته؛
- [x] قیدهای Foreign Key مرکب، UNIQUE، CHECK و Triggerهای مالی؛
- [x] Migration نسخه ۵ به ۶ و نگهداری isPaid قدیمی در LegacyInstallmentPaymentState؛
- [x] Migrationهای افزایشی تا نسخه ۸ برای کنترل مانده مقصد، تخفیف پس از تخصیص، و terminal بودن VOIDED؛
- [x] نصب/بازنصب Triggerهای نسخه جاری در دیتابیس تازه و هنگام بازشدن Android Driver؛
- [x] Repository محدود ثبت Refund تأییدشده و Reversalهای آن در یک transaction اتمیک؛
- [x] مدل دامنه و Repositoryهای اصلی Payment، Allocation، Charge و Refund پیاده‌سازی شده‌اند؛ هیچ UseCase مالی در پوشه دامنه وجود ندارد.
- [x] جریان اصلی ثبت Payment، تخصیص و Charge به UI متصل است؛ Refund آزاد/تخصیص‌یافته و تاریخچه موجود پیاده‌سازی شده‌اند.
- [ ] تکمیل جابجایی و اصلاح تخصیص، تاریخچه تفصیلی و بازبینی دستگاهی UI؛
- [x] Suite Android Unit برای BackupData نسخه ۵، round-trip، داده خراب و rollback اضافه شده و در CI شماره ۳۳۴ اجرا شده است.
- [ ] اجرای Restore واقعی با SQLCipher روی دستگاه Android و سناریوهای خارجی UI باقی است.

**مرز وضعیت فعلی:** دیتابیس، Repository و UI اصلی مالی پیاده‌سازی شده‌اند؛ اصلاح تخصیص، تاریخچه تفصیلی، Legacy و بازبینی دستگاهی جریان‌های باقی‌مانده‌اند. BackupData نسخه ۵ همه جدول‌های اصلی را ذخیره و بازیابی می‌کند.

### مرحله ۲ — تجربه مالی
- تاریخچه پرداخت؛
- تخصیص دستی و خودکار با امکان بازبینی؛
- ثبت رسید؛
- نمایش مانده پایه، هزینه‌ها و مانده کل طرح؛
- گزارش مجموع پرداخت و برگشت.

### مرحله ۳ — توسعه‌های قراردادی
- Lender؛
- ScheduleRevision و InstallmentReplacement؛
- PlanNote؛
- Attachment همراه با رمزنگاری و سیاست بکاپ.

### مرحله ۴ — ممیزی و همگام‌سازی واقعی
- AuditLog؛
- تکمیل Outbox با version/payload؛
- SyncDevice؛
- تأیید Tombstone به‌ازای دستگاه؛
- تعریف و آزمون حل تعارض.

## ۱۶. تصمیم‌های تثبیت‌شده و موارد باز پیش از کدنویسی

### تصمیم‌های تثبیت‌شده تا بازنگری ۴
1. یک Payment می‌تواند به چند طرح تخصیص یابد، مشروط به اینکه ارز همه طرح‌های مقصد با ارز Payment یکسان باشد.
2. مانده تخصیص‌نیافته به‌صورت اعتبار عمومی و بدون مالک طرح باقی می‌ماند؛ تا زمان تخصیص صریح، از مانده هیچ طرحی کم نمی‌شود.
3. تخفیف/بخشودگی REDUCE بیش از مبلغ پایه قابل کاهش در نسخه اول رد می‌شود؛ اعتبار مازاد یا انتقال خودکار آن پشتیبانی نمی‌شود.
4. یکتایی idempotency با جفت idempotencyScope + idempotencyKey و UNIQUE partial index enforce می‌شود.
5. روابط مرکب مورد نیاز دارای کلید کاندیدای یکتای مشخص هستند و باید در SQLite واقعاً به‌صورت Foreign Key تعریف شوند.
6. واحد ذخیره‌سازی فعلی برای `IRR` ریال است؛ هیچ تبدیل پنهان تومان/ریال در مسیر ذخیره وجود ندارد. برچسب ورودی نیز صریحاً ریال را نشان می‌دهد و داده قدیمی بدون مدرک تبدیل خودکار نمی‌شود.
7. شماره قسط در هر طرح یکتا است؛ مبلغ منفی قسط در درج و ویرایش با Trigger رد می‌شود.
8. Triggerها به دلیل محدودیت Parser در فایل `FinancialLedger.sq` نیستند؛ Migration و Installer منبع DDL آن‌ها هستند و باید هنگام ساخت دیتابیس تازه نصب شوند.
9. رکوردهای `VOIDED` در Payment و PaymentRefund و `VOIDED` در InstallmentCharge نهایی‌اند؛ فعال‌سازی مجدد رد می‌شود و اصلاح با رکورد جدید انجام می‌گیرد.
10. Allocation فقط تا سقف مانده باز مقصد پذیرفته می‌شود. افزودن REDUCE بعد از پرداخت و کاهش مبلغ قسط نیز با احتساب تخصیص‌های خالص قبلی اعتبارسنجی می‌شود.
11. `SqlDelightFinancialRefundRepository.recordConfirmedRefund`، رکورد Refund و تمام Reversalهای ارائه‌شده را در یک transaction ثبت می‌کند؛ شکست هر درج، کل عملیات را rollback می‌کند.

### موارد باز محصولی/معماری
1. وضعیت قدیمی isPaid با تأیید صریح کاربر به Payment تبدیل شود یا فقط برای نمایش نگهداری شود؟ تا زمان تعیین تکلیف، داده legacy وارد محاسبات قطعی نمی‌شود.
2. بازچینی برنامه پس از پرداخت‌های قبلی در کدام نسخه محصول ارائه شود؟ ScheduleRevision و InstallmentReplacement همچنان توسعه آینده‌اند.
3. پیوست‌های مالی در آینده فقط محلی بمانند یا پس از طراحی رمزنگاری و انتقال امن وارد بکاپ ابری شوند؟ تا آن زمان وارد بکاپ ابری نمی‌شوند.
4. همگام‌سازی آینده سرورمحور است یا مستقیم بین دستگاه‌ها؟ مدل cursor، تأیید Tombstone و حل تعارض باید با این تصمیم نهایی شود.
---

## جمع‌بندی

طرح بازنگری‌شده در نسخه ۵ شامل **۷ جدول هسته مالی**، **۲ جدول همگام‌سازی موجود**، **۸ جدول توسعه آینده** و **یک جدول موقت سازگاری مهاجرت** است. پنج جدول دفتر مالی، Viewهای مانده، Migrationهای افزایشی تا نسخه ۸، Triggerهای کنترل مانده/وضعیت و قیدهای یکتا/مرکب در SQLDelight پیاده‌سازی شده‌اند. Repository ثبت Refund تأییدشده و Reversalهای آن نیز در یک transaction اتمیک قرار دارد.

مجموعه آزمون SQLite اکنون ۲۸ آزمون دارد: Fixture کامل ۱۶ قسطی، N01 تا N18، آزمون چندطرحی، Migration تا نسخه ۸، کنترل بیش‌تخصیص مقصد، تخفیف پس از پرداخت، terminal بودن VOIDED، Repositoryهای ثبت Payment/Allocation/Charge و rollback تراکنش Refund. آزمون‌های SQLite تاریخی در CI شماره ۲۱۸ موفق شدند؛ CI شماره ۳۳۴ نیز Shared و هر دو Android Unit flavor را موفق اجرا کرد. CI مربوط به PR شماره ۸ در ۱ ژانویه ۲۰۲۷ هر دو Android Unit flavor را دوباره با موفقیت اجرا کرد. آزمون SQLCipher واقعی روی دستگاه Android همچنان مستقل و اجرا‌نشده است.

بخش هسته مالی دیتابیس تا نسخه ۸ پیاده‌سازی شده است. BackupData نسخه ۵ همه رکوردهای هسته را پوشش می‌دهد و Suiteهای مربوط در CI شماره ۳۳۴ موفق بوده‌اند. جریان‌های اصلی مالی از UI مستقیماً به `FinancialLedgerRepository` و Repository SQLDelight متصل شده‌اند؛ هیچ لایه UseCase مالی اضافه‌ای وجود ندارد. ایجاد چنین لایه‌ای یک انتخاب معماری جدید است و به‌طور خودکار در فهرست کارهای باقی‌مانده قرار ندارد. صفحه جزئیات، اصلاح تخصیص، Legacy، تقویم کامل، SQLCipher واقعی روی دستگاه، هم‌زمانی و Sync چنددستگاهی هنوز تکمیل‌شده محسوب نمی‌شوند.
