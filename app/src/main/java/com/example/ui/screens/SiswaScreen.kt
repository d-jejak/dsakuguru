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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BkBidangLayanan
import com.example.model.BkFollowUpStatus
import com.example.model.BkNoteTagHelper
import com.example.model.Classroom
import com.example.model.Student
import com.example.model.StudentDevelopmentNote
import com.example.model.StudentNoteCategory
import com.example.model.TeacherProfile
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.components.BulkImportStudentsDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuSiswaEnd
import com.example.ui.theme.MenuSiswaStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.ImportedStudentRow
import com.example.util.ParentWaTemplate
import com.example.util.ParentWhatsAppHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiswaScreen(
    classrooms: List<Classroom>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord> = emptyList(),
    studentNotes: List<StudentDevelopmentNote> = emptyList(),
    teacherProfile: TeacherProfile = TeacherProfile(),
    isBkTeacher: Boolean = false,
    selectedClassroomId: String?,
    onSelectClassroom: (String?) -> Unit,
    onBack: () -> Unit,
    onOpenKelas: () -> Unit,
    onSaveStudent: (String?, String, String, String, String, String, String) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onSaveStudentNote: (String?, String, String, String, StudentNoteCategory, String, String, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteStudentNote: (String) -> Unit = {},
    onImportStudents: (String, List<ImportedStudentRow>) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var whatsAppTargetStudent by remember { mutableStateOf<Student?>(null) }
    var notesTargetStudent by remember { mutableStateOf<Student?>(null) }

    val activeClassroomId = selectedClassroomId ?: classrooms.firstOrNull()?.id
    val classroomNameMap = remember(classrooms) { classrooms.associate { it.id to it.name } }
    val notesByStudent = remember(studentNotes) { studentNotes.groupBy { it.studentId } }

    val filtered = remember(students, activeClassroomId, searchQuery) {
        val q = searchQuery.trim().lowercase()
        students.filter { student ->
            val matchClass = activeClassroomId == null || student.classroomId == activeClassroomId
            val matchQuery = q.isEmpty() ||
                student.fullName.lowercase().contains(q) ||
                student.nisn.lowercase().contains(q)
            matchClass && matchQuery
        }
    }

    val maleCount = filtered.count { it.gender == "L" }
    val femaleCount = filtered.count { it.gender == "P" }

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
                        tint = MenuSiswaStart,
                        modifier = Modifier.testTag("siswa_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Data Siswa",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "${filtered.size} siswa • L: $maleCount | P: $femaleCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuSiswaStart,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (classrooms.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftIconCircleButton(
                                icon = Icons.Rounded.UploadFile,
                                contentDescription = "Import Siswa Excel / CSV",
                                onClick = { showBulkImportDialog = true },
                                tint = MenuSiswaStart,
                                modifier = Modifier.testTag("import_siswa_excel_button")
                            )
                            SoftIconCircleButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Tambah Siswa",
                                onClick = {
                                    editingStudent = null
                                    showDialog = true
                                },
                                tint = MenuSiswaStart,
                                modifier = Modifier.testTag("add_siswa_button")
                            )
                        }
                    }
                }
            }

            if (classrooms.isEmpty()) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(MenuSiswaStart, MenuSiswaEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Buat Kelas Terlebih Dahulu", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tambahkan minimal 1 kelas sebelum menginput data siswa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SoftGlowingPillButton(
                                text = "Buka Kelola Kelas",
                                icon = Icons.Rounded.Add,
                                gradientStart = MenuSiswaStart,
                                gradientEnd = MenuSiswaEnd,
                                onClick = onOpenKelas,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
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

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nama siswa atau NISN...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isBkTeacher && studentNotes.isNotEmpty()) {
                    item {
                        val domainCounts = remember(studentNotes) {
                            studentNotes
                                .mapNotNull { BkNoteTagHelper.parse(it.followUp).bidang }
                                .groupingBy { it }
                                .eachCount()
                        }
                        if (domainCounts.isNotEmpty()) {
                            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Text(
                                    text = "Rekap 4 Bidang Layanan BK",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BkBidangLayanan.entries.forEach { b ->
                                        val count = domainCounts[b] ?: 0
                                        Surface(
                                            color = if (count > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "${b.label}: $count",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text("Belum ada siswa di kelas ini.", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.height(12.dp))
                                SoftGlowingPillButton(
                                    text = "Tambah Siswa Baru",
                                    icon = Icons.Rounded.Add,
                                    gradientStart = MenuSiswaStart,
                                    gradientEnd = MenuSiswaEnd,
                                    onClick = {
                                        editingStudent = null
                                        showDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showBulkImportDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("empty_import_siswa_excel_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Import Massal dari Excel / CSV")
                                }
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
                                .testTag("siswa_slim_list")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                filtered.forEachIndexed { idx, student ->
                                    val avatarAccent = if (student.gender == "P") MenuNilaiStart else MenuSiswaStart
                                    val myNotes = notesByStudent[student.id].orEmpty()
                                    val hasPhone = ParentWhatsAppHelper.normalizeIndonesiaPhone(student.parentPhone) != null
                                    var rowMenuExpanded by remember(student.id) { mutableStateOf(false) }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 58.dp)
                                            .clickable { notesTargetStudent = student }
                                            .padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
                                            .testTag("siswa_row_${student.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(avatarAccent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = student.gender,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = avatarAccent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idx + 1}. ${student.fullName}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("NISN ${student.nisn}")
                                                    if (student.parentPhone.isNotBlank()) append(" • WA")
                                                    if (myNotes.isNotEmpty()) append(" • ${myNotes.size} catatan")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (hasPhone) {
                                                    whatsAppTargetStudent = student
                                                } else {
                                                    onNotify("Nomor HP orang tua ${student.fullName} belum diisi. Silakan lengkapi dulu.")
                                                    editingStudent = student
                                                    showDialog = true
                                                }
                                            },
                                            modifier = Modifier.testTag("wa_parent_button_${student.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                                contentDescription = if (hasPhone) "WA Orang Tua ${student.fullName}" else "Isi Nomor WA Orang Tua",
                                                tint = if (hasPhone) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { rowMenuExpanded = true },
                                                modifier = Modifier.testTag("student_notes_button_${student.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = "Aksi Siswa ${student.fullName}",
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = rowMenuExpanded,
                                                onDismissRequest = { rowMenuExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(if (myNotes.isEmpty()) "Catatan Siswa" else "Catatan Siswa (${myNotes.size})") },
                                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, tint = MenuSiswaStart, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        rowMenuExpanded = false
                                                        notesTargetStudent = student
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Edit Biodata") },
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        rowMenuExpanded = false
                                                        editingStudent = student
                                                        showDialog = true
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Hapus Siswa", color = StatusErrorFg) },
                                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusErrorFg, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        rowMenuExpanded = false
                                                        onDeleteStudent(student.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    if (idx < filtered.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 56.dp, end = 12.dp),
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

    if (showDialog && activeClassroomId != null) {
        StudentFormDialog(
            existing = editingStudent,
            classroomId = editingStudent?.classroomId ?: activeClassroomId,
            onDismiss = { showDialog = false },
            onConfirm = { classId, nisn, fullName, gender, phone, notes ->
                onSaveStudent(editingStudent?.id, classId, nisn, fullName, gender, phone, notes)
                showDialog = false
            }
        )
    }

    if (showBulkImportDialog) {
        BulkImportStudentsDialog(
            classrooms = classrooms,
            initialClassroomId = activeClassroomId,
            onDismiss = { showBulkImportDialog = false },
            onImportConfirmed = onImportStudents,
            onNotify = onNotify
        )
    }

    whatsAppTargetStudent?.let { target ->
        val studentAttendance = remember(target.id, attendanceRecords) {
            attendanceRecords.filter { it.studentId == target.id }
        }
        val latestNote = remember(target.id, studentNotes) {
            studentNotes.firstOrNull { it.studentId == target.id }
        }
        ParentWhatsAppDialog(
            student = target,
            classroomName = classroomNameMap[target.classroomId] ?: "-",
            teacherProfile = teacherProfile,
            hadirCount = studentAttendance.count { it.status == AttendanceStatus.HADIR },
            sakitCount = studentAttendance.count { it.status == AttendanceStatus.SAKIT },
            izinCount = studentAttendance.count { it.status == AttendanceStatus.IZIN },
            alpaCount = studentAttendance.count { it.status == AttendanceStatus.ALPA },
            latestNote = latestNote,
            onDismiss = { whatsAppTargetStudent = null },
            onSend = { message ->
                val res = ParentWhatsAppHelper.openWhatsApp(context, target.parentPhone, message)
                res.onSuccess {
                    whatsAppTargetStudent = null
                }.onFailure { err ->
                    onNotify(err.message ?: "Gagal membuka WhatsApp.")
                }
            }
        )
    }

    notesTargetStudent?.let { target ->
        val myNotes = notesByStudent[target.id].orEmpty()
        StudentDevelopmentNotesDialog(
            student = target,
            classroomName = classroomNameMap[target.classroomId] ?: "-",
            notes = myNotes,
            isBkTeacher = isBkTeacher,
            teacherProfile = teacherProfile,
            onDismiss = { notesTargetStudent = null },
            onAddNote = { dateIso, category, title, content, followUp ->
                onSaveStudentNote(
                    null,
                    target.id,
                    target.classroomId,
                    dateIso,
                    category,
                    title,
                    content,
                    followUp
                )
            },
            onDeleteNote = onDeleteStudentNote,
            onShareNoteWhatsApp = { note ->
                val cleanNote = note.copy(followUp = BkNoteTagHelper.strip(note.followUp))
                val msg = ParentWhatsAppHelper.buildNoteShareMessage(
                    student = target,
                    classroomName = classroomNameMap[target.classroomId] ?: "-",
                    teacherProfile = teacherProfile,
                    note = cleanNote
                )
                val res = ParentWhatsAppHelper.openWhatsApp(context, target.parentPhone, msg)
                res.onFailure { err ->
                    onNotify(err.message ?: "Isi nomor WhatsApp orang tua terlebih dahulu.")
                }
            },
            onNotify = onNotify
        )
    }
}

@Composable
private fun ParentWhatsAppDialog(
    student: Student,
    classroomName: String,
    teacherProfile: TeacherProfile,
    hadirCount: Int,
    sakitCount: Int,
    izinCount: Int,
    alpaCount: Int,
    latestNote: StudentDevelopmentNote?,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var selectedTemplate by remember { mutableStateOf(ParentWaTemplate.ATTENDANCE_SUMMARY) }
    var messageText by remember(selectedTemplate, student.id) {
        mutableStateOf(
            ParentWhatsAppHelper.buildTemplateMessage(
                template = selectedTemplate,
                student = student,
                classroomName = classroomName,
                teacherProfile = teacherProfile,
                hadirCount = hadirCount,
                sakitCount = sakitCount,
                izinCount = izinCount,
                alpaCount = alpaCount,
                latestNote = latestNote
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hubungi Orang Tua via WhatsApp") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = StatusSuccessBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${student.fullName} (Kelas $classroomName)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = StatusSuccessFg
                        )
                        Text(
                            text = "Tujuan WA: ${student.parentPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusSuccessFg
                        )
                    }
                }
                Text(
                    text = "Pilih Template Pesan:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ParentWaTemplate.entries) { tpl ->
                        FilterChip(
                            selected = selectedTemplate == tpl,
                            onClick = { selectedTemplate = tpl },
                            label = { Text(tpl.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    label = { Text("Isi Pesan (dapat disesuaikan)") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(messageText) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusSuccessFg,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_send_wa_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka WhatsApp")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentDevelopmentNotesDialog(
    student: Student,
    classroomName: String,
    notes: List<StudentDevelopmentNote>,
    isBkTeacher: Boolean = false,
    teacherProfile: TeacherProfile = TeacherProfile(),
    onDismiss: () -> Unit,
    onAddNote: (String, StudentNoteCategory, String, String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onShareNoteWhatsApp: (StudentDevelopmentNote) -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val today = remember { TeacherSuiteViewModel.todayIso() }
    var showAddForm by remember { mutableStateOf(notes.isEmpty()) }
    var category by remember { mutableStateOf(if (isBkTeacher) StudentNoteCategory.KONSELING else StudentNoteCategory.AKADEMIK) }
    var bkBidang by remember { mutableStateOf(BkBidangLayanan.PRIBADI) }
    var bkStatus by remember { mutableStateOf(BkFollowUpStatus.BARU) }
    var dateIso by remember { mutableStateOf(today) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var followUp by remember { mutableStateOf("") }

    val buildParentCallLetter = {
        val school = teacherProfile.namaSekolah.ifBlank { "Sekolah" }
        val teacher = teacherProfile.namaGuru.ifBlank { "Guru Bimbingan & Konseling" }
        buildString {
            appendLine("*SURAT PANGGILAN ORANG TUA / WALI*")
            appendLine("Satuan Pendidikan : $school")
            appendLine("Tanggal : $today")
            appendLine()
            appendLine("Yth. Bapak/Ibu Orang Tua / Wali dari:")
            appendLine("• Nama Siswa : *${student.fullName}*")
            appendLine("• Kelas      : $classroomName")
            if (student.nisn.isNotBlank()) appendLine("• NISN       : ${student.nisn}")
            appendLine()
            appendLine("Dengan hormat, melalui pesan ini kami mengundang Bapak/Ibu untuk hadir di Ruang Bimbingan & Konseling (BK) $school guna berdiskusi dan menyinergikan pendampingan perkembangan belajar serta perilaku ananda.")
            appendLine()
            appendLine("Mohon konfirmasi waktu kehadiran Bapak/Ibu yang sesuai. Atas perhatian dan kerja samanya, kami ucapkan terima kasih.")
            appendLine()
            appendLine("Hormat kami,")
            append("$teacher (Guru BK)")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (isBkTeacher) "Catatan & Kasus Layanan BK" else "Catatan Perkembangan")
                Text(
                    text = "${student.fullName} • Kelas $classroomName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showAddForm = !showAddForm },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_add_student_note_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showAddForm) "Sembunyikan Form Tambah" else "Tambah Catatan Baru")
                }

                if (isBkTeacher) {
                    OutlinedButton(
                        onClick = {
                            val letter = buildParentCallLetter()
                            ParentWhatsAppHelper.copyToClipboard(context, "Surat Panggilan Ortu", letter)
                            if (student.parentPhone.isNotBlank()) {
                                ParentWhatsAppHelper.openWhatsApp(context, student.parentPhone, letter)
                                    .onFailure { onNotify("Draf surat disalin ke clipboard.") }
                            } else {
                                onNotify("Draf Surat Panggilan Orang Tua disalin ke clipboard.")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("bk_parent_call_letter_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = StatusSuccessFg, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (student.parentPhone.isNotBlank()) "Surat Panggilan Ortu (WA / Salin)" else "Salin Draf Surat Panggilan Ortu",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (showAddForm) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StudentNoteCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat.label) }
                                    )
                                }
                            }
                            if (isBkTeacher || category == StudentNoteCategory.KONSELING) {
                                Text(
                                    text = "Bidang Layanan BK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BkBidangLayanan.entries.forEach { b ->
                                        FilterChip(
                                            selected = bkBidang == b,
                                            onClick = { bkBidang = b },
                                            label = { Text(b.label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Status Tindak Lanjut",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BkFollowUpStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = bkStatus == st,
                                            onClick = { bkStatus = st },
                                            label = { Text(st.label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = dateIso,
                                onValueChange = { dateIso = it },
                                label = { Text("Tanggal (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Judul / Ringkasan") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = content,
                                onValueChange = { content = it },
                                label = { Text("Uraian Perkembangan / Kejadian") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = followUp,
                                onValueChange = { followUp = it },
                                label = { Text("Tindak Lanjut / Pendampingan (Opsional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val encodedFollowUp = if (isBkTeacher || category == StudentNoteCategory.KONSELING) {
                                        BkNoteTagHelper.encode(bkBidang, bkStatus, followUp)
                                    } else {
                                        followUp
                                    }
                                    onAddNote(dateIso, category, title, content, encodedFollowUp)
                                    title = ""
                                    content = ""
                                    followUp = ""
                                    showAddForm = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_student_note_button")
                            ) {
                                Text("Simpan Catatan")
                            }
                        }
                    }
                }

                if (notes.isEmpty()) {
                    Text(
                        text = "Belum ada catatan prestasi, sikap, akademik, atau konseling untuk siswa ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    HorizontalDivider()
                    notes.forEach { note ->
                        val parsedMeta = BkNoteTagHelper.parse(note.followUp)
                        val (bg, fg) = when (note.category) {
                            StudentNoteCategory.PRESTASI -> StatusSuccessBg to StatusSuccessFg
                            StudentNoteCategory.SIKAP -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                            StudentNoteCategory.AKADEMIK -> StatusWarningBg to StatusWarningFg
                            StudentNoteCategory.KONSELING -> StatusErrorBg to StatusErrorFg
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(color = bg, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "${note.category.label} • ${note.dateIso}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onShareNoteWhatsApp(note) }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Chat,
                                            contentDescription = "Kirim Catatan ke WA Orang Tua",
                                            tint = StatusSuccessFg
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus Catatan"
                                        )
                                    }
                                }
                                if (parsedMeta.bidang != null || parsedMeta.status != null) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        parsedMeta.bidang?.let { b ->
                                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                                                Text(
                                                    text = "Bidang: ${b.label}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        parsedMeta.status?.let { st ->
                                            val (sBg, sFg) = when (st) {
                                                BkFollowUpStatus.SELESAI -> StatusSuccessBg to StatusSuccessFg
                                                BkFollowUpStatus.HOME_VISIT -> StatusErrorBg to StatusErrorFg
                                                BkFollowUpStatus.PROSES -> StatusWarningBg to StatusWarningFg
                                                BkFollowUpStatus.BARU -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            Surface(color = sBg, shape = RoundedCornerShape(50)) {
                                                Text(
                                                    text = st.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = sFg,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (note.content.isNotBlank()) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (parsedMeta.cleanFollowUp.isNotBlank()) {
                                    Text(
                                        text = "Tindak lanjut: ${parsedMeta.cleanFollowUp}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Selesai") }
        }
    )
}

@Composable
private fun StudentFormDialog(
    existing: Student?,
    classroomId: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var nisn by remember { mutableStateOf(existing?.nisn ?: "") }
    var gender by remember { mutableStateOf(existing?.gender ?: "L") }
    var phone by remember { mutableStateOf(existing?.parentPhone ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Siswa Baru" else "Edit Data Siswa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nama Lengkap Siswa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nisn,
                    onValueChange = { nisn = it },
                    label = { Text("NIS / NISN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SoftSegmentedControl(
                    items = listOf("L", "P"),
                    selectedItem = gender,
                    labelProvider = { if (it == "L") "Laki-laki" else "Perempuan" },
                    onSelect = { gender = it }
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("No. WA / HP Orang Tua (08...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Khusus (Opsional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(classroomId, nisn, fullName, gender, phone, notes) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
