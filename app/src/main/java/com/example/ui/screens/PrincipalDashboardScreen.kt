package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DayOfWeekId
import com.example.model.NpsnHelper
import com.example.model.PrincipalTeacherSummary
import com.example.model.SchoolInternalNotice
import com.example.model.SchoolTeacherLeave
import com.example.model.TeacherLeaveStatus
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.components.AssignSubstituteDialog
import com.example.ui.components.PrincipalAttendanceAggregateCard
import com.example.ui.components.PrincipalLeaveCard
import com.example.ui.components.PrincipalNoticeComposerCard
import com.example.ui.components.PrincipalNoticeHistoryCard
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.MenuJadwalStart
import com.example.ui.theme.MenuJurnalStart
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuSiswaStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary
import com.example.util.ParentWhatsAppHelper
import com.example.util.SchoolClassroomStatus
import com.example.util.SchoolMonitoringCalculator
import com.example.util.SchoolNpsnRepository
import com.example.util.SchoolPdfReportExporter
import com.example.util.SchoolScheduleRow
import kotlinx.coroutines.launch

private enum class PrincipalTab(val label: String) {
    RINGKASAN("Ringkasan"),
    JADWAL("Jadwal Kelas"),
    KELAS_KOSONG("Kelas Kosong"),
    IZIN_INVAL("Izin & Inval"),
    PENGUMUMAN("Pengumuman"),
    GURU("Data Guru")
}

@Composable
fun PrincipalDashboardScreen(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    onBack: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onNotify: (String) -> Unit,
    showBackButton: Boolean = true,
    headerTitle: String = "Monitoring Sekolah",
    headerSubtitle: String = "Total guru, siswa, jadwal mengajar & kelas kosong",
    quickActionsMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val cleanNpsn = remember(teacherProfile.npsn) { NpsnHelper.normalize(teacherProfile.npsn) }
    val hasValidNpsn = NpsnHelper.isValid(cleanNpsn)
    val todayIso = remember { TeacherSuiteViewModel.todayIso() }

    var members by remember { mutableStateOf<List<PrincipalTeacherSummary>>(emptyList()) }
    var leaves by remember { mutableStateOf<List<SchoolTeacherLeave>>(emptyList()) }
    var notices by remember { mutableStateOf<List<SchoolInternalNotice>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isSavingInval by remember { mutableStateOf(false) }
    var isPublishingNotice by remember { mutableStateOf(false) }
    var assignTargetLeave by remember { mutableStateOf<SchoolTeacherLeave?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(PrincipalTab.RINGKASAN) }
    var selectedDayOrder by remember { mutableIntStateOf(SchoolMonitoringCalculator.defaultTodayDayOrder()) }
    var appeared by remember { mutableStateOf(false) }

    fun refreshSchoolData() {
        if (!hasValidNpsn) {
            members = emptyList()
            leaves = emptyList()
            notices = emptyList()
            errorMessage = null
            return
        }
        scope.launch {
            isLoading = true
            errorMessage = null
            val res = SchoolNpsnRepository.loadTeachersForSchoolNpsn(context, cleanNpsn)
            res.onSuccess { data ->
                members = data.teachers
            }.onFailure { err ->
                errorMessage = err.message ?: "Gagal memuat data operasional sekolah."
            }
            SchoolNpsnRepository.loadSchoolLeaves(cleanNpsn).onSuccess { leaves = it }
            SchoolNpsnRepository.loadSchoolNotices(cleanNpsn).onSuccess { notices = it }
            isLoading = false
        }
    }

    LaunchedEffect(cleanNpsn) {
        appeared = true
        refreshSchoolData()
    }

    val snapshot = remember(members, selectedDayOrder, todayIso) {
        SchoolMonitoringCalculator.compute(
            members = members,
            selectedDayOrder = selectedDayOrder,
            todayIso = todayIso
        )
    }

    val leavesToday = remember(leaves, todayIso) {
        leaves.filter { it.dateIso == todayIso }
    }

    val teacherMembers = remember(members) {
        members.filter(SchoolMonitoringCalculator::isTeacherRole)
    }

    val teacherById = remember(teacherMembers) {
        teacherMembers.associateBy { it.userId }
    }

    val ongoingNeedCheck = remember(snapshot, teacherMembers, leavesToday, todayIso) {
        SchoolMonitoringCalculator.findOngoingClassesNeedingCheck(
            snapshot = snapshot,
            teachers = teacherMembers,
            leavesToday = leavesToday,
            todayIso = todayIso
        )
    }

    val filteredTeachers = remember(teacherMembers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) teacherMembers
        else teacherMembers.filter { t ->
            t.fullName.lowercase().contains(q) ||
                t.nip.lowercase().contains(q) ||
                t.subjectsSummary.lowercase().contains(q) ||
                t.classrooms.any { it.name.lowercase().contains(q) }
        }
    }

    val groupedSchedules = remember(snapshot.schedulesOnDay, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val list = if (q.isEmpty()) snapshot.schedulesOnDay else {
            snapshot.schedulesOnDay.filter { row ->
                row.classroomName.lowercase().contains(q) ||
                    row.teacherName.lowercase().contains(q) ||
                    row.subject.lowercase().contains(q)
            }
        }
        list.groupBy { it.classroomName }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }

    val selectedDayLabel = remember(selectedDayOrder) { DayOfWeekId.fromOrder(selectedDayOrder).label }

    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(360),
        label = "principalHeroAlpha"
    )
    val enterOffsetPx = with(LocalDensity.current) { 14.dp.toPx() }
    val enterY by animateFloatAsState(
        targetValue = if (appeared) 0f else enterOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "principalHeroSlide"
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        modifier = Modifier.testTag("principal_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasValidNpsn) {
                    SoftIconCircleButton(
                        icon = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Ekspor laporan PDF sekolah",
                        onClick = {
                            SchoolPdfReportExporter.exportAndShare(
                                context = context,
                                schoolName = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName },
                                npsn = cleanNpsn,
                                principalName = currentUser.fullName,
                                snapshot = snapshot,
                                leavesToday = leavesToday
                            ).onFailure { err ->
                                onNotify(err.message ?: "Gagal membuat laporan PDF.")
                            }
                        },
                        modifier = Modifier.testTag("principal_export_pdf_button")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    SoftIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang data sekolah",
                        onClick = { refreshSchoolData() },
                        modifier = Modifier.testTag("principal_refresh_button")
                    )
                }
                if (quickActionsMenu != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    quickActionsMenu()
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = enterAlpha
                        translationY = enterY
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(GradHeroStart, GradHeroEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName.ifBlank { "Satuan Pendidikan" } },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hasValidNpsn) "NPSN: $cleanNpsn • Ruang Sekolah Terisolasi"
                                else "NPSN Sekolah belum diatur (wajib 8 digit)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Hanya menampilkan rekap operasional guru & kelas NPSN sama. Data pribadi siswa tidak ditampilkan.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        }
                    }
                }
            }
        }

        // Empty NPSN Gate
        if (!hasValidNpsn) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusWarningFg, modifier = Modifier.size(38.dp))
                        Text(
                            text = "Lengkapi NPSN Sekolah (8 Digit)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Isi kode NPSN resmi sekolah Anda di menu Profil → Identitas Guru & Sekolah agar total guru, total siswa, jadwal mengajar, dan kelas kosong tampil otomatis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenProfileSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("principal_fill_npsn_button")
                        ) {
                            Text("Isi NPSN di Profil", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Primary 4 KPI Cards (2x2 grid for readability on phone screens)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrincipalKpiCard(
                            label = "Total Guru",
                            value = "${snapshot.totalTeachers}",
                            icon = Icons.Rounded.Groups,
                            accent = MenuKelasStart,
                            modifier = Modifier.weight(1f)
                        )
                        PrincipalKpiCard(
                            label = "Total Siswa",
                            value = "${snapshot.totalStudents}",
                            icon = Icons.Rounded.School,
                            accent = MenuSiswaStart,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrincipalKpiCard(
                            label = "Jadwal $selectedDayLabel",
                            value = "${snapshot.schedulesOnDay.size}",
                            icon = Icons.Rounded.Schedule,
                            accent = MenuJadwalStart,
                            modifier = Modifier.weight(1f)
                        )
                        PrincipalKpiCard(
                            label = "Kelas Kosong",
                            value = "${snapshot.emptyClassroomsOnDay.size}",
                            icon = Icons.Rounded.EventBusy,
                            accent = if (snapshot.emptyClassroomsOnDay.isNotEmpty()) StatusErrorFg else StatusSuccessFg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Secondary Operational Pills (Lainnya)
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrincipalStatPill(Icons.Rounded.Class, "${snapshot.totalClassrooms} Kelas Terdata")
                        PrincipalStatPill(Icons.Rounded.EditNote, "${snapshot.todayJournalsCount} Jurnal Hari Ini")
                        PrincipalStatPill(Icons.Rounded.CheckCircle, "${snapshot.todayAttendanceCount} Presensi Hari Ini")
                        PrincipalStatPill(Icons.Rounded.Description, "${snapshot.totalDocuments} Arsip Perangkat")
                        PrincipalStatPill(Icons.Rounded.Language, "${snapshot.publishedPortfolios} Portofolio Aktif")
                    }
                }
            }

            // Daily School-wide Aggregate Attendance Card (Strictly Non-PII)
            item {
                PrincipalAttendanceAggregateCard(counts = snapshot.todayAttendanceTotals)
            }

            // View Mode Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrincipalTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = {
                                val badge = when (tab) {
                                    PrincipalTab.KELAS_KOSONG -> if (snapshot.emptyClassroomsOnDay.isNotEmpty()) " (${snapshot.emptyClassroomsOnDay.size})" else ""
                                    PrincipalTab.JADWAL -> if (snapshot.schedulesOnDay.isNotEmpty()) " (${snapshot.schedulesOnDay.size})" else ""
                                    PrincipalTab.IZIN_INVAL -> if (leavesToday.isNotEmpty()) " (${leavesToday.size})" else ""
                                    PrincipalTab.PENGUMUMAN -> if (notices.isNotEmpty()) " (${notices.size})" else ""
                                    PrincipalTab.GURU -> " (${snapshot.totalTeachers})"
                                    PrincipalTab.RINGKASAN -> ""
                                }
                                Text("${tab.label}$badge", fontWeight = FontWeight.Bold)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("principal_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Day Selector (shown for Ringkasan, Jadwal, Kelas Kosong)
            if (activeTab == PrincipalTab.RINGKASAN || activeTab == PrincipalTab.JADWAL || activeTab == PrincipalTab.KELAS_KOSONG) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DayOfWeekId.entries.forEach { day ->
                            FilterChip(
                                selected = selectedDayOrder == day.order,
                                onClick = { selectedDayOrder = day.order },
                                label = { Text(day.label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("principal_day_${day.order}")
                            )
                        }
                    }
                }
            }

            // Search Input (for Jadwal & Guru)
            if (activeTab == PrincipalTab.JADWAL || activeTab == PrincipalTab.GURU) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                if (activeTab == PrincipalTab.JADWAL) "Cari kelas, mapel, atau nama guru..."
                                else "Cari nama guru, NIP, mapel, atau kelas..."
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("principal_search_input")
                    )
                }
            }

            when {
                isLoading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    "Memuat data operasional NPSN $cleanNpsn...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                errorMessage != null -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(errorMessage ?: "Gagal memuat data.", color = StatusErrorFg, fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = { refreshSchoolData() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Coba Lagi")
                                }
                            }
                        }
                    }
                }

                teacherMembers.isEmpty() -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Belum ada guru terdaftar di NPSN $cleanNpsn",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Minta Bapak/Ibu Guru mengisi NPSN $cleanNpsn di menu Profil → Identitas lalu menyinkronkan data kelas, siswa & jadwal mengajar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                activeTab == PrincipalTab.RINGKASAN -> {
                    // Live Ongoing Unlogged Classes Alert
                    if (ongoingNeedCheck.isNotEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusErrorFg, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "Kelas Berlangsung / Perlu Cek (${ongoingNeedCheck.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = StatusErrorFg
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Jadwal sedang berlangsung saat ini, namun guru belum mengisi jurnal/presensi hari ini atau sedang izin:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ongoingNeedCheck.forEach { row ->
                                    val onLeave = leavesToday.any { it.userId == row.teacherUserId }
                                    Surface(
                                        color = StatusErrorBg.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${row.startTime}–${row.endTime} • Kls ${row.classroomName} — ${row.teacherName} (${row.subject})${if (onLeave) " [IZIN]" else ""}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = StatusErrorFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Empty Classes Alert Preview
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kelas Kosong ($selectedDayLabel)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = if (snapshot.emptyClassroomsOnDay.isEmpty()) StatusSuccessBg else StatusErrorBg,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (snapshot.emptyClassroomsOnDay.isEmpty()) "Semua Terjadwal"
                                        else "${snapshot.emptyClassroomsOnDay.size} Kosong",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (snapshot.emptyClassroomsOnDay.isEmpty()) StatusSuccessFg else StatusErrorFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (snapshot.classroomsStatus.isEmpty()) {
                                Text(
                                    text = "Belum ada kelas yang disinkronkan oleh guru di NPSN ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (snapshot.emptyClassroomsOnDay.isEmpty()) {
                                Text(
                                    text = "Seluruh ${snapshot.classroomsStatus.size} kelas sudah memiliki jadwal mengajar pada hari $selectedDayLabel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusSuccessFg,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    snapshot.emptyClassroomsOnDay.forEach { cls ->
                                        Surface(
                                            color = StatusWarningBg,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "${cls.name} (${cls.studentsCount} siswa)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = StatusWarningFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Today's Schedule Snapshot
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jadwal Mengajar $selectedDayLabel (${snapshot.schedulesOnDay.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (snapshot.schedulesOnDay.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50),
                                    onClick = { activeTab = PrincipalTab.JADWAL },
                                    modifier = Modifier.minimumInteractiveSizeCompat()
                                ) {
                                    Text(
                                        text = "Lihat Semua",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (snapshot.schedulesOnDay.isEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                                Text(
                                    text = "Belum ada jadwal mengajar terdata untuk hari $selectedDayLabel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(snapshot.schedulesOnDay.take(8), key = { "${it.teacherUserId}_${it.classroomName}_${it.startTime}_${it.subject}" }) { row ->
                            PrincipalScheduleRowCard(row)
                        }
                    }

                    // Teachers Missing Daily Journal (if scheduled today)
                    if (snapshot.teachersWithoutJournalToday.isNotEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Text(
                                    text = "Belum Input Jurnal Hari Ini (${snapshot.teachersWithoutJournalToday.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = StatusWarningFg
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                snapshot.teachersWithoutJournalToday.take(10).forEach { t ->
                                    Text(
                                        text = "• ${t.fullName}${if (t.subjectsSummary.isNotBlank()) " (${t.subjectsSummary})" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                activeTab == PrincipalTab.JADWAL -> {
                    if (groupedSchedules.isEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                                Text(
                                    text = if (searchQuery.isBlank()) "Belum ada jadwal guru di hari $selectedDayLabel."
                                    else "Tidak ada jadwal yang cocok dengan \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        groupedSchedules.forEach { (className, rows) ->
                            item(key = "hdr_$className") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Class, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Kelas $className",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "${rows.size} Sesi",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            items(rows, key = { "sch_${className}_${it.teacherUserId}_${it.startTime}_${it.subject}" }) { row ->
                                PrincipalScheduleRowCard(row)
                            }
                        }
                    }
                }

                activeTab == PrincipalTab.KELAS_KOSONG -> {
                    if (snapshot.classroomsStatus.isEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                                Text(
                                    text = "Belum ada data kelas yang disinkronkan oleh guru di NPSN $cleanNpsn.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(snapshot.classroomsStatus, key = { "cls_${it.name}" }) { cls ->
                            PrincipalClassroomStatusCard(cls = cls, dayLabel = selectedDayLabel)
                        }
                    }
                }

                activeTab == PrincipalTab.IZIN_INVAL -> {
                    if (leaves.isEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                                Text(
                                    text = "Belum ada laporan izin atau sakit dari guru di NPSN $cleanNpsn.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(leaves, key = { "lv_${it.id}" }) { lv ->
                            val subTeacher = teacherById[lv.substituteUserId]
                            PrincipalLeaveCard(
                                leave = lv,
                                substituteTeacher = subTeacher,
                                onAssignSubstitute = { assignTargetLeave = lv },
                                onAcknowledge = {
                                    scope.launch {
                                        SchoolNpsnRepository.updateTeacherLeaveSubstitute(
                                            principal = currentUser,
                                            leave = lv,
                                            substituteUserId = lv.substituteUserId,
                                            substituteName = lv.substituteName,
                                            status = TeacherLeaveStatus.DIKETAHUI
                                        ).onSuccess { updated ->
                                            leaves = leaves.map { if (it.id == updated.id) updated else it }
                                            onNotify("Laporan izin ditandai sudah diketahui.")
                                        }.onFailure { err ->
                                            onNotify(err.message ?: "Gagal memperbarui status izin.")
                                        }
                                    }
                                },
                                onWhatsAppSubstitute = {
                                    val phone = subTeacher?.whatsappNumber.orEmpty()
                                    val schLines = if (lv.affectedSchedules.isNotEmpty()) {
                                        lv.affectedSchedules.joinToString("\n") {
                                            "• ${it.startTime}–${it.endTime} Kelas ${it.classroomName} (${it.subject})"
                                        }
                                    } else {
                                        "• Kelas: ${lv.affectedClasses.joinToString(", ").ifBlank { "-" }}"
                                    }
                                    val msg = buildString {
                                        appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu *${lv.substituteName}*.")
                                        appendLine()
                                        appendLine("Mohon kesediaan Bapak/Ibu sebagai *Guru Pengganti (Inval)* pada tanggal *${lv.dateIso}* menggantikan *${lv.fullName}* (${lv.type.label}).")
                                        appendLine(schLines)
                                        if (lv.note.isNotBlank()) {
                                            appendLine("Catatan/tugas titipan: ${lv.note}")
                                        }
                                        appendLine()
                                        append("Terima kasih atas kerja samanya. — ${currentUser.fullName}, Kepala Sekolah.")
                                    }
                                    ParentWhatsAppHelper.openWhatsApp(context, phone, msg)
                                        .onFailure { onNotify(it.message ?: "Gagal membuka WhatsApp.") }
                                }
                            )
                        }
                    }
                }

                activeTab == PrincipalTab.PENGUMUMAN -> {
                    item {
                        PrincipalNoticeComposerCard(
                            isPublishing = isPublishingNotice,
                            onPublish = { title, msg ->
                                scope.launch {
                                    isPublishingNotice = true
                                    SchoolNpsnRepository.publishSchoolNotice(
                                        principal = currentUser,
                                        npsn = cleanNpsn,
                                        title = title,
                                        message = msg
                                    ).onSuccess { created ->
                                        notices = listOf(created) + notices
                                        onNotify("Pengumuman diterbitkan ke seluruh guru NPSN $cleanNpsn.")
                                    }.onFailure { err ->
                                        onNotify(err.message ?: "Gagal menerbitkan pengumuman.")
                                    }
                                    isPublishingNotice = false
                                }
                            }
                        )
                    }
                    if (notices.isEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                                Text(
                                    text = "Belum ada pengumuman internal yang diterbitkan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(notices, key = { "nt_${it.id}" }) { notice ->
                            PrincipalNoticeHistoryCard(
                                notice = notice,
                                totalTeachers = snapshot.totalTeachers
                            )
                        }
                    }
                }

                activeTab == PrincipalTab.GURU -> {
                    if (filteredTeachers.isEmpty()) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                                Text(
                                    text = "Tidak ada guru yang cocok dengan \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredTeachers, key = { it.userId }) { teacher ->
                            PrincipalTeacherOperationalCard(
                                teacher = teacher,
                                todayIso = todayIso,
                                onOpenPortfolio = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }.onFailure {
                                        onNotify("Gagal membuka tautan portofolio.")
                                    }
                                },
                                onWhatsApp = { phone ->
                                    val msg = "Assalamu'alaikum / Selamat pagi Bapak/Ibu *${teacher.fullName}*."
                                    ParentWhatsAppHelper.openWhatsApp(context, phone, msg)
                                        .onFailure { onNotify(it.message ?: "Gagal membuka WhatsApp.") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    assignTargetLeave?.let { target ->
        val firstSch = target.affectedSchedules.firstOrNull()
        val recommended = remember(target, teacherMembers, leaves) {
            val leavesOnDate = leaves.filter { it.dateIso == target.dateIso }
            if (firstSch != null) {
                SchoolMonitoringCalculator.findAvailableSubstitutes(
                    teachers = teacherMembers,
                    excludeUserId = target.userId,
                    dayOrder = SchoolMonitoringCalculator.defaultTodayDayOrder(),
                    startTime = firstSch.startTime,
                    endTime = firstSch.endTime,
                    leavesOnDate = leavesOnDate
                )
            } else {
                teacherMembers.filter {
                    SchoolMonitoringCalculator.isTeacherRole(it) &&
                        it.userId != target.userId &&
                        leavesOnDate.none { lv -> lv.userId == it.userId }
                }
            }
        }
        AssignSubstituteDialog(
            leave = target,
            recommendedFree = recommended,
            allOtherTeachers = teacherMembers.filter { it.userId != target.userId },
            isSaving = isSavingInval,
            onDismiss = { assignTargetLeave = null },
            onPick = { picked ->
                scope.launch {
                    isSavingInval = true
                    SchoolNpsnRepository.updateTeacherLeaveSubstitute(
                        principal = currentUser,
                        leave = target,
                        substituteUserId = picked.userId,
                        substituteName = picked.fullName,
                        status = TeacherLeaveStatus.DIGANTIKAN
                    ).onSuccess { updated ->
                        leaves = leaves.map { if (it.id == updated.id) updated else it }
                        assignTargetLeave = null
                        onNotify("${picked.fullName} ditugaskan sebagai pengganti (inval).")
                    }.onFailure { err ->
                        onNotify(err.message ?: "Gagal menyimpan guru pengganti.")
                    }
                    isSavingInval = false
                }
            }
        )
    }
}

private fun Modifier.minimumInteractiveSizeCompat(): Modifier = this.heightIn(min = 48.dp)

@Composable
private fun PrincipalKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    SoftCard(modifier = modifier, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrincipalStatPill(icon: ImageVector, text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PrincipalScheduleRowCard(row: SchoolScheduleRow) {
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = row.startTime.ifBlank { "--:--" },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (row.endTime.isNotBlank()) {
                        Text(
                            text = row.endTime,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = row.subject,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${row.teacherName} • Kelas ${row.classroomName}${if (row.room.isNotBlank()) " • ${row.room}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrincipalClassroomStatusCard(
    cls: SchoolClassroomStatus,
    dayLabel: String
) {
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (cls.isEmptyOnDay) StatusErrorBg else StatusSuccessBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (cls.isEmptyOnDay) Icons.Rounded.EventBusy else Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = if (cls.isEmptyOnDay) StatusErrorFg else StatusSuccessFg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Kelas ${cls.name}${if (cls.gradeLevel.isNotBlank()) " (${cls.gradeLevel})" else ""}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${cls.studentsCount} Siswa • ${if (cls.reportedBy.isNotEmpty()) cls.reportedBy.joinToString(", ") else "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = if (cls.isEmptyOnDay) StatusErrorBg else StatusSuccessBg,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (cls.isEmptyOnDay) "Kosong ($dayLabel)" else "${cls.scheduleCountOnDay} Jadwal",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (cls.isEmptyOnDay) StatusErrorFg else StatusSuccessFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PrincipalTeacherOperationalCard(
    teacher: PrincipalTeacherSummary,
    todayIso: String,
    onOpenPortfolio: (String) -> Unit,
    onWhatsApp: (String) -> Unit
) {
    val activeToday = teacher.lastUpdatedDateIso == todayIso && (teacher.todayJournalsCount > 0 || teacher.todayAttendanceCount > 0)
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = teacher.fullName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(teacher.jenjangCode)
                            if (teacher.nip.isNotBlank() && teacher.nip != "-") append(" • NIP. ${teacher.nip}")
                            if (teacher.subjectsSummary.isNotBlank()) append(" • ${teacher.subjectsSummary}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = if (activeToday) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.5.dp, (if (activeToday) StatusSuccessFg else MaterialTheme.colorScheme.outline).copy(alpha = 0.25f))
                ) {
                    Text(
                        text = if (activeToday) "Aktif Hari Ini" else "${teacher.schedules.size} Jadwal",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (activeToday) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrincipalStatPill(Icons.Rounded.Class, "${teacher.classroomsCount} Kelas")
                PrincipalStatPill(Icons.Rounded.Groups, "${teacher.studentsCount} Siswa")
                PrincipalStatPill(Icons.Rounded.Schedule, "${teacher.schedules.size} Sesi/Mgg")
                PrincipalStatPill(Icons.Rounded.EditNote, "${teacher.journalsCount} Jurnal")
                PrincipalStatPill(Icons.Rounded.Description, "${teacher.documentsCount} Arsip")
                PrincipalStatPill(
                    Icons.Rounded.Language,
                    if (teacher.portfolioPublished) "Portofolio Publik" else "Privat"
                )
            }

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (teacher.portfolioUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenPortfolio(teacher.portfolioUrl) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("principal_open_portfolio_${teacher.userId}")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Portofolio Guru", fontWeight = FontWeight.Bold)
                    }
                }
                if (teacher.whatsappNumber.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onWhatsApp(teacher.whatsappNumber) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("principal_wa_teacher_${teacher.userId}")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = StatusSuccessFg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hubungi WA", color = StatusSuccessFg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
