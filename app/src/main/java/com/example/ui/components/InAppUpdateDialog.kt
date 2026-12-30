package com.example.ui.components

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.example.BuildConfig
import com.example.data.remote.AppDriveUpdateConfig
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateState
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.ApkDownloadState
import com.example.util.InAppApkUpdater
import com.example.util.SigningKeystoreGenerator
import kotlinx.coroutines.launch

@Composable
fun InAppUpdateDialog(
    appUpdateState: AppUpdateState,
    apkDownloadState: ApkDownloadState,
    githubUpdateRepo: String = BuildConfig.GITHUB_UPDATE_REPO,
    allowRepoConfig: Boolean = true,
    isAdmin: Boolean = false,
    onDismiss: () -> Unit,
    onRecheck: () -> Unit = {},
    onSaveRepo: (String) -> Unit = {},
    onStartDirectUpdate: (AppReleaseInfo) -> Unit,
    onInstallDownloadedApk: (String) -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenBrowserUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installedKeyShort = remember(context) { InAppApkUpdater.getInstalledSignatureShort(context) }
    var repoInput by remember(githubUpdateRepo) { mutableStateOf(githubUpdateRepo) }
    var isGeneratingKey by remember { mutableStateOf(false) }
    var copiedKeyShaShort by remember { mutableStateOf<String?>(null) }
    var driveConfig by remember { mutableStateOf(AppDriveUpdateConfig.readCached(context)) }
    LaunchedEffect(Unit) {
        driveConfig = AppDriveUpdateConfig.loadFromCloud(context)
    }
    val isDownloadingOrVerifying =
        apkDownloadState is ApkDownloadState.Downloading || apkDownloadState is ApkDownloadState.Verifying

    AlertDialog(
        onDismissRequest = {
            if (!isDownloadingOrVerifying) onDismiss()
        },
        icon = {
            Icon(
                imageVector = when (apkDownloadState) {
                    is ApkDownloadState.PermissionRequired -> Icons.Rounded.Security
                    is ApkDownloadState.SignatureConflict,
                    is ApkDownloadState.VersionConflict -> Icons.Rounded.WarningAmber
                    is ApkDownloadState.ReadyToInstall -> Icons.Rounded.InstallMobile
                    is ApkDownloadState.Error -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.SystemUpdate
                },
                contentDescription = null,
                tint = when (apkDownloadState) {
                    is ApkDownloadState.SignatureConflict,
                    is ApkDownloadState.VersionConflict,
                    is ApkDownloadState.PermissionRequired -> StatusWarningFg
                    is ApkDownloadState.Error -> StatusErrorFg
                    else -> MenuPresensiStart
                }
            )
        },
        title = {
            val titleText = when {
                apkDownloadState is ApkDownloadState.Downloading -> "Mengunduh ${apkDownloadState.tagName}"
                apkDownloadState is ApkDownloadState.Verifying -> "Memverifikasi Paket APK"
                apkDownloadState is ApkDownloadState.PermissionRequired -> "Izin Pemasangan Diperlukan"
                apkDownloadState is ApkDownloadState.ReadyToInstall -> "Siap Dipasang (${apkDownloadState.tagName})"
                apkDownloadState is ApkDownloadState.SignatureConflict -> "Deteksi Perbedaan Kunci APK"
                apkDownloadState is ApkDownloadState.VersionConflict -> "Versi Terpasang Lebih Baru"
                appUpdateState is AppUpdateState.UpdateAvailable -> "Pembaruan ${appUpdateState.release.tagName}"
                else -> "Pembaruan Aplikasi"
            }
            Text(text = titleText, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAdmin) {
                    val keySuffix = installedKeyShort?.let { " • Kunci: $it" }.orEmpty()
                    Text(
                        text = "Terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})$keySuffix",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Active in-app download / verification / install state takes priority
                when (apkDownloadState) {
                    is ApkDownloadState.Downloading -> {
                        val percent = apkDownloadState.progressPercent
                        val downloadedText = InAppApkUpdater.formatBytesMb(apkDownloadState.downloadedBytes)
                        val totalText = if (apkDownloadState.totalBytes > 0L) {
                            " / ${InAppApkUpdater.formatBytesMb(apkDownloadState.totalBytes)}"
                        } else {
                            ""
                        }

                        UpdateStatusPill(
                            bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            fgColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Rounded.Download,
                            text = "Mengunduh langsung di dalam aplikasi... Jangan tutup aplikasi sampai selesai."
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        if (percent != null) {
                            LinearProgressIndicator(
                                progress = { (percent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MenuPresensiStart,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MenuPresensiStart,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$downloadedText$totalText",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = percent?.let { "$it%" } ?: "Mengunduh...",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MenuPresensiStart
                            )
                        }
                    }

                    is ApkDownloadState.Verifying -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MenuPresensiStart
                            )
                            Text(
                                text = "Memeriksa keutuhan berkas & kecocokan tanda tangan digital...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    is ApkDownloadState.PermissionRequired -> {
                        UpdateStatusPill(
                            bgColor = StatusWarningBg,
                            fgColor = StatusWarningFg,
                            icon = Icons.Rounded.Security,
                            text = "Berkas ${apkDownloadState.tagName} sudah selesai diunduh & cocok! Aktifkan izin \"Izinkan dari sumber ini\" satu kali untuk D'SAKU GURU agar pemasangan bisa berjalan langsung."
                        )
                        Text(
                            text = "Setelah mengaktifkan tombol izin di Pengaturan HP lalu menekan Kembali, pemasangan pembaruan akan terbuka otomatis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    is ApkDownloadState.ReadyToInstall -> {
                        UpdateStatusPill(
                            bgColor = StatusSuccessBg,
                            fgColor = StatusSuccessFg,
                            icon = Icons.Rounded.VerifiedUser,
                            text = "Berkas ${apkDownloadState.tagName} terverifikasi dan cocok dengan versi terpasang! Ketuk Pasang Sekarang lalu pilih Perbarui — data lokal tetap aman."
                        )
                    }

                    is ApkDownloadState.SignatureConflict -> {
                        UpdateStatusPill(
                            bgColor = StatusWarningBg,
                            fgColor = StatusWarningFg,
                            icon = Icons.Rounded.WarningAmber,
                            text = "Tanda tangan digital aplikasi yang saat ini terpasang di HP (${apkDownloadState.installedShaShort}...) berbeda dengan rilis GitHub (${apkDownloadState.incomingShaShort}...)."
                        )
                        Text(
                            text = "Inilah penyebab Android memunculkan pesan \"paket bertentangan\". Karena kunci lama berbeda, lakukan langkah berikut 1 kali saja:\n1. Pastikan data sudah tersinkron ke Database.\n2. Hapus aplikasi versi lama di HP.\n3. Pasang APK terbaru dari GitHub Releases.\n\nSetelah itu, untuk semua update berikutnya cukup klik Perbarui Sekarang langsung di dalam aplikasi tanpa perlu uninstall lagi!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    is ApkDownloadState.VersionConflict -> {
                        UpdateStatusPill(
                            bgColor = StatusWarningBg,
                            fgColor = StatusWarningFg,
                            icon = Icons.Rounded.WarningAmber,
                            text = "Versi di HP (Build ${apkDownloadState.installedVersionCode}) lebih baru atau setara dengan rilis ${apkDownloadState.tagName} (Build ${apkDownloadState.incomingVersionCode}). Android tidak mengizinkan turun versi."
                        )
                    }

                    is ApkDownloadState.Error -> {
                        UpdateStatusPill(
                            bgColor = StatusErrorBg,
                            fgColor = StatusErrorFg,
                            icon = Icons.Rounded.ErrorOutline,
                            text = apkDownloadState.message
                        )
                    }

                    ApkDownloadState.Idle -> {
                        if (!isAdmin) {
                            when (appUpdateState) {
                                AppUpdateState.Checking -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MenuPresensiStart
                                        )
                                        Text(
                                            text = "Memeriksa pembaruan...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ReleaseChangelogCard(
                                        heading = "Ringkasan Fitur Terbaru Aplikasi",
                                        githubReleaseNotes = "",
                                        showBuiltInFallback = true
                                    )
                                }

                                is AppUpdateState.UpdateAvailable -> {
                                    val rel = appUpdateState.release
                                    val incomingFeatures = remember(rel.releaseNotes) {
                                        extractPublicFeatureSummary(rel.releaseNotes)
                                    }
                                    ReleaseChangelogCard(
                                        heading = "Ringkasan Fitur Terbaru (${rel.tagName})",
                                        githubReleaseNotes = "",
                                        parsedFeatures = incomingFeatures,
                                        showBuiltInFallback = incomingFeatures.isEmpty()
                                    )
                                }

                                is AppUpdateState.UpToDate -> {
                                    val remoteFeatures = remember(appUpdateState.releaseNotes) {
                                        extractPublicFeatureSummary(appUpdateState.releaseNotes)
                                    }
                                    ReleaseChangelogCard(
                                        heading = "Ringkasan Fitur Terbaru Aplikasi",
                                        githubReleaseNotes = "",
                                        parsedFeatures = remoteFeatures,
                                        showBuiltInFallback = remoteFeatures.isEmpty()
                                    )
                                }

                                else -> {
                                    ReleaseChangelogCard(
                                        heading = "Ringkasan Fitur Terbaru Aplikasi",
                                        githubReleaseNotes = "",
                                        showBuiltInFallback = true
                                    )
                                }
                            }
                        } else {
                            when (appUpdateState) {
                                AppUpdateState.Checking -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MenuPresensiStart
                                        )
                                        Text(
                                            text = "Memeriksa rilis terbaru...",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }

                                is AppUpdateState.UpdateAvailable -> {
                                    val rel = appUpdateState.release
                                    val sizePart = rel.formattedSizeMb?.let { " • $it" }.orEmpty()
                                    val datePart = rel.publishedAt.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                                    UpdateStatusPill(
                                        bgColor = StatusSuccessBg,
                                        fgColor = StatusSuccessFg,
                                        icon = Icons.Rounded.SystemUpdate,
                                        text = "Versi terbaru ${rel.tagName}$sizePart$datePart siap dipasang langsung di dalam aplikasi."
                                    )
                                    ReleaseChangelogCard(
                                        heading = "Yang Baru di ${rel.tagName}",
                                        githubReleaseNotes = rel.releaseNotes,
                                        showBuiltInFallback = isGenericReleaseNote(rel.releaseNotes)
                                    )
                                    Text(
                                        text = "Aplikasi akan mengunduh berkas secara aman dan langsung membuka layar Perbarui tanpa menghapus data guru.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                is AppUpdateState.UpToDate -> {
                                    UpdateStatusPill(
                                        bgColor = StatusSuccessBg,
                                        fgColor = StatusSuccessFg,
                                        icon = Icons.Rounded.CheckCircle,
                                        text = "Aplikasi sudah menggunakan versi terbaru (v${appUpdateState.currentVersion})."
                                    )
                                    ReleaseChangelogCard(
                                        heading = "Perubahan Fitur Versi v${appUpdateState.currentVersion}",
                                        githubReleaseNotes = appUpdateState.releaseNotes.takeIf { !isGenericReleaseNote(it) }.orEmpty(),
                                        showBuiltInFallback = true
                                    )
                                }

                                is AppUpdateState.Error -> {
                                    UpdateStatusPill(
                                        bgColor = StatusWarningBg,
                                        fgColor = StatusWarningFg,
                                        icon = Icons.Rounded.ErrorOutline,
                                        text = appUpdateState.message
                                    )
                                    ReleaseChangelogCard(
                                        heading = "Pembaruan Fitur di Versi Terpasang (v${BuildConfig.VERSION_NAME})",
                                        githubReleaseNotes = "",
                                        showBuiltInFallback = true
                                    )
                                }

                                AppUpdateState.NotConfigured -> {
                                    UpdateStatusPill(
                                        bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                        fgColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        icon = Icons.Rounded.SystemUpdate,
                                        text = "Masukkan repositori GitHub (contoh: user/dsaku-guru) untuk mengecek dan memasang pembaruan langsung."
                                    )
                                    if (allowRepoConfig) {
                                        OutlinedTextField(
                                            value = repoInput,
                                            onValueChange = { repoInput = it },
                                            label = { Text("Repositori GitHub") },
                                            placeholder = { Text("owner/repo") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("profile_github_repo_input")
                                        )
                                    }
                                    ReleaseChangelogCard(
                                        heading = "Pembaruan Fitur di Versi v${BuildConfig.VERSION_NAME}",
                                        githubReleaseNotes = "",
                                        showBuiltInFallback = true
                                    )
                                }

                                AppUpdateState.Idle -> {
                                    Text(
                                        text = "Tekan Cek Ulang untuk memeriksa versi terbaru aplikasi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    ReleaseChangelogCard(
                                        heading = "Perubahan Fitur Versi v${BuildConfig.VERSION_NAME}",
                                        githubReleaseNotes = "",
                                        showBuiltInFallback = true
                                    )
                                }
                            }
                        }
                    }
                }

                // Direct Google Drive APK link synced from Admin Web / Android
                if (!isDownloadingOrVerifying && driveConfig.driveFileId.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenBrowserUrl(driveConfig.downloadUrl) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("download_drive_apk_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Unduh APK Google Drive (${driveConfig.versionLabel})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (driveConfig.releaseNotes.isNotBlank()) {
                        Text(
                            text = "Catatan ${driveConfig.versionLabel}: ${driveConfig.releaseNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Admin-only 1-click permanent GitHub signing key generator (prevents future APK conflicts)
                if (isAdmin && (apkDownloadState is ApkDownloadState.Idle || apkDownloadState is ApkDownloadState.SignatureConflict)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Kunci Anti-Bentrok GitHub (Khusus Admin)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Jika file debug.keystore.base64 tidak terlihat di AI Studio, buat kunci permanen di HP ini lalu tempel 1 kali ke GitHub Secret bernama DEBUG_KEYSTORE_BASE64.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            if (isGeneratingKey) return@OutlinedButton
                            isGeneratingKey = true
                            scope.launch {
                                runCatching {
                                    SigningKeystoreGenerator.generatePermanentDebugKeystore()
                                }.onSuccess { generated ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = ClipData.newPlainText("DEBUG_KEYSTORE_BASE64", generated.base64Content)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        clip.description.extras = PersistableBundle().apply {
                                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                        }
                                    }
                                    clipboard?.setPrimaryClip(clip)
                                    copiedKeyShaShort = generated.sha256Short
                                    Toast.makeText(
                                        context,
                                        "Kunci DEBUG_KEYSTORE_BASE64 disalin! Tempel ke GitHub Secrets.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "Gagal membuat kunci: ${err.message ?: "Kesalahan sistem"}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                isGeneratingKey = false
                            }
                        },
                        enabled = !isGeneratingKey,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_generate_signing_key_button")
                    ) {
                        if (isGeneratingKey) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Membuat Kunci Permanen...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buat & Salin DEBUG_KEYSTORE_BASE64", fontWeight = FontWeight.Bold)
                        }
                    }

                    copiedKeyShaShort?.let { sha ->
                        UpdateStatusPill(
                            bgColor = StatusSuccessBg,
                            fgColor = StatusSuccessFg,
                            icon = Icons.Rounded.ContentCopy,
                            text = "Kunci tersalin (SHA-256: $sha). Buka GitHub → Settings → Secrets and variables → Actions → New repository secret → Name: DEBUG_KEYSTORE_BASE64 → Tempel Value → Add secret."
                        )
                    }

                    val installedFingerprints = remember(context) {
                        InAppApkUpdater.getInstalledSigningFingerprints(context)
                    }
                    if (installedFingerprints != null) {
                        TextButton(
                            onClick = {
                                val (sha1, sha256) = installedFingerprints
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val text = "SHA-1: $sha1\nSHA-256: $sha256"
                                clipboard?.setPrimaryClip(ClipData.newPlainText("D'SAKU GURU SHA Fingerprints", text))
                                Toast.makeText(
                                    context,
                                    "SHA-1 & SHA-256 APK ini disalin ke clipboard.",
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_copy_sha_fingerprints_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salin SHA-1 & SHA-256 APK Ini (untuk App Check AI)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (apkDownloadState) {
                is ApkDownloadState.Downloading -> {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_cancel_download_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Batalkan", fontWeight = FontWeight.Bold)
                    }
                }

                is ApkDownloadState.Verifying -> {
                    // Wait for verification to complete
                }

                is ApkDownloadState.PermissionRequired -> {
                    Button(
                        onClick = onOpenInstallPermissionSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MenuPresensiStart,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_open_install_permission_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aktifkan Izin", fontWeight = FontWeight.Bold)
                    }
                }

                is ApkDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallDownloadedApk(apkDownloadState.apkPath) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MenuPresensiStart,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_install_now_button")
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pasang Sekarang", fontWeight = FontWeight.Bold)
                    }
                }

                is ApkDownloadState.SignatureConflict -> {
                    val releaseUrl = (appUpdateState as? AppUpdateState.UpdateAvailable)?.release?.releasePageUrl
                    if (releaseUrl != null) {
                        Button(
                            onClick = { onOpenBrowserUrl(releaseUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MenuPresensiStart,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_open_browser_after_conflict_button")
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka Rilis GitHub", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Mengerti", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is ApkDownloadState.VersionConflict -> {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Mengerti", fontWeight = FontWeight.Bold)
                    }
                }

                is ApkDownloadState.Error -> {
                    val rel = (appUpdateState as? AppUpdateState.UpdateAvailable)?.release
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (apkDownloadState.fallbackUrl != null) {
                            OutlinedButton(
                                onClick = { onOpenBrowserUrl(apkDownloadState.fallbackUrl) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("update_browser_fallback_button")
                            ) {
                                Text("Browser")
                            }
                        }
                        if (rel != null && rel.apkDownloadUrl != null) {
                            Button(
                                onClick = { onStartDirectUpdate(rel) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MenuPresensiStart,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("update_retry_download_button")
                            ) {
                                Text("Coba Lagi", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                ApkDownloadState.Idle -> {
                    when (appUpdateState) {
                        is AppUpdateState.UpdateAvailable -> {
                            val rel = appUpdateState.release
                            if (!rel.apkDownloadUrl.isNullOrBlank()) {
                                Button(
                                    onClick = { onStartDirectUpdate(rel) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MenuPresensiStart,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("update_start_direct_download_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Perbarui Sekarang", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { onOpenBrowserUrl(rel.primaryDownloadUrl) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MenuPresensiStart,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_download_update_apk_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Buka Rilis", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        AppUpdateState.NotConfigured -> {
                            if (isAdmin && allowRepoConfig) {
                                Button(
                                    onClick = { onSaveRepo(repoInput) },
                                    enabled = repoInput.isNotBlank(),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Simpan & Cek", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = onRecheck,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Cek Ulang", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> {
                            Button(
                                onClick = onRecheck,
                                enabled = appUpdateState !is AppUpdateState.Checking,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cek Ulang", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!isDownloadingOrVerifying) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val rel = (appUpdateState as? AppUpdateState.UpdateAvailable)?.release
                    if (isAdmin && apkDownloadState is ApkDownloadState.Idle && rel != null && !rel.apkDownloadUrl.isNullOrBlank()) {
                        TextButton(
                            onClick = { onOpenBrowserUrl(rel.primaryDownloadUrl) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_open_browser_secondary")
                        ) {
                            Text("Browser")
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (apkDownloadState is ApkDownloadState.Idle) "Tutup" else "Nanti")
                    }
                }
            }
        }
    )
}

@Composable
private fun UpdateStatusPill(
    bgColor: Color,
    fgColor: Color,
    icon: ImageVector,
    text: String
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fgColor
            )
        }
    }
}

private data class AppChangelogItem(
    val title: String,
    val detail: String
)

private val latestAppChangelogHighlights = listOf(
    AppChangelogItem(
        title = "Portofolio & Arsip Digital Guru",
        detail = "Bagikan CV pribadi lengkap (Foto Profil, Identitas, Moto Diri, Kontak Person Email & WhatsApp, Riwayat Kerja, Organisasi, Karya & Inovasi, Penghargaan, dan Administrasi Pembelajaran) lewat link khusus, link pendek, dan Kartu QR PNG."
    ),
    AppChangelogItem(
        title = "Kontrol Aktif/Nonaktif Dokumen Arsip Portofolio",
        detail = "Pilih dokumen perangkat ajar tertentu yang ingin ditampilkan atau disembunyikan di halaman portofolio publik dengan tombol cepat Aktifkan/Nonaktifkan Semua."
    ),
    AppChangelogItem(
        title = "Jurnal Mengajar Dropdown & Isi Manual",
        detail = "Pilih kelas, materi pokok sesuai mapel SD/SMP/SMA yang diampu, ringkasan kegiatan, refleksi, dan tindak lanjut lewat tombol dropdown atau isi manual sesuai kebutuhan kelas."
    ),
    AppChangelogItem(
        title = "Motivasi Hari Libur & Menu Kinerja Guru Responsif",
        detail = "Tambahan sapaan dan kata motivasi di hari libur (Sabtu & Minggu) serta penyempurnaan tombol menu kinerja guru agar rapi tanpa teks terpotong."
    ),
    AppChangelogItem(
        title = "Cetak Poster Gelar Guru PNG (Admin)",
        detail = "Bagikan poster peringkat gelar keaktifan guru berformat PNG langsung ke Grup WA dari Dashboard Admin."
    ),
    AppChangelogItem(
        title = "Presensi Harian, Rekap Bulanan & Deskripsi Rapor Otomatis",
        detail = "Ketuk ulang status kehadiran untuk batal pilih, pantau tabel rekap bulanan per kelas, kirim laporan ke Grup WA, dan susun deskripsi rapor Kurikulum Merdeka otomatis."
    )
)

private fun isGenericReleaseNote(notes: String): Boolean {
    val clean = notes.trim()
    return clean.isBlank() ||
        clean.equals("Pembaruan fitur dan peningkatan stabilitas aplikasi D'SAKU GURU.", ignoreCase = true)
}

/**
 * Extracts clean, user-facing Ringkasan Fitur items from a remote GitHub Release body
 * so teachers can read the new version's features BEFORE downloading/installing the APK.
 */
private fun extractPublicFeatureSummary(rawNotes: String): List<AppChangelogItem> {
    if (rawNotes.isBlank()) return emptyList()
    val normalized = rawNotes.replace("\r\n", "\n").trim()

    val startMarker = "<!-- RINGKASAN_FITUR_START -->"
    val endMarker = "<!-- RINGKASAN_FITUR_END -->"
    val startIdx = normalized.indexOf(startMarker)
    val endIdx = normalized.indexOf(endMarker)

    val sectionText = if (startIdx >= 0 && endIdx > startIdx) {
        normalized.substring(startIdx + startMarker.length, endIdx).trim()
    } else {
        // Backward compatibility for older releases without markers: filter out admin/technical lines
        normalized.lineSequence()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("Pembaruan terbaru aplikasi", ignoreCase = true) &&
                    !line.startsWith("Kunci tanda tangan", ignoreCase = true) &&
                    !line.startsWith("PERINGATAN ADMIN", ignoreCase = true) &&
                    !line.startsWith("**Cara Memperbarui", ignoreCase = true) &&
                    !line.startsWith("Cara Memperbarui", ignoreCase = true) &&
                    !line.startsWith("1. Buka aplikasi", ignoreCase = true) &&
                    !line.startsWith("2. Ketuk", ignoreCase = true) &&
                    !line.startsWith("2. Baca", ignoreCase = true) &&
                    !line.contains("DEBUG_KEYSTORE_BASE64", ignoreCase = true) &&
                    !line.contains("debug.keystore", ignoreCase = true)
            }
            .joinToString("\n")
            .trim()
    }

    if (sectionText.isBlank() || isGenericReleaseNote(sectionText)) return emptyList()

    val parsed = mutableListOf<AppChangelogItem>()
    val boldBulletRegex = Regex("^[-*•]?\\s*\\*\\*(.+?)\\*\\*\\s*[:\\-–—]?\\s*(.*)$")

    sectionText.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .forEach { line ->
            val cleanLine = line.replace("`", "")
            val boldMatch = boldBulletRegex.matchEntire(cleanLine)
            if (boldMatch != null) {
                val title = boldMatch.groupValues[1].trim()
                val detail = boldMatch.groupValues[2].trim()
                if (title.isNotBlank()) {
                    parsed.add(AppChangelogItem(title = title, detail = detail))
                }
            } else {
                val stripped = cleanLine.trimStart('-', '*', '•').trim()
                if (stripped.isNotBlank() && !isGenericReleaseNote(stripped)) {
                    val sepIdx = stripped.indexOf(": ").takeIf { it in 3..70 }
                        ?: stripped.indexOf(" — ").takeIf { it in 3..70 }
                    if (sepIdx != null) {
                        val title = stripped.substring(0, sepIdx).replace("**", "").trim()
                        val detail = stripped.substring(sepIdx + 2).trimStart('—', '-', ' ').replace("**", "").trim()
                        parsed.add(AppChangelogItem(title = title, detail = detail))
                    } else {
                        parsed.add(AppChangelogItem(title = stripped.replace("**", ""), detail = ""))
                    }
                }
            }
        }

    return parsed.take(10)
}

@Composable
private fun ReleaseChangelogCard(
    heading: String,
    githubReleaseNotes: String,
    showBuiltInFallback: Boolean,
    parsedFeatures: List<AppChangelogItem> = emptyList()
) {
    val cleanedNotes = remember(githubReleaseNotes) {
        githubReleaseNotes
            .replace("<!-- RINGKASAN_FITUR_START -->", "")
            .replace("<!-- RINGKASAN_FITUR_END -->", "")
            .trim()
            .replace("\r\n", "\n")
            .take(2400)
    }

    val displayItems = remember(parsedFeatures, showBuiltInFallback) {
        when {
            parsedFeatures.isNotEmpty() -> parsedFeatures
            showBuiltInFallback -> latestAppChangelogHighlights
            else -> emptyList()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_release_changelog_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = heading,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (cleanedNotes.isNotBlank() && !isGenericReleaseNote(cleanedNotes)) {
                Text(
                    text = cleanedNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (displayItems.isNotEmpty()) {
                if (cleanedNotes.isNotBlank() && !isGenericReleaseNote(cleanedNotes)) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MenuPresensiStart,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Ringkasan Fitur Terbaru Aplikasi",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    displayItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (item.detail.isNotBlank()) {
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

