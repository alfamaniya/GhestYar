# سند قابلیت: حساب کاربری و ورود با Google از طریق Supabase

## وضعیت جاری — ۲۰۲۶-۱۲-۲۶

اتصال سمت Android به Supabase Auth برای ورود با حساب Google پیاده‌سازی شده است؛ تکمیل ورود واقعی هنوز به فعال‌سازی Google Provider و ثبت Redirect URLها در داشبورد Supabase و Google Cloud نیاز دارد.

- پروژه Supabase: `lntinvtsppetohgnkvzl` در منطقه `eu-west-1`.
- SDK: `supabase-kt 3.0.3` با Ktor `3.0.1`؛ این نسخه با Kotlin `2.1.21` سازگار است. نسخه‌های جدیدتر بررسی‌شده به Kotlin جدیدتری نیاز دارند و بدون تغییر نسخه Kotlin پروژه انتخاب نشدند.
- جریان OAuth با PKCE و deep link اختصاصی `ghestyar://auth` استفاده می‌شود.
- نشست Supabase روی دستگاه توسط SDK ذخیره و تمدید می‌شود.
- ورود از صفحه حساب انجام می‌شود؛ شروع برنامه همچنان HOME است و استفاده محلی/آفلاین حفظ می‌شود.
- Google Drive Backup مستقل از Supabase Auth باقی می‌ماند.
- هیچ جدول، داده اقساط یا ساختار دیتابیس Supabase در این مرحله تغییر نکرده است.

## پیکربندی لازم در داشبورد

1. در Supabase > Authentication > Sign In / Providers، ارائه‌دهنده Google را فعال کن.
2. در Google Cloud یک OAuth Client از نوع Web application ایجاد کن.
3. این callback را در Authorized redirect URIs کلاینت Google ثبت کن:
   `https://lntinvtsppetohgnkvzl.supabase.co/auth/v1/callback`
4. Web Client ID و Client Secret را فقط در تنظیمات Google Provider داشبورد Supabase وارد کن؛ آن‌ها را در اپ یا GitHub commit نکن.
5. در Supabase > Authentication > URL Configuration، آدرس زیر را به Redirect URLs اضافه کن:
   `ghestyar://auth`

فایل بارگذاری‌شده `google-services.json` متعلق به پروژه Firebase قدیمی `ghestyar-2630d` است و OAuth client ثبت‌شده‌ای در آن وجود ندارد؛ این فایل برای Supabase Auth استفاده نمی‌شود و نباید وارد مخزن شود.

## فایل‌های جاری

- `feature/account/AccountScreen.kt`: نمایش وضعیت حساب، ورود Google و خروج.
- `feature/account/AccountUiState.kt`: state مشترک صفحه حساب.
- `feature/account/SupabaseAuthClient.kt`: ساخت Supabase client و تنظیم Auth/PKCE.
- `ui/MainScreen.kt` و `ui/navigation/AppScreenContent.kt`: اتصال state و callbackهای صفحه.
- `MainActivity.kt`: اجرای OAuth، دریافت deep link و مشاهده وضعیت نشست.
- `AndroidManifest.xml`: ثبت deep link و `singleTop`.
- `composeApp/build.gradle.kts`: وابستگی‌های Auth/Ktor و desugaring برای حفظ minSdk 24.

## معیارهای پذیرش

- [ ] صفحه حساب وضعیت نشست را پس از باز و بسته شدن برنامه درست نمایش دهد.
- [ ] ورود Google پس از تکمیل پیکربندی Provider به برنامه بازگردد.
- [ ] ایمیل حساب واردشده نمایش داده شود.
- [ ] خروج از حساب نشست محلی Supabase را خاتمه دهد.
- [ ] خطای شبکه یا Provider غیرفعال باعث بسته‌شدن برنامه نشود.
- [ ] استفاده محلی و داده‌های SQLDelight حفظ شوند.
- [ ] Google Drive Backup بدون وابستگی به Supabase Auth کار کند.
- [ ] Build و آزمون روی دستگاه واقعی تأیید شوند.

## تاریخچه

### 2026-12-26 — اتصال صفحه حساب به Supabase Auth
- SDK پایدار سازگار با Kotlin فعلی انتخاب شد؛ نسخه Kotlin، AGP و Gradle پروژه تغییر نکرد.
- ورود Google با OAuth/PKCE و deep link اضافه شد.
- صفحه حساب از حالت توضیح محلی به نمایش وضعیت ورود و کنترل ورود/خروج ارتقا یافت.
- Google Drive Backup و شروع مستقیم برنامه از HOME حفظ شدند.
- پیکربندی Google Provider در داشبورد و آزمون واقعی ورود هنوز باقی است.
- Build و آزمون روی گوشی هنوز انجام/تأیید نشده است.
