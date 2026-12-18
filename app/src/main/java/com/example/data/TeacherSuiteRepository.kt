package com.example.data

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
import com.example.model.AccountStatus
import com.example.model.AttendanceRecord
import com.example.model.Classroom
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.JenjangPendidikan
import com.example.model.SchoolAnnouncement
import com.example.model.Student
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface AuthResult {
    data class Success(val user: UserAccount, val message: String) : AuthResult
    data class PendingApproval(val message: String) : AuthResult
    data class Error(val message: String) : AuthResult
}

class TeacherSuiteRepository(
    private val dao: TeacherSuiteDao,
    private val cloudSync: TeacherSuiteCloudSync = TeacherSuiteCloudSync()
) {

    val usersFlow: Flow<List<UserAccount>> = dao.observeAllUsers().map { list -> list.map { it.toDomain() } }
    val hasAdminFlow: Flow<Boolean> = dao.observeAdminCount().map { it > 0 }
    val classroomsFlow: Flow<List<Classroom>> = dao.observeClassrooms().map { list -> list.map { it.toDomain() } }
    val studentsFlow: Flow<List<Student>> = dao.observeStudents().map { list -> list.map { it.toDomain() } }
    val schedulesFlow: Flow<List<TeachingSchedule>> = dao.observeSchedules().map { list -> list.map { it.toDomain() } }
    val attendanceFlow: Flow<List<AttendanceRecord>> = dao.observeAttendanceRecords().map { list -> list.map { it.toDomain() } }
    val journalsFlow: Flow<List<TeachingJournal>> = dao.observeJournals().map { list -> list.map { it.toDomain() } }
    val formativeAssessmentsFlow: Flow<List<FormativeAssessment>> = dao.observeFormativeAssessments().map { list -> list.map { it.toDomain() } }
    val formativeEntriesFlow: Flow<List<FormativeEntry>> = dao.observeFormativeEntries().map { list -> list.map { it.toDomain() } }
    val summativeAssessmentsFlow: Flow<List<SummativeAssessment>> = dao.observeSummativeAssessments().map { list -> list.map { it.toDomain() } }
    val summativeEntriesFlow: Flow<List<SummativeEntry>> = dao.observeSummativeEntries().map { list -> list.map { it.toDomain() } }
    val announcementsFlow: Flow<List<SchoolAnnouncement>> = dao.observeAnnouncements().map { list -> list.map { it.toDomain() } }

    suspend fun syncAccountsFromCloud(): SuiteCloudSyncResult = withContext(Dispatchers.IO) {
        cloudSync.syncAccounts(dao)
    }

    suspend fun syncAllWithCloud(
        activeUserId: String? = null,
        isAdmin: Boolean = false
    ): SuiteCloudSyncResult = withContext(Dispatchers.IO) {
        cloudSync.syncAllData(dao = dao, activeUserId = activeUserId, isAdmin = isAdmin)
    }

    suspend fun findUserById(userId: String): UserAccount? = withContext(Dispatchers.IO) {
        dao.findUserById(userId)?.toDomain()
    }

    /**
     * One-time initial Admin setup using email & password (no hardcoded default password).
     * Checks Cloud Supabase first (when online) and automatically locks once an Admin account exists.
     */
    suspend fun setupInitialAdmin(
        fullName: String,
        email: String,
        password: String,
        schoolName: String
    ): AuthResult = withContext(Dispatchers.IO) {
        // Check cloud first so reinstalled devices never create a duplicate Admin
        cloudSync.syncAccounts(dao)
        if (dao.getAdminCount() > 0) {
            return@withContext AuthResult.Error(
                "Akun Admin sudah ada di database/cloud. Silakan masuk menggunakan email dan kata sandi Admin Anda."
            )
        }
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanSchool = schoolName.trim()
        if (cleanName.length < 3) {
            return@withContext AuthResult.Error("Nama lengkap Admin minimal 3 karakter.")
        }
        if (!isValidEmail(cleanEmail)) {
            return@withContext AuthResult.Error("Format email Admin tidak valid.")
        }
        if (cleanSchool.length < 3) {
            return@withContext AuthResult.Error("Nama sekolah wajib diisi (minimal 3 karakter).")
        }
        if (password.length < 8) {
            return@withContext AuthResult.Error("Kata sandi Admin minimal 8 karakter agar akun aman.")
        }
        if (dao.findUserByEmail(cleanEmail) != null) {
            return@withContext AuthResult.Error("Email tersebut sudah digunakan akun lain.")
        }

        val hash = PasswordHasher.hashPassword(password.toCharArray())
        val created = UserAccountEntity(
            id = UUID.randomUUID().toString(),
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            nip = "-",
            schoolName = cleanSchool,
            jenjangCode = JenjangPendidikan.SD.code,
            roleCode = UserRole.ADMIN.code,
            statusCode = AccountStatus.APPROVED.code,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertUser(created)
        cloudSync.pushUser(created)
        AuthResult.Success(created.toDomain(), "Akun Admin berhasil diaktifkan & dicadangkan ke Cloud!")
    }

    /**
     * Registers a new teacher via the single unified form (no SD/SMP separation).
     * Account starts as PENDING awaiting Admin approval and syncs to Supabase when online.
     */
    suspend fun registerTeacher(
        fullName: String,
        email: String,
        password: String,
        nip: String,
        schoolName: String
    ): AuthResult = withContext(Dispatchers.IO) {
        cloudSync.syncAccounts(dao)
        val cleanEmail = email.trim().lowercase()
        val cleanName = fullName.trim()
        val cleanSchool = schoolName.trim()
        if (cleanName.length < 3) return@withContext AuthResult.Error("Nama lengkap minimal 3 karakter.")
        if (!isValidEmail(cleanEmail)) return@withContext AuthResult.Error("Format email tidak valid.")
        if (password.length < 6) return@withContext AuthResult.Error("Kata sandi minimal 6 karakter.")
        if (cleanSchool.length < 3) return@withContext AuthResult.Error("Nama sekolah wajib diisi.")

        if (dao.findUserByEmail(cleanEmail) != null) {
            return@withContext AuthResult.Error("Email tersebut sudah terdaftar. Silakan masuk atau gunakan fitur Reset Akun.")
        }

        val hash = PasswordHasher.hashPassword(password.toCharArray())
        val entity = UserAccountEntity(
            id = UUID.randomUUID().toString(),
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            nip = nip.trim().ifBlank { "-" },
            schoolName = cleanSchool,
            jenjangCode = JenjangPendidikan.SD.code,
            roleCode = UserRole.GURU.code,
            statusCode = AccountStatus.PENDING.code,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertUser(entity)
        cloudSync.pushUser(entity)
        AuthResult.PendingApproval(
            "Pendaftaran berhasil! Akun Anda menunggu persetujuan Admin D'Saku Guru sebelum dapat masuk."
        )
    }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail) || password.isEmpty()) {
            return@withContext AuthResult.Error("Masukkan email dan kata sandi dengan benar.")
        }
        var entity = dao.findUserByEmail(cleanEmail)
        // If not found locally (e.g., fresh install / new phone) or password/status changed on another device, sync from cloud first
        if (entity == null || !PasswordHasher.verifyPassword(password.toCharArray(), entity.passwordHash) || entity.statusCode != AccountStatus.APPROVED.code) {
            cloudSync.syncAccounts(dao)
            entity = dao.findUserByEmail(cleanEmail)
        }
        if (entity == null) {
            return@withContext AuthResult.Error("Email atau kata sandi salah.")
        }

        val valid = PasswordHasher.verifyPassword(password.toCharArray(), entity.passwordHash)
        if (!valid) {
            return@withContext AuthResult.Error("Email atau kata sandi salah.")
        }

        val user = entity.toDomain()
        when (user.status) {
            AccountStatus.APPROVED -> AuthResult.Success(user, "Selamat datang, ${user.fullName}!")
            AccountStatus.PENDING -> AuthResult.PendingApproval(
                "Akun Anda masih menunggu persetujuan Admin. Silakan hubungi Admin untuk aktivasi."
            )
            AccountStatus.REJECTED -> AuthResult.Error("Pendaftaran akun Anda ditolak oleh Admin.")
            AccountStatus.SUSPENDED -> AuthResult.Error("Akun Anda sedang dinonaktifkan oleh Admin.")
        }
    }

    // --- Account Reset (Self-service & Logged-in & Admin) ---

    suspend fun resetTeacherPasswordSelf(
        email: String,
        schoolOrNip: String,
        newPassword: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val verification = schoolOrNip.trim()
        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Masukkan format email yang valid."))
        }
        if (verification.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("Masukkan Nama Sekolah atau NIP untuk verifikasi."))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi baru minimal 6 karakter."))
        }

        val entity = dao.findUserByEmail(cleanEmail)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Data verifikasi tidak cocok. Periksa kembali email serta nama sekolah atau NIP.")
            )
        if (entity.roleCode == UserRole.ADMIN.code) {
            return@withContext Result.failure(
                IllegalArgumentException("Data verifikasi tidak cocok. Periksa kembali email serta nama sekolah atau NIP.")
            )
        }

        val schoolMatches = entity.schoolName.equals(verification, ignoreCase = true) ||
            (verification.length >= 4 && entity.schoolName.contains(verification, ignoreCase = true))
        val nipMatches = entity.nip.isNotBlank() && entity.nip != "-" &&
            entity.nip.equals(verification, ignoreCase = true)

        if (!schoolMatches && !nipMatches) {
            return@withContext Result.failure(
                IllegalArgumentException("Data verifikasi tidak cocok. Periksa kembali email serta nama sekolah atau NIP.")
            )
        }

        val newHash = PasswordHasher.hashPassword(newPassword.toCharArray())
        dao.updateUserPasswordHash(entity.id, newHash)
        cloudSync.pushUser(entity.copy(passwordHash = newHash))
        Result.success("Reset akun berhasil! Silakan masuk menggunakan kata sandi baru Anda.")
    }

    suspend fun changeOwnPassword(
        userId: String,
        currentPassword: String,
        newPassword: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (currentPassword.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi saat ini wajib diisi."))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi baru minimal 6 karakter."))
        }
        val entity = dao.findUserById(userId)
            ?: return@withContext Result.failure(IllegalArgumentException("Akun tidak ditemukan."))
        if (entity.roleCode == UserRole.ADMIN.code && newPassword.length < 8) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi Admin minimal 8 karakter."))
        }
        if (!PasswordHasher.verifyPassword(currentPassword.toCharArray(), entity.passwordHash)) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi saat ini tidak sesuai."))
        }
        val newHash = PasswordHasher.hashPassword(newPassword.toCharArray())
        dao.updateUserPasswordHash(entity.id, newHash)
        cloudSync.pushUser(entity.copy(passwordHash = newHash))
        Result.success("Kata sandi akun berhasil diperbarui.")
    }

    suspend fun adminResetUserAccount(
        actor: UserAccount,
        targetUserId: String,
        newPassword: String?,
        restoreApproved: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
            return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
        }
        if (actor.id == targetUserId) {
            return@withContext Result.failure(IllegalArgumentException("Gunakan menu Ubah Sandi di Profil untuk mengubah sandi Anda sendiri."))
        }
        val target = dao.findUserById(targetUserId)
            ?: return@withContext Result.failure(IllegalArgumentException("Akun pengguna tidak ditemukan."))
        if (target.roleCode == UserRole.ADMIN.code) {
            return@withContext Result.failure(IllegalArgumentException("Akun Admin lain tidak dapat direset dari menu ini."))
        }

        val cleanPassword = newPassword?.trim().orEmpty()
        if (cleanPassword.isEmpty() && !restoreApproved) {
            return@withContext Result.failure(IllegalArgumentException("Isi kata sandi baru atau aktifkan reset status akun."))
        }
        if (cleanPassword.isNotEmpty() && cleanPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi baru minimal 6 karakter."))
        }

        var updated = target
        if (cleanPassword.isNotEmpty()) {
            val newHash = PasswordHasher.hashPassword(cleanPassword.toCharArray())
            dao.updateUserPasswordHash(targetUserId, newHash)
            updated = updated.copy(passwordHash = newHash)
        }
        if (restoreApproved) {
            dao.updateUserStatus(targetUserId, AccountStatus.APPROVED.code)
            updated = updated.copy(statusCode = AccountStatus.APPROVED.code)
        }
        cloudSync.pushUser(updated)

        val summary = when {
            cleanPassword.isNotEmpty() && restoreApproved ->
                "Kata sandi ${target.fullName} direset & status diaktifkan."
            cleanPassword.isNotEmpty() ->
                "Kata sandi ${target.fullName} berhasil direset."
            else ->
                "Status akun ${target.fullName} direset menjadi Disetujui."
        }
        Result.success(summary)
    }

    suspend fun adminResetAllTeacherAccounts(actor: UserAccount): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
            }
            dao.deleteAllNonAdminUsers()
            cloudSync.deleteNonAdminUsers()
            Result.success("Semua akun guru berhasil direset. Akun Admin tetap aman.")
        }

    // --- Admin User Management (Role-checked) ---
    suspend fun updateUserStatus(actor: UserAccount, targetUserId: String, newStatus: AccountStatus): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
            }
            if (actor.id == targetUserId && newStatus != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalArgumentException("Admin tidak dapat menonaktifkan akun sendiri."))
            }
            dao.updateUserStatus(targetUserId, newStatus.code)
            dao.findUserById(targetUserId)?.let { cloudSync.pushUser(it) }
            Result.success("Status pengguna diubah menjadi ${newStatus.label}.")
        }

    suspend fun updateUserRole(actor: UserAccount, targetUserId: String, newRole: UserRole): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
            }
            if (actor.id == targetUserId && newRole != UserRole.ADMIN) {
                return@withContext Result.failure(IllegalArgumentException("Admin tidak dapat menurunkan peran diri sendiri."))
            }
            dao.updateUserRole(targetUserId, newRole.code)
            dao.findUserById(targetUserId)?.let { cloudSync.pushUser(it) }
            Result.success("Peran pengguna diperbarui menjadi ${newRole.label}.")
        }

    suspend fun deleteUser(actor: UserAccount, targetUserId: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
            }
            if (actor.id == targetUserId) {
                return@withContext Result.failure(IllegalArgumentException("Tidak dapat menghapus akun yang sedang aktif."))
            }
            dao.deleteUserById(targetUserId)
            cloudSync.deleteUser(targetUserId)
            Result.success("Akun pengguna dihapus.")
        }

    // --- Classrooms & Students ---
    suspend fun saveClassroom(classroom: Classroom) = withContext(Dispatchers.IO) {
        val entity = ClassroomEntity.fromDomain(classroom)
        dao.upsertClassroom(entity)
        cloudSync.pushClassroom(entity)
    }

    suspend fun deleteClassroom(classroomId: String) = withContext(Dispatchers.IO) {
        dao.deleteAttendanceByClassroom(classroomId)
        dao.deleteStudentsByClassroom(classroomId)
        dao.deleteClassroomById(classroomId)
        cloudSync.deleteClassroomCascade(classroomId)
    }

    suspend fun saveStudent(student: Student) = withContext(Dispatchers.IO) {
        val entity = StudentEntity.fromDomain(student)
        dao.upsertStudent(entity)
        cloudSync.pushStudent(entity)
    }

    suspend fun saveStudentsBatch(students: List<Student>) = withContext(Dispatchers.IO) {
        if (students.isEmpty()) return@withContext
        val entities = students.map { StudentEntity.fromDomain(it) }
        dao.upsertStudentsBatch(entities)
        cloudSync.pushStudentsBatch(entities)
    }

    suspend fun deleteStudent(studentId: String) = withContext(Dispatchers.IO) {
        dao.deleteStudentById(studentId)
        cloudSync.deleteStudent(studentId)
    }

    // --- Schedules ---
    suspend fun saveSchedule(schedule: TeachingSchedule) = withContext(Dispatchers.IO) {
        val entity = TeachingScheduleEntity.fromDomain(schedule)
        dao.upsertSchedule(entity)
        cloudSync.pushSchedule(entity)
    }

    suspend fun deleteSchedule(scheduleId: String) = withContext(Dispatchers.IO) {
        dao.deleteScheduleById(scheduleId)
        cloudSync.deleteSchedule(scheduleId)
    }

    // --- Attendance ---
    suspend fun saveAttendance(record: AttendanceRecord) = withContext(Dispatchers.IO) {
        val entity = AttendanceRecordEntity.fromDomain(record)
        dao.upsertAttendance(entity)
        cloudSync.pushAttendance(entity)
    }

    suspend fun saveAttendanceBatch(records: List<AttendanceRecord>) = withContext(Dispatchers.IO) {
        val entities = records.map { AttendanceRecordEntity.fromDomain(it) }
        dao.upsertAttendanceBatch(entities)
        cloudSync.pushAttendanceBatch(entities)
    }

    // --- Journals ---
    suspend fun saveJournal(journal: TeachingJournal) = withContext(Dispatchers.IO) {
        val entity = TeachingJournalEntity.fromDomain(journal)
        dao.upsertJournal(entity)
        cloudSync.pushJournal(entity)
    }

    suspend fun deleteJournal(journalId: String) = withContext(Dispatchers.IO) {
        dao.deleteJournalById(journalId)
        cloudSync.deleteJournal(journalId)
    }

    // --- Formative Assessments ---
    suspend fun saveFormativeAssessment(assessment: FormativeAssessment) = withContext(Dispatchers.IO) {
        val entity = FormativeAssessmentEntity.fromDomain(assessment)
        dao.upsertFormativeAssessment(entity)
        cloudSync.pushFormativeAssessment(entity)
    }

    suspend fun deleteFormativeAssessment(id: String) = withContext(Dispatchers.IO) {
        dao.deleteFormativeEntriesByAssessment(id)
        dao.deleteFormativeAssessmentById(id)
        cloudSync.deleteFormativeAssessment(id)
    }

    suspend fun saveFormativeEntry(entry: FormativeEntry) = withContext(Dispatchers.IO) {
        val entity = FormativeEntryEntity.fromDomain(entry)
        dao.upsertFormativeEntry(entity)
        cloudSync.pushFormativeEntry(entity)
    }

    // --- Summative Assessments ---
    suspend fun saveSummativeAssessment(assessment: SummativeAssessment) = withContext(Dispatchers.IO) {
        val entity = SummativeAssessmentEntity.fromDomain(assessment)
        dao.upsertSummativeAssessment(entity)
        cloudSync.pushSummativeAssessment(entity)
    }

    suspend fun deleteSummativeAssessment(id: String) = withContext(Dispatchers.IO) {
        dao.deleteSummativeEntriesByAssessment(id)
        dao.deleteSummativeAssessmentById(id)
        cloudSync.deleteSummativeAssessment(id)
    }

    suspend fun saveSummativeEntry(entry: SummativeEntry) = withContext(Dispatchers.IO) {
        val entity = SummativeEntryEntity.fromDomain(entry)
        dao.upsertSummativeEntry(entity)
        cloudSync.pushSummativeEntry(entity)
    }

    // --- School Announcements & Admin Messages ---
    suspend fun saveAnnouncement(actor: UserAccount, announcement: SchoolAnnouncement): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang dapat mengirim pesan ke guru."))
            }
            val entity = SchoolAnnouncementEntity.fromDomain(announcement)
            dao.upsertAnnouncement(entity)
            cloudSync.pushAnnouncement(entity)
            val feedback = if (announcement.isDirectMessage) {
                "Pesan pribadi berhasil dikirim ke ${announcement.recipientDisplayName ?: "guru"}."
            } else {
                "Pesan & notifikasi berhasil dikirim ke guru."
            }
            Result.success(feedback)
        }

    suspend fun deleteAnnouncement(actor: UserAccount, id: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang dapat menghapus pesan."))
            }
            dao.deleteAnnouncementById(id)
            cloudSync.deleteAnnouncement(id)
            Result.success("Pesan dihapus.")
        }

    private fun isValidEmail(email: String): Boolean {
        return email.length in 5..120 && email.contains('@') && email.substringAfter('@').contains('.')
    }
}
