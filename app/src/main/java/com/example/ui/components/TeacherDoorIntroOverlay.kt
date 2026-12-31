package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.text.font.FontWeight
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
 * AuthScreen uses rememberSaveable so the intro replays on fresh opens.
 */
object AuthDoorIntroSession {
    var hasPlayed: Boolean = false
}

/**
 * Expressive 6-second intro animation — Concept B: "Guru Berjalan Membawa D'SAKU GURU"
 * 1) 0.00..0.28 (0.0s–1.7s): Teacher walks in waving cheerfully ("Halo! 👋") carrying the D'SAKU GURU card
 * 2) 0.28..0.58 (1.7s–3.5s): Straining / heavy lift scene — knees bend, body trembles, sweat drops fly,
 *                            furrowed brows & effort cheeks ("Huuuh... Berat! 💦")
 * 3) 0.58..0.80 (3.5s–4.8s): Victory lift! Happy jump, radiant smile, golden sunbeams & confetti ("Yeay! Berhasil! 🎉")
 * 4) 0.80..1.00 (4.8s–6.0s): Smooth zoom/expand of the D'SAKU GURU card straight into the Login screen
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
            animationSpec = tween(durationMillis = 6000, easing = LinearEasing)
        )
        AuthDoorIntroSession.hasPlayed = true
        onFinished()
    }

    val t = progress.value
    val density = LocalDensity.current

    // Phase progress values
    val walkP = (t / 0.28f).coerceIn(0f, 1f)
    val smoothWalk = easeOutCubic(walkP)

    val isWalking = t < 0.28f
    val isStraining = t in 0.28f..0.58f
    val isSuccess = t >= 0.58f

    val strainP = ((t - 0.28f) / 0.30f).coerceIn(0f, 1f)
    val victoryP = ((t - 0.58f) / 0.22f).coerceIn(0f, 1f)
    val burstP = ((t - 0.58f) / 0.28f).coerceIn(0f, 1f)
    val expandP = easeInCubic(((t - 0.80f) / 0.20f).coerceIn(0f, 1f))

    val overlayAlpha = (1f - ((t - 0.90f) / 0.10f).coerceIn(0f, 1f))
    val teacherAlpha = (1f - ((t - 0.77f) / 0.11f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    val captionAlpha = when {
        t < 0.04f -> t / 0.04f
        t < 0.80f -> 1f
        else -> 1f - ((t - 0.80f) / 0.10f).coerceIn(0f, 1f)
    }.coerceIn(0f, 1f)

    // Dynamic expressive bubbles across the 3 acting beats
    val bubbleText = when {
        t < 0.27f -> "Halo! 👋"
        t < 0.57f -> "Huuuh... Berat! 💦"
        else -> "Yeay! Berhasil! 🎉"
    }
    val bubbleAlpha = when {
        t < 0.04f -> t / 0.04f
        t < 0.78f -> 1f
        else -> 1f - ((t - 0.78f) / 0.08f).coerceIn(0f, 1f)
    }.coerceIn(0f, 1f)

    val statusLabel = when {
        t < 0.28f -> "Selamat datang, Bapak/Ibu Guru!"
        t < 0.58f -> "Wah, fiturnya lengkap banget... berat juga ya!"
        t < 0.80f -> "Berhasil! Semua urusan guru dari saku Anda!"
        else -> "D'SAKU GURU siap digunakan!"
    }

    val skyTop = if (isDarkTheme) Color(0xFF140B2D) else Color(0xFFEDE6FF)
    val skyBottom = if (isDarkTheme) Color(0xFF2B175E) else Color(0xFFF9F6FF)
    val floorColor = if (isDarkTheme) Color(0xFF1A1038) else Color(0xFFE4D8FF)
    val stripeColor = if (isDarkTheme) Color(0xFF2D1B63) else Color(0xFFD5C4FF)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha)
            .background(Brush.verticalGradient(listOf(skyTop, skyBottom)))
            .clickable(enabled = false) {}
            .testTag("auth_door_intro_overlay")
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val floorY = hPx * 0.69f

        // Teacher walks left → center
        val startX = -wPx * 0.12f
        val endX = wPx * 0.49f
        val baseTeacherX = startX + (endX - startX) * smoothWalk

        // Strain trembling shake while lifting heavy card
        val strainIntensity = if (isStraining) sin(strainP * PI.toFloat()).coerceIn(0.35f, 1f) else 0f
        val trembleX = if (isStraining) sin(t * 170f) * with(density) { 4.2.dp.toPx() } * strainIntensity else 0f
        val teacherX = baseTeacherX + trembleX

        // Vertical body motion: walk bob → deep effort squat → joyful victory jump
        val squatDip = if (isStraining) {
            val bend = sin(strainP * PI.toFloat())
            // Dip down deeply as teacher braces, then inch slightly up
            with(density) { (18f * bend - 5f * strainP).dp.toPx() }
        } else 0f
        val walkBob = if (isWalking) abs(sin(walkP * 4.5f * PI.toFloat())) * with(density) { 8.dp.toPx() } else 0f
        val victoryJump = if (isSuccess) {
            val jumpWindow = ((t - 0.58f) / 0.16f).coerceIn(0f, 1f)
            sin(jumpWindow * PI.toFloat()) * with(density) { 26.dp.toPx() }
        } else 0f
        val bobY = walkBob + victoryJump - squatDip

        val legSwing = if (isWalking) sin(walkP * 4.5f * PI.toFloat()) * 24f else 0f
        val squatKneeFactor = if (isStraining) sin(strainP * PI.toFloat()) else 0f

        val waveAngle = when {
            isWalking -> -24f + sin(walkP * 7.5f * PI.toFloat()) * 24f
            isStraining -> lerp(-18f, 52f, (strainP * 2.2f).coerceIn(0f, 1f)) + sin(t * 160f) * 3f
            else -> lerp(52f, -38f, easeOutBack((victoryP * 1.4f).coerceIn(0f, 1f)))
        }

        // Card trajectory: carried beside teacher → heavy wobbly partial lift → triumphant high lift → zoom to Login
        val carriedX = baseTeacherX + with(density) { 42.dp.toPx() }
        val carriedY = floorY - with(density) { 94.dp.toPx() } - walkBob * 0.5f
        val strainTargetX = wPx * 0.50f + trembleX * 1.35f
        val strainLiftCurve = easeInOutCubic(strainP)
        val strainTargetY = lerp(
            floorY - with(density) { 78.dp.toPx() },
            hPx * 0.49f,
            strainLiftCurve
        ) + sin(t * 150f) * with(density) { 3.5.dp.toPx() } * strainIntensity

        val victoryTargetX = wPx * 0.50f
        val victoryTargetY = hPx * 0.34f - victoryJump * 0.45f
        val victoryEase = easeOutBack((victoryP * 1.35f).coerceIn(0f, 1f))

        val cardCenterX = when {
            isWalking -> carriedX
            isStraining -> lerp(carriedX, strainTargetX, (strainP * 2.4f).coerceIn(0f, 1f))
            else -> lerp(wPx * 0.50f, victoryTargetX, victoryEase.coerceIn(0f, 1f))
        }
        val cardCenterY = when {
            isWalking -> carriedY
            isStraining -> lerp(carriedY, strainTargetY, (strainP * 1.9f).coerceIn(0f, 1f))
            else -> lerp(hPx * 0.49f, victoryTargetY, victoryEase.coerceIn(0f, 1f))
        }
        val cardScale = when {
            isWalking -> 0.56f
            isStraining -> lerp(0.58f, 0.80f, strainLiftCurve)
            else -> lerp(0.80f, 1.04f, victoryEase.coerceIn(0f, 1.08f)) + expandP * 2.95f
        }
        val cardRotation = when {
            isWalking -> -8f
            isStraining -> sin(t * 130f) * 6.5f * strainIntensity
            else -> lerp(0f, 0f, victoryEase.coerceIn(0f, 1f))
        }

        val sweatPhase = if (isStraining) ((t - 0.30f) / 0.28f).coerceIn(0f, 1f) else 0f

        // Background, sparkles, sweat droplets, confetti, rays & character
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft glowing ambient orbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(VioletBright.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.20f, h * 0.22f),
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = Offset(w * 0.20f, h * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldAccent.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.80f, h * 0.28f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.80f, h * 0.28f)
            )

            // Floor & walkway stripe
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(floorColor, floorColor.copy(alpha = 0.85f), VioletDeep.copy(alpha = 0.14f)),
                    startY = floorY,
                    endY = h
                ),
                topLeft = Offset(0f, floorY),
                size = Size(w, h - floorY)
            )
            drawRect(
                color = stripeColor,
                topLeft = Offset(0f, floorY - 3.dp.toPx()),
                size = Size(w, 6.dp.toPx())
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        VioletPrimary.copy(alpha = 0.08f),
                        VioletPrimary.copy(alpha = 0.22f),
                        GoldAccent.copy(alpha = 0.18f),
                        VioletPrimary.copy(alpha = 0.08f)
                    )
                ),
                topLeft = Offset(0f, floorY + 12.dp.toPx()),
                size = Size(w, 54.dp.toPx())
            )

            // Floating ambient sparkles
            drawSparkleB(Offset(w * 0.16f, h * 0.26f), 10f + sin(t * 20f) * 3f, GoldAccent.copy(alpha = 0.7f))
            drawSparkleB(Offset(w * 0.82f, h * 0.20f), 8f + cos(t * 16f) * 2.5f, VioletBright.copy(alpha = 0.65f))
            drawSparkleB(Offset(w * 0.72f, h * 0.56f), 9f + sin(t * 14f + 1.2f) * 2.5f, GoldAccent.copy(alpha = 0.6f))
            drawSparkleB(Offset(w * 0.26f, h * 0.48f), 7f + cos(t * 12f) * 2f, VioletBright.copy(alpha = 0.5f))

            // Golden aura rays & victory confetti burst
            if (burstP > 0f) {
                val rayAlpha = sin(burstP * PI.toFloat()).coerceIn(0f, 1f) * 0.92f
                val maxR = w * (0.28f + burstP * 0.40f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF8DC).copy(alpha = rayAlpha * 0.8f),
                            GoldAccent.copy(alpha = rayAlpha * 0.4f),
                            Color.Transparent
                        ),
                        center = Offset(cardCenterX, cardCenterY),
                        radius = maxR
                    ),
                    radius = maxR,
                    center = Offset(cardCenterX, cardCenterY)
                )
                for (i in 0 until 12) {
                    val angle = i * 30f + t * 70f
                    rotate(degrees = angle, pivot = Offset(cardCenterX, cardCenterY)) {
                        drawLine(
                            color = GoldAccent.copy(alpha = rayAlpha * 0.78f),
                            start = Offset(cardCenterX, cardCenterY - maxR * 0.42f),
                            end = Offset(cardCenterX, cardCenterY - maxR * 0.80f),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                // Expanding golden ring pulse
                drawCircle(
                    color = GoldAccent.copy(alpha = (1f - burstP) * 0.85f),
                    radius = w * (0.14f + burstP * 0.40f),
                    center = Offset(cardCenterX, cardCenterY),
                    style = Stroke(width = 3.2.dp.toPx())
                )

                // Cheerful confetti particles popping outward around the teacher & badge
                val confettiColors = listOf(GoldAccent, VioletBright, Color(0xFF10B981), Color(0xFFF472B6), Color(0xFF38BDF8))
                for (i in 0 until 16) {
                    val angleRad = (i * 22.5 + 10.0) * (PI / 180.0)
                    val dist = w * (0.12f + burstP * 0.36f) * (0.72f + (i % 3) * 0.16f)
                    val px = cardCenterX + cos(angleRad).toFloat() * dist
                    val py = cardCenterY + sin(angleRad).toFloat() * dist * 0.88f + burstP * burstP * 48.dp.toPx()
                    val cAlpha = (1f - burstP * 0.85f).coerceIn(0f, 1f)
                    rotate(degrees = i * 34f + burstP * 240f, pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = confettiColors[i % confettiColors.size].copy(alpha = cAlpha),
                            topLeft = Offset(px - 4.5.dp.toPx(), py - 2.5.dp.toPx()),
                            size = Size(9.dp.toPx(), 5.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }

            // Teacher character with 3 facial/body moods: walking → straining → victory
            if (teacherAlpha > 0.01f) {
                drawTeacherExpressive(
                    x = teacherX,
                    floorY = floorY,
                    bobY = bobY,
                    legSwing = legSwing,
                    squatKneeFactor = squatKneeFactor,
                    waveAngle = waveAngle,
                    isStraining = isStraining,
                    isSuccess = isSuccess,
                    strainProgress = strainP,
                    victoryProgress = victoryP,
                    sweatPhase = sweatPhase,
                    alpha = teacherAlpha,
                    characterScale = (w / 400.dp.toPx()).coerceIn(0.84f, 1.18f)
                )
            }
        }

        // Dynamic expressive speech bubble above teacher
        if (bubbleAlpha > 0.01f) {
            val bubbleBg = when {
                isStraining && isDarkTheme -> Color(0xFF4A1D48)
                isStraining -> Color(0xFFFFF1F2)
                isSuccess && isDarkTheme -> Color(0xFF064E3B)
                isSuccess -> Color(0xFFECFDF5)
                isDarkTheme -> Color(0xFF2F1D63)
                else -> Color.White
            }
            val bubbleBorder = when {
                isStraining -> Color(0xFFF43F5E).copy(alpha = 0.55f)
                isSuccess -> Color(0xFF10B981).copy(alpha = 0.65f)
                isDarkTheme -> GoldAccent.copy(alpha = 0.55f)
                else -> VioletBright.copy(alpha = 0.35f)
            }
            val bubbleTextColor = when {
                isStraining && isDarkTheme -> Color(0xFFFECDD3)
                isStraining -> Color(0xFFBE123C)
                isSuccess && isDarkTheme -> Color(0xFFA7F3D0)
                isSuccess -> Color(0xFF047857)
                isDarkTheme -> Color(0xFFFDE68A)
                else -> VioletDeep
            }

            val bubbleShake = if (isStraining) sin(t * 150f) * with(density) { 2.5.dp.toPx() } else 0f
            val bubbleYOffset = when {
                isStraining -> floorY - with(density) { 188.dp.toPx() } + squatDip * 0.5f
                isSuccess -> floorY - with(density) { 222.dp.toPx() } - victoryJump * 0.4f
                else -> floorY - with(density) { 196.dp.toPx() } - walkBob * 0.5f
            }

            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
                color = bubbleBg,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = bubbleAlpha * teacherAlpha
                        translationX = (teacherX - with(density) { 64.dp.toPx() }).coerceAtLeast(with(density) { 16.dp.toPx() }) + bubbleShake
                        translationY = bubbleYOffset
                    }
                    .border(
                        width = 1.6.dp,
                        color = bubbleBorder,
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp)
                    )
            ) {
                Text(
                    text = bubbleText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = bubbleTextColor,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                )
            }
        }

        // Official glowing D'SAKU GURU badge card
        val badgeWidthDp = 168.dp
        val badgeHeightDp = 186.dp
        val badgeWidthPx = with(density) { badgeWidthDp.toPx() }
        val badgeHeightPx = with(density) { badgeHeightDp.toPx() }
        Box(
            modifier = Modifier
                .size(width = badgeWidthDp, height = badgeHeightDp)
                .graphicsLayer {
                    translationX = cardCenterX - badgeWidthPx / 2f
                    translationY = cardCenterY - badgeHeightPx / 2f
                    scaleX = cardScale
                    scaleY = cardScale
                    rotationZ = cardRotation
                    alpha = (1f - ((t - 0.90f) / 0.10f).coerceIn(0f, 1f))
                }
                .shadow(
                    elevation = if (isSuccess) 26.dp else 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = if (isSuccess) GoldAccent.copy(alpha = 0.6f) else VioletPrimary.copy(alpha = 0.45f),
                    spotColor = if (isSuccess) GoldAccent.copy(alpha = 0.6f) else VioletDeep.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(VioletBright, VioletPrimary, VioletDeep, Color(0xFF311068))
                    )
                )
                .border(
                    width = if (isSuccess) 2.6.dp else 2.dp,
                    brush = Brush.linearGradient(listOf(GoldAccent, Color.White.copy(alpha = 0.9f), GoldAccent)),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_dsaku_guru),
                        contentDescription = "D'SAKU GURU",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "D'SAKU GURU",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color(0xFFFFF4CC)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GoldAccent.copy(alpha = 0.25f))
                        .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isStraining) "Fitur Super Lengkap!" else "Solusi Guru Masa Kini",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Bottom status caption & Skip button (min 48.dp touch target)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = 36.dp, start = 20.dp, end = 20.dp)
                .alpha(captionAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isDarkTheme) Color(0xDD1F1340) else Color(0xE6FFFFFF),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isDarkTheme) Color(0xFFFDE68A) else VioletDeep,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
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
                        contentDescription = "Lewati animasi pembuka",
                        tint = if (isDarkTheme) Color.White else VioletDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTeacherExpressive(
    x: Float,
    floorY: Float,
    bobY: Float,
    legSwing: Float,
    squatKneeFactor: Float,
    waveAngle: Float,
    isStraining: Boolean,
    isSuccess: Boolean,
    strainProgress: Float,
    victoryProgress: Float,
    sweatPhase: Float,
    alpha: Float,
    characterScale: Float
) {
    val skinColor = Color(0xFFF4C2A1).copy(alpha = alpha)
    val hairColor = Color(0xFF2A1D3D).copy(alpha = alpha)
    val blazerColor = VioletPrimary.copy(alpha = alpha)
    val blazerDark = VioletDeep.copy(alpha = alpha)
    val trouserColor = Color(0xFF332060).copy(alpha = alpha)
    val shoeColor = Color(0xFF1F143D).copy(alpha = alpha)
    val shirtColor = Color.White.copy(alpha = alpha)
    val tieColor = GoldAccent.copy(alpha = alpha)

    // Ground shadow widens when squatting heavily, shrinks when jumping
    val shadowScale = (1f + squatKneeFactor * 0.25f - (if (isSuccess) 0.16f else 0f)).coerceIn(0.68f, 1.35f)
    drawOval(
        color = Color(0xFF2D165F).copy(alpha = 0.24f * alpha),
        topLeft = Offset(x - 32.dp.toPx() * characterScale * shadowScale, floorY - 4.dp.toPx()),
        size = Size(64.dp.toPx() * characterScale * shadowScale, 12.dp.toPx())
    )

    translate(left = x, top = floorY - bobY) {
        scale(scaleX = characterScale, scaleY = characterScale, pivot = Offset.Zero) {
            // Back leg (spreads outward slightly when squatting with heavy weight)
            val backLegAngle = if (isStraining) -16f * squatKneeFactor else -legSwing
            rotate(degrees = backLegAngle, pivot = Offset(-6.dp.toPx(), -52.dp.toPx())) {
                drawRoundRect(
                    color = trouserColor.copy(alpha = alpha * 0.9f),
                    topLeft = Offset(-12.dp.toPx(), -52.dp.toPx()),
                    size = Size(13.dp.toPx(), (45f - squatKneeFactor * 8f).dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawOval(
                    color = shoeColor,
                    topLeft = Offset(-13.dp.toPx(), (-11f - squatKneeFactor * 6f).dp.toPx()),
                    size = Size(22.dp.toPx(), 10.dp.toPx())
                )
            }

            // Front leg
            val frontLegAngle = if (isStraining) 16f * squatKneeFactor else legSwing
            rotate(degrees = frontLegAngle, pivot = Offset(6.dp.toPx(), -52.dp.toPx())) {
                drawRoundRect(
                    color = trouserColor,
                    topLeft = Offset(0.dp.toPx(), -52.dp.toPx()),
                    size = Size(13.dp.toPx(), (45f - squatKneeFactor * 8f).dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawOval(
                    color = shoeColor,
                    topLeft = Offset(-1.dp.toPx(), (-11f - squatKneeFactor * 6f).dp.toPx()),
                    size = Size(22.dp.toPx(), 10.dp.toPx())
                )
            }

            // Torso leans slightly backward when straining under the heavy card
            val torsoTilt = when {
                isStraining -> -6f * squatKneeFactor
                isSuccess -> 0f
                else -> 2f
            }
            rotate(degrees = torsoTilt, pivot = Offset(0f, -50.dp.toPx())) {
                // Back/left arm: waving → gripping under heavy card → raised high in victory!
                rotate(degrees = waveAngle, pivot = Offset(-14.dp.toPx(), -94.dp.toPx())) {
                    val wavePath = Path().apply {
                        moveTo(-14.dp.toPx(), -94.dp.toPx())
                        if (isStraining) {
                            quadraticTo(-26.dp.toPx(), -110.dp.toPx(), -14.dp.toPx(), -128.dp.toPx())
                        } else if (isSuccess) {
                            quadraticTo(-30.dp.toPx(), -120.dp.toPx(), -22.dp.toPx(), -146.dp.toPx())
                        } else {
                            quadraticTo(-34.dp.toPx(), -108.dp.toPx(), -38.dp.toPx(), -132.dp.toPx())
                        }
                    }
                    drawPath(
                        path = wavePath,
                        color = blazerDark,
                        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val handPos = when {
                        isStraining -> Offset(-13.dp.toPx(), -130.dp.toPx())
                        isSuccess -> Offset(-22.dp.toPx(), -149.dp.toPx())
                        else -> Offset(-39.dp.toPx(), -136.dp.toPx())
                    }
                    drawCircle(color = skinColor, radius = 6.5.dp.toPx(), center = handPos)
                }

                // Blazer torso
                val torso = Path().apply {
                    moveTo(-19.dp.toPx(), -98.dp.toPx())
                    quadraticTo(0f, -106.dp.toPx(), 19.dp.toPx(), -98.dp.toPx())
                    lineTo(22.dp.toPx(), -48.dp.toPx())
                    lineTo(-22.dp.toPx(), -48.dp.toPx())
                    close()
                }
                drawPath(path = torso, color = blazerColor)

                // White shirt & gold tie
                val shirt = Path().apply {
                    moveTo(-7.dp.toPx(), -101.dp.toPx())
                    lineTo(7.dp.toPx(), -101.dp.toPx())
                    lineTo(4.dp.toPx(), -58.dp.toPx())
                    lineTo(-4.dp.toPx(), -58.dp.toPx())
                    close()
                }
                drawPath(path = shirt, color = shirtColor)
                val tie = Path().apply {
                    moveTo(-2.2.dp.toPx(), -97.dp.toPx())
                    lineTo(2.2.dp.toPx(), -97.dp.toPx())
                    lineTo(3.8.dp.toPx(), -72.dp.toPx())
                    lineTo(0f, -66.dp.toPx())
                    lineTo(-3.8.dp.toPx(), -72.dp.toPx())
                    close()
                }
                drawPath(path = tie, color = tieColor)

                drawLine(
                    color = blazerDark,
                    start = Offset(-9.dp.toPx(), -100.dp.toPx()),
                    end = Offset(-14.dp.toPx(), -50.dp.toPx()),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = blazerDark,
                    start = Offset(9.dp.toPx(), -100.dp.toPx()),
                    end = Offset(14.dp.toPx(), -50.dp.toPx()),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Neck & Head
                drawRoundRect(
                    color = skinColor,
                    topLeft = Offset(-6.dp.toPx(), -112.dp.toPx()),
                    size = Size(12.dp.toPx(), 13.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                val headCenter = Offset(0f, -126.dp.toPx())
                drawCircle(color = skinColor, radius = 19.dp.toPx(), center = headCenter)

                // Rosy cheeks (bright red/coral when straining hard, warm pink when smiling happily!)
                val cheekColor = when {
                    isStraining -> Color(0xFFF43F5E).copy(alpha = 0.50f * alpha)
                    isSuccess -> Color(0xFFFB7185).copy(alpha = 0.34f * alpha)
                    else -> Color(0xFFFB7185).copy(alpha = 0.18f * alpha)
                }
                drawOval(
                    color = cheekColor,
                    topLeft = Offset(-2.dp.toPx(), headCenter.y + 3.dp.toPx()),
                    size = Size(7.dp.toPx(), 4.5.dp.toPx())
                )
                drawOval(
                    color = cheekColor,
                    topLeft = Offset(11.dp.toPx(), headCenter.y + 3.dp.toPx()),
                    size = Size(7.dp.toPx(), 4.5.dp.toPx())
                )

                // Hair cap
                val hairPath = Path().apply {
                    addArc(
                        Rect(
                            headCenter.x - 20.dp.toPx(),
                            headCenter.y - 21.dp.toPx(),
                            headCenter.x + 20.dp.toPx(),
                            headCenter.y + 15.dp.toPx()
                        ),
                        startAngleDegrees = 178f,
                        sweepAngleDegrees = 188f
                    )
                }
                drawPath(hairPath, color = hairColor)

                // Facial expressions:
                val inkColor = Color(0xFF1F163B).copy(alpha = alpha)
                if (isStraining) {
                    // Tightly squinted "> <" eyes showing heavy effort!
                    drawLine(inkColor, Offset(1.dp.toPx(), headCenter.y - 4.dp.toPx()), Offset(6.dp.toPx(), headCenter.y - 1.5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(inkColor, Offset(1.dp.toPx(), headCenter.y + 1.dp.toPx()), Offset(6.dp.toPx(), headCenter.y - 1.5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(inkColor, Offset(15.dp.toPx(), headCenter.y - 4.dp.toPx()), Offset(10.dp.toPx(), headCenter.y - 1.5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(inkColor, Offset(15.dp.toPx(), headCenter.y + 1.dp.toPx()), Offset(10.dp.toPx(), headCenter.y - 1.5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    // Furrowed brows
                    drawLine(inkColor, Offset(0f, headCenter.y - 9.dp.toPx()), Offset(6.5.dp.toPx(), headCenter.y - 6.dp.toPx()), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(inkColor, Offset(16.dp.toPx(), headCenter.y - 9.dp.toPx()), Offset(9.5.dp.toPx(), headCenter.y - 6.dp.toPx()), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
                    // Gritting effort mouth ("grrr!")
                    drawRoundRect(
                        color = Color.White.copy(alpha = alpha),
                        topLeft = Offset(3.dp.toPx(), headCenter.y + 5.dp.toPx()),
                        size = Size(10.dp.toPx(), 5.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF9F1239).copy(alpha = alpha),
                        topLeft = Offset(3.dp.toPx(), headCenter.y + 5.dp.toPx()),
                        size = Size(10.dp.toPx(), 5.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawLine(
                        color = Color(0xFF9F1239).copy(alpha = 0.7f * alpha),
                        start = Offset(3.dp.toPx(), headCenter.y + 7.8.dp.toPx()),
                        end = Offset(13.dp.toPx(), headCenter.y + 7.8.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )

                    // Flying blue sweat droplets off forehead!
                    val drop1 = (sweatPhase * 2.2f) % 1f
                    val drop2 = ((sweatPhase * 2.2f) + 0.45f) % 1f
                    drawSweatDrop(
                        center = Offset((-18f - drop1 * 18f).dp.toPx(), (headCenter.y - 10.dp.toPx() + drop1 * 20.dp.toPx())),
                        radius = 4.2.dp.toPx(),
                        alpha = (1f - drop1) * alpha
                    )
                    drawSweatDrop(
                        center = Offset((19f + drop2 * 16f).dp.toPx(), (headCenter.y - 12.dp.toPx() + drop2 * 18.dp.toPx())),
                        radius = 3.8.dp.toPx(),
                        alpha = (1f - drop2) * alpha
                    )
                } else if (isSuccess) {
                    // Joyful curved "^ ^" eyes + big triumphant open smile!
                    val leftEye = Path().apply {
                        moveTo(1.5.dp.toPx(), headCenter.y - 1.dp.toPx())
                        quadraticTo(4.5.dp.toPx(), headCenter.y - 6.dp.toPx(), 7.5.dp.toPx(), headCenter.y - 1.dp.toPx())
                    }
                    val rightEye = Path().apply {
                        moveTo(9.5.dp.toPx(), headCenter.y - 1.dp.toPx())
                        quadraticTo(12.5.dp.toPx(), headCenter.y - 6.dp.toPx(), 15.5.dp.toPx(), headCenter.y - 1.dp.toPx())
                    }
                    drawPath(leftEye, color = inkColor, style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(rightEye, color = inkColor, style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round))
                    // Big happy open grin
                    val grin = Path().apply {
                        moveTo(2.dp.toPx(), headCenter.y + 4.5.dp.toPx())
                        lineTo(14.5.dp.toPx(), headCenter.y + 4.5.dp.toPx())
                        quadraticTo(8.5.dp.toPx(), headCenter.y + 14.5.dp.toPx(), 2.dp.toPx(), headCenter.y + 4.5.dp.toPx())
                        close()
                    }
                    drawPath(grin, color = Color(0xFFBE123C).copy(alpha = alpha))
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(4.dp.toPx(), headCenter.y + 5.6.dp.toPx()),
                        end = Offset(12.5.dp.toPx(), headCenter.y + 5.6.dp.toPx()),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                } else {
                    // Friendly walking eyes + glasses + smile
                    drawCircle(color = inkColor, radius = 2.1.dp.toPx(), center = Offset(4.dp.toPx(), headCenter.y - 2.dp.toPx()))
                    drawCircle(color = inkColor, radius = 2.1.dp.toPx(), center = Offset(12.dp.toPx(), headCenter.y - 2.dp.toPx()))
                    drawCircle(
                        color = VioletDeep.copy(alpha = 0.65f * alpha),
                        radius = 5.dp.toPx(),
                        center = Offset(4.dp.toPx(), headCenter.y - 2.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawCircle(
                        color = VioletDeep.copy(alpha = 0.65f * alpha),
                        radius = 5.dp.toPx(),
                        center = Offset(12.dp.toPx(), headCenter.y - 2.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawLine(
                        color = VioletDeep.copy(alpha = 0.65f * alpha),
                        start = Offset(9.dp.toPx(), headCenter.y - 2.dp.toPx()),
                        end = Offset(7.dp.toPx(), headCenter.y - 2.dp.toPx()),
                        strokeWidth = 1.3.dp.toPx()
                    )
                    val smilePath = Path().apply {
                        moveTo(3.dp.toPx(), headCenter.y + 7.dp.toPx())
                        quadraticTo(8.5.dp.toPx(), headCenter.y + 12.dp.toPx(), 13.dp.toPx(), headCenter.y + 6.dp.toPx())
                    }
                    drawPath(
                        path = smilePath,
                        color = Color(0xFF8C4B35).copy(alpha = alpha),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Front/right arm lifting heavy card → celebrating overhead
                val liftArmAngle = when {
                    isStraining -> lerp(-6f, -38f, strainProgress) + sin(strainProgress * 22f) * 3f
                    isSuccess -> lerp(-38f, -88f, easeOutBack((victoryProgress * 1.4f).coerceIn(0f, 1f)))
                    else -> 0f
                }
                rotate(degrees = liftArmAngle, pivot = Offset(12.dp.toPx(), -94.dp.toPx())) {
                    val carryPath = Path().apply {
                        moveTo(12.dp.toPx(), -94.dp.toPx())
                        quadraticTo(28.dp.toPx(), -80.dp.toPx(), 36.dp.toPx(), -86.dp.toPx())
                    }
                    drawPath(
                        path = carryPath,
                        color = VioletBright.copy(alpha = alpha),
                        style = Stroke(width = 10.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = skinColor,
                        radius = 5.8.dp.toPx(),
                        center = Offset(38.dp.toPx(), -86.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSweatDrop(center: Offset, radius: Float, alpha: Float) {
    if (alpha <= 0.02f) return
    val path = Path().apply {
        moveTo(center.x, center.y - radius * 1.4f)
        quadraticTo(center.x + radius, center.y, center.x, center.y + radius)
        quadraticTo(center.x - radius, center.y, center.x, center.y - radius * 1.4f)
        close()
    }
    drawPath(path = path, color = Color(0xFF38BDF8).copy(alpha = alpha))
    drawCircle(
        color = Color.White.copy(alpha = 0.7f * alpha),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.22f, center.y + radius * 0.08f)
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
private fun easeInOutCubic(x: Float): Float = if (x < 0.5f) 4f * x * x * x else 1f - ((-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f)) / 2f
private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}
