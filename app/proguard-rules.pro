# Add project specific ProGuard rules here.
#
# Audit notes (release minification, 2026-12):
# - App code has no Class.forName / java.lang.reflect / Serializable /
#   ServiceLoader / Parcelable usage. JSON is manual org.json with literal
#   string keys (LocalStorage, QrCodeHelper, GroupInviteHelper,
#   GeminiCardGenerator, AppUpdateManager), so no model keep rules are
#   needed for serialization.
# - The one name-based persistence is enums: AppThemeMode, MissionOutcome
#   and MissionPhase are stored via Enum.name in SharedPreferences/JSON
#   and restored with valueOf(...) in LocalStorage. Their constant names
#   must survive obfuscation, otherwise saved settings/sessions from
#   earlier versions would silently fall back to defaults.

# Keep line numbers for clearer crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Persisted enum constant names (see audit note above). Scoped to the
# app package; covers AppThemeMode, MissionOutcome and MissionPhase
# plus any future persisted enum.
-keepclassmembers enum com.example.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ZXing QR code encoder/decoder: used only through direct references
# (QRCodeWriter, MultiFormatReader, HybridBinarizer, ...) in
# QrCodeHelper, with no reflection, so no keep rule is needed and R8
# can shrink the unused barcode formats. dontwarn stays for optional
# references inside the library.
-dontwarn com.google.zxing.**

# Firebase AI Logic & App Check / reCAPTCHA
# These SDKs use reflection/ServiceLoader-style initialization
# internally (Firebase component discovery, reCAPTCHA provider).
# The broad keeps are intentionally retained for the first minified
# build; narrowing them to the SDKs' own consumer rules is a
# follow-up once a minified APK has passed a device test of the
# Gemini/App Check path.
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.android.recaptcha.**

# Coroutines & reflection metadata
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
