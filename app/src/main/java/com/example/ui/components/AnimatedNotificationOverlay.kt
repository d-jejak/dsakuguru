package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AppNotificationTone {
    SUCCESS,
    CLOUD_SYNC,
    EXPORT,
    WARNING,
    DELETE,
    ERROR,
    INFO
}

data class AppNotificationEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val title: String,
    val tone: AppNotificationTone,
    val durationMs: Long
) {
    companion object {
        fun fromMessage(message: String): AppNotificationEvent {
            val lower = message.lowercase()
            val (tone, title, duration) = when {
                lower.contains("gagal") ||
                    lower.contains("ditolak") ||
                    lower.contains("tidak ditemukan") ||
                    lower.contains("tidak valid") ||
                    lower.contains("tidak cocok") ||
                    lower.contains("tidak sesuai") ||
                    lower.contains("wajib diisi") ||
                    lower.contains("salah") ||
                    lower.contains("http 4") ||
                    lower.contains("http 5") ||
                    lower.contains("akses ditolak") -> {
                    Triple(AppNotificationTone.ERROR, "Perhatian", 4200L)
                }

                lower.contains("dihapus") || lower.contains("direset") -> {
                    Triple(AppNotificationTone.DELETE, "Data Diperbarui", 3200L)
                }

                lower.contains("pdf") ||
                    lower.contains("word") ||
                    lower.contains(".docx") ||
                    lower.contains("disalin") ||
                    lower.contains("ekspor") -> {
                    Triple(AppNotificationTone.EXPORT, "Dokumen Siap", 3400L)
                }

                lower.contains("supabase") ||
                    lower.contains("database") ||
                    lower.contains("sinkron") ||
                    lower.contains("cloud") -> {
                    if (lower.contains("belum") || lower.contains("dimatikan")) {
                        Triple(AppNotificationTone.WARNING, "Info Cloud", 3600L)
                    } else {
                        Triple(AppNotificationTone.CLOUD_SYNC, "Sinkronisasi Cloud", 3400L)
                    }
                }

                lower.contains("menunggu") ||
                    lower.contains("belum") ||
                    lower.contains("dinonaktifkan") -> {
                    Triple(AppNotificationTone.WARNING, "Informasi", 3600L)
                }

                lower.contains("disimpan") ||
                    lower.contains("tersimpan") ||
                    lower.contains("berhasil") ||
                    lower.contains("selamat datang") ||
                    lower.contains("dibuat") ||
                    lower.contains("ditandai") ||
                    lower.contains("diperbarui") ||
                    lower.contains("disetujui") ||
                    lower.contains("diaktifkan") -> {
                    val label = when {
                        lower.contains("selamat datang") -> "Selamat Datang"
                        lower.contains("disimpan") || lower.contains("tersimpan") -> "Data Tersimpan"
                        lower.contains("ditandai") -> "Presensi Tercatat"
                        else -> "Berhasil"
                    }
                    Triple(AppNotificationTone.SUCCESS, label, 3000L)
                }

                else -> Triple(AppNotificationTone.INFO, "D'Saku Guru", 3000L)
            }
            return AppNotificationEvent(
                id = System.nanoTime(),
                message = message,
                title = title,
                tone = tone,
                durationMs = duration
            )
        }
    }
}

private data class NotificationVisualStyle(
    val accentStart: Color,
    val accentEnd: Color,
    val badgeTintBg: Color,
    val icon: ImageVector,
    val badgeLabel: String
)

@Composable
private fun resolveNotificationStyle(tone: AppNotificationTone): NotificationVisualStyle {
    return when (tone) {
        AppNotificationTone.SUCCESS -> NotificationVisualStyle(
            accentStart = Color(0xFF10B981),
            accentEnd = StatusSuccessFg,
            badgeTintBg = Color(0xFF10B981).copy(alpha = 0.14f),
            icon = Icons.Rounded.AutoAwesome,
            badgeLabel = "SUKSES"
        )
        AppNotificationTone.CLOUD_SYNC -> NotificationVisualStyle(
            accentStart = VioletPrimary,
            accentEnd = VioletBright,
            badgeTintBg = VioletPrimary.copy(alpha = 0.14f),
            icon = Icons.Rounded.CloudDone,
            badgeLabel = "CLOUD"
        )
        AppNotificationTone.EXPORT -> NotificationVisualStyle(
            accentStart = VioletPrimary,
            accentEnd = GoldAccent,
            badgeTintBg = VioletPrimary.copy(alpha = 0.14f),
            icon = Icons.Rounded.PictureAsPdf,
            badgeLabel = "EKSPOR"
        )
        AppNotificationTone.WARNING -> NotificationVisualStyle(
            accentStart = GoldAccent,
            accentEnd = StatusWarningFg,
            badgeTintBg = GoldAccent.copy(alpha = 0.18f),
            icon = Icons.Rounded.Info,
            badgeLabel = "INFO"
        )
        AppNotificationTone.DELETE -> NotificationVisualStyle(
            accentStart = GoldDeep,
            accentEnd = StatusWarningFg,
            badgeTintBg = GoldAccent.copy(alpha = 0.16f),
            icon = Icons.Rounded.DeleteSweep,
            badgeLabel = "HAPUS"
        )
        AppNotificationTone.ERROR -> NotificationVisualStyle(
            accentStart = Color(0xFFEF4444),
            accentEnd = StatusErrorFg,
            badgeTintBg = Color(0xFFEF4444).copy(alpha = 0.14f),
            icon = Icons.Rounded.ErrorOutline,
            badgeLabel = "PERHATIAN"
        )
        AppNotificationTone.INFO -> NotificationVisualStyle(
            accentStart = VioletPrimary,
            accentEnd = VioletBright,
            badgeTintBg = VioletPrimary.copy(alpha = 0.14f),
            icon = Icons.Rounded.Sync,
            badgeLabel = "NOTIFIKASI"
        )
    }
}

/**
 * Floating executive notification banner anchored at the top safe-area.
 * Features spring entrance, custom drawn checkmark / shake icon animation,
 * glow halo pulse, countdown progress bar, and swipe-up dismissal.
 */
@Composable
fun AnimatedNotificationOverlay(
    event: AppNotificationEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayedEvent by remember { mutableStateOf<AppNotificationEvent?>(null) }
    var visible by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(event?.id) {
        if (event != null) {
            displayedEvent = event
            visible = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            visible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible && displayedEvent != null,
            enter = slideInVertically(
                initialOffsetY = { -it - 64 },
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it - 48 },
                animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
            ) + fadeOut(
                animationSpec = tween(durationMillis = 170)
            ) + scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(durationMillis = 180)
            )
        ) {
            val active = displayedEvent ?: return@AnimatedVisibility
            key(active.id) {
                ExecutiveNotificationCard(
                    event = active,
                    onDismiss = {
                        visible = false
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun ExecutiveNotificationCard(
    event: AppNotificationEvent,
    onDismiss: () -> Unit
) {
    val style = resolveNotificationStyle(event.tone)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val progress = remember { Animatable(1f) }
    val iconScale = remember { Animatable(0.55f) }
    val haloProgress = remember { Animatable(0f) }
    val checkTrim = remember { Animatable(0f) }
    val shakeOffset = remember { Animatable(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(event.id) {
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.48f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        launch {
            haloProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
        if (event.tone == AppNotificationTone.SUCCESS) {
            launch {
                delay(90L)
                checkTrim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                )
            }
        }
        if (event.tone == AppNotificationTone.ERROR) {
            launch {
                delay(110L)
                for (delta in listOf(-7f, 7f, -4f, 4f, 0f)) {
                    shakeOffset.animateTo(
                        targetValue = delta,
                        animationSpec = tween(durationMillis = 48)
                    )
                }
            }
        }
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = event.durationMs.toInt(),
                easing = LinearEasing
            )
        )
        onDismiss()
    }

    val shape = RoundedCornerShape(22.dp)
    val cardBg = if (isDark) Color(0xFF1F243D) else Color(0xFFFFFFFF)
    val borderColor = if (isDark) {
        style.accentStart.copy(alpha = 0.34f)
    } else {
        style.accentStart.copy(alpha = 0.24f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .offset { IntOffset(0, dragOffsetY.roundToInt()) }
            .pointerInput(event.id) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetY < -36f) {
                            onDismiss()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        val next = dragOffsetY + dragAmount
                        dragOffsetY = next.coerceIn(-120f, 18f)
                    }
                )
            }
            .shadow(
                elevation = if (isDark) 18.dp else 14.dp,
                shape = shape,
                ambientColor = style.accentStart.copy(alpha = 0.35f),
                spotColor = style.accentStart.copy(alpha = 0.42f)
            )
            .clip(shape)
            .background(cardBg)
            .border(width = 1.2.dp, color = borderColor, shape = shape)
            .testTag("app_notification_toast")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sleek vertical gradient accent bar
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(listOf(style.accentStart, style.accentEnd))
                        )
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Animated icon medallion with halo ripple & drawn checkmark
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .offset { IntOffset(shakeOffset.value.dp.roundToPx(), 0) },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(44.dp)) {
                        val haloAlpha = (1f - haloProgress.value) * 0.36f
                        if (haloAlpha > 0.01f) {
                            drawCircle(
                                color = style.accentStart.copy(alpha = haloAlpha),
                                radius = (size.minDimension * 0.36f) + (size.minDimension * 0.24f * haloProgress.value)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .scale(iconScale.value)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(style.accentStart, style.accentEnd))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (event.tone == AppNotificationTone.SUCCESS) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val fullPath = Path().apply {
                                    moveTo(size.width * 0.16f, size.height * 0.54f)
                                    lineTo(size.width * 0.42f, size.height * 0.78f)
                                    lineTo(size.width * 0.86f, size.height * 0.26f)
                                }
                                val measure = PathMeasure()
                                measure.setPath(fullPath, false)
                                val partialPath = Path()
                                measure.getSegment(0f, measure.length * checkTrim.value, partialPath, true)
                                drawPath(
                                    path = partialPath,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        } else {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Title badge + message
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = style.badgeTintBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = style.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = style.accentEnd,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = event.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("notification_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup notifikasi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Sleek animated countdown bar along the bottom edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(style.accentStart.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(listOf(style.accentStart, style.accentEnd))
                        )
                )
            }
        }
    }
}
