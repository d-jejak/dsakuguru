package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.security.SecureRandom
import com.example.ai.AiQuotaStatus
import com.example.ai.DailyAiQuotaPolicy
import com.example.model.AccountStatus
import com.example.model.AdminActivitySnapshot
import com.example.model.AiHealthCheckState
import com.example.model.AnnouncementCategory
import com.example.model.JenjangHelper
import com.example.model.JenjangPendidikan
import com.example.model.RegistrationRoleType
import com.example.model.SchoolAnnouncement
import com.example.model.UserAccount
import com.example.model.UserActivityType
import com.example.model.UserRole
import com.example.util.SchoolNpsnRepository
import com.example.ui.components.AdminActivityFilter
import com.example.ui.components.AdminActivityFilterBar
import com.example.ui.components.AdminActivityKpiHeader
import com.example.ui.components.AdminActivityLogCard
import com.example.ui.components.AdminAiLimitCheckCard
import com.example.ui.components.AdminApkUpdateLinkCard
import com.example.ui.components.AdminDailyQuotaPolicyCard
import com.example.ui.components.AdminFunUserAwardsCard
import com.example.ui.components.AdminTeacherDigestCard
import com.example.ui.components.AdminUpgradeManagementCard
import com.example.ui.components.computeFunUserAwards
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary

private enum class AdminDashboardSection(val label: String) {
    USERS("Akun"),
    UPGRADE("Upgrade"),
    AI_LIMIT("Limit AI"),
    ACTIVITY("Aktivitas")
}

private enum class AdminUserFilter(val label: String) {
    ALL("Semua"),
    PENDING("Menunggu"),
    APPROVED("Aktif")
}

@Composable
fun AdminUsersScreen(
    currentUser: UserAccount,
    users: List<UserAccount>,
    onBack: () -> Unit,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onSuspend: (String) -> Unit,
    onToggleRole: (userId: String, role: UserRole, explicitRoleType: String, selectedSubjects: List<String>) -> Unit,
    userRoleMetaMap: Map<String, SchoolNpsnRepository.CloudUserProfileMeta> = emptyMap(),
    onRefreshRoleMeta: () -> Unit = {},
    onResetUserAccount: (targetUserId: String, newPassword: String?, restoreApproved: Boolean) -> Unit,
    onResetAllTeacherAccounts: () -> Unit = {},
    onDelete: (String) -> Unit,
    announcements: List<SchoolAnnouncement> = emptyList(),
    onPublishAnnouncement: (String, String, AnnouncementCategory, Boolean, Boolean, String?, String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteAnnouncement: (String) -> Unit = {},
    onRefreshAnnouncements: () -> Unit = {},
    aiQuotaStatus: AiQuotaStatus? = null,
    aiHealthCheckState: AiHealthCheckState = AiHealthCheckState.Idle,
    checkingAiModelId: String? = null,
    onCheckAiLimitNow: () -> Unit = {},
    onCheckSingleAiModel: (String) -> Unit = {},
    onQuotaExpired: () -> Unit = {},
    dailyQuotaPolicy: DailyAiQuotaPolicy = DailyAiQuotaPolicy(),
    isSavingQuotaPolicy: Boolean = false,
    onSaveGlobalQuotaPolicy: (Int, Boolean) -> Unit = { _, _ -> },
    onSaveTeacherCustomQuota: (String, String, Int?) -> Unit = { _, _, _ -> },
    activitySnapshot: AdminActivitySnapshot = AdminActivitySnapshot(),
    isLoadingActivities: Boolean = false,
    onRefreshActivities: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val screenContext = LocalContext.current
    var section by remember { mutableStateOf(AdminDashboardSection.USERS) }
    var pendingUpgradeCount by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(AdminUserFilter.ALL) }
    var userSearchQuery by remember { mutableStateOf("") }
    var activityFilter by remember { mutableStateOf(AdminActivityFilter.ALL) }
    var activitySearch by remember { mutableStateOf("") }
    var selectedManageUser by remember { mutableStateOf<UserAccount?>(null) }
    var quotaTargetUser by remember { mutableStateOf<UserAccount?>(null) }
    var resetTargetUser by remember { mutableStateOf<UserAccount?>(null) }
    var deleteTargetUser by remember { mutableStateOf<UserAccount?>(null) }

    LaunchedEffect(Unit) {
        onRefreshRoleMeta()
    }

    LaunchedEffect(section) {
        if ((section == AdminDashboardSection.ACTIVITY || section == AdminDashboardSection.AI_LIMIT) &&
            activitySnapshot.lastRefreshedAt == 0L
        ) {
            onRefreshActivities()
        }
        if (section == AdminDashboardSection.USERS) {
            onRefreshRoleMeta()
        }
    }

    val funAwardsResult = remember(activitySnapshot.items, users) {
        computeFunUserAwards(activitySnapshot.items, users)
    }
    val awardsSchoolName = remember(users) {
        users.firstOrNull { it.schoolName.isNotBlank() }?.schoolName ?: ""
    }

    val filteredActivities = remember(activitySnapshot.items, activityFilter, activitySearch) {
        val q = activitySearch.trim().lowercase()
        activitySnapshot.items.filter { item ->
            val matchesCategory = when (activityFilter) {
                AdminActivityFilter.ALL -> true
                AdminActivityFilter.AI -> item.type == UserActivityType.GENERATE_AI
                AdminActivityFilter.LOGIN -> item.type == UserActivityType.LOGIN || item.type == UserActivityType.REGISTRASI
                AdminActivityFilter.PERFORMANCE -> item.type in setOf(
                    UserActivityType.KELAS,
                    UserActivityType.SISWA,
                    UserActivityType.JADWAL,
                    UserActivityType.PRESENSI,
                    UserActivityType.JURNAL,
                    UserActivityType.PENILAIAN
                )
            }
            val matchesQuery = q.isEmpty() ||
                item.userName.lowercase().contains(q) ||
                item.schoolName.lowercase().contains(q) ||
                item.title.lowercase().contains(q) ||
                item.detail.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }

    val pendingCount = users.count { it.status == AccountStatus.PENDING }
    val approvedCount = users.count { it.status == AccountStatus.APPROVED }

    val filteredUsers = remember(users, filter, userSearchQuery) {
        val q = userSearchQuery.trim().lowercase()
        users.filter { user ->
            val matchesFilter = when (filter) {
                AdminUserFilter.ALL -> true
                AdminUserFilter.PENDING -> user.status == AccountStatus.PENDING
                AdminUserFilter.APPROVED -> user.status == AccountStatus.APPROVED
            }
            val matchesQuery = q.isEmpty() ||
                user.fullName.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.schoolName.lowercase().contains(q) ||
                user.nip.lowercase().contains(q)
            matchesFilter && matchesQuery
        }.sortedWith(
            compareBy<UserAccount>(
                { it.status != AccountStatus.PENDING },
                { it.role != UserRole.ADMIN },
                { it.fullName.lowercase() }
            )
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftIconCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_back_button")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dashboard Admin",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Kelola akun pengguna, cek limit AI & aktivitas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Top Admin Section Switcher: Akun Guru | Cek Limit AI | Aktivitas
        item {
            SoftSegmentedControl(
                items = AdminDashboardSection.entries,
                selectedItem = section,
                labelProvider = { item ->
                    when (item) {
                        AdminDashboardSection.USERS ->
                            if (pendingCount > 0) "${item.label} ($pendingCount)" else item.label
                        AdminDashboardSection.UPGRADE ->
                            if (pendingUpgradeCount > 0) "${item.label} ($pendingUpgradeCount)" else item.label
                        AdminDashboardSection.AI_LIMIT ->
                            if (aiQuotaStatus != null) "Limit AI (!)" else item.label
                        AdminDashboardSection.ACTIVITY -> item.label
                    }
                },
                onSelect = { section = it }
            )
        }

        when (section) {
            AdminDashboardSection.UPGRADE -> {
                item {
                    AdminUpgradeManagementCard(
                        currentUser = currentUser,
                        onApproveQuota = { userId, dailyLimit ->
                            val teacherName = users.firstOrNull { it.id == userId }?.fullName ?: "Guru"
                            onSaveTeacherCustomQuota(userId, teacherName, dailyLimit)
                        },
                        onNotify = { msg ->
                            Toast.makeText(screenContext, msg, Toast.LENGTH_LONG).show()
                        },
                        onPendingCountChange = { pendingUpgradeCount = it }
                    )
                }
            }

            AdminDashboardSection.AI_LIMIT -> {
                item {
                    AdminDailyQuotaPolicyCard(
                        policy = dailyQuotaPolicy,
                        isSaving = isSavingQuotaPolicy,
                        onSavePolicy = onSaveGlobalQuotaPolicy
                    )
                }
                item {
                    AdminAiLimitCheckCard(
                        aiQuotaStatus = aiQuotaStatus,
                        healthCheckState = aiHealthCheckState,
                        onCheckLimitNow = onCheckAiLimitNow,
                        checkingModelId = checkingAiModelId,
                        onCheckSingleModel = onCheckSingleAiModel,
                        onQuotaExpired = onQuotaExpired,
                        users = users,
                        dailyQuotaPolicy = dailyQuotaPolicy,
                        activityItems = activitySnapshot.items,
                        isLoadingActivities = isLoadingActivities,
                        onRefreshActivities = onRefreshActivities
                    )
                }
                item {
                    AdminApkUpdateLinkCard(adminName = currentUser.fullName)
                }
            }

            AdminDashboardSection.ACTIVITY -> {
                item {
                    AdminActivityKpiHeader(
                        snapshot = activitySnapshot,
                        isLoading = isLoadingActivities,
                        onRefresh = onRefreshActivities
                    )
                }
                if (funAwardsResult.spotlightAwards.isNotEmpty()) {
                    item {
                        AdminFunUserAwardsCard(
                            awards = funAwardsResult.spotlightAwards,
                            schoolName = awardsSchoolName
                        )
                    }
                }
                if (activitySnapshot.teacherDigests.isNotEmpty()) {
                    item {
                        AdminTeacherDigestCard(
                            digests = activitySnapshot.teacherDigests,
                            userFunLabels = funAwardsResult.userLabelMap
                        )
                    }
                }
                item {
                    AdminActivityFilterBar(
                        searchQuery = activitySearch,
                        selectedFilter = activityFilter,
                        onSearchChange = { activitySearch = it },
                        onFilterChange = { activityFilter = it }
                    )
                }
                if (filteredActivities.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isLoadingActivities) {
                                        "Memuat aktivitas pengguna dari Cloud..."
                                    } else {
                                        "Belum ada aktivitas yang cocok dengan filter ini."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredActivities, key = { it.id }) { activity ->
                        val userKey = activity.userId.ifBlank { activity.userEmail.ifBlank { activity.userName } }
                            .trim().lowercase()
                        AdminActivityLogCard(
                            item = activity,
                            funLabel = funAwardsResult.userLabelMap[userKey]
                        )
                    }
                }
            }

            AdminDashboardSection.USERS -> {
                // Compact Single-Strip KPI Summary (Spacious & Uncluttered)
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AdminCompactStat(
                                value = pendingCount.toString(),
                                label = "Menunggu",
                                color = GoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            )
                            AdminCompactStat(
                                value = approvedCount.toString(),
                                label = "Aktif",
                                color = StatusSuccessFg,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            )
                            AdminCompactStat(
                                value = users.size.toString(),
                                label = "Total Akun",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Account Search Bar
                item {
                    OutlinedTextField(
                        value = userSearchQuery,
                        onValueChange = { userSearchQuery = it },
                        placeholder = { Text("Cari nama, email, sekolah, atau NIP...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Cari akun"
                            )
                        },
                        trailingIcon = {
                            if (userSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { userSearchQuery = "" },
                                    modifier = Modifier.testTag("admin_user_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus pencarian"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input")
                    )
                }

                // Status Filter Tabs
                item {
                    SoftSegmentedControl(
                        items = AdminUserFilter.entries,
                        selectedItem = filter,
                        labelProvider = {
                            if (it == AdminUserFilter.PENDING && pendingCount > 0) "${it.label} ($pendingCount)" else it.label
                        },
                        onSelect = { filter = it }
                    )
                }

                // Subtle List Header Counter
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daftar Akun (${filteredUsers.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Ketuk baris untuk kelola & reset",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                if (filteredUsers.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 28.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = when {
                                        userSearchQuery.isNotBlank() ->
                                            "Tidak ditemukan akun dengan kata kunci \"$userSearchQuery\"."
                                        filter == AdminUserFilter.PENDING ->
                                            "Tidak ada guru yang menunggu persetujuan."
                                        else ->
                                            "Belum ada pengguna pada kategori ini."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredUsers, key = { it.id }) { user ->
                        val customOverride = dailyQuotaPolicy.customOverrideFor(user.id)
                        val customQuotaPill = when (customOverride) {
                            null -> null
                            DailyAiQuotaPolicy.UNLIMITED_OVERRIDE -> "∞ AI"
                            else -> "$customOverride/hr"
                        }
                        AdminUserListRow(
                            user = user,
                            roleMeta = userRoleMetaMap[user.id],
                            isSelf = user.id == currentUser.id,
                            customQuotaLabel = customQuotaPill,
                            onQuickApprove = { onApprove(user.id) },
                            onManageClick = { selectedManageUser = user }
                        )
                    }
                }
            }
        }
    }

    // Per-User Detail & Actions Dialog
    selectedManageUser?.let { target ->
        val latestTarget = users.firstOrNull { it.id == target.id } ?: target
        val targetMeta = userRoleMetaMap[latestTarget.id]
        AdminUserManageDialog(
            user = latestTarget,
            roleMeta = targetMeta,
            isSelf = latestTarget.id == currentUser.id,
            quotaDescription = dailyQuotaPolicy.describeLimitFor(latestTarget),
            onDismiss = { selectedManageUser = null },
            onApprove = {
                selectedManageUser = null
                onApprove(latestTarget.id)
            },
            onReject = {
                selectedManageUser = null
                onReject(latestTarget.id)
            },
            onSuspend = {
                selectedManageUser = null
                onSuspend(latestTarget.id)
            },
            onSaveRole = { nextRole, explicitRoleType, selectedSubjects ->
                selectedManageUser = null
                onToggleRole(latestTarget.id, nextRole, explicitRoleType, selectedSubjects)
            },
            onOpenCustomQuota = {
                selectedManageUser = null
                quotaTargetUser = latestTarget
            },
            onOpenReset = {
                selectedManageUser = null
                resetTargetUser = latestTarget
            },
            onOpenDelete = {
                selectedManageUser = null
                deleteTargetUser = latestTarget
            }
        )
    }

    // Per-Teacher Custom Daily AI Quota Dialog
    quotaTargetUser?.let { target ->
        AdminTeacherCustomQuotaDialog(
            user = target,
            policy = dailyQuotaPolicy,
            onDismiss = { quotaTargetUser = null },
            onConfirm = { customLimitOrNull ->
                quotaTargetUser = null
                onSaveTeacherCustomQuota(target.id, target.fullName, customLimitOrNull)
            }
        )
    }

    // One-time temporary password display state (in-memory only, never stored in plaintext)
    var resetSuccessPreview by remember { mutableStateOf<Pair<UserAccount, String>?>(null) }

    // Per-User Reset Password / Restore Dialog
    resetTargetUser?.let { target ->
        AdminResetUserDialog(
            user = target,
            onDismiss = { resetTargetUser = null },
            onConfirm = { newPassword, restoreApproved ->
                resetTargetUser = null
                onResetUserAccount(target.id, newPassword, restoreApproved)
                if (!newPassword.isNullOrBlank()) {
                    resetSuccessPreview = target to newPassword
                }
            }
        )
    }

    resetSuccessPreview?.let { (target, tempPassword) ->
        AdminTempPasswordResultDialog(
            user = target,
            tempPassword = tempPassword,
            onDismiss = { resetSuccessPreview = null }
        )
    }

    // Per-User Delete Confirmation Dialog
    deleteTargetUser?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTargetUser = null },
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusErrorFg) },
            title = { Text("Hapus Akun ${target.fullName}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Akun ${target.email} akan dihapus permanen dari daftar pengguna. Lanjutkan?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTargetUser = null
                        onDelete(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusErrorFg, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_confirm_delete_${target.id}")
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetUser = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun AdminCompactStat(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Compact, spacious single-row list item for each user account so Admin can scan
 * dozens or hundreds of accounts comfortably without visual clutter.
 */
private enum class AdminSelectableRole(
    val code: String,
    val label: String,
    val shortLabel: String,
    val userRole: UserRole
) {
    GURU_KELAS("GURU_KELAS", "Guru Kelas", "Guru Kelas", UserRole.GURU),
    GURU_MAPEL("GURU_MAPEL", "Guru Mata Pelajaran", "Guru Mapel", UserRole.GURU),
    GURU_BK("GURU_BK", "Guru BK", "Guru BK", UserRole.GURU_BK),
    KEPALA_SEKOLAH("KEPALA_SEKOLAH", "Kepala Sekolah", "Kepsek", UserRole.KEPALA_SEKOLAH),
    ADMIN("ADMIN", "Admin", "Admin", UserRole.ADMIN);

    companion object {
        fun from(user: UserAccount, meta: SchoolNpsnRepository.CloudUserProfileMeta?): AdminSelectableRole =
            when (user.role) {
                UserRole.ADMIN -> ADMIN
                UserRole.KEPALA_SEKOLAH -> KEPALA_SEKOLAH
                UserRole.GURU_BK -> GURU_BK
                UserRole.GURU -> if (meta?.teacherRoleType.equals("GURU_MAPEL", ignoreCase = true)) {
                    GURU_MAPEL
                } else {
                    GURU_KELAS
                }
            }
    }
}

@Composable
private fun AdminUserListRow(
    user: UserAccount,
    roleMeta: SchoolNpsnRepository.CloudUserProfileMeta? = null,
    isSelf: Boolean,
    customQuotaLabel: String? = null,
    onQuickApprove: () -> Unit,
    onManageClick: () -> Unit
) {
    val (badgeBg, badgeFg) = when (user.status) {
        AccountStatus.APPROVED -> StatusSuccessBg to StatusSuccessFg
        AccountStatus.PENDING -> StatusWarningBg to StatusWarningFg
        AccountStatus.REJECTED, AccountStatus.SUSPENDED -> StatusErrorBg to StatusErrorFg
    }
    val resolvedRole = AdminSelectableRole.from(user, roleMeta)
    val avatarColor = when (user.role) {
        UserRole.ADMIN -> VioletPrimary
        UserRole.KEPALA_SEKOLAH -> StatusWarningFg
        UserRole.GURU_BK -> MaterialTheme.colorScheme.tertiary
        UserRole.GURU -> if (resolvedRole == AdminSelectableRole.GURU_MAPEL) MaterialTheme.colorScheme.secondary else badgeFg
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onManageClick)
            .testTag("admin_user_row_${user.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact Avatar Circle
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (user.role) {
                        UserRole.ADMIN -> Icons.Rounded.AdminPanelSettings
                        UserRole.KEPALA_SEKOLAH -> Icons.Rounded.School
                        UserRole.GURU_BK -> Icons.Rounded.Psychology
                        UserRole.GURU -> Icons.Rounded.Person
                    },
                    contentDescription = null,
                    tint = avatarColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Main Compact Two-Line Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.fullName + if (isSelf) " (Anda)" else "",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                        Text(
                            text = user.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    when (resolvedRole) {
                        AdminSelectableRole.ADMIN -> {
                            Surface(
                                color = VioletPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VioletPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        AdminSelectableRole.KEPALA_SEKOLAH -> {
                            Surface(
                                color = StatusWarningBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Kepsek",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusWarningFg,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        AdminSelectableRole.GURU_BK -> {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Guru BK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        AdminSelectableRole.GURU_MAPEL -> {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Guru Mapel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        AdminSelectableRole.GURU_KELAS -> {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Guru Kelas",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (!customQuotaLabel.isNullOrBlank() && user.role == UserRole.GURU) {
                        Surface(
                            color = GoldAccent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = customQuotaLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StatusWarningFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = buildString {
                        append(user.email)
                        if (user.schoolName.isNotBlank()) {
                            append(" • ")
                            append(user.schoolName)
                        }
                        if (resolvedRole == AdminSelectableRole.GURU_MAPEL && !roleMeta?.selectedSubjects.isNullOrEmpty()) {
                            append(" • ")
                            append(roleMeta?.selectedSubjects.orEmpty().joinToString(", "))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Compact Trailing Actions (48.dp touch targets)
            if (!isSelf && user.status == AccountStatus.PENDING) {
                IconButton(
                    onClick = onQuickApprove,
                    modifier = Modifier.testTag("admin_approve_${user.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Setujui ${user.fullName}",
                        tint = StatusSuccessFg,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            IconButton(
                onClick = onManageClick,
                modifier = Modifier.testTag("admin_manage_${user.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Kelola ${user.fullName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserManageDialog(
    user: UserAccount,
    roleMeta: SchoolNpsnRepository.CloudUserProfileMeta?,
    isSelf: Boolean,
    quotaDescription: String,
    onDismiss: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSuspend: () -> Unit,
    onSaveRole: (UserRole, String, List<String>) -> Unit,
    onOpenCustomQuota: () -> Unit,
    onOpenReset: () -> Unit,
    onOpenDelete: () -> Unit
) {
    val (badgeBg, badgeFg) = when (user.status) {
        AccountStatus.APPROVED -> StatusSuccessBg to StatusSuccessFg
        AccountStatus.PENDING -> StatusWarningBg to StatusWarningFg
        AccountStatus.REJECTED, AccountStatus.SUSPENDED -> StatusErrorBg to StatusErrorFg
    }
    val effectiveJenjang = remember(user.schoolName, user.jenjang, roleMeta?.jenjangCode) {
        val baseJenjang = if (!roleMeta?.jenjangCode.isNullOrBlank()) {
            JenjangPendidikan.fromCode(roleMeta?.jenjangCode)
        } else {
            user.jenjang
        }
        JenjangHelper.resolveEffectiveJenjang(user.schoolName, baseJenjang)
    }
    val initialRoleOpt = remember(user.id, user.role, roleMeta?.teacherRoleType) {
        AdminSelectableRole.from(user, roleMeta)
    }
    val initialMapelSubjects = remember(user.id, roleMeta?.selectedSubjects, effectiveJenjang) {
        RegistrationRoleType.sanitizeSelectedSubjects(
            roleType = RegistrationRoleType.GURU_MAPEL,
            jenjang = effectiveJenjang,
            selected = roleMeta?.selectedSubjects.orEmpty()
        )
    }
    var selectedRoleOpt by remember(user.id, initialRoleOpt) { mutableStateOf(initialRoleOpt) }
    var selectedMapelSubjects by remember(user.id, initialMapelSubjects) { mutableStateOf(initialMapelSubjects) }

    val allowedGuruKelasSubjects = remember(effectiveJenjang) {
        RegistrationRoleType.allowedSubjectsFor(RegistrationRoleType.GURU_KELAS, effectiveJenjang)
    }
    val allowedGuruMapelSubjects = remember(effectiveJenjang) {
        RegistrationRoleType.allowedSubjectsFor(RegistrationRoleType.GURU_MAPEL, effectiveJenjang)
    }
    val roleHasChanges = selectedRoleOpt != initialRoleOpt ||
        (selectedRoleOpt == AdminSelectableRole.GURU_MAPEL &&
            selectedMapelSubjects.sorted() != initialMapelSubjects.sorted()) ||
        (roleMeta == null && selectedRoleOpt.userRole == UserRole.GURU)
    val roleSelectionValid = selectedRoleOpt != AdminSelectableRole.GURU_MAPEL ||
        selectedMapelSubjects.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = user.fullName + if (isSelf) " (Anda)" else "",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                        Text(
                            text = user.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = initialRoleOpt.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Email: ${user.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (user.schoolName.isNotBlank()) {
                        Text(
                            text = "Sekolah: ${user.schoolName} (${effectiveJenjang.label})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (user.nip.isNotBlank() && user.nip != "-") {
                        Text(
                            text = "NIP: ${user.nip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (initialRoleOpt == AdminSelectableRole.GURU_MAPEL && initialMapelSubjects.isNotEmpty()) {
                        Text(
                            text = "Mapel diampu: ${initialMapelSubjects.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = "Kuota AI: $quotaDescription",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = VioletPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Sandi: Terenkripsi satu arah (gunakan Reset Sandi untuk bantuan login)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isSelf) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (user.status != AccountStatus.APPROVED) {
                            Button(
                                onClick = onApprove,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StatusSuccessFg,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_dialog_approve_${user.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Setujui / Aktifkan Akun")
                            }
                        }

                        if (user.status == AccountStatus.PENDING) {
                            OutlinedButton(
                                onClick = onReject,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_reject_${user.id}")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Tolak Pendaftaran")
                            }
                        } else if (user.status == AccountStatus.APPROVED) {
                            OutlinedButton(
                                onClick = onSuspend,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Nonaktifkan Sementara")
                            }
                        }

                        Text(
                            text = "Atur Peran Akun:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AdminSelectableRole.entries.forEach { opt ->
                                FilterChip(
                                    selected = selectedRoleOpt == opt,
                                    onClick = {
                                        selectedRoleOpt = opt
                                        if (opt == AdminSelectableRole.GURU_MAPEL && selectedMapelSubjects.isEmpty()) {
                                            selectedMapelSubjects = initialMapelSubjects
                                        }
                                    },
                                    label = { Text(opt.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_role_${opt.code}_${user.id}")
                                )
                            }
                        }

                        if (selectedRoleOpt == AdminSelectableRole.GURU_MAPEL) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Pilih Mata Pelajaran (${effectiveJenjang.label}):",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        allowedGuruMapelSubjects.forEach { subject ->
                                            val isSelected = selectedMapelSubjects.any { it.equals(subject, ignoreCase = true) }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedMapelSubjects = if (isSelected) {
                                                        selectedMapelSubjects.filterNot { it.equals(subject, ignoreCase = true) }
                                                    } else {
                                                        (selectedMapelSubjects + subject).distinct()
                                                    }
                                                },
                                                label = { Text(subject) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_mapel_${subject.lowercase().replace(' ', '_')}_${user.id}")
                                            )
                                        }
                                    }
                                    if (selectedMapelSubjects.isEmpty()) {
                                        Text(
                                            text = "Pilih minimal 1 mata pelajaran sebelum menyimpan.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusErrorFg
                                        )
                                    }
                                }
                            }
                        } else if (selectedRoleOpt == AdminSelectableRole.GURU_KELAS) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (effectiveJenjang == JenjangPendidikan.SD) {
                                            "Otomatis seluruh mata pelajaran kelas SD kecuali Pendidikan Agama & PJOK:"
                                        } else {
                                            "Otomatis seluruh mata pelajaran ${effectiveJenjang.label}:"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = allowedGuruKelasSubjects.joinToString(", "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (roleHasChanges) {
                            Button(
                                onClick = {
                                    val subjectsToSave = when (selectedRoleOpt) {
                                        AdminSelectableRole.GURU_KELAS -> allowedGuruKelasSubjects
                                        AdminSelectableRole.GURU_MAPEL -> selectedMapelSubjects
                                        AdminSelectableRole.GURU_BK -> listOf(RegistrationRoleType.SUBJECT_BK)
                                        AdminSelectableRole.KEPALA_SEKOLAH,
                                        AdminSelectableRole.ADMIN -> emptyList()
                                    }
                                    val roleTypeCode = if (selectedRoleOpt == AdminSelectableRole.ADMIN) "" else selectedRoleOpt.code
                                    onSaveRole(selectedRoleOpt.userRole, roleTypeCode, subjectsToSave)
                                },
                                enabled = roleSelectionValid,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_save_role_${user.id}")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simpan Peran (${selectedRoleOpt.shortLabel})")
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenCustomQuota,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_custom_quota_${user.id}")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Atur Kuota AI Guru Ini")
                        }

                        OutlinedButton(
                            onClick = onOpenReset,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_reset_user_${user.id}")
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset Sandi / Pulihkan Akun")
                        }

                        OutlinedButton(
                            onClick = onOpenDelete,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusErrorFg),
                            border = BorderStroke(1.dp, StatusErrorFg.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_delete_${user.id}")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hapus Akun Ini")
                        }
                    }
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        text = "Peran akun Anda saat ini adalah ${initialRoleOpt.label}. Demi keamanan, peran Admin aktif tidak dapat diturunkan sendiri dari perangkat ini. Gunakan menu di akun guru lain untuk mengubah peran mereka.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

private enum class CustomQuotaMode {
    STANDARD,
    CUSTOM,
    UNLIMITED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminTeacherCustomQuotaDialog(
    user: UserAccount,
    policy: DailyAiQuotaPolicy,
    onDismiss: () -> Unit,
    onConfirm: (customLimitOrNull: Int?) -> Unit
) {
    val existingOverride = policy.customOverrideFor(user.id)
    var mode by remember(user.id, existingOverride) {
        mutableStateOf(
            when (existingOverride) {
                null -> CustomQuotaMode.STANDARD
                DailyAiQuotaPolicy.UNLIMITED_OVERRIDE -> CustomQuotaMode.UNLIMITED
                else -> CustomQuotaMode.CUSTOM
            }
        )
    }
    var customValue by remember(user.id, existingOverride) {
        mutableIntStateOf(
            if (existingOverride != null && existingOverride > 0) existingOverride else policy.defaultDailyLimit
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Tune, contentDescription = null, tint = VioletPrimary) },
        title = {
            Text(
                text = "Kuota AI: ${user.fullName}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih batas harian dokumen AI khusus untuk akun ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Option 1: Follow school default
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { mode = CustomQuotaMode.STANDARD }
                        .padding(horizontal = 4.dp)
                ) {
                    RadioButton(
                        selected = mode == CustomQuotaMode.STANDARD,
                        onClick = { mode = CustomQuotaMode.STANDARD }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Ikuti Standar Sekolah",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${policy.defaultDailyLimit} dokumen/hari",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Option 2: Custom number
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { mode = CustomQuotaMode.CUSTOM }
                        .padding(horizontal = 4.dp)
                ) {
                    RadioButton(
                        selected = mode == CustomQuotaMode.CUSTOM,
                        onClick = { mode = CustomQuotaMode.CUSTOM }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Batas Khusus (1–100 dok/hari)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (mode == CustomQuotaMode.CUSTOM) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    customValue = (customValue - 1).coerceAtLeast(DailyAiQuotaPolicy.MIN_DAILY_LIMIT)
                                },
                                enabled = customValue > DailyAiQuotaPolicy.MIN_DAILY_LIMIT
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi kuota")
                            }
                            Text(
                                text = "$customValue dok/hari",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = VioletPrimary
                            )
                            IconButton(
                                onClick = {
                                    customValue = (customValue + 1).coerceAtMost(DailyAiQuotaPolicy.MAX_DAILY_LIMIT)
                                },
                                enabled = customValue < DailyAiQuotaPolicy.MAX_DAILY_LIMIT
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah kuota")
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(3, 5, 10, 15, 20, 30).forEach { preset ->
                            FilterChip(
                                selected = customValue == preset,
                                onClick = { customValue = preset },
                                label = { Text("$preset") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                // Option 3: Unlimited
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { mode = CustomQuotaMode.UNLIMITED }
                        .padding(horizontal = 4.dp)
                ) {
                    RadioButton(
                        selected = mode == CustomQuotaMode.UNLIMITED,
                        onClick = { mode = CustomQuotaMode.UNLIMITED }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Tanpa Batas Harian",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Guru ini bebas membuat perangkat ajar tanpa kuota harian",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = when (mode) {
                        CustomQuotaMode.STANDARD -> null
                        CustomQuotaMode.CUSTOM -> customValue.coerceIn(
                            DailyAiQuotaPolicy.MIN_DAILY_LIMIT,
                            DailyAiQuotaPolicy.MAX_DAILY_LIMIT
                        )
                        CustomQuotaMode.UNLIMITED -> DailyAiQuotaPolicy.UNLIMITED_OVERRIDE
                    }
                    onConfirm(result)
                },
                modifier = Modifier.testTag("admin_confirm_custom_quota_button")
            ) {
                Text("Simpan Kuota")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

private fun generateSecureTempPassword(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val rng = SecureRandom()
    val code = buildString {
        repeat(6) { append(alphabet[rng.nextInt(alphabet.length)]) }
    }
    return "DSK-$code"
}

@Composable
private fun AdminResetUserDialog(
    user: UserAccount,
    onDismiss: () -> Unit,
    onConfirm: (newPassword: String?, restoreApproved: Boolean) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(true) }
    var restoreApproved by remember { mutableStateOf(user.status != AccountStatus.APPROVED) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LockReset, contentDescription = null) },
        title = { Text("Reset Akun ${user.fullName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Demi keamanan privasi, sandi lama guru terenkripsi satu arah dan tidak dapat dilihat. Buat sandi sementara baru untuk ${user.email} lalu kirim ke guru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Sandi Sementara Baru (min. 6 karakter)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan sandi" else "Lihat sandi"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_reset_password_input")
                )
                OutlinedButton(
                    onClick = {
                        newPassword = generateSecureTempPassword()
                        showPassword = true
                        localError = null
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_generate_temp_pw_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buat Sandi Sementara Otomatis")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = restoreApproved,
                        onCheckedChange = { restoreApproved = it; localError = null }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Aktifkan kembali status akun (Disetujui)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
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
                    val trimmed = newPassword.trim()
                    when {
                        trimmed.isEmpty() && !restoreApproved ->
                            localError = "Isi kata sandi baru atau centang aktifkan akun."
                        trimmed.isNotEmpty() && trimmed.length < 6 ->
                            localError = "Kata sandi baru minimal 6 karakter."
                        else -> onConfirm(trimmed.ifEmpty { null }, restoreApproved)
                    }
                },
                modifier = Modifier.testTag("admin_confirm_reset_user_button")
            ) {
                Text("Simpan Reset")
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
private fun AdminTempPasswordResultDialog(
    user: UserAccount,
    tempPassword: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shareMessage = remember(user, tempPassword) {
        buildString {
            appendLine("Halo Bapak/Ibu ${user.fullName},")
            appendLine("Kata sandi akun D'SAKU GURU Anda telah direset oleh Admin.")
            appendLine()
            appendLine("Email: ${user.email}")
            appendLine("Sandi Sementara: $tempPassword")
            appendLine()
            append("Silakan masuk lalu segera ganti kata sandi Anda di menu Profil & Pengaturan.")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccessFg) },
        title = { Text("Sandi Sementara Tersimpan", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sandi ini hanya ditampilkan sekali di layar ini (tersimpan terenkripsi di server). Segera salin atau bagikan ke guru:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = user.fullName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Email: ${user.email}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Sandi Sementara: $tempPassword",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = VioletPrimary
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Info Login D'SAKU GURU", shareMessage))
                        Toast.makeText(context, "Info login sementara disalin!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_copy_temp_pw_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salin Info Login")
                }
                Button(
                    onClick = {
                        val waIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(shareMessage)}")
                        )
                        runCatching { context.startActivity(waIntent) }
                            .onFailure {
                                val fallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareMessage)
                                }
                                runCatching { context.startActivity(Intent.createChooser(fallback, "Kirim Info Login")) }
                            }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccessFg, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_share_temp_pw_wa_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kirim via WhatsApp")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Selesai")
            }
        }
    )
}
