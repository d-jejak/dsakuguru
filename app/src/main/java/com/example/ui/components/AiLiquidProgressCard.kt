package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val LiquidCyan = Color(0xFF06B6D4)
private val LiquidEmerald = Color(0xFF10B981)
private val LiquidTeal = Color(0xFF14B8A6)
private val LiquidIndigo = Color(0xFF4F46E5)

private data class BubbleSeed(
    val xFraction: Float,
    val radiusFraction: Float,
    val speed: Float,
    val phaseOffset: Float,
    val drift: Float
)

private data class SparkleSeed(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val color: Color
)

@Composable
fun AiLiquidGenerationCard(
    progress: Float,
    isCompleted: Boolean,
    headline: String,
    subtitle: String,
    stageIndex: Int,
    wordCount: Int,
    elapsedSeconds: Int,
    streamingPreviewText: String = "",
    modifier: Modifier = Modifier
) {
    val safeTarget = if (isCompleted) 1f else progress.coerceIn(0.03f, 0.97f)
    val animatedProgress by animateFloatAsState(
        targetValue = safeTarget,
        animationSpec = tween(durationMillis = if (isCompleted) 420 else 550, easing = FastOutSlowInEasing),
        label = "aiLiquidFillLevel"
    )
    val displayPercent = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)

    val infinite = rememberInfiniteTransition(label = "aiLiquidWaves")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "frontWavePhase"
    )
    val backWavePhase by infinite.animateFloat(
        initialValue = (2f * PI).toFloat(),
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "backWavePhase"
    )
    val bubbleTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "bubbleAscent"
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orbAuraPulse"
    )

    val celebrationBurst = remember { Animatable(0f) }
    val checkPopScale = remember { Animatable(0f) }
    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            celebrationBurst.snapTo(0f)
            checkPopScale.snapTo(0f)
            celebrationBurst.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing))
        } else {
            celebrationBurst.snapTo(0f)
            checkPopScale.snapTo(0f)
        }
    }
    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            delay(180L)
            checkPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    val colorTransition by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = tween(420),
        label = "completeColorShift"
    )

    val bubbles = remember {
        listOf(
            BubbleSeed(0.18f, 0.032f, 1.0f, 0.10f, 0.03f),
            BubbleSeed(0.32f, 0.022f, 1.35f, 0.45f, -0.025f),
            BubbleSeed(0.49f, 0.038f, 0.88f, 0.72f, 0.02f),
            BubbleSeed(0.65f, 0.025f, 1.25f, 0.25f, -0.03f),
            BubbleSeed(0.79f, 0.030f, 1.08f, 0.60f, 0.02f),
            BubbleSeed(0.41f, 0.019f, 1.55f, 0.88f, 0.018f),
            BubbleSeed(0.58f, 0.021f, 1.42f, 0.05f, -0.02f)
        )
    }
    val sparkles = remember {
        val palette = listOf(GoldAccent, LiquidEmerald, VioletBright, LiquidCyan)
        List(16) { idx ->
            SparkleSeed(
                angleRad = ((idx * 360f / 16f) * PI / 180f).toFloat(),
                distanceFactor = if (idx % 2 == 0) 0.56f else 0.46f,
                radiusDp = if (idx % 3 == 0) 5.5f else 3.8f,
                color = palette[idx % palette.size]
            )
        }
    }

    var showLivePreview by remember { mutableStateOf(false) }

    val primaryBg = MaterialTheme.colorScheme.surface
    val trackRingColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val activeTopColor = lerp(LiquidCyan, GoldAccent, colorTransition)
    val activeMidColor = lerp(VioletBright, LiquidTeal, colorTransition)
    val activeBotColor = lerp(VioletPrimary, LiquidEmerald, colorTransition)
    val backWaveColor = lerp(LiquidIndigo, LiquidEmerald, colorTransition)

    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isCompleted) "ai_generation_celebration_card" else "ai_liquid_progress_card"),
        contentPadding = 22.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pill Status Badge
            Surface(
                color = if (isCompleted) StatusSuccessBg else VioletPrimary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(
                    1.dp,
                    if (isCompleted) StatusSuccessFg.copy(alpha = 0.35f) else VioletPrimary.copy(alpha = 0.25f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isCompleted) StatusSuccessFg else VioletPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isCompleted) "Selesai 100%!" else "Proses AI Aktif • ${elapsedSeconds} dtk",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isCompleted) StatusSuccessFg else VioletPrimary
                    )
                }
            }

            // Liquid-Fill Circular Orb + Celebration Burst
            Box(
                modifier = Modifier.size(214.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val minDim = min(size.width, size.height)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val orbRadius = minDim * 0.37f
                    val ringRadius = orbRadius + 10.dp.toPx()

                    // Soft breathing ambient glow
                    val glowRadius = orbRadius * (1.20f * auraPulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                activeMidColor.copy(alpha = if (isCompleted) 0.28f else 0.18f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )

                    // Celebration ripple rings & sparkle burst
                    val burst = celebrationBurst.value
                    if (burst > 0f && isCompleted) {
                        val rippleAlpha = (1f - burst).coerceIn(0f, 1f)
                        drawCircle(
                            color = LiquidEmerald.copy(alpha = rippleAlpha * 0.55f),
                            radius = orbRadius + (burst * minDim * 0.16f),
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = GoldAccent.copy(alpha = rippleAlpha * 0.45f),
                            radius = orbRadius + (burst * minDim * 0.24f),
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        sparkles.forEach { sp ->
                            val dist = minDim * sp.distanceFactor * (0.62f + 0.38f * burst)
                            val sx = center.x + cos(sp.angleRad) * dist
                            val sy = center.y + sin(sp.angleRad) * dist
                            val dotAlpha = if (burst < 0.72f) 1f else ((1f - burst) / 0.28f).coerceIn(0f, 1f)
                            drawCircle(
                                color = sp.color.copy(alpha = dotAlpha),
                                radius = sp.radiusDp.dp.toPx() * (0.7f + 0.5f * (1f - burst)),
                                center = Offset(sx, sy)
                            )
                        }
                    }

                    // Outer progress track
                    drawCircle(
                        color = trackRingColor,
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = 6.dp.toPx())
                    )

                    // Outer sweeping progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(activeBotColor, activeMidColor, activeTopColor, activeBotColor),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Inner vessel background
                    drawCircle(color = primaryBg, radius = orbRadius, center = center)

                    // Clipped liquid waves + bubbles inside circle
                    val orbPath = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                left = center.x - orbRadius,
                                top = center.y - orbRadius,
                                right = center.x + orbRadius,
                                bottom = center.y + orbRadius
                            )
                        )
                    }
                    clipPath(orbPath) {
                        val diameter = orbRadius * 2f
                        val topY = center.y - orbRadius
                        val bottomY = center.y + orbRadius
                        val fillY = bottomY - (diameter * animatedProgress)
                        val waveAmp = if (isCompleted) 2.dp.toPx() else (6.5.dp.toPx() * (1f - (animatedProgress - 0.5f).let { it * it } * 0.9f))
                        val stepPx = 4f
                        val startX = center.x - orbRadius
                        val endX = center.x + orbRadius

                        // Back wave (slower, translucent depth layer)
                        val backPath = Path().apply {
                            moveTo(startX, bottomY + 10f)
                            var x = startX
                            while (x <= endX + stepPx) {
                                val nx = (x - startX) / diameter
                                val y = fillY + sin((nx * 2f * PI).toFloat() + backWavePhase) * (waveAmp * 0.85f) - 2.dp.toPx()
                                lineTo(x, y)
                                x += stepPx
                            }
                            lineTo(endX + 10f, bottomY + 10f)
                            close()
                        }
                        drawPath(path = backPath, color = backWaveColor.copy(alpha = 0.42f))

                        // Front wave (vivid vertical gradient)
                        val frontPath = Path().apply {
                            moveTo(startX, bottomY + 10f)
                            var x = startX
                            while (x <= endX + stepPx) {
                                val nx = (x - startX) / diameter
                                val y = fillY + sin((nx * 2.3f * PI).toFloat() + wavePhase) * waveAmp
                                lineTo(x, y)
                                x += stepPx
                            }
                            lineTo(endX + 10f, bottomY + 10f)
                            close()
                        }
                        drawPath(
                            path = frontPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(activeTopColor, activeMidColor, activeBotColor),
                                startY = (fillY - waveAmp).coerceAtLeast(topY),
                                endY = bottomY
                            )
                        )

                        // Rising bubbles inside liquid
                        if (animatedProgress > 0.08f) {
                            bubbles.forEach { b ->
                                val progressY = (bubbleTime * b.speed + b.phaseOffset) % 1f
                                val liquidHeight = (bottomY - fillY).coerceAtLeast(1f)
                                val by = bottomY - (progressY * liquidHeight * 0.92f)
                                val bx = startX + diameter * b.xFraction + sin(wavePhase + b.phaseOffset * 8f) * (diameter * b.drift)
                                val alpha = when {
                                    progressY < 0.12f -> progressY / 0.12f
                                    progressY > 0.85f -> (1f - progressY) / 0.15f
                                    else -> 1f
                                } * 0.45f
                                drawCircle(
                                    color = Color.White.copy(alpha = alpha),
                                    radius = diameter * b.radiusFraction,
                                    center = Offset(bx, by)
                                )
                            }
                        }

                        // Specular glass reflection highlight
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(center.x - orbRadius * 0.34f, center.y - orbRadius * 0.34f),
                                radius = orbRadius * 0.52f
                            ),
                            radius = orbRadius * 0.52f,
                            center = Offset(center.x - orbRadius * 0.34f, center.y - orbRadius * 0.34f)
                        )
                    }

                    // Crisp glass vessel rim
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = orbRadius,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                // Centered Percentage / Checkmark Celebration Readout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isCompleted) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = checkPopScale.value
                                    scaleY = checkPopScale.value
                                }
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Dokumen selesai dibuat",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "100%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = Color.White
                        )
                    } else {
                        val textColor = if (animatedProgress >= 0.44f) Color.White else onSurface
                        Text(
                            text = "$displayPercent%",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 36.sp
                            ),
                            color = textColor,
                            modifier = Modifier.testTag("ai_liquid_percent_text")
                        )
                        Text(
                            text = if (wordCount > 0) "$wordCount kata" else "Menyiapkan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = textColor.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Dynamic Headline & Subtitle
            Text(
                text = if (isCompleted) "Dokumen Selesai Dibuat!" else headline,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isCompleted) StatusSuccessFg else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isCompleted) "Membuka tampilan dokumen siap cetak A4..." else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // 3-Step Living Checklist
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val steps = listOf(
                        "Memahami konteks, jenjang & kurikulum",
                        "Menyusun isi dokumen lengkap secara aktif",
                        "Merapikan format kop, tabel & pengesahan"
                    )
                    steps.forEachIndexed { idx, label ->
                        val done = isCompleted || stageIndex > idx
                        val active = !isCompleted && stageIndex == idx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    done -> Icons.Rounded.CheckCircle
                                    active -> Icons.Rounded.AutoAwesome
                                    else -> Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = when {
                                    done -> StatusSuccessFg
                                    active -> VioletPrimary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active || done) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = when {
                                    done -> StatusSuccessFg
                                    active -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Optional collapsible live text peek
            if (!isCompleted && streamingPreviewText.isNotBlank()) {
                TextButton(
                    onClick = { showLivePreview = !showLivePreview },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_ai_live_preview_btn")
                ) {
                    Text(
                        text = if (showLivePreview) "Sembunyikan Pratinjau Teks" else "Intip Penulisan Langsung",
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (showLivePreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                }
                AnimatedVisibility(
                    visible = showLivePreview,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            FormattedDocumentContent(content = streamingPreviewText.takeLast(1400))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Estimates lively, realistic monotonic progress for a given AI generation state.
 */
@Composable
fun rememberEstimatedAiProgress(
    isLoading: Boolean,
    isStreaming: Boolean,
    streamedChars: Int,
    expectedChars: Int = 3400
): Triple<Float, Int, Int> {
    var elapsedSec by remember { mutableIntStateOf(0) }
    var maxReached by remember { mutableStateOf(0f) }

    LaunchedEffect(isLoading || isStreaming) {
        if (isLoading || isStreaming) {
            elapsedSec = 0
            maxReached = 0.05f
            while (true) {
                delay(1000L)
                elapsedSec += 1
            }
        } else {
            maxReached = 0f
            elapsedSec = 0
        }
    }

    val rawProgress = when {
        isStreaming -> {
            val ratio = (streamedChars.toFloat() / expectedChars.coerceAtLeast(1200).toFloat()).coerceIn(0f, 1f)
            // Ease smoothly from 30% -> 95% as real words stream in
            0.30f + (1f - (1f - ratio) * (1f - ratio)) * 0.65f
        }
        isLoading -> {
            // Smooth initial climb 6% -> 28% while contacting model & preparing prompt
            val crawl = (elapsedSec.toFloat() / 9f).coerceIn(0f, 1f)
            0.06f + crawl * 0.22f
        }
        else -> 0f
    }
    if (rawProgress > maxReached) {
        maxReached = rawProgress
    }
    val stageIdx = when {
        isStreaming && maxReached >= 0.78f -> 2
        isStreaming || maxReached >= 0.26f -> 1
        else -> 0
    }
    return Triple(maxReached.coerceIn(0.03f, 0.96f), stageIdx, elapsedSec)
}
