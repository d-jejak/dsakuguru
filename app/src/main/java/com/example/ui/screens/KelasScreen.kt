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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Classroom
import com.example.model.JenjangPendidikan
import com.example.model.Student
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuKelasEnd
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.MenuSiswaStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.util.ParentWhatsAppHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KelasScreen(
    classrooms: List<Classroom>,
    students: List<Student>,
    defaultTeacherName: String,
    defaultAcademicYear: String,
    onBack: () -> Unit,
    onSaveClassroom: (String?, String, JenjangPendidikan, String, String, String, String, String) -> Unit,
    onDeleteClassroom: (String) -> Unit,
    onOpenStudents: (String) -> Unit,
    onOpenAttendance: (String) -> Unit,
    onOpenAssessments: (String) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var showDialog by remember { mutableStateOf(false) }
    var editingClassroom by remember { mutableStateOf<Classroom?>(null) }
    var actionTargetClassroom by remember { mutableStateOf<Classroom?>(null) }

    val studentCountByClass = remember(students) {
        students.groupingBy { it.classroomId }.eachCount()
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
                        tint = MenuKelasStart,
                        modifier = Modifier.testTag("kelas_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kelola Kelas",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "${classrooms.size} kelas • ${students.size} siswa terdaftar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuKelasStart,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    SoftIconCircleButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Tambah Kelas",
                        onClick = {
                            editingClassroom = null
                            showDialog = true
                        },
                        tint = MenuKelasStart,
                        modifier = Modifier.testTag("add_kelas_button")
                    )
                }
            }

        if (classrooms.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(MenuKelasStart, MenuKelasEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Class,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum Ada Data Kelas",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tambahkan kelas yang Anda ampu (misal: 4A, 5B, 7A, 8C) untuk mengelola siswa, presensi, jurnal, dan penilaian.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        SoftGlowingPillButton(
                            text = "Tambah Kelas Pertama",
                            icon = Icons.Rounded.Add,
                            gradientStart = MenuKelasStart,
                            gradientEnd = MenuKelasEnd,
                            onClick = {
                                editingClassroom = null
                                showDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_add_kelas_button")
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
                        .testTag("kelas_slim_list")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        classrooms.forEachIndexed { idx, room ->
                            val count = studentCountByClass[room.id] ?: 0
                            val hasWaGroup = ParentWhatsAppHelper.normalizeWhatsAppGroupLink(room.waGroupLink) != null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 62.dp)
                                    .clickable { actionTargetClassroom = room }
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                    .testTag("kelas_row_${room.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(MenuKelasStart, MenuKelasEnd))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = room.name.take(3),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.width(11.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Kelas ${room.name}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = room.jenjang.code,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                        if (hasWaGroup) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forum,
                                                contentDescription = "Grup WA Terhubung",
                                                tint = StatusSuccessFg,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${room.subjectFocus} • TA ${room.academicYear}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = GoldAccent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$count siswa",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GoldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { actionTargetClassroom = room },
                                    modifier = Modifier.testTag("kelas_more_${room.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Aksi Kelas ${room.name}",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (idx < classrooms.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 61.dp, end = 12.dp),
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

    actionTargetClassroom?.let { room ->
        val count = studentCountByClass[room.id] ?: 0
        val hasWaGroup = ParentWhatsAppHelper.normalizeWhatsAppGroupLink(room.waGroupLink) != null
        AlertDialog(
            onDismissRequest = { actionTargetClassroom = null },
            title = {
                Column {
                    Text("Kelas ${room.name}", fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "${room.jenjang.code} • ${room.gradeLevel} • $count siswa • ${room.homeroomTeacher}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ColorfulClassActionPill(
                            label = "Data Siswa",
                            icon = Icons.Rounded.Groups,
                            accentColor = MenuSiswaStart,
                            onClick = {
                                actionTargetClassroom = null
                                onOpenStudents(room.id)
                            }
                        )
                        ColorfulClassActionPill(
                            label = "Presensi",
                            icon = Icons.Rounded.FactCheck,
                            accentColor = MenuPresensiStart,
                            onClick = {
                                actionTargetClassroom = null
                                onOpenAttendance(room.id)
                            }
                        )
                        ColorfulClassActionPill(
                            label = "Penilaian",
                            icon = Icons.Rounded.Grading,
                            accentColor = MenuNilaiStart,
                            onClick = {
                                actionTargetClassroom = null
                                onOpenAssessments(room.id)
                            }
                        )
                        if (hasWaGroup) {
                            ColorfulClassActionPill(
                                label = "Grup WA",
                                icon = Icons.Rounded.Forum,
                                accentColor = StatusSuccessFg,
                                onClick = {
                                    actionTargetClassroom = null
                                    ParentWhatsAppHelper.openWhatsAppGroupOnly(context, room.waGroupLink)
                                        .onFailure { err ->
                                            onNotify(err.message ?: "Gagal membuka Grup WA.")
                                        }
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                actionTargetClassroom = null
                                editingClassroom = room
                                showDialog = true
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = {
                                actionTargetClassroom = null
                                onDeleteClassroom(room.id)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hapus")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetClassroom = null }) { Text("Tutup") }
            }
        )
    }

    if (showDialog) {
        ClassroomFormDialog(
            existing = editingClassroom,
            defaultTeacherName = defaultTeacherName,
            defaultAcademicYear = defaultAcademicYear,
            onDismiss = { showDialog = false },
            onConfirm = { name, jenjang, grade, subject, year, teacher, waGroupLink ->
                onSaveClassroom(editingClassroom?.id, name, jenjang, grade, subject, year, teacher, waGroupLink)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ClassroomFormDialog(
    existing: Classroom?,
    defaultTeacherName: String,
    defaultAcademicYear: String,
    onDismiss: () -> Unit,
    onConfirm: (String, JenjangPendidikan, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var jenjang by remember { mutableStateOf(existing?.jenjang ?: JenjangPendidikan.SD) }
    var grade by remember { mutableStateOf(existing?.gradeLevel ?: "Kelas 4") }
    var subject by remember { mutableStateOf(existing?.subjectFocus ?: "Guru Kelas") }
    var year by remember { mutableStateOf(existing?.academicYear ?: defaultAcademicYear) }
    var teacher by remember { mutableStateOf(existing?.homeroomTeacher ?: defaultTeacherName) }
    var waGroupLink by remember { mutableStateOf(existing?.waGroupLink ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Kelas Baru" else "Edit Kelas") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftSegmentedControl(
                    items = JenjangPendidikan.entries,
                    selectedItem = jenjang,
                    labelProvider = { it.label },
                    onSelect = {
                        jenjang = it
                        if (existing == null) {
                            grade = when (it) {
                                JenjangPendidikan.SD -> "Kelas 4"
                                JenjangPendidikan.SMP -> "Kelas 7"
                                JenjangPendidikan.SMA, JenjangPendidikan.SMK -> "Kelas 10"
                            }
                        }
                    }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kelas (cth: 4A / 7B / 10 TKJ 1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("Tingkat (cth: Kelas 4 / Kelas 7)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mapel / Fokus Ampu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Nama Wali / Guru Pengampu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it },
                    label = { Text("Tahun Ajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = waGroupLink,
                    onValueChange = { waGroupLink = it },
                    label = { Text("Link Grup WA Orang Tua (Opsional)") },
                    placeholder = { Text("https://chat.whatsapp.com/...") },
                    supportingText = {
                        Text("Tempel tautan undangan Grup WA kelas agar rekap presensi cepat dibuka ke grup.")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kelas_wa_group_link_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedOrRaw = ParentWhatsAppHelper.normalizeWhatsAppGroupLink(waGroupLink)
                        ?: waGroupLink.trim()
                    onConfirm(name, jenjang, grade, subject, year, teacher, normalizedOrRaw)
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ColorfulClassActionPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}
