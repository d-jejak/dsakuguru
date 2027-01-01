package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.PerangkatAiService
import com.example.ai.configureAppCheck
import com.example.data.PerangkatRepository
import com.example.data.TeacherSuiteRepository
import com.example.data.local.AppDatabase
import com.example.data.local.TeacherProfileStore
import com.example.model.AccountStatus
import com.example.model.AppThemeMode
import com.example.model.FeatureType
import com.example.model.UserRole
import com.example.ui.AppDestination
import com.example.ui.MainTab
import com.example.ui.PerangkatViewModel
import com.example.ui.SessionState
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.TeacherWorkspaceDestination
import com.example.ui.components.AnimatedNotificationOverlay
import com.example.ui.components.AppLockOverlay
import com.example.ui.components.AppNotificationEvent
import com.example.ui.components.AppQuickActionsMenuButton
import com.example.ui.components.ComposeAnnouncementDialog
import com.example.ui.components.SchoolAnnouncementsListDialog
import com.example.ui.components.SoftFloatingBottomBar
import com.example.ui.components.UpgradePaymentDialog
import com.example.ui.screens.AdminMessagesScreen
import com.example.ui.screens.AdminUsersScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DocumentDetailScreen
import com.example.ui.screens.ExamLockScreen
import com.example.ui.screens.ExamScannerScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IndonesiaMapScreen
import com.example.ui.screens.JadwalScreen
import com.example.ui.screens.JurnalScreen
import com.example.ui.screens.KelasScreen
import com.example.ui.screens.PanduanScreen
import com.example.ui.screens.PenilaianScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.components.RoleConfirmationDialog
import com.example.ui.screens.PrincipalDashboardScreen
import com.example.util.AppLockAvailability
import com.example.util.AppLockHelper
import com.example.util.SchoolNpsnRepository
import com.example.ui.screens.PresensiScreen
import com.example.ui.screens.ProfileSupabaseScreen
import com.example.ui.screens.SiswaScreen
import com.example.ui.screens.UserFeedbackScreen
import com.example.ui.screens.WelcomeDashboardScreen
import com.example.notification.AppNotificationHelper
import com.example.notification.NotificationPrefs
import com.example.notification.NotificationScheduler
import com.example.notification.NotificationSettings
import com.example.ui.theme.PerangkatSdTheme
import com.example.util.SavedLoginVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private val pendingNotificationTarget = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)
        AppNotificationHelper.ensureChannels(this)
        handleNotificationIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        val appContext = applicationContext
        val db by lazy { AppDatabase.getInstance(appContext) }
        val repository by lazy { PerangkatRepository(dao = db.perangkatDao()) }
        val suiteRepository by lazy { TeacherSuiteRepository(dao = db.teacherSuiteDao(), appContext = appContext) }
        val profileStore by lazy { TeacherProfileStore(appContext) }
        val savedLoginVault by lazy { SavedLoginVault(appContext) }
        val aiService by lazy { PerangkatAiService() }

        setContent {
            val vm: PerangkatViewModel = viewModel(
                factory = remember {
                    PerangkatViewModel.Factory(
                        appContext = appContext,
                        aiService = aiService,
                        repository = repository,
                        profileStore = profileStore
                    )
                }
            )
            val suiteVm: TeacherSuiteViewModel = viewModel(
                factory = remember {
                    TeacherSuiteViewModel.Factory(
                        repository = suiteRepository,
                        profileStore = profileStore,
                        savedLoginVault = savedLoginVault
                    )
                }
            )

            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }

            DisposableEffect(useDarkTheme) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
                onDispose { }
            }

            val notifTarget by pendingNotificationTarget.collectAsStateWithLifecycle()

            PerangkatSdTheme(darkTheme = useDarkTheme) {
                PerangkatAppRoot(
                    viewModel = vm,
                    suiteViewModel = suiteVm,
                    profileStore = profileStore,
                    isDarkTheme = useDarkTheme,
                    themeMode = themeMode,
                    pendingNotificationTarget = notifTarget,
                    onConsumeNotificationTarget = { pendingNotificationTarget.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val target = intent?.getStringExtra(AppNotificationHelper.EXTRA_OPEN_TARGET)
        if (!target.isNullOrBlank()) {
            pendingNotificationTarget.value = target
        }
    }
}

@Composable
private fun PerangkatAppRoot(
    viewModel: PerangkatViewModel,
    suiteViewModel: TeacherSuiteViewModel,
    profileStore: TeacherProfileStore,
    isDarkTheme: Boolean,
    themeMode: AppThemeMode,
    pendingNotificationTarget: String?,
    onConsumeNotificationTarget: () -> Unit
) {
    val sessionState by suiteViewModel.sessionState.collectAsStateWithLifecycle()
    val hasAdminAccount by suiteViewModel.hasAdminAccount.collectAsStateWithLifecycle()
    val savedAccounts by suiteViewModel.savedAccounts.collectAsStateWithLifecycle()
    val isAuthCloudSyncing by suiteViewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val authCloudSyncHint by suiteViewModel.cloudSyncHint.collectAsStateWithLifecycle()
    val authBannerMessage by suiteViewModel.authBannerMessage.collectAsStateWithLifecycle()
    val authBannerIsError by suiteViewModel.authBannerIsError.collectAsStateWithLifecycle()
    val registrationSuccessInfo by suiteViewModel.registrationSuccessInfo.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val suiteStatusMessage by suiteViewModel.statusMessage.collectAsStateWithLifecycle()
    val appLockEnabledLoaded by profileStore.appLockEnabledFlow.collectAsStateWithLifecycle(initialValue = null)
    val appLockTimeoutSeconds by profileStore.appLockTimeoutSecondsFlow.collectAsStateWithLifecycle(initialValue = 0)
    val appLockEnabled = appLockEnabledLoaded == true

    var activeNotification by remember { mutableStateOf<AppNotificationEvent?>(null) }
    var showAuthGuide by remember { mutableStateOf(false) }
    var showExamScanner by remember { mutableStateOf(false) }
    var activeExamUrl by remember { mutableStateOf<String?>(null) }

    val rootContext = LocalContext.current
    val lockScope = rememberCoroutineScope()
    val rootLifecycleOwner = LocalLifecycleOwner.current

    var hasEvaluatedColdStartLock by remember { mutableStateOf(false) }
    var isAppLocked by remember { mutableStateOf(false) }
    var hasAutoPromptedForLock by remember { mutableStateOf(false) }
    var isAuthenticatingBiometric by remember { mutableStateOf(false) }
    var backgroundedAtElapsedMs by remember { mutableStateOf<Long?>(null) }
    var lockErrorMessage by remember { mutableStateOf<String?>(null) }
    var isDeviceLockMissing by remember { mutableStateOf(false) }

    val runBiometricPrompt: (String, String, () -> Unit, Boolean) -> Unit = { title, subtitle, onSuccess, forUnlockScreen ->
        val activity = AppLockHelper.findFragmentActivity(rootContext)
        val availability = AppLockHelper.checkAvailability(rootContext)
        when {
            activity == null -> {
                if (forUnlockScreen) {
                    lockErrorMessage = "Layar kunci HP tidak dapat dibuka dari konteks ini."
                } else {
                    viewModel.showMessage("Gagal membuka dialog keamanan perangkat.")
                }
            }
            availability != AppLockAvailability.AVAILABLE -> {
                if (forUnlockScreen) {
                    isDeviceLockMissing = true
                    lockErrorMessage = null
                } else {
                    viewModel.showMessage("Aktifkan sidik jari, pola, atau PIN di Pengaturan Keamanan HP terlebih dahulu.")
                }
            }
            else -> {
                isAuthenticatingBiometric = true
                if (forUnlockScreen) {
                    isDeviceLockMissing = false
                    lockErrorMessage = null
                }
                AppLockHelper.authenticate(
                    activity = activity,
                    title = title,
                    subtitle = subtitle,
                    onSuccess = {
                        isAuthenticatingBiometric = false
                        backgroundedAtElapsedMs = null
                        if (forUnlockScreen) {
                            lockErrorMessage = null
                            isDeviceLockMissing = false
                        }
                        onSuccess()
                    },
                    onCancel = {
                        isAuthenticatingBiometric = false
                        if (forUnlockScreen) {
                            lockErrorMessage = "Verifikasi dibatalkan. Ketuk tombol di atas untuk membuka aplikasi."
                        }
                    },
                    onError = { err ->
                        isAuthenticatingBiometric = false
                        if (forUnlockScreen) {
                            lockErrorMessage = err
                        } else {
                            viewModel.showMessage(err)
                        }
                    }
                )
            }
        }
    }

    LaunchedEffect(sessionState, appLockEnabledLoaded) {
        when (sessionState) {
            SessionState.SignedOut -> {
                isAppLocked = false
                hasEvaluatedColdStartLock = true
                hasAutoPromptedForLock = false
                backgroundedAtElapsedMs = null
                lockErrorMessage = null
                isDeviceLockMissing = false
            }
            is SessionState.SignedIn -> {
                if (appLockEnabledLoaded != null && !hasEvaluatedColdStartLock) {
                    hasEvaluatedColdStartLock = true
                    if (appLockEnabledLoaded == true) {
                        isAppLocked = true
                        hasAutoPromptedForLock = false
                    }
                }
            }
            SessionState.Loading -> Unit
        }
    }

    DisposableEffect(rootLifecycleOwner, sessionState, appLockEnabled, appLockTimeoutSeconds) {
        val observer = LifecycleEventObserver { _, event ->
            val signedIn = sessionState is SessionState.SignedIn
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (signedIn && appLockEnabled && !isAuthenticatingBiometric && !isAppLocked) {
                        backgroundedAtElapsedMs = SystemClock.elapsedRealtime()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (signedIn && appLockEnabled && !isAuthenticatingBiometric) {
                        val bg = backgroundedAtElapsedMs
                        if (bg != null) {
                            backgroundedAtElapsedMs = null
                            val elapsedSeconds = (SystemClock.elapsedRealtime() - bg) / 1000L
                            if (elapsedSeconds >= appLockTimeoutSeconds.toLong()) {
                                isAppLocked = true
                                hasAutoPromptedForLock = false
                                lockErrorMessage = null
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { rootLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(sessionState, isAppLocked, hasAutoPromptedForLock) {
        if (sessionState is SessionState.SignedIn && isAppLocked && !hasAutoPromptedForLock && !isAuthenticatingBiometric) {
            hasAutoPromptedForLock = true
            delay(200L)
            runBiometricPrompt(
                "Buka D'Saku Guru",
                "Gunakan sidik jari, pola, PIN, atau kata sandi HP Anda",
                { isAppLocked = false },
                true
            )
        }
    }

    // Keep PerangkatViewModel strictly scoped to the currently logged-in account
    // and ensure Dashboard is always the first screen shown on launch or sign-in
    val rootAppContext = LocalContext.current.applicationContext
    LaunchedEffect(sessionState) {
        val activeUser = (sessionState as? SessionState.SignedIn)?.user
        viewModel.setActiveUser(activeUser)
        if (activeUser == null) {
            suiteViewModel.closeWorkspaceToHub()
            NotificationScheduler.syncAllForUser(rootAppContext, null, emptyList())
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            activeNotification = AppNotificationEvent.fromMessage(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(suiteStatusMessage) {
        val msg = suiteStatusMessage
        if (msg != null) {
            activeNotification = AppNotificationEvent.fromMessage(msg)
            suiteViewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val session = sessionState) {
            SessionState.Loading -> {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            SessionState.SignedOut -> {
                val examUrl = activeExamUrl
                when {
                    examUrl != null -> {
                        ExamLockScreen(
                            formUrl = examUrl,
                            onExitExam = {
                                activeExamUrl = null
                                showExamScanner = false
                            }
                        )
                    }

                    showExamScanner -> {
                        ExamScannerScreen(
                            onBack = { showExamScanner = false },
                            onStartExam = { url -> activeExamUrl = url }
                        )
                    }

                    showAuthGuide -> {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.statusBars
                        ) { innerPadding ->
                            PanduanScreen(
                                onBack = { showAuthGuide = false },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                    }

                    else -> {
                        val latestCreds = remember(savedAccounts) {
                            suiteViewModel.getMostRecentSavedCredentials()
                        }
                        AuthScreen(
                            isDarkTheme = isDarkTheme,
                            hasAdminAccount = hasAdminAccount,
                            isCloudSyncing = isAuthCloudSyncing,
                            cloudSyncHint = authCloudSyncHint,
                            savedAccounts = savedAccounts,
                            initialSavedEmail = latestCreds?.first.orEmpty(),
                            initialSavedPassword = latestCreds?.second.orEmpty(),
                            bannerMessage = authBannerMessage,
                            bannerIsError = authBannerIsError,
                            registrationSuccessInfo = registrationSuccessInfo,
                            onDismissRegistrationSuccess = suiteViewModel::clearRegistrationSuccessInfo,
                            onToggleTheme = { viewModel.toggleDayNightMode(isDarkTheme) },
                            onOpenGuide = { showAuthGuide = true },
                            onOpenExamQr = { showExamScanner = true },
                            onSyncCloudAccounts = { suiteViewModel.syncAccountsFromCloud(silent = true) },
                            onLogin = suiteViewModel::login,
                            onQuickLoginSavedAccount = suiteViewModel::loginWithSavedAccount,
                            onForgetSavedAccount = suiteViewModel::forgetSavedAccount,
                            onRegisterTeacher = suiteViewModel::registerTeacher,
                            onSetupInitialAdmin = suiteViewModel::setupInitialAdmin,
                            onResetTeacherAccount = suiteViewModel::resetTeacherPasswordSelf,
                            onClearBanner = suiteViewModel::clearAuthBanner
                        )
                    }
                }
            }

            is SessionState.SignedIn -> {
                val awaitingColdStartLockCheck = !hasEvaluatedColdStartLock && appLockEnabledLoaded == true
                if (appLockEnabledLoaded == null) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (isAppLocked || awaitingColdStartLockCheck) {
                    AppLockOverlay(
                        userDisplayName = session.user.fullName,
                        schoolName = session.user.schoolName,
                        errorMessage = lockErrorMessage,
                        isDeviceLockMissing = isDeviceLockMissing,
                        onUnlockClick = {
                            runBiometricPrompt(
                                "Buka D'Saku Guru",
                                "Gunakan sidik jari, pola, PIN, atau kata sandi HP Anda",
                                { isAppLocked = false },
                                true
                            )
                        },
                        onOpenSecuritySettings = {
                            val opened = AppLockHelper.openDeviceSecuritySettings(rootContext)
                            if (!opened) {
                                viewModel.showMessage("Buka Pengaturan HP → Keamanan untuk mengaktifkan kunci layar.")
                            }
                        },
                        onLogoutClick = {
                            isAppLocked = false
                            suiteViewModel.logout()
                        }
                    )
                } else {
                    SignedInAppShell(
                        currentUser = session.user,
                        viewModel = viewModel,
                        suiteViewModel = suiteViewModel,
                        isDarkTheme = isDarkTheme,
                        themeMode = themeMode,
                        appLockEnabled = appLockEnabled,
                        appLockTimeoutSeconds = appLockTimeoutSeconds,
                        onToggleAppLock = { enableTarget ->
                            if (enableTarget) {
                                runBiometricPrompt(
                                    "Aktifkan Kunci Aplikasi",
                                    "Verifikasi dengan sidik jari, pola, atau PIN HP Anda",
                                    {
                                        lockScope.launch {
                                            profileStore.saveAppLockEnabled(true)
                                            viewModel.showMessage("Kunci aplikasi diaktifkan! Aplikasi akan terkunci saat dibuka kembali.")
                                        }
                                    },
                                    false
                                )
                            } else {
                                runBiometricPrompt(
                                    "Nonaktifkan Kunci Aplikasi",
                                    "Verifikasi terlebih dahulu untuk mematikan kunci aplikasi",
                                    {
                                        lockScope.launch {
                                            profileStore.saveAppLockEnabled(false)
                                            isAppLocked = false
                                            viewModel.showMessage("Kunci aplikasi dinonaktifkan.")
                                        }
                                    },
                                    false
                                )
                            }
                        },
                        onSelectAppLockTimeout = { seconds ->
                            lockScope.launch {
                                profileStore.saveAppLockTimeoutSeconds(seconds)
                                viewModel.showMessage("Jeda kunci diatur: ${AppLockHelper.formatTimeoutLabel(seconds)}.")
                            }
                        },
                        onLockAppNow = {
                            lockErrorMessage = null
                            isAppLocked = true
                            hasAutoPromptedForLock = false
                        },
                        onOpenDeviceSecuritySettings = {
                            val opened = AppLockHelper.openDeviceSecuritySettings(rootContext)
                            if (!opened) {
                                viewModel.showMessage("Buka Pengaturan HP → Keamanan untuk mengatur kunci layar.")
                            }
                        },
                        pendingNotificationTarget = pendingNotificationTarget,
                        onConsumeNotificationTarget = onConsumeNotificationTarget
                    )
                }
            }
        }

        AnimatedNotificationOverlay(
            event = activeNotification,
            onDismiss = { activeNotification = null },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun SignedInAppShell(
    currentUser: com.example.model.UserAccount,
    viewModel: PerangkatViewModel,
    suiteViewModel: TeacherSuiteViewModel,
    isDarkTheme: Boolean,
    themeMode: AppThemeMode,
    appLockEnabled: Boolean,
    appLockTimeoutSeconds: Int,
    onToggleAppLock: (Boolean) -> Unit,
    onSelectAppLockTimeout: (Int) -> Unit,
    onLockAppNow: () -> Unit,
    onOpenDeviceSecuritySettings: () -> Unit,
    pendingNotificationTarget: String?,
    onConsumeNotificationTarget: () -> Unit
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val selectedJenjang by viewModel.selectedJenjang.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val teacherProfile by viewModel.teacherProfile.collectAsStateWithLifecycle()
    val npsnScope = rememberCoroutineScope()
    val userPhotoPath by viewModel.userPhotoPath.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val aiQuotaStatus by viewModel.aiQuotaStatus.collectAsStateWithLifecycle()
    val aiHealthCheckState by viewModel.aiHealthCheckState.collectAsStateWithLifecycle()
    val checkingAiModelId by viewModel.checkingAiModelId.collectAsStateWithLifecycle()
    val dailyQuotaPolicy by viewModel.dailyQuotaPolicy.collectAsStateWithLifecycle()
    val isSavingQuotaPolicy by viewModel.isSavingQuotaPolicy.collectAsStateWithLifecycle()
    val teacherDailyQuota by viewModel.teacherDailyQuota.collectAsStateWithLifecycle()
    val allDocuments by viewModel.allDocuments.collectAsStateWithLifecycle()
    val filteredDocuments by viewModel.filteredDocuments.collectAsStateWithLifecycle()
    val archiveQuery by viewModel.archiveQuery.collectAsStateWithLifecycle()
    val archiveTypeFilter by viewModel.archiveTypeFilter.collectAsStateWithLifecycle()
    val supabaseState by viewModel.supabaseState.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val autoSyncEnabled by viewModel.autoSyncEnabled.collectAsStateWithLifecycle()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val apkDownloadState by viewModel.apkDownloadState.collectAsStateWithLifecycle()
    val githubUpdateRepo by viewModel.githubUpdateRepo.collectAsStateWithLifecycle()

    val workspaceDest by suiteViewModel.workspaceDestination.collectAsStateWithLifecycle()
    val selectedClassroomId by suiteViewModel.selectedClassroomId.collectAsStateWithLifecycle()
    val allUsers by suiteViewModel.allUsers.collectAsStateWithLifecycle()
    val pendingUsersCount by suiteViewModel.pendingUsersCount.collectAsStateWithLifecycle()
    val classrooms by suiteViewModel.classrooms.collectAsStateWithLifecycle()
    val students by suiteViewModel.students.collectAsStateWithLifecycle()
    val schedules by suiteViewModel.schedules.collectAsStateWithLifecycle()
    val attendanceRecords by suiteViewModel.attendanceRecords.collectAsStateWithLifecycle()
    val journals by suiteViewModel.journals.collectAsStateWithLifecycle()
    val formativeAssessments by suiteViewModel.formativeAssessments.collectAsStateWithLifecycle()
    val formativeEntries by suiteViewModel.formativeEntries.collectAsStateWithLifecycle()
    val summativeAssessments by suiteViewModel.summativeAssessments.collectAsStateWithLifecycle()
    val summativeEntries by suiteViewModel.summativeEntries.collectAsStateWithLifecycle()
    val studentNotes by suiteViewModel.studentNotes.collectAsStateWithLifecycle()
    val calendarEvents by suiteViewModel.calendarEvents.collectAsStateWithLifecycle()
    val announcements by suiteViewModel.announcements.collectAsStateWithLifecycle()
    val readAnnouncementIds by suiteViewModel.readAnnouncementIds.collectAsStateWithLifecycle()
    val unreadAnnouncementsCount by suiteViewModel.unreadAnnouncementsCount.collectAsStateWithLifecycle()
    val adminActivitySnapshot by suiteViewModel.adminActivitySnapshot.collectAsStateWithLifecycle()
    val isLoadingAdminActivity by suiteViewModel.isLoadingAdminActivity.collectAsStateWithLifecycle()
    val userRoleMetaMap by suiteViewModel.userRoleMetaMap.collectAsStateWithLifecycle()
    val roleMetaLoadedForUserId by suiteViewModel.roleMetaLoadedForUserId.collectAsStateWithLifecycle()
    val isAdmin = currentUser.role == UserRole.ADMIN
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var showRoleConfirmDialog by remember { mutableStateOf(false) }
    var dismissedRoleConfirmForUser by remember { mutableStateOf<String?>(null) }
    var isConfirmingRoleLock by remember { mutableStateOf(false) }

    val needsRoleConfirmation = !isAdmin &&
        currentUser.status == AccountStatus.APPROVED &&
        roleMetaLoadedForUserId == currentUser.id &&
        !teacherProfile.roleConfirmedLocked

    LaunchedEffect(needsRoleConfirmation, currentUser.id) {
        if (needsRoleConfirmation && dismissedRoleConfirmForUser != currentUser.id) {
            showRoleConfirmDialog = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val currentContext = LocalContext.current
    val appContext = currentContext.applicationContext

    var notificationSettings by remember {
        mutableStateOf(NotificationPrefs.loadSettings(appContext))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationScheduler.syncAllForUser(appContext, currentUser.id, schedules)
        }
    }

    // Gently ask Android 13+ notification permission once after sign-in so background reminders work
    LaunchedEffect(currentUser.id) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AppNotificationHelper.hasNotificationPermission(appContext) &&
            !NotificationPrefs.wasPermissionPrompted(appContext)
        ) {
            NotificationPrefs.markPermissionPrompted(appContext)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Automatically re-arm weekly schedule alarms & 15-min background admin message check
    LaunchedEffect(currentUser.id, schedules, notificationSettings) {
        withContext(Dispatchers.IO) {
            NotificationScheduler.syncAllForUser(appContext, currentUser.id, schedules)
        }
    }

    // Keep holiday dates synced to NotificationPrefs so schedule alarms automatically skip holidays
    LaunchedEffect(currentUser.id, calendarEvents) {
        withContext(Dispatchers.IO) {
            val holidayDates = calendarEvents
                .filter { it.isHoliday }
                .flatMap { it.expandCoveredDates() }
                .toSet()
            NotificationPrefs.saveHolidayDates(appContext, holidayDates)
        }
    }

    // Post status-bar notification if brand-new unread Admin messages arrive during sync
    LaunchedEffect(currentUser.id, announcements.size, notificationSettings.adminMessageNotifEnabled) {
        if (notificationSettings.adminMessageNotifEnabled && announcements.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                NotificationScheduler.checkAdminMessagesAndNotify(appContext)
            }
        }
    }

    // Handle deep-link tap from status-bar notifications (Jadwal Mengajar or Pesan Admin)
    LaunchedEffect(pendingNotificationTarget) {
        when (pendingNotificationTarget) {
            AppNotificationHelper.TARGET_JADWAL -> {
                viewModel.selectTab(MainTab.DASHBOARD)
                suiteViewModel.openWorkspace(TeacherWorkspaceDestination.JADWAL)
                onConsumeNotificationTarget()
            }
            AppNotificationHelper.TARGET_ADMIN_MESSAGES -> {
                suiteViewModel.closeWorkspaceToHub()
                viewModel.selectTab(MainTab.ADMIN_MESSAGES)
                onConsumeNotificationTarget()
            }
            AppNotificationHelper.TARGET_AI_ASSISTANT -> {
                suiteViewModel.closeWorkspaceToHub()
                viewModel.refreshAiQuotaStatus()
                viewModel.selectTab(MainTab.HOME)
                onConsumeNotificationTarget()
            }
            AppNotificationHelper.TARGET_JURNAL -> {
                viewModel.selectTab(MainTab.DASHBOARD)
                suiteViewModel.openWorkspace(TeacherWorkspaceDestination.JURNAL)
                onConsumeNotificationTarget()
            }
            AppNotificationHelper.TARGET_DASHBOARD -> {
                suiteViewModel.closeWorkspaceToHub()
                viewModel.selectTab(MainTab.DASHBOARD)
                onConsumeNotificationTarget()
            }
        }
    }

    val openUpdateUrl: (String) -> Unit = remember(currentContext, viewModel) {
        { url ->
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                currentContext.startActivity(intent)
            }.onFailure {
                viewModel.showMessage("Gagal membuka browser untuk mengunduh pembaruan.")
            }
        }
    }

    val isSuiteCloudSyncing by suiteViewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val combinedSyncing = isSyncing || isSuiteCloudSyncing
    val syncEverything: (Boolean) -> Unit = { silent ->
        viewModel.syncSupabase(silent = silent)
        viewModel.refreshDailyQuotaPolicyAndUsage()
        suiteViewModel.syncAllDataWithCloud(silent = silent)
        npsnScope.launch {
            if (com.example.model.NpsnHelper.isValid(teacherProfile.npsn)) {
                SchoolNpsnRepository.pushUserNpsnRecord(
                    context = appContext,
                    user = currentUser,
                    profile = teacherProfile,
                    classrooms = classrooms,
                    students = students,
                    schedules = schedules,
                    journals = journals,
                    attendanceRecords = attendanceRecords,
                    documentsCount = allDocuments.size
                )
            }
        }
    }

    // Restore Perangkat Ajar cloud documents immediately when a user signs in
    LaunchedEffect(currentUser.id) {
        viewModel.syncSupabase(silent = true)
    }

    // Keep non-PII operational counts synced for same-NPSN Principal monitoring (debounced)
    LaunchedEffect(
        currentUser.id,
        teacherProfile.npsn,
        classrooms.size,
        students.size,
        schedules.size,
        journals.size,
        attendanceRecords.size,
        allDocuments.size
    ) {
        if (!com.example.model.NpsnHelper.isValid(teacherProfile.npsn)) return@LaunchedEffect
        kotlinx.coroutines.delay(1800L)
        SchoolNpsnRepository.pushUserNpsnRecord(
            context = appContext,
            user = currentUser,
            profile = teacherProfile,
            classrooms = classrooms,
            students = students,
            schedules = schedules,
            journals = journals,
            attendanceRecords = attendanceRecords,
            documentsCount = allDocuments.size
        )
    }

    // Auto-sync whenever the teacher returns to the app, and resume in-app APK install if permission was just granted
    DisposableEffect(lifecycleOwner, autoSyncEnabled, currentContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAiQuotaStatus()
                viewModel.refreshDailyQuotaPolicyAndUsage()
                viewModel.resumeInstallIfPermitted(currentContext)
                viewModel.triggerAutoSyncIfEnabled()
                if (autoSyncEnabled) {
                    suiteViewModel.syncAllDataWithCloud(silent = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-sync immediately when internet connectivity is restored
    DisposableEffect(appContext, autoSyncEnabled) {
        val connectivityManager =
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                viewModel.triggerAutoSyncIfEnabled(force = true)
                if (autoSyncEnabled) {
                    suiteViewModel.syncAllDataWithCloud(silent = true)
                }
            }
        }
        val registered = runCatching {
            connectivityManager?.registerDefaultNetworkCallback(callback)
            connectivityManager != null
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { connectivityManager?.unregisterNetworkCallback(callback) }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        // Teacher Performance sub-screens (Admin, Kelas, Siswa, Jadwal, Presensi, Jurnal, Penilaian)
        if (workspaceDest != TeacherWorkspaceDestination.HUB) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars
            ) { innerPadding ->
                val subModifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                when (workspaceDest) {
                    TeacherWorkspaceDestination.ADMIN_USERS -> AdminUsersScreen(
                        currentUser = currentUser,
                        users = allUsers,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onApprove = { suiteViewModel.setUserStatus(it, AccountStatus.APPROVED) },
                        onReject = { suiteViewModel.setUserStatus(it, AccountStatus.REJECTED) },
                        onSuspend = { suiteViewModel.setUserStatus(it, AccountStatus.SUSPENDED) },
                        onToggleRole = suiteViewModel::setUserRole,
                        userRoleMetaMap = userRoleMetaMap,
                        onRefreshRoleMeta = suiteViewModel::refreshUserRoleMetaMap,
                        onResetUserAccount = suiteViewModel::adminResetUserAccount,
                        onResetAllTeacherAccounts = suiteViewModel::adminResetAllTeacherAccounts,
                        onDelete = suiteViewModel::deleteUser,
                        announcements = announcements,
                        onPublishAnnouncement = suiteViewModel::publishAnnouncement,
                        onDeleteAnnouncement = suiteViewModel::deleteAnnouncement,
                        onRefreshAnnouncements = { suiteViewModel.syncAllDataWithCloud(silent = true) },
                        aiQuotaStatus = aiQuotaStatus,
                        aiHealthCheckState = aiHealthCheckState,
                        checkingAiModelId = checkingAiModelId,
                        onCheckAiLimitNow = viewModel::checkAiQuotaHealthNow,
                        onCheckSingleAiModel = viewModel::checkSingleAiModelNow,
                        onQuotaExpired = viewModel::clearExpiredAiQuota,
                        dailyQuotaPolicy = dailyQuotaPolicy,
                        isSavingQuotaPolicy = isSavingQuotaPolicy,
                        onSaveGlobalQuotaPolicy = viewModel::saveGlobalDailyQuotaPolicy,
                        onSaveTeacherCustomQuota = viewModel::saveTeacherCustomDailyLimit,
                        activitySnapshot = adminActivitySnapshot,
                        isLoadingActivities = isLoadingAdminActivity,
                        onRefreshActivities = suiteViewModel::refreshAdminActivities,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.KELAS -> KelasScreen(
                        classrooms = classrooms,
                        students = students,
                        defaultTeacherName = currentUser.fullName,
                        defaultAcademicYear = teacherProfile.tahunAjaran,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onSaveClassroom = suiteViewModel::saveClassroom,
                        onDeleteClassroom = suiteViewModel::deleteClassroom,
                        onOpenStudents = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.SISWA, it) },
                        onOpenAttendance = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.PRESENSI, it) },
                        onOpenAssessments = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.PENILAIAN, it) },
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.SISWA -> SiswaScreen(
                        classrooms = classrooms,
                        students = students,
                        attendanceRecords = attendanceRecords,
                        studentNotes = studentNotes,
                        teacherProfile = teacherProfile,
                        isBkTeacher = currentUser.role == UserRole.GURU_BK,
                        selectedClassroomId = selectedClassroomId,
                        onSelectClassroom = suiteViewModel::selectClassroomFilter,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onOpenKelas = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.KELAS) },
                        onSaveStudent = suiteViewModel::saveStudent,
                        onDeleteStudent = suiteViewModel::deleteStudent,
                        onSaveStudentNote = suiteViewModel::saveStudentNote,
                        onDeleteStudentNote = suiteViewModel::deleteStudentNote,
                        onImportStudents = suiteViewModel::importStudentsBatch,
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.JADWAL -> JadwalScreen(
                        classrooms = classrooms,
                        schedules = schedules,
                        calendarEvents = calendarEvents,
                        teacherProfile = teacherProfile,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onSaveSchedule = suiteViewModel::saveSchedule,
                        onDeleteSchedule = suiteViewModel::deleteSchedule,
                        onSaveCalendarEvent = suiteViewModel::saveCalendarEvent,
                        onDeleteCalendarEvent = suiteViewModel::deleteCalendarEvent,
                        onSeedDefaultHolidays = suiteViewModel::seedDefaultHolidaysForYear,
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.PRESENSI -> PresensiScreen(
                        classrooms = classrooms,
                        students = students,
                        attendanceRecords = attendanceRecords,
                        teacherProfile = teacherProfile,
                        selectedClassroomId = selectedClassroomId,
                        onSelectClassroom = suiteViewModel::selectClassroomFilter,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onOpenStudents = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.SISWA) },
                        onSetAttendance = { classId, studentId, date, status ->
                            suiteViewModel.setAttendanceStatus(classId, studentId, date, status)
                        },
                        onClearAttendance = suiteViewModel::clearAttendanceStatus,
                        onClearDayAttendance = suiteViewModel::clearAllAttendanceForDate,
                        onMarkAllPresent = suiteViewModel::markAllPresent,
                        onSaveWaGroupLink = suiteViewModel::updateClassroomWaGroupLink,
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.JURNAL -> JurnalScreen(
                        classrooms = classrooms,
                        journals = journals,
                        attendanceRecords = attendanceRecords,
                        schedules = schedules,
                        savedDocuments = allDocuments,
                        teacherProfile = teacherProfile,
                        selectedClassroomId = selectedClassroomId,
                        onSelectClassroom = suiteViewModel::selectClassroomFilter,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onSaveJournal = suiteViewModel::saveJournal,
                        onDeleteJournal = suiteViewModel::deleteJournal,
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.PENILAIAN -> PenilaianScreen(
                        classrooms = classrooms,
                        students = students,
                        formativeAssessments = formativeAssessments,
                        formativeEntries = formativeEntries,
                        summativeAssessments = summativeAssessments,
                        summativeEntries = summativeEntries,
                        teacherProfile = teacherProfile,
                        selectedClassroomId = selectedClassroomId,
                        onSelectClassroom = suiteViewModel::selectClassroomFilter,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onOpenKelas = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.KELAS) },
                        onCreateFormative = suiteViewModel::saveFormativeAssessment,
                        onDeleteFormative = suiteViewModel::deleteFormativeAssessment,
                        onSaveFormativeEntry = suiteViewModel::saveFormativeEntry,
                        onCreateSummative = suiteViewModel::saveSummativeAssessment,
                        onDeleteSummative = suiteViewModel::deleteSummativeAssessment,
                        onSaveSummativeEntry = suiteViewModel::saveSummativeEntry,
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.PANDUAN -> PanduanScreen(
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        isAdmin = currentUser.role == UserRole.ADMIN,
                        onOpenWorkspace = { target -> suiteViewModel.openWorkspace(target) },
                        onOpenAiAssistant = {
                            suiteViewModel.closeWorkspaceToHub()
                            viewModel.selectTab(MainTab.HOME)
                        },
                        onOpenProfile = {
                            suiteViewModel.closeWorkspaceToHub()
                            viewModel.selectTab(MainTab.DATABASE)
                        },
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.PORTOFOLIO -> PortfolioScreen(
                        currentUser = currentUser,
                        teacherProfile = teacherProfile,
                        userPhotoPath = userPhotoPath,
                        savedDocuments = allDocuments,
                        classrooms = classrooms,
                        schedules = schedules,
                        journals = journals,
                        onPickUserPhotoUri = { uri ->
                            viewModel.updateUserPhotoFromUri(appContext, currentUser.id, uri, currentUser.email)
                        },
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onNotify = viewModel::showMessage,
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.KEPALA_SEKOLAH -> PrincipalDashboardScreen(
                        currentUser = currentUser,
                        teacherProfile = teacherProfile,
                        onBack = suiteViewModel::closeWorkspaceToHub,
                        onOpenProfileSettings = {
                            suiteViewModel.closeWorkspaceToHub()
                            viewModel.selectTab(MainTab.DATABASE)
                        },
                        onNotify = viewModel::showMessage,
                        personalDocsCount = allDocuments.size,
                        personalCalendarCount = calendarEvents.size,
                        showRoleConfirmBanner = needsRoleConfirmation,
                        onOpenRoleConfirm = { showRoleConfirmDialog = true },
                        onOpenAiAssistant = {
                            suiteViewModel.closeWorkspaceToHub()
                            viewModel.selectTab(MainTab.HOME)
                        },
                        onOpenFeatureGenerator = { feature ->
                            suiteViewModel.closeWorkspaceToHub()
                            viewModel.openFeatureGenerator(feature)
                        },
                        onOpenArchive = {
                            suiteViewModel.closeWorkspaceToHub()
                            viewModel.selectTab(MainTab.ARCHIVE)
                        },
                        onOpenCalendar = {
                            suiteViewModel.openWorkspace(TeacherWorkspaceDestination.JADWAL)
                        },
                        onOpenPortfolio = {
                            suiteViewModel.openWorkspace(TeacherWorkspaceDestination.PORTOFOLIO)
                        },
                        modifier = subModifier
                    )

                    TeacherWorkspaceDestination.HUB -> Unit
                }
            }
            return@Surface
        }

        // AI Generator / Document Detail or 4-Tab Main Shell
        when (val dest = destination) {
            is AppDestination.Generator -> {
                GeneratorScreen(
                    formState = formState,
                    generationState = generationState,
                    teacherProfile = teacherProfile,
                    aiQuotaStatus = aiQuotaStatus,
                    teacherDailyQuota = teacherDailyQuota,
                    onQuotaExpired = viewModel::clearExpiredAiQuota,
                    onUpgradeClick = { showUpgradeDialog = true },
                    onBack = { viewModel.navigateBack() },
                    onSelectJenjang = viewModel::selectJenjang,
                    onSelectKelas = viewModel::updateKelas,
                    onSelectMapel = viewModel::updateMapel,
                    onTopikChange = viewModel::updateTopik,
                    onSelectSemester = viewModel::updateSemester,
                    onSelectAlokasi = viewModel::updateAlokasiWaktu,
                    onSelectModel = viewModel::updateModelPembelajaran,
                    onUpdateSpecificOptions = viewModel::updateSpecificOptions,
                    onCatatanChange = viewModel::updateCatatanKhusus,
                    onGenerateClick = viewModel::generateNow,
                    onResetGeneration = viewModel::resetGeneration,
                    onNotify = viewModel::showMessage
                )
            }

            is AppDestination.DocumentDetail -> {
                val doc = allDocuments.firstOrNull { it.id == dest.documentId }
                DocumentDetailScreen(
                    document = doc,
                    teacherProfile = teacherProfile,
                    onBack = { viewModel.navigateBack() },
                    onDelete = viewModel::deleteDocument,
                    onNotify = viewModel::showMessage
                )
            }

            is AppDestination.MainTabs -> {
                var showGlobalNotificationsDialog by remember { mutableStateOf(false) }
                var showGlobalComposeAnnouncement by remember { mutableStateOf(false) }

                val buildQuickActionsMenu: (String) -> (@Composable () -> Unit) = { tagPrefix ->
                    {
                        AppQuickActionsMenuButton(
                            isDarkTheme = isDarkTheme,
                            isSyncing = combinedSyncing,
                            autoSyncEnabled = autoSyncEnabled,
                            supabaseState = supabaseState,
                            unreadAnnouncementsCount = unreadAnnouncementsCount,
                            onSyncNow = { syncEverything(false) },
                            onToggleTheme = { viewModel.toggleDayNightMode(isDarkTheme) },
                            onOpenNotifications = {
                                suiteViewModel.syncAllDataWithCloud(silent = true)
                                showGlobalNotificationsDialog = true
                            },
                            onOpenMessages = {
                                viewModel.selectTab(MainTab.ADMIN_MESSAGES)
                            },
                            messagesLabel = if (isAdmin) "Kirim Pesan" else "Pesan ke Admin",
                            onLogout = suiteViewModel::logout,
                            testTagPrefix = tagPrefix
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.statusBars,
                        bottomBar = {
                            if (!useRail) {
                                SoftFloatingBottomBar(
                                    activeTab = activeTab,
                                    onSelectTab = viewModel::selectTab,
                                    isAdmin = isAdmin
                                )
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.DASHBOARD,
                                        onClick = { viewModel.selectTab(MainTab.DASHBOARD) },
                                        icon = {
                                            Icon(
                                                imageVector = if (activeTab == MainTab.DASHBOARD) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard,
                                                contentDescription = stringResource(R.string.nav_dashboard)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_dashboard)) }
                                    )
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.HOME,
                                        onClick = { viewModel.selectTab(MainTab.HOME) },
                                        icon = {
                                            Icon(
                                                imageVector = if (activeTab == MainTab.HOME) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                                contentDescription = stringResource(R.string.nav_home)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_home)) }
                                    )
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.INDONESIA_MAP,
                                        onClick = { viewModel.selectTab(MainTab.INDONESIA_MAP) },
                                        icon = {
                                            Icon(
                                                imageVector = if (activeTab == MainTab.INDONESIA_MAP) Icons.Rounded.Public else Icons.Outlined.Public,
                                                contentDescription = "Sebaran"
                                            )
                                        },
                                        label = { Text("Sebaran") }
                                    )
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.ARCHIVE,
                                        onClick = { viewModel.selectTab(MainTab.ARCHIVE) },
                                        icon = {
                                            Icon(
                                                imageVector = if (activeTab == MainTab.ARCHIVE) Icons.Rounded.Folder else Icons.Outlined.Folder,
                                                contentDescription = stringResource(R.string.nav_archive)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_archive)) }
                                    )
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.DATABASE,
                                        onClick = { viewModel.selectTab(MainTab.DATABASE) },
                                        icon = {
                                            Icon(
                                                imageVector = if (activeTab == MainTab.DATABASE) Icons.Rounded.Person else Icons.Outlined.Person,
                                                contentDescription = stringResource(R.string.nav_profile)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.nav_profile)) }
                                    )
                                }
                            }

                            when (activeTab) {
                                MainTab.DASHBOARD -> if (currentUser.role == UserRole.KEPALA_SEKOLAH) {
                                    PrincipalDashboardScreen(
                                        currentUser = currentUser,
                                        teacherProfile = teacherProfile,
                                        onBack = {},
                                        onOpenProfileSettings = { viewModel.selectTab(MainTab.DATABASE) },
                                        onNotify = viewModel::showMessage,
                                        showBackButton = false,
                                        headerTitle = "Beranda Kepala Sekolah",
                                        headerSubtitle = "Administrasi individu, SK, Surat Dinas & arsip pribadi",
                                        quickActionsMenu = buildQuickActionsMenu("principal_home_quick_actions"),
                                        personalDocsCount = allDocuments.size,
                                        personalCalendarCount = calendarEvents.size,
                                        showRoleConfirmBanner = needsRoleConfirmation,
                                        onOpenRoleConfirm = { showRoleConfirmDialog = true },
                                        onOpenAiAssistant = { viewModel.selectTab(MainTab.HOME) },
                                        onOpenFeatureGenerator = { feature -> viewModel.openFeatureGenerator(feature) },
                                        onOpenArchive = { viewModel.selectTab(MainTab.ARCHIVE) },
                                        onOpenCalendar = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.JADWAL) },
                                        onOpenPortfolio = { suiteViewModel.openWorkspace(TeacherWorkspaceDestination.PORTOFOLIO) },
                                        userPhotoPath = userPhotoPath,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    WelcomeDashboardScreen(
                                        currentUser = currentUser,
                                        teacherProfile = teacherProfile,
                                        userPhotoPath = userPhotoPath,
                                        isDarkTheme = isDarkTheme,
                                        isSyncing = combinedSyncing,
                                        autoSyncEnabled = autoSyncEnabled,
                                        supabaseState = supabaseState,
                                        pendingUsersCount = pendingUsersCount,
                                        classrooms = classrooms,
                                        students = students,
                                        schedules = schedules,
                                        attendanceRecords = attendanceRecords,
                                        journals = journals,
                                        formativeAssessments = formativeAssessments,
                                        formativeEntries = formativeEntries,
                                        summativeAssessments = summativeAssessments,
                                        summativeEntries = summativeEntries,
                                        formativeCount = formativeAssessments.size,
                                        summativeCount = summativeAssessments.size,
                                        studentNotesCount = studentNotes.size,
                                        aiDocumentsCount = allDocuments.size,
                                        announcements = if (isAdmin) announcements else announcements.filterNot { it.isFeedbackToAdmin },
                                        readAnnouncementIds = readAnnouncementIds,
                                        unreadAnnouncementsCount = unreadAnnouncementsCount,
                                        allUsers = allUsers,
                                        calendarEvents = calendarEvents,
                                        appUpdateState = appUpdateState,
                                        apkDownloadState = apkDownloadState,
                                        onToggleTheme = { viewModel.toggleDayNightMode(isDarkTheme) },
                                        onSyncNow = { syncEverything(false) },
                                        onRefreshNotifications = { suiteViewModel.syncAllDataWithCloud(silent = true) },
                                        onPickUserPhotoUri = { uri ->
                                            viewModel.updateUserPhotoFromUri(appContext, currentUser.id, uri, currentUser.email)
                                        },
                                        onStartInAppUpdate = { release -> viewModel.startInAppApkUpdate(currentContext, release) },
                                        onInstallDownloadedApk = { path -> viewModel.launchDownloadedApkInstall(currentContext, path) },
                                        onOpenInstallPermissionSettings = { viewModel.openInstallPermissionSettings(currentContext) },
                                        onCancelApkDownload = viewModel::cancelApkDownload,
                                        onResetApkDownload = viewModel::resetApkDownloadState,
                                        onOpenUpdateUrl = openUpdateUrl,
                                        onQuickSaveClassroom = { id, n, j, g, s, y, t ->
                                            suiteViewModel.saveClassroom(id, n, j, g, s, y, t)
                                        },
                                        onQuickSaveStudent = suiteViewModel::saveStudent,
                                        onQuickImportStudents = suiteViewModel::importStudentsBatch,
                                        onPublishAnnouncement = suiteViewModel::publishAnnouncement,
                                        onDeleteAnnouncement = suiteViewModel::deleteAnnouncement,
                                        onMarkAnnouncementRead = suiteViewModel::markAnnouncementRead,
                                        onMarkAllAnnouncementsRead = suiteViewModel::markAllAnnouncementsRead,
                                        onNotify = viewModel::showMessage,
                                        onOpenWorkspace = { suiteViewModel.openWorkspace(it) },
                                        onOpenAiAssistant = { viewModel.selectTab(MainTab.HOME) },
                                        onOpenProfile = { viewModel.selectTab(MainTab.DATABASE) },
                                        showRoleConfirmBanner = needsRoleConfirmation,
                                        onOpenRoleConfirm = { showRoleConfirmDialog = true },
                                        quickActionsMenu = buildQuickActionsMenu("dashboard_quick_actions"),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                MainTab.HOME -> HomeScreen(
                                    onFeatureClick = viewModel::openFeatureGenerator,
                                    onBkSopClick = { sopTitle ->
                                        viewModel.openFeatureGenerator(FeatureType.BK_SOP, sopTitle)
                                    },
                                    userRole = currentUser.role,
                                    aiQuotaStatus = aiQuotaStatus,
                                    teacherDailyQuota = teacherDailyQuota,
                                    onQuotaExpired = viewModel::clearExpiredAiQuota,
                                    onUpgradeClick = { showUpgradeDialog = true },
                                    quickActionsMenu = buildQuickActionsMenu("home_quick_actions"),
                                    modifier = Modifier.weight(1f)
                                )

                                MainTab.INDONESIA_MAP -> IndonesiaMapScreen(
                                    currentUser = currentUser,
                                    allUsers = allUsers,
                                    isAdmin = isAdmin,
                                    isSyncing = combinedSyncing,
                                    onRefresh = { suiteViewModel.syncAllDataWithCloud(silent = false) },
                                    quickActionsMenu = buildQuickActionsMenu("indonesia_map_quick_actions"),
                                    modifier = Modifier.weight(1f)
                                )

                                MainTab.ADMIN_MESSAGES -> if (isAdmin) {
                                    AdminMessagesScreen(
                                        currentUser = currentUser,
                                        teachers = allUsers.filter { it.id != currentUser.id },
                                        announcements = announcements,
                                        isDarkTheme = isDarkTheme,
                                        onPublishMessage = suiteViewModel::publishAnnouncement,
                                        onDeleteMessage = suiteViewModel::deleteAnnouncement,
                                        onRefresh = { suiteViewModel.syncAllDataWithCloud(silent = false) },
                                        quickActionsMenu = buildQuickActionsMenu("admin_messages_quick_actions"),
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    UserFeedbackScreen(
                                        currentUser = currentUser,
                                        announcements = announcements,
                                        isDarkTheme = isDarkTheme,
                                        onSubmitFeedback = suiteViewModel::submitFeedbackToAdmin,
                                        onRefresh = { suiteViewModel.syncAllDataWithCloud(silent = false) },
                                        quickActionsMenu = buildQuickActionsMenu("user_feedback_quick_actions"),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                MainTab.ARCHIVE -> ArchiveScreen(
                                    documents = filteredDocuments,
                                    allDocumentsCount = allDocuments.size,
                                    syncedDocumentsCount = allDocuments.count { it.syncedToSupabase },
                                    searchQuery = archiveQuery,
                                    selectedFilter = archiveTypeFilter,
                                    isSyncing = combinedSyncing,
                                    onSearchChange = viewModel::updateArchiveQuery,
                                    onSelectFilter = viewModel::updateArchiveTypeFilter,
                                    onSyncClick = { syncEverything(false) },
                                    onOpenDocument = viewModel::openDocumentDetail,
                                    onDeleteDocument = viewModel::deleteDocument,
                                    onCreateFirstClick = { viewModel.openFeatureGenerator(FeatureType.PAKET_LENGKAP) },
                                    allDocuments = allDocuments,
                                    teacherDailyQuota = teacherDailyQuota,
                                    quickActionsMenu = buildQuickActionsMenu("archive_quick_actions"),
                                    modifier = Modifier.weight(1f)
                                )

                                MainTab.DATABASE -> ProfileSupabaseScreen(
                                    currentUser = currentUser,
                                    pendingUsersCount = pendingUsersCount,
                                    teacherProfile = teacherProfile,
                                    userPhotoPath = userPhotoPath,
                                    isDarkTheme = isDarkTheme,
                                    supabaseState = supabaseState,
                                    isSyncing = combinedSyncing,
                                    autoSyncEnabled = autoSyncEnabled,
                                    lastSyncedAt = lastSyncedAt,
                                    totalLocalDocs = allDocuments.size,
                                    syncedDocsCount = allDocuments.count { it.syncedToSupabase },
                                    appUpdateState = appUpdateState,
                                    apkDownloadState = apkDownloadState,
                                    githubUpdateRepo = githubUpdateRepo,
                                    notificationSettings = notificationSettings,
                                    schedulesCount = schedules.size,
                                    appLockEnabled = appLockEnabled,
                                    appLockTimeoutSeconds = appLockTimeoutSeconds,
                                    onToggleTheme = { viewModel.toggleDayNightMode(isDarkTheme) },
                                    onPickUserPhotoUri = { uri ->
                                        viewModel.updateUserPhotoFromUri(appContext, currentUser.id, uri, currentUser.email)
                                    },
                                    onToggleAutoSync = viewModel::toggleAutoSync,
                                    onUpdateNotificationSettings = { updated ->
                                        notificationSettings = updated
                                        NotificationPrefs.saveSettings(appContext, updated)
                                        NotificationScheduler.syncAllForUser(appContext, currentUser.id, schedules)
                                        viewModel.showMessage("Pengaturan notifikasi HP diperbarui.")
                                    },
                                    onSendTestNotification = {
                                        val sent = AppNotificationHelper.showTestNotification(appContext)
                                        viewModel.showMessage(
                                            if (sent) "Notifikasi tes dikirim! Cek bilah atas HP Anda."
                                            else "Aktifkan izin notifikasi di pengaturan HP terlebih dahulu."
                                        )
                                    },
                                    onToggleAppLock = onToggleAppLock,
                                    onSelectAppLockTimeout = onSelectAppLockTimeout,
                                    onLockAppNow = onLockAppNow,
                                    onOpenDeviceSecuritySettings = onOpenDeviceSecuritySettings,
                                    onSaveProfile = { updatedProfile ->
                                        viewModel.saveTeacherProfile(updatedProfile)
                                        suiteViewModel.updateCurrentUserIdentity(updatedProfile) { updatedUser ->
                                            npsnScope.launch {
                                                SchoolNpsnRepository.pushUserNpsnRecord(
                                                    context = appContext,
                                                    user = updatedUser,
                                                    profile = updatedProfile,
                                                    classrooms = classrooms,
                                                    students = students,
                                                    schedules = schedules,
                                                    journals = journals,
                                                    attendanceRecords = attendanceRecords,
                                                    documentsCount = allDocuments.size
                                                )
                                            }
                                        }
                                    },
                                    onSyncNow = { syncEverything(false) },
                                    onOpenAdminDashboard = {
                                        suiteViewModel.openWorkspace(TeacherWorkspaceDestination.ADMIN_USERS)
                                    },
                                    onOpenPrincipalDashboard = {
                                        suiteViewModel.openWorkspace(TeacherWorkspaceDestination.KEPALA_SEKOLAH)
                                    },
                                    onOpenRoleConfirm = {
                                        showRoleConfirmDialog = true
                                    },
                                    onOpenPortfolio = {
                                        suiteViewModel.openWorkspace(TeacherWorkspaceDestination.PORTOFOLIO)
                                    },
                                    onOpenUpgrade = {
                                        showUpgradeDialog = true
                                    },
                                    onOpenGuide = {
                                        suiteViewModel.openWorkspace(TeacherWorkspaceDestination.PANDUAN)
                                    },
                                    onSaveGithubRepo = viewModel::saveGithubUpdateRepo,
                                    onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
                                    onStartInAppUpdate = { release -> viewModel.startInAppApkUpdate(currentContext, release) },
                                    onInstallDownloadedApk = { path -> viewModel.launchDownloadedApkInstall(currentContext, path) },
                                    onOpenInstallPermissionSettings = { viewModel.openInstallPermissionSettings(currentContext) },
                                    onCancelApkDownload = viewModel::cancelApkDownload,
                                    onResetApkDownload = viewModel::resetApkDownloadState,
                                    onOpenUpdateUrl = openUpdateUrl,
                                    onChangeOwnPassword = suiteViewModel::changeOwnPassword,
                                    onLogout = suiteViewModel::logout,
                                    quickActionsMenu = buildQuickActionsMenu("profile_quick_actions"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (showGlobalNotificationsDialog) {
                        SchoolAnnouncementsListDialog(
                            announcements = if (isAdmin) announcements else announcements.filterNot { it.isFeedbackToAdmin },
                            isAdmin = isAdmin,
                            readIds = readAnnouncementIds,
                            currentUserId = currentUser.id,
                            onMarkRead = suiteViewModel::markAnnouncementRead,
                            onMarkAllRead = suiteViewModel::markAllAnnouncementsRead,
                            onRefresh = { suiteViewModel.syncAllDataWithCloud(silent = true) },
                            onDeleteAnnouncement = suiteViewModel::deleteAnnouncement,
                            onOpenCompose = { showGlobalComposeAnnouncement = true },
                            onDismiss = { showGlobalNotificationsDialog = false }
                        )
                    }

                    if (showGlobalComposeAnnouncement) {
                        ComposeAnnouncementDialog(
                            schoolName = currentUser.schoolName,
                            teachers = allUsers.filter { it.id != currentUser.id },
                            onDismiss = { showGlobalComposeAnnouncement = false },
                            onPublish = suiteViewModel::publishAnnouncement
                        )
                    }
                }
            }
        }

        if (showUpgradeDialog) {
            UpgradePaymentDialog(
                currentUser = currentUser,
                currentDailyLimit = teacherDailyQuota.dailyLimit,
                onDismiss = {
                    showUpgradeDialog = false
                    viewModel.refreshDailyQuotaPolicyAndUsage()
                },
                onNotify = viewModel::showMessage
            )
        }
        if (showRoleConfirmDialog && !isAdmin) {
            RoleConfirmationDialog(
                currentUser = currentUser,
                teacherProfile = teacherProfile,
                isSubmitting = isConfirmingRoleLock,
                onDismiss = {
                    showRoleConfirmDialog = false
                    dismissedRoleConfirmForUser = currentUser.id
                },
                onConfirm = { chosenRole, subjects ->
                    isConfirmingRoleLock = true
                    suiteViewModel.confirmOwnRoleOnce(chosenRole, subjects) { success, _ ->
                        isConfirmingRoleLock = false
                        if (success) {
                            showRoleConfirmDialog = false
                            dismissedRoleConfirmForUser = currentUser.id
                        }
                    }
                }
            )
        }
    }
}
