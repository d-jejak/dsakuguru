package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val HARNESS_PREFS_NAME = "dsaku_appcheck_harness_meta"
private const val HARNESS_ACTIVE_KEY = "harness_debug_token_active"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
var activeAppCheckProviderSummary: String = "Belum diinisialisasi"
    private set

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val harnessPrefs = context.getSharedPreferences(HARNESS_PREFS_NAME, Context.MODE_PRIVATE)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                if (prefs.getString(DEBUG_SECRET_KEY, null) != debugToken) {
                    // CRITICAL: MUST use commit() synchronously before DebugAppCheckProviderFactory reads it.
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                }
                if (!harnessPrefs.getBoolean(HARNESS_ACTIVE_KEY, false)) {
                    harnessPrefs.edit().putBoolean(HARNESS_ACTIVE_KEY, true).commit()
                }
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeAppCheckProviderSummary = "Debug/HarnessToken"
                Log.d(TAG, "App Check debug secret configured and DebugAppCheckProviderFactory installed.")
            } else if (harnessPrefs.getBoolean(HARNESS_ACTIVE_KEY, false)) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeAppCheckProviderSummary = "Debug/HarnessTokenCached"
                Log.d(TAG, "Reused harness App Check debug provider on activity relaunch.")
            } else if (installRecaptchaProviderIfAvailable(context, isDebugBuild = true)) {
                Log.d(TAG, "No debug token in Intent; installed RecaptchaAppCheckProviderFactory.")
            } else {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeAppCheckProviderSummary = "Debug/FallbackNoSiteKey"
                Log.w(TAG, "No debug token or recaptcha_site_key found; fell back to DebugAppCheckProviderFactory.")
            }
        } else {
            if (!installRecaptchaProviderIfAvailable(context, isDebugBuild = false)) {
                activeAppCheckProviderSummary = "Release/MissingSiteKey"
                Log.e(TAG, "recaptcha_site_key resource missing or blank in release build.")
            }
        }
    } catch (e: Exception) {
        activeAppCheckProviderSummary = "InitError(${e.javaClass.simpleName})"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProviderIfAvailable(context: Context, isDebugBuild: Boolean): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return false
    val siteKey = context.getString(resId).trim()
    if (siteKey.isBlank()) return false
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    val prefix = siteKey.take(6)
    activeAppCheckProviderSummary = if (isDebugBuild) {
        "Debug/reCAPTCHA($prefix...)"
    } else {
        "Release/reCAPTCHA($prefix...)"
    }
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed ($activeAppCheckProviderSummary).")
    return true
}

/**
 * Probes Firebase App Check directly when an AI request fails with an App Check error,
 * surfacing the underlying provider exception that Firebase AI SDK otherwise masks as
 * a generic "Firebase App Check token is invalid" error.
 */
suspend fun diagnoseAppCheckFailure(): String {
    val mode = activeAppCheckProviderSummary
    val probe = withTimeoutOrNull(6_000L) {
        suspendCancellableCoroutine<Result<String>> { cont ->
            try {
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(true)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) {
                            val tokenPresent = result.token.isNotBlank()
                            cont.resume(Result.success(if (tokenPresent) "token_ok" else "token_blank"))
                        }
                    }
                    .addOnFailureListener { err ->
                        if (cont.isActive) {
                            cont.resume(Result.failure(err))
                        }
                    }
            } catch (e: Exception) {
                if (cont.isActive) {
                    cont.resume(Result.failure(e))
                }
            }
        }
    }

    return when {
        probe == null -> "[$mode] Waktu pengambilan token App Check habis (periksa koneksi internet / Google Play Services)."
        probe.isFailure -> {
            val err = probe.exceptionOrNull()
            val detail = err?.localizedMessage?.take(180) ?: err?.javaClass?.simpleName ?: "Unknown"
            "[$mode] Gagal verifikasi App Check: $detail"
        }
        else -> "[$mode] Token berhasil dibuat (${probe.getOrNull()}), tetapi ditolak server Firebase AI."
    }
}
