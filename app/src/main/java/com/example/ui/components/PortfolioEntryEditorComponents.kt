package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CurriculumData
import com.example.model.PortfolioEntryItem
import com.example.model.TeacherPortfolioConfig
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.util.ProfilePhotoHelper

/**
 * Sections 1–5 of the Teacher Digital Portfolio:
 * 1. Foto Profil (Zero-permission Photo Picker)
 * 2. Nama
 * 3. Nama Instansi Kerja
 * 4. Mata Pelajaran (Chips + custom input)
 * 5. Jenjang Pendidikan SD / SMP
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortfolioIdentityProfileCard(
    config: TeacherPortfolioConfig,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onUpdateConfig: (TeacherPortfolioConfig) -> Unit
) {
    var customSubjectInput by remember { mutableStateOf("") }
    val avatarBitmap = remember(config.photoDataUrl) {
        ProfilePhotoHelper.decodeDataUrlToBitmap(config.photoDataUrl)?.asImageBitmap()
    }
    val suggestedSubjects = remember(config.jenjangCode) {
        when (config.jenjangCode.uppercase()) {
            "SMK", "MAK" -> CurriculumData.mapelSmk
            "SMA", "MA" -> CurriculumData.mapelSma
            "SMP", "MTS" -> CurriculumData.mapelSmp
            else -> CurriculumData.mapelSd
        }
    }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val cardInteractionSource = remember { MutableInteractionSource() }
    val isCardHovered by cardInteractionSource.collectIsHoveredAsState()
    val avatarInteractionSource = remember { MutableInteractionSource() }
    val isAvatarHovered by avatarInteractionSource.collectIsHoveredAsState()
    val isAvatarPressed by avatarInteractionSource.collectIsPressedAsState()

    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "profileCardAlpha"
    )
    val enterOffsetPx = with(LocalDensity.current) { 16.dp.toPx() }
    val enterTranslationY by animateFloatAsState(
        targetValue = if (appeared) 0f else enterOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "profileCardSlide"
    )
    val hoverLiftPx = with(LocalDensity.current) { (-2.5).dp.toPx() }
    val cardHoverY by animateFloatAsState(
        targetValue = if (isCardHovered) hoverLiftPx else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "profileCardHoverY"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isCardHovered) 1.008f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "profileCardScale"
    )
    val avatarScale by animateFloatAsState(
        targetValue = when {
            !appeared -> 0.86f
            isAvatarPressed -> 0.93f
            isAvatarHovered -> 1.07f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "profileAvatarScale"
    )

    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interactionSource = cardInteractionSource)
            .graphicsLayer {
                alpha = enterAlpha
                translationY = enterTranslationY + cardHoverY
                scaleX = cardScale
                scaleY = cardScale
            }
    ) {
        Text(
            text = "1. Foto Profil & Identitas Utama",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))

        // 1. Foto Profil Picker Row (Responsive)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = avatarScale
                        scaleY = avatarScale
                    }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(GradHeroStart, GradHeroEnd)))
                    .border(
                        width = if (isAvatarHovered || isAvatarPressed) 3.dp else 2.5.dp,
                        color = MaterialTheme.colorScheme.primary.copy(
                            alpha = if (isAvatarHovered || isAvatarPressed) 0.85f else 0.4f
                        ),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = avatarInteractionSource,
                        indication = LocalIndication.current,
                        onClick = onPickPhoto
                    )
                    .testTag("portfolio_avatar_picker"),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = "Foto Profil Guru",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = ProfilePhotoHelper.initialsFromName(config.fullName),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Foto Profil Portofolio",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tampil di halaman CV publik & Kartu QR Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onPickPhoto,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("portfolio_pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (avatarBitmap != null) "Ganti Foto" else "Pilih Foto")
                    }
                    if (avatarBitmap != null) {
                        OutlinedButton(
                            onClick = onRemovePhoto,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Hapus")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Nama
        OutlinedTextField(
            value = config.fullName,
            onValueChange = { onUpdateConfig(config.copy(fullName = it)) },
            label = { Text("2. Nama Lengkap & Gelar") },
            placeholder = { Text("cth: Budi Santoso, S.Pd.") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("portfolio_fullname_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Nama Instansi Kerja
        OutlinedTextField(
            value = config.schoolName,
            onValueChange = { onUpdateConfig(config.copy(schoolName = it)) },
            label = { Text("3. Nama Instansi Kerja / Sekolah") },
            placeholder = { Text("cth: SDN 01 Nusantara") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("portfolio_school_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 5. Jenjang Pendidikan SD / SMP / SMA / SMK
        Text(
            text = "5. Jenjang Pendidikan",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "SD" to "SD / MI",
                "SMP" to "SMP / MTs",
                "SMA" to "SMA / MA",
                "SMK" to "SMK / MAK"
            ).chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (code, label) ->
                        val selected = config.jenjangCode.equals(code, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateConfig(config.copy(jenjangCode = code)) },
                            label = { Text(label, fontWeight = FontWeight.Bold, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("portfolio_jenjang_$code")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Mata Pelajaran (Selectable chips + custom add)
        Text(
            text = "4. Mata Pelajaran yang Diampu",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Ketuk untuk memilih atau tambah mata pelajaran lainnya.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        val allChipOptions = remember(suggestedSubjects, config.subjectsTaught) {
            (suggestedSubjects + config.subjectsTaught).distinct()
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            allChipOptions.forEach { mapel ->
                val isSelected = config.subjectsTaught.any { it.equals(mapel, ignoreCase = true) }
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val next = if (isSelected) {
                            config.subjectsTaught.filterNot { it.equals(mapel, ignoreCase = true) }
                        } else {
                            (config.subjectsTaught + mapel).distinct()
                        }
                        onUpdateConfig(config.copy(subjectsTaught = next))
                    },
                    label = { Text(mapel) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = customSubjectInput,
                onValueChange = { customSubjectInput = it },
                label = { Text("Tambah mapel lain") },
                placeholder = { Text("cth: Bahasa Daerah") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = {
                    val clean = customSubjectInput.trim()
                    if (clean.isNotBlank()) {
                        onUpdateConfig(config.copy(subjectsTaught = (config.subjectsTaught + clean).distinct()))
                        customSubjectInput = ""
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Mapel", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tambah")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = config.bio,
            onValueChange = { onUpdateConfig(config.copy(bio = it)) },
            label = { Text("Moto / Profil Singkat Guru (Opsional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Reusable dynamic multi-item card for:
 * - 6. Riwayat Kerja
 * - 7. Pengalaman Organisasi
 * - 8. Karya & Inovasi
 * - 10. Penghargaan & Prestasi
 */
@Composable
fun PortfolioDynamicListCard(
    sectionTitle: String,
    sectionHint: String,
    emptyText: String,
    addButtonLabel: String,
    titleLabel: String,
    subtitleLabel: String,
    periodLabel: String,
    descriptionLabel: String,
    icon: ImageVector,
    items: List<PortfolioEntryItem>,
    onItemsChanged: (List<PortfolioEntryItem>) -> Unit,
    testTagPrefix: String
) {
    var editingItem by remember { mutableStateOf<PortfolioEntryItem?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        val publishedCount = items.count { it.isPublished }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (items.isNotEmpty()) {
                        "$publishedCount dari ${items.size} item aktif dipublikasikan"
                    } else {
                        sectionHint
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (items.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (items.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            if (items.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onItemsChanged(items.map { it.copy(isPublished = true) }) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_enable_all_button")
                    ) {
                        Text("Aktifkan Semua", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onItemsChanged(items.map { it.copy(isPublished = false) }) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_disable_all_button")
                    ) {
                        Text("Nonaktifkan Semua", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    val togglePublish: () -> Unit = {
                        onItemsChanged(
                            items.map {
                                if (it.id == item.id) it.copy(isPublished = !it.isPublished) else it
                            }
                        )
                    }
                    Surface(
                        color = if (item.isPublished) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = togglePublish)
                            .testTag("${testTagPrefix}_item_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Checkbox(
                                    checked = item.isPublished,
                                    onCheckedChange = { togglePublish() }
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (item.isPublished) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            color = if (item.isPublished) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = if (item.isPublished) "Publik" else "Nonaktif",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (item.isPublished) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    val meta = listOf(item.subtitle, item.period).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (item.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        isAddingNew = false
                                        editingItem = item
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Ubah ${item.title}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onItemsChanged(items.filterNot { it.id == item.id })
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${item.title}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(
            onClick = {
                isAddingNew = true
                editingItem = PortfolioEntryItem()
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("${testTagPrefix}_add_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(addButtonLabel, fontWeight = FontWeight.Bold)
        }
    }

    val activeItem = editingItem
    if (activeItem != null) {
        var title by remember(activeItem.id) { mutableStateOf(activeItem.title) }
        var subtitle by remember(activeItem.id) { mutableStateOf(activeItem.subtitle) }
        var period by remember(activeItem.id) { mutableStateOf(activeItem.period) }
        var desc by remember(activeItem.id) { mutableStateOf(activeItem.description) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAddingNew) addButtonLabel else "Ubah Data",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { editingItem = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(titleLabel) },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text(subtitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = period,
                        onValueChange = { period = it },
                        label = { Text(periodLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(descriptionLabel) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isNotBlank()) {
                            val updated = activeItem.copy(
                                title = cleanTitle,
                                subtitle = subtitle.trim(),
                                period = period.trim(),
                                description = desc.trim()
                            )
                            val nextList = if (isAddingNew) {
                                items + updated
                            } else {
                                items.map { if (it.id == updated.id) updated else it }
                            }
                            onItemsChanged(nextList)
                            editingItem = null
                        }
                    },
                    enabled = title.trim().isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Simpan Item")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingItem = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Batal")
                }
            }
        )
    }
}
