package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiQuotaStatus
import com.example.ai.TeacherDailyQuotaSummary
import com.example.model.FeatureType
import com.example.model.UserRole
import com.example.ui.components.AiQuotaStatusBanner
import com.example.ui.components.SoftFeatureBentoCard
import com.example.ui.components.TeacherDailyQuotaCard

@Composable
fun HomeScreen(
    onFeatureClick: (FeatureType) -> Unit,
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
        UserRole.GURU_BK -> "Pilih administrasi & instrumen layanan Bimbingan dan Konseling"
        UserRole.KEPALA_SEKOLAH -> "Pilih dokumen manajerial, supervisi, SK, dan administrasi sekolah"
        else -> "Pilih perangkat pembelajaran yang ingin dibuat dengan Asisten AI"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 560.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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

            items(generators, key = { it.code }) { feature ->
                SoftFeatureBentoCard(
                    feature = feature,
                    onClick = { onFeatureClick(feature) }
                )
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
