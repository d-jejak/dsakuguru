package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.ui.MainTab
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoftTrack
import com.example.ui.theme.SoftBorderHighlight
import com.example.ui.theme.SoftShadowPeriwinkle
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
private fun softShadowColor(): Color =
    if (isDarkSurface()) Color.Black.copy(alpha = 0.55f) else SoftShadowPeriwinkle.copy(alpha = 0.6f)

@Composable
private fun softBorderColor(): Color =
    if (isDarkSurface()) Color.White.copy(alpha = 0.08f) else SoftBorderHighlight.copy(alpha = 0.9f)

/**
 * Plush soft-UI neumorphic card that adapts gracefully to both Light (Siang) and Dark (Malam) modes.
 */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val shadowColor = softShadowColor()
    val borderColor = softBorderColor()

    val baseModifier = modifier
        .shadow(
            elevation = if (isDarkSurface()) 8.dp else 10.dp,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface)
        .border(BorderStroke(1.dp, borderColor), shape)
        .let { mod ->
            if (onClick != null) mod.clickable(role = Role.Button, onClick = onClick) else mod
        }

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

/**
 * Circular soft-elevated top-bar button (strictly 48.dp touch target).
 */
@Composable
fun SoftIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    badgeColor: Color? = null
) {
    val shadowColor = softShadowColor()
    val borderColor = softBorderColor()

    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (badgeColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

/**
 * Segmented pill selector with glowing violet active segment.
 */
@Composable
fun <T> SoftSegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val shadowColor = softShadowColor()
    val borderColor = softBorderColor()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            val itemShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(
                                    elevation = 6.dp,
                                    shape = itemShape,
                                    ambientColor = VioletGlow.copy(alpha = 0.4f),
                                    spotColor = VioletGlow.copy(alpha = 0.45f)
                                )
                                .clip(itemShape)
                                .background(
                                    Brush.horizontalGradient(listOf(VioletPrimary, VioletBright))
                                )
                        } else {
                            Modifier.clip(itemShape)
                        }
                    )
                    .clickable(role = Role.Tab) { onSelect(item) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("segment_${labelProvider(item).lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(item),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
 * Signature glowing pill CTA button with generous height/padding so full text never clips.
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
    val shape = RoundedCornerShape(50)
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(gradientStart, gradientEnd))
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = gradientStart.copy(alpha = 0.42f),
                spotColor = gradientStart.copy(alpha = 0.52f)
            )
            .clip(shape)
            .background(gradient)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

/**
 * Circular ring progress widget.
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
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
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
 * Sleek warm-gold horizontal progress bar.
 */
@Composable
fun SoftGoldProgressBar(
    title: String,
    valueLabel: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val trackColor = if (isDarkSurface()) MaterialTheme.colorScheme.secondaryContainer else GoldSoftTrack

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GoldAccent)
            )
        }
    }
}

/**
 * Signature soft bottom navigation bar with raised circular center button,
 * adapted cleanly for both Light (Siang) and Dark (Malam) modes.
 */
@Composable
fun SoftFloatingBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = softBorderColor()
    val shadowColor = softShadowColor()
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTabItem(
                    icon = Icons.Rounded.Dashboard,
                    label = "Beranda",
                    selected = activeTab == MainTab.DASHBOARD,
                    onClick = { onSelectTab(MainTab.DASHBOARD) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_dashboard")
                )

                val aiSelected = activeTab == MainTab.HOME
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Tab) { onSelectTab(MainTab.HOME) }
                        .padding(vertical = 4.dp)
                        .testTag("nav_tab_home")
                ) {
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .shadow(
                                    elevation = if (aiSelected) 6.dp else 2.dp,
                                    shape = CircleShape,
                                    ambientColor = if (aiSelected) VioletGlow.copy(alpha = 0.5f) else shadowColor,
                                    spotColor = if (aiSelected) VioletGlow.copy(alpha = 0.55f) else shadowColor
                                )
                                .clip(CircleShape)
                                .background(
                                    if (aiSelected) {
                                        Brush.linearGradient(listOf(VioletPrimary, VioletBright))
                                    } else {
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (aiSelected) Color.White.copy(alpha = 0.4f) else borderColor,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Asisten AI",
                                tint = if (aiSelected) Color.White else activeColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Asisten AI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (aiSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (aiSelected) activeColor else inactiveColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BottomTabItem(
                    icon = Icons.Rounded.Folder,
                    label = "Arsip",
                    selected = activeTab == MainTab.ARCHIVE,
                    onClick = { onSelectTab(MainTab.ARCHIVE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_archive")
                )

                BottomTabItem(
                    icon = Icons.Rounded.Person,
                    label = "Profil",
                    selected = activeTab == MainTab.DATABASE,
                    onClick = { onSelectTab(MainTab.DATABASE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_database")
                )
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeColor else inactiveColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Circular user profile photo avatar with graceful initials fallback and optional camera edit badge.
 */
@Composable
fun UserAvatarCircle(
    fullName: String,
    photoPath: String?,
    size: Dp = 64.dp,
    borderColor: Color = Color.White.copy(alpha = 0.7f),
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cachedImmediately = ProfilePhotoHelper.getCachedBitmap(photoPath)
    val bitmap by produceState<ImageBitmap?>(initialValue = cachedImmediately, key1 = photoPath) {
        value = ProfilePhotoHelper.getCachedBitmap(photoPath) ?: withContext(Dispatchers.IO) {
            ProfilePhotoHelper.loadAvatarBitmap(photoPath)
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
                .shadow(elevation = 6.dp, shape = CircleShape)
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
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(GoldAccent)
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
