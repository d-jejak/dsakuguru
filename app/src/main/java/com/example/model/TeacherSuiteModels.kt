package com.example.model

enum class UserRole(val code: String, val label: String) {
    ADMIN("ADMIN", "Admin"),
    KEPALA_SEKOLAH("KEPALA_SEKOLAH", "Kepala Sekolah"),
    GURU_BK("GURU_BK", "Guru BK"),
    GURU("GURU", "Guru");

    companion object {
        fun fromCode(code: String?): UserRole = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GURU
    }
}

object NpsnHelper {
    private val NPSN_REGEX = Regex("^\\d{8}$")

    fun normalize(raw: String?): String = raw.orEmpty().filter { it in '0'..'9' }.take(8)

    fun isValid(raw: String?): Boolean = NPSN_REGEX.matches(raw.orEmpty().trim())
}

object JenjangHelper {
    private val SMK_REGEX = Regex(
        "\\b(smk|smkn|smks|smkit|smki|smkk|smkm|mak|makn|maks)\\d*\\b|\\bsekolah\\s+menengah\\s+kejuruan\\b|\\bmadrasah\\s+aliyah\\s+kejuruan\\b",
        RegexOption.IGNORE_CASE
    )
    private val SMA_REGEX = Regex(
        "\\b(sma|sman|smas|smait|smai|smak|smam|ma|man|mas|mam)\\d*\\b|\\bsekolah\\s+menengah\\s+atas\\b|\\bmadrasah\\s+aliyah\\b",
        RegexOption.IGNORE_CASE
    )
    private val SMP_REGEX = Regex(
        "\\b(smp|smpn|smps|smpit|smpi|smpk|smpm|mts|mtsn|mtss|mtsm)\\d*\\b|\\bsekolah\\s+menengah\\s+pertama\\b|\\bmadrasah\\s+tsanawiyah\\b",
        RegexOption.IGNORE_CASE
    )
    private val SD_REGEX = Regex(
        "\\b(sd|sdn|sds|sdit|sdi|sdk|sdm|mi|min|mis|mit)\\d*\\b|\\bsekolah\\s+dasar\\b|\\bmadrasah\\s+ibtidaiyah\\b",
        RegexOption.IGNORE_CASE
    )

    fun inferFromSchoolName(schoolName: String?): JenjangPendidikan? {
        val text = schoolName.orEmpty().trim()
        if (text.isBlank()) return null
        val isSmk = SMK_REGEX.containsMatchIn(text)
        val isSma = SMA_REGEX.containsMatchIn(text)
        val isSmp = SMP_REGEX.containsMatchIn(text)
        val isSd = SD_REGEX.containsMatchIn(text)
        return when {
            isSmk && !isSma && !isSmp && !isSd -> JenjangPendidikan.SMK
            isSma && !isSmk && !isSmp && !isSd -> JenjangPendidikan.SMA
            isSmp && !isSd && !isSma && !isSmk -> JenjangPendidikan.SMP
            isSd && !isSmp && !isSma && !isSmk -> JenjangPendidikan.SD
            else -> null
        }
    }

    fun resolveEffectiveJenjang(
        schoolName: String?,
        storedJenjang: JenjangPendidikan
    ): JenjangPendidikan = inferFromSchoolName(schoolName) ?: storedJenjang
}

/**
 * Self-registration role choices shown on Form Daftar (NEVER exposes ADMIN).
 * Maps both Guru Kelas and Guru Mapel to UserRole.GURU for full backend compatibility.
 */
enum class RegistrationRoleType(
    val code: String,
    val label: String,
    val userRole: UserRole
) {
    GURU_KELAS("GURU_KELAS", "Guru Kelas", UserRole.GURU),
    GURU_MAPEL("GURU_MAPEL", "Guru Mapel", UserRole.GURU),
    GURU_BK("GURU_BK", "Guru BK", UserRole.GURU_BK),
    KEPALA_SEKOLAH("KEPALA_SEKOLAH", "Kepala Sekolah", UserRole.KEPALA_SEKOLAH);

    companion object {
        const val SUBJECT_BK = "Bimbingan & Konseling"
        val MAPEL_GURU_MAPEL_SD: List<String> = listOf("Pendidikan Agama", "PJOK")

        fun fromCode(code: String?, fallbackUserRole: UserRole = UserRole.GURU, fallbackIsGuruKelas: Boolean = true): RegistrationRoleType {
            val match = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (match != null) return match
            return when (fallbackUserRole) {
                UserRole.KEPALA_SEKOLAH -> KEPALA_SEKOLAH
                UserRole.GURU_BK -> GURU_BK
                else -> if (fallbackIsGuruKelas) GURU_KELAS else GURU_MAPEL
            }
        }

        fun allowedSubjectsFor(roleType: RegistrationRoleType, jenjang: JenjangPendidikan): List<String> =
            when (roleType) {
                GURU_KELAS -> when (jenjang) {
                    JenjangPendidikan.SD -> CurriculumData.mapelGuruKelasSd
                    JenjangPendidikan.SMP -> CurriculumData.mapelSmp
                    JenjangPendidikan.SMA -> CurriculumData.mapelSma
                    JenjangPendidikan.SMK -> CurriculumData.mapelSmk
                }
                GURU_MAPEL -> when (jenjang) {
                    JenjangPendidikan.SD -> MAPEL_GURU_MAPEL_SD
                    JenjangPendidikan.SMP -> CurriculumData.mapelSmp
                    JenjangPendidikan.SMA -> CurriculumData.mapelSma
                    JenjangPendidikan.SMK -> CurriculumData.mapelSmk
                }
                GURU_BK -> listOf(SUBJECT_BK)
                KEPALA_SEKOLAH -> emptyList()
            }

        fun sanitizeSelectedSubjects(
            roleType: RegistrationRoleType,
            jenjang: JenjangPendidikan,
            selected: List<String>
        ): List<String> = when (roleType) {
            GURU_KELAS -> allowedSubjectsFor(roleType, jenjang)
            GURU_BK -> listOf(SUBJECT_BK)
            KEPALA_SEKOLAH -> emptyList()
            GURU_MAPEL -> {
                val allowed = allowedSubjectsFor(roleType, jenjang)
                selected.map { it.trim() }
                    .filter { candidate -> allowed.any { it.equals(candidate, ignoreCase = true) } }
                    .map { candidate -> allowed.first { it.equals(candidate, ignoreCase = true) } }
                    .distinct()
            }
        }
    }
}

object WhatsAppHelper {
    fun normalize(raw: String?): String {
        val digits = raw.orEmpty().filter { it in '0'..'9' }.take(15)
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    fun isValid(raw: String?): Boolean {
        val normalized = normalize(raw)
        return normalized.length in 10..15
    }

    fun formatInput(raw: String?): String = raw.orEmpty().filter { it in '0'..'9' }.take(15)
}

enum class SupervisionStatus(val code: String, val label: String) {
    MENUNGGU("MENUNGGU", "Menunggu Supervisi"),
    DISETUJUI("DISETUJUI", "Disetujui"),
    PERLU_REVISI("PERLU_REVISI", "Perlu Revisi");

    companion object {
        fun fromCode(code: String?): SupervisionStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MENUNGGU
    }
}

data class SchoolSupervisionReview(
    val npsn: String,
    val teacherUserId: String,
    val status: SupervisionStatus = SupervisionStatus.MENUNGGU,
    val note: String = "",
    val principalId: String = "",
    val principalName: String = "",
    val updatedAtMs: Long = 0L
)

data class SchoolClassBrief(
    val name: String,
    val gradeLevel: String = "",
    val studentsCount: Int = 0
)

data class SchoolScheduleBrief(
    val dayOrder: Int,
    val startTime: String,
    val endTime: String,
    val classroomName: String,
    val subject: String,
    val room: String = ""
)

data class SchoolAttendanceCounts(
    val hadir: Int = 0,
    val sakit: Int = 0,
    val izin: Int = 0,
    val alpa: Int = 0
) {
    val total: Int get() = hadir + sakit + izin + alpa
    val presentPercent: Int get() = if (total == 0) 0 else ((hadir * 100f) / total).toInt()
}

enum class TeacherLeaveType(val code: String, val label: String) {
    IZIN("IZIN", "Izin"),
    SAKIT("SAKIT", "Sakit"),
    DINAS_LUAR("DINAS_LUAR", "Dinas Luar");

    companion object {
        fun fromCode(code: String?): TeacherLeaveType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IZIN
    }
}

enum class TeacherLeaveStatus(val code: String, val label: String) {
    MENUNGGU("MENUNGGU", "Menunggu"),
    DIKETAHUI("DIKETAHUI", "Diketahui"),
    DIGANTIKAN("DIGANTIKAN", "Sudah Inval");

    companion object {
        fun fromCode(code: String?): TeacherLeaveStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MENUNGGU
    }
}

data class SchoolLeaveScheduleItem(
    val startTime: String,
    val endTime: String,
    val classroomName: String,
    val subject: String
)

data class SchoolTeacherLeave(
    val id: String,
    val npsn: String,
    val userId: String,
    val fullName: String,
    val roleCode: String = "GURU",
    val subjectsSummary: String = "",
    val dateIso: String,
    val type: TeacherLeaveType = TeacherLeaveType.IZIN,
    val note: String = "",
    val affectedClasses: List<String> = emptyList(),
    val affectedSchedules: List<SchoolLeaveScheduleItem> = emptyList(),
    val substituteUserId: String = "",
    val substituteName: String = "",
    val status: TeacherLeaveStatus = TeacherLeaveStatus.MENUNGGU,
    val updatedAtMs: Long = 0L
)

data class SchoolInternalNotice(
    val id: String,
    val npsn: String,
    val title: String,
    val message: String,
    val authorId: String,
    val authorName: String,
    val createdAtMs: Long = 0L,
    val readBy: List<String> = emptyList()
)

data class PrincipalTeacherSummary(
    val userId: String,
    val fullName: String,
    val nip: String,
    val schoolName: String,
    val jenjangCode: String,
    val npsn: String,
    val roleCode: String = "GURU",
    val teacherRoleType: String = "",
    val whatsappNumber: String = "",
    val portfolioPublished: Boolean = false,
    val portfolioUrl: String = "",
    val documentsCount: Int = 0,
    val classroomsCount: Int = 0,
    val studentsCount: Int = 0,
    val journalsCount: Int = 0,
    val todayJournalsCount: Int = 0,
    val todayAttendanceCount: Int = 0,
    val todayAttendanceCounts: SchoolAttendanceCounts = SchoolAttendanceCounts(),
    val lastUpdatedDateIso: String = "",
    val subjectsSummary: String = "",
    val classrooms: List<SchoolClassBrief> = emptyList(),
    val schedules: List<SchoolScheduleBrief> = emptyList(),
    val supervision: SchoolSupervisionReview? = null
)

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
    val createdAt: Long,
    val waGroupLink: String = ""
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
    val createdAt: Long,
    val photoPath: String = ""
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

enum class AnnouncementCategory(
    val code: String,
    val label: String,
    val isFeedback: Boolean = false
) {
    PESAN_ADMIN("PESAN_ADMIN", "Pesan Admin"),
    PENGUMUMAN("PENGUMUMAN", "Pengumuman Sekolah"),
    SUPERVISI("SUPERVISI", "Supervisi Perangkat Ajar"),
    RAPOR("RAPOR", "Batas Nilai & Rapor"),
    AGENDA("AGENDA", "Agenda & Rapat Guru"),
    SARAN_FITUR("SARAN_FITUR", "Saran Fitur Baru", isFeedback = true),
    BUG_PERBAIKAN("BUG_PERBAIKAN", "Laporan Bug / Kendala", isFeedback = true),
    TAMPILAN_UI("TAMPILAN_UI", "Masukan Tampilan & UX", isFeedback = true),
    KONTEN_AI("KONTEN_AI", "Pengembangan Asisten AI", isFeedback = true),
    MASUKAN_LAIN("MASUKAN_LAIN", "Masukan Lainnya", isFeedback = true);

    companion object {
        val adminCategories: List<AnnouncementCategory> = entries.filterNot { it.isFeedback }
        val feedbackCategories: List<AnnouncementCategory> = entries.filter { it.isFeedback }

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

    val isFeedbackToAdmin: Boolean
        get() = schoolName.startsWith(ADMIN_FEEDBACK_PREFIX)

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

    val feedbackSenderRole: String?
        get() = if (isFeedbackToAdmin) {
            schoolName.removePrefix(ADMIN_FEEDBACK_PREFIX).substringBefore('|').trim().takeIf { it.isNotBlank() }
        } else {
            null
        }

    val feedbackSenderSchool: String?
        get() = if (isFeedbackToAdmin) {
            schoolName.removePrefix(ADMIN_FEEDBACK_PREFIX).substringAfter('|', "").trim().takeIf { it.isNotBlank() }
        } else {
            null
        }

    val feedbackSenderMeta: String
        get() = listOfNotNull(feedbackSenderRole, feedbackSenderSchool).joinToString(" • ").ifBlank { "Pengguna" }

    val audienceLabel: String
        get() = when {
            isFeedbackToAdmin -> "Ke Admin • $feedbackSenderMeta"
            isDirectMessage -> "Khusus: ${recipientDisplayName ?: "Guru"}"
            schoolName.isBlank() -> "Semua Guru"
            else -> "Sekolah: $schoolName"
        }

    companion object {
        const val DIRECT_USER_PREFIX = "USER:"
        const val ADMIN_FEEDBACK_PREFIX = "ADMIN_FEEDBACK:"

        fun encodeDirectRecipient(userId: String, fullName: String): String {
            val safeName = fullName.replace('|', ' ').trim().take(60)
            return "$DIRECT_USER_PREFIX${userId.trim()}|$safeName"
        }

        fun encodeFeedbackMeta(roleLabel: String, schoolName: String): String {
            val safeRole = roleLabel.replace('|', ' ').trim().take(40)
            val safeSchool = schoolName.replace('|', ' ').trim().take(80)
            return "$ADMIN_FEEDBACK_PREFIX$safeRole|$safeSchool"
        }
    }
}

enum class StudentNoteCategory(val code: String, val label: String) {
    PRESTASI("PRESTASI", "Prestasi"),
    SIKAP("SIKAP", "Sikap & Karakter"),
    AKADEMIK("AKADEMIK", "Akademik"),
    KONSELING("KONSELING", "Konseling / Perhatian");

    companion object {
        fun fromCode(code: String?): StudentNoteCategory =
            entries.firstOrNull { it.code == code } ?: AKADEMIK
    }
}

data class StudentDevelopmentNote(
    val id: String,
    val ownerUserId: String,
    val studentId: String,
    val classroomId: String,
    val dateIso: String,
    val category: StudentNoteCategory,
    val title: String,
    val content: String,
    val followUp: String,
    val createdAt: Long
)

enum class BkBidangLayanan(val code: String, val label: String) {
    PRIBADI("PRIBADI", "Pribadi"),
    SOSIAL("SOSIAL", "Sosial"),
    BELAJAR("BELAJAR", "Belajar"),
    KARIR("KARIR", "Karir");

    companion object {
        fun fromCode(raw: String?): BkBidangLayanan? =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.label.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class BkFollowUpStatus(val code: String, val label: String) {
    BARU("BARU", "Baru"),
    PROSES("PROSES", "Proses Konseling"),
    HOME_VISIT("HOME_VISIT", "Home Visit"),
    SELESAI("SELESAI", "Selesai");

    companion object {
        fun fromCode(raw: String?): BkFollowUpStatus? =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.label.equals(raw?.trim(), ignoreCase = true) }
    }
}

/**
 * Encodes/decodes BK 4-domain & follow-up status metadata inside the existing `followUp` text
 * so Android & Web sync cleanly without requiring any database schema migration.
 */
object BkNoteTagHelper {
    private val META_REGEX = Regex("^\\[BK:([A-Z_]+)\\|([A-Z_]+)\\]\\s*")

    data class ParsedMeta(
        val bidang: BkBidangLayanan?,
        val status: BkFollowUpStatus?,
        val cleanFollowUp: String
    )

    fun encode(bidang: BkBidangLayanan?, status: BkFollowUpStatus?, rawFollowUp: String): String {
        val clean = strip(rawFollowUp)
        if (bidang == null && status == null) return clean
        val b = bidang?.code ?: "PRIBADI"
        val s = status?.code ?: "BARU"
        return if (clean.isBlank()) "[BK:$b|$s]" else "[BK:$b|$s] $clean"
    }

    fun parse(rawFollowUp: String): ParsedMeta {
        val m = META_REGEX.find(rawFollowUp.trim()) ?: return ParsedMeta(null, null, rawFollowUp.trim())
        return ParsedMeta(
            bidang = BkBidangLayanan.fromCode(m.groupValues[1]),
            status = BkFollowUpStatus.fromCode(m.groupValues[2]),
            cleanFollowUp = rawFollowUp.trim().removePrefix(m.value).trim()
        )
    }

    fun strip(rawFollowUp: String): String =
        rawFollowUp.trim().replace(META_REGEX, "").trim()
}

enum class CalendarEventCategory(val code: String, val label: String, val defaultHoliday: Boolean) {
    LIBUR_NASIONAL("LIBUR_NASIONAL", "Libur Nasional", true),
    LIBUR_SEKOLAH("LIBUR_SEKOLAH", "Libur Sekolah / Cuti", true),
    PTS_STS("PTS_STS", "PTS / STS", false),
    PAS_SAS("PAS_SAS", "PAS / SAS", false),
    RAPAT_AGENDA("RAPAT_AGENDA", "Rapat & Agenda Sekolah", false),
    HARI_EFEKTIF("HARI_EFEKTIF", "Hari Efektif Khusus", false);

    companion object {
        fun fromCode(code: String?): CalendarEventCategory =
            entries.firstOrNull { it.code == code } ?: RAPAT_AGENDA
    }
}

data class AcademicCalendarEvent(
    val id: String,
    val ownerUserId: String,
    val dateIso: String, // yyyy-MM-dd
    val endDateIso: String = "", // optional inclusive end date yyyy-MM-dd
    val title: String,
    val category: CalendarEventCategory,
    val isHoliday: Boolean,
    val notes: String,
    val createdAt: Long
) {
    fun effectiveEndDateIso(): String =
        if (endDateIso.length == 10 && endDateIso >= dateIso) endDateIso else dateIso

    fun coversDate(targetIso: String): Boolean {
        if (targetIso.length != 10 || dateIso.length != 10) return false
        return targetIso >= dateIso && targetIso <= effectiveEndDateIso()
    }

    fun expandCoveredDates(maxDays: Int = 62): List<String> {
        if (dateIso.length != 10) return emptyList()
        val end = effectiveEndDateIso()
        if (end == dateIso) return listOf(dateIso)
        return runCatching {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val startDate = fmt.parse(dateIso) ?: return listOf(dateIso)
            val endDate = fmt.parse(end) ?: return listOf(dateIso)
            val cal = java.util.Calendar.getInstance().apply { time = startDate }
            val result = mutableListOf<String>()
            var guard = 0
            while (!cal.time.after(endDate) && guard < maxDays) {
                result.add(fmt.format(cal.time))
                cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
                guard++
            }
            result
        }.getOrElse { listOf(dateIso) }
    }
}

object DefaultAcademicCalendar {
    /**
     * Seeds standard Indonesian national holidays & key school academic calendar milestones
     * for the requested year. Teachers can freely edit, add, or delete any entry afterward.
     */
    fun seedEventsForYear(ownerUserId: String, year: Int): List<AcademicCalendarEvent> {
        val now = System.currentTimeMillis()
        data class SeedRow(
            val key: String,
            val start: String,
            val end: String,
            val title: String,
            val category: CalendarEventCategory,
            val holiday: Boolean,
            val note: String
        )

        val rows = listOf(
            SeedRow("ny", "$year-01-01", "", "Tahun Baru Masehi $year", CalendarEventCategory.LIBUR_NASIONAL, true, "Hari libur nasional awal tahun."),
            SeedRow("s2_start", "$year-01-05", "", "Hari Pertama Masuk Semester Genap", CalendarEventCategory.HARI_EFEKTIF, false, "Awal kegiatan belajar mengajar semester genap."),
            SeedRow("sts_genap", "$year-03-09", "$year-03-14", "Perkiraan Sumatif Tengah Semester (STS) Genap", CalendarEventCategory.PTS_STS, false, "Sesuaikan tanggal dengan kalender Dinas Pendidikan daerah."),
            SeedRow("buruh", "$year-05-01", "", "Hari Buruh Internasional", CalendarEventCategory.LIBUR_NASIONAL, true, "Hari libur nasional."),
            SeedRow("hardiknas", "$year-05-02", "", "Hari Pendidikan Nasional (Hardiknas)", CalendarEventCategory.HARI_EFEKTIF, false, "Upacara bendera & kegiatan peringatan Hardiknas."),
            SeedRow("pancasila", "$year-06-01", "", "Hari Lahir Pancasila", CalendarEventCategory.LIBUR_NASIONAL, true, "Hari libur nasional."),
            SeedRow("sas_genap", "$year-06-08", "$year-06-13", "Perkiraan Sumatif Akhir Tahun (SAT / SAS Genap)", CalendarEventCategory.PAS_SAS, false, "Penilaian akhir semester genap & pengolahan nilai rapor."),
            SeedRow("rapor_genap", "$year-06-20", "", "Pembagian Rapor Kenaikan Kelas", CalendarEventCategory.RAPAT_AGENDA, false, "Penyerahan laporan hasil belajar kepada orang tua."),
            SeedRow("libur_sem2", "$year-06-22", "$year-07-11", "Libur Akhir Tahun Pelajaran", CalendarEventCategory.LIBUR_SEKOLAH, true, "Libur kenaikan kelas sebelum tahun ajaran baru."),
            SeedRow("mpls", "$year-07-13", "$year-07-15", "Hari Pertama Tahun Ajaran Baru & MPLS", CalendarEventCategory.HARI_EFEKTIF, false, "Masa Pengenalan Lingkungan Sekolah & awal semester ganjil."),
            SeedRow("hut_ri", "$year-08-17", "", "Hari Kemerdekaan Republik Indonesia", CalendarEventCategory.LIBUR_NASIONAL, true, "Upacara HUT RI & libur nasional."),
            SeedRow("sts_ganjil", "$year-09-21", "$year-09-26", "Perkiraan Sumatif Tengah Semester (STS) Ganjil", CalendarEventCategory.PTS_STS, false, "Evaluasi tengah semester ganjil."),
            SeedRow("hari_guru", "$year-11-25", "", "Hari Guru Nasional", CalendarEventCategory.HARI_EFEKTIF, false, "Peringatan Hari Guru Nasional di sekolah."),
            SeedRow("sas_ganjil", "$year-12-07", "$year-12-12", "Perkiraan Sumatif Akhir Semester (SAS) Ganjil", CalendarEventCategory.PAS_SAS, false, "Penilaian akhir semester ganjil."),
            SeedRow("rapor_ganjil", "$year-12-19", "", "Pembagian Rapor Semester Ganjil", CalendarEventCategory.RAPAT_AGENDA, false, "Pertemuan orang tua & penyerahan rapor semester ganjil."),
            SeedRow("natal", "$year-12-25", "", "Hari Raya Natal", CalendarEventCategory.LIBUR_NASIONAL, true, "Hari libur nasional."),
            SeedRow("libur_sem1", "$year-12-21", "$year-12-31", "Libur Semester Ganjil", CalendarEventCategory.LIBUR_SEKOLAH, true, "Libur akhir semester ganjil.")
        )

        return rows.mapIndexed { idx, row ->
            AcademicCalendarEvent(
                id = "seed_${ownerUserId.take(12)}_${year}_${row.key}",
                ownerUserId = ownerUserId,
                dateIso = row.start,
                endDateIso = row.end,
                title = row.title,
                category = row.category,
                isHoliday = row.holiday,
                notes = row.note,
                createdAt = now + idx
            )
        }
    }
}

