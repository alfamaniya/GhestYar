# سند قابلیت: پلتفرم، معماری پایه و ساخت نسخه‌ها

> **سند مرجع این بخش** — تصمیم‌های فناوری، ماژول‌ها، ساخت APK، امضا، CI و مسیر پلتفرم‌های آینده در همین فایل ثبت می‌شوند.
> آخرین بازبینی: ۲۰۲۶-۱۲-۲۹

## فناوری و معماری پایه
- Kotlin Multiplatform و Compose Multiplatform.
- نسخه فعلی برای Android توسعه داده می‌شود؛ iOS برای مرحله آینده است.
- ماژول‌های Gradle اصلی: `composeApp` و `shared`.
- SQLDelight برای پایگاه داده محلی مشترک انتخاب شده است.
- منطق مشترک در commonMain و اتصال‌های اختصاصی سیستم‌عامل در source set بومی نگهداری شوند.

> **مرجع وضعیت اجرایی:** بخش‌های معماری پیشنهادی و چک‌لیست‌های تاریخی پایین‌تر، تصمیم‌ها/طرح‌های اولیه را حفظ می‌کنند و نباید به‌عنوان توصیف وضعیت اجرایی امروز خوانده شوند. وضعیت واقعی و تأییدشده در بررسی ۲۰۲۶-۱۲-۲۸ در بخش «وضعیت فعلی صحت‌سنجی‌شده» ثبت شده است.

## وضعیت فعلی صحت‌سنجی‌شده — ۲۰۲۶-۱۲-۲۸

### ساختار و پلتفرم
- شاخه بررسی‌شده `main` و HEAD مبنا `0e1d902567af88429f058111cd97915ac21b51f0` است.
- فایل `settings.gradle.kts` فقط دو ماژول `:composeApp` و `:shared` را include می‌کند.
- هر دو فایل Gradle ماژول‌ها فقط `androidTarget()` را فعال می‌کنند. در درخت جاری، source set یا target اجرایی iOS، driver پایگاه داده iOS و فایل‌های `iosMain` وجود ندارند؛ iOS در حد مسیر توسعه آینده است.
- در `shared`، مدل‌ها، قراردادها، Use Caseها، منطق تاریخ، SQLDelight و تست‌های مشترک قرار دارند. `composeApp` رابط Compose، ریشه برنامه، ناوبری و اتصال‌های Android از جمله Drive و WorkManager را در بر می‌گیرد.
- SQLDelight با نسخه ۲.۰.۲ استفاده می‌شود. schema در `shared/src/commonMain/sqldelight` قرار دارد و driver واقعی فعلی در Android از `AndroidSqliteDriver` و دیتابیس `ghestyar.db` ساخته می‌شود.
- source setهای قابل مشاهده در دو ماژول شامل `commonMain`، `commonTest` و `androidMain` هستند؛ تست‌های موجود در `shared/src/commonTest` شامل `JalaliDateTest` و `InstallmentUseCasesTest` است. تست Compose/Android جداگانه در درخت جاری مشاهده نشد.

### نسخه‌ها و تنظیمات ساخت
- نسخه‌های پلاگین در `build.gradle.kts`: Kotlin و Compose Compiler Plugin برابر ۲.۱.۲۱، Android Gradle Plugin برابر ۸.۱۰.۱، Compose Multiplatform برابر ۱.۸.۲ و SQLDelight برابر ۲.۰.۲.
- Workflow نسخه Gradle برابر ۸.۱۴.۳ و JDK برابر ۱۷ را نصب می‌کند.
- تنظیمات Android در `composeApp/build.gradle.kts`: namespace و applicationId برابر `com.alfamaniya.ghestyar`، compileSdk=36، targetSdk=35، minSdk=24؛ مقادیر نسخه از `gradle.properties` خوانده می‌شوند: `ghestyar.versionName=0.1.0` و `ghestyar.versionCode=1`.
- `versionName` با الگوی Semantic Versioning اعتبارسنجی می‌شود (سه بخش عددی اجباری و پسوندهای معتبر prerelease/build metadata اختیاری‌اند). `versionCode` باید عدد صحیح مثبت باشد. این دو مقدار در یک محل مرکزی نگهداری می‌شوند و Gradle در صورت مقدار نامعتبر، پیکربندی را متوقف می‌کند.

### استاندارد نسخه‌بندی برنامه — مرحله دوم
- قالب نسخه محصول: `MAJOR.MINOR.PATCH` مطابق Semantic Versioning 2.0.0.
- افزایش MAJOR برای تغییر ناسازگار، MINOR برای قابلیت جدید سازگار و PATCH برای اصلاح سازگار/رفع باگ است.
- نسخه‌های پیش‌انتشار می‌توانند پسوندی مانند `-alpha.1`، `-beta.1` یا `-rc.1` داشته باشند؛ metadata ساخت با `+...` قابل درج است.
- `versionCode` شناسه عددی مستقل Android است؛ در هر انتشار قابل نصب جدید باید از مقدار انتشار قبلی بزرگ‌تر باشد و هرگز تکرار یا کاهش نیابد. مقدار فعلی خط مبنا ۱ است.
- این توضیح مربوط به دامنه مرحله دوم است: در آن مرحله فقط منبع مرکزی و اعتبارسنجی Gradle اضافه شد. گردش Git Tag و GitHub Draft Release در مرحله چهارم در ادامه همین سند ثبت شده است؛ افزایش خودکار نسخه، امضای انتشار و اعلان درون‌برنامه‌ای همچنان مراحل بعدی‌اند.

- تنظیمات Java source/target برابر ۱۷ و core library desugaring فعال است.
- در مخزن فایل Gradle Wrapper (`gradlew` و `gradle/wrapper/gradle-wrapper.properties`) مشاهده نشد؛ Workflow از Gradle نصب‌شده با `gradle/actions/setup-gradle@v6` استفاده می‌کند. بنابراین دستور محلی مبتنی بر `./gradlew` در وضعیت فعلی قابل استناد نیست.

### امضای APK و GitHub Actions
- فایل `.github/workflows/android-apk.yml` فقط با `workflow_dispatch` اجرا می‌شود؛ push و pull request به‌تنهایی ساخت APK را آغاز نمی‌کنند.
- Workflow ابتدا keystore را از Secret با نام `GHESYAR_DEBUG_KEYSTORE_BASE64` بازیابی می‌کند، سپس `:shared:testDebugUnitTest` را اجرا و بعد `:composeApp:assembleDebug` را می‌سازد.
- ساخت APK به سه متغیر `GHESYAR_DEBUG_STORE_PASSWORD`، `GHESYAR_DEBUG_KEY_ALIAS` و `GHESYAR_DEBUG_KEY_PASSWORD` نیاز دارد. مقادیر این Secrets نباید در مخزن یا مستندات ثبت شوند.
- APK خروجی به `GhestYar.apk` تغییر نام می‌دهد؛ امضا با `apksigner`، alignment با `zipalign` و مشخصات Manifest با `aapt` بررسی می‌شوند. Artifact با نام `GhestYar` و نگهداری ۱۴ روز بارگذاری می‌شود.
- در پیکربندی Gradle، امضای ثابت debug فقط وقتی به build متصل می‌شود که هر سه مقدار رمز/alias بالا موجود باشند؛ درخواست assemble/bundle بدون آن‌ها با خطای روشن متوقف می‌شود.
- برای HEAD مبنای این بررسی، Workflow run با eventهای `workflow_dispatch` یا `push` یافت نشد؛ بنابراین در این مرحله Build یا تست CI موفق اعلام نمی‌شود.

### مغایرت‌ها و توضیحات تاریخی
- بخش قدیمی «Platform» که Android Calendar Provider، انتخاب تقویم و ثبت رویداد ساعت ۰۷:۰۰ را به‌عنوان معماری اجرایی پیشنهاد می‌کند، با تصمیم استقلال تقویم و تقویم داخلی فعلی منسوخ است؛ این جریان در سورس جاری وجود ندارد.
- بخش «آزمون‌ها» و فهرست «خارج از محدوده MVP» پایین‌تر، برنامه/پیشنهاد اولیه را نشان می‌دهند، نه وضعیت فعلی: Google Drive اکنون پیاده‌سازی شده و تست‌های واقعی موجود به دو فایل تست مشترک یادشده محدودند.
- اشاره تاریخی به نام artifact `ghestyar-debug-apk` با Workflow فعلی منطبق نیست؛ نام فعلی artifact برابر `GhestYar` است.
- این بررسی صرفاً ساختار و پیکربندی را از فایل‌ها تطبیق داده است؛ موفقیت ساخت، اعتبار امضای کلیدهای Secret، نصب/به‌روزرسانی روی دستگاه و سازگاری کامل KMP/iOS را اثبات نمی‌کند.


## تصمیم‌های مرتبط
## ۲۱. مسیر چندسکویی محصول و فناوری — تأییدشده
- نسخه نخست قسط‌یار فقط برای سیستم‌عامل Android توسعه و عرضه می‌شود.
- معماری فنی از ابتدا باید امکان توسعه نسخه iOS در آینده را فراهم کند؛ پشتیبانی و انتشار iOS جزو محدوده MVP نیست.
- فناوری منتخب Kotlin Multiplatform و Compose Multiplatform است.
- منطق دامنه، قواعد محاسبه اقساط، اعتبارسنجی و مدل‌های مستقل از سیستم‌عامل تا حد امکان در بخش مشترک نگهداری می‌شوند.
- قابلیت‌های وابسته به سیستم‌عامل، از جمله تقویم، مجوزها و سرویس‌های پس‌زمینه، پشت رابط‌های مشخص قرار می‌گیرند و برای هر سیستم‌عامل پیاده‌سازی بومی جداگانه خواهند داشت.
- اشتراک‌گذاری رابط کاربری با Compose Multiplatform هدف معماری است؛ جزئیات سازگاری هر صفحه و وابستگی‌ها در طراحی فنی بررسی می‌شود.
- توسعه iOS در مرحله‌ای جداگانه و پس از تکمیل و تثبیت نسخه Android برنامه‌ریزی خواهد شد.




## ۳۰. تصمیم‌های معماری پایه و ذخیره مبالغ — تأییدشده
- ساختار پروژه در وضعیت فعلی دو ماژول Gradle اصلی دارد: `composeApp` برای رابط کاربری/ورود برنامه و `shared` برای منطق و داده‌های مشترک.
- داخل هر ماژول، فایل‌ها و پوشه‌ها بر اساس قابلیت و مسئولیت تفکیک می‌شوند؛ ایجاد ماژول Gradle جدید فقط در صورت وجود نیاز فنی یا مرز مسئولیت مستقل انجام می‌شود.
- SQLDelight برای پایگاه داده محلی مشترک Kotlin Multiplatform انتخاب شده است؛ driver Android در MVP و driver iOS در مرحله توسعه iOS افزوده می‌شود.
- اطلاعات اقساط به‌صورت محلی و بدون وابستگی به اینترنت نگهداری می‌شوند.
- مبالغ به‌صورت عدد صحیح در کوچک‌ترین واحد قابل ثبت برای ارز مربوط ذخیره می‌شوند و کد ارز جداگانه نگهداری می‌شود؛ استفاده از Float/Double برای ذخیره مبلغ مجاز نیست.
- قالب‌بندی و نمایش مبلغ بر اساس قواعد ارز انجام می‌شود و نباید دقت مقدار ذخیره‌شده را تغییر دهد.



## D-029 — ساختار دو ماژول اصلی
**وضعیت:** تأییدشده  
**تصمیم:** ساختار Gradle پروژه در نسخه فعلی بر پایه دو ماژول اصلی خواهد بود: `composeApp` برای رابط کاربری و نقطه ورود برنامه، و `shared` برای منطق و داده‌های مشترک چندسکویی. داخل هر ماژول، فایل‌ها و پوشه‌ها بر اساس قابلیت و مسئولیت تفکیک می‌شوند. ایجاد ماژول Gradle مستقل دیگر فقط در صورت وجود مرز مسئولیت یا نیاز فنی واقعی انجام می‌شود.  
**دلیل:** این ساختار تعادل مناسبی بین توسعه‌پذیری و سادگی نگهداری ایجاد می‌کند و از پیچیدگی زودهنگام جلوگیری می‌کند.



## D-030 — انتخاب SQLDelight برای پایگاه داده محلی
**وضعیت:** تأییدشده  
**تصمیم:** SQLDelight برای پایگاه داده محلی مشترک Kotlin Multiplatform انتخاب می‌شود. در نسخه Android از driver مخصوص Android استفاده خواهد شد و در مرحله توسعه iOS، driver سازگار iOS افزوده می‌شود.  
**دلیل:** حتی با حجم داده کم، مدل رابطه‌ای، پرس‌وجوهای ساختاریافته، یکپارچگی داده، مدیریت schema و مسیر توسعه چندسکویی برای قسط‌یار مفیدتر از ذخیره‌سازی ساده فایل JSON است. عملیات اصلی پایگاه داده باید کاملاً آفلاین باشد.



## معماری سطح سیستم
> هر بخش قدیمی این معماری که اتصال تقویم Android یا Google Calendar را به‌عنوان مسیر اجرایی پیشنهاد می‌کند، با تصمیم استقلال تقویم D-039 جایگزین شده است. جزئیات جاری در سند تقویم داخلی ثبت می‌شود.

## ۱. اهداف معماری
- توسعه نسخه نخست فقط برای Android.
- افزودن iOS در آینده بدون بازنویسی منطق اصلی اقساط.
- جداسازی رابط کاربری، منطق کسب‌وکار، ذخیره‌سازی و اتصال به امکانات سیستم‌عامل.
- کارکرد اصلی بدون اینترنت.
- ماژولار بودن قابلیت‌ها و امکان آزمون مستقل قواعد تاریخ شمسی و تولید اقساط.



## ۲. فناوری پایه پیشنهادی
- زبان: Kotlin.
- منطق و مدل‌های مستقل از سیستم‌عامل: Kotlin Multiplatform.
- رابط کاربری: Compose Multiplatform؛ در MVP فقط خروجی Android فعال می‌شود.
- الگوی رابط: جریان یک‌طرفه داده (UI State و UI Events) با ViewModel.
- تزریق وابستگی در نسخه اول: ساخت دستی وابستگی‌ها تا زمانی که پیچیدگی پروژه استفاده از کتابخانه DI را توجیه کند.
- ذخیره‌سازی محلی مشترک: SQLDelight (تصمیم تأییدشده D-030) با driver مخصوص هر پلتفرم.
- تاریخ و زمان: مدل مستقل از UI و منطقه زمانی؛ کتابخانه تاریخ/زمان و راهکار تبدیل جلالی پس از آزمون سازگاری KMP قطعی می‌شود.



## ۳. لایه‌ها و مسئولیت‌ها

### Presentation — رابط کاربری
- صفحه فهرست مجموعه‌های اقساط
- صفحه افزودن/ویرایش مشخصات مجموعه اقساط
- صفحه فهرست اقساط تولیدشده و ویرایش آن‌ها
- اجزای مشترک فرم، ورودی مبلغ، انتخاب تاریخ شمسی و نمایش خطا
- مدیریت وضعیت صفحه و رویدادهای کاربر
- بدون دسترسی مستقیم به پایگاه داده یا Android Calendar API

### Domain — منطق اصلی و مستقل
- مدل‌های InstallmentPlan و Installment
- اعتبارسنجی فیلدهای فرم
- تولید اقساط ماهانه بر اساس تاریخ شروع و تعداد
- قاعده انتقال روز ناموجود به آخرین روز همان ماه
- ویرایش مستقل تاریخ و مبلغ هر قسط
- موارد کاربرد (Use Cases) و قراردادهای Repository و CalendarEventWriter
- بدون وابستگی به Compose، Android SDK یا APIهای iOS

### Data — ذخیره‌سازی و پیاده‌سازی Repository
- نگهداری محلی مجموعه‌ها و اقساط
- پیاده‌سازی قراردادهای Repository
- نگهداری شناسه رویداد تقویم مرتبط با هر قسط، پس از ایجاد موفق رویداد
- تبدیل مدل دامنه به مدل پایگاه داده
- مدیریت نسخه schema و مهاجرت پایگاه داده

### Platform — اتصال به سیستم‌عامل
- پیاده‌سازی Android برای ایجاد رویداد تقویم و درخواست مجوز لازم
- دریافت فهرست تقویم‌های قابل‌نوشتن و در دسترس از Android Calendar Provider و نمایش آن‌ها برای انتخاب صریح تقویم مقصد توسط کاربر در هر عملیات ثبت
- تبدیل تاریخ و ساعت رویداد به مقادیر مناسب API تقویم اندروید با رعایت منطقه زمانی دستگاه؛ زمان رویداد ساعت ۰۷:۰۰ محلی است
- در آینده پیاده‌سازی EventKit برای iOS پشت همان قرارداد مشترک
- هیچ API بومی نباید وارد منطق Domain شود.



## ۴. ساختار پیشنهادی مخزن کد

ساختار زیر نقطه شروع پیشنهادی است؛ جزئیات Gradle و نام packageها پس از تأیید تثبیت می‌شود.

    GhestYar/
    ├── composeApp/
    │   └── src/
    │       ├── commonMain/kotlin/.../
    │       │   ├── app/                 # ریشه UI و مسیریابی
    │       │   ├── core/ui/             # اجزای بصری مشترک
    │       │   └── feature/
    │       │       ├── plans/           # فهرست مجموعه‌های اقساط
    │       │       ├── planform/        # افزودن/ویرایش مجموعه
    │       │       └── installments/    # فهرست و ویرایش اقساط
    │       ├── androidMain/kotlin/.../  # نقطه ورود و اتصال Android
    │       └── iosMain/kotlin/.../      # در مرحله iOS فعال می‌شود
    ├── shared/
    │   └── src/
    │       ├── commonMain/kotlin/.../
    │       │   ├── domain/
    │       │   │   ├── model/
    │       │   │   ├── validation/
    │       │   │   ├── usecase/
    │       │   │   └── repository/
    │       │   ├── data/
    │       │   │   ├── local/
    │       │   │   └── repository/
    │       │   └── common/
    │       │       ├── date/
    │       │       └── money/
    │       ├── androidMain/kotlin/.../  # driver و اجزای مخصوص Android
    │       └── iosMain/kotlin/.../      # driver و اجزای مخصوص iOS در آینده
    ├── docs/
    └── README.md

مطابق تصمیم D-029، در شروع کار دقیقاً دو ماژول Gradle اصلی به‌کار می‌رود: `composeApp` برای رابط کاربری و نقطه ورود برنامه، و `shared` برای منطق و داده‌های مشترک. پوشه‌بندی قابلیت‌ها داخل ماژول‌ها انجام می‌شود؛ ماژول Gradle جدید فقط وقتی ساخته می‌شود که مرز مسئولیت یا نیاز فنی مستقلی داشته باشیم.



## ۱۰. آزمون‌ها
- Unit test برای اعتبارسنجی فرم و تولید اقساط.
- آزمون تاریخ شمسی و تبدیل دوطرفه با مجموعه داده مرجع.
- آزمون روزهای ناموجود در ماه و سال کبیسه.
- آزمون ذخیره/بازیابی Repository و مهاجرت schema.
- آزمون قرارداد CalendarEventWriter با fake در تست‌های مشترک.
- آزمون یکپارچه Android برای مجوز، انتخاب تقویم، ایجاد رویداد ساعت‌دار در ۰۷:۰۰، دو یادآوری (۲۴ ساعت قبل و هنگام رویداد) و منطقه زمانی؛ همچنین بررسی باقی‌ماندن رویداد و یادآوری‌ها پس از حذف برنامه.
- آزمون UI برای جریان فرم و ویرایش فهرست اقساط.
- آزمون نصب و رفتار روی گوشی واقعی پیش از تأیید MVP.



## ۱۱. خارج از محدوده MVP
- نسخه iOS و پیاده‌سازی EventKit
- مشاهده/ویرایش/حذف همه رویدادهای تقویم
- واردسازی Excel
- پشتیبان‌گیری و بازیابی Google Drive
- مدیریت وضعیت پرداخت و مانده، مگر آنکه بعداً به‌عنوان نیازمندی تأیید شود.



## سابقه تغییرات ساخت و پلتفرم
## 2026-12-24 — پایه‌گذاری مخزن
- بررسی دسترسی و شاخه اصلی مخزن.
- ثبت پیش‌نویس نیازمندی‌ها، نقشه راه و تصمیمات اولیه.
- هنوز کد محصولی ایجاد نشده است.



## 2026-12-24 — انتخاب فناوری با مسیر توسعه iOS
- ثبت تصمیم D-020: انتخاب Kotlin Multiplatform و Compose Multiplatform به‌عنوان پایه فنی پروژه.
- نسخه نخست فقط برای Android توسعه می‌یابد؛ معماری منطق مشترک و اتصال‌های بومی را از هم جدا می‌کند تا توسعه iOS در آینده آسان‌تر باشد.
- توسعه و انتشار iOS به مرحله‌ای پس از تثبیت نسخه Android موکول شد.
- هنوز کدنویسی محصول آغاز نشده است؛ جزئیات ساختار ماژول‌ها و سازگاری کتابخانه‌ها در طراحی فنی تعیین می‌شود.



## 2026-12-24 — تهیه پیش‌نویس معماری فنی MVP
- ایجاد سند docs/TECHNICAL_ARCHITECTURE.md شامل لایه‌بندی، ساختار پیشنهادی ماژول‌ها، مدل داده، ذخیره‌سازی محلی، تاریخ شمسی، اتصال تقویم Android و راهبرد آزمون.
- پیشنهادها تا زمان بررسی و تأیید مدیر پروژه قطعی نیستند؛ تصمیم‌های نیازمند پاسخ در انتهای سند فهرست شده‌اند.
- کدنویسی محصول آغاز نشده است.



## 2026-12-24 — بهینه‌سازی گردش ساخت APK و رفع هشدارهای CI
- طبق تأیید مدیر پروژه، اجرای خودکار Build با هر push و pull request حذف شد؛ اکنون فقط اجرای دستی workflow با `workflow_dispatch` باعث ساخت APK می‌شود.
- اکشن‌های GitHub Actions برای استفاده از runtime سازگار با Node.js 24 ارتقا یافتند: `actions/checkout@v7`، `actions/setup-java@v6`، `gradle/actions/setup-gradle@v6` و `actions/upload-artifact@v7`.
- فایل APK همچنان با نام `ghestyar-debug-apk` بارگذاری می‌شود و مدت نگهداری artifact برابر ۱۴ روز است.
- این تغییر فقط در شاخه `prototype/android-mvp-foundation` انجام شد؛ شاخه `main` دست‌نخورده باقی ماند.
- اجرای workflow و بررسی نتیجه Build باید جداگانه انجام شود؛ تغییر فایل workflow به‌تنهایی به معنی Build موفق نیست.




## 2026-12-24 — اصلاح پایداری امضای APK آزمایشی
- علت محتمل نصب‌نشدن نسخه جدید هنگام به‌روزرسانی، تولید کلید debug متفاوت روی runnerهای موقت GitHub Actions تشخیص داده شد؛ امضای متفاوت باعث رد به‌روزرسانی برنامه نصب‌شده با همان applicationId می‌شود.
- پیکربندی Gradle برای امضای ثابت build نوع debug اضافه شد؛ کلید خصوصی عمداً وارد مخزن نمی‌شود و از GitHub Actions Secrets دریافت می‌شود.
- Workflow اکنون فایل keystore را از Secret رمزگذاری‌شده بازیابی می‌کند و در صورت نبود Secret، با پیام روشن متوقف می‌شود.
- فایل‌های keystore به `.gitignore` افزوده شدند تا کلید خصوصی تصادفاً وارد مخزن نشود.
- برای فعال‌سازی Build، مدیر مخزن باید Secretهای `GHESYAR_DEBUG_KEYSTORE_BASE64`، `GHESYAR_DEBUG_STORE_PASSWORD`، `GHESYAR_DEBUG_KEY_ALIAS` و `GHESYAR_DEBUG_KEY_PASSWORD` را ثبت کند.
- کلید ساخته‌شده فقط برای نسخه آزمایشی است و نباید برای انتشار نهایی استفاده شود. هنوز Build تازه و نصب روی دستگاه واقعی تأیید نشده است.



## 2026-12-24 — بررسی خودکار APK در CI
- با تأیید مدیر پروژه، مرحله بررسی امضا، تراز فایل و مشخصات APK پیش از بارگذاری artifact به workflow افزوده شد.
- این مرحله برای تشخیص علت نصب‌نشدن است؛ مشکل نصب هنوز رفع نشده است.



## وضعیت
جزئیات دقیق آخرین workflow، وضعیت Secrets و آخرین نتیجه Build باید در هر تغییر ساخت در همین فایل ثبت شود. موفقیت Build یا نصب فقط با نتیجه واقعی workflow/آزمون دستگاه اعلام شود.

## آزمون‌ها و کارهای باز
- [ ] ثبت دستور دقیق اجرای Build محلی و workflow دستی.
- [ ] آزمون امضای APK و به‌روزرسانی روی نصب قبلی.
- [ ] مستندسازی Secrets موردنیاز بدون افشای مقادیر آن‌ها.
- [ ] حفظ سازگاری لایه مشترک با iOS در زمان آغاز توسعه آن.

## قاعده نگهداری سند
هر تغییر در Gradle، CI، امضا، بسته‌بندی، ساختار ماژول‌ها یا پشتیبانی پلتفرم باید در همین فایل ثبت شود.

## 2026-12-25 — مرزبندی اولیه لایه دامنه
- قراردادهای مدل و Repository اقساط در `shared/domain/model` و `shared/domain/repository` مستقل شدند؛ این تغییر هنوز به معنی انتقال کامل adapter SQLDelight یا تغییر ماژول‌های Gradle نیست.
- برای حفظ سازگاری در بازآرایی مرحله‌ای، package قدیمی `data` فعلاً typealias نگه می‌دارد.
- Google Drive و dependencyهای مرتبط در این مرحله دست‌نخورده باقی مانده‌اند.
- Build پس از این تغییر هنوز اجرا و تأیید نشده است.


## 2026-12-25 — جداسازی اولیه پیاده‌سازی داده SQLDelight
- دسترسی به queryهای SQLDelight و نگاشت داده‌ها به مدل‌های دامنه در کلاس `InstallmentLocalDataSource` در source set مشترک قرار گرفت.
- کلاس `SqlDelightInstallmentRepository` به‌عنوان پیاده‌ساز قرارداد domain اضافه شد و عملیات را به LocalDataSource واگذار می‌کند.
- MainActivity همچنان مسئول ساخت AndroidSqliteDriver و GhestYarDatabase است، اما دیگر پیاده‌سازی Repository را در فایل Activity نگه نمی‌دارد.
- adapter قدیمی در composeApp حذف شد؛ schema و queryهای SQLDelight بدون تغییر ماندند و migration داده لازم نبود.
- Build و آزمون این بازآرایی هنوز اجرا/تأیید نشده‌اند.


## 2026-12-26 — رفع توقف آزمون‌های مشترک به‌دلیل Secrets امضای APK
- اجرای `:shared:testDebugUnitTest` در مرحله پیکربندی Gradle به متغیرهای امضای APK وابسته شده بود؛ در حالی که این متغیرها فقط برای مرحله ساخت APK در Workflow تنظیم می‌شوند.
- پیکربندی امضای ثابت Debug اکنون فقط زمانی ساخته و به build type متصل می‌شود که هر سه مقدار `GHESYAR_DEBUG_STORE_PASSWORD`، `GHESYAR_DEBUG_KEY_ALIAS` و `GHESYAR_DEBUG_KEY_PASSWORD` موجود باشند.
- اجرای taskهای آزمون مشترک بدون این Secrets مجاز است؛ اجرای taskهای ساخت APK/AAB بدون مقادیر امضا همچنان با پیام خطای روشن متوقف می‌شود.
- Workflow، کلید keystore، Secrets و فرآیند امضای APK تغییری نکرده‌اند؛ هیچ مقدار محرمانه‌ای در مخزن ثبت نشده است.
- Commit کد: `331d32612034f776f4067110a228322bbdaac22b`.
- **وضعیت اعتبارسنجی:** تغییر فقط در GitHub ثبت شده و هنوز اجرای واقعی Gradle/Workflow پس از اصلاح انجام نشده است. اجرای مجدد Workflow دستی برای تأیید آزمون‌ها و سپس ساخت APK لازم است.


## ۲۰۲۶-۱۲-۲۸ — گزارش مرحله شانزدهم صحت‌سنجی

- **سند بررسی‌شده:** `docs/features/platform-build.md`
- **شاخه و commit مبنا:** `main` — `0e1d902567af88429f058111cd97915ac21b51f0`.
- **SHA سند پیش از اصلاح:** `f641573d7f50f69a6f9644073b9ccfa614fc3fd8`.
- **منابع بررسی‌شده:** `settings.gradle.kts`، فایل‌های root و ماژول‌های Gradle، `gradle.properties`، Workflow `.github/workflows/android-apk.yml`، درخت کامل سورس و تست، `AndroidDatabase.kt` و schema SQLDelight.
- **موارد تأییدشده:** دو ماژول Gradle؛ Android-only target؛ نسخه‌های Kotlin/AGP/Compose/SQLDelight؛ JDK 17 و Gradle 8.14.3 در CI؛ مشخصات SDK و شناسه برنامه؛ driver اندروید SQLDelight؛ تست‌های مشترک موجود؛ و گردش ساخت دستی APK، امضای ثابت debug، بررسی APK و بارگذاری Artifact.
- **مغایرت‌های اصلاح‌شده:** نبود iOS target/source set/driver صریح شد؛ نبود Gradle Wrapper ثبت شد؛ Workflow فعلی و نام Artifact اصلاح شد؛ بخش‌های قدیمی مربوط به Android Calendar و طرح آزمون/خارج از محدوده اولیه به‌عنوان محتوای تاریخی و نه وضعیت اجرایی مشخص شدند.
- **موارد باز:** Build و تست روی HEAD جاری اجرا/تأیید نشدند؛ Workflow run برای HEAD مبنا مشاهده نشد؛ نصب و به‌روزرسانی APK با امضای ثابت روی دستگاه نیازمند آزمون واقعی است؛ پشتیبانی iOS هنوز پیاده‌سازی نشده است.
- **Build و تست:** در این مرحله اجرا نشد؛ صرف وجود Workflow و taskها شاهد موفقیت Build نیست.
- **اقدام:** فقط مستندات اصلاح شدند؛ کد، Gradle و Workflow تغییر نکردند.
- **نتیجه:** سند با ساختار و پیکربندی جاری مخزن همگام شد؛ وضعیت صحت‌سنجی به معنی Build موفق یا تأیید دستگاه نیست.
- **Commit اصلاح سند قابلیت:** در ادامه ثبت می‌شود.
- **سند بعدی در صف:** پایان فهرست فعلی اسناد قابلیت؛ در صورت ادامه، اسناد مدیریتی/کاری باید جداگانه در دفتر تعیین تکلیف شوند.


## ۲۰۲۶-۱۲-۲۸ — مرحله پنجم: امضای انتشار APK و AAB
- در `composeApp/build.gradle.kts` پیکربندی مستقل امضای Release اضافه شد؛ فایل کلید مورد انتظار `composeApp/ghestyar-release.keystore` است و از Git خارج می‌ماند (الگوی `.gitignore` شامل `*.keystore` و `*.jks` است).
- متغیرهای محیطی امضای انتشار: `GHESYAR_RELEASE_STORE_PASSWORD`، `GHESYAR_RELEASE_KEY_ALIAS` و `GHESYAR_RELEASE_KEY_PASSWORD`. برای CI، فایل keystore به‌صورت Base64 در Secret با نام `GHESYAR_RELEASE_KEYSTORE_BASE64` ذخیره می‌شود.
- درخواست ساخت Release APK/AAB بدون keystore و هر سه متغیر امضا با پیام روشن متوقف می‌شود؛ تنظیمات امضای Debug مستقل باقی می‌مانند.
- خطای escape در Regex نسخه‌بندی SemVer اصلاح شد تا رقم‌ها و جداکننده‌های نسخه به‌درستی اعتبارسنجی شوند.
- Workflow `.github/workflows/android-release.yml` اکنون پس از Tag معتبر، keystore را از Secret بازیابی می‌کند، تست‌های مشترک را اجرا می‌کند، APK و AAB نوع Release را می‌سازد، امضا و alignment APK و امضای AAB را بررسی می‌کند و سپس هر دو فایل به‌همراه `SHA256SUMS.txt` را در GitHub Draft Release بارگذاری می‌کند.
- برای فعال‌سازی امضای انتشار، مالک مخزن باید کلید Release را به‌صورت محلی و امن بسازد و چهار Secret بالا را در تنظیمات GitHub مخزن ثبت کند. هیچ کلید خصوصی یا مقدار محرمانه‌ای در مخزن قرار نمی‌گیرد.
- **ساخت کلید (روی سیستم امن مدیر انتشار):**
  `keytool -genkeypair -v -keystore composeApp/ghestyar-release.keystore -alias ghestyar-release -keyalg RSA -keysize 4096 -validity 10000`
  رمزها را در prompt ابزار وارد کن؛ آن‌ها را در command line، فایل مخزن یا پیام گفتگو ننویس. از فایل keystore و رمزهایش چند نسخه پشتیبان رمزگذاری‌شده و آفلاین نگه‌داری کن؛ از دست رفتن کلید ممکن است امکان به‌روزرسانی نصب‌های امضاشده با آن را از بین ببرد.
- **ساخت مقدار Secret در Linux:** `base64 -w 0 composeApp/ghestyar-release.keystore`
  **در macOS:** `base64 < composeApp/ghestyar-release.keystore | tr -d '\\n'`
  خروجی را مستقیماً در Secret `GHESYAR_RELEASE_KEYSTORE_BASE64` قرار بده. در GitHub مسیر Settings → Secrets and variables → Actions → New repository secret را باز کن و سه Secret رمز/alias را نیز با همان نام‌های بالا اضافه کن.
- پس از ثبت Secretها، Tag منطبق با `ghestyar.versionName` را push کن؛ Workflow به‌صورت خودکار Draft Release دارای APK، AAB و checksum می‌سازد. انتشار عمومی همچنان نیازمند بازبینی دستی Draft است.
- **محدودیت اعتبارسنجی:** این مرحله فقط کد و Workflow را آماده می‌کند. چون keystore و Secrets باید توسط مالک مخزن ساخته/ثبت شوند، اجرای Build امضاشده و آزمون نهایی تا زمان ثبت آن‌ها ممکن نیست؛ موفقیت Build یا امضای واقعی هنوز ادعا نمی‌شود.

## ۲۰۲۶-۱۲-۲۸ — مرحله چهارم: Git Tag و GitHub Releases
- قرارداد نام‌گذاری Tag نسخه‌ها به‌شکل `vMAJOR.MINOR.PATCH` و برای پیش‌انتشار به‌شکل `vMAJOR.MINOR.PATCH-beta.1` یا شناسه معتبر SemVer تعیین شد؛ بخش `v` فقط پیشوند Tag است و در `versionName` قرار نمی‌گیرد.
- Workflow جدید `.github/workflows/android-release.yml` با رویداد push روی Tagهای `v*` اضافه شد.
- Workflow قالب SemVer را بررسی می‌کند، نسخه Tag را با `ghestyar.versionName` در `gradle.properties` تطبیق می‌دهد و سپس `:shared:testDebugUnitTest` را اجرا می‌کند.
- فقط در صورت موفقیت اعتبارسنجی نسخه و آزمون‌ها، یک GitHub Draft Release با یادداشت‌های تولیدشده خودکار ایجاد می‌شود. Tagهای پیش‌انتشار به‌صورت prerelease علامت می‌خورند.
- مجوز Workflow به `contents: write` محدود شده است؛ هیچ Secret یا کلید امضایی در مخزن اضافه نشده است.
- انتشار عمومی عمداً خودکار نیست: Draft باید پس از مرحله ساخت و امضای APK/AAB و بارگذاری فایل‌های معتبر بازبینی و دستی منتشر شود. این مرحله هنوز artifact انتشار تولید نمی‌کند.
- Tag فعلی یا Release عمومی ساخته نشد؛ نسخه پایه `0.1.0` تا زمان آماده‌شدن artifact معتبر به‌عنوان انتشار اعلام نمی‌شود.
- پس از آماده‌شدن نسخه و افزایش `versionCode`، ابتدا `ghestyar.versionName` و `ghestyar.versionCode` را در یک commit تغییر بده؛ سپس Tag متناظر را روی همان commit ایجاد و push کن (نمونه: `git tag -a v1.0.0 -m "GhestYar v1.0.0"` و `git push origin v1.0.0`). Workflow فقط Tag منطبق با نسخه Gradle را می‌پذیرد.
- **اعتبارسنجی:** فایل Workflow و مستندات در GitHub ثبت و بازخوانی می‌شوند؛ اجرای واقعی Workflow با push یک Tag منطبق، Build، آزمون و ایجاد Draft Release هنوز انجام نشده است.

## ۲۰۲۶-۱۲-۲۸ — مرحله سوم: ساختار تاریخچه انتشار
- فایل ریشه `CHANGELOG_RELEASES.md` بر اساس Keep a Changelog ایجاد شد؛ فایل قدیمی `docs/CHANGELOG.md` و نقش آن به‌عنوان تاریخچه نقاط عطف کل پروژه بدون تغییر حفظ شده است.
- بخش `[Unreleased]` برای نگهداری تغییرات آماده انتشار اضافه شد و دسته‌بندی‌های Added، Changed، Deprecated، Removed، Fixed و Security را در بر می‌گیرد.
- قاعده انتقال موارد از Unreleased به نسخه‌دار، ثبت تاریخ واقعی و عدم اعلام انتشار پیش از ایجاد واقعی Git Tag و GitHub Release مستند شد.
- وضعیت فعلی مخزن فاقد Tag و GitHub Release رسمی است؛ بنابراین هیچ نسخه‌ای در Changelog جدید به‌عنوان منتشرشده ثبت نشده است.
- لینک فایل جدید در `docs/README.md` اضافه شد.
- این مرحله مستنداتی است؛ Build و آزمون Gradle اجرا نشدند.

## ۲۰۲۶-۱۲-۲۸ — مرحله دوم نسخه‌بندی Semantic Versioning
- مقادیر نسخه از بلوک `defaultConfig` به کلیدهای مرکزی `ghestyar.versionName` و `ghestyar.versionCode` در `gradle.properties` منتقل شدند؛ مقادیر خط مبنا بدون تغییر `0.1.0` و `1` هستند.
- Gradle قالب SemVer و مثبت بودن versionCode را اعتبارسنجی می‌کند و در مقدار نامعتبر پیکربندی را با پیام روشن متوقف می‌کند.
- افزایش نسخه هنوز دستی است؛ روند انتشار، Tag و Release در مراحل بعدی تعریف می‌شوند.
- Build و آزمون Gradle پس از تغییر هنوز اجرا نشده‌اند.


## ۲۰۲۶-۱۲-۲۹ — یکسان‌سازی کلید امضای نسخه‌های آزمایشی و انتشار
- به تصمیم مدیر پروژه، حفظ قابلیت به‌روزرسانی نصب‌های آزمایشی قدیمی با امضای قبلی لازم نیست؛ از این پس یک Keystore جدید و واحد برای هر دو نوع Build یعنی Debug و Release استفاده می‌شود.
- در `composeApp/build.gradle.kts`، امضای Debug و Release هر دو به signing config واحد `ghestyar` متصل شدند. مسیر فایل کلید `composeApp/ghestyar-release.keystore` است.
- Workflow دستی `.github/workflows/android-apk.yml` نیز اکنون همان Secretهای Release را دریافت می‌کند؛ در نتیجه نسخه‌های آزمایشی جدید و نسخه‌های انتشار جدید با کلید یکسان امضا می‌شوند.
- چهار Secret قدیمی مخصوص Debug (`GHESYAR_DEBUG_KEYSTORE_BASE64`، `GHESYAR_DEBUG_STORE_PASSWORD`، `GHESYAR_DEBUG_KEY_ALIAS` و `GHESYAR_DEBUG_KEY_PASSWORD`) دیگر در Gradle یا Workflowها مصرف نمی‌شوند و پس از اطمینان از ثبت چهار Secret جدید Release قابل حذف‌اند.
- Secretهای جدید موردنیاز برای هر دو مسیر Build عبارت‌اند از `GHESYAR_RELEASE_KEYSTORE_BASE64`، `GHESYAR_RELEASE_STORE_PASSWORD`، `GHESYAR_RELEASE_KEY_ALIAS` و `GHESYAR_RELEASE_KEY_PASSWORD`.
- نصب‌های آزمایشی قدیمی که با کلید قبلی امضا شده‌اند، با APK جدید قابل به‌روزرسانی نیستند؛ پیش از نصب APK جدید باید برنامه قدیمی حذف شود. داده‌های محلی برنامه با حذف آن ممکن است پاک شوند؛ در صورت نیاز، پیش از حذف از داده‌ها پشتیبان بگیر.
- **اعتبارسنجی:** تغییرات Gradle، Workflow و مستندات در GitHub ثبت شده‌اند؛ اجرای واقعی Build/Workflow و بررسی نصب هنوز انجام نشده است. مقادیر Secretها و خود Keystore در مخزن قرار نگرفته‌اند.


## ۲۰۲۶-۱۲-۲۹ — آماده‌سازی نخستین Build نسخه Release
- پس از موفقیت نصب نسخه آزمایشی و آزمون عملی اتصال، بازیابی و پشتیبان‌گیری Google Drive، آماده‌سازی نخستین Build امضاشده Release آغاز شد.
- مقدار `ghestyar.versionName` برای نسخه پایه روی `0.1.0` باقی ماند و `ghestyar.versionCode` از `1` به `2` افزایش یافت تا APK نسخه Release بتواند روی نسخه آزمایشی فعلی با همان Keystore نصب به‌روزرسانی شود؛ Android نصب APK با versionCode مساوی را به‌عنوان به‌روزرسانی عادی نمی‌پذیرد.
- Commit تغییر نسخه: `5d15aa0da00056e5dba713c641d18676e020f2fc`.
- Tag و GitHub Release هنوز ایجاد نشده‌اند. Workflow انتشار با push یک Tag منطبق یا اجرای دستی از تب Actions اجرا می‌شود؛ بنابراین Build امضاشده Release، بررسی APK/AAB و ایجاد Draft Release تا اجرای موفق Workflow تأییدشده محسوب نمی‌شوند.

- برای اجرای ساده‌تر از رابط GitHub، رویداد `workflow_dispatch` به Workflow انتشار اضافه شد؛ ورودی `tag` باید با `ghestyar.versionName` منطبق باشد. در اجرای دستی، Draft Release و Tag روی همان commit انتخاب‌شده ساخته می‌شوند؛ در اجرای push تگ نیز رفتار قبلی حفظ شده است.
- Commit اصلاح Workflow: `bccd4597837761c828b8a0d887abf25ec1f84b19`.
- Keystore و چهار Secret انتشار قبلاً برای Build آزمایشی استفاده شده‌اند؛ هیچ مقدار محرمانه‌ای در مخزن ثبت نشده است.


## ۲۰۲۶-۱۲-۲۹ — اصلاح نام‌گذاری فایل‌های Artifact در اجرای دستی Release
- نخستین اجرای دستی Workflow انتشار (Run #1) با موفقیت از اعتبارسنجی نسخه، آماده‌سازی Keystore، تست‌های مشترک، ساخت APK/AAB نوع Release و بررسی امضای هر دو فایل عبور کرد.
- مرحله ساخت Draft Release به‌دلیل تفاوت نام فایل خروجی و نام مورد انتظار شکست خورد: در اجرای دستی، `GITHUB_REF_NAME` برابر نام شاخه (`main`) بود، اما مرحله بارگذاری نام فایل را بر اساس Tag یعنی `v0.1.0` انتظار داشت.
- نام‌گذاری APK و AAB اکنون از خروجی اعتبارسنجی‌شده `steps.version.outputs.tag` استفاده می‌کند؛ بنابراین نام فایل‌های ساخته‌شده با نام فایل‌های ارسالی به `gh release create` یکسان خواهد بود.
- Commit اصلاح: `2f58dc05abfa081c3a56abc1ce56f87aacd5b55b`.
- اجرای مجدد روی commit اصلاح‌شده برای تأیید ایجاد Draft Release و بارگذاری Artifactها لازم است؛ هنوز Release نهایی ایجاد نشده است.


## ۲۰۲۶-۱۲-۲۹ — افزودن CI خودکار برای Push و Pull Request
- فایل `.github/workflows/ci.yml` اضافه شد؛ Workflow روی push به شاخه `main` و Pull Request با مقصد `main` اجرا می‌شود.
- محیط اجرا Ubuntu، نسخه Java برابر ۱۷ و Gradle برابر ۸.۱۴.۳ است؛ هر سه Action خارجی با SHA کامل و ثابت pin شده‌اند.
- تنها taskهای موجود و متناسب با ساختار فعلی اجرا می‌شوند: `:shared:testDebugUnitTest` و `:composeApp:assembleDebug`. این Workflow ساخت Release یا artifact انتشار را انجام نمی‌دهد.
- Workflow هیچ Secret، keystore یا مجوز نوشتن دریافت نمی‌کند؛ سطح دسترسی در `contents: read` محدود شده است. اجرای هم‌زمان برای هر ref با لغو اجرای قدیمی‌تر کنترل می‌شود.
- **اعتبارسنجی:** فایل Workflow و این سند در GitHub ثبت و پس از ثبت دوباره خوانده می‌شوند. در این مرحله اجرای واقعی Build، تست Gradle یا CI انجام نشده است؛ موفقیت آن‌ها هنوز تأیید نشده است.


## ۲۰۲۶-۱۲-۲۹ — نتیجه اجرای واقعی CI خودکار
- اجرای Push-triggered CI شماره ۳ با شناسه `52470603288` روی commit `a12b8c86761e09ea354e90c69a0a39ffe938efb5` با نتیجه `success` خاتمه یافت.
- تمام مراحل job موفق بودند؛ از جمله `:shared:testDebugUnitTest` و `:composeApp:assembleDebug`.
- این نتیجه فقط تست‌های مشترک و ساخت Debug را پوشش می‌دهد؛ Build نوع Release، امضای انتشار، آزمون روی دستگاه و آزمون Google Drive از این اجرا نتیجه‌گیری نمی‌شوند.


## ۲۰۲۶-۱۲-۲۹ — آماده‌سازی driver رمزنگاری‌شده Android
- وابستگی SQLCipher Android و AndroidX SQLite در `composeApp/build.gradle.kts` افزوده شدند.
- factory جدید `SqlCipherDriverFactory`، SQLCipher را از طریق `SupportSQLiteOpenHelper.Factory` به Android driver در SQLDelight متصل می‌کند؛ این پیاده‌سازی فقط مسیر آماده استفاده را فراهم کرده و هنوز در composition root یا `AndroidDatabase` فعال نشده است.
- ابزار `PlaintextDatabaseMigrator` کپی رمزنگاری‌شده staging را با export و بررسی ساختار/داده آماده می‌کند و فایل اصلی را جایگزین یا حذف نمی‌کند.
- **وضعیت ساخت:** اجرای CI برای commitهای این تغییر در حال انتظار/بررسی است؛ نتیجه موفق Build یا تست تا زمان مشاهده نتیجه نهایی ثبت نمی‌شود. آزمون instrumentation و اجرای روی دستگاه باز هستند.
- جزئیات الگوریتم، حفاظت کلید، معیارهای مهاجرت و ریسک‌های باقیمانده در سند مرجع [امنیت و حریم خصوصی](security-privacy.md) ثبت شده‌اند.


## ۲۰۲۶-۱۲-۲۹ — پیکربندی تست Instrumentation اندروید
- source set اختصاصی `androidInstrumentedTest` در ماژول `composeApp` برای آزمون روی Android device/emulator فعال شد؛ تست‌ها از AndroidX Test و JUnit4 استفاده می‌کنند.
- runner پروژه روی `androidx.test.runner.AndroidJUnitRunner` تنظیم شد.
- Workflow اصلی CI اکنون تست‌های مشترک و Debug APK را می‌سازد، سپس با Android Emulator (API 35) task `:composeApp:connectedDebugAndroidTest` را اجرا می‌کند؛ بنابراین تست‌های دستگاه در CI واقعاً اجرا می‌شوند، مشروط به موفقیت Workflow.
- تست مهاجرت SQLCipher در مسیر `composeApp/src/androidInstrumentedTest/...` قرار دارد. اجرای runtime آن به emulator یا دستگاه متصل نیاز دارد؛ CI اکنون emulator را فراهم می‌کند و نتیجه آخرین اجرا باید جداگانه بررسی شود.
- در بررسی آخر CI، خطای کامپایل factory رمزنگاری کشف و اصلاح شد: `SupportSQLiteOpenHelper.writableDatabase/readableDatabase` property هستند و باید با `override val` پیاده‌سازی شوند.
- مقدار `compileSdk` برای سازگاری با SQLCipher Android 4.22.0 به 36 ارتقا یافت؛ `targetSdk` روی 35 باقی ماند.

- Action شبیه‌ساز `reactivecircus/android-emulator-runner` روی commit ثابت `e89f39f1abbbd05b1113a29cf4db69e7540cae5a` (نسخه 2.37.0) pin شده است.


## ۲۰۲۶-۱۲-۲۹ — اصلاح fallback پردازنده نرم‌افزاری Android Emulator در CI
- در CI شماره ۴۵، تست‌های مشترک و ساخت Debug APK موفق شدند، اما Android Emulator پیش از اجرای instrumentation بالا نیامد.
- لاگ runner نشان داد KVM در دسترس نیست و emulator با `-accel off` شروع شده؛ نسخه `37.3.10.0` این حالت را رد کرد و راهکار اعلام‌شده‌اش فعال‌سازی TCG با `ANDROID_I_WANT_MY_TCG=yes` بود.
- این متغیر به محیط مرحله `reactivecircus/android-emulator-runner` در `.github/workflows/ci.yml` افزوده شد. نتیجه اجرای مجدد برای تأیید بوت و اجرای `:composeApp:connectedDebugAndroidTest` هنوز ثبت نشده است.


## ۲۰۲۶-۱۲-۲۹ — کاهش بار Android Emulator در CI
- در اجرای CI شماره ۴۸، امولاتور با TCG بوت شد، اما بلافاصله پس از بوت، ADB در ارتباط با سرویس‌های `settings` و `input` خطای `Broken pipe` داد و Action با exit code `224` متوقف شد؛ آزمون instrumentation شروع نشد.
- برای اجرای سبک‌تر تست‌های دستگاهی، image به `aosp_atd` تغییر کرد و AVD با ۲ هسته، RAM برابر ۲۰۴۸MB و heap برابر ۵۱۲MB ساخته می‌شود. API 35، معماری x86_64 و fallback نرم‌افزاری TCG حفظ شده‌اند.
- این تغییر هنوز نیازمند اجرای CI و مشاهده نتیجه واقعی تست‌های `:composeApp:connectedDebugAndroidTest` است.

## ۲۰۲۶-۱۲-۲۹ — اصلاح accessor آزمون SQLDelight و CI شماره ۵۱
- CI شماره ۵۱ امولاتور `aosp_atd` را با موفقیت بوت کرد و مرحله تست‌های مشترک و ساخت Debug نیز موفق بود؛ instrumentation پیش از اجرا در کامپایل Kotlin متوقف شد.
- خطای `Unresolved reference 'installmentPlanQueries'` به دلیل نام فایل schema یعنی `Plan.sq` بود. accessor صحیح generated برابر `planQueries` است و ارجاع آزمون در `PlaintextDatabaseMigratorTest.kt` اصلاح شد.
- اجرای CI پس از این اصلاح برای تأیید نهایی کامپایل و اجرای آزمون‌های دستگاهی لازم است؛ تا آن زمان تست‌های instrumentation موفق گزارش نمی‌شوند.


### ۲۰۲۶-۱۲-۲۹ — بررسی اجرای CI شماره ۵۴ و ثبت لاگ تشخیصی instrumentation
- اجرای CI شماره ۵۴ (Run ID: `52487359138`، commit: `eacb9aad00a4ad993e43fe50481e7b61a778045a`) تست‌های مشترک و ساخت Debug APK را با موفقیت گذراند.
- امولاتور با تأخیر زیاد (حدود ۴۱۳ ثانیه) بوت شد؛ خطاهای اولیه `device offline` گذرا بودند و در ادامه `Emulator booted.` ثبت شد. بنابراین شکست نهایی این اجرا را نمی‌توان به بوت‌نشدن امولاتور نسبت داد.
- task مربوط به instrumentation تا ساخت و نصب APK آزمون پیش رفت، اما گزارش Gradle اعلام کرد اجرای instrumentation به‌علت crash شدن process کامل نشده است؛ دستگاه `0 tests` گزارش کرد. در نتیجه هیچ‌یک از سناریوهای SQLCipher اجرا یا تأیید نشدند. پیام `Failed to start Emulator console for 5554` نیز در لاگ دیده شد، اما علت crash را به‌تنهایی مشخص نمی‌کند.
- **اقدام تشخیصی:** مرحله CI اکنون پیش از اجرای instrumentation، logcat را پاک می‌کند و در صورت شکست، ۵۰۰ خط پایانی logcat را در خروجی job چاپ می‌کند تا stack trace یا علت crash اجرای بعدی قابل بررسی باشد. این تغییر تشخیصی است و ادعای رفع crash یا موفقیت تست‌ها نیست.
- **وضعیت:** Build مشترک و Debug موفق؛ instrumentation ناموفق/بدون اجرای تست؛ فعال‌سازی SQLCipher در production همچنان انجام نشده است.


### ۲۰۲۶-۱۲-۲۹ — اصلاح اجرای اسکریپت instrumentation در CI شماره ۵۷
- CI شماره ۵۷ (Run ID: `52496584567`، commit: `aade9e9ddf57532f88abbf4eefff0d11b3317e63`) تست‌های مشترک و ساخت Debug APK را با موفقیت گذراند و امولاتور API 35 را نیز با موفقیت بوت کرد.
- مرحله instrumentation پیش از اجرای Gradle با خطای Shell متوقف شد: `/usr/bin/sh` فقط خط `if gradle ...; then` را دریافت کرد و به‌دلیل نبود `fi` در همان فرمان، خطای `expecting "fi"` داد. بنابراین این اجرا هیچ تست Instrumentation را اجرا نکرد؛ پیام‌های خاموش‌شدن امولاتور علت اصلی شکست نبودند.
- علت در نحوه تحویل چندخطی `script` به shell runner بود؛ ساختار شرطی چندخطی به چند فرمان جداگانه تقسیم می‌شد. کل دستور شرطی و جمع‌آوری logcat اکنون به یک خط Shell تبدیل شده است تا `if/then/else/fi` در یک process تفسیر شود.
- **اعتبارسنجی:** اصلاح Workflow در commit `fcf0918dc760b3836f0daa335d692424d156ecfb` ثبت شد. اجرای CI بعدی برای تأیید parse شدن فرمان، اجرای واقعی instrumentation و نتیجه تست‌ها لازم است. SQLCipher در production فعال نشده است.


### ۲۰۲۶-۱۲-۲۹ — بررسی شکست Instrumentation در CI شماره ۶۰
- CI شماره ۶۰ (Run ID: `52498903898`، commit: `8dcd2c88354128f98fe4a78b267c5c0bf1cd9bdc`) اسکریپت Shell اصلاح‌شده را بدون خطای نحوی اجرا کرد؛ تست‌های مشترک و ساخت Debug APK موفق بودند و APK آزمون نیز کامپایل و نصب شد.
- `:composeApp:connectedDebugAndroidTest` آغاز شد، اما پیش از شروع هر تست، فرایند برنامه هدف `com.alfamaniya.ghestyar` با ANR خاتمه یافت: `failed to complete startup`. در نتیجه `0 tests` اجرا شدند و instrumentation process crash شد. این بار خطا از parsing اسکریپت یا بوت‌نشدن امولاتور نبود.
- لاگ ANR نشان می‌دهد در همان بازه فشار CPU بالاست (میانگین `avg10=80.66` برای CPU pressure) و حافظه فشار کامل گزارش نکرده است؛ این هم‌زمانی به‌تنهایی علت قطعی ANR را ثابت نمی‌کند. stack trace در tombstoned ثبت شد، اما خروجی logcat فعلی محتوای stack trace را نشان نمی‌دهد.
- **اقدام تشخیصی:** در صورت شکست بعدی، Workflow علاوه بر ۵۰۰ خط logcat، خروجی `adb shell dumpsys activity lastanr` را نیز قبل از خاموش‌کردن امولاتور ثبت می‌کند تا stack trace/جزئیات ANR قابل بررسی شود.
- **وضعیت:** تغییر تشخیصی در commit `78d0dc65fef6dd8421abce583e715ae6d86c0c5a` ثبت شد. علت دقیق startup ANR و اجرای موفق تست‌های instrumentation هنوز حل/تأیید نشده‌اند؛ SQLCipher در production فعال نیست.


### ۲۰۲۶-۱۲-۲۹ — تکمیل جمع‌آوری شواهد شکست Instrumentation در CI شماره ۶۳
- اجرای CI شماره ۶۳ (Run ID: `52503426391`، commit: `470e257367b39c6972b2518e961ec8bdb300efa0`) تست‌های مشترک، ساخت Debug APK و ساخت/نصب APK آزمون را با موفقیت گذراند؛ اما Instrumentation با پیام `Process crashed` متوقف شد و دستگاه `0 tests` گزارش کرد.
- خروجی `dumpsys activity lastanr` یک ANR قدیمی‌تر در `com.android.fakesystemapp/.launcher.FallbackHome` با علت `Input dispatching timed out (Application does not have a focused window)` نشان داد. این ANR پیش از شروع task تست ثبت شده بود و فرایند قسط‌یار را به‌عنوان عامل آن مشخص نمی‌کند؛ بنابراین علت مستقیم crash همچنان نامشخص است.
- در Workflow مرحله جمع‌آوری تشخیصی افزوده شد: logcat همه bufferها، وضعیت ANR و processهای ActivityManager، وضعیت پنجره‌ها، DropBox سیستم، اطلاعات package برنامه، فهرست processها، system properties و bugreport کامل Emulator. خروجی‌ها هنگام شکست به‌صورت Artifact با نگهداری سه‌روزه بارگذاری می‌شوند.
- Action بارگذاری Artifact با SHA کامل `cf430e030ddbb5b0abf93d22962f4752f3646cd9` (نسخه 7.0.2) pin شده است؛ مجوز Workflow همچنان فقط `contents: read` است.
- **اعتبارسنجی:** Workflow و این سند در GitHub ثبت و بازخوانی شدند. اجرای بعدی برای تأیید تولید/بارگذاری Artifact و بررسی شواهد کامل لازم است؛ هنوز هیچ تست Instrumentation اجرا یا تأیید نشده و SQLCipher در production فعال نیست.


### ۲۰۲۶-۱۲-۲۹ — بررسی Artifact تشخیصی CI شماره ۶۶ و افزایش ظرفیت CPU امولاتور
- اجرای CI شماره ۶۶ (Run ID: `52507590831`، commit مبنای شکست: `0ac7bf58fe0775646c627724b855bda24b95e1dc`) تست‌های مشترک، ساخت Debug APK و کامپایل/نصب APK آزمون را با موفقیت گذراند؛ اما `:composeApp:connectedDebugAndroidTest` پیش از شروع تست‌ها با `0 tests` و `Instrumentation run failed due to Process crashed` متوقف شد.
- Artifact تشخیصی بارگذاری‌شده (Artifact ID: `18139851507`) شامل DropBox و logcat بود. رکورد `data_app_anr` صریحاً ANR فرایند `com.alfamaniya.ghestyar` را با علت `failed to complete startup` ثبت می‌کند.
- در stack trace مربوط به Thread اصلی، مسیر اجرا در `ActivityThread.handleBindApplication` و `initInstrumentation` قرار دارد و در لحظه نمونه‌برداری ART در حال بازکردن/استخراج DEX از ZIP بوده است؛ بنابراین ANR پیش از ورود به تست‌ها و پیش از اثبات اجرای منطق برنامه رخ داده است.
- در همان بازه CPU pressure برابر `avg10=86.11` و مصرف کل CPU گزارش‌شده `99%` بوده است؛ درحالی‌که memory pressure پایین‌تر بوده (`avg10=0.56` و `full avg10=0.01`). چند فرایند سیستمی Android نیز در همان بوت با startup ANR مواجه شده‌اند. این شواهد فشار پردازشی محیط را محتمل‌ترین عامل نزدیک می‌سازند، اما به‌تنهایی علت ریشه‌ای قطعی را اثبات نمی‌کنند.
- **اقدام محدود:** تنظیم `cores` در `.github/workflows/ci.yml` از ۲ به ۴ افزایش یافت؛ RAM و heap بدون تغییر ماندند، زیرا شواهد این اجرا کمبود حافظه را تأیید نمی‌کنند. هدف، کاهش رقابت CPU در زمان راه‌اندازی instrumentation است.
- **اعتبارسنجی:** تغییر Workflow در commit ثبت‌شده و از GitHub بازخوانی شده است. اجرای بعدی CI برای بررسی اثر تغییر لازم است؛ هنوز هیچ تست Instrumentation اجرا یا تأیید نشده است. پیام `Failed to start Emulator console for 5554` علت مستقیم ANR تلقی نمی‌شود.
- **وضعیت:** تست‌های مشترک و Debug build در CI #66 موفق؛ Instrumentation ناموفق با صفر تست اجراشده؛ SQLCipher همچنان در مسیر production فعال نشده و دیتابیس اصلی تغییر نکرده است.


### ۲۰۲۶-۱۲-۲۹ — بررسی Artifact تشخیصی CI شماره ۶۹ پس از افزایش هسته‌های امولاتور
- CI شماره ۶۹ (Run ID: `52512066496`، commit: `9f1466fd23ed1ffbdad5e1a56e2021ca8a08f8fe`) با تنظیم چهار هسته اجرا شد؛ تست‌های مشترک، ساخت Debug APK و کامپایل/نصب APK آزمون موفق بودند، اما Instrumentation پیش از اجرای تست‌ها با `Process crashed` و `0 tests` شکست خورد.
- Artifact تشخیصی شماره `18141546901` رکورد ANR برنامه را در DropBox ثبت کرده است: `com.alfamaniya.ghestyar` با علت `failed to complete startup`. Thread اصلی در `MonitoringInstrumentation.registerUncaughtExceptionHandler`، فراخوانی‌شده از `AndroidJUnitRunner.newApplication` و `ActivityThread.handleBindApplication` قرار داشته است؛ در نتیجه شکست همچنان در مرحله راه‌اندازی Instrumentation است و به assertion یا منطق مهاجرت نرسیده است.
- در بازه ANR، CPU pressure برابر `avg10=63.77` بود؛ گزارش CPU همان بازه `95%` مصرف کل، با سهم حدود `75%` برای `system_server` و `16%` برای `app_process` را نشان می‌دهد. هم‌زمان چند سرویس سیستمی Android نیز startup ANR داشتند و فرایند Bluetooth یک native crash ثبت کرده است. این شواهد به ناپایداری/فشار پردازشی محیط امولاتور اشاره دارند، اما علت ریشه‌ای دقیق ANR برنامه را قطعی نمی‌کنند.
- فشار حافظه در همین snapshot به‌اندازه‌ای نیست که کمبود RAM را علت اصلی اعلام کنیم؛ بنابراین تغییر RAM/heap یا دست‌کاری کد مهاجرت بر اساس این شواهد توجیه ندارد.
- **نتیجه آزمایش تنظیم چهار هسته:** این تغییر CPU pressure ثبت‌شده را نسبت به اجرای قبلی CI #66 کاهش داد، اما مشکل startup ANR را برطرف نکرد. تنظیم چهار هسته فعلاً حفظ می‌شود؛ از افزایش تصادفی منابع یا تغییر منطق برنامه بدون شواهد کافی خودداری می‌شود.
- **وضعیت:** Build و نصب موفق؛ Instrumentation با صفر تست اجراشده ناموفق؛ علت ریشه‌ای نهایی همچنان باز است. SQLCipher در production فعال نشده و دیتابیس اصلی تغییر نکرده است.

### ۲۰۲۶-۱۲-۲۹ — آزمایش مقایسه‌ای Android Emulator روی API 34
- برای بررسی اینکه startup ANRهای instrumentation به image/API 35 وابسته‌اند یا در محیط emulator به‌طور عمومی رخ می‌دهند، یک job تشخیصی مستقل با API 34 به Workflow اضافه شد.
- تنظیمات به‌جز API level با job اصلی یکسان‌اند: aosp_atd، معماری x86_64، چهار هسته، RAM برابر ۲۰۴۸MB، heap برابر ۵۱۲MB، TCG فعال و همان نسخه pin‌شده emulator runner.
- job آزمایشی پس از پایان job اصلی API 35 اجرا می‌شود و با if: always() حتی در صورت شکست API 35 نیز نتیجه مستقل API 34 را ثبت می‌کند؛ این ترتیب از اجرای هم‌زمان دو emulator و رقابت اضافی منابع جلوگیری می‌کند.
- این آزمایش فقط محیط اجرای instrumentation را مقایسه می‌کند؛ وابستگی‌ها و کد برنامه/مهاجرت تغییر نکرده‌اند. نتیجه API 34 جایگزین تأیید نهایی API 35 نیست.
- **وضعیت:** Workflow ثبت شده است؛ نتیجه مقایسه پس از اجرای CI جدید باید از لاگ هر دو job استخراج و در همین سند تکمیل شود. تا اجرای موفق واقعی تست‌ها، هیچ تست instrumentation یا SQLCipher به‌عنوان موفق گزارش نمی‌شود و دیتابیس production همچنان SQLite استاندارد است.

### ۲۰۲۶-۱۲-۲۹ — تفکیک اجرای Emulator و بررسی CI شماره ۷۴
- اجرای CI شماره ۷۴ (Run ID: `52522313962`، commit مبنا: `c798770f02d212a3dc3b707feba1c59de7995f23`) نشان داد دو نوع شکست مستقل داریم:
  - API 35: پس از بوت ناقص/ناپایدار، ADB برای مدتی `device offline` و فرمان‌های Shell غیرپاسخ‌گو بود؛ نصب APK با `Can't find service: package` شکست خورد و هیچ تستی اجرا نشد.
  - API 34: امولاتور به مرحله اجرای تست رسید و هر ۱۲ تست را اجرا کرد؛ ۸ تست موفق و ۴ تست ناموفق بودند. خطاها شامل مسیر دیتابیس worker، شمارش اشتباه fixture مربوط به Foreign Key، اجرای PRAGMA دارای خروجی با `execSQL` و حفظ فایل SQLite خراب بودند.
- **تغییر گردش CI:** job امولاتور از `.github/workflows/ci.yml` حذف شد؛ Push و Pull Request اکنون فقط تست‌های مشترک و Debug build را اجرا می‌کنند. اجرای Instrumentation به Workflow مستقل `.github/workflows/android-instrumentation.yml` با اجرای دستی (`workflow_dispatch`) منتقل شد تا هر تغییر کوچک باعث بوت دوباره Emulator نشود.
- **بهبود آمادگی Emulator:** Workflow مستقل فعلاً از API 34 استفاده می‌کند؛ پیش از Gradle، علاوه بر `sys.boot_completed=1`، پاسخ‌گویی واقعی Package Manager را با `cmd package list packages` بررسی می‌کند و برای آماده‌شدن سرویس تا ۲۴۰ ثانیه فرصت می‌دهد. تنظیم چهار هسته، TCG و خاموش‌کردن انیمیشن‌ها حفظ شده‌اند. گزارش‌های تست و تشخیص خطا نیز به‌صورت Artifact ذخیره می‌شوند.
- **اصلاحات شناسایی‌شده در تست/مهاجرت:** PRAGMA مربوط به WAL با `rawQuery` اجرا می‌شود؛ شمارش ردیف orphan در تست Foreign Key اصلاح شده؛ تست فرایند worker دیتابیس برنامه هدف را بررسی می‌کند؛ و SQLite corruption handler هنگام اعتبارسنجی منبع، اجازه حذف خودکار فایل اصلی را ندارد.
- **وضعیت اعتبارسنجی:** تغییرات در GitHub ثبت شده‌اند، اما هنوز Workflow مستقل پس از این اصلاحات اجرا نشده است. بنابراین صحت اصلاحات و اجرای موفق Instrumentation در انتظار اجرای مجدد است. SQLCipher همچنان در production فعال نشده و دیتابیس کاربران دست‌نخورده است.

### ۲۰۲۶-۱۲-۲۹ — اصلاح اجرای اسکریپت آمادگی Emulator
- اجرای دستی Workflow مستقل در مرحله اجرای reactivecircus/android-emulator-runner با خطای shell متوقف شد: Syntax error: end of file unexpected (expecting "done").
- **علت قطعی:** ورودی script این Action فرمان‌ها را به‌شکل جداگانه با /usr/bin/sh -c اجرا می‌کند؛ بنابراین حلقه چندخطی while ... done و بلوک‌های شرطی در مرز فرمان‌ها شکسته می‌شدند. این خطا پیش از اجرای هر دستور بررسی Package Manager و پیش از Gradle رخ داده و نشانه خرابی خود Emulator نیست.
- **اصلاح:** منطق انتظار برای بوت و Package Manager، تنظیم انیمیشن‌ها، اجرای تست و جمع‌آوری diagnostics به فایل مستقل run-android-instrumentation.sh منتقل شد. این فایل در runner با Bash اجرا می‌شود؛ ورودی Action اکنون فقط یک فرمان تک‌خطی bash "$RUNNER_TEMP/run-android-instrumentation.sh" است تا ساختارهای کنترلی در یک shell واحد باقی بمانند.
- تنظیمات API 34، چهار هسته، RAM/heap فعلی و TCG بدون تغییر ماندند؛ هیچ کد production یا دیتابیس کاربر تغییر نکرد.
- **وضعیت اعتبارسنجی:** اصلاح Workflow در شاخه main ثبت و از GitHub بازخوانی شده است؛ اجرای مجدد پس از این اصلاح هنوز لازم است و موفقیت Emulator یا تست‌ها تأیید نشده است.

### ۲۰۲۶-۱۲-۲۹ — بررسی اجرای مستقل Instrumentation و اصلاح دسترسی سرویس worker
- اجرای مستقل Workflow شماره ۲ (Run ID: `52533626140`، commit مبنا: `13ef577c963949854405eebaf3d431d73d7fd96b`) امولاتور API 34 را با موفقیت بوت کرد؛ اسکریپت آمادگی Emulator و اجرای Gradle بدون خطای نحوی انجام شدند.
- هر ۱۲ تست Instrumentation اجرا شدند؛ ۱۱ تست موفق و تست `killingDedicatedWorkerProcessDuringMigrationLeavesSourceUntouched` ناموفق شد.
- **علت قطعی شکست:** فراخوانی `testContext.stopService(service)` در بخش پاک‌سازی تست با `SecurityException: Not allowed to stop service` مواجه شد. شکست در مرحله توقف سرویس تست رخ داده است، نه در بوت امولاتور یا اجرای SQLCipher migration.
- **اصلاح محدود:** در Manifest مخصوص `androidInstrumentedTest` مقدار `android:exported` سرویس `MigrationProcessDeathService` از `false` به `true` تغییر کرد تا فرایند instrumentation بتواند سرویس متعلق به APK آزمون را متوقف کند. این Manifest فقط برای APK آزمون است و سرویس وارد APK تولیدی نمی‌شود.
- تغییر Manifest در commit `d5ee770d2218420c93af8113f3ee883147089f42` ثبت شد. اجرای مجدد Instrumentation برای تأیید این اصلاح و نتیجه نهایی ۱۲ تست هنوز انجام نشده است.
- **وضعیت:** امولاتور بوت شده و تمام ۱۲ تست اجرا شده‌اند؛ نتیجه قبلی ۱۱ موفق/۱ ناموفق است. اصلاح دسترسی ثبت شده اما هنوز آزموده نشده؛ SQLCipher در production فعال نشده و دیتابیس اصلی تغییری نکرده است.


## ۲۸. تفکیک محیط آزمایش و نسخه تولید — ۲۰۲۶-۱۲-۲۹

- شاخه `main` مرجع نسخه تولید و شاخه `develop` محل توسعه و آزمون تغییرات است. شاخه `develop` از HEAD شاخه `main` ایجاد شده است؛ در زمان ایجاد، شاخه‌ای با این نام وجود نداشت.
- در ماژول `:composeApp` دو product flavor با dimension برابر `environment` تعریف شده‌اند:
  - `staging`: شناسه برنامه `com.alfamaniya.ghestyar.test` و نام نمایشی «قسط‌یار (آزمایشی)». نام variant در Gradle برابر `staging` است؛ پسوند شناسه بسته `.test` عمداً برای حفظ شناسه نصب و پیکربندی OAuth باقی مانده است.
  - `production`: شناسه برنامه بدون پسوند و برابر `com.alfamaniya.ghestyar` و نام نمایشی «قسط‌یار».
- به‌دلیل شناسه‌های بسته متفاوت، دو flavor می‌توانند هم‌زمان روی یک دستگاه نصب شوند و فضای داده، SharedPreferences و پایگاه داده Android مستقلی داشته باشند. این جداسازی به معنی جداسازی خودکار حساب‌های Google Drive یا سرویس‌های ابری نیست؛ آن موارد باید جداگانه آزموده شوند. برای ورود Google در flavor آزمایشی، پیکربندی OAuth Android باید package name آزمایشی و SHA-1 گواهی امضای همان build را نیز مجاز کند؛ تا آن زمان موفقیت اتصال Drive در نسخه آزمایشی تأییدشده نیست.
- CI روی هر دو شاخه `main` و `develop` آزمون‌های مشترک و Build variantهای `stagingDebug` و `productionDebug` را اجرا می‌کند. Workflow دستی ساخت APK، variant آزمایشی `stagingDebug` را با نام Artifact برابر `GhestYar-Staging` تولید می‌کند و Workflow دستی Instrumentation نیز با task برابر `connectedStagingDebugAndroidTest` روی همین variant اجرا می‌شود.
- گردش انتشار: تغییرات ابتدا در `develop` توسعه داده می‌شوند؛ پس از موفقیت آزمون‌های لازم و تأیید مدیر پروژه، کد تأییدشده به `main` منتقل می‌شود. ساخت Release تولید فقط از کد تأییدشده `main` انجام خواهد شد.
- در این مرحله هیچ تغییری در اتصال SQLCipher به دیتابیس production انجام نشده است و هیچ Release یا ادغام `develop` به `main` صورت نگرفته است.
- **وضعیت اعتبارسنجی:** تعریف flavorها، تغییر Workflowها و مستندسازی در شاخه `develop` ثبت شده‌اند؛ Build واقعی Gradle، نصب هم‌زمان دو APK و اجرای مجدد Instrumentation هنوز باید از طریق GitHub Actions/دستگاه انجام و نتیجه آن ثبت شود.


### ۲۰۲۶-۱۲-۲۹ — محدودکردن CI خودکار به تغییرات صرفاً مستنداتی

- پیش از این اصلاح، Workflow فایل `.github/workflows/ci.yml` با هر Push یا Pull Request به `main` و `develop` اجرا می‌شد؛ چون فیلتر مسیر نداشت، تغییرات صرفاً مستنداتی نیز تست‌های مشترک و Build هر دو flavor را فعال می‌کردند.
- برای هر دو رویداد `push` و `pull_request`، فیلتر `paths-ignore` افزوده شد تا تغییرات صرفاً شامل فایل‌های Markdown/MDX، پوشه `docs/`، `project-memory/` یا `.agents/` از اجرای این CI مستثنا شوند.
- اگر همان تغییر علاوه بر مستندات شامل فایل کد، تنظیمات ساخت یا فایل دیگری خارج از الگوهای مستثنا باشد، CI همچنان اجرا می‌شود. تغییر خود فایل Workflow نیز مستثنا نیست و اجرای کنترل‌شده‌ای برای commit اصلاح انتظار می‌رود.
- Workflowهای دستی APK و Instrumentation تغییری نکرده‌اند.
- **وضعیت:** پیکربندی در شاخه `develop` ثبت می‌شود؛ نتیجه اجرای CI روی commit اصلاحی و آزمون رفتاری فیلتر مسیرها باید جداگانه بررسی شود. این تغییر به‌تنهایی Build یا Unit Test برنامه را تأیید نمی‌کند.


### ۲۰۲۶-۱۲-۲۹ — نتیجه CI شماره ۱۰۱ پس از اصلاح فیلتر مسیر

- CI شماره ۱۰۱ (Run ID: `52545846720`، شاخه `develop`، commit `e65426e65c3f38b6d3ebacd31ef083497fc5a355`) با نتیجه `failure` پایان یافت.
- علت: Gradle هنگام پیکربندی `composeApp/build.gradle.kts:106` خطای `ProductFlavor names cannot start with 'test'` داد.
- taskهای `:shared:testDebugUnitTest` و assembleها اجرا نشدند؛ در نتیجه این اجرا هیچ تأیید موفقی برای Unit Test یا Build فراهم نمی‌کند.
- شکست از مشکل نام flavor است و آزمون عملکرد `paths-ignore` محسوب نمی‌شود. اصلاح نام flavor و هماهنگ‌سازی variantها همچنان باز است.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52545846720


### ۲۰۲۶-۱۲-۲۹ — تأیید عملی فیلتر مسیر برای Push صرفاً مستنداتی

- یک commit آزمایشی صرفاً مستنداتی روی شاخه `develop` ثبت شد: `36a99e0e5bee57949f687c1b1f845169079960df`.
- محتوای commit فقط چهار فایل Markdown در `docs/features/` و `project-memory/` بود؛ هیچ کد، تنظیمات Gradle یا Workflow تغییر نکرد.
- فهرست GitHub Actions runs با محدودیت همان SHA و رویداد `push` بررسی شد و `total_count: 0` بازگشت؛ برای این commit هیچ Workflow اجرا نشد.
- **نتیجه:** فیلتر `paths-ignore` در مسیر Push با تغییرات مستنداتی مستقل، به‌صورت عملی تأیید شد. رفتار Pull Request در این آزمون جداگانه آزمایش نشده است.
- این تأیید فقط درباره trigger شدن CI است؛ هیچ نتیجه‌ای درباره Build یا Unit Test برنامه ایجاد نمی‌کند.


### ۲۰۲۶-۱۲-۲۹ — اصلاح نام flavor آزمایشی Gradle

- نام Product Flavor از `test` به `staging` تغییر داده شد؛ نام قبلی با قاعده Android Gradle Plugin تداخل داشت و پیکربندی Gradle را با خطای `ProductFlavor names cannot start with 'test'` متوقف می‌کرد.
- شناسه بسته آزمایشی عمداً بدون تغییر نگه داشته شد: `com.alfamaniya.ghestyar.test`؛ در نتیجه `applicationIdSuffix = ".test"` و `versionNameSuffix = "-test"` حفظ شدند. نام نمایشی برنامه نیز همچنان «قسط‌یار (آزمایشی)» است.
- taskها و مسیرهای خروجی هماهنگ شدند:
  - CI: `:composeApp:assembleStagingDebug` به‌جای `:composeApp:assembleTestDebug`.
  - APK دستی: `:composeApp:assembleStagingDebug` و خروجی `composeApp/build/outputs/apk/staging/debug/GhestYar-Staging.apk`.
  - Instrumentation: `:composeApp:connectedStagingDebugAndroidTest` و مسیرهای گزارش `stagingDebug`.
- Build و آزمون روی commit اصلاح هنوز باید از نتیجه CI کنترل‌شده تأیید شوند؛ تغییر نام در سورس به‌تنهایی موفقیت Build را اثبات نمی‌کند.


### ۲۰۲۶-۱۲-۲۹ — تأیید CI پس از اصلاح نام flavor

- اجرای CI شماره ۱۰۲ (Run ID: `52547456589`) روی شاخه `develop` و commit `5ea00627f89d93424a23d0898ad8d4eee0051e7f` با نتیجه `success` پایان یافت.
- taskهای اجراشده در Workflow: `:shared:testDebugUnitTest`، `:composeApp:assembleStagingDebug` و `:composeApp:assembleProductionDebug`.
- لاگ Gradle عبارت `BUILD SUCCESSFUL` و خروجی job وضعیت `success` را ثبت کرده است؛ بنابراین Unit Testهای مشترک و هر دو Debug APK در همین commit تأیید شدند.
- شواهد: https://github.com/alfamaniya/GhestYar/actions/runs/52547456589
- **محدودیت اعتبارسنجی:** این اجرا شامل Instrumentation، نصب روی دستگاه فیزیکی یا آزمون ورود Google Drive نیست.
- Workflow مستقل Instrumentation برای variant جدید با task `:composeApp:connectedStagingDebugAndroidTest` و مسیر گزارش `stagingDebug` هماهنگ و در GitHub فعال است؛ اجرای دستی آن هنوز انجام نشده و نتیجه‌ای برای این commit وجود ندارد.
