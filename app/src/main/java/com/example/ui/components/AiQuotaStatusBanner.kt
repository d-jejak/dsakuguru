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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiQuotaHelper
import com.example.ai.AiQuotaStatus
import com.example.notification.AppNotificationHelper
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import kotlinx.coroutines.delay

/**
 * Calming status card displaying AI API quota exhaustion, exact local reactivation clock time
 * (WIB/WITA/WIT), a live 1-second countdown timer, and automatic phone notification status.
 */
@Composable
fun AiQuotaStatusBanner(
    status: AiQuotaStatus,
    onQuotaExpired: () -> Unit,
    onRetryNow: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember(status.resetAtMillis) {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(status.resetAtMillis) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            if (current >= status.resetAtMillis) {
                onQuotaExpired()
                break
            }
            delay(1_000L)
        }
    }

    val remainingMs = status.remainingMillis(nowMillis)
    val resetLabel = remember(status.resetAtMillis, nowMillis / 60_000L) {
        AiQuotaHelper.formatLocalResetLabel(status.resetAtMillis, nowMillis)
    }
    val countdownText = AiQuotaHelper.formatCountdown(remainingMs)
    val hasNotifPermission = remember(nowMillis / 10_000L) {
        AppNotificationHelper.hasNotificationPermission(context)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = StatusWarningBg,
        border = BorderStroke(1.2.dp, StatusWarningFg.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_quota_status_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(StatusWarningFg.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Status limit AI",
                        tint = StatusWarningFg,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StatusWarningFg.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (status.isDailyLimit) {
                                "KUOTA HARIAN HABIS"
                            } else {
                                "LIMIT SEMENTARA (PER MENIT)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = StatusWarningFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (status.isDailyLimit) {
                            "Kuota Harian Asisten AI Habis"
                        } else {
                            "Limit Sementara (Per Menit) Tercapai"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusWarningFg
                    )
                    Text(
                        text = status.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarningFg.copy(alpha = 0.88f)
                    )
                }
            }

            // Prominent Reactivation Clock & Live Countdown Pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, StatusWarningFg.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Perkiraan aktif kembali: $resetLabel",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Hitung mundur: $countdownText",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = StatusWarningFg
                    )
                    Text(
                        text = if (status.isDailyLimit) {
                            "Reset harian kuota AI Google terjadi pukul 00.00 waktu Pasifik (sekitar pukul 14.00–15.00 WIB)."
                        } else {
                            "Antrean permintaan per menit akan pulih otomatis dalam beberapa menit tanpa menunggu besok."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Automatic Phone Notification Status Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (hasNotifPermission) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.NotificationsOff
                    },
                    contentDescription = null,
                    tint = StatusWarningFg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasNotifPermission) {
                        "Notifikasi otomatis bilah atas HP sudah dijadwalkan saat AI aktif kembali (meski aplikasi ditutup)."
                    } else {
                        "Aktifkan izin notifikasi HP agar Anda mendapat pemberitahuan otomatis saat AI siap kembali."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusWarningFg.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasNotifPermission) {
                    OutlinedButton(
                        onClick = { AppNotificationHelper.openAppNotificationSettings(context) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, StatusWarningFg.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("enable_quota_notif_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = StatusWarningFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Aktifkan Notif",
                            color = StatusWarningFg,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                if (onRetryNow != null) {
                    OutlinedButton(
                        onClick = onRetryNow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, StatusWarningFg.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quota_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = StatusWarningFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Coba Lagi",
                            color = StatusWarningFg,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
