package com.example.data

import android.util.Log
import com.example.data.local.AcademicCalendarEventEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ClassroomEntity
import com.example.data.local.FormativeAssessmentEntity
import com.example.data.local.FormativeEntryEntity
import com.example.data.local.SchoolAnnouncementEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudentNoteEntity
import com.example.data.local.SummativeAssessmentEntity
import com.example.data.local.SummativeEntryEntity
import com.example.data.local.TeacherSuiteDao
import com.example.data.local.TeachingJournalEntity
import com.example.data.local.TeachingScheduleEntity
import com.example.data.local.UserAccountEntity
import com.example.data.remote.SupabaseAnnouncementDto
import com.example.data.remote.SupabaseAttendanceDto
import com.example.data.remote.SupabaseCalendarEventDto
import com.example.data.remote.SupabaseClassroomDto
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabaseFormativeAssessmentDto
import com.example.data.remote.SupabaseFormativeEntryDto
import com.example.data.remote.SupabaseJournalDto
import com.example.data.remote.SupabaseScheduleDto
import com.example.data.remote.SupabaseStudentDto
import com.example.data.remote.SupabaseStudentNoteDto
import com.example.data.remote.SupabaseSuitePostgrestApi
import com.example.data.remote.SupabaseSummativeAssessmentDto
import com.example.data.remote.SupabaseSummativeEntryDto
import com.example.data.remote.SupabaseUserDto

data class SuiteCloudSyncResult(
    val success: Boolean,
    val message: String,
    val accountsCount: Int = 0,
    val totalRecordsRestored: Int = 0,
    val tablesMissing: Boolean = false,
    val accountRevokedMessage: String? = null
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
     * Privacy-preserving cloud check before sign-in: fetches ONLY Admin presence
     * (`role_code=eq.ADMIN&limit=5`) so hundreds of teacher emails/hashes are never
     * downloaded onto unauthenticated devices.
     */
    suspend fun syncAdminExistenceOnly(dao: TeacherSuiteDao): SuiteCloudSyncResult {
        val remote = api ?: return SuiteCloudSyncResult(
            success = false,
            message = "Cloud Supabase belum terhubung (mode offline)."
        )
        return try {
            val remoteResp = remote.getUsers(roleFilter = "eq.ADMIN", limit = 5)
            if (!remoteResp.isSuccessful) {
                return handleHttpFailure(remoteResp.code(), "dsaku_users")
            }
            val remoteAdmins = remoteResp.body().orEmpty().map { it.toEntity() }
            for (admin in remoteAdmins) {
                val existingByEmail = dao.findUserByEmail(admin.email)
                if (existingByEmail != null && existingByEmail.id != admin.id) {
                    dao.deleteUserById(existingByEmail.id)
                }
                dao.upsertUser(admin)
            }
            SuiteCloudSyncResult(
                success = true,
                message = if (remoteAdmins.isNotEmpty()) {
                    "Terhubung ke Cloud Supabase (portal login siap digunakan)."
                } else {
                    "Terhubung ke Cloud Supabase (belum ada akun Admin terdaftar)."
                },
                accountsCount = remoteAdmins.size
            )
        } catch (e: Exception) {
            Log.w(TAG, "Admin existence sync skipped (offline or error): ${e.message}")
            SuiteCloudSyncResult(
                success = false,
                message = "Tidak dapat menjangkau Cloud Supabase (mode offline aktif)."
            )
        }
    }

    /**
     * Scoped single-email lookup (`email=eq.<email>&limit=1`) used during login,
     * teacher registration duplicate check, and self-service password reset so a
     * teacher's device only ever syncs their own account record.
     */
    suspend fun syncAccountByEmail(dao: TeacherSuiteDao, email: String): SuiteCloudSyncResult {
        val remote = api ?: return SuiteCloudSyncResult(
            success = false,
            message = "Cloud Supabase belum terhubung (mode offline)."
        )
        val cleanEmail = email.trim().lowercase()
        if (!isSafeEmailFilter(cleanEmail)) {
            return SuiteCloudSyncResult(success = false, message = "Format email tidak valid.")
        }
        return try {
            val remoteResp = remote.getUsers(emailFilter = "eq.$cleanEmail", limit = 1)
            if (!remoteResp.isSuccessful) {
                return handleHttpFailure(remoteResp.code(), "dsaku_users")
            }
            val remoteUsers = remoteResp.body().orEmpty().map { it.toEntity() }
            for (cloudUser in remoteUsers) {
                val existingByEmail = dao.findUserByEmail(cloudUser.email)
                if (existingByEmail != null && existingByEmail.id != cloudUser.id) {
                    dao.deleteUserById(existingByEmail.id)
                }
                dao.upsertUser(cloudUser)
            }
            SuiteCloudSyncResult(
                success = true,
                message = if (remoteUsers.isNotEmpty()) "Akun ditemukan di Cloud." else "Akun belum terdaftar di Cloud.",
                accountsCount = remoteUsers.size
            )
        } catch (e: Exception) {
            Log.w(TAG, "Single-email account sync skipped (offline): ${e.message}")
            SuiteCloudSyncResult(
                success = false,
                message = "Tidak dapat menjangkau Cloud Supabase (mode offline aktif)."
            )
        }
    }

    /**
     * Lightweight account refresh for a single signed-in teacher (`id=eq.<userId>`),
     * enforcing real-time Admin suspension/rejection/deletion without downloading
     * hundreds of other teachers' accounts.
     */
    suspend fun syncSingleAccount(dao: TeacherSuiteDao, userId: String): SuiteCloudSyncResult {
        val remote = api ?: return SuiteCloudSyncResult(
            success = false,
            message = "Cloud Supabase belum terhubung (mode offline)."
        )
        if (!isSafeIdFilter(userId)) {
            return SuiteCloudSyncResult(success = false, message = "ID pengguna tidak valid.")
        }
        return try {
            val remoteResp = remote.getUsers(idFilter = "eq.$userId", limit = 1)
            if (!remoteResp.isSuccessful) {
                return handleHttpFailure(remoteResp.code(), "dsaku_users")
            }
            val remoteUsers = remoteResp.body().orEmpty().map { it.toEntity() }
            if (remoteUsers.isNotEmpty()) {
                val cloudUser = remoteUsers.first()
                val existingByEmail = dao.findUserByEmail(cloudUser.email)
                if (existingByEmail != null && existingByEmail.id != cloudUser.id) {
                    dao.deleteUserById(existingByEmail.id)
                }
                dao.upsertUser(cloudUser)
                val revokedMsg = when (cloudUser.statusCode) {
                    "SUSPENDED" -> "Sesi diakhiri: akun Anda dinonaktifkan sementara oleh Admin."
                    "REJECTED" -> "Sesi diakhiri: akun Anda ditolak oleh Admin."
                    "PENDING" -> "Sesi diakhiri: akun Anda menunggu persetujuan ulang Admin."
                    else -> null
                }
                return SuiteCloudSyncResult(
                    success = true,
                    message = revokedMsg ?: "Akun guru tersinkron dengan Cloud Supabase.",
                    accountsCount = 1,
                    accountRevokedMessage = revokedMsg
                )
            } else {
                // Verify whether cloud table actually has accounts (meaning this account was deleted by Admin)
                // versus a brand-new empty cloud table where offline account should be pushed.
                val anyUserResp = remote.getUsers(select = "id", limit = 1)
                val cloudHasOtherAccounts = anyUserResp.isSuccessful && !anyUserResp.body().isNullOrEmpty()
                if (cloudHasOtherAccounts) {
                    dao.deleteUserById(userId)
                    return SuiteCloudSyncResult(
                        success = true,
                        message = "Akun telah dihapus oleh Admin.",
                        accountsCount = 0,
                        accountRevokedMessage = "Sesi diakhiri: akun Anda telah dihapus oleh Admin."
                    )
                } else {
                    dao.findUserById(userId)?.let { localSelf ->
                        remote.upsertUsers(payload = listOf(SupabaseUserDto.fromEntity(localSelf)))
                    }
                }
            }
            SuiteCloudSyncResult(
                success = true,
                message = "Akun guru tersinkron dengan Cloud Supabase.",
                accountsCount = 1
            )
        } catch (e: Exception) {
            Log.w(TAG, "Single-account sync skipped (offline or error): ${e.message}")
            SuiteCloudSyncResult(
                success = false,
                message = "Tidak dapat menjangkau Cloud Supabase (mode offline aktif)."
            )
        }
    }

    /**
     * Per-teacher scoped bidirectional sync for Accounts + Classrooms + Students +
     * Schedules + Attendance + Journals + Formative & Summative Assessments/Entries.
     * Filters server-side by `owner_user_id` and parent IDs so 100+ teachers only sync
     * their own records instead of downloading the entire database.
     */
    suspend fun syncAllData(
        dao: TeacherSuiteDao,
        activeUserId: String? = null,
        isAdmin: Boolean = false
    ): SuiteCloudSyncResult {
        val remote = api ?: return SuiteCloudSyncResult(
            success = false,
            message = "Cloud Supabase belum terhubung (mode offline)."
        )
        val scopedUserId = activeUserId?.takeIf { it.isNotBlank() }
        val accountRes = if (isAdmin || scopedUserId == null) {
            syncAccounts(dao)
        } else {
            syncSingleAccount(dao, scopedUserId)
        }
        if (!accountRes.success || accountRes.accountRevokedMessage != null) {
            return accountRes
        }

        val ownerFilter = scopedUserId?.let { "eq.$it" }

        return try {
            var restored = 0

            // 1. Classrooms (scoped to active teacher)
            val localClassrooms = dao.getAllClassroomsOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
            localClassrooms.chunked(100).forEach { chunk ->
                remote.upsertClassrooms(payload = chunk.map { SupabaseClassroomDto.fromEntity(it) })
            }
            val cloudClassroomsResp = remote.getClassrooms(ownerFilter = ownerFilter)
            if (!cloudClassroomsResp.isSuccessful) {
                return handleHttpFailure(cloudClassroomsResp.code(), "dsaku_classrooms")
            }
            val localWaLinkById = localClassrooms.associate { it.id to it.waGroupLink }
            val cloudClassrooms = cloudClassroomsResp.body().orEmpty().map { dto ->
                val entity = dto.toEntity()
                val existingWaLink = localWaLinkById[entity.id].orEmpty()
                if (entity.waGroupLink.isBlank() && existingWaLink.isNotBlank()) {
                    entity.copy(waGroupLink = existingWaLink)
                } else {
                    entity
                }
            }
            if (cloudClassrooms.isNotEmpty()) {
                dao.upsertClassroomsBatch(cloudClassrooms)
                restored += cloudClassrooms.size
            }
            val scopedClassroomIds = (localClassrooms.map { it.id } + cloudClassrooms.map { it.id }).distinct()

            // 2. Students (scoped to active teacher's classrooms)
            val localStudents = dao.getAllStudentsOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.classroomId in scopedClassroomIds } else list }
            localStudents.chunked(100).forEach { chunk ->
                remote.upsertStudents(payload = chunk.map { SupabaseStudentDto.fromEntity(it) })
            }
            val cloudStudents = if (scopedUserId != null) {
                fetchChunkedByIds(scopedClassroomIds) { inFilter ->
                    remote.getStudents(classroomFilter = inFilter).takeIf { it.isSuccessful }?.body().orEmpty()
                }.map { it.toEntity() }
            } else {
                remote.getStudents().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            }
            if (cloudStudents.isNotEmpty()) {
                dao.upsertStudentsBatch(cloudStudents)
                restored += cloudStudents.size
            }

            // 3. Schedules (scoped to active teacher)
            val localSchedules = dao.getAllSchedulesOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
            localSchedules.chunked(100).forEach { chunk ->
                remote.upsertSchedules(payload = chunk.map { SupabaseScheduleDto.fromEntity(it) })
            }
            val cloudSchedules = remote.getSchedules(ownerFilter = ownerFilter)
                .takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudSchedules.isNotEmpty()) {
                dao.upsertSchedulesBatch(cloudSchedules)
                restored += cloudSchedules.size
            }

            // 4. Attendance (scoped to active teacher's classrooms)
            val localAttendance = dao.getAllAttendanceOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.classroomId in scopedClassroomIds } else list }
            localAttendance.chunked(200).forEach { chunk ->
                remote.upsertAttendance(payload = chunk.map { SupabaseAttendanceDto.fromEntity(it) })
            }
            val cloudAttendance = if (scopedUserId != null) {
                fetchChunkedByIds(scopedClassroomIds) { inFilter ->
                    remote.getAttendance(classroomFilter = inFilter).takeIf { it.isSuccessful }?.body().orEmpty()
                }.map { it.toEntity() }
            } else {
                remote.getAttendance().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            }
            if (cloudAttendance.isNotEmpty()) {
                dao.upsertAttendanceBatch(cloudAttendance)
                restored += cloudAttendance.size
            }

            // 5. Journals (scoped to active teacher)
            val localJournals = dao.getAllJournalsOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
            localJournals.chunked(100).forEach { chunk ->
                remote.upsertJournals(payload = chunk.map { SupabaseJournalDto.fromEntity(it) })
            }
            val localPhotoById = localJournals.associate { it.id to it.photoPath }
            val cloudJournals = remote.getJournals(ownerFilter = ownerFilter)
                .takeIf { it.isSuccessful }?.body().orEmpty()
                .map { dto ->
                    val entity = dto.toEntity()
                    val existingPhoto = localPhotoById[entity.id].orEmpty()
                    if (existingPhoto.isNotBlank()) entity.copy(photoPath = existingPhoto) else entity
                }
            if (cloudJournals.isNotEmpty()) {
                dao.upsertJournalsBatch(cloudJournals)
                restored += cloudJournals.size
            }

            // 6. Formative Assessments & Entries (scoped to active teacher)
            val localFormative = dao.getAllFormativeAssessmentsOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
            localFormative.chunked(100).forEach { chunk ->
                remote.upsertFormativeAssessments(payload = chunk.map { SupabaseFormativeAssessmentDto.fromEntity(it) })
            }
            val cloudFormative = remote.getFormativeAssessments(ownerFilter = ownerFilter)
                .takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudFormative.isNotEmpty()) {
                dao.upsertFormativeAssessmentsBatch(cloudFormative)
                restored += cloudFormative.size
            }
            val scopedFormativeIds = (localFormative.map { it.id } + cloudFormative.map { it.id }).distinct()

            val localFormativeEntries = dao.getAllFormativeEntriesOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.assessmentId in scopedFormativeIds } else list }
            localFormativeEntries.chunked(200).forEach { chunk ->
                remote.upsertFormativeEntries(payload = chunk.map { SupabaseFormativeEntryDto.fromEntity(it) })
            }
            val cloudFormativeEntries = if (scopedUserId != null) {
                fetchChunkedByIds(scopedFormativeIds) { inFilter ->
                    remote.getFormativeEntries(assessmentFilter = inFilter).takeIf { it.isSuccessful }?.body().orEmpty()
                }.map { it.toEntity() }
            } else {
                remote.getFormativeEntries().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            }
            if (cloudFormativeEntries.isNotEmpty()) {
                dao.upsertFormativeEntriesBatch(cloudFormativeEntries)
                restored += cloudFormativeEntries.size
            }

            // 7. Summative Assessments & Entries (scoped to active teacher)
            val localSummative = dao.getAllSummativeAssessmentsOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
            localSummative.chunked(100).forEach { chunk ->
                remote.upsertSummativeAssessments(payload = chunk.map { SupabaseSummativeAssessmentDto.fromEntity(it) })
            }
            val cloudSummative = remote.getSummativeAssessments(ownerFilter = ownerFilter)
                .takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            if (cloudSummative.isNotEmpty()) {
                dao.upsertSummativeAssessmentsBatch(cloudSummative)
                restored += cloudSummative.size
            }
            val scopedSummativeIds = (localSummative.map { it.id } + cloudSummative.map { it.id }).distinct()

            val localSummativeEntries = dao.getAllSummativeEntriesOnce()
                .let { list -> if (scopedUserId != null) list.filter { it.assessmentId in scopedSummativeIds } else list }
            localSummativeEntries.chunked(200).forEach { chunk ->
                remote.upsertSummativeEntries(payload = chunk.map { SupabaseSummativeEntryDto.fromEntity(it) })
            }
            val cloudSummativeEntries = if (scopedUserId != null) {
                fetchChunkedByIds(scopedSummativeIds) { inFilter ->
                    remote.getSummativeEntries(assessmentFilter = inFilter).takeIf { it.isSuccessful }?.body().orEmpty()
                }.map { it.toEntity() }
            } else {
                remote.getSummativeEntries().takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
            }
            if (cloudSummativeEntries.isNotEmpty()) {
                dao.upsertSummativeEntriesBatch(cloudSummativeEntries)
                restored += cloudSummativeEntries.size
            }

            // 8. School Announcements & Supervision (push only local authored announcements + pull latest 200)
            runCatching {
                val localAnnouncements = dao.getAllAnnouncementsOnce()
                    .let { list -> if (scopedUserId != null) list.filter { it.authorUserId == scopedUserId } else list }
                if (localAnnouncements.isNotEmpty()) {
                    localAnnouncements.chunked(50).forEach { chunk ->
                        remote.upsertAnnouncements(payload = chunk.map { SupabaseAnnouncementDto.fromEntity(it) })
                    }
                }
                val cloudAnnouncements = remote.getAnnouncements()
                    .takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
                if (cloudAnnouncements.isNotEmpty()) {
                    dao.upsertAnnouncementsBatch(cloudAnnouncements)
                    restored += cloudAnnouncements.size
                }
            }

            // 9. Student Development Notes (scoped to active teacher; backward-safe if table not yet created)
            runCatching {
                val localNotes = dao.getAllStudentNotesOnce()
                    .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
                localNotes.chunked(100).forEach { chunk ->
                    remote.upsertStudentNotes(payload = chunk.map { SupabaseStudentNoteDto.fromEntity(it) })
                }
                val cloudNotes = remote.getStudentNotes(ownerFilter = ownerFilter)
                    .takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
                if (cloudNotes.isNotEmpty()) {
                    dao.upsertStudentNotesBatch(cloudNotes)
                    restored += cloudNotes.size
                }
            }

            // 10. Academic Calendar & School Holidays (scoped to active teacher; backward-safe if table not yet created)
            runCatching {
                val localEvents = dao.getAllCalendarEventsOnce()
                    .let { list -> if (scopedUserId != null) list.filter { it.ownerUserId == scopedUserId } else list }
                localEvents.chunked(100).forEach { chunk ->
                    remote.upsertCalendarEvents(payload = chunk.map { SupabaseCalendarEventDto.fromEntity(it) })
                }
                val cloudEvents = remote.getCalendarEvents(ownerFilter = ownerFilter)
                    .takeIf { it.isSuccessful }?.body().orEmpty().map { it.toEntity() }
                if (cloudEvents.isNotEmpty()) {
                    dao.upsertCalendarEventsBatch(cloudEvents)
                    restored += cloudEvents.size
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

    private suspend inline fun <T> fetchChunkedByIds(
        ids: List<String>,
        chunkSize: Int = 40,
        crossinline fetcher: suspend (String) -> List<T>
    ): List<T> {
        if (ids.isEmpty()) return emptyList()
        val combined = mutableListOf<T>()
        for (chunk in ids.chunked(chunkSize)) {
            val safeIds = chunk.filter { it.isNotBlank() && ',' !in it && ')' !in it }
            if (safeIds.isEmpty()) continue
            val inFilter = "in.(${safeIds.joinToString(",")})"
            combined.addAll(fetcher(inFilter))
        }
        return combined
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
        runCatching { it.deleteStudentNotesByClassroom(classroomFilter = "eq.$classroomId") }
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
        runCatching { it.deleteStudentNotesByStudent(studentFilter = "eq.$studentId") }
        it.deleteStudent(idFilter = "eq.$studentId")
    }

    suspend fun pushStudentNote(entity: StudentNoteEntity) = safeCall("pushStudentNote") {
        it.upsertStudentNotes(payload = listOf(SupabaseStudentNoteDto.fromEntity(entity)))
    }

    suspend fun deleteStudentNote(noteId: String) = safeCall("deleteStudentNote") {
        it.deleteStudentNote(idFilter = "eq.$noteId")
    }

    suspend fun pushCalendarEvent(entity: AcademicCalendarEventEntity) = safeCall("pushCalendarEvent") {
        it.upsertCalendarEvents(payload = listOf(SupabaseCalendarEventDto.fromEntity(entity)))
    }

    suspend fun pushCalendarEventsBatch(entities: List<AcademicCalendarEventEntity>) = safeCall("pushCalendarEventsBatch") {
        if (entities.isNotEmpty()) {
            entities.chunked(100).forEach { chunk ->
                it.upsertCalendarEvents(payload = chunk.map { e -> SupabaseCalendarEventDto.fromEntity(e) })
            }
        }
    }

    suspend fun deleteCalendarEvent(eventId: String) = safeCall("deleteCalendarEvent") {
        it.deleteCalendarEvent(idFilter = "eq.$eventId")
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

    suspend fun deleteAttendance(recordId: String) = safeCall("deleteAttendance") {
        it.deleteAttendanceById(idFilter = "eq.$recordId")
    }

    suspend fun deleteAttendanceForDate(classroomId: String, dateIso: String) = safeCall("deleteAttendanceForDate") {
        it.deleteAttendanceByClassroomAndDate(
            classroomFilter = "eq.$classroomId",
            dateFilter = "eq.$dateIso"
        )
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

    private fun isSafeEmailFilter(email: String): Boolean =
        email.length in 5..120 &&
            email.contains('@') &&
            email.substringAfter('@').contains('.') &&
            email.all { it.isLetterOrDigit() || it in "@._+-" }

    private fun isSafeIdFilter(id: String): Boolean =
        id.isNotBlank() && id.length <= 80 && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    private companion object {
        const val TAG = "TeacherSuiteCloudSync"
    }
}
