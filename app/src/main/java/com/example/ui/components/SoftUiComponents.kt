package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainTab
import com.example.ui.theme.ClayInsetDark
import com.example.ui.theme.ClayInsetLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldSoftTrack
import com.example.ui.theme.SoftCardDark
import com.example.ui.theme.SoftCardLight
import com.example.ui.theme.SoftCardPureWhite
import com.example.ui.theme.SoftSurfaceMutedDark
import com.example.ui.theme.SoftSurfaceMutedLight
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VioletPrimary
import com.example.util.ProfilePhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
private fun clayCardBrush(darkTheme: Boolean): Brush = if (darkTheme) {
    Brush.linearGradient(listOf(SoftSurfaceMutedDark.copy(alpha = 0.92f), SoftCardDark))
} else {
    Brush.linearGradient(listOf(SoftCardPureWhite.copy(alpha = 0.96f), SoftCardLight, SoftSurfaceMutedLight.copy(alpha = 0.65f)))
}

/**
 * Plush Neumorphism & Claymorphism card with dual-light shadows,
 * subtle pillow gradient fill, inner 3D clay rim highlight, and bouncy press physics.
 */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val darkTheme = isDarkSurface()
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }

    val baseModifier = modifier
        .let { mod -> if (onClick != null) mod.clayPressBounce(interactionSource) else mod }
        .neumorphicShadow(
            cornerRadius = cornerRadius,
            darkTheme = darkTheme,
            blurRadius = if (darkTheme) 11.dp else 13.dp,
            offset = if (darkTheme) 4.dp else 5.dp
        )
        .clip(shape)
        .background(clayCardBrush(darkTheme))
        .clayInnerBevel(cornerRadius = cornerRadius, darkTheme = darkTheme, strokeWidth = 1.8.dp)
        .let { mod ->
            if (onClick != null) {
                mod.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
            } else {
                mod
            }
        }

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

/**
 * Tactile 3D Neumorphic-Claymorphic circular icon button (strictly 48.dp touch target).
 */
@Composable
fun SoftIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    badgeColor: Color? = null,
    badgeCount: Int = 0
) {
    val darkTheme = isDarkSurface()
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(48.dp)
            .clayPressBounce(interactionSource, pressedScale = 0.93f)
            .neumorphicShadow(
                cornerRadius = 24.dp,
                darkTheme = darkTheme,
                blurRadius = 9.dp,
                offset = 4.dp
            )
            .clip(CircleShape)
            .background(clayCardBrush(darkTheme))
            .clayInnerBevel(cornerRadius = 24.dp, darkTheme = darkTheme, strokeWidth = 1.6.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (badgeCount > 0) {
            val label = if (badgeCount > 9) "9+" else badgeCount.toString()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                badgeColor ?: StatusErrorFg,
                                (badgeColor ?: StatusErrorFg).copy(alpha = 0.85f)
                            )
                        )
                    )
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(50))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        } else if (badgeColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

/**
 * Debossed Neumorphic trough housing a raised 3D Claymorphic glowing active pill.
 */
@Composable
fun <T> SoftSegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isDarkSurface()
    val shape = RoundedCornerShape(22.dp)
    val troughColor = if (darkTheme) ClayInsetDark else ClayInsetLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(troughColor)
            .neumorphicInsetRim(cornerRadius = 22.dp, darkTheme = darkTheme)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            val itemShape = RoundedCornerShape(17.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .claymorphicGlow(
                                    cornerRadius = 17.dp,
                                    glowColor = VioletGlow,
                                    darkTheme = darkTheme,
                                    blurRadius = 10.dp,
                                    offsetY = 4.dp
                                )
                                .clip(itemShape)
                                .background(
                                    Brush.linearGradient(listOf(VioletBright, VioletPrimary, VioletDeep))
                                )
                                .clayInnerBevel(
                                    cornerRadius = 17.dp,
                                    darkTheme = false,
                                    strokeWidth = 1.6.dp,
                                    brightAlpha = 0.45f,
                                    shadeAlpha = 0.25f
                                )
                        } else {
                            Modifier.clip(itemShape)
                        }
                    )
                    .clickable(role = Role.Tab) { onSelect(item) }
                    .padding(horizontal = if (items.size >= 4) 4.dp else 10.dp, vertical = 8.dp)
                    .testTag("segment_${labelProvider(item).lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(item),
                    style = (if (items.size >= 4) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Inflated 3D Claymorphic pill CTA button with glossy top-left bevel, ambient glow, and spring bounce.
 */
@Composable
fun SoftGlowingPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    gradientStart: Color = VioletPrimary,
    gradientEnd: Color = VioletBright
) {
    val darkTheme = isDarkSurface()
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val gradient = if (enabled) {
        Brush.linearGradient(listOf(gradientEnd, gradientStart))
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .let { mod -> if (enabled) mod.clayPressBounce(interactionSource, pressedScale = 0.96f) else mod }
            .let { mod ->
                if (enabled) {
                    mod.claymorphicGlow(
                        cornerRadius = 26.dp,
                        glowColor = gradientStart,
                        darkTheme = darkTheme,
                        blurRadius = 14.dp,
                        offsetY = 6.dp
                    )
                } else {
                    mod
                }
            }
            .clip(shape)
            .background(gradient)
            .then(
                if (enabled) {
                    Modifier.clayInnerBevel(
                        cornerRadius = 26.dp,
                        darkTheme = false,
                        strokeWidth = 2.dp,
                        brightAlpha = 0.52f,
                        shadeAlpha = 0.28f
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

/**
 * Tactile Neumorphic dial ring progress widget.
 */
@Composable
fun SoftRingProgress(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 94.dp,
    ringColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primaryContainer,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val darkTheme = isDarkSurface()
    val useNeutralDisc = titleColor != Color.White

    Box(
        modifier = modifier
            .size(size)
            .let { mod ->
                if (useNeutralDisc) {
                    mod
                        .neumorphicShadow(
                            cornerRadius = size / 2,
                            darkTheme = darkTheme,
                            blurRadius = 8.dp,
                            offset = 3.dp
                        )
                        .clip(CircleShape)
                        .background(clayCardBrush(darkTheme))
                        .clayInnerBevel(cornerRadius = size / 2, darkTheme = darkTheme, strokeWidth = 1.4.dp)
                } else {
                    mod
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val strokePx = 7.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = titleColor
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor
            )
        }
    }
}

/**
 * Minimal dual-tone vertical bars (warm gold + violet).
 */
@Composable
fun SoftMiniBarChart(
    values: List<Float>,
    labels: List<String>? = null,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 52.dp
) {
    val violetBar = MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.24f).coerceIn(4.dp.toPx(), 8.dp.toPx())
            val gap = barWidth * 0.65f

            values.forEachIndexed { index, raw ->
                val v = raw.coerceIn(0.15f, 1f)
                val centerX = slotWidth * index + slotWidth / 2f
                val goldHeight = size.height * v
                val violetHeight = size.height * (v * 0.68f).coerceAtLeast(0.18f)

                drawRoundRect(
                    color = GoldAccent,
                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - goldHeight),
                    size = Size(barWidth, goldHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
                drawRoundRect(
                    color = violetBar.copy(alpha = 0.85f),
                    topLeft = Offset(centerX + gap / 2f, size.height - violetHeight),
                    size = Size(barWidth, violetHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
        if (labels != null && labels.size == values.size) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Recessed Neumorphic track with glossy Claymorphic gold progress fill.
 */
@Composable
fun SoftGoldProgressBar(
    title: String,
    valueLabel: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val darkTheme = isDarkSurface()
    val trackColor = if (darkTheme) ClayInsetDark else GoldSoftTrack

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .neumorphicInsetRim(cornerRadius = 5.dp, darkTheme = darkTheme)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(GoldAccent, GoldDeep)))
            )
        }
    }
}

/**
 * Floating Neumorphic-Claymorphic bottom navigation dock.
 * - Teachers see 4 balanced tabs (Beranda, Asisten AI, Arsip, Profil).
 * - Admins see 5 tabs with a raised 3D Claymorphic "Kirim Pesan" button right in the center.
 */
@Composable
fun SoftFloatingBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    isAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val darkTheme = isDarkSurface()
    val dockShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.74f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .neumorphicShadow(
                cornerRadius = 28.dp,
                darkTheme = darkTheme,
                blurRadius = 16.dp,
                offset = 4.dp
            )
            .clip(dockShape)
            .background(clayCardBrush(darkTheme))
            .clayInnerBevel(cornerRadius = 28.dp, darkTheme = darkTheme, strokeWidth = 1.6.dp)
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            BottomTabItem(
                icon = Icons.Rounded.Dashboard,
                label = "Beranda",
                selected = activeTab == MainTab.DASHBOARD,
                darkTheme = darkTheme,
                onClick = { onSelectTab(MainTab.DASHBOARD) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_dashboard")
            )

            BottomTabItem(
                icon = Icons.Rounded.AutoAwesome,
                label = "Asisten AI",
                selected = activeTab == MainTab.HOME,
                darkTheme = darkTheme,
                onClick = { onSelectTab(MainTab.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_home")
            )

            // Center Claymorphic Animated Indonesia Distribution Map Menu between Asisten AI and Arsip
            run {
                val mapSelected = activeTab == MainTab.INDONESIA_MAP
                val mapLabel = "Sebaran"
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1.18f)
                        .heightIn(min = 56.dp)
                        .clayPressBounce(interactionSource, pressedScale = 0.93f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            role = Role.Tab
                        ) { onSelectTab(MainTab.INDONESIA_MAP) }
                        .padding(vertical = 4.dp)
                        .testTag("nav_tab_indonesia_map")
                ) {
                    Box(
                        modifier = Modifier.height(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .claymorphicGlow(
                                    cornerRadius = 17.dp,
                                    glowColor = if (mapSelected) VioletGlow else GoldAccent,
                                    darkTheme = darkTheme,
                                    blurRadius = 9.dp,
                                    offsetY = 3.dp
                                )
                                .clip(CircleShape)
                                .background(
                                    if (mapSelected) {
                                        Brush.linearGradient(listOf(VioletBright, VioletPrimary, VioletDeep))
                                    } else {
                                        Brush.linearGradient(listOf(GoldAccent, GoldDeep))
                                    }
                                )
                                .clayInnerBevel(
                                    cornerRadius = 17.dp,
                                    darkTheme = false,
                                    strokeWidth = 1.6.dp,
                                    brightAlpha = 0.55f,
                                    shadeAlpha = 0.25f
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = mapLabel,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mapLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        color = if (mapSelected) activeColor else if (darkTheme) GoldAccent else GoldDeep,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            BottomTabItem(
                icon = Icons.Rounded.Folder,
                label = "Arsip",
                selected = activeTab == MainTab.ARCHIVE,
                darkTheme = darkTheme,
                onClick = { onSelectTab(MainTab.ARCHIVE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_archive")
            )

            BottomTabItem(
                icon = Icons.Rounded.Person,
                label = "Profil",
                selected = activeTab == MainTab.DATABASE,
                darkTheme = darkTheme,
                onClick = { onSelectTab(MainTab.DATABASE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_database")
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.74f)
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clayPressBounce(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier.height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 30.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .claymorphicGlow(
                                    cornerRadius = 15.dp,
                                    glowColor = VioletGlow,
                                    darkTheme = darkTheme,
                                    blurRadius = 8.dp,
                                    offsetY = 3.dp
                                )
                                .clip(RoundedCornerShape(50))
                                .background(Brush.linearGradient(listOf(VioletBright, VioletPrimary)))
                                .clayInnerBevel(
                                    cornerRadius = 15.dp,
                                    darkTheme = false,
                                    strokeWidth = 1.4.dp,
                                    brightAlpha = 0.48f,
                                    shadeAlpha = 0.22f
                                )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else inactiveColor,
                    modifier = Modifier.size(if (selected) 19.dp else 22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 10.sp,
                lineHeight = 12.sp
            ),
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Circular user profile photo avatar with Claymorphic rim & optional camera edit badge.
 */
@Composable
fun UserAvatarCircle(
    fullName: String,
    photoPath: String?,
    size: Dp = 64.dp,
    borderColor: Color = Color.White.copy(alpha = 0.8f),
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val darkTheme = isDarkSurface()
    val cachedImmediately = ProfilePhotoHelper.getCachedBitmap(photoPath)
    val bitmap by produceState<ImageBitmap?>(initialValue = cachedImmediately, key1 = photoPath) {
        value = if (photoPath.isNullOrBlank()) {
            null
        } else {
            ProfilePhotoHelper.getCachedBitmap(photoPath) ?: withContext(Dispatchers.IO) {
                ProfilePhotoHelper.loadAvatarBitmap(photoPath)
            }
        }
    }
    val initials = ProfilePhotoHelper.initialsFromName(fullName)

    Box(
        modifier = modifier
            .size(size)
            .let { mod ->
                if (onClick != null) mod.clickable(role = Role.Button, onClick = onClick) else mod
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .claymorphicGlow(
                    cornerRadius = size / 2,
                    glowColor = VioletDeep,
                    darkTheme = darkTheme,
                    blurRadius = 10.dp,
                    offsetY = 4.dp
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(VioletBright, VioletDeep)))
                .border(width = 2.5.dp, color = borderColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val loaded = bitmap ?: cachedImmediately
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = "Foto Profil $fullName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    style = if (size >= 68.dp) {
                        MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    },
                    color = Color.White
                )
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(25.dp)
                    .claymorphicGlow(
                        cornerRadius = 13.dp,
                        glowColor = GoldDeep,
                        darkTheme = darkTheme,
                        blurRadius = 6.dp,
                        offsetY = 2.dp
                    )
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(GoldAccent, GoldDeep)))
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "Ganti Foto Profil",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
