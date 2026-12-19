package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

// Public Firebase client configuration matching google-services.json.
// Ensures Firebase Auth, Firestore, and AI Logic initialize cleanly even if a CI/GitHub
// APK build ran without bundling app/google-services.json resources.
private const val FALLBACK_PROJECT_ID = "gen-lang-client-0881797272"
private const val FALLBACK_APPLICATION_ID = "1:323139697268:android:3093c239219c3e81a1ef21"
private const val FALLBACK_API_KEY = "AIzaSyCFWh4jVy_5f0Wu23RXbomElNTlBsRRGr4"
private const val FALLBACK_STORAGE_BUCKET = "gen-lang-client-0881797272.firebasestorage.app"
private const val FALLBACK_GCM_SENDER_ID = "323139697268"
private const val FALLBACK_FIRESTORE_DB_ID =
    "ai-studio-android-zaraai-5ef24daf-a835-4b9a-b61c-c2e23820105b"

fun ensureFirebaseSafe(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            true
        } else {
            val defaultApp = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
            if (defaultApp != null) {
                true
            } else {
                val options = FirebaseOptions.Builder()
                    .setProjectId(FALLBACK_PROJECT_ID)
                    .setApplicationId(FALLBACK_APPLICATION_ID)
                    .setApiKey(FALLBACK_API_KEY)
                    .setStorageBucket(FALLBACK_STORAGE_BUCKET)
                    .setGcmSenderId(FALLBACK_GCM_SENDER_ID)
                    .build()
                val initialized = FirebaseApp.initializeApp(appContext, options) != null
                if (initialized) {
                    Log.i(TAG, "FirebaseApp initialized via built-in FirebaseOptions fallback.")
                }
                initialized
            }
        }
    } catch (t: Throwable) {
        Log.w(TAG, "FirebaseApp unavailable in this build: ${t.message}")
        false
    }
}

fun safeFirebaseAuth(): FirebaseAuth? = runCatching {
    FirebaseApp.getInstance()
    Firebase.auth
}.getOrNull()

fun safeFirebaseFirestore(databaseId: String): FirebaseFirestore? = runCatching {
    FirebaseApp.getInstance()
    FirebaseFirestore.getInstance(databaseId.ifBlank { FALLBACK_FIRESTORE_DB_ID })
}.getOrNull()

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (!ensureFirebaseSafe(context)) {
            Log.w(TAG, "Skipping AppCheck: FirebaseApp not configured in this APK.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures DebugAppCheckProviderFactory reads the token immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
