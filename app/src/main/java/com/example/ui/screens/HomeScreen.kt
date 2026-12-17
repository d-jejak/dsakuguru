package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FeatureCategory
import com.example.model.FeatureType
import com.example.model.JenjangPendidikan
import com.example.model.PerangkatDocument
import com.example.model.SupabaseConnectionState
import com.example.model.TeacherProfile
import com.example.ui.components.OneClickHeroCard
import com.example.ui.components.QuickThreeCirclesCard
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftFeatureBentoCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftMiniBarChart
import com.example.ui.components.SoftRingProgress
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusSuccessFg

@Composable
fun HomeScreen(
    teacherProfile: TeacherProfile,
    selectedJenjang: JenjangPendidikan,
    selectedCategory: FeatureCategory,
    isDarkTheme: Boolean,
    supabaseState: SupabaseConnectionState,
    isSyncing: Boolean,
    autoSyncEnabled: Boolean,
    allDocuments: List<PerangkatDocument>,
    onSelectJenjang: (JenjangPendidikan) -> Unit,
    onSelectCategory: (FeatureCategory) -> Unit,
    onToggleTheme: () -> Unit,
    onSyncNow: () -> Unit,
    onFeatureClick: (FeatureType) -> Unit,
    onOpenArchiveTab: () -> Unit,
    onOpenDatabaseTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleFeatures = if (selectedCategory == FeatureCategory.SEMUA) {
        FeatureType.gridFeatures
    } else {
        FeatureType.gridFeatures.filter { it.category == selectedCategory }
    }

    val syncedCount = allDocuments.count { it.syncedToSupabase }
    val syncProgress = if (allDocuments.isEmpty()) 0.25f else (syncedCount.toFloat() / allDocuments.size.toFloat())

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 860.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Soft Circular Action Bar + Day/Night Toggle + Greeting
            item(span = { GridItemSpan(columns) }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftIconCircleButton(
                            icon = Icons.Rounded.FolderOpen,
                            contentDescription = "Buka Arsip",
                            onClick = onOpenArchiveTab,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("home_top_archive_button")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (isSyncing) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_quick_sync_loading"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                SoftIconCircleButton(
                                    icon = Icons.Rounded.Sync,
                                    contentDescription = "Sinkron Cloud Sekarang",
                                    onClick = onSyncNow,
                                    tint = MaterialTheme.colorScheme.primary,
                                    badgeColor = if (autoSyncEnabled && supabaseState is SupabaseConnectionState.Connected) {
                                        StatusSuccessFg
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.testTag("home_quick_sync_button")
                                )
                            }

                            SoftIconCircleButton(
                                icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Ganti ke Mode Siang" else "Ganti ke Mode Malam",
                                onClick = onToggleTheme,
                                tint = if (isDarkTheme) GoldAccent else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("theme_toggle_button")
                            )

                            SoftIconCircleButton(
                                icon = Icons.Rounded.PersonOutline,
                                contentDescription = "Profil & Database Supabase",
                                onClick = onOpenDatabaseTab,
                                tint = MaterialTheme.colorScheme.primary,
                                badgeColor = when (supabaseState) {
                                    is SupabaseConnectionState.Connected -> StatusSuccessFg
                                    else -> GoldAccent
                                },
                                modifier = Modifier.testTag("supabase_status_badge")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Perangkat Ajar SD & SMP",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${teacherProfile.namaGuru} • ${teacherProfile.namaSekolah}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Jenjang Selector (SD / MI vs SMP / MTs)
            item(span = { GridItemSpan(columns) }) {
                SoftSegmentedControl(
                    items = JenjangPendidikan.entries,
                    selectedItem = selectedJenjang,
                    labelProvider = { "${it.label} (${if (it == JenjangPendidikan.SD) "Kls 1-6" else "Kls 7-9"})" },
                    onSelect = onSelectJenjang
                )
            }

            // Signature Electric Violet 1-Click Hero Card
            item(span = { GridItemSpan(columns) }) {
                OneClickHeroCard(
                    jenjang = selectedJenjang,
                    onClick = { onFeatureClick(FeatureType.PAKET_LENGKAP) }
                )
            }

            // Soft-UI Bento Stats Row (Mini Bar Chart + Supabase Ring)
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SoftCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenArchiveTab,
                        contentPadding = 16.dp
                    ) {
                        Text(
                            text = "Arsip Anda",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${allDocuments.size} Dok",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SoftMiniBarChart(
                            values = listOf(0.45f, 0.78f, 0.55f, 0.92f, 0.62f, 0.80f),
                            chartHeight = 40.dp
                        )
                    }

                    SoftCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_supabase_sync_card"),
                        onClick = {
                            if (supabaseState is SupabaseConnectionState.NotConfigured) {
                                onOpenDatabaseTab()
                            } else {
                                onSyncNow()
                            }
                        },
                        contentPadding = 16.dp
                    ) {
                        Text(
                            text = if (autoSyncEnabled) "Cloud • Auto-Sync" else "Supabase Cloud",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            SoftRingProgress(
                                progress = if (supabaseState is SupabaseConnectionState.Connected) {
                                    syncProgress.coerceAtLeast(0.75f)
                                } else {
                                    0.35f
                                },
                                centerTitle = when {
                                    isSyncing -> "Sync..."
                                    supabaseState is SupabaseConnectionState.Connected -> "Auto"
                                    else -> "Lokal"
                                },
                                centerSubtitle = "$syncedCount/${allDocuments.size} Sync",
                                size = 76.dp,
                                ringColor = if (supabaseState is SupabaseConnectionState.Connected) MaterialTheme.colorScheme.primary else GoldAccent,
                                trackColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                    }
                }
            }

            // Signature 3-Circle Quick Actions Card (RPP, Silabus, Bahan Ajar)
            item(span = { GridItemSpan(columns) }) {
                QuickThreeCirclesCard(
                    jenjang = selectedJenjang,
                    onSelectFeature = onFeatureClick
                )
            }

            // Category Segmented Control Filter
            item(span = { GridItemSpan(columns) }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Perangkat Ajar ${selectedJenjang.code}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${visibleFeatures.size} Modul",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    SoftSegmentedControl(
                        items = FeatureCategory.entries,
                        selectedItem = selectedCategory,
                        labelProvider = {
                            when (it) {
                                FeatureCategory.SEMUA -> "Semua"
                                FeatureCategory.PERENCANAAN -> "Rencana"
                                FeatureCategory.PELAKSANAAN -> "Ajar"
                                FeatureCategory.ASESMEN -> "Evaluasi"
                            }
                        },
                        onSelect = onSelectCategory
                    )
                }
            }

            // Airy 2-Column Soft-UI Bento Grid of 9 Generators
            items(visibleFeatures, key = { it.code }) { feature ->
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
