# پاتوق ۲ | Patogh2

نسخهٔ اندرویدی مجموعهٔ بازی‌های دورهمی ایرانی و فال حافظ.

## مشخصات

- نام نمایشی: پاتوق ۲
- نام لاتین: Patogh2
- Application ID فعلی: `com.aistudio.patoogh.kzxqmp`
- حداقل Android: API 24
- Compile/Target SDK: API 36
- نسخهٔ اولیهٔ انتشار: `1.0.0` (versionCode: 2)

> شناسهٔ برنامه عمداً فعلاً تغییر نکرده است تا ثبت فعلی Firebase و هویت نصب حفظ شود. تغییر Application ID به ثبت اپ اندرویدی جدید در Firebase و تنظیم دوبارهٔ App Check نیاز دارد.

## ساخت محلی

برای تست:

```bash
./gradlew testDebugUnitTest assembleDebug
```

برای ساخت Release امضاشده، متغیرهای محیطی `KEYSTORE_PATH`، `STORE_PASSWORD` و `KEY_PASSWORD` باید تنظیم شوند. کلید امضا را هرگز در Git commit نکنید.

## GitHub Actions

Workflow در مسیر `.github/workflows/android-ci.yml`:
- تست‌های واحد را اجرا می‌کند.
- APKهای Debug و Release می‌سازد.
- امضای APK نهایی را بررسی می‌کند.
- APK امضاشده را به‌عنوان Artifact نگه می‌دارد.
- فقط برای tagهای `v*` و پس از تأمین تنظیمات Firebase، GitHub Release منتشر می‌کند.

### Secrets

این سه Secret برای امضای Release لازم‌اند و در مخزن به‌صورت رمزنگاری‌شده نگه‌داری می‌شوند:
- `ANDROID_KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_PASSWORD`

برای فعال بودن Gemini و Firebase App Check، فایل `google-services.json` متعلق به همین Android app باید به Base64 تبدیل و در Secret زیر ذخیره شود:
- `GOOGLE_SERVICES_JSON_BASE64`

این فایل نباید به مخزن عمومی commit شود. کلید عمومی reCAPTCHA در منبع فعلی fallback دارد؛ در صورت نیاز می‌توان مقدار جدید را با Secret اختیاری `RECAPTCHA_SITE_KEY` تزریق کرد.

بدون `GOOGLE_SERVICES_JSON_BASE64`، ساخت و بازی‌های محلی/آفلاین قابل انجام‌اند، اما قابلیت‌های Firebase AI/Gemini و App Check فعال نخواهند شد؛ بنابراین انتشار رسمی عمداً متوقف می‌ماند.
