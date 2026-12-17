package com.example.model

enum class UserRole(val code: String, val label: String) {
    ADMIN("ADMIN", "Admin Sekolah"),
    GURU("GURU", "Guru");

    companion object {
        fun fromCode(code: String?): UserRole = entries.firstOrNull { it.code == code } ?: GURU
    }
}

enum class AccountStatus(val code: String, val label: String) {
    PENDING("PENDING", "Menunggu Persetujuan"),
    APPROVED("APPROVED", "Aktif"),
    REJECTED("REJECTED", "Ditolak"),
    SUSPENDED("SUSPENDED", "Nonaktif");

    companion object {
        fun fromCode(code: String?): AccountStatus = entries.firstOrNull { it.code == code } ?: PENDING
    }
}

data class UserAccount(
    val id: String,
    val fullName: String,
    val email: String,
    val nip: String,
    val schoolName: String,
    val jenjang: JenjangPendidikan,
    val role: UserRole,
    val status: AccountStatus,
    val createdAt: Long
)

data class Classroom(
    val id: String,
    val ownerUserId: String,
    val name: String,
    val jenjang: JenjangPendidikan,
    val gradeLevel: String,
    val subjectFocus: String,
    val academicYear: String,
    val homeroomTeacher: String,
    val createdAt: Long
)

data class Student(
    val id: String,
    val classroomId: String,
    val nisn: String,
    val fullName: String,
    val gender: String, // "L" or "P"
    val parentPhone: String,
    val notes: String,
    val createdAt: Long
)

enum class DayOfWeekId(val order: Int, val label: String, val shortLabel: String) {
    SENIN(1, "Senin", "Sen"),
    SELASA(2, "Selasa", "Sel"),
    RABU(3, "Rabu", "Rab"),
    KAMIS(4, "Kamis", "Kam"),
    JUMAT(5, "Jumat", "Jum"),
    SABTU(6, "Sabtu", "Sab");

    companion object {
        fun fromOrder(order: Int): DayOfWeekId = entries.firstOrNull { it.order == order } ?: SENIN
        fun fromCalendarDayOfWeek(calendarDay: Int): DayOfWeekId = when (calendarDay) {
            java.util.Calendar.MONDAY -> SENIN
            java.util.Calendar.TUESDAY -> SELASA
            java.util.Calendar.WEDNESDAY -> RABU
            java.util.Calendar.THURSDAY -> KAMIS
            java.util.Calendar.FRIDAY -> JUMAT
            java.util.Calendar.SATURDAY -> SABTU
            else -> SENIN
        }
    }
}

data class TeachingSchedule(
    val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val dayOfWeek: DayOfWeekId,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val room: String,
    val notes: String
)

enum class AttendanceStatus(val code: String, val shortCode: String, val label: String) {
    HADIR("HADIR", "H", "Hadir"),
    SAKIT("SAKIT", "S", "Sakit"),
    IZIN("IZIN", "I", "Izin"),
    ALPA("ALPA", "A", "Alpa");

    companion object {
        fun fromCode(code: String?): AttendanceStatus = entries.firstOrNull { it.code == code } ?: HADIR
    }
}

data class AttendanceRecord(
    val id: String,
    val classroomId: String,
    val studentId: String,
    val dateIso: String, // yyyy-MM-dd
    val status: AttendanceStatus,
    val note: String,
    val updatedAt: Long
)

data class StudentAttendanceRecap(
    val student: Student,
    val hadir: Int,
    val sakit: Int,
    val izin: Int,
    val alpa: Int
) {
    val totalDays: Int get() = hadir + sakit + izin + alpa
    val attendancePercent: Int
        get() = if (totalDays == 0) 0 else ((hadir * 100f) / totalDays).toInt()
}

data class TeachingJournal(
    val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val dateIso: String,
    val lessonPeriod: String,
    val subject: String,
    val topic: String,
    val learningActivities: String,
    val reflection: String,
    val followUp: String,
    val presentCount: Int,
    val absentCount: Int,
    val createdAt: Long
)

/**
 * Kurikulum Merdeka Formative Assessment (Asesmen Formatif):
 * Fokus pada pemantauan proses belajar & umpan balik perbaikan (tidak wajib angka rapor).
 */
enum class FormativeMode(val code: String, val label: String) {
    RUBRIK_KKTP("RUBRIK_KKTP", "Rubrik Ketercapaian (KKTP)"),
    OBSERVASI("OBSERVASI", "Observasi & Catatan Anekdot"),
    SKOR_LATIHAN("SKOR_LATIHAN", "Skor Latihan / Kuis Diagnostik");

    companion object {
        fun fromCode(code: String?): FormativeMode = entries.firstOrNull { it.code == code } ?: RUBRIK_KKTP
    }
}

enum class KktpLevel(val code: String, val shortCode: String, val label: String) {
    BELUM_BERKEMBANG("BB", "BB", "Belum Berkembang"),
    MULAI_BERKEMBANG("MB", "MB", "Mulai Berkembang"),
    BERKEMBANG_HARAPAN("BSH", "BSH", "Berkembang Sesuai Harapan"),
    SANGAT_BERKEMBANG("SB", "SB", "Sangat Berkembang");

    companion object {
        fun fromCode(code: String?): KktpLevel = entries.firstOrNull { it.code == code } ?: BERKEMBANG_HARAPAN
    }
}

data class FormativeAssessment(
    val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val subject: String,
    val title: String,
    val learningObjective: String, // Tujuan Pembelajaran (TP)
    val mode: FormativeMode,
    val dateIso: String,
    val createdAt: Long
)

data class FormativeEntry(
    val id: String,
    val assessmentId: String,
    val studentId: String,
    val level: KktpLevel,
    val optionalScore: Int?,
    val feedbackNote: String,
    val updatedAt: Long
)

/**
 * Kurikulum Merdeka Summative Assessment (Asesmen Sumatif):
 * Fokus pada pengukuran ketercapaian TP di akhir lingkup materi / semester untuk pengolahan rapor.
 */
enum class SummativeCategory(val code: String, val shortLabel: String, val label: String) {
    LINGKUP_MATERI("SLM", "SLM", "Sumatif Lingkup Materi"),
    TENGAH_SEMESTER("STS", "STS", "Sumatif Tengah Semester"),
    AKHIR_SEMESTER("SAS", "SAS", "Sumatif Akhir Semester"),
    PROYEK_PRAKTIK("PRY", "Proyek", "Sumatif Proyek / Praktik");

    companion object {
        fun fromCode(code: String?): SummativeCategory =
            entries.firstOrNull { it.code == code } ?: LINGKUP_MATERI
    }
}

data class SummativeAssessment(
    val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val subject: String,
    val title: String,
    val category: SummativeCategory,
    val kktpThreshold: Int,
    val weightPercent: Int,
    val dateIso: String,
    val createdAt: Long
)

data class SummativeEntry(
    val id: String,
    val assessmentId: String,
    val studentId: String,
    val score: Int,
    val descriptionNote: String,
    val updatedAt: Long
)

data class StudentSummativeSummary(
    val student: Student,
    val assessmentCount: Int,
    val weightedAverage: Double,
    val achievedCount: Int
)

enum class AnnouncementCategory(val code: String, val label: String) {
    PESAN_ADMIN("PESAN_ADMIN", "Pesan Admin"),
    PENGUMUMAN("PENGUMUMAN", "Pengumuman Sekolah"),
    SUPERVISI("SUPERVISI", "Supervisi Perangkat Ajar"),
    RAPOR("RAPOR", "Batas Nilai & Rapor"),
    AGENDA("AGENDA", "Agenda & Rapat Guru");

    companion object {
        fun fromCode(code: String?): AnnouncementCategory =
            entries.firstOrNull { it.code == code } ?: PESAN_ADMIN
    }
}

data class SchoolAnnouncement(
    val id: String,
    val schoolName: String,
    val authorUserId: String,
    val authorName: String,
    val title: String,
    val message: String,
    val category: AnnouncementCategory,
    val pinned: Boolean,
    val createdAt: Long
) {
    val isDirectMessage: Boolean
        get() = schoolName.startsWith(DIRECT_USER_PREFIX)

    val recipientUserId: String?
        get() = if (isDirectMessage) {
            schoolName.removePrefix(DIRECT_USER_PREFIX).substringBefore('|').takeIf { it.isNotBlank() }
        } else {
            null
        }

    val recipientDisplayName: String?
        get() = if (isDirectMessage) {
            schoolName.removePrefix(DIRECT_USER_PREFIX).substringAfter('|', "").takeIf { it.isNotBlank() }
        } else {
            null
        }

    val audienceLabel: String
        get() = when {
            isDirectMessage -> "Khusus: ${recipientDisplayName ?: "Guru"}"
            schoolName.isBlank() -> "Semua Guru"
            else -> "Sekolah: $schoolName"
        }

    companion object {
        const val DIRECT_USER_PREFIX = "USER:"

        fun encodeDirectRecipient(userId: String, fullName: String): String {
            val safeName = fullName.replace('|', ' ').trim().take(60)
            return "$DIRECT_USER_PREFIX${userId.trim()}|$safeName"
        }
    }
}
