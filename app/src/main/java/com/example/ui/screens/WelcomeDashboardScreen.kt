package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.Student
import com.example.model.SupabaseConnectionState
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.TeacherWorkspaceDestination
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftRingProgress
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.GoldAccent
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
    formativeCount: Int,
    summativeCount: Int,
    aiDocumentsCount: Int,
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    onToggleTheme: () -> Unit,
    onSyncNow: () -> Unit,
    onUpdateUserPhoto: (String?) -> Unit = {},
    onOpenUpdateUrl: (String) -> Unit = {},
    onOpenWorkspace: (TeacherWorkspaceDestination) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    ProfilePhotoHelper.saveProfilePhotoFromUri(context, currentUser.id, uri)
                }
                if (savedPath != null) {
                    onUpdateUserPhoto(savedPath)
                }
            }
        }
    }
    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    var pendingReleaseDialog by remember { mutableStateOf<AppReleaseInfo?>(null) }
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
            // Top Greeting Header with D'SAKU GURU Brand Logo & Tagline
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
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(id = R.string.app_display_name),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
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

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isSyncing) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                SoftIconCircleButton(
                                    icon = Icons.Rounded.Sync,
                                    contentDescription = "Sinkron Cloud",
                                    onClick = onSyncNow,
                                    badgeColor = if (autoSyncEnabled && supabaseState is SupabaseConnectionState.Connected) {
                                        StatusSuccessFg
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.testTag("dashboard_sync_button")
                                )
                            }

                            SoftIconCircleButton(
                                icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Mode Siang" else "Mode Malam",
                                onClick = onToggleTheme,
                                tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("dashboard_theme_toggle")
                            )

                            SoftIconCircleButton(
                                icon = Icons.Rounded.PersonOutline,
                                contentDescription = "Profil",
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("dashboard_profile_button")
                            )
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
                                text = "Ketuk untuk mengunduh APK terbaru — data guru tetap aman.",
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

            // Admin Dashboard Quick Banner (Only visible to Admin)
            if (currentUser.role == UserRole.ADMIN) {
                item(span = { GridItemSpan(columns) }) {
                    SoftCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_admin_card"),
                        onClick = { onOpenWorkspace(TeacherWorkspaceDestination.ADMIN_USERS) },
                        contentPadding = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dashboard Admin Pengguna",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Text(
                                    text = if (pendingUsersCount > 0) {
                                        "$pendingUsersCount pendaftaran guru menunggu persetujuan Anda"
                                    } else {
                                        "Kelola akun guru, persetujuan registrasi & peran"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pendingUsersCount > 0) StatusWarningFg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (pendingUsersCount > 0) {
                                Surface(color = StatusWarningBg, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "$pendingUsersCount Baru",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = StatusWarningFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // User Profile Photo Hero Card (replaces previous AI Generator 1-click banner)
            item(span = { GridItemSpan(columns) }) {
                val shape = RoundedCornerShape(26.dp)
                val displaySchool = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 14.dp,
                            shape = shape,
                            ambientColor = VioletGlow.copy(alpha = 0.45f),
                            spotColor = VioletGlow.copy(alpha = 0.5f)
                        )
                        .clip(shape)
                        .background(Brush.linearGradient(listOf(VioletPrimary, VioletBright, VioletDeep)))
                        .clickable(onClick = onOpenProfile)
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

            // 6-Item Compact Colorful Responsive Menu Kinerja Guru Grid
            items(menuItems, key = { it.title }) { item ->
                val cardShape = RoundedCornerShape(18.dp)
                val cardBg = if (isDarkTheme) {
                    Brush.linearGradient(listOf(item.tintDark, MaterialTheme.colorScheme.surface))
                } else {
                    Brush.linearGradient(listOf(Color.White, item.tintLight))
                }
                val accentTextColor = if (isDarkTheme) item.gradientEnd else item.gradientStart

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .shadow(
                            elevation = if (isDarkTheme) 6.dp else 5.dp,
                            shape = cardShape,
                            ambientColor = item.gradientStart.copy(alpha = 0.24f),
                            spotColor = item.gradientStart.copy(alpha = 0.30f)
                        )
                        .clip(cardShape)
                        .background(cardBg)
                        .border(
                            width = 1.dp,
                            color = item.gradientStart.copy(alpha = if (isDarkTheme) 0.34f else 0.22f),
                            shape = cardShape
                        )
                        .clickable { onOpenWorkspace(item.destination) }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .testTag("dashboard_menu_${item.destination.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(11.dp),
                                ambientColor = item.gradientStart.copy(alpha = 0.42f),
                                spotColor = item.gradientStart.copy(alpha = 0.48f)
                            )
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(listOf(item.gradientStart, item.gradientEnd))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(9.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(
                            color = item.gradientStart.copy(alpha = if (isDarkTheme) 0.24f else 0.13f),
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

            // Complete User Guide Quick Banner
            item(span = { GridItemSpan(columns) }) {
                val guideShape = RoundedCornerShape(18.dp)
                val guideBg = if (isDarkTheme) {
                    Brush.linearGradient(listOf(MenuSiswaTintDark, MaterialTheme.colorScheme.surface))
                } else {
                    Brush.linearGradient(listOf(Color.White, MenuSiswaTintLight))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(guideShape)
                        .background(guideBg)
                        .border(
                            width = 1.dp,
                            color = MenuSiswaStart.copy(alpha = if (isDarkTheme) 0.35f else 0.24f),
                            shape = guideShape
                        )
                        .clickable { onOpenWorkspace(TeacherWorkspaceDestination.PANDUAN) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("dashboard_open_panduan_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(MenuSiswaStart, MenuKelasStart))),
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
        AlertDialog(
            onDismissRequest = { pendingReleaseDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MenuPresensiStart
                )
            },
            title = {
                Text(
                    text = "Pembaruan D'SAKU GURU ${release.tagName}",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sizeText = release.formattedSizeMb?.let { " • $it" }.orEmpty()
                    Text(
                        text = "Versi terpasang: v${BuildConfig.VERSION_NAME} → Terbaru: ${release.tagName}$sizeText",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MenuPresensiStart
                    )
                    Text(
                        text = release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Catatan: Tidak perlu menghapus aplikasi lama. Cukup ketuk file APK yang diunduh lalu pilih Perbarui agar seluruh data lokal tetap aman.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingReleaseDialog = null
                        onOpenUpdateUrl(release.primaryDownloadUrl)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MenuPresensiStart,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("dashboard_download_update_confirm")
                ) {
                    Text("Unduh APK Terbaru", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReleaseDialog = null }) {
                    Text("Nanti Saja")
                }
            }
        )
    }
}
