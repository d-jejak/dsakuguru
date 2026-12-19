package com.example.util

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.ceil

/**
 * Persistent brute-force & credential-stuffing guard for Login and Self-Service Password Reset.
 * Locks an account identifier temporarily after repeated failed attempts:
 *  - 5 consecutive failures -> 3-minute cooldown
 *  - 8+ consecutive failures -> 10-minute cooldown
 */
object LoginSecurityGuard {

    enum class Scope(val key: String) {
        LOGIN("login"),
        PASSWORD_RESET("pwd_reset")
    }

    data class FailureFeedback(
        val lockedNow: Boolean,
        val remainingAttempts: Int,
        val lockRemainingMs: Long
    )

    private const val PREF_NAME = "dsaku_login_security_guard"
    private const val SOFT_LOCK_THRESHOLD = 5
    private const val HARD_LOCK_THRESHOLD = 8
    private const val SOFT_LOCK_DURATION_MS = 3L * 60L * 1000L
    private const val HARD_LOCK_DURATION_MS = 10L * 60L * 1000L

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun normalizedKey(scope: Scope, email: String): String {
        val safeEmail = email.trim().lowercase().replace(Regex("[^a-z0-9@._+-]"), "_")
        return "${scope.key}_$safeEmail"
    }

    /**
     * Returns remaining lockout duration in milliseconds, or `0L` if attempts are currently allowed.
     */
    fun getRemainingLockMillis(
        context: Context,
        scope: Scope,
        email: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val base = normalizedKey(scope, email)
        val p = prefs(context)
        val lockedUntil = p.getLong("${base}_until", 0L)
        if (lockedUntil <= nowMillis) {
            return 0L
        }
        return lockedUntil - nowMillis
    }

    /**
     * Records a failed attempt and returns whether the account just entered temporary lockout.
     */
    fun recordFailure(
        context: Context,
        scope: Scope,
        email: String,
        nowMillis: Long = System.currentTimeMillis()
    ): FailureFeedback {
        val base = normalizedKey(scope, email)
        val p = prefs(context)
        val nextCount = p.getInt("${base}_count", 0) + 1
        val lockDuration = when {
            nextCount >= HARD_LOCK_THRESHOLD -> HARD_LOCK_DURATION_MS
            nextCount >= SOFT_LOCK_THRESHOLD -> SOFT_LOCK_DURATION_MS
            else -> 0L
        }
        val editor = p.edit().putInt("${base}_count", nextCount)
        if (lockDuration > 0L) {
            editor.putLong("${base}_until", nowMillis + lockDuration)
        }
        editor.apply()

        return FailureFeedback(
            lockedNow = lockDuration > 0L,
            remainingAttempts = (SOFT_LOCK_THRESHOLD - nextCount).coerceAtLeast(0),
            lockRemainingMs = lockDuration
        )
    }

    /**
     * Clears failure counter & cooldown immediately after successful authentication/reset.
     */
    fun clearFailures(context: Context, scope: Scope, email: String) {
        val base = normalizedKey(scope, email)
        prefs(context).edit()
            .remove("${base}_count")
            .remove("${base}_until")
            .apply()
    }

    fun formatLockMessage(scope: Scope, remainingMs: Long): String {
        val totalSeconds = ceil(remainingMs / 1000.0).toLong().coerceAtLeast(1L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val timeText = when {
            minutes > 0L && seconds > 0L -> "$minutes menit $seconds detik"
            minutes > 0L -> "$minutes menit"
            else -> "$seconds detik"
        }
        return when (scope) {
            Scope.LOGIN ->
                "Terlalu banyak percobaan login gagal. Demi keamanan akun, coba lagi dalam $timeText."
            Scope.PASSWORD_RESET ->
                "Terlalu banyak percobaan verifikasi gagal. Coba lagi dalam $timeText atau hubungi Admin sekolah."
        }
    }
}
