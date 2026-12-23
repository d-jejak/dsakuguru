package com.example.model

import com.example.ai.AiQuotaStatus

/**
 * Result of an on-demand Admin AI quota / availability check.
 */
enum class AiModelProbeState {
    UNKNOWN,
    AVAILABLE,
    LIMITED,
    ERROR
}

data class AiModelProbeStatus(
    val roleLabel: String,
    val modelId: String,
    val state: AiModelProbeState,
    val latencyMs: Long? = null,
    val detail: String = ""
)

sealed interface AiHealthCheckState {
    data object Idle : AiHealthCheckState
    data object Checking : AiHealthCheckState

    data class Available(
        val modelLabel: String,
        val latencyMs: Long,
        val checkedAtMillis: Long,
        val primaryLimitedFallbackActive: Boolean = false,
        val note: String,
        val modelStatuses: List<AiModelProbeStatus> = emptyList()
    ) : AiHealthCheckState

    data class Limited(
        val status: AiQuotaStatus,
        val checkedAtMillis: Long,
        val modelStatuses: List<AiModelProbeStatus> = emptyList()
    ) : AiHealthCheckState

    data class Error(
        val message: String,
        val checkedAtMillis: Long,
        val modelStatuses: List<AiModelProbeStatus> = emptyList()
    ) : AiHealthCheckState
}

enum class UserActivityType(val code: String, val label: String) {
    LOGIN("LOGIN", "Masuk Aplikasi"),
    GENERATE_AI("GENERATE_AI", "Generate AI"),
    KELAS("KELAS", "Kelola Kelas"),
    SISWA("SISWA", "Data Siswa"),
    JADWAL("JADWAL", "Jadwal Mengajar"),
    PRESENSI("PRESENSI", "Presensi Siswa"),
    JURNAL("JURNAL", "Jurnal Mengajar"),
    PENILAIAN("PENILAIAN", "Penilaian"),
    REGISTRASI("REGISTRASI", "Pendaftaran Akun");

    companion object {
        fun fromCode(code: String): UserActivityType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GENERATE_AI
    }
}

data class UserActivityItem(
    val id: String,
    val userId: String,
    val userName: String,
    val userEmail: String,
    val schoolName: String,
    val type: UserActivityType,
    val title: String,
    val detail: String,
    val createdAt: Long
)

data class TeacherActivityDigest(
    val userKey: String,
    val userName: String,
    val schoolName: String,
    val totalActions: Int,
    val aiGenerateCount: Int,
    val lastActiveAt: Long
)

data class AdminActivitySnapshot(
    val items: List<UserActivityItem> = emptyList(),
    val teacherDigests: List<TeacherActivityDigest> = emptyList(),
    val todayCount: Int = 0,
    val activeTeachersToday: Int = 0,
    val aiGenerationsTotal: Int = 0,
    val activityLogTableReady: Boolean = true,
    val lastRefreshedAt: Long = 0L,
    val statusNote: String = ""
)
