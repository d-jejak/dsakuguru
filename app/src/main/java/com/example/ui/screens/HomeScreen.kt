package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiQuotaStatus
import com.example.ai.TeacherDailyQuotaSummary
import com.example.model.CurriculumData
import com.example.model.FeatureType
import com.example.model.UserRole
import com.example.ui.components.AiQuotaStatusBanner
import com.example.ui.components.SoftFeatureBentoCard
import com.example.ui.components.TeacherDailyQuotaCard
import com.example.ui.theme.VioletPrimary

@Composable
fun HomeScreen(
    onFeatureClick: (FeatureType) -> Unit,
    onBkSopClick: ((String) -> Unit)? = null,
    userRole: UserRole = UserRole.GURU,
    aiQuotaStatus: AiQuotaStatus? = null,
    teacherDailyQuota: TeacherDailyQuotaSummary? = null,
    onQuotaExpired: () -> Unit = {},
    onUpgradeClick: (() -> Unit)? = null,
    quickActionsMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val generators = FeatureType.gridFeaturesFor(userRole)
    val screenTitle = when (userRole) {
        UserRole.GURU_BK -> "Asisten AI Guru BK"
        UserRole.KEPALA_SEKOLAH -> "Asisten AI Kepala Sekolah"
        else -> "Generator Perangkat Ajar"
    }
    val screenSubtitle = when (userRole) {
        UserRole.GURU_BK -> "Pilih sub-menu administrasi, layanan & 18 SOP Tata Kelola BK"
        UserRole.KEPALA_SEKOLAH -> "Pilih dokumen manajerial, supervisi, SK, dan administrasi sekolah"
        else -> "Pilih perangkat pembelajaran yang ingin dibuat dengan Asisten AI"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = 3

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = screenSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (quickActionsMenu != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        quickActionsMenu()
                    }
                }
            }

            if (teacherDailyQuota != null) {
                item(span = { GridItemSpan(columns) }) {
                    TeacherDailyQuotaCard(
                        summary = teacherDailyQuota,
                        onUpgradeClick = onUpgradeClick,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            if (aiQuotaStatus != null) {
                item(span = { GridItemSpan(columns) }) {
                    AiQuotaStatusBanner(
                        status = aiQuotaStatus,
                        onQuotaExpired = onQuotaExpired,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            if (userRole == UserRole.GURU_BK) {
                FeatureType.bkFeatureGroups.forEach { (groupTitle, groupFeatures) ->
                    item(span = { GridItemSpan(columns) }, key = "bk_header_$groupTitle") {
                        BkSectionHeader(title = groupTitle)
                    }

                    if (groupTitle.startsWith("6.")) {
                        item(span = { GridItemSpan(columns) }, key = "bk_sop_grid") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Pilih dokumen SOP Tata Kelola Penyelenggaraan Bimbingan & Konseling:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CurriculumData.bkSopList.forEachIndexed { index, sopTitle ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (onBkSopClick != null) {
                                                    onBkSopClick(sopTitle)
                                                } else {
                                                    onFeatureClick(FeatureType.BK_SOP)
                                                }
                                            }
                                            .testTag("bk_sop_item_${index + 1}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(VioletPrimary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = VioletPrimary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = sopTitle,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = "Buat SOP $sopTitle",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(groupFeatures, key = { it.code }) { feature ->
                            SoftFeatureBentoCard(
                                feature = feature,
                                onClick = { onFeatureClick(feature) }
                            )
                        }
                    }
                }
            } else {
                items(generators, key = { it.code }) { feature ->
                    SoftFeatureBentoCard(
                        feature = feature,
                        onClick = { onFeatureClick(feature) }
                    )
                }
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun BkSectionHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VioletPrimary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
