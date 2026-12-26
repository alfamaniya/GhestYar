# سند قابلیت: حساب کاربری و روش استفاده

> مرجع اصلی صفحه حساب کاربری، انتخاب حالت محلی/ابری، احراز هویت و توسعه روش‌های ورود.

## هدف
- در اولین اجرای برنامه، کاربر پیش از ورود به صفحه اصلی روش استفاده را انتخاب می‌کند.
- انتخاب‌ها: ورود با حساب گوگل یا ادامه بدون حساب گوگل با ذخیره‌سازی محلی.
- کاربر محلی در هر زمان از طریق آیکون حساب در هدر می‌تواند همین صفحه را دوباره باز کند.
- این قابلیت باید مستقل و توسعه‌پذیر باشد تا ورود با ایمیل، شماره موبایل یا ارائه‌دهنده‌های دیگر در آینده اضافه شود.

## رفتار تأییدشده
1. نبودن مقدار `access_mode` در تنظیمات محلی به معنی اولین اجرا/انتخاب‌نشدن روش است؛ مقصد آغازین `ACCOUNT` خواهد بود.
2. انتخاب «ادامه بدون گوگل» مقدار `local` را در تنظیمات خصوصی برنامه ذخیره و کاربر را به خانه هدایت می‌کند.
3. پس از انتخاب حالت محلی، اجرای بعدی مستقیماً به خانه می‌رود.
4. آیکون حساب در هدر، صفحه مستقل حساب را باز می‌کند.
5. انتخاب حالت محلی، داده‌های SQLDelight را حذف یا جابه‌جا نمی‌کند.
6. حساب Google برای احراز هویت با Google Drive یک موضوع جداست؛ مجوز Drive نباید به‌عنوان ورود کاربر یا احراز هویت Firebase تلقی شود.

## معماری و فایل‌ها
- `feature/account/AccountScreen.kt`: رابط مستقل و انتخاب روش استفاده.
- `androidMain/.../account/AccountPreferences.kt`: نگهداری انتخاب کاربر در SharedPreferences؛ مستقل از دیتابیس اقساط.
- `androidMain/.../account/GoogleAuthManager.kt`: انتخاب حساب با Credential Manager و تبادل Google ID token با Firebase Authentication.
- `ui/navigation/AppScreen.kt`: مقصد ACCOUNT و فراداده ناوبری.
- `ui/navigation/AppNavigationState.kt`: پشتیبانی از مقصد آغازین.
- `ui/navigation/AppScreenContent.kt`: واگذاری نمایش صفحه به feature حساب.
- `ui/MainScreen.kt`: نقطه اتصال هدر، صفحه حساب و ناوبری.
- `MainActivity.kt`: اتصال ذخیره‌سازی انتخاب کاربر و نقطه ورود احراز هویت Android.

## مرزهای امنیتی و داده
- اطلاعات اقساط همچنان در SQLDelight محلی ذخیره می‌شوند.
- انتخاب «بدون گوگل» نباید هیچ دسترسی یا داده محلی را محدود کند.
- وضعیت Firebase Authentication از انتخاب روش استفاده جداست؛ انتخاب روش فقط برای تعیین مسیر ورود اولیه نگهداری می‌شود. توکن Google در SharedPreferences یا فایل محلی ذخیره نمی‌شود.
- کلیدهای محرمانه Firebase یا service-role نباید در مخزن یا APK قرار گیرند.
- Google Drive backup همچنان مستقل است و نباید با حساب ابری برنامه یکی فرض شود.

## وضعیت اتصال گوگل
- صفحه انتخاب و نقطه اتصال callback ایجاد شده است.
- Firebase Authentication با Google Credential Manager در لایه Android پیاده‌سازی شده است؛ فایل `google-services.json` در مخزن نگهداری نمی‌شود.
- فایل پیکربندی دریافتی از Firebase با `project_id=ghestyar-2630d`، شناسه بسته `com.alfamaniya.ghestyar` و SHA-1 ثبت‌شده در Firebase مطابقت دارد. این فایل برای build باید از GitHub Actions Secret تزریق شود، نه اینکه commit شود.
- Workflow از Secret چندخطی `GHESYAR_GOOGLE_SERVICES_JSON` فایل را موقتاً در `composeApp/google-services.json` ایجاد می‌کند، شناسه پروژه و package را بررسی می‌کند و پس از مرحله Build آن را از workspace پاک می‌کند.
- دکمه گوگل، انتخاب حساب را با Credential Manager نمایش می‌دهد و Google ID token را با `GoogleAuthProvider` به Firebase Authentication می‌دهد.
- شناسه Web OAuth از منبع تولیدشده `R.string.default_web_client_id` خوانده می‌شود؛ این شناسه باید از ورودی نوع Web در فایل Firebase بیاید، نه Android client ID.
- پس از ورود موفق، حالت `google` در SharedPreferences ثبت می‌شود و صفحه حساب به خانه می‌رود. حالت `local` همچنان مستقل باقی می‌ماند.
- در شروع برنامه، حالت Google فقط وقتی معتبر شناخته می‌شود که Firebase کاربر جاری داشته باشد؛ انتخاب محلی بدون نیاز به Firebase حفظ می‌شود.
- پیاده‌سازی کد انجام شده، اما Build، نصب و ورود واقعی هنوز با GitHub Actions و دستگاه کاربر آزمایش نشده‌اند.
- نباید ورود Google Drive را جایگزین Google Sign-In کرد.

## ثبت SHA fingerprint برای Firebase
- Workflow دستی `.github/workflows/android-apk.yml` پس از آماده‌سازی keystore امضای Debug، فقط SHA-1 و SHA-256 گواهی را با `keytool` در لاگ GitHub Actions چاپ می‌کند.
- مقادیر password و alias از GitHub Secrets خوانده می‌شوند و در خروجی چاپ نمی‌شوند؛ خود keystore نیز artifact یا commit نمی‌شود.
- پس از اجرای دستی Workflow، دو مقدار SHA-1 و SHA-256 را از مرحله **Print Firebase SHA certificate fingerprints** بردار و در Firebase Console > Project settings > Your apps > Android app > SHA certificate fingerprints با **Add fingerprint** ثبت کن.
- این تغییر فقط Workflow را آماده می‌کند؛ تا اجرای موفق آن و ثبت مقادیر در Firebase، SHAها ثبت‌شده محسوب نمی‌شوند.

## آزمون‌های پذیرش
- [ ] نصب تازه: صفحه حساب پیش از خانه نمایش داده شود.
- [ ] انتخاب محلی: خانه باز شود و پس از بستن/اجرای مجدد برنامه انتخاب حفظ شود.
- [ ] انتخاب محلی، اقساط موجود را حفظ کند.
- [ ] آیکون حساب از هدر صفحه حساب را باز کند.
- [ ] بازگشت از صفحه حساب پس از انتخاب محلی به صفحه قبلی/خانه برگردد.
- [ ] Secret مخزن `GHESYAR_GOOGLE_SERVICES_JSON` با محتوای کامل فایل Firebase تنظیم شود.
- [ ] Workflow فایل Firebase را فقط به‌صورت موقت بسازد و شناسه پروژه/package را بررسی کند.
- [ ] Workflow مقدارهای SHA-1 و SHA-256 را بدون افشای secrets چاپ کند.
- [ ] Build اندروید با Firebase Google Services plugin و Secret انجام شود.
- [ ] ورود گوگل روی دستگاه واقعی و ساخت/نمایش کاربر در Firebase Authentication آزمایش شود.
- [ ] بستن و اجرای مجدد برنامه پس از ورود گوگل، ورود را حفظ کند.
- [ ] لغو انتخاب حساب یا خطای شبکه پیام مناسب بدهد و برنامه را از کار نیندازد.
- [ ] خروج از حساب گوگل در آینده نباید داده محلی را حذف کند.

## تاریخچه
### 2026-12-26 — پایه‌گذاری صفحه حساب
- صفحه مستقل حساب با دو انتخاب گوگل و حالت محلی اضافه شد.
- حالت محلی در SharedPreferences ذخیره می‌شود و انتخاب آن کاربر را به خانه می‌برد.
- اجرای اول بدون انتخاب ذخیره‌شده به صفحه حساب هدایت می‌شود.
- آیکون حساب به بخش actions هدر افزوده شد و صفحه حساب را باز می‌کند.
- UI، navigation، preferences و نقطه ورود Android در فایل‌های مستقل تفکیک شده‌اند.
- Google Sign-In واقعی هنوز به‌دلیل نبود پیکربندی Firebase/OAuth متصل نشده است.
- Build، نصب و اجرای این تغییر هنوز تأیید نشده است.

### 2026-12-26 — آماده‌سازی SHA fingerprint
- Workflow دستی APK یک مرحله امن برای چاپ SHA-1 و SHA-256 گواهی Debug دریافت کرد.
- هیچ فایل کلید یا مقدار secret به مخزن اضافه نشده است.
- اجرای Workflow و ثبت fingerprintها در Firebase هنوز انجام نشده است.


### 2026-12-26 — پیاده‌سازی ورود Google با Firebase Authentication
- افزونه Google Services نسخه 4.6.0 به پیکربندی Gradle اضافه شد؛ نسخه‌های Gradle، AGP و Kotlin تغییر نکردند.
- Firebase Android BoM نسخه 33.16.0، Firebase Auth، Credential Manager، Google ID و پشتیبانی coroutine Task به وابستگی‌های Android اضافه شدند. نسخه BoM عمداً روی شاخه سازگار با Kotlin 2.1 نگه داشته شده است.
- منطق احراز هویت از `MainActivity` به `account/GoogleAuthManager.kt` منتقل شد تا با منطق مستقل Google Drive ترکیب نشود.
- ورود با Google ID token و Firebase `signInWithCredential` در `MainActivity` پیاده‌سازی شد.
- حالت احراز هویت‌شده `google` مستقل از حالت `local` ذخیره می‌شود؛ اطلاعات محلی و Google Drive Backup دست‌کاری نشده‌اند.
- Workflow موجود فایل JSON را از Secret تزریق می‌کند؛ فایل در مخزن Commit نمی‌شود.
- Build و تست دستگاه هنوز تأیید نشده‌اند.


### 2026-12-26 — اصلاح ناسازگاری Kotlin و Firebase
- اجرای GitHub Actions نشان داد Firebase Auth نسخه 25.0.0 (دریافت‌شده از BoM 35.3.0) با metadata نسخه 2.4.0 ساخته شده و با Kotlin 2.1.21 پروژه سازگار نیست.
- برای حفظ نسخه فعلی Kotlin/Gradle/AGP، Firebase BoM به 33.16.0 (که Firebase Auth 23.2.1 را مدیریت می‌کند) کاهش داده شد.
- باید Workflow دوباره اجرا شود تا سازگاری واقعی این ترکیب در کامپایل تأیید شود.


### 2026-12-26 — نمایش اطلاعات حساب گوگل در صفحه حساب
- علت گزارش‌شده پس از ورود واقعی: صفحه حساب فقط رابط انتخاب روش ورود را داشت و هیچ اطلاعاتی از Firebase user دریافت یا نمایش نمی‌داد.
- MainActivity اکنون نام نمایشی و ایمیل کاربر جاری Firebase را در state رابط نگه می‌دارد؛ این اطلاعات هنگام شروع برنامه و پس از ورود موفق مقداردهی می‌شوند.
- این دو مقدار از MainScreen و AppScreenContent به feature/account/AccountScreen.kt ارسال می‌شوند.
- وقتی حساب گوگل فعال است، صفحه حساب وضعیت اتصال، نام نمایشی (در صورت وجود) و ایمیل را نشان می‌دهد؛ گزینه‌های ورود/حالت محلی فقط در وضعیت بدون حساب نمایش داده می‌شوند.
- این اصلاح فقط نمایش اطلاعات حساب را اضافه می‌کند؛ خروج از حساب، Firebase، Google Drive Backup و داده‌های اقساط تغییر نمی‌کنند.
- Build و آزمون دستگاه برای این اصلاح در انتظار اجرای GitHub Actions و نصب APK جدید است.
