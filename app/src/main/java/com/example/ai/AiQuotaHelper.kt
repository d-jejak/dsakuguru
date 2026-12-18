package com.example.ai

import com.google.firebase.ai.type.QuotaExceededException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.max

/**
 * Represents an active AI API quota / rate-limit cooldown window persisted
 * across app restarts so teachers know exactly when Asisten AI becomes active again.
 */
data class AiQuotaStatus(
    val resetAtMillis: Long,
    val isDailyLimit: Boolean,
    val reason: String
) {
    fun isActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        resetAtMillis > nowMillis

    fun remainingMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        max(0L, resetAtMillis - nowMillis)
}

/**
 * Typed exception emitted by [PerangkatAiService] when both primary and fallback
 * AI models reject requests due to API quota or rate-limit exhaustion.
 */
class AiQuotaLimitException(
    val status: AiQuotaStatus,
    cause: Throwable? = null
) : Exception(AiQuotaHelper.buildUserFacingMessage(status), cause)

object AiQuotaHelper {

    private val QUOTA_HTTP_REGEX = Regex("\\b429\\b")
    private val QUOTA_KEYWORDS = listOf(
        "quota",
        "resource_exhausted",
        "resource exhausted",
        "rate limit",
        "rate_limit",
        "too many requests",
        "exceeded your current quota",
        "requests per day",
        "requests per minute"
    )
    private val DAILY_KEYWORDS = listOf(
        "per day",
        "per_day",
        "daily",
        "rpd",
        "requests_per_day",
        "tokens_per_day",
        "limit: 0",
        "free_tier_requests"
    )
    private val MINUTE_KEYWORDS = listOf(
        "per minute",
        "per_minute",
        "rpm",
        "tpm",
        "rate limit",
        "rate_limit",
        "too many requests",
        "burst",
        "concurrent",
        "overloaded"
    )
    private val RETRY_IN_REGEX = Regex(
        """retry\s+(?:in|after)\s+(\d+(?:\.\d+)?)\s*(s|sec|second|seconds|m|min|minute|minutes|h|hour|hours)\b""",
        RegexOption.IGNORE_CASE
    )
    private val RETRY_DELAY_FIELD_REGEX = Regex(
        """retryDelay["']?\s*[:=]\s*["']?(\d+)(?:\.\d+)?s""",
        RegexOption.IGNORE_CASE
    )

    private const val DEFAULT_TEMPORARY_COOLDOWN_MS = 2L * 60L * 1000L // 2 minutes
    private const val MIN_TEMPORARY_COOLDOWN_MS = 30L * 1000L // 30 seconds
    private const val DAILY_RESET_SAFETY_BUFFER_MINUTES = 2

    fun isQuotaOrRateLimitError(e: Throwable): Boolean {
        if (e is AiQuotaLimitException) return true
        var cursor: Throwable? = e
        var depth = 0
        while (cursor != null && depth < 5) {
            if (cursor is QuotaExceededException) return true
            val msg = cursor.message.orEmpty().lowercase(Locale.ROOT)
            if (QUOTA_HTTP_REGEX.containsMatchIn(msg) || QUOTA_KEYWORDS.any { it in msg }) {
                return true
            }
            cursor = cursor.cause
            depth++
        }
        return false
    }

    fun buildQuotaException(
        e: Throwable,
        nowMillis: Long = System.currentTimeMillis()
    ): AiQuotaLimitException {
        if (e is AiQuotaLimitException) return e

        val combinedMsg = collectMessages(e).lowercase(Locale.ROOT)
        val parsedDelayMs = parseRetryDelayMillis(combinedMsg)
        val hasDailyMarker = DAILY_KEYWORDS.any { it in combinedMsg }
        val hasMinuteMarker = MINUTE_KEYWORDS.any { it in combinedMsg }

        val status = when {
            hasDailyMarker -> {
                val resetAt = computeNextDailyResetMillis(nowMillis)
                AiQuotaStatus(
                    resetAtMillis = resetAt,
                    isDailyLimit = true,
                    reason = "Kuota harian AI sedang penuh untuk seluruh pengguna."
                )
            }
            parsedDelayMs != null && parsedDelayMs <= 15L * 60L * 1000L -> {
                val safeDelay = max(MIN_TEMPORARY_COOLDOWN_MS, parsedDelayMs)
                AiQuotaStatus(
                    resetAtMillis = nowMillis + safeDelay,
                    isDailyLimit = false,
                    reason = "Antrean permintaan AI sedang padat (batas per menit tercapai)."
                )
            }
            hasMinuteMarker -> {
                AiQuotaStatus(
                    resetAtMillis = nowMillis + DEFAULT_TEMPORARY_COOLDOWN_MS,
                    isDailyLimit = false,
                    reason = "Antrean permintaan AI sedang padat karena banyak guru membuat perangkat bersamaan."
                )
            }
            else -> {
                // Default for QuotaExceededException / unspecified quota exhaustion:
                // assume daily quota reset at next Pacific midnight so teacher gets accurate wake-up alert.
                val resetAt = computeNextDailyResetMillis(nowMillis)
                AiQuotaStatus(
                    resetAtMillis = resetAt,
                    isDailyLimit = true,
                    reason = "Batas kuota harian layanan Asisten AI telah tercapai."
                )
            }
        }
        return AiQuotaLimitException(status = status, cause = e)
    }

    /**
     * Computes the next Google Gemini API daily quota reset window:
     * 00:02 America/Los_Angeles (midnight Pacific Time + 2-minute safety margin),
     * returned as UTC epoch milliseconds for accurate conversion to WIB / WITA / WIT.
     */
    fun computeNextDailyResetMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val pacificTz = TimeZone.getTimeZone("America/Los_Angeles")
        val cal = Calendar.getInstance(pacificTz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, DAILY_RESET_SAFETY_BUFFER_MINUTES)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatLocalClockWithZone(epochMillis: Long): String {
        val tz = TimeZone.getDefault()
        val sdf = SimpleDateFormat("HH.mm", Locale("id", "ID")).apply {
            timeZone = tz
        }
        val clock = sdf.format(Date(epochMillis))
        val zoneLabel = resolveIndonesianZoneLabel(tz, epochMillis)
        return "Pukul $clock $zoneLabel"
    }

    fun formatLocalResetLabel(
        epochMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val sameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        val dayPrefix = if (sameDay) "hari ini" else "besok"
        return "$dayPrefix ${formatLocalClockWithZone(epochMillis)}"
    }

    fun formatCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "00:00"
        val totalSeconds = ceil(remainingMillis / 1000.0).toLong().coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0L -> String.format(Locale("id", "ID"), "%d jam %02d menit %02d detik", hours, minutes, seconds)
            minutes > 0L -> String.format(Locale("id", "ID"), "%d menit %02d detik", minutes, seconds)
            else -> String.format(Locale("id", "ID"), "%d detik", seconds)
        }
    }

    fun buildUserFacingMessage(
        status: AiQuotaStatus,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val resetLabel = formatLocalResetLabel(status.resetAtMillis, nowMillis)
        return if (status.isDailyLimit) {
            "Limit harian Asisten AI sedang habis. Layanan diperkirakan aktif kembali $resetLabel. Notifikasi HP otomatis akan memberi tahu Anda saat sudah siap."
        } else {
            "Server Asisten AI sedang padat sementara. Diperkirakan aktif kembali $resetLabel. Notifikasi HP akan memberi tahu Anda saat sudah siap."
        }
    }

    private fun resolveIndonesianZoneLabel(tz: TimeZone, epochMillis: Long): String {
        return when (tz.getOffset(epochMillis)) {
            7 * 3_600_000 -> "WIB"
            8 * 3_600_000 -> "WITA"
            9 * 3_600_000 -> "WIT"
            else -> tz.getDisplayName(tz.inDaylightTime(Date(epochMillis)), TimeZone.SHORT, Locale("id", "ID"))
        }
    }

    private fun parseRetryDelayMillis(message: String): Long? {
        RETRY_IN_REGEX.find(message)?.let { match ->
            val value = match.groupValues[1].toDoubleOrNull() ?: return@let
            val unit = match.groupValues[2].lowercase(Locale.ROOT)
            val multiplier = when {
                unit.startsWith("h") -> 3_600_000.0
                unit.startsWith("m") -> 60_000.0
                else -> 1_000.0
            }
            val millis = (value * multiplier).toLong()
            if (millis > 0L) return millis
        }
        RETRY_DELAY_FIELD_REGEX.find(message)?.let { match ->
            val seconds = match.groupValues[1].toLongOrNull() ?: return@let
            if (seconds > 0L) return seconds * 1_000L
        }
        return null
    }

    private fun collectMessages(e: Throwable): String {
        val sb = StringBuilder()
        var cursor: Throwable? = e
        var depth = 0
        while (cursor != null && depth < 5) {
            val msg = cursor.message
            if (!msg.isNullOrBlank()) {
                if (sb.isNotEmpty()) sb.append(" | ")
                sb.append(msg)
            }
            cursor = cursor.cause
            depth++
        }
        return sb.toString()
    }
}
