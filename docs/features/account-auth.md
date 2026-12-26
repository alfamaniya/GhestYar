# سند قابلیت: حالت محلی و صفحه حساب

## وضعیت جاری — ۲۰۲۶-۱۲-۲۶
Firebase Authentication و ورود گوگل برای احراز هویت برنامه حذف شده‌اند. قسط‌یار در شروع مستقیماً وارد صفحه خانه می‌شود و برای استفاده از امکانات اصلی هیچ حسابی لازم نیست.

- اطلاعات اقساط در SQLDelight روی دستگاه ذخیره می‌شوند.
- صفحه حساب فقط توضیح می‌دهد که برنامه در حالت محلی کار می‌کند.
- Google Drive Backup یک اتصال مستقل با Android AuthorizationClient است و به Firebase Authentication وابسته نیست.
- اتصال Google Drive فقط برای پشتیبان‌گیری/بازیابی است؛ مجوز Drive به معنی حساب کاربری قسط‌یار نیست.
- حذف Firebase نباید داده‌های محلی یا مجوز مستقل Drive را پاک کند.

## فایل‌های جاری
- `feature/account/AccountScreen.kt`: توضیح حالت محلی.
- `ui/MainScreen.kt`: شروع مستقیم از HOME و دسترسی به صفحه حساب.
- `ui/navigation/AppScreenContent.kt`: واگذاری صفحه حساب.
- `MainActivity.kt`: چرخه عمر و مجوز Google Drive؛ بدون Firebase Authentication.

## موارد حذف‌شده
- Firebase Authentication و Firestore.
- Google Credential Manager و Google ID token exchange برای Firebase.
- انتخاب ورود Google به‌عنوان حساب برنامه، نمایش پروفایل Firebase و خروج از Firebase.
- وابستگی اجباری به فایل `google-services.json` و GitHub Secret مربوط به آن.

## معیارهای پذیرش
- [ ] اجرای اول مستقیماً صفحه خانه را نشان دهد.
- [ ] برنامه بدون اینترنت و بدون حساب قابل استفاده باشد.
- [ ] صفحه حساب بدون دکمه ورود گوگل نمایش داده شود.
- [ ] داده‌های SQLDelight پس از به‌روزرسانی نسخه حفظ شوند.
- [ ] Google Drive همچنان مستقل از Firebase قابل اتصال/پشتیبان‌گیری/بازیابی باشد.
- [ ] هیچ dependency، plugin، import یا runtime call از Firebase در build و source فعال باقی نماند.

## تاریخچه
### 2026-12-26 — حذف Firebase Authentication
- ورود Google مبتنی بر Firebase از اپ حذف شد.
- صفحه آغازین به HOME تغییر کرد و صفحه حساب به نمایش حالت محلی تبدیل شد.
- جریان Google Drive AuthorizationClient دست‌نخورده نگه داشته شد.
- Build و آزمون دستگاه این تغییر هنوز انجام نشده است.
