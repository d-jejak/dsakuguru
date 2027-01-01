package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.AiQuotaHelper
import com.example.ai.AiQuotaLimitException
import com.example.ai.AiQuotaStatus
import com.example.ai.DailyAiQuotaPolicy
import com.example.ai.PerangkatAiService
import com.example.ai.TeacherDailyQuotaManager
import com.example.ai.TeacherDailyQuotaSummary
import com.example.data.AdminActivityMonitor
import com.example.data.PerangkatRepository
import com.example.data.local.TeacherProfileStore
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateState
import com.example.notification.AppNotificationHelper
import com.example.notification.NotificationPrefs
import com.example.notification.NotificationScheduler
import com.example.model.AiHealthCheckState
import com.example.model.AppThemeMode
import com.example.model.CurriculumData
import com.example.model.FeatureCategory
import com.example.model.FeatureType
import com.example.model.GenerationRequest
import com.example.model.JenjangPendidikan
import com.example.model.KelasJenjang
import com.example.model.PerangkatDocument
import com.example.model.PerangkatSpecificOptions
import com.example.model.SupabaseConnectionState
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.model.UserActivityItem
import com.example.model.UserActivityType
import com.example.util.ApkDownloadState
import com.example.util.InAppApkUpdater
import com.example.util.ProfilePhotoHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

private const val TAG = "PerangkatViewModel"

enum class MainTab {
    DASHBOARD,
    HOME,
    INDONESIA_MAP,
    ADMIN_MESSAGES,
    ARCHIVE,
    DATABASE
}

sealed interface AppDestination {
    data object MainTabs : AppDestination
    data class Generator(val featureType: FeatureType) : AppDestination
    data class DocumentDetail(val documentId: String) : AppDestination
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data object Loading : GenerationUiState
    data class Streaming(val text: String) : GenerationUiState
    data class Success(
        val document: PerangkatDocument,
        val statusMessage: String
    ) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
    data class QuotaLimited(val status: AiQuotaStatus) : GenerationUiState
}

data class GeneratorFormState(
    val featureType: FeatureType = FeatureType.PAKET_LENGKAP,
    val jenjang: JenjangPendidikan = JenjangPendidikan.SD,
    val kelas: KelasJenjang = KelasJenjang.KELAS_4,
    val mapel: String = CurriculumData.mapelSd.first(),
    val topik: String = CurriculumData.topikSuggestions(
        mapel = CurriculumData.mapelSd.first(),
        kelas = KelasJenjang.KELAS_4,
        semester = CurriculumData.semesterList.first()
    ).first(),
    val semester: String = CurriculumData.semesterList.first(),
    val alokasiWaktu: String = CurriculumData.alokasiWaktuFor(JenjangPendidikan.SD).first(),
    val modelPembelajaran: String = CurriculumData.modelPembelajaranList.first(),
    val catatanKhusus: String = "",
    val specificOptions: PerangkatSpecificOptions = PerangkatSpecificOptions()
)

class PerangkatViewModel(
    private val appContext: Context,
    private val aiService: PerangkatAiService,
    private val repository: PerangkatRepository,
    private val profileStore: TeacherProfileStore
) : ViewModel() {

    private val _activeTab = MutableStateFlow(MainTab.DASHBOARD)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.MainTabs)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _selectedJenjang = MutableStateFlow(JenjangPendidikan.SD)
    val selectedJenjang: StateFlow<JenjangPendidikan> = _selectedJenjang.asStateFlow()

    private val _selectedCategory = MutableStateFlow(FeatureCategory.SEMUA)
    val selectedCategory: StateFlow<FeatureCategory> = _selectedCategory.asStateFlow()

    private val _formState = MutableStateFlow(GeneratorFormState())
    val formState: StateFlow<GeneratorFormState> = _formState.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _aiQuotaStatus = MutableStateFlow<AiQuotaStatus?>(
        NotificationPrefs.loadActiveAiQuotaStatus(appContext)
    )
    val aiQuotaStatus: StateFlow<AiQuotaStatus?> = _aiQuotaStatus.asStateFlow()

    private val _aiHealthCheckState = MutableStateFlow<AiHealthCheckState>(AiHealthCheckState.Idle)
    val aiHealthCheckState: StateFlow<AiHealthCheckState> = _aiHealthCheckState.asStateFlow()

    private val _checkingAiModelId = MutableStateFlow<String?>(null)
    val checkingAiModelId: StateFlow<String?> = _checkingAiModelId.asStateFlow()

    private val _dailyQuotaPolicy = MutableStateFlow(TeacherDailyQuotaManager.loadPolicy(appContext))
    val dailyQuotaPolicy: StateFlow<DailyAiQuotaPolicy> = _dailyQuotaPolicy.asStateFlow()

    private val _isSavingQuotaPolicy = MutableStateFlow(false)
    val isSavingQuotaPolicy: StateFlow<Boolean> = _isSavingQuotaPolicy.asStateFlow()

    private val _dailyUsageRefreshTick = MutableStateFlow(0L)

    fun refreshDailyQuotaPolicyAndUsage() {
        viewModelScope.launch {
            val syncedPolicy = TeacherDailyQuotaManager.syncPolicyFromCloud(appContext)
            _dailyQuotaPolicy.value = syncedPolicy
            val user = _activeUser.value
            if (user != null) {
                TeacherDailyQuotaManager.syncTeacherUsageTodayFromCloud(appContext, user)
            }
            _dailyUsageRefreshTick.value = System.currentTimeMillis()
        }
    }

    fun saveGlobalDailyQuotaPolicy(defaultDailyLimit: Int, adminExempt: Boolean) {
        val actor = _activeUser.value ?: return
        if (_isSavingQuotaPolicy.value) return
        viewModelScope.launch {
            _isSavingQuotaPolicy.value = true
            val nextPolicy = _dailyQuotaPolicy.value.copy(
                defaultDailyLimit = defaultDailyLimit.coerceIn(
                    DailyAiQuotaPolicy.MIN_DAILY_LIMIT,
                    DailyAiQuotaPolicy.MAX_DAILY_LIMIT
                ),
                adminExempt = adminExempt
            )
            val result = TeacherDailyQuotaManager.savePolicyByAdmin(appContext, actor, nextPolicy)
            _isSavingQuotaPolicy.value = false
            result.onSuccess { (savedPolicy, msg) ->
                _dailyQuotaPolicy.value = savedPolicy
                _dailyUsageRefreshTick.value = System.currentTimeMillis()
                showMessage(msg)
            }.onFailure { err ->
                showMessage(err.message ?: "Gagal menyimpan pengaturan kuota harian AI.")
            }
        }
    }

    fun saveTeacherCustomDailyLimit(
        targetUserId: String,
        targetUserName: String,
        customLimitOrNull: Int?
    ) {
        val actor = _activeUser.value ?: return
        if (_isSavingQuotaPolicy.value) return
        viewModelScope.launch {
            _isSavingQuotaPolicy.value = true
            val current = _dailyQuotaPolicy.value
            val updatedOverrides = current.perUserLimits.toMutableMap()
            if (customLimitOrNull == null) {
                updatedOverrides.remove(targetUserId)
            } else {
                updatedOverrides[targetUserId] = customLimitOrNull
            }
            val nextPolicy = current.copy(perUserLimits = updatedOverrides)
            val result = TeacherDailyQuotaManager.savePolicyByAdmin(appContext, actor, nextPolicy)
            _isSavingQuotaPolicy.value = false
            result.onSuccess { (savedPolicy, _) ->
                _dailyQuotaPolicy.value = savedPolicy
                _dailyUsageRefreshTick.value = System.currentTimeMillis()
                val label = when (customLimitOrNull) {
                    null -> "mengikuti standar sekolah (${savedPolicy.defaultDailyLimit} dok/hari)"
                    DailyAiQuotaPolicy.UNLIMITED_OVERRIDE -> "tanpa batas harian"
                    else -> "$customLimitOrNull dokumen/hari"
                }
                showMessage("Kuota AI $targetUserName diatur menjadi $label.")
            }.onFailure { err ->
                showMessage(err.message ?: "Gagal mengatur kuota khusus guru.")
            }
        }
    }

    fun checkAiQuotaHealthNow() {
        if (_aiHealthCheckState.value is AiHealthCheckState.Checking || _checkingAiModelId.value != null) return
        viewModelScope.launch {
            _aiHealthCheckState.value = AiHealthCheckState.Checking
            val result = aiService.checkAiQuotaHealth()
            _aiHealthCheckState.value = result
            when (result) {
                is AiHealthCheckState.Limited -> {
                    NotificationPrefs.saveAiQuotaStatus(appContext, result.status)
                    _aiQuotaStatus.value = result.status
                    NotificationScheduler.scheduleAiQuotaReadyAlarm(appContext, result.status)
                    val resetLabel = AiQuotaHelper.formatLocalResetLabel(result.status.resetAtMillis)
                    showMessage(
                        if (result.status.isDailyLimit) {
                            "Kuota harian AI habis. Perkiraan aktif kembali $resetLabel."
                        } else {
                            "Limit sementara (per menit) tercapai. Aktif kembali $resetLabel."
                        }
                    )
                }
                is AiHealthCheckState.Available -> {
                    if (!result.primaryLimitedFallbackActive && _aiQuotaStatus.value != null) {
                        clearExpiredAiQuota()
                    }
                    showMessage("Cek Limit AI: ${result.modelLabel} (${result.latencyMs} ms).")
                }
                is AiHealthCheckState.Error -> {
                    showMessage(result.message)
                }
                else -> Unit
            }
        }
    }

    fun checkSingleAiModelNow(modelId: String) {
        if (_aiHealthCheckState.value is AiHealthCheckState.Checking || _checkingAiModelId.value != null) return
        viewModelScope.launch {
            val previousStatuses = when (val cur = _aiHealthCheckState.value) {
                is AiHealthCheckState.Available -> cur.modelStatuses
                is AiHealthCheckState.Limited -> cur.modelStatuses
                is AiHealthCheckState.Error -> cur.modelStatuses
                else -> emptyList()
            }
            _checkingAiModelId.value = modelId
            try {
                val result = aiService.checkSingleModelHealth(
                    modelId = modelId,
                    previousStatuses = previousStatuses
                )
                _aiHealthCheckState.value = result
                val probed = when (result) {
                    is AiHealthCheckState.Available -> result.modelStatuses.firstOrNull { it.modelId == modelId }
                    is AiHealthCheckState.Limited -> result.modelStatuses.firstOrNull { it.modelId == modelId }
                    is AiHealthCheckState.Error -> result.modelStatuses.firstOrNull { it.modelId == modelId }
                    else -> null
                }
                val label = probed?.roleLabel ?: modelId
                val statusText = when (probed?.state) {
                    com.example.model.AiModelProbeState.AVAILABLE ->
                        "Aktif (${probed.latencyMs ?: 1L} ms)"
                    com.example.model.AiModelProbeState.LIMITED -> "Limit sementara"
                    com.example.model.AiModelProbeState.ERROR -> "Gangguan / lambat"
                    else -> "Selesai"
                }
                showMessage("Cek $label ($modelId): $statusText.")
            } finally {
                _checkingAiModelId.value = null
            }
        }
    }

    fun refreshAiQuotaStatus() {
        val active = NotificationPrefs.loadActiveAiQuotaStatus(appContext)
        _aiQuotaStatus.value = active
        if (active == null && _generationState.value is GenerationUiState.QuotaLimited) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun clearExpiredAiQuota() {
        NotificationPrefs.clearAiQuotaStatus(appContext)
        NotificationScheduler.cancelAiQuotaReadyAlarm(appContext)
        _aiQuotaStatus.value = null
        if (_generationState.value is GenerationUiState.QuotaLimited) {
            _generationState.value = GenerationUiState.Idle
        }
        if (_aiHealthCheckState.value is AiHealthCheckState.Limited) {
            _aiHealthCheckState.value = AiHealthCheckState.Idle
        }
    }

    private val _archiveQuery = MutableStateFlow("")
    val archiveQuery: StateFlow<String> = _archiveQuery.asStateFlow()

    private val _archiveTypeFilter = MutableStateFlow<FeatureType?>(null)
    val archiveTypeFilter: StateFlow<FeatureType?> = _archiveTypeFilter.asStateFlow()

    private val _supabaseState = MutableStateFlow<SupabaseConnectionState>(
        if (repository.isSupabaseConfigured) SupabaseConnectionState.Checking
        else SupabaseConnectionState.NotConfigured
    )
    val supabaseState: StateFlow<SupabaseConnectionState> = _supabaseState.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncedAt = MutableStateFlow<Long?>(null)
    val lastSyncedAt: StateFlow<Long?> = _lastSyncedAt.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val appUpdateState: StateFlow<AppUpdateState> = _appUpdateState.asStateFlow()

    private val _apkDownloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val apkDownloadState: StateFlow<ApkDownloadState> = _apkDownloadState.asStateFlow()

    private var apkDownloadJob: Job? = null

    val githubUpdateRepo: StateFlow<String> = profileStore.githubUpdateRepoFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BuildConfig.GITHUB_UPDATE_REPO
        )

    val themeMode: StateFlow<AppThemeMode> = profileStore.themeModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppThemeMode.LIGHT
        )

    val autoSyncEnabled: StateFlow<Boolean> = profileStore.autoSyncEnabledFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = true
        )

    private val _activeUser = MutableStateFlow<UserAccount?>(null)
    private val _photoPathOverrides = MutableStateFlow<Map<String, String?>>(emptyMap())

    fun setActiveUser(user: UserAccount?) {
        val previousId = _activeUser.value?.id
        _activeUser.value = user
        if (user != null && previousId != user.id) {
            // Always land on Dashboard first when opening the app or signing in
            _activeTab.value = MainTab.DASHBOARD
            _destination.value = AppDestination.MainTabs
            viewModelScope.launch {
                val persisted = withContext(Dispatchers.IO) {
                    profileStore.resolveUserPhotoPathNow(user.id, user.email)
                }
                if (persisted != null) {
                    val emailKey = ProfilePhotoHelper.normalizeEmailKey(user.email)
                    _photoPathOverrides.update { current ->
                        val updated = current.toMutableMap()
                        updated[user.id] = persisted
                        if (emailKey.isNotBlank()) updated[emailKey] = persisted
                        updated
                    }
                }
            }
            refreshDailyQuotaPolicyAndUsage()
            triggerAutoSyncIfEnabled(force = true)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val userPhotoPath: StateFlow<String?> = _activeUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(null)
            } else {
                val emailKey = ProfilePhotoHelper.normalizeEmailKey(user.email)
                combine(
                    profileStore.userPhotoPathFlow(user.id, user.email),
                    _photoPathOverrides
                ) { storedPath, overrides ->
                    val overridePath = when {
                        overrides.containsKey(user.id) -> overrides[user.id]
                        emailKey.isNotBlank() && overrides.containsKey(emailKey) -> overrides[emailKey]
                        else -> null
                    }
                    when {
                        ProfilePhotoHelper.isValidAvatarFile(overridePath) -> overridePath
                        ProfilePhotoHelper.isValidAvatarFile(storedPath) -> storedPath
                        else -> null
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    fun updateUserPhotoFromUri(
        context: Context,
        userId: String,
        uri: Uri,
        userEmail: String = ""
    ) {
        viewModelScope.launch {
            val resolvedEmail = userEmail.ifBlank { _activeUser.value?.email.orEmpty() }
            val savedPath = withContext(Dispatchers.IO) {
                ProfilePhotoHelper.saveProfilePhotoFromUri(
                    context = context.applicationContext,
                    userId = userId,
                    uri = uri,
                    userEmail = resolvedEmail
                )
            }
            if (savedPath != null) {
                val emailKey = ProfilePhotoHelper.normalizeEmailKey(resolvedEmail)
                _photoPathOverrides.update { current ->
                    val updated = current.toMutableMap()
                    updated[userId] = savedPath
                    if (emailKey.isNotBlank()) updated[emailKey] = savedPath
                    updated
                }
                profileStore.saveUserPhotoPath(userId, savedPath, resolvedEmail)
                showMessage("Foto profil berhasil diperbarui.")
            } else {
                showMessage("Gagal memuat foto profil. Coba pilih foto lain (JPG/PNG).")
            }
        }
    }

    fun updateUserPhotoPath(userId: String, photoPath: String?, userEmail: String = "") {
        viewModelScope.launch {
            val resolvedEmail = userEmail.ifBlank { _activeUser.value?.email.orEmpty() }
            val emailKey = ProfilePhotoHelper.normalizeEmailKey(resolvedEmail)
            _photoPathOverrides.update { current ->
                val updated = current.toMutableMap()
                updated[userId] = photoPath
                if (emailKey.isNotBlank()) updated[emailKey] = photoPath
                updated
            }
            profileStore.saveUserPhotoPath(userId, photoPath, resolvedEmail)
            showMessage(
                if (photoPath != null) "Foto profil berhasil diperbarui." else "Foto profil dihapus."
            )
        }
    }

    val teacherProfile: StateFlow<TeacherProfile> = profileStore.profileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TeacherProfile()
        )

    // Strict isolation by account ID (ownerUserId) — immune to name, degree, or school edits.
    val allDocuments: StateFlow<List<PerangkatDocument>> = combine(
        repository.documentsFlow,
        _activeUser
    ) { docs, user ->
        val uid = user?.id?.trim().orEmpty()
        if (uid.isBlank()) {
            emptyList()
        } else {
            docs.filter { it.ownerUserId.trim() == uid }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val teacherDailyQuota: StateFlow<TeacherDailyQuotaSummary> = combine(
        _activeUser,
        _dailyQuotaPolicy,
        allDocuments,
        _dailyUsageRefreshTick
    ) { user, policy, docs, _ ->
        val startOfToday = TeacherDailyQuotaManager.startOfTodayLocalMillis()
        val roomTodayCount = docs.count { it.createdAt >= startOfToday }
        TeacherDailyQuotaManager.buildSummary(
            context = appContext,
            user = user,
            policy = policy,
            roomDocsCreatedToday = roomTodayCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TeacherDailyQuotaSummary()
    )

    val filteredDocuments: StateFlow<List<PerangkatDocument>> = combine(
        allDocuments,
        _archiveQuery,
        _archiveTypeFilter
    ) { docs, query, filter ->
        val cleanQuery = query.trim().lowercase()
        docs.filter { doc ->
            val matchesType = filter == null || doc.featureType == filter
            val matchesQuery = cleanQuery.isEmpty() ||
                doc.judul.lowercase().contains(cleanQuery) ||
                doc.topik.lowercase().contains(cleanQuery) ||
                doc.mapel.lowercase().contains(cleanQuery) ||
                doc.kelas.lowercase().contains(cleanQuery) ||
                doc.fase.lowercase().contains(cleanQuery)
            matchesType && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    private var activeGenerationJob: Job? = null
    private var lastAutoSyncAttemptMs: Long = 0L

    init {
        viewModelScope.launch {
            val savedProfile = profileStore.profileFlow.first()
            applyJenjangSelection(savedProfile.defaultJenjang, persist = false)
            val isAuto = profileStore.autoSyncEnabledFlow.first()
            if (repository.isSupabaseConfigured) {
                delay(350L)
                checkSupabaseConnection(autoSync = isAuto)
            }
            val savedRepo = profileStore.githubUpdateRepoFlow.first()
            if (savedRepo.isNotBlank()) {
                delay(850L)
                checkForAppUpdate(silent = true, repoOverride = savedRepo)
            } else {
                _appUpdateState.value = AppUpdateState.NotConfigured
            }
        }
        startPeriodicAutoSync()
    }

    private fun startPeriodicAutoSync() {
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                if (autoSyncEnabled.value && repository.isSupabaseConfigured && !_isSyncing.value) {
                    syncSupabase(silent = true)
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
        _destination.value = AppDestination.MainTabs
        if (tab == MainTab.ARCHIVE) {
            triggerAutoSyncIfEnabled()
        }
    }

    fun selectCategory(category: FeatureCategory) {
        _selectedCategory.value = category
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            profileStore.saveThemeMode(mode)
        }
    }

    fun toggleDayNightMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(next)
        showMessage(if (next == AppThemeMode.DARK) "Mode Malam diaktifkan" else "Mode Siang diaktifkan")
    }

    fun selectJenjang(jenjang: JenjangPendidikan) {
        applyJenjangSelection(jenjang, persist = true)
    }

    private fun applyJenjangSelection(jenjang: JenjangPendidikan, persist: Boolean) {
        _selectedJenjang.value = jenjang
        val defaultKelas = when (jenjang) {
            JenjangPendidikan.SD -> KelasJenjang.KELAS_4
            JenjangPendidikan.SMP -> KelasJenjang.KELAS_7
            JenjangPendidikan.SMA -> KelasJenjang.KELAS_10
            JenjangPendidikan.SMK -> KelasJenjang.KELAS_10_SMK
        }
        val mapelList = teacherProfile.value.resolvedSubjects(jenjang)
            .ifEmpty { CurriculumData.mataPelajaranFor(jenjang) }
        val defaultMapel = mapelList.first()
        val defaultAlokasi = CurriculumData.alokasiWaktuFor(jenjang).first()

        _formState.update { current ->
            if (current.jenjang == jenjang) {
                current
            } else {
                val defaultTopik = CurriculumData.topikSuggestions(
                    mapel = defaultMapel,
                    kelas = defaultKelas,
                    semester = current.semester,
                    featureType = current.featureType,
                    temaP5 = current.specificOptions.temaP5
                ).first()
                current.copy(
                    jenjang = jenjang,
                    kelas = defaultKelas,
                    mapel = defaultMapel,
                    alokasiWaktu = defaultAlokasi,
                    topik = defaultTopik
                )
            }
        }

        if (persist) {
            viewModelScope.launch {
                profileStore.saveDefaultJenjang(jenjang)
            }
        }
    }

    fun openFeatureGenerator(featureType: FeatureType, initialTopic: String? = null) {
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
        val activeJenjang = _selectedJenjang.value
        _formState.update { current ->
            val alignedKelas = if (current.kelas.jenjang == activeJenjang) {
                current.kelas
            } else {
                when (activeJenjang) {
                    JenjangPendidikan.SD -> KelasJenjang.KELAS_4
                    JenjangPendidikan.SMP -> KelasJenjang.KELAS_7
                    JenjangPendidikan.SMA -> KelasJenjang.KELAS_10
                    JenjangPendidikan.SMK -> KelasJenjang.KELAS_10_SMK
                }
            }
            val mapels = when {
                featureType.isBkFeature -> CurriculumData.bidangBkFor(featureType)
                featureType.isPrincipalFeature -> CurriculumData.sasaranKepsekList
                else -> teacherProfile.value.resolvedSubjects(activeJenjang)
                    .ifEmpty { CurriculumData.mataPelajaranFor(activeJenjang) }
            }
            val alignedMapel = if (current.mapel in mapels) current.mapel else mapels.first()
            val alokasiOptions = CurriculumData.alokasiWaktuFor(activeJenjang)
            val alignedAlokasi = when {
                featureType.isBkFeature -> current.specificOptions.bkAlokasiLayanan
                featureType.isPrincipalFeature -> "Tahun Ajaran Aktif"
                current.alokasiWaktu in alokasiOptions -> current.alokasiWaktu
                else -> alokasiOptions.first()
            }
            val availableTopics = CurriculumData.topikSuggestions(
                mapel = alignedMapel,
                kelas = alignedKelas,
                semester = current.semester,
                featureType = featureType,
                temaP5 = current.specificOptions.temaP5
            )
            val alignedTopik = when {
                !initialTopic.isNullOrBlank() -> initialTopic
                current.topik in availableTopics -> current.topik
                else -> availableTopics.first()
            }
            current.copy(
                featureType = featureType,
                jenjang = activeJenjang,
                kelas = alignedKelas,
                mapel = alignedMapel,
                alokasiWaktu = alignedAlokasi,
                topik = alignedTopik
            )
        }
        _destination.value = AppDestination.Generator(featureType)
    }

    fun openDocumentDetail(documentId: String) {
        _destination.value = AppDestination.DocumentDetail(documentId)
    }

    fun navigateBack(): Boolean {
        return when (_destination.value) {
            is AppDestination.MainTabs -> false
            is AppDestination.Generator -> {
                activeGenerationJob?.cancel()
                _destination.value = AppDestination.MainTabs
                true
            }
            is AppDestination.DocumentDetail -> {
                _destination.value = AppDestination.MainTabs
                true
            }
        }
    }

    fun updateKelas(kelas: KelasJenjang) {
        _formState.update { current ->
            val suggestions = CurriculumData.topikSuggestions(
                mapel = current.mapel,
                kelas = kelas,
                semester = current.semester,
                featureType = current.featureType,
                temaP5 = current.specificOptions.temaP5
            )
            val suggestedOpsiPg = when (kelas) {
                KelasJenjang.KELAS_1, KelasJenjang.KELAS_2, KelasJenjang.KELAS_3 -> "3 Opsi (A–C)"
                KelasJenjang.KELAS_10, KelasJenjang.KELAS_11, KelasJenjang.KELAS_12,
                KelasJenjang.KELAS_10_SMK, KelasJenjang.KELAS_11_SMK, KelasJenjang.KELAS_12_SMK -> "5 Opsi (A–E)"
                else -> "4 Opsi (A–D)"
            }
            current.copy(
                jenjang = kelas.jenjang,
                kelas = kelas,
                topik = suggestions.first(),
                specificOptions = current.specificOptions.copy(jumlahOpsiPg = suggestedOpsiPg)
            )
        }
    }

    fun updateMapel(mapel: String) {
        _formState.update { current ->
            val suggestion = CurriculumData.topikSuggestions(
                mapel = mapel,
                kelas = current.kelas,
                semester = current.semester,
                featureType = current.featureType,
                temaP5 = current.specificOptions.temaP5
            ).first()
            current.copy(mapel = mapel, topik = suggestion)
        }
    }

    fun updateTopik(topik: String) {
        _formState.update { it.copy(topik = topik) }
    }

    fun updateSemester(semester: String) {
        _formState.update { current ->
            val suggestion = CurriculumData.topikSuggestions(
                mapel = current.mapel,
                kelas = current.kelas,
                semester = semester,
                featureType = current.featureType,
                temaP5 = current.specificOptions.temaP5
            ).first()
            current.copy(semester = semester, topik = suggestion)
        }
    }

    fun updateAlokasiWaktu(alokasiWaktu: String) {
        _formState.update { it.copy(alokasiWaktu = alokasiWaktu) }
    }

    fun updateModelPembelajaran(model: String) {
        _formState.update { it.copy(modelPembelajaran = model) }
    }

    fun updateCatatanKhusus(catatan: String) {
        _formState.update { it.copy(catatanKhusus = catatan) }
    }

    fun updateSpecificOptions(transform: (PerangkatSpecificOptions) -> PerangkatSpecificOptions) {
        _formState.update { current ->
            val updatedOpts = transform(current.specificOptions)
            val nextTopik = if (
                current.featureType == FeatureType.MODUL_P5 &&
                updatedOpts.temaP5 != current.specificOptions.temaP5
            ) {
                CurriculumData.topikSuggestions(
                    mapel = current.mapel,
                    kelas = current.kelas,
                    semester = current.semester,
                    featureType = current.featureType,
                    temaP5 = updatedOpts.temaP5
                ).first()
            } else {
                current.topik
            }
            current.copy(specificOptions = updatedOpts, topik = nextTopik)
        }
    }

    fun resetGeneration() {
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
    }

    fun generateNow() {
        val form = _formState.value
        val cleanTopik = form.topik.trim()
        if (cleanTopik.isEmpty()) {
            _generationState.value = GenerationUiState.Error(
                "Silakan isi Topik / Materi Pokok terlebih dahulu."
            )
            return
        }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading

            // Refresh latest Admin quota policy & teacher's daily usage from Cloud (fast 3s cap)
            val currentActor = _activeUser.value
            val latestPolicy = withTimeoutOrNull(3_000L) {
                TeacherDailyQuotaManager.syncPolicyFromCloud(appContext)
            } ?: _dailyQuotaPolicy.value
            _dailyQuotaPolicy.value = latestPolicy

            if (currentActor != null) {
                withTimeoutOrNull(3_000L) {
                    TeacherDailyQuotaManager.syncTeacherUsageTodayFromCloud(appContext, currentActor)
                }
            }
            val startOfToday = TeacherDailyQuotaManager.startOfTodayLocalMillis()
            val roomDocsToday = allDocuments.value.count { it.createdAt >= startOfToday }
            val quotaSummary = TeacherDailyQuotaManager.buildSummary(
                context = appContext,
                user = currentActor,
                policy = latestPolicy,
                roomDocsCreatedToday = roomDocsToday
            )
            _dailyUsageRefreshTick.value = System.currentTimeMillis()

            if (quotaSummary.isExhausted) {
                val limitMsg = "Kuota generate harian Anda (${quotaSummary.usedToday}/${quotaSummary.dailyLimit} dokumen) sudah habis hari ini. Kuota akan otomatis pulih besok pukul 00.00 atau hubungi Admin untuk penyesuaian."
                _generationState.value = GenerationUiState.Error(limitMsg)
                showMessage("Kuota harian AI Anda (${quotaSummary.dailyLimit} dok/hari) sudah tercapai.")
                return@launch
            }

            val profile = teacherProfile.value
            val opts = form.specificOptions
            val effectiveSemester = when {
                form.featureType == FeatureType.PROTA -> "Semester 1 & 2 (1 Tahun Ajaran)"
                form.featureType == FeatureType.SILABUS -> opts.cakupanSilabus
                form.featureType == FeatureType.ATP || form.featureType == FeatureType.CP_TP_ATP -> opts.cakupanAtp
                form.featureType == FeatureType.BK_PROTA_PROSEM -> opts.bkCakupanProgram
                form.featureType == FeatureType.BK_SOP -> "Standar Mutu BK (${profile.tahunAjaran})"
                form.featureType == FeatureType.BK_ADMINISTRASI_SURAT -> opts.bkSifatSurat
                form.featureType == FeatureType.BK_JURNAL_AGENDA || form.featureType == FeatureType.BK_LAPORAN_LAYANAN -> opts.bkPeriodeRekap
                form.featureType == FeatureType.KS_RKT_RKJM ||
                    form.featureType == FeatureType.KS_KOSP ||
                    form.featureType == FeatureType.KS_RKAS_BOS ||
                    (form.featureType == FeatureType.KS_KALENDER_AGENDA && opts.ksCakupanKalender.contains("1 Tahun")) -> "Tahun Ajaran ${profile.tahunAjaran}"
                form.featureType == FeatureType.KS_SOP_SEKOLAH -> "SOP Mutu (${profile.tahunAjaran})"
                form.featureType == FeatureType.KS_PERATURAN_SEKOLAH -> "Regulasi Sekolah (${profile.tahunAjaran})"
                form.featureType == FeatureType.KS_SURAT_DINAS -> opts.ksSifatSurat
                form.featureType == FeatureType.KS_MOU_KEMITRAAN -> opts.ksMitra
                form.featureType == FeatureType.KS_PIDATO_SAMBUTAN -> opts.ksDurasiPidato
                else -> form.semester
            }
            val effectiveAlokasi = when {
                form.featureType == FeatureType.SOAL -> "${opts.jumlahSoal} Soal • ${opts.jenisAsesmen}"
                form.featureType == FeatureType.PROTA -> "${opts.jpPerMinggu} (${opts.mingguEfektifTahunan})"
                form.featureType == FeatureType.PROSEM -> "${opts.jpPerMinggu} (${opts.mingguEfektifSemester})"
                form.featureType == FeatureType.CP -> opts.cakupanCp
                form.featureType == FeatureType.TP -> "${opts.jumlahTpTarget} • ${opts.orientasiTp}"
                form.featureType == FeatureType.ATP -> "${opts.cakupanAtp} • ${opts.jpPerMinggu}"
                form.featureType == FeatureType.CP_TP_ATP -> "${opts.cakupanAtp} • ${opts.jumlahTpTarget}"
                form.featureType == FeatureType.KKTP -> "${opts.pendekatanKktp} • ${opts.batasTuntasKktp}"
                form.featureType == FeatureType.LKPD -> "${form.alokasiWaktu} • ${opts.formatLkpd}"
                form.featureType == FeatureType.MODUL_P5 -> "${opts.durasiP5} • ${opts.temaP5}"
                form.featureType == FeatureType.BAHAN_AJAR -> "${opts.kedalamanBahanAjar} • ${opts.gayaBahanAjar}"
                form.featureType == FeatureType.RUBRIK_ASESMEN -> "${opts.jenisRubrik} • ${opts.skalaRubrik}"
                form.featureType == FeatureType.REMEDIAL_PENGAYAAN -> opts.fokusRemedial
                form.featureType == FeatureType.DESKRIPSI_RAPOR -> "${opts.gayaBahasaRapor} • ${opts.variasiRapor}"
                form.featureType == FeatureType.BK_RPL_KLASIKAL -> "${opts.bkAlokasiLayanan} • ${opts.bkFungsiLayanan}"
                form.featureType == FeatureType.BK_BIMBINGAN_KELOMPOK -> "${opts.bkFormatKelompok} • ${opts.bkAlokasiLayanan}"
                form.featureType == FeatureType.BK_KONSELING_INDIVIDU -> "${opts.bkPendekatanKonseling} • ${opts.bkUrgensiKasus}"
                form.featureType == FeatureType.BK_KONSELING_KELOMPOK -> "${opts.bkJumlahAnggotaKelompok} • ${opts.bkPendekatanKonseling}"
                form.featureType == FeatureType.BK_AKPD_ASESMEN -> "${opts.bkJumlahButirAsesmen} Butir • ${opts.bkSkalaAsesmen}"
                form.featureType == FeatureType.BK_PEMINATAN_KARIER -> opts.bkFokusPeminatan
                form.featureType == FeatureType.BK_PROTA_PROSEM -> opts.bkCakupanProgram
                form.featureType == FeatureType.BK_MATERI_LAYANAN -> "${opts.bkFormatMateri} • ${opts.bkGayaMateri}"
                form.featureType == FeatureType.BK_LKPD_ICE_BREAKING -> opts.bkFokusLkpdIce
                form.featureType == FeatureType.BK_JURNAL_AGENDA -> "${opts.bkJenisJurnal} • ${opts.bkPeriodeRekap}"
                form.featureType == FeatureType.BK_HOME_VISIT -> opts.bkAlasanHomeVisit
                form.featureType == FeatureType.BK_CATATAN_ANEKDOT -> "${opts.bkLokasiAnekdot} • ${opts.bkPeriodeRekap}"
                form.featureType == FeatureType.BK_ADMINISTRASI_SURAT -> "${opts.bkJenisSurat} • ${opts.bkSifatSurat}"
                form.featureType == FeatureType.BK_EVALUASI_UCA -> "${opts.bkJenisEvaluasiUca} • ${opts.bkSkalaAsesmen}"
                form.featureType == FeatureType.BK_LAPORAN_LAYANAN -> "${opts.bkPeriodeRekap} • ${opts.bkFormatLaporan}"
                form.featureType == FeatureType.BK_SOP -> "SOP BK • ${form.mapel}"
                form.featureType == FeatureType.KS_RKT_RKJM -> "${opts.ksJenisRkt} • ${opts.ksSumberDana}"
                form.featureType == FeatureType.KS_KOSP -> "${opts.ksBagianKosp} • ${opts.ksFokusKosp}"
                form.featureType == FeatureType.KS_RKAS_BOS -> "${opts.ksJenisRkas} • ${opts.ksSumberDana}"
                form.featureType == FeatureType.KS_SUPERVISI_AKADEMIK -> "${opts.ksTahapSupervisi} • ${opts.ksSkalaPenilaian}"
                form.featureType == FeatureType.KS_SUPERVISI_TENDIK -> "${opts.ksUnitTendik} • ${opts.ksSkalaPenilaian}"
                form.featureType == FeatureType.KS_EVALUASI_PKG -> "${opts.ksJenisPkg} • ${opts.ksPeriodeEvaluasi}"
                form.featureType == FeatureType.KS_SK_PEMBAGIAN_TUGAS -> opts.ksJenisSk
                form.featureType == FeatureType.KS_SURAT_DINAS -> "${opts.ksJenisSurat} • ${opts.ksSifatSurat}"
                form.featureType == FeatureType.KS_NOTULEN_RAPAT -> "${opts.ksJenisRapat} • ${opts.ksFormatNotulen}"
                form.featureType == FeatureType.KS_SOP_SEKOLAH -> "SOP Sekolah • ${form.mapel}"
                form.featureType == FeatureType.KS_PERATURAN_SEKOLAH -> "${opts.ksJenisPeraturan} • ${opts.ksPendekatanPeraturan}"
                form.featureType == FeatureType.KS_AKREDITASI_EDS -> "${opts.ksJenisAkreditasi} • ${opts.ksKomponenAkreditasi}"
                form.featureType == FeatureType.KS_KALENDER_AGENDA -> "${opts.ksJenisKalender} • ${opts.ksCakupanKalender}"
                form.featureType == FeatureType.KS_SARPRAS_ASET -> "${opts.ksJenisSarpras} • ${opts.ksKategoriAset}"
                form.featureType == FeatureType.KS_KEPEGAWAIAN_GTK -> "${opts.ksJenisGtk} • ${opts.ksFokusGtk}"
                form.featureType == FeatureType.KS_PROPOSAL_LPJ -> "${opts.ksJenisProposal} • ${opts.ksSkalaKegiatan}"
                form.featureType == FeatureType.KS_MOU_KEMITRAAN -> "${opts.ksJenisMou} • ${opts.ksMitra}"
                form.featureType == FeatureType.KS_PIDATO_SAMBUTAN -> "${opts.ksJenisPidato} • ${opts.ksDurasiPidato}"
                form.featureType.isPrincipalFeature -> "Dokumen Kepsek • ${form.mapel}"
                else -> form.alokasiWaktu
            }
            val request = GenerationRequest(
                featureType = form.featureType,
                jenjang = form.jenjang,
                kelas = form.kelas,
                mapel = form.mapel,
                topik = cleanTopik,
                semester = effectiveSemester,
                alokasiWaktu = effectiveAlokasi,
                modelPembelajaran = form.modelPembelajaran,
                catatanKhusus = form.catatanKhusus.trim(),
                teacherProfile = profile,
                specificOptions = opts
            )

            try {
                val fullContent = aiService.generatePerangkatStreaming(
                    request = request,
                    onReset = {
                        _generationState.value = GenerationUiState.Loading
                    },
                    onChunk = { accumulated ->
                        _generationState.value = GenerationUiState.Streaming(accumulated)
                    }
                )

                if (fullContent.isBlank()) {
                    _generationState.value = GenerationUiState.Error(
                        "AI mengembalikan respons kosong. Silakan coba lagi."
                    )
                    return@launch
                }

                // Clear any prior quota cooldown since generation succeeded
                if (_aiQuotaStatus.value != null) {
                    clearExpiredAiQuota()
                }

                val docTitle = "${form.featureType.shortLabel} ${form.mapel} ${form.kelas.label} - $cleanTopik"
                val newDoc = PerangkatDocument(
                    id = UUID.randomUUID().toString(),
                    featureType = form.featureType,
                    judul = docTitle,
                    kelas = form.kelas.label,
                    fase = form.kelas.fase,
                    mapel = form.mapel,
                    semester = effectiveSemester,
                    topik = cleanTopik,
                    alokasiWaktu = effectiveAlokasi,
                    konten = fullContent,
                    namaGuru = _activeUser.value?.fullName?.trim()?.ifBlank { null } ?: profile.namaGuru.trim(),
                    namaSekolah = _activeUser.value?.schoolName?.trim()?.ifBlank { null } ?: profile.namaSekolah.trim(),
                    createdAt = System.currentTimeMillis(),
                    syncedToSupabase = false,
                    ownerUserId = _activeUser.value?.id.orEmpty().trim()
                )

                val (savedDoc, statusMsg) = repository.saveDocument(newDoc)
                if (savedDoc.syncedToSupabase) {
                    _lastSyncedAt.value = System.currentTimeMillis()
                    _supabaseState.value = SupabaseConnectionState.Connected("Tersinkron otomatis ke Database")
                }

                // Increment monotonic per-teacher daily usage counter
                val actor = _activeUser.value
                if (actor != null) {
                    TeacherDailyQuotaManager.recordSuccessfulGeneration(appContext, actor.id)
                    _dailyUsageRefreshTick.value = System.currentTimeMillis()
                }

                _generationState.value = GenerationUiState.Success(
                    document = savedDoc,
                    statusMessage = statusMsg
                )
                showMessage(statusMsg)

                // Record real-time AI generation activity for Admin Monitor
                viewModelScope.launch {
                    AdminActivityMonitor.recordActivity(
                        UserActivityItem(
                            id = "ai_log_${savedDoc.id}",
                            userId = actor?.id ?: profile.namaGuru.trim().lowercase(),
                            userName = actor?.fullName ?: profile.namaGuru.ifBlank { "Guru" },
                            userEmail = actor?.email.orEmpty(),
                            schoolName = actor?.schoolName?.ifBlank { profile.namaSekolah } ?: profile.namaSekolah,
                            type = UserActivityType.GENERATE_AI,
                            title = "Generate ${form.featureType.shortLabel}: ${form.mapel}",
                            detail = "${form.kelas.label} • $cleanTopik",
                            createdAt = savedDoc.createdAt
                        )
                    )
                }
            } catch (e: AiQuotaLimitException) {
                Log.w(TAG, "AI quota/rate limit reached; reset at ${e.status.resetAtMillis}", e)
                NotificationPrefs.saveAiQuotaStatus(appContext, e.status)
                _aiQuotaStatus.value = e.status
                AppNotificationHelper.showAiQuotaLimitHitNotification(appContext, e.status)
                NotificationScheduler.scheduleAiQuotaReadyAlarm(appContext, e.status)
                _generationState.value = GenerationUiState.QuotaLimited(e.status)
                val resetLabel = AiQuotaHelper.formatLocalResetLabel(e.status.resetAtMillis)
                showMessage("Limit Asisten AI tercapai. Aktif kembali sekitar $resetLabel.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out after fallback", e)
                _generationState.value = GenerationUiState.Error(
                    "Waktu pembuatan dokumen habis. Periksa koneksi internet dan coba lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Gagal membuat perangkat pembelajaran."
                )
            }
        }
    }

    fun updateArchiveQuery(query: String) {
        _archiveQuery.value = query
    }

    fun updateArchiveTypeFilter(type: FeatureType?) {
        _archiveTypeFilter.value = type
    }

    fun deleteDocument(id: String) {
        viewModelScope.launch {
            val message = repository.deleteDocument(id)
            showMessage(message)
            val currentDest = _destination.value
            if (currentDest is AppDestination.DocumentDetail && currentDest.documentId == id) {
                _destination.value = AppDestination.MainTabs
            }
        }
    }

    fun saveTeacherProfile(profile: TeacherProfile) {
        viewModelScope.launch {
            profileStore.saveProfile(profile)
            applyJenjangSelection(profile.defaultJenjang, persist = false)
            showMessage("Profil guru & sekolah berhasil disimpan.")
        }
    }

    fun checkSupabaseConnection(autoSync: Boolean = false) {
        viewModelScope.launch {
            if (!repository.isSupabaseConfigured) {
                _supabaseState.value = SupabaseConnectionState.NotConfigured
                return@launch
            }
            _supabaseState.value = SupabaseConnectionState.Checking
            val state = repository.testSupabaseConnection()
            _supabaseState.value = state
            if (autoSync && state is SupabaseConnectionState.Connected) {
                syncSupabase(silent = true)
            }
        }
    }

    fun toggleAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            profileStore.saveAutoSyncEnabled(enabled)
            if (enabled) {
                if (repository.isSupabaseConfigured) {
                    showMessage("Sinkron otomatis diaktifkan, menyinkronkan...")
                    syncSupabase(silent = false)
                } else {
                    showMessage("Sinkron otomatis aktif (lengkapi Secrets Database agar terhubung).")
                }
            } else {
                showMessage("Sinkron otomatis dimatikan. Anda tetap bisa sinkron manual kapan saja.")
            }
        }
    }

    fun triggerAutoSyncIfEnabled(force: Boolean = false) {
        if (!repository.isSupabaseConfigured || !autoSyncEnabled.value || _isSyncing.value) return
        val now = System.currentTimeMillis()
        if (!force && now - lastAutoSyncAttemptMs < 15_000L) return
        lastAutoSyncAttemptMs = now
        syncSupabase(silent = true)
    }

    fun syncSupabase(silent: Boolean = false) {
        viewModelScope.launch {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            lastAutoSyncAttemptMs = System.currentTimeMillis()
            val result = try {
                repository.syncWithSupabase(ownerUserId = _activeUser.value?.id.orEmpty())
            } finally {
                _isSyncing.value = false
            }
            if (result.success) {
                _lastSyncedAt.value = System.currentTimeMillis()
                _supabaseState.value = SupabaseConnectionState.Connected(result.message)
            } else if (repository.isSupabaseConfigured) {
                _supabaseState.value = SupabaseConnectionState.Error(result.message)
            } else {
                _supabaseState.value = SupabaseConnectionState.NotConfigured
            }
            if (!silent) {
                showMessage(result.message)
            }
        }
    }

    fun saveGithubUpdateRepo(rawInput: String) {
        viewModelScope.launch {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) {
                profileStore.saveGithubUpdateRepo("")
                val fallback = BuildConfig.GITHUB_UPDATE_REPO
                if (fallback.isBlank()) {
                    _appUpdateState.value = AppUpdateState.NotConfigured
                    showMessage("Repositori GitHub dikosongkan.")
                } else {
                    showMessage("Menggunakan repositori bawaan ($fallback).")
                    checkForAppUpdate(silent = false, repoOverride = fallback)
                }
                return@launch
            }

            val normalized = AppUpdateChecker.normalizeGithubRepo(trimmed)
            if (normalized == null) {
                showMessage("Format repositori tidak valid. Gunakan contoh: namauser/dsaku-guru")
                return@launch
            }
            profileStore.saveGithubUpdateRepo(normalized)
            showMessage("Repositori GitHub ($normalized) disimpan. Mengecek pembaruan...")
            checkForAppUpdate(silent = false, repoOverride = normalized)
        }
    }

    fun checkForAppUpdate(silent: Boolean = false, repoOverride: String? = null) {
        viewModelScope.launch {
            val repo = (repoOverride ?: profileStore.githubUpdateRepoFlow.first()).trim()
            if (repo.isBlank()) {
                _appUpdateState.value = AppUpdateState.NotConfigured
                if (!silent) {
                    showMessage("Isi alamat repositori GitHub terlebih dahulu (contoh: user/dsaku-guru).")
                }
                return@launch
            }
            _appUpdateState.value = AppUpdateState.Checking
            val result = AppUpdateChecker.checkLatestRelease(
                rawRepo = repo,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            _appUpdateState.value = result
            if (!silent) {
                when (result) {
                    is AppUpdateState.UpdateAvailable ->
                        showMessage("Pembaruan baru tersedia: ${result.release.tagName}!")
                    is AppUpdateState.UpToDate ->
                        showMessage("Aplikasi sudah versi terbaru (v${result.currentVersion}).")
                    is AppUpdateState.Error ->
                        showMessage(result.message)
                    AppUpdateState.NotConfigured ->
                        showMessage("Alamat repositori GitHub belum diatur.")
                    else -> Unit
                }
            }
        }
    }

    fun startInAppApkUpdate(context: Context, release: AppReleaseInfo) {
        if (_apkDownloadState.value is ApkDownloadState.Downloading ||
            _apkDownloadState.value is ApkDownloadState.Verifying
        ) {
            return
        }
        val appContext = context.applicationContext
        apkDownloadJob?.cancel()
        apkDownloadJob = viewModelScope.launch {
            try {
                val finalState = InAppApkUpdater.downloadAndVerifyRelease(
                    context = appContext,
                    release = release,
                    onState = { state -> _apkDownloadState.value = state }
                )
                if (finalState is ApkDownloadState.ReadyToInstall) {
                    launchDownloadedApkInstall(context, finalState.apkPath)
                }
            } catch (_: CancellationException) {
                _apkDownloadState.value = ApkDownloadState.Idle
            }
        }
    }

    fun launchDownloadedApkInstall(context: Context, apkPath: String) {
        if (!InAppApkUpdater.canInstallPackages(context)) {
            val tag = when (val current = _apkDownloadState.value) {
                is ApkDownloadState.ReadyToInstall -> current.tagName
                is ApkDownloadState.PermissionRequired -> current.tagName
                else -> "Terbaru"
            }
            _apkDownloadState.value = ApkDownloadState.PermissionRequired(tag, apkPath)
            showMessage("Aktifkan izin pemasangan aplikasi terlebih dahulu agar pembaruan dapat dipasang.")
            return
        }
        InAppApkUpdater.launchApkInstaller(context, apkPath).onFailure { err ->
            showMessage(err.message ?: "Gagal membuka layar pemasangan pembaruan Android.")
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        val opened = InAppApkUpdater.openInstallPermissionSettings(context)
        if (!opened) {
            showMessage("Buka Pengaturan HP → Aplikasi → D'Saku Guru → Pasang aplikasi yang tidak dikenal.")
        }
    }

    fun resumeInstallIfPermitted(context: Context) {
        val current = _apkDownloadState.value
        if (current is ApkDownloadState.PermissionRequired && InAppApkUpdater.canInstallPackages(context)) {
            _apkDownloadState.value = ApkDownloadState.ReadyToInstall(
                tagName = current.tagName,
                apkPath = current.apkPath,
                incomingVersionCode = null
            )
            launchDownloadedApkInstall(context, current.apkPath)
        }
    }

    fun cancelApkDownload() {
        apkDownloadJob?.cancel()
        apkDownloadJob = null
        _apkDownloadState.value = ApkDownloadState.Idle
        showMessage("Pengunduhan pembaruan dibatalkan.")
    }

    fun resetApkDownloadState() {
        if (_apkDownloadState.value !is ApkDownloadState.Downloading &&
            _apkDownloadState.value !is ApkDownloadState.Verifying
        ) {
            _apkDownloadState.value = ApkDownloadState.Idle
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val appContext: Context,
        private val aiService: PerangkatAiService,
        private val repository: PerangkatRepository,
        private val profileStore: TeacherProfileStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PerangkatViewModel(appContext.applicationContext, aiService, repository, profileStore) as T
        }
    }
}
