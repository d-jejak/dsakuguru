package com.example.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeuHighlightDark
import com.example.ui.theme.NeuHighlightLight
import com.example.ui.theme.NeuShadowDark
import com.example.ui.theme.NeuShadowLight

/**
 * Dual-light Neumorphism shadow modifier using BlurMaskFilter:
 * - Top-left soft light highlight
 * - Bottom-right diffused ambient shadow
 */
fun Modifier.neumorphicShadow(
    cornerRadius: Dp = 24.dp,
    darkTheme: Boolean,
    blurRadius: Dp = 12.dp,
    offset: Dp = 5.dp,
    lightColor: Color = if (darkTheme) NeuHighlightDark.copy(alpha = 0.65f) else NeuHighlightLight.copy(alpha = 0.95f),
    darkColor: Color = if (darkTheme) NeuShadowDark.copy(alpha = 0.85f) else NeuShadowLight.copy(alpha = 0.85f)
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val offsetPx = offset.toPx()

    drawIntoCanvas { canvas ->
        val lightPaint = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = lightColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val darkPaint = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = darkColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }

        // Bottom-right soft extruded shadow
        canvas.drawRoundRect(
            left = offsetPx,
            top = offsetPx,
            right = size.width + offsetPx,
            bottom = size.height + offsetPx,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = darkPaint
        )

        // Top-left luminous highlight
        canvas.drawRoundRect(
            left = -offsetPx,
            top = -offsetPx,
            right = size.width - offsetPx,
            bottom = size.height - offsetPx,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = lightPaint
        )
    }
}

/**
 * Colored 3D Claymorphic drop shadow + luminous top-left rim halo.
 */
fun Modifier.claymorphicGlow(
    cornerRadius: Dp = 26.dp,
    glowColor: Color,
    darkTheme: Boolean,
    blurRadius: Dp = 14.dp,
    offsetY: Dp = 6.dp
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val offsetYPx = offsetY.toPx()
    val offsetXPx = (offsetY * 0.5f).toPx()

    drawIntoCanvas { canvas ->
        val coloredShadow = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = glowColor.copy(alpha = if (darkTheme) 0.42f else 0.34f).toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val topHalo = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = (if (darkTheme) NeuHighlightDark.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.85f)).toArgb()
                maskFilter = BlurMaskFilter((blurPx * 0.7f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
        }

        canvas.drawRoundRect(
            left = offsetXPx,
            top = offsetYPx,
            right = size.width + offsetXPx,
            bottom = size.height + offsetYPx,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = coloredShadow
        )
        canvas.drawRoundRect(
            left = -offsetXPx,
            top = -offsetXPx,
            right = size.width - offsetXPx,
            bottom = size.height - offsetXPx,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = topHalo
        )
    }
}

/**
 * Tactile 3D Claymorphism inner bevel rim:
 * Bright glossy highlight along top-left edge + subtle depth shade along bottom-right edge.
 */
fun Modifier.clayInnerBevel(
    cornerRadius: Dp = 24.dp,
    darkTheme: Boolean,
    strokeWidth: Dp = 2.dp,
    brightAlpha: Float = if (darkTheme) 0.22f else 0.92f,
    shadeAlpha: Float = if (darkTheme) 0.42f else 0.16f
): Modifier = this.drawWithContent {
    drawContent()
    val strokePx = strokeWidth.toPx()
    val inset = strokePx / 2f
    val radiusPx = (cornerRadius.toPx() - inset).coerceAtLeast(0f)
        .coerceAtMost(minOf(size.width, size.height) / 2f)

    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = brightAlpha),
            0.42f to Color.White.copy(alpha = brightAlpha * 0.22f),
            0.65f to Color.Transparent,
            1.0f to (if (darkTheme) Color.Black else NeuShadowLight).copy(alpha = shadeAlpha)
        ),
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height)
    )

    drawRoundRect(
        brush = rimBrush,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = strokePx)
    )
}

/**
 * Recessed / debossed Neumorphic inner rim for segmented tracks and progress troughs.
 */
fun Modifier.neumorphicInsetRim(
    cornerRadius: Dp = 20.dp,
    darkTheme: Boolean
): Modifier = this.drawWithContent {
    drawContent()
    val strokePx = 1.8.dp.toPx()
    val inset = strokePx / 2f
    val radiusPx = (cornerRadius.toPx() - inset).coerceAtLeast(0f)
        .coerceAtMost(minOf(size.width, size.height) / 2f)

    val insetBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to (if (darkTheme) NeuShadowDark.copy(alpha = 0.78f) else NeuShadowLight.copy(alpha = 0.72f)),
            0.48f to Color.Transparent,
            1.0f to (if (darkTheme) NeuHighlightDark.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.92f))
        ),
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height)
    )

    drawRoundRect(
        brush = insetBrush,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = strokePx)
    )
}

/**
 * Bouncy Claymorphic squish animation on press.
 */
@Composable
fun Modifier.clayPressBounce(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.972f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "clay_press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
