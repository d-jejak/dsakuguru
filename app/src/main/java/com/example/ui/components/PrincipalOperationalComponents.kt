package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PrincipalTeacherSummary
import com.example.model.SchoolAttendanceCounts
import com.example.model.SchoolInternalNotice
import com.example.model.SchoolTeacherLeave
import com.example.model.TeacherLeaveStatus
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrincipalAttendanceAggregateCard(counts: SchoolAttendanceCounts) {
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Rekap Kehadiran Siswa Hari Ini (Agregat)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = if (counts.total > 0) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (counts.total > 0) "${counts.presentPercent}% Hadir" else "Belum Ada Data",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (counts.total > 0) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AttChip("Hadir", counts.hadir, StatusSuccessBg, StatusSuccessFg, Modifier.weight(1f))
            AttChip("Sakit", counts.sakit, StatusWarningBg, StatusWarningFg, Modifier.weight(1f))
            AttChip("Izin", counts.izin, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            AttChip("Alpa", counts.alpa, StatusErrorBg, StatusErrorFg, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Hanya menampilkan angka gabungan seluruh kelas tanpa nama atau identitas pribadi siswa.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AttChip(label: String, value: Int, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(color = bg, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrincipalLeaveCard(
    leave: SchoolTeacherLeave,
    substituteTeacher: PrincipalTeacherSummary?,
    onAssignSubstitute: () -> Unit,
    onAcknowledge: () -> Unit,
    onWhatsAppSubstitute: () -> Unit
) {
    val isReplaced = leave.status == TeacherLeaveStatus.DIGANTIKAN && leave.substituteName.isNotBlank()
    val badgeBg = when (leave.status) {
        TeacherLeaveStatus.DIGANTIKAN -> StatusSuccessBg
        TeacherLeaveStatus.DIKETAHUI -> MaterialTheme.colorScheme.primaryContainer
        TeacherLeaveStatus.MENUNGGU -> StatusWarningBg
    }
    val badgeFg = when (leave.status) {
        TeacherLeaveStatus.DIGANTIKAN -> StatusSuccessFg
        TeacherLeaveStatus.DIKETAHUI -> MaterialTheme.colorScheme.primary
        TeacherLeaveStatus.MENUNGGU -> StatusWarningFg
    }

    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = badgeFg, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${leave.fullName} • ${leave.type.label}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${leave.dateIso}${if (leave.subjectsSummary.isNotBlank()) " • ${leave.subjectsSummary}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = leave.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (leave.note.isNotBlank()) {
                Text(
                    text = "Keterangan: ${leave.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (leave.affectedSchedules.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Kelas / Jam Terdampak (${leave.affectedSchedules.size} sesi):",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        leave.affectedSchedules.forEach { s ->
                            Text(
                                text = "• ${s.startTime}–${s.endTime} • Kls ${s.classroomName} (${s.subject})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (leave.affectedClasses.isNotEmpty()) {
                Text(
                    text = "Kelas terdampak: ${leave.affectedClasses.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isReplaced) {
                Surface(color = StatusSuccessBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "✓ Pengganti (Inval): ${leave.substituteName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccessFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onAssignSubstitute,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("assign_substitute_${leave.id}")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isReplaced) "Ubah Pengganti" else "Tugaskan Pengganti (Inval)", fontWeight = FontWeight.Bold)
                }
                if (leave.status == TeacherLeaveStatus.MENUNGGU) {
                    OutlinedButton(
                        onClick = onAcknowledge,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tandai Diketahui")
                    }
                }
                if (isReplaced && substituteTeacher?.whatsappNumber?.isNotBlank() == true) {
                    OutlinedButton(
                        onClick = onWhatsAppSubstitute,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_substitute_${leave.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = StatusSuccessFg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kirim WA Pengganti", color = StatusSuccessFg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AssignSubstituteDialog(
    leave: SchoolTeacherLeave,
    recommendedFree: List<PrincipalTeacherSummary>,
    allOtherTeachers: List<PrincipalTeacherSummary>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onPick: (PrincipalTeacherSummary) -> Unit
) {
    val recommendedIds = remember(recommendedFree) { recommendedFree.map { it.userId }.toSet() }
    val others = remember(allOtherTeachers, recommendedIds) {
        allOtherTeachers.filterNot { it.userId in recommendedIds }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Pilih Guru Pengganti (Inval)", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Menggantikan ${leave.fullName} (${leave.type.label}, ${leave.dateIso}). Guru tanpa bentrok jadwal ditampilkan paling atas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isSaving) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Menyimpan penugasan inval...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (recommendedFree.isNotEmpty()) {
                    Text(
                        text = "Rekomendasi Jam Kosong (${recommendedFree.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccessFg
                    )
                    recommendedFree.forEach { t ->
                        SubstituteCandidateRow(teacher = t, isFree = true, enabled = !isSaving) { onPick(t) }
                    }
                }
                if (others.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Guru Lainnya (${others.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    others.forEach { t ->
                        SubstituteCandidateRow(teacher = t, isFree = false, enabled = !isSaving) { onPick(t) }
                    }
                }
                if (recommendedFree.isEmpty() && others.isEmpty()) {
                    Text(
                        text = "Belum ada guru lain yang terdata di NPSN ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun SubstituteCandidateRow(
    teacher: PrincipalTeacherSummary,
    isFree: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isFree) StatusSuccessBg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, (if (isFree) StatusSuccessFg else MaterialTheme.colorScheme.outlineVariant).copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = teacher.fullName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = teacher.subjectsSummary.ifBlank { "Guru" } +
                        if (teacher.whatsappNumber.isNotBlank()) " • WA Tersedia" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = if (isFree) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isFree) "Bebas" else "Bentrok",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isFree) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun PrincipalNoticeComposerCard(
    isPublishing: Boolean,
    onPublish: (title: String, message: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Kirim Pengumuman / Disposisi Sekolah",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Hanya tampil di Beranda guru yang memiliki kode NPSN sama. Status sudah dibaca oleh guru akan terhitung otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text("Judul Pengumuman") },
                placeholder = { Text("Contoh: Rapat Dewan Guru Jumat 13.00") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("principal_notice_title_input")
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(1000) },
                label = { Text("Isi Instruksi / Disposisi") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("principal_notice_message_input")
            )
            Button(
                onClick = {
                    val t = title.trim()
                    val m = message.trim()
                    if (t.isNotBlank() && m.isNotBlank()) {
                        onPublish(t, m)
                        title = ""
                        message = ""
                    }
                },
                enabled = !isPublishing && title.isNotBlank() && message.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("principal_publish_notice_button")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Terbitkan ke Guru Satu NPSN", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PrincipalNoticeHistoryCard(
    notice: SchoolInternalNotice,
    totalTeachers: Int
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = StatusSuccessBg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${notice.readBy.size}/${maxOf(totalTeachers, notice.readBy.size)} dibaca",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccessFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = notice.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (notice.createdAtMs > 0L) dateFmt.format(Date(notice.createdAtMs)) else "-",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
