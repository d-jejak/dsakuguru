package com.example.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.AiQuotaHelper
import com.example.ai.AiQuotaStatus
import com.example.model.SchoolAnnouncement

/**
 * Manages Android status-bar NotificationChannels and posts high-visibility
 * heads-up notifications for Teaching Schedules, Admin Messages, and AI Quota Status.
 */
object AppNotificationHelper {
    const val CHANNEL_SCHEDULE = "dsaku_schedule_reminders"
    const val CHANNEL_ADMIN_MESSAGES = "dsaku_admin_messages"
    const val CHANNEL_AI_QUOTA = "dsaku_ai_quota"

    const val EXTRA_OPEN_TARGET = "dsaku_open_target"
    const val TARGET_JADWAL = "JADWAL"
    const val TARGET_ADMIN_MESSAGES = "ADMIN_MESSAGES"
    const val TARGET_AI_ASSISTANT = "AI_ASSISTANT"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val scheduleChannel = NotificationChannel(
            CHANNEL_SCHEDULE,
            "Pengingat Jadwal Mengajar",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat otomatis sebelum jam pelajaran dimulai."
            enableVibration(true)
        }

        val adminChannel = NotificationChannel(
            CHANNEL_ADMIN_MESSAGES,
            "Pesan & Pengumuman Admin",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pesan resmi, supervisi, dan pengumuman dari Admin Sekolah."
            enableVibration(true)
        }

        val aiQuotaChannel = NotificationChannel(
            CHANNEL_AI_QUOTA,
            "Status Limit Asisten AI",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pemberitahuan otomatis saat kuota Asisten AI penuh dan saat layanan aktif kembali."
            enableVibration(true)
        }

        manager.createNotificationChannel(scheduleChannel)
        manager.createNotificationChannel(adminChannel)
        manager.createNotificationChannel(aiQuotaChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun createLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        target: String
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TARGET, target)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showScheduleReminderNotification(
        context: Context,
        scheduleId: String,
        subject: String,
        classroomName: String,
        startTime: String,
        endTime: String,
        room: String,
        leadMinutes: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val timeRange = if (endTime.isNotBlank()) "$startTime–$endTime" else startTime
        val roomSuffix = if (room.isNotBlank()) " • $room" else ""
        val title = "Jadwal Mengajar $leadMinutes Menit Lagi"
        val body = "$subject • $classroomName ($timeRange$roomSuffix). Siapkan perangkat ajar & presensi!"

        val notifId = ("sched_$scheduleId").hashCode()
        val pendingIntent = createLaunchPendingIntent(context, notifId, TARGET_JADWAL)

        val notification = NotificationCompat.Builder(context, CHANNEL_SCHEDULE)
            .setSmallIcon(R.drawable.ic_stat_dsaku)
            .setContentTitle(title)
            .setContentText("$subject • $classroomName ($timeRange)")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    fun showAdminMessageNotification(
        context: Context,
        announcement: SchoolAnnouncement
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val badgePrefix = if (announcement.isDirectMessage) "Pesan Khusus Admin" else announcement.category.label
        val title = "$badgePrefix: ${announcement.title}"
        val body = "${announcement.message}\n— ${announcement.authorName}"

        val notifId = ("admin_${announcement.id}").hashCode()
        val pendingIntent = createLaunchPendingIntent(context, notifId, TARGET_ADMIN_MESSAGES)

        val notification = NotificationCompat.Builder(context, CHANNEL_ADMIN_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_dsaku)
            .setContentTitle(title)
            .setContentText(announcement.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    fun showTestNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val notifId = 990_001
        val pendingIntent = createLaunchPendingIntent(context, notifId, TARGET_JADWAL)
        val notification = NotificationCompat.Builder(context, CHANNEL_SCHEDULE)
            .setSmallIcon(R.drawable.ic_stat_dsaku)
            .setContentTitle("Notifikasi D'Saku Guru Aktif!")
            .setContentText("Pengingat jadwal mengajar & pesan Admin akan muncul di bilah atas HP Anda.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Notifikasi berhasil aktif. Pengingat jadwal pelajaran dan pesan baru dari Admin akan otomatis muncul di bilah atas HP meskipun aplikasi sedang ditutup."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    fun showAiQuotaLimitHitNotification(
        context: Context,
        status: AiQuotaStatus
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val resetLabel = AiQuotaHelper.formatLocalResetLabel(status.resetAtMillis)
        val title = if (status.isDailyLimit) {
            "Limit Harian Asisten AI Habis"
        } else {
            "Asisten AI Sedang Padat Sementara"
        }
        val shortText = "Aktif kembali sekitar $resetLabel."
        val bigText = "${status.reason} Diperkirakan aktif kembali $resetLabel. Anda akan menerima notifikasi otomatis di bilah atas HP saat Asisten AI sudah siap digunakan lagi."

        val notifId = 990_101
        val pendingIntent = createLaunchPendingIntent(context, notifId, TARGET_AI_ASSISTANT)
        val notification = NotificationCompat.Builder(context, CHANNEL_AI_QUOTA)
            .setSmallIcon(R.drawable.ic_stat_dsaku)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    fun showAiQuotaReadyNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val notifId = 990_102
        val pendingIntent = createLaunchPendingIntent(context, notifId, TARGET_AI_ASSISTANT)
        val notification = NotificationCompat.Builder(context, CHANNEL_AI_QUOTA)
            .setSmallIcon(R.drawable.ic_stat_dsaku)
            .setContentTitle("Asisten AI D'Saku Guru Aktif Kembali!")
            .setContentText("Kuota telah diperbarui. Anda sudah bisa membuat perangkat ajar kembali.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Kuota layanan Asisten AI D'Saku Guru sudah aktif kembali. Ketuk notifikasi ini untuk langsung membuat Modul Ajar, RPP, Soal, atau perangkat Kurikulum Merdeka lainnya."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }
}
