package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Retained for compatibility with previous references.
 */
object AuthDoorIntroSession {
    var hasPlayed: Boolean = false
}

/**
 * Clean, fast LOGO-only opening intro (~2.2s):
 * - Rotating golden-violet aura ring + sparkles
 * - Official D'SAKU GURU logo pops in with gentle glow
 * - Shimmering title & tagline pill
 * - Smooth zoom-fade straight into the Login screen
 */
@Composable
fun TeacherDoorIntroOverlay(
    isDarkTheme: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
        AuthDoorIntroSession.hasPlayed = true
        onFinished()
    }

    val t = progress.value
    val enterP = easeOutBack((t / 0.38f).coerceIn(0f, 1f))
    val textP = easeOutCubic(((t - 0.16f) / 0.28f).coerceIn(0f, 1f))
    val exitP = easeInCubic(((t - 0.78f) / 0.22f).coerceIn(0f, 1f))

    val overlayAlpha = (1f - ((t - 0.80f) / 0.20f).coerceIn(0f, 1f))
    val logoScale = lerp(0.55f, 1.0f, enterP) + exitP * 0.65f
    val ringRotation = t * 140f
    val pulseR = 0.88f + sin(t * 2f * PI.toFloat()) * 0.08f

    val bgTop = if (isDarkTheme) Color(0xFF140B2D) else Color(0xFFEDE6FF)
    val bgBottom = if (isDarkTheme) Color(0xFF2E1764) else Color(0xFFF9F6FF)

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .clickable(enabled = false) {}
            .testTag("auth_door_intro_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.45f)
            val baseR = (size.minDimension * 0.28f).coerceIn(96.dp.toPx(), 168.dp.toPx())

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VioletBright.copy(alpha = 0.36f),
                        GoldAccent.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = baseR * 1.9f * pulseR
                ),
                radius = baseR * 1.9f * pulseR,
                center = c
            )

            rotate(degrees = ringRotation, pivot = c) {
                for (i in 0 until 4) {
                    drawArc(
                        color = if (i % 2 == 0) GoldAccent.copy(alpha = 0.68f) else VioletBright.copy(alpha = 0.55f),
                        startAngle = i * 90f + 12f,
                        sweepAngle = 58f,
                        useCenter = false,
                        topLeft = Offset(c.x - baseR, c.y - baseR),
                        size = Size(baseR * 2f, baseR * 2f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            val innerR = baseR * 0.80f
            rotate(degrees = -ringRotation * 1.25f, pivot = c) {
                drawArc(
                    color = Color.White.copy(alpha = if (isDarkTheme) 0.32f else 0.72f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = GoldAccent.copy(alpha = 0.55f),
                    startAngle = 180f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawSparkleB(Offset(c.x - baseR * 0.92f, c.y - baseR * 0.72f), 9f + sin(t * 12f) * 3f, GoldAccent.copy(alpha = 0.85f))
            drawSparkleB(Offset(c.x + baseR * 0.96f, c.y - baseR * 0.55f), 8f + cos(t * 10f) * 2.5f, VioletBright.copy(alpha = 0.8f))
            drawSparkleB(Offset(c.x - baseR * 0.75f, c.y + baseR * 0.80f), 7f + sin(t * 14f + 1f) * 2.5f, VioletBright.copy(alpha = 0.7f))
            drawSparkleB(Offset(c.x + baseR * 0.84f, c.y + baseR * 0.72f), 10f + cos(t * 11f + 0.5f) * 3f, GoldAccent.copy(alpha = 0.8f))
        }

        Column(
            modifier = Modifier
                .padding(bottom = 52.dp)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .shadow(
                        elevation = 22.dp,
                        shape = RoundedCornerShape(34.dp),
                        ambientColor = VioletPrimary.copy(alpha = 0.45f),
                        spotColor = GoldAccent.copy(alpha = 0.45f)
                    )
                    .clip(RoundedCornerShape(34.dp))
                    .background(
                        Brush.linearGradient(listOf(VioletBright, VioletPrimary, VioletDeep))
                    )
                    .border(
                        width = 2.4.dp,
                        brush = Brush.linearGradient(listOf(GoldAccent, Color.White, GoldAccent)),
                        shape = RoundedCornerShape(34.dp)
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_dsaku_guru),
                    contentDescription = stringResource(id = R.string.app_display_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = textP
                    translationY = (1f - textP) * 18f
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.app_display_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                if (isDarkTheme) Color.White else VioletDeep,
                                GoldAccent,
                                if (isDarkTheme) Color(0xFFFFF4CC) else VioletPrimary
                            )
                        )
                    ),
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isDarkTheme) Color(0xCC2B175E) else Color(0xE6FFFFFF),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = stringResource(id = R.string.app_tagline),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isDarkTheme) Color(0xFFFDE68A) else VioletDeep,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(
            onClick = {
                AuthDoorIntroSession.hasPlayed = true
                onFinished()
            },
            shape = RoundedCornerShape(50),
            color = if (isDarkTheme) Color(0xE63E2978) else Color(0xF0FFFFFF),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = 36.dp)
                .heightIn(min = 48.dp)
                .testTag("auth_intro_skip_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lewati",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDarkTheme) Color.White else VioletDeep
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Lewati animasi logo",
                    tint = if (isDarkTheme) Color.White else VioletDeep,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Seamless, continuously looping alternating cycling stage inside the Login Brand Hero Card:
 * - Official D'SAKU GURU logo stays FIXED right in the center with a soft glowing aura.
 * - NO speech/text bubbles.
 * - Three laps across 31.5s (3 x 10.5s):
 *     Lap 1 (0..1): Male teacher on violet-gold diamond bike (stops & waves LEFT of logo).
 *     Lap 2 (1..2): Female teacher on rose-gold basket bike (stops & waves RIGHT of logo).
 *     Lap 3 (2..3): Three walking Indonesian students — SD (putih-merah), SMP (putih-biru),
 *                   and SMA (putih-abu-abu) — strolling cheerfully across the full hero stage.
 */
@Composable
fun TeacherHeroStageAnimation(
    modifier: Modifier = Modifier,
    stageTestTag: String = "auth_hero_teacher_stage",
    centerContent: (@Composable BoxScope.(centerSize: Dp) -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_teacher_cycle_trio")
    val rawT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 31500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_cycle_trio_t"
    )
    val lap = when {
        rawT < 1f -> 0
        rawT < 2f -> 1
        else -> 2
    }
    val isFemale = lap == 1
    val isStudents = lap == 2
    val t = (rawT - lap).coerceIn(0f, 1f)
    val density = LocalDensity.current

    // Soft floating pulse on the centered static logo
    val logoFloatY = sin(rawT * 4f * PI.toFloat()) * with(density) { 2.2.dp.toPx() }
    val logoGlowAlpha = 0.28f + 0.14f * sin(rawT * 4f * PI.toFloat())

    // Phase timings differ so travel speed stays smooth for both stop positions:
    // Male stops LEFT of logo (short entry, long exit); Female stops RIGHT of logo (long entry, short exit).
    val arriveEnd = if (isFemale) 0.42f else 0.28f
    val holdEnd = if (isFemale) 0.73f else 0.59f
    val poseInStart = if (isFemale) 0.36f else 0.22f
    val poseInEnd = if (isFemale) 0.48f else 0.34f
    val poseOutStart = if (isFemale) 0.68f else 0.54f
    val poseOutEnd = if (isFemale) 0.81f else 0.67f
    val armInStart = if (isFemale) 0.39f else 0.25f
    val armInEnd = if (isFemale) 0.50f else 0.36f
    val armOutStart = if (isFemale) 0.68f else 0.54f
    val armOutEnd = if (isFemale) 0.79f else 0.65f
    val footInStart = if (isFemale) 0.37f else 0.23f
    val footInEnd = if (isFemale) 0.47f else 0.33f
    val footOutStart = if (isFemale) 0.69f else 0.55f
    val footOutEnd = if (isFemale) 0.79f else 0.65f
    val waveStart = if (isFemale) 0.44f else 0.30f

    // Overlapping smooth easeInOutSine blend (0 = riding right, 1 = facing viewer & waving)
    val poseBlend = when {
        t < poseInStart -> 0f
        t < poseInEnd -> easeInOutSine((t - poseInStart) / (poseInEnd - poseInStart))
        t < poseOutStart -> 1f
        t < poseOutEnd -> 1f - easeInOutSine((t - poseOutStart) / (poseOutEnd - poseOutStart))
        else -> 0f
    }.coerceIn(0f, 1f)

    // Smooth lifting arm blend slightly trails chest turn for organic overlapping motion
    val armWaveBlend = when {
        t < armInStart -> 0f
        t < armInEnd -> easeInOutSine((t - armInStart) / (armInEnd - armInStart))
        t < armOutStart -> 1f
        t < armOutEnd -> 1f - easeInOutSine((t - armOutStart) / (armOutEnd - armOutStart))
        else -> 0f
    }.coerceIn(0f, 1f)

    // Smooth waving wrist oscillation
    val waveOsc = if (armWaveBlend > 0.01f) {
        val wp = ((t - waveStart) / 0.28f).coerceIn(0f, 1f)
        sin(wp * 5f * PI.toFloat()) * armWaveBlend
    } else 0f

    // Foot blend: left/back leg smoothly leaves back pedal to touch the ground during stop
    val footGroundBlend = when {
        t < footInStart -> 0f
        t < footInEnd -> easeInOutSine((t - footInStart) / (footInEnd - footInStart))
        t < footOutStart -> 1f
        t < footOutEnd -> 1f - easeInOutSine((t - footOutStart) / (footOutEnd - footOutStart))
        else -> 0f
    }.coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .testTag(stageTestTag),
        contentAlignment = Alignment.Center
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val logoSizeDp = (maxHeight * 0.62f).coerceIn(72.dp, 96.dp)
        val logoSizePx = with(density) { logoSizeDp.toPx() }
        val floorY = hPx * 0.90f
        val sceneScale = (hPx / with(density) { 162.dp.toPx() }).coerceIn(0.68f, 1.08f)

        val logoLeftX = (wPx - logoSizePx) / 2f
        val logoRightX = (wPx + logoSizePx) / 2f
        val bikeHalfW = with(density) { 46.dp.toPx() } * sceneScale
        val stopBikeX = if (isFemale) {
            (logoRightX + bikeHalfW + with(density) { 8.dp.toPx() })
                .coerceAtMost(wPx - bikeHalfW - with(density) { 6.dp.toPx() })
        } else {
            (logoLeftX - bikeHalfW - with(density) { 4.dp.toPx() })
                .coerceAtLeast(bikeHalfW + with(density) { 6.dp.toPx() })
        }
        val startBikeX = -bikeHalfW - with(density) { 22.dp.toPx() }
        val endBikeX = wPx + bikeHalfW + with(density) { 28.dp.toPx() }

        val bikeX = when {
            t < arriveEnd -> lerp(startBikeX, stopBikeX, easeOutQuad((t / arriveEnd).coerceIn(0f, 1f)))
            t < holdEnd -> stopBikeX
            else -> lerp(stopBikeX, endBikeX, easeInQuad(((t - holdEnd) / (1f - holdEnd)).coerceIn(0f, 1f)))
        }

        // True roll-distance rotation so tires & pedals never skid
        val traveledPx = when {
            t < arriveEnd -> bikeX - startBikeX
            t < holdEnd -> stopBikeX - startBikeX
            else -> (stopBikeX - startBikeX) + (bikeX - stopBikeX)
        }
        val wheelRadiusPx = with(density) { 16.5.dp.toPx() } * sceneScale
        val wheelAngleDeg = (traveledPx / (2f * PI.toFloat() * wheelRadiusPx.coerceAtLeast(1f))) * 360f
        val crankAngleRad = (traveledPx / (2f * PI.toFloat() * (wheelRadiusPx * 1.38f).coerceAtLeast(1f))) * 2f * PI.toFloat()

        // Gentle pedaling bob smoothly fades out into calm breathing while stopped
        val rideBob = abs(sin(crankAngleRad)) * with(density) { 2.0.dp.toPx() } * (1f - poseBlend) +
            sin(t * 14f) * with(density) { 0.9.dp.toPx() } * poseBlend
        val brakeTiltDeg = when {
            t in poseInStart..arriveEnd -> -sin(((t - poseInStart) / (arriveEnd - poseInStart)) * PI.toFloat()) * 2.6f
            else -> 0f
        }

        // Background layer behind logo: soft floor platform, subtle track line, halo & sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.24f), GoldAccent.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.50f, floorY + 2.dp.toPx()),
                    radius = w * 0.48f
                ),
                topLeft = Offset(w * 0.02f, floorY - 12.dp.toPx()),
                size = Size(w * 0.96f, 24.dp.toPx())
            )
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(w * 0.05f, floorY),
                end = Offset(w * 0.95f, floorY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldAccent.copy(alpha = logoGlowAlpha), Color.White.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.50f),
                    radius = logoSizePx * 0.95f
                ),
                radius = logoSizePx * 0.95f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
            drawSparkleB(Offset(w * 0.14f, h * 0.20f), 5.2f + sin(rawT * 14f) * 1.6f, GoldAccent.copy(alpha = 0.72f))
            drawSparkleB(Offset(w * 0.86f, h * 0.22f), 6.0f + cos(rawT * 12f) * 1.8f, Color.White.copy(alpha = 0.65f))
            drawSparkleB(Offset(w * 0.28f, h * 0.16f), 4.2f + sin(rawT * 10f + 1.1f) * 1.2f, Color(0xFFFDE68A).copy(alpha = 0.55f))
            drawSparkleB(Offset(w * 0.78f, h * 0.70f), 4.6f + cos(rawT * 11f + 0.6f) * 1.2f, GoldAccent.copy(alpha = 0.55f))
        }

        // Fixed center focal item: user Profile Photo on Beranda or official D'SAKU GURU logo on Login
        if (centerContent != null) {
            Box(
                modifier = Modifier
                    .size(logoSizeDp)
                    .graphicsLayer {
                        translationY = logoFloatY
                    },
                contentAlignment = Alignment.Center
            ) {
                centerContent(logoSizeDp)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(logoSizeDp)
                    .graphicsLayer {
                        translationY = logoFloatY
                    }
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = VioletDeep.copy(alpha = 0.45f),
                        spotColor = GoldAccent.copy(alpha = 0.42f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.12f))
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(GoldAccent.copy(alpha = 0.9f), Color.White.copy(alpha = 0.85f), GoldAccent.copy(alpha = 0.7f))),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_dsaku_guru),
                    contentDescription = stringResource(id = R.string.app_display_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Foreground rig: Male cyclist (Lap 1) -> Female cyclist (Lap 2) -> SD/SMP/SMA students (Lap 3)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isStudents) {
                drawStudentParade(
                    widthPx = wPx,
                    floorY = floorY,
                    t = t,
                    scaleFactor = sceneScale
                )
            } else {
                drawUnifiedCyclingTeacher(
                    centerX = bikeX,
                    floorY = floorY,
                    wheelAngleDeg = wheelAngleDeg,
                    crankAngleRad = crankAngleRad,
                    poseBlend = poseBlend,
                    armWaveBlend = armWaveBlend,
                    waveOsc = waveOsc,
                    footGroundBlend = footGroundBlend,
                    rideBob = rideBob,
                    brakeTiltDeg = brakeTiltDeg,
                    scaleFactor = sceneScale,
                    animT = t,
                    isFemale = isFemale
                )
            }
        }
    }
}

private fun DrawScope.drawUnifiedCyclingTeacher(
    centerX: Float,
    floorY: Float,
    wheelAngleDeg: Float,
    crankAngleRad: Float,
    poseBlend: Float,
    armWaveBlend: Float,
    waveOsc: Float,
    footGroundBlend: Float,
    rideBob: Float,
    brakeTiltDeg: Float,
    scaleFactor: Float,
    animT: Float,
    isFemale: Boolean
) {
    val wheelR = 16.5.dp.toPx()
    val rearWheelX = -27.dp.toPx()
    val frontWheelX = 27.dp.toPx()
    val axleY = -wheelR
    val crankPos = Offset(-2.dp.toPx(), -wheelR + 2.dp.toPx())
    val crankLen = 7.5.dp.toPx()

    val skinColor = if (isFemale) Color(0xFFFAD1B8) else Color(0xFFF4C2A1)
    val hairColor = Color(0xFF2A1D3D)
    val blazerHighlight = if (isFemale) Color(0xFFF472B6) else Color(0xFFC084FC)
    val blazerColor = if (isFemale) Color(0xFFEC4899) else Color(0xFF9F5BFF)
    val blazerDark = if (isFemale) Color(0xFF831843) else VioletDeep
    val sleeveLight = if (isFemale) Color(0xFFFBCFE8) else Color(0xFFD8B4FE)
    val trouserColor = if (isFemale) Color(0xFF4A1D5E) else Color(0xFF332060)
    val shoeColor = Color(0xFF1F143D)

    // Ground shadow spanning both wheels
    drawOval(
        color = Color(0xFF1B0942).copy(alpha = 0.36f),
        topLeft = Offset(centerX - 46.dp.toPx() * scaleFactor, floorY - 4.dp.toPx()),
        size = Size(92.dp.toPx() * scaleFactor, 9.dp.toPx())
    )

    // Motion wind lines softly fade out as bike brakes
    val windAlpha = ((1f - poseBlend * 1.6f).coerceIn(0f, 1f)) * 0.42f
    if (windAlpha > 0.02f) {
        val dashShift = (animT * 60f) % 10f
        drawLine(
            color = Color.White.copy(alpha = windAlpha),
            start = Offset(centerX - (50.dp.toPx() + dashShift.dp.toPx()) * scaleFactor, floorY - 44.dp.toPx() * scaleFactor),
            end = Offset(centerX - (62.dp.toPx() + dashShift.dp.toPx()) * scaleFactor, floorY - 44.dp.toPx() * scaleFactor),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldAccent.copy(alpha = windAlpha),
            start = Offset(centerX - (46.dp.toPx() + (dashShift * 0.7f).dp.toPx()) * scaleFactor, floorY - 62.dp.toPx() * scaleFactor),
            end = Offset(centerX - (56.dp.toPx() + (dashShift * 0.7f).dp.toPx()) * scaleFactor, floorY - 62.dp.toPx() * scaleFactor),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    translate(left = centerX, top = floorY) {
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
            rotate(degrees = brakeTiltDeg, pivot = Offset(frontWheelX, 0f)) {
                val seatPos = Offset(-13.dp.toPx(), -51.dp.toPx())
                val headTubeTop = Offset(19.dp.toPx(), -49.dp.toPx())
                val handleGrip = Offset(15.dp.toPx(), -59.dp.toPx())

                val hip = Offset(
                    lerp(seatPos.x + 2.dp.toPx(), seatPos.x + 5.dp.toPx(), poseBlend),
                    seatPos.y - 3.dp.toPx() - rideBob
                )

                val frontPedal = Offset(
                    crankPos.x + cos(crankAngleRad) * crankLen,
                    crankPos.y + sin(crankAngleRad) * crankLen
                )
                val backPedal = Offset(
                    crankPos.x + cos(crankAngleRad + PI.toFloat()) * crankLen,
                    crankPos.y + sin(crankAngleRad + PI.toFloat()) * crankLen
                )

                // 1. Back leg seamlessly morphs from back pedal -> steady foot on ground
                val backHip = Offset(hip.x - lerp(1.dp.toPx(), 6.dp.toPx(), poseBlend), hip.y)
                val groundFoot = Offset(hip.x - 14.dp.toPx(), -5.dp.toPx())
                val backFoot = Offset(
                    lerp(backPedal.x, groundFoot.x, footGroundBlend),
                    lerp(backPedal.y, groundFoot.y, footGroundBlend)
                )
                drawIkLeg(
                    hip = backHip,
                    foot = backFoot,
                    kneeDirBias = lerp(10.dp.toPx(), -2.dp.toPx(), footGroundBlend),
                    pantsColor = trouserColor.copy(alpha = 0.9f),
                    shoeColor = shoeColor
                )

                // 2. Bicycle (violet diamond for male, rose-gold step-through w/ basket for female)
                drawBicycle(
                    rearWheelX = rearWheelX,
                    frontWheelX = frontWheelX,
                    axleY = axleY,
                    wheelR = wheelR,
                    wheelAngleDeg = wheelAngleDeg,
                    crankPos = crankPos,
                    crankAngleRad = crankAngleRad,
                    crankLen = crankLen,
                    seatPos = seatPos,
                    headTubeTop = headTubeTop,
                    handleGrip = handleGrip,
                    isFemale = isFemale
                )

                // 3. Front leg stays locked continuously on front pedal
                val frontHip = Offset(hip.x + lerp(1.dp.toPx(), 5.dp.toPx(), poseBlend), hip.y)
                drawIkLeg(
                    hip = frontHip,
                    foot = frontPedal,
                    kneeDirBias = lerp(11.dp.toPx(), 7.dp.toPx(), poseBlend),
                    pantsColor = trouserColor,
                    shoeColor = shoeColor
                )

                // 4. Unified upper body
                val torsoTiltDeg = lerp(13f, 0f, poseBlend)
                rotate(degrees = torsoTiltDeg, pivot = hip) {
                    val halfShoulderW = lerp(11.5.dp.toPx(), 16.5.dp.toPx(), poseBlend)
                    val halfWaistW = lerp(10.5.dp.toPx(), if (isFemale) 15.5.dp.toPx() else 13.5.dp.toPx(), poseBlend)
                    val shoulderY = hip.y - lerp(30.dp.toPx(), 32.dp.toPx(), poseBlend)
                    val neckTopY = hip.y - lerp(39.dp.toPx(), 41.dp.toPx(), poseBlend)

                    // Back arm (always grips handlebar smoothly)
                    val backShoulder = Offset(
                        hip.x + lerp(5.dp.toPx(), halfShoulderW - 3.dp.toPx(), poseBlend),
                        shoulderY + 5.dp.toPx()
                    )
                    val gripRad = (-torsoTiltDeg * PI.toFloat()) / 180f
                    val dx = handleGrip.x - hip.x
                    val dy = handleGrip.y - hip.y
                    val localGrip = Offset(
                        hip.x + dx * cos(gripRad) - dy * sin(gripRad),
                        hip.y + dx * sin(gripRad) + dy * cos(gripRad)
                    )
                    val backElbow = Offset(
                        lerp((backShoulder.x + localGrip.x) / 2f + 2.dp.toPx(), (backShoulder.x + localGrip.x) / 2f + 4.dp.toPx(), poseBlend),
                        (backShoulder.y + localGrip.y) / 2f + 4.dp.toPx()
                    )
                    val backArmPath = Path().apply {
                        moveTo(backShoulder.x, backShoulder.y)
                        quadraticTo(backElbow.x, backElbow.y, localGrip.x, localGrip.y)
                    }
                    drawPath(
                        backArmPath,
                        color = lerpColor(blazerDark, blazerColor, poseBlend),
                        style = Stroke(width = 7.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(color = skinColor, radius = 4.2.dp.toPx(), center = localGrip)

                    // Trailing soft hijab shawl behind shoulders (female teacher only)
                    if (isFemale) {
                        val breeze = sin(animT * 20f) * 3.dp.toPx() * (1f - poseBlend)
                        val backDrape = Path().apply {
                            moveTo(hip.x - halfShoulderW - 2.dp.toPx(), shoulderY - 12.dp.toPx())
                            quadraticTo(
                                hip.x - halfShoulderW - 10.dp.toPx() - breeze,
                                shoulderY + 6.dp.toPx(),
                                hip.x - halfShoulderW - 6.dp.toPx() - breeze,
                                shoulderY + 17.dp.toPx()
                            )
                            lineTo(hip.x + 2.dp.toPx(), shoulderY + 6.dp.toPx())
                            close()
                        }
                        drawPath(backDrape, color = Color(0xFFE9D5FF))
                    }

                    // Single morphing 3D blazer / tunic torso
                    val torso = Path().apply {
                        moveTo(hip.x - halfShoulderW, shoulderY)
                        quadraticTo(hip.x, shoulderY - 6.dp.toPx(), hip.x + halfShoulderW, shoulderY)
                        lineTo(hip.x + halfWaistW, hip.y + (if (isFemale) 7.dp.toPx() else 4.dp.toPx()))
                        lineTo(hip.x - halfWaistW, hip.y + (if (isFemale) 7.dp.toPx() else 4.dp.toPx()))
                        close()
                    }
                    drawPath(
                        path = torso,
                        brush = Brush.horizontalGradient(
                            colors = listOf(blazerHighlight, blazerColor, blazerDark),
                            startX = hip.x - halfShoulderW,
                            endX = hip.x + halfShoulderW
                        )
                    )

                    val frontCenterX = hip.x + lerp(6.dp.toPx(), 0f, poseBlend)
                    if (!isFemale) {
                        // Male: Crisp white dress shirt V-neck + golden tie
                        val shirtHalfTop = lerp(3.2.dp.toPx(), 7.dp.toPx(), poseBlend)
                        val shirtHalfBot = lerp(2.0.dp.toPx(), 3.2.dp.toPx(), poseBlend)
                        val shirt = Path().apply {
                            moveTo(frontCenterX - shirtHalfTop, shoulderY - 1.dp.toPx())
                            lineTo(frontCenterX + shirtHalfTop, shoulderY - 1.dp.toPx())
                            lineTo(frontCenterX + shirtHalfBot, hip.y - 4.dp.toPx())
                            lineTo(frontCenterX - shirtHalfBot, hip.y - 4.dp.toPx())
                            close()
                        }
                        drawPath(shirt, color = Color.White)

                        val tieW = lerp(1.6.dp.toPx(), 2.8.dp.toPx(), poseBlend)
                        val tie = Path().apply {
                            moveTo(frontCenterX - tieW * 0.7f, shoulderY + 2.dp.toPx())
                            lineTo(frontCenterX + tieW * 0.7f, shoulderY + 2.dp.toPx())
                            lineTo(frontCenterX + tieW, hip.y - 11.dp.toPx())
                            lineTo(frontCenterX, hip.y - 6.dp.toPx())
                            lineTo(frontCenterX - tieW, hip.y - 11.dp.toPx())
                            close()
                        }
                        drawPath(tie, color = GoldAccent)
                    } else {
                        // Female: Cream-lavender hijab chest drape + pearl/gold brooch
                        val drapeW = lerp(9.dp.toPx(), 14.dp.toPx(), poseBlend)
                        val drape = Path().apply {
                            moveTo(frontCenterX - drapeW * 0.78f, shoulderY - 6.dp.toPx())
                            lineTo(frontCenterX + drapeW * 0.78f, shoulderY - 6.dp.toPx())
                            quadraticTo(frontCenterX + drapeW, shoulderY + 10.dp.toPx(), frontCenterX, shoulderY + 15.dp.toPx())
                            quadraticTo(frontCenterX - drapeW, shoulderY + 10.dp.toPx(), frontCenterX - drapeW * 0.78f, shoulderY - 6.dp.toPx())
                            close()
                        }
                        drawPath(
                            path = drape,
                            brush = Brush.verticalGradient(listOf(Color(0xFFFAF5FF), Color(0xFFF3E8FF), Color(0xFFE9D5FF)))
                        )
                        // Subtle gold tunic center trim
                        drawLine(
                            color = GoldAccent.copy(alpha = 0.75f),
                            start = Offset(frontCenterX, shoulderY + 14.dp.toPx()),
                            end = Offset(frontCenterX, hip.y + 5.dp.toPx()),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Elegant pearl/gold brooch under chin
                        drawCircle(color = GoldAccent, radius = 3.2.dp.toPx(), center = Offset(frontCenterX, shoulderY + 0.5.dp.toPx()))
                        drawCircle(color = Color.White, radius = 1.9.dp.toPx(), center = Offset(frontCenterX, shoulderY + 0.5.dp.toPx()))
                    }

                    // Small golden teacher lapel badge scales in smoothly when chest faces viewer
                    if (poseBlend > 0.08f) {
                        val pinScale = easeOutBack(((poseBlend - 0.08f) / 0.65f).coerceIn(0f, 1f)).coerceIn(0f, 1.1f)
                        drawCircle(
                            color = Color(0xFFFDE68A),
                            radius = 2.4.dp.toPx() * pinScale,
                            center = Offset(hip.x + 8.5.dp.toPx(), shoulderY + (if (isFemale) 15.dp.toPx() else 11.dp.toPx()))
                        )
                    }

                    // Neck & head
                    drawRoundRect(
                        color = skinColor,
                        topLeft = Offset(hip.x - 4.5.dp.toPx(), neckTopY),
                        size = Size(9.dp.toPx(), 11.dp.toPx()),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                    )
                    val headC = Offset(
                        hip.x + lerp(1.5.dp.toPx(), 0f, poseBlend),
                        shoulderY - lerp(19.dp.toPx(), 20.dp.toPx(), poseBlend)
                    )
                    val headR = lerp(13.5.dp.toPx(), 14.8.dp.toPx(), poseBlend)

                    if (isFemale) {
                        // Outer soft cream-violet hijab wrap framing head cleanly
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3E8FF), Color(0xFFD8B4FE)),
                                center = Offset(headC.x - 3.dp.toPx(), headC.y - 6.dp.toPx()),
                                radius = headR * 1.48f
                            ),
                            radius = headR * 1.24f,
                            center = Offset(headC.x - lerp(2.5.dp.toPx(), 0f, poseBlend), headC.y + 0.5.dp.toPx())
                        )
                        // Subtle inner rose headband accent peeking at top forehead
                        drawArc(
                            color = Color(0xFFDB2777).copy(alpha = 0.72f),
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(headC.x - headR * 0.96f, headC.y - headR * 0.98f),
                            size = Size(headR * 1.92f, headR * 1.92f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 3D spherical face
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFE4D2), skinColor, Color(0xFFD99A73)),
                            center = Offset(headC.x - 4.dp.toPx(), headC.y - 5.dp.toPx()),
                            radius = headR * 1.32f
                        ),
                        radius = if (isFemale) headR * 0.92f else headR,
                        center = headC
                    )

                    if (!isFemale) {
                        val hairPath = Path().apply {
                            addArc(
                                Rect(
                                    headC.x - headR * 1.07f,
                                    headC.y - headR * 1.09f,
                                    headC.x + headR * 1.07f,
                                    headC.y + headR * 0.72f
                                ),
                                startAngleDegrees = lerp(172f, 175f, poseBlend),
                                sweepAngleDegrees = lerp(192f, 190f, poseBlend)
                            )
                        }
                        drawPath(hairPath, color = hairColor)
                    } else {
                        // Top hijab hood curve over forehead
                        val hoodPath = Path().apply {
                            addArc(
                                Rect(
                                    headC.x - headR * 1.05f,
                                    headC.y - headR * 1.08f,
                                    headC.x + headR * 1.05f,
                                    headC.y + headR * 0.42f
                                ),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = 180f
                            )
                        }
                        drawPath(hoodPath, color = Color(0xFFF3E8FF))
                    }

                    // Seamless perspective face turn (glasses for male, bright eyes & cute lashes for female)
                    val eyeY = headC.y - 1.2.dp.toPx()
                    val rightEyeX = headC.x + lerp(6.4.dp.toPx(), 5.0.dp.toPx(), poseBlend)
                    val leftEyeX = headC.x + lerp(3.6.dp.toPx(), -5.0.dp.toPx(), poseBlend)
                    val leftLensWidth = lerp(0.18f, 1.0f, poseBlend)

                    // Rosy cheeks
                    drawOval(
                        color = Color(0xFFFB7185).copy(alpha = lerp(0.24f, if (isFemale) 0.36f else 0.28f, poseBlend)),
                        topLeft = Offset(rightEyeX - 2.dp.toPx(), headC.y + 2.dp.toPx()),
                        size = Size(5.5.dp.toPx(), 3.2.dp.toPx())
                    )
                    if (poseBlend > 0.12f) {
                        drawOval(
                            color = Color(0xFFFB7185).copy(alpha = (if (isFemale) 0.36f else 0.28f) * ((poseBlend - 0.12f) / 0.88f).coerceIn(0f, 1f)),
                            topLeft = Offset(leftEyeX - 3.2.dp.toPx(), headC.y + 2.dp.toPx()),
                            size = Size(5.5.dp.toPx(), 3.2.dp.toPx())
                        )
                    }

                    if (poseBlend > 0.08f) {
                        val farAlpha = ((poseBlend - 0.08f) / 0.55f).coerceIn(0f, 1f)
                        if (!isFemale) {
                            drawOval(
                                color = VioletDeep.copy(alpha = 0.85f * farAlpha),
                                topLeft = Offset(leftEyeX - 3.7.dp.toPx() * leftLensWidth, eyeY - 3.7.dp.toPx()),
                                size = Size(7.4.dp.toPx() * leftLensWidth, 7.4.dp.toPx()),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            drawLine(
                                color = VioletDeep.copy(alpha = 0.85f * farAlpha),
                                start = Offset(leftEyeX + 3.5.dp.toPx() * leftLensWidth, eyeY),
                                end = Offset(rightEyeX - 3.6.dp.toPx(), eyeY),
                                strokeWidth = 1.3.dp.toPx()
                            )
                        } else {
                            // Delicate upper eyelash on far eye
                            drawLine(
                                color = Color(0xFF2A1D3D).copy(alpha = farAlpha),
                                start = Offset(leftEyeX - 2.6.dp.toPx() * leftLensWidth, eyeY - 2.2.dp.toPx()),
                                end = Offset(leftEyeX + 1.8.dp.toPx() * leftLensWidth, eyeY - 1.5.dp.toPx()),
                                strokeWidth = 1.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(
                            color = Color(0xFF1F163B).copy(alpha = farAlpha),
                            radius = (if (isFemale) 1.9.dp.toPx() else 1.6.dp.toPx()) * leftLensWidth.coerceAtLeast(0.5f),
                            center = Offset(leftEyeX, eyeY)
                        )
                    }

                    if (!isFemale) {
                        drawCircle(
                            color = VioletDeep.copy(alpha = 0.85f),
                            radius = 3.7.dp.toPx(),
                            center = Offset(rightEyeX, eyeY),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    } else {
                        drawLine(
                            color = Color(0xFF2A1D3D),
                            start = Offset(rightEyeX - 1.8.dp.toPx(), eyeY - 1.6.dp.toPx()),
                            end = Offset(rightEyeX + 2.8.dp.toPx(), eyeY - 2.4.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = Color(0xFF1F163B),
                        radius = if (isFemale) 1.9.dp.toPx() else 1.65.dp.toPx(),
                        center = Offset(rightEyeX + lerp(0.8.dp.toPx(), 0f, poseBlend), eyeY)
                    )

                    // Single morphing smile
                    val smileL = headC.x + lerp(4.2.dp.toPx(), -5.0.dp.toPx(), poseBlend)
                    val smileR = headC.x + lerp(10.6.dp.toPx(), 5.0.dp.toPx(), poseBlend)
                    val smileMidX = (smileL + smileR) / 2f
                    val smileDip = headC.y + lerp(8.0.dp.toPx(), 10.4.dp.toPx(), poseBlend)
                    val smile = Path().apply {
                        moveTo(smileL, headC.y + 4.8.dp.toPx())
                        quadraticTo(smileMidX, smileDip, smileR, headC.y + 4.8.dp.toPx())
                    }
                    drawPath(
                        smile,
                        color = if (isFemale) Color(0xFFBE185D) else Color(0xFF8C4B35),
                        style = Stroke(width = lerp(1.6.dp.toPx(), 2.0.dp.toPx(), poseBlend), cap = StrokeCap.Round)
                    )

                    // 5. Front arm smoothly lifts off handlebar and waves open palm
                    val frontShoulder = Offset(
                        hip.x + lerp(5.dp.toPx(), -halfShoulderW + 3.dp.toPx(), poseBlend),
                        shoulderY + 5.dp.toPx()
                    )
                    val waveElbow = Offset(hip.x - 24.dp.toPx(), shoulderY + 12.dp.toPx())
                    val waveWristBase = Offset(hip.x - 27.dp.toPx(), shoulderY - 8.dp.toPx())

                    val waveAngleDeg = waveOsc * 22f
                    val waveRad = (waveAngleDeg * PI.toFloat()) / 180f
                    val vwDx = waveWristBase.x - waveElbow.x
                    val vwDy = waveWristBase.y - waveElbow.y
                    val waveWrist = Offset(
                        waveElbow.x + vwDx * cos(waveRad) - vwDy * sin(waveRad),
                        waveElbow.y + vwDx * sin(waveRad) + vwDy * cos(waveRad)
                    )

                    val gripElbow = Offset(
                        (frontShoulder.x + localGrip.x) / 2f + 1.dp.toPx(),
                        (frontShoulder.y + localGrip.y) / 2f + 5.dp.toPx()
                    )
                    val elbow = Offset(
                        lerp(gripElbow.x, waveElbow.x, armWaveBlend),
                        lerp(gripElbow.y, waveElbow.y, armWaveBlend)
                    )
                    val wrist = Offset(
                        lerp(localGrip.x, waveWrist.x, armWaveBlend),
                        lerp(localGrip.y, waveWrist.y, armWaveBlend)
                    )

                    val frontArm = Path().apply {
                        moveTo(frontShoulder.x, frontShoulder.y)
                        lineTo(elbow.x, elbow.y)
                        lineTo(wrist.x, wrist.y)
                    }
                    drawPath(
                        frontArm,
                        color = sleeveLight,
                        style = Stroke(width = 7.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    translate(left = wrist.x, top = wrist.y) {
                        rotate(degrees = waveAngleDeg * armWaveBlend, pivot = Offset.Zero) {
                            val palmW = lerp(8.4.dp.toPx(), 10.6.dp.toPx(), armWaveBlend)
                            val palmH = lerp(8.4.dp.toPx(), 9.8.dp.toPx(), armWaveBlend)
                            drawRoundRect(
                                color = skinColor,
                                topLeft = Offset(-palmW / 2f, -palmH / 2f),
                                size = Size(palmW, palmH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            if (armWaveBlend > 0.15f) {
                                val fLen = ((armWaveBlend - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                val fingerColor = Color(0xFFFFE4D2)
                                drawLine(fingerColor, Offset(-3.6.dp.toPx(), -4.dp.toPx()), Offset(-4.4.dp.toPx(), -4.dp.toPx() - 7.dp.toPx() * fLen), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(-1.2.dp.toPx(), -4.5.dp.toPx()), Offset(-1.4.dp.toPx(), -4.5.dp.toPx() - 8.4.dp.toPx() * fLen), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(1.3.dp.toPx(), -4.5.dp.toPx()), Offset(1.7.dp.toPx(), -4.5.dp.toPx() - 7.8.dp.toPx() * fLen), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(3.7.dp.toPx(), -3.6.dp.toPx()), Offset(4.8.dp.toPx(), -3.6.dp.toPx() - 6.0.dp.toPx() * fLen), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(4.6.dp.toPx(), 0.dp.toPx()), Offset(4.6.dp.toPx() + 4.4.dp.toPx() * fLen, -3.dp.toPx() * fLen), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            }
                            if (armWaveBlend > 0.6f) {
                                val sAlpha = ((armWaveBlend - 0.6f) / 0.4f).coerceIn(0f, 1f)
                                val waveArcR = 3.6f + abs(waveOsc) * 2.2f
                                drawSparkleB(Offset(-11.dp.toPx(), -11.dp.toPx()), waveArcR, GoldAccent.copy(alpha = sAlpha * 0.9f))
                                drawSparkleB(Offset(10.dp.toPx(), -14.dp.toPx()), waveArcR * 0.72f, Color.White.copy(alpha = sAlpha * 0.85f))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBicycle(
    rearWheelX: Float,
    frontWheelX: Float,
    axleY: Float,
    wheelR: Float,
    wheelAngleDeg: Float,
    crankPos: Offset,
    crankAngleRad: Float,
    crankLen: Float,
    seatPos: Offset,
    headTubeTop: Offset,
    handleGrip: Offset,
    isFemale: Boolean
) {
    val tireColor = Color(0xFF1A1033)
    val rimColor = GoldAccent
    val spokeColor = Color.White.copy(alpha = 0.58f)
    val frameLight = if (isFemale) Color(0xFFF9A8D4) else Color(0xFFC084FC)
    val frameMain = if (isFemale) Color(0xFFDB2777) else Color(0xFF7C3AED)
    val forkColor = if (isFemale) Color(0xFFFCE7F3) else Color(0xFFE9D5FF)
    val saddleColor = Color(0xFF78350F)

    fun drawWheel(cx: Float, cy: Float) {
        rotate(degrees = wheelAngleDeg, pivot = Offset(cx, cy)) {
            drawCircle(color = tireColor, radius = wheelR, center = Offset(cx, cy), style = Stroke(width = 4.dp.toPx()))
            drawCircle(color = rimColor, radius = wheelR - 2.3.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
            for (i in 0 until 8) {
                val a = (i * 45f) * (PI.toFloat() / 180f)
                drawLine(
                    color = spokeColor,
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a) * (wheelR - 3.dp.toPx()), cy + sin(a) * (wheelR - 3.dp.toPx())),
                    strokeWidth = 1.dp.toPx()
                )
            }
            drawCircle(color = GoldAccent, radius = 2.dp.toPx(), center = Offset(cx + (wheelR - 5.dp.toPx()), cy))
            drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = Offset(cx, cy))
        }
    }

    drawWheel(rearWheelX, axleY)
    drawWheel(frontWheelX, axleY)

    val seatCluster = Offset(-12.dp.toPx(), -43.dp.toPx())
    drawLine(frameMain, Offset(rearWheelX, axleY), crankPos, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameLight, Offset(rearWheelX, axleY), seatCluster, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameLight, crankPos, seatCluster, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    if (!isFemale) {
        drawLine(frameLight, seatCluster, headTubeTop, strokeWidth = 3.4.dp.toPx(), cap = StrokeCap.Round)
    } else {
        // Curved step-through classic ladies cruiser top tube
        val stepTube = Path().apply {
            moveTo(seatCluster.x, seatCluster.y + 4.dp.toPx())
            quadraticTo(0.dp.toPx(), -26.dp.toPx(), headTubeTop.x, headTubeTop.y + 6.dp.toPx())
        }
        drawPath(stepTube, color = frameLight, style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round))
    }
    drawLine(frameMain, crankPos, Offset(headTubeTop.x + 1.dp.toPx(), headTubeTop.y + 8.dp.toPx()), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(forkColor, headTubeTop, Offset(frontWheelX, axleY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color = Color(0xFFFDE68A), radius = 3.dp.toPx(), center = Offset(headTubeTop.x + 5.dp.toPx(), headTubeTop.y + 3.dp.toPx()))

    // Cute woven front wicker basket + tiny flower peek (female teacher only)
    if (isFemale) {
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(headTubeTop.x + 2.dp.toPx(), headTubeTop.y - 11.dp.toPx()),
            size = Size(12.dp.toPx(), 11.dp.toPx()),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(headTubeTop.x + 1.dp.toPx(), headTubeTop.y - 12.dp.toPx()),
            size = Size(14.dp.toPx(), 3.dp.toPx()),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )
        // Tiny woven horizontal accent & cute white/gold flower
        drawLine(Color(0xFF92400E), Offset(headTubeTop.x + 3.dp.toPx(), headTubeTop.y - 6.dp.toPx()), Offset(headTubeTop.x + 13.dp.toPx(), headTubeTop.y - 6.dp.toPx()), strokeWidth = 1.dp.toPx())
        drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(headTubeTop.x + 9.dp.toPx(), headTubeTop.y - 13.5.dp.toPx()))
        drawCircle(color = GoldAccent, radius = 1.4.dp.toPx(), center = Offset(headTubeTop.x + 9.dp.toPx(), headTubeTop.y - 13.5.dp.toPx()))
        drawCircle(color = Color(0xFFF472B6), radius = 2.4.dp.toPx(), center = Offset(headTubeTop.x + 5.dp.toPx(), headTubeTop.y - 12.5.dp.toPx()))
    }

    drawArc(
        color = GoldAccent.copy(alpha = 0.78f),
        startAngle = 195f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(rearWheelX - wheelR - 3.dp.toPx(), axleY - wheelR - 3.dp.toPx()),
        size = Size((wheelR + 3.dp.toPx()) * 2f, (wheelR + 3.dp.toPx()) * 2f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )

    drawLine(Color.White.copy(alpha = 0.85f), seatCluster, seatPos, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(
        color = saddleColor,
        topLeft = Offset(seatPos.x - 10.dp.toPx(), seatPos.y - 3.5.dp.toPx()),
        size = Size(19.dp.toPx(), 6.5.dp.toPx()),
        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFB45309),
        topLeft = Offset(seatPos.x - 8.dp.toPx(), seatPos.y - 3.dp.toPx()),
        size = Size(15.dp.toPx(), 2.5.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )

    val stemTop = Offset(headTubeTop.x + 1.dp.toPx(), headTubeTop.y - 10.dp.toPx())
    drawLine(Color.White.copy(alpha = 0.9f), headTubeTop, stemTop, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.9f), stemTop, handleGrip, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(
        color = saddleColor,
        topLeft = Offset(handleGrip.x - 4.dp.toPx(), handleGrip.y - 2.4.dp.toPx()),
        size = Size(8.dp.toPx(), 4.8.dp.toPx()),
        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
    )
    drawCircle(color = GoldAccent, radius = 2.4.dp.toPx(), center = Offset(stemTop.x - 1.dp.toPx(), stemTop.y - 2.5.dp.toPx()))

    drawCircle(color = GoldAccent, radius = 5.2.dp.toPx(), center = crankPos)
    drawCircle(color = tireColor, radius = 2.2.dp.toPx(), center = crankPos)

    val frontPedal = Offset(crankPos.x + cos(crankAngleRad) * crankLen, crankPos.y + sin(crankAngleRad) * crankLen)
    drawLine(Color.White.copy(alpha = 0.9f), crankPos, frontPedal, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(
        color = tireColor,
        topLeft = Offset(frontPedal.x - 4.5.dp.toPx(), frontPedal.y - 2.dp.toPx()),
        size = Size(9.dp.toPx(), 4.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}

private fun DrawScope.drawIkLeg(
    hip: Offset,
    foot: Offset,
    kneeDirBias: Float,
    pantsColor: Color,
    shoeColor: Color
) {
    val midX = (hip.x + foot.x) / 2f + kneeDirBias
    val midY = (hip.y + foot.y) / 2f - 4.dp.toPx()
    val legPath = Path().apply {
        moveTo(hip.x, hip.y)
        lineTo(midX, midY)
        lineTo(foot.x, foot.y - 2.dp.toPx())
    }
    drawPath(legPath, color = pantsColor, style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round))
    drawOval(
        color = shoeColor,
        topLeft = Offset(foot.x - 5.dp.toPx(), foot.y - 5.dp.toPx()),
        size = Size(14.dp.toPx(), 7.dp.toPx())
    )
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = lerp(a.red, b.red, f),
        green = lerp(a.green, b.green, f),
        blue = lerp(a.blue, b.blue, f),
        alpha = lerp(a.alpha, b.alpha, f)
    )
}

private fun DrawScope.drawStudentParade(
    widthPx: Float,
    floorY: Float,
    t: Float,
    scaleFactor: Float
) {
    val groupHalfW = 74.dp.toPx() * scaleFactor
    val startX = -groupHalfW - 26.dp.toPx()
    val stopX = widthPx / 2f
    val endX = widthPx + groupHalfW + 30.dp.toPx()

    val arriveEnd = 0.30f
    val holdEnd = 0.68f
    val groupCenterX = when {
        t < arriveEnd -> lerp(startX, stopX, easeOutQuad((t / arriveEnd).coerceIn(0f, 1f)))
        t < holdEnd -> stopX
        else -> lerp(stopX, endX, easeInQuad(((t - holdEnd) / (1f - holdEnd)).coerceIn(0f, 1f)))
    }

    // Distance-driven walk phase so feet never skid or march in place while stopped
    val traveledPx = when {
        t < arriveEnd -> groupCenterX - startX
        t < holdEnd -> stopX - startX
        else -> (stopX - startX) + (groupCenterX - stopX)
    }
    val stridePx = 28.dp.toPx() * scaleFactor
    val basePhase = (traveledPx / stridePx.coerceAtLeast(1f)) * 2f * PI.toFloat()

    // Smooth overlapping turn-to-viewer blend (0 = walking right, 1 = facing front)
    val poseBlend = when {
        t < 0.24f -> 0f
        t < 0.35f -> easeInOutSine((t - 0.24f) / 0.11f)
        t < 0.61f -> 1f
        t < 0.72f -> 1f - easeInOutSine((t - 0.61f) / 0.11f)
        else -> 0f
    }.coerceIn(0f, 1f)

    // Smooth overlapping arm raise & wave blend
    val armWaveBlend = when {
        t < 0.27f -> 0f
        t < 0.38f -> easeInOutSine((t - 0.27f) / 0.11f)
        t < 0.62f -> 1f
        t < 0.71f -> 1f - easeInOutSine((t - 0.62f) / 0.09f)
        else -> 0f
    }.coerceIn(0f, 1f)

    val wp = ((t - 0.32f) / 0.34f).coerceIn(0f, 1f)

    // SMA (kiri / paling tinggi): kemeja putih, celana abu-abu, dasi abu, tas ungu
    drawWalkingStudent(
        centerX = groupCenterX - 48.dp.toPx() * scaleFactor,
        floorY = floorY,
        phase = basePhase + 3.5f,
        poseBlend = poseBlend,
        armWaveBlend = armWaveBlend,
        waveOsc = if (armWaveBlend > 0.01f) sin(wp * 5.2f * PI.toFloat() + 0.6f) * armWaveBlend else 0f,
        waveT = t,
        studentScale = scaleFactor * 0.96f,
        pantsColor = Color(0xFF64748B),
        pantsDarkColor = Color(0xFF475569),
        tieColor = Color(0xFF475569),
        bagColor = Color(0xFF7C3AED),
        bagAccent = Color(0xFFC4B5FD),
        skinColor = Color(0xFFF3C6A5),
        hairColor = Color(0xFF1E1B2E),
        hasSdCap = false,
        shortPants = false,
        hasWhiteHijab = false
    )

    // SMP (tengah / sedang): siswi perempuan berhijab putih, kemeja putih, biru SMP, tas biru muda
    drawWalkingStudent(
        centerX = groupCenterX,
        floorY = floorY,
        phase = basePhase + 1.8f,
        poseBlend = poseBlend,
        armWaveBlend = armWaveBlend,
        waveOsc = if (armWaveBlend > 0.01f) sin(wp * 5.2f * PI.toFloat()) * armWaveBlend else 0f,
        waveT = t,
        studentScale = scaleFactor * 0.85f,
        pantsColor = Color(0xFF1D4ED8),
        pantsDarkColor = Color(0xFF1E3A8A),
        tieColor = Color(0xFF1E40AF),
        bagColor = Color(0xFF0EA5E9),
        bagAccent = Color(0xFFBAE6FD),
        skinColor = Color(0xFFF7CEB2),
        hairColor = Color(0xFF23182E),
        hasSdCap = false,
        shortPants = false,
        hasWhiteHijab = true
    )

    // SD (kanan / paling kecil): kemeja putih, celana merah SD, dasi merah, topi merah SD, tas kuning
    drawWalkingStudent(
        centerX = groupCenterX + 46.dp.toPx() * scaleFactor,
        floorY = floorY,
        phase = basePhase,
        poseBlend = poseBlend,
        armWaveBlend = armWaveBlend,
        waveOsc = if (armWaveBlend > 0.01f) sin(wp * 5.2f * PI.toFloat() + 1.2f) * armWaveBlend else 0f,
        waveT = t,
        studentScale = scaleFactor * 0.74f,
        pantsColor = Color(0xFFDC2626),
        pantsDarkColor = Color(0xFF991B1B),
        tieColor = Color(0xFFB91C1C),
        bagColor = Color(0xFFF59E0B),
        bagAccent = Color(0xFFFDE68A),
        skinColor = Color(0xFFFAD3B9),
        hairColor = Color(0xFF281A24),
        hasSdCap = true,
        shortPants = true,
        hasWhiteHijab = false
    )
}

private fun DrawScope.drawWalkingStudent(
    centerX: Float,
    floorY: Float,
    phase: Float,
    poseBlend: Float,
    armWaveBlend: Float,
    waveOsc: Float,
    waveT: Float,
    studentScale: Float,
    pantsColor: Color,
    pantsDarkColor: Color,
    tieColor: Color,
    bagColor: Color,
    bagAccent: Color,
    skinColor: Color,
    hairColor: Color,
    hasSdCap: Boolean,
    shortPants: Boolean,
    hasWhiteHijab: Boolean = false
) {
    val walkAmt = 1f - poseBlend
    val s = sin(phase)
    val c = cos(phase)
    val bob = abs(s) * 3.0.dp.toPx() * walkAmt + sin(waveT * 14f) * 0.8.dp.toPx() * poseBlend
    val swingLeg = s * 13.5.dp.toPx() * walkAmt
    val swingArm = -s * 12.dp.toPx() * walkAmt
    val backLift = (-c).coerceAtLeast(0f) * 5.dp.toPx() * walkAmt
    val frontLift = c.coerceAtLeast(0f) * 5.dp.toPx() * walkAmt

    // Soft oval ground shadow
    drawOval(
        color = Color(0xFF1B0942).copy(alpha = 0.34f),
        topLeft = Offset(centerX - 18.dp.toPx() * studentScale, floorY - 3.5.dp.toPx()),
        size = Size(36.dp.toPx() * studentScale, 7.5.dp.toPx())
    )

    translate(left = centerX, top = floorY) {
        scale(scaleX = studentScale, scaleY = studentScale, pivot = Offset.Zero) {
            val hipY = -44.dp.toPx() - bob
            val shoulderY = hipY - 29.dp.toPx()
            val headC = Offset(lerp(2.dp.toPx(), 0f, poseBlend), shoulderY - 17.5.dp.toPx())

            // Backpack behind back (gently settles centered when facing forward)
            val bagShiftX = lerp(-20.dp.toPx(), -14.dp.toPx(), poseBlend)
            val bagW = lerp(13.dp.toPx(), 28.dp.toPx(), poseBlend)
            rotate(degrees = s * 4f * walkAmt, pivot = Offset(-8.dp.toPx(), shoulderY + 6.dp.toPx())) {
                drawRoundRect(
                    color = bagColor,
                    topLeft = Offset(bagShiftX, shoulderY + 2.dp.toPx()),
                    size = Size(bagW, 24.dp.toPx()),
                    cornerRadius = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
                )
                if (poseBlend < 0.7f) {
                    drawRoundRect(
                        color = bagAccent.copy(alpha = (1f - poseBlend / 0.7f).coerceIn(0f, 1f)),
                        topLeft = Offset(bagShiftX + 1.dp.toPx(), shoulderY + 12.dp.toPx()),
                        size = Size(9.dp.toPx(), 9.dp.toPx()),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                }
            }

            // Helper for a walking/standing leg
            fun drawStudentLeg(hipX: Float, footX: Float, footLift: Float, mainColor: Color, kneeBias: Float) {
                val footY = -4.dp.toPx() - footLift
                val midX = (hipX + footX) / 2f + kneeBias * walkAmt
                val midY = (hipY + footY) / 2f - 2.dp.toPx() * walkAmt
                if (shortPants) {
                    drawLine(
                        color = mainColor,
                        start = Offset(hipX, hipY),
                        end = Offset(midX, midY),
                        strokeWidth = 9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = skinColor,
                        start = Offset(midX, midY),
                        end = Offset(midX + (footX - midX) * 0.45f, midY + (footY - midY) * 0.45f),
                        strokeWidth = 6.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(midX + (footX - midX) * 0.45f, midY + (footY - midY) * 0.45f),
                        end = Offset(footX, footY - 1.5.dp.toPx()),
                        strokeWidth = 6.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                } else {
                    val legPath = Path().apply {
                        moveTo(hipX, hipY)
                        lineTo(midX, midY)
                        lineTo(footX, footY - 3.dp.toPx())
                    }
                    drawPath(legPath, color = mainColor, style = Stroke(width = 8.6.dp.toPx(), cap = StrokeCap.Round))
                    drawLine(
                        color = Color.White,
                        start = Offset(footX, footY - 4.dp.toPx()),
                        end = Offset(footX, footY - 1.dp.toPx()),
                        strokeWidth = 6.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                val shoeX = lerp(footX - 4.5.dp.toPx(), footX - 6.dp.toPx(), poseBlend)
                drawOval(
                    color = Color(0xFF1F143D),
                    topLeft = Offset(shoeX, footY - 3.dp.toPx()),
                    size = Size(lerp(13.dp.toPx(), 12.dp.toPx(), poseBlend), 6.5.dp.toPx())
                )
            }

            // Back leg smoothly settles to left stance when facing front
            val backHipX = lerp(0f, -5.5.dp.toPx(), poseBlend)
            val backFootX = lerp(-swingLeg, -6.dp.toPx(), poseBlend)
            drawStudentLeg(hipX = backHipX, footX = backFootX, footLift = backLift, mainColor = if (poseBlend > 0.5f) pantsColor else pantsDarkColor, kneeBias = 4.dp.toPx())

            // Back arm (relaxes cleanly at right side when facing front)
            val backSh = Offset(lerp(2.dp.toPx(), 12.dp.toPx(), poseBlend), shoulderY + 5.dp.toPx())
            val backHand = Offset(
                lerp(-swingArm + 2.dp.toPx(), 15.dp.toPx(), poseBlend),
                lerp(hipY - 3.dp.toPx() + abs(s) * 2.dp.toPx(), hipY - 2.dp.toPx(), poseBlend)
            )
            drawLine(
                color = lerpColor(Color(0xFFE2E8F0), Color.White, poseBlend),
                start = backSh,
                end = Offset((backSh.x + backHand.x) / 2f + 1.5.dp.toPx(), (backSh.y + backHand.y) / 2f),
                strokeWidth = 6.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = skinColor,
                start = Offset((backSh.x + backHand.x) / 2f + 1.5.dp.toPx(), (backSh.y + backHand.y) / 2f),
                end = backHand,
                strokeWidth = 5.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = skinColor, radius = 3.6.dp.toPx(), center = backHand)

            // Front leg smoothly settles to right stance when facing front
            val frontHipX = lerp(0f, 5.5.dp.toPx(), poseBlend)
            val frontFootX = lerp(swingLeg, 6.dp.toPx(), poseBlend)
            drawStudentLeg(hipX = frontHipX, footX = frontFootX, footLift = frontLift, mainColor = pantsColor, kneeBias = 5.dp.toPx())

            // Torso smoothly straightens upright & widens slightly facing viewer
            val torsoTilt = lerp(6f, 0f, poseBlend)
            rotate(degrees = torsoTilt, pivot = Offset(0f, hipY)) {
                val halfShirtW = lerp(10.5.dp.toPx(), 13.5.dp.toPx(), poseBlend)
                val waistColor = if (shortPants) pantsColor else pantsDarkColor
                drawRoundRect(
                    color = waistColor,
                    topLeft = Offset(-halfShirtW, hipY - 4.dp.toPx()),
                    size = Size(halfShirtW * 2f, 7.dp.toPx()),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                )
                val shirtPath = Path().apply {
                    moveTo(-halfShirtW, shoulderY)
                    quadraticTo(0f, shoulderY - 4.dp.toPx(), halfShirtW, shoulderY)
                    lineTo(halfShirtW - 0.5.dp.toPx(), hipY - 1.dp.toPx())
                    lineTo(-halfShirtW + 0.5.dp.toPx(), hipY - 1.dp.toPx())
                    close()
                }
                drawPath(
                    path = shirtPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFF1F5F9), Color.White, Color(0xFFE2E8F0)),
                        startX = -halfShirtW,
                        endX = halfShirtW
                    )
                )

                val centerTieX = lerp(5.3.dp.toPx(), 0f, poseBlend)
                if (hasWhiteHijab) {
                    val backHijab = Path().apply {
                        moveTo(-8.dp.toPx(), shoulderY - 12.dp.toPx())
                        quadraticTo(
                            -17.dp.toPx() - s * 2.dp.toPx() * walkAmt,
                            shoulderY + 3.dp.toPx(),
                            -12.dp.toPx() - s * 2.dp.toPx() * walkAmt,
                            shoulderY + 13.dp.toPx()
                        )
                        lineTo(3.dp.toPx(), shoulderY + 4.dp.toPx())
                        close()
                    }
                    drawPath(backHijab, color = Color(0xFFE2E8F0))
                    val drapeHalfW = lerp(9.5.dp.toPx(), 13.5.dp.toPx(), poseBlend)
                    val frontDrape = Path().apply {
                        moveTo(centerTieX - drapeHalfW, shoulderY - 5.dp.toPx())
                        lineTo(centerTieX + drapeHalfW, shoulderY - 5.dp.toPx())
                        quadraticTo(centerTieX + drapeHalfW + 1.5.dp.toPx(), shoulderY + 10.dp.toPx(), centerTieX, shoulderY + 15.dp.toPx())
                        quadraticTo(centerTieX - drapeHalfW - 1.5.dp.toPx(), shoulderY + 10.dp.toPx(), centerTieX - drapeHalfW, shoulderY - 5.dp.toPx())
                        close()
                    }
                    drawPath(
                        path = frontDrape,
                        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF8FAFC), Color(0xFFE2E8F0)))
                    )
                    drawCircle(color = tieColor, radius = 2.3.dp.toPx(), center = Offset(centerTieX, shoulderY + 0.5.dp.toPx()))
                } else {
                    val tieW = lerp(1.9.dp.toPx(), 2.4.dp.toPx(), poseBlend)
                    val tie = Path().apply {
                        moveTo(centerTieX - tieW * 0.85f, shoulderY + 1.dp.toPx())
                        lineTo(centerTieX + tieW * 0.85f, shoulderY + 1.dp.toPx())
                        lineTo(centerTieX + tieW, hipY - 12.dp.toPx())
                        lineTo(centerTieX, hipY - 6.5.dp.toPx())
                        lineTo(centerTieX - tieW, hipY - 12.dp.toPx())
                        close()
                    }
                    drawPath(tie, color = tieColor)
                }

                // Backpack shoulder straps
                val leftStrapX = lerp(-6.dp.toPx(), -9.5.dp.toPx(), poseBlend)
                drawLine(
                    color = bagColor,
                    start = Offset(leftStrapX, shoulderY - 1.dp.toPx()),
                    end = Offset(leftStrapX + 1.5.dp.toPx(), shoulderY + 16.dp.toPx()),
                    strokeWidth = 3.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (poseBlend > 0.15f) {
                    val strapAlpha = ((poseBlend - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    drawLine(
                        color = bagColor.copy(alpha = strapAlpha),
                        start = Offset(9.5.dp.toPx(), shoulderY - 1.dp.toPx()),
                        end = Offset(8.dp.toPx(), shoulderY + 16.dp.toPx()),
                        strokeWidth = 3.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Neck & smiling head
                drawRoundRect(
                    color = skinColor,
                    topLeft = Offset(lerp(-3.5.dp.toPx(), -4.dp.toPx(), poseBlend), shoulderY - 7.dp.toPx()),
                    size = Size(8.dp.toPx(), 9.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                val headR = lerp(13.5.dp.toPx(), 14.2.dp.toPx(), poseBlend)
                if (hasWhiteHijab) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1)),
                            center = Offset(headC.x - 2.dp.toPx(), headC.y - 5.dp.toPx()),
                            radius = headR * 1.48f
                        ),
                        radius = headR * 1.24f,
                        center = Offset(headC.x - lerp(2.dp.toPx(), 0f, poseBlend), headC.y + 0.5.dp.toPx())
                    )
                    drawArc(
                        color = tieColor.copy(alpha = 0.85f),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(headC.x - headR * 0.94f, headC.y - headR * 0.96f),
                        size = Size(headR * 1.88f, headR * 1.88f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE7D8), skinColor, Color(0xFFD89A74)),
                        center = Offset(headC.x - 3.dp.toPx(), headC.y - 4.dp.toPx()),
                        radius = headR * 1.3f
                    ),
                    radius = if (hasWhiteHijab) headR * 0.92f else headR,
                    center = headC
                )
                if (hasWhiteHijab) {
                    val hoodPath = Path().apply {
                        addArc(
                            Rect(
                                headC.x - headR * 1.04f,
                                headC.y - headR * 1.08f,
                                headC.x + headR * 1.04f,
                                headC.y + headR * 0.36f
                            ),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 180f
                        )
                    }
                    drawPath(hoodPath, color = Color.White)
                } else {
                    val hairPath = Path().apply {
                        addArc(
                            Rect(
                                headC.x - headR * 1.05f,
                                headC.y - headR * 1.06f,
                                headC.x + headR * 1.05f,
                                headC.y + headR * 0.52f
                            ),
                            startAngleDegrees = 175f,
                            sweepAngleDegrees = 190f
                        )
                    }
                    drawPath(hairPath, color = hairColor)
                }

                // Classic Indonesian red-white SD cap (smoothly rotates front-facing)
                if (hasSdCap) {
                    val capDome = Path().apply {
                        addArc(
                            Rect(
                                headC.x - headR * 1.08f,
                                headC.y - headR * 1.18f,
                                headC.x + headR * 1.08f,
                                headC.y + headR * 0.2f
                            ),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 180f
                        )
                    }
                    drawPath(capDome, color = Color(0xFFDC2626))
                    drawRoundRect(
                        color = Color(0xFFB91C1C),
                        topLeft = Offset(lerp(headC.x - 2.dp.toPx(), headC.x - headR * 0.85f, poseBlend), headC.y - headR * 0.58f),
                        size = Size(lerp(headR * 1.52f, headR * 1.7f, poseBlend), 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.6.dp.toPx(),
                        center = Offset(lerp(headC.x + 5.5.dp.toPx(), headC.x, poseBlend), headC.y - headR * 0.78f)
                    )
                }

                // Face features smoothly turn side -> front facing viewer
                val eyeY = headC.y - 0.5.dp.toPx()
                val rightEyeX = headC.x + lerp(6.5.dp.toPx(), 4.6.dp.toPx(), poseBlend)
                val leftEyeX = headC.x + lerp(3.4.dp.toPx(), -4.6.dp.toPx(), poseBlend)
                drawOval(
                    color = Color(0xFFFB7185).copy(alpha = if (hasWhiteHijab) 0.42f else 0.34f),
                    topLeft = Offset(rightEyeX - 2.4.dp.toPx(), headC.y + 2.5.dp.toPx()),
                    size = Size(5.2.dp.toPx(), 3.dp.toPx())
                )
                if (poseBlend > 0.12f) {
                    val farAlpha = ((poseBlend - 0.12f) / 0.65f).coerceIn(0f, 1f)
                    drawOval(
                        color = Color(0xFFFB7185).copy(alpha = (if (hasWhiteHijab) 0.42f else 0.34f) * farAlpha),
                        topLeft = Offset(leftEyeX - 2.8.dp.toPx(), headC.y + 2.5.dp.toPx()),
                        size = Size(5.2.dp.toPx(), 3.dp.toPx())
                    )
                    if (hasWhiteHijab) {
                        drawLine(
                            color = Color(0xFF2A1D3D).copy(alpha = farAlpha * 0.8f),
                            start = Offset(leftEyeX - 2.3.dp.toPx(), eyeY - 2.1.dp.toPx()),
                            end = Offset(leftEyeX + 1.8.dp.toPx(), eyeY - 1.9.dp.toPx()),
                            strokeWidth = 1.1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = Color(0xFF1F163B).copy(alpha = farAlpha), radius = 1.8.dp.toPx(), center = Offset(leftEyeX, eyeY))
                    drawCircle(color = Color.White.copy(alpha = farAlpha), radius = 0.65.dp.toPx(), center = Offset(leftEyeX + 0.5.dp.toPx(), eyeY - 0.6.dp.toPx()))
                }
                if (hasWhiteHijab) {
                    drawLine(
                        color = Color(0xFF2A1D3D).copy(alpha = 0.8f),
                        start = Offset(rightEyeX - 1.8.dp.toPx(), eyeY - 1.9.dp.toPx()),
                        end = Offset(rightEyeX + 2.3.dp.toPx(), eyeY - 2.1.dp.toPx()),
                        strokeWidth = 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = Color(0xFF1F163B), radius = 1.8.dp.toPx(), center = Offset(rightEyeX, eyeY))
                drawCircle(color = Color.White, radius = 0.65.dp.toPx(), center = Offset(rightEyeX + 0.6.dp.toPx(), eyeY - 0.6.dp.toPx()))

                val smileL = headC.x + lerp(3.8.dp.toPx(), -4.6.dp.toPx(), poseBlend)
                val smileR = headC.x + lerp(11.2.dp.toPx(), 4.6.dp.toPx(), poseBlend)
                val smile = Path().apply {
                    moveTo(smileL, headC.y + 5.0.dp.toPx())
                    quadraticTo((smileL + smileR) / 2f, headC.y + lerp(9.0.dp.toPx(), 9.8.dp.toPx(), poseBlend), smileR, headC.y + 4.8.dp.toPx())
                }
                drawPath(
                    smile,
                    color = if (hasWhiteHijab) Color(0xFFBE185D) else Color(0xFF9A3412),
                    style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                )

                // Front arm smoothly lifts from walking swing up to cheerful open-palm wave!
                val frontSh = Offset(lerp(1.dp.toPx(), -11.5.dp.toPx(), poseBlend), shoulderY + 5.dp.toPx())
                val walkHand = Offset(swingArm + 2.dp.toPx(), hipY - 2.dp.toPx() + abs(s) * 2.dp.toPx())
                val walkEl = Offset((frontSh.x + walkHand.x) / 2f + 1.5.dp.toPx(), (frontSh.y + walkHand.y) / 2f + 1.dp.toPx())

                val waveEl = Offset(-21.dp.toPx(), shoulderY + 8.dp.toPx())
                val waveWrBase = Offset(-23.dp.toPx(), shoulderY - 12.dp.toPx())
                val waveAngleDeg = waveOsc * 22f
                val waveRad = (waveAngleDeg * PI.toFloat()) / 180f
                val vwDx = waveWrBase.x - waveEl.x
                val vwDy = waveWrBase.y - waveEl.y
                val waveWr = Offset(
                    waveEl.x + vwDx * cos(waveRad) - vwDy * sin(waveRad),
                    waveEl.y + vwDx * sin(waveRad) + vwDy * cos(waveRad)
                )

                val fEl = Offset(lerp(walkEl.x, waveEl.x, armWaveBlend), lerp(walkEl.y, waveEl.y, armWaveBlend))
                val frontHand = Offset(lerp(walkHand.x, waveWr.x, armWaveBlend), lerp(walkHand.y, waveWr.y, armWaveBlend))

                drawLine(
                    color = Color.White,
                    start = frontSh,
                    end = fEl,
                    strokeWidth = 7.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = skinColor,
                    start = fEl,
                    end = frontHand,
                    strokeWidth = 5.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                translate(left = frontHand.x, top = frontHand.y) {
                    rotate(degrees = waveAngleDeg * armWaveBlend, pivot = Offset.Zero) {
                        val palmR = lerp(3.8.dp.toPx(), 4.8.dp.toPx(), armWaveBlend)
                        drawCircle(color = skinColor, radius = palmR, center = Offset.Zero)
                        if (armWaveBlend > 0.18f) {
                            val fLen = ((armWaveBlend - 0.18f) / 0.82f).coerceIn(0f, 1f)
                            val fColor = Color(0xFFFFE7D8)
                            drawLine(fColor, Offset(-3.2.dp.toPx(), -3.dp.toPx()), Offset(-4.dp.toPx(), -3.dp.toPx() - 6.dp.toPx() * fLen), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(fColor, Offset(-1.0.dp.toPx(), -3.5.dp.toPx()), Offset(-1.2.dp.toPx(), -3.5.dp.toPx() - 7.2.dp.toPx() * fLen), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(fColor, Offset(1.2.dp.toPx(), -3.5.dp.toPx()), Offset(1.5.dp.toPx(), -3.5.dp.toPx() - 6.7.dp.toPx() * fLen), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(fColor, Offset(3.2.dp.toPx(), -2.8.dp.toPx()), Offset(4.2.dp.toPx(), -2.8.dp.toPx() - 5.2.dp.toPx() * fLen), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
                        }
                        if (armWaveBlend > 0.62f) {
                            val sAlpha = ((armWaveBlend - 0.62f) / 0.38f).coerceIn(0f, 1f)
                            drawSparkleB(Offset(-10.dp.toPx(), -11.dp.toPx()), 3.4f + abs(waveOsc) * 1.8f, GoldAccent.copy(alpha = sAlpha * 0.9f))
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSparkleB(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun easeOutCubic(x: Float): Float = 1f - (1f - x) * (1f - x) * (1f - x)
private fun easeInCubic(x: Float): Float = x * x * x
private fun easeOutQuad(x: Float): Float = 1f - (1f - x) * (1f - x)
private fun easeInQuad(x: Float): Float = x * x
private fun easeInOutSine(x: Float): Float = (-(cos(PI.toFloat() * x) - 1f) / 2f)
private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}
