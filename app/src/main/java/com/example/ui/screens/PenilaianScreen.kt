package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Classroom
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.FormativeMode
import com.example.model.KktpLevel
import com.example.model.Student
import com.example.model.StudentSummativeSummary
import com.example.model.SummativeAssessment
import com.example.model.SummativeCategory
import com.example.model.SummativeEntry
import com.example.model.TeacherProfile
import com.example.ui.TeacherSuiteViewModel
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.example.ui.components.EditRaporNarrativeDialog
import com.example.ui.components.ExportRaporNarrativeDialog
import com.example.ui.components.QuickPrintAssessmentDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.components.raporNarrativeSectionItems
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuKelasEnd
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuNilaiEnd
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.util.ExcelReportExporter
import com.example.util.ParentWhatsAppHelper
import com.example.util.RaporNarrativeGenerator
import com.example.util.ReportDeliveryMode
import com.example.util.ReportPdfExporter
import com.example.util.StudentRaporNarrative

private enum class AssessmentMainTab(val label: String) {
    FORMATIF("Formatif"),
    SUMATIF("Sumatif"),
    RAPOR("Deskripsi Rapor")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PenilaianScreen(
    classrooms: List<Classroom>,
    students: List<Student>,
    formativeAssessments: List<FormativeAssessment>,
    formativeEntries: List<FormativeEntry>,
    summativeAssessments: List<SummativeAssessment>,
    summativeEntries: List<SummativeEntry>,
    teacherProfile: TeacherProfile,
    selectedClassroomId: String?,
    onSelectClassroom: (String?) -> Unit,
    onBack: () -> Unit,
    onOpenKelas: () -> Unit,
    onCreateFormative: (String, String, String, String, String, FormativeMode, String) -> Unit,
    onDeleteFormative: (String) -> Unit,
    onSaveFormativeEntry: (String, String, KktpLevel, Int?, String) -> Unit,
    onCreateSummative: (String, String, String, String, SummativeCategory, Int, Int, String) -> Unit,
    onDeleteSummative: (String) -> Unit,
    onSaveSummativeEntry: (String, String, Int, String) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableStateOf(AssessmentMainTab.FORMATIF) }
    var activeFormativeId by remember { mutableStateOf<String?>(null) }
    var activeSummativeId by remember { mutableStateOf<String?>(null) }
    var showCreateFormativeDialog by remember { mutableStateOf(false) }
    var showCreateSummativeDialog by remember { mutableStateOf(false) }
    var showSummativeRecap by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var showRaporExportDialog by remember { mutableStateOf(false) }
    var raporSubjectFilter by remember(selectedClassroomId) { mutableStateOf<String?>(null) }
    var customRaporOverrides by remember(selectedClassroomId, raporSubjectFilter) {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var editingNarrativeItem by remember { mutableStateOf<Pair<StudentRaporNarrative, String>?>(null) }

    BackHandler {
        when {
            activeFormativeId != null -> activeFormativeId = null
            activeSummativeId != null -> activeSummativeId = null
            showSummativeRecap -> showSummativeRecap = false
            else -> onBack()
        }
    }

    val activeClassroomId = selectedClassroomId ?: classrooms.firstOrNull()?.id
    val activeClassroom = classrooms.firstOrNull { it.id == activeClassroomId }
    val classStudents = remember(students, activeClassroomId) {
        if (activeClassroomId == null) emptyList()
        else students.filter { it.classroomId == activeClassroomId }
    }

    // Detail View: Scoring Formative Entries
    val openFormative = formativeAssessments.firstOrNull { it.id == activeFormativeId }
    if (openFormative != null) {
        FormativeScoringDetail(
            assessment = openFormative,
            students = students.filter { it.classroomId == openFormative.classroomId },
            entries = formativeEntries.filter { it.assessmentId == openFormative.id },
            onBack = { activeFormativeId = null },
            onSaveEntry = { studentId, level, optScore, note ->
                onSaveFormativeEntry(openFormative.id, studentId, level, optScore, note)
            },
            modifier = modifier
        )
        return
    }

    // Detail View: Scoring Summative Entries
    val openSummative = summativeAssessments.firstOrNull { it.id == activeSummativeId }
    if (openSummative != null) {
        SummativeScoringDetail(
            assessment = openSummative,
            students = students.filter { it.classroomId == openSummative.classroomId },
            entries = summativeEntries.filter { it.assessmentId == openSummative.id },
            onBack = { activeSummativeId = null },
            onSaveEntry = { studentId, score, desc ->
                onSaveSummativeEntry(openSummative.id, studentId, score, desc)
            },
            modifier = modifier
        )
        return
    }

    val classFormatives = remember(formativeAssessments, activeClassroomId) {
        if (activeClassroomId == null) formativeAssessments
        else formativeAssessments.filter { it.classroomId == activeClassroomId }
    }
    val classSummatives = remember(summativeAssessments, activeClassroomId) {
        if (activeClassroomId == null) summativeAssessments
        else summativeAssessments.filter { it.classroomId == activeClassroomId }
    }

    val summativeSummaries = remember(classStudents, classSummatives, summativeEntries) {
        val metaMap = classSummatives.associateBy { it.id }
        val byStudent = summativeEntries.filter { it.assessmentId in metaMap }.groupBy { it.studentId }
        classStudents.map { st ->
            val list = byStudent[st.id].orEmpty()
            var wSum = 0.0
            var wTotal = 0
            var achieved = 0
            for (e in list) {
                val meta = metaMap[e.assessmentId] ?: continue
                wSum += e.score * meta.weightPercent
                wTotal += meta.weightPercent
                if (e.score >= meta.kktpThreshold) achieved++
            }
            StudentSummativeSummary(
                student = st,
                assessmentCount = list.size,
                weightedAverage = if (wTotal > 0) wSum / wTotal else 0.0,
                achievedCount = achieved
            )
        }
    }

    val availableRaporSubjects = remember(classFormatives, classSummatives) {
        (classSummatives.map { it.subject } + classFormatives.map { it.subject })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    val raporNarratives = remember(
        classStudents,
        classFormatives,
        formativeEntries,
        classSummatives,
        summativeEntries,
        raporSubjectFilter
    ) {
        RaporNarrativeGenerator.generateForClass(
            students = classStudents,
            formativeAssessments = classFormatives,
            formativeEntries = formativeEntries,
            summativeAssessments = classSummatives,
            summativeEntries = summativeEntries,
            subjectFilter = raporSubjectFilter
        )
    }

    val activeRaporSubjectLabel = raporSubjectFilter
        ?: availableRaporSubjects.singleOrNull()
        ?: activeClassroom?.subjectFocus?.takeIf { it.isNotBlank() }
        ?: "Semua Mata Pelajaran"

    val headerAccent = when (activeTab) {
        AssessmentMainTab.FORMATIF -> MenuKelasStart
        AssessmentMainTab.SUMATIF -> MenuNilaiStart
        AssessmentMainTab.RAPOR -> MenuPresensiStart
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        tint = headerAccent,
                        modifier = Modifier.testTag("penilaian_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Penilaian Kurikulum Merdeka",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Asesmen Formatif & Sumatif terpisah dan fleksibel",
                            style = MaterialTheme.typography.bodySmall,
                            color = headerAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (activeClassroom != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftIconCircleButton(
                                icon = Icons.Rounded.Print,
                                contentDescription = "Cetak Laporan Penilaian PDF",
                                onClick = { showPrintDialog = true },
                                tint = MenuNilaiStart,
                                modifier = Modifier.testTag("penilaian_print_report_button")
                            )
                            SoftIconCircleButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Tambah Penilaian",
                                onClick = {
                                    if (activeTab == AssessmentMainTab.FORMATIF) {
                                        showCreateFormativeDialog = true
                                    } else {
                                        showCreateSummativeDialog = true
                                    }
                                },
                                tint = headerAccent,
                                modifier = Modifier.testTag("add_assessment_button")
                            )
                        }
                    }
                }
            }

        // Strict Separation: Formatif vs Sumatif
        item {
            SoftSegmentedControl(
                items = AssessmentMainTab.entries,
                selectedItem = activeTab,
                labelProvider = { it.label },
                onSelect = {
                    activeTab = it
                    showSummativeRecap = false
                }
            )
        }

        // Kurikulum Merdeka Purpose Banner
        item {
            val bannerBg = when (activeTab) {
                AssessmentMainTab.FORMATIF -> MaterialTheme.colorScheme.primaryContainer
                AssessmentMainTab.SUMATIF -> MaterialTheme.colorScheme.secondaryContainer
                AssessmentMainTab.RAPOR -> StatusSuccessBg
            }
            val bannerIcon = when (activeTab) {
                AssessmentMainTab.FORMATIF -> Icons.Rounded.Psychology
                AssessmentMainTab.SUMATIF -> Icons.Rounded.Info
                AssessmentMainTab.RAPOR -> Icons.Rounded.AutoAwesome
            }
            val bannerTint = when (activeTab) {
                AssessmentMainTab.FORMATIF -> MaterialTheme.colorScheme.primary
                AssessmentMainTab.SUMATIF -> GoldAccent
                AssessmentMainTab.RAPOR -> StatusSuccessFg
            }
            Surface(
                color = bannerBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = bannerIcon,
                        contentDescription = null,
                        tint = bannerTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when (activeTab) {
                                AssessmentMainTab.FORMATIF -> "Asesmen Formatif (Assessment for/as Learning)"
                                AssessmentMainTab.SUMATIF -> "Asesmen Sumatif (Assessment of Learning)"
                                AssessmentMainTab.RAPOR -> "Deskripsi Capaian Kompetensi Rapor Otomatis"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (activeTab) {
                                AssessmentMainTab.FORMATIF ->
                                    "Untuk memantau proses belajar & memberi umpan balik perbaikan (rubrik KKTP BB/MB/BSH/SB, observasi, atau kuis). Terpisah dari nilai rapor."
                                AssessmentMainTab.SUMATIF ->
                                    "Mengukur ketercapaian TP akhir lingkup materi (SLM), STS, SAS, atau proyek sebagai dasar pengolahan nilai rapor."
                                AssessmentMainTab.RAPOR ->
                                    "Menyusun narasi capaian tertinggi & bimbingan Kurikulum Merdeka secara otomatis dari nilai Formatif + Sumatif Anda — 100% offline & siap salin ke e-Rapor."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (classrooms.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Grading, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Buat Kelas & Siswa Terlebih Dahulu", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(14.dp))
                        SoftGlowingPillButton(text = "Kelola Kelas", icon = Icons.Rounded.Add, onClick = onOpenKelas)
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classrooms, key = { it.id }) { room ->
                        FilterChip(
                            selected = activeClassroomId == room.id,
                            onClick = { onSelectClassroom(room.id) },
                            label = { Text("Kelas ${room.name}") }
                        )
                    }
                }
            }

            if (activeTab == AssessmentMainTab.FORMATIF) {
                if (classFormatives.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text("Belum Ada Asesmen Formatif", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Buat asesmen formatif untuk mencatat perkembangan KKTP & umpan balik siswa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                SoftGlowingPillButton(
                                    text = "Buat Asesmen Formatif",
                                    icon = Icons.Rounded.Add,
                                    onClick = { showCreateFormativeDialog = true }
                                )
                            }
                        }
                    }
                } else {
                    items(classFormatives, key = { it.id }) { item ->
                        val gradedCount = formativeEntries.count { it.assessmentId == item.id }
                        SoftCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { activeFormativeId = item.id },
                            contentPadding = 16.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "${item.mode.label} • ${item.dateIso}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${item.subject} • TP: ${item.learningObjective}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Dinilai: $gradedCount / ${classStudents.size} siswa • Ketuk untuk input",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteFormative(item.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Formatif")
                                }
                            }
                        }
                    }
                }
            } else if (activeTab == AssessmentMainTab.RAPOR) {
                raporNarrativeSectionItems(
                    activeClassroom = activeClassroom,
                    availableSubjects = availableRaporSubjects,
                    selectedSubjectFilter = raporSubjectFilter,
                    onSelectSubjectFilter = { raporSubjectFilter = it },
                    narratives = raporNarratives,
                    customNarratives = customRaporOverrides,
                    onCopyNarrative = { item, text ->
                        clipboard.setText(AnnotatedString(text))
                        onNotify("Deskripsi rapor ${item.student.fullName} disalin ke papan klip.")
                    },
                    onEditNarrative = { item, text ->
                        editingNarrativeItem = item to text
                    },
                    onShareWhatsApp = { item, text ->
                        val msg = ParentWhatsAppHelper.buildRaporShareMessage(
                            student = item.student,
                            classroomName = activeClassroom?.name ?: "-",
                            teacherProfile = teacherProfile,
                            subjectLabel = activeRaporSubjectLabel,
                            finalScoreText = if (item.summativeCount == 0) "-" else "${item.roundedScore}",
                            predikat = item.predikat,
                            narrative = text
                        )
                        ParentWhatsAppHelper.openWhatsApp(context, item.student.parentPhone, msg)
                            .onFailure { err ->
                                onNotify(err.message ?: "Isi nomor WhatsApp orang tua di menu Data Siswa terlebih dahulu.")
                            }
                    },
                    onOpenExportDialog = { showRaporExportDialog = true }
                )
            } else {
                // SUMATIF TAB
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { showSummativeRecap = !showSummativeRecap },
                            shape = RoundedCornerShape(50),
                            color = MenuNilaiStart.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, MenuNilaiStart.copy(alpha = 0.34f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Grading,
                                    contentDescription = null,
                                    tint = MenuNilaiStart,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (showSummativeRecap) "Lihat Daftar Sumatif" else "Rekap Nilai Rapor",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MenuNilaiStart,
                                    maxLines = 1
                                )
                            }
                        }

                        SoftGlowingPillButton(
                            text = "Tambah Sumatif",
                            icon = Icons.Rounded.Add,
                            gradientStart = MenuNilaiStart,
                            gradientEnd = MenuNilaiEnd,
                            onClick = { showCreateSummativeDialog = true }
                        )
                    }
                }

                if (showSummativeRecap) {
                    items(summativeSummaries, key = { it.student.id }) { sum ->
                        val avgInt = sum.weightedAverage.toInt()
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sum.student.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${sum.assessmentCount} nilai sumatif • ${sum.achievedCount} tuntas KKTP",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (avgInt >= 75) StatusSuccessBg else StatusWarningBg,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (sum.assessmentCount == 0) "-" else String.format("%.1f", sum.weightedAverage),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (avgInt >= 75) StatusSuccessFg else StatusWarningFg
                                        )
                                        Text("Rapor", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else if (classSummatives.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text("Belum Ada Asesmen Sumatif", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Buat Sumatif Lingkup Materi (SLM), STS, SAS, atau Proyek dengan KKTP & bobot fleksibel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(classSummatives, key = { it.id }) { item ->
                        val entriesFor = summativeEntries.filter { it.assessmentId == item.id }
                        val avg = if (entriesFor.isEmpty()) null else entriesFor.map { it.score }.average()
                        SoftCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { activeSummativeId = item.id },
                            contentPadding = 16.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = item.category.shortLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = GoldAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = "KKTP ${item.kktpThreshold} • Bobot ${item.weightPercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${item.subject} • ${item.dateIso}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (avg != null) {
                                            "Dinilai: ${entriesFor.size}/${classStudents.size} • Rata-rata: ${String.format("%.1f", avg)}"
                                        } else {
                                            "Belum dinilai • Ketuk untuk input nilai siswa"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteSummative(item.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Sumatif")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showCreateFormativeDialog && activeClassroom != null) {
        CreateFormativeDialog(
            classroom = activeClassroom,
            onDismiss = { showCreateFormativeDialog = false },
            onConfirm = { subject, title, tp, mode, date ->
                onCreateFormative(activeClassroom.id, activeClassroom.name, subject, title, tp, mode, date)
                showCreateFormativeDialog = false
            }
        )
    }

    if (showCreateSummativeDialog && activeClassroom != null) {
        CreateSummativeDialog(
            classroom = activeClassroom,
            onDismiss = { showCreateSummativeDialog = false },
            onConfirm = { subject, title, cat, kktp, weight, date ->
                onCreateSummative(activeClassroom.id, activeClassroom.name, subject, title, cat, kktp, weight, date)
                showCreateSummativeDialog = false
            }
        )
    }

    if (showPrintDialog) {
        QuickPrintAssessmentDialog(
            classrooms = classrooms,
            students = students,
            formativeAssessments = formativeAssessments,
            formativeEntries = formativeEntries,
            summativeAssessments = summativeAssessments,
            summativeEntries = summativeEntries,
            teacherProfile = teacherProfile,
            initialClassroomId = activeClassroomId,
            onDismiss = { showPrintDialog = false },
            onNotify = onNotify
        )
    }

    editingNarrativeItem?.let { (item, currentText) ->
        EditRaporNarrativeDialog(
            studentName = item.student.fullName,
            initialText = currentText,
            autoGeneratedText = item.combinedNarrative,
            onDismiss = { editingNarrativeItem = null },
            onResetAuto = {
                customRaporOverrides = customRaporOverrides - item.student.id
                editingNarrativeItem = null
                onNotify("Narasi ${item.student.fullName} dikembalikan ke otomatis.")
            },
            onSave = { updated ->
                if (updated.isBlank() || updated == item.combinedNarrative) {
                    customRaporOverrides = customRaporOverrides - item.student.id
                } else {
                    customRaporOverrides = customRaporOverrides + (item.student.id to updated)
                }
                editingNarrativeItem = null
                onNotify("Deskripsi rapor ${item.student.fullName} diperbarui.")
            }
        )
    }

    if (showRaporExportDialog && activeClassroom != null) {
        ExportRaporNarrativeDialog(
            classroomName = activeClassroom.name,
            subjectLabel = activeRaporSubjectLabel,
            studentCount = raporNarratives.size,
            onDismiss = { showRaporExportDialog = false },
            onPrintPdf = {
                showRaporExportDialog = false
                ReportPdfExporter.exportRaporNarrativePdf(
                    context = context,
                    classroom = activeClassroom,
                    narratives = raporNarratives,
                    customTextOverrides = customRaporOverrides,
                    subjectLabel = activeRaporSubjectLabel,
                    profile = teacherProfile,
                    deliveryMode = ReportDeliveryMode.PRINT_PREVIEW
                ).onFailure { onNotify("Gagal mencetak PDF deskripsi rapor: ${it.message}") }
            },
            onSharePdf = {
                showRaporExportDialog = false
                ReportPdfExporter.exportRaporNarrativePdf(
                    context = context,
                    classroom = activeClassroom,
                    narratives = raporNarratives,
                    customTextOverrides = customRaporOverrides,
                    subjectLabel = activeRaporSubjectLabel,
                    profile = teacherProfile,
                    deliveryMode = ReportDeliveryMode.SHARE_PDF
                ).onFailure { onNotify("Gagal membagikan PDF deskripsi rapor: ${it.message}") }
            },
            onExportExcel = {
                showRaporExportDialog = false
                ExcelReportExporter.exportRaporNarrativeExcel(
                    context = context,
                    classroom = activeClassroom,
                    narratives = raporNarratives,
                    customTextOverrides = customRaporOverrides,
                    subjectLabel = activeRaporSubjectLabel,
                    profile = teacherProfile
                ).onFailure { onNotify("Gagal mengekspor Excel deskripsi rapor: ${it.message}") }
            }
        )
    }
}

@Composable
private fun FormativeScoringDetail(
    assessment: FormativeAssessment,
    students: List<Student>,
    entries: List<FormativeEntry>,
    onBack: () -> Unit,
    onSaveEntry: (String, KktpLevel, Int?, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entryMap = remember(entries) { entries.associateBy { it.studentId } }
    var feedbackStudent by remember { mutableStateOf<Student?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                SoftIconCircleButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(assessment.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                    Text(
                        text = "Formatif • ${assessment.subject} (Kls ${assessment.classroomName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(students, key = { it.id }) { student ->
            val current = entryMap[student.id]
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = current?.level?.label ?: "Ketuk level capaian KKTP di bawah",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KktpLevel.entries.forEach { lvl ->
                        val selected = current?.level == lvl
                        val activeBg = when (lvl) {
                            KktpLevel.BELUM_BERKEMBANG -> MenuNilaiStart
                            KktpLevel.MULAI_BERKEMBANG -> GoldAccent
                            KktpLevel.BERKEMBANG_HARAPAN -> MenuKelasStart
                            KktpLevel.SANGAT_BERKEMBANG -> MenuPresensiStart
                        }
                        val shortCaption = when (lvl) {
                            KktpLevel.BELUM_BERKEMBANG -> "Belum"
                            KktpLevel.MULAI_BERKEMBANG -> "Mulai"
                            KktpLevel.BERKEMBANG_HARAPAN -> "Sesuai"
                            KktpLevel.SANGAT_BERKEMBANG -> "Sangat"
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) activeBg else activeBg.copy(alpha = 0.11f))
                                .border(
                                    BorderStroke(
                                        width = if (selected) 0.dp else 1.dp,
                                        color = activeBg.copy(alpha = 0.28f)
                                    ),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSaveEntry(student.id, lvl, current?.optionalScore, current?.feedbackNote.orEmpty())
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = lvl.shortCode,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (selected) Color.White else activeBg
                                )
                                Text(
                                    text = shortCaption,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White.copy(alpha = 0.9f) else activeBg.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = { feedbackStudent = student },
                    shape = RoundedCornerShape(50),
                    color = MenuKelasStart.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, MenuKelasStart.copy(alpha = 0.26f)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (current?.feedbackNote.isNullOrBlank()) "+ Tambah Catatan Umpan Balik" else "Edit Catatan Umpan Balik",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MenuKelasStart
                        )
                    }
                }
                if (!current?.feedbackNote.isNullOrBlank() || current?.optionalScore != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val scoreLabel = current?.optionalScore?.let { "Skor Latihan: $it • " }.orEmpty()
                    Text(
                        text = "$scoreLabel${current?.feedbackNote.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MenuKelasStart
                    )
                }
            }
        }
    }

    val editingStudent = feedbackStudent
    if (editingStudent != null) {
        val cur = entryMap[editingStudent.id]
        var note by remember { mutableStateOf(cur?.feedbackNote ?: "") }
        var optScore by remember { mutableStateOf(cur?.optionalScore?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { feedbackStudent = null },
            title = { Text("Umpan Balik — ${editingStudent.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = optScore,
                        onValueChange = { optScore = it.filter(Char::isDigit).take(3) },
                        label = { Text("Skor Latihan Opsional (0-100)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Umpan Balik & Tindak Lanjut") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEntry(
                            editingStudent.id,
                            cur?.level ?: KktpLevel.BERKEMBANG_HARAPAN,
                            optScore.toIntOrNull(),
                            note
                        )
                        feedbackStudent = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { feedbackStudent = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun SummativeScoringDetail(
    assessment: SummativeAssessment,
    students: List<Student>,
    entries: List<SummativeEntry>,
    onBack: () -> Unit,
    onSaveEntry: (String, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entryMap = remember(entries) { entries.associateBy { it.studentId } }
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                SoftIconCircleButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(assessment.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                    Text(
                        text = "${assessment.category.label} • KKTP ${assessment.kktpThreshold} • Bobot ${assessment.weightPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(students, key = { it.id }) { student ->
            val current = entryMap[student.id]
            val achieved = current != null && current.score >= assessment.kktpThreshold
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { editingStudent = student },
                contentPadding = 14.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = when {
                                current == null -> "Ketuk untuk input nilai sumatif"
                                achieved -> "Tercapai KKTP"
                                else -> "Perlu Bimbingan (< ${assessment.kktpThreshold})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                current == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                achieved -> StatusSuccessFg
                                else -> StatusErrorFg
                            }
                        )
                        if (!current?.descriptionNote.isNullOrBlank()) {
                            Text(
                                text = current?.descriptionNote.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = when {
                            current == null -> MaterialTheme.colorScheme.surfaceVariant
                            achieved -> StatusSuccessBg
                            else -> StatusErrorBg
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = current?.score?.toString() ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = when {
                                current == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                achieved -> StatusSuccessFg
                                else -> StatusErrorFg
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    val target = editingStudent
    if (target != null) {
        val cur = entryMap[target.id]
        var scoreText by remember { mutableStateOf(cur?.score?.toString() ?: "") }
        var desc by remember { mutableStateOf(cur?.descriptionNote ?: "") }
        AlertDialog(
            onDismissRequest = { editingStudent = null },
            title = { Text("Nilai Sumatif — ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Nilai Sumatif (0 - 100)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Deskripsi Capaian Rapor (Opsional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = scoreText.toIntOrNull() ?: return@Button
                        onSaveEntry(target.id, parsed, desc)
                        editingStudent = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingStudent = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun CreateFormativeDialog(
    classroom: Classroom,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, FormativeMode, String) -> Unit
) {
    var subject by remember { mutableStateOf(classroom.subjectFocus) }
    var title by remember { mutableStateOf("") }
    var tp by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(FormativeMode.RUBRIK_KKTP) }
    var date by remember { mutableStateOf(TeacherSuiteViewModel.todayIso()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Asesmen Formatif") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Aktivitas Formatif") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tp, onValueChange = { tp = it }, label = { Text("Tujuan Pembelajaran (TP)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FormativeMode.entries) { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onConfirm(subject, title, tp, mode, date) }) { Text("Buat") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun CreateSummativeDialog(
    classroom: Classroom,
    onDismiss: () -> Unit,
    onConfirm: (String, String, SummativeCategory, Int, Int, String) -> Unit
) {
    var subject by remember { mutableStateOf(classroom.subjectFocus) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SummativeCategory.LINGKUP_MATERI) }
    var kktp by remember { mutableStateOf("75") }
    var weight by remember { mutableStateOf("25") }
    var date by remember { mutableStateOf(TeacherSuiteViewModel.todayIso()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Asesmen Sumatif") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Sumatif (cth: SLM Bab 2)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SummativeCategory.entries) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.shortLabel) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kktp, onValueChange = { kktp = it.filter(Char::isDigit).take(3) }, label = { Text("KKTP") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weight, onValueChange = { weight = it.filter(Char::isDigit).take(3) }, label = { Text("Bobot %") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(subject, title, category, kktp.toIntOrNull() ?: 75, weight.toIntOrNull() ?: 25, date)
                }
            ) { Text("Buat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
