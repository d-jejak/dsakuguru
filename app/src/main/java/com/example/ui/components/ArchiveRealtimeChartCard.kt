package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.TeacherDailyQuotaSummary
import com.example.model.PerangkatDocument
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

private val CyanAccent = Color(0xFF06B6D4)
private val IndigoAccent = Color(0xFF4F46E5)
private val EmeraldAccent = Color(0xFF10B981)

/**
 * Animated realtime analytics card for ArchiveScreen (all user roles).
 * Displays total generated documents and remaining daily AI generation quota with glowing ring gauges
 * plus a live animated distribution bar chart grouped by document type.
 */
@Composable
fun ArchiveRealtimeChartCard(
    allDocuments: List<PerangkatDocument>,
    teacherDailyQuota: TeacherDailyQuotaSummary?,
    modifier: Modifier = Modifier
) {
    val totalCount = allDocuments.size
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    val pulseTransition = rememberInfiniteTransition(label = "archive_live_pulse")
    val liveAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    // Animated total document count & ring sweep (milestone scaling: next multiple of 10 or 5)
    val milestoneTarget = remember(totalCount) {
        when {
            totalCount == 0 -> 10
            totalCount < 10 -> 10
            totalCount < 25 -> 25
            totalCount < 50 -> 50
            else -> ((totalCount / 25) + 1) * 25
        }
    }
    val totalSweepTarget = if (animateIn && totalCount > 0) {
        (totalCount.toFloat() / milestoneTarget.toFloat()).coerceIn(0.08f, 1f)
    } else 0f
    val animatedTotalSweep by animateFloatAsState(
        targetValue = totalSweepTarget,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "total_sweep"
    )
    val animatedTotalCount by animateIntAsState(
        targetValue = if (animateIn) totalCount else 0,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "total_count"
    )

    // Remaining AI quota ring metrics
    val isUnlimited = teacherDailyQuota?.isUnlimited ?: false
    val dailyLimit = teacherDailyQuota?.dailyLimit ?: 0
    val remaining = teacherDailyQuota?.remaining ?: 0
    val isExhausted = teacherDailyQuota?.isExhausted ?: false
    val isLow = !isUnlimited && !isExhausted && remaining <= 2

    val quotaSweepTarget = when {
        !animateIn || teacherDailyQuota == null -> 0f
        isUnlimited -> 1f
        dailyLimit <= 0 -> 0f
        else -> (remaining.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
    }
    val animatedQuotaSweep by animateFloatAsState(
        targetValue = quotaSweepTarget,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "quota_sweep"
    )
    val animatedRemaining by animateIntAsState(
        targetValue = if (animateIn && !isUnlimited) remaining else 0,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "remaining_count"
    )
    val quotaColors = when {
        isUnlimited -> listOf(EmeraldAccent, CyanAccent)
        isExhausted -> listOf(StatusErrorFg, Color(0xFFF43F5E))
        isLow -> listOf(GoldAccent, StatusWarningFg)
        else -> listOf(VioletPrimary, CyanAccent)
    }

    // Real-time document distribution (top 6 types)
    val topCategories = remember(allDocuments) {
        allDocuments
            .groupingBy { it.featureType.shortLabel }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
    }
    val maxCategoryCount = (topCategories.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)

    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("archive_realtime_chart_card"),
        contentPadding = 18.dp
    ) {
        // Header with pulsing LIVE indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Statistik Arsip Realtime",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldAccent.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(liveAlpha)
                            .clip(CircleShape)
                            .background(EmeraldAccent)
                    )
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = StatusSuccessFg
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Dual animated glowing ring gauges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedRingGauge(
                sweepFraction = animatedTotalSweep,
                colors = listOf(VioletPrimary, IndigoAccent, CyanAccent),
                valueText = animatedTotalCount.toString(),
                title = "Total Perangkat",
                subtitle = if (totalCount == 0) "Belum ada dokumen" else "Dibuat • target $milestoneTarget",
                modifier = Modifier.weight(1f)
            )

            AnimatedRingGauge(
                sweepFraction = animatedQuotaSweep,
                colors = quotaColors,
                valueText = when {
                    teacherDailyQuota == null -> "-"
                    isUnlimited -> "∞"
                    else -> animatedRemaining.toString()
                },
                title = "Sisa Kuota AI",
                subtitle = when {
                    teacherDailyQuota == null -> "Memuat kuota..."
                    isUnlimited -> "Bebas tanpa batas"
                    isExhausted -> "Habis • reset 00.00"
                    else -> "dari $dailyLimit hari ini"
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Spacer(modifier = Modifier.height(12.dp))

        // Realtime animated breakdown bars by document type
        if (topCategories.isEmpty()) {
            Text(
                text = "Grafik jenis perangkat akan terisi otomatis secara realtime setelah dokumen pertama dibuat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        } else {
            Text(
                text = "Distribusi Perangkat Terbanyak",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                topCategories.forEachIndexed { idx, (label, count) ->
                    val targetRatio = if (animateIn) {
                        (count.toFloat() / maxCategoryCount.toFloat()).coerceIn(0.14f, 1f)
                    } else 0f
                    val animatedRatio by animateFloatAsState(
                        targetValue = targetRatio,
                        animationSpec = tween(
                            durationMillis = 650 + (idx * 70),
                            easing = FastOutSlowInEasing
                        ),
                        label = "bar_ratio_$idx"
                    )
                    val barBrush = when (idx % 3) {
                        0 -> Brush.verticalGradient(listOf(CyanAccent, VioletPrimary))
                        1 -> Brush.verticalGradient(listOf(VioletBright, IndigoAccent))
                        else -> Brush.verticalGradient(listOf(EmeraldAccent, CyanAccent))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(54.dp)
                                .width(18.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((54f * animatedRatio).dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(barBrush)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedRingGauge(
    sweepFraction: Float,
    colors: List<Color>,
    valueText: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(86.dp)
        ) {
            Canvas(modifier = Modifier.size(86.dp)) {
                val strokeWidth = 9.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                if (sweepFraction > 0.005f) {
                    drawArc(
                        brush = Brush.sweepGradient(colors = colors + colors.first()),
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
