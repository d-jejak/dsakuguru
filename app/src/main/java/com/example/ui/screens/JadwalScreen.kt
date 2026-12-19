package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AcademicCalendarEvent
import com.example.model.CalendarEventCategory
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.TeacherProfile
import com.example.model.TeachingSchedule
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuJadwalEnd
import com.example.ui.theme.MenuJadwalStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.ExcelReportExporter
import com.example.util.ReportDeliveryMode
import com.example.util.ReportPdfExporter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class JadwalMainTab(val label: String) {
    MINGGUAN("Jadwal Mingguan"),
    KALENDER("Kalender Pendidikan")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JadwalScreen(
    classrooms: List<Classroom>,
    schedules: List<TeachingSchedule>,
    calendarEvents: List<AcademicCalendarEvent> = emptyList(),
    teacherProfile: TeacherProfile = TeacherProfile(),
    onBack: () -> Unit,
    onSaveSchedule: (String?, String, String, DayOfWeekId, String, String, String, String, String) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSaveCalendarEvent: (String?, String, String, String, CalendarEventCategory, Boolean, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteCalendarEvent: (String) -> Unit = {},
    onSeedDefaultHolidays: (Int) -> Unit = {},
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val nowCal = remember { Calendar.getInstance() }
    val todayDay = remember { DayOfWeekId.fromCalendarDayOfWeek(nowCal.get(Calendar.DAY_OF_WEEK)) }
    val todayIso = remember { TeacherSuiteViewModel.todayIso() }

    var activeTab by remember { mutableStateOf(JadwalMainTab.MINGGUAN) }
    var selectedDay by remember { mutableStateOf(todayDay) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showPrintScheduleDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<TeachingSchedule?>(null) }

    // Academic calendar state
    var selectedYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH) + 1) } // 1..12
    var showCalendarDialog by remember { mutableStateOf(false) }
    var editingCalendarEvent by remember { mutableStateOf<AcademicCalendarEvent?>(null) }

    val daySchedules = remember(schedules, selectedDay) {
        schedules.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startTime }
    }

    val todayHolidayEvent = remember(calendarEvents, todayIso) {
        calendarEvents.firstOrNull { it.isHoliday && it.coversDate(todayIso) }
    }

    val monthPrefix = remember(selectedYear, selectedMonth) {
        String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth)
    }

    val monthLabel = remember(selectedYear, selectedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(cal.time)
    }

    val monthStats = remember(calendarEvents, selectedYear, selectedMonth, monthPrefix) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val holidayDates = calendarEvents
            .filter { it.isHoliday }
            .flatMap { it.expandCoveredDates() }
            .filter { it.startsWith(monthPrefix) }
            .toSet()

        var effectiveDays = 0
        for (d in 1..maxDay) {
            cal.set(Calendar.DAY_OF_MONTH, d)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val iso = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth, d)
            // Standard Mon-Sat school week (excluding Sunday and marked holidays)
            if (dow != Calendar.SUNDAY && iso !in holidayDates) {
                effectiveDays++
            }
        }

        val eventsInMonth = calendarEvents.filter { ev ->
            ev.dateIso.startsWith(monthPrefix) ||
                ev.effectiveEndDateIso().startsWith(monthPrefix) ||
                (ev.dateIso < "$monthPrefix-01" && ev.effectiveEndDateIso() >= "$monthPrefix-01")
        }.sortedBy { it.dateIso }

        Triple(effectiveDays, holidayDates.size, eventsInMonth)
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
                        tint = MenuJadwalStart,
                        modifier = Modifier.testTag("jadwal_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeTab == JadwalMainTab.MINGGUAN) "Jadwal Mengajar" else "Kalender Pendidikan",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = if (activeTab == JadwalMainTab.MINGGUAN) {
                                "${schedules.size} sesi terjadwal dalam seminggu"
                            } else {
                                "${calendarEvents.size} agenda & hari libur tersimpan"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuJadwalStart,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeTab == JadwalMainTab.MINGGUAN && schedules.isNotEmpty()) {
                            SoftIconCircleButton(
                                icon = Icons.Rounded.Print,
                                contentDescription = "Cetak & Ekspor Jadwal Mengajar",
                                onClick = { showPrintScheduleDialog = true },
                                tint = MenuJadwalStart,
                                modifier = Modifier.testTag("print_jadwal_button")
                            )
                        }
                        SoftIconCircleButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = if (activeTab == JadwalMainTab.MINGGUAN) "Tambah Jadwal" else "Tambah Agenda Kalender",
                            onClick = {
                                if (activeTab == JadwalMainTab.MINGGUAN) {
                                    editingSchedule = null
                                    showScheduleDialog = true
                                } else {
                                    editingCalendarEvent = null
                                    showCalendarDialog = true
                                }
                            },
                            tint = MenuJadwalStart,
                            modifier = Modifier.testTag("add_jadwal_button")
                        )
                    }
                }
            }

            item {
                SoftSegmentedControl(
                    items = JadwalMainTab.entries,
                    selectedItem = activeTab,
                    labelProvider = { it.label },
                    onSelect = { activeTab = it }
                )
            }

            if (activeTab == JadwalMainTab.MINGGUAN) {
                if (todayHolidayEvent != null) {
                    item {
                        Surface(
                            color = StatusErrorBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, StatusErrorFg.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventBusy,
                                    contentDescription = null,
                                    tint = StatusErrorFg,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Hari Ini Ditandai Libur: ${todayHolidayEvent.title}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = StatusErrorFg
                                    )
                                    Text(
                                        text = "Pengingat notifikasi jadwal mengajar otomatis dijeda hari ini sesuai Kalender Pendidikan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusErrorFg.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Print button is already accessible cleanly from the top header bar

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DayOfWeekId.entries) { day ->
                            val count = schedules.count { it.dayOfWeek == day }
                            FilterChip(
                                selected = selectedDay == day,
                                onClick = { selectedDay = day },
                                label = {
                                    Text(if (count > 0) "${day.label} ($count)" else day.label)
                                }
                            )
                        }
                    }
                }

                if (daySchedules.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Brush.linearGradient(listOf(MenuJadwalStart, MenuJadwalEnd))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Belum ada jadwal hari ${selectedDay.label}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                SoftGlowingPillButton(
                                    text = "Tambah Jadwal ${selectedDay.label}",
                                    icon = Icons.Rounded.Add,
                                    gradientStart = MenuJadwalStart,
                                    gradientEnd = MenuJadwalEnd,
                                    onClick = {
                                        editingSchedule = null
                                        showScheduleDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("jadwal_slim_list")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                daySchedules.forEachIndexed { idx, item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 58.dp)
                                            .clickable {
                                                editingSchedule = item
                                                showScheduleDialog = true
                                            }
                                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                            .testTag("jadwal_row_${item.id}")
                                    ) {
                                        Surface(
                                            color = MenuJadwalStart.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = item.startTime,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MenuJadwalStart
                                                )
                                                Text(
                                                    text = item.endTime,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.subject,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("Kelas ${item.classroomName}")
                                                    if (item.room.isNotBlank()) append(" • ${item.room}")
                                                    if (item.notes.isNotBlank()) append(" • ${item.notes}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingSchedule = item
                                                showScheduleDialog = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Jadwal", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteSchedule(item.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Jadwal", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < daySchedules.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 68.dp, end = 12.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // KALENDER PENDIDIKAN & HARI LIBUR TAB
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        if (selectedMonth == 1) {
                                            selectedMonth = 12
                                            selectedYear -= 1
                                        } else {
                                            selectedMonth -= 1
                                        }
                                    },
                                    modifier = Modifier.testTag("calendar_prev_month_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Bulan Sebelumnya"
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = monthLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        text = "Hari Libur otomatis menjeda pengingat jadwal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (selectedMonth == 12) {
                                            selectedMonth = 1
                                            selectedYear += 1
                                        } else {
                                            selectedMonth += 1
                                        }
                                    },
                                    modifier = Modifier.testTag("calendar_next_month_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Bulan Berikutnya"
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalendarKpiTile(
                                    label = "Hari Efektif",
                                    value = "${monthStats.first}",
                                    bg = StatusSuccessBg,
                                    fg = StatusSuccessFg,
                                    modifier = Modifier.weight(1f)
                                )
                                CalendarKpiTile(
                                    label = "Hari Libur",
                                    value = "${monthStats.second}",
                                    bg = StatusErrorBg,
                                    fg = StatusErrorFg,
                                    modifier = Modifier.weight(1f)
                                )
                                CalendarKpiTile(
                                    label = "Agenda",
                                    value = "${monthStats.third.size}",
                                    bg = StatusWarningBg,
                                    fg = StatusWarningFg,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSeedDefaultHolidays(selectedYear) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("seed_holidays_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Isi Kalender $selectedYear Otomatis")
                                }
                                Button(
                                    onClick = {
                                        editingCalendarEvent = null
                                        showCalendarDialog = true
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("add_calendar_event_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tambah Agenda")
                                }
                            }
                        }
                    }
                }

                val monthEvents = monthStats.third
                if (monthEvents.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum Ada Agenda di $monthLabel",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Ketuk \"Isi Kalender $selectedYear Otomatis\" untuk memuat Hari Libur Nasional & agenda semester, atau tambah agenda sekolah Anda sendiri.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kalender_slim_list")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                monthEvents.forEachIndexed { idx, ev ->
                                    val (badgeBg, badgeFg) = when {
                                        ev.isHoliday -> StatusErrorBg to StatusErrorFg
                                        ev.category == CalendarEventCategory.PTS_STS || ev.category == CalendarEventCategory.PAS_SAS ->
                                            StatusWarningBg to StatusWarningFg
                                        else -> StatusSuccessBg to StatusSuccessFg
                                    }
                                    val dateRangeText = if (ev.endDateIso.isNotBlank() && ev.endDateIso > ev.dateIso) {
                                        "${ev.dateIso} s.d. ${ev.endDateIso}"
                                    } else {
                                        ev.dateIso
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 58.dp)
                                            .clickable {
                                                editingCalendarEvent = ev
                                                showCalendarDialog = true
                                            }
                                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                                                    Text(
                                                        text = ev.category.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = badgeFg,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = dateRangeText,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MenuJadwalStart,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = ev.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onDeleteCalendarEvent(ev.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Agenda", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < monthEvents.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 12.dp),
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

    if (showScheduleDialog) {
        ScheduleFormDialog(
            existing = editingSchedule,
            defaultDay = selectedDay,
            classrooms = classrooms,
            onDismiss = { showScheduleDialog = false },
            onConfirm = { classId, className, day, start, end, subject, room, notes ->
                onSaveSchedule(editingSchedule?.id, classId, className, day, start, end, subject, room, notes)
                showScheduleDialog = false
            }
        )
    }

    if (showPrintScheduleDialog) {
        PrintScheduleDialog(
            scheduleCount = schedules.size,
            onDismiss = { showPrintScheduleDialog = false },
            onPrintPdf = {
                showPrintScheduleDialog = false
                ReportPdfExporter.exportScheduleReportPdf(
                    context = context,
                    schedules = schedules,
                    profile = teacherProfile,
                    deliveryMode = ReportDeliveryMode.PRINT_PREVIEW
                ).onFailure { onNotify("Gagal mencetak jadwal mengajar: ${it.message}") }
            },
            onSharePdf = {
                showPrintScheduleDialog = false
                ReportPdfExporter.exportScheduleReportPdf(
                    context = context,
                    schedules = schedules,
                    profile = teacherProfile,
                    deliveryMode = ReportDeliveryMode.SHARE_PDF
                ).onFailure { onNotify("Gagal membagikan PDF jadwal: ${it.message}") }
            },
            onExportExcel = {
                showPrintScheduleDialog = false
                ExcelReportExporter.exportScheduleExcel(
                    context = context,
                    schedules = schedules,
                    profile = teacherProfile
                ).onFailure { onNotify("Gagal mengekspor Excel jadwal: ${it.message}") }
            }
        )
    }

    if (showCalendarDialog) {
        val defaultDate = String.format(Locale.US, "%04d-%02d-01", selectedYear, selectedMonth)
        CalendarEventFormDialog(
            existing = editingCalendarEvent,
            defaultDateIso = defaultDate,
            onDismiss = { showCalendarDialog = false },
            onConfirm = { start, end, title, category, isHoliday, notes ->
                onSaveCalendarEvent(editingCalendarEvent?.id, start, end, title, category, isHoliday, notes)
                showCalendarDialog = false
            }
        )
    }
}

@Composable
private fun CalendarKpiTile(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
private fun PrintScheduleDialog(
    scheduleCount: Int,
    onDismiss: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onExportExcel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cetak & Ekspor Jadwal Mengajar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mencetak seluruh $scheduleCount sesi jadwal mingguan (Senin–Sabtu) lengkap dengan Kop Sekolah dan blok tanda tangan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onPrintPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("schedule_print_pdf_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak Langsung / Pratinjau PDF A4")
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("schedule_share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan File PDF")
                }
                OutlinedButton(
                    onClick = onExportExcel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("schedule_export_excel_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ekspor Jadwal Excel (.xlsx)")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventFormDialog(
    existing: AcademicCalendarEvent?,
    defaultDateIso: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, CalendarEventCategory, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: defaultDateIso) }
    var endDateIso by remember { mutableStateOf(existing?.endDateIso ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: CalendarEventCategory.LIBUR_SEKOLAH) }
    var isHoliday by remember { mutableStateOf(existing?.isHoliday ?: category.defaultHoliday) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Agenda Kalender" else "Edit Agenda Kalender") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Agenda / Hari Libur") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CalendarEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                isHoliday = cat.defaultHoliday
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Tanggal Mulai") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDateIso,
                        onValueChange = { endDateIso = it },
                        label = { Text("Sampai (Opsional)") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tandai Hari Libur",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Otomatis jeda pengingat jadwal mengajar pada tanggal ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isHoliday,
                            onCheckedChange = { isHoliday = it }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Keterangan / Catatan (Opsional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(dateIso, endDateIso, title, category, isHoliday, notes) }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ScheduleFormDialog(
    existing: TeachingSchedule?,
    defaultDay: DayOfWeekId,
    classrooms: List<Classroom>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, DayOfWeekId, String, String, String, String, String) -> Unit
) {
    var selectedDay by remember { mutableStateOf(existing?.dayOfWeek ?: defaultDay) }
    var selectedClassroom by remember {
        mutableStateOf(
            classrooms.firstOrNull { it.id == existing?.classroomId } ?: classrooms.firstOrNull()
        )
    }
    var customClassName by remember { mutableStateOf(existing?.classroomName ?: selectedClassroom?.name ?: "") }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "07:30") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "08:40") }
    var subject by remember { mutableStateOf(existing?.subject ?: "") }
    var room by remember { mutableStateOf(existing?.room ?: "Ruang Kelas") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Jadwal Mengajar" else "Edit Jadwal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DayOfWeekId.entries) { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(day.shortLabel) }
                        )
                    }
                }
                if (classrooms.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(classrooms, key = { it.id }) { c ->
                            FilterChip(
                                selected = selectedClassroom?.id == c.id,
                                onClick = {
                                    selectedClassroom = c
                                    customClassName = c.name
                                },
                                label = { Text("Kls ${c.name}") }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customClassName,
                        onValueChange = { customClassName = it },
                        label = { Text("Nama Kelas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Mulai") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("Selesai") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Ruang / Lokasi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        selectedClassroom?.id ?: "general",
                        selectedClassroom?.name ?: customClassName.ifBlank { "Umum" },
                        selectedDay,
                        startTime,
                        endTime,
                        subject,
                        room,
                        notes
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
