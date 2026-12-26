package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PerangkatDocument
import com.example.model.TeacherProfile
import com.example.ui.components.FormattedDocumentContent
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary
import com.example.util.DocumentExporter
import com.example.util.OfficialDocumentFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentDetailScreen(
    document: PerangkatDocument?,
    teacherProfile: TeacherProfile,
    onBack: () -> Unit,
    onDelete: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (document == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Dokumen tidak ditemukan.")
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Soft Circular Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        tint = VioletPrimary,
                        modifier = Modifier.testTag("detail_back_button")
                    )

                    Text(
                        text = document.featureType.shortLabel,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp)
                    )

                    SoftIconCircleButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        onClick = { showDeleteDialog = true },
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("detail_delete_button")
                    )
                }

                // Metadata & Export SoftCard
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${document.kelas} (${document.fase}) • ${document.mapel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            color = if (document.syncedToSupabase) StatusSuccessBg else StatusWarningBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (document.syncedToSupabase) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                                    contentDescription = null,
                                    tint = if (document.syncedToSupabase) StatusSuccessFg else StatusWarningFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (document.syncedToSupabase) "Database" else "Lokal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (document.syncedToSupabase) StatusSuccessFg else StatusWarningFg
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = document.judul,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${document.namaSekolah} • ${document.namaGuru} • ${document.semester}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val isOfficialDoc = OfficialDocumentFormat.isOfficialTataNaskah(document)
                    Text(
                        text = if (isOfficialDoc) {
                            "Siap cetak A4: format resmi Tata Naskah Dinas (Kop Sekolah & pengesahan Kepala Sekolah tanpa tabel identitas mapel)."
                        } else {
                            "Siap cetak A4: otomatis dilengkapi Kop Sekolah, Tabel Identitas & Tanda Tangan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SoftGlowingPillButton(
                            text = stringResource(R.string.btn_export_pdf),
                            icon = Icons.Rounded.PictureAsPdf,
                            onClick = {
                                val res = DocumentExporter.exportAndSharePdf(context, document, teacherProfile)
                                if (res.isFailure) {
                                    onNotify("Gagal mengekspor PDF: ${res.exceptionOrNull()?.localizedMessage}")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_export_pdf_button")
                        )
                        OutlinedButton(
                            onClick = {
                                val res = DocumentExporter.exportAndShareWord(context, document, teacherProfile)
                                if (res.isFailure) {
                                    onNotify("Gagal mengekspor Word: ${res.exceptionOrNull()?.localizedMessage}")
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("detail_export_word_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_export_word),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                DocumentExporter.copyToClipboard(context, document.judul, document.konten)
                                onNotify("Dokumen disalin ke clipboard.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("detail_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_copy))
                        }
                        OutlinedButton(
                            onClick = {
                                DocumentExporter.sharePlainText(context, document.judul, document.konten)
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("detail_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_share))
                        }
                    }
                }

                // Formatted Content SoftCard
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    FormattedDocumentContent(
                        content = document.konten,
                        officialFormat = OfficialDocumentFormat.isOfficialTataNaskah(document)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteDialog && document != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Perangkat Ajar?") },
            text = { Text("Dokumen \"${document.judul}\" akan dihapus dari perangkat dan Database.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(document.id)
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
