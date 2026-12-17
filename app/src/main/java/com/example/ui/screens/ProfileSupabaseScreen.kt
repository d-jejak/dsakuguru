package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.AppUpdateState
import com.example.data.remote.SupabaseClientFactory
import com.example.model.AppThemeMode
import com.example.model.JenjangPendidikan
import com.example.model.SupabaseConnectionState
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftGoldProgressBar
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.MenuPresensiEnd
import com.example.ui.theme.MenuPresensiStart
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
fun ProfileSupabaseScreen(
    currentUser: UserAccount,
    pendingUsersCount: Int,
    teacherProfile: TeacherProfile,
    themeMode: AppThemeMode,
    supabaseState: SupabaseConnectionState,
    isSyncing: Boolean,
    autoSyncEnabled: Boolean,
    lastSyncedAt: Long?,
    totalLocalDocs: Int,
    syncedDocsCount: Int,
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    githubUpdateRepo: String = BuildConfig.GITHUB_UPDATE_REPO,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSaveProfile: (TeacherProfile) -> Unit,
    onTestConnection: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenGuide: () -> Unit,
    onSaveGithubRepo: (String) -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateUrl: (String) -> Unit = {},
    onChangeOwnPassword: (currentPassword: String, newPassword: String) -> Unit,
    onAdminResetAllAccounts: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var repoInput by remember(githubUpdateRepo) { mutableStateOf(githubUpdateRepo) }

    var namaGuru by remember { mutableStateOf(teacherProfile.namaGuru) }
    var nipGuru by remember { mutableStateOf(teacherProfile.nipGuru) }
    var namaSekolah by remember { mutableStateOf(teacherProfile.namaSekolah) }
    var kepalaSekolah by remember { mutableStateOf(teacherProfile.kepalaSekolah) }
    var nipKepalaSekolah by remember { mutableStateOf(teacherProfile.nipKepalaSekolah) }
    var kota by remember { mutableStateOf(teacherProfile.kota) }
    var tahunAjaran by remember { mutableStateOf(teacherProfile.tahunAjaran) }
    var defaultJenjang by remember { mutableStateOf(teacherProfile.defaultJenjang) }

    LaunchedEffect(teacherProfile) {
        namaGuru = teacherProfile.namaGuru
        nipGuru = teacherProfile.nipGuru
        namaSekolah = teacherProfile.namaSekolah
        kepalaSekolah = teacherProfile.kepalaSekolah
        nipKepalaSekolah = teacherProfile.nipKepalaSekolah
        kota = teacherProfile.kota
        tahunAjaran = teacherProfile.tahunAjaran
        defaultJenjang = teacherProfile.defaultJenjang
    }

    val syncRatio = if (totalLocalDocs == 0) 0.2f else syncedDocsCount.toFloat() / totalLocalDocs.toFloat()
    val filledProfileFields = listOf(namaGuru, nipGuru, namaSekolah, kepalaSekolah, kota, tahunAjaran)
        .count { it.isNotBlank() }
    val profileCompleteness = filledProfileFields / 6f

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Profil & Cloud",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = SupabaseClientFactory.maskedUrlDisplay(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SoftIconCircleButton(
                    icon = Icons.Rounded.CheckCircle,
                    contentDescription = "Tes Koneksi Supabase",
                    onClick = onTestConnection,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("test_supabase_button")
                )
            }

            // Logged-in User Account Card + Admin Shortcut + Reset Akun + Logout
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (currentUser.role == UserRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentUser.fullName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "${currentUser.email} • ${currentUser.role.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentUser.role == UserRole.ADMIN) {
                        OutlinedButton(
                            onClick = onOpenAdminDashboard,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_open_admin_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pendingUsersCount > 0) "Admin ($pendingUsersCount)" else "Kelola User")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_reset_password_button")
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ubah Sandi")
                        }
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Keluar Akun")
                    }
                }

                if (currentUser.role == UserRole.ADMIN) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_reset_password_button")
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ubah Sandi")
                        }
                        OutlinedButton(
                            onClick = { showResetAllConfirm = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusErrorFg),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_reset_all_accounts_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Guru")
                        }
                    }
                }
            }

            // Complete Usage Guide Shortcut Card
            SoftCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_open_panduan_card"),
                onClick = onOpenGuide,
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Panduan Penggunaan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panduan Lengkap Penggunaan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Tutorial semua fitur guru, Asisten AI, Cloud & cara pasang di HP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 1-Click App Update Checker Card (GitHub Releases)
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MenuPresensiStart.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Pembaruan Aplikasi",
                                tint = MenuPresensiStart,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Pembaruan Aplikasi (1-Klik)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (appUpdateState is AppUpdateState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MenuPresensiStart
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (appUpdateState) {
                    is AppUpdateState.UpdateAvailable -> {
                        val rel = appUpdateState.release
                        val sizePart = rel.formattedSizeMb?.let { " ($it)" }.orEmpty()
                        SoftStatusBanner(
                            bgColor = StatusSuccessBg,
                            fgColor = StatusSuccessFg,
                            icon = Icons.Rounded.SystemUpdate,
                            text = "Versi baru ${rel.tagName}$sizePart tersedia!\n${rel.releaseNotes.take(180)}"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SoftGlowingPillButton(
                            text = "Unduh APK ${rel.tagName} Sekarang",
                            icon = Icons.Rounded.Download,
                            gradientStart = MenuPresensiStart,
                            gradientEnd = MenuPresensiEnd,
                            onClick = { onOpenUpdateUrl(rel.primaryDownloadUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_download_update_apk_button")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    is AppUpdateState.UpToDate -> {
                        SoftStatusBanner(
                            bgColor = StatusSuccessBg,
                            fgColor = StatusSuccessFg,
                            icon = Icons.Rounded.CheckCircle,
                            text = "Aplikasi sudah versi terbaru (v${appUpdateState.currentVersion})."
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    is AppUpdateState.Error -> {
                        SoftStatusBanner(
                            bgColor = StatusWarningBg,
                            fgColor = StatusWarningFg,
                            icon = Icons.Rounded.ErrorOutline,
                            text = appUpdateState.message
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    AppUpdateState.NotConfigured -> {
                        SoftStatusBanner(
                            bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            fgColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Rounded.SystemUpdate,
                            text = "Masukkan alamat repositori GitHub Anda (contoh: namauser/dsaku-guru). APK yang di-build dari GitHub Actions akan otomatis terisi tanpa perlu mengetik ulang."
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    AppUpdateState.Checking -> {
                        SoftStatusBanner(
                            bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            fgColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Rounded.Sync,
                            text = "Sedang memeriksa rilis APK terbaru di GitHub..."
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    AppUpdateState.Idle -> Unit
                }

                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("Repositori GitHub (owner/repo atau URL)") },
                    placeholder = { Text("contoh: sekolahkita/dsaku-guru") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_github_repo_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveGithubRepo(repoInput) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_save_github_repo_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Repo")
                    }

                    Button(
                        onClick = {
                            if (repoInput.trim() != githubUpdateRepo.trim() && repoInput.isNotBlank()) {
                                onSaveGithubRepo(repoInput)
                            } else {
                                onCheckForUpdate()
                            }
                        },
                        enabled = appUpdateState !is AppUpdateState.Checking,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MenuPresensiStart,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_check_update_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Pembaruan", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showChangePasswordDialog) {
                ChangeOwnPasswordDialog(
                    onDismiss = { showChangePasswordDialog = false },
                    onConfirm = { oldPass, newPass ->
                        showChangePasswordDialog = false
                        onChangeOwnPassword(oldPass, newPass)
                    }
                )
            }

            if (showResetAllConfirm) {
                AlertDialog(
                    onDismissRequest = { showResetAllConfirm = false },
                    icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = StatusErrorFg) },
                    title = { Text("Reset Semua Akun Guru?", fontWeight = FontWeight.Bold) },
                    text = {
                        Text(
                            "Seluruh akun guru yang terdaftar akan dihapus dan harus mendaftar ulang. Akun Admin Anda tetap aman.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showResetAllConfirm = false
                                onAdminResetAllAccounts()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusErrorFg, contentColor = Color.White)
                        ) {
                            Text("Ya, Reset Semua")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showResetAllConfirm = false }) {
                            Text("Batal")
                        }
                    }
                )
            }

            // Day / Night Theme Mode SoftCard
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Text(
                    text = "Tampilan Siang & Malam",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pilih mode tampilan yang paling nyaman untuk mata Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SoftSegmentedControl(
                    items = AppThemeMode.entries,
                    selectedItem = themeMode,
                    labelProvider = { it.label },
                    onSelect = onSelectThemeMode
                )
            }

            // Top 2-Column Plush Number Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SoftCard(modifier = Modifier.weight(1f), contentPadding = 18.dp) {
                    Text(
                        text = totalLocalDocs.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Arsip Lokal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SoftCard(modifier = Modifier.weight(1f), contentPadding = 18.dp) {
                    Text(
                        text = syncedDocsCount.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Cloud Supabase",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Supabase Status + Warm Gold Progress Bars
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                when (supabaseState) {
                    is SupabaseConnectionState.Connected -> {
                        SoftStatusBanner(
                            bgColor = StatusSuccessBg,
                            fgColor = StatusSuccessFg,
                            icon = Icons.Rounded.CloudDone,
                            text = supabaseState.message
                        )
                    }
                    is SupabaseConnectionState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Memeriksa koneksi Supabase...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is SupabaseConnectionState.Error -> {
                        SoftStatusBanner(
                            bgColor = StatusErrorBg,
                            fgColor = StatusErrorFg,
                            icon = Icons.Rounded.ErrorOutline,
                            text = supabaseState.message
                        )
                    }
                    is SupabaseConnectionState.NotConfigured -> {
                        SoftStatusBanner(
                            bgColor = StatusWarningBg,
                            fgColor = StatusWarningFg,
                            icon = Icons.Rounded.CloudOff,
                            text = "Tambahkan SUPABASE_URL dan SUPABASE_ANON_KEY di Secrets AI Studio (preview) atau GitHub Secrets (APK GitHub) lalu build ulang untuk mengaktifkan sinkronisasi cloud."
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1-Click Auto-Sync Toggle Row
                val timeFormatter = remember {
                    SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("id-ID"))
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Sinkronisasi Otomatis (1-Klik)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (lastSyncedAt != null) {
                                    "Aktif otomatis saat buka app, buat dokumen & jaringan pulih • Terakhir ${timeFormatter.format(Date(lastSyncedAt))}"
                                } else {
                                    "Sinkron otomatis saat buka aplikasi, buat dokumen baru & saat internet kembali aktif."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoSyncEnabled,
                            onCheckedChange = onToggleAutoSync,
                            modifier = Modifier.testTag("auto_sync_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                SoftGoldProgressBar(
                    title = "Sinkronisasi Supabase",
                    valueLabel = "$syncedDocsCount / $totalLocalDocs",
                    progress = syncRatio
                )

                Spacer(modifier = Modifier.height(14.dp))

                SoftGoldProgressBar(
                    title = "Kelengkapan Identitas Guru",
                    valueLabel = "${(profileCompleteness * 100).toInt()}%",
                    progress = profileCompleteness
                )

                Spacer(modifier = Modifier.height(18.dp))

                SoftGlowingPillButton(
                    text = if (isSyncing) "Menyinkronkan..." else "Sinkron Sekarang",
                    icon = Icons.Rounded.Sync,
                    enabled = !isSyncing,
                    onClick = onSyncNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_supabase_now_button")
                )

                Spacer(modifier = Modifier.height(10.dp))

                val sqlContext = LocalContext.current
                OutlinedButton(
                    onClick = {
                        val clipboard = sqlContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("D'SAKU GURU Supabase SQL", SupabaseClientFactory.setupSqlSchema)
                        )
                        Toast.makeText(
                            sqlContext,
                            "Skrip SQL 11 tabel disalin! Tempel & jalankan di Supabase SQL Editor.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("copy_supabase_sql_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Salin Skrip SQL Supabase (11 Tabel)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Teacher Profile Form SoftCard
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Text(
                    text = "Identitas Guru & Sekolah (SD / SMP)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Otomatis mengisi kop dan tanda tangan pada setiap perangkat ajar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                SoftSegmentedControl(
                    items = JenjangPendidikan.entries,
                    selectedItem = defaultJenjang,
                    labelProvider = { "Jenjang ${it.label}" },
                    onSelect = { defaultJenjang = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = namaGuru,
                        onValueChange = { namaGuru = it },
                        label = { Text("Nama Guru Kelas / Mapel") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nipGuru,
                        onValueChange = { nipGuru = it },
                        label = { Text("NIP Guru") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = namaSekolah,
                        onValueChange = { namaSekolah = it },
                        label = { Text("Nama Sekolah (SD/MI/SMP/MTs)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = kepalaSekolah,
                        onValueChange = { kepalaSekolah = it },
                        label = { Text("Nama Kepala Sekolah") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nipKepalaSekolah,
                        onValueChange = { nipKepalaSekolah = it },
                        label = { Text("NIP Kepala Sekolah") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = kota,
                            onValueChange = { kota = it },
                            label = { Text("Kota/Kabupaten") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tahunAjaran,
                            onValueChange = { tahunAjaran = it },
                            label = { Text("Tahun Ajaran") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                SoftGlowingPillButton(
                    text = "Simpan Profil Guru",
                    icon = Icons.Rounded.Save,
                    onClick = {
                        onSaveProfile(
                            TeacherProfile(
                                namaGuru = namaGuru.ifBlank { "Guru SD/SMP" },
                                nipGuru = nipGuru.ifBlank { "-" },
                                namaSekolah = namaSekolah.ifBlank { "SDN / SMPN 01 Nusantara" },
                                kepalaSekolah = kepalaSekolah.ifBlank { "Kepala Sekolah" },
                                nipKepalaSekolah = nipKepalaSekolah.ifBlank { "-" },
                                kota = kota.ifBlank { "Indonesia" },
                                tahunAjaran = tahunAjaran.ifBlank { "2026/2027" },
                                defaultJenjang = defaultJenjang
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_profile_button")
                )
            }
        }
    }
}

@Composable
private fun SoftStatusBanner(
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

@Composable
private fun ChangeOwnPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (currentPassword: String, newPassword: String) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LockReset, contentDescription = null) },
        title = { Text("Reset / Ubah Kata Sandi", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; localError = null },
                    label = { Text("Kata Sandi Saat Ini") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Kata Sandi Baru (min. 6 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Ulangi Kata Sandi Baru") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusErrorFg
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPassword.isEmpty() -> localError = "Masukkan kata sandi saat ini."
                        newPassword.length < 6 -> localError = "Kata sandi baru minimal 6 karakter."
                        newPassword != confirmPassword -> localError = "Konfirmasi kata sandi tidak cocok."
                        else -> onConfirm(currentPassword, newPassword)
                    }
                }
            ) {
                Text("Simpan Sandi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

