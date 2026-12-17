package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.model.Classroom
import com.example.model.Student
import com.example.ui.components.BulkImportStudentsDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuSiswaEnd
import com.example.ui.theme.MenuSiswaStart
import com.example.util.ImportedStudentRow

@Composable
fun SiswaScreen(
    classrooms: List<Classroom>,
    students: List<Student>,
    selectedClassroomId: String?,
    onSelectClassroom: (String?) -> Unit,
    onBack: () -> Unit,
    onOpenKelas: () -> Unit,
    onSaveStudent: (String?, String, String, String, String, String, String) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onImportStudents: (String, List<ImportedStudentRow>) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    val activeClassroomId = selectedClassroomId ?: classrooms.firstOrNull()?.id
    val classroomNameMap = remember(classrooms) { classrooms.associate { it.id to it.name } }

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
                items(filtered, key = { it.id }) { student ->
                    val avatarAccent = if (student.gender == "P") MenuNilaiStart else MenuSiswaStart
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(avatarAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = student.gender,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = avatarAccent
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.fullName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "NISN: ${student.nisn} • Kelas ${classroomNameMap[student.classroomId] ?: "-"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (student.parentPhone.isNotBlank()) {
                                    Text(
                                        text = "Kontak Ortu: ${student.parentPhone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MenuSiswaStart,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingStudent = student
                                    showDialog = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Siswa")
                            }
                            IconButton(onClick = { onDeleteStudent(student.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Siswa")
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
                    label = { Text("No. HP Orang Tua (Opsional)") },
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
