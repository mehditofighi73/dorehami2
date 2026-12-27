package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
var appCheckSourceLabel: String = "مقداردهی‌نشده"
    private set

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            // Implemented in src/debug with the real DebugAppCheckProviderFactory;
            // src/release has a no-op stub, so the debug provider and its
            // dependency are compiled out of the release artifact entirely.
            appCheckSourceLabel = installDebugAppCheck(context, intent)
        } else {
            val envSiteKey = BuildConfig.RECAPTCHA_SITE_KEY.trim()
            if (envSiteKey.isNotEmpty()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(envSiteKey)
                )
                appCheckSourceLabel = "BuildConfig.RECAPTCHA_SITE_KEY (...${envSiteKey.takeLast(6)})"
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed from BuildConfig.RECAPTCHA_SITE_KEY.")
            } else {
                val resId = context.resources.getIdentifier(
                    RECAPTCHA_SITE_KEY_RES,
                    "string",
                    context.packageName
                )
                if (resId != 0) {
                    val siteKey = context.getString(resId).trim()
                    if (siteKey.isNotEmpty()) {
                        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        appCheckSourceLabel = "firebase_applet_config.xml (...${siteKey.takeLast(6)})"
                        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed from recaptcha_site_key resource.")
                    } else {
                        appCheckSourceLabel = "کلید خالی است"
                        Log.e(TAG, "recaptcha_site_key resource string is blank.")
                    }
                } else {
                    appCheckSourceLabel = "منبع recaptcha_site_key پیدا نشد"
                    Log.e(TAG, "recaptcha_site_key string resource not found in package.")
                }
            }
        }
    } catch (e: Exception) {
        appCheckSourceLabel = "خطای راه‌اندازی: ${e::class.simpleName}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
