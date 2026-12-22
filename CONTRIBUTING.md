# راهنمای مشارکت در «پاتوق ۲»

ممنون که به بهبود «پاتوق ۲» کمک می‌کنید! لطفاً قبل از ارسال Pull Request این نکات را رعایت کنید.

## پیش‌نیازها
- **JDK 21**
- **Android SDK** (مطابق `compileSdk` تنظیم‌شده در `app/build.gradle.kts`)

## دستورات رایج
```bash
# اجرای تست‌های واحد و Robolectric
./gradlew --no-daemon --no-configuration-cache testDebugUnitTest

# بررسی Android Lint
./gradlew --no-daemon --no-configuration-cache lintDebug

# ساخت نسخه Debug
./gradlew --no-daemon --no-configuration-cache assembleDebug
```

## اصول طراحی و حریم خصوصی
1. **آفلاین‌محور (Offline-First)**: هسته‌ی بازی‌ها نباید به اینترنت یا سرور وابسته باشد. قابلیت‌های هوش مصنوعی (Firebase AI Logic) کاملاً اختیاری هستند.
2. **حریم خصوصی «شاهنامه‌ی امشب»**: پاسخ‌های خصوصی بازیکنان در بازی «شاهنامه‌ی امشب» فقط در حافظه‌ی موقت (`remember`) نگه‌داری می‌شوند و هرگز نباید در `SharedPreferences`، کدهای QR دعوت‌نامه یا سرویس ابری ذخیره شوند.
3. **دسترس‌پذیری و راست‌به‌چپ (RTL)**: تمام متن‌های کاربری فارسی باشند، از `PatooghColors.current` / `MaterialTheme.colorScheme` به‌جای کد رنگ مستقیم استفاده کنید، و برای دکمه‌ها و کنترل‌های تعاملی حداقل ناحیه‌ی لمس `48.dp` و `contentDescription` / `testTag` قرار دهید.
4. **مدیریت کلیدها و امضا**: فایل‌های `google-services.json`، keystore امضای انتشار و کلیدهای API را هرگز در گیت کامیت یا در لاگ‌های CI چاپ نکنید.
5. **عدم تغییر شناسه‌های حیاتی**: `applicationId` و تنظیمات امضا (`signingConfigs`) را بدون هماهنگی تغییر ندهید.
