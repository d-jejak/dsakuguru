package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = VioletSoftContainer,
    onPrimaryContainer = VioletDeep,
    secondary = GoldAccent,
    onSecondary = InkPrimaryLight,
    secondaryContainer = GoldSoftTrack,
    onSecondaryContainer = GoldDeep,
    tertiary = VioletBright,
    onTertiary = Color.White,
    background = SoftCanvasLight,
    onBackground = InkPrimaryLight,
    surface = SoftCardLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = SoftSurfaceMutedLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = SoftOutlineLight,
    outlineVariant = SoftOutlineLight,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusErrorFg
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA77BFF),
    onPrimary = Color(0xFF1F0947),
    primaryContainer = Color(0xFF331B6B),
    onPrimaryContainer = Color(0xFFEDE6FE),
    secondary = GoldAccent,
    onSecondary = Color(0xFF2B1E00),
    secondaryContainer = Color(0xFF423007),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFFC084FC),
    onTertiary = Color(0xFF28084A),
    background = SoftCanvasDark,
    onBackground = InkPrimaryDark,
    surface = SoftCardDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SoftSurfaceMutedDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = SoftOutlineDark,
    outlineVariant = SoftOutlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1919),
    onErrorContainer = Color(0xFFFEE2E2)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun PerangkatSdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
