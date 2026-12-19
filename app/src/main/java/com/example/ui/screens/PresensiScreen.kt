package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    MONTH("Bulan Ini"),
    ALL("Semua Waktu")
}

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
    onMarkAllPresent: (String, String, List<Student>) -> Unit,
    onSaveWaGroupLink: (String, String) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var activeTab by remember { mutableStateOf(PresensiTab.INPUT) }
    var dayOffset by remember { mutableIntStateOf(0) }
    var recapPeriod by remember { mutableStateOf(RecapPeriod.MONTH) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var showWaGroupShareDialog by remember { mutableStateOf(false) }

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
    val currentMonthPrefix = remember {
        SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)
    }

    val dayRecordMap = remember(attendanceRecords, activeClassroomId, selectedDateIso) {
        attendanceRecords
            .filter { it.classroomId == activeClassroomId && it.dateIso == selectedDateIso }
            .associateBy { it.studentId }
    }

    val recaps = remember(attendanceRecords, classStudents, activeClassroomId, recapPeriod, currentMonthPrefix) {
        if (activeClassroomId == null) return@remember emptyList()
        val scoped = attendanceRecords.filter {
            it.classroomId == activeClassroomId &&
                (recapPeriod == RecapPeriod.ALL || it.dateIso.startsWith(currentMonthPrefix))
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

                    Spacer(modifier = Modifier.height(12.dp))

                    SoftGlowingPillButton(
                        text = "Tandai Semua Hadir (1-Klik)",
                        icon = Icons.Rounded.DoneAll,
                        gradientStart = MenuPresensiStart,
                        gradientEnd = MenuPresensiEnd,
                        onClick = { onMarkAllPresent(activeClassroomId, selectedDateIso, classStudents) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("presensi_mark_all_present")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showWaGroupShareDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusSuccessFg),
                        border = BorderStroke(1.2.dp, StatusSuccessFg.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("presensi_send_wa_group_daily_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kirim Info Kehadiran ke Grup WA Kelas",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            items(classStudents, key = { it.id }) { student ->
                val currentStatus = dayRecordMap[student.id]?.status
                val statusAccent = when (currentStatus) {
                    AttendanceStatus.HADIR -> MenuPresensiStart
                    AttendanceStatus.SAKIT -> GoldAccent
                    AttendanceStatus.IZIN -> MenuKelasStart
                    AttendanceStatus.ALPA -> MenuNilaiStart
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = student.fullName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "NISN: ${student.nisn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = statusAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = currentStatus?.label ?: "Belum diisi",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AttendanceStatus.entries.forEach { st ->
                            val selected = currentStatus == st
                            val activeColor = when (st) {
                                AttendanceStatus.HADIR -> MenuPresensiStart
                                AttendanceStatus.SAKIT -> GoldAccent
                                AttendanceStatus.IZIN -> MenuKelasStart
                                AttendanceStatus.ALPA -> MenuNilaiStart
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) activeColor
                                        else activeColor.copy(alpha = 0.11f)
                                    )
                                    .border(
                                        BorderStroke(
                                            width = if (selected) 0.dp else 1.dp,
                                            color = activeColor.copy(alpha = 0.28f)
                                        ),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onSetAttendance(activeClassroomId, student.id, selectedDateIso, st)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st.label,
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

            item {
                val totalH = recaps.sumOf { it.hadir }
                val totalS = recaps.sumOf { it.sakit }
                val totalI = recaps.sumOf { it.izin }
                val totalA = recaps.sumOf { it.alpa }
                val grandTotal = totalH + totalS + totalI + totalA
                val overallPercent = if (grandTotal == 0) 0 else ((totalH * 100f) / grandTotal).toInt()

                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SoftRingProgress(
                            progress = if (grandTotal == 0) 0.05f else totalH.toFloat() / grandTotal.toFloat(),
                            centerTitle = "$overallPercent%",
                            centerSubtitle = "Hadir",
                            size = 86.dp,
                            ringColor = StatusSuccessFg,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Ringkasan Kehadiran",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
                            text = "Bagikan Rekap ${recapPeriod.label} ke Grup WA Kelas",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            items(recaps, key = { it.student.id }) { recap ->
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recap.student.fullName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "H: ${recap.hadir}  •  S: ${recap.sakit}  •  I: ${recap.izin}  •  A: ${recap.alpa}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (recap.attendancePercent >= 85) StatusSuccessFg else StatusWarningFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (recap.totalDays == 0) "-" else "${recap.attendancePercent}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (recap.attendancePercent >= 85) StatusSuccessFg else StatusWarningFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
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
        ClassWaGroupShareDialog(
            classroom = activeClassroom,
            subtitle = if (isDaily) selectedDateDisplay else "Periode: ${recapPeriod.label}",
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
                        periodLabel = recapPeriod.label,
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
