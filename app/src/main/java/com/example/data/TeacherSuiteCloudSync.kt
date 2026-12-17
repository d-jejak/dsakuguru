package com.example.data

import android.util.Log
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ClassroomEntity
import com.example.data.local.FormativeAssessmentEntity
import com.example.data.local.FormativeEntryEntity
import com.example.data.local.SchoolAnnouncementEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SummativeAssessmentEntity
import com.example.data.local.SummativeEntryEntity
import com.example.data.local.TeacherSuiteDao
import com.example.data.local.TeachingJournalEntity
import com.example.data.local.TeachingScheduleEntity
import com.example.data.local.UserAccountEntity
import com.example.data.remote.SupabaseAnnouncementDto
import com.example.data.remote.SupabaseAttendanceDto
import com.example.data.remote.SupabaseClassroomDto
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabaseFormativeAssessmentDto
import com.example.data.remote.SupabaseFormativeEntryDto
import com.example.data.remote.SupabaseJournalDto
import com.example.data.remote.SupabaseScheduleDto
import com.example.data.remote.SupabaseStudentDto
import com.example.data.remote.SupabaseSuitePostgrestApi
import com.example.data.remote.SupabaseSummativeAssessmentDto
import com.example.data.remote.SupabaseSummativeEntryDto
import com.example.data.remote.SupabaseUserDto

data class SuiteCloudSyncResult(
    val success: Boolean,
    val message: String,
    val accountsCount: Int = 0,
    val totalRecordsRestored: Int = 0,
    val tablesMissing: Boolean = false
)

class TeacherSuiteCloudSync(
    private val apiProvider: () -> SupabaseSuitePostgrestApi? = { SupabaseClientFactory.createSuiteApi() }
) {
    private val api: SupabaseSuitePostgrestApi? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        apiProvider()
    }

    val isCloudConfigured: Boolean
        get() = SupabaseClientFactory.isConfigured()

    /**
     * Syncs Admin & Teacher accounts bidirectionally with Supabase (`dsaku_users`).
     * Pulls cloud users first so a fresh install immediately detects existing Admin & Guru accounts.
     */
    suspend fun syncAccounts(dao: TeacherSuiteDao): SuiteCloudSyncResult {
        val remote = api ?: return SuiteCloudSyncResult(
            success = false,
            message = "Cloud Supabase belum terhubung (mode offline)."
        )
        return try {
            val remoteResp = remote.getUsers()
            if (!remoteResp.isSuccessful) {
                return handleHttpFailure(remoteResp.code(), "dsaku_users")
            }
            val remoteUsers = remoteResp.body().orEmpty().map { it.toEntity() }
            val remoteEmails = remoteUsers.map { it.email.trim().lowercase() }.toSet()

            // Push any local-only offline accounts that do not yet exist in cloud
            val localUsers = dao.getAllUsersOnce()
            val localOnly = localUsers.filter { it.email.trim().lowercase() !in remoteEmails }
            if (localOnly.isNotEmpty()) {
                remote.upsertUsers(payload = localOnly.map { SupabaseUserDto.fromEntity(it) })
            }

            // Upsert cloud users into Room safely (prevent email unique index collision)
            for (cloudUser in remoteUsers) {
                val existingByEmail = dao.findUserByEmail(cloudUser.email)
                if (existingByEmail != null && existingByEmail.id != cloudUser.id) {
                    dao.deleteUserById(existingByEmail.id)
                }
                dao.upsertUser(cloudUser)
            }

            val finalCount = dao.getAllUsersOnce().size
            SuiteCloudSyncResult(
                success = true,
                message = if (finalCount > 0) {
                    "Akun cloud tersinkron ($finalCount akun ditemukan)."
                } else {
                    "Terhubung ke Cloud Supabase (belum ada akun terdaftar)."
                },
                accountsCount = finalCount
            )
        } catch (e: Exception) {
            Log.w(TAG, "Account sync skipped (offline or error): ${e.message}")
            SuiteCloudSyncResult(
                success = false,
                message = "Tidak dapat menjangkau Cloud Supabase (mode offline aktif)."
            )
        }
    }

    /**
     * Full bidirectional sync for Accounts + Classrooms + Students + Schedules +
     * Attendance + Journals + Formative & Summative Assessments/Entries.
     */
    suspend fun syncAllData(dao: TeacherSuiteDao): SuiteCloudSyncResult {
        val remote = api ?: return SuiteCloudSyncResult(
            success = false,
            message = "Cloud Supabase belum terhubung (mode offline)."
        )
        val accountRes = syncAccounts(dao)
        if (!accountRes.success) {
            return accountRes
        }

        return try {
            var restored = 0

            // 1. Classrooms
            val localClassrooms = dao.getAllClassroomsOnce()
            if (localClassrooms.isNotEmpty()) {
                remote.upsertClassrooms(payload = localClassrooms.map { SupabaseClassroomDto.fromEntity(it) })
            }
            val cloudClassroomsResp = remote.getClassrooms()
            if (!cloudClassroomsResp.isSuccessful) {
                return handleHttpFailure(cloudClassroomsResp.code(), "dsaku_classrooms")
            }
            val cloudClassrooms = cloudClassroomsResp.body().orEmpty().map { it.toEntity() }
            if (cloudClassrooms.isNotEmpty()) {
                dao.upsertClassroomsBatch(cloudClassrooms)
                restored += cloudClassrooms.size
            }

            // 2. Students
            val localStudents = dao.getAllStudentsOnce()
            if (localStudents.isNotEmpty()) {
                remote.upsertStudents(payload = localStudents.map { SupabaseStudentDto.fromEntity(it) })
            }
            val cloudStudents = remote.getStudents().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudStudents.isNotEmpty()) {
                dao.upsertStudentsBatch(cloudStudents)
                restored += cloudStudents.size
            }

            // 3. Schedules
            val localSchedules = dao.getAllSchedulesOnce()
            if (localSchedules.isNotEmpty()) {
                remote.upsertSchedules(payload = localSchedules.map { SupabaseScheduleDto.fromEntity(it) })
            }
            val cloudSchedules = remote.getSchedules().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudSchedules.isNotEmpty()) {
                dao.upsertSchedulesBatch(cloudSchedules)
                restored += cloudSchedules.size
            }

            // 4. Attendance
            val localAttendance = dao.getAllAttendanceOnce()
            if (localAttendance.isNotEmpty()) {
                remote.upsertAttendance(payload = localAttendance.map { SupabaseAttendanceDto.fromEntity(it) })
            }
            val cloudAttendance = remote.getAttendance().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudAttendance.isNotEmpty()) {
                dao.upsertAttendanceBatch(cloudAttendance)
                restored += cloudAttendance.size
            }

            // 5. Journals
            val localJournals = dao.getAllJournalsOnce()
            if (localJournals.isNotEmpty()) {
                remote.upsertJournals(payload = localJournals.map { SupabaseJournalDto.fromEntity(it) })
            }
            val cloudJournals = remote.getJournals().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudJournals.isNotEmpty()) {
                dao.upsertJournalsBatch(cloudJournals)
                restored += cloudJournals.size
            }

            // 6. Formative Assessments & Entries
            val localFormative = dao.getAllFormativeAssessmentsOnce()
            if (localFormative.isNotEmpty()) {
                remote.upsertFormativeAssessments(payload = localFormative.map { SupabaseFormativeAssessmentDto.fromEntity(it) })
            }
            val cloudFormative = remote.getFormativeAssessments().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudFormative.isNotEmpty()) {
                dao.upsertFormativeAssessmentsBatch(cloudFormative)
                restored += cloudFormative.size
            }

            val localFormativeEntries = dao.getAllFormativeEntriesOnce()
            if (localFormativeEntries.isNotEmpty()) {
                remote.upsertFormativeEntries(payload = localFormativeEntries.map { SupabaseFormativeEntryDto.fromEntity(it) })
            }
            val cloudFormativeEntries = remote.getFormativeEntries().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudFormativeEntries.isNotEmpty()) {
                dao.upsertFormativeEntriesBatch(cloudFormativeEntries)
                restored += cloudFormativeEntries.size
            }

            // 7. Summative Assessments & Entries
            val localSummative = dao.getAllSummativeAssessmentsOnce()
            if (localSummative.isNotEmpty()) {
                remote.upsertSummativeAssessments(payload = localSummative.map { SupabaseSummativeAssessmentDto.fromEntity(it) })
            }
            val cloudSummative = remote.getSummativeAssessments().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudSummative.isNotEmpty()) {
                dao.upsertSummativeAssessmentsBatch(cloudSummative)
                restored += cloudSummative.size
            }

            val localSummativeEntries = dao.getAllSummativeEntriesOnce()
            if (localSummativeEntries.isNotEmpty()) {
                remote.upsertSummativeEntries(payload = localSummativeEntries.map { SupabaseSummativeEntryDto.fromEntity(it) })
            }
            val cloudSummativeEntries = remote.getSummativeEntries().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudSummativeEntries.isNotEmpty()) {
                dao.upsertSummativeEntriesBatch(cloudSummativeEntries)
                restored += cloudSummativeEntries.size
            }

            // 8. School Announcements & Supervision (gracefully skips if table not yet created in older SQL setups)
            runCatching {
                val localAnnouncements = dao.getAllAnnouncementsOnce()
                if (localAnnouncements.isNotEmpty()) {
                    remote.upsertAnnouncements(payload = localAnnouncements.map { SupabaseAnnouncementDto.fromEntity(it) })
                }
                val cloudAnnouncements = remote.getAnnouncements().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
                if (cloudAnnouncements.isNotEmpty()) {
                    dao.upsertAnnouncementsBatch(cloudAnnouncements)
                    restored += cloudAnnouncements.size
                }
            }

            SuiteCloudSyncResult(
                success = true,
                message = "Data Kinerja Guru tersinkron dengan Cloud Supabase ($restored data dipulihkan/diperbarui).",
                accountsCount = accountRes.accountsCount,
                totalRecordsRestored = restored
            )
        } catch (e: Exception) {
            Log.w(TAG, "Full suite sync error: ${e.message}")
            SuiteCloudSyncResult(
                success = false,
                message = "Sinkronisasi data kinerja tertunda (cek koneksi internet)."
            )
        }
    }

    // --- Best-effort immediate write-through helpers (never block offline usage) ---

    suspend fun pushUser(entity: UserAccountEntity) = safeCall("pushUser") {
        it.upsertUsers(payload = listOf(SupabaseUserDto.fromEntity(entity)))
    }

    suspend fun deleteUser(userId: String) = safeCall("deleteUser") {
        it.deleteUser(idFilter = "eq.$userId")
    }

    suspend fun deleteNonAdminUsers() = safeCall("deleteNonAdminUsers") {
        it.deleteUsersByRole(roleFilter = "neq.ADMIN")
    }

    suspend fun pushClassroom(entity: ClassroomEntity) = safeCall("pushClassroom") {
        it.upsertClassrooms(payload = listOf(SupabaseClassroomDto.fromEntity(entity)))
    }

    suspend fun deleteClassroomCascade(classroomId: String) = safeCall("deleteClassroom") {
        it.deleteAttendanceByClassroom(classroomFilter = "eq.$classroomId")
        it.deleteStudentsByClassroom(classroomFilter = "eq.$classroomId")
        it.deleteClassroom(idFilter = "eq.$classroomId")
    }

    suspend fun pushStudent(entity: StudentEntity) = safeCall("pushStudent") {
        it.upsertStudents(payload = listOf(SupabaseStudentDto.fromEntity(entity)))
    }

    suspend fun pushStudentsBatch(entities: List<StudentEntity>) = safeCall("pushStudentsBatch") {
        if (entities.isNotEmpty()) {
            entities.chunked(100).forEach { chunk ->
                it.upsertStudents(payload = chunk.map { e -> SupabaseStudentDto.fromEntity(e) })
            }
        }
    }

    suspend fun deleteStudent(studentId: String) = safeCall("deleteStudent") {
        it.deleteStudent(idFilter = "eq.$studentId")
    }

    suspend fun pushSchedule(entity: TeachingScheduleEntity) = safeCall("pushSchedule") {
        it.upsertSchedules(payload = listOf(SupabaseScheduleDto.fromEntity(entity)))
    }

    suspend fun deleteSchedule(scheduleId: String) = safeCall("deleteSchedule") {
        it.deleteSchedule(idFilter = "eq.$scheduleId")
    }

    suspend fun pushAttendance(entity: AttendanceRecordEntity) = safeCall("pushAttendance") {
        it.upsertAttendance(payload = listOf(SupabaseAttendanceDto.fromEntity(entity)))
    }

    suspend fun pushAttendanceBatch(entities: List<AttendanceRecordEntity>) = safeCall("pushAttendanceBatch") {
        if (entities.isNotEmpty()) {
            it.upsertAttendance(payload = entities.map { e -> SupabaseAttendanceDto.fromEntity(e) })
        }
    }

    suspend fun pushJournal(entity: TeachingJournalEntity) = safeCall("pushJournal") {
        it.upsertJournals(payload = listOf(SupabaseJournalDto.fromEntity(entity)))
    }

    suspend fun deleteJournal(journalId: String) = safeCall("deleteJournal") {
        it.deleteJournal(idFilter = "eq.$journalId")
    }

    suspend fun pushFormativeAssessment(entity: FormativeAssessmentEntity) = safeCall("pushFormativeAssessment") {
        it.upsertFormativeAssessments(payload = listOf(SupabaseFormativeAssessmentDto.fromEntity(entity)))
    }

    suspend fun deleteFormativeAssessment(id: String) = safeCall("deleteFormativeAssessment") {
        it.deleteFormativeEntriesByAssessment(assessmentFilter = "eq.$id")
        it.deleteFormativeAssessment(idFilter = "eq.$id")
    }

    suspend fun pushFormativeEntry(entity: FormativeEntryEntity) = safeCall("pushFormativeEntry") {
        it.upsertFormativeEntries(payload = listOf(SupabaseFormativeEntryDto.fromEntity(entity)))
    }

    suspend fun pushSummativeAssessment(entity: SummativeAssessmentEntity) = safeCall("pushSummativeAssessment") {
        it.upsertSummativeAssessments(payload = listOf(SupabaseSummativeAssessmentDto.fromEntity(entity)))
    }

    suspend fun deleteSummativeAssessment(id: String) = safeCall("deleteSummativeAssessment") {
        it.deleteSummativeEntriesByAssessment(assessmentFilter = "eq.$id")
        it.deleteSummativeAssessment(idFilter = "eq.$id")
    }

    suspend fun pushSummativeEntry(entity: SummativeEntryEntity) = safeCall("pushSummativeEntry") {
        it.upsertSummativeEntries(payload = listOf(SupabaseSummativeEntryDto.fromEntity(entity)))
    }

    suspend fun pushAnnouncement(entity: SchoolAnnouncementEntity) = safeCall("pushAnnouncement") {
        it.upsertAnnouncements(payload = listOf(SupabaseAnnouncementDto.fromEntity(entity)))
    }

    suspend fun deleteAnnouncement(id: String) = safeCall("deleteAnnouncement") {
        it.deleteAnnouncement(idFilter = "eq.$id")
    }

    private suspend inline fun safeCall(tag: String, crossinline block: suspend (SupabaseSuitePostgrestApi) -> Unit) {
        val remote = api ?: return
        try {
            block(remote)
        } catch (e: Exception) {
            Log.w(TAG, "$tag cloud write skipped (offline): ${e.message}")
        }
    }

    private fun handleHttpFailure(code: Int, table: String): SuiteCloudSyncResult {
        return when (code) {
            404 -> SuiteCloudSyncResult(
                success = false,
                message = "Tabel cloud ($table) belum dibuat di Supabase. Jalankan Skrip SQL terbaru dari menu Profil di Supabase SQL Editor.",
                tablesMissing = true
            )
            401, 403 -> SuiteCloudSyncResult(
                success = false,
                message = "Akses tabel cloud ($table) ditolak Supabase (HTTP $code). Jalankan ulang Skrip SQL di Supabase SQL Editor."
            )
            else -> SuiteCloudSyncResult(
                success = false,
                message = "Gagal sinkronisasi tabel $table (HTTP $code)."
            )
        }
    }

    private companion object {
        const val TAG = "TeacherSuiteCloudSync"
    }
}
