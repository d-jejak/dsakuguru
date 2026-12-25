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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.TeacherDailyQuotaSummary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

/**
 * Compact card displayed in the AI Assistant & Generator screens showing the teacher's
 * personal daily document generation quota (e.g., 3/5 today) or Unlimited Admin/Custom access.
 */
@Composable
fun TeacherDailyQuotaCard(
    summary: TeacherDailyQuotaSummary,
    onUpgradeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isLow = !summary.isUnlimited && !summary.isExhausted && summary.remaining <= 2

    val containerBg: Color
    val accentFg: Color
    val iconVector = when {
        summary.isUnlimited -> Icons.Rounded.AllInclusive
        summary.isExhausted -> Icons.Rounded.Block
        isLow -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.AutoAwesome
    }

    when {
        summary.isUnlimited -> {
            containerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            accentFg = VioletPrimary
        }
        summary.isExhausted -> {
            containerBg = StatusErrorBg
            accentFg = StatusErrorFg
        }
        isLow -> {
            containerBg = StatusWarningBg
            accentFg = StatusWarningFg
        }
        else -> {
            containerBg = MaterialTheme.colorScheme.surface
            accentFg = VioletPrimary
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(1.dp, accentFg.copy(alpha = if (summary.isExhausted || isLow) 0.35f else 0.2f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("teacher_daily_quota_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentFg.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = accentFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when {
                        summary.isAdminExempt -> "Kuota AI Harian (Admin)"
                        summary.isUnlimited -> "Kuota AI Harian (Khusus)"
                        summary.isExhausted -> "Kuota Harian Anda Habis"
                        else -> "Kuota Generate AI Hari Ini"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (summary.isExhausted || isLow) accentFg else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!summary.isUnlimited && onUpgradeClick != null && !summary.isAdminExempt) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        onClick = onUpgradeClick,
                        shape = RoundedCornerShape(50),
                        color = if (summary.isExhausted) StatusErrorFg else VioletPrimary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quota_upgrade_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.RocketLaunch,
                                contentDescription = "Upgrade Kuota AI",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Upgrade",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        summary.isUnlimited -> StatusSuccessBg
                        summary.isExhausted -> StatusErrorFg.copy(alpha = 0.14f)
                        isLow -> StatusWarningFg.copy(alpha = 0.14f)
                        else -> VioletPrimary.copy(alpha = 0.12f)
                    }
                ) {
                    Text(
                        text = if (summary.isUnlimited) {
                            "Bebas"
                        } else {
                            "${summary.usedToday}/${summary.dailyLimit}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (summary.isUnlimited) StatusSuccessFg else accentFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = when {
                    summary.isUnlimited ->
                        "Akses tanpa batas harian • Hari ini sudah membuat ${summary.usedToday} dokumen."
                    summary.isExhausted ->
                        "Tercapai ${summary.usedToday}/${summary.dailyLimit} dokumen. Reset besok pukul 00.00 atau upgrade kuota via BRI/QRIS."
                    else ->
                        "Sisa ${summary.remaining} dari ${summary.dailyLimit} dokumen hari ini (reset pukul 00.00)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (summary.isExhausted || isLow) {
                    accentFg.copy(alpha = 0.9f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            if (!summary.isUnlimited) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentFg.copy(alpha = 0.14f))
                ) {
                    val barBrush = when {
                        summary.isExhausted -> Brush.horizontalGradient(listOf(StatusErrorFg, StatusErrorFg))
                        isLow -> Brush.horizontalGradient(listOf(GoldAccent, StatusWarningFg))
                        else -> Brush.horizontalGradient(listOf(VioletPrimary, VioletBright))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(summary.progressFraction.coerceAtLeast(if (summary.usedToday > 0) 0.06f else 0f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(barBrush)
                    )
                }
            }
        }
    }
}
