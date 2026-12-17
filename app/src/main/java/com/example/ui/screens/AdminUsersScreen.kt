package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountStatus
import com.example.model.AnnouncementCategory
import com.example.model.SchoolAnnouncement
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.ComposeAnnouncementDialog
import com.example.ui.components.SchoolAnnouncementsListDialog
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

private enum class AdminUserFilter(val label: String) {
    PENDING("Menunggu"),
    APPROVED("Aktif"),
    ALL("Semua")
}

@Composable
fun AdminUsersScreen(
    currentUser: UserAccount,
    users: List<UserAccount>,
    onBack: () -> Unit,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onSuspend: (String) -> Unit,
    onToggleRole: (String, UserRole) -> Unit,
    onResetUserAccount: (targetUserId: String, newPassword: String?, restoreApproved: Boolean) -> Unit,
    onResetAllTeacherAccounts: () -> Unit,
    onDelete: (String) -> Unit,
    announcements: List<SchoolAnnouncement> = emptyList(),
    onPublishAnnouncement: (String, String, AnnouncementCategory, Boolean, Boolean, String?, String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteAnnouncement: (String) -> Unit = {},
    onRefreshAnnouncements: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var filter by remember { mutableStateOf(AdminUserFilter.PENDING) }
    var resetTargetUser by remember { mutableStateOf<UserAccount?>(null) }
    var showResetAllDialog by remember { mutableStateOf(false) }
    var showComposeAnnouncement by remember { mutableStateOf(false) }
    var directMessageTarget by remember { mutableStateOf<UserAccount?>(null) }
    var showAnnouncementsList by remember { mutableStateOf(false) }

    val pendingCount = users.count { it.status == AccountStatus.PENDING }
    val approvedCount = users.count { it.status == AccountStatus.APPROVED }
    val teacherCount = users.count { it.role != UserRole.ADMIN }

    val filteredUsers = remember(users, filter) {
        when (filter) {
            AdminUserFilter.PENDING -> users.filter { it.status == AccountStatus.PENDING }
            AdminUserFilter.APPROVED -> users.filter { it.status == AccountStatus.APPROVED }
            AdminUserFilter.ALL -> users
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        text = "Kelola registrasi, persetujuan & reset akun guru",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoftCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                    Text(
                        text = pendingCount.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldAccent
                    )
                    Text("Menunggu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SoftCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                    Text(
                        text = approvedCount.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusSuccessFg
                    )
                    Text("Aktif", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SoftCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                    Text(
                        text = users.size.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Total User", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Admin Messaging & Notification Center Card
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pesan Admin ke Guru",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        val latest = announcements.firstOrNull()
                        Text(
                            text = if (latest != null) {
                                "${announcements.size} pesan terkirim • Terbaru (${latest.audienceLabel}): ${latest.title}"
                            } else {
                                "Kirim pesan massal ke semua guru atau pesan pribadi ke guru tertentu — tampil langsung di ikon notifikasi."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            directMessageTarget = null
                            showComposeAnnouncement = true
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_compose_announcement_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kirim Pesan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            onRefreshAnnouncements()
                            showAnnouncementsList = true
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_view_announcements_button")
                    ) {
                        Text("Riwayat (${announcements.size})")
                    }
                }
            }
        }

        // Admin Bulk Reset Bar
        if (teacherCount > 0) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Reset Akun Guru",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Hapus semua akun guru terdaftar ($teacherCount akun). Akun Google Admin tetap aman.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showResetAllDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusErrorFg),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_reset_all_teachers_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Semua")
                        }
                    }
                }
            }
        }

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

        if (filteredUsers.isEmpty()) {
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
                            text = if (filter == AdminUserFilter.PENDING) {
                                "Tidak ada guru yang menunggu persetujuan."
                            } else {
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
                AdminUserCard(
                    user = user,
                    isSelf = user.id == currentUser.id,
                    onApprove = { onApprove(user.id) },
                    onReject = { onReject(user.id) },
                    onSuspend = { onSuspend(user.id) },
                    onResetAccount = { resetTargetUser = user },
                    onSendMessage = {
                        directMessageTarget = user
                        showComposeAnnouncement = true
                    },
                    onToggleRole = {
                        val nextRole = if (user.role == UserRole.ADMIN) UserRole.GURU else UserRole.ADMIN
                        onToggleRole(user.id, nextRole)
                    },
                    onDelete = { onDelete(user.id) }
                )
            }
        }
    }

    resetTargetUser?.let { target ->
        AdminResetUserDialog(
            user = target,
            onDismiss = { resetTargetUser = null },
            onConfirm = { newPassword, restoreApproved ->
                resetTargetUser = null
                onResetUserAccount(target.id, newPassword, restoreApproved)
            }
        )
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = StatusErrorFg) },
            title = { Text("Reset Semua Akun Guru?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Tindakan ini akan menghapus seluruh akun guru terdaftar ($teacherCount akun) sehingga guru perlu mendaftar ulang. Akun Google Admin tidak akan terhapus.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetAllDialog = false
                        onResetAllTeacherAccounts()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusErrorFg, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_reset_all_teachers_button")
                ) {
                    Text("Ya, Reset Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showComposeAnnouncement) {
        ComposeAnnouncementDialog(
            schoolName = currentUser.schoolName,
            teachers = users.filter { it.id != currentUser.id },
            initialTargetTeacher = directMessageTarget,
            onDismiss = {
                showComposeAnnouncement = false
                directMessageTarget = null
            },
            onPublish = onPublishAnnouncement
        )
    }

    if (showAnnouncementsList) {
        SchoolAnnouncementsListDialog(
            announcements = announcements,
            isAdmin = true,
            currentUserId = currentUser.id,
            onRefresh = onRefreshAnnouncements,
            onDeleteAnnouncement = onDeleteAnnouncement,
            onOpenCompose = {
                directMessageTarget = null
                showComposeAnnouncement = true
            },
            onDismiss = { showAnnouncementsList = false }
        )
    }
}

@Composable
private fun AdminUserCard(
    user: UserAccount,
    isSelf: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSuspend: () -> Unit,
    onResetAccount: () -> Unit,
    onSendMessage: () -> Unit,
    onToggleRole: () -> Unit,
    onDelete: () -> Unit
) {
    val (badgeBg, badgeFg) = when (user.status) {
        AccountStatus.APPROVED -> StatusSuccessBg to StatusSuccessFg
        AccountStatus.PENDING -> StatusWarningBg to StatusWarningFg
        AccountStatus.REJECTED, AccountStatus.SUSPENDED -> StatusErrorBg to StatusErrorFg
    }

    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (user.role == UserRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.fullName + if (isSelf) " (Anda)" else "",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${user.email} • ${user.schoolName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isSelf) {
                IconButton(
                    onClick = onSendMessage,
                    modifier = Modifier.testTag("admin_message_${user.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MailOutline,
                        contentDescription = "Kirim Pesan ke ${user.fullName}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("admin_delete_${user.id}")) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus Pengguna",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                Text(
                    text = user.status.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = user.role.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (!isSelf) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (user.status != AccountStatus.APPROVED) {
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccessFg, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_approve_${user.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Setujui")
                    }
                }
                if (user.status == AccountStatus.PENDING) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_reject_${user.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tolak")
                    }
                } else if (user.status == AccountStatus.APPROVED) {
                    OutlinedButton(
                        onClick = onSuspend,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nonaktifkan", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onToggleRole,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (user.role == UserRole.ADMIN) "Jadi Guru" else "Jadi Admin",
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onResetAccount,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_reset_user_${user.id}")
            ) {
                Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Sandi / Pulihkan Akun")
            }
        }
    }
}

@Composable
private fun AdminResetUserDialog(
    user: UserAccount,
    onDismiss: () -> Unit,
    onConfirm: (newPassword: String?, restoreApproved: Boolean) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var restoreApproved by remember { mutableStateOf(user.status != AccountStatus.APPROVED) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LockReset, contentDescription = null) },
        title = { Text("Reset Akun ${user.fullName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Atur ulang kata sandi sementara untuk ${user.email} dan/atau aktifkan kembali status akun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Kata Sandi Baru (min. 6 karakter, opsional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_reset_password_input")
                )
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
