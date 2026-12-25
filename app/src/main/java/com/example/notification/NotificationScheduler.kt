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

    const val EXTRA_LIFECYCLE_TYPE = "extra_lifecycle_type"
    const val LIFECYCLE_MORNING = "MORNING"
    const val LIFECYCLE_TRANSITION = "TRANSITION"
    const val LIFECYCLE_ALL_DONE = "ALL_DONE"
    const val EXTRA_NEXT_SUBJECT = "extra_next_subject"
    const val EXTRA_NEXT_CLASSROOM = "extra_next_classroom"
    const val EXTRA_NEXT_START = "extra_next_start"
    const val EXTRA_NEXT_ROOM = "extra_next_room"
    const val EXTRA_COMPLETED_COUNT = "extra_completed_count"
    const val EXTRA_FIRST_CLASS_HINT = "extra_first_class_hint"

    private const val MORNING_ALARM_REQ_CODE = 42_501
    private const val ALL_DONE_ALARM_BASE_REQ = 42_600
    private const val TRANSITION_ALARM_BASE_REQ = 42_700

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
            rescheduleDailyLifecycleAlarms(appCtx, schedules)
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
        cancelDailyLifecycleAlarms(appCtx, alarmManager)
    }

    /**
     * Schedules heads-up system alarms (working even when the app is completely closed) for:
     * 1) Daily morning teacher motivation before the first class (or 06:30 if free day),
     * 2) Automatic class-to-class transition alerts when a session finishes,
     * 3) End-of-day completion motivation & journal reminder after the last class ends.
     */
    fun rescheduleDailyLifecycleAlarms(
        context: Context,
        schedules: List<TeachingSchedule>
    ) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelDailyLifecycleAlarms(appCtx, alarmManager)

        val nowMs = System.currentTimeMillis()
        val byDay = schedules.groupBy { it.dayOfWeek }

        // 1. Next Morning Motivation alarm (checks today first, then tomorrow)
        var morningArmed = false
        for (dayOffset in 0..1) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dow = DayOfWeekId.fromCalendarDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
            val dayList = byDay[dow].orEmpty().sortedBy {
                com.example.util.TeacherMotivationAndScheduleHelper.parseTimeToMinutes(it.startTime) ?: Int.MAX_VALUE
            }
            val first = dayList.firstOrNull()
            val firstStartMin = first?.let {
                com.example.util.TeacherMotivationAndScheduleHelper.parseTimeToMinutes(it.startTime)
            }
            val targetMin = if (firstStartMin != null) (firstStartMin - 25).coerceAtLeast(6 * 60) else (6 * 60 + 30)
            cal.set(Calendar.HOUR_OF_DAY, targetMin / 60)
            cal.set(Calendar.MINUTE, targetMin % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis > nowMs + 15_000L) {
                val hint = first?.let { "${it.startTime} • ${it.subject} (Kelas ${it.classroomName})" }
                val intent = Intent(appCtx, DailyMotivationAndTransitionReceiver::class.java).apply {
                    putExtra(EXTRA_LIFECYCLE_TYPE, LIFECYCLE_MORNING)
                    if (!hint.isNullOrBlank()) putExtra(EXTRA_FIRST_CLASS_HINT, hint)
                }
                val pi = PendingIntent.getBroadcast(
                    appCtx,
                    MORNING_ALARM_REQ_CODE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi) }
                morningArmed = true
                break
            }
        }
        if (!morningArmed) {
            Log.d(TAG, "Morning motivation alarm deferred until next day.")
        }

        // 2. Per-day Class Transitions & End-of-Day All-Done Motivation alarms
        var transitionSlot = 0
        DayOfWeekId.entries.forEach { dow ->
            val sorted = byDay[dow].orEmpty().sortedBy {
                com.example.util.TeacherMotivationAndScheduleHelper.parseTimeToMinutes(it.startTime) ?: Int.MAX_VALUE
            }
            if (sorted.isEmpty()) return@forEach

            // Transitions between consecutive classes
            for (i in 0 until sorted.lastIndex) {
                if (transitionSlot >= 40) break
                val current = sorted[i]
                val next = sorted[i + 1]
                val triggerAt = computeNextTriggerMillis(
                    dayOfWeek = dow,
                    startTime = current.endTime.ifBlank { current.startTime },
                    leadMinutes = 0,
                    forceNextWeek = false,
                    nowMillis = nowMs
                ) ?: continue
                val intent = Intent(appCtx, DailyMotivationAndTransitionReceiver::class.java).apply {
                    putExtra(EXTRA_LIFECYCLE_TYPE, LIFECYCLE_TRANSITION)
                    putExtra(EXTRA_SUBJECT, current.subject)
                    putExtra(EXTRA_NEXT_SUBJECT, next.subject)
                    putExtra(EXTRA_NEXT_CLASSROOM, next.classroomName)
                    putExtra(EXTRA_NEXT_START, next.startTime)
                    putExtra(EXTRA_NEXT_ROOM, next.room)
                }
                val pi = PendingIntent.getBroadcast(
                    appCtx,
                    TRANSITION_ALARM_BASE_REQ + transitionSlot,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
                transitionSlot++
            }

            // End-of-day All-Done motivation right when last class finishes
            val lastClass = sorted.last()
            val allDoneTrigger = computeNextTriggerMillis(
                dayOfWeek = dow,
                startTime = lastClass.endTime.ifBlank { lastClass.startTime },
                leadMinutes = 0,
                forceNextWeek = false,
                nowMillis = nowMs
            )
            if (allDoneTrigger != null) {
                val intent = Intent(appCtx, DailyMotivationAndTransitionReceiver::class.java).apply {
                    putExtra(EXTRA_LIFECYCLE_TYPE, LIFECYCLE_ALL_DONE)
                    putExtra(EXTRA_COMPLETED_COUNT, sorted.size)
                }
                val pi = PendingIntent.getBroadcast(
                    appCtx,
                    ALL_DONE_ALARM_BASE_REQ + dow.order,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, allDoneTrigger, pi) }
            }
        }
    }

    private fun cancelDailyLifecycleAlarms(context: Context, alarmManager: AlarmManager) {
        fun cancelCode(reqCode: Int) {
            val intent = Intent(context, DailyMotivationAndTransitionReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
        cancelCode(MORNING_ALARM_REQ_CODE)
        for (d in 1..7) cancelCode(ALL_DONE_ALARM_BASE_REQ + d)
        for (slot in 0 until 40) cancelCode(TRANSITION_ALARM_BASE_REQ + slot)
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
            if (item.isFeedbackToAdmin) {
                return@filter currentUser.role == UserRole.ADMIN
            }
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
