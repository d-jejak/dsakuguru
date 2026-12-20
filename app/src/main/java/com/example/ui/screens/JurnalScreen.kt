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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.JenjangPendidikan
import com.example.model.PerangkatDocument
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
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
import com.example.util.SmartJournalAutofill
import com.example.util.TeacherMotivationAndScheduleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JurnalScreen(
    classrooms: List<Classroom>,
    journals: List<TeachingJournal>,
    attendanceRecords: List<AttendanceRecord>,
    schedules: List<TeachingSchedule> = emptyList(),
    savedDocuments: List<PerangkatDocument> = emptyList(),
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
    var viewingJournal by remember { mutableStateOf<TeachingJournal?>(null) }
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
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("jurnal_slim_list")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredJournals.forEachIndexed { index, item ->
                                val shortDate = if (item.dateIso.length >= 10) {
                                    "${item.dateIso.substring(8, 10)}/${item.dateIso.substring(5, 7)}"
                                } else {
                                    item.dateIso
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewingJournal = item }
                                        .heightIn(min = 64.dp)
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MenuJurnalStart.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.width(52.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = shortDate,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MenuJurnalStart,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = item.lessonPeriod.replace("Jam ke-", "JP ").take(8),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${item.subject} • Kls ${item.classroomName}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (item.photoPath.isNotBlank()) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoCamera,
                                                    contentDescription = "Ada bukti foto",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${item.topic} • H:${item.presentCount} A:${item.absentCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            editingJournal = item
                                            showDialog = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit Jurnal",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            JournalPhotoHelper.deletePhotoQuietly(item.photoPath)
                                            onDeleteJournal(item.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus Jurnal",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (index < filteredJournals.lastIndex) {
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

    viewingJournal?.let { detail ->
        AlertDialog(
            onDismissRequest = { viewingJournal = null },
            title = {
                Column {
                    Text(
                        text = "${detail.subject} • Kelas ${detail.classroomName}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "${detail.dateIso} • ${detail.lessonPeriod} • Hadir ${detail.presentCount}, Absen ${detail.absentCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MenuJurnalStart
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Materi/TP: ${detail.topic}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (detail.learningActivities.isNotBlank()) {
                        Text(
                            text = "Kegiatan: ${detail.learningActivities}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (detail.reflection.isNotBlank()) {
                        Text(
                            text = "Refleksi: ${detail.reflection}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (detail.followUp.isNotBlank()) {
                        Text(
                            text = "Tindak Lanjut: ${detail.followUp}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (detail.photoPath.isNotBlank()) {
                        JournalPhotoThumbnail(
                            photoPath = detail.photoPath,
                            contentDescription = "Foto bukti kelas ${detail.subject}",
                            onClick = {
                                viewingJournal = null
                                previewPhotoJournal = detail
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        editingJournal = detail
                        viewingJournal = null
                        showDialog = true
                    }
                ) {
                    Text("Edit Jurnal")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingJournal = null }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (showDialog) {
        JournalFormDialog(
            existing = editingJournal,
            classrooms = classrooms,
            attendanceRecords = attendanceRecords,
            schedules = schedules,
            savedDocuments = savedDocuments,
            teacherProfile = teacherProfile,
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
    schedules: List<TeachingSchedule>,
    savedDocuments: List<PerangkatDocument>,
    teacherProfile: TeacherProfile,
    defaultClassroomId: String?,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String, String, Int, Int, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { TeacherSuiteViewModel.todayIso() }
    val todayDay = remember {
        DayOfWeekId.fromCalendarDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }
    val todaySchedules = remember(schedules, todayDay) {
        schedules.filter { it.dayOfWeek == todayDay }.sortedBy { it.startTime }
    }
    val detectedSchedule = remember(existing, todaySchedules, defaultClassroomId) {
        if (existing != null) null
        else TeacherMotivationAndScheduleHelper.pickMostRelevantScheduleForJournal(
            todaySchedules = todaySchedules,
            classroomIdFilter = defaultClassroomId
        )
    }

    var selectedRoom by remember {
        val initialClassId = existing?.classroomId ?: detectedSchedule?.classroomId ?: defaultClassroomId
        mutableStateOf(
            classrooms.firstOrNull { it.id == initialClassId }
                ?: classrooms.firstOrNull()
        )
    }
    val activeJenjang = selectedRoom?.jenjang ?: teacherProfile.defaultJenjang
    val teacherSubjects = remember(teacherProfile, activeJenjang) {
        teacherProfile.resolvedSubjects(activeJenjang)
    }
    var className by remember {
        mutableStateOf(existing?.classroomName ?: selectedRoom?.name ?: detectedSchedule?.classroomName ?: "")
    }
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: today) }
    var period by remember {
        mutableStateOf(
            existing?.lessonPeriod
                ?: detectedSchedule?.let { "${it.startTime}–${it.endTime}" }
                ?: "Jam 1-2 (2 JP)"
        )
    }
    var subject by remember {
        val roomFocus = selectedRoom?.subjectFocus?.takeIf {
            it.isNotBlank() &&
                !it.contains("Tematik", ignoreCase = true) &&
                !it.contains("Semua", ignoreCase = true)
        }
        mutableStateOf(
            existing?.subject
                ?: detectedSchedule?.subject?.takeIf { it.isNotBlank() }
                ?: roomFocus
                ?: teacherSubjects.firstOrNull().orEmpty()
        )
    }
    var topic by remember { mutableStateOf(existing?.topic ?: "") }
    var activities by remember { mutableStateOf(existing?.learningActivities ?: "") }
    var reflection by remember { mutableStateOf(existing?.reflection ?: "") }
    var followUp by remember { mutableStateOf(existing?.followUp ?: "") }
    var photoPath by remember { mutableStateOf(existing?.photoPath.orEmpty()) }
    var isSavingPhoto by remember { mutableStateOf(false) }

    var activityStyle by remember { mutableStateOf(SmartJournalAutofill.ActivityStyle.DISKUSI_LKPD) }
    var reflectionMood by remember { mutableStateOf(SmartJournalAutofill.ReflectionMood.KONDUSIF) }
    var followUpPlan by remember { mutableStateOf(SmartJournalAutofill.FollowUpPlan.PENGAYAAN_REMEDIAL) }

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

    var presentText by remember { mutableStateOf((existing?.presentCount ?: autoPresent).toString()) }
    var absentText by remember { mutableStateOf((existing?.absentCount ?: autoAbsent).toString()) }

    LaunchedEffect(autoPresent, autoAbsent) {
        if (existing == null) {
            presentText = autoPresent.toString()
            absentText = autoAbsent.toString()
        }
    }

    val topicSuggestions = remember(selectedRoom, subject, savedDocuments, activeJenjang) {
        SmartJournalAutofill.suggestedTopics(
            classroom = selectedRoom,
            subject = subject,
            savedDocuments = savedDocuments,
            fallbackJenjang = activeJenjang
        )
    }

    fun applySmartAutofill(
        targetTopic: String,
        targetStyle: SmartJournalAutofill.ActivityStyle = activityStyle,
        targetMood: SmartJournalAutofill.ReflectionMood = reflectionMood,
        targetPlan: SmartJournalAutofill.FollowUpPlan = followUpPlan
    ) {
        val cleanTopic = targetTopic.trim().ifBlank { topicSuggestions.firstOrNull() ?: "Materi Pokok Hari Ini" }
        val pCount = presentText.toIntOrNull() ?: autoPresent
        val aCount = absentText.toIntOrNull() ?: autoAbsent
        topic = cleanTopic
        activities = SmartJournalAutofill.buildActivities(subject, cleanTopic, targetStyle)
        reflection = SmartJournalAutofill.buildReflection(cleanTopic, pCount, aCount, targetMood)
        followUp = SmartJournalAutofill.buildFollowUp(cleanTopic, aCount, targetPlan)
    }

    val formPhotoBmp by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = if (photoPath.isBlank()) null else withContext(Dispatchers.IO) {
            JournalPhotoHelper.decodeThumbnail(photoPath, maxSizePx = 560)
        }
    }

    val manualOptionLabel = "✏️ Lainnya / Isi Manual"
    var isManualClass by remember { mutableStateOf(classrooms.isEmpty() || (existing != null && selectedRoom == null)) }
    var isManualTopic by remember { mutableStateOf(false) }
    var isManualActivities by remember { mutableStateOf(false) }
    var isManualReflection by remember { mutableStateOf(false) }
    var isManualFollowUp by remember { mutableStateOf(false) }

    val classFocusRequester = remember { FocusRequester() }
    val topicFocusRequester = remember { FocusRequester() }
    val activitiesFocusRequester = remember { FocusRequester() }
    val reflectionFocusRequester = remember { FocusRequester() }
    val followUpFocusRequester = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (existing == null) "Catat Jurnal Mengajar" else "Edit Jurnal Mengajar")
                if (existing == null) {
                    Text(
                        text = "Pilih dari dropdown untuk isi otomatis, atau pilih Lainnya / Isi Manual.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MenuJurnalStart
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 0. Dropdown Pilih Kelas (with Lainnya / Isi Manual)
                if (classrooms.isNotEmpty()) {
                    val classOptions = remember(classrooms) {
                        classrooms.map { "Kelas ${it.name}" } + manualOptionLabel
                    }
                    JournalPresetDropdownButton(
                        label = "Pilih Kelas",
                        selectedDisplay = when {
                            isManualClass -> manualOptionLabel
                            selectedRoom != null -> "Kelas ${selectedRoom?.name}"
                            className.isNotBlank() -> "Kelas $className"
                            else -> "Ketuk untuk pilih kelas..."
                        },
                        options = classOptions,
                        onSelect = { picked ->
                            if (picked == manualOptionLabel) {
                                isManualClass = true
                                selectedRoom = null
                                className = ""
                            } else {
                                val room = classrooms.firstOrNull { "Kelas ${it.name}" == picked }
                                if (room != null) {
                                    isManualClass = false
                                    selectedRoom = room
                                    className = room.name
                                    if (existing == null) {
                                        val schedForRoom = TeacherMotivationAndScheduleHelper.pickMostRelevantScheduleForJournal(
                                            todaySchedules = todaySchedules,
                                            classroomIdFilter = room.id
                                        )?.takeIf { it.classroomId == room.id }
                                        if (schedForRoom != null) {
                                            subject = schedForRoom.subject
                                            period = "${schedForRoom.startTime}–${schedForRoom.endTime}"
                                        } else if (room.subjectFocus.isNotBlank()) {
                                            subject = room.subjectFocus
                                        }
                                    }
                                }
                            }
                        },
                        testTag = "jurnal_classroom_dropdown"
                    )
                }
                if (isManualClass || classrooms.isEmpty()) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Nama Kelas (Isi Manual)") },
                        placeholder = { Text("Contoh: Kelas 5A / Kelas Gabungan") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(classFocusRequester)
                            .testTag("jurnal_manual_class_input")
                    )
                }

                if (existing == null && detectedSchedule != null) {
                    Surface(
                        color = StatusSuccessBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusSuccessFg,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Otomatis dari jadwal: ${detectedSchedule.subject} (${detectedSchedule.startTime}–${detectedSchedule.endTime})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = StatusSuccessFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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
                if (teacherSubjects.isNotEmpty()) {
                    Text(
                        text = if (activeJenjang == JenjangPendidikan.SD && teacherProfile.isGuruKelasSd) {
                            "Mapel Diampu (Guru Kelas SD)"
                        } else {
                            "Mapel Diampu (${activeJenjang.code})"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(teacherSubjects, key = { it }) { mapelOption ->
                            FilterChip(
                                selected = subject.equals(mapelOption, ignoreCase = true),
                                onClick = { subject = mapelOption },
                                label = { Text(mapelOption) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 1. Dropdown Pilih Materi Pokok (Otomatis Isi Kegiatan, Refleksi & Tindak Lanjut + Lainnya / Isi Manual)
                JournalPresetDropdownButton(
                    label = "Pilih Materi Pokok (Isi Otomatis)",
                    selectedDisplay = when {
                        isManualTopic -> manualOptionLabel
                        topic.isNotBlank() -> topic
                        else -> "Ketuk untuk pilih rekomendasi atau isi manual..."
                    },
                    options = topicSuggestions + manualOptionLabel,
                    onSelect = { suggestion ->
                        if (suggestion == manualOptionLabel) {
                            isManualTopic = true
                            topic = ""
                            runCatching { topicFocusRequester.requestFocus() }
                        } else {
                            isManualTopic = false
                            isManualActivities = false
                            isManualReflection = false
                            isManualFollowUp = false
                            applySmartAutofill(suggestion)
                        }
                    },
                    accentHighlight = true,
                    testTag = "jurnal_topic_dropdown"
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Materi Pokok / Tujuan Pembelajaran") },
                    placeholder = { Text("Ketik materi pokok atau pilih dari dropdown di atas") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(topicFocusRequester)
                        .testTag("jurnal_topic_input")
                )

                // 2. Dropdown Pilih Rekomendasi Ringkasan Kegiatan Pembelajaran
                JournalPresetDropdownButton(
                    label = "Pilih Rekomendasi Kegiatan",
                    selectedDisplay = when {
                        isManualActivities -> manualOptionLabel
                        activities.isNotBlank() -> activityStyle.label
                        else -> "Pilih model kegiatan atau isi manual..."
                    },
                    options = SmartJournalAutofill.ActivityStyle.entries.map { it.label } + manualOptionLabel,
                    onSelect = { label ->
                        if (label == manualOptionLabel) {
                            isManualActivities = true
                            activities = ""
                            runCatching { activitiesFocusRequester.requestFocus() }
                        } else {
                            isManualActivities = false
                            val style = SmartJournalAutofill.ActivityStyle.entries.firstOrNull { it.label == label }
                                ?: SmartJournalAutofill.ActivityStyle.DISKUSI_LKPD
                            activityStyle = style
                            val tp = topic.ifBlank { topicSuggestions.firstOrNull() ?: "Materi Pokok Hari Ini" }
                            if (topic.isBlank()) topic = tp
                            activities = SmartJournalAutofill.buildActivities(subject, tp, style)
                        }
                    },
                    testTag = "jurnal_activities_dropdown"
                )
                OutlinedTextField(
                    value = activities,
                    onValueChange = { activities = it },
                    label = { Text("Ringkasan Kegiatan Pembelajaran") },
                    placeholder = { Text("Ketik ringkasan kegiatan pembelajaran secara manual...") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(activitiesFocusRequester)
                        .testTag("jurnal_activities_input")
                )

                // 3. Dropdown Pilih Rekomendasi Refleksi & Hambatan Siswa
                JournalPresetDropdownButton(
                    label = "Pilih Rekomendasi Refleksi",
                    selectedDisplay = when {
                        isManualReflection -> manualOptionLabel
                        reflection.isNotBlank() -> reflectionMood.label
                        else -> "Pilih kondisi refleksi atau isi manual..."
                    },
                    options = SmartJournalAutofill.ReflectionMood.entries.map { it.label } + manualOptionLabel,
                    onSelect = { label ->
                        if (label == manualOptionLabel) {
                            isManualReflection = true
                            reflection = ""
                            runCatching { reflectionFocusRequester.requestFocus() }
                        } else {
                            isManualReflection = false
                            val mood = SmartJournalAutofill.ReflectionMood.entries.firstOrNull { it.label == label }
                                ?: SmartJournalAutofill.ReflectionMood.KONDUSIF
                            reflectionMood = mood
                            val tp = topic.ifBlank { topicSuggestions.firstOrNull() ?: "Materi Pokok Hari Ini" }
                            reflection = SmartJournalAutofill.buildReflection(
                                topic = tp,
                                presentCount = presentText.toIntOrNull() ?: autoPresent,
                                absentCount = absentText.toIntOrNull() ?: autoAbsent,
                                mood = mood
                            )
                        }
                    },
                    testTag = "jurnal_reflection_dropdown"
                )
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { reflection = it },
                    label = { Text("Refleksi & Hambatan Siswa") },
                    placeholder = { Text("Ketik refleksi & hambatan siswa secara manual...") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(reflectionFocusRequester)
                        .testTag("jurnal_reflection_input")
                )

                // 4. Dropdown Pilih Rekomendasi Tindak Lanjut / Pengayaan / Remedial
                JournalPresetDropdownButton(
                    label = "Pilih Rekomendasi Tindak Lanjut",
                    selectedDisplay = when {
                        isManualFollowUp -> manualOptionLabel
                        followUp.isNotBlank() -> followUpPlan.label
                        else -> "Pilih tindak lanjut atau isi manual..."
                    },
                    options = SmartJournalAutofill.FollowUpPlan.entries.map { it.label } + manualOptionLabel,
                    onSelect = { label ->
                        if (label == manualOptionLabel) {
                            isManualFollowUp = true
                            followUp = ""
                            runCatching { followUpFocusRequester.requestFocus() }
                        } else {
                            isManualFollowUp = false
                            val plan = SmartJournalAutofill.FollowUpPlan.entries.firstOrNull { it.label == label }
                                ?: SmartJournalAutofill.FollowUpPlan.PENGAYAAN_REMEDIAL
                            followUpPlan = plan
                            val tp = topic.ifBlank { topicSuggestions.firstOrNull() ?: "Materi Pokok Hari Ini" }
                            followUp = SmartJournalAutofill.buildFollowUp(
                                topic = tp,
                                absentCount = absentText.toIntOrNull() ?: autoAbsent,
                                plan = plan
                            )
                        }
                    },
                    testTag = "jurnal_followup_dropdown"
                )
                OutlinedTextField(
                    value = followUp,
                    onValueChange = { followUp = it },
                    label = { Text("Tindak Lanjut / Pengayaan / Remedial") },
                    placeholder = { Text("Ketik rencana pengayaan / remedial secara manual...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(followUpFocusRequester)
                        .testTag("jurnal_followup_input")
                )

                if (autoPresent + autoAbsent > 0) {
                    Text(
                        text = "✓ Kehadiran terisi otomatis dari Presensi ($autoPresent hadir, $autoAbsent tidak hadir)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StatusSuccessFg
                    )
                }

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
                },
                modifier = Modifier.testTag("jurnal_save_button")
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun JournalPresetDropdownButton(
    label: String,
    selectedDisplay: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    accentHighlight: Boolean = false,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = if (accentHighlight) {
                MenuJurnalStart.copy(alpha = 0.10f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (accentHighlight) {
                    MenuJurnalStart.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (accentHighlight) MenuJurnalStart else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = selectedDisplay,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Buka pilihan $label",
                    tint = if (accentHighlight) MenuJurnalStart else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 240.dp, max = 340.dp)
        ) {
            options.forEach { opt ->
                val isManualChoice = opt.contains("Isi Manual", ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isManualChoice) FontWeight.ExtraBold else FontWeight.Normal
                            ),
                            color = if (isManualChoice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(opt)
                    }
                )
            }
        }
    }
}

private fun formatMonthYearId(yyyyMm: String): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val out = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID"))
        val parsed = parser.parse(yyyyMm)
        if (parsed != null) out.format(parsed) else yyyyMm
    }.getOrDefault(yyyyMm)
}
