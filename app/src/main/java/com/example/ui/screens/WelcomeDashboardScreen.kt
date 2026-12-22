package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateState
import com.example.model.AnnouncementCategory
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.JenjangPendidikan
import com.example.model.SchoolAnnouncement
import com.example.model.Student
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.SupabaseConnectionState
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.TeacherWorkspaceDestination
import com.example.ui.components.ComposeAnnouncementDialog
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.MonthlyBundleReportDialog
import com.example.ui.components.SchoolAnnouncementsListDialog
import com.example.ui.components.SchoolInternalNoticesDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftRingProgress
import com.example.ui.components.TeacherLeaveReportDialog
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.clayInnerBevel
import com.example.ui.components.clayPressBounce
import com.example.ui.components.claymorphicGlow
import com.example.ui.components.neumorphicShadow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.model.NpsnHelper
import com.example.model.PrincipalTeacherSummary
import com.example.model.SchoolInternalNotice
import com.example.model.SchoolTeacherLeave
import com.example.model.SupervisionStatus
import com.example.model.TeacherLeaveStatus
import com.example.util.ApkDownloadState
import com.example.util.ImportedStudentRow
import com.example.util.ParentWhatsAppHelper
import com.example.util.ProfilePhotoHelper
import com.example.util.SchoolNpsnRepository
import com.example.util.TeacherMotivationAndScheduleHelper
import com.example.util.TodaySchedulePhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.MenuJadwalEnd
import com.example.ui.theme.MenuJadwalStart
import com.example.ui.theme.MenuJadwalTintDark
import com.example.ui.theme.MenuJadwalTintLight
import com.example.ui.theme.MenuJurnalEnd
import com.example.ui.theme.MenuJurnalStart
import com.example.ui.theme.MenuJurnalTintDark
import com.example.ui.theme.MenuJurnalTintLight
import com.example.ui.theme.MenuKelasEnd
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuKelasTintDark
import com.example.ui.theme.MenuKelasTintLight
import com.example.ui.theme.MenuNilaiEnd
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuNilaiTintDark
import com.example.ui.theme.MenuNilaiTintLight
import com.example.ui.theme.MenuPresensiEnd
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.MenuPresensiTintDark
import com.example.ui.theme.MenuPresensiTintLight
import com.example.ui.theme.MenuSiswaEnd
import com.example.ui.theme.MenuSiswaStart
import com.example.ui.theme.MenuSiswaTintDark
import com.example.ui.theme.MenuSiswaTintLight
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VioletPrimary
import java.util.Calendar

private data class TeacherMenuCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val metric: String,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color,
    val tintLight: Color,
    val tintDark: Color,
    val destination: TeacherWorkspaceDestination? = null,
    val onClickOverride: (() -> Unit)? = null
)

@Composable
fun WelcomeDashboardScreen(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    userPhotoPath: String?,
    isDarkTheme: Boolean,
    isSyncing: Boolean,
    autoSyncEnabled: Boolean,
    supabaseState: SupabaseConnectionState,
    pendingUsersCount: Int,
    classrooms: List<Classroom>,
    students: List<Student>,
    schedules: List<TeachingSchedule>,
    attendanceRecords: List<AttendanceRecord>,
    journals: List<TeachingJournal>,
    formativeAssessments: List<FormativeAssessment> = emptyList(),
    formativeEntries: List<FormativeEntry> = emptyList(),
    summativeAssessments: List<SummativeAssessment> = emptyList(),
    summativeEntries: List<SummativeEntry> = emptyList(),
    formativeCount: Int,
    summativeCount: Int,
    studentNotesCount: Int = 0,
    aiDocumentsCount: Int,
    announcements: List<SchoolAnnouncement> = emptyList(),
    readAnnouncementIds: Set<String> = emptySet(),
    unreadAnnouncementsCount: Int = 0,
    allUsers: List<UserAccount> = emptyList(),
    calendarEvents: List<com.example.model.AcademicCalendarEvent> = emptyList(),
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onToggleTheme: () -> Unit,
    onSyncNow: () -> Unit,
    onRefreshNotifications: () -> Unit = {},
    onPickUserPhotoUri: (Uri) -> Unit = {},
    onStartInAppUpdate: (AppReleaseInfo) -> Unit = {},
    onInstallDownloadedApk: (String) -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit = {},
    onCancelApkDownload: () -> Unit = {},
    onResetApkDownload: () -> Unit = {},
    onOpenUpdateUrl: (String) -> Unit = {},
    onQuickSaveClassroom: (String?, String, JenjangPendidikan, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onQuickSaveStudent: (String?, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onQuickImportStudents: (String, List<ImportedStudentRow>) -> Unit = { _, _ -> },
    onPublishAnnouncement: (String, String, AnnouncementCategory, Boolean, Boolean, String?, String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteAnnouncement: (String) -> Unit = {},
    onMarkAnnouncementRead: (String) -> Unit = {},
    onMarkAllAnnouncementsRead: () -> Unit = {},
    onNotify: (String) -> Unit = {},
    onOpenWorkspace: (TeacherWorkspaceDestination) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenProfile: () -> Unit,
    quickActionsMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickUserPhotoUri(uri)
        }
    }
    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    var pendingReleaseDialog by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var showAnnouncementsDialog by remember { mutableStateOf(false) }
    var showComposeAnnouncement by remember { mutableStateOf(false) }
    var showHeaderActionsMenu by remember { mutableStateOf(false) }
    var showMonthlyBundleDialog by remember { mutableStateOf(false) }
    val dashContext = LocalContext.current
    val dashScope = rememberCoroutineScope()
    val isPrincipal = currentUser.role == UserRole.KEPALA_SEKOLAH
    val isBkTeacher = currentUser.role == UserRole.GURU_BK
    val cleanNpsn = remember(teacherProfile.npsn) { NpsnHelper.normalize(teacherProfile.npsn) }
    val hasValidNpsn = NpsnHelper.isValid(cleanNpsn)
    var principalTeachers by remember { mutableStateOf<List<PrincipalTeacherSummary>>(emptyList()) }
    var isLoadingPrincipalStats by remember { mutableStateOf(false) }
    var principalStatsError by remember { mutableStateOf<String?>(null) }

    fun loadPrincipalOverview() {
        if (!isPrincipal || !hasValidNpsn) {
            principalTeachers = emptyList()
            principalStatsError = null
            return
        }
        dashScope.launch {
            isLoadingPrincipalStats = true
            principalStatsError = null
            val res = SchoolNpsnRepository.loadTeachersForSchoolNpsn(dashContext, cleanNpsn)
            res.onSuccess { data ->
                principalTeachers = data.teachers
            }.onFailure { err ->
                principalStatsError = err.message ?: "Gagal memuat ringkasan guru sekolah."
            }
            isLoadingPrincipalStats = false
        }
    }

    LaunchedEffect(isPrincipal, cleanNpsn) {
        if (isPrincipal) loadPrincipalOverview()
    }

    var hasSchoolPrincipal by remember(cleanNpsn) { mutableStateOf(false) }
    var schoolNotices by remember(cleanNpsn) { mutableStateOf<List<SchoolInternalNotice>>(emptyList()) }
    var schoolLeaves by remember(cleanNpsn) { mutableStateOf<List<SchoolTeacherLeave>>(emptyList()) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var isSubmittingLeave by remember { mutableStateOf(false) }
    var showSchoolNoticesDialog by remember { mutableStateOf(false) }

    fun loadTeacherSchoolCoordination() {
        if (isPrincipal || !hasValidNpsn) {
            hasSchoolPrincipal = false
            schoolNotices = emptyList()
            schoolLeaves = emptyList()
            return
        }
        dashScope.launch {
            val principalExists = SchoolNpsnRepository.checkSchoolHasPrincipal(cleanNpsn)
            hasSchoolPrincipal = principalExists
            if (principalExists) {
                SchoolNpsnRepository.loadSchoolLeaves(cleanNpsn).onSuccess { schoolLeaves = it }
            } else {
                schoolLeaves = emptyList()
            }
            SchoolNpsnRepository.loadSchoolNotices(cleanNpsn).onSuccess { schoolNotices = it }
        }
    }

    LaunchedEffect(isPrincipal, currentUser.id, cleanNpsn) {
        if (!isPrincipal) loadTeacherSchoolCoordination()
    }

    var clockTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            clockTick = System.currentTimeMillis()
        }
    }

    val liveCalendar = remember(clockTick) { Calendar.getInstance() }
    val greeting = remember(clockTick) {
        when (liveCalendar.get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    val isSundayToday = remember(clockTick) {
        liveCalendar.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
    }
    val todayDay = remember(clockTick) {
        DayOfWeekId.fromCalendarDayOfWeek(liveCalendar.get(Calendar.DAY_OF_WEEK))
    }
    val todayDayLabel = if (isSundayToday) "Minggu" else todayDay.label
    val todayIso = remember(clockTick) { TeacherSuiteViewModel.todayIso() }
    val todayHolidayEvent = remember(calendarEvents, todayIso) {
        calendarEvents.firstOrNull { it.isHoliday && it.coversDate(todayIso) }
    }

    val todaySchedules = remember(schedules, todayDay, isSundayToday) {
        if (isSundayToday) emptyList()
        else schedules.filter { it.dayOfWeek == todayDay }.sortedBy { it.startTime }
    }
    val todaySchedulePhase = remember(todaySchedules, todayHolidayEvent, clockTick) {
        TeacherMotivationAndScheduleHelper.evaluateTodayPhase(
            todaySchedules = todaySchedules,
            cal = liveCalendar,
            holidayTitle = todayHolidayEvent?.title
        )
    }

    val todayAttendance = remember(attendanceRecords, todayIso) {
        attendanceRecords.filter { it.dateIso == todayIso }
    }
    val todayPresentCount = todayAttendance.count { it.status == AttendanceStatus.HADIR }
    val todayAttendancePercent = if (todayAttendance.isEmpty()) 0
    else ((todayPresentCount * 100f) / todayAttendance.size).toInt()

    val principalSnapshot = remember(principalTeachers, todayDay, todayIso) {
        com.example.util.SchoolMonitoringCalculator.compute(
            members = principalTeachers,
            selectedDayOrder = todayDay.order,
            todayIso = todayIso
        )
    }
    val principalTotalTeachers = principalSnapshot.totalTeachers
    val principalTotalStudents = principalSnapshot.totalStudents
    val principalTodaySchedules = principalSnapshot.schedulesOnDay.size
    val principalEmptyClasses = principalSnapshot.emptyClassroomsOnDay.size

    val menuItems = remember(
        currentUser.role,
        classrooms.size,
        students.size,
        studentNotesCount,
        schedules.size,
        calendarEvents.size,
        todayAttendance.size,
        journals.size,
        formativeCount,
        summativeCount,
        principalTotalTeachers,
        aiDocumentsCount
    ) {
        when (currentUser.role) {
            UserRole.KEPALA_SEKOLAH -> listOf(
                TeacherMenuCardItem(
                    id = "ks_monitoring",
                    title = "Monitoring Sekolah",
                    subtitle = "Guru, siswa, jadwal & kelas kosong",
                    metric = if (hasValidNpsn) "$principalTotalTeachers Guru" else "Atur NPSN",
                    icon = Icons.Rounded.School,
                    gradientStart = MenuKelasStart,
                    gradientEnd = MenuKelasEnd,
                    tintLight = MenuKelasTintLight,
                    tintDark = MenuKelasTintDark,
                    destination = TeacherWorkspaceDestination.KEPALA_SEKOLAH
                ),
                TeacherMenuCardItem(
                    id = "ks_ai",
                    title = "Asisten AI Kepsek",
                    subtitle = "RKT, SK, Surat Dinas & KOSP",
                    metric = "9 Fitur KS",
                    icon = Icons.Rounded.AutoAwesome,
                    gradientStart = VioletPrimary,
                    gradientEnd = VioletBright,
                    tintLight = MenuNilaiTintLight,
                    tintDark = MenuNilaiTintDark,
                    onClickOverride = onOpenAiAssistant
                ),
                TeacherMenuCardItem(
                    id = "ks_rombel",
                    title = "Data Rombel",
                    subtitle = "Kelas & struktur satuan",
                    metric = "${classrooms.size} Kelas",
                    icon = Icons.Rounded.Class,
                    gradientStart = MenuSiswaStart,
                    gradientEnd = MenuSiswaEnd,
                    tintLight = MenuSiswaTintLight,
                    tintDark = MenuSiswaTintDark,
                    destination = TeacherWorkspaceDestination.KELAS
                ),
                TeacherMenuCardItem(
                    id = "ks_agenda",
                    title = "Kalender & Agenda",
                    subtitle = "Jadwal sekolah & hari libur",
                    metric = "${calendarEvents.size} Agenda",
                    icon = Icons.Rounded.CalendarMonth,
                    gradientStart = MenuJadwalStart,
                    gradientEnd = MenuJadwalEnd,
                    tintLight = MenuJadwalTintLight,
                    tintDark = MenuJadwalTintDark,
                    destination = TeacherWorkspaceDestination.JADWAL
                ),
                TeacherMenuCardItem(
                    id = "ks_portofolio",
                    title = "Portofolio & CV",
                    subtitle = "Profil pimpinan & tautan QR",
                    metric = "Link & QR",
                    icon = Icons.Rounded.Badge,
                    gradientStart = MenuPresensiStart,
                    gradientEnd = MenuPresensiEnd,
                    tintLight = MenuPresensiTintLight,
                    tintDark = MenuPresensiTintDark,
                    destination = TeacherWorkspaceDestination.PORTOFOLIO
                ),
                TeacherMenuCardItem(
                    id = "ks_panduan",
                    title = "Panduan Kepsek",
                    subtitle = "Panduan monitoring & NPSN",
                    metric = "Bantuan",
                    icon = Icons.Rounded.MenuBook,
                    gradientStart = MenuJurnalStart,
                    gradientEnd = MenuJurnalEnd,
                    tintLight = MenuJurnalTintLight,
                    tintDark = MenuJurnalTintDark,
                    destination = TeacherWorkspaceDestination.PANDUAN
                )
            )

            UserRole.GURU_BK -> listOf(
                TeacherMenuCardItem(
                    id = "bk_kelas",
                    title = "Kelas Binaan",
                    subtitle = "Rombel & sasaran layanan BK",
                    metric = "${classrooms.size} Kelas",
                    icon = Icons.Rounded.Class,
                    gradientStart = MenuKelasStart,
                    gradientEnd = MenuKelasEnd,
                    tintLight = MenuKelasTintLight,
                    tintDark = MenuKelasTintDark,
                    destination = TeacherWorkspaceDestination.KELAS
                ),
                TeacherMenuCardItem(
                    id = "bk_siswa",
                    title = "Siswa & Kasus BK",
                    subtitle = "Catatan perkembangan & konseling",
                    metric = "$studentNotesCount Catatan",
                    icon = Icons.Rounded.Psychology,
                    gradientStart = MenuSiswaStart,
                    gradientEnd = MenuSiswaEnd,
                    tintLight = MenuSiswaTintLight,
                    tintDark = MenuSiswaTintDark,
                    destination = TeacherWorkspaceDestination.SISWA
                ),
                TeacherMenuCardItem(
                    id = "bk_jadwal",
                    title = "Jadwal Layanan BK",
                    subtitle = "Klasikal & sesi konseling",
                    metric = "${schedules.size} Sesi",
                    icon = Icons.Rounded.CalendarMonth,
                    gradientStart = MenuJadwalStart,
                    gradientEnd = MenuJadwalEnd,
                    tintLight = MenuJadwalTintLight,
                    tintDark = MenuJadwalTintDark,
                    destination = TeacherWorkspaceDestination.JADWAL
                ),
                TeacherMenuCardItem(
                    id = "bk_presensi",
                    title = "Pantau Kehadiran",
                    subtitle = "Deteksi dini absensi siswa",
                    metric = if (todayAttendance.isEmpty()) "Belum isi" else "$todayAttendancePercent% Hadir",
                    icon = Icons.Rounded.FactCheck,
                    gradientStart = MenuPresensiStart,
                    gradientEnd = MenuPresensiEnd,
                    tintLight = MenuPresensiTintLight,
                    tintDark = MenuPresensiTintDark,
                    destination = TeacherWorkspaceDestination.PRESENSI
                ),
                TeacherMenuCardItem(
                    id = "bk_jurnal",
                    title = "Jurnal Layanan BK",
                    subtitle = "Catatan layanan & tindak lanjut",
                    metric = "${journals.size} Sesi",
                    icon = Icons.Rounded.MenuBook,
                    gradientStart = MenuJurnalStart,
                    gradientEnd = MenuJurnalEnd,
                    tintLight = MenuJurnalTintLight,
                    tintDark = MenuJurnalTintDark,
                    destination = TeacherWorkspaceDestination.JURNAL
                ),
                TeacherMenuCardItem(
                    id = "bk_asesmen",
                    title = "Asesmen & Sikap",
                    subtitle = "Rekap observasi & asesmen BK",
                    metric = "${formativeCount}F • ${summativeCount}S",
                    icon = Icons.Rounded.Grading,
                    gradientStart = MenuNilaiStart,
                    gradientEnd = MenuNilaiEnd,
                    tintLight = MenuNilaiTintLight,
                    tintDark = MenuNilaiTintDark,
                    destination = TeacherWorkspaceDestination.PENILAIAN
                )
            )

            else -> listOf(
                TeacherMenuCardItem(
                    id = "kelas",
                    title = "Kelola Kelas",
                    subtitle = "Rombel, tingkat & mapel ampu",
                    metric = "${classrooms.size} Kelas",
                    icon = Icons.Rounded.Class,
                    gradientStart = MenuKelasStart,
                    gradientEnd = MenuKelasEnd,
                    tintLight = MenuKelasTintLight,
                    tintDark = MenuKelasTintDark,
                    destination = TeacherWorkspaceDestination.KELAS
                ),
                TeacherMenuCardItem(
                    id = "siswa",
                    title = "Data Siswa",
                    subtitle = "Biodata siswa & kontak ortu",
                    metric = "${students.size} Siswa",
                    icon = Icons.Rounded.Groups,
                    gradientStart = MenuSiswaStart,
                    gradientEnd = MenuSiswaEnd,
                    tintLight = MenuSiswaTintLight,
                    tintDark = MenuSiswaTintDark,
                    destination = TeacherWorkspaceDestination.SISWA
                ),
                TeacherMenuCardItem(
                    id = "jadwal",
                    title = "Jadwal Mengajar",
                    subtitle = "Agenda sesi Senin – Sabtu",
                    metric = "${schedules.size} Sesi",
                    icon = Icons.Rounded.CalendarMonth,
                    gradientStart = MenuJadwalStart,
                    gradientEnd = MenuJadwalEnd,
                    tintLight = MenuJadwalTintLight,
                    tintDark = MenuJadwalTintDark,
                    destination = TeacherWorkspaceDestination.JADWAL
                ),
                TeacherMenuCardItem(
                    id = "presensi",
                    title = "Presensi Harian",
                    subtitle = "Absensi harian & rekap otomatis",
                    metric = if (todayAttendance.isEmpty()) "Belum isi" else "$todayAttendancePercent% Hadir",
                    icon = Icons.Rounded.FactCheck,
                    gradientStart = MenuPresensiStart,
                    gradientEnd = MenuPresensiEnd,
                    tintLight = MenuPresensiTintLight,
                    tintDark = MenuPresensiTintDark,
                    destination = TeacherWorkspaceDestination.PRESENSI
                ),
                TeacherMenuCardItem(
                    id = "jurnal",
                    title = "Jurnal Mengajar",
                    subtitle = "Materi, kegiatan & refleksi",
                    metric = "${journals.size} Jurnal",
                    icon = Icons.Rounded.MenuBook,
                    gradientStart = MenuJurnalStart,
                    gradientEnd = MenuJurnalEnd,
                    tintLight = MenuJurnalTintLight,
                    tintDark = MenuJurnalTintDark,
                    destination = TeacherWorkspaceDestination.JURNAL
                ),
                TeacherMenuCardItem(
                    id = "penilaian",
                    title = "Penilaian KM",
                    subtitle = "Formatif & Sumatif terpisah",
                    metric = "${formativeCount}F • ${summativeCount}S",
                    icon = Icons.Rounded.Grading,
                    gradientStart = MenuNilaiStart,
                    gradientEnd = MenuNilaiEnd,
                    tintLight = MenuNilaiTintLight,
                    tintDark = MenuNilaiTintDark,
                    destination = TeacherWorkspaceDestination.PENILAIAN
                )
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 760.dp -> 6
            maxWidth >= 320.dp -> 3
            else -> 2
        }
        val stackTodayCards = maxWidth < 360.dp

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Greeting Header with D'SAKU GURU Brand Logo & Single Expandable Action Menu
            item(span = { GridItemSpan(columns) }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_dsaku_guru),
                                contentDescription = stringResource(id = R.string.app_display_name),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            val brandTitleBrush = remember(isDarkTheme) {
                                if (isDarkTheme) {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFE9D5FF),
                                            VioletBright,
                                            GoldAccent
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MenuKelasStart,
                                            VioletPrimary,
                                            MenuJadwalEnd
                                        )
                                    )
                                }
                            }
                            val brandTaglineBrush = remember(isDarkTheme) {
                                if (isDarkTheme) {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFFDE68A),
                                            GoldAccent,
                                            Color(0xFFE879F9)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            VioletDeep,
                                            VioletPrimary,
                                            GoldDeep
                                        )
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.app_display_name),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp,
                                        brush = brandTitleBrush
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("dashboard_gradient_title")
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isDarkTheme) {
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        VioletPrimary.copy(alpha = 0.24f),
                                                        GoldAccent.copy(alpha = 0.16f)
                                                    )
                                                )
                                            } else {
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        VioletPrimary.copy(alpha = 0.10f),
                                                        GoldAccent.copy(alpha = 0.16f)
                                                    )
                                                )
                                            }
                                        )
                                        .border(
                                            width = 0.8.dp,
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    VioletPrimary.copy(alpha = if (isDarkTheme) 0.45f else 0.28f),
                                                    GoldAccent.copy(alpha = if (isDarkTheme) 0.55f else 0.40f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("dashboard_gradient_tagline")
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.app_tagline),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            brush = brandTaglineBrush
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (quickActionsMenu != null) {
                            quickActionsMenu()
                        } else {
                            Box {
                                SoftIconCircleButton(
                                    icon = if (showHeaderActionsMenu) Icons.Rounded.Close else Icons.Rounded.MoreVert,
                                    contentDescription = if (unreadAnnouncementsCount > 0) {
                                        "Menu Cepat ($unreadAnnouncementsCount notifikasi belum dibaca)"
                                    } else {
                                        "Menu Cepat"
                                    },
                                    onClick = { showHeaderActionsMenu = !showHeaderActionsMenu },
                                    tint = if (unreadAnnouncementsCount > 0) {
                                        StatusErrorFg
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    badgeColor = if (unreadAnnouncementsCount > 0) {
                                        StatusErrorFg
                                    } else if (autoSyncEnabled && supabaseState is SupabaseConnectionState.Connected) {
                                        StatusSuccessFg
                                    } else {
                                        null
                                    },
                                    badgeCount = unreadAnnouncementsCount,
                                    modifier = Modifier.testTag("dashboard_quick_actions_menu_button")
                                )

                                DropdownMenu(
                                    expanded = showHeaderActionsMenu,
                                    onDismissRequest = { showHeaderActionsMenu = false },
                                    shape = RoundedCornerShape(20.dp),
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isSyncing) "Menyinkronkan Cloud..." else "Sinkron Cloud",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        leadingIcon = {
                                            if (isSyncing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Sync,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        },
                                        trailingIcon = if (!isSyncing && autoSyncEnabled && supabaseState is SupabaseConnectionState.Connected) {
                                            {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(StatusSuccessFg)
                                                )
                                            }
                                        } else null,
                                        enabled = !isSyncing,
                                        onClick = {
                                            showHeaderActionsMenu = false
                                            onSyncNow()
                                        },
                                        modifier = Modifier.testTag("dashboard_sync_button")
                                    )

                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isDarkTheme) "Mode Siang" else "Mode Malam",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                contentDescription = null,
                                                tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            showHeaderActionsMenu = false
                                            onToggleTheme()
                                        },
                                        modifier = Modifier.testTag("dashboard_theme_toggle")
                                    )

                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Notifikasi Pesan",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (unreadAnnouncementsCount > 0) {
                                                    Icons.Rounded.NotificationsActive
                                                } else {
                                                    Icons.Rounded.Notifications
                                                },
                                                contentDescription = null,
                                                tint = if (unreadAnnouncementsCount > 0) {
                                                    StatusErrorFg
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = if (unreadAnnouncementsCount > 0) {
                                            {
                                                Surface(
                                                    color = StatusErrorBg,
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(
                                                        text = if (unreadAnnouncementsCount > 99) "99+" else "$unreadAnnouncementsCount",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = StatusErrorFg,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        } else null,
                                        onClick = {
                                            showHeaderActionsMenu = false
                                            onRefreshNotifications()
                                            showAnnouncementsDialog = true
                                        },
                                        modifier = Modifier.testTag("dashboard_notifications_button")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // 1-Click Update Available Banner (from GitHub Releases)
            if (appUpdateState is AppUpdateState.UpdateAvailable) {
                val release = appUpdateState.release
                item(span = { GridItemSpan(columns) }) {
                    val bannerShape = RoundedCornerShape(20.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(bannerShape)
                            .background(Brush.linearGradient(listOf(MenuPresensiStart, MenuSiswaStart)))
                            .clickable { pendingReleaseDialog = release }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("dashboard_update_available_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Pembaruan Aplikasi",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Versi Tersedia (${release.tagName})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            val previewLine = if (currentUser.role == UserRole.ADMIN) {
                                release.releaseNotes
                                    .lineSequence()
                                    .map { it.trim().trimStart('-', '*', '•', '#').trim() }
                                    .firstOrNull { it.isNotBlank() }
                                    ?.take(95)
                            } else {
                                null
                            }
                            Text(
                                text = if (!previewLine.isNullOrBlank()) {
                                    "Baru: $previewLine — Ketuk untuk rincian fitur & perbarui."
                                } else {
                                    "Ketuk untuk lihat Ringkasan Fitur Terbaru Aplikasi & perbarui."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MenuPresensiStart,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // User Profile Photo Hero Card (3D Claymorphic Violet Plush Surface)
            item(span = { GridItemSpan(columns) }) {
                val shape = RoundedCornerShape(30.dp)
                val heroInteraction = remember { MutableInteractionSource() }
                val displaySchool = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayPressBounce(heroInteraction, pressedScale = 0.98f)
                        .claymorphicGlow(
                            cornerRadius = 30.dp,
                            glowColor = VioletGlow,
                            darkTheme = isDarkTheme,
                            blurRadius = 18.dp,
                            offsetY = 8.dp
                        )
                        .clip(shape)
                        .background(Brush.linearGradient(listOf(VioletBright, VioletPrimary, VioletDeep)))
                        .clayInnerBevel(
                            cornerRadius = 30.dp,
                            darkTheme = false,
                            strokeWidth = 2.2.dp,
                            brightAlpha = 0.52f,
                            shadeAlpha = 0.3f
                        )
                        .clickable(
                            interactionSource = heroInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onOpenProfile
                        )
                        .padding(18.dp)
                        .testTag("dashboard_user_profile_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatarCircle(
                            fullName = currentUser.fullName,
                            photoPath = userPhotoPath,
                            size = 76.dp,
                            borderColor = Color.White.copy(alpha = 0.85f),
                            showEditBadge = true,
                            onClick = launchPhotoPicker,
                            modifier = Modifier.testTag("dashboard_user_avatar_button")
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = currentUser.role.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentUser.fullName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displaySchool,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasValidNpsn) {
                                Text(
                                    text = "NPSN: $cleanNpsn",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldAccent,
                                    maxLines = 1
                                )
                            } else if (isPrincipal || isBkTeacher) {
                                Text(
                                    text = "Lengkapi NPSN 8 digit di Profil",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFFDE68A),
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                                onClick = launchPhotoPicker,
                                modifier = Modifier.testTag("dashboard_change_photo_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = "Ganti Foto Profil",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (userPhotoPath != null) "Ganti Foto Profil" else "Pasang Foto Profil",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // School Announcements & Admin Messages Banner (Visible to all teachers in school)
            val topAnnouncement = announcements.firstOrNull { it.pinned } ?: announcements.firstOrNull()
            if (topAnnouncement != null) {
                val topIsUnread = topAnnouncement.id !in readAnnouncementIds &&
                    topAnnouncement.authorUserId != currentUser.id
                item(span = { GridItemSpan(columns) }) {
                    val noticeShape = RoundedCornerShape(24.dp)
                    val noticeInteraction = remember { MutableInteractionSource() }
                    val noticeBg = if (isDarkTheme) {
                        Brush.linearGradient(listOf(MenuJadwalTintDark, MaterialTheme.colorScheme.surface))
                    } else {
                        Brush.linearGradient(listOf(Color.White, MenuJadwalTintLight))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp)
                            .clayPressBounce(noticeInteraction, pressedScale = 0.975f)
                            .neumorphicShadow(
                                cornerRadius = 24.dp,
                                darkTheme = isDarkTheme,
                                blurRadius = 11.dp,
                                offset = 4.dp
                            )
                            .clip(noticeShape)
                            .background(noticeBg)
                            .clayInnerBevel(
                                cornerRadius = 24.dp,
                                darkTheme = isDarkTheme,
                                strokeWidth = 1.8.dp
                            )
                            .let { mod ->
                                if (topIsUnread) mod.border(1.5.dp, StatusErrorFg.copy(alpha = 0.55f), noticeShape)
                                else mod
                            }
                            .clickable(
                                interactionSource = noticeInteraction,
                                indication = androidx.compose.material3.ripple()
                            ) {
                                if (topIsUnread) onMarkAnnouncementRead(topAnnouncement.id)
                                showAnnouncementsDialog = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("dashboard_school_announcement_card"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .claymorphicGlow(
                                    cornerRadius = 14.dp,
                                    glowColor = MenuJadwalStart,
                                    darkTheme = isDarkTheme,
                                    blurRadius = 8.dp,
                                    offsetY = 3.dp
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(GoldAccent, MenuJadwalStart)))
                                .clayInnerBevel(cornerRadius = 14.dp, darkTheme = false, strokeWidth = 1.5.dp, brightAlpha = 0.5f, shadeAlpha = 0.25f),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (topIsUnread) Icons.Rounded.NotificationsActive else Icons.Rounded.Campaign,
                                contentDescription = "Pesan dari Admin",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (topIsUnread) {
                                    Surface(
                                        color = StatusErrorFg,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "BARU",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (topAnnouncement.pinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Disematkan",
                                        tint = MenuJadwalStart,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (topAnnouncement.isDirectMessage && currentUser.role != UserRole.ADMIN) {
                                        "Pesan Khusus Admin"
                                    } else {
                                        topAnnouncement.category.label
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MenuJadwalStart,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = topAnnouncement.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topAnnouncement.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = if (unreadAnnouncementsCount > 0) StatusErrorFg.copy(alpha = 0.16f) else GoldAccent.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = when {
                                    unreadAnnouncementsCount > 0 -> "$unreadAnnouncementsCount Baru"
                                    announcements.size > 1 -> "${announcements.size} Pesan"
                                    else -> "Baca"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (unreadAnnouncementsCount > 0) {
                                    StatusErrorFg
                                } else if (isDarkTheme) {
                                    GoldAccent
                                } else {
                                    MenuJadwalStart
                                },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Principal Live School Operational Monitoring Card (shown ONLY on Beranda!)
            if (isPrincipal) {
                item(span = { GridItemSpan(columns) }) {
                    SoftCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_principal_monitoring_summary"),
                        contentPadding = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(VioletPrimary, MenuPresensiStart))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = "Monitoring Sekolah",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dashboard Kepala Sekolah",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasValidNpsn) {
                                        "Total guru, siswa, jadwal & kelas kosong • NPSN $cleanNpsn"
                                    } else {
                                        "Isi NPSN 8 digit agar data operasional sekolah tampil otomatis"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (hasValidNpsn) {
                                SoftIconCircleButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = "Muat ulang ringkasan sekolah",
                                    onClick = { loadPrincipalOverview() },
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("dashboard_principal_refresh_btn")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (!hasValidNpsn) {
                            Surface(
                                color = StatusWarningBg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = StatusWarningFg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Kode NPSN belum valid. Buka Profil untuk melengkapi kode NPSN sekolah Anda.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = StatusWarningFg,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onOpenProfile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("dashboard_principal_fill_npsn_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Lengkapi NPSN di Profil", fontWeight = FontWeight.Bold)
                            }
                        } else if (isLoadingPrincipalStats) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Memuat ringkasan guru sekolah...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            if (principalStatsError != null) {
                                Text(
                                    text = principalStatsError ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusErrorFg,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PrincipalMiniKpiBox(
                                    label = "Guru",
                                    value = "$principalTotalTeachers",
                                    accent = MenuKelasStart,
                                    modifier = Modifier.weight(1f)
                                )
                                PrincipalMiniKpiBox(
                                    label = "Siswa",
                                    value = "$principalTotalStudents",
                                    accent = MenuSiswaStart,
                                    modifier = Modifier.weight(1f)
                                )
                                PrincipalMiniKpiBox(
                                    label = "Jadwal",
                                    value = "$principalTodaySchedules",
                                    accent = MenuJadwalStart,
                                    modifier = Modifier.weight(1f)
                                )
                                PrincipalMiniKpiBox(
                                    label = "Kosong",
                                    value = "$principalEmptyClasses",
                                    accent = if (principalEmptyClasses > 0) StatusErrorFg else StatusSuccessFg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (principalSnapshot.schedulesOnDay.isNotEmpty() || principalSnapshot.emptyClassroomsOnDay.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                if (principalSnapshot.emptyClassroomsOnDay.isNotEmpty()) {
                                    Surface(
                                        color = StatusWarningBg,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Kelas kosong ${todayDay.label}: ${principalSnapshot.emptyClassroomsOnDay.take(4).joinToString(", ") { it.name }}${if (principalSnapshot.emptyClassroomsOnDay.size > 4) " +${principalSnapshot.emptyClassroomsOnDay.size - 4}" else ""}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = StatusWarningFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                principalSnapshot.schedulesOnDay.take(3).forEach { row ->
                                    Text(
                                        text = "• ${row.startTime} Kelas ${row.classroomName} — ${row.subject} (${row.teacherName})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenWorkspace(TeacherWorkspaceDestination.KEPALA_SEKOLAH) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dashboard_principal_open_full_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Monitoring Sekolah", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onOpenAiAssistant,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dashboard_principal_open_ai_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Asisten AI Kepsek",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "AI Kepsek",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = StatusSuccessFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Mode Privasi: hanya menampilkan ringkasan kinerja & perangkat guru, tanpa data pribadi siswa.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
            // Today's Live Auto-Advancing Schedule / Daily Motivation Card (Full-width so text is never truncated)
            item(span = { GridItemSpan(columns) }) {
                val isMotivationMode = todaySchedulePhase is TodaySchedulePhase.HolidayOrWeekend ||
                    todaySchedulePhase is TodaySchedulePhase.BeforeFirstClass ||
                    todaySchedulePhase is TodaySchedulePhase.AllDone ||
                    todaySchedulePhase is TodaySchedulePhase.NoClassesToday
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_live_schedule_card"),
                    onClick = { onOpenWorkspace(TeacherWorkspaceDestination.JADWAL) },
                    contentPadding = 16.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.linearGradient(
                                        when {
                                            todaySchedulePhase is TodaySchedulePhase.HolidayOrWeekend ->
                                                listOf(MenuPresensiStart, GoldAccent)
                                            isMotivationMode -> listOf(VioletPrimary, GoldAccent)
                                            else -> listOf(MenuJadwalStart, MenuJadwalEnd)
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (todaySchedulePhase) {
                                    is TodaySchedulePhase.AllDone -> Icons.Rounded.CheckCircle
                                    is TodaySchedulePhase.HolidayOrWeekend,
                                    is TodaySchedulePhase.BeforeFirstClass,
                                    is TodaySchedulePhase.NoClassesToday -> Icons.Rounded.AutoAwesome
                                    else -> Icons.Rounded.Schedule
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (val phase = todaySchedulePhase) {
                                is TodaySchedulePhase.HolidayOrWeekend -> phase.badgeTitle
                                is TodaySchedulePhase.BeforeFirstClass -> if (isBkTeacher) "Semangat Layanan BK • $todayDayLabel" else "Semangat Pagi • $todayDayLabel"
                                is TodaySchedulePhase.InProgress -> if (isBkTeacher) "Sesi Layanan BK • $todayDayLabel" else "Sedang Mengajar • $todayDayLabel"
                                is TodaySchedulePhase.BetweenClasses -> if (isBkTeacher) "Sesi BK Berikutnya • $todayDayLabel" else "Jadwal Berikutnya • $todayDayLabel"
                                is TodaySchedulePhase.AllDone -> if (isBkTeacher) "Selesai Layanan BK • $todayDayLabel" else "Selesai Mengajar • $todayDayLabel"
                                is TodaySchedulePhase.NoClassesToday -> if (isBkTeacher) "Inspirasi Guru BK • $todayDayLabel" else "Motivasi Hari Ini • $todayDayLabel"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    when (val phase = todaySchedulePhase) {
                        is TodaySchedulePhase.HolidayOrWeekend -> {
                            Text(
                                text = "“${phase.quote}”",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = (if (phase.isHoliday) GoldAccent else MenuPresensiStart).copy(
                                    alpha = if (isDarkTheme) 0.24f else 0.14f
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = phase.occasionSubtitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (phase.isHoliday) {
                                        if (isDarkTheme) GoldAccent else MenuJadwalStart
                                    } else {
                                        if (isDarkTheme) MenuPresensiEnd else MenuPresensiStart
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        is TodaySchedulePhase.BeforeFirstClass -> {
                            Text(
                                text = "“${phase.morningQuote}”",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = MenuJadwalStart.copy(alpha = if (isDarkTheme) 0.24f else 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Sesi 1 • ${phase.firstClass.startTime}–${phase.firstClass.endTime} • ${phase.firstClass.subject} (Kelas ${phase.firstClass.classroomName})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDarkTheme) MenuJadwalEnd else MenuJadwalStart,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        is TodaySchedulePhase.InProgress -> {
                            Surface(
                                color = StatusSuccessFg.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${phase.currentClass.startTime}–${phase.currentClass.endTime} • Sisa ${phase.minutesRemaining} mnt",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = StatusSuccessFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${phase.currentClass.subject} • Kelas ${phase.currentClass.classroomName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val nextCls = phase.nextClass
                            if (nextCls != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Selanjutnya otomatis: ${nextCls.startTime} ${nextCls.subject} (Kelas ${nextCls.classroomName})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDarkTheme) MenuJadwalEnd else MenuJadwalStart
                                )
                            }
                        }
                        is TodaySchedulePhase.BetweenClasses -> {
                            Surface(
                                color = MenuJadwalStart.copy(alpha = if (isDarkTheme) 0.24f else 0.13f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Mulai ${phase.nextClass.startTime} (${phase.minutesUntilNext} mnt lagi) • ${phase.completedCount}/${phase.totalToday} sesi selesai",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isDarkTheme) MenuJadwalEnd else MenuJadwalStart,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${phase.nextClass.subject} • Kelas ${phase.nextClass.classroomName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (phase.nextClass.room.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = phase.nextClass.room,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        is TodaySchedulePhase.AllDone -> {
                            Text(
                                text = "“${phase.closingQuote}”",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = StatusSuccessFg.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "✓ ${phase.totalCompleted} Sesi Mengajar Hari Ini Tuntas",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusSuccessFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        is TodaySchedulePhase.NoClassesToday -> {
                            Text(
                                text = "“${phase.dailyQuote}”",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Ketuk untuk kelola jadwal mengajar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Conditional Teacher Leave Reporting (ONLY shown when school NPSN has a registered Kepala Sekolah)
            if (hasValidNpsn && hasSchoolPrincipal) {
                item(span = { GridItemSpan(columns) }) {
                    val myLeaveToday = schoolLeaves.firstOrNull {
                        it.userId == currentUser.id && it.dateIso == todayIso
                    }
                    val isReplaced = myLeaveToday?.status == TeacherLeaveStatus.DIGANTIKAN &&
                        !myLeaveToday.substituteName.isNullOrBlank()
                    SoftCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_teacher_leave_card"),
                        onClick = { showLeaveDialog = true },
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isReplaced) StatusSuccessBg else StatusWarningBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventBusy,
                                    contentDescription = "Lapor Izin atau Sakit",
                                    tint = if (isReplaced) StatusSuccessFg else StatusWarningFg,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (myLeaveToday != null) {
                                        "Status Izin Hari Ini: ${myLeaveToday.type.label}"
                                    } else {
                                        "Lapor Izin / Sakit"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        isReplaced -> "Inval ditunjuk: ${myLeaveToday?.substituteName}"
                                        myLeaveToday != null -> "${myLeaveToday.status.label} • Ketuk untuk perbarui"
                                        else -> "Kirim info ke Kepala Sekolah agar kelas dicarikan pengganti"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isReplaced) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = if (myLeaveToday != null) {
                                    if (isReplaced) StatusSuccessBg else StatusWarningBg
                                } else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (myLeaveToday != null) myLeaveToday.status.label else "Lapor",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (myLeaveToday != null) {
                                        if (isReplaced) StatusSuccessFg else StatusWarningFg
                                    } else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Internal School Notices from Kepala Sekolah (same NPSN)
            if (hasValidNpsn && schoolNotices.isNotEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    val unreadCount = schoolNotices.count { currentUser.id !in it.readBy }
                    val latestNotice = schoolNotices.first()
                    SoftCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_school_notices_card"),
                        onClick = { showSchoolNoticesDialog = true },
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = "Instruksi Kepala Sekolah",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Instruksi Kepala Sekolah",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = latestNotice.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = if (unreadCount > 0) StatusErrorBg else StatusSuccessBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (unreadCount > 0) "$unreadCount Baru" else "Terbaca",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (unreadCount > 0) StatusErrorFg else StatusSuccessFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Guru BK Early Warning System (Students with ALPA + SAKIT >= 3 this month)
            if (isBkTeacher) {
                item(span = { GridItemSpan(columns) }) {
                    val monthPrefix = todayIso.take(7)
                    val classMap = classrooms.associate { it.id to it.name }
                    val studentMap = students.associateBy { it.id }
                    data class RiskStudent(
                        val student: Student,
                        val className: String,
                        val alpa: Int,
                        val sakit: Int
                    )
                    val atRisk = remember(attendanceRecords, students, classrooms, monthPrefix) {
                        attendanceRecords
                            .filter { it.dateIso.startsWith(monthPrefix) && (it.status == AttendanceStatus.ALPA || it.status == AttendanceStatus.SAKIT) }
                            .groupBy { it.studentId }
                            .mapNotNull { (sid, recs) ->
                                val st = studentMap[sid] ?: return@mapNotNull null
                                val alpa = recs.count { it.status == AttendanceStatus.ALPA }
                                val sakit = recs.count { it.status == AttendanceStatus.SAKIT }
                                if (alpa + sakit >= 3) {
                                    RiskStudent(st, classMap[st.classroomId] ?: "-", alpa, sakit)
                                } else null
                            }
                            .sortedWith(compareByDescending<RiskStudent> { it.alpa }.thenByDescending { it.sakit })
                    }
                    SoftCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_bk_early_warning_card"),
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Peringatan Dini Kehadiran",
                                tint = if (atRisk.isNotEmpty()) StatusErrorFg else StatusSuccessFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Peringatan Dini Kehadiran ($monthPrefix)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = if (atRisk.isNotEmpty()) StatusErrorBg else StatusSuccessBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (atRisk.isEmpty()) "Aman" else "${atRisk.size} Siswa",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (atRisk.isEmpty()) StatusSuccessFg else StatusErrorFg,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (atRisk.isEmpty()) {
                            Text(
                                text = "Belum ada siswa dengan ketidakhadiran (Alpa + Sakit ≥ 3 hari) pada bulan ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            atRisk.take(4).forEach { r ->
                                val isSevere = r.alpa >= 3
                                Surface(
                                    color = if (isSevere) StatusErrorBg.copy(alpha = 0.7f) else StatusWarningBg.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${r.student.fullName} (Kls ${r.className})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSevere) StatusErrorFg else StatusWarningFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Alpa: ${r.alpa} • Sakit: ${r.sakit} hari bulan ini",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSevere) StatusErrorFg else StatusWarningFg
                                            )
                                        }
                                        if (r.student.parentPhone.isNotBlank()) {
                                            Surface(
                                                color = StatusSuccessBg,
                                                shape = RoundedCornerShape(50),
                                                onClick = {
                                                    val msg = "Assalamu'alaikum / Selamat pagi Bapak/Ibu wali dari *${r.student.fullName}* (Kelas ${r.className}). " +
                                                        "Saya Guru BK ${teacherProfile.namaSekolah.ifBlank { "" }} ingin menindaklanjuti kehadiran ananda bulan ini (Alpa: ${r.alpa}, Sakit: ${r.sakit} hari). " +
                                                        "Mohon konfirmasi dan kerja sama Bapak/Ibu. Terima kasih."
                                                    ParentWhatsAppHelper.openWhatsApp(dashContext, r.student.parentPhone, msg)
                                                        .onFailure { onNotify(it.message ?: "Gagal membuka WhatsApp.") }
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("bk_ew_wa_${r.student.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                                                        contentDescription = "Hubungi Ortu via WA",
                                                        tint = StatusSuccessFg,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "WA Ortu",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = StatusSuccessFg
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = { onOpenWorkspace(TeacherWorkspaceDestination.SISWA) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Buka Siswa & Catat Kasus BK", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            } // end else !isPrincipal

            // Section Title
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (currentUser.role) {
                            UserRole.KEPALA_SEKOLAH -> "Menu Kinerja Kepala Sekolah"
                            UserRole.GURU_BK -> "Menu Kinerja Guru BK"
                            else -> "Menu Kinerja Guru"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = when (currentUser.role) {
                                UserRole.KEPALA_SEKOLAH -> "6 Modul Manajerial"
                                UserRole.GURU_BK -> "6 Modul Layanan BK"
                                else -> "6 Modul Utama"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 6-Item Bento Square Grid (Role-Tailored Menu Kinerja)
            items(menuItems, key = { it.id }) { item ->
                val accentTextColor = if (isDarkTheme) item.gradientEnd else item.gradientStart
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 116.dp)
                        .testTag("dashboard_menu_${item.id}"),
                    cornerRadius = 18.dp,
                    onClick = {
                        item.onClickOverride?.invoke()
                            ?: item.destination?.let { onOpenWorkspace(it) }
                    },
                    contentPadding = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .claymorphicGlow(
                                    cornerRadius = 12.dp,
                                    glowColor = item.gradientStart,
                                    darkTheme = isDarkTheme,
                                    blurRadius = 8.dp,
                                    offsetY = 3.dp
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(item.gradientEnd, item.gradientStart))
                                )
                                .clayInnerBevel(
                                    cornerRadius = 12.dp,
                                    darkTheme = false,
                                    strokeWidth = 1.5.dp,
                                    brightAlpha = 0.55f,
                                    shadeAlpha = 0.25f
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                lineHeight = 14.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            minLines = 2,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Surface(
                            color = item.gradientStart.copy(alpha = if (isDarkTheme) 0.24f else 0.12f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = item.metric,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = accentTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Quick Asisten AI Shortcut Banner for Guru BK & Kepala Sekolah
            if (isBkTeacher || isPrincipal) {
                item(span = { GridItemSpan(columns) }) {
                    val aiShape = RoundedCornerShape(24.dp)
                    val aiInteraction = remember { MutableInteractionSource() }
                    val aiBg = if (isDarkTheme) {
                        Brush.linearGradient(listOf(MenuNilaiTintDark, MaterialTheme.colorScheme.surface))
                    } else {
                        Brush.linearGradient(listOf(Color.White, MenuNilaiTintLight))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 66.dp)
                            .clayPressBounce(aiInteraction, pressedScale = 0.975f)
                            .neumorphicShadow(
                                cornerRadius = 24.dp,
                                darkTheme = isDarkTheme,
                                blurRadius = 11.dp,
                                offset = 4.dp
                            )
                            .clip(aiShape)
                            .background(aiBg)
                            .clayInnerBevel(
                                cornerRadius = 24.dp,
                                darkTheme = isDarkTheme,
                                strokeWidth = 1.8.dp
                            )
                            .clickable(
                                interactionSource = aiInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = onOpenAiAssistant
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("dashboard_role_ai_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .claymorphicGlow(
                                    cornerRadius = 14.dp,
                                    glowColor = VioletPrimary,
                                    darkTheme = isDarkTheme,
                                    blurRadius = 8.dp,
                                    offsetY = 3.dp
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(VioletBright, VioletPrimary)))
                                .clayInnerBevel(cornerRadius = 14.dp, darkTheme = false, strokeWidth = 1.5.dp, brightAlpha = 0.52f, shadeAlpha = 0.25f),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Asisten AI Khusus Peran",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBkTeacher) "Asisten AI Guru BK (9 Dokumen)" else "Asisten AI Kepala Sekolah (9 Dokumen)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBkTeacher) {
                                    "Buat RPL Klasikal, Konseling, PROTA BK, AKPD, Home Visit & Laporan Layanan"
                                } else {
                                    "Buat RKT/RKJM, SK Tugas, Surat Dinas, Notulen, Evaluasi & KOSP"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = VioletPrimary.copy(alpha = if (isDarkTheme) 0.26f else 0.12f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Buka AI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isDarkTheme) MenuNilaiEnd else VioletPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 1-Click Monthly Teacher Administration PDF Bundle Banner (Guru & Guru BK)
            if (!isPrincipal) {
            item(span = { GridItemSpan(columns) }) {
                val bundleShape = RoundedCornerShape(24.dp)
                val bundleInteraction = remember { MutableInteractionSource() }
                val bundleBg = if (isDarkTheme) {
                    Brush.linearGradient(listOf(MenuNilaiTintDark, MaterialTheme.colorScheme.surface))
                } else {
                    Brush.linearGradient(listOf(Color.White, MenuNilaiTintLight))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 66.dp)
                        .clayPressBounce(bundleInteraction, pressedScale = 0.975f)
                        .neumorphicShadow(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            blurRadius = 11.dp,
                            offset = 4.dp
                        )
                        .clip(bundleShape)
                        .background(bundleBg)
                        .clayInnerBevel(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            strokeWidth = 1.8.dp
                        )
                        .clickable(
                            interactionSource = bundleInteraction,
                            indication = androidx.compose.material3.ripple()
                        ) { showMonthlyBundleDialog = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("dashboard_monthly_bundle_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .claymorphicGlow(
                                cornerRadius = 14.dp,
                                glowColor = MenuNilaiStart,
                                darkTheme = isDarkTheme,
                                blurRadius = 8.dp,
                                offsetY = 3.dp
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(MenuNilaiEnd, VioletPrimary)))
                            .clayInnerBevel(cornerRadius = 14.dp, darkTheme = false, strokeWidth = 1.5.dp, brightAlpha = 0.52f, shadeAlpha = 0.25f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assessment,
                            contentDescription = "Bundel Laporan Bulanan",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBkTeacher) "Bundel Laporan Layanan BK (1-Klik)" else "Bundel Laporan Bulanan (1-Klik)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isBkTeacher) {
                                "Gabung Kehadiran, Jurnal Layanan BK, Asesmen & Jadwal jadi 1 PDF A4 resmi"
                            } else {
                                "Gabung Presensi, Jurnal, Nilai KM & Jadwal jadi 1 PDF A4 resmi + TTD"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = VioletPrimary.copy(alpha = if (isDarkTheme) 0.26f else 0.12f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "PDF A4",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isDarkTheme) MenuNilaiEnd else VioletPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            } // end if (!isPrincipal)

            // Portofolio & Arsip Digital Guru Quick Banner
            item(span = { GridItemSpan(columns) }) {
                val pfShape = RoundedCornerShape(24.dp)
                val pfInteraction = remember { MutableInteractionSource() }
                val pfBg = if (isDarkTheme) {
                    Brush.linearGradient(listOf(MenuJadwalTintDark, MaterialTheme.colorScheme.surface))
                } else {
                    Brush.linearGradient(listOf(Color.White, MenuJadwalTintLight))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clayPressBounce(pfInteraction, pressedScale = 0.975f)
                        .neumorphicShadow(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            blurRadius = 11.dp,
                            offset = 4.dp
                        )
                        .clip(pfShape)
                        .background(pfBg)
                        .clayInnerBevel(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            strokeWidth = 1.8.dp
                        )
                        .clickable(
                            interactionSource = pfInteraction,
                            indication = androidx.compose.material3.ripple()
                        ) { onOpenWorkspace(TeacherWorkspaceDestination.PORTOFOLIO) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("dashboard_open_portfolio_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .claymorphicGlow(
                                cornerRadius = 14.dp,
                                glowColor = VioletPrimary,
                                darkTheme = isDarkTheme,
                                blurRadius = 8.dp,
                                offsetY = 3.dp
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(VioletPrimary, GoldAccent)))
                            .clayInnerBevel(cornerRadius = 14.dp, darkTheme = false, strokeWidth = 1.5.dp, brightAlpha = 0.52f, shadeAlpha = 0.25f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "Portofolio & Arsip Digital Guru",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isPrincipal -> "Portofolio & Profil Pimpinan"
                                isBkTeacher -> "Portofolio & Profil Guru BK"
                                else -> "Portofolio & Arsip Digital Guru"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isPrincipal -> "Link kustom CV pimpinan, profil sekolah, link pendek & kartu QR"
                                isBkTeacher -> "Link kustom CV Guru BK, etalase layanan, link pendek & kartu QR"
                                else -> "Link kustom CV, etalase perangkat ajar, link pendek & kartu QR supervisi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = VioletPrimary.copy(alpha = if (isDarkTheme) 0.28f else 0.12f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Link & QR",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isDarkTheme) GoldAccent else VioletPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Complete User Guide Quick Banner (Neumorphic-Claymorphic)
            item(span = { GridItemSpan(columns) }) {
                val guideShape = RoundedCornerShape(24.dp)
                val guideInteraction = remember { MutableInteractionSource() }
                val guideBg = if (isDarkTheme) {
                    Brush.linearGradient(listOf(MenuSiswaTintDark, MaterialTheme.colorScheme.surface))
                } else {
                    Brush.linearGradient(listOf(Color.White, MenuSiswaTintLight))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clayPressBounce(guideInteraction, pressedScale = 0.975f)
                        .neumorphicShadow(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            blurRadius = 11.dp,
                            offset = 4.dp
                        )
                        .clip(guideShape)
                        .background(guideBg)
                        .clayInnerBevel(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            strokeWidth = 1.8.dp
                        )
                        .clickable(
                            interactionSource = guideInteraction,
                            indication = androidx.compose.material3.ripple()
                        ) { onOpenWorkspace(TeacherWorkspaceDestination.PANDUAN) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("dashboard_open_panduan_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .claymorphicGlow(
                                cornerRadius = 14.dp,
                                glowColor = MenuSiswaStart,
                                darkTheme = isDarkTheme,
                                blurRadius = 8.dp,
                                offsetY = 3.dp
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(MenuSiswaEnd, MenuKelasStart)))
                            .clayInnerBevel(cornerRadius = 14.dp, darkTheme = false, strokeWidth = 1.5.dp, brightAlpha = 0.52f, shadeAlpha = 0.25f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Panduan Penggunaan",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panduan Lengkap Penggunaan Aplikasi",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Langkah detail fitur guru, Asisten AI, Cloud & cara pasang di HP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (isDarkTheme) MenuSiswaEnd else MenuSiswaStart,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    pendingReleaseDialog?.let { release ->
        InAppUpdateDialog(
            appUpdateState = AppUpdateState.UpdateAvailable(release),
            apkDownloadState = apkDownloadState,
            allowRepoConfig = false,
            isAdmin = currentUser.role == UserRole.ADMIN,
            onDismiss = {
                pendingReleaseDialog = null
                onResetApkDownload()
            },
            onStartDirectUpdate = onStartInAppUpdate,
            onInstallDownloadedApk = onInstallDownloadedApk,
            onOpenInstallPermissionSettings = onOpenInstallPermissionSettings,
            onCancelDownload = onCancelApkDownload,
            onOpenBrowserUrl = { url ->
                pendingReleaseDialog = null
                onResetApkDownload()
                onOpenUpdateUrl(url)
            }
        )
    }

    if (showAnnouncementsDialog) {
        SchoolAnnouncementsListDialog(
            announcements = announcements,
            isAdmin = currentUser.role == UserRole.ADMIN,
            readIds = readAnnouncementIds,
            currentUserId = currentUser.id,
            onMarkRead = onMarkAnnouncementRead,
            onMarkAllRead = onMarkAllAnnouncementsRead,
            onRefresh = onRefreshNotifications,
            onDeleteAnnouncement = onDeleteAnnouncement,
            onOpenCompose = { showComposeAnnouncement = true },
            onDismiss = { showAnnouncementsDialog = false }
        )
    }

    if (showComposeAnnouncement) {
        ComposeAnnouncementDialog(
            schoolName = currentUser.schoolName,
            teachers = allUsers.filter { it.id != currentUser.id },
            onDismiss = { showComposeAnnouncement = false },
            onPublish = onPublishAnnouncement
        )
    }

    if (showMonthlyBundleDialog) {
        MonthlyBundleReportDialog(
            classrooms = classrooms,
            students = students,
            attendanceRecords = attendanceRecords,
            journals = journals,
            schedules = schedules,
            formativeAssessments = formativeAssessments,
            formativeEntries = formativeEntries,
            summativeAssessments = summativeAssessments,
            summativeEntries = summativeEntries,
            teacherProfile = teacherProfile,
            onNotify = onNotify,
            onDismiss = { showMonthlyBundleDialog = false }
        )
    }

    if (showLeaveDialog) {
        val myLeaveToday = schoolLeaves.firstOrNull {
            it.userId == currentUser.id && it.dateIso == todayIso
        }
        TeacherLeaveReportDialog(
            defaultDateIso = todayIso,
            existingLeave = myLeaveToday,
            todaySchedules = todaySchedules,
            isSubmitting = isSubmittingLeave,
            onDismiss = { showLeaveDialog = false },
            onSubmit = { dateIso, type, note ->
                dashScope.launch {
                    isSubmittingLeave = true
                    val res = SchoolNpsnRepository.submitTeacherLeave(
                        user = currentUser,
                        profile = teacherProfile,
                        dateIso = dateIso,
                        type = type,
                        note = note,
                        affectedSchedules = todaySchedules
                    )
                    isSubmittingLeave = false
                    res.onSuccess { saved ->
                        schoolLeaves = (schoolLeaves.filterNot { it.id == saved.id } + saved)
                            .sortedWith(compareByDescending<SchoolTeacherLeave> { it.dateIso }.thenByDescending { it.updatedAtMs })
                        showLeaveDialog = false
                        onNotify("Laporan ${saved.type.label} terkirim ke Kepala Sekolah.")
                    }.onFailure { err ->
                        onNotify(err.message ?: "Gagal mengirim laporan izin.")
                    }
                }
            }
        )
    }

    if (showSchoolNoticesDialog) {
        SchoolInternalNoticesDialog(
            notices = schoolNotices,
            currentUserId = currentUser.id,
            onMarkRead = { notice ->
                dashScope.launch {
                    SchoolNpsnRepository.markSchoolNoticeRead(notice, currentUser.id)
                        .onSuccess { updated ->
                            schoolNotices = schoolNotices.map { if (it.id == updated.id) updated else it }
                        }
                        .onFailure { err ->
                            onNotify(err.message ?: "Gagal menandai pengumuman.")
                        }
                }
            },
            onDismiss = { showSchoolNoticesDialog = false }
        )
    }
}

@Composable
private fun PrincipalMiniKpiBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

