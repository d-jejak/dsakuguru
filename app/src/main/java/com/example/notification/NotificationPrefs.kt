package com.example.notification

import android.content.Context
import android.content.SharedPreferences
import com.example.ai.AiQuotaStatus

data class NotificationSettings(
    val scheduleReminderEnabled: Boolean = true,
    val adminMessageNotifEnabled: Boolean = true,
    val reminderLeadMinutes: Int = 15
)

/**
 * Synchronous, background-safe preference store for status-bar notifications
 * so BroadcastReceivers, BootReceiver, and JobService can access settings reliably
 * even when the main app process is closed.
 */
object NotificationPrefs {
    private const val PREF_NAME = "dsaku_notification_prefs"
    private const val KEY_SCHEDULE_ENABLED = "schedule_reminder_enabled"
    private const val KEY_ADMIN_ENABLED = "admin_message_notif_enabled"
    private const val KEY_LEAD_MINUTES = "reminder_lead_minutes"
    private const val KEY_PERMISSION_PROMPTED = "permission_prompted_once"
    private const val KEY_ACTIVE_USER_ID = "active_user_id"
    private const val KEY_SCHEDULED_IDS = "scheduled_alarm_ids"
    private const val KEY_AI_QUOTA_RESET_AT = "ai_quota_reset_at_ms"
    private const val KEY_AI_QUOTA_IS_DAILY = "ai_quota_is_daily"
    private const val KEY_AI_QUOTA_REASON = "ai_quota_reason"
    private const val KEY_HOLIDAY_DATES = "calendar_holiday_dates"

    val leadMinuteOptions: List<Int> = listOf(5, 10, 15, 30)

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadSettings(context: Context): NotificationSettings {
        val p = prefs(context)
        return NotificationSettings(
            scheduleReminderEnabled = p.getBoolean(KEY_SCHEDULE_ENABLED, true),
            adminMessageNotifEnabled = p.getBoolean(KEY_ADMIN_ENABLED, true),
            reminderLeadMinutes = p.getInt(KEY_LEAD_MINUTES, 15).coerceIn(5, 60)
        )
    }

    fun saveSettings(context: Context, settings: NotificationSettings) {
        prefs(context).edit()
            .putBoolean(KEY_SCHEDULE_ENABLED, settings.scheduleReminderEnabled)
            .putBoolean(KEY_ADMIN_ENABLED, settings.adminMessageNotifEnabled)
            .putInt(KEY_LEAD_MINUTES, settings.reminderLeadMinutes.coerceIn(5, 60))
            .apply()
    }

    fun wasPermissionPrompted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PERMISSION_PROMPTED, false)

    fun markPermissionPrompted(context: Context) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_PROMPTED, true).apply()
    }

    fun getActiveUserId(context: Context): String? =
        prefs(context).getString(KEY_ACTIVE_USER_ID, null)?.takeIf { it.isNotBlank() }

    fun setActiveUserId(context: Context, userId: String?) {
        prefs(context).edit().apply {
            if (userId.isNullOrBlank()) remove(KEY_ACTIVE_USER_ID)
            else putString(KEY_ACTIVE_USER_ID, userId)
        }.apply()
    }

    fun getScheduledAlarmIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_SCHEDULED_IDS, emptySet())?.toSet() ?: emptySet()

    fun setScheduledAlarmIds(context: Context, ids: Set<String>) {
        prefs(context).edit().putStringSet(KEY_SCHEDULED_IDS, ids).apply()
    }

    fun saveAiQuotaStatus(context: Context, status: AiQuotaStatus) {
        prefs(context).edit()
            .putLong(KEY_AI_QUOTA_RESET_AT, status.resetAtMillis)
            .putBoolean(KEY_AI_QUOTA_IS_DAILY, status.isDailyLimit)
            .putString(KEY_AI_QUOTA_REASON, status.reason)
            .apply()
    }

    fun loadActiveAiQuotaStatus(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): AiQuotaStatus? {
        val p = prefs(context)
        val resetAt = p.getLong(KEY_AI_QUOTA_RESET_AT, 0L)
        if (resetAt <= nowMillis) {
            if (resetAt > 0L) clearAiQuotaStatus(context)
            return null
        }
        return AiQuotaStatus(
            resetAtMillis = resetAt,
            isDailyLimit = p.getBoolean(KEY_AI_QUOTA_IS_DAILY, true),
            reason = p.getString(KEY_AI_QUOTA_REASON, null)
                ?: "Limit layanan Asisten AI sedang aktif sementara."
        )
    }

    fun clearAiQuotaStatus(context: Context) {
        prefs(context).edit()
            .remove(KEY_AI_QUOTA_RESET_AT)
            .remove(KEY_AI_QUOTA_IS_DAILY)
            .remove(KEY_AI_QUOTA_REASON)
            .apply()
    }

    private fun notifiedKey(userId: String) = "notified_announcements_$userId"

    fun getNotifiedAnnouncementIds(context: Context, userId: String): Set<String> {
        if (userId.isBlank()) return emptySet()
        return prefs(context).getStringSet(notifiedKey(userId), emptySet())?.toSet() ?: emptySet()
    }

    fun markAnnouncementsNotified(context: Context, userId: String, ids: Collection<String>) {
        if (userId.isBlank() || ids.isEmpty()) return
        val existing = getNotifiedAnnouncementIds(context, userId)
        val merged = (existing + ids).toList().takeLast(500).toSet()
        prefs(context).edit().putStringSet(notifiedKey(userId), merged).apply()
    }

    fun saveHolidayDates(context: Context, isoDates: Set<String>) {
        val cleaned = isoDates.filter { it.length == 10 }.take(400).toSet()
        prefs(context).edit().putStringSet(KEY_HOLIDAY_DATES, cleaned).apply()
    }

    fun getHolidayDates(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_HOLIDAY_DATES, emptySet())?.toSet() ?: emptySet()

    fun isHolidayDate(context: Context, dateIso: String): Boolean =
        dateIso in getHolidayDates(context)
}

