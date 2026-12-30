package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiQuotaStatus
import com.example.ai.TeacherDailyQuotaSummary
import com.example.model.CurriculumData
import com.example.model.FeatureType
import com.example.model.JenjangPendidikan
import com.example.model.KelasJenjang
import com.example.model.PerangkatDocument
import com.example.model.PerangkatSpecificOptions
import com.example.model.TeacherProfile
import com.example.ui.GenerationUiState
import com.example.ui.GeneratorFormState
import com.example.ui.components.AiLiquidGenerationCard
import com.example.ui.components.AiQuotaStatusBanner
import com.example.ui.components.FormattedDocumentContent
import com.example.ui.components.GeneratorSpecificFields
import com.example.ui.components.KsDropdownSelector
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.components.TeacherDailyQuotaCard
import com.example.ui.components.catatanPlaceholderFor
import com.example.ui.components.featureIcon
import com.example.ui.components.rememberEstimatedAiProgress
import com.example.ui.components.topikFieldLabelFor
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VioletPrimary
import com.example.util.DocumentExporter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratorScreen(
    formState: GeneratorFormState,
    generationState: GenerationUiState,
    teacherProfile: TeacherProfile,
    aiQuotaStatus: AiQuotaStatus? = null,
    teacherDailyQuota: TeacherDailyQuotaSummary? = null,
    onQuotaExpired: () -> Unit = {},
    onUpgradeClick: (() -> Unit)? = null,
    onBack: () -> Unit,
    onSelectJenjang: (JenjangPendidikan) -> Unit,
    onSelectKelas: (KelasJenjang) -> Unit,
    onSelectMapel: (String) -> Unit,
    onTopikChange: (String) -> Unit,
    onSelectSemester: (String) -> Unit,
    onSelectAlokasi: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onUpdateSpecificOptions: ((PerangkatSpecificOptions) -> PerangkatSpecificOptions) -> Unit = {},
    onCatatanChange: (String) -> Unit,
    onGenerateClick: () -> Unit,
    onResetGeneration: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val feature = formState.featureType
    val kelasOptions = KelasJenjang.forJenjang(formState.jenjang)
    val mapelOptions = when {
        feature.isBkFeature -> CurriculumData.bidangBkFor(feature)
        feature.isPrincipalFeature -> CurriculumData.sasaranKepsekList
        else -> teacherProfile.resolvedSubjects(formState.jenjang)
            .ifEmpty { CurriculumData.mataPelajaranFor(formState.jenjang) }
    }
    val alokasiOptions = CurriculumData.alokasiWaktuFor(formState.jenjang)
    val availableTopics = CurriculumData.topikSuggestions(
        mapel = formState.mapel,
        kelas = formState.kelas,
        semester = formState.semester,
        featureType = feature,
        temaP5 = formState.specificOptions.temaP5
    )

    var showAllTopics by remember { mutableStateOf(false) }
    var useCustomTopic by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val isLoadingState = generationState is GenerationUiState.Loading
    val isStreamingState = generationState is GenerationUiState.Streaming
    val isActivelyGenerating = isLoadingState || isStreamingState
    val streamedText = (generationState as? GenerationUiState.Streaming)?.text.orEmpty()
    val streamedWords = remember(streamedText) {
        if (streamedText.isBlank()) 0 else streamedText.trim().split(Regex("\\s+")).size
    }
    val expectedCharsForFeature = remember(feature) {
        when (feature) {
            FeatureType.MODUL_AJAR, FeatureType.SOAL, FeatureType.KS_KOSP, FeatureType.KS_RKT_RKJM, FeatureType.KS_RKAS_BOS, FeatureType.KS_AKREDITASI_EDS -> 5200
            FeatureType.PROTA, FeatureType.PROSEM, FeatureType.SILABUS, FeatureType.ATP, FeatureType.KS_KALENDER_AGENDA, FeatureType.KS_SOP_SEKOLAH -> 4200
            else -> 3200
        }
    }
    val (estimatedProgress, activeStageIndex, elapsedSeconds) = rememberEstimatedAiProgress(
        isLoading = isLoadingState,
        isStreaming = isStreamingState,
        streamedChars = streamedText.length,
        expectedChars = expectedCharsForFeature
    )

    var sawActiveGeneration by remember { mutableStateOf(false) }
    var celebratedDocId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isActivelyGenerating) {
        if (isActivelyGenerating) {
            sawActiveGeneration = true
            scrollState.animateScrollTo(scrollState.maxValue + 600)
        }
    }

    val successDocId = (generationState as? GenerationUiState.Success)?.document?.id
    val isCelebrating = successDocId != null && sawActiveGeneration && celebratedDocId != successDocId
    LaunchedEffect(isCelebrating, successDocId) {
        if (isCelebrating && successDocId != null) {
            kotlinx.coroutines.delay(1350L)
            celebratedDocId = successDocId
            sawActiveGeneration = false
        }
    }

    // Reset expand & manual mode automatically whenever the curriculum context changes
    LaunchedEffect(
        feature,
        formState.jenjang,
        formState.kelas,
        formState.mapel,
        formState.semester,
        formState.specificOptions.temaP5
    ) {
        showAllTopics = false
        useCustomTopic = false
    }

    val isCatalogSelection = formState.topik in availableTopics
    val maxCollapsedTopics = if (feature == FeatureType.BK_SOP || feature == FeatureType.KS_SOP_SEKOLAH) 20 else 5
    val displayedTopics = if (showAllTopics || availableTopics.size <= maxCollapsedTopics) {
        availableTopics
    } else {
        availableTopics.take(maxCollapsedTopics)
    }

    val shortSemester = if (feature == FeatureType.PROTA) {
        "Semester 1 & 2"
    } else if (formState.semester.contains("1")) {
        "Semester 1"
    } else {
        "Semester 2"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Soft Circular Back Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("generator_back_button")
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                feature.isBkFeature || feature.isPrincipalFeature -> feature.shortLabel
                                else -> "${feature.shortLabel} ${formState.jenjang.code}"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = when {
                                feature.isBkFeature -> "Bidang ${formState.mapel} • ${formState.kelas.label} • $shortSemester"
                                feature.isPrincipalFeature -> "${formState.mapel} • ${formState.jenjang.code} • $shortSemester"
                                else -> "${formState.kelas.label} (${formState.kelas.fase}) • ${formState.mapel} • $shortSemester"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Calming Violet Header Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = VioletGlow.copy(alpha = 0.4f),
                            spotColor = VioletGlow.copy(alpha = 0.5f)
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(feature.gradientStart, feature.gradientEnd),
                                start = Offset(0f, 0f),
                                end = Offset(720f, 260f)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = featureIcon(feature),
                                contentDescription = feature.shortLabel,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${feature.cardTitle} (${formState.jenjang.code})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = feature.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Per-Teacher Daily AI Quota Summary Card
                if (teacherDailyQuota != null) {
                    TeacherDailyQuotaCard(
                        summary = teacherDailyQuota,
                        onUpgradeClick = onUpgradeClick
                    )
                }

                // Active AI Quota / Rate-Limit Cooldown Banner (persists across screens & restarts)
                if (aiQuotaStatus != null && generationState !is GenerationUiState.QuotaLimited) {
                    AiQuotaStatusBanner(
                        status = aiQuotaStatus,
                        onQuotaExpired = onQuotaExpired,
                        onRetryNow = onGenerateClick
                    )
                }

                // Plush Soft-UI Form Card
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Privasi & Kode Etik Khusus Guru BK
                        if (feature.isBkFeature) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🔒 Kode Etik BK aktif: gunakan placeholder [Nama/Inisial Siswa], jangan masukkan identitas pribadi asli konseli.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        // 1. Jenjang
                        Text(
                            text = when {
                                feature.isBkFeature -> "Jenjang Satuan Pendidikan (SD / SMP / SMA / SMK)"
                                feature.isPrincipalFeature -> "1. Jenjang Satuan Pendidikan (SD / SMP / SMA / SMK)"
                                else -> "1. Jenjang Pendidikan (SD / SMP / SMA / SMK)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SoftSegmentedControl(
                            items = JenjangPendidikan.entries,
                            selectedItem = formState.jenjang,
                            labelProvider = { it.label },
                            onSelect = onSelectJenjang
                        )

                        // 2. Kelas & Fase (hidden for Principal documents and SOP BK)
                        if (!feature.isPrincipalFeature && feature != FeatureType.BK_SOP) {
                            Text(
                                text = if (feature.isBkFeature) {
                                    "Sasaran Kelas & Fase (${formState.jenjang.code})"
                                } else {
                                    "2. Pilih Kelas & Fase (${formState.jenjang.code})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(kelasOptions) { kelas ->
                                    val selected = kelas == formState.kelas
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectKelas(kelas) },
                                        label = { Text("${kelas.label} (${kelas.fase})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VioletPrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("kelas_chip_${kelas.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        // 3. Mata Pelajaran / Bidang BK / Sasaran Unit Kepsek
                        Text(
                            text = when {
                                feature == FeatureType.BK_SOP -> "Bidang / Cakupan SOP BK"
                                feature.isBkFeature -> "Bidang Layanan Bimbingan & Konseling"
                                feature.isPrincipalFeature -> "2. Sasaran / Unit Sekolah"
                                feature == FeatureType.MODUL_P5 -> "3. Mata Pelajaran Pengampu / Kolaborasi (${formState.jenjang.code})"
                                else -> "3. Mata Pelajaran ${formState.jenjang.code}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (feature.isPrincipalFeature) {
                            KsDropdownSelector(
                                label = "Sasaran / Unit Sekolah",
                                items = mapelOptions,
                                selected = formState.mapel,
                                onSelect = onSelectMapel,
                                testTag = "ks_mapel_dropdown"
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(mapelOptions) { mapel ->
                                    val selected = mapel == formState.mapel
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectMapel(mapel) },
                                        label = { Text(mapel) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VioletPrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("mapel_chip_${mapel.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                        }

                        // 4. Semester (disembunyikan pada dokumen BK/Kepsek yang tidak terikat semester)
                        val hideSemesterForSpecial = feature == FeatureType.BK_ADMINISTRASI_SURAT ||
                            feature == FeatureType.BK_HOME_VISIT ||
                            feature == FeatureType.BK_SOP ||
                            feature == FeatureType.KS_SOP_SEKOLAH ||
                            feature == FeatureType.KS_PERATURAN_SEKOLAH ||
                            feature == FeatureType.KS_SURAT_DINAS ||
                            feature == FeatureType.KS_MOU_KEMITRAAN ||
                            feature == FeatureType.KS_PIDATO_SAMBUTAN
                        if (!hideSemesterForSpecial) {
                            Text(
                                text = when {
                                    feature.isBkFeature -> "Semester / Periode"
                                    feature.isPrincipalFeature -> "3. Periode / Semester"
                                    else -> "4. Semester"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val isFullYearProgram = feature == FeatureType.PROTA ||
                                (feature == FeatureType.BK_PROTA_PROSEM &&
                                    formState.specificOptions.bkCakupanProgram.contains("1 Tahun")) ||
                                feature == FeatureType.KS_RKT_RKJM ||
                                feature == FeatureType.KS_KOSP ||
                                feature == FeatureType.KS_RKAS_BOS ||
                                (feature == FeatureType.KS_KALENDER_AGENDA &&
                                    formState.specificOptions.ksCakupanKalender.contains("1 Tahun"))
                            if (isFullYearProgram) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Otomatis mencakup Semester 1 & 2 (1 Tahun Ajaran Penuh)",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else {
                                SoftSegmentedControl(
                                    items = CurriculumData.semesterList,
                                    selectedItem = formState.semester,
                                    labelProvider = { it },
                                    onSelect = onSelectSemester
                                )
                            }
                        }

                        // 5. Auto-Populated Kurikulum Merdeka Topic Selector
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = topikFieldLabelFor(feature),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // For Modul P5, place Tema Projek P5 selector right above the P5 topics so switching theme refreshes titles immediately
                            if (feature == FeatureType.MODUL_P5) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(CurriculumData.temaP5List) { tema ->
                                        val selected = formState.specificOptions.temaP5 == tema
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                onUpdateSpecificOptions { it.copy(temaP5 = tema) }
                                            },
                                            label = { Text(tema) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = VioletPrimary,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("p5_tema_${tema.hashCode()}")
                                        )
                                    }
                                }
                            }

                            // Context badge showing automatic curriculum alignment
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                feature.isBkFeature -> "Layanan BK • Bidang ${formState.mapel} • ${formState.kelas.label}"
                                                feature.isPrincipalFeature -> "Administrasi Kepsek • ${formState.mapel}"
                                                feature == FeatureType.MODUL_P5 -> "Projek P5 • ${formState.kelas.label} • ${formState.specificOptions.temaP5}"
                                                else -> "${formState.mapel} • ${formState.kelas.label} • $shortSemester"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (feature.isSpecialRoleFeature) "${availableTopics.size} Topik" else "${availableTopics.size} Materi",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (feature.isPrincipalFeature) {
                                if (!useCustomTopic && availableTopics.isNotEmpty()) {
                                    KsDropdownSelector(
                                        label = if (feature == FeatureType.KS_SOP_SEKOLAH) "Pilih SOP Sekolah (10 Standar)" else "Pilih Judul / Agenda Rekomendasi",
                                        items = availableTopics,
                                        selected = formState.topik,
                                        onSelect = { topicOption ->
                                            useCustomTopic = false
                                            onTopikChange(topicOption)
                                        },
                                        testTag = "ks_topik_dropdown",
                                        numbered = feature == FeatureType.KS_SOP_SEKOLAH
                                    )
                                }
                            } else {
                                // Automatic selectable Kurikulum Merdeka Bab / Topik cards
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    displayedTopics.forEachIndexed { index, topicOption ->
                                        val isSelected = !useCustomTopic && formState.topik == topicOption
                                        KurikulumTopicOptionCard(
                                            title = topicOption,
                                            selected = isSelected,
                                            onClick = {
                                                useCustomTopic = false
                                                onTopikChange(topicOption)
                                            },
                                            modifier = Modifier.testTag("topik_option_$index")
                                        )
                                    }
                                }

                                // Expand/Collapse when there are more than 5 topics (e.g. PROTA 1 Tahun)
                                if (availableTopics.size > maxCollapsedTopics) {
                                    TextButton(
                                        onClick = { showAllTopics = !showAllTopics },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("toggle_all_topics_button")
                                    ) {
                                        Icon(
                                            imageVector = if (showAllTopics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (showAllTopics) {
                                                "Tampilkan lebih ringkas"
                                            } else {
                                                "Lihat semua ${availableTopics.size} materi kurikulum"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }

                            // Optional custom topic fallback toggle (collapsed by default so users don't type manually)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        useCustomTopic = !useCustomTopic
                                        if (!useCustomTopic && !isCatalogSelection && availableTopics.isNotEmpty()) {
                                            onTopikChange(availableTopics.first())
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_custom_topik_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (useCustomTopic) {
                                            "Gunakan Daftar Materi Otomatis"
                                        } else {
                                            "Tulis Topik Sendiri (Opsional)"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = useCustomTopic || !isCatalogSelection) {
                                OutlinedTextField(
                                    value = formState.topik,
                                    onValueChange = onTopikChange,
                                    label = { Text("Topik Khusus (Opsional)") },
                                    placeholder = {
                                        Text(
                                            availableTopics.firstOrNull()
                                                ?: "Ketik judul materi atau bab khusus..."
                                        )
                                    },
                                    maxLines = 2,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("topik_input")
                                )
                            }
                        }

                        // 6+. Tailored fields specifically designed for the selected Perangkat Ajar
                        GeneratorSpecificFields(
                            formState = formState,
                            alokasiOptions = alokasiOptions,
                            onSelectAlokasi = onSelectAlokasi,
                            onSelectModel = onSelectModel,
                            onUpdateSpecificOptions = onUpdateSpecificOptions
                        )

                        OutlinedTextField(
                            value = formState.catatanKhusus,
                            onValueChange = onCatatanChange,
                            label = { Text("Catatan Khusus (Opsional)") },
                            placeholder = { Text(catatanPlaceholderFor(feature)) },
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catatan_input")
                        )

                        val isBusy = generationState is GenerationUiState.Loading ||
                            generationState is GenerationUiState.Streaming
                        val isDailyExhausted = teacherDailyQuota?.isExhausted == true

                        SoftGlowingPillButton(
                            text = when {
                                isBusy -> "Menyusun ${feature.shortLabel}..."
                                isDailyExhausted -> "Kuota Harian Habis (${teacherDailyQuota?.usedToday ?: 0}/${teacherDailyQuota?.dailyLimit ?: 10})"
                                feature.isBkFeature || feature.isPrincipalFeature -> "Generate ${feature.shortLabel}"
                                else -> "Generate ${feature.shortLabel} ${formState.jenjang.code}"
                            },
                            icon = if (isBusy || isDailyExhausted) null else Icons.Rounded.AutoAwesome,
                            enabled = !isBusy && !isDailyExhausted,
                            onClick = onGenerateClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_submit_button")
                        )
                    }
                }

                // Output States
                when (generationState) {
                    is GenerationUiState.Idle -> Unit

                    is GenerationUiState.Loading -> {
                        val headline = when {
                            feature.isBkFeature -> "Menyiapkan Layanan BK..."
                            feature.isPrincipalFeature -> "Menyiapkan Dokumen Sekolah..."
                            else -> "Merancang ${feature.shortLabel}..."
                        }
                        val subtitle = when {
                            feature.isBkFeature -> "Menyesuaikan standar POP BK bidang ${formState.mapel} (${formState.kelas.label}) dengan placeholder privasi siswa."
                            feature.isPrincipalFeature -> "Menyusun format resmi kelembagaan untuk sasaran ${formState.mapel}."
                            else -> "Menghubungi mesin AI & menyesuaikan CP, TP Kurikulum Merdeka ${formState.kelas.label} (${formState.kelas.fase})."
                        }
                        AiLiquidGenerationCard(
                            progress = estimatedProgress,
                            isCompleted = false,
                            headline = headline,
                            subtitle = subtitle,
                            stageIndex = activeStageIndex,
                            wordCount = 0,
                            elapsedSeconds = elapsedSeconds
                        )
                    }

                    is GenerationUiState.Streaming -> {
                        val headline = if (estimatedProgress >= 0.80f) {
                            "Sentuhan Akhir Dokumen..."
                        } else {
                            "Menulis ${feature.shortLabel} Secara Langsung..."
                        }
                        val subtitle = "Sudah tertulis $streamedWords kata — format kop sekolah & pengesahan akan dirapikan otomatis."
                        AiLiquidGenerationCard(
                            progress = estimatedProgress,
                            isCompleted = false,
                            headline = headline,
                            subtitle = subtitle,
                            stageIndex = activeStageIndex,
                            wordCount = streamedWords,
                            elapsedSeconds = elapsedSeconds,
                            streamingPreviewText = generationState.text
                        )
                    }

                    is GenerationUiState.Error -> {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Gagal Menghasilkan Dokumen",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = generationState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = onGenerateClick, shape = RoundedCornerShape(50)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Coba Lagi")
                            }
                        }
                    }

                    is GenerationUiState.QuotaLimited -> {
                        AiQuotaStatusBanner(
                            status = generationState.status,
                            onQuotaExpired = onQuotaExpired,
                            onRetryNow = onGenerateClick
                        )
                    }

                    is GenerationUiState.Success -> {
                        if (isCelebrating) {
                            AiLiquidGenerationCard(
                                progress = 1f,
                                isCompleted = true,
                                headline = "Dokumen Selesai Dibuat!",
                                subtitle = "Membuka tampilan dokumen siap cetak A4...",
                                stageIndex = 3,
                                wordCount = streamedWords,
                                elapsedSeconds = elapsedSeconds
                            )
                        } else {
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 12 }
                            ) {
                                GeneratedResultSoftCard(
                                    document = generationState.document,
                                    statusMessage = generationState.statusMessage,
                                    onCopy = {
                                        DocumentExporter.copyToClipboard(
                                            context,
                                            generationState.document.judul,
                                            generationState.document.konten
                                        )
                                        onNotify("Dokumen disalin ke clipboard.")
                                    },
                                    onShare = {
                                        DocumentExporter.sharePlainText(
                                            context,
                                            generationState.document.judul,
                                            generationState.document.konten
                                        )
                                    },
                                    onExportPdf = {
                                        val res = DocumentExporter.exportAndSharePdf(
                                            context,
                                            generationState.document,
                                            teacherProfile
                                        )
                                        if (res.isFailure) {
                                            onNotify("Gagal mengekspor PDF: ${res.exceptionOrNull()?.localizedMessage}")
                                        }
                                    },
                                    onExportWord = {
                                        val res = DocumentExporter.exportAndShareWord(
                                            context,
                                            generationState.document,
                                            teacherProfile
                                        )
                                        if (res.isFailure) {
                                            onNotify("Gagal mengekspor Word: ${res.exceptionOrNull()?.localizedMessage}")
                                        }
                                    },
                                    onRegenerate = {
                                        celebratedDocId = null
                                        onResetGeneration()
                                        onGenerateClick()
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun KurikulumTopicOptionCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        VioletPrimary.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val borderColor = if (selected) {
        VioletPrimary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(width = if (selected) 1.5.dp else 1.dp, color = borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (selected) "Topik terpilih" else "Pilih topik",
                tint = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeneratedResultSoftCard(
    document: PerangkatDocument,
    statusMessage: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExportPdf: () -> Unit,
    onExportWord: () -> Unit,
    onRegenerate: () -> Unit
) {
    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("generated_result_card"),
        contentPadding = 18.dp
    ) {
        Surface(
            color = StatusSuccessBg,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusSuccessFg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = StatusSuccessFg
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Siap cetak A4: otomatis dilengkapi Kop Sekolah, Tabel Identitas & Tanda Tangan.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftGlowingPillButton(
                text = stringResource(R.string.btn_export_pdf),
                icon = Icons.Rounded.PictureAsPdf,
                onClick = onExportPdf,
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_pdf_button")
            )
            OutlinedButton(
                onClick = onExportWord,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("export_word_button")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_export_word),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("copy_document_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_copy))
            }
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("share_document_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_share))
            }
            OutlinedButton(
                onClick = onRegenerate,
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buat Ulang")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FormattedDocumentContent(
            content = document.konten,
            officialFormat = com.example.util.OfficialDocumentFormat.isOfficialTataNaskah(document)
        )
    }
}
