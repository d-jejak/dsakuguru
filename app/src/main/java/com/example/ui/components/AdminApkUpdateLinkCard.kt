package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AndroidDriveUpdateConfig
import com.example.data.remote.AppDriveUpdateConfig
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.launch

/**
 * Admin-only card allowing instant updates to the Google Drive APK File ID / link
 * synced to Supabase `dsaku_app_settings` (`android_apk_update_config`) for both
 * Web ("Unduh Versi Android") and Android In-App Update dialog.
 */
@Composable
fun AdminApkUpdateLinkCard(
    adminName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeConfig by remember { mutableStateOf(AppDriveUpdateConfig.readCached(context)) }
    var fileIdInput by remember { mutableStateOf(activeConfig.driveFileId) }
    var versionInput by remember { mutableStateOf(activeConfig.versionLabel) }
    var notesInput by remember { mutableStateOf(activeConfig.releaseNotes) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val loaded = AppDriveUpdateConfig.loadFromCloud(context)
        activeConfig = loaded
        fileIdInput = loaded.driveFileId
        versionInput = loaded.versionLabel
        notesInput = loaded.releaseNotes
        isLoading = false
    }

    val extractedId = remember(fileIdInput) {
        AppDriveUpdateConfig.extractGoogleDriveFileId(fileIdInput)
    }
    val previewUrl = remember(extractedId) {
        extractedId?.let { AppDriveUpdateConfig.buildDirectDownloadUrl(it) }
    }
    val previewFileName = remember(versionInput) {
        AppDriveUpdateConfig.buildApkFileName(versionInput)
    }
    val hasInputError = fileIdInput.isNotBlank() && extractedId == null

    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_apk_drive_update_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VioletPrimary.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = VioletPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Link Update APK (Google Drive)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sinkron otomatis ke tombol Unduh Versi Android di Web & HP guru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active status badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusSuccessBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = StatusSuccessFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isLoading) {
                            "Memeriksa link Cloud terbaru..."
                        } else {
                            "Aktif: ${activeConfig.apkFileName} • ID: ${activeConfig.driveFileId}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccessFg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedTextField(
                value = fileIdInput,
                onValueChange = { fileIdInput = it },
                label = { Text("File ID atau Link Google Drive APK") },
                placeholder = { Text("Contoh: 1hkDcjOREuT0JoandIRH10N27Xhupeb16") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                isError = hasInputError,
                supportingText = {
                    Text(
                        text = when {
                            hasInputError -> "Format tidak dikenali. Tempel File ID (min. 15 karakter) atau link share Google Drive."
                            extractedId != null -> "File ID terdeteksi: $extractedId"
                            else -> "Boleh tempel File ID saja atau link penuh https://drive.google.com/file/d/..."
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_drive_file_id_input")
            )

            OutlinedTextField(
                value = versionInput,
                onValueChange = { versionInput = it },
                label = { Text("Label Versi APK") },
                placeholder = { Text("Contoh: v1.0.75") },
                supportingText = { Text("Nama file unduhan: $previewFileName") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_drive_version_input")
            )

            OutlinedTextField(
                value = notesInput,
                onValueChange = { notesInput = it },
                label = { Text("Catatan Rilis Singkat (Opsional)") },
                placeholder = { Text("Contoh: Tambah jenjang SMK & perbaikan unduh Word") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_drive_notes_input")
            )

            if (previewUrl != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Link unduhan langsung:\n$previewUrl",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (hasInputError) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusErrorBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pastikan tautan berasal dari Google Drive dan akses berbagi diset ke \"Siapa saja yang memiliki link\".",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusErrorFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    scope.launch {
                        val result = AppDriveUpdateConfig.saveToCloud(
                            context = context,
                            rawFileIdOrUrl = fileIdInput,
                            versionLabel = versionInput,
                            releaseNotes = notesInput,
                            updatedBy = adminName
                        )
                        result.onSuccess { saved ->
                            activeConfig = saved
                            fileIdInput = saved.driveFileId
                            versionInput = saved.versionLabel
                            notesInput = saved.releaseNotes
                            Toast.makeText(
                                context,
                                "Link update ${saved.apkFileName} berhasil disimpan & disinkronkan ke Cloud!",
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message ?: "Gagal menyimpan link update.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        isSaving = false
                    }
                },
                enabled = !isSaving && extractedId != null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_save_drive_apk_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menyimpan ke Cloud...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan & Sinkronkan ke Cloud", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val target = previewUrl ?: activeConfig.downloadUrl
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Link Update APK", target))
                        Toast.makeText(context, "Link unduhan langsung disalin.", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_copy_drive_apk_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salin Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val target = previewUrl ?: activeConfig.downloadUrl
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                        }.onFailure {
                            Toast.makeText(context, "Tidak dapat membuka browser.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_open_drive_apk_button")
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tes Unduh", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
