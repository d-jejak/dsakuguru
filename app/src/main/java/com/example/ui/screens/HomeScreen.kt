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
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiQuotaStatus
import com.example.ai.TeacherDailyQuotaSummary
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
        UserRole.GURU_BK -> "Pilih layanan BK siap generate (5 baris) atau 18 SOP Tata Kelola BK"
        UserRole.KEPALA_SEKOLAH -> "18 dokumen administrasi sekolah lengkap (6 baris): RKAS, supervisi, SK, SOP, EDS & sarpras"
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

            // Grid 3 kolom (5 baris Guru BK/Umum; 6 baris × 3 tombol = 18 fitur lengkap Kepsek)
            items(generators, key = { it.code }) { feature ->
                SoftFeatureBentoCard(
                    feature = feature,
                    onClick = { onFeatureClick(feature) }
                )
            }

            // Tombol ringkas SOP Tata Kelola BK (18 standar) tepat di bawah grid 5 baris tanpa memecah baris grid
            if (userRole == UserRole.GURU_BK) {
                item(span = { GridItemSpan(columns) }, key = "bk_sop_shortcut_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            VioletPrimary.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .heightIn(min = 60.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (onBkSopClick != null) {
                                    onBkSopClick("Penyusunan Program Bimbingan Konseling")
                                } else {
                                    onFeatureClick(FeatureType.BK_SOP)
                                }
                            }
                            .testTag("bk_sop_shortcut_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF334155), Color(0xFF64748B))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Policy,
                                    contentDescription = "SOP Tata Kelola BK",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SOP Tata Kelola BK (18 Dokumen)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Pilih 1 dari 18 standar SOP penyelenggaraan layanan BK di form generate",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Buka Generator SOP BK",
                                tint = VioletPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
