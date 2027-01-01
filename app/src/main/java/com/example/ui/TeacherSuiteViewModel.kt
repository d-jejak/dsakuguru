package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AuthResult
import com.example.data.TeacherSuiteRepository
import com.example.data.local.TeacherProfileStore
import com.example.model.AcademicCalendarEvent
import com.example.model.AccountStatus
import com.example.model.AdminActivitySnapshot
import com.example.model.AnnouncementCategory
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CalendarEventCategory
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.DefaultAcademicCalendar
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.FormativeMode
import com.example.model.JenjangPendidikan
import com.example.model.KktpLevel
import com.example.model.SchoolAnnouncement
import com.example.model.Student
import com.example.model.StudentAttendanceRecap
import com.example.model.StudentDevelopmentNote
import com.example.model.StudentNoteCategory
import com.example.model.StudentSummativeSummary
import com.example.model.SummativeAssessment
import com.example.model.SummativeCategory
import com.example.model.SummativeEntry
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserActivityType
import com.example.model.UserRole
import com.example.util.ImportedStudentRow
import com.example.util.SavedLoginAccount
import com.example.util.SavedLoginVault
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val user: UserAccount) : SessionState
}

enum class TeacherWorkspaceDestination {
    HUB,
    ADMIN_USERS,
    KELAS,
    SISWA,
    JADWAL,
    PRESENSI,
    JURNAL,
    PENILAIAN,
    PANDUAN,
    PORTOFOLIO,
    KEPALA_SEKOLAH
}

data class RegistrationConfirmationInfo(
    val fullName: String,
    val email: String,
    val schoolName: String,
    val npsn: String,
    val roleLabel: String,
    val jenjangLabel: String,
    val whatsappNumber: String
) {
    companion object {
        const val ADMIN_CONFIRM_NAME = "Asari S. Ali"
        const val ADMIN_CONFIRM_WA_DISPLAY = "082311485049"
        const val ADMIN_CONFIRM_WA_URL_DIGITS = "6282311485049"
    }
}

class TeacherSuiteViewModel(
    private val repository: TeacherSuiteRepository,
    private val profileStore: TeacherProfileStore,
    private val savedLoginVault: SavedLoginVault
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    val savedAccounts: StateFlow<List<SavedLoginAccount>> = savedLoginVault.savedAccounts

    private val _authBannerMessage = MutableStateFlow<String?>(null)
    val authBannerMessage: StateFlow<String?> = _authBannerMessage.asStateFlow()

    private val _authBannerIsError = MutableStateFlow(false)
    val authBannerIsError: StateFlow<Boolean> = _authBannerIsError.asStateFlow()

    private val _registrationSuccessInfo = MutableStateFlow<RegistrationConfirmationInfo?>(null)
    val registrationSuccessInfo: StateFlow<RegistrationConfirmationInfo?> = _registrationSuccessInfo.asStateFlow()

    fun clearRegistrationSuccessInfo() {
        _registrationSuccessInfo.value = null
    }

    private val _workspaceDestination = MutableStateFlow(TeacherWorkspaceDestination.HUB)
    val workspaceDestination: StateFlow<TeacherWorkspaceDestination> = _workspaceDestination.asStateFlow()

    private val _selectedClassroomId = MutableStateFlow<String?>(null)
    val selectedClassroomId: StateFlow<String?> = _selectedClassroomId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _cloudSyncHint = MutableStateFlow<String?>(null)
    val cloudSyncHint: StateFlow<String?> = _cloudSyncHint.asStateFlow()

    private val _adminActivitySnapshot = MutableStateFlow(AdminActivitySnapshot())
    val adminActivitySnapshot: StateFlow<AdminActivitySnapshot> = _adminActivitySnapshot.asStateFlow()

    private val _isLoadingAdminActivity = MutableStateFlow(false)
    val isLoadingAdminActivity: StateFlow<Boolean> = _isLoadingAdminActivity.asStateFlow()

    fun refreshAdminActivities() {
        val current = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        if (current.role != UserRole.ADMIN || _isLoadingAdminActivity.value) return
        viewModelScope.launch {
            _isLoadingAdminActivity.value = true
            try {
                _adminActivitySnapshot.value = repository.fetchAdminActivitySnapshot()
            } finally {
                _isLoadingAdminActivity.value = false
            }
        }
    }

    private val _userRoleMetaMap = MutableStateFlow<Map<String, com.example.util.SchoolNpsnRepository.CloudUserProfileMeta>>(emptyMap())
    val userRoleMetaMap: StateFlow<Map<String, com.example.util.SchoolNpsnRepository.CloudUserProfileMeta>> = _userRoleMetaMap.asStateFlow()

    private val _roleMetaLoadedForUserId = MutableStateFlow<String?>(null)
    val roleMetaLoadedForUserId: StateFlow<String?> = _roleMetaLoadedForUserId.asStateFlow()

    fun refreshUserRoleMetaMap() {
        val user = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        if (user.role != UserRole.ADMIN || user.status != AccountStatus.APPROVED) return
        viewModelScope.launch {
            val loaded = com.example.util.SchoolNpsnRepository.loadUserRoleMetaMap()
            if (loaded.isNotEmpty()) {
                _userRoleMetaMap.value = loaded
            }
        }
    }

    private fun logCurrentUserActivity(
        type: UserActivityType,
        title: String,
        detail: String,
        throttleKey: String? = null,
        throttleWindowMs: Long = 0L
    ) {
        val user = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            repository.logUserActivity(
                user = user,
                type = type,
                title = title,
                detail = detail,
                throttleKey = throttleKey,
                throttleWindowMs = throttleWindowMs
            )
        }
    }

    private val activeUserIdFlow: StateFlow<String?> = _sessionState
        .map { (it as? SessionState.SignedIn)?.user?.id }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allUsers: StateFlow<List<UserAccount>> = repository.usersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val hasAdminAccount: StateFlow<Boolean> = repository.hasAdminFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), false)

    // Strictly isolated per logged-in user (Admin and each Teacher see only their own data)
    val classrooms: StateFlow<List<Classroom>> = combine(
        repository.classroomsFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val students: StateFlow<List<Student>> = combine(
        repository.studentsFlow,
        classrooms
    ) { list, myClasses ->
        val myIds = myClasses.mapTo(HashSet()) { it.id }
        list.filter { it.classroomId in myIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val schedules: StateFlow<List<TeachingSchedule>> = combine(
        repository.schedulesFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val attendanceRecords: StateFlow<List<AttendanceRecord>> = combine(
        repository.attendanceFlow,
        classrooms
    ) { list, myClasses ->
        val myIds = myClasses.mapTo(HashSet()) { it.id }
        list.filter { it.classroomId in myIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val journals: StateFlow<List<TeachingJournal>> = combine(
        repository.journalsFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val formativeAssessments: StateFlow<List<FormativeAssessment>> = combine(
        repository.formativeAssessmentsFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val formativeEntries: StateFlow<List<FormativeEntry>> = combine(
        repository.formativeEntriesFlow,
        formativeAssessments
    ) { list, myAssessments ->
        val myIds = myAssessments.mapTo(HashSet()) { it.id }
        list.filter { it.assessmentId in myIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val summativeAssessments: StateFlow<List<SummativeAssessment>> = combine(
        repository.summativeAssessmentsFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val summativeEntries: StateFlow<List<SummativeEntry>> = combine(
        repository.summativeEntriesFlow,
        summativeAssessments
    ) { list, myAssessments ->
        val myIds = myAssessments.mapTo(HashSet()) { it.id }
        list.filter { it.assessmentId in myIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val studentNotes: StateFlow<List<StudentDevelopmentNote>> = combine(
        repository.studentNotesFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val calendarEvents: StateFlow<List<AcademicCalendarEvent>> = combine(
        repository.calendarEventsFlow,
        activeUserIdFlow
    ) { list, userId ->
        if (userId == null) emptyList() else list.filter { it.ownerUserId == userId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val announcements: StateFlow<List<SchoolAnnouncement>> = combine(
        repository.announcementsFlow,
        _sessionState
    ) { list, session ->
        val user = (session as? SessionState.SignedIn)?.user ?: return@combine emptyList()
        if (user.role == UserRole.ADMIN) {
            list
        } else {
            val userSchool = user.schoolName.trim().lowercase()
            list.filter { item ->
                when {
                    item.isFeedbackToAdmin -> item.authorUserId == user.id
                    item.isDirectMessage -> item.recipientUserId == user.id
                    else -> item.schoolName.isBlank() ||
                        userSchool.isBlank() ||
                        item.schoolName.trim().lowercase() == userSchool
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val readAnnouncementIds: StateFlow<Set<String>> = activeUserIdFlow
        .flatMapLatest { userId ->
            if (userId.isNullOrBlank()) flowOf(emptySet())
            else profileStore.readAnnouncementIdsFlow(userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val unreadAnnouncementsCount: StateFlow<Int> = combine(
        announcements,
        readAnnouncementIds,
        _sessionState
    ) { list, readIds, session ->
        val user = (session as? SessionState.SignedIn)?.user ?: return@combine 0
        list.count { item -> item.id !in readIds && item.authorUserId != user.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0)

    val pendingUsersCount: StateFlow<Int> = allUsers
        .combine(_sessionState) { users, _ -> users.count { it.status == AccountStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0)

    init {
        restoreSession()
    }

    private fun restoreSession() {
        viewModelScope.launch {
            val savedUserId = profileStore.loggedInUserIdFlow.first()
            if (savedUserId != null) {
                val user = repository.findUserById(savedUserId)
                if (user != null && user.status == AccountStatus.APPROVED) {
                    _workspaceDestination.value = TeacherWorkspaceDestination.HUB
                    _sessionState.value = SessionState.SignedIn(user)
                    syncAllDataWithCloud(silent = true)
                    return@launch
                } else {
                    profileStore.saveLoggedInUserId(null)
                }
            }
            _sessionState.value = SessionState.SignedOut
            syncAccountsFromCloud(silent = true)
        }
    }

    fun syncAccountsFromCloud(silent: Boolean = false) {
        if (_isCloudSyncing.value) return
        viewModelScope.launch {
            _isCloudSyncing.value = true
            val result = repository.syncAccountsFromCloud()
            _isCloudSyncing.value = false
            _cloudSyncHint.value = result.message
            if (!silent) {
                _authBannerIsError.value = !result.success
                _authBannerMessage.value = result.message
            }
        }
    }

    fun syncAllDataWithCloud(silent: Boolean = false) {
        if (_isCloudSyncing.value) return
        val signedInUser = (_sessionState.value as? SessionState.SignedIn)?.user
        viewModelScope.launch {
            _isCloudSyncing.value = true
            val result = repository.syncAllWithCloud(
                activeUserId = signedInUser?.id,
                isAdmin = signedInUser?.role == UserRole.ADMIN
            )
            _isCloudSyncing.value = false
            _cloudSyncHint.value = result.message

            if (signedInUser != null) {
                val revoked = result.accountRevokedMessage
                if (revoked != null) {
                    forceLogoutWithNotice(signedInUser.email, revoked)
                    return@launch
                }
                val latestUser = repository.findUserById(signedInUser.id)
                if (latestUser == null) {
                    forceLogoutWithNotice(
                        signedInUser.email,
                        "Sesi diakhiri: akun Anda telah dihapus oleh Admin."
                    )
                    return@launch
                }
                if (latestUser.status != AccountStatus.APPROVED) {
                    val reason = when (latestUser.status) {
                        AccountStatus.SUSPENDED -> "Sesi diakhiri: akun Anda dinonaktifkan sementara oleh Admin."
                        AccountStatus.REJECTED -> "Sesi diakhiri: akun Anda ditolak oleh Admin."
                        AccountStatus.PENDING -> "Sesi diakhiri: akun Anda menunggu persetujuan ulang Admin."
                        AccountStatus.APPROVED -> ""
                    }
                    forceLogoutWithNotice(signedInUser.email, reason)
                    return@launch
                }
                if (latestUser != signedInUser) {
                    _sessionState.value = SessionState.SignedIn(latestUser)
                }
            }

            if (!silent) {
                _statusMessage.value = result.message
            }
        }
    }

    private suspend fun forceLogoutWithNotice(email: String, message: String) {
        profileStore.saveLoggedInUserId(null)
        savedLoginVault.removeAccount(email)
        _selectedClassroomId.value = null
        _workspaceDestination.value = TeacherWorkspaceDestination.HUB
        _authBannerIsError.value = true
        _authBannerMessage.value = message
        _sessionState.value = SessionState.SignedOut
    }

    fun clearAuthBanner() {
        _authBannerMessage.value = null
    }

    fun setAuthBanner(message: String, isError: Boolean) {
        _authBannerIsError.value = isError
        _authBannerMessage.value = message
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun openWorkspace(destination: TeacherWorkspaceDestination, classroomId: String? = null) {
        if (destination == TeacherWorkspaceDestination.ADMIN_USERS) {
            val current = (_sessionState.value as? SessionState.SignedIn)?.user
            if (current == null || current.role != UserRole.ADMIN) {
                _statusMessage.value = "Akses ditolak: menu ini khusus Admin."
                return
            }
            viewModelScope.launch {
                repository.syncAllAccountsForAdmin()
            }
            refreshAdminActivities()
        } else if (destination == TeacherWorkspaceDestination.KEPALA_SEKOLAH) {
            val current = (_sessionState.value as? SessionState.SignedIn)?.user
            if (current == null || (current.role != UserRole.KEPALA_SEKOLAH && current.role != UserRole.ADMIN)) {
                _statusMessage.value = "Akses ditolak: menu ini khusus Kepala Sekolah."
                return
            }
        }
        if (classroomId != null) {
            _selectedClassroomId.value = classroomId
        }
        _workspaceDestination.value = destination
    }

    fun closeWorkspaceToHub() {
        _workspaceDestination.value = TeacherWorkspaceDestination.HUB
    }

    fun selectClassroomFilter(classroomId: String?) {
        _selectedClassroomId.value = classroomId
    }

    // --- Authentication & Encrypted Saved Logins ---
    fun getMostRecentSavedCredentials(): Pair<String, String>? = savedLoginVault.getMostRecentCredentials()

    fun getSavedPasswordFor(email: String): String? = savedLoginVault.getDecryptedPassword(email)

    fun forgetSavedAccount(email: String) {
        savedLoginVault.removeAccount(email)
    }

    fun loginWithSavedAccount(email: String) {
        val pass = savedLoginVault.getDecryptedPassword(email)
        if (pass.isNullOrEmpty()) {
            _authBannerIsError.value = true
            _authBannerMessage.value = "Sandi tersimpan tidak ditemukan. Silakan masukkan ulang kata sandi."
            return
        }
        login(email = email, password = pass, rememberCredentials = true)
    }

    fun setupInitialAdmin(
        fullName: String,
        email: String,
        password: String,
        schoolName: String
    ) {
        viewModelScope.launch {
            when (val result = repository.setupInitialAdmin(fullName, email, password, schoolName)) {
                is AuthResult.Success -> {
                    savedLoginVault.saveAccount(
                        email = result.user.email,
                        password = password,
                        fullName = result.user.fullName,
                        role = result.user.role
                    )
                    profileStore.saveLoggedInUserId(result.user.id)
                    syncProfileWithUser(result.user)
                    _selectedClassroomId.value = null
                    _workspaceDestination.value = TeacherWorkspaceDestination.HUB
                    _authBannerMessage.value = null
                    _sessionState.value = SessionState.SignedIn(result.user)
                    _statusMessage.value = "${initialGreetingLabel()}, ${result.user.fullName}!"
                }
                is AuthResult.PendingApproval -> {
                    _authBannerIsError.value = false
                    _authBannerMessage.value = result.message
                }
                is AuthResult.Error -> {
                    _authBannerIsError.value = true
                    _authBannerMessage.value = result.message
                }
            }
        }
    }

    fun registerTeacher(
        fullName: String,
        email: String,
        password: String,
        nip: String,
        schoolName: String,
        npsn: String = "",
        requestedRoleType: com.example.model.RegistrationRoleType = com.example.model.RegistrationRoleType.GURU_KELAS,
        jenjang: com.example.model.JenjangPendidikan = com.example.model.JenjangPendidikan.SD,
        selectedSubjects: List<String> = emptyList(),
        whatsappNumber: String = ""
    ) {
        viewModelScope.launch {
            when (
                val result = repository.registerTeacher(
                    fullName = fullName,
                    email = email,
                    password = password,
                    nip = nip,
                    schoolName = schoolName,
                    npsn = npsn,
                    requestedRoleType = requestedRoleType,
                    jenjang = jenjang,
                    selectedSubjects = selectedSubjects,
                    whatsappNumber = whatsappNumber
                )
            ) {
                is AuthResult.Success -> {
                    savedLoginVault.saveAccount(
                        email = result.user.email,
                        password = password,
                        fullName = result.user.fullName,
                        role = result.user.role
                    )
                    profileStore.saveLoggedInUserId(result.user.id)
                    syncProfileWithUser(result.user)
                    _selectedClassroomId.value = null
                    _workspaceDestination.value = TeacherWorkspaceDestination.HUB
                    _sessionState.value = SessionState.SignedIn(result.user)
                }
                is AuthResult.PendingApproval -> {
                    _authBannerIsError.value = false
                    _authBannerMessage.value = result.message
                    _registrationSuccessInfo.value = RegistrationConfirmationInfo(
                        fullName = fullName.trim(),
                        email = email.trim().lowercase(),
                        schoolName = schoolName.trim(),
                        npsn = com.example.model.NpsnHelper.normalize(npsn),
                        roleLabel = requestedRoleType.label,
                        jenjangLabel = jenjang.code,
                        whatsappNumber = whatsappNumber.trim()
                    )
                }
                is AuthResult.Error -> {
                    _authBannerIsError.value = true
                    _authBannerMessage.value = result.message
                }
            }
        }
    }

    fun login(email: String, password: String, rememberCredentials: Boolean = true) {
        viewModelScope.launch {
            _isCloudSyncing.value = true
            val result = repository.login(email, password)
            _isCloudSyncing.value = false
            when (result) {
                is AuthResult.Success -> {
                    if (rememberCredentials) {
                        savedLoginVault.saveAccount(
                            email = result.user.email,
                            password = password,
                            fullName = result.user.fullName,
                            role = result.user.role
                        )
                    } else {
                        savedLoginVault.removeAccount(result.user.email)
                    }
                    profileStore.saveLoggedInUserId(result.user.id)
                    syncProfileWithUser(result.user)
                    _selectedClassroomId.value = null
                    _workspaceDestination.value = TeacherWorkspaceDestination.HUB
                    _authBannerMessage.value = null
                    _sessionState.value = SessionState.SignedIn(result.user)
                    _statusMessage.value = "${initialGreetingLabel()}, ${result.user.fullName}!"
                    repository.logUserActivity(
                        user = result.user,
                        type = UserActivityType.LOGIN,
                        title = "Masuk ke Aplikasi (${result.user.role.label})",
                        detail = result.user.schoolName.ifBlank { result.user.email }
                    )
                    // Immediately restore this user's data from Cloud Supabase
                    syncAllDataWithCloud(silent = true)
                }
                is AuthResult.PendingApproval -> {
                    _authBannerIsError.value = false
                    _authBannerMessage.value = result.message
                }
                is AuthResult.Error -> {
                    _authBannerIsError.value = true
                    _authBannerMessage.value = result.message
                }
            }
        }
    }

    private fun initialGreetingLabel(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    fun resetTeacherPasswordSelf(
        email: String,
        schoolOrNip: String,
        newPassword: String
    ) {
        viewModelScope.launch {
            val res = repository.resetTeacherPasswordSelf(email, schoolOrNip, newPassword)
            res.onSuccess { msg ->
                savedLoginVault.updatePasswordIfSaved(email, newPassword)
                _authBannerIsError.value = false
                _authBannerMessage.value = msg
            }.onFailure { err ->
                _authBannerIsError.value = true
                _authBannerMessage.value = err.message ?: "Gagal mereset akun."
            }
        }
    }

    fun changeOwnPassword(currentPassword: String, newPassword: String) {
        val current = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.changeOwnPassword(current.id, currentPassword, newPassword)
            res.onSuccess {
                savedLoginVault.updatePasswordIfSaved(current.email, newPassword)
            }
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal memperbarui kata sandi." }
        }
    }

    fun updateCurrentUserIdentity(
        profile: TeacherProfile,
        onUpdated: (UserAccount) -> Unit = {}
    ) {
        val current = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val updated = repository.updateCurrentUserIdentity(
                userId = current.id,
                fullName = profile.namaGuru,
                nip = profile.nipGuru,
                schoolName = profile.namaSekolah,
                jenjang = profile.defaultJenjang
            ) ?: return@launch
            _sessionState.value = SessionState.SignedIn(updated)
            savedLoginVault.updateDisplayNameIfSaved(updated.email, updated.fullName, updated.role)
            onUpdated(updated)
        }
    }

    fun logout() {
        viewModelScope.launch {
            profileStore.saveLoggedInUserId(null)
            _selectedClassroomId.value = null
            _workspaceDestination.value = TeacherWorkspaceDestination.HUB
            _authBannerMessage.value = null
            _roleMetaLoadedForUserId.value = null
            _sessionState.value = SessionState.SignedOut
        }
    }

    private suspend fun syncProfileWithUser(user: UserAccount) {
        val currentProfile = profileStore.profileFlow.first()
        val cloudMeta = repository.pullCloudProfileMetaForUser(user.id)
        val resolvedNpsn = cloudMeta?.npsn?.takeIf { it.length == 8 }
            ?: currentProfile.npsn.takeIf { it.filter { ch -> ch in '0'..'9' }.length == 8 }
            ?: repository.pullCloudNpsnForUser(user.id).ifBlank { currentProfile.npsn }
        val rawStoredJenjang = if (!cloudMeta?.jenjangCode.isNullOrBlank()) {
            com.example.model.JenjangPendidikan.fromCode(cloudMeta?.jenjangCode)
        } else {
            user.jenjang
        }
        val resolvedJenjang = com.example.model.JenjangHelper.resolveEffectiveJenjang(
            schoolName = user.schoolName.ifBlank { currentProfile.namaSekolah },
            storedJenjang = rawStoredJenjang
        )
        val rawCandidateRoleType = cloudMeta?.teacherRoleType?.ifBlank { null }
            ?: currentProfile.teacherRoleType.ifBlank { null }
        val resolvedRoleType = when (user.role) {
            UserRole.KEPALA_SEKOLAH -> com.example.model.RegistrationRoleType.KEPALA_SEKOLAH
            UserRole.GURU_BK -> com.example.model.RegistrationRoleType.GURU_BK
            UserRole.ADMIN -> when {
                rawCandidateRoleType.equals(com.example.model.RegistrationRoleType.GURU_MAPEL.code, ignoreCase = true) ->
                    com.example.model.RegistrationRoleType.GURU_MAPEL
                else -> com.example.model.RegistrationRoleType.GURU_KELAS
            }
            UserRole.GURU -> when {
                rawCandidateRoleType.equals(com.example.model.RegistrationRoleType.GURU_MAPEL.code, ignoreCase = true) ->
                    com.example.model.RegistrationRoleType.GURU_MAPEL
                rawCandidateRoleType.equals(com.example.model.RegistrationRoleType.GURU_KELAS.code, ignoreCase = true) ->
                    com.example.model.RegistrationRoleType.GURU_KELAS
                else -> if (currentProfile.isGuruKelasSd) {
                    com.example.model.RegistrationRoleType.GURU_KELAS
                } else {
                    com.example.model.RegistrationRoleType.GURU_MAPEL
                }
            }
        }
        val resolvedSubjects = when {
            cloudMeta != null && (cloudMeta.selectedSubjects.isNotEmpty() || resolvedRoleType == com.example.model.RegistrationRoleType.KEPALA_SEKOLAH) ->
                com.example.model.RegistrationRoleType.sanitizeSelectedSubjects(resolvedRoleType, resolvedJenjang, cloudMeta.selectedSubjects)
            else ->
                com.example.model.RegistrationRoleType.sanitizeSelectedSubjects(resolvedRoleType, resolvedJenjang, currentProfile.mataPelajaranDiampu)
        }
        val resolvedWa = cloudMeta?.whatsappNumber?.ifBlank { null } ?: currentProfile.whatsappNumber
        val localLocked = profileStore.isRoleConfirmedLockedFlow(user.id).first()
        val resolvedLocked = user.role == UserRole.ADMIN ||
            (cloudMeta?.roleConfirmedLocked == true) ||
            localLocked
        val resolvedLockedAt = cloudMeta?.roleConfirmedAtMs?.takeIf { it > 0L }
            ?: if (resolvedLocked) currentProfile.roleConfirmedAtMs else 0L
        if (resolvedLocked) {
            profileStore.setUserRoleConfirmedLock(user.id, true, resolvedLockedAt)
        }
        profileStore.saveProfile(
            currentProfile.copy(
                namaGuru = user.fullName,
                nipGuru = user.nip.ifBlank { currentProfile.nipGuru },
                namaSekolah = user.schoolName,
                defaultJenjang = resolvedJenjang,
                isGuruKelasSd = resolvedRoleType == com.example.model.RegistrationRoleType.GURU_KELAS && resolvedJenjang == com.example.model.JenjangPendidikan.SD,
                mataPelajaranDiampu = resolvedSubjects,
                npsn = resolvedNpsn,
                teacherRoleType = resolvedRoleType.code,
                whatsappNumber = resolvedWa,
                roleConfirmedLocked = resolvedLocked,
                roleConfirmedAtMs = resolvedLockedAt
            )
        )
        _roleMetaLoadedForUserId.value = user.id
    }

    fun confirmOwnRoleOnce(
        chosenRoleType: com.example.model.RegistrationRoleType,
        selectedSubjects: List<String>,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val current = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val currentProfile = profileStore.profileFlow.first()
            val localLocked = profileStore.isRoleConfirmedLockedFlow(current.id).first()
            if (current.role != UserRole.ADMIN && (currentProfile.roleConfirmedLocked || localLocked)) {
                val msg = "Peran & mata pelajaran sudah terkunci. Hubungi Admin jika perlu perubahan."
                _statusMessage.value = msg
                onResult(false, msg)
                return@launch
            }
            val res = repository.confirmOwnRoleOnce(current, chosenRoleType, selectedSubjects)
            res.onSuccess { (updatedUser, sanitizedSubjects) ->
                val effJenjang = com.example.model.JenjangHelper.resolveEffectiveJenjang(
                    schoolName = updatedUser.schoolName,
                    storedJenjang = updatedUser.jenjang
                )
                val nowMs = System.currentTimeMillis()
                profileStore.setUserRoleConfirmedLock(updatedUser.id, true, nowMs)
                profileStore.saveProfile(
                    currentProfile.copy(
                        defaultJenjang = effJenjang,
                        teacherRoleType = chosenRoleType.code,
                        isGuruKelasSd = chosenRoleType == com.example.model.RegistrationRoleType.GURU_KELAS &&
                            effJenjang == com.example.model.JenjangPendidikan.SD,
                        mataPelajaranDiampu = sanitizedSubjects,
                        roleConfirmedLocked = true,
                        roleConfirmedAtMs = nowMs
                    )
                )
                _sessionState.value = SessionState.SignedIn(updatedUser)
                savedLoginVault.updateDisplayNameIfSaved(updatedUser.email, updatedUser.fullName, updatedUser.role)
                _roleMetaLoadedForUserId.value = updatedUser.id
                val msg = "Peran & mata pelajaran berhasil dikonfirmasi dan dikunci otomatis."
                _statusMessage.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Gagal mengonfirmasi peran."
                _statusMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    // --- Admin Actions ---
    fun setUserStatus(targetUserId: String, status: AccountStatus) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.updateUserStatus(actor, targetUserId, status)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal memperbarui status." }
        }
    }

    fun setUserRole(
        targetUserId: String,
        role: UserRole,
        explicitRoleType: String = "",
        selectedSubjects: List<String> = emptyList()
    ) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.updateUserRole(actor, targetUserId, role, explicitRoleType, selectedSubjects)
            if (res.isSuccess) {
                val targetUser = allUsers.value.firstOrNull { it.id == targetUserId }
                val effJenjang = com.example.model.JenjangHelper.resolveEffectiveJenjang(
                    schoolName = targetUser?.schoolName,
                    storedJenjang = targetUser?.jenjang ?: JenjangPendidikan.SD
                )
                val normalizedType = when (role) {
                    UserRole.KEPALA_SEKOLAH -> "KEPALA_SEKOLAH"
                    UserRole.GURU_BK -> "GURU_BK"
                    UserRole.ADMIN -> ""
                    UserRole.GURU -> if (explicitRoleType.equals("GURU_MAPEL", ignoreCase = true)) "GURU_MAPEL" else "GURU_KELAS"
                }
                val regType = com.example.model.RegistrationRoleType.fromCode(normalizedType, role)
                val sanitized = when (role) {
                    UserRole.ADMIN, UserRole.KEPALA_SEKOLAH -> emptyList()
                    UserRole.GURU_BK -> listOf(com.example.model.RegistrationRoleType.SUBJECT_BK)
                    UserRole.GURU -> com.example.model.RegistrationRoleType.sanitizeSelectedSubjects(regType, effJenjang, selectedSubjects)
                }
                val prev = _userRoleMetaMap.value[targetUserId]
                _userRoleMetaMap.value = _userRoleMetaMap.value + (
                    targetUserId to com.example.util.SchoolNpsnRepository.CloudUserProfileMeta(
                        npsn = prev?.npsn.orEmpty(),
                        jenjangCode = effJenjang.code,
                        teacherRoleType = normalizedType,
                        selectedSubjects = sanitized,
                        whatsappNumber = prev?.whatsappNumber.orEmpty(),
                        roleConfirmedLocked = true,
                        roleConfirmedAtMs = prev?.roleConfirmedAtMs?.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            }
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal memperbarui peran." }
        }
    }

    fun adminResetUserAccount(targetUserId: String, newPassword: String?, restoreApproved: Boolean) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.adminResetUserAccount(actor, targetUserId, newPassword, restoreApproved)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal mereset akun pengguna." }
        }
    }

    fun adminResetAllTeacherAccounts() {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.adminResetAllTeacherAccounts(actor)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal mereset semua akun guru." }
        }
    }

    fun deleteUser(targetUserId: String) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.deleteUser(actor, targetUserId)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal menghapus pengguna." }
        }
    }

    // --- Classrooms ---
    fun saveClassroom(
        existingId: String?,
        name: String,
        jenjang: JenjangPendidikan,
        gradeLevel: String,
        subjectFocus: String,
        academicYear: String,
        homeroomTeacher: String,
        waGroupLink: String = ""
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _statusMessage.value = "Nama kelas wajib diisi."
            return
        }
        val existingRoom = existingId?.let { id -> classrooms.value.firstOrNull { it.id == id } }
        val resolvedWaLink = waGroupLink.trim().ifBlank {
            if (existingId != null && waGroupLink.isEmpty()) "" else existingRoom?.waGroupLink.orEmpty()
        }
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            val item = Classroom(
                id = existingId ?: UUID.randomUUID().toString(),
                ownerUserId = userId,
                name = cleanName,
                jenjang = jenjang,
                gradeLevel = gradeLevel.trim().ifBlank {
                    when (jenjang) {
                        JenjangPendidikan.SD -> "Kelas 4"
                        JenjangPendidikan.SMP -> "Kelas 7"
                        JenjangPendidikan.SMA, JenjangPendidikan.SMK -> "Kelas 10"
                    }
                },
                subjectFocus = subjectFocus.trim().ifBlank { "Guru Kelas / Umum" },
                academicYear = academicYear.trim().ifBlank { "2026/2027" },
                homeroomTeacher = homeroomTeacher.trim().ifBlank { "-" },
                createdAt = existingRoom?.createdAt ?: System.currentTimeMillis(),
                waGroupLink = resolvedWaLink
            )
            repository.saveClassroom(item)
            if (_selectedClassroomId.value == null) _selectedClassroomId.value = item.id
            _statusMessage.value = "Kelas ${item.name} berhasil disimpan."
        }
    }

    fun updateClassroomWaGroupLink(classroomId: String, rawLink: String) {
        val target = classrooms.value.firstOrNull { it.id == classroomId } ?: return
        val cleaned = rawLink.trim()
        viewModelScope.launch {
            repository.saveClassroom(target.copy(waGroupLink = cleaned))
            _statusMessage.value = if (cleaned.isNotBlank()) {
                "Link Grup WA Kelas ${target.name} disimpan."
            } else {
                "Link Grup WA Kelas ${target.name} dihapus."
            }
        }
    }

    fun deleteClassroom(classroomId: String) {
        if (classrooms.value.none { it.id == classroomId }) {
            _statusMessage.value = "Akses ditolak: kelas bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteClassroom(classroomId)
            if (_selectedClassroomId.value == classroomId) {
                _selectedClassroomId.value = null
            }
            _statusMessage.value = "Kelas dan data terkait telah dihapus."
        }
    }

    // --- Students ---
    fun saveStudent(
        existingId: String?,
        classroomId: String,
        nisn: String,
        fullName: String,
        gender: String,
        parentPhone: String,
        notes: String
    ) {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty() || classroomId.isBlank()) {
            _statusMessage.value = "Nama siswa dan kelas wajib diisi."
            return
        }
        viewModelScope.launch {
            repository.saveStudent(
                Student(
                    id = existingId ?: UUID.randomUUID().toString(),
                    classroomId = classroomId,
                    nisn = nisn.trim().ifBlank { "-" },
                    fullName = cleanName,
                    gender = if (gender == "P") "P" else "L",
                    parentPhone = parentPhone.trim(),
                    notes = notes.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Data siswa $cleanName disimpan."
        }
    }

    fun deleteStudent(studentId: String) {
        if (students.value.none { it.id == studentId }) {
            _statusMessage.value = "Akses ditolak: data siswa bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteStudent(studentId)
            _statusMessage.value = "Data siswa dihapus."
        }
    }

    fun importStudentsBatch(classroomId: String, rows: List<ImportedStudentRow>) {
        if (classroomId.isBlank() || rows.isEmpty()) {
            _statusMessage.value = "Pilih kelas dan file siswa yang valid terlebih dahulu."
            return
        }
        val targetRoom = classrooms.value.firstOrNull { it.id == classroomId }
        if (targetRoom == null) {
            _statusMessage.value = "Akses ditolak: kelas tujuan bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            val existingKeys = students.value
                .filter { it.classroomId == classroomId }
                .map { "${it.fullName.trim().lowercase()}|${it.nisn.trim().lowercase()}" }
                .toHashSet()
            val now = System.currentTimeMillis()
            val toInsert = mutableListOf<Student>()
            var duplicateSkipped = 0

            rows.forEachIndexed { idx, row ->
                val cleanName = row.fullName.trim()
                val cleanNisn = row.nisn.trim().ifBlank { "-" }
                val key = "${cleanName.lowercase()}|${cleanNisn.lowercase()}"
                if (cleanName.length >= 2 && key !in existingKeys) {
                    existingKeys.add(key)
                    toInsert.add(
                        Student(
                            id = UUID.randomUUID().toString(),
                            classroomId = classroomId,
                            nisn = cleanNisn,
                            fullName = cleanName,
                            gender = if (row.gender == "P") "P" else "L",
                            parentPhone = row.parentPhone.trim(),
                            notes = row.notes.trim(),
                            createdAt = now + idx
                        )
                    )
                } else {
                    duplicateSkipped++
                }
            }

            if (toInsert.isEmpty()) {
                _statusMessage.value = "Semua siswa dari file sudah terdaftar di Kelas ${targetRoom.name}."
                return@launch
            }
            repository.saveStudentsBatch(toInsert)
            val dupNote = if (duplicateSkipped > 0) " ($duplicateSkipped duplikat dilewati)" else ""
            _statusMessage.value = "Berhasil mengimpor ${toInsert.size} siswa ke Kelas ${targetRoom.name}$dupNote."
        }
    }

    // --- Student Development Notes ---
    fun saveStudentNote(
        existingId: String?,
        studentId: String,
        classroomId: String,
        dateIso: String,
        category: StudentNoteCategory,
        title: String,
        content: String,
        followUp: String
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() && cleanContent.isEmpty()) {
            _statusMessage.value = "Isi judul atau uraian catatan perkembangan terlebih dahulu."
            return
        }
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            repository.saveStudentNote(
                StudentDevelopmentNote(
                    id = existingId ?: UUID.randomUUID().toString(),
                    ownerUserId = userId,
                    studentId = studentId,
                    classroomId = classroomId,
                    dateIso = dateIso.ifBlank { todayIso() },
                    category = category,
                    title = cleanTitle.ifBlank { category.label },
                    content = cleanContent,
                    followUp = followUp.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Catatan perkembangan (${category.label}) tersimpan."
        }
    }

    fun deleteStudentNote(noteId: String) {
        if (studentNotes.value.none { it.id == noteId }) {
            _statusMessage.value = "Akses ditolak: catatan bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteStudentNote(noteId)
            _statusMessage.value = "Catatan perkembangan siswa dihapus."
        }
    }

    // --- Academic Calendar & Holidays ---
    fun saveCalendarEvent(
        existingId: String?,
        dateIso: String,
        endDateIso: String,
        title: String,
        category: CalendarEventCategory,
        isHoliday: Boolean,
        notes: String
    ) {
        val cleanTitle = title.trim()
        val cleanDate = dateIso.trim()
        if (cleanTitle.isEmpty() || cleanDate.length != 10) {
            _statusMessage.value = "Judul agenda dan tanggal (YYYY-MM-DD) wajib diisi."
            return
        }
        val cleanEnd = endDateIso.trim().takeIf { it.length == 10 && it >= cleanDate }.orEmpty()
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            repository.saveCalendarEvent(
                AcademicCalendarEvent(
                    id = existingId ?: UUID.randomUUID().toString(),
                    ownerUserId = userId,
                    dateIso = cleanDate,
                    endDateIso = cleanEnd,
                    title = cleanTitle,
                    category = category,
                    isHoliday = isHoliday,
                    notes = notes.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = if (isHoliday) {
                "Agenda libur \"$cleanTitle\" disimpan. Pengingat jadwal otomatis jeda pada tanggal tersebut."
            } else {
                "Agenda kalender \"$cleanTitle\" disimpan."
            }
        }
    }

    fun deleteCalendarEvent(eventId: String) {
        if (calendarEvents.value.none { it.id == eventId }) {
            _statusMessage.value = "Akses ditolak: agenda bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteCalendarEvent(eventId)
            _statusMessage.value = "Agenda kalender dihapus."
        }
    }

    fun seedDefaultHolidaysForYear(year: Int) {
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            val defaults = DefaultAcademicCalendar.seedEventsForYear(userId, year)
            repository.saveCalendarEventsBatch(defaults)
            _statusMessage.value = "Kalender Pendidikan & Libur Nasional $year (${defaults.size} agenda) berhasil ditambahkan."
        }
    }

    // --- School Announcements & Admin-to-Teacher Messages ---
    fun publishAnnouncement(
        title: String,
        message: String,
        category: AnnouncementCategory,
        pinned: Boolean,
        forAllSchools: Boolean = false,
        targetUserId: String? = null,
        targetUserName: String? = null
    ) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        val cleanTitle = title.trim()
        val cleanMsg = message.trim()
        if (cleanTitle.length < 3 || cleanMsg.length < 5) {
            _statusMessage.value = "Judul dan isi pesan wajib diisi."
            return
        }
        val audienceField = when {
            !targetUserId.isNullOrBlank() ->
                SchoolAnnouncement.encodeDirectRecipient(targetUserId, targetUserName ?: "Guru")
            forAllSchools -> ""
            else -> actor.schoolName.trim()
        }
        viewModelScope.launch {
            val item = SchoolAnnouncement(
                id = UUID.randomUUID().toString(),
                schoolName = audienceField,
                authorUserId = actor.id,
                authorName = actor.fullName,
                title = cleanTitle.take(120),
                message = cleanMsg.take(1200),
                category = category,
                pinned = pinned,
                createdAt = System.currentTimeMillis()
            )
            val res = repository.saveAnnouncement(actor, item)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal mengirim pesan." }
        }
    }

    fun submitFeedbackToAdmin(
        title: String,
        message: String,
        category: AnnouncementCategory
    ) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        val cleanMsg = message.trim()
        if (cleanMsg.length < 5) {
            _statusMessage.value = "Detail saran/masukan wajib diisi minimal 5 karakter."
            return
        }
        val safeCategory = if (category.isFeedback) category else AnnouncementCategory.SARAN_FITUR
        val effectiveTitle = title.trim().ifBlank { safeCategory.label }.take(120)
        val audienceField = SchoolAnnouncement.encodeFeedbackMeta(
            roleLabel = actor.role.label,
            schoolName = actor.schoolName.ifBlank { "-" }
        )
        viewModelScope.launch {
            val item = SchoolAnnouncement(
                id = UUID.randomUUID().toString(),
                schoolName = audienceField,
                authorUserId = actor.id,
                authorName = actor.fullName,
                title = effectiveTitle,
                message = cleanMsg.take(1500),
                category = safeCategory,
                pinned = false,
                createdAt = System.currentTimeMillis()
            )
            val res = repository.saveFeedbackToAdmin(actor, item)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal mengirim masukan ke Admin." }
        }
    }

    fun markAnnouncementRead(announcementId: String) {
        val userId = activeUserIdFlow.value ?: return
        viewModelScope.launch {
            profileStore.markAnnouncementRead(userId, announcementId)
        }
    }

    fun markAllAnnouncementsRead() {
        val userId = activeUserIdFlow.value ?: return
        val ids = announcements.value.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            profileStore.markAllAnnouncementsRead(userId, ids)
        }
    }

    fun deleteAnnouncement(id: String) {
        val actor = (_sessionState.value as? SessionState.SignedIn)?.user ?: return
        viewModelScope.launch {
            val res = repository.deleteAnnouncement(actor, id)
            _statusMessage.value = res.getOrElse { it.message ?: "Gagal menghapus pesan." }
        }
    }

    // --- Schedules ---
    fun saveSchedule(
        existingId: String?,
        classroomId: String,
        classroomName: String,
        dayOfWeek: DayOfWeekId,
        startTime: String,
        endTime: String,
        subject: String,
        room: String,
        notes: String
    ) {
        if (subject.trim().isEmpty()) {
            _statusMessage.value = "Mata pelajaran wajib diisi."
            return
        }
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            repository.saveSchedule(
                TeachingSchedule(
                    id = existingId ?: UUID.randomUUID().toString(),
                    ownerUserId = userId,
                    classroomId = classroomId,
                    classroomName = classroomName.ifBlank { "Kelas Umum" },
                    dayOfWeek = dayOfWeek,
                    startTime = startTime.trim().ifBlank { "07:30" },
                    endTime = endTime.trim().ifBlank { "08:40" },
                    subject = subject.trim(),
                    room = room.trim().ifBlank { "Ruang Kelas" },
                    notes = notes.trim()
                )
            )
            _statusMessage.value = "Jadwal ${dayOfWeek.label} disimpan."
        }
    }

    fun deleteSchedule(scheduleId: String) {
        if (schedules.value.none { it.id == scheduleId }) {
            _statusMessage.value = "Akses ditolak: jadwal bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteSchedule(scheduleId)
            _statusMessage.value = "Jadwal mengajar dihapus."
        }
    }

    // --- Attendance ---
    fun setAttendanceStatus(
        classroomId: String,
        studentId: String,
        dateIso: String,
        status: AttendanceStatus,
        note: String = ""
    ) {
        val recordId = "${classroomId}_${studentId}_$dateIso"
        viewModelScope.launch {
            repository.saveAttendance(
                AttendanceRecord(
                    id = recordId,
                    classroomId = classroomId,
                    studentId = studentId,
                    dateIso = dateIso,
                    status = status,
                    note = note.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Presensi (${status.label}) tersimpan."
            val className = classrooms.value.firstOrNull { it.id == classroomId }?.name ?: "Kelas"
            logCurrentUserActivity(
                type = UserActivityType.PRESENSI,
                title = "Mengisi Presensi $className",
                detail = "Tanggal $dateIso • Status terbaru: ${status.label}",
                throttleKey = "att_${classroomId}_$dateIso",
                throttleWindowMs = 10L * 60L * 1000L
            )
        }
    }

    fun markAllPresent(classroomId: String, dateIso: String, classStudents: List<Student>) {
        if (classStudents.isEmpty()) return
        val now = System.currentTimeMillis()
        val batch = classStudents.map { student ->
            AttendanceRecord(
                id = "${classroomId}_${student.id}_$dateIso",
                classroomId = classroomId,
                studentId = student.id,
                dateIso = dateIso,
                status = AttendanceStatus.HADIR,
                note = "",
                updatedAt = now
            )
        }
        viewModelScope.launch {
            repository.saveAttendanceBatch(batch)
            _statusMessage.value = "${batch.size} siswa ditandai Hadir pada $dateIso."
            val className = classrooms.value.firstOrNull { it.id == classroomId }?.name ?: "Kelas"
            logCurrentUserActivity(
                type = UserActivityType.PRESENSI,
                title = "Presensi Massal $className",
                detail = "${batch.size} siswa ditandai Hadir ($dateIso)",
                throttleKey = "att_all_${classroomId}_$dateIso",
                throttleWindowMs = 5L * 60L * 1000L
            )
        }
    }

    fun clearAttendanceStatus(classroomId: String, studentId: String, dateIso: String) {
        val recordId = "${classroomId}_${studentId}_$dateIso"
        viewModelScope.launch {
            repository.deleteAttendance(recordId)
            _statusMessage.value = "Pilihan kehadiran dibatalkan."
        }
    }

    fun clearAllAttendanceForDate(classroomId: String, dateIso: String) {
        viewModelScope.launch {
            repository.deleteAttendanceForDate(classroomId, dateIso)
            _statusMessage.value = "Semua presensi pada $dateIso dibatalkan."
        }
    }

    fun buildAttendanceRecap(classroomId: String, monthPrefix: String? = null): List<StudentAttendanceRecap> {
        val classStudents = students.value.filter { it.classroomId == classroomId }
        val records = attendanceRecords.value.filter {
            it.classroomId == classroomId && (monthPrefix.isNullOrBlank() || it.dateIso.startsWith(monthPrefix))
        }
        val byStudent = records.groupBy { it.studentId }
        return classStudents.map { student ->
            val list = byStudent[student.id].orEmpty()
            StudentAttendanceRecap(
                student = student,
                hadir = list.count { it.status == AttendanceStatus.HADIR },
                sakit = list.count { it.status == AttendanceStatus.SAKIT },
                izin = list.count { it.status == AttendanceStatus.IZIN },
                alpa = list.count { it.status == AttendanceStatus.ALPA }
            )
        }
    }

    // --- Teaching Journals ---
    fun saveJournal(
        existingId: String?,
        classroomId: String,
        classroomName: String,
        dateIso: String,
        lessonPeriod: String,
        subject: String,
        topic: String,
        learningActivities: String,
        reflection: String,
        followUp: String,
        presentCount: Int,
        absentCount: Int,
        photoPath: String = ""
    ) {
        if (subject.trim().isEmpty() || topic.trim().isEmpty()) {
            _statusMessage.value = "Mata pelajaran dan materi pokok wajib diisi."
            return
        }
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            repository.saveJournal(
                TeachingJournal(
                    id = existingId ?: UUID.randomUUID().toString(),
                    ownerUserId = userId,
                    classroomId = classroomId,
                    classroomName = classroomName.ifBlank { "Kelas" },
                    dateIso = dateIso.ifBlank { todayIso() },
                    lessonPeriod = lessonPeriod.trim().ifBlank { "Jam 1-2" },
                    subject = subject.trim(),
                    topic = topic.trim(),
                    learningActivities = learningActivities.trim(),
                    reflection = reflection.trim(),
                    followUp = followUp.trim(),
                    presentCount = presentCount.coerceAtLeast(0),
                    absentCount = absentCount.coerceAtLeast(0),
                    createdAt = System.currentTimeMillis(),
                    photoPath = photoPath.trim()
                )
            )
            _statusMessage.value = "Jurnal mengajar disimpan."
            logCurrentUserActivity(
                type = UserActivityType.JURNAL,
                title = "Menulis Jurnal ${subject.trim()}",
                detail = "${classroomName.ifBlank { "Kelas" }} • ${topic.trim()}"
            )
        }
    }

    fun deleteJournal(journalId: String) {
        if (journals.value.none { it.id == journalId }) {
            _statusMessage.value = "Akses ditolak: jurnal bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteJournal(journalId)
            _statusMessage.value = "Jurnal mengajar dihapus."
        }
    }

    // --- Formative Assessments (Kurikulum Merdeka) ---
    fun saveFormativeAssessment(
        classroomId: String,
        classroomName: String,
        subject: String,
        title: String,
        learningObjective: String,
        mode: FormativeMode,
        dateIso: String
    ) {
        if (title.trim().isEmpty() || classroomId.isBlank()) {
            _statusMessage.value = "Judul asesmen formatif dan kelas wajib diisi."
            return
        }
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            repository.saveFormativeAssessment(
                FormativeAssessment(
                    id = UUID.randomUUID().toString(),
                    ownerUserId = userId,
                    classroomId = classroomId,
                    classroomName = classroomName,
                    subject = subject.trim().ifBlank { "Umum" },
                    title = title.trim(),
                    learningObjective = learningObjective.trim().ifBlank { "-" },
                    mode = mode,
                    dateIso = dateIso.ifBlank { todayIso() },
                    createdAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Asesmen formatif berhasil dibuat."
            logCurrentUserActivity(
                type = UserActivityType.PENILAIAN,
                title = "Asesmen Formatif: ${title.trim()}",
                detail = "$classroomName • ${subject.trim().ifBlank { "Umum" }}"
            )
        }
    }

    fun deleteFormativeAssessment(id: String) {
        if (formativeAssessments.value.none { it.id == id }) {
            _statusMessage.value = "Akses ditolak: asesmen bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteFormativeAssessment(id)
            _statusMessage.value = "Asesmen formatif dihapus."
        }
    }

    fun saveFormativeEntry(
        assessmentId: String,
        studentId: String,
        level: KktpLevel,
        optionalScore: Int?,
        feedbackNote: String
    ) {
        viewModelScope.launch {
            repository.saveFormativeEntry(
                FormativeEntry(
                    id = "${assessmentId}_$studentId",
                    assessmentId = assessmentId,
                    studentId = studentId,
                    level = level,
                    optionalScore = optionalScore?.coerceIn(0, 100),
                    feedbackNote = feedbackNote.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Penilaian formatif (${level.label}) disimpan."
        }
    }

    // --- Summative Assessments (Kurikulum Merdeka) ---
    fun saveSummativeAssessment(
        classroomId: String,
        classroomName: String,
        subject: String,
        title: String,
        category: SummativeCategory,
        kktpThreshold: Int,
        weightPercent: Int,
        dateIso: String
    ) {
        if (title.trim().isEmpty() || classroomId.isBlank()) {
            _statusMessage.value = "Judul asesmen sumatif dan kelas wajib diisi."
            return
        }
        val userId = (_sessionState.value as? SessionState.SignedIn)?.user?.id ?: "local"
        viewModelScope.launch {
            repository.saveSummativeAssessment(
                SummativeAssessment(
                    id = UUID.randomUUID().toString(),
                    ownerUserId = userId,
                    classroomId = classroomId,
                    classroomName = classroomName,
                    subject = subject.trim().ifBlank { "Umum" },
                    title = title.trim(),
                    category = category,
                    kktpThreshold = kktpThreshold.coerceIn(50, 100),
                    weightPercent = weightPercent.coerceIn(1, 100),
                    dateIso = dateIso.ifBlank { todayIso() },
                    createdAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Asesmen sumatif berhasil dibuat."
        }
    }

    fun deleteSummativeAssessment(id: String) {
        if (summativeAssessments.value.none { it.id == id }) {
            _statusMessage.value = "Akses ditolak: asesmen bukan milik akun Anda."
            return
        }
        viewModelScope.launch {
            repository.deleteSummativeAssessment(id)
            _statusMessage.value = "Asesmen sumatif dihapus."
        }
    }

    fun saveSummativeEntry(
        assessmentId: String,
        studentId: String,
        score: Int,
        descriptionNote: String
    ) {
        viewModelScope.launch {
            repository.saveSummativeEntry(
                SummativeEntry(
                    id = "${assessmentId}_$studentId",
                    assessmentId = assessmentId,
                    studentId = studentId,
                    score = score.coerceIn(0, 100),
                    descriptionNote = descriptionNote.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Nilai sumatif (${score.coerceIn(0, 100)}) disimpan."
        }
    }

    fun buildSummativeSummaries(classroomId: String): List<StudentSummativeSummary> {
        val classStudents = students.value.filter { it.classroomId == classroomId }
        val classAssessments = summativeAssessments.value.filter { it.classroomId == classroomId }
        val assessmentMap = classAssessments.associateBy { it.id }
        val entries = summativeEntries.value.filter { it.assessmentId in assessmentMap }
        val byStudent = entries.groupBy { it.studentId }

        return classStudents.map { student ->
            val list = byStudent[student.id].orEmpty()
            var weightedSum = 0.0
            var totalWeight = 0
            var achieved = 0
            for (entry in list) {
                val meta = assessmentMap[entry.assessmentId] ?: continue
                weightedSum += entry.score * meta.weightPercent
                totalWeight += meta.weightPercent
                if (entry.score >= meta.kktpThreshold) achieved++
            }
            val avg = if (totalWeight > 0) weightedSum / totalWeight else 0.0
            StudentSummativeSummary(
                student = student,
                assessmentCount = list.size,
                weightedAverage = avg,
                achievedCount = achieved
            )
        }
    }

    companion object {
        fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    class Factory(
        private val repository: TeacherSuiteRepository,
        private val profileStore: TeacherProfileStore,
        private val savedLoginVault: SavedLoginVault
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TeacherSuiteViewModel(repository, profileStore, savedLoginVault) as T
        }
    }
}
