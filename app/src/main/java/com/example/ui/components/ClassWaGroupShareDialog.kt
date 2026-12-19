package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Classroom
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.util.ParentWhatsAppHelper

/**
 * Free, zero-server WhatsApp Class Group Attendance Share Dialog:
 * 1. Direct WhatsApp Chooser (2 taps: opens WhatsApp with full text pre-filled -> pick Class Group -> Send).
 * 2. Saved Class WA Group Link (auto-copies full text & jumps straight into the saved WA Group -> Paste -> Send).
 */
@Composable
fun ClassWaGroupShareDialog(
    classroom: Classroom,
    subtitle: String,
    includeNamesLabel: String,
    buildMessage: (includeNames: Boolean) -> String,
    onSaveWaGroupLink: (classroomId: String, link: String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var includeNames by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf(buildMessage(true)) }

    val savedValidLink = remember(classroom.waGroupLink) {
        ParentWhatsAppHelper.normalizeWhatsAppGroupLink(classroom.waGroupLink)
    }
    var isEditingLink by remember(savedValidLink) { mutableStateOf(false) }
    var linkDraft by remember(classroom.waGroupLink) { mutableStateOf(classroom.waGroupLink) }

    LaunchedEffect(includeNames) {
        message = buildMessage(includeNames)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
                tint = StatusSuccessFg,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Kirim ke Grup WA Kelas ${classroom.name}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Privacy toggle for absent student names
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeNames,
                        onCheckedChange = { includeNames = it },
                        modifier = Modifier.testTag("presensi_wa_include_names_checkbox")
                    )
                    Text(
                        text = includeNamesLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Editable recap message preview
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Isi Pesan Rekap (Bisa Diedit)") },
                    minLines = 6,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("presensi_wa_group_message_input")
                )

                // Option 1: Direct WhatsApp Chooser (2 taps, text pre-filled)
                Button(
                    onClick = {
                        ParentWhatsAppHelper.shareTextToWhatsAppChooser(context, message)
                            .onSuccess {
                                onDismiss()
                            }
                            .onFailure { err ->
                                onNotify(err.message ?: "Gagal membuka WhatsApp.")
                            }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusSuccessFg,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("presensi_wa_choose_group_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Kirim via WhatsApp (Pilih Grup)",
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Paling cepat: WhatsApp langsung terbuka dengan pesan siap kirim, cukup ketuk Grup Kelas lalu Kirim.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Option 2: Direct Saved WA Group Link (auto-copy + jump straight to group)
                if (savedValidLink != null && !isEditingLink) {
                    Surface(
                        color = StatusSuccessBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = StatusSuccessFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Link Grup WA Kelas Terhubung",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = StatusSuccessFg
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        linkDraft = classroom.waGroupLink
                                        isEditingLink = true
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ubah")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    ParentWhatsAppHelper.copyMessageAndOpenWhatsAppGroup(
                                        context = context,
                                        rawGroupLink = savedValidLink,
                                        message = message
                                    ).onSuccess {
                                        onNotify("Teks rekap disalin! Tinggal Tempel (Paste) lalu Kirim di Grup WA.")
                                        onDismiss()
                                    }.onFailure { err ->
                                        onNotify(err.message ?: "Gagal membuka link Grup WA.")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("presensi_wa_open_saved_group_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = StatusSuccessFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Salin & Buka Grup WA Kelas",
                                    fontWeight = FontWeight.Bold,
                                    color = StatusSuccessFg
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Simpan Link Grup WA Kelas (Opsional)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Jika link disimpan, tombol langsung menyalin pesan & melompat ke Grup WA kelas Anda.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = linkDraft,
                                onValueChange = { linkDraft = it },
                                placeholder = { Text("https://chat.whatsapp.com/...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("presensi_wa_group_link_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (isEditingLink) {
                                    TextButton(
                                        onClick = { isEditingLink = false },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Batal")
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cleaned = linkDraft.trim()
                                        if (cleaned.isEmpty()) {
                                            onSaveWaGroupLink(classroom.id, "")
                                            isEditingLink = false
                                        } else {
                                            val normalized = ParentWhatsAppHelper.normalizeWhatsAppGroupLink(cleaned)
                                            if (normalized == null) {
                                                onNotify("Format link Grup WA tidak valid. Contoh: https://chat.whatsapp.com/AbCdEfGh1234")
                                            } else {
                                                onSaveWaGroupLink(classroom.id, normalized)
                                                isEditingLink = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("presensi_wa_save_link_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Simpan Link Grup", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    ParentWhatsAppHelper.copyToClipboard(context, "Rekap Kehadiran Kelas", message.trim())
                    onNotify("Teks rekap kehadiran berhasil disalin.")
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("presensi_wa_copy_only_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Salin Teks")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Tutup")
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}
