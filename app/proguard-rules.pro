# Add project specific ProGuard rules here.
# Keep line numbers for clearer crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ZXing QR code encoder/decoder
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Firebase AI Logic & App Check / reCAPTCHA
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.android.recaptcha.**

# Coroutines & reflection metadata
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
