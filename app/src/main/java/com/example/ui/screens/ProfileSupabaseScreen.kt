package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateState
import com.example.data.remote.SupabaseClientFactory
import com.example.model.JenjangHelper
import com.example.model.JenjangPendidikan
import com.example.model.RegistrationRoleType
import com.example.model.SupabaseConnectionState
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.model.WhatsAppHelper
import com.example.notification.NotificationSettings
import com.example.ui.components.AppLockSettingsDialog
import com.example.ui.components.EditSchoolLetterheadDialog
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.NotificationSettingsDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.ApkDownloadState
import com.example.util.AppLockHelper
import com.example.util.ProfilePhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileSupabaseScreen(
    currentUser: UserAccount,
    pendingUsersCount: Int,
    teacherProfile: TeacherProfile,
    userPhotoPath: String?,
    isDarkTheme: Boolean,
    supabaseState: SupabaseConnectionState,
    isSyncing: Boolean,
    autoSyncEnabled: Boolean,
    lastSyncedAt: Long?,
    totalLocalDocs: Int,
    syncedDocsCount: Int,
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    githubUpdateRepo: String = BuildConfig.GITHUB_UPDATE_REPO,
    notificationSettings: NotificationSettings = NotificationSettings(),
    schedulesCount: Int = 0,
    appLockEnabled: Boolean = false,
    appLockTimeoutSeconds: Int = 0,
    onToggleTheme: () -> Unit,
    onPickUserPhotoUri: (Uri) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onUpdateNotificationSettings: (NotificationSettings) -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onSelectAppLockTimeout: (Int) -> Unit = {},
    onLockAppNow: () -> Unit = {},
    onOpenDeviceSecuritySettings: () -> Unit = {},
    onSaveProfile: (TeacherProfile) -> Unit,
    onSyncNow: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenPrincipalDashboard: () -> Unit = {},
    onOpenPortfolio: () -> Unit = {},
    onOpenUpgrade: () -> Unit = {},
    onOpenGuide: () -> Unit,
    onSaveGithubRepo: (String) -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onStartInAppUpdate: (AppReleaseInfo) -> Unit = {},
    onInstallDownloadedApk: (String) -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit = {},
    onCancelApkDownload: () -> Unit = {},
    onResetApkDownload: () -> Unit = {},
    onOpenUpdateUrl: (String) -> Unit = {},
    onChangeOwnPassword: (currentPassword: String, newPassword: String) -> Unit,
    onLogout: () -> Unit,
    quickActionsMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var showIdentityDialog by remember { mutableStateOf(false) }
    var showKopDialog by remember { mutableStateOf(false) }
    var showCloudDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickUserPhotoUri(uri)
        }
    }
    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val cloudSubtitle = when {
        isSyncing -> "Sedang menyinkronkan..."
        supabaseState is SupabaseConnectionState.Connected -> "Terhubung • $syncedDocsCount/$totalLocalDocs arsip"
        supabaseState is SupabaseConnectionState.Error -> "Perlu sinkron ulang"
        else -> "Mode lokal"
    }

    val updateSubtitle = when (appUpdateState) {
        is AppUpdateState.UpdateAvailable -> "Versi baru ${appUpdateState.release.tagName} tersedia"
        is AppUpdateState.Checking -> "Memeriksa pembaruan..."
        is AppUpdateState.UpToDate -> "Sudah versi terbaru (v${BuildConfig.VERSION_NAME})"
        else -> "Versi v${BuildConfig.VERSION_NAME}"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Shared 3-Dot Quick Actions Menu (includes Sync, Theme, Notifications & Logout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profil",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (quickActionsMenu != null) {
                    quickActionsMenu()
                } else {
                    SoftIconCircleButton(
                        icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Ganti ke Mode Siang" else "Ganti ke Mode Malam",
                        onClick = onToggleTheme,
                        tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("profile_theme_icon_toggle")
                    )
                }
            }

            // Compact User Identity Card with Editable Profile Photo
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarCircle(
                        fullName = currentUser.fullName,
                        photoPath = userPhotoPath,
                        size = 64.dp,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        showEditBadge = true,
                        onClick = launchPhotoPicker,
                        modifier = Modifier.testTag("profile_avatar_button")
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = currentUser.fullName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = currentUser.role.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentUser.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Admin User Management Dashboard Card (Placed exclusively in Menu Profil for Admin)
            if (currentUser.role == UserRole.ADMIN) {
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_admin_button"),
                    onClick = onOpenAdminDashboard,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dashboard Admin Pengguna",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (pendingUsersCount > 0) {
                                    "$pendingUsersCount pendaftaran guru menunggu persetujuan Anda"
                                } else {
                                    "Kelola akun guru, persetujuan registrasi & kirim pesan"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pendingUsersCount > 0) StatusWarningFg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (pendingUsersCount > 0) {
                            Surface(color = StatusWarningBg, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = "$pendingUsersCount Baru",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusWarningFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // School Monitoring Dashboard Card (Admin only — Kepala Sekolah accesses Dashboard on Beranda)
            if (currentUser.role == UserRole.ADMIN) {
                val npsnLabel = teacherProfile.npsn.filter { it in '0'..'9' }.take(8)
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_principal_button"),
                    onClick = onOpenPrincipalDashboard,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(StatusWarningBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = StatusWarningFg,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Monitoring Sekolah (NPSN)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (npsnLabel.length == 8) {
                                    "Total guru, siswa, jadwal & kelas kosong (NPSN: $npsnLabel)"
                                } else {
                                    "Lengkapi 8 digit NPSN di Identitas untuk menampilkan sekolah Anda"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (npsnLabel.length == 8) MaterialTheme.colorScheme.onSurfaceVariant else StatusWarningFg
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Clean Grouped Menu Actions Card (Zero Clutter)
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 6.dp) {
                val npsnSubtitle = teacherProfile.npsn.filter { it in '0'..'9' }.let {
                    if (it.length == 8) "NPSN $it" else "NPSN belum diisi"
                }
                val effectiveRoleLabel = if (currentUser.role == UserRole.ADMIN) {
                    currentUser.role.label
                } else {
                    teacherProfile.effectiveRoleType(currentUser.role).label
                }
                val effectiveJenjangRow = JenjangHelper.resolveEffectiveJenjang(
                    schoolName = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName },
                    storedJenjang = teacherProfile.defaultJenjang
                )
                ProfileMenuRow(
                    icon = Icons.Rounded.Badge,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Identitas Guru & Sekolah",
                    subtitle = "$effectiveRoleLabel • ${effectiveJenjangRow.code} • $npsnSubtitle • ${teacherProfile.tahunAjaran}",
                    onClick = { showIdentityDialog = true },
                    modifier = Modifier.testTag("profile_identity_menu_row")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                val kopConfigured = teacherProfile.hasCustomKop()
                val kopSubtitle = if (kopConfigured) {
                    val hasKiri = teacherProfile.kopLogoPath.isNotBlank()
                    val hasKanan = teacherProfile.kopLogoKananPath.isNotBlank()
                    val logoInfo = when {
                        hasKiri && hasKanan -> " • Logo kiri & kanan aktif"
                        hasKiri -> " • Logo kiri aktif"
                        hasKanan -> " • Logo kanan aktif"
                        else -> ""
                    }
                    "Aktif untuk cetak PDF, Word, SK & Surat$logoInfo"
                } else {
                    "Atur instansi, alamat, kontak & logo kiri/kanan"
                }
                ProfileMenuRow(
                    icon = Icons.Rounded.AccountBalance,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Kop Sekolah",
                    subtitle = kopSubtitle,
                    highlightSubtitle = kopConfigured,
                    badgeText = if (kopConfigured) "Aktif" else null,
                    onClick = { showKopDialog = true },
                    modifier = Modifier.testTag("profile_kop_menu_row")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                ProfileMenuRow(
                    icon = Icons.Rounded.Language,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Portofolio & Link CV Guru",
                    subtitle = "Link khusus, CV pribadi, perangkat ajar, link pendek & kartu QR",
                    badgeText = "Baru",
                    onClick = onOpenPortfolio,
                    modifier = Modifier.testTag("profile_portfolio_menu_row")
                )

                if (currentUser.role != UserRole.ADMIN) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )

                    ProfileMenuRow(
                        icon = Icons.Rounded.WorkspacePremium,
                        iconTint = GoldAccent,
                        title = "Upgrade Kuota AI (BRI / QRIS)",
                        subtitle = "Tambah batas generate dokumen harian via transfer BRI atau QRIS",
                        badgeText = "Pro",
                        onClick = onOpenUpgrade,
                        modifier = Modifier.testTag("profile_upgrade_menu_row")
                    )
                }

                if (currentUser.role == UserRole.ADMIN) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )

                    ProfileMenuRow(
                        icon = if (supabaseState is SupabaseConnectionState.Connected) {
                            Icons.Rounded.CloudDone
                        } else {
                            Icons.Rounded.CloudOff
                        },
                        iconTint = if (supabaseState is SupabaseConnectionState.Connected) {
                            StatusSuccessFg
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        title = "Sinkronisasi Cloud",
                        subtitle = cloudSubtitle,
                        trailingContent = if (isSyncing) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        onClick = { showCloudDialog = true },
                        modifier = Modifier.testTag("profile_cloud_menu_row")
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                val notifSubtitle = when {
                    notificationSettings.scheduleReminderEnabled && notificationSettings.adminMessageNotifEnabled ->
                        "Jadwal (${notificationSettings.reminderLeadMinutes} mnt) & Pesan Admin aktif"
                    notificationSettings.scheduleReminderEnabled ->
                        "Pengingat Jadwal aktif (${notificationSettings.reminderLeadMinutes} mnt sebelum)"
                    notificationSettings.adminMessageNotifEnabled ->
                        "Notifikasi Pesan Admin aktif"
                    else -> "Nonaktif"
                }

                ProfileMenuRow(
                    icon = Icons.Rounded.NotificationsActive,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Notifikasi & Pengingat HP",
                    subtitle = notifSubtitle,
                    onClick = { showNotificationDialog = true },
                    modifier = Modifier.testTag("profile_notification_menu_row")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                val isUpdateAvailable = appUpdateState is AppUpdateState.UpdateAvailable
                ProfileMenuRow(
                    icon = Icons.Rounded.SystemUpdate,
                    iconTint = MenuPresensiStart,
                    title = if (appUpdateState is AppUpdateState.UpdateAvailable) {
                        "Versi Tersedia (${appUpdateState.release.tagName})"
                    } else {
                        "Cek Pembaruan"
                    },
                    subtitle = if (isUpdateAvailable) {
                        "Ketuk untuk lihat Ringkasan Fitur Terbaru & perbarui"
                    } else {
                        updateSubtitle
                    },
                    highlightSubtitle = isUpdateAvailable,
                    badgeText = if (isUpdateAvailable) "Baru" else null,
                    onClick = {
                        showUpdateDialog = true
                        if (!isUpdateAvailable && appUpdateState !is AppUpdateState.Checking) {
                            onCheckForUpdate()
                        }
                    },
                    modifier = Modifier.testTag("profile_check_update_button")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                ProfileMenuRow(
                    icon = Icons.Rounded.Fingerprint,
                    iconTint = if (appLockEnabled) MenuPresensiStart else MaterialTheme.colorScheme.primary,
                    title = "Kunci Aplikasi",
                    subtitle = if (appLockEnabled) {
                        "Aktif • ${AppLockHelper.formatTimeoutLabel(appLockTimeoutSeconds)}"
                    } else {
                        "Sidik jari, pola, atau PIN HP"
                    },
                    highlightSubtitle = appLockEnabled,
                    badgeText = if (appLockEnabled) "Aktif" else null,
                    onClick = { showAppLockDialog = true },
                    modifier = Modifier.testTag("profile_app_lock_button")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                ProfileMenuRow(
                    icon = Icons.Rounded.LockReset,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Ubah Kata Sandi",
                    subtitle = "Perbarui sandi masuk akun Anda",
                    onClick = { showChangePasswordDialog = true },
                    modifier = Modifier.testTag("profile_reset_password_button")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                ProfileMenuRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Panduan Penggunaan",
                    subtitle = "Cara pakai fitur guru & Asisten AI",
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("profile_open_panduan_card")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAppLockDialog) {
        AppLockSettingsDialog(
            enabled = appLockEnabled,
            timeoutSeconds = appLockTimeoutSeconds,
            onToggleEnabled = onToggleAppLock,
            onSelectTimeout = onSelectAppLockTimeout,
            onLockNow = {
                showAppLockDialog = false
                onLockAppNow()
            },
            onOpenSecuritySettings = onOpenDeviceSecuritySettings,
            onDismiss = { showAppLockDialog = false }
        )
    }

    if (showNotificationDialog) {
        NotificationSettingsDialog(
            settings = notificationSettings,
            schedulesCount = schedulesCount,
            onUpdateSettings = onUpdateNotificationSettings,
            onSendTestNotification = onSendTestNotification,
            onDismiss = { showNotificationDialog = false }
        )
    }

    // Dialog 1: Popup Pembaruan Langsung di Dalam Aplikasi (auto-opens on "Cek Pembaruan")
    if (showUpdateDialog) {
        InAppUpdateDialog(
            appUpdateState = appUpdateState,
            apkDownloadState = apkDownloadState,
            githubUpdateRepo = githubUpdateRepo,
            allowRepoConfig = true,
            isAdmin = currentUser.role == UserRole.ADMIN,
            onDismiss = {
                showUpdateDialog = false
                onResetApkDownload()
            },
            onRecheck = onCheckForUpdate,
            onSaveRepo = onSaveGithubRepo,
            onStartDirectUpdate = onStartInAppUpdate,
            onInstallDownloadedApk = onInstallDownloadedApk,
            onOpenInstallPermissionSettings = onOpenInstallPermissionSettings,
            onCancelDownload = onCancelApkDownload,
            onOpenBrowserUrl = { url ->
                showUpdateDialog = false
                onResetApkDownload()
                onOpenUpdateUrl(url)
            }
        )
    }

    // Dialog 2: Edit Identitas Guru & Sekolah
    if (showIdentityDialog) {
        EditTeacherIdentityDialog(
            initialProfile = teacherProfile,
            userRole = currentUser.role,
            onDismiss = { showIdentityDialog = false },
            onSave = { updated ->
                showIdentityDialog = false
                onSaveProfile(updated)
            }
        )
    }

    if (showKopDialog) {
        EditSchoolLetterheadDialog(
            userId = currentUser.id,
            initialProfile = teacherProfile,
            fallbackSchoolName = currentUser.schoolName,
            onDismiss = { showKopDialog = false },
            onSave = { updated ->
                showKopDialog = false
                onSaveProfile(updated)
            }
        )
    }

    // Dialog 3: Sinkronisasi Cloud (khusus Admin)
    if (showCloudDialog && currentUser.role == UserRole.ADMIN) {
        CloudSyncDialog(
            supabaseState = supabaseState,
            isSyncing = isSyncing,
            autoSyncEnabled = autoSyncEnabled,
            lastSyncedAt = lastSyncedAt,
            totalLocalDocs = totalLocalDocs,
            syncedDocsCount = syncedDocsCount,
            isAdmin = currentUser.role == UserRole.ADMIN,
            onToggleAutoSync = onToggleAutoSync,
            onSyncNow = onSyncNow,
            onCopySql = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(
                    ClipData.newPlainText("D'SAKU GURU Supabase SQL", SupabaseClientFactory.setupSqlSchema)
                )
                Toast.makeText(
                    context,
                    "Skrip SQL 14 tabel disalin ke clipboard.",
                    Toast.LENGTH_LONG
                ).show()
            },
            onDismiss = { showCloudDialog = false }
        )
    }

    // Dialog 4: Ubah Kata Sandi
    if (showChangePasswordDialog) {
        ChangeOwnPasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onConfirm = { oldPass, newPass ->
                showChangePasswordDialog = false
                onChangeOwnPassword(oldPass, newPass)
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    highlightSubtitle: Boolean = false,
    badgeText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (highlightSubtitle) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (highlightSubtitle) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = StatusSuccessBg,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StatusSuccessFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        if (trailingContent != null) {
            trailingContent()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}



@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditTeacherIdentityDialog(
    initialProfile: TeacherProfile,
    userRole: UserRole,
    onDismiss: () -> Unit,
    onSave: (TeacherProfile) -> Unit
) {
    var namaGuru by remember { mutableStateOf(initialProfile.namaGuru) }
    var nipGuru by remember { mutableStateOf(initialProfile.nipGuru) }
    var whatsappNumber by remember { mutableStateOf(initialProfile.whatsappNumber) }
    var namaSekolah by remember { mutableStateOf(initialProfile.namaSekolah) }
    var npsn by remember { mutableStateOf(initialProfile.npsn.filter { it in '0'..'9' }.take(8)) }
    var kepalaSekolah by remember { mutableStateOf(initialProfile.kepalaSekolah) }
    var nipKepalaSekolah by remember { mutableStateOf(initialProfile.nipKepalaSekolah) }
    var kota by remember { mutableStateOf(initialProfile.kota) }
    var tahunAjaran by remember { mutableStateOf(initialProfile.tahunAjaran) }

    val roleType = initialProfile.effectiveRoleType(userRole)
    val fixedJenjang = remember(namaSekolah, initialProfile.defaultJenjang) {
        JenjangHelper.resolveEffectiveJenjang(namaSekolah, initialProfile.defaultJenjang)
    }
    val allowedSubjects = remember(roleType, fixedJenjang) {
        RegistrationRoleType.allowedSubjectsFor(roleType, fixedJenjang)
    }
    var selectedSubjects by remember(roleType, fixedJenjang) {
        mutableStateOf(
            RegistrationRoleType.sanitizeSelectedSubjects(
                roleType = roleType,
                jenjang = fixedJenjang,
                selected = initialProfile.mataPelajaranDiampu
            )
        )
    }
    val waInvalid = whatsappNumber.isNotEmpty() && !WhatsAppHelper.isValid(whatsappNumber)
    val mapelMissing = roleType == RegistrationRoleType.GURU_MAPEL && selectedSubjects.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Identitas Guru & Sekolah", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Read-only Peran & Jenjang summary (SD/SMP choice removed from Identitas)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peran & Jenjang Terdaftar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val displayRoleLabel = if (userRole == UserRole.ADMIN) {
                                userRole.label
                            } else {
                                roleType.label
                            }
                            Text(
                                text = "$displayRoleLabel • ${fixedJenjang.label}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = fixedJenjang.code,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Mata Pelajaran sesuai peran & pilihan user saat daftar (disembunyikan untuk Kepala Sekolah)
                if (roleType != RegistrationRoleType.KEPALA_SEKOLAH) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_mapel_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mata Pelajaran yang Diampu",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            when (roleType) {
                                RegistrationRoleType.GURU_KELAS -> {
                                    Text(
                                        text = if (fixedJenjang == JenjangPendidikan.SD) {
                                            "Semua mapel kelas SD otomatis aktif kecuali Pendidikan Agama & PJOK (${allowedSubjects.size} mapel)."
                                        } else {
                                            "Semua mata pelajaran ${fixedJenjang.code} otomatis aktif untuk peran Guru Kelas (${allowedSubjects.size} mapel)."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = allowedSubjects.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                RegistrationRoleType.GURU_BK -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "✓ ${RegistrationRoleType.SUBJECT_BK}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                    Text(
                                        text = "Sesuai peran Guru BK.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RegistrationRoleType.GURU_MAPEL -> {
                                    Text(
                                        text = if (fixedJenjang == JenjangPendidikan.SD) {
                                            "Mata pelajaran khusus Guru Mapel SD (Pendidikan Agama / PJOK):"
                                        } else {
                                            "Mata pelajaran ${fixedJenjang.code} yang Anda ampu:"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        allowedSubjects.forEach { mapel ->
                                            val isChecked = selectedSubjects.any { it.equals(mapel, ignoreCase = true) }
                                            FilterChip(
                                                selected = isChecked,
                                                onClick = {
                                                    selectedSubjects = if (isChecked) {
                                                        selectedSubjects.filterNot { it.equals(mapel, ignoreCase = true) }
                                                    } else {
                                                        selectedSubjects + mapel
                                                    }
                                                },
                                                label = { Text(mapel) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("profile_mapel_chip_${mapel.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                    if (mapelMissing) {
                                        Text(
                                            text = "Pilih minimal 1 mata pelajaran.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusErrorFg
                                        )
                                    }
                                }
                                RegistrationRoleType.KEPALA_SEKOLAH -> Unit
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = namaGuru,
                    onValueChange = { namaGuru = it },
                    label = { Text("Nama Guru") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nipGuru,
                    onValueChange = { nipGuru = it },
                    label = { Text("NIP Guru") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = { whatsappNumber = WhatsAppHelper.formatInput(it) },
                    label = { Text("Nomor WhatsApp (WA)") },
                    placeholder = { Text("cth: 081234567890") },
                    isError = waInvalid,
                    supportingText = {
                        if (waInvalid) Text("Nomor WA minimal 10 digit angka.")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_wa_input")
                )
                OutlinedTextField(
                    value = namaSekolah,
                    onValueChange = { namaSekolah = it },
                    label = { Text("Nama Sekolah") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = npsn,
                    onValueChange = { npsn = it.filter { ch -> ch in '0'..'9' }.take(8) },
                    label = { Text("NPSN Sekolah (8 Digit Angka)") },
                    placeholder = { Text("cth: 20219876") },
                    supportingText = {
                        Text(
                            if (npsn.isEmpty()) "Menghubungkan akun Anda dengan Kepala Sekolah satu instansi"
                            else if (npsn.length == 8) "Format NPSN valid (8 digit)"
                            else "NPSN wajib tepat 8 digit angka (${npsn.length}/8)"
                        )
                    },
                    isError = npsn.isNotEmpty() && npsn.length != 8,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_npsn_input")
                )
                OutlinedTextField(
                    value = kepalaSekolah,
                    onValueChange = { kepalaSekolah = it },
                    label = { Text("Kepala Sekolah") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nipKepalaSekolah,
                    onValueChange = { nipKepalaSekolah = it },
                    label = { Text("NIP Kepala Sekolah") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kota,
                        onValueChange = { kota = it },
                        label = { Text("Kota") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tahunAjaran,
                        onValueChange = { tahunAjaran = it },
                        label = { Text("Thn Ajaran") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalSubjects = RegistrationRoleType.sanitizeSelectedSubjects(
                        roleType = roleType,
                        jenjang = fixedJenjang,
                        selected = selectedSubjects
                    )
                    onSave(
                        initialProfile.copy(
                            namaGuru = namaGuru.ifBlank { "Guru SD/SMP/SMA" },
                            nipGuru = nipGuru.ifBlank { "-" },
                            namaSekolah = namaSekolah.ifBlank { "SDN / SMPN / SMAN 01 Nusantara" },
                            kepalaSekolah = kepalaSekolah.ifBlank { "Kepala Sekolah" },
                            nipKepalaSekolah = nipKepalaSekolah.ifBlank { "-" },
                            kota = kota.ifBlank { "Indonesia" },
                            tahunAjaran = tahunAjaran.ifBlank { "2026/2027" },
                            defaultJenjang = fixedJenjang,
                            isGuruKelasSd = roleType == RegistrationRoleType.GURU_KELAS && fixedJenjang == JenjangPendidikan.SD,
                            mataPelajaranDiampu = finalSubjects,
                            npsn = npsn.filter { it in '0'..'9' }.take(8),
                            teacherRoleType = if (userRole == UserRole.ADMIN) "" else roleType.code,
                            whatsappNumber = whatsappNumber.filter { it in '0'..'9' }.take(15)
                        )
                    )
                },
                enabled = (npsn.isEmpty() || npsn.length == 8) && !waInvalid && !mapelMissing,
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun CloudSyncDialog(
    supabaseState: SupabaseConnectionState,
    isSyncing: Boolean,
    autoSyncEnabled: Boolean,
    lastSyncedAt: Long?,
    totalLocalDocs: Int,
    syncedDocsCount: Int,
    isAdmin: Boolean,
    onToggleAutoSync: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onCopySql: () -> Unit,
    onDismiss: () -> Unit
) {
    val timeFormatter = remember {
        SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (supabaseState is SupabaseConnectionState.Connected) {
                    Icons.Rounded.CloudDone
                } else {
                    Icons.Rounded.CloudOff
                },
                contentDescription = null,
                tint = if (supabaseState is SupabaseConnectionState.Connected) StatusSuccessFg else MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Sinkronisasi Cloud", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (supabaseState) {
                    is SupabaseConnectionState.Connected -> SoftStatusBanner(
                        bgColor = StatusSuccessBg,
                        fgColor = StatusSuccessFg,
                        icon = Icons.Rounded.CloudDone,
                        text = "${supabaseState.message} ($syncedDocsCount/$totalLocalDocs arsip)"
                    )
                    is SupabaseConnectionState.Error -> SoftStatusBanner(
                        bgColor = StatusErrorBg,
                        fgColor = StatusErrorFg,
                        icon = Icons.Rounded.ErrorOutline,
                        text = supabaseState.message
                    )
                    is SupabaseConnectionState.Checking -> SoftStatusBanner(
                        bgColor = MaterialTheme.colorScheme.primaryContainer,
                        fgColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.Sync,
                        text = "Memeriksa koneksi cloud..."
                    )
                    is SupabaseConnectionState.NotConfigured -> SoftStatusBanner(
                        bgColor = StatusWarningBg,
                        fgColor = StatusWarningFg,
                        icon = Icons.Rounded.CloudOff,
                        text = "Database belum dikonfigurasi."
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sinkron Otomatis",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (lastSyncedAt != null) {
                                "Terakhir sinkron ${timeFormatter.format(Date(lastSyncedAt))}"
                            } else {
                                "Otomatis saat online"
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

                if (isAdmin) {
                    OutlinedButton(
                        onClick = onCopySql,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("copy_supabase_sql_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin Skrip SQL Database")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSyncNow,
                enabled = !isSyncing,
                modifier = Modifier.testTag("sync_supabase_now_button")
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSyncing) "Menyinkronkan..." else "Sinkron Sekarang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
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
        title = { Text("Ubah Kata Sandi", fontWeight = FontWeight.Bold) },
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
