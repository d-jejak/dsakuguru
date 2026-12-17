package com.example.data

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ClassroomEntity
import com.example.data.local.FormativeAssessmentEntity
import com.example.data.local.FormativeEntryEntity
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
import com.example.model.Student
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.util.GoogleAdminAuthHelper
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

class TeacherSuiteRepository(private val dao: TeacherSuiteDao) {

    val usersFlow: Flow<List<UserAccount>> = dao.observeAllUsers().map { list -> list.map { it.toDomain() } }
    val classroomsFlow: Flow<List<Classroom>> = dao.observeClassrooms().map { list -> list.map { it.toDomain() } }
    val studentsFlow: Flow<List<Student>> = dao.observeStudents().map { list -> list.map { it.toDomain() } }
    val schedulesFlow: Flow<List<TeachingSchedule>> = dao.observeSchedules().map { list -> list.map { it.toDomain() } }
    val attendanceFlow: Flow<List<AttendanceRecord>> = dao.observeAttendanceRecords().map { list -> list.map { it.toDomain() } }
    val journalsFlow: Flow<List<TeachingJournal>> = dao.observeJournals().map { list -> list.map { it.toDomain() } }
    val formativeAssessmentsFlow: Flow<List<FormativeAssessment>> = dao.observeFormativeAssessments().map { list -> list.map { it.toDomain() } }
    val formativeEntriesFlow: Flow<List<FormativeEntry>> = dao.observeFormativeEntries().map { list -> list.map { it.toDomain() } }
    val summativeAssessmentsFlow: Flow<List<SummativeAssessment>> = dao.observeSummativeAssessments().map { list -> list.map { it.toDomain() } }
    val summativeEntriesFlow: Flow<List<SummativeEntry>> = dao.observeSummativeEntries().map { list -> list.map { it.toDomain() } }

    suspend fun findUserById(userId: String): UserAccount? = withContext(Dispatchers.IO) {
        dao.findUserById(userId)?.toDomain()
    }

    /**
     * Completes Admin login strictly for the authorized Google account.
     */
    suspend fun signInAuthorizedGoogleAdmin(
        email: String,
        displayName: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!GoogleAdminAuthHelper.isAuthorizedAdminEmail(cleanEmail)) {
            return@withContext AuthResult.Error(
                "Akses Admin ditolak. Login Admin hanya diizinkan untuk akun Google ${GoogleAdminAuthHelper.AUTHORIZED_ADMIN_EMAIL}."
            )
        }

        val cleanName = displayName.trim().ifBlank { "Admin D'Saku Guru" }
        val existing = dao.findUserByEmail(cleanEmail)
        val adminEntity = if (existing != null) {
            val updated = existing.copy(
                fullName = cleanName,
                roleCode = UserRole.ADMIN.code,
                statusCode = AccountStatus.APPROVED.code
            )
            dao.upsertUser(updated)
            updated
        } else {
            val sentinelHash = PasswordHasher.hashPassword(
                ("google-admin-" + UUID.randomUUID().toString() + UUID.randomUUID().toString()).toCharArray()
            )
            val created = UserAccountEntity(
                id = UUID.randomUUID().toString(),
                fullName = cleanName,
                email = cleanEmail,
                passwordHash = sentinelHash,
                nip = "-",
                schoolName = "Admin D'Saku Guru",
                jenjangCode = JenjangPendidikan.SD.code,
                roleCode = UserRole.ADMIN.code,
                statusCode = AccountStatus.APPROVED.code,
                createdAt = System.currentTimeMillis()
            )
            dao.upsertUser(created)
            created
        }

        AuthResult.Success(adminEntity.toDomain(), "Selamat datang, Admin ${adminEntity.fullName}!")
    }

    /**
     * Registers a new teacher via the single unified form (no SD/SMP separation).
     * Account starts as PENDING awaiting Admin approval.
     */
    suspend fun registerTeacher(
        fullName: String,
        email: String,
        password: String,
        nip: String,
        schoolName: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = fullName.trim()
        val cleanSchool = schoolName.trim()
        if (cleanName.length < 3) return@withContext AuthResult.Error("Nama lengkap minimal 3 karakter.")
        if (!isValidEmail(cleanEmail)) return@withContext AuthResult.Error("Format email tidak valid.")
        if (GoogleAdminAuthHelper.isAuthorizedAdminEmail(cleanEmail)) {
            return@withContext AuthResult.Error("Email ini khusus untuk Login Admin dengan Google.")
        }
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
        AuthResult.PendingApproval(
            "Pendaftaran berhasil! Akun Anda menunggu persetujuan Admin D'Saku Guru sebelum dapat masuk."
        )
    }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail) || password.isEmpty()) {
            return@withContext AuthResult.Error("Masukkan email dan kata sandi dengan benar.")
        }
        if (GoogleAdminAuthHelper.isAuthorizedAdminEmail(cleanEmail)) {
            return@withContext AuthResult.Error(
                "Akun Admin masuk khusus menggunakan tombol Masuk Admin dengan Google."
            )
        }
        val entity = dao.findUserByEmail(cleanEmail)
            ?: return@withContext AuthResult.Error("Email atau kata sandi salah.")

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
        if (GoogleAdminAuthHelper.isAuthorizedAdminEmail(cleanEmail)) {
            return@withContext Result.failure(
                IllegalAccessException("Akun Admin masuk melalui Google Sign-In dan tidak menggunakan sandi lokal.")
            )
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
        if (GoogleAdminAuthHelper.isAuthorizedAdminEmail(entity.email)) {
            return@withContext Result.failure(
                IllegalAccessException("Akun Admin dikelola melalui Google Sign-In.")
            )
        }
        if (!PasswordHasher.verifyPassword(currentPassword.toCharArray(), entity.passwordHash)) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi saat ini tidak sesuai."))
        }
        val newHash = PasswordHasher.hashPassword(newPassword.toCharArray())
        dao.updateUserPasswordHash(entity.id, newHash)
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
            return@withContext Result.failure(IllegalArgumentException("Tidak dapat mereset akun Admin Google dari menu ini."))
        }
        val target = dao.findUserById(targetUserId)
            ?: return@withContext Result.failure(IllegalArgumentException("Akun pengguna tidak ditemukan."))
        if (GoogleAdminAuthHelper.isAuthorizedAdminEmail(target.email)) {
            return@withContext Result.failure(IllegalArgumentException("Akun Admin Google tidak dapat direset di sini."))
        }

        val cleanPassword = newPassword?.trim().orEmpty()
        if (cleanPassword.isEmpty() && !restoreApproved) {
            return@withContext Result.failure(IllegalArgumentException("Isi kata sandi baru atau aktifkan reset status akun."))
        }
        if (cleanPassword.isNotEmpty() && cleanPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Kata sandi baru minimal 6 karakter."))
        }

        if (cleanPassword.isNotEmpty()) {
            val newHash = PasswordHasher.hashPassword(cleanPassword.toCharArray())
            dao.updateUserPasswordHash(targetUserId, newHash)
        }
        if (restoreApproved) {
            dao.updateUserStatus(targetUserId, AccountStatus.APPROVED.code)
        }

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
            Result.success("Semua akun guru berhasil direset. Akun Admin Google tetap aman.")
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
            Result.success("Akun pengguna dihapus.")
        }

    // --- Classrooms & Students ---
    suspend fun saveClassroom(classroom: Classroom) = withContext(Dispatchers.IO) {
        dao.upsertClassroom(ClassroomEntity.fromDomain(classroom))
    }

    suspend fun deleteClassroom(classroomId: String) = withContext(Dispatchers.IO) {
        dao.deleteAttendanceByClassroom(classroomId)
        dao.deleteStudentsByClassroom(classroomId)
        dao.deleteClassroomById(classroomId)
    }

    suspend fun saveStudent(student: Student) = withContext(Dispatchers.IO) {
        dao.upsertStudent(StudentEntity.fromDomain(student))
    }

    suspend fun deleteStudent(studentId: String) = withContext(Dispatchers.IO) {
        dao.deleteStudentById(studentId)
    }

    // --- Schedules ---
    suspend fun saveSchedule(schedule: TeachingSchedule) = withContext(Dispatchers.IO) {
        dao.upsertSchedule(TeachingScheduleEntity.fromDomain(schedule))
    }

    suspend fun deleteSchedule(scheduleId: String) = withContext(Dispatchers.IO) {
        dao.deleteScheduleById(scheduleId)
    }

    // --- Attendance ---
    suspend fun saveAttendance(record: AttendanceRecord) = withContext(Dispatchers.IO) {
        dao.upsertAttendance(AttendanceRecordEntity.fromDomain(record))
    }

    suspend fun saveAttendanceBatch(records: List<AttendanceRecord>) = withContext(Dispatchers.IO) {
        dao.upsertAttendanceBatch(records.map { AttendanceRecordEntity.fromDomain(it) })
    }

    // --- Journals ---
    suspend fun saveJournal(journal: TeachingJournal) = withContext(Dispatchers.IO) {
        dao.upsertJournal(TeachingJournalEntity.fromDomain(journal))
    }

    suspend fun deleteJournal(journalId: String) = withContext(Dispatchers.IO) {
        dao.deleteJournalById(journalId)
    }

    // --- Formative Assessments ---
    suspend fun saveFormativeAssessment(assessment: FormativeAssessment) = withContext(Dispatchers.IO) {
        dao.upsertFormativeAssessment(FormativeAssessmentEntity.fromDomain(assessment))
    }

    suspend fun deleteFormativeAssessment(id: String) = withContext(Dispatchers.IO) {
        dao.deleteFormativeEntriesByAssessment(id)
        dao.deleteFormativeAssessmentById(id)
    }

    suspend fun saveFormativeEntry(entry: FormativeEntry) = withContext(Dispatchers.IO) {
        dao.upsertFormativeEntry(FormativeEntryEntity.fromDomain(entry))
    }

    // --- Summative Assessments ---
    suspend fun saveSummativeAssessment(assessment: SummativeAssessment) = withContext(Dispatchers.IO) {
        dao.upsertSummativeAssessment(SummativeAssessmentEntity.fromDomain(assessment))
    }

    suspend fun deleteSummativeAssessment(id: String) = withContext(Dispatchers.IO) {
        dao.deleteSummativeEntriesByAssessment(id)
        dao.deleteSummativeAssessmentById(id)
    }

    suspend fun saveSummativeEntry(entry: SummativeEntry) = withContext(Dispatchers.IO) {
        dao.upsertSummativeEntry(SummativeEntryEntity.fromDomain(entry))
    }

    private fun isValidEmail(email: String): Boolean {
        return email.length in 5..120 && email.contains('@') && email.substringAfter('@').contains('.')
    }
}
