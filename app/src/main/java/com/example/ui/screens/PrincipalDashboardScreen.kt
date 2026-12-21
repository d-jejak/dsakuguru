package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NpsnHelper
import com.example.model.PrincipalTeacherSummary
import com.example.model.SupervisionStatus
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.SchoolNpsnRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrincipalDashboardScreen(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    onBack: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val cleanNpsn = remember(teacherProfile.npsn) { NpsnHelper.normalize(teacherProfile.npsn) }
    val hasValidNpsn = NpsnHelper.isValid(cleanNpsn)

    var teachers by remember { mutableStateOf<List<PrincipalTeacherSummary>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var reviewTarget by remember { mutableStateOf<PrincipalTeacherSummary?>(null) }
    var isSavingReview by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }

    fun refreshSchoolTeachers() {
        if (!hasValidNpsn) {
            teachers = emptyList()
            errorMessage = null
            return
        }
        scope.launch {
            isLoading = true
            errorMessage = null
            val res = SchoolNpsnRepository.loadTeachersForSchoolNpsn(context, cleanNpsn)
            res.onSuccess { data ->
                teachers = data.teachers
            }.onFailure { err ->
                errorMessage = err.message ?: "Gagal memuat data guru satu sekolah."
            }
            isLoading = false
        }
    }

    LaunchedEffect(cleanNpsn) {
        appeared = true
        refreshSchoolTeachers()
    }

    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(380),
        label = "principalHeroAlpha"
    )
    val enterOffsetPx = with(LocalDensity.current) { 16.dp.toPx() }
    val enterY by animateFloatAsState(
        targetValue = if (appeared) 0f else enterOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "principalHeroSlide"
    )

    val filteredTeachers = remember(teachers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) teachers
        else teachers.filter { t ->
            t.fullName.lowercase().contains(q) ||
                t.nip.lowercase().contains(q) ||
                t.subjectsSummary.lowercase().contains(q)
        }
    }

    val publishedCount = remember(teachers) { teachers.count { it.portfolioPublished } }
    val totalDocsCount = remember(teachers) { teachers.sumOf { it.documentsCount } }
    val approvedCount = remember(teachers) {
        teachers.count { it.supervision?.status == SupervisionStatus.DISETUJUI }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftIconCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    modifier = Modifier.testTag("principal_back_button")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dashboard Kepala Sekolah",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Supervisi portofolio & kesiapan perangkat guru satu sekolah",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasValidNpsn) {
                    SoftIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang data sekolah",
                        onClick = { refreshSchoolTeachers() },
                        modifier = Modifier.testTag("principal_refresh_button")
                    )
                }
            }
        }

        // Hero Banner scoped strictly to NPSN
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = enterAlpha
                        translationY = enterY
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(GradHeroStart, GradHeroEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacherProfile.namaSekolah.ifBlank { currentUser.schoolName.ifBlank { "Satuan Pendidikan" } },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hasValidNpsn) "NPSN: $cleanNpsn • Ruang Sekolah Terisolasi" else "NPSN belum diisi",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = GoldAccent
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Hanya menampilkan guru dengan NPSN yang sama. Data pribadi siswa & nilai individu tidak ditampilkan.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }
        }

        // Empty State if Principal hasn't configured 8-digit NPSN
        if (!hasValidNpsn) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatusWarningFg,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Lengkapi NPSN Sekolah (8 Digit)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Masukkan 8 digit angka NPSN resmi sekolah Anda di menu Profil → Identitas Guru & Sekolah agar daftar guru di sekolah yang Anda pimpin tampil otomatis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenProfileSettings,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("principal_fill_npsn_button")
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Isi NPSN di Profil", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // KPI Row (responsive 2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PrincipalKpiTile("Total Guru", "${teachers.size}", Icons.Rounded.Groups, Modifier.weight(1f))
                        PrincipalKpiTile("Portofolio Publik", "$publishedCount", Icons.Rounded.Language, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PrincipalKpiTile("Total Perangkat", "$totalDocsCount", Icons.Rounded.Description, Modifier.weight(1f))
                        PrincipalKpiTile("Disetujui", "$approvedCount", Icons.Rounded.AssignmentTurnedIn, Modifier.weight(1f))
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama guru, NIP, atau mapel...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("principal_search_input")
                )
            }

            when {
                isLoading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator()
                                Text("Memuat daftar guru NPSN $cleanNpsn...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                errorMessage != null -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusErrorFg
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { refreshSchoolTeachers() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }

                filteredTeachers.isEmpty() -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (teachers.isEmpty()) {
                                        "Belum ada guru terdaftar di NPSN $cleanNpsn"
                                    } else {
                                        "Tidak ada guru yang cocok dengan pencarian \"$searchQuery\""
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (teachers.isEmpty()) {
                                    Text(
                                        text = "Minta Bapak/Ibu Guru di sekolah Anda mengisi NPSN $cleanNpsn di menu Profil → Identitas Guru & Sekolah lalu menekan Simpan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    items(filteredTeachers, key = { it.userId }) { teacher ->
                        PrincipalTeacherCard(
                            teacher = teacher,
                            onOpenPortfolio = { url ->
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }.onFailure {
                                    onNotify("Gagal membuka tautan portofolio.")
                                }
                            },
                            onOpenReview = { reviewTarget = teacher }
                        )
                    }
                }
            }
        }
    }

    reviewTarget?.let { target ->
        PrincipalSupervisionDialog(
            teacher = target,
            isSaving = isSavingReview,
            onDismiss = { if (!isSavingReview) reviewTarget = null },
            onSave = { status, note ->
                scope.launch {
                    isSavingReview = true
                    val res = SchoolNpsnRepository.saveSupervisionReview(
                        principal = currentUser,
                        principalNpsn = cleanNpsn,
                        teacherUserId = target.userId,
                        status = status,
                        note = note
                    )
                    res.onSuccess { saved ->
                        teachers = teachers.map {
                            if (it.userId == target.userId) it.copy(supervision = saved) else it
                        }
                        reviewTarget = null
                        onNotify("Status supervisi ${target.fullName} disimpan (${status.label}).")
                    }.onFailure { err ->
                        onNotify(err.message ?: "Gagal menyimpan catatan supervisi.")
                    }
                    isSavingReview = false
                }
            }
        )
    }
}

@Composable
private fun PrincipalKpiTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    SoftCard(modifier = modifier, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrincipalTeacherCard(
    teacher: PrincipalTeacherSummary,
    onOpenPortfolio: (String) -> Unit,
    onOpenReview: () -> Unit
) {
    val supStatus = teacher.supervision?.status ?: SupervisionStatus.MENUNGGU
    val (badgeBg, badgeFg) = when (supStatus) {
        SupervisionStatus.DISETUJUI -> StatusSuccessBg to StatusSuccessFg
        SupervisionStatus.PERLU_REVISI -> StatusErrorBg to StatusErrorFg
        SupervisionStatus.MENUNGGU -> StatusWarningBg to StatusWarningFg
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("principal_teacher_card_${teacher.userId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = teacher.fullName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(teacher.jenjangCode)
                            if (teacher.nip.isNotBlank() && teacher.nip != "-") append(" • NIP. ${teacher.nip}")
                            if (teacher.subjectsSummary.isNotBlank()) append(" • ${teacher.subjectsSummary}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = supStatus.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniStatChip("📁 ${teacher.documentsCount} Arsip")
                MiniStatChip("🏫 ${teacher.classroomsCount} Kelas")
                MiniStatChip("📓 ${teacher.journalsCount} Jurnal")
                MiniStatChip(if (teacher.portfolioPublished) "🌐 Portofolio Aktif" else "🔒 Portofolio Privat")
            }

            teacher.supervision?.note?.takeIf { it.isNotBlank() }?.let { note ->
                val timeLabel = if (teacher.supervision.updatedAtMs > 0L) {
                    SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(teacher.supervision.updatedAtMs))
                } else ""
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Catatan Supervisi${if (timeLabel.isNotBlank()) " • $timeLabel" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (teacher.portfolioUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenPortfolio(teacher.portfolioUrl) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("principal_open_portfolio_${teacher.userId}")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Portofolio", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Button(
                    onClick = onOpenReview,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("principal_review_${teacher.userId}")
                ) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Supervisi", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrincipalSupervisionDialog(
    teacher: PrincipalTeacherSummary,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (SupervisionStatus, String) -> Unit
) {
    var selectedStatus by remember {
        mutableStateOf(teacher.supervision?.status ?: SupervisionStatus.DISETUJUI)
    }
    var note by remember { mutableStateOf(teacher.supervision?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Supervisi Guru", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = teacher.fullName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Pilih status validasi administrasi & tulis umpan balik singkat untuk guru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupervisionStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            leadingIcon = if (selectedStatus == st) {
                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(st.label, fontSize = 12.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(600) },
                    label = { Text("Catatan / Umpan Balik Kepala Sekolah") },
                    placeholder = { Text("cth: Perangkat ajar lengkap dan rapi. Pertahankan.") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedStatus, note) },
                enabled = !isSaving,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan Supervisi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Batal")
            }
        }
    )
}
