package com.example.data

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
import com.example.model.AcademicCalendarEvent
import com.example.ai.DailyAiQuotaPolicy
import com.example.ai.TeacherDailyQuotaManager
import com.example.model.AccountStatus
import com.example.model.AdminActivitySnapshot
import com.example.model.AttendanceRecord
import com.example.model.Classroom
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.JenjangPendidikan
import com.example.model.NpsnHelper
import com.example.model.RegistrationRoleType
import com.example.model.SchoolAnnouncement
import com.example.model.Student
import com.example.model.StudentDevelopmentNote
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserActivityItem
import com.example.model.UserActivityType
import com.example.model.UserRole
import com.example.model.WhatsAppHelper
import android.content.Context
import com.example.util.LoginSecurityGuard
import com.example.util.PasswordHasher
import com.example.util.SchoolNpsnRepository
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
    private val appContext: Context? = null,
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
    val studentNotesFlow: Flow<List<StudentDevelopmentNote>> = dao.observeStudentNotes().map { list -> list.map { it.toDomain() } }
    val calendarEventsFlow: Flow<List<AcademicCalendarEvent>> = dao.observeCalendarEvents().map { list -> list.map { it.toDomain() } }

    suspend fun syncAccountsFromCloud(): SuiteCloudSyncResult = withContext(Dispatchers.IO) {
        cloudSync.syncAdminExistenceOnly(dao)
    }

    suspend fun syncAllAccountsForAdmin(): SuiteCloudSyncResult = withContext(Dispatchers.IO) {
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
        // Check cloud Admin presence only (privacy-preserving; never pulls other teachers)
        cloudSync.syncAdminExistenceOnly(dao)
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
        cloudSync.syncAccountByEmail(dao, cleanEmail)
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
     * Registers a new account with explicit Peran (Guru Kelas / Guru Mapel / Guru BK / Kepala Sekolah),
     * Jenjang (SD / SMP), role-matched Mata Pelajaran, NPSN (8 digits), and Nomor WA.
     * Account starts as PENDING awaiting Admin approval and syncs to Supabase when online.
     */
    suspend fun registerTeacher(
        fullName: String,
        email: String,
        password: String,
        nip: String,
        schoolName: String,
        npsn: String = "",
        requestedRoleType: RegistrationRoleType = RegistrationRoleType.GURU_KELAS,
        jenjang: JenjangPendidikan = JenjangPendidikan.SD,
        selectedSubjects: List<String> = emptyList(),
        whatsappNumber: String = ""
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = fullName.trim()
        val cleanSchool = schoolName.trim()
        val cleanNpsn = NpsnHelper.normalize(npsn)
        val cleanWa = WhatsAppHelper.normalize(whatsappNumber)
        // Security invariant: self-registration can NEVER grant ADMIN role
        val safeRole = if (requestedRoleType.userRole == UserRole.ADMIN) UserRole.GURU else requestedRoleType.userRole
        val sanitizedSubjects = RegistrationRoleType.sanitizeSelectedSubjects(
            roleType = requestedRoleType,
            jenjang = jenjang,
            selected = selectedSubjects
        )

        if (cleanName.length < 3) return@withContext AuthResult.Error("Nama lengkap minimal 3 karakter.")
        if (!isValidEmail(cleanEmail)) return@withContext AuthResult.Error("Format email tidak valid.")
        if (password.length < 6) return@withContext AuthResult.Error("Kata sandi minimal 6 karakter.")
        if (cleanSchool.length < 3) return@withContext AuthResult.Error("Nama sekolah wajib diisi.")
        if (!NpsnHelper.isValid(cleanNpsn)) return@withContext AuthResult.Error("NPSN sekolah wajib diisi tepat 8 digit angka.")
        if (!WhatsAppHelper.isValid(cleanWa)) return@withContext AuthResult.Error("Nomor WA aktif wajib diisi dengan benar (contoh: 081234567890).")
        if (requestedRoleType == RegistrationRoleType.GURU_MAPEL && sanitizedSubjects.isEmpty()) {
            val hint = if (jenjang == JenjangPendidikan.SD) "Pendidikan Agama atau PJOK" else "minimal 1 mata pelajaran ${jenjang.code}"
            return@withContext AuthResult.Error("Pilih $hint yang Anda ampu.")
        }

        // Scoped single-email lookup (never downloads other teachers' accounts)
        cloudSync.syncAccountByEmail(dao, cleanEmail)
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
            jenjangCode = jenjang.code,
            roleCode = safeRole.code,
            statusCode = AccountStatus.PENDING.code,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertUser(entity)
        cloudSync.pushUser(entity)
        appContext?.let { ctx ->
            val domainUser = entity.toDomain()
            SchoolNpsnRepository.pushUserNpsnRecord(
                context = ctx,
                user = domainUser,
                profile = TeacherProfile(
                    namaGuru = cleanName,
                    nipGuru = entity.nip,
                    namaSekolah = cleanSchool,
                    defaultJenjang = jenjang,
                    isGuruKelasSd = requestedRoleType == RegistrationRoleType.GURU_KELAS && jenjang == JenjangPendidikan.SD,
                    mataPelajaranDiampu = sanitizedSubjects,
                    npsn = cleanNpsn,
                    teacherRoleType = requestedRoleType.code,
                    whatsappNumber = cleanWa
                )
            )
            TeacherDailyQuotaManager.ensureNewUserDefaultDailyLimit(
                context = ctx,
                userId = entity.id,
                initialLimit = DailyAiQuotaPolicy.DEFAULT_DAILY_LIMIT
            )
        }
        AuthResult.PendingApproval(
            "Pendaftaran sebagai ${requestedRoleType.label} • ${jenjang.code} (NPSN $cleanNpsn) berhasil! Akun menunggu verifikasi & persetujuan Admin sebelum dapat masuk."
        )
    }

    suspend fun pullCloudNpsnForUser(userId: String): String =
        appContext?.let { SchoolNpsnRepository.pullUserNpsn(it, userId) }.orEmpty()

    suspend fun pullCloudProfileMetaForUser(userId: String): SchoolNpsnRepository.CloudUserProfileMeta? =
        appContext?.let { SchoolNpsnRepository.pullUserProfileMeta(it, userId) }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail) || password.isEmpty()) {
            return@withContext AuthResult.Error("Masukkan email dan kata sandi dengan benar.")
        }

        // Brute-force temporary lockout check
        val ctx = appContext
        if (ctx != null) {
            val lockRemainingMs = LoginSecurityGuard.getRemainingLockMillis(
                ctx,
                LoginSecurityGuard.Scope.LOGIN,
                cleanEmail
            )
            if (lockRemainingMs > 0L) {
                return@withContext AuthResult.Error(
                    LoginSecurityGuard.formatLockMessage(LoginSecurityGuard.Scope.LOGIN, lockRemainingMs)
                )
            }
        }

        // Always fetch latest single-account state from cloud when online so fresh phones,
        // password resets, or Admin suspensions take effect immediately without pulling other users
        cloudSync.syncAccountByEmail(dao, cleanEmail)
        val entity = dao.findUserByEmail(cleanEmail)
        val valid = entity != null && PasswordHasher.verifyPassword(password.toCharArray(), entity.passwordHash)

        if (!valid || entity == null) {
            if (ctx != null) {
                val feedback = LoginSecurityGuard.recordFailure(
                    ctx,
                    LoginSecurityGuard.Scope.LOGIN,
                    cleanEmail
                )
                if (feedback.lockedNow) {
                    return@withContext AuthResult.Error(
                        LoginSecurityGuard.formatLockMessage(LoginSecurityGuard.Scope.LOGIN, feedback.lockRemainingMs)
                    )
                }
                if (feedback.remainingAttempts in 1..2) {
                    return@withContext AuthResult.Error(
                        "Email atau kata sandi salah. Sisa ${feedback.remainingAttempts} percobaan sebelum akun dikunci sementara."
                    )
                }
            }
            return@withContext AuthResult.Error("Email atau kata sandi salah.")
        }

        if (ctx != null) {
            LoginSecurityGuard.clearFailures(ctx, LoginSecurityGuard.Scope.LOGIN, cleanEmail)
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

        val ctx = appContext
        if (ctx != null) {
            val lockRemainingMs = LoginSecurityGuard.getRemainingLockMillis(
                ctx,
                LoginSecurityGuard.Scope.PASSWORD_RESET,
                cleanEmail
            )
            if (lockRemainingMs > 0L) {
                return@withContext Result.failure(
                    IllegalStateException(
                        LoginSecurityGuard.formatLockMessage(LoginSecurityGuard.Scope.PASSWORD_RESET, lockRemainingMs)
                    )
                )
            }
        }

        cloudSync.syncAccountByEmail(dao, cleanEmail)
        val entity = dao.findUserByEmail(cleanEmail)
        val isTeacherMatch = entity != null && entity.roleCode != UserRole.ADMIN.code && run {
            val schoolMatches = entity.schoolName.equals(verification, ignoreCase = true) ||
                (verification.length >= 4 && entity.schoolName.contains(verification, ignoreCase = true))
            val nipMatches = entity.nip.isNotBlank() && entity.nip != "-" &&
                entity.nip.equals(verification, ignoreCase = true)
            schoolMatches || nipMatches
        }

        if (!isTeacherMatch || entity == null) {
            if (ctx != null) {
                val feedback = LoginSecurityGuard.recordFailure(
                    ctx,
                    LoginSecurityGuard.Scope.PASSWORD_RESET,
                    cleanEmail
                )
                if (feedback.lockedNow) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            LoginSecurityGuard.formatLockMessage(LoginSecurityGuard.Scope.PASSWORD_RESET, feedback.lockRemainingMs)
                        )
                    )
                }
            }
            return@withContext Result.failure(
                IllegalArgumentException("Data verifikasi tidak cocok. Periksa kembali email serta nama sekolah atau NIP.")
            )
        }

        if (ctx != null) {
            LoginSecurityGuard.clearFailures(ctx, LoginSecurityGuard.Scope.PASSWORD_RESET, cleanEmail)
            LoginSecurityGuard.clearFailures(ctx, LoginSecurityGuard.Scope.LOGIN, cleanEmail)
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

    /**
     * Updates the signed-in user's own identity (name, NIP, school, jenjang) in Room & Supabase
     * without modifying password hash, role, or account status.
     */
    suspend fun updateCurrentUserIdentity(
        userId: String,
        fullName: String,
        nip: String,
        schoolName: String,
        jenjang: JenjangPendidikan
    ): UserAccount? = withContext(Dispatchers.IO) {
        val entity = dao.findUserById(userId) ?: return@withContext null
        val cleanName = fullName.trim().ifBlank { entity.fullName }
        val cleanNip = nip.trim().ifBlank { "-" }
        val cleanSchool = schoolName.trim().ifBlank { entity.schoolName }
        val resolvedJenjang = com.example.model.JenjangHelper.resolveEffectiveJenjang(
            schoolName = cleanSchool,
            storedJenjang = jenjang
        )
        dao.updateUserIdentity(
            userId = entity.id,
            fullName = cleanName,
            nip = cleanNip,
            schoolName = cleanSchool,
            jenjangCode = resolvedJenjang.code
        )
        val updated = entity.copy(
            fullName = cleanName,
            nip = cleanNip,
            schoolName = cleanSchool,
            jenjangCode = resolvedJenjang.code
        )
        runCatching { cloudSync.pushUser(updated) }
        updated.toDomain()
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

    suspend fun updateUserRole(
        actor: UserAccount,
        targetUserId: String,
        newRole: UserRole,
        explicitRoleType: String = "",
        selectedSubjects: List<String> = emptyList()
    ): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
            }
            if (actor.id == targetUserId && newRole != UserRole.ADMIN) {
                return@withContext Result.failure(IllegalArgumentException("Admin tidak dapat menurunkan peran diri sendiri."))
            }
            val targetEntity = dao.findUserById(targetUserId)
            val effectiveJenjang = com.example.model.JenjangHelper.resolveEffectiveJenjang(
                schoolName = targetEntity?.schoolName,
                storedJenjang = com.example.model.JenjangPendidikan.fromCode(targetEntity?.jenjangCode)
            )
            val normalizedRoleType = when (newRole) {
                UserRole.KEPALA_SEKOLAH -> "KEPALA_SEKOLAH"
                UserRole.GURU_BK -> "GURU_BK"
                UserRole.ADMIN -> ""
                UserRole.GURU -> if (explicitRoleType.equals("GURU_MAPEL", ignoreCase = true)) "GURU_MAPEL" else "GURU_KELAS"
            }
            val sanitizedSubjects = when (newRole) {
                UserRole.ADMIN, UserRole.KEPALA_SEKOLAH -> emptyList()
                UserRole.GURU_BK -> listOf(com.example.model.RegistrationRoleType.SUBJECT_BK)
                UserRole.GURU -> {
                    val regType = com.example.model.RegistrationRoleType.fromCode(normalizedRoleType, newRole)
                    com.example.model.RegistrationRoleType.sanitizeSelectedSubjects(
                        roleType = regType,
                        jenjang = effectiveJenjang,
                        selected = selectedSubjects
                    )
                }
            }
            if (newRole == UserRole.GURU && normalizedRoleType == "GURU_MAPEL" && sanitizedSubjects.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Pilih minimal 1 mata pelajaran untuk Guru Mata Pelajaran.")
                )
            }
            dao.updateUserRole(targetUserId, newRole.code)
            dao.findUserById(targetUserId)?.let { cloudSync.pushUser(it) }
            com.example.util.SchoolNpsnRepository.syncUserRoleInNpsnMeta(
                userId = targetUserId,
                newRole = newRole,
                updatedBy = actor.fullName,
                explicitRoleType = normalizedRoleType,
                selectedSubjects = sanitizedSubjects,
                jenjangCode = effectiveJenjang.code
            )
            val label = when {
                newRole == UserRole.ADMIN -> "Admin"
                newRole == UserRole.KEPALA_SEKOLAH -> "Kepala Sekolah"
                newRole == UserRole.GURU_BK -> "Guru BK"
                normalizedRoleType == "GURU_MAPEL" -> "Guru Mata Pelajaran (${sanitizedSubjects.joinToString(", ")})"
                effectiveJenjang == com.example.model.JenjangPendidikan.SD -> "Guru Kelas SD"
                else -> "Guru Kelas"
            }
            Result.success("Peran pengguna diperbarui menjadi $label.")
        }

    /**
     * Grants a non-Admin user a single opportunity to confirm/update their role & subjects.
     * Immediately locks the role in cloud metadata so subsequent changes require an Admin.
     */
    suspend fun confirmOwnRoleOnce(
        user: UserAccount,
        chosenRoleType: com.example.model.RegistrationRoleType,
        selectedSubjects: List<String>
    ): Result<Pair<UserAccount, List<String>>> = withContext(Dispatchers.IO) {
        if (user.role == UserRole.ADMIN) {
            return@withContext Result.failure(IllegalArgumentException("Akun Admin tidak memerlukan konfirmasi peran."))
        }
        val effectiveJenjang = com.example.model.JenjangHelper.resolveEffectiveJenjang(
            schoolName = user.schoolName,
            storedJenjang = user.jenjang
        )
        val sanitizedSubjects = com.example.model.RegistrationRoleType.sanitizeSelectedSubjects(
            roleType = chosenRoleType,
            jenjang = effectiveJenjang,
            selected = selectedSubjects
        )
        if (chosenRoleType == com.example.model.RegistrationRoleType.GURU_MAPEL && sanitizedSubjects.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Pilih minimal 1 mata pelajaran untuk Guru Mata Pelajaran.")
            )
        }
        val targetRole = chosenRoleType.userRole
        dao.updateUserRole(user.id, targetRole.code)
        val updatedEntity = dao.findUserById(user.id)
        if (updatedEntity != null) {
            runCatching { cloudSync.pushUser(updatedEntity) }
        }
        com.example.util.SchoolNpsnRepository.syncUserRoleInNpsnMeta(
            userId = user.id,
            newRole = targetRole,
            updatedBy = user.fullName,
            explicitRoleType = chosenRoleType.code,
            selectedSubjects = sanitizedSubjects,
            jenjangCode = effectiveJenjang.code
        )
        val updatedDomain = updatedEntity?.toDomain() ?: user.copy(role = targetRole)
        Result.success(updatedDomain to sanitizedSubjects)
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
        dao.deleteStudentNotesByClassroom(classroomId)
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
        dao.deleteStudentNotesByStudent(studentId)
        dao.deleteStudentById(studentId)
        cloudSync.deleteStudent(studentId)
    }

    // --- Student Development Notes ---
    suspend fun saveStudentNote(note: StudentDevelopmentNote) = withContext(Dispatchers.IO) {
        val entity = StudentNoteEntity.fromDomain(note)
        dao.upsertStudentNote(entity)
        cloudSync.pushStudentNote(entity)
    }

    suspend fun deleteStudentNote(noteId: String) = withContext(Dispatchers.IO) {
        dao.deleteStudentNoteById(noteId)
        cloudSync.deleteStudentNote(noteId)
    }

    // --- Academic Calendar & Holidays ---
    suspend fun saveCalendarEvent(event: AcademicCalendarEvent) = withContext(Dispatchers.IO) {
        val entity = AcademicCalendarEventEntity.fromDomain(event)
        dao.upsertCalendarEvent(entity)
        cloudSync.pushCalendarEvent(entity)
    }

    suspend fun saveCalendarEventsBatch(events: List<AcademicCalendarEvent>) = withContext(Dispatchers.IO) {
        if (events.isEmpty()) return@withContext
        val entities = events.map { AcademicCalendarEventEntity.fromDomain(it) }
        dao.upsertCalendarEventsBatch(entities)
        cloudSync.pushCalendarEventsBatch(entities)
    }

    suspend fun deleteCalendarEvent(eventId: String) = withContext(Dispatchers.IO) {
        dao.deleteCalendarEventById(eventId)
        cloudSync.deleteCalendarEvent(eventId)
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

    suspend fun deleteAttendance(recordId: String) = withContext(Dispatchers.IO) {
        dao.deleteAttendanceById(recordId)
        cloudSync.deleteAttendance(recordId)
    }

    suspend fun deleteAttendanceForDate(classroomId: String, dateIso: String) = withContext(Dispatchers.IO) {
        dao.deleteAttendanceByClassroomAndDate(classroomId, dateIso)
        cloudSync.deleteAttendanceForDate(classroomId, dateIso)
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

    suspend fun saveFeedbackToAdmin(actor: UserAccount, feedback: SchoolAnnouncement): Result<String> =
        withContext(Dispatchers.IO) {
            if (actor.status != AccountStatus.APPROVED) {
                return@withContext Result.failure(IllegalAccessException("Hanya akun aktif yang dapat mengirim pesan ke Admin."))
            }
            if (!feedback.isFeedbackToAdmin || feedback.authorUserId != actor.id) {
                return@withContext Result.failure(IllegalArgumentException("Format pesan ke Admin tidak valid."))
            }
            val entity = SchoolAnnouncementEntity.fromDomain(feedback)
            dao.upsertAnnouncement(entity)
            cloudSync.pushAnnouncement(entity)
            Result.success("Terima kasih! Saran dan masukan Anda telah dikirim ke Admin.")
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

    // --- Admin User Activity Monitoring ---
    suspend fun logUserActivity(
        user: UserAccount,
        type: UserActivityType,
        title: String,
        detail: String,
        throttleKey: String? = null,
        throttleWindowMs: Long = 0L
    ) {
        val item = UserActivityItem(
            id = UUID.randomUUID().toString(),
            userId = user.id,
            userName = user.fullName,
            userEmail = user.email,
            schoolName = user.schoolName,
            type = type,
            title = title,
            detail = detail,
            createdAt = System.currentTimeMillis()
        )
        AdminActivityMonitor.recordActivity(
            item = item,
            throttleKey = throttleKey,
            throttleWindowMs = throttleWindowMs
        )
    }

    suspend fun fetchAdminActivitySnapshot(): AdminActivitySnapshot =
        AdminActivityMonitor.fetchAdminSnapshot(dao)

    private fun isValidEmail(email: String): Boolean {
        return email.length in 5..120 &&
            email.contains('@') &&
            email.substringAfter('@').contains('.') &&
            email.all { it.isLetterOrDigit() || it in "@._+-" }
    }
}
