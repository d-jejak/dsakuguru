package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkHistory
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.Classroom
import com.example.model.PerangkatDocument
import com.example.model.PortfolioSlugHelper
import com.example.model.TeacherPortfolioConfig
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.ui.components.PortfolioDynamicListCard
import com.example.ui.components.PortfolioIdentityProfileCard
import com.example.ui.components.SoftCard
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.PortfolioCloudRepository
import com.example.util.PortfolioCvPdfExporter
import com.example.util.ProfilePhotoHelper
import com.example.util.QrCodePosterExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PortfolioScreen(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    userPhotoPath: String?,
    savedDocuments: List<PerangkatDocument>,
    classrooms: List<Classroom>,
    schedules: List<TeachingSchedule>,
    journals: List<TeachingJournal>,
    onPickUserPhotoUri: (Uri) -> Unit = {},
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Link & QR, 1 = Biodata & CV, 2 = Administrasi
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var isShortening by remember { mutableStateOf(false) }
    var isExportingQr by remember { mutableStateOf(false) }
    var isPrintingPdf by remember { mutableStateOf(false) }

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
            bio = "Mendidik dengan hati, menumbuhkan karakter Profil Pelajar Pancasila, dan menghadirkan pembelajaran bermakna.",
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

    // Zero-permission Android Photo Picker for Foto Profil Portofolio
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickUserPhotoUri(uri)
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) {
                    ProfilePhotoHelper.encodeUriToDataUrl(context, uri)
                }
                if (dataUrl.isNotBlank()) {
                    config = config.copy(photoDataUrl = dataUrl)
                    onNotify("Foto profil portofolio diperbarui. Klik Simpan agar tampil di halaman publik!")
                } else {
                    onNotify("Gagal memproses foto profil.")
                }
            }
        }
    }

    LaunchedEffect(currentUser.id) {
        isLoading = true
        val loaded = PortfolioCloudRepository.loadFromCloud(context, currentUser.id)
        if (loaded.globalWebBaseUrl.isNotBlank()) {
            globalWebBaseUrl = loaded.globalWebBaseUrl
        }
        val localAvatarDataUrl = withContext(Dispatchers.IO) {
            if (loaded.config?.photoDataUrl.isNullOrBlank()) {
                ProfilePhotoHelper.encodeFileToDataUrl(userPhotoPath)
            } else {
                ""
            }
        }
        val base = loaded.config ?: initialDefaultConfig
        val merged = base.copy(
            userId = currentUser.id,
            photoDataUrl = base.photoDataUrl.ifBlank { localAvatarDataUrl },
            fullName = base.fullName.ifBlank { currentUser.fullName },
            nip = base.nip.ifBlank { currentUser.nip },
            schoolName = base.schoolName.ifBlank { currentUser.schoolName },
            jenjangCode = base.jenjangCode.ifBlank { currentUser.jenjang.code },
            kota = teacherProfile.kota,
            academicYear = teacherProfile.tahunAjaran,
            subjectsTaught = base.subjectsTaught.ifEmpty { teacherProfile.resolvedSubjects() },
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
        // Responsive Top Header Bar (zero text clipping)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = "Portofolio Digital Guru",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2
                )
                Text(
                    text = "CV, Karya & Administrasi Pembelajaran",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            FilledTonalButton(
                onClick = { persistPortfolio() },
                enabled = !isSaving && !isLoading,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("portfolio_top_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Simpan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Responsive 3-Tab Switcher (Stacked Icon + Centered Label — never clips on narrow phones!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(0, "Link & QR", Icons.Rounded.QrCode2),
                Triple(1, "Biodata & CV", Icons.Rounded.Person),
                Triple(2, "Administrasi", Icons.Rounded.Description)
            ).forEach { (idx, label, icon) ->
                val selected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedTab = idx }
                        .testTag("portfolio_tab_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp
                            ),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2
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
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 32.dp),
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
                                text = "Atur nama link pribadi Anda (misal: dsakuguru-budi). Kepala sekolah atau pengawas cukup klik link ini tanpa login.",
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
                                        text = fullUrl.ifBlank { "Alamat Web Dasar belum terdeteksi — atur di tab Biodata & CV." },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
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
                                    Text(
                                        text = "Buat Link Pendek Otomatis (Gratis)",
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = config.customShortUrl,
                                onValueChange = { config = config.copy(customShortUrl = it.trim()) },
                                label = { Text("Link Pendek Aktif (is.gd / s.id)") },
                                placeholder = { Text("https://is.gd/dsakuguru_budi atau https://s.id/...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_shorturl_input")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Responsive Action Buttons (never clipped on narrow screens!)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val compact = maxWidth < 360.dp
                                val btnPad = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                if (compact) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (shareableUrl.isBlank()) onNotify("Link belum tersedia.")
                                                    else {
                                                        copyToClipboard(context, shareableUrl)
                                                        onNotify("Link disalin: $shareableUrl")
                                                    }
                                                },
                                                contentPadding = btnPad,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("portfolio_copy_link_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Salin Link", fontSize = 13.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { openInBrowser(context, shareableUrl, onNotify) },
                                                contentPadding = btnPad,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("portfolio_open_web_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Buka Web", fontSize = 13.sp)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                if (shareableUrl.isBlank()) onNotify("Link belum tersedia.")
                                                else sharePortfolioLinkText(context, liveConfig, shareableUrl)
                                            },
                                            contentPadding = btnPad,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("portfolio_share_wa_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Bagikan Link ke WhatsApp", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (shareableUrl.isBlank()) onNotify("Link belum tersedia.")
                                                else {
                                                    copyToClipboard(context, shareableUrl)
                                                    onNotify("Link disalin: $shareableUrl")
                                                }
                                            },
                                            contentPadding = btnPad,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("portfolio_copy_link_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Salin", fontSize = 12.5.sp)
                                        }
                                        Button(
                                            onClick = {
                                                if (shareableUrl.isBlank()) onNotify("Link belum tersedia.")
                                                else sharePortfolioLinkText(context, liveConfig, shareableUrl)
                                            },
                                            contentPadding = btnPad,
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .heightIn(min = 48.dp)
                                                .testTag("portfolio_share_wa_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Kirim WA", fontSize = 12.5.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { openInBrowser(context, shareableUrl, onNotify) },
                                            contentPadding = btnPad,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("portfolio_open_web_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Buka", fontSize = 12.5.sp)
                                        }
                                    }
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
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("portfolio_export_qr_png_button")
                            ) {
                                if (isExportingQr) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Menyiapkan Poster QR...")
                                } else {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cetak Kartu QR PNG & Share WA", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    if (isPrintingPdf) return@OutlinedButton
                                    val activeDocs = if (liveConfig.shareAllDocuments) {
                                        savedDocuments
                                    } else {
                                        savedDocuments.filter { liveConfig.selectedDocumentIds.contains(it.id) }
                                    }
                                    scope.launch {
                                        isPrintingPdf = true
                                        val res = withContext(Dispatchers.IO) {
                                            PortfolioCvPdfExporter.generateCvPdfFile(
                                                context = context,
                                                config = liveConfig,
                                                activeDocuments = activeDocs,
                                                shareUrl = shareableUrl
                                            )
                                        }
                                        res.onSuccess { pdfFile ->
                                            runCatching {
                                                PortfolioCvPdfExporter.launchPrintOrShare(
                                                    context = context,
                                                    pdfFile = pdfFile,
                                                    teacherName = liveConfig.fullName
                                                )
                                            }.onFailure { err ->
                                                onNotify("Gagal membuka dialog cetak PDF: ${err.message}")
                                            }
                                        }.onFailure { err ->
                                            onNotify("Gagal mencetak PDF: ${err.message}")
                                        }
                                        isPrintingPdf = false
                                    }
                                },
                                enabled = !isPrintingPdf,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("portfolio_print_pdf_button")
                            ) {
                                if (isPrintingPdf) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Menyiapkan PDF...")
                                } else {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cetak PDF", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }

                // TAB 1: BIODATA & CV LENGKAP (Items 1–8 & 10)
                1 -> {
                    item {
                        PortfolioIdentityProfileCard(
                            config = config,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { config = config.copy(photoDataUrl = "") },
                            onUpdateConfig = { config = it }
                        )
                    }

                    // Kontak Person (Email & WhatsApp) right below Identitas & Moto Diri
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Kontak Person (Email & WhatsApp)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = config.contactEmail,
                                onValueChange = { config = config.copy(contactEmail = it) },
                                label = { Text("Email Kontak Person") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_contact_email_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = config.contactWhatsapp,
                                onValueChange = { config = config.copy(contactWhatsapp = it) },
                                label = { Text("Nomor WhatsApp Kontak Person") },
                                placeholder = { Text("0812xxxxxxxx") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_contact_wa_input")
                            )
                        }
                    }

                    // 6. Riwayat Kerja (multi-entry)
                    item {
                        PortfolioDynamicListCard(
                            sectionTitle = "6. Riwayat Kerja",
                            sectionHint = "Input semua riwayat mengajar atau jabatan kerja Anda.",
                            emptyText = "Belum ada riwayat kerja ditambahkan. Ketuk tombol di bawah untuk menambahkan.",
                            addButtonLabel = "Tambah Riwayat Kerja",
                            titleLabel = "Jabatan / Posisi (cth: Guru Kelas V)",
                            subtitleLabel = "Nama Instansi / Sekolah",
                            periodLabel = "Tahun / Periode (cth: 2018 – Sekarang)",
                            descriptionLabel = "Uraian Tugas / Keterangan (Opsional)",
                            icon = Icons.Rounded.WorkHistory,
                            items = config.workHistory,
                            onItemsChanged = { config = config.copy(workHistory = it) },
                            testTagPrefix = "portfolio_work"
                        )
                    }

                    // 7. Pengalaman Organisasi (multi-entry)
                    item {
                        PortfolioDynamicListCard(
                            sectionTitle = "7. Pengalaman Organisasi",
                            sectionHint = "Input organisasi profesi/komunitas (PGRI, KKG/MGMP, Komunitas Belajar, Pramuka, dll).",
                            emptyText = "Belum ada pengalaman organisasi. Tambahkan semua pengalaman organisasi Anda.",
                            addButtonLabel = "Tambah Pengalaman Organisasi",
                            titleLabel = "Nama Organisasi (cth: KKG Gugus 2 / PGRI)",
                            subtitleLabel = "Jabatan / Peran (cth: Sekretaris / Pengurus)",
                            periodLabel = "Tahun / Periode (cth: 2022 – 2025)",
                            descriptionLabel = "Peran & Kegiatan Utama (Opsional)",
                            icon = Icons.Rounded.Groups,
                            items = config.organizations,
                            onItemsChanged = { config = config.copy(organizations = it) },
                            testTagPrefix = "portfolio_org"
                        )
                    }

                    // 8. Karya & Inovasi (multi-entry)
                    item {
                        PortfolioDynamicListCard(
                            sectionTitle = "8. Karya & Inovasi",
                            sectionHint = "Input buku, artikel, media ajar, PTK, video pembelajaran, atau inovasi kelas Anda.",
                            emptyText = "Belum ada karya & inovasi. Tambahkan semua karya terbaik Anda.",
                            addButtonLabel = "Tambah Karya & Inovasi",
                            titleLabel = "Judul Karya / Inovasi",
                            subtitleLabel = "Jenis / Media (cth: Buku, PTK, Media Ajar Digital)",
                            periodLabel = "Tahun Terbit / Dibuat (cth: 2025)",
                            descriptionLabel = "Deskripsi Singkat / Tautan Karya (Opsional)",
                            icon = Icons.Rounded.Lightbulb,
                            items = config.worksAndInnovations,
                            onItemsChanged = { config = config.copy(worksAndInnovations = it) },
                            testTagPrefix = "portfolio_works"
                        )
                    }

                    // 10. Penghargaan & Prestasi (multi-entry)
                    item {
                        PortfolioDynamicListCard(
                            sectionTitle = "10. Penghargaan & Prestasi",
                            sectionHint = "Input semua penghargaan, juara lomba guru, atau sertifikat apresiasi Anda.",
                            emptyText = "Belum ada penghargaan & prestasi. Ketuk tombol di bawah untuk menambahkan.",
                            addButtonLabel = "Tambah Penghargaan & Prestasi",
                            titleLabel = "Nama Penghargaan / Prestasi",
                            subtitleLabel = "Penyelenggara / Tingkat (cth: Dinas Pendidikan Kab.)",
                            periodLabel = "Tahun (cth: 2024)",
                            descriptionLabel = "Keterangan Tambahan (Opsional)",
                            icon = Icons.Rounded.EmojiEvents,
                            items = config.awardsAndAchievements,
                            onItemsChanged = { config = config.copy(awardsAndAchievements = it) },
                            testTagPrefix = "portfolio_awards"
                        )
                    }

                    // Optional Web Base Override
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Pengaturan Alamat Web (Opsional)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = config.webBaseUrlOverride,
                                onValueChange = { config = config.copy(webBaseUrlOverride = it.trim()) },
                                label = { Text("Override URL Web Dasar (Opsional)") },
                                placeholder = { Text(defaultBaseUrl.ifBlank { "https://username.github.io/dsakuguru" }) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // TAB 2: 9. ADMINISTRASI PEMBELAJARAN & PRIVASI
                2 -> {
                    item {
                        val activeDocCount = if (config.shareAllDocuments) {
                            savedDocuments.size
                        } else {
                            config.selectedDocumentIds.count { id -> savedDocuments.any { it.id == id } }
                        }
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "9. Administrasi Pembelajaran",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        text = "$activeDocCount dari ${savedDocuments.size} dokumen Arsip aktif ditampilkan",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            PortfolioToggleRow(
                                title = "Tampilkan Semua Dokumen di Arsip",
                                subtitle = "Otomatis tampilkan semua perangkat ajar (atau atur satu per satu di bawah)",
                                checked = config.shareAllDocuments,
                                onCheckedChange = { checked ->
                                    config = config.copy(
                                        shareAllDocuments = checked,
                                        selectedDocumentIds = if (checked) {
                                            savedDocuments.map { it.id }
                                        } else if (config.selectedDocumentIds.isEmpty()) {
                                            savedDocuments.map { it.id }
                                        } else {
                                            config.selectedDocumentIds
                                        }
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            if (savedDocuments.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Belum ada perangkat pembelajaran di menu Arsip. Buat dokumen melalui Asisten AI terlebih dahulu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            config = config.copy(
                                                shareAllDocuments = true,
                                                selectedDocumentIds = savedDocuments.map { it.id }
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("portfolio_docs_select_all_button")
                                    ) {
                                        Text("Aktifkan Semua", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            config = config.copy(
                                                shareAllDocuments = false,
                                                selectedDocumentIds = emptyList()
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("portfolio_docs_clear_all_button")
                                    ) {
                                        Text("Nonaktifkan Semua", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Pilih dokumen yang ingin ditampilkan atau dinonaktifkan:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    savedDocuments.forEach { doc ->
                                        val isActive = config.shareAllDocuments || config.selectedDocumentIds.contains(doc.id)
                                        val toggleDoc: () -> Unit = {
                                            val currentActiveIds = if (config.shareAllDocuments) {
                                                savedDocuments.map { it.id }
                                            } else {
                                                config.selectedDocumentIds
                                            }
                                            val nextIds = if (isActive) {
                                                currentActiveIds.filterNot { it == doc.id }
                                            } else {
                                                (currentActiveIds + doc.id).distinct()
                                            }
                                            config = config.copy(
                                                shareAllDocuments = false,
                                                selectedDocumentIds = nextIds
                                            )
                                        }
                                        Surface(
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(onClick = toggleDoc)
                                                .testTag("portfolio_doc_item_${doc.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isActive,
                                                    onCheckedChange = { toggleDoc() }
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = doc.judul,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (isActive) {
                                                            MaterialTheme.colorScheme.onSurface
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                    Text(
                                                        text = "${doc.featureType.shortLabel} • ${doc.mapel} • ${doc.kelas}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = if (isActive) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(999.dp)
                                                ) {
                                                    Text(
                                                        text = if (isActive) "Aktif" else "Nonaktif",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isActive) StatusSuccessFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Rounded.Shield, contentDescription = null, tint = StatusSuccessFg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Privasi Data Siswa Terjaga",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = StatusSuccessFg
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Nama siswa, nilai individu, presensi, dan kontak orang tua TIDAK PERNAH ditampilkan di halaman portofolio publik.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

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
                                        text = "PIN Akses Supervisi (Opsional)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        text = if (config.hasAccessPin) {
                                            "PIN aktif — pengunjung harus memasukkan PIN untuk membuka portofolio."
                                        } else {
                                            "Tanpa PIN — siapa pun pemilik link bisa langsung membuka portofolio."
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
                                        if (pinInput.length < 4) onNotify("PIN minimal 4 angka.")
                                        else {
                                            config = config.copy(accessPinHash = PortfolioSlugHelper.sha256Hex(pinInput))
                                            pinInput = ""
                                            onNotify("PIN dipasang. Klik Simpan agar aktif di halaman publik.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                }
            }

            // Bottom Primary Save Button
            item {
                Button(
                    onClick = { persistPortfolio() },
                    enabled = !isSaving,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("portfolio_bottom_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Menyimpan ke Cloud...")
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (config.isPublished) "Simpan & Publikasikan Portofolio" else "Simpan Perubahan Portofolio",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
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
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "portfolioHeroAlpha"
    )
    val enterOffsetPx = with(LocalDensity.current) { 18.dp.toPx() }
    val enterTranslationY by animateFloatAsState(
        targetValue = if (appeared) 0f else enterOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "portfolioHeroSlide"
    )
    val cardScale by animateFloatAsState(
        targetValue = when {
            !appeared -> 0.96f
            isPressed -> 0.985f
            isHovered -> 1.015f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "portfolioHeroScale"
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (isHovered) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "portfolioHeroBadgeScale"
    )
    val hoverLiftPx = with(LocalDensity.current) { (-3).dp.toPx() }
    val hoverTranslationY by animateFloatAsState(
        targetValue = if (isHovered) hoverLiftPx else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "portfolioHeroHoverLift"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interactionSource = interactionSource)
            .graphicsLayer {
                alpha = enterAlpha
                translationY = enterTranslationY + hoverTranslationY
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(GradHeroStart, GradHeroEnd)))
            .border(
                width = if (isHovered) 1.5.dp else 1.dp,
                color = Color.White.copy(alpha = if (isHovered) 0.36f else 0.14f),
                shape = RoundedCornerShape(22.dp)
            )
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
                            .graphicsLayer {
                                scaleX = badgeScale
                                scaleY = badgeScale
                            }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (isHovered) 0.26f else 0.18f)),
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
                            text = "$documentsCount Administrasi • $journalsCount Jurnal${if (hasAccessPin) " • 🔒 PIN" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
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
                        "Siap diberikan ke Kepala Sekolah / Pengawas sebagai Portofolio & Administrasi Pembelajaran."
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

private fun openInBrowser(context: Context, url: String, onNotify: (String) -> Unit) {
    if (url.isBlank()) {
        onNotify("Link portofolio belum tersedia.")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onNotify("Gagal membuka browser.")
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
        append("Berikut tautan *Portofolio Digital & Administrasi Pembelajaran* saya:\n\n")
        append("👤 Nama: ${config.fullName}\n")
        if (config.schoolName.isNotBlank()) append("🏫 Instansi: ${config.schoolName} (${config.jenjangCode})\n")
        append("🔗 Link Portofolio: $shareUrl")
        append(pinInfo)
        append("\n\nDapat langsung dibuka, dicetak PDF A4, atau diunduh Word (.doc) tanpa perlu login.\nTerima kasih.")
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
