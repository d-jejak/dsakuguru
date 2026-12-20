package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.Classroom
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.Student
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.util.ReportDeliveryMode
import com.example.util.ReportPdfExporter
import java.util.Calendar
import java.util.Locale

private val INDONESIAN_MONTHS = listOf(
    1 to "Januari",
    2 to "Februari",
    3 to "Maret",
    4 to "April",
    5 to "Mei",
    6 to "Juni",
    7 to "Juli",
    8 to "Agustus",
    9 to "September",
    10 to "Oktober",
    11 to "November",
    12 to "Desember"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyBundleReportDialog(
    classrooms: List<Classroom>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    journals: List<TeachingJournal>,
    schedules: List<TeachingSchedule>,
    formativeAssessments: List<FormativeAssessment>,
    formativeEntries: List<FormativeEntry>,
    summativeAssessments: List<SummativeAssessment>,
    summativeEntries: List<SummativeEntry>,
    teacherProfile: TeacherProfile,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val now = remember { Calendar.getInstance() }
    val currentYear = remember { now.get(Calendar.YEAR) }

    var selectedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH) + 1) }
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedClassroomId by remember { mutableStateOf<String?>(null) }

    var includePresensi by remember { mutableStateOf(true) }
    var includeJurnal by remember { mutableStateOf(true) }
    var includePenilaian by remember { mutableStateOf(true) }
    var includeJadwal by remember { mutableStateOf(true) }

    var showMonthDropdown by remember { mutableStateOf(false) }
    var showYearDropdown by remember { mutableStateOf(false) }

    val monthLabel = INDONESIAN_MONTHS.firstOrNull { it.first == selectedMonth }?.second ?: "Bulan"
    val monthPrefix = String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth)
    val yearOptions = remember(currentYear) { listOf(currentYear - 1, currentYear, currentYear + 1) }

    val scopedClassIds = remember(classrooms, selectedClassroomId) {
        if (selectedClassroomId == null) classrooms.mapTo(HashSet()) { it.id }
        else setOf(selectedClassroomId!!)
    }
    val presensiCount = remember(attendanceRecords, scopedClassIds, monthPrefix) {
        attendanceRecords.count { it.classroomId in scopedClassIds && it.dateIso.startsWith(monthPrefix) }
    }
    val jurnalCount = remember(journals, selectedClassroomId, monthPrefix) {
        journals.count {
            it.dateIso.startsWith(monthPrefix) &&
                (selectedClassroomId == null || it.classroomId == selectedClassroomId)
        }
    }
    val formatifCount = remember(formativeAssessments, scopedClassIds) {
        formativeAssessments.count { it.classroomId in scopedClassIds }
    }
    val sumatifCount = remember(summativeAssessments, scopedClassIds) {
        summativeAssessments.count { it.classroomId in scopedClassIds }
    }
    val jadwalCount = remember(schedules, selectedClassroomId) {
        schedules.count { selectedClassroomId == null || it.classroomId == selectedClassroomId }
    }

    val hasAnySection = includePresensi || includeJurnal || includePenilaian || includeJadwal

    fun export(mode: ReportDeliveryMode) {
        if (!hasAnySection) {
            onNotify("Pilih minimal satu bagian laporan untuk dicetak.")
            return
        }
        val res = ReportPdfExporter.exportMonthlyPerformanceBundlePdf(
            context = context,
            month = selectedMonth,
            year = selectedYear,
            monthLabel = monthLabel,
            classrooms = classrooms,
            students = students,
            attendanceRecords = attendanceRecords,
            journals = journals,
            schedules = schedules,
            formativeAssessments = formativeAssessments,
            formativeEntries = formativeEntries,
            summativeAssessments = summativeAssessments,
            summativeEntries = summativeEntries,
            profile = teacherProfile,
            classroomFilterId = selectedClassroomId,
            includePresensi = includePresensi,
            includeJurnal = includeJurnal,
            includePenilaian = includePenilaian,
            includeJadwal = includeJadwal,
            deliveryMode = mode
        )
        res.onSuccess {
            onNotify("Bundel Laporan $monthLabel $selectedYear siap!")
            onDismiss()
        }.onFailure { err ->
            onNotify("Gagal membuat bundel PDF: ${err.message ?: "Terjadi kesalahan"}")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Assessment,
                    contentDescription = "Bundel Laporan Bulanan",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bundel Laporan Bulanan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "1-Klik PDF A4 lengkap + Kop Sekolah & TTD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("monthly_bundle_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup dialog"
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Month & Year picker row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text(
                            text = "Bulan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { showMonthDropdown = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("monthly_bundle_month_picker")
                        ) {
                            Text(
                                text = monthLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = showMonthDropdown,
                            onDismissRequest = { showMonthDropdown = false }
                        ) {
                            INDONESIAN_MONTHS.forEach { (num, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedMonth = num
                                        showMonthDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(0.9f)) {
                        Text(
                            text = "Tahun",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { showYearDropdown = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("monthly_bundle_year_picker")
                        ) {
                            Text(text = "$selectedYear")
                        }
                        DropdownMenu(
                            expanded = showYearDropdown,
                            onDismissRequest = { showYearDropdown = false }
                        ) {
                            yearOptions.forEach { yr ->
                                DropdownMenuItem(
                                    text = { Text("$yr") },
                                    onClick = {
                                        selectedYear = yr
                                        showYearDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Classroom filter chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Cakupan Kelas",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedClassroomId == null,
                            onClick = { selectedClassroomId = null },
                            label = { Text("Semua Kelas (${classrooms.size})") },
                            modifier = Modifier.testTag("monthly_bundle_class_all")
                        )
                        classrooms.forEach { cls ->
                            FilterChip(
                                selected = selectedClassroomId == cls.id,
                                onClick = { selectedClassroomId = cls.id },
                                label = { Text(cls.name) },
                                modifier = Modifier.testTag("monthly_bundle_class_${cls.id}")
                            )
                        }
                    }
                }

                // Section toggles with live data counts
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Bagian Dokumen Disertakan",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BundleSectionToggleRow(
                                title = "Rekap Presensi Bulanan",
                                badge = "$presensiCount catatan",
                                checked = includePresensi,
                                onToggle = { includePresensi = !includePresensi },
                                testTag = "monthly_bundle_toggle_presensi"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            BundleSectionToggleRow(
                                title = "Rekap Jurnal Mengajar",
                                badge = "$jurnalCount jurnal",
                                checked = includeJurnal,
                                onToggle = { includeJurnal = !includeJurnal },
                                testTag = "monthly_bundle_toggle_jurnal"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            BundleSectionToggleRow(
                                title = "Rekap Penilaian KM",
                                badge = "${formatifCount}F • ${sumatifCount}S",
                                checked = includePenilaian,
                                onToggle = { includePenilaian = !includePenilaian },
                                testTag = "monthly_bundle_toggle_penilaian"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            BundleSectionToggleRow(
                                title = "Jadwal Mengajar Mingguan",
                                badge = "$jadwalCount sesi",
                                checked = includeJadwal,
                                onToggle = { includeJadwal = !includeJadwal },
                                testTag = "monthly_bundle_toggle_jadwal"
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { export(ReportDeliveryMode.SHARE_PDF) },
                    enabled = hasAnySection,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("monthly_bundle_share_pdf_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan", maxLines = 1)
                }
                Button(
                    onClick = { export(ReportDeliveryMode.PRINT_PREVIEW) },
                    enabled = hasAnySection,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("monthly_bundle_print_pdf_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Print,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak PDF", maxLines = 1)
                }
            }
        }
    )
}

@Composable
private fun BundleSectionToggleRow(
    title: String,
    badge: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() }
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
