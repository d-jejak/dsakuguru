package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.ai.AiQuotaStatus
import com.example.data.local.AppDatabase
import com.example.data.local.TeacherProfileStore
import com.example.data.remote.SupabaseClientFactory
import com.example.model.DayOfWeekId
import com.example.model.TeachingSchedule
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar

private const val TAG = "NotificationScheduler"
private const val ADMIN_CHECK_JOB_ID = 42_108
private const val AI_QUOTA_ALARM_REQUEST_CODE = 42_909
private const val ADMIN_CHECK_PERIOD_MS = 15L * 60L * 1000L // 15 minutes (Android minimum)

/**
 * Coordinates AlarmManager reminders for weekly TeachingSchedules and
 * JobScheduler periodic background checks for new Admin Messages.
 */
object NotificationScheduler {

    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_CLASSROOM = "extra_classroom"
    const val EXTRA_START_TIME = "extra_start_time"
    const val EXTRA_END_TIME = "extra_end_time"
    const val EXTRA_ROOM = "extra_room"
    const val EXTRA_DAY_ORDER = "extra_day_order"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"

    private val TIME_REGEX = Regex("(\\d{1,2})[:.](\\d{2})")

    /**
     * Cancels all previously registered schedule alarms and re-arms alarms for
     * the current user's schedules (if enabled) plus syncs the Admin background job.
     */
    fun syncAllForUser(
        context: Context,
        userId: String?,
        schedules: List<TeachingSchedule>
    ) {
        val appCtx = context.applicationContext
        AppNotificationHelper.ensureChannels(appCtx)
        NotificationPrefs.setActiveUserId(appCtx, userId)

        val settings = NotificationPrefs.loadSettings(appCtx)
        if (userId.isNullOrBlank() || !settings.scheduleReminderEnabled) {
            cancelAllScheduleAlarms(appCtx)
        } else {
            rescheduleSchedules(appCtx, schedules, settings.reminderLeadMinutes)
        }

        if (userId.isNullOrBlank() || !settings.adminMessageNotifEnabled) {
            cancelAdminMessageJob(appCtx)
        } else {
            ensureAdminMessageJobScheduled(appCtx)
        }
    }

    /**
     * Reloads the active user & their schedules directly from Room (used on boot,
     * app update, timezone change, or settings change).
     */
    suspend fun syncFromDatabase(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val userId = NotificationPrefs.getActiveUserId(appCtx)
            ?: TeacherProfileStore(appCtx).loggedInUserIdFlow.first()
        if (userId.isNullOrBlank()) {
            syncAllForUser(appCtx, null, emptyList())
            return@withContext
        }
        val dao = AppDatabase.getInstance(appCtx).teacherSuiteDao()
        val schedules = dao.getAllSchedulesOnce()
            .filter { it.ownerUserId == userId }
            .map { it.toDomain() }
        syncAllForUser(appCtx, userId, schedules)

        // Restore any pending AI quota reactivation alarm after reboot/timezone change
        NotificationPrefs.loadActiveAiQuotaStatus(appCtx)?.let { activeQuota ->
            scheduleAiQuotaReadyAlarm(appCtx, activeQuota)
        }
    }

    fun scheduleAiQuotaReadyAlarm(
        context: Context,
        status: AiQuotaStatus
    ): Boolean {
        val appCtx = context.applicationContext
        if (status.resetAtMillis <= System.currentTimeMillis()) return false
        AppNotificationHelper.ensureChannels(appCtx)
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(appCtx, AiQuotaReadyReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            appCtx,
            AI_QUOTA_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, status.resetAtMillis, pending)
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed to arm AI quota ready alarm: ${err.message}")
        }.getOrDefault(false)
    }

    fun cancelAiQuotaReadyAlarm(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appCtx, AiQuotaReadyReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            appCtx,
            AI_QUOTA_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun rescheduleSchedules(
        context: Context,
        schedules: List<TeachingSchedule>,
        leadMinutes: Int
    ) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val previousIds = NotificationPrefs.getScheduledAlarmIds(appCtx)
        val newIds = schedules.mapTo(HashSet()) { it.id }

        // Cancel alarms for deleted schedules
        for (oldId in previousIds) {
            if (oldId !in newIds) {
                cancelScheduleAlarmById(appCtx, alarmManager, oldId)
            }
        }

        // Schedule or refresh all active schedules
        val armedIds = HashSet<String>()
        for (schedule in schedules) {
            if (scheduleSingleReminder(appCtx, alarmManager, schedule, leadMinutes, forceNextWeek = false)) {
                armedIds.add(schedule.id)
            }
        }
        NotificationPrefs.setScheduledAlarmIds(appCtx, armedIds)
    }

    fun cancelAllScheduleAlarms(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val existingIds = NotificationPrefs.getScheduledAlarmIds(appCtx)
        for (id in existingIds) {
            cancelScheduleAlarmById(appCtx, alarmManager, id)
        }
        NotificationPrefs.setScheduledAlarmIds(appCtx, emptySet())
    }

    private fun cancelScheduleAlarmById(
        context: Context,
        alarmManager: AlarmManager,
        scheduleId: String
    ) {
        val intent = Intent(context, ScheduleReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            alarmRequestCode(scheduleId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun scheduleSingleReminder(
        context: Context,
        alarmManager: AlarmManager,
        schedule: TeachingSchedule,
        leadMinutes: Int,
        forceNextWeek: Boolean
    ): Boolean {
        val triggerAt = computeNextTriggerMillis(
            dayOfWeek = schedule.dayOfWeek,
            startTime = schedule.startTime,
            leadMinutes = leadMinutes,
            forceNextWeek = forceNextWeek
        ) ?: return false

        val intent = Intent(context, ScheduleReminderReceiver::class.java).apply {
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_SUBJECT, schedule.subject)
            putExtra(EXTRA_CLASSROOM, schedule.classroomName)
            putExtra(EXTRA_START_TIME, schedule.startTime)
            putExtra(EXTRA_END_TIME, schedule.endTime)
            putExtra(EXTRA_ROOM, schedule.room)
            putExtra(EXTRA_DAY_ORDER, schedule.dayOfWeek.order)
            putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            alarmRequestCode(schedule.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed to arm alarm for schedule ${schedule.id}: ${err.message}")
        }.getOrDefault(false)
    }

    internal fun computeNextTriggerMillis(
        dayOfWeek: DayOfWeekId,
        startTime: String,
        leadMinutes: Int,
        forceNextWeek: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val match = TIME_REGEX.find(startTime) ?: return null
        val hour = match.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val minute = match.groupValues[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null

        val targetCalendarDay = when (dayOfWeek) {
            DayOfWeekId.SENIN -> Calendar.MONDAY
            DayOfWeekId.SELASA -> Calendar.TUESDAY
            DayOfWeekId.RABU -> Calendar.WEDNESDAY
            DayOfWeekId.KAMIS -> Calendar.THURSDAY
            DayOfWeekId.JUMAT -> Calendar.FRIDAY
            DayOfWeekId.SABTU -> Calendar.SATURDAY
        }

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            val currentDay = get(Calendar.DAY_OF_WEEK)
            var daysAhead = (targetCalendarDay - currentDay + 7) % 7
            add(Calendar.DAY_OF_YEAR, daysAhead)
            add(Calendar.MINUTE, -leadMinutes)

            if (forceNextWeek || timeInMillis <= nowMillis + 15_000L) {
                add(Calendar.DAY_OF_YEAR, 7)
            }
        }
        return cal.timeInMillis
    }

    fun ensureAdminMessageJobScheduled(context: Context) {
        val appCtx = context.applicationContext
        val scheduler = appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val existing = scheduler.getPendingJob(ADMIN_CHECK_JOB_ID)
        if (existing != null) return

        val component = ComponentName(appCtx, AdminMessageCheckJobService::class.java)
        val job = JobInfo.Builder(ADMIN_CHECK_JOB_ID, component)
            .setPeriodic(ADMIN_CHECK_PERIOD_MS)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .build()

        runCatching {
            scheduler.schedule(job)
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule AdminMessageCheckJobService: ${err.message}")
        }
    }

    fun cancelAdminMessageJob(context: Context) {
        val scheduler = context.applicationContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        scheduler.cancel(ADMIN_CHECK_JOB_ID)
    }

    /**
     * Pulls latest Admin announcements from Supabase (if online), persists them to Room,
     * and posts status-bar notifications for any unread messages not yet notified.
     */
    suspend fun checkAdminMessagesAndNotify(context: Context): Int = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val settings = NotificationPrefs.loadSettings(appCtx)
        if (!settings.adminMessageNotifEnabled) return@withContext 0
        if (!AppNotificationHelper.hasNotificationPermission(appCtx)) return@withContext 0

        val profileStore = TeacherProfileStore(appCtx)
        val userId = NotificationPrefs.getActiveUserId(appCtx)
            ?: profileStore.loggedInUserIdFlow.first()
            ?: return@withContext 0

        val dao = AppDatabase.getInstance(appCtx).teacherSuiteDao()
        val currentUser = dao.findUserById(userId)?.toDomain() ?: return@withContext 0

        // Pull latest announcements from Supabase if configured & online
        runCatching {
            val api = SupabaseClientFactory.createSuiteApi()
            if (api != null) {
                val resp = api.getAnnouncements()
                if (resp.isSuccessful) {
                    val cloudItems = resp.body().orEmpty().map { it.toEntity() }
                    if (cloudItems.isNotEmpty()) {
                        dao.upsertAnnouncementsBatch(cloudItems)
                    }
                }
            }
        }

        val allAnnouncements = dao.getAllAnnouncementsOnce().map { it.toDomain() }
        val userSchool = currentUser.schoolName.trim().lowercase()
        val relevant = allAnnouncements.filter { item ->
            if (item.authorUserId == currentUser.id) return@filter false
            if (currentUser.role == UserRole.ADMIN) {
                true
            } else if (item.isDirectMessage) {
                item.recipientUserId == currentUser.id
            } else {
                item.schoolName.isBlank() ||
                    userSchool.isBlank() ||
                    item.schoolName.trim().lowercase() == userSchool
            }
        }

        val readIds = profileStore.readAnnouncementIdsFlow(userId).first()
        val notifiedIds = NotificationPrefs.getNotifiedAnnouncementIds(appCtx, userId)
        val freshUnread = relevant
            .filter { it.id !in readIds && it.id !in notifiedIds }
            .sortedByDescending { it.createdAt }

        if (freshUnread.isEmpty()) return@withContext 0

        // Post up to 3 most recent fresh messages to avoid flooding the status bar,
        // and mark all fresh IDs as notified so none repeat.
        var postedCount = 0
        freshUnread.take(3).forEach { announcement ->
            if (AppNotificationHelper.showAdminMessageNotification(appCtx, announcement)) {
                postedCount++
            }
        }
        NotificationPrefs.markAnnouncementsNotified(appCtx, userId, freshUnread.map { it.id })
        postedCount
    }

    private fun alarmRequestCode(scheduleId: String): Int =
        ("dsaku_alarm_$scheduleId").hashCode()
}
