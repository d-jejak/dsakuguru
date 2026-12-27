package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.ai.AiQuotaHelper
import com.example.ai.AiQuotaStatus
import com.example.ai.DailyAiQuotaPolicy
import com.example.model.AdminActivitySnapshot
import com.example.model.AiHealthCheckState
import com.example.model.TeacherActivityDigest
import com.example.model.UserAccount
import com.example.model.UserActivityItem
import com.example.model.UserActivityType
import com.example.model.UserRole
import com.example.util.AwardsPosterExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuJadwalStart
import com.example.ui.theme.MenuJurnalStart
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AdminActivityFilter(val label: String) {
    ALL("Semua"),
    AI("Generate AI"),
    LOGIN("Login"),
    PERFORMANCE("Kinerja Guru")
}

/**
 * Admin-only configurable daily AI document quota card (default 10 docs/day per teacher).
 * Allows adjusting the school-wide daily cap, choosing quick presets, toggling Admin exemption,
 * and pushing the policy to Cloud Supabase (`dsaku_app_settings`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDailyQuotaPolicyCard(
    policy: DailyAiQuotaPolicy,
    isSaving: Boolean,
    onSavePolicy: (defaultDailyLimit: Int, adminExempt: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var draftLimit by remember(policy.defaultDailyLimit) {
        mutableIntStateOf(policy.defaultDailyLimit)
    }
    var draftAdminExempt by remember(policy.adminExempt) {
        mutableStateOf(policy.adminExempt)
    }

    LaunchedEffect(policy.defaultDailyLimit, policy.adminExempt) {
        draftLimit = policy.defaultDailyLimit
        draftAdminExempt = policy.adminExempt
    }

    val hasChanges = draftLimit != policy.defaultDailyLimit || draftAdminExempt != policy.adminExempt
    val customCount = policy.perUserLimits.size

    SoftCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(GoldAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Atur Kuota Harian Guru",
                    tint = GoldAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Batas Kuota AI Harian per Guru",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "Batasi maksimal dokumen AI per guru per hari agar kuota sekolah awet untuk ratusan guru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Stepper Row with 48.dp touch targets
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        draftLimit = (draftLimit - 1).coerceAtLeast(DailyAiQuotaPolicy.MIN_DAILY_LIMIT)
                    },
                    enabled = !isSaving && draftLimit > DailyAiQuotaPolicy.MIN_DAILY_LIMIT,
                    modifier = Modifier.testTag("admin_quota_minus_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi kuota harian",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$draftLimit Dokumen / Hari",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = VioletPrimary
                    )
                    Text(
                        text = "Standar berlaku untuk semua guru (reset 00.00)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        draftLimit = (draftLimit + 1).coerceAtMost(DailyAiQuotaPolicy.MAX_DAILY_LIMIT)
                    },
                    enabled = !isSaving && draftLimit < DailyAiQuotaPolicy.MAX_DAILY_LIMIT,
                    modifier = Modifier.testTag("admin_quota_plus_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah kuota harian",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Preset Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DailyAiQuotaPolicy.PRESET_LIMITS.forEach { preset ->
                FilterChip(
                    selected = draftLimit == preset,
                    onClick = { draftLimit = preset },
                    label = {
                        Text(
                            text = if (preset == DailyAiQuotaPolicy.DEFAULT_DAILY_LIMIT) "$preset/hari (Standar)" else "$preset/hari",
                            fontWeight = if (draftLimit == preset) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_quota_preset_$preset")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(8.dp))

        // Admin Exemption Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Akun Admin Bebas Limit Harian",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Admin dapat membuat perangkat ajar tanpa dibatasi kuota harian guru.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = draftAdminExempt,
                onCheckedChange = { draftAdminExempt = it },
                enabled = !isSaving,
                modifier = Modifier.testTag("admin_quota_exempt_switch")
            )
        }

        if (customCount > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• $customCount guru memiliki kuota khusus (ubah dari daftar Akun Guru).",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = VioletPrimary
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• Ingin memberi kuota khusus ke guru tertentu? Ketuk nama guru pada tab Akun Guru.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Cloud Sync Status Pill
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (policy.cloudTableMissing) StatusWarningBg else StatusSuccessBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (policy.cloudTableMissing) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = if (policy.cloudTableMissing) StatusWarningFg else StatusSuccessFg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        policy.cloudTableMissing ->
                            "Tabel pengaturan Cloud belum ada. Jalankan Skrip SQL 14 tabel di Profil agar berlaku ke semua HP guru."
                        policy.syncedWithCloud ->
                            "Tersinkron ke Cloud — batas ini otomatis aktif di semua perangkat guru."
                        else ->
                            "Siap disimpan & disinkronkan ke Database."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (policy.cloudTableMissing) StatusWarningFg else StatusSuccessFg
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onSavePolicy(draftLimit, draftAdminExempt) },
            enabled = !isSaving && (hasChanges || !policy.syncedWithCloud),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("admin_save_daily_quota_button")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isSaving) {
                    "Menyimpan Pengaturan..."
                } else if (hasChanges) {
                    "Simpan Batas $draftLimit Dok/Hari"
                } else {
                    "Simpan & Sinkronkan Kuota"
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Admin-only AI Quota & API Health Check panel displaying live check trigger,
 * active limit countdown (per-minute vs daily quota), and Pacific midnight reset info.
 */
@Composable
fun AdminAiLimitCheckCard(
    aiQuotaStatus: AiQuotaStatus?,
    healthCheckState: AiHealthCheckState,
    onCheckLimitNow: () -> Unit,
    checkingModelId: String? = null,
    onCheckSingleModel: ((String) -> Unit)? = null,
    onQuotaExpired: () -> Unit,
    users: List<UserAccount> = emptyList(),
    dailyQuotaPolicy: DailyAiQuotaPolicy = DailyAiQuotaPolicy(),
    activityItems: List<UserActivityItem> = emptyList(),
    isLoadingActivities: Boolean = false,
    onRefreshActivities: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isChecking = healthCheckState is AiHealthCheckState.Checking
    val activeLimitStatus = when {
        healthCheckState is AiHealthCheckState.Limited && healthCheckState.status.isActive() ->
            healthCheckState.status
        aiQuotaStatus != null && aiQuotaStatus.isActive() -> aiQuotaStatus
        else -> null
    }
    val nextDailyResetLabel = remember {
        AiQuotaHelper.formatLocalResetLabel(AiQuotaHelper.computeNextDailyResetMillis())
    }
    val quotaOverview = remember(users, dailyQuotaPolicy, activityItems) {
        computeSchoolQuotaOverview(
            users = users,
            policy = dailyQuotaPolicy,
            activityItems = activityItems
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(VioletPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "Cek Limit AI",
                        tint = VioletPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cek Limit API Asisten AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "Pantau apakah kuota AI tersedia, limit sementara (per menit), atau kuota harian habis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Check Result Card
            when (healthCheckState) {
                is AiHealthCheckState.Checking -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = VioletPrimary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Memeriksa status kuota & respons server Asisten AI...",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                is AiHealthCheckState.Available -> {
                    val bg = if (healthCheckState.primaryLimitedFallbackActive) StatusWarningBg else StatusSuccessBg
                    val fg = if (healthCheckState.primaryLimitedFallbackActive) StatusWarningFg else StatusSuccessFg
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = bg,
                        border = BorderStroke(1.dp, fg.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ai_available_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (healthCheckState.primaryLimitedFallbackActive) {
                                        Icons.Rounded.Schedule
                                    } else {
                                        Icons.Rounded.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${healthCheckState.modelLabel} • ${healthCheckState.latencyMs} ms",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = fg
                                )
                            }
                            Text(
                                text = healthCheckState.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = fg.copy(alpha = 0.92f)
                            )
                            if (quotaOverview.approvedTeachersCount > 0) {
                                val unlimitedExtra = if (quotaOverview.unlimitedTeachersCount > 0) {
                                    " (+${quotaOverview.unlimitedTeachersCount} guru tanpa batas)"
                                } else ""
                                Text(
                                    text = "Sisa jatah generate guru hari ini: ${quotaOverview.limitedRemainingTotal}× lagi " +
                                        "(terpakai ${quotaOverview.usedTodayTotal} dari kapasitas ${quotaOverview.limitedCapacityTotal}× • " +
                                        "${quotaOverview.exhaustedTeachersCount} guru habis limit)$unlimitedExtra.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = fg
                                )
                            } else {
                                Text(
                                    text = "Kuota standar aktif: ${dailyQuotaPolicy.defaultDailyLimit} dok/guru/hari (muat daftar guru untuk total sisa).",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg
                                )
                            }
                            Text(
                                text = "Terakhir dicek: ${formatClockShort(healthCheckState.checkedAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                is AiHealthCheckState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StatusErrorBg,
                        border = BorderStroke(1.dp, StatusErrorFg.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = StatusErrorFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gagal Mengecek Limit AI",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusErrorFg
                                )
                                Text(
                                    text = healthCheckState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusErrorFg.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                is AiHealthCheckState.Idle, is AiHealthCheckState.Limited -> Unit
            }

            if (activeLimitStatus != null) {
                Spacer(modifier = Modifier.height(10.dp))
                AiQuotaStatusBanner(
                    status = activeLimitStatus,
                    onQuotaExpired = onQuotaExpired,
                    onRetryNow = onCheckLimitNow
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val modelStatuses = when (healthCheckState) {
                is AiHealthCheckState.Available -> healthCheckState.modelStatuses
                is AiHealthCheckState.Limited -> healthCheckState.modelStatuses
                is AiHealthCheckState.Error -> healthCheckState.modelStatuses
                else -> emptyList()
            }
            AdminAiModelStatusCards(
                modelStatuses = modelStatuses,
                isChecking = isChecking,
                checkingModelId = checkingModelId,
                onCheckModel = onCheckSingleModel
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onCheckLimitNow,
                enabled = !isChecking && checkingModelId == null,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_check_ai_limit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isChecking) "Sedang Mengecek..." else "Cek Semua Model Sekarang",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Detailed Teacher Daily Quota Remaining Breakdown
        AdminAiQuotaOverviewCard(
            overview = quotaOverview,
            isLoading = isLoadingActivities,
            onRefresh = onRefreshActivities
        )

        // Schedule & Quota Guide Card for Admin
        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = VioletPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Panduan Jadwal Reset Kuota AI Google",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "• Limit Sementara (Per Menit): Terjadi saat banyak guru menekan Generate bersamaan dalam 1 menit. Pulih otomatis dalam 1–2 menit.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• Kuota Harian Habis: Reset harian kuota AI Google terjadi pukul 00.00 waktu Pasifik, yakni sekitar pukul 14.00–15.00 WIB (jadwal reset berikutnya di zona waktu HP Anda: $nextDailyResetLabel).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• Kartu status & hitung mundur otomatis juga tampil di layar Generator guru beserta notifikasi bilah atas HP saat layanan siap kembali.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AdminActivityKpiHeader(
    snapshot: AdminActivitySnapshot,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                Text(
                    text = snapshot.todayCount.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = VioletPrimary
                )
                Text(
                    text = "Aktivitas Hari Ini",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SoftCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                Text(
                    text = snapshot.activeTeachersToday.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = StatusSuccessFg
                )
                Text(
                    text = "Guru Aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SoftCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                Text(
                    text = snapshot.aiGenerationsTotal.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldAccent
                )
                Text(
                    text = "Generate AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Pemantauan Aktivitas Pengguna",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = snapshot.statusNote.ifBlank { "Ketuk Muat Ulang untuk mengambil aktivitas terbaru dari Cloud." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_refresh_activities_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Muat ulang aktivitas",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Segarkan")
                }
            }
        }
    }
}

data class UserFunAward(
    val userKey: String,
    val userName: String,
    val emoji: String,
    val title: String,
    val statText: String,
    val accent: Color
)

data class FunAwardsResult(
    val spotlightAwards: List<UserFunAward>,
    val userLabelMap: Map<String, String>
)

private data class UserActivityStatsAcc(
    val userKey: String,
    var userName: String,
    var totalActions: Int = 0,
    var loginCount: Int = 0,
    var aiCount: Int = 0,
    var perfCount: Int = 0,
    var presensiCount: Int = 0,
    var earlyBirdCount: Int = 0,
    var nightOwlCount: Int = 0,
    val distinctTypes: MutableSet<UserActivityType> = mutableSetOf(),
    val distinctDays: MutableSet<String> = mutableSetOf()
)

fun computeFunUserAwards(
    items: List<UserActivityItem>,
    users: List<UserAccount> = emptyList()
): FunAwardsResult {
    if (items.isEmpty()) return FunAwardsResult(emptyList(), emptyMap())

    // Strictly exclude Admin accounts so only teacher users appear in Fun Awards
    val adminUsers = users.filter { it.role == UserRole.ADMIN }
    val adminIds = adminUsers.mapNotNull { it.id.trim().lowercase().takeIf(String::isNotBlank) }.toSet()
    val adminEmails = adminUsers.mapNotNull { it.email.trim().lowercase().takeIf(String::isNotBlank) }.toSet()
    val adminNames = adminUsers.mapNotNull { it.fullName.trim().lowercase().takeIf(String::isNotBlank) }.toSet()

    fun isAdminActivity(item: UserActivityItem): Boolean {
        val uid = item.userId.trim().lowercase()
        val email = item.userEmail.trim().lowercase()
        val name = item.userName.trim().lowercase()
        if (uid.isNotBlank() && uid in adminIds) return true
        if (email.isNotBlank() && email in adminEmails) return true
        if (name.isNotBlank() && name in adminNames) return true
        if (email.startsWith("admin@")) return true
        if (name == "admin" || name == "administrator" || name == "admin sekolah") return true
        return false
    }

    val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val perfTypes = setOf(
        UserActivityType.KELAS,
        UserActivityType.SISWA,
        UserActivityType.JADWAL,
        UserActivityType.PRESENSI,
        UserActivityType.JURNAL,
        UserActivityType.PENILAIAN
    )
    val accMap = linkedMapOf<String, UserActivityStatsAcc>()

    items.forEach { item ->
        if (isAdminActivity(item)) return@forEach
        val key = item.userId.ifBlank { item.userEmail.ifBlank { item.userName } }.trim().lowercase()
        if (key.isBlank()) return@forEach
        val displayName = item.userName.ifBlank { "Guru" }
        val acc = accMap.getOrPut(key) { UserActivityStatsAcc(userKey = key, userName = displayName) }
        if (acc.userName == "Guru" && displayName != "Guru") acc.userName = displayName
        acc.totalActions += 1
        acc.distinctTypes += item.type
        if (item.type == UserActivityType.LOGIN) acc.loginCount += 1
        if (item.type == UserActivityType.GENERATE_AI) acc.aiCount += 1
        if (item.type in perfTypes) acc.perfCount += 1
        if (item.type == UserActivityType.PRESENSI) acc.presensiCount += 1
        if (item.createdAt > 0L) {
            val cal = Calendar.getInstance().apply { timeInMillis = item.createdAt }
            acc.distinctDays += dayFormat.format(cal.time)
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            if (hour in 4..7) acc.earlyBirdCount += 1
            if (hour >= 20 || hour <= 3) acc.nightOwlCount += 1
        }
    }

    val stats = accMap.values.toList()
    val awards = mutableListOf<UserFunAward>()
    val labelMap = mutableMapOf<String, String>()

    // 1. Si Paling Rajin Buka Aplikasi
    val mostActive = stats.maxWithOrNull(compareBy<UserActivityStatsAcc> { it.loginCount }.thenBy { it.totalActions })
    if (mostActive != null && (mostActive.loginCount > 0 || mostActive.totalActions > 0)) {
        val statTxt = if (mostActive.loginCount > 0) "${mostActive.loginCount}x buka • ${mostActive.totalActions} aksi" else "${mostActive.totalActions} aktivitas"
        awards += UserFunAward(
            userKey = mostActive.userKey,
            userName = mostActive.userName,
            emoji = "🔥",
            title = "Si Paling Rajin Buka Aplikasi",
            statText = statTxt,
            accent = MenuJadwalStart
        )
        labelMap.putIfAbsent(mostActive.userKey, "🔥 Si Paling Rajin Buka Aplikasi")
    }

    // 2. Si Paling Banyak Buat Perangkat Ajar
    val topAi = stats.filter { it.aiCount > 0 }.maxByOrNull { it.aiCount }
    if (topAi != null) {
        awards += UserFunAward(
            userKey = topAi.userKey,
            userName = topAi.userName,
            emoji = "✨",
            title = "Si Paling Banyak Buat Perangkat Ajar",
            statText = "${topAi.aiCount} perangkat AI",
            accent = VioletPrimary
        )
        labelMap[topAi.userKey] = "✨ Si Paling Banyak Buat Perangkat Ajar"
    }

    // 3. Si Paling Disiplin Administrasi
    val topPerf = stats.filter { it.perfCount > 0 }.maxByOrNull { it.perfCount }
    if (topPerf != null) {
        awards += UserFunAward(
            userKey = topPerf.userKey,
            userName = topPerf.userName,
            emoji = "📋",
            title = "Si Paling Disiplin Administrasi",
            statText = "${topPerf.perfCount} catatan kinerja",
            accent = MenuPresensiStart
        )
        labelMap.putIfAbsent(topPerf.userKey, "📋 Si Paling Disiplin Administrasi")
    }

    // 4. Si Paling Serba Bisa
    val topVersatile = stats.filter { it.distinctTypes.size >= 2 }.maxByOrNull { it.distinctTypes.size }
    if (topVersatile != null) {
        awards += UserFunAward(
            userKey = topVersatile.userKey,
            userName = topVersatile.userName,
            emoji = "🎯",
            title = "Si Paling Serba Bisa",
            statText = "${topVersatile.distinctTypes.size} jenis fitur dipakai",
            accent = MenuKelasStart
        )
        labelMap.putIfAbsent(topVersatile.userKey, "🎯 Si Paling Serba Bisa")
    }

    // 5. Si Paling Konsisten Tiap Hari
    val topConsistent = stats.filter { it.distinctDays.size >= 2 }.maxByOrNull { it.distinctDays.size }
    if (topConsistent != null) {
        awards += UserFunAward(
            userKey = topConsistent.userKey,
            userName = topConsistent.userName,
            emoji = "📅",
            title = "Si Paling Konsisten Tiap Hari",
            statText = "Aktif di ${topConsistent.distinctDays.size} hari berbeda",
            accent = StatusSuccessFg
        )
        labelMap.putIfAbsent(topConsistent.userKey, "📅 Si Paling Konsisten")
    }

    // 6. Si Paling Subuh (Pejuang Pagi)
    val topEarly = stats.filter { it.earlyBirdCount > 0 }.maxByOrNull { it.earlyBirdCount }
    if (topEarly != null) {
        awards += UserFunAward(
            userKey = topEarly.userKey,
            userName = topEarly.userName,
            emoji = "🌅",
            title = "Si Paling Subuh (Pejuang Pagi)",
            statText = "${topEarly.earlyBirdCount}x aktif sebelum 08.00",
            accent = GoldAccent
        )
        labelMap.putIfAbsent(topEarly.userKey, "🌅 Si Paling Subuh")
    }

    // 7. Si Paling Lembur (Pejuang Malam)
    val topNight = stats.filter { it.nightOwlCount > 0 }.maxByOrNull { it.nightOwlCount }
    if (topNight != null) {
        awards += UserFunAward(
            userKey = topNight.userKey,
            userName = topNight.userName,
            emoji = "🦉",
            title = "Si Paling Lembur (Pejuang Malam)",
            statText = "${topNight.nightOwlCount}x aktif di atas 20.00",
            accent = MenuNilaiStart
        )
        labelMap.putIfAbsent(topNight.userKey, "🦉 Si Paling Lembur")
    }

    // Fallback fun labels for all other active users
    stats.forEach { acc ->
        if (!labelMap.containsKey(acc.userKey)) {
            labelMap[acc.userKey] = when {
                acc.aiCount >= 2 -> "🤖 Sobat Setia Asisten AI"
                acc.presensiCount >= 1 -> "✅ Juragan Absensi Kelas"
                acc.perfCount >= 2 -> "📘 Guru Tertib & Rapi"
                acc.nightOwlCount >= 1 -> "🌙 Pejuang Persiapan Malam"
                acc.earlyBirdCount >= 1 -> "☀️ Guru Semangat Pagi"
                acc.loginCount >= 2 -> "⚡ Guru Gercep Pantau Aplikasi"
                else -> "🌟 Bintang Guru Aktif"
            }
        }
    }

    return FunAwardsResult(spotlightAwards = awards, userLabelMap = labelMap)
}

@Composable
fun AdminFunUserAwardsCard(
    awards: List<UserFunAward>,
    schoolName: String = "",
    modifier: Modifier = Modifier
) {
    if (awards.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExportingPoster by remember { mutableStateOf(false) }

    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_fun_user_awards_card"),
        contentPadding = 14.dp
    ) {
        Text(
            text = "🏆 Gelar Lucu Pengguna Teraktif",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            text = "Khusus guru pengguna aplikasi (akun Admin tidak diikutkan)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            awards.forEach { award ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(award.accent.copy(alpha = 0.09f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(award.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = award.emoji,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${award.userName}, ${award.title}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = award.statText,
                            style = MaterialTheme.typography.labelSmall,
                            color = award.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                if (isExportingPoster) return@Button
                isExportingPoster = true
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            AwardsPosterExporter.exportPosterPng(context, awards, schoolName)
                        }
                    }
                    isExportingPoster = false
                    result.onSuccess { exported ->
                        val msg = if (exported.savedToGallery) {
                            "Poster PNG tersimpan di Galeri (Pictures/D-Saku Guru) & siap dibagikan ke Grup WA!"
                        } else {
                            "Poster PNG siap dibagikan ke Grup WA!"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        AwardsPosterExporter.sharePosterToWhatsAppOrChooser(context, exported.file, schoolName)
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Gagal membuat poster PNG: ${err.message ?: "Kesalahan sistem"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            enabled = !isExportingPoster,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("admin_export_awards_poster_button")
        ) {
            if (isExportingPoster) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Membuat Poster PNG...", fontWeight = FontWeight.Bold)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "Cetak Poster PNG",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cetak Poster PNG & Share Grup WA", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun AdminTeacherDigestCard(
    digests: List<TeacherActivityDigest>,
    userFunLabels: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier
) {
    if (digests.isEmpty()) return
    SoftCard(modifier = modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Text(
            text = "Ringkasan Guru Aktif Terbaru",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            digests.take(6).forEach { digest ->
                val funBadge = userFunLabels[digest.userKey.trim().lowercase()]
                    ?: userFunLabels[digest.userName.trim().lowercase()]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(VioletPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digest.userName.trim().take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = VioletPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = digest.userName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!funBadge.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldAccent.copy(alpha = 0.18f),
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            ) {
                                Text(
                                    text = funBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = VioletPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                if (digest.schoolName.isNotBlank()) {
                                    append(digest.schoolName)
                                    append(" • ")
                                }
                                append("Aktif ${formatRelativeTime(digest.lastActiveAt)}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VioletPrimary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "${digest.totalActions} aksi (${digest.aiGenerateCount} AI)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = VioletPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminActivityFilterBar(
    searchQuery: String,
    selectedFilter: AdminActivityFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AdminActivityFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari nama guru, sekolah, atau aktivitas...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_activity_search_input")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AdminActivityFilter.entries.forEach { option ->
                FilterChip(
                    selected = selectedFilter == option,
                    onClick = { onFilterChange(option) },
                    label = { Text(option.label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminActivityLogCard(
    item: UserActivityItem,
    funLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val (accent, icon) = activityVisual(item.type)
    SoftCard(modifier = modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.type.label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.userName.ifBlank { "Guru" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(item.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = item.type.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (!funLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GoldAccent.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = funLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = VioletPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.detail.isNotBlank()) {
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.schoolName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.schoolName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun activityVisual(type: UserActivityType): Pair<Color, ImageVector> = when (type) {
    UserActivityType.GENERATE_AI -> VioletPrimary to Icons.Rounded.AutoAwesome
    UserActivityType.LOGIN -> StatusSuccessFg to Icons.Rounded.Login
    UserActivityType.KELAS -> MenuKelasStart to Icons.Rounded.Class
    UserActivityType.SISWA -> MenuPresensiStart to Icons.Rounded.PersonAdd
    UserActivityType.JADWAL -> MenuJadwalStart to Icons.Rounded.Schedule
    UserActivityType.PRESENSI -> MenuPresensiStart to Icons.Rounded.FactCheck
    UserActivityType.JURNAL -> MenuJurnalStart to Icons.Rounded.Book
    UserActivityType.PENILAIAN -> MenuNilaiStart to Icons.Rounded.Grade
    UserActivityType.REGISTRASI -> GoldAccent to Icons.Rounded.History
}

private fun formatClockShort(epochMillis: Long): String {
    val sdf = SimpleDateFormat("HH.mm", Locale("id", "ID"))
    return "Pukul ${sdf.format(Date(epochMillis))}"
}

private fun formatRelativeTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "-"
    val now = System.currentTimeMillis()
    val diff = (now - epochMillis).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    if (mins < 1L) return "Baru saja"
    if (mins < 60L) return "$mins mnt lalu"
    if (hours < 24L) {
        val nowCal = Calendar.getInstance()
        val itemCal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val timeText = SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date(epochMillis))
        return if (nowCal.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)) {
            "Hari ini $timeText"
        } else {
            "Kemarin $timeText"
        }
    }
    return SimpleDateFormat("dd MMM HH.mm", Locale("id", "ID")).format(Date(epochMillis))
}
