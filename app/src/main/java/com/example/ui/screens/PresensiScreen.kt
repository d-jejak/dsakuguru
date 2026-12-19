package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.Student
import com.example.model.StudentAttendanceRecap
import com.example.model.TeacherProfile
import com.example.ui.components.ClassWaGroupShareDialog
import com.example.ui.components.QuickPrintAttendanceDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftRingProgress
import com.example.ui.components.SoftSegmentedControl
import com.example.util.ParentWhatsAppHelper
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuPresensiEnd
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class PresensiTab(val label: String) {
    INPUT("Input Harian"),
    REKAP("Rekap Presensi")
}

private enum class RecapPeriod(val label: String) {
    MONTH("Rekap Bulanan"),
    ALL("Semua Waktu")
}

private val MONTH_NAMES_ID = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

@Composable
fun PresensiScreen(
    classrooms: List<Classroom>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    teacherProfile: TeacherProfile,
    selectedClassroomId: String?,
    onSelectClassroom: (String?) -> Unit,
    onBack: () -> Unit,
    onOpenStudents: () -> Unit,
    onSetAttendance: (String, String, String, AttendanceStatus) -> Unit,
    onClearAttendance: (String, String, String) -> Unit = { _, _, _ -> },
    onClearDayAttendance: (String, String) -> Unit = { _, _ -> },
    onMarkAllPresent: (String, String, List<Student>) -> Unit,
    onSaveWaGroupLink: (String, String) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val nowCal = remember { Calendar.getInstance() }
    var activeTab by remember { mutableStateOf(PresensiTab.INPUT) }
    var dayOffset by remember { mutableIntStateOf(0) }
    var recapPeriod by remember { mutableStateOf(RecapPeriod.MONTH) }
    var recapMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH) + 1) } // 1..12
    var recapYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var showMonthDropdown by remember { mutableStateOf(false) }
    var showYearDropdown by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var showWaGroupShareDialog by remember { mutableStateOf(false) }
    var showClearDayDialog by remember { mutableStateOf(false) }

    val activeClassroomId = selectedClassroomId ?: classrooms.firstOrNull()?.id
    val activeClassroom = remember(classrooms, activeClassroomId) {
        classrooms.firstOrNull { it.id == activeClassroomId }
    }
    val classStudents = remember(students, activeClassroomId) {
        if (activeClassroomId == null) emptyList()
        else students.filter { it.classroomId == activeClassroomId }
    }

    val selectedDateIso = remember(dayOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    val selectedDateDisplay = remember(dayOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        SimpleDateFormat("EEEE, dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(cal.time)
    }
    val selectedMonthPrefix = remember(recapYear, recapMonth) {
        String.format(Locale.US, "%04d-%02d", recapYear, recapMonth)
    }
    val selectedMonthLabel = remember(recapYear, recapMonth) {
        "${MONTH_NAMES_ID.getOrElse(recapMonth - 1) { "Bulan $recapMonth" }} $recapYear"
    }
    val daysInSelectedMonth = remember(recapYear, recapMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, recapYear)
            set(Calendar.MONTH, recapMonth - 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val availableYears = remember(attendanceRecords) {
        val curr = Calendar.getInstance().get(Calendar.YEAR)
        val fromRecords = attendanceRecords.mapNotNull { it.dateIso.take(4).toIntOrNull() }
        ((curr - 2)..(curr + 1)).toSet().plus(fromRecords).sortedDescending()
    }

    val dayRecordMap = remember(attendanceRecords, activeClassroomId, selectedDateIso) {
        attendanceRecords
            .filter { it.classroomId == activeClassroomId && it.dateIso == selectedDateIso }
            .associateBy { it.studentId }
    }

    val monthlyMatrixMap = remember(attendanceRecords, activeClassroomId, selectedMonthPrefix) {
        if (activeClassroomId == null) return@remember emptyMap<String, Map<Int, AttendanceStatus>>()
        val result = mutableMapOf<String, MutableMap<Int, AttendanceStatus>>()
        attendanceRecords.forEach { rec ->
            if (rec.classroomId == activeClassroomId && rec.dateIso.startsWith(selectedMonthPrefix)) {
                val dayNum = rec.dateIso.substringAfterLast("-").toIntOrNull()
                if (dayNum != null && dayNum in 1..31) {
                    result.getOrPut(rec.studentId) { mutableMapOf() }[dayNum] = rec.status
                }
            }
        }
        result
    }

    val recaps = remember(attendanceRecords, classStudents, activeClassroomId, recapPeriod, selectedMonthPrefix) {
        if (activeClassroomId == null) return@remember emptyList()
        val scoped = attendanceRecords.filter {
            it.classroomId == activeClassroomId &&
                (recapPeriod == RecapPeriod.ALL || it.dateIso.startsWith(selectedMonthPrefix))
        }
        val grouped = scoped.groupBy { it.studentId }
        classStudents.map { student ->
            val list = grouped[student.id].orEmpty()
            StudentAttendanceRecap(
                student = student,
                hadir = list.count { it.status == AttendanceStatus.HADIR },
                sakit = list.count { it.status == AttendanceStatus.SAKIT },
                izin = list.count { it.status == AttendanceStatus.IZIN },
                alpa = list.count { it.status == AttendanceStatus.ALPA }
            )
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        tint = MenuPresensiStart,
                        modifier = Modifier.testTag("presensi_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Presensi Harian",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Input kehadiran harian & rekap otomatis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuPresensiStart,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (activeClassroom != null && classStudents.isNotEmpty()) {
                        SoftIconCircleButton(
                            icon = Icons.Rounded.Forum,
                            contentDescription = "Kirim Rekap Kehadiran ke Grup WA Kelas",
                            onClick = { showWaGroupShareDialog = true },
                            tint = StatusSuccessFg,
                            modifier = Modifier.testTag("presensi_header_wa_group_button")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (classrooms.isNotEmpty()) {
                        SoftIconCircleButton(
                            icon = Icons.Rounded.Print,
                            contentDescription = "Cetak Laporan Presensi PDF",
                            onClick = { showPrintDialog = true },
                            tint = MenuPresensiStart,
                            modifier = Modifier.testTag("presensi_print_report_button")
                        )
                    }
                }
            }

        item {
            SoftSegmentedControl(
                items = PresensiTab.entries,
                selectedItem = activeTab,
                labelProvider = { it.label },
                onSelect = { activeTab = it }
            )
        }

        if (classrooms.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classrooms, key = { it.id }) { room ->
                        FilterChip(
                            selected = activeClassroomId == room.id,
                            onClick = { onSelectClassroom(room.id) },
                            label = { Text("Kelas ${room.name}") }
                        )
                    }
                }
            }
        }

        if (activeClassroomId == null || classStudents.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(MenuPresensiStart, MenuPresensiEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FactCheck,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Belum Ada Siswa di Kelas Ini", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tambahkan data kelas dan siswa terlebih dahulu untuk mengisi presensi harian.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SoftGlowingPillButton(
                            text = "Kelola Data Siswa",
                            icon = Icons.Rounded.Add,
                            gradientStart = MenuPresensiStart,
                            gradientEnd = MenuPresensiEnd,
                            onClick = onOpenStudents,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else if (activeTab == PresensiTab.INPUT) {
            // Date navigator + Mark All Present
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { dayOffset -= 1 }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Hari sebelumnya")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = selectedDateDisplay,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = selectedDateIso,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { dayOffset += 1 }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Hari berikutnya")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val hadirCount = dayRecordMap.values.count { it.status == AttendanceStatus.HADIR }
                    val sakitCount = dayRecordMap.values.count { it.status == AttendanceStatus.SAKIT }
                    val izinCount = dayRecordMap.values.count { it.status == AttendanceStatus.IZIN }
                    val alpaCount = dayRecordMap.values.count { it.status == AttendanceStatus.ALPA }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniBadgeCount("Hadir", hadirCount, StatusSuccessFg)
                        MiniBadgeCount("Sakit", sakitCount, GoldAccent)
                        MiniBadgeCount("Izin", izinCount, MaterialTheme.colorScheme.primary)
                        MiniBadgeCount("Alpa", alpaCount, StatusErrorFg)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftGlowingPillButton(
                            text = "Semua Hadir",
                            icon = Icons.Rounded.DoneAll,
                            gradientStart = MenuPresensiStart,
                            gradientEnd = MenuPresensiEnd,
                            onClick = { onMarkAllPresent(activeClassroomId, selectedDateIso, classStudents) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("presensi_mark_all_present")
                        )

                        OutlinedButton(
                            onClick = { showWaGroupShareDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusSuccessFg),
                            border = BorderStroke(1.2.dp, StatusSuccessFg.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("presensi_send_wa_group_daily_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = "Kirim ke Grup WA Kelas",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Grup WA",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }

                    if (dayRecordMap.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showClearDayDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusErrorFg),
                            border = BorderStroke(1.dp, StatusErrorFg.copy(alpha = 0.4f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("presensi_clear_all_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Batalkan semua presensi hari ini",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Batalkan Semua Presensi Hari Ini (${dayRecordMap.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Tip: Ketuk lagi tombol H / S / I / A yang aktif untuk membatalkan pilihan siswa.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("presensi_slim_list")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        classStudents.forEachIndexed { index, student ->
                            val currentStatus = dayRecordMap[student.id]?.status
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 4.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}. ${student.fullName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = student.nisn.ifBlank { "Tanpa NISN" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AttendanceStatus.entries.forEach { st ->
                                        val selected = currentStatus == st
                                        val activeColor = when (st) {
                                            AttendanceStatus.HADIR -> MenuPresensiStart
                                            AttendanceStatus.SAKIT -> GoldAccent
                                            AttendanceStatus.IZIN -> MenuKelasStart
                                            AttendanceStatus.ALPA -> MenuNilaiStart
                                        }
                                        val shortCode = when (st) {
                                            AttendanceStatus.HADIR -> "H"
                                            AttendanceStatus.SAKIT -> "S"
                                            AttendanceStatus.IZIN -> "I"
                                            AttendanceStatus.ALPA -> "A"
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    if (selected) {
                                                        onClearAttendance(activeClassroomId, student.id, selectedDateIso)
                                                    } else {
                                                        onSetAttendance(activeClassroomId, student.id, selectedDateIso, st)
                                                    }
                                                }
                                                .testTag("att_${student.id}_$shortCode"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (selected) activeColor
                                                        else activeColor.copy(alpha = 0.11f)
                                                    )
                                                    .border(
                                                        BorderStroke(
                                                            width = if (selected) 0.dp else 1.dp,
                                                            color = activeColor.copy(alpha = 0.28f)
                                                        ),
                                                        RoundedCornerShape(10.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = shortCode,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (selected) Color.White else activeColor,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (index < classStudents.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // REKAP TAB
            item {
                SoftSegmentedControl(
                    items = RecapPeriod.entries,
                    selectedItem = recapPeriod,
                    labelProvider = { it.label },
                    onSelect = { recapPeriod = it }
                )
            }

            if (recapPeriod == RecapPeriod.MONTH) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (recapMonth == 1) {
                                        recapMonth = 12
                                        recapYear -= 1
                                    } else {
                                        recapMonth -= 1
                                    }
                                },
                                modifier = Modifier.testTag("presensi_prev_month_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
                            }

                            Box(modifier = Modifier.weight(1.3f)) {
                                OutlinedButton(
                                    onClick = { showMonthDropdown = true },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("presensi_month_filter_button")
                                ) {
                                    Text(
                                        text = MONTH_NAMES_ID.getOrElse(recapMonth - 1) { "Bulan $recapMonth" },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Pilih Bulan", modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(
                                    expanded = showMonthDropdown,
                                    onDismissRequest = { showMonthDropdown = false }
                                ) {
                                    MONTH_NAMES_ID.forEachIndexed { idx, name ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = name,
                                                    fontWeight = if (recapMonth == idx + 1) FontWeight.ExtraBold else FontWeight.Normal,
                                                    color = if (recapMonth == idx + 1) MenuPresensiStart else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                recapMonth = idx + 1
                                                showMonthDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(0.95f)) {
                                OutlinedButton(
                                    onClick = { showYearDropdown = true },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("presensi_year_filter_button")
                                ) {
                                    Text(
                                        text = recapYear.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Pilih Tahun", modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(
                                    expanded = showYearDropdown,
                                    onDismissRequest = { showYearDropdown = false }
                                ) {
                                    availableYears.forEach { yr ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = yr.toString(),
                                                    fontWeight = if (recapYear == yr) FontWeight.ExtraBold else FontWeight.Normal,
                                                    color = if (recapYear == yr) MenuPresensiStart else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                recapYear = yr
                                                showYearDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (recapMonth == 12) {
                                        recapMonth = 1
                                        recapYear += 1
                                    } else {
                                        recapMonth += 1
                                    }
                                },
                                modifier = Modifier.testTag("presensi_next_month_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
                            }
                        }
                    }
                }
            }

            item {
                val totalH = recaps.sumOf { it.hadir }
                val totalS = recaps.sumOf { it.sakit }
                val totalI = recaps.sumOf { it.izin }
                val totalA = recaps.sumOf { it.alpa }
                val grandTotal = totalH + totalS + totalI + totalA
                val overallPercent = if (grandTotal == 0) 0 else ((totalH * 100f) / grandTotal).toInt()
                val activePeriodLabel = if (recapPeriod == RecapPeriod.MONTH) selectedMonthLabel else "Semua Waktu"

                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SoftRingProgress(
                            progress = if (grandTotal == 0) 0.05f else totalH.toFloat() / grandTotal.toFloat(),
                            centerTitle = "$overallPercent%",
                            centerSubtitle = "Hadir",
                            size = 82.dp,
                            ringColor = StatusSuccessFg,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Ringkasan • $activePeriodLabel",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                MiniBadgeCount("H", totalH, StatusSuccessFg)
                                MiniBadgeCount("S", totalS, GoldAccent)
                                MiniBadgeCount("I", totalI, MaterialTheme.colorScheme.primary)
                                MiniBadgeCount("A", totalA, StatusErrorFg)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showWaGroupShareDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusSuccessFg),
                        border = BorderStroke(1.2.dp, StatusSuccessFg.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("presensi_send_wa_group_recap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bagikan Rekap $activePeriodLabel ke Grup WA",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Complete Monthly Attendance Matrix Table (Dates 1..31 + Totals)
            if (recapPeriod == RecapPeriod.MONTH) {
                item {
                    MonthlyAttendanceMatrixTableCard(
                        monthLabel = selectedMonthLabel,
                        daysInMonth = daysInSelectedMonth,
                        recaps = recaps,
                        monthlyMatrixMap = monthlyMatrixMap
                    )
                }
            }

            if (recaps.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("presensi_rekap_slim_list")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            recaps.forEachIndexed { index, recap ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "${index + 1}. ${recap.student.fullName}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "H: ${recap.hadir} • S: ${recap.sakit} • I: ${recap.izin} • A: ${recap.alpa}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        color = when {
                                            recap.totalDays == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                            recap.attendancePercent >= 85 -> StatusSuccessBg
                                            recap.attendancePercent >= 70 -> StatusWarningBg
                                            else -> StatusErrorBg
                                        },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = when {
                                                    recap.totalDays == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    recap.attendancePercent >= 85 -> StatusSuccessFg
                                                    recap.attendancePercent >= 70 -> StatusWarningFg
                                                    else -> StatusErrorFg
                                                },
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (recap.totalDays == 0) "-" else "${recap.attendancePercent}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = when {
                                                    recap.totalDays == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    recap.attendancePercent >= 85 -> StatusSuccessFg
                                                    recap.attendancePercent >= 70 -> StatusWarningFg
                                                    else -> StatusErrorFg
                                                }
                                            )
                                        }
                                    }
                                }
                                if (index < recaps.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showClearDayDialog && activeClassroomId != null) {
        AlertDialog(
            onDismissRequest = { showClearDayDialog = false },
            title = { Text("Batalkan Semua Presensi?") },
            text = {
                Text(
                    "Semua pilihan kehadiran (${dayRecordMap.size} siswa) di Kelas ${activeClassroom?.name ?: "-"} pada $selectedDateDisplay akan dikosongkan. Lanjutkan?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearDayAttendance(activeClassroomId, selectedDateIso)
                        showClearDayDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusErrorFg)
                ) {
                    Text("Ya, Batalkan Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDayDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (showPrintDialog) {
        QuickPrintAttendanceDialog(
            classrooms = classrooms,
            students = students,
            attendanceRecords = attendanceRecords,
            teacherProfile = teacherProfile,
            initialClassroomId = activeClassroomId,
            onDismiss = { showPrintDialog = false },
            onNotify = onNotify
        )
    }

    if (showWaGroupShareDialog && activeClassroom != null && classStudents.isNotEmpty()) {
        val isDaily = activeTab == PresensiTab.INPUT
        val activePeriodLabel = if (recapPeriod == RecapPeriod.MONTH) selectedMonthLabel else "Semua Waktu"
        ClassWaGroupShareDialog(
            classroom = activeClassroom,
            subtitle = if (isDaily) selectedDateDisplay else "Periode: $activePeriodLabel",
            includeNamesLabel = if (isDaily) {
                "Sertakan nama siswa Sakit / Izin / Alpa"
            } else {
                "Sertakan siswa yang perlu perhatian kehadiran"
            },
            buildMessage = { includeNames ->
                if (isDaily) {
                    ParentWhatsAppHelper.buildDailyClassAttendanceMessage(
                        classroom = activeClassroom,
                        dateDisplay = selectedDateDisplay,
                        students = classStudents,
                        dayRecordMap = dayRecordMap,
                        teacherProfile = teacherProfile,
                        includeAbsentNames = includeNames
                    )
                } else {
                    ParentWhatsAppHelper.buildPeriodRecapClassAttendanceMessage(
                        classroom = activeClassroom,
                        periodLabel = activePeriodLabel,
                        recaps = recaps,
                        teacherProfile = teacherProfile,
                        includeAttentionNames = includeNames
                    )
                }
            },
            onSaveWaGroupLink = onSaveWaGroupLink,
            onNotify = onNotify,
            onDismiss = { showWaGroupShareDialog = false }
        )
    }
}

@Composable
private fun MonthlyAttendanceMatrixTableCard(
    monthLabel: String,
    daysInMonth: Int,
    recaps: List<StudentAttendanceRecap>,
    monthlyMatrixMap: Map<String, Map<Int, AttendanceStatus>>
) {
    val hScroll = rememberScrollState()
    val totalH = recaps.sumOf { it.hadir }
    val totalS = recaps.sumOf { it.sakit }
    val totalI = recaps.sumOf { it.izin }
    val totalA = recaps.sumOf { it.alpa }
    val grandTotal = totalH + totalS + totalI + totalA
    val overallPct = if (grandTotal == 0) 0 else ((totalH * 100f) / grandTotal).toInt()

    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("presensi_monthly_matrix_table"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tabel Rekap Bulanan • $monthLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "Geser tabel ke kanan untuk melihat tanggal 1–$daysInMonth",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Compact legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendChip("H", "Hadir", StatusSuccessFg, StatusSuccessBg)
            LegendChip("S", "Sakit", GoldAccent, StatusWarningBg)
            LegendChip("I", "Izin", MenuKelasStart, MenuKelasStart.copy(alpha = 0.14f))
            LegendChip("A", "Alpa", StatusErrorFg, StatusErrorBg)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .horizontalScroll(hScroll)
        ) {
            Column {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("No", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
                    Text("Nama Siswa", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), modifier = Modifier.width(136.dp).padding(horizontal = 4.dp))
                    for (d in 1..daysInMonth) {
                        Text(
                            text = d.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(26.dp)
                        )
                    }
                    Text("H", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = StatusSuccessFg, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("S", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = GoldAccent, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("I", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = MenuKelasStart, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("A", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = StatusErrorFg, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, modifier = Modifier.width(42.dp))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Student Rows
                recaps.forEachIndexed { idx, recap ->
                    val studentDays = monthlyMatrixMap[recap.student.id].orEmpty()
                    val rowBg = if (idx % 2 == 1) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                    } else {
                        Color.Transparent
                    }
                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(28.dp)
                        )
                        Text(
                            text = recap.student.fullName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(136.dp).padding(horizontal = 4.dp)
                        )
                        for (d in 1..daysInMonth) {
                            val st = studentDays[d]
                            val (code, fg, bg) = when (st) {
                                AttendanceStatus.HADIR -> Triple("H", StatusSuccessFg, StatusSuccessBg)
                                AttendanceStatus.SAKIT -> Triple("S", GoldAccent, StatusWarningBg)
                                AttendanceStatus.IZIN -> Triple("I", MenuKelasStart, MenuKelasStart.copy(alpha = 0.14f))
                                AttendanceStatus.ALPA -> Triple("A", StatusErrorFg, StatusErrorBg)
                                null -> Triple("·", MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f), Color.Transparent)
                            }
                            Box(
                                modifier = Modifier.width(26.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (st != null) FontWeight.ExtraBold else FontWeight.Normal),
                                        color = fg
                                    )
                                }
                            }
                        }
                        Text("${recap.hadir}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StatusSuccessFg, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                        Text("${recap.sakit}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GoldAccent, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                        Text("${recap.izin}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MenuKelasStart, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                        Text("${recap.alpa}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StatusErrorFg, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                        Text(
                            text = if (recap.totalDays == 0) "-" else "${recap.attendancePercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = when {
                                recap.totalDays == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                recap.attendancePercent >= 85 -> StatusSuccessFg
                                recap.attendancePercent >= 70 -> GoldAccent
                                else -> StatusErrorFg
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(42.dp)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }

                // Class Summary Footer Row
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL KELAS (${recaps.size} siswa)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.width((28 + 136 + daysInMonth * 26).dp).padding(horizontal = 4.dp)
                    )
                    Text("$totalH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = StatusSuccessFg, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("$totalS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = GoldAccent, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("$totalI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = MenuKelasStart, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text("$totalA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = StatusErrorFg, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                    Text(
                        text = if (grandTotal == 0) "-" else "$overallPct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusSuccessFg,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(42.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(code: String, label: String, fg: Color, bg: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(text = code, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = fg)
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniBadgeCount(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
