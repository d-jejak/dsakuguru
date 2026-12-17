package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.TeachingJournal
import com.example.ui.TeacherSuiteViewModel
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.MenuJurnalEnd
import com.example.ui.theme.MenuJurnalStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JurnalScreen(
    classrooms: List<Classroom>,
    journals: List<TeachingJournal>,
    attendanceRecords: List<AttendanceRecord>,
    selectedClassroomId: String?,
    onSelectClassroom: (String?) -> Unit,
    onBack: () -> Unit,
    onSaveJournal: (String?, String, String, String, String, String, String, String, String, String, Int, Int) -> Unit,
    onDeleteJournal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showDialog by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<TeachingJournal?>(null) }

    val filteredJournals = remember(journals, selectedClassroomId) {
        if (selectedClassroomId == null) journals
        else journals.filter { it.classroomId == selectedClassroomId }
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
                            text = "${journals.size} catatan pembelajaran tercatat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuJurnalStart,
                            fontWeight = FontWeight.SemiBold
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
                        Text("Belum Ada Jurnal Mengajar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Catat materi pokok, kegiatan kelas, refleksi, dan tindak lanjut setiap sesi mengajar.",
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
                            IconButton(onClick = { onDeleteJournal(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Jurnal")
                            }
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
            onConfirm = { classId, className, date, period, subject, topic, act, refl, follow, pres, abs ->
                onSaveJournal(editingJournal?.id, classId, className, date, period, subject, topic, act, refl, follow, pres, abs)
                showDialog = false
            }
        )
    }
}

@Composable
private fun JournalFormDialog(
    existing: TeachingJournal?,
    classrooms: List<Classroom>,
    attendanceRecords: List<AttendanceRecord>,
    defaultClassroomId: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String, String, Int, Int) -> Unit
) {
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
            }
        },
        confirmButton = {
            Button(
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
                        absentText.toIntOrNull() ?: 0
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
