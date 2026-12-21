package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.Classroom
import com.example.model.PerangkatDocument
import com.example.model.PortfolioSlugHelper
import com.example.model.TeacherPortfolioConfig
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.ui.components.SoftCard
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.PortfolioCloudRepository
import com.example.util.QrCodePosterExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PortfolioScreen(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    savedDocuments: List<PerangkatDocument>,
    classrooms: List<Classroom>,
    schedules: List<TeachingSchedule>,
    journals: List<TeachingJournal>,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Link & QR, 1 = CV & Profil, 2 = Arsip & Privasi
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var isShortening by remember { mutableStateOf(false) }
    var isExportingQr by remember { mutableStateOf(false) }

    var globalWebBaseUrl by remember {
        mutableStateOf(PortfolioCloudRepository.loadCachedGlobalWebBaseUrl(context))
    }
    var previousSavedSlug by remember { mutableStateOf("") }

    val defaultBaseUrl = remember(globalWebBaseUrl) {
        PortfolioSlugHelper.deriveWebBaseUrlFromGithubRepo(
            githubRepo = BuildConfig.GITHUB_UPDATE_REPO,
            globalOverride = globalWebBaseUrl
        )
    }

    val scheduleSummaryLines = remember(schedules) {
        schedules.sortedWith(compareBy({ it.dayOfWeek.order }, { it.startTime }))
            .take(18)
            .map { s ->
                "${s.dayOfWeek.label} • ${s.startTime}–${s.endTime} • ${s.subject} • ${s.classroomName}"
            }
    }

    val initialDefaultConfig = remember(currentUser.id, teacherProfile) {
        TeacherPortfolioConfig(
            userId = currentUser.id,
            slug = PortfolioSlugHelper.suggestDefaultSlug(currentUser.fullName, currentUser.id.take(4)),
            isPublished = true,
            fullName = currentUser.fullName.ifBlank { teacherProfile.namaGuru },
            nip = currentUser.nip.ifBlank { teacherProfile.nipGuru },
            schoolName = currentUser.schoolName.ifBlank { teacherProfile.namaSekolah },
            jenjangCode = currentUser.jenjang.code,
            kota = teacherProfile.kota,
            academicYear = teacherProfile.tahunAjaran,
            subjectsTaught = teacherProfile.resolvedSubjects(),
            headline = if (teacherProfile.defaultJenjang.code == "SD" && teacherProfile.isGuruKelasSd) {
                "Guru Kelas SD • Pendidik Kurikulum Merdeka"
            } else {
                "Guru ${teacherProfile.subjectSummaryLabel()} • Kurikulum Merdeka"
            },
            bio = "Mendidik dengan hati, menumbuhkan karakter Profil Pelajar Pancasila, dan menghadirkan pembelajaran bermakna setiap hari.",
            contactEmail = currentUser.email,
            shareAllDocuments = true,
            showTeachingStats = true,
            showScheduleSummary = true,
            authorNameForDocs = currentUser.fullName.ifBlank { teacherProfile.namaGuru }
        )
    }

    var config by remember { mutableStateOf(initialDefaultConfig) }
    var slugInput by remember { mutableStateOf(initialDefaultConfig.slug) }
    var pinInput by remember { mutableStateOf("") }

    LaunchedEffect(currentUser.id) {
        isLoading = true
        val loaded = PortfolioCloudRepository.loadFromCloud(context, currentUser.id)
        if (loaded.globalWebBaseUrl.isNotBlank()) {
            globalWebBaseUrl = loaded.globalWebBaseUrl
        }
        val merged = (loaded.config ?: initialDefaultConfig).copy(
            userId = currentUser.id,
            fullName = (loaded.config?.fullName?.ifBlank { currentUser.fullName }) ?: currentUser.fullName,
            nip = (loaded.config?.nip?.ifBlank { currentUser.nip }) ?: currentUser.nip,
            schoolName = (loaded.config?.schoolName?.ifBlank { currentUser.schoolName }) ?: currentUser.schoolName,
            jenjangCode = currentUser.jenjang.code,
            kota = teacherProfile.kota,
            academicYear = teacherProfile.tahunAjaran,
            subjectsTaught = teacherProfile.resolvedSubjects(),
            authorNameForDocs = currentUser.fullName.ifBlank { teacherProfile.namaGuru }
        )
        config = merged
        slugInput = merged.slug.ifBlank { initialDefaultConfig.slug }
        previousSavedSlug = loaded.config?.slug.orEmpty()
        isLoading = false
    }

    val sanitizedSlug = PortfolioSlugHelper.sanitizeSlug(slugInput)
    val liveConfig = config.copy(
        slug = sanitizedSlug,
        classroomsCount = classrooms.size,
        journalsCount = journals.size,
        schedulesCount = schedules.size,
        documentsCount = if (config.shareAllDocuments) {
            savedDocuments.size
        } else {
            config.selectedDocumentIds.count { id -> savedDocuments.any { it.id == id } }
        },
        scheduleSummary = scheduleSummaryLines
    )
    val fullUrl = liveConfig.resolvedFullUrl(defaultBaseUrl)
    val shareableUrl = liveConfig.bestShareableUrl(defaultBaseUrl)

    val qrPreviewBitmap = remember(shareableUrl) {
        if (shareableUrl.startsWith("http")) {
            QrCodePosterExporter.renderQrBitmap(shareableUrl, sizePx = 420)
        } else {
            null
        }
    }

    fun persistPortfolio() {
        if (isSaving) return
        scope.launch {
            isSaving = true
            val result = PortfolioCloudRepository.saveToCloud(
                context = context,
                config = liveConfig,
                previousSlug = previousSavedSlug
            )
            result.onSuccess { saved ->
                config = saved.config
                slugInput = saved.config.slug
                previousSavedSlug = saved.config.slug
                onNotify(saved.message)
            }.onFailure { err ->
                onNotify(err.message ?: "Gagal menyimpan portofolio.")
            }
            isSaving = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("portfolio_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Portofolio & Arsip Digital",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "CV Pribadi, Perangkat Ajar & Link Supervisi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = { persistPortfolio() },
                enabled = !isSaving && !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("portfolio_top_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section Tabs (48.dp touch target)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(0, "Link & QR", Icons.Rounded.QrCode2),
                Triple(1, "CV & Profil", Icons.Rounded.Person),
                Triple(2, "Arsip & Privasi", Icons.Rounded.Shield)
            ).forEach { (idx, label, icon) ->
                val selected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedTab = idx }
                        .testTag("portfolio_tab_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Memuat data portofolio...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        PortfolioStatusHeroCard(
                            isPublished = config.isPublished,
                            hasAccessPin = config.hasAccessPin,
                            documentsCount = liveConfig.documentsCount,
                            journalsCount = liveConfig.journalsCount,
                            onTogglePublished = { config = config.copy(isPublished = it) }
                        )
                    }

                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Alamat Link Khusus Guru",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Atur nama link pribadi Anda (misal: dsakuguru-budi). Kepala sekolah atau pengawas cukup klik link ini tanpa perlu login.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = slugInput,
                                onValueChange = { slugInput = it.lowercase() },
                                label = { Text("Nama Link Khusus (Slug)") },
                                placeholder = { Text("dsakuguru-budi") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_slug_input")
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Link Lengkap Portofolio:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = fullUrl.ifBlank { "Isi Alamat Web Dasar di tab CV & Profil terlebih dahulu" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 1-Click Automatic Shortlink + Optional Custom s.id Field
                            Text(
                                text = "Perpendek Link (Otomatis / s.id)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            FilledTonalButton(
                                onClick = {
                                    if (fullUrl.isBlank()) {
                                        onNotify("Alamat Web Dasar belum terisi.")
                                        return@FilledTonalButton
                                    }
                                    scope.launch {
                                        isShortening = true
                                        val res = PortfolioCloudRepository.generateShortLink(fullUrl, sanitizedSlug)
                                        res.onSuccess { s ->
                                            config = config.copy(customShortUrl = s.shortUrl)
                                            val extra = if (s.usedCustomAlias) "dengan nama kustom" else "otomatis"
                                            onNotify("Link pendek dibuat ($extra): ${s.shortUrl}. Klik Simpan agar tersinkron!")
                                        }.onFailure { err ->
                                            onNotify(err.message ?: "Gagal memperpendek link.")
                                        }
                                        isShortening = false
                                    }
                                },
                                enabled = !isShortening && fullUrl.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("portfolio_shorten_button")
                            ) {
                                if (isShortening) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Membuat link pendek...")
                                } else {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Buat Link Pendek Otomatis (Gratis)", fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = config.customShortUrl,
                                onValueChange = { config = config.copy(customShortUrl = it.trim()) },
                                label = { Text("Link Pendek Aktif (is.gd / s.id opsional)") },
                                placeholder = { Text("https://is.gd/dsakuguru_budi atau https://s.id/...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_shorturl_input")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Action Row: Copy, Share WA, Open Web
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (shareableUrl.isBlank()) {
                                            onNotify("Link portofolio belum tersedia.")
                                        } else {
                                            copyToClipboard(context, shareableUrl)
                                            onNotify("Link portofolio disalin: $shareableUrl")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("portfolio_copy_link_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Salin", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        if (shareableUrl.isBlank()) {
                                            onNotify("Link portofolio belum tersedia.")
                                        } else {
                                            sharePortfolioLinkText(context, liveConfig, shareableUrl)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("portfolio_share_wa_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Kirim WA", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (shareableUrl.isBlank()) {
                                            onNotify("Link portofolio belum tersedia.")
                                        } else {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(shareableUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }.onFailure {
                                                onNotify("Gagal membuka browser.")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("portfolio_open_web_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Buka", maxLines = 1)
                                }
                            }
                        }
                    }

                    // Live QR Code Preview & Poster PNG Export Card
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kartu QR Portofolio Digital",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        text = "Tempel di sampul map supervisi atau kirim gambar PNG ke Kepala Sekolah / Pengawas.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (qrPreviewBitmap != null) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(18.dp),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                            .padding(12.dp)
                                    ) {
                                        Image(
                                            bitmap = qrPreviewBitmap.asImageBitmap(),
                                            contentDescription = "Kode QR Portofolio Guru",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(184.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "QR Code akan muncul setelah alamat link tersedia.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (shareableUrl.isBlank() || isExportingQr) return@Button
                                    scope.launch {
                                        isExportingQr = true
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching {
                                                QrCodePosterExporter.exportPosterPng(context, liveConfig, shareableUrl)
                                            }
                                        }
                                        res.onSuccess { exported ->
                                            val note = if (exported.savedToGallery) {
                                                "Kartu QR PNG tersimpan di Galeri (Pictures/D-Saku Guru) & siap dibagikan!"
                                            } else {
                                                "Kartu QR PNG siap dibagikan!"
                                            }
                                            onNotify(note)
                                            QrCodePosterExporter.sharePosterPng(
                                                context = context,
                                                pngFile = exported.file,
                                                teacherName = liveConfig.fullName,
                                                shareUrl = shareableUrl
                                            )
                                        }.onFailure { err ->
                                            onNotify("Gagal membuat poster QR: ${err.message}")
                                        }
                                        isExportingQr = false
                                    }
                                },
                                enabled = shareableUrl.isNotBlank() && !isExportingQr,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("portfolio_export_qr_png_button")
                            ) {
                                if (isExportingQr) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Menyiapkan Poster QR...")
                                } else {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cetak Kartu QR PNG & Share WA", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "CV & Biodata Profesional Guru",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Nama, NIP, Sekolah, dan Mapel Diampu otomatis diambil dari Identitas Guru Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = config.headline,
                                onValueChange = { config = config.copy(headline = it) },
                                label = { Text("Jabatan / Tagline Singkat") },
                                placeholder = { Text("Guru Kelas SD • Penggerak Literasi") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_headline_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.bio,
                                onValueChange = { config = config.copy(bio = it) },
                                label = { Text("Tentang Saya / Moto Mengajar") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.education,
                                onValueChange = { config = config.copy(education = it) },
                                label = { Text("Riwayat Pendidikan (1 baris per jenjang)") },
                                placeholder = { Text("S1 PGSD - Universitas Pendidikan Indonesia (2015)") },
                                minLines = 2,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.experience,
                                onValueChange = { config = config.copy(experience = it) },
                                label = { Text("Pengalaman Mengajar & Tugas Tambahan") },
                                placeholder = { Text("Guru Kelas SDN 01 Nusantara (2016 – Sekarang)\nWali Kelas & Koordinator Literasi") },
                                minLines = 2,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.certifications,
                                onValueChange = { config = config.copy(certifications = it) },
                                label = { Text("Sertifikat, Diklat & Pelatihan (PMM/GP)") },
                                placeholder = { Text("Guru Penggerak Angkatan 9\nPelatihan Implementasi Kurikulum Merdeka") },
                                minLines = 2,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.achievements,
                                onValueChange = { config = config.copy(achievements = it) },
                                label = { Text("Prestasi & Karya Inovatif (Opsional)") },
                                placeholder = { Text("Juara 1 Guru Berprestasi Tingkat Kecamatan 2025") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.contactEmail,
                                onValueChange = { config = config.copy(contactEmail = it) },
                                label = { Text("Email Publik (Kosongkan jika ingin disembunyikan)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = config.contactWhatsapp,
                                onValueChange = { config = config.copy(contactWhatsapp = it) },
                                label = { Text("Nomor WhatsApp Publik (Opsional, mis. 0812...)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Alamat Web Dasar (Opsional)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Otomatis memakai web bawaan aplikasi (${defaultBaseUrl.ifBlank { "belum diatur" }}). Ubah hanya jika sekolah memakai domain sendiri.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = config.webBaseUrlOverride,
                                onValueChange = { config = config.copy(webBaseUrlOverride = it.trim()) },
                                label = { Text("Override URL Web (Opsional)") },
                                placeholder = { Text(defaultBaseUrl.ifBlank { "https://username.github.io/dsakuguru" }) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = StatusSuccessFg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Keamanan & Privasi Data Siswa Terjaga",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = StatusSuccessFg
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Halaman portofolio publik HANYA menampilkan CV Anda, perangkat ajar yang Anda pilih, dan angka ringkasan mengajar. Nama siswa, nilai individu, absensi, dan nomor WA orang tua tidak pernah dibagikan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            PortfolioToggleRow(
                                title = "Tampilkan Ringkasan Statistik Kinerja",
                                subtitle = "${classrooms.size} Kelas • ${journals.size} Jurnal • ${schedules.size} Sesi Jadwal",
                                checked = config.showTeachingStats,
                                onCheckedChange = { config = config.copy(showTeachingStats = it) }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PortfolioToggleRow(
                                title = "Tampilkan Ringkasan Jadwal Mengajar",
                                subtitle = "Menampilkan jadwal hari, jam & mapel tanpa data siswa",
                                checked = config.showScheduleSummary,
                                onCheckedChange = { config = config.copy(showScheduleSummary = it) }
                            )
                        }
                    }

                    // PIN Protection Card
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (config.hasAccessPin) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "PIN Akses Kepala Sekolah / Pengawas (Opsional)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        text = if (config.hasAccessPin) {
                                            "PIN aktif — pengunjung harus memasukkan PIN untuk membuka portofolio."
                                        } else {
                                            "Tanpa PIN — siapa pun yang memiliki link dapat langsung melihat portofolio."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                                    label = { Text(if (config.hasAccessPin) "Ganti PIN (4–6 angka)" else "Pasang PIN (4–6 angka)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        if (pinInput.length < 4) {
                                            onNotify("PIN minimal 4 angka.")
                                        } else {
                                            config = config.copy(accessPinHash = PortfolioSlugHelper.sha256Hex(pinInput))
                                            pinInput = ""
                                            onNotify("PIN dipasang. Klik Simpan agar aktif di halaman publik.")
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Pasang")
                                }
                            }
                            if (config.hasAccessPin) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        config = config.copy(accessPinHash = "")
                                        onNotify("PIN dihapus. Klik Simpan agar portofolio terbuka tanpa PIN.")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Hapus PIN Akses")
                                }
                            }
                        }
                    }

                    // Perangkat Ajar Selection Card
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Etalase Perangkat Ajar (${savedDocuments.size} Dokumen)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            PortfolioToggleRow(
                                title = "Tampilkan Semua Perangkat Ajar",
                                subtitle = "Otomatis memuat semua RPP, Modul Ajar, ATP, LKPD & Soal milik Anda",
                                checked = config.shareAllDocuments,
                                onCheckedChange = { checked ->
                                    config = config.copy(
                                        shareAllDocuments = checked,
                                        selectedDocumentIds = if (!checked && config.selectedDocumentIds.isEmpty()) {
                                            savedDocuments.map { it.id }
                                        } else {
                                            config.selectedDocumentIds
                                        }
                                    )
                                }
                            )

                            if (!config.shareAllDocuments) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (savedDocuments.isEmpty()) {
                                    Text(
                                        text = "Belum ada dokumen perangkat ajar tersimpan. Buat dokumen lewat Asisten AI terlebih dahulu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        savedDocuments.take(30).forEach { doc ->
                                            val isChecked = config.selectedDocumentIds.contains(doc.id)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        val next = if (isChecked) {
                                                            config.selectedDocumentIds - doc.id
                                                        } else {
                                                            config.selectedDocumentIds + doc.id
                                                        }
                                                        config = config.copy(selectedDocumentIds = next.distinct())
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = null
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = doc.judul,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${doc.featureType.shortLabel} • ${doc.mapel} • ${doc.kelas}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Primary Save Button
            item {
                Button(
                    onClick = { persistPortfolio() },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("portfolio_bottom_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Menyimpan ke Cloud...")
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (config.isPublished) {
                                "Simpan & Publikasikan Portofolio"
                            } else {
                                "Simpan Perubahan Portofolio"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortfolioStatusHeroCard(
    isPublished: Boolean,
    hasAccessPin: Boolean,
    documentsCount: Int,
    journalsCount: Int,
    onTogglePublished: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(GradHeroStart, GradHeroEnd)))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isPublished) "Portofolio Publik Aktif" else "Portofolio Nonaktif (Privat)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "$documentsCount Perangkat Ajar • $journalsCount Jurnal${if (hasAccessPin) " • 🔒 PIN" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
                Switch(
                    checked = isPublished,
                    onCheckedChange = onTogglePublished,
                    modifier = Modifier.testTag("portfolio_publish_switch")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = if (isPublished) StatusSuccessBg else StatusWarningBg,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (isPublished) {
                        "Siap diberikan ke Kepala Sekolah / Pengawas sebagai Arsip Digital & CV Guru."
                    } else {
                        "Aktifkan sakelar di atas lalu klik Simpan agar link dapat dibuka oleh publik."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isPublished) StatusSuccessFg else StatusWarningFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PortfolioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Link Portofolio D'Saku Guru", text))
}

private fun sharePortfolioLinkText(context: Context, config: TeacherPortfolioConfig, shareUrl: String) {
    val pinInfo = if (config.hasAccessPin) "\n(Catatan: Portofolio dilindungi PIN akses khusus)" else ""
    val msg = buildString {
        append("Assalamu'alaikum / Selamat pagi.\n")
        append("Berikut tautan *Portofolio & Arsip Perangkat Ajar Digital* saya:\n\n")
        append("👤 Guru: ${config.fullName}\n")
        if (config.schoolName.isNotBlank()) append("🏫 Sekolah: ${config.schoolName}\n")
        append("🔗 Link Portofolio: $shareUrl")
        append(pinInfo)
        append("\n\nDapat langsung dibuka, dicetak PDF A4, atau diunduh dalam format Word (.doc) tanpa perlu login.\nTerima kasih.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
    }
    val chooser = Intent.createChooser(intent, "Bagikan Link Portofolio").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}
