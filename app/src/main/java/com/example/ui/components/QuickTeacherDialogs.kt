package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AnnouncementCategory
import com.example.model.AttendanceRecord
import com.example.model.Classroom
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.JenjangPendidikan
import com.example.model.SchoolAnnouncement
import com.example.model.Student
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.MenuSiswaStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.util.ExcelReportExporter
import com.example.util.ImportedStudentRow
import com.example.util.ReportDeliveryMode
import com.example.util.ReportPdfExporter
import com.example.util.StudentImportPreview
import com.example.util.StudentSpreadsheetImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun QuickAddClassroomDialog(
    defaultTeacherName: String,
    defaultAcademicYear: String,
    onDismiss: () -> Unit,
    onSave: (String, JenjangPendidikan, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var jenjang by remember { mutableStateOf(JenjangPendidikan.SD) }
    var gradeLevel by remember { mutableStateOf("Kelas 4") }
    var subjectFocus by remember { mutableStateOf("Guru Kelas / Umum") }
    var academicYear by remember { mutableStateOf(defaultAcademicYear.ifBlank { "2026/2027" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Class, contentDescription = null, tint = MenuKelasStart) },
        title = { Text("Tambah Kelas Cepat", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JenjangPendidikan.entries.forEach { item ->
                        FilterChip(
                            selected = jenjang == item,
                            onClick = {
                                jenjang = item
                                gradeLevel = when (item) {
                                    JenjangPendidikan.SD -> "Kelas 4"
                                    JenjangPendidikan.SMP -> "Kelas 7"
                                    JenjangPendidikan.SMA, JenjangPendidikan.SMK -> "Kelas 10"
                                }
                            },
                            label = { Text(item.code, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kelas *") },
                    placeholder = { Text("Contoh: 4A, 7B, 10 IPA 1, atau 10 TKJ 1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_class_name_input")
                )
                OutlinedTextField(
                    value = gradeLevel,
                    onValueChange = { gradeLevel = it },
                    label = { Text("Tingkat / Fase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subjectFocus,
                    onValueChange = { subjectFocus = it },
                    label = { Text("Mata Pelajaran / Fokus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Tahun Ajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(
                            name.trim(),
                            jenjang,
                            gradeLevel.trim(),
                            subjectFocus.trim(),
                            academicYear.trim(),
                            defaultTeacherName
                        )
                        onDismiss()
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MenuKelasStart),
                modifier = Modifier.testTag("quick_class_save_button")
            ) {
                Text("Simpan Kelas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun QuickAddStudentDialog(
    classrooms: List<Classroom>,
    onDismiss: () -> Unit,
    onRequestCreateClassFirst: () -> Unit,
    onOpenBulkImport: (() -> Unit)? = null,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    if (classrooms.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = MenuSiswaStart) },
            title = { Text("Belum Ada Kelas", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "Buat minimal satu kelas terlebih dahulu sebelum menambahkan data siswa.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismiss()
                        onRequestCreateClassFirst()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MenuKelasStart)
                ) {
                    Text("Buat Kelas Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        )
        return
    }

    var selectedClassId by remember(classrooms) { mutableStateOf(classrooms.first().id) }
    var fullName by remember { mutableStateOf("") }
    var nisn by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("L") }
    var parentPhone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = MenuSiswaStart) },
        title = { Text("Tambah Siswa Cepat", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (onOpenBulkImport != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenBulkImport()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_student_open_bulk_import")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import Massal dari Excel / CSV")
                    }
                }
                Text(
                    text = "Pilih Kelas",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classrooms, key = { it.id }) { room ->
                        FilterChip(
                            selected = selectedClassId == room.id,
                            onClick = { selectedClassId = room.id },
                            label = { Text("Kelas ${room.name}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nama Lengkap Siswa *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_student_name_input")
                )
                OutlinedTextField(
                    value = nisn,
                    onValueChange = { nisn = it },
                    label = { Text("NISN / Nomor Induk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = gender == "L",
                        onClick = { gender = "L" },
                        label = { Text("Laki-laki (L)") }
                    )
                    FilterChip(
                        selected = gender == "P",
                        onClick = { gender = "P" },
                        label = { Text("Perempuan (P)") }
                    )
                }
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text("No. HP Orang Tua (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.trim().isNotEmpty()) {
                        onSave(
                            selectedClassId,
                            nisn.trim(),
                            fullName.trim(),
                            gender,
                            parentPhone.trim(),
                            ""
                        )
                        onDismiss()
                    }
                },
                enabled = fullName.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MenuSiswaStart),
                modifier = Modifier.testTag("quick_student_save_button")
            ) {
                Text("Simpan Siswa")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Bulk Student Importer modal supporting both Excel (.xlsx) and CSV (.csv) via zero-permission SAF.
 */
@Composable
fun BulkImportStudentsDialog(
    classrooms: List<Classroom>,
    initialClassroomId: String? = null,
    onDismiss: () -> Unit,
    onImportConfirmed: (classroomId: String, rows: List<ImportedStudentRow>) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (classrooms.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MenuSiswaStart) },
            title = { Text("Belum Ada Kelas", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Buat minimal 1 kelas terlebih dahulu sebelum mengimpor data siswa.") },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Mengerti") }
            }
        )
        return
    }

    var selectedClassId by remember(classrooms, initialClassroomId) {
        mutableStateOf(
            classrooms.firstOrNull { it.id == initialClassroomId }?.id ?: classrooms.first().id
        )
    }
    var preview by remember { mutableStateOf<StudentImportPreview?>(null) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var isParsing by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isParsing = true
        parseError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                StudentSpreadsheetImporter.parseFromUri(context, uri)
            }
            isParsing = false
            result.onSuccess { parsed ->
                preview = parsed
                parseError = null
            }.onFailure { err ->
                preview = null
                parseError = err.message ?: "Gagal membaca file Excel/CSV."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MenuSiswaStart) },
        title = { Text("Import Siswa Excel / CSV", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Pilih Kelas Tujuan",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classrooms, key = { it.id }) { room ->
                        FilterChip(
                            selected = selectedClassId == room.id,
                            onClick = { selectedClassId = room.id },
                            label = { Text("Kelas ${room.name}") }
                        )
                    }
                }

                Text(
                    text = "Mendukung file Excel (.xlsx) atau CSV (.csv) ekspor Dapodik dengan kolom: Nama Lengkap, NISN, L/P, No HP Ortu, dan Catatan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            ExcelReportExporter.exportStudentImportTemplateExcel(context)
                                .onSuccess { onNotify("Template Excel (.xlsx) siap disimpan/diisi.") }
                                .onFailure { onNotify("Gagal membuat template Excel.") }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bulk_import_download_template")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Template", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            filePicker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MenuSiswaStart),
                        enabled = !isParsing,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("bulk_import_pick_file")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isParsing) "Membaca..." else "Pilih File")
                    }
                }

                if (parseError != null) {
                    Surface(color = StatusErrorBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = parseError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusErrorFg,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                val parsedData = preview
                if (parsedData != null) {
                    Surface(color = StatusSuccessBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${parsedData.rows.size} siswa siap diimpor (${parsedData.detectedFormat})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = StatusSuccessFg
                            )
                            Text(
                                text = "File: ${parsedData.sourceFileName}" +
                                    if (parsedData.skippedCount > 0) " • ${parsedData.skippedCount} baris kosong/judul dilewati" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusSuccessFg
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            parsedData.rows.take(5).forEachIndexed { idx, row ->
                                Text(
                                    text = "${idx + 1}. ${row.fullName} (${row.gender}) • NISN: ${row.nisn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (parsedData.rows.size > 5) {
                                Text(
                                    text = "... dan ${parsedData.rows.size - 5} siswa lainnya",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = StatusSuccessFg
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val readyRows = preview?.rows.orEmpty()
            Button(
                onClick = {
                    if (readyRows.isNotEmpty()) {
                        onImportConfirmed(selectedClassId, readyRows)
                        onDismiss()
                    }
                },
                enabled = readyRows.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MenuPresensiStart),
                modifier = Modifier.testTag("bulk_import_confirm_button")
            ) {
                Text(if (readyRows.isEmpty()) "Import Siswa" else "Import ${readyRows.size} Siswa")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun QuickPrintAttendanceDialog(
    classrooms: List<Classroom>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    teacherProfile: TeacherProfile,
    initialClassroomId: String? = null,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    if (classrooms.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = MenuPresensiStart) },
            title = { Text("Belum Ada Kelas", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Tambahkan kelas dan data presensi terlebih dahulu untuk mencetak laporan.") },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Mengerti") }
            }
        )
        return
    }

    var selectedClassId by remember(classrooms, initialClassroomId) {
        mutableStateOf(
            classrooms.firstOrNull { it.id == initialClassroomId }?.id ?: classrooms.first().id
        )
    }
    var monthOnly by remember { mutableStateOf(true) }
    val monthPrefix = remember {
        SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)
    }
    val monthLabel = remember {
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Calendar.getInstance().time)
    }

    fun exportPdf(mode: ReportDeliveryMode) {
        val room = classrooms.firstOrNull { it.id == selectedClassId } ?: return
        val res = ReportPdfExporter.exportAttendanceReportPdf(
            context = context,
            classroom = room,
            students = students,
            attendanceRecords = attendanceRecords,
            periodLabel = if (monthOnly) "Bulan $monthLabel" else "Semua Waktu",
            monthPrefixOrNull = if (monthOnly) monthPrefix else null,
            profile = teacherProfile,
            deliveryMode = mode
        )
        res.onSuccess {
            onNotify(
                if (mode == ReportDeliveryMode.PRINT_PREVIEW) {
                    "Pratinjau cetak laporan presensi Kelas ${room.name} siap."
                } else {
                    "Laporan presensi PDF Kelas ${room.name} siap dibagikan."
                }
            )
            onDismiss()
        }.onFailure { err ->
            onNotify("Gagal membuat PDF presensi: ${err.message ?: "Terjadi kesalahan"}")
        }
    }

    fun exportExcel() {
        val room = classrooms.firstOrNull { it.id == selectedClassId } ?: return
        val res = ExcelReportExporter.exportAttendanceExcel(
            context = context,
            classroom = room,
            students = students,
            attendanceRecords = attendanceRecords,
            periodLabel = if (monthOnly) "Bulan $monthLabel" else "Semua Waktu",
            monthPrefixOrNull = if (monthOnly) monthPrefix else null,
            profile = teacherProfile
        )
        res.onSuccess {
            onNotify("File Excel (.xlsx) rekap presensi Kelas ${room.name} siap disimpan/dibagikan.")
            onDismiss()
        }.onFailure { err ->
            onNotify("Gagal membuat file Excel presensi: ${err.message ?: "Terjadi kesalahan"}")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Print, contentDescription = null, tint = MenuPresensiStart) },
        title = { Text("Cetak & Ekspor Presensi", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih Kelas",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classrooms, key = { it.id }) { room ->
                        FilterChip(
                            selected = selectedClassId == room.id,
                            onClick = { selectedClassId = room.id },
                            label = { Text("Kelas ${room.name}") }
                        )
                    }
                }
                Text(
                    text = "Periode Rekap",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = monthOnly,
                        onClick = { monthOnly = true },
                        label = { Text("Bulan Ini") }
                    )
                    FilterChip(
                        selected = !monthOnly,
                        onClick = { monthOnly = false },
                        label = { Text("Semua Waktu") }
                    )
                }
                Text(
                    text = "Ekspor ke PDF A4 resmi (siap cetak & tanda tangan) atau Excel (.xlsx) untuk pengolahan data di laptop.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { exportExcel() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_export_attendance_excel_button")
                ) {
                    Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ekspor Excel (.xlsx)")
                }
                OutlinedButton(
                    onClick = { exportPdf(ReportDeliveryMode.SHARE_PDF) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_share_attendance_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan File PDF A4")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { exportPdf(ReportDeliveryMode.PRINT_PREVIEW) },
                colors = ButtonDefaults.buttonColors(containerColor = MenuPresensiStart),
                modifier = Modifier.testTag("quick_print_attendance_confirm")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cetak PDF A4")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
fun QuickPrintAssessmentDialog(
    classrooms: List<Classroom>,
    students: List<Student>,
    formativeAssessments: List<FormativeAssessment>,
    formativeEntries: List<FormativeEntry>,
    summativeAssessments: List<SummativeAssessment>,
    summativeEntries: List<SummativeEntry>,
    teacherProfile: TeacherProfile,
    initialClassroomId: String? = null,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    if (classrooms.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Rounded.Grading, contentDescription = null, tint = MenuNilaiStart) },
            title = { Text("Belum Ada Kelas", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Tambahkan kelas dan data penilaian terlebih dahulu untuk mencetak laporan.") },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Mengerti") }
            }
        )
        return
    }

    var selectedClassId by remember(classrooms, initialClassroomId) {
        mutableStateOf(
            classrooms.firstOrNull { it.id == initialClassroomId }?.id ?: classrooms.first().id
        )
    }

    fun exportPdf(mode: ReportDeliveryMode) {
        val room = classrooms.firstOrNull { it.id == selectedClassId } ?: return
        val res = ReportPdfExporter.exportAssessmentReportPdf(
            context = context,
            classroom = room,
            students = students,
            formativeAssessments = formativeAssessments,
            formativeEntries = formativeEntries,
            summativeAssessments = summativeAssessments,
            summativeEntries = summativeEntries,
            profile = teacherProfile,
            deliveryMode = mode
        )
        res.onSuccess {
            onNotify(
                if (mode == ReportDeliveryMode.PRINT_PREVIEW) {
                    "Pratinjau cetak laporan penilaian Kelas ${room.name} siap."
                } else {
                    "Laporan penilaian PDF Kelas ${room.name} siap dibagikan."
                }
            )
            onDismiss()
        }.onFailure { err ->
            onNotify("Gagal membuat PDF penilaian: ${err.message ?: "Terjadi kesalahan"}")
        }
    }

    fun exportLegerExcel() {
        val room = classrooms.firstOrNull { it.id == selectedClassId } ?: return
        val res = ExcelReportExporter.exportAssessmentLegerExcel(
            context = context,
            classroom = room,
            students = students,
            formativeAssessments = formativeAssessments,
            formativeEntries = formativeEntries,
            summativeAssessments = summativeAssessments,
            summativeEntries = summativeEntries,
            profile = teacherProfile
        )
        res.onSuccess {
            onNotify("Leger Nilai Excel (.xlsx) Kelas ${room.name} (siap salin ke e-Rapor) berhasil dibuat.")
            onDismiss()
        }.onFailure { err ->
            onNotify("Gagal membuat file Leger Excel: ${err.message ?: "Terjadi kesalahan"}")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Print, contentDescription = null, tint = MenuNilaiStart) },
        title = { Text("Cetak & Ekspor Leger Nilai", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih Kelas",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classrooms, key = { it.id }) { room ->
                        FilterChip(
                            selected = selectedClassId == room.id,
                            onClick = { selectedClassId = room.id },
                            label = { Text("Kelas ${room.name}") }
                        )
                    }
                }
                Text(
                    text = "Cetak PDF A4 resmi atau ekspor Leger Nilai Excel (.xlsx) 2 sheet (Sumatif Rapor & Formatif KKTP) siap salin ke e-Rapor.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { exportLegerExcel() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_export_assessment_excel_button")
                ) {
                    Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ekspor Leger Excel (.xlsx)")
                }
                OutlinedButton(
                    onClick = { exportPdf(ReportDeliveryMode.SHARE_PDF) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_share_assessment_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan File PDF A4")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { exportPdf(ReportDeliveryMode.PRINT_PREVIEW) },
                colors = ButtonDefaults.buttonColors(containerColor = MenuNilaiStart),
                modifier = Modifier.testTag("quick_print_assessment_confirm")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cetak PDF A4")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

private enum class AdminRecipientMode(val label: String) {
    ALL_USERS("Semua Guru"),
    SAME_SCHOOL("Sekolah Ini"),
    SPECIFIC_TEACHER("Guru Tertentu")
}

@Composable
fun ComposeAnnouncementDialog(
    schoolName: String,
    teachers: List<UserAccount> = emptyList(),
    initialTargetTeacher: UserAccount? = null,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        message: String,
        category: AnnouncementCategory,
        pinned: Boolean,
        forAllSchools: Boolean,
        targetUserId: String?,
        targetUserName: String?
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AnnouncementCategory.PESAN_ADMIN) }
    var pinned by remember { mutableStateOf(true) }
    var recipientMode by remember(initialTargetTeacher) {
        mutableStateOf(
            if (initialTargetTeacher != null) AdminRecipientMode.SPECIFIC_TEACHER
            else AdminRecipientMode.ALL_USERS
        )
    }
    var selectedTeacherId by remember(initialTargetTeacher, teachers) {
        mutableStateOf(initialTargetTeacher?.id ?: teachers.firstOrNull()?.id)
    }
    val selectedTeacher = teachers.firstOrNull { it.id == selectedTeacherId } ?: initialTargetTeacher
    val canSend = title.trim().length >= 3 &&
        message.trim().length >= 5 &&
        (recipientMode != AdminRecipientMode.SPECIFIC_TEACHER || selectedTeacher != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = GoldAccent) },
        title = { Text("Kirim Pesan ke Guru", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Tujuan Penerima",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminRecipientMode.entries, key = { it.name }) { mode ->
                        val enabled = mode != AdminRecipientMode.SPECIFIC_TEACHER || teachers.isNotEmpty() || initialTargetTeacher != null
                        FilterChip(
                            selected = recipientMode == mode,
                            enabled = enabled,
                            onClick = { recipientMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }

                if (recipientMode == AdminRecipientMode.SPECIFIC_TEACHER) {
                    val selectableTeachers = if (teachers.isNotEmpty()) teachers else listOfNotNull(initialTargetTeacher)
                    Text(
                        text = "Pilih Akun Guru",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectableTeachers, key = { it.id }) { guru ->
                            FilterChip(
                                selected = selectedTeacher?.id == guru.id,
                                onClick = { selectedTeacherId = guru.id },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(guru.fullName) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (recipientMode == AdminRecipientMode.ALL_USERS) {
                            "Pesan akan muncul di ikon notifikasi semua guru terdaftar."
                        } else {
                            "Pesan khusus guru di ${schoolName.ifBlank { "sekolah ini" }}."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Kategori Pesan",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AnnouncementCategory.adminCategories, key = { it.code }) { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Pesan / Subjek *") },
                    placeholder = { Text("Mis. Info Sinkronisasi / Jadwal Supervisi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Isi Pesan *") },
                    placeholder = { Text("Tuliskan pesan, arahan, atau pemberitahuan untuk guru...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_message_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                    Text("Tampilkan juga di banner atas Beranda Guru", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSend) {
                        val isDirect = recipientMode == AdminRecipientMode.SPECIFIC_TEACHER
                        onPublish(
                            title.trim(),
                            message.trim(),
                            category,
                            pinned,
                            recipientMode == AdminRecipientMode.ALL_USERS,
                            if (isDirect) selectedTeacher?.id else null,
                            if (isDirect) selectedTeacher?.fullName else null
                        )
                        onDismiss()
                    }
                },
                enabled = canSend,
                modifier = Modifier.testTag("announcement_publish_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kirim Pesan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun SchoolAnnouncementsListDialog(
    announcements: List<SchoolAnnouncement>,
    isAdmin: Boolean,
    readIds: Set<String> = emptySet(),
    currentUserId: String = "",
    onMarkRead: (String) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onDeleteAnnouncement: (String) -> Unit,
    onOpenCompose: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }
    val unreadCount = announcements.count { it.id !in readIds && it.authorUserId != currentUserId }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (unreadCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Campaign,
                contentDescription = null,
                tint = if (unreadCount > 0) StatusErrorFg else GoldAccent
            )
        },
        title = {
            Text(
                text = if (isAdmin) "Pesan Admin & Notifikasi" else "Notifikasi Pesan Admin",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("notif_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Muat Ulang")
                    }
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("notif_mark_all_read_button")
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Baca Semua")
                        }
                    }
                }

                if (announcements.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isAdmin) {
                                    "Belum ada pesan yang dikirim ke guru. Ketuk \"Kirim Pesan\" untuk mengirim notifikasi."
                                } else {
                                    "Belum ada pesan atau notifikasi baru dari Admin aplikasi."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    announcements.forEach { item ->
                        val isUnread = item.id !in readIds && item.authorUserId != currentUserId
                        Surface(
                            color = if (isUnread) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = if (isUnread) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            } else {
                                null
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isUnread) onMarkRead(item.id)
                                }
                                .testTag("notif_message_card_${item.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isUnread) {
                                            Surface(
                                                color = StatusErrorFg,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "BARU",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (item.pinned) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = "Disematkan",
                                                tint = GoldAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = item.category.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (isAdmin) {
                                        IconButton(onClick = { onDeleteAnnouncement(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus Pesan",
                                                tint = StatusErrorFg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = if (item.isDirectMessage) {
                                        GoldAccent.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (item.isDirectMessage && !isAdmin) {
                                            "Pesan Pribadi untuk Anda"
                                        } else {
                                            item.audienceLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (item.isDirectMessage) MenuKelasStart else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Dari ${item.authorName} • ${dateFmt.format(Date(item.createdAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isAdmin) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenCompose()
                    },
                    modifier = Modifier.testTag("notif_admin_compose_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Pesan")
                }
            } else {
                TextButton(
                    onClick = {
                        if (unreadCount > 0) onMarkAllRead()
                        onDismiss()
                    }
                ) {
                    Text(if (unreadCount > 0) "Tandai Dibaca & Tutup" else "Tutup")
                }
            }
        },
        dismissButton = {
            if (isAdmin) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}
