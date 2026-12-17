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

@Volatile
private var installedRecaptchaSiteKey: String? = null

@Volatile
private var firstRootAppCheckError: String? = null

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
                installedRecaptchaSiteKey = null
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeAppCheckProviderSummary = "Debug/HarnessToken"
                Log.d(TAG, "App Check debug secret configured and DebugAppCheckProviderFactory installed.")
            } else if (harnessPrefs.getBoolean(HARNESS_ACTIVE_KEY, false)) {
                installedRecaptchaSiteKey = null
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeAppCheckProviderSummary = "Debug/HarnessTokenCached"
                Log.d(TAG, "Reused harness App Check debug provider on activity relaunch.")
            } else if (installRecaptchaProviderIfAvailable(context, isDebugBuild = true)) {
                Log.d(TAG, "No debug token in Intent; installed RecaptchaAppCheckProviderFactory.")
            } else {
                installedRecaptchaSiteKey = null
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

    // Avoid reinstalling the same factory repeatedly on activity recreations
    if (installedRecaptchaSiteKey != siteKey) {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey),
            true
        )
        installedRecaptchaSiteKey = siteKey
    }
    val prefix = siteKey.take(6)
    activeAppCheckProviderSummary = if (isDebugBuild) {
        "Debug/reCAPTCHA($prefix...)"
    } else {
        "Release/reCAPTCHA($prefix...)"
    }
    Log.d(TAG, "RecaptchaAppCheckProviderFactory ready ($activeAppCheckProviderSummary).")
    return true
}

/**
 * Fetches or reuses the cached Firebase App Check token BEFORE invoking Firebase AI.
 * - On success: the valid token is cached by FirebaseAppCheck and reused immediately by Firebase.ai
 *   (no extra network request).
 * - On failure: captures the exact first underlying provider/server exception BEFORE FirebaseAppCheck
 *   RetryManager masks subsequent retries as "Too many attempts.".
 *
 * Returns null if a valid token is ready, or a human-readable diagnostic error if attestation failed.
 */
suspend fun ensureAppCheckTokenReady(): String? {
    val mode = activeAppCheckProviderSummary
    val probe = withTimeoutOrNull(12_000L) {
        suspendCancellableCoroutine<Result<String>> { cont ->
            try {
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(false)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) {
                            cont.resume(Result.success(result.token))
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

    if (probe == null) {
        return "[$mode] Waktu pengambilan token App Check habis (>12 detik). Periksa koneksi internet atau Google Play Services."
    }

    if (probe.isFailure) {
        val err = probe.exceptionOrNull()
        val fullDetail = formatExceptionChain(err)
        val isLockout = fullDetail.contains("too many attempts", ignoreCase = true)
        if (!isLockout && firstRootAppCheckError == null) {
            firstRootAppCheckError = fullDetail
        }
        Log.e(TAG, "App Check token fetch failed ($mode): $fullDetail", err)
        val rootCause = firstRootAppCheckError
        return if (isLockout && rootCause != null) {
            "[$mode] Penyebab awal: $rootCause (Tutup paksa lalu buka ulang aplikasi untuk mencoba ulang)."
        } else if (isLockout) {
            "[$mode] App Check terkunci sementara (Too many attempts). Tutup paksa aplikasi lalu buka ulang sekali untuk melihat penyebab aslinya."
        } else {
            "[$mode] Detail server: $fullDetail"
        }
    }

    // Valid token obtained; clear any earlier failure marker
    firstRootAppCheckError = null
    return null
}

private fun formatExceptionChain(err: Throwable?): String {
    if (err == null) return "Unknown error"
    val parts = mutableListOf<String>()
    var current: Throwable? = err
    var depth = 0
    while (current != null && depth < 3) {
        val msg = current.message?.trim().orEmpty()
        val label = if (msg.isNotEmpty()) "${current.javaClass.simpleName}: $msg" else current.javaClass.simpleName
        if (label !in parts) parts.add(label)
        current = current.cause
        depth++
    }
    return parts.joinToString(" <- ").take(320)
}
