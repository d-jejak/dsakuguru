package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.MenuJurnalEnd
import com.example.ui.theme.MenuJurnalStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.util.ExcelReportExporter
import com.example.util.JournalPhotoHelper
import com.example.util.ReportDeliveryMode
import com.example.util.ReportPdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JurnalScreen(
    classrooms: List<Classroom>,
    journals: List<TeachingJournal>,
    attendanceRecords: List<AttendanceRecord>,
    teacherProfile: TeacherProfile = TeacherProfile(),
    selectedClassroomId: String?,
    onSelectClassroom: (String?) -> Unit,
    onBack: () -> Unit,
    onSaveJournal: (String?, String, String, String, String, String, String, String, String, String, Int, Int, String) -> Unit,
    onDeleteJournal: (String) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<TeachingJournal?>(null) }
    var previewPhotoJournal by remember { mutableStateOf<TeachingJournal?>(null) }
    var selectedMonthPrefix by remember { mutableStateOf<String?>(null) } // null = semua periode, or "yyyy-MM"

    val availableMonths = remember(journals) {
        journals
            .mapNotNull { j -> j.dateIso.take(7).takeIf { it.length == 7 } }
            .distinct()
            .sortedDescending()
    }

    val filteredJournals = remember(journals, selectedClassroomId, selectedMonthPrefix) {
        journals.filter { j ->
            val matchClass = selectedClassroomId == null || j.classroomId == selectedClassroomId
            val matchMonth = selectedMonthPrefix == null || j.dateIso.startsWith(selectedMonthPrefix!!)
            matchClass && matchMonth
        }
    }

    val activeClassFilterLabel = remember(classrooms, selectedClassroomId) {
        if (selectedClassroomId == null) "Semua Kelas"
        else "Kelas ${classrooms.firstOrNull { it.id == selectedClassroomId }?.name ?: "-"}"
    }
    val activePeriodLabel = remember(selectedMonthPrefix) {
        selectedMonthPrefix?.let { formatMonthYearId(it) } ?: "Semua Periode / Semester"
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
                        tint = MenuJurnalStart,
                        modifier = Modifier.testTag("jurnal_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jurnal Mengajar",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "${filteredJournals.size} catatan • $activePeriodLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuJurnalStart,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (journals.isNotEmpty()) {
                            SoftIconCircleButton(
                                icon = Icons.Rounded.Print,
                                contentDescription = "Ekspor & Cetak Rekap Jurnal",
                                onClick = { showExportDialog = true },
                                tint = MenuJurnalStart,
                                modifier = Modifier.testTag("export_jurnal_button")
                            )
                        }
                        SoftIconCircleButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Tambah Jurnal",
                            onClick = {
                                editingJournal = null
                                showDialog = true
                            },
                            tint = MenuJurnalStart,
                            modifier = Modifier.testTag("add_jurnal_button")
                        )
                    }
                }
            }

            if (classrooms.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClassroomId == null,
                                onClick = { onSelectClassroom(null) },
                                label = { Text("Semua Kelas") }
                            )
                        }
                        items(classrooms, key = { it.id }) { room ->
                            FilterChip(
                                selected = selectedClassroomId == room.id,
                                onClick = { onSelectClassroom(room.id) },
                                label = { Text("Kelas ${room.name}") }
                            )
                        }
                    }
                }
            }

            if (availableMonths.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedMonthPrefix == null,
                                onClick = { selectedMonthPrefix = null },
                                label = { Text("Semua Bulan") }
                            )
                        }
                        items(availableMonths, key = { it }) { ym ->
                            FilterChip(
                                selected = selectedMonthPrefix == ym,
                                onClick = { selectedMonthPrefix = ym },
                                label = { Text(formatMonthYearId(ym)) }
                            )
                        }
                    }
                }
            }

            if (filteredJournals.isNotEmpty()) {
                item {
                    Surface(
                        color = MenuJurnalStart.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MenuJurnalStart.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rekap Jurnal Siap Cetak",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MenuJurnalStart
                                )
                                Text(
                                    text = "${filteredJournals.size} pertemuan • Ekspor PDF A4 (dengan bukti foto) atau Excel (.xlsx)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { showExportDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("jurnal_export_banner_button")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ekspor")
                            }
                        }
                    }
                }
            }

            if (filteredJournals.isEmpty()) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(MenuJurnalStart, MenuJurnalEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (journals.isEmpty()) "Belum Ada Jurnal Mengajar" else "Tidak Ada Jurnal pada Filter Ini",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Catat materi pokok, kegiatan kelas, refleksi, tindak lanjut, serta foto bukti kelas (opsional) setiap sesi mengajar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SoftGlowingPillButton(
                                text = "Tulis Jurnal Hari Ini",
                                icon = Icons.Rounded.Add,
                                gradientStart = MenuJurnalStart,
                                gradientEnd = MenuJurnalEnd,
                                onClick = {
                                    editingJournal = null
                                    showDialog = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                items(filteredJournals, key = { it.id }) { item ->
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = MenuJurnalStart.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "${item.dateIso} • ${item.lessonPeriod}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MenuJurnalStart,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            color = StatusSuccessBg,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Hadir ${item.presentCount} • Absen ${item.absentCount}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = StatusSuccessFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (item.photoPath.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PhotoCamera,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Bukti Foto",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${item.subject} — Kelas ${item.classroomName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        text = "Materi/TP: ${item.topic}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MenuJurnalStart
                                    )
                                    if (item.learningActivities.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Kegiatan: ${item.learningActivities}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (item.reflection.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Refleksi: ${item.reflection}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.followUp.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Tindak Lanjut: ${item.followUp}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column {
                                    IconButton(
                                        onClick = {
                                            editingJournal = item
                                            showDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Jurnal")
                                    }
                                    IconButton(
                                        onClick = {
                                            JournalPhotoHelper.deletePhotoQuietly(item.photoPath)
                                            onDeleteJournal(item.id)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Jurnal")
                                    }
                                }
                            }

                            if (item.photoPath.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                JournalPhotoThumbnail(
                                    photoPath = item.photoPath,
                                    contentDescription = "Foto bukti kelas ${item.subject}",
                                    onClick = { previewPhotoJournal = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        JournalFormDialog(
            existing = editingJournal,
            classrooms = classrooms,
            attendanceRecords = attendanceRecords,
            defaultClassroomId = selectedClassroomId,
            onDismiss = { showDialog = false },
            onNotify = onNotify,
            onConfirm = { classId, className, date, period, subject, topic, act, refl, follow, pres, abs, photoPath ->
                onSaveJournal(
                    editingJournal?.id,
                    classId,
                    className,
                    date,
                    period,
                    subject,
                    topic,
                    act,
                    refl,
                    follow,
                    pres,
                    abs,
                    photoPath
                )
                showDialog = false
            }
        )
    }

    if (showExportDialog) {
        JournalExportDialog(
            journalCount = filteredJournals.size,
            photoCount = filteredJournals.count { it.photoPath.isNotBlank() },
            periodLabel = activePeriodLabel,
            classFilterLabel = activeClassFilterLabel,
            onDismiss = { showExportDialog = false },
            onPrintPdf = {
                showExportDialog = false
                val res = ReportPdfExporter.exportJournalReportPdf(
                    context = context,
                    journals = filteredJournals,
                    periodLabel = activePeriodLabel,
                    classFilterLabel = activeClassFilterLabel,
                    profile = teacherProfile,
                    deliveryMode = ReportDeliveryMode.PRINT_PREVIEW
                )
                res.onFailure { onNotify("Gagal mencetak PDF jurnal: ${it.message}") }
            },
            onSharePdf = {
                showExportDialog = false
                val res = ReportPdfExporter.exportJournalReportPdf(
                    context = context,
                    journals = filteredJournals,
                    periodLabel = activePeriodLabel,
                    classFilterLabel = activeClassFilterLabel,
                    profile = teacherProfile,
                    deliveryMode = ReportDeliveryMode.SHARE_PDF
                )
                res.onFailure { onNotify("Gagal membagikan PDF jurnal: ${it.message}") }
            },
            onExportExcel = {
                showExportDialog = false
                val res = ExcelReportExporter.exportJournalExcel(
                    context = context,
                    journals = filteredJournals,
                    periodLabel = activePeriodLabel,
                    classFilterLabel = activeClassFilterLabel,
                    profile = teacherProfile
                )
                res.onFailure { onNotify("Gagal mengekspor Excel jurnal: ${it.message}") }
            }
        )
    }

    previewPhotoJournal?.let { item ->
        JournalPhotoPreviewDialog(
            journal = item,
            onDismiss = { previewPhotoJournal = null }
        )
    }
}

@Composable
private fun JournalPhotoThumbnail(
    photoPath: String,
    contentDescription: String,
    onClick: () -> Unit
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) {
            JournalPhotoHelper.decodeThumbnail(photoPath, maxSizePx = 720)
        }
    }
    bitmap?.let { bmp ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Ketuk untuk perbesar",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun JournalPhotoPreviewDialog(
    journal: TeachingJournal,
    onDismiss: () -> Unit
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = journal.photoPath) {
        value = withContext(Dispatchers.IO) {
            JournalPhotoHelper.decodeThumbnail(journal.photoPath, maxSizePx = 1280)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bukti Kelas • ${journal.dateIso}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${journal.subject} (Kelas ${journal.classroomName}) — ${journal.topic}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Pratinjau foto bukti kelas",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } ?: Text(
                    text = "Foto tidak ditemukan di penyimpanan lokal perangkat ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun JournalExportDialog(
    journalCount: Int,
    photoCount: Int,
    periodLabel: String,
    classFilterLabel: String,
    onDismiss: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onExportExcel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ekspor & Cetak Jurnal Mengajar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Periode: $periodLabel\nFilter: $classFilterLabel\nTotal: $journalCount jurnal ($photoCount foto bukti kelas)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onPrintPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("jurnal_print_pdf_button")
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
                        .testTag("jurnal_share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan File PDF (WhatsApp / Drive)")
                }
                OutlinedButton(
                    onClick = onExportExcel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("jurnal_export_excel_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ekspor Rekap Excel (.xlsx)")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun JournalFormDialog(
    existing: TeachingJournal?,
    classrooms: List<Classroom>,
    attendanceRecords: List<AttendanceRecord>,
    defaultClassroomId: String?,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String, String, Int, Int, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { TeacherSuiteViewModel.todayIso() }
    var selectedRoom by remember {
        mutableStateOf(
            classrooms.firstOrNull { it.id == (existing?.classroomId ?: defaultClassroomId) }
                ?: classrooms.firstOrNull()
        )
    }
    var className by remember { mutableStateOf(existing?.classroomName ?: selectedRoom?.name ?: "") }
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: today) }
    var period by remember { mutableStateOf(existing?.lessonPeriod ?: "Jam 1-2 (2 JP)") }
    var subject by remember { mutableStateOf(existing?.subject ?: selectedRoom?.subjectFocus ?: "") }
    var topic by remember { mutableStateOf(existing?.topic ?: "") }
    var activities by remember { mutableStateOf(existing?.learningActivities ?: "") }
    var reflection by remember { mutableStateOf(existing?.reflection ?: "") }
    var followUp by remember { mutableStateOf(existing?.followUp ?: "") }
    var photoPath by remember { mutableStateOf(existing?.photoPath.orEmpty()) }
    var isSavingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingPhoto = true
            scope.launch {
                val res = JournalPhotoHelper.savePickedPhoto(context, uri)
                isSavingPhoto = false
                res.onSuccess { savedPath ->
                    if (photoPath.isNotBlank() && photoPath != existing?.photoPath) {
                        JournalPhotoHelper.deletePhotoQuietly(photoPath)
                    }
                    photoPath = savedPath
                }.onFailure { err ->
                    onNotify(err.message ?: "Gagal melampirkan foto bukti kelas.")
                }
            }
        }
    }

    val autoPresent = remember(selectedRoom, dateIso, attendanceRecords) {
        val cid = selectedRoom?.id ?: return@remember 0
        attendanceRecords.count { it.classroomId == cid && it.dateIso == dateIso && it.status == AttendanceStatus.HADIR }
    }
    val autoAbsent = remember(selectedRoom, dateIso, attendanceRecords) {
        val cid = selectedRoom?.id ?: return@remember 0
        attendanceRecords.count { it.classroomId == cid && it.dateIso == dateIso && it.status != AttendanceStatus.HADIR }
    }

    var presentText by remember(autoPresent) { mutableStateOf((existing?.presentCount ?: autoPresent).toString()) }
    var absentText by remember(autoAbsent) { mutableStateOf((existing?.absentCount ?: autoAbsent).toString()) }

    val formPhotoBmp by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = if (photoPath.isBlank()) null else withContext(Dispatchers.IO) {
            JournalPhotoHelper.decodeThumbnail(photoPath, maxSizePx = 560)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Catat Jurnal Mengajar" else "Edit Jurnal Mengajar") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (classrooms.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(classrooms, key = { it.id }) { room ->
                            FilterChip(
                                selected = selectedRoom?.id == room.id,
                                onClick = {
                                    selectedRoom = room
                                    className = room.name
                                },
                                label = { Text("Kls ${room.name}") }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Nama Kelas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Tanggal") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = period,
                        onValueChange = { period = it },
                        label = { Text("Jam / JP") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Materi Pokok / Tujuan Pembelajaran") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = activities,
                    onValueChange = { activities = it },
                    label = { Text("Ringkasan Kegiatan Pembelajaran") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { reflection = it },
                    label = { Text("Refleksi & Hambatan Siswa") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = followUp,
                    onValueChange = { followUp = it },
                    label = { Text("Tindak Lanjut / Pengayaan / Remedial") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = presentText,
                        onValueChange = { presentText = it.filter(Char::isDigit) },
                        label = { Text("Jml Hadir") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = absentText,
                        onValueChange = { absentText = it.filter(Char::isDigit) },
                        label = { Text("Tidak Hadir") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Optional Class Proof Photo (Zero-Permission Android Photo Picker)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Foto Bukti Kelas (Opsional)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        formPhotoBmp?.let { bmp ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(128.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Foto bukti kelas terpilih",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { photoPath = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus Foto Bukti",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isSavingPhoto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pick_journal_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when {
                                    isSavingPhoto -> "Memproses Foto..."
                                    photoPath.isNotBlank() -> "Ganti Foto Bukti Kelas"
                                    else -> "Lampirkan Foto Bukti Kelas"
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSavingPhoto,
                onClick = {
                    onConfirm(
                        selectedRoom?.id ?: "general",
                        selectedRoom?.name ?: className.ifBlank { "Umum" },
                        dateIso,
                        period,
                        subject,
                        topic,
                        activities,
                        reflection,
                        followUp,
                        presentText.toIntOrNull() ?: 0,
                        absentText.toIntOrNull() ?: 0,
                        photoPath
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

private fun formatMonthYearId(yyyyMm: String): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val out = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID"))
        val parsed = parser.parse(yyyyMm)
        if (parsed != null) out.format(parsed) else yyyyMm
    }.getOrDefault(yyyyMm)
}
