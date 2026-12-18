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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.BulkImportStudentsDialog
import com.example.ui.components.ComposeAnnouncementDialog
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.QuickAddClassroomDialog
import com.example.ui.components.QuickAddStudentDialog
import com.example.ui.components.QuickPrintAssessmentDialog
import com.example.ui.components.QuickPrintAttendanceDialog
import com.example.ui.components.SchoolAnnouncementsListDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftRingProgress
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.clayInnerBevel
import com.example.ui.components.clayPressBounce
import com.example.ui.components.claymorphicGlow
import com.example.ui.components.neumorphicShadow
import com.example.ui.theme.GoldAccent
import com.example.util.ApkDownloadState
import com.example.util.ImportedStudentRow
import com.example.util.ProfilePhotoHelper
import kotlinx.coroutines.Dispatchers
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
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VioletPrimary
import java.util.Calendar

private data class TeacherMenuCardItem(
    val title: String,
    val subtitle: String,
    val metric: String,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color,
    val tintLight: Color,
    val tintDark: Color,
    val destination: TeacherWorkspaceDestination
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
    aiDocumentsCount: Int,
    announcements: List<SchoolAnnouncement> = emptyList(),
    readAnnouncementIds: Set<String> = emptySet(),
    unreadAnnouncementsCount: Int = 0,
    allUsers: List<UserAccount> = emptyList(),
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
    var showQuickAddClass by remember { mutableStateOf(false) }
    var showQuickAddStudent by remember { mutableStateOf(false) }
    var showQuickBulkImport by remember { mutableStateOf(false) }
    var showQuickPrintAttendance by remember { mutableStateOf(false) }
    var showQuickPrintAssessment by remember { mutableStateOf(false) }
    var showAnnouncementsDialog by remember { mutableStateOf(false) }
    var showComposeAnnouncement by remember { mutableStateOf(false) }
    var showHeaderActionsMenu by remember { mutableStateOf(false) }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    val todayDay = remember {
        DayOfWeekId.fromCalendarDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }
    val todayIso = remember { TeacherSuiteViewModel.todayIso() }

    val todaySchedules = remember(schedules, todayDay) {
        schedules.filter { it.dayOfWeek == todayDay }.sortedBy { it.startTime }
    }

    val todayAttendance = remember(attendanceRecords, todayIso) {
        attendanceRecords.filter { it.dateIso == todayIso }
    }
    val todayPresentCount = todayAttendance.count { it.status == AttendanceStatus.HADIR }
    val todayAttendancePercent = if (todayAttendance.isEmpty()) 0
    else ((todayPresentCount * 100f) / todayAttendance.size).toInt()

    val menuItems = remember(
        classrooms.size,
        students.size,
        schedules.size,
        todayAttendance.size,
        journals.size,
        formativeCount,
        summativeCount
    ) {
        listOf(
            TeacherMenuCardItem(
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 720.dp -> 3
            maxWidth >= 320.dp -> 2
            else -> 1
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.app_display_name),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(id = R.string.app_tagline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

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
                                text = "Pembaruan Tersedia (${release.tagName})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "Ketuk untuk perbarui langsung di dalam aplikasi — data guru tetap aman.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2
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

            // Aksi Cepat Strip: + Kelas, + Siswa, Cetak Presensi, Cetak Nilai
            item(span = { GridItemSpan(columns) }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Aksi Cepat",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionMiniTile(
                            label = "+ Kelas",
                            icon = Icons.Rounded.AddBusiness,
                            accentStart = MenuKelasStart,
                            accentEnd = MenuKelasEnd,
                            isDarkTheme = isDarkTheme,
                            onClick = { showQuickAddClass = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_add_class")
                        )
                        QuickActionMiniTile(
                            label = "+ Siswa",
                            icon = Icons.Rounded.PersonAdd,
                            accentStart = MenuSiswaStart,
                            accentEnd = MenuSiswaEnd,
                            isDarkTheme = isDarkTheme,
                            onClick = { showQuickAddStudent = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_add_student")
                        )
                        QuickActionMiniTile(
                            label = "Cetak Presensi",
                            icon = Icons.Rounded.Print,
                            accentStart = MenuPresensiStart,
                            accentEnd = MenuPresensiEnd,
                            isDarkTheme = isDarkTheme,
                            onClick = { showQuickPrintAttendance = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_print_attendance")
                        )
                        QuickActionMiniTile(
                            label = "Cetak Nilai",
                            icon = Icons.Rounded.Grading,
                            accentStart = MenuNilaiStart,
                            accentEnd = MenuNilaiEnd,
                            isDarkTheme = isDarkTheme,
                            onClick = { showQuickPrintAssessment = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_print_assessment")
                        )
                    }
                }
            }

            // Today's Schedule + Attendance Ring (Responsive stack on compact phones)
            item(span = { GridItemSpan(columns) }) {
                val scheduleCard: @Composable (Modifier) -> Unit = { cardMod ->
                    SoftCard(
                        modifier = cardMod,
                        onClick = { onOpenWorkspace(TeacherWorkspaceDestination.JADWAL) },
                        contentPadding = 16.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(listOf(MenuJadwalStart, MenuJadwalEnd))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Jadwal ${todayDay.label}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (todaySchedules.isEmpty()) {
                            Text(
                                text = "Belum ada jadwal hari ini. Ketuk untuk mengatur jadwal mengajar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            todaySchedules.take(2).forEach { sesi ->
                                Text(
                                    text = "${sesi.startTime} • ${sesi.subject} (${sesi.classroomName})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            if (todaySchedules.size > 2) {
                                Text(
                                    text = "+${todaySchedules.size - 2} sesi lainnya",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MenuJadwalStart
                                )
                            }
                        }
                    }
                }

                val attendanceCard: @Composable (Modifier) -> Unit = { cardMod ->
                    SoftCard(
                        modifier = cardMod,
                        onClick = { onOpenWorkspace(TeacherWorkspaceDestination.PRESENSI) },
                        contentPadding = 14.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Presensi Hari Ini",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MenuPresensiStart,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SoftRingProgress(
                                progress = if (todayAttendance.isEmpty()) 0.1f else todayAttendancePercent / 100f,
                                centerTitle = if (todayAttendance.isEmpty()) "0%" else "$todayAttendancePercent%",
                                centerSubtitle = "${todayPresentCount}H",
                                size = 74.dp,
                                ringColor = MenuPresensiEnd,
                                trackColor = if (isDarkTheme) MenuPresensiTintDark else MenuPresensiTintLight
                            )
                        }
                    }
                }

                if (stackTodayCards) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        scheduleCard(Modifier.fillMaxWidth())
                        attendanceCard(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        scheduleCard(Modifier.weight(1.22f))
                        attendanceCard(Modifier.weight(0.88f))
                    }
                }
            }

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
                        text = "Menu Kinerja Guru",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "6 Modul Utama",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 6-Item Tactile Claymorphic Colorful Menu Kinerja Guru Grid
            items(menuItems, key = { it.title }) { item ->
                val cardShape = RoundedCornerShape(24.dp)
                val tileInteraction = remember { MutableInteractionSource() }
                val cardBg = if (isDarkTheme) {
                    Brush.linearGradient(listOf(item.tintDark, MaterialTheme.colorScheme.surface))
                } else {
                    Brush.linearGradient(listOf(Color.White, item.tintLight))
                }
                val accentTextColor = if (isDarkTheme) item.gradientEnd else item.gradientStart

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 70.dp)
                        .clayPressBounce(tileInteraction, pressedScale = 0.96f)
                        .neumorphicShadow(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            blurRadius = 11.dp,
                            offset = 4.dp
                        )
                        .clip(cardShape)
                        .background(cardBg)
                        .clayInnerBevel(
                            cornerRadius = 24.dp,
                            darkTheme = isDarkTheme,
                            strokeWidth = 1.8.dp
                        )
                        .clickable(
                            interactionSource = tileInteraction,
                            indication = androidx.compose.material3.ripple()
                        ) { onOpenWorkspace(item.destination) }
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .testTag("dashboard_menu_${item.destination.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .claymorphicGlow(
                                cornerRadius = 14.dp,
                                glowColor = item.gradientStart,
                                darkTheme = isDarkTheme,
                                blurRadius = 9.dp,
                                offsetY = 3.dp
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(item.gradientEnd, item.gradientStart))
                            )
                            .clayInnerBevel(
                                cornerRadius = 14.dp,
                                darkTheme = false,
                                strokeWidth = 1.6.dp,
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

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(
                            color = item.gradientStart.copy(alpha = if (isDarkTheme) 0.26f else 0.13f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = item.metric,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accentTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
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

    if (showQuickAddClass) {
        QuickAddClassroomDialog(
            defaultTeacherName = currentUser.fullName,
            defaultAcademicYear = teacherProfile.tahunAjaran,
            onDismiss = { showQuickAddClass = false },
            onSave = { name, jenjang, gradeLevel, subjectFocus, academicYear, teacherName ->
                onQuickSaveClassroom(null, name, jenjang, gradeLevel, subjectFocus, academicYear, teacherName)
            }
        )
    }

    if (showQuickAddStudent) {
        QuickAddStudentDialog(
            classrooms = classrooms,
            onDismiss = { showQuickAddStudent = false },
            onRequestCreateClassFirst = { showQuickAddClass = true },
            onOpenBulkImport = { showQuickBulkImport = true },
            onSave = { classId, nisn, fullName, gender, parentPhone, notes ->
                onQuickSaveStudent(null, classId, nisn, fullName, gender, parentPhone, notes)
            }
        )
    }

    if (showQuickBulkImport) {
        BulkImportStudentsDialog(
            classrooms = classrooms,
            onDismiss = { showQuickBulkImport = false },
            onImportConfirmed = onQuickImportStudents,
            onNotify = onNotify
        )
    }

    if (showQuickPrintAttendance) {
        QuickPrintAttendanceDialog(
            classrooms = classrooms,
            students = students,
            attendanceRecords = attendanceRecords,
            teacherProfile = teacherProfile,
            onDismiss = { showQuickPrintAttendance = false },
            onNotify = onNotify
        )
    }

    if (showQuickPrintAssessment) {
        QuickPrintAssessmentDialog(
            classrooms = classrooms,
            students = students,
            formativeAssessments = formativeAssessments,
            formativeEntries = formativeEntries,
            summativeAssessments = summativeAssessments,
            summativeEntries = summativeEntries,
            teacherProfile = teacherProfile,
            onDismiss = { showQuickPrintAssessment = false },
            onNotify = onNotify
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
}

@Composable
private fun QuickActionMiniTile(
    label: String,
    icon: ImageVector,
    accentStart: Color,
    accentEnd: Color,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val bgBrush = if (isDarkTheme) {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                MaterialTheme.colorScheme.surface
            )
        )
    } else {
        Brush.linearGradient(listOf(Color.White, MaterialTheme.colorScheme.surface))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 78.dp)
            .clayPressBounce(interactionSource, pressedScale = 0.94f)
            .neumorphicShadow(
                cornerRadius = 22.dp,
                darkTheme = isDarkTheme,
                blurRadius = 10.dp,
                offset = 4.dp
            )
            .clip(shape)
            .background(bgBrush)
            .clayInnerBevel(cornerRadius = 22.dp, darkTheme = isDarkTheme, strokeWidth = 1.6.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .claymorphicGlow(
                    cornerRadius = 12.dp,
                    glowColor = accentStart,
                    darkTheme = isDarkTheme,
                    blurRadius = 8.dp,
                    offsetY = 3.dp
                )
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(accentEnd, accentStart)))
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
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
