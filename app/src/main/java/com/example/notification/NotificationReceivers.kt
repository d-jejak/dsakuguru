package com.example.notification

import android.app.AlarmManager
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.model.DayOfWeekId
import com.example.model.TeachingSchedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "NotificationReceivers"

/**
 * Fires when an AlarmManager schedule reminder triggers, displays the status-bar
 * notification, and automatically reschedules the same class for next week.
 */
class ScheduleReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val settings = NotificationPrefs.loadSettings(appCtx)
        if (!settings.scheduleReminderEnabled) return

        val scheduleId = intent.getStringExtra(NotificationScheduler.EXTRA_SCHEDULE_ID) ?: return
        val subject = intent.getStringExtra(NotificationScheduler.EXTRA_SUBJECT).orEmpty().ifBlank { "Jadwal Mengajar" }
        val classroom = intent.getStringExtra(NotificationScheduler.EXTRA_CLASSROOM).orEmpty()
        val startTime = intent.getStringExtra(NotificationScheduler.EXTRA_START_TIME).orEmpty()
        val endTime = intent.getStringExtra(NotificationScheduler.EXTRA_END_TIME).orEmpty()
        val room = intent.getStringExtra(NotificationScheduler.EXTRA_ROOM).orEmpty()
        val dayOrder = intent.getIntExtra(NotificationScheduler.EXTRA_DAY_ORDER, 1)
        val leadMinutes = intent.getIntExtra(NotificationScheduler.EXTRA_LEAD_MINUTES, settings.reminderLeadMinutes)

        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        if (!NotificationPrefs.isHolidayDate(appCtx, todayIso)) {
            AppNotificationHelper.showScheduleReminderNotification(
                context = appCtx,
                scheduleId = scheduleId,
                subject = subject,
                classroomName = classroom,
                startTime = startTime,
                endTime = endTime,
                room = room,
                leadMinutes = leadMinutes
            )
        } else {
            Log.i(TAG, "Skipped schedule reminder for $subject because $todayIso is marked as a holiday.")
        }

        // Immediately schedule next week's recurrence
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val activeUserId = NotificationPrefs.getActiveUserId(appCtx).orEmpty()
        val schedule = TeachingSchedule(
            id = scheduleId,
            ownerUserId = activeUserId,
            classroomId = "",
            classroomName = classroom,
            dayOfWeek = DayOfWeekId.fromOrder(dayOrder),
            startTime = startTime,
            endTime = endTime,
            subject = subject,
            room = room,
            notes = ""
        )
        NotificationScheduler.scheduleSingleReminder(
            context = appCtx,
            alarmManager = alarmManager,
            schedule = schedule,
            leadMinutes = settings.reminderLeadMinutes,
            forceNextWeek = true
        )
    }
}

/**
 * Re-arms schedule reminders and periodic Admin message checks after device reboot,
 * app update, or clock/timezone changes.
 */
class BootNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                NotificationScheduler.syncFromDatabase(appCtx)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to restore notifications after $action: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Periodic background JobService (runs every ~15 minutes when online, even when the app
 * is completely closed) to check Supabase for new Admin messages and post status-bar notifications.
 */
class AdminMessageCheckJobService : JobService() {
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val appCtx = applicationContext
        activeJob?.cancel()
        activeJob = CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                NotificationScheduler.checkAdminMessagesAndNotify(appCtx)
            } catch (e: Exception) {
                Log.w(TAG, "Background admin message check failed: ${e.message}")
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        activeJob?.cancel()
        activeJob = null
        return true
    }
}

/**
 * Fires at the scheduled AI quota reactivation time (even when the app is closed),
 * clears the expired cooldown state, and posts a status-bar notification letting
 * the teacher know Asisten AI is ready again.
 */
class AiQuotaReadyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        NotificationPrefs.clearAiQuotaStatus(appCtx)
        AppNotificationHelper.showAiQuotaReadyNotification(appCtx)
    }
}
