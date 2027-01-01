package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SupabaseConnectionState
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessFg

/**
 * Reusable 3-dot quick actions menu displayed consistently across all main tabs:
 * - Sinkron Cloud
 * - Mode Siang / Mode Malam
 * - Notifikasi Pesan
 * - Keluar Aplikasi (with confirmation dialog)
 */
@Composable
fun AppQuickActionsMenuButton(
    isDarkTheme: Boolean,
    isSyncing: Boolean,
    autoSyncEnabled: Boolean,
    supabaseState: SupabaseConnectionState,
    unreadAnnouncementsCount: Int,
    onSyncNow: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMessages: (() -> Unit)? = null,
    messagesLabel: String = "Kirim Pesan",
    onLogout: () -> Unit,
    testTagPrefix: String = "quick_actions",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        SoftIconCircleButton(
            icon = if (expanded) Icons.Rounded.Close else Icons.Rounded.MoreVert,
            contentDescription = if (unreadAnnouncementsCount > 0) {
                "Menu Cepat ($unreadAnnouncementsCount notifikasi belum dibaca)"
            } else {
                "Menu Cepat"
            },
            onClick = { expanded = !expanded },
            tint = if (unreadAnnouncementsCount > 0) {
                StatusErrorFg
            } else {
                MaterialTheme.colorScheme.primary
            },
            badgeColor = if (unreadAnnouncementsCount > 0) {
                StatusErrorFg
            } else if (autoSyncEnabled && supabaseState is SupabaseConnectionState.Connected) {
                StatusSuccessFg
            } else {
                null
            },
            badgeCount = unreadAnnouncementsCount,
            modifier = Modifier.testTag("${testTagPrefix}_menu_button")
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isSyncing) "Menyinkronkan Cloud..." else "Sinkron Cloud",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                leadingIcon = {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                trailingIcon = if (!isSyncing && autoSyncEnabled && supabaseState is SupabaseConnectionState.Connected) {
                    {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(StatusSuccessFg)
                        )
                    }
                } else null,
                enabled = !isSyncing,
                onClick = {
                    expanded = false
                    onSyncNow()
                },
                modifier = Modifier.testTag("${testTagPrefix}_sync_button")
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isDarkTheme) "Mode Siang" else "Mode Malam",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onToggleTheme()
                },
                modifier = Modifier.testTag("${testTagPrefix}_theme_toggle")
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = "Notifikasi Pesan",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (unreadAnnouncementsCount > 0) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.Notifications
                        },
                        contentDescription = null,
                        tint = if (unreadAnnouncementsCount > 0) {
                            StatusErrorFg
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = if (unreadAnnouncementsCount > 0) {
                    {
                        Surface(
                            color = StatusErrorBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (unreadAnnouncementsCount > 99) "99+" else "$unreadAnnouncementsCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = StatusErrorFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else null,
                onClick = {
                    expanded = false
                    onOpenNotifications()
                },
                modifier = Modifier.testTag("${testTagPrefix}_notifications_button")
            )

            if (onOpenMessages != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                DropdownMenuItem(
                    text = {
                        Text(
                            text = messagesLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = messagesLabel,
                            tint = GoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        expanded = false
                        onOpenMessages()
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_messages_button")
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = "Keluar Aplikasi",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StatusErrorFg
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = StatusErrorFg,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    expanded = false
                    showLogoutConfirmDialog = true
                },
                modifier = Modifier.testTag("${testTagPrefix}_logout_button")
            )
        }
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = StatusErrorFg,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Keluar dari Aplikasi?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Text(
                    text = "Anda akan keluar dari sesi akun saat ini dan kembali ke layar masuk. Seluruh data kelas, siswa, nilai, dan arsip tetap tersimpan aman.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusErrorFg,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("${testTagPrefix}_confirm_logout_button")
                ) {
                    Text("Keluar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutConfirmDialog = false },
                    modifier = Modifier.testTag("${testTagPrefix}_cancel_logout_button")
                ) {
                    Text("Batal")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
