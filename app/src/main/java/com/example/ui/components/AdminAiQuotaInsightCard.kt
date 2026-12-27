package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.DailyAiQuotaPolicy
import com.example.ai.TeacherDailyQuotaManager
import com.example.model.AccountStatus
import com.example.model.AiModelProbeState
import com.example.model.AiModelProbeStatus
import com.example.model.UserAccount
import com.example.model.UserActivityItem
import com.example.model.UserActivityType
import com.example.model.UserRole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary

data class TeacherQuotaInsightRow(
    val userId: String,
    val name: String,
    val usedToday: Int,
    val dailyLimit: Int,
    val isUnlimited: Boolean,
    val isCustom: Boolean
) {
    val remaining: Int
        get() = if (isUnlimited) Int.MAX_VALUE else (dailyLimit - usedToday).coerceAtLeast(0)

    val isExhausted: Boolean
        get() = !isUnlimited && usedToday >= dailyLimit
}

data class SchoolQuotaOverview(
    val defaultDailyLimit: Int = DailyAiQuotaPolicy.DEFAULT_DAILY_LIMIT,
    val approvedTeachersCount: Int = 0,
    val standardTeachersCount: Int = 0,
    val customQuotaTeachersCount: Int = 0,
    val unlimitedTeachersCount: Int = 0,
    val usedTodayTotal: Int = 0,
    val limitedUsedTodayTotal: Int = 0,
    val limitedCapacityTotal: Int = 0,
    val limitedRemainingTotal: Int = 0,
    val exhaustedTeachersCount: Int = 0,
    val topUsageToday: List<TeacherQuotaInsightRow> = emptyList()
) {
    val usageFraction: Float
        get() = if (limitedCapacityTotal <= 0) {
            0f
        } else {
            (limitedUsedTodayTotal.toFloat() / limitedCapacityTotal.toFloat()).coerceIn(0f, 1f)
        }
}

fun computeSchoolQuotaOverview(
    users: List<UserAccount>,
    policy: DailyAiQuotaPolicy,
    activityItems: List<UserActivityItem>,
    nowMillis: Long = System.currentTimeMillis()
): SchoolQuotaOverview {
    val startOfDay = TeacherDailyQuotaManager.startOfTodayLocalMillis(nowMillis)
    val usageById = mutableMapOf<String, Int>()
    val usageByEmail = mutableMapOf<String, Int>()
    var totalGenToday = 0

    activityItems.forEach { item ->
        if (item.type == UserActivityType.GENERATE_AI && item.createdAt >= startOfDay) {
            totalGenToday++
            val uid = item.userId.trim()
            val email = item.userEmail.trim().lowercase()
            if (uid.isNotEmpty()) {
                usageById[uid] = (usageById[uid] ?: 0) + 1
            }
            if (email.isNotEmpty()) {
                usageByEmail[email] = (usageByEmail[email] ?: 0) + 1
            }
        }
    }

    val approvedTeachers = users.filter { user ->
        user.status == AccountStatus.APPROVED && user.role != UserRole.ADMIN
    }

    var standardCount = 0
    var customCount = 0
    var unlimitedCount = 0
    var limitedUsedTotal = 0
    var limitedCapacityTotal = 0
    var limitedRemainingTotal = 0
    var exhaustedCount = 0

    val rows = approvedTeachers.map { teacher ->
        val effectiveLimit = policy.effectiveLimitFor(teacher)
        val isUnlimited = effectiveLimit == DailyAiQuotaPolicy.UNLIMITED_OVERRIDE
        val isCustom = policy.hasCustomOverride(teacher.id)
        val emailKey = teacher.email.trim().lowercase()
        val used = usageById[teacher.id] ?: usageByEmail[emailKey] ?: 0

        if (isUnlimited) {
            unlimitedCount++
        } else {
            if (isCustom) customCount++ else standardCount++
            limitedUsedTotal += used
            limitedCapacityTotal += effectiveLimit
            val remaining = (effectiveLimit - used).coerceAtLeast(0)
            limitedRemainingTotal += remaining
            if (used >= effectiveLimit) exhaustedCount++
        }

        TeacherQuotaInsightRow(
            userId = teacher.id,
            name = teacher.fullName.ifBlank { teacher.email.ifBlank { "Guru" } },
            usedToday = used,
            dailyLimit = effectiveLimit,
            isUnlimited = isUnlimited,
            isCustom = isCustom
        )
    }

    val topActive = rows
        .filter { it.usedToday > 0 }
        .sortedWith(
            compareByDescending<TeacherQuotaInsightRow> { it.usedToday }
                .thenByDescending { it.isExhausted }
                .thenBy { it.name.lowercase() }
        )
        .take(6)

    return SchoolQuotaOverview(
        defaultDailyLimit = policy.defaultDailyLimit,
        approvedTeachersCount = approvedTeachers.size,
        standardTeachersCount = standardCount,
        customQuotaTeachersCount = customCount,
        unlimitedTeachersCount = unlimitedCount,
        usedTodayTotal = totalGenToday,
        limitedUsedTodayTotal = limitedUsedTotal,
        limitedCapacityTotal = limitedCapacityTotal,
        limitedRemainingTotal = limitedRemainingTotal,
        exhaustedTeachersCount = exhaustedCount,
        topUsageToday = topActive
    )
}

@Composable
fun AdminAiQuotaOverviewCard(
    overview: SchoolQuotaOverview,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_ai_quota_overview_card"),
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VioletPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = "Ringkasan kuota guru",
                    tint = VioletPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Detail Sisa Generate Guru (Hari Ini)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "Standar: ${overview.defaultDailyLimit} dok/guru/hari • reset pukul 00.00",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier.testTag("admin_quota_overview_refresh")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = VioletPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang statistik generate hari ini",
                        tint = VioletPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2x2 KPI Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuotaMiniKpiTile(
                label = "Sisa Jatah Guru",
                value = "${overview.limitedRemainingTotal}×",
                sub = "dari ${overview.limitedCapacityTotal}× total",
                accent = StatusSuccessFg,
                bg = StatusSuccessBg,
                modifier = Modifier.weight(1f)
            )
            QuotaMiniKpiTile(
                label = "Terpakai Hari Ini",
                value = "${overview.usedTodayTotal}×",
                sub = "semua akun aktif",
                accent = VioletPrimary,
                bg = VioletPrimary.copy(alpha = 0.08f),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuotaMiniKpiTile(
                label = "Guru Aktif",
                value = "${overview.approvedTeachersCount}",
                sub = "${overview.standardTeachersCount} std • ${overview.customQuotaTeachersCount} khusus" +
                    if (overview.unlimitedTeachersCount > 0) " • ${overview.unlimitedTeachersCount} ∞" else "",
                accent = GoldAccent,
                bg = StatusWarningBg,
                modifier = Modifier.weight(1f)
            )
            QuotaMiniKpiTile(
                label = "Limit Tercapai",
                value = "${overview.exhaustedTeachersCount}",
                sub = if (overview.exhaustedTeachersCount > 0) "guru habis kuota" else "semua masih lega",
                accent = if (overview.exhaustedTeachersCount > 0) StatusErrorFg else StatusSuccessFg,
                bg = if (overview.exhaustedTeachersCount > 0) StatusErrorBg else StatusSuccessBg,
                modifier = Modifier.weight(1f)
            )
        }

        if (overview.limitedCapacityTotal > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            val pct = (overview.usageFraction * 100f).toInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pemakaian kuota guru berbatas hari ini",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        pct >= 90 -> StatusErrorFg
                        pct >= 70 -> StatusWarningFg
                        else -> StatusSuccessFg
                    }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { overview.usageFraction },
                color = when {
                    pct >= 90 -> StatusErrorFg
                    pct >= 70 -> StatusWarningFg
                    else -> VioletPrimary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        if (overview.unlimitedTeachersCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "• ${overview.unlimitedTeachersCount} akun guru disetel Tanpa Batas (-1), tidak dihitung dalam kapasitas jatah terbatas di atas.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (overview.topUsageToday.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Guru Teraktif Hari Ini",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                overview.topUsageToday.forEach { row ->
                    val badgeBg: Color
                    val badgeFg: Color
                    val badgeText: String
                    when {
                        row.isUnlimited -> {
                            badgeBg = StatusSuccessBg
                            badgeFg = StatusSuccessFg
                            badgeText = "${row.usedToday}× (∞)"
                        }
                        row.isExhausted -> {
                            badgeBg = StatusErrorBg
                            badgeFg = StatusErrorFg
                            badgeText = "${row.usedToday}/${row.dailyLimit} • Habis"
                        }
                        row.remaining <= 1 -> {
                            badgeBg = StatusWarningBg
                            badgeFg = StatusWarningFg
                            badgeText = "${row.usedToday}/${row.dailyLimit} • Sisa ${row.remaining}×"
                        }
                        else -> {
                            badgeBg = StatusSuccessBg
                            badgeFg = StatusSuccessFg
                            badgeText = "${row.usedToday}/${row.dailyLimit} • Sisa ${row.remaining}×"
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = row.name + if (row.isCustom && !row.isUnlimited) " (Khusus)" else "",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 1.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Info transparansi: angka sisa generate di atas dihitung dari kebijakan kuota harian aplikasi (Admin → Kuota AI). Firebase AI Logic tidak mengirim sisa saldo token asli server Google ke aplikasi HP; untuk angka real RPM/RPD/TPM/TPD, pantau melalui Google Cloud / Firebase Console.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuotaMiniKpiTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

val defaultAiModelProbePlaceholders: List<AiModelProbeStatus> = listOf(
    AiModelProbeStatus(
        roleLabel = "Model Utama",
        modelId = "gemini-4-hydrogen",
        state = AiModelProbeState.UNKNOWN,
        detail = "Prioritas utama generate perangkat ajar."
    ),
    AiModelProbeStatus(
        roleLabel = "Model Cadangan",
        modelId = "gemini-3.5-flash-lite",
        state = AiModelProbeState.UNKNOWN,
        detail = "Otomatis aktif saat Model Utama padat/limit."
    )
)

@Composable
fun AdminAiModelStatusCards(
    modelStatuses: List<AiModelProbeStatus>,
    isChecking: Boolean,
    checkingModelId: String? = null,
    onCheckModel: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val items = modelStatuses.ifEmpty { defaultAiModelProbePlaceholders }
    val isAnyChecking = isChecking || checkingModelId != null
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Status Model AI (Utama & Cadangan)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        items.forEachIndexed { index, item ->
            val isPrimary = index == 0
            val isThisModelChecking = isChecking || checkingModelId == item.modelId
            val badgeBg: Color
            val badgeFg: Color
            val badgeLabel: String
            val icon = when {
                isThisModelChecking -> Icons.Rounded.Schedule
                item.state == AiModelProbeState.AVAILABLE -> Icons.Rounded.CheckCircle
                item.state == AiModelProbeState.LIMITED -> Icons.Rounded.Schedule
                item.state == AiModelProbeState.ERROR -> Icons.Rounded.ErrorOutline
                else -> Icons.Rounded.AutoAwesome
            }
            when {
                isThisModelChecking -> {
                    badgeBg = MaterialTheme.colorScheme.surfaceVariant
                    badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
                    badgeLabel = "Mengecek..."
                }
                item.state == AiModelProbeState.AVAILABLE -> {
                    badgeBg = StatusSuccessBg
                    badgeFg = StatusSuccessFg
                    badgeLabel = if (isPrimary) "Aktif" else "Siaga Aktif"
                }
                item.state == AiModelProbeState.LIMITED -> {
                    badgeBg = StatusWarningBg
                    badgeFg = StatusWarningFg
                    badgeLabel = "Limit"
                }
                item.state == AiModelProbeState.ERROR -> {
                    badgeBg = StatusErrorBg
                    badgeFg = StatusErrorFg
                    badgeLabel = "Gangguan"
                }
                else -> {
                    badgeBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
                    badgeLabel = "Belum Dicek"
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(
                    1.dp,
                    if (item.state == AiModelProbeState.AVAILABLE) {
                        badgeFg.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_ai_model_card_${item.modelId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "${item.roleLabel} $badgeLabel",
                        tint = if (item.state == AiModelProbeState.UNKNOWN || isThisModelChecking) {
                            VioletPrimary
                        } else {
                            badgeFg
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.roleLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1
                            )
                            Text(
                                text = "(${item.modelId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (item.detail.isNotBlank()) {
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onCheckModel != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onCheckModel(item.modelId) },
                                enabled = !isAnyChecking,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_check_model_${item.modelId}")
                            ) {
                                if (isThisModelChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = VioletPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = VioletPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isThisModelChecking) "Mengecek..." else "Cek Model Ini",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VioletPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (!isThisModelChecking && item.latencyMs != null) {
                            Text(
                                text = "${item.latencyMs} ms",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeFg
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "Android memakai Firebase AI Logic (tanpa API Key manual) dengan mode adaptif saling melengkapi: jika salah satu model lambat/limit, sistem otomatis mengalihkan permintaan ke model yang sehat tanpa jeda tunggu lalu mencoba ulang model sebelumnya setelah masa pendinginan selesai.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
