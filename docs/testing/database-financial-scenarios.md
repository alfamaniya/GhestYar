# سند آزمون سناریوهای مالی دیتابیس قسط‌یار

- **نوع سند:** Fixture مرجع، سناریوهای مثبت/منفی و گزارش آزمون
- **وضعیت در ۲۰۲۷-۰۱-۰۱:** Migration دیتابیس تا نسخه ۸؛ فایل آزمون SQLite اکنون ۲۸ آزمون و BackupDataTest پنج آزمون Android Unit دارد. اجرای CI مربوط به PR شماره ۸، هر دو Android Unit flavor را موفق کرده است. آزمون UI، رقابت چند writer و SQLCipher واقعی روی دستگاه Android هنوز جداگانه باقی‌اند.
- **سند مبنا:** [طراحی ساختار دیتابیس](../design/database-schema-design.md)
- **تاریخ محاسبه Fixture:** 1405/08/15
- **واحد مبالغ:** ریال؛ هر واحد ذخیره‌شده برای IRR یک ریال است.

> این سند داده واقعی کاربر نیست. شناسه‌ها، مبالغ و تراکنش‌ها ساختگی و فقط برای آزمون طراحی دیتابیس‌اند.

## ۱. محدوده و لایه‌های اعتبارسنجی

Fixture مرجع شامل یک طرح، ۱۶ قسط، پرداخت‌ها، تخصیص‌ها، برگشت‌ها، معکوس‌سازی‌ها و Chargeهاست.

نتایج این سند از سه لایه مستقل می‌آیند و نباید با هم اشتباه شوند:

1. **مدل محاسبات مرجع مستقل:** ۱۲ قاعده معتبر و ۱۴ ورودی نامعتبر را بررسی کرده است. این بررسی فقط سازگاری عددی مدل را می‌سنجد.
2. **سناریوهای رفتاری مستند:** جدول‌های T01 تا T20 بیست حالت مثبت و N01 تا N18 هجده ورودی نامعتبر مورد انتظار را تعریف می‌کنند.
3. **آزمون اجرایی SQLite:** فایل FinancialLedgerDatabaseTest.kt شامل ۲۸ آزمون است که SQL واقعی SQLite، Triggerها، Foreign Keyها، Migration و Repository اتمیک را با JdbcSqliteDriver در حافظه اجرا می‌کنند.

**مرز اعتبار:** موفقیت SQLite در حافظه، آزمون ارتقای دیتابیس رمزنگاری‌شده SQLCipher روی دستگاه Android، آزمون UI، Backup/Restore یا همگام‌سازی چنددستگاهی نیست.

## ۲. قرارداد واحد و تاریخ

- currencyCode برابر IRR است و هر واحد مبلغ در این سند یک ریال محسوب می‌شود.
- مسیر فعلی ورود مبلغ نیز مقدار را بدون تبدیل به Long تبدیل و ذخیره می‌کند و برچسب UI «ریال» است.
- هیچ تبدیل خودکار تومان/ریال انجام نمی‌شود؛ ذهنیت کاربران درباره داده‌های تاریخی از روی کد قابل تشخیص نیست و داده قدیمی نباید خودکار ضرب یا تقسیم شود.
- تاریخ Fixture شمسی و با قالب YYYY/MM/DD است.
- تاریخ مبنای وضعیت‌های سررسید 1405/08/15 است؛ اقساط ۱ تا ۸ سررسید شده‌اند و اقساط ۹ تا ۱۶ در آینده‌اند.

## ۳. طرح و اقساط مرجع

| ویژگی | مقدار |
|---|---|
| شناسه طرح | PLAN01 |
| ارز | IRR |
| تعداد اقساط | ۱۶ |
| مبلغ هر قسط | ۱۰٬۰۰۰٬۰۰۰ ریال |
| مجموع مبلغ پایه | ۱۶۰٬۰۰۰٬۰۰۰ ریال |
| اولین سررسید | 1405/01/10 |

| قسط | سررسید | سناریوی اصلی |
|---|---|---|
| I01 | 1405/01/10 | پرداخت کامل با یک تراکنش |
| I02 | 1405/02/10 | تکمیل با دو پرداخت |
| I03 | 1405/03/10 | پرداخت ناقص و مانده معوق |
| I04 | 1405/04/10 | دریافت سهم از پرداخت مشترک |
| I05 | 1405/05/10 | تکمیل با دو پرداخت |
| I06 | 1405/06/10 | قسط باز با جریمه افزایشی |
| I07 | 1405/07/10 | پرداخت‌نشده و سررسیدشده |
| I08 | 1405/08/10 | اصل قسط پرداخت‌شده و کارمزد باز |
| I09 | 1405/09/10 | تخفیف و پرداخت مبلغ تعدیل‌شده |
| I10 | 1405/10/10 | پرداخت زودهنگام و مانده تخصیص‌نیافته |
| I11 | 1405/11/10 | برگشت جزئی و مانده باز |
| I12 | 1405/12/10 | برگشت کامل |
| I13 | 1406/01/10 | Refund باطل‌شده |
| I14 | 1406/02/10 | Payment باطل‌شده |
| I15 | 1406/03/10 | اصلاح مقصد تخصیص |
| I16 | 1406/04/10 | Charge باطل‌شده |

## ۴. پرداخت‌ها

Fixture دارای **۱۵ Payment** است:

| پرداخت | مبلغ (ریال) | وضعیت | کاربرد |
|---|---:|---|---|
| P01 | 10,000,000 | CONFIRMED | تکمیل I01 |
| P02 | 4,000,000 | CONFIRMED | بخش اول I02 |
| P03 | 6,000,000 | CONFIRMED | تکمیل I02 |
| P04 | 3,000,000 | CONFIRMED | پرداخت ناقص I03 |
| P05 | 15,000,000 | CONFIRMED | ۱۰ میلیون I04 و ۵ میلیون I05 |
| P06 | 5,000,000 | CONFIRMED | تکمیل I05 |
| P07 | 8,000,000 | CONFIRMED | بخش اول I08 |
| P08 | 9,000,000 | CONFIRMED | پرداخت I09 پس از تخفیف |
| P09 | 12,000,000 | CONFIRMED | ۱۰ میلیون I10؛ یک میلیون از مازاد بعداً برگشت می‌خورد |
| P10 | 10,000,000 | CONFIRMED | پرداخت I11؛ چهار میلیون برگشت می‌خورد |
| P11 | 10,000,000 | CONFIRMED | پرداخت I12؛ تمام مبلغ برگشت می‌خورد |
| P12 | 10,000,000 | CONFIRMED | پرداخت I13؛ Refund مرتبط VOIDED است |
| P13 | 10,000,000 | VOIDED | پرداخت I14 که از محاسبات خارج است |
| P14 | 2,000,000 | CONFIRMED | ابتدا تخصیص اشتباه، سپس اصلاح مقصد |
| P15 | 4,000,000 | CONFIRMED | دو میلیون C_PLAN و دو میلیون تکمیل I08 |

جمع Paymentهای CONFIRMED برابر **۱۰۸٬۰۰۰٬۰۰۰ ریال** است؛ P13 با وضعیت VOIDED در جمع وارد نمی‌شود.

## ۵. تخصیص‌ها

Fixture دارای **۱۸ PaymentAllocation** است:

| تخصیص | پرداخت | مقصد | مبلغ (ریال) |
|---|---|---|---:|
| A01 | P01 | I01 | 10,000,000 |
| A02 | P02 | I02 | 4,000,000 |
| A03 | P03 | I02 | 6,000,000 |
| A04 | P04 | I03 | 3,000,000 |
| A05 | P05 | I04 | 10,000,000 |
| A06 | P05 | I05 | 5,000,000 |
| A07 | P06 | I05 | 5,000,000 |
| A08 | P07 | I08 | 8,000,000 |
| A09 | P08 | I09 | 9,000,000 |
| A10 | P09 | I10 | 10,000,000 |
| A11 | P10 | I11 | 10,000,000 |
| A12 | P11 | I12 | 10,000,000 |
| A13 | P12 | I13 | 10,000,000 |
| A14 | P13 | I14 | 10,000,000 |
| A15 | P14 | I08 | 2,000,000 |
| A16 | P14 | I15 | 2,000,000 |
| A17 | P15 | C_PLAN | 2,000,000 |
| A18 | P15 | I08 | 2,000,000 |

A15 یک تخصیص اشتباه تاریخی است. هنگام درج آن، I08 دو میلیون مانده باز داشته؛ بنابراین از مانده مقصد بیشتر نیست. سپس RV04 آن را معکوس می‌کند و A16 سهم را به I15 منتقل می‌کند. A18 بعداً دو میلیون از P15 را به I08 می‌دهد تا اصل آن تکمیل شود. A15 حذف نمی‌شود.

A14 از Payment باطل‌شده P13 است و در مانده مؤثر وارد نمی‌شود؛ اما سابقه آن باقی می‌ماند.

## ۶. برگشت‌ها و معکوس‌سازی‌ها

### PaymentRefund

| برگشت | Payment | مبلغ (ریال) | وضعیت | توضیح |
|---|---|---:|---|---|
| R01 | P10 | 4,000,000 | CONFIRMED | برگشت جزئی از تخصیص I11 |
| R02 | P11 | 10,000,000 | CONFIRMED | برگشت کامل تخصیص I12 |
| R03 | P12 | 5,000,000 | VOIDED | اثر مالی ندارد |
| R04 | P09 | 1,000,000 | CONFIRMED | برگشت از مبلغ تخصیص‌نیافته |

مجموع Refundهای CONFIRMED برابر **۱۵٬۰۰۰٬۰۰۰ ریال** است.

### PaymentAllocationReversal

| معکوس‌سازی | Allocation | Refund | مبلغ (ریال) | علت | اثر |
|---|---|---|---:|---|---|
| RV01 | A11 | R01 | 4,000,000 | REFUND | مؤثر |
| RV02 | A12 | R02 | 10,000,000 | REFUND | مؤثر |
| RV03 | A13 | R03 | 5,000,000 | REFUND | غیرمؤثر؛ Refund باطل است |
| RV04 | A15 | NULL | 2,000,000 | CORRECTION | مؤثر؛ اصلاح مقصد |

R04 از پول تخصیص‌نیافته P09 برگشت خورده است؛ برای آن Reversal لازم نیست. پس از این برگشت، P09 یک میلیون مانده تخصیص‌نیافته دارد.

## ۷. Chargeها

| شناسه | مقصد | نوع | اثر | مبلغ (ریال) | وضعیت |
|---|---|---|---:|---:|---|
| C06 | I06 | LATE_FEE | ADD | 1,000,000 | ACTIVE |
| C08 | I08 | FEE | ADD | 500,000 | ACTIVE |
| C09 | I09 | DISCOUNT | REDUCE | 1,000,000 | ACTIVE |
| C16 | I16 | FEE | ADD | 750,000 | VOIDED |
| C_PLAN | سطح طرح | FEE | ADD | 2,000,000 | ACTIVE |

A17 هزینه C_PLAN را کامل تسویه می‌کند. A18 اصل I08 را تکمیل می‌کند. C09 مبلغ اصل قابل مطالبه I09 را از ده به نه میلیون کاهش می‌دهد. C16 چون VOIDED است اثری بر تعهد ندارد.

## ۸. مانده مورد انتظار قسط‌ها

مانده اصل از مبلغ پایه، REDUCEهای فعال و تخصیص مستقیم خالص محاسبه می‌شود. Chargeهای ADD جداگانه و با chargeId محاسبه می‌شوند.

| قسط | مانده اصل (ریال) | مانده Charge (ریال) | توضیح |
|---|---:|---:|---|
| I01 | 0 | 0 | تسویه کامل |
| I02 | 0 | 0 | تسویه با دو پرداخت |
| I03 | 7,000,000 | 0 | ناقص و معوق |
| I04 | 0 | 0 | تسویه از پرداخت مشترک |
| I05 | 0 | 0 | تسویه با دو تراکنش |
| I06 | 10,000,000 | 1,000,000 | اصل و جریمه باز |
| I07 | 10,000,000 | 0 | پرداخت‌نشده و معوق |
| I08 | 0 | 500,000 | اصل تسویه، کارمزد باز |
| I09 | 0 | 0 | تسویه پس از تخفیف |
| I10 | 0 | 0 | پرداخت زودهنگام |
| I11 | 4,000,000 | 0 | ناقص پس از برگشت جزئی |
| I12 | 10,000,000 | 0 | برگشت کامل |
| I13 | 0 | 0 | Refund باطل‌شده نادیده گرفته می‌شود |
| I14 | 10,000,000 | 0 | Payment VOIDED نادیده گرفته می‌شود |
| I15 | 8,000,000 | 0 | پرداخت جزئی پس از اصلاح مقصد |
| I16 | 10,000,000 | 0 | Charge باطل‌شده نادیده گرفته می‌شود |

در تاریخ مبنا، I01 تا I08 سررسید شده‌اند. I03، I06 و I07 مانده معوق دارند. I09 تا I16 هنوز سررسید نشده‌اند؛ پرداخت زودهنگام به معنی تغییر تاریخ سررسید نیست.

## ۹. تطبیق جمع‌های مالی

| شاخص | مبلغ (ریال) |
|---|---:|
| مجموع ۱۶ قسط پایه | 160,000,000 |
| Chargeهای ADD فعال (C06 + C08 + C_PLAN) | +3,500,000 |
| Charge کاهنده فعال (C09) | -1,000,000 |
| تعهد کل پس از تعدیلات | **162,500,000** |
| Paymentهای CONFIRMED | 108,000,000 |
| Refundهای CONFIRMED | -15,000,000 |
| خالص پرداخت واقعی | **93,000,000** |
| تخصیص خالص به اصل اقساط | 90,000,000 |
| تخصیص خالص به هزینه سطح طرح | 2,000,000 |
| کل تخصیص خالص | **92,000,000** |
| مانده تخصیص‌نیافته P09 | **1,000,000** |
| مانده تعهد طرح | **70,500,000** |

روابط مرجع:

~~~text
خالص پرداخت = تخصیص خالص + مانده تخصیص‌نیافته
93,000,000 = 92,000,000 + 1,000,000

مانده تعهد = کل تعهد - تخصیص خالص
70,500,000 = 162,500,000 - 92,000,000
~~~

تفکیک مانده:
- مانده اصل اقساط: ۶۹٬۰۰۰٬۰۰۰ ریال
- مانده Chargeهای افزایشی: ۱٬۵۰۰٬۰۰۰ ریال
- مانده Charge سطح طرح: صفر
- جمع: ۷۰٬۵۰۰٬۰۰۰ ریال

مانده تخصیص‌نیافته P09 مالک هیچ طرحی نیست و تا ثبت Allocation جدید از مانده هیچ طرحی کم نمی‌شود.

## ۱۰. سناریوهای مثبت T01 تا T20

این سناریوها رفتارهای مورد انتظار طراحی را فهرست می‌کنند؛ هر ردیف الزاماً یک تست مستقل هم‌نام نیست:

| کد | رفتار |
|---|---|
| T01 | Payment واحد، قسط را کامل تسویه کند |
| T02 | دو Payment یک قسط را کامل کنند |
| T03 | Payment ناقص، مانده قسط را حفظ کند |
| T04 | یک Payment میان دو قسط تقسیم شود |
| T05 | یک قسط با چند Payment تکمیل شود |
| T06 | Charge افزایشی به مانده طرح اضافه شود |
| T07 | قسط سررسیدشده با مانده مثبت معوق بماند |
| T08 | Charge سطح طرح مستقل از قسط محاسبه شود |
| T09 | REDUCE مبلغ پایه را کاهش دهد |
| T10 | مبلغ اضافه به‌صورت تخصیص‌نیافته روی Payment بماند |
| T11 | Refund جزئی، تخصیص خالص را کاهش دهد |
| T12 | Refund کامل، تخصیص را خنثی کند |
| T13 | Refund باطل‌شده بر مانده اثر نگذارد |
| T14 | Payment باطل‌شده از محاسبات خارج شود |
| T15 | تخصیص اشتباه با Reversal و Allocation جدید اصلاح شود |
| T16 | Charge سطح طرح با chargeId پرداخت شود |
| T17 | Charge باطل‌شده به تعهد اضافه نشود |
| T18 | Refund از مبلغ تخصیص‌نیافته بدون Reversal انجام شود |
| T19 | پرداخت زودهنگام، تاریخ سررسید را تغییر ندهد |
| T20 | یک Payment به چند طرح هم‌ارز تخصیص یابد |

## ۱۱. سناریوهای منفی N01 تا N18

| کد | ورودی نامعتبر | رفتار مورد انتظار |
|---|---|---|
| N01 | Payment با مبلغ صفر | رد |
| N02 | Allocation با مبلغ صفر یا منفی | رد |
| N03 | مبلغ پایه قسط منفی | رد |
| N04 | پر بودن هم‌زمان دو مقصد Allocation | رد |
| N05 | خالی بودن هر دو مقصد Allocation | رد |
| N06 | ارز Payment و طرح ناسازگار | رد |
| N07 | تخصیص بیشتر از مبلغ خالص Payment | رد |
| N08 | Refund بیشتر از مبلغ Payment | رد |
| N09 | Reversal مؤثر بیشتر از Allocation اصلی | رد |
| N10 | reasonCode=REFUND بدون refundId | رد |
| N11 | Refund متعلق به Payment دیگر | رد |
| N12 | قسط/Charge متعلق به طرح دیگر | رد |
| N13 | شماره قسط تکراری در یک طرح | رد |
| N14 | idempotencyScope + idempotencyKey تکراری | رد |
| N15 | حذف طرح دارای سابقه مالی | رد |
| N16 | REDUCE بیشتر از مبلغ قابل کاهش | رد |
| N17 | تخصیص مستقیم به Charge از نوع REDUCE | رد |
| N18 | باطل‌کردن Payment در حضور Refund تأییدشده | رد |

## ۱۲. وضعیت Legacy

مهاجرت وضعیت قدیمی isPaid نباید Payment ساختگی بسازد:

1. مقدار قدیمی در LegacyInstallmentPaymentState حفظ می‌شود.
2. تا زمان تعیین تکلیف، وضعیت با عنوانی مانند «وضعیت قدیمی؛ جزئیات پرداخت ثبت نشده» قابل تشخیص است.
3. در نبود تاریخ، روش یا سند معتبر، این اطلاعات ساخته نمی‌شوند.
4. فقط پس از تصمیم و تأیید صریح، می‌توان Payment با source=LEGACY_CONFIRMED ایجاد کرد؛ paymentDate در نبود مدرک NULL می‌ماند.
5. در صورت رد یا عدم تأیید، Legacy حفظ می‌شود و وارد محاسبات قطعی پرداخت نمی‌شود.

## ۱۳. آزمون‌های اجرایی SQLite

فایل shared/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/database/FinancialLedgerDatabaseTest.kt شامل این ۲۴ آزمون است:

1. activeDiscountAndAddChargeAreCalculatedSeparately
2. twoPaymentsCanCompleteOneInstallment
3. partialRefundAndItsReversalRestoreInstallmentBalance
4. reversalLinkedToVoidedRefundIsIgnored
5. voidedPaymentAllocationIsExcludedFromBalances
6. unallocatedPaymentBalanceStaysOnPaymentAndDoesNotReducePlanDebt
7. onePaymentCanBeAllocatedAcrossPlansWithSameCurrency
8. rejectsAllocationToInstallmentOwnedByAnotherPlan
9. rejectsCurrencyMismatchAndOverAllocation
10. rejectsDuplicateIdempotencyKeyAndOverDiscount
11. rejectsAllocationToReductionChargeAndRefundAbovePayment
12. financialHistoryPreventsPlanDeletion
13. completeSixteenInstallmentFixtureMatchesReferenceTotals
14. rejectsVoidingPaymentWhileConfirmedRefundExists
15. rejectsNonPositivePaymentAndAllocationAmounts
16. rejectsNegativeInstallmentAmountAndDuplicateSequence
17. rejectsAllocationWithBothOrNeitherDestination
18. rejectsOverReversalRefundWithoutReferenceAndCrossPaymentRefundLink
19. rejectsAllocationsBeyondInstallmentAndChargeOutstandingBalances
20. rejectsReductionAddedAfterPaymentWhenItWouldMakeBalanceNegative
21. voidedFinancialRecordsCannotBeReactivated
22. confirmedRefundAndAllocationReversalsCommitTogether
23. failedRefundReversalRollsBackTheEntireTransaction
24. migrationPreservesLegacyPaidStateWithoutCreatingPayment
25. financialRepositoryRecordsPaymentAndAllocationAtomically
26. financialRepositoryRejectsOverAllocationAndNonConfirmedPayment
27. financialRepositoryAddsAndVoidsChargeWithoutDeletingHistory
28. financialRepositoryReadModelsReflectPersistedBalances

Fixture دیتابیس تازه، FinancialLedgerTriggerInstaller.install را صریحاً اجرا می‌کند. آزمون Migration، schema نسخه ۵ را با JDBC SQLite در حافظه می‌سازد و تا نسخه ۸ ارتقا می‌دهد؛ حفظ Legacy، نبود Payment ساختگی و فعال‌بودن guard مانده مقصد پس از Migration بررسی می‌شوند.

## ۱۴. نتیجه CI نسخه ۷

اجرای CI شماره **۲۱۸** با شناسه 52833962955 روی Commit زیر در ۳۰ دسامبر ۲۰۲۶ با نتیجه SUCCESS پایان یافت:

~~~text
0826b8c000e604b1ce8be1e44310bf7e283ea8b2
~~~

نتیجه Jobها:
- اجرای :shared:testDebugUnitTest: موفق؛ هر ۲۴ آزمون موفق شدند.
- ساخت APK امضاشده stagingDebug: موفق.
- ساخت APK امضاشده productionDebug: موفق.
- بررسی Application ID و گواهی امضا: موفق.

مشخصات تأییدشده:
- Application ID هر دو: com.alfamaniya.ghestyar
- Version name/code: 0.1.0 / 2
- نام Staging: «قسط‌یار (تست)»
- نام Production: «قسط‌یار»
- SHA-256 گواهی مشترک: c83331d0848952443ea68bc6b9448c5b7fe50d57d30f50328b9e675fe7a7c785
- SHA-1 گواهی مشترک: 15814ffd344e272549c4c31830fbc6aa5e6c2ebf
- SHA-256 APK تست: 17ad778541e75e2ced8f62a1efe6772a521f32a74e730f18c8f7da5e7a2bc839
- SHA-256 APK تولیدی Debug: 584f6e541c54213e28a3a150be48d98c5b1aa2d79c630e2ce8ed4a442a2d2f08

این خروجی‌ها APK امضاشده Debug هستند. Release یا AAB ساخته/منتشر نشده است. فهرست Artifactهای این اجرا خالی بود؛ بنابراین APKها برای دانلود در GitHub Actions بارگذاری نشده‌اند.

## ۱۵. کارهای باقیمانده

1. **هم‌زمانی:** آزمون چند writer برای تخصیص، Refund و Reversal؛ بررسی قفل، retry و جلوگیری از عملیات تکراری.
2. **SQLCipher روی Android:** آزمون Instrumented مسیر واقعی دیتابیس رمزنگاری‌شده نسخه ۶ به ۸ و حفظ داده‌ها را می‌سنجد؛ اجرای موفق روی دستگاه Android هنوز ثبت نشده است.
3. **لایه محصول مالی:** مدل دامنه و Repositoryهای SQLDelight برای Payment، Allocation، Charge و Refund پیاده‌سازی شده‌اند؛ مسیر اجرایی UI مستقیماً به `FinancialLedgerRepository` وصل است. هیچ UseCase مالی در `domain/usecase` وجود ندارد؛ کارهای باقی‌مانده شامل اصلاح/جابجایی تخصیص، تاریخچه تفصیلی و تکمیل سناریوهای UI است و ایجاد UseCase مالی الزامی‌بودن مستقل ندارد.
4. **Backup/Restore مالی:** BackupData نسخه ۵ و suite Android Unit round-trip/خرابی/rollback اضافه شده‌اند و در CI شماره ۳۳۴ اجرا شده‌اند؛ تست واقعی SQLCipher/Restore روی دستگاه، UI دستی و سناریوهای خارجی باقی است.
5. **Legacy UI:** نمایش، تأیید یا رد صریح وضعیت‌های قدیمی بدون Payment ساختگی.
6. **رابط مالی:** تاریخچه، تخصیص دستی/خودکار با بازبینی، پرداخت جزئی، Refund، تفکیک مانده اصل و Charge و اصلاح نمایش وضعیت سررسید.
7. **Sync:** پیاده‌سازی و آزمون واقعی Outbox/Tombstone روی چند دستگاه، idempotency و حل تعارض.

## ۱۴.۱ نتیجه به‌روزرسانی CI شماره ۳۳۴

CI شماره ۳۳۴، همراه با اصلاح Guard امضای Android، موارد زیر را به‌صورت موفق اجرا کرده است:

- `:shared:testDebugUnitTest`؛
- `:composeApp:testStagingDebugUnitTest`؛
- `:composeApp:testProductionDebugUnitTest`؛
- ساخت و بررسی APKهای Debug Staging و Production.

این نتیجه تصدیق می‌کند که suite `BackupDataTest` بدون Emulator روی هر دو flavor قابل اجرا و سبز بوده است، اما نبودن ابزار Gradle در محیط محلی همچنان گزارش ثبت شده را جایگزین آزمون‌های واقعی دستگاه نمی‌کند.


## ۱۴.۲ شواهد اجرای جاری در ۱ ژانویه ۲۰۲۷

- [CI مربوط به PR شماره ۸](https://github.com/alfamaniya/GhestYar/actions/runs/53156417004) موفق شد و هر دو Task یعنی `:composeApp:testStagingDebugUnitTest` و `:composeApp:testProductionDebugUnitTest` را اجرا کرد.
- [Android Test APK](https://github.com/alfamaniya/GhestYar/actions/runs/53157050491) موفق شد؛ Shared Unit اجرا شد، APK Staging Debug با Keystore رسمی ساخته و بررسی شد و Artifact بارگذاری شد.
- [Android Signed Draft Release](https://github.com/alfamaniya/GhestYar/actions/runs/53157069981) موفق شد؛ Shared Unit و ساخت Production Release APK/AAB و بررسی امضا/هویت موفق بودند. این Workflow Android Unit را اجرا نمی‌کند.
- [CI push روی main](https://github.com/alfamaniya/GhestYar/actions/runs/53156884874) به علت نبودن `[run ci]` در پیام Commit، `skipped` شد؛ این به معنی شکست آزمون نیست.
- اجرای Release یک Draft برای `v0.1.0` ایجاد کرده است؛ Draft عمومی نیست و نباید با تأیید آزمون‌های SQLCipher روی دستگاه اشتباه گرفته شود.

## ۱۶. تست‌های بکاپ و بازیابی نسخه ۵

یک suite در `composeApp/src/androidUnitTest/kotlin/com/alfamaniya/ghestyar/backup/BackupDataTest.kt` برای رفتار واقعی `BackupData` اضافه شده است:

- round-trip Fixture جامع شامل Plan، قسط، Payment، تخصیص چند مقصدی، Charge ADD، تخفیف REDUCE، Refund، Allocation Reversal و Legacy state؛
- JSON خراب و حفظ داده موجود؛
- شناسه تکراری و حفظ داده موجود؛
- مرجع Foreign Key نامعتبر و حفظ داده موجود؛
- مانده مالی منفی و حفظ داده موجود.

این suite فقط وقتی اجرای موفق تثبیت می‌کند که همان تست‌های Jdbc SQLite و Oracleهای مانده سبز شوند؛ وجود فایل تست به معنی نتیجه آزمون موفق نیست. GitHub Actions هر دو Task Android Unit `:composeApp:testStagingDebugUnitTest` و `:composeApp:testProductionDebugUnitTest` را بدون Emulator اجرا می‌کند.

---

## جمع‌بندی

Fixture مرجع شامل ۱۶ قسط، ۱۵ Payment، **۱۸ Allocation**، ۴ Refund، ۴ Reversal و ۵ Charge است. محاسبات مرجع برابرند با: تعهد کل ۱۶۲٬۵۰۰٬۰۰۰ ریال، خالص پرداخت ۹۳٬۰۰۰٬۰۰۰ ریال، تخصیص خالص ۹۲٬۰۰۰٬۰۰۰ ریال، اعتبار تخصیص‌نیافته ۱٬۰۰۰٬۰۰۰ ریال و مانده تعهد ۷۰٬۵۰۰٬۰۰۰ ریال.

اجرای تاریخی CI شماره ۲۱۸ تأیید می‌کند که ۲۴ آزمون SQLite و ساخت APKهای Staging/Production Debug همراه بررسی هویت/گواهی امضا موفق بوده‌اند. این موفقیت تاریخی را با CI شماره ۳۳۴ تفکیک کنید: CI ۳۳۴ علاوه بر آزمون‌های Shared، هر دو Android Unit Task، suite BackupData و ساخت/بررسی APKهای دو flavor را موفق کرده است. هیچ کدام از این اجراها، آزمون SQLCipher واقعی روی دستگاه، تکمیل UI مالی، جریان کامل Legacy یا Sync چنددستگاهی را ثابت نمی‌کنند.
