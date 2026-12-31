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
 * Seamless, continuously looping 10.5-second cycling stage inside the Login Brand Hero Card:
 * - Official D'SAKU GURU logo stays FIXED right in the center with a soft glowing aura.
 * - NO speech/text bubbles.
 * - ONE SINGLE unified teacher rig (zero cross-fade ghosting / zero jarring pose cut):
 *   rides a golden-violet bicycle from left edge, smoothly slows and turns chest forward
 *   overlapping the brake while smoothly lifting the hand off the handlebar to wave warmly,
 *   then lowers the hand back onto the grip and smoothly pedals off the right edge forever.
 */
@Composable
fun TeacherHeroStageAnimation(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_teacher_cycle_wave")
    val t by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_cycle_wave_t"
    )
    val density = LocalDensity.current

    val logoSizeDp = 96.dp
    val logoSizePx = with(density) { logoSizeDp.toPx() }

    // Soft floating pulse on the centered static logo
    val logoFloatY = sin(t * 4f * PI.toFloat()) * with(density) { 2.5.dp.toPx() }
    val logoGlowAlpha = 0.28f + 0.14f * sin(t * 4f * PI.toFloat())

    // Overlapping smooth easeInOutSine blend (0 = riding right, 1 = facing viewer & waving):
    // Turn begins gently right as bike finishes braking (0.22..0.34),
    // and smoothly returns right as bike begins rolling forward (0.54..0.67).
    val poseBlend = when {
        t < 0.22f -> 0f
        t < 0.34f -> easeInOutSine((t - 0.22f) / 0.12f)
        t < 0.54f -> 1f
        t < 0.67f -> 1f - easeInOutSine((t - 0.54f) / 0.13f)
        else -> 0f
    }.coerceIn(0f, 1f)

    // Smooth lifting arm blend slightly trails chest turn for organic overlapping motion
    val armWaveBlend = when {
        t < 0.25f -> 0f
        t < 0.36f -> easeInOutSine((t - 0.25f) / 0.11f)
        t < 0.54f -> 1f
        t < 0.65f -> 1f - easeInOutSine((t - 0.54f) / 0.11f)
        else -> 0f
    }.coerceIn(0f, 1f)

    // Smooth waving wrist oscillation (3 gentle, warm waves)
    val waveOsc = if (armWaveBlend > 0.01f) {
        val wp = ((t - 0.30f) / 0.28f).coerceIn(0f, 1f)
        sin(wp * 5f * PI.toFloat()) * armWaveBlend
    } else 0f

    // Foot blend: left/back leg smoothly leaves back pedal to touch the ground during stop
    val footGroundBlend = when {
        t < 0.23f -> 0f
        t < 0.33f -> easeInOutSine((t - 0.23f) / 0.10f)
        t < 0.55f -> 1f
        t < 0.65f -> 1f - easeInOutSine((t - 0.55f) / 0.10f)
        else -> 0f
    }.coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .testTag("auth_hero_teacher_stage"),
        contentAlignment = Alignment.Center
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val floorY = hPx * 0.89f
        val sceneScale = (hPx / with(density) { 162.dp.toPx() }).coerceIn(0.76f, 1.08f)

        val logoLeftX = (wPx - logoSizePx) / 2f
        val bikeHalfW = with(density) { 46.dp.toPx() } * sceneScale
        val stopBikeX = (logoLeftX - bikeHalfW - with(density) { 4.dp.toPx() })
            .coerceAtLeast(bikeHalfW + with(density) { 6.dp.toPx() })
        val startBikeX = -bikeHalfW - with(density) { 18.dp.toPx() }
        val endBikeX = wPx + bikeHalfW + with(density) { 24.dp.toPx() }

        val bikeX = when {
            t < 0.28f -> lerp(startBikeX, stopBikeX, easeOutQuad((t / 0.28f).coerceIn(0f, 1f)))
            t < 0.59f -> stopBikeX
            else -> lerp(stopBikeX, endBikeX, easeInQuad(((t - 0.59f) / 0.41f).coerceIn(0f, 1f)))
        }

        // True roll-distance rotation so tires & pedals never skid
        val traveledPx = when {
            t < 0.28f -> bikeX - startBikeX
            t < 0.59f -> stopBikeX - startBikeX
            else -> (stopBikeX - startBikeX) + (bikeX - stopBikeX)
        }
        val wheelRadiusPx = with(density) { 16.5.dp.toPx() } * sceneScale
        val wheelAngleDeg = (traveledPx / (2f * PI.toFloat() * wheelRadiusPx.coerceAtLeast(1f))) * 360f
        val crankAngleRad = (traveledPx / (2f * PI.toFloat() * (wheelRadiusPx * 1.38f).coerceAtLeast(1f))) * 2f * PI.toFloat()

        // Gentle pedaling bob smoothly fades out into calm breathing while stopped
        val rideBob = abs(sin(crankAngleRad)) * with(density) { 2.0.dp.toPx() } * (1f - poseBlend) +
            sin(t * 14f) * with(density) { 0.9.dp.toPx() } * poseBlend
        val brakeTiltDeg = when {
            t in 0.22f..0.28f -> -sin(((t - 0.22f) / 0.06f) * PI.toFloat()) * 2.6f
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
            drawSparkleB(Offset(w * 0.14f, h * 0.20f), 5.2f + sin(t * 14f) * 1.6f, GoldAccent.copy(alpha = 0.72f))
            drawSparkleB(Offset(w * 0.86f, h * 0.22f), 6.0f + cos(t * 12f) * 1.8f, Color.White.copy(alpha = 0.65f))
            drawSparkleB(Offset(w * 0.28f, h * 0.16f), 4.2f + sin(t * 10f + 1.1f) * 1.2f, Color(0xFFFDE68A).copy(alpha = 0.55f))
            drawSparkleB(Offset(w * 0.78f, h * 0.70f), 4.6f + cos(t * 11f + 0.6f) * 1.2f, GoldAccent.copy(alpha = 0.55f))
        }

        // Fixed official D'SAKU GURU logo right in the center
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

        // Foreground SINGLE UNIFIED cycling teacher rig
        Canvas(modifier = Modifier.fillMaxSize()) {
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
                animT = t
            )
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
    animT: Float
) {
    val wheelR = 16.5.dp.toPx()
    val rearWheelX = -27.dp.toPx()
    val frontWheelX = 27.dp.toPx()
    val axleY = -wheelR
    val crankPos = Offset(-2.dp.toPx(), -wheelR + 2.dp.toPx())
    val crankLen = 7.5.dp.toPx()

    val skinColor = Color(0xFFF4C2A1)
    val hairColor = Color(0xFF2A1D3D)
    val blazerColor = Color(0xFF9F5BFF)
    val blazerDark = VioletDeep
    val trouserColor = Color(0xFF332060)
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

                // Hip anchor glides subtly onto center of saddle
                val hip = Offset(
                    lerp(seatPos.x + 2.dp.toPx(), seatPos.x + 5.dp.toPx(), poseBlend),
                    seatPos.y - 3.dp.toPx() - rideBob
                )

                // Exact pedal coordinates
                val frontPedal = Offset(
                    crankPos.x + cos(crankAngleRad) * crankLen,
                    crankPos.y + sin(crankAngleRad) * crankLen
                )
                val backPedal = Offset(
                    crankPos.x + cos(crankAngleRad + PI.toFloat()) * crankLen,
                    crankPos.y + sin(crankAngleRad + PI.toFloat()) * crankLen
                )

                // 1. Back leg seamlessly morphs from back pedal -> steady foot on ground (zero swap!)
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

                // 2. Bicycle wheels, frame, saddle, handlebar & bell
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
                    handleGrip = handleGrip
                )

                // 3. Front leg stays locked continuously on the front pedal!
                val frontHip = Offset(hip.x + lerp(1.dp.toPx(), 5.dp.toPx(), poseBlend), hip.y)
                drawIkLeg(
                    hip = frontHip,
                    foot = frontPedal,
                    kneeDirBias = lerp(11.dp.toPx(), 7.dp.toPx(), poseBlend),
                    pantsColor = trouserColor,
                    shoeColor = shoeColor
                )

                // 4. Unified upper body: smoothly rotates upright (13deg -> 0deg) & widens chest toward viewer
                val torsoTiltDeg = lerp(13f, 0f, poseBlend)
                rotate(degrees = torsoTiltDeg, pivot = hip) {
                    val halfShoulderW = lerp(11.5.dp.toPx(), 16.5.dp.toPx(), poseBlend)
                    val halfWaistW = lerp(10.5.dp.toPx(), 13.5.dp.toPx(), poseBlend)
                    val shoulderY = hip.y - lerp(30.dp.toPx(), 32.dp.toPx(), poseBlend)
                    val neckTopY = hip.y - lerp(39.dp.toPx(), 41.dp.toPx(), poseBlend)

                    // Back arm (always grips the handlebar smoothly — never detaches!)
                    val backShoulder = Offset(
                        hip.x + lerp(5.dp.toPx(), halfShoulderW - 3.dp.toPx(), poseBlend),
                        shoulderY + 5.dp.toPx()
                    )
                    // Transform handleGrip roughly into torso-local space so hand stays pinned visually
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
                        color = lerpColor(blazerDark, Color(0xFF7C3AED), poseBlend),
                        style = Stroke(width = 7.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(color = skinColor, radius = 4.2.dp.toPx(), center = localGrip)

                    // Single morphing 3D violet blazer torso
                    val torso = Path().apply {
                        moveTo(hip.x - halfShoulderW, shoulderY)
                        quadraticTo(hip.x, shoulderY - 6.dp.toPx(), hip.x + halfShoulderW, shoulderY)
                        lineTo(hip.x + halfWaistW, hip.y + 4.dp.toPx())
                        lineTo(hip.x - halfWaistW, hip.y + 4.dp.toPx())
                        close()
                    }
                    drawPath(
                        path = torso,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFC084FC), blazerColor, blazerDark),
                            startX = hip.x - halfShoulderW,
                            endX = hip.x + halfShoulderW
                        )
                    )

                    // Crisp white dress shirt V-neck slides smoothly from right edge -> dead center
                    val frontCenterX = hip.x + lerp(6.dp.toPx(), 0f, poseBlend)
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

                    // Golden tie glides smoothly with shirt center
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

                    // Golden teacher lapel badge smoothly scales in as chest faces viewer
                    if (poseBlend > 0.08f) {
                        val pinScale = easeOutBack(((poseBlend - 0.08f) / 0.65f).coerceIn(0f, 1f)).coerceIn(0f, 1.1f)
                        drawCircle(
                            color = Color(0xFFFDE68A),
                            radius = 2.4.dp.toPx() * pinScale,
                            center = Offset(hip.x + 8.5.dp.toPx(), shoulderY + 11.dp.toPx())
                        )
                    }

                    // Single morphing neck & 3D spherical head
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
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFDEC6), skinColor, Color(0xFFD99A73)),
                            center = Offset(headC.x - 4.dp.toPx(), headC.y - 5.dp.toPx()),
                            radius = headR * 1.35f
                        ),
                        radius = headR,
                        center = headC
                    )

                    // Single hair arc framing forehead smoothly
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

                    // Seamless perspective face turn (glasses, pupils, rosy cheeks & smile glide continuously!)
                    val eyeY = headC.y - 1.5.dp.toPx()
                    val rightEyeX = headC.x + lerp(6.8.dp.toPx(), 5.4.dp.toPx(), poseBlend)
                    val leftEyeX = headC.x + lerp(4.0.dp.toPx(), -5.4.dp.toPx(), poseBlend)
                    val leftLensWidth = lerp(0.18f, 1.0f, poseBlend)

                    // Rosy cheeks
                    drawOval(
                        color = Color(0xFFFB7185).copy(alpha = lerp(0.22f, 0.28f, poseBlend)),
                        topLeft = Offset(rightEyeX - 2.dp.toPx(), headC.y + 2.dp.toPx()),
                        size = Size(5.5.dp.toPx(), 3.2.dp.toPx())
                    )
                    if (poseBlend > 0.12f) {
                        drawOval(
                            color = Color(0xFFFB7185).copy(alpha = 0.28f * ((poseBlend - 0.12f) / 0.88f).coerceIn(0f, 1f)),
                            topLeft = Offset(leftEyeX - 3.2.dp.toPx(), headC.y + 2.dp.toPx()),
                            size = Size(5.5.dp.toPx(), 3.2.dp.toPx())
                        )
                    }

                    // Far/left lens rotates seamlessly out of side-profile perspective
                    if (poseBlend > 0.08f) {
                        val farAlpha = ((poseBlend - 0.08f) / 0.55f).coerceIn(0f, 1f)
                        drawOval(
                            color = VioletDeep.copy(alpha = 0.85f * farAlpha),
                            topLeft = Offset(leftEyeX - 3.7.dp.toPx() * leftLensWidth, eyeY - 3.7.dp.toPx()),
                            size = Size(7.4.dp.toPx() * leftLensWidth, 7.4.dp.toPx()),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF1F163B).copy(alpha = farAlpha),
                            radius = 1.6.dp.toPx() * leftLensWidth.coerceAtLeast(0.5f),
                            center = Offset(leftEyeX, eyeY)
                        )
                        // Glasses nose bridge
                        drawLine(
                            color = VioletDeep.copy(alpha = 0.85f * farAlpha),
                            start = Offset(leftEyeX + 3.5.dp.toPx() * leftLensWidth, eyeY),
                            end = Offset(rightEyeX - 3.6.dp.toPx(), eyeY),
                            strokeWidth = 1.3.dp.toPx()
                        )
                    }

                    // Near/right lens & bright eye always crisp
                    drawCircle(
                        color = VioletDeep.copy(alpha = 0.85f),
                        radius = 3.7.dp.toPx(),
                        center = Offset(rightEyeX, eyeY),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF1F163B),
                        radius = 1.65.dp.toPx(),
                        center = Offset(rightEyeX + lerp(0.8.dp.toPx(), 0f, poseBlend), eyeY)
                    )

                    // Single morphing smile widens warmly when greeting viewer
                    val smileL = headC.x + lerp(4.5.dp.toPx(), -5.2.dp.toPx(), poseBlend)
                    val smileR = headC.x + lerp(11.0.dp.toPx(), 5.2.dp.toPx(), poseBlend)
                    val smileMidX = (smileL + smileR) / 2f
                    val smileDip = headC.y + lerp(8.2.dp.toPx(), 10.6.dp.toPx(), poseBlend)
                    val smile = Path().apply {
                        moveTo(smileL, headC.y + 4.8.dp.toPx())
                        quadraticTo(smileMidX, smileDip, smileR, headC.y + 4.8.dp.toPx())
                    }
                    drawPath(
                        smile,
                        color = Color(0xFF8C4B35),
                        style = Stroke(width = lerp(1.6.dp.toPx(), 2.0.dp.toPx(), poseBlend), cap = StrokeCap.Round)
                    )

                    // 5. Front arm smoothly LIFTS OFF THE HANDLEBAR and WAVES an open friendly palm!
                    val frontShoulder = Offset(
                        hip.x + lerp(5.dp.toPx(), -halfShoulderW + 3.dp.toPx(), poseBlend),
                        shoulderY + 5.dp.toPx()
                    )
                    val waveElbow = Offset(hip.x - 24.dp.toPx(), shoulderY + 12.dp.toPx())
                    val waveWristBase = Offset(hip.x - 27.dp.toPx(), shoulderY - 8.dp.toPx())

                    // Wave sway on the raised forearm around the elbow pivot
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
                        color = Color(0xFFD8B4FE),
                        style = Stroke(width = 7.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Hand smoothly opens from handlebar fist into a warm waving open palm!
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
                            // Friendly fanned fingers unfold smoothly as the hand lifts to wave
                            if (armWaveBlend > 0.15f) {
                                val fLen = ((armWaveBlend - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                val fingerStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                val fingerColor = Color(0xFFFFDEC6)
                                // 4 gentle upright fingers
                                drawLine(fingerColor, Offset(-3.6.dp.toPx(), -4.dp.toPx()), Offset(-4.4.dp.toPx(), -4.dp.toPx() - 7.dp.toPx() * fLen), strokeWidth = fingerStroke.width, cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(-1.2.dp.toPx(), -4.5.dp.toPx()), Offset(-1.4.dp.toPx(), -4.5.dp.toPx() - 8.4.dp.toPx() * fLen), strokeWidth = fingerStroke.width, cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(1.3.dp.toPx(), -4.5.dp.toPx()), Offset(1.7.dp.toPx(), -4.5.dp.toPx() - 7.8.dp.toPx() * fLen), strokeWidth = fingerStroke.width, cap = StrokeCap.Round)
                                drawLine(fingerColor, Offset(3.7.dp.toPx(), -3.6.dp.toPx()), Offset(4.8.dp.toPx(), -3.6.dp.toPx() - 6.0.dp.toPx() * fLen), strokeWidth = fingerStroke.width, cap = StrokeCap.Round)
                                // Side thumb
                                drawLine(fingerColor, Offset(4.6.dp.toPx(), 0.dp.toPx()), Offset(4.6.dp.toPx() + 4.4.dp.toPx() * fLen, -3.dp.toPx() * fLen), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            }
                            // Subtle golden twinkle arcs beside waving palm (zero text!)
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
    handleGrip: Offset
) {
    val tireColor = Color(0xFF1A1033)
    val rimColor = GoldAccent
    val spokeColor = Color.White.copy(alpha = 0.58f)
    val frameLight = Color(0xFFC084FC)
    val frameMain = Color(0xFF7C3AED)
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
            drawCircle(
                color = GoldAccent,
                radius = 2.dp.toPx(),
                center = Offset(cx + (wheelR - 5.dp.toPx()), cy)
            )
            drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = Offset(cx, cy))
        }
    }

    drawWheel(rearWheelX, axleY)
    drawWheel(frontWheelX, axleY)

    val seatCluster = Offset(-12.dp.toPx(), -43.dp.toPx())
    drawLine(frameMain, Offset(rearWheelX, axleY), crankPos, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameLight, Offset(rearWheelX, axleY), seatCluster, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameLight, crankPos, seatCluster, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameLight, seatCluster, headTubeTop, strokeWidth = 3.4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameMain, crankPos, Offset(headTubeTop.x + 1.dp.toPx(), headTubeTop.y + 8.dp.toPx()), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFFE9D5FF), headTubeTop, Offset(frontWheelX, axleY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color = Color(0xFFFDE68A), radius = 3.dp.toPx(), center = Offset(headTubeTop.x + 5.dp.toPx(), headTubeTop.y + 3.dp.toPx()))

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
