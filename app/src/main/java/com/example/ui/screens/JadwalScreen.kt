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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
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
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.TeachingSchedule
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuJadwalEnd
import com.example.ui.theme.MenuJadwalStart
import java.util.Calendar

@Composable
fun JadwalScreen(
    classrooms: List<Classroom>,
    schedules: List<TeachingSchedule>,
    onBack: () -> Unit,
    onSaveSchedule: (String?, String, String, DayOfWeekId, String, String, String, String, String) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val todayDay = remember {
        DayOfWeekId.fromCalendarDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }
    var selectedDay by remember { mutableStateOf(todayDay) }
    var showDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TeachingSchedule?>(null) }

    val daySchedules = remember(schedules, selectedDay) {
        schedules.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startTime }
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
                            text = "Jadwal Mengajar",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "${schedules.size} sesi terjadwal dalam seminggu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MenuJadwalStart,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    SoftIconCircleButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Tambah Jadwal",
                        onClick = {
                            editingItem = null
                            showDialog = true
                        },
                        tint = MenuJadwalStart,
                        modifier = Modifier.testTag("add_jadwal_button")
                    )
                }
            }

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
                                    editingItem = null
                                    showDialog = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                items(daySchedules, key = { it.id }) { item ->
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(listOf(MenuJadwalStart, MenuJadwalEnd)))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = item.startTime,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = item.endTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.subject,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Kelas ${item.classroomName} • ${item.room}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (item.notes.isNotBlank()) {
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                editingItem = item
                                showDialog = true
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Jadwal")
                        }
                        IconButton(onClick = { onDeleteSchedule(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Jadwal")
                        }
                    }
                }
            }
        }
    }
    }

    if (showDialog) {
        ScheduleFormDialog(
            existing = editingItem,
            defaultDay = selectedDay,
            classrooms = classrooms,
            onDismiss = { showDialog = false },
            onConfirm = { classId, className, day, start, end, subject, room, notes ->
                onSaveSchedule(editingItem?.id, classId, className, day, start, end, subject, room, notes)
                showDialog = false
            }
        )
    }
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
