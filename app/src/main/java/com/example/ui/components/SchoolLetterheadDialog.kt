package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TeacherProfile
import com.example.util.SchoolLogoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun EditSchoolLetterheadDialog(
    userId: String,
    initialProfile: TeacherProfile,
    fallbackSchoolName: String,
    onDismiss: () -> Unit,
    onSave: (TeacherProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var baris1 by remember { mutableStateOf(initialProfile.kopBaris1) }
    var baris2 by remember { mutableStateOf(initialProfile.kopBaris2) }
    var namaSekolahKop by remember { mutableStateOf(initialProfile.kopNamaSekolah) }
    var alamat by remember { mutableStateOf(initialProfile.kopAlamat) }
    var kontak by remember { mutableStateOf(initialProfile.kopKontak) }
    var logoPath by remember { mutableStateOf(initialProfile.kopLogoPath) }
    var isSavingLogo by remember { mutableStateOf(false) }

    val logoPreviewBitmap by produceState<ImageBitmap?>(initialValue = null, logoPath) {
        value = withContext(Dispatchers.IO) {
            SchoolLogoHelper.loadLogoBitmap(logoPath)?.asImageBitmap()
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isSavingLogo = true
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                SchoolLogoHelper.saveLogoFromUri(
                    context = context,
                    userId = userId.ifBlank { "default" },
                    uri = uri
                )
            }
            isSavingLogo = false
            if (savedPath != null) {
                logoPath = savedPath
            } else {
                Toast.makeText(context, "Gagal membaca gambar logo. Coba pilih PNG/JPG lain.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val effectiveSchool = namaSekolahKop.trim()
        .ifBlank { initialProfile.namaSekolah.trim() }
        .ifBlank { fallbackSchoolName.trim() }
        .ifBlank { "NAMA SEKOLAH" }
    val previewLine1 = baris1.trim().ifBlank {
        val k = initialProfile.kota.trim()
        when {
            k.isBlank() -> "PEMERINTAH KABUPATEN/KOTA"
            k.startsWith("Kota ", true) || k.startsWith("Kab", true) -> "PEMERINTAH ${k.uppercase(Locale.ROOT)}"
            else -> "PEMERINTAH KABUPATEN/KOTA ${k.uppercase(Locale.ROOT)}"
        }
    }
    val previewLine2 = baris2.trim().ifBlank { "DINAS PENDIDIKAN" }
    val previewAlamat = alamat.trim().ifBlank { "Alamat lengkap sekolah, Kecamatan, Kota" }
    val previewKontak = kontak.trim().ifBlank {
        val npsn = initialProfile.npsn.trim()
        if (npsn.isNotBlank()) "NPSN: $npsn • Email: email@sekolah.sch.id"
        else "Telp. / Email / Website sekolah"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AccountBalance,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Kop Sekolah",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Otomatis diterapkan pada ekspor PDF, Word (.docx), SK, Surat Dinas, dan laporan untuk semua peran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Live Preview Card (Paper-like official letterhead)
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kop_live_preview_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (logoPreviewBitmap != null) {
                                Image(
                                    bitmap = logoPreviewBitmap!!,
                                    contentDescription = "Pratinjau logo sekolah",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .padding(end = 6.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = previewLine1.uppercase(Locale.ROOT),
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    color = Color(0xFF111827),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = previewLine2.uppercase(Locale.ROOT),
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    color = Color(0xFF111827),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = effectiveSchool.uppercase(Locale.ROOT),
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = previewAlamat,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 7.sp,
                                    lineHeight = 9.sp,
                                    color = Color(0xFF334155),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = previewKontak,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 6.8.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(0xFF475569),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (logoPreviewBitmap != null) {
                                Spacer(modifier = Modifier.width(38.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color.Black)
                        )
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.8.dp)
                                .background(Color.Black)
                        )
                    }
                }

                // Optional Logo Picker Row (Zero-permission Android Photo Picker)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            logoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSavingLogo,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kop_pick_logo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isSavingLogo -> "Memuat..."
                                logoPreviewBitmap != null -> "Ganti Logo"
                                else -> "Pilih Logo"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (logoPath.isNotBlank()) {
                        OutlinedButton(
                            onClick = { logoPath = "" },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kop_remove_logo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus logo sekolah",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = baris1,
                    onValueChange = { baris1 = it },
                    label = { Text("Baris 1 (Pemerintah / Yayasan)") },
                    placeholder = { Text("cth: PEMERINTAH KABUPATEN BUOL") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kop_baris1_input")
                )
                OutlinedTextField(
                    value = baris2,
                    onValueChange = { baris2 = it },
                    label = { Text("Baris 2 (Dinas / Sub-Instansi)") },
                    placeholder = { Text("cth: DINAS PENDIDIKAN DAN KEBUDAYAAN") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kop_baris2_input")
                )
                OutlinedTextField(
                    value = namaSekolahKop,
                    onValueChange = { namaSekolahKop = it },
                    label = { Text("Nama Sekolah pada Kop (Opsional)") },
                    placeholder = { Text(initialProfile.namaSekolah.ifBlank { fallbackSchoolName }) },
                    supportingText = { Text("Kosongkan jika sama dengan Nama Sekolah di Identitas.") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kop_school_name_input")
                )
                OutlinedTextField(
                    value = alamat,
                    onValueChange = { alamat = it },
                    label = { Text("Alamat Lengkap & Kode Pos") },
                    placeholder = { Text("cth: Jl. Trans Sulawesi No. 12, Kec. Bunobogu 94566") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kop_alamat_input")
                )
                OutlinedTextField(
                    value = kontak,
                    onValueChange = { kontak = it },
                    label = { Text("Telepon / Email / Website") },
                    placeholder = { Text("cth: Telp. (0445) 12345 • Email: sekolah@sch.id") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kop_kontak_input")
                )

                TextButton(
                    onClick = {
                        baris1 = ""
                        baris2 = ""
                        namaSekolahKop = ""
                        alamat = ""
                        kontak = ""
                        logoPath = ""
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .align(Alignment.End)
                        .testTag("kop_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset ke Standar")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "Tersimpan aman di perangkat ini tanpa perlu ubah database.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val oldLogo = initialProfile.kopLogoPath
                    val nextLogo = logoPath.trim()
                    if (oldLogo.isNotBlank() && oldLogo != nextLogo) {
                        SchoolLogoHelper.deleteLogoFile(oldLogo)
                    }
                    onSave(
                        initialProfile.copy(
                            kopBaris1 = baris1.trim(),
                            kopBaris2 = baris2.trim(),
                            kopNamaSekolah = namaSekolahKop.trim(),
                            kopAlamat = alamat.trim(),
                            kopKontak = kontak.trim(),
                            kopLogoPath = nextLogo
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_kop_button")
            ) {
                Text("Simpan Kop", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Batal")
            }
        }
    )
}
