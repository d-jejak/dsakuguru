package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Classroom
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.StudentRaporNarrative
import kotlin.math.roundToInt

/**
 * Adds the Kurikulum Merdeka Automatic Rapor Competency Description items into PenilaianScreen's LazyColumn.
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.raporNarrativeSectionItems(
    activeClassroom: Classroom?,
    availableSubjects: List<String>,
    selectedSubjectFilter: String?,
    onSelectSubjectFilter: (String?) -> Unit,
    narratives: List<StudentRaporNarrative>,
    customNarratives: Map<String, String>,
    onCopyNarrative: (StudentRaporNarrative, String) -> Unit,
    onEditNarrative: (StudentRaporNarrative, String) -> Unit,
    onShareWhatsApp: (StudentRaporNarrative, String) -> Unit,
    onOpenExportDialog: () -> Unit
) {
    if (availableSubjects.size > 1) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSubjectFilter == null,
                        onClick = { onSelectSubjectFilter(null) },
                        label = { Text("Semua Mapel") }
                    )
                }
                items(availableSubjects, key = { it }) { subj ->
                    FilterChip(
                        selected = selectedSubjectFilter.equals(subj, ignoreCase = true),
                        onClick = { onSelectSubjectFilter(subj) },
                        label = { Text(subj) }
                    )
                }
            }
        }
    }

    // Summary & Export Action Card
    item {
        val gradedCount = narratives.count { it.summativeCount > 0 || it.formativeCount > 0 }
        val avgScore = narratives.filter { it.summativeCount > 0 }
            .takeIf { it.isNotEmpty() }
            ?.map { it.weightedAverage }
            ?.average()
            ?.roundToInt()
        Surface(
            color = MenuNilaiStart.copy(alpha = 0.09f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MenuNilaiStart.copy(alpha = 0.24f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MenuNilaiStart,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Narasi Rapor Otomatis (Tanpa Kuota AI)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MenuNilaiStart
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$gradedCount/${narratives.size} siswa siap salin • Rata-rata: ${avgScore?.toString() ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeClassroom != null && narratives.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenExportDialog,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rapor_export_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekspor")
                    }
                }
            }
        }
    }

    if (narratives.isEmpty()) {
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum Ada Siswa di Kelas Ini",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tambahkan siswa dan input nilai Formatif atau Sumatif agar deskripsi rapor Kurikulum Merdeka tersusun otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(narratives, key = { it.student.id }) { item ->
            val currentText = customNarratives[item.student.id]?.takeIf { it.isNotBlank() }
                ?: item.combinedNarrative
            val isEdited = customNarratives.containsKey(item.student.id)
            val isGoodScore = item.roundedScore >= 75 || (item.summativeCount == 0 && item.predikat in listOf("Sangat Baik", "Baik"))

            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.student.fullName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "NISN: ${item.student.nisn} • ${item.summativeCount} Sumatif, ${item.formativeCount} Formatif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (isGoodScore) StatusSuccessBg else StatusWarningBg,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (item.summativeCount == 0) "-" else "${item.roundedScore}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isGoodScore) StatusSuccessFg else StatusWarningFg
                                )
                                Text(
                                    text = item.predikat,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isGoodScore) StatusSuccessFg else StatusWarningFg
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isEdited) "Deskripsi Rapor (Disesuaikan Guru)" else "Deskripsi Rapor Otomatis",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = currentText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopyNarrative(item, currentText) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("copy_rapor_${item.student.id}")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salin")
                        }
                        OutlinedButton(
                            onClick = { onEditNarrative(item, currentText) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_rapor_${item.student.id}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sesuaikan")
                        }
                        OutlinedButton(
                            onClick = { onShareWhatsApp(item, currentText) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wa_rapor_${item.student.id}")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = null,
                                tint = StatusSuccessFg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WA Ortu", color = StatusSuccessFg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditRaporNarrativeDialog(
    studentName: String,
    initialText: String,
    autoGeneratedText: String,
    onDismiss: () -> Unit,
    onResetAuto: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sesuaikan Deskripsi Rapor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = studentName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Narasi Deskripsi Capaian Kompetensi") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                if (draft != autoGeneratedText) {
                    TextButton(onClick = {
                        draft = autoGeneratedText
                        onResetAuto()
                    }) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kembalikan ke Narasi Otomatis")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft.trim()) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun ExportRaporNarrativeDialog(
    classroomName: String,
    subjectLabel: String,
    studentCount: Int,
    onDismiss: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onExportExcel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ekspor Deskripsi Rapor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Kelas $classroomName • $subjectLabel ($studentCount siswa)\nFormat siap cetak maupun salin langsung ke aplikasi e-Rapor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onPrintPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rapor_print_pdf_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak Langsung / PDF A4")
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rapor_share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan File PDF")
                }
                OutlinedButton(
                    onClick = onExportExcel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rapor_export_excel_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ekspor Excel (.xlsx) Siap e-Rapor")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
