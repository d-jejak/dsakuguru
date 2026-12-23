package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.util.ExamUrlValidator
import java.util.concurrent.Executors

private enum class ExamDashboardMode {
    DASHBOARD,
    QR_CODE,
    LINK_UJIAN
}

/**
 * EXAM GO — D'SAKU GURU Student Exam Portal.
 * Dashboard shows two clear buttons (QR Code & Link Ujian) without auto-starting the camera,
 * plus a Usage Guide icon button in the header.
 */
@Composable
fun ExamScannerScreen(
    onBack: () -> Unit,
    onStartExam: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var mode by remember { mutableStateOf(ExamDashboardMode.DASHBOARD) }
    var isCameraActive by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var manualUrl by remember { mutableStateOf("") }
    var validatedUrl by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val navigateBackAction: () -> Unit = {
        if (mode == ExamDashboardMode.DASHBOARD) {
            isCameraActive = false
            onBack()
        } else {
            isCameraActive = false
            errorMessage = null
            mode = ExamDashboardMode.DASHBOARD
        }
    }

    BackHandler(onBack = navigateBackAction)

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            isCameraActive = true
            errorMessage = null
        } else {
            isCameraActive = false
            errorMessage = "Izin kamera ditolak. Anda tetap bisa memilih gambar QR dari galeri atau memakai menu Link Ujian."
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val decoded = ExamUrlValidator.decodeQrFromGalleryUri(context, uri)
            if (decoded == null) {
                errorMessage = "QR Code tidak terdeteksi pada gambar tersebut."
            } else {
                val safe = ExamUrlValidator.normalizeAndValidateExamUrl(decoded)
                if (safe != null) {
                    manualUrl = safe
                    validatedUrl = safe
                    errorMessage = null
                    isCameraActive = false
                } else {
                    val preview = decoded.trim().take(120)
                    isCameraActive = false
                    errorMessage = "QR terbaca sebagai kode/link aplikasi khusus (bukan link web http/https):\n\"$preview\""
                }
            }
        }
    }

    fun handleScannedRaw(raw: String) {
        val safe = ExamUrlValidator.normalizeAndValidateExamUrl(raw)
        if (safe != null) {
            manualUrl = safe
            validatedUrl = safe
            errorMessage = null
            isCameraActive = false
        } else {
            val preview = raw.trim().take(120)
            isCameraActive = false
            errorMessage = "QR terbaca sebagai kode/link aplikasi khusus (bukan link web http/https):\n\"$preview\""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Back | EXAM GO / D'SAKU GURU | Petunjuk Penggunaan icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftIconCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = if (mode == ExamDashboardMode.DASHBOARD) "Kembali ke Login" else "Kembali ke Dashboard EXAM GO",
                onClick = navigateBackAction,
                modifier = Modifier.testTag("exam_scanner_back_button")
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "EXAM GO",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = "D'SAKU GURU",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.8.sp
                    ),
                    color = VioletPrimary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            SoftIconCircleButton(
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = "Petunjuk penggunaan EXAM GO",
                onClick = { showGuideDialog = true },
                modifier = Modifier.testTag("exam_guide_button")
            )
        }

        when (mode) {
            ExamDashboardMode.DASHBOARD -> {
                // Hero Dashboard Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(VioletDeep, VioletPrimary)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_dsaku_guru),
                            contentDescription = "Logo EXAM GO D'SAKU GURU",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(96.dp)
                        )
                        Text(
                            text = "EXAM GO",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "D'SAKU GURU",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp
                            ),
                            color = GoldAccent,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Ujian Online Anti-Nyontek • Semua Link Soal",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Pilih Metode Membuka Soal",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                // 2 Main Dashboard Action Buttons: QR Code & Link Ujian
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExamActionTile(
                        title = "QR Code",
                        subtitle = "Scan kamera atau pilih galeri",
                        icon = Icons.Rounded.QrCodeScanner,
                        accentColor = VioletPrimary,
                        onClick = {
                            errorMessage = null
                            isCameraActive = false
                            mode = ExamDashboardMode.QR_CODE
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_mode_qr_button")
                    )
                    ExamActionTile(
                        title = "Link Ujian",
                        subtitle = "Tempel tautan soal ujian",
                        icon = Icons.Rounded.Link,
                        accentColor = Color(0xFF0284C7),
                        onClick = {
                            errorMessage = null
                            isCameraActive = false
                            mode = ExamDashboardMode.LINK_UJIAN
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_mode_link_button")
                    )
                }

                // Ready-to-start shortcut if a valid URL was already loaded previously
                if (validatedUrl != null) {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccessFg, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Tautan soal siap dibuka",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = StatusSuccessFg
                                )
                            }
                            Text(
                                text = validatedUrl.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                            Button(
                                onClick = { validatedUrl?.let(onStartExam) },
                                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("exam_start_button_dashboard")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mulai Ujian Anti-Nyontek", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                // Anti-cheat quick summary
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Fitur Keamanan Ujian",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        ExamInfoRow(
                            icon = Icons.Rounded.Lock,
                            text = "Layar otomatis dikunci & tidak bisa pindah aplikasi"
                        )
                        ExamInfoRow(
                            icon = Icons.Rounded.ScreenshotMonitor,
                            text = "Tangkapan layar, rekam layar & copy-paste diblokir"
                        )
                        ExamInfoRow(
                            icon = Icons.Rounded.EditNote,
                            text = "Jawaban pilihan ganda, isian singkat & esai tetap normal"
                        )
                    }
                }
            }

            ExamDashboardMode.QR_CODE -> {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Scan QR Code Soal",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Kamera hanya aktif saat Anda menekan tombol di bawah.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (isCameraActive && hasCameraPermission) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(270.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                QrCameraPreview(
                                    lifecycleOwner = lifecycleOwner,
                                    onQrDetected = { code ->
                                        handleScannedRaw(code)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .size(180.dp)
                                        .border(2.5.dp, Color.White.copy(alpha = 0.88f), RoundedCornerShape(18.dp))
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 12.dp)
                                ) {
                                    Text(
                                        text = "Arahkan kamera ke QR Code soal ujian",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { isCameraActive = false },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("exam_close_camera_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Matikan Kamera", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(vertical = 28.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = null,
                                        tint = VioletPrimary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "Kamera sedang nonaktif",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (hasCameraPermission) {
                                        isCameraActive = true
                                        errorMessage = null
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("exam_open_camera_button")
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Buka Kamera Scan QR", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                isCameraActive = false
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("exam_pick_qr_gallery_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih Gambar QR dari Galeri", fontWeight = FontWeight.Bold)
                        }

                        ExamValidationFeedback(
                            errorMessage = errorMessage,
                            validatedUrl = validatedUrl,
                            onStartExam = {
                                val safe = ExamUrlValidator.normalizeAndValidateExamUrl(manualUrl)
                                if (safe != null) onStartExam(safe)
                            }
                        )
                    }
                }
            }

            ExamDashboardMode.LINK_UJIAN -> {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Masukkan Link Ujian",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Tempel tautan soal dari Google Form, Quizizz, Wordwall, Microsoft Forms, CBT sekolah, atau link ujian lainnya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = manualUrl,
                            onValueChange = {
                                manualUrl = it
                                validatedUrl = ExamUrlValidator.normalizeAndValidateExamUrl(it)
                                errorMessage = null
                            },
                            label = { Text("Tautan Soal Ujian") },
                            placeholder = { Text("https://... (Google Form, Quizizz, CBT, dll)") },
                            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exam_manual_url_input")
                        )

                        ExamValidationFeedback(
                            errorMessage = errorMessage,
                            validatedUrl = validatedUrl,
                            onStartExam = {
                                val safe = ExamUrlValidator.normalizeAndValidateExamUrl(manualUrl)
                                if (safe != null) {
                                    onStartExam(safe)
                                } else {
                                    errorMessage = "Masukkan tautan soal ujian yang valid terlebih dahulu."
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = VioletPrimary,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = "Petunjuk EXAM GO",
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Pilih tombol QR Code untuk memindai QR soal dari guru (bisa lewat kamera atau pilih gambar dari galeri).", style = MaterialTheme.typography.bodySmall)
                    Text("2. Atau pilih tombol Link Ujian untuk menempel tautan soal ujian (Google Form, Quizizz, CBT sekolah, dll).", style = MaterialTheme.typography.bodySmall)
                    Text("3. Setelah tautan terverifikasi hijau, tekan Mulai Ujian Anti-Nyontek.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Selama ujian, layar dikunci penuh, tangkapan layar & salin teks diblokir, dan setiap pindah aplikasi akan tercatat sebagai pelanggaran.", style = MaterialTheme.typography.bodySmall)
                    Text("5. Siswa tetap dapat mengetik jawaban isian singkat maupun esai secara normal dengan keyboard.", style = MaterialTheme.typography.bodySmall)
                    Text("6. Setelah selesai mengirim jawaban, tekan tombol Selesai di pojok kanan atas untuk keluar.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showGuideDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Mengerti", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ExamActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = modifier.heightIn(min = 148.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ExamInfoRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VioletPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExamValidationFeedback(
    errorMessage: String?,
    validatedUrl: String?,
    onStartExam: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (errorMessage != null) {
            Surface(
                color = StatusErrorBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusErrorFg, modifier = Modifier.size(18.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = StatusErrorFg)
                }
            }
        }

        if (validatedUrl != null) {
            Surface(
                color = StatusSuccessBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StatusSuccessFg.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccessFg, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Tautan soal ujian valid & siap dibuka!",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccessFg
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Button(
            onClick = onStartExam,
            enabled = validatedUrl != null,
            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("exam_start_button")
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Mulai Ujian Anti-Nyontek", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun QrCameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val provider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(960, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { imageProxy ->
                        try {
                            val plane = imageProxy.planes.firstOrNull() ?: return@setAnalyzer
                            val buffer = plane.buffer
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            val decoded = ExamUrlValidator.decodeQrFromYuv(
                                data = bytes,
                                width = imageProxy.width,
                                height = imageProxy.height,
                                rowStride = plane.rowStride
                            )
                            if (!decoded.isNullOrBlank()) {
                                ContextCompat.getMainExecutor(ctx).execute {
                                    onQrDetected(decoded)
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }
            }, ContextCompat.getMainExecutor(context))
            previewView
        },
        modifier = modifier
    )
}
