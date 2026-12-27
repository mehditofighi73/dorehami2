package com.example.core

import android.content.Context
import android.content.Intent

/**
 * Release stub for the debug-only App Check setup in src/debug.
 * BuildConfig.DEBUG is false in release builds, so this is never called;
 * it exists so the release source set compiles without the
 * firebase-appcheck-debug dependency or any debug provider code.
 */
@Suppress("UNUSED_PARAMETER")
internal fun installDebugAppCheck(context: Context, intent: Intent?): String {
    return "Debug (در نسخهٔ انتشار موجود نیست)"
}
