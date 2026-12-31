package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tracks whether the opening teacher-walking-to-door animation has played
 * during the current cold app process so rotations/re-renders don't replay it.
 */
object AuthDoorIntroSession {
    var hasPlayed: Boolean = false
}

/**
 * Full-screen vector animation (Concept A):
 * 1) Teacher walks toward the Ruang Guru door while enthusiastically waving ("Halo!")
 * 2) Stops and knocks twice with expanding golden ripple rings
 * 3) Door swings open revealing warm golden portal light
 * 4) Smooth camera zoom-in straight into the Login form
 */
@Composable
fun TeacherDoorIntroOverlay(
    isDarkTheme: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Timeline progress 0f..1f over 3400ms
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3400, easing = LinearEasing)
        )
        AuthDoorIntroSession.hasPlayed = true
        onFinished()
    }

    val t = progress.value

    // Phase windows
    // 0.00..0.40: Walk + wave
    // 0.40..0.60: Knock twice
    // 0.60..0.82: Door swings open + golden light pours out
    // 0.80..1.00: Camera zooms into bright doorway and fades into Login
    val walkP = (t / 0.40f).coerceIn(0f, 1f)
    val smoothWalk = easeOutCubic(walkP)
    val waveFade = when {
        t < 0.05f -> t / 0.05f
        t < 0.36f -> 1f
        t < 0.44f -> 1f - (t - 0.36f) / 0.08f
        else -> 0f
    }.coerceIn(0f, 1f)

    val knockP = ((t - 0.40f) / 0.20f).coerceIn(0f, 1f)
    val openP = easeInOutCubic(((t - 0.58f) / 0.24f).coerceIn(0f, 1f))
    val zoomP = easeInCubic(((t - 0.78f) / 0.22f).coerceIn(0f, 1f))

    val overlayAlpha = (1f - ((t - 0.88f) / 0.12f).coerceIn(0f, 1f))
    val cameraScale = 1f + zoomP * 1.95f
    val captionAlpha = when {
        t < 0.06f -> t / 0.06f
        t < 0.78f -> 1f
        else -> 1f - ((t - 0.78f) / 0.14f).coerceIn(0f, 1f)
    }.coerceIn(0f, 1f)

    val statusLabel = when {
        t < 0.40f -> "Selamat datang, Bapak/Ibu Guru!"
        t < 0.60f -> "Membuka Ruang Guru D'SAKU..."
        else -> "Masuk ke Aplikasi..."
    }

    val skyTop = if (isDarkTheme) Color(0xFF140B2D) else Color(0xFFEDE6FF)
    val skyBottom = if (isDarkTheme) Color(0xFF281654) else Color(0xFFF9F6FF)
    val wallColor = if (isDarkTheme) Color(0xFF1F1340) else Color(0xFFF2ECFF)
    val floorColor = if (isDarkTheme) Color(0xFF170E30) else Color(0xFFE3D7FF)
    val trimColor = if (isDarkTheme) Color(0xFF3E2978) else Color(0xFFD2C1FA)

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha)
            .background(Brush.verticalGradient(listOf(skyTop, skyBottom)))
            .clickable(enabled = false) {}
            .testTag("auth_door_intro_overlay")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cameraScale
                    scaleY = cameraScale
                    // Focus zoom directly into the open doorway center
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.64f, 0.50f)
                }
        ) {
            val w = size.width
            val h = size.height
            val floorY = h * 0.69f

            // Ambient glowing orbs behind scene
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(VioletBright.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.24f),
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = Offset(w * 0.22f, h * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldAccent.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.30f),
                    radius = w * 0.45f
                ),
                radius = w * 0.45f,
                center = Offset(w * 0.78f, h * 0.30f)
            )

            // Back wall & baseboard
            drawRect(color = wallColor, topLeft = Offset(0f, h * 0.14f), size = Size(w, floorY - h * 0.14f))
            drawRect(
                color = trimColor,
                topLeft = Offset(0f, floorY - h * 0.018f),
                size = Size(w, h * 0.018f)
            )
            // Floor plane
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(floorColor, floorColor.copy(alpha = 0.85f), VioletDeep.copy(alpha = 0.16f)),
                    startY = floorY,
                    endY = h
                ),
                topLeft = Offset(0f, floorY),
                size = Size(w, h - floorY)
            )
            // Floor perspective runner strip
            val carpetPath = Path().apply {
                moveTo(w * 0.44f, floorY)
                lineTo(w * 0.84f, floorY)
                lineTo(w * 0.98f, h)
                lineTo(w * 0.20f, h)
                close()
            }
            drawPath(
                path = carpetPath,
                brush = Brush.verticalGradient(
                    colors = listOf(VioletPrimary.copy(alpha = 0.26f), VioletDeep.copy(alpha = 0.08f)),
                    startY = floorY,
                    endY = h
                )
            )

            // Decorative floating school stars/sparkles
            drawSparkle(Offset(w * 0.16f, h * 0.28f), 10f + sin(t * 14f) * 3f, GoldAccent.copy(alpha = 0.65f))
            drawSparkle(Offset(w * 0.36f, h * 0.22f), 7f + cos(t * 11f) * 2f, VioletBright.copy(alpha = 0.55f))
            drawSparkle(Offset(w * 0.86f, h * 0.24f), 9f + sin(t * 10f + 1f) * 2.5f, GoldAccent.copy(alpha = 0.6f))

            // Door dimensions (placed slightly right of center so teacher walks from left)
            val doorW = (w * 0.34f).coerceIn(116.dp.toPx(), 196.dp.toPx())
            val doorH = doorW * 1.88f
            val doorLeft = w * 0.64f - doorW / 2f
            val doorTop = floorY - doorH

            // Small decorative potted plant to the right of the door
            drawPottedPlant(x = doorLeft + doorW + 24.dp.toPx(), floorY = floorY, scaleFactor = (w / 400.dp.toPx()).coerceIn(0.75f, 1.15f))

            // Door plaque sign ("D'SAKU") above frame
            val plaqueW = doorW * 0.82f
            val plaqueH = 26.dp.toPx()
            val plaqueLeft = doorLeft + (doorW - plaqueW) / 2f
            val plaqueTop = doorTop - plaqueH - 18.dp.toPx()
            drawRoundRect(
                color = VioletDeep,
                topLeft = Offset(plaqueLeft, plaqueTop),
                size = Size(plaqueW, plaqueH),
                cornerRadius = CornerRadius(plaqueH / 2f, plaqueH / 2f)
            )
            drawRoundRect(
                color = GoldAccent,
                topLeft = Offset(plaqueLeft, plaqueTop),
                size = Size(plaqueW, plaqueH),
                cornerRadius = CornerRadius(plaqueH / 2f, plaqueH / 2f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Gold accent bars inside plaque to feel like an official nameplate
            drawCircle(color = GoldAccent, radius = 3.dp.toPx(), center = Offset(plaqueLeft + 14.dp.toPx(), plaqueTop + plaqueH / 2f))
            drawCircle(color = GoldAccent, radius = 3.dp.toPx(), center = Offset(plaqueLeft + plaqueW - 14.dp.toPx(), plaqueTop + plaqueH / 2f))
            drawLine(
                color = Color(0xFFFFF2B2),
                start = Offset(plaqueLeft + 26.dp.toPx(), plaqueTop + plaqueH / 2f),
                end = Offset(plaqueLeft + plaqueW - 26.dp.toPx(), plaqueTop + plaqueH / 2f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Outer door arch / frame
            val framePad = 11.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF3E1C8A), VioletDeep)),
                topLeft = Offset(doorLeft - framePad, doorTop - framePad),
                size = Size(doorW + framePad * 2f, doorH + framePad),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
            )
            drawRoundRect(
                color = GoldAccent.copy(alpha = 0.7f),
                topLeft = Offset(doorLeft - framePad, doorTop - framePad),
                size = Size(doorW + framePad * 2f, doorH + framePad),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Glowing interior behind the door
            val interiorBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFF8DC),
                    Color(0xFFFFE590),
                    Color(0xFFB57CFF)
                ),
                startY = doorTop,
                endY = floorY
            )
            drawRoundRect(
                brush = interiorBrush,
                topLeft = Offset(doorLeft, doorTop),
                size = Size(doorW, doorH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            // Golden rays streaming through doorway as door opens
            if (openP > 0.02f) {
                val beamAlpha = (openP * 0.65f).coerceIn(0f, 0.7f)
                val lightCone = Path().apply {
                    moveTo(doorLeft + doorW * (1f - openP * 0.9f), doorTop + doorH * 0.06f)
                    lineTo(doorLeft + doorW, doorTop + doorH * 0.06f)
                    lineTo(doorLeft + doorW + w * 0.16f * openP, floorY + h * 0.25f * openP)
                    lineTo(doorLeft - w * 0.42f * openP, floorY + h * 0.22f * openP)
                    close()
                }
                drawPath(
                    path = lightCone,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFF3B0).copy(alpha = beamAlpha),
                            GoldAccent.copy(alpha = beamAlpha * 0.4f),
                            Color.Transparent
                        ),
                        startY = doorTop,
                        endY = h
                    )
                )
                // Central emblem star inside the warm doorway
                drawSparkle(
                    center = Offset(doorLeft + doorW * 0.52f, doorTop + doorH * 0.44f),
                    sizePx = (16.dp.toPx() + openP * 14.dp.toPx()),
                    color = Color.White.copy(alpha = (openP * 0.95f).coerceIn(0f, 1f))
                )
            }

            // 3D swinging door leaf (hinged on left edge)
            val swingScaleX = (1f - openP * 0.88f).coerceAtLeast(0.08f)
            val perspectiveSkewY = openP * 18.dp.toPx()
            val leafRight = doorLeft + doorW * swingScaleX

            val doorLeaf = Path().apply {
                moveTo(doorLeft, doorTop)
                lineTo(leafRight, doorTop + perspectiveSkewY)
                lineTo(leafRight, doorTop + doorH - perspectiveSkewY * 0.5f)
                lineTo(doorLeft, doorTop + doorH)
                close()
            }
            drawPath(
                path = doorLeaf,
                brush = Brush.linearGradient(
                    colors = listOf(VioletBright, VioletPrimary, VioletDeep),
                    start = Offset(doorLeft, doorTop),
                    end = Offset(leafRight, doorTop + doorH)
                )
            )
            // Decorative recessed panels on the door leaf
            if (swingScaleX > 0.22f) {
                val pMarginX = doorW * 0.14f * swingScaleX
                val pTop1 = doorTop + doorH * 0.10f + perspectiveSkewY * 0.25f
                val pH1 = doorH * 0.34f
                val pTop2 = doorTop + doorH * 0.52f + perspectiveSkewY * 0.18f
                val pH2 = doorH * 0.36f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(doorLeft + pMarginX, pTop1),
                    size = Size((leafRight - doorLeft - pMarginX * 2f).coerceAtLeast(4f), pH1),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(doorLeft + pMarginX, pTop2),
                    size = Size((leafRight - doorLeft - pMarginX * 2f).coerceAtLeast(4f), pH2),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Gold door handle (pulled down slightly while opening)
                val handleX = leafRight - (16.dp.toPx() * swingScaleX).coerceAtLeast(6.dp.toPx())
                val handleY = doorTop + doorH * 0.50f + perspectiveSkewY * 0.45f
                drawCircle(color = GoldAccent, radius = 6.5.dp.toPx() * swingScaleX.coerceAtLeast(0.5f), center = Offset(handleX, handleY))
                drawCircle(color = Color(0xFFFFF5CC), radius = 2.5.dp.toPx(), center = Offset(handleX - 1.dp.toPx(), handleY - 1.dp.toPx()))
            }

            // Knock ripple rings (two crisp knocks at knockP 0.22 and 0.62)
            val knock1 = ((knockP - 0.15f) / 0.35f).coerceIn(0f, 1f)
            val knock2 = ((knockP - 0.55f) / 0.35f).coerceIn(0f, 1f)
            val knockPoint = Offset(doorLeft + doorW * 0.55f, doorTop + doorH * 0.47f)
            listOf(knock1, knock2).forEach { kp ->
                if (kp > 0f && kp < 1f) {
                    drawCircle(
                        color = GoldAccent.copy(alpha = (1f - kp) * 0.9f),
                        radius = 8.dp.toPx() + kp * 42.dp.toPx(),
                        center = knockPoint,
                        style = Stroke(width = (3.5.dp.toPx() * (1f - kp * 0.6f)))
                    )
                }
            }

            // Teacher character walking from left -> waving -> knocking -> stepping into door light
            val startX = w * 0.12f
            val stopX = doorLeft - 22.dp.toPx()
            val stepInX = doorLeft + doorW * 0.26f
            val teacherX = when {
                t < 0.40f -> startX + (stopX - startX) * smoothWalk
                t < 0.62f -> stopX
                else -> stopX + (stepInX - stopX) * easeInCubic(((t - 0.62f) / 0.26f).coerceIn(0f, 1f))
            }
            val teacherFade = (1f - ((t - 0.78f) / 0.14f).coerceIn(0f, 1f))
            val walkCycle = if (t < 0.40f) sin(walkP * PI.toFloat() * 5.5f) else if (t > 0.62f) sin((t - 0.62f) * PI.toFloat() * 10f) * 0.6f else 0f
            val waveAngleDeg = if (waveFade > 0f) -26f + sin(t * 28f) * 26f else 0f
            val knockExtension = if (knockP in 0.1f..0.85f) sin((knockP - 0.1f) / 0.75f * PI.toFloat() * 2f).coerceAtLeast(0f) else 0f
            val teacherScale = (doorH / 235.dp.toPx()).coerceIn(0.75f, 1.15f) * (1f - openP * 0.12f)

            if (teacherFade > 0.02f) {
                drawTeacherCharacter(
                    footCenterX = teacherX,
                    floorY = floorY,
                    scaleFactor = teacherScale,
                    walkCycle = walkCycle,
                    waveFade = waveFade,
                    waveAngleDeg = waveAngleDeg,
                    knockExtension = knockExtension,
                    alpha = teacherFade
                )
            }

            // Friendly floating greeting speech pill near the teacher while waving
            if (waveFade > 0.05f) {
                val bubbleCx = teacherX - 4.dp.toPx()
                val bubbleCy = floorY - (168.dp.toPx() * teacherScale)
                drawRoundRect(
                    color = Color.White.copy(alpha = waveFade * 0.96f),
                    topLeft = Offset(bubbleCx - 28.dp.toPx(), bubbleCy - 14.dp.toPx()),
                    size = Size(56.dp.toPx(), 26.dp.toPx()),
                    cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                )
                drawRoundRect(
                    color = VioletPrimary.copy(alpha = waveFade * 0.45f),
                    topLeft = Offset(bubbleCx - 28.dp.toPx(), bubbleCy - 14.dp.toPx()),
                    size = Size(56.dp.toPx(), 26.dp.toPx()),
                    cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Small animated wave dots inside bubble
                for (i in -1..1) {
                    val bounce = sin(t * 22f + i * 1.1f) * 2.dp.toPx()
                    drawCircle(
                        color = VioletPrimary.copy(alpha = waveFade),
                        radius = 3.2.dp.toPx(),
                        center = Offset(bubbleCx + i * 11.dp.toPx(), bubbleCy - 1.dp.toPx() + bounce)
                    )
                }
            }
        }

        // Skip button (always >= 48.dp touch target)
        Surface(
            onClick = {
                AuthDoorIntroSession.hasPlayed = true
                onFinished()
            },
            shape = RoundedCornerShape(50),
            color = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.86f),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 14.dp, end = 16.dp)
                .heightIn(min = 48.dp)
                .testTag("auth_intro_skip_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Lewati",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDarkTheme) Color.White else VioletDeep
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Lewati animasi",
                    tint = if (isDarkTheme) GoldAccent else VioletPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Bottom brand & phase greeting caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 54.dp, start = 24.dp, end = 24.dp)
                .alpha(captionAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "D'SAKU GURU",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                ),
                color = if (isDarkTheme) GoldAccent else VioletDeep
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDarkTheme) Color.White.copy(alpha = 0.85f) else VioletPrimary
            )
        }
    }
}

private fun DrawScope.drawTeacherCharacter(
    footCenterX: Float,
    floorY: Float,
    scaleFactor: Float,
    walkCycle: Float,
    waveFade: Float,
    waveAngleDeg: Float,
    knockExtension: Float,
    alpha: Float
) {
    val bobY = -kotlin.math.abs(walkCycle) * 5.dp.toPx() * scaleFactor
    translate(left = footCenterX, top = floorY + bobY) {
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
            // Soft ground shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.18f * alpha),
                topLeft = Offset(-28.dp.toPx(), -5.dp.toPx() - bobY / scaleFactor),
                size = Size(56.dp.toPx(), 10.dp.toPx())
            )

            val skinColor = Color(0xFFF5C6A5).copy(alpha = alpha)
            val blazerColor = VioletPrimary.copy(alpha = alpha)
            val shirtColor = Color.White.copy(alpha = alpha)
            val pantsColor = Color(0xFF2E1A6B).copy(alpha = alpha)
            val shoeColor = Color(0xFF1F163B).copy(alpha = alpha)
            val hairColor = Color(0xFF261736).copy(alpha = alpha)
            val goldCol = GoldAccent.copy(alpha = alpha)

            // Back leg (swinging)
            rotate(degrees = -walkCycle * 22f, pivot = Offset(0f, -54.dp.toPx())) {
                drawLine(
                    color = pantsColor,
                    start = Offset(-6.dp.toPx(), -54.dp.toPx()),
                    end = Offset(-8.dp.toPx(), -7.dp.toPx()),
                    strokeWidth = 12.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = shoeColor,
                    topLeft = Offset(-14.dp.toPx(), -10.dp.toPx()),
                    size = Size(20.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
            }

            // Front leg (opposite swing)
            rotate(degrees = walkCycle * 22f, pivot = Offset(0f, -54.dp.toPx())) {
                drawLine(
                    color = pantsColor,
                    start = Offset(6.dp.toPx(), -54.dp.toPx()),
                    end = Offset(8.dp.toPx(), -7.dp.toPx()),
                    strokeWidth = 12.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = shoeColor,
                    topLeft = Offset(2.dp.toPx(), -10.dp.toPx()),
                    size = Size(21.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
            }

            // Back arm holding golden lesson book
            rotate(degrees = walkCycle * 10f, pivot = Offset(-12.dp.toPx(), -94.dp.toPx())) {
                drawLine(
                    color = blazerColor,
                    start = Offset(-14.dp.toPx(), -94.dp.toPx()),
                    end = Offset(-20.dp.toPx(), -66.dp.toPx()),
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Lesson book / portfolio folder
                drawRoundRect(
                    color = goldCol,
                    topLeft = Offset(-32.dp.toPx(), -74.dp.toPx()),
                    size = Size(22.dp.toPx(), 26.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f * alpha),
                    topLeft = Offset(-29.dp.toPx(), -71.dp.toPx()),
                    size = Size(16.dp.toPx(), 3.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawCircle(color = skinColor, radius = 5.5.dp.toPx(), center = Offset(-20.dp.toPx(), -63.dp.toPx()))
            }

            // Torso (smart blazer + crisp collar + tie)
            drawRoundRect(
                color = blazerColor,
                topLeft = Offset(-19.dp.toPx(), -102.dp.toPx()),
                size = Size(38.dp.toPx(), 52.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            // White shirt V-front
            val shirtPath = Path().apply {
                moveTo(-7.dp.toPx(), -102.dp.toPx())
                lineTo(10.dp.toPx(), -102.dp.toPx())
                lineTo(4.dp.toPx(), -64.dp.toPx())
                close()
            }
            drawPath(shirtPath, color = shirtColor)
            // Gold lapel pin & tie
            drawLine(
                color = goldCol,
                start = Offset(2.dp.toPx(), -99.dp.toPx()),
                end = Offset(4.dp.toPx(), -74.dp.toPx()),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Front arm: waves enthusiastically while walking, then reaches forward to knock!
            val armShoulder = Offset(14.dp.toPx(), -94.dp.toPx())
            if (knockExtension > 0.01f) {
                val reachX = 36.dp.toPx() + knockExtension * 16.dp.toPx()
                val reachY = -98.dp.toPx() - knockExtension * 4.dp.toPx()
                drawLine(
                    color = blazerColor,
                    start = armShoulder,
                    end = Offset(reachX, reachY),
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = skinColor, radius = 6.dp.toPx(), center = Offset(reachX + 2.dp.toPx(), reachY))
            } else {
                val targetAngle = if (waveFade > 0.05f) -125f + waveAngleDeg else -15f - walkCycle * 18f
                rotate(degrees = targetAngle, pivot = armShoulder) {
                    drawLine(
                        color = blazerColor,
                        start = armShoulder,
                        end = Offset(armShoulder.x, armShoulder.y + 30.dp.toPx()),
                        strokeWidth = 10.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Open waving palm
                    drawCircle(
                        color = skinColor,
                        radius = 6.5.dp.toPx(),
                        center = Offset(armShoulder.x, armShoulder.y + 34.dp.toPx())
                    )
                }
            }

            // Neck & Head
            drawRoundRect(
                color = skinColor,
                topLeft = Offset(-6.dp.toPx(), -112.dp.toPx()),
                size = Size(12.dp.toPx(), 13.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            val headCenter = Offset(0f, -126.dp.toPx())
            drawCircle(color = skinColor, radius = 19.dp.toPx(), center = headCenter)

            // Hair cap (neat modern teacher style)
            val hairPath = Path().apply {
                addArc(
                    Rect(headCenter.x - 20.dp.toPx(), headCenter.y - 21.dp.toPx(), headCenter.x + 20.dp.toPx(), headCenter.y + 15.dp.toPx()),
                    startAngleDegrees = 178f,
                    sweepAngleDegrees = 188f
                )
            }
            drawPath(hairPath, color = hairColor)

            // Friendly eyes + glasses + warm smile
            val eyeColor = Color(0xFF1F163B).copy(alpha = alpha)
            drawCircle(color = eyeColor, radius = 2.1.dp.toPx(), center = Offset(5.dp.toPx(), headCenter.y - 2.dp.toPx()))
            drawCircle(color = eyeColor, radius = 2.1.dp.toPx(), center = Offset(13.dp.toPx(), headCenter.y - 2.dp.toPx()))
            // Minimal rounded glasses rim
            drawCircle(
                color = VioletDeep.copy(alpha = 0.65f * alpha),
                radius = 5.dp.toPx(),
                center = Offset(5.dp.toPx(), headCenter.y - 2.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = VioletDeep.copy(alpha = 0.65f * alpha),
                radius = 5.dp.toPx(),
                center = Offset(13.dp.toPx(), headCenter.y - 2.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Warm smile
            val smilePath = Path().apply {
                moveTo(5.dp.toPx(), headCenter.y + 7.dp.toPx())
                quadraticTo(9.dp.toPx(), headCenter.y + 12.dp.toPx(), 13.dp.toPx(), headCenter.y + 7.dp.toPx())
            }
            drawPath(smilePath, color = Color(0xFF8B4540).copy(alpha = alpha), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawPottedPlant(x: Float, floorY: Float, scaleFactor: Float) {
    translate(left = x, top = floorY) {
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
            val potPath = Path().apply {
                moveTo(-14.dp.toPx(), -26.dp.toPx())
                lineTo(14.dp.toPx(), -26.dp.toPx())
                lineTo(10.dp.toPx(), 0f)
                lineTo(-10.dp.toPx(), 0f)
                close()
            }
            drawPath(potPath, color = Color(0xFFB45309))
            drawRoundRect(
                color = Color(0xFFD97706),
                topLeft = Offset(-16.dp.toPx(), -30.dp.toPx()),
                size = Size(32.dp.toPx(), 6.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // Leaves
            drawOval(color = Color(0xFF10B981), topLeft = Offset(-18.dp.toPx(), -56.dp.toPx()), size = Size(20.dp.toPx(), 30.dp.toPx()))
            drawOval(color = Color(0xFF059669), topLeft = Offset(-2.dp.toPx(), -62.dp.toPx()), size = Size(20.dp.toPx(), 34.dp.toPx()))
            drawOval(color = Color(0xFF34D399), topLeft = Offset(-10.dp.toPx(), -68.dp.toPx()), size = Size(18.dp.toPx(), 28.dp.toPx()))
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, sizePx: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - sizePx)
        quadraticTo(center.x, center.y, center.x + sizePx, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + sizePx)
        quadraticTo(center.x, center.y, center.x - sizePx, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - sizePx)
        close()
    }
    drawPath(p, color = color)
}

private fun easeOutCubic(x: Float): Float {
    val inv = 1f - x.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

private fun easeInCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * c
}

private fun easeInOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f) * (-2f * c + 2f) * (-2f * c + 2f) / 2f
}
