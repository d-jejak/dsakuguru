package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.KktpLevel
import com.example.model.Student
import com.example.model.StudentAttendanceRecap
import com.example.model.SummativeAssessment
import com.example.model.SummativeEntry
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class ReportDeliveryMode {
    PRINT_PREVIEW,
    SHARE_PDF
}

/**
 * Generates print-ready A4 PDF reports for Attendance (Presensi) and Kurikulum Merdeka
 * Assessments (Penilaian Formatif & Sumatif) with official school header and signature block.
 */
object ReportPdfExporter {

    private fun findActivity(context: Context): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(42).ifBlank { "laporan" }

    private fun formatDateId(): String =
        SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())

    private fun deliverPdf(
        context: Context,
        pdfFile: File,
        jobTitle: String,
        deliveryMode: ReportDeliveryMode
    ) {
        if (deliveryMode == ReportDeliveryMode.PRINT_PREVIEW) {
            val activity = findActivity(context)
            val printManager = activity?.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager != null) {
                val adapter = PdfFilePrintAdapter(pdfFile, jobTitle)
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobTitle, adapter, attrs)
                return
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, jobTitle)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Cetak / Bagikan Laporan PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Exports a formatted A4 Attendance Recap Report (Laporan Rekap Presensi Siswa).
     */
    fun exportAttendanceReportPdf(
        context: Context,
        classroom: Classroom,
        students: List<Student>,
        attendanceRecords: List<AttendanceRecord>,
        periodLabel: String,
        monthPrefixOrNull: String?,
        profile: TeacherProfile,
        deliveryMode: ReportDeliveryMode = ReportDeliveryMode.PRINT_PREVIEW
    ): Result<File> {
        return runCatching {
            val scopedRecords = attendanceRecords.filter { rec ->
                rec.classroomId == classroom.id &&
                    (monthPrefixOrNull == null || rec.dateIso.startsWith(monthPrefixOrNull))
            }
            val groupedByStudent = scopedRecords.groupBy { it.studentId }
            val classStudents = students
                .filter { it.classroomId == classroom.id }
                .sortedBy { it.fullName.lowercase() }

            val recaps = classStudents.map { student ->
                val list = groupedByStudent[student.id].orEmpty()
                StudentAttendanceRecap(
                    student = student,
                    hadir = list.count { it.status == AttendanceStatus.HADIR },
                    sakit = list.count { it.status == AttendanceStatus.SAKIT },
                    izin = list.count { it.status == AttendanceStatus.IZIN },
                    alpa = list.count { it.status == AttendanceStatus.ALPA }
                )
            }

            val totalHadir = recaps.sumOf { it.hadir }
            val totalSakit = recaps.sumOf { it.sakit }
            val totalIzin = recaps.sumOf { it.izin }
            val totalAlpa = recaps.sumOf { it.alpa }
            val grandTotal = totalHadir + totalSakit + totalIzin + totalAlpa
            val avgPercent = if (grandTotal == 0) 0 else ((totalHadir * 100f) / grandTotal).roundToInt()

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(
                exportDir,
                "Laporan_Presensi_${sanitizeFileName(classroom.name)}_${System.currentTimeMillis() % 10000}.pdf"
            )

            val writer = A4PdfBuilder(
                schoolName = profile.namaSekolah.ifBlank { "SATUAN PENDIDIKAN" },
                reportTitle = "LAPORAN REKAP PRESENSI SISWA",
                reportSubtitle = "${classroom.name} (${classroom.jenjang.label}) • Periode: $periodLabel"
            )

            writer.drawMetadataTable(
                listOf(
                    listOf("Satuan Pendidikan", profile.namaSekolah.ifBlank { "-" }),
                    listOf("Kelas / Tingkat", "${classroom.name} (${classroom.gradeLevel})"),
                    listOf("Mata Pelajaran / Fokus", classroom.subjectFocus.ifBlank { "-" }),
                    listOf("Tahun Ajaran / Periode", "${classroom.academicYear} • $periodLabel"),
                    listOf("Guru / Wali Kelas", classroom.homeroomTeacher.ifBlank { profile.namaGuru }),
                    listOf("Jumlah Siswa", "${classStudents.size} Siswa (Rata-rata Hadir: $avgPercent%)")
                )
            )

            writer.drawSummaryStrip(
                listOf(
                    "Total Hadir" to "$totalHadir",
                    "Sakit" to "$totalSakit",
                    "Izin" to "$totalIzin",
                    "Alpa" to "$totalAlpa",
                    "Persentase" to "$avgPercent%"
                )
            )

            val headers = listOf("No", "Nama Lengkap Siswa", "NISN", "L/P", "H", "S", "I", "A", "% Hadir")
            val widths = listOf(28f, 185f, 80f, 30f, 34f, 34f, 34f, 34f, 52f)
            val rows = if (recaps.isEmpty()) {
                listOf(listOf("-", "Belum ada data siswa di kelas ini.", "-", "-", "0", "0", "0", "0", "0%"))
            } else {
                recaps.mapIndexed { idx, r ->
                    listOf(
                        "${idx + 1}",
                        r.student.fullName,
                        r.student.nisn.ifBlank { "-" },
                        r.student.gender,
                        "${r.hadir}",
                        "${r.sakit}",
                        "${r.izin}",
                        "${r.alpa}",
                        "${r.attendancePercent}%"
                    )
                } + listOf(
                    listOf(
                        "",
                        "TOTAL KESELURUHAN",
                        "${recaps.size} Siswa",
                        "",
                        "$totalHadir",
                        "$totalSakit",
                        "$totalIzin",
                        "$totalAlpa",
                        "$avgPercent%"
                    )
                )
            }

            writer.drawSectionHeading("Daftar Kehadiran Siswa")
            writer.drawBorderedTable(
                headers = headers,
                rows = rows,
                colWidths = widths,
                highlightLastRow = recaps.isNotEmpty()
            )

            writer.drawSignatureBlock(
                city = profile.kota.ifBlank { "Indonesia" },
                dateText = formatDateId(),
                principalName = profile.kepalaSekolah.ifBlank { "Kepala Sekolah" },
                principalNip = profile.nipKepalaSekolah.ifBlank { "-" },
                teacherRole = "Guru / Wali Kelas",
                teacherName = profile.namaGuru.ifBlank { classroom.homeroomTeacher },
                teacherNip = profile.nipGuru.ifBlank { "-" }
            )

            writer.finishToFile(pdfFile)
            deliverPdf(
                context = context,
                pdfFile = pdfFile,
                jobTitle = "Laporan Presensi ${classroom.name} ($periodLabel)",
                deliveryMode = deliveryMode
            )
            pdfFile
        }
    }

    /**
     * Exports a formatted A4 Kurikulum Merdeka Assessment Report (Sumatif Rapor & Formatif KKTP).
     */
    fun exportAssessmentReportPdf(
        context: Context,
        classroom: Classroom,
        students: List<Student>,
        formativeAssessments: List<FormativeAssessment>,
        formativeEntries: List<FormativeEntry>,
        summativeAssessments: List<SummativeAssessment>,
        summativeEntries: List<SummativeEntry>,
        profile: TeacherProfile,
        deliveryMode: ReportDeliveryMode = ReportDeliveryMode.PRINT_PREVIEW
    ): Result<File> {
        return runCatching {
            val classStudents = students
                .filter { it.classroomId == classroom.id }
                .sortedBy { it.fullName.lowercase() }

            val classSummative = summativeAssessments.filter { it.classroomId == classroom.id }
            val sumMap = classSummative.associateBy { it.id }
            val sumEntriesByStudent = summativeEntries
                .filter { it.assessmentId in sumMap }
                .groupBy { it.studentId }

            val classFormative = formativeAssessments.filter { it.classroomId == classroom.id }
            val formIds = classFormative.mapTo(HashSet()) { it.id }
            val formEntriesByStudent = formativeEntries
                .filter { it.assessmentId in formIds }
                .groupBy { it.studentId }

            var totalAvgSum = 0.0
            var gradedStudentsCount = 0
            var tuntasStudentsCount = 0

            val summativeRows = classStudents.mapIndexed { idx, student ->
                val entries = sumEntriesByStudent[student.id].orEmpty()
                var weightedSum = 0.0
                var totalWeight = 0
                var achieved = 0
                for (e in entries) {
                    val meta = sumMap[e.assessmentId] ?: continue
                    weightedSum += e.score * meta.weightPercent
                    totalWeight += meta.weightPercent
                    if (e.score >= meta.kktpThreshold) achieved++
                }
                val avg = if (totalWeight > 0) weightedSum / totalWeight else 0.0
                val rounded = avg.roundToInt()
                if (entries.isNotEmpty()) {
                    totalAvgSum += avg
                    gradedStudentsCount++
                    if (achieved == entries.size) tuntasStudentsCount++
                }
                val predikat = when {
                    entries.isEmpty() -> "Belum Dinilai"
                    rounded >= 90 -> "Sangat Baik (SB)"
                    rounded >= 80 -> "Baik (B)"
                    rounded >= 70 -> "Cukup (C)"
                    else -> "Perlu Bimbingan"
                }
                listOf(
                    "${idx + 1}",
                    student.fullName,
                    student.nisn.ifBlank { "-" },
                    "${entries.size}/${classSummative.size}",
                    "$achieved/${entries.size}",
                    if (entries.isEmpty()) "-" else "$rounded",
                    predikat
                )
            }

            val classAvg = if (gradedStudentsCount > 0) (totalAvgSum / gradedStudentsCount).roundToInt() else 0

            val formativeRows = classStudents.mapIndexed { idx, student ->
                val entries = formEntriesByStudent[student.id].orEmpty()
                val sb = entries.count { it.level == KktpLevel.SANGAT_BERKEMBANG }
                val bsh = entries.count { it.level == KktpLevel.BERKEMBANG_HARAPAN }
                val mb = entries.count { it.level == KktpLevel.MULAI_BERKEMBANG }
                val bb = entries.count { it.level == KktpLevel.BELUM_BERKEMBANG }
                val dominant = when {
                    entries.isEmpty() -> "Belum Dinilai"
                    sb >= bsh && sb >= mb && sb >= bb -> "Sangat Berkembang"
                    bsh >= mb && bsh >= bb -> "Sesuai Harapan"
                    mb >= bb -> "Mulai Berkembang"
                    else -> "Belum Berkembang"
                }
                listOf(
                    "${idx + 1}",
                    student.fullName,
                    "$sb",
                    "$bsh",
                    "$mb",
                    "$bb",
                    dominant
                )
            }

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(
                exportDir,
                "Laporan_Penilaian_${sanitizeFileName(classroom.name)}_${System.currentTimeMillis() % 10000}.pdf"
            )

            val writer = A4PdfBuilder(
                schoolName = profile.namaSekolah.ifBlank { "SATUAN PENDIDIKAN" },
                reportTitle = "LAPORAN PENILAIAN KURIKULUM MERDEKA",
                reportSubtitle = "Rekap Asesmen Sumatif (Rapor) & Formatif (KKTP) • ${classroom.name}"
            )

            writer.drawMetadataTable(
                listOf(
                    listOf("Satuan Pendidikan", profile.namaSekolah.ifBlank { "-" }),
                    listOf("Kelas / Jenjang", "${classroom.name} (${classroom.jenjang.label} - ${classroom.gradeLevel})"),
                    listOf("Mata Pelajaran / Fokus", classroom.subjectFocus.ifBlank { "-" }),
                    listOf("Tahun Ajaran", classroom.academicYear),
                    listOf("Guru Pengampu", profile.namaGuru.ifBlank { classroom.homeroomTeacher }),
                    listOf("Jumlah Asesmen", "${classSummative.size} Sumatif • ${classFormative.size} Formatif")
                )
            )

            writer.drawSummaryStrip(
                listOf(
                    "Jumlah Siswa" to "${classStudents.size}",
                    "Asesmen Sumatif" to "${classSummative.size}",
                    "Asesmen Formatif" to "${classFormative.size}",
                    "Rata-rata Kelas" to if (gradedStudentsCount > 0) "$classAvg" else "-",
                    "Tuntas Semua" to "$tuntasStudentsCount"
                )
            )

            writer.drawSectionHeading("A. Rekap Nilai Sumatif (Olahan Rapor Berbobot)")
            writer.drawBorderedTable(
                headers = listOf("No", "Nama Lengkap Siswa", "NISN", "Jml", "Tuntas", "Rapor", "Predikat / Keterangan"),
                rows = if (summativeRows.isEmpty()) {
                    listOf(listOf("-", "Belum ada data siswa di kelas ini.", "-", "0", "0", "-", "-"))
                } else {
                    summativeRows
                },
                colWidths = listOf(26f, 162f, 74f, 40f, 46f, 45f, 118f)
            )

            writer.drawSectionHeading("B. Rekap Asesmen Formatif (Profil Ketercapaian KKTP)")
            writer.drawBorderedTable(
                headers = listOf("No", "Nama Lengkap Siswa", "SB", "BSH", "MB", "BB", "Capaian Dominan"),
                rows = if (formativeRows.isEmpty()) {
                    listOf(listOf("-", "Belum ada data siswa di kelas ini.", "0", "0", "0", "0", "-"))
                } else {
                    formativeRows
                },
                colWidths = listOf(26f, 200f, 38f, 38f, 38f, 38f, 133f)
            )

            writer.drawSignatureBlock(
                city = profile.kota.ifBlank { "Indonesia" },
                dateText = formatDateId(),
                principalName = profile.kepalaSekolah.ifBlank { "Kepala Sekolah" },
                principalNip = profile.nipKepalaSekolah.ifBlank { "-" },
                teacherRole = "Guru Mata Pelajaran / Wali Kelas",
                teacherName = profile.namaGuru.ifBlank { classroom.homeroomTeacher },
                teacherNip = profile.nipGuru.ifBlank { "-" }
            )

            writer.finishToFile(pdfFile)
            deliverPdf(
                context = context,
                pdfFile = pdfFile,
                jobTitle = "Laporan Penilaian ${classroom.name}",
                deliveryMode = deliveryMode
            )
            pdfFile
        }
    }

    /**
     * Generates a print-ready A4 PDF Teaching Journal Recap (Jurnal Mengajar Bulanan/Semester)
     * with Kop Sekolah, structured table, optional class proof photo thumbnails, and signature block.
     */
    fun exportJournalReportPdf(
        context: Context,
        journals: List<TeachingJournal>,
        periodLabel: String,
        classFilterLabel: String,
        profile: TeacherProfile,
        deliveryMode: ReportDeliveryMode = ReportDeliveryMode.PRINT_PREVIEW
    ): Result<File> {
        return runCatching {
            val ordered = journals.sortedWith(compareBy<TeachingJournal> { it.dateIso }.thenBy { it.lessonPeriod })
            val totalPresent = ordered.sumOf { it.presentCount }
            val totalAbsent = ordered.sumOf { it.absentCount }
            val uniqueClasses = ordered.map { it.classroomName }.distinct().size
            val photoEntries = ordered.filter { it.photoPath.isNotBlank() && File(it.photoPath).exists() }

            val rows = ordered.mapIndexed { idx, j ->
                val activityBlock = buildString {
                    append(j.topic)
                    if (j.learningActivities.isNotBlank()) {
                        append("\nKegiatan: ${j.learningActivities}")
                    }
                }
                val reflectionBlock = buildString {
                    if (j.reflection.isNotBlank()) append("Refleksi: ${j.reflection}")
                    if (j.followUp.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append("Tindak Lanjut: ${j.followUp}")
                    }
                    if (isEmpty()) append("-")
                }
                listOf(
                    "${idx + 1}",
                    "${j.dateIso}\n${j.lessonPeriod}",
                    "${j.classroomName}\n${j.subject}",
                    activityBlock,
                    reflectionBlock,
                    "H:${j.presentCount}\nA:${j.absentCount}"
                )
            }

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(
                exportDir,
                "Jurnal_Mengajar_${sanitizeFileName(periodLabel)}_${System.currentTimeMillis() % 10000}.pdf"
            )

            val writer = A4PdfBuilder(
                schoolName = profile.namaSekolah.ifBlank { "SATUAN PENDIDIKAN" },
                reportTitle = "REKAP JURNAL MENGAJAR GURU",
                reportSubtitle = "Periode: $periodLabel • Filter: $classFilterLabel"
            )

            writer.drawMetadataTable(
                listOf(
                    listOf("Satuan Pendidikan", profile.namaSekolah.ifBlank { "-" }),
                    listOf("Nama Guru", profile.namaGuru.ifBlank { "-" }),
                    listOf("NIP", profile.nipGuru.ifBlank { "-" }),
                    listOf("Tahun Ajaran", profile.tahunAjaran.ifBlank { "-" }),
                    listOf("Periode Rekap", periodLabel),
                    listOf("Cakupan Kelas", classFilterLabel)
                )
            )

            writer.drawSummaryStrip(
                listOf(
                    "Total Pertemuan" to "${ordered.size}",
                    "Kelas Diampu" to "$uniqueClasses",
                    "Total Hadir" to "$totalPresent",
                    "Total Absen" to "$totalAbsent",
                    "Bukti Foto" to "${photoEntries.size}"
                )
            )

            writer.drawSectionHeading("Daftar Pelaksanaan Pembelajaran & Refleksi")
            writer.drawBorderedTable(
                headers = listOf("No", "Tanggal & JP", "Kelas & Mapel", "Materi / Kegiatan", "Refleksi & Tindak Lanjut", "H/A"),
                rows = if (rows.isEmpty()) {
                    listOf(listOf("-", "-", "-", "Belum ada jurnal pada periode ini.", "-", "-"))
                } else {
                    rows
                },
                colWidths = listOf(24f, 66f, 86f, 152f, 145f, 38f)
            )

            if (photoEntries.isNotEmpty()) {
                writer.drawSectionHeading("Lampiran Dokumentasi Bukti Kelas (${photoEntries.size} Foto)")
                writer.drawPhotoGrid(
                    photoEntries.take(12).map { j ->
                        "${j.dateIso} • ${j.classroomName} (${j.subject})" to j.photoPath
                    }
                )
            }

            writer.drawSignatureBlock(
                city = profile.kota.ifBlank { "Indonesia" },
                dateText = formatDateId(),
                principalName = profile.kepalaSekolah.ifBlank { "Kepala Sekolah" },
                principalNip = profile.nipKepalaSekolah.ifBlank { "-" },
                teacherRole = "Guru Mata Pelajaran / Wali Kelas",
                teacherName = profile.namaGuru.ifBlank { "Guru" },
                teacherNip = profile.nipGuru.ifBlank { "-" }
            )

            writer.finishToFile(pdfFile)
            deliverPdf(
                context = context,
                pdfFile = pdfFile,
                jobTitle = "Rekap Jurnal Mengajar $periodLabel",
                deliveryMode = deliveryMode
            )
            pdfFile
        }
    }

    /**
     * Generates a print-ready A4 PDF Weekly Teaching Schedule (Jadwal Mengajar Mingguan)
     * grouped from Senin to Sabtu with Kop Sekolah and official signature block.
     */
    fun exportScheduleReportPdf(
        context: Context,
        schedules: List<TeachingSchedule>,
        profile: TeacherProfile,
        deliveryMode: ReportDeliveryMode = ReportDeliveryMode.PRINT_PREVIEW
    ): Result<File> {
        return runCatching {
            val ordered = schedules.sortedWith(
                compareBy<TeachingSchedule> { it.dayOfWeek.order }.thenBy { it.startTime }
            )
            val activeDays = ordered.map { it.dayOfWeek }.distinct().size
            val uniqueClasses = ordered.map { it.classroomName }.distinct().size
            val uniqueSubjects = ordered.map { it.subject }.distinct().size

            val rows = ordered.mapIndexed { idx, item ->
                val roomAndNotes = buildString {
                    append(item.room.ifBlank { "Ruang Kelas" })
                    if (item.notes.isNotBlank()) append("\n${item.notes}")
                }
                listOf(
                    "${idx + 1}",
                    item.dayOfWeek.label,
                    "${item.startTime} - ${item.endTime}",
                    item.classroomName.ifBlank { "-" },
                    item.subject,
                    roomAndNotes
                )
            }

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(
                exportDir,
                "Jadwal_Mengajar_${sanitizeFileName(profile.namaGuru.ifBlank { "Guru" })}_${System.currentTimeMillis() % 10000}.pdf"
            )

            val writer = A4PdfBuilder(
                schoolName = profile.namaSekolah.ifBlank { "SATUAN PENDIDIKAN" },
                reportTitle = "JADWAL MENGAJAR MINGGUAN GURU",
                reportSubtitle = "Tahun Ajaran ${profile.tahunAjaran.ifBlank { "-" }} • Senin s.d. Sabtu"
            )

            writer.drawMetadataTable(
                listOf(
                    listOf("Satuan Pendidikan", profile.namaSekolah.ifBlank { "-" }),
                    listOf("Nama Guru", profile.namaGuru.ifBlank { "-" }),
                    listOf("NIP", profile.nipGuru.ifBlank { "-" }),
                    listOf("Tahun Ajaran", profile.tahunAjaran.ifBlank { "-" }),
                    listOf("Total Sesi Mengajar", "${ordered.size} sesi / minggu"),
                    listOf("Hari Mengajar Aktif", "$activeDays hari (${DayOfWeekId.entries.filter { d -> ordered.any { it.dayOfWeek == d } }.joinToString { it.shortLabel }.ifBlank { "-" }})")
                )
            )

            writer.drawSummaryStrip(
                listOf(
                    "Total Sesi" to "${ordered.size}",
                    "Hari Aktif" to "$activeDays",
                    "Kelas Diampu" to "$uniqueClasses",
                    "Mata Pelajaran" to "$uniqueSubjects"
                )
            )

            writer.drawSectionHeading("Rincian Jadwal Pelajaran Mingguan")
            writer.drawBorderedTable(
                headers = listOf("No", "Hari", "Waktu", "Kelas", "Mata Pelajaran", "Ruang & Catatan"),
                rows = if (rows.isEmpty()) {
                    listOf(listOf("-", "-", "-", "-", "Belum ada jadwal mengajar.", "-"))
                } else {
                    rows
                },
                colWidths = listOf(26f, 56f, 84f, 76f, 134f, 135f)
            )

            writer.drawSignatureBlock(
                city = profile.kota.ifBlank { "Indonesia" },
                dateText = formatDateId(),
                principalName = profile.kepalaSekolah.ifBlank { "Kepala Sekolah" },
                principalNip = profile.nipKepalaSekolah.ifBlank { "-" },
                teacherRole = "Guru Mata Pelajaran / Wali Kelas",
                teacherName = profile.namaGuru.ifBlank { "Guru" },
                teacherNip = profile.nipGuru.ifBlank { "-" }
            )

            writer.finishToFile(pdfFile)
            deliverPdf(
                context = context,
                pdfFile = pdfFile,
                jobTitle = "Jadwal Mengajar ${profile.namaGuru.ifBlank { "Guru" }}",
                deliveryMode = deliveryMode
            )
            pdfFile
        }
    }

    /**
     * Generates a print-ready A4 PDF of Automatic Kurikulum Merdeka Rapor Competency Descriptions.
     */
    fun exportRaporNarrativePdf(
        context: Context,
        classroom: Classroom,
        narratives: List<StudentRaporNarrative>,
        customTextOverrides: Map<String, String>,
        subjectLabel: String,
        profile: TeacherProfile,
        deliveryMode: ReportDeliveryMode = ReportDeliveryMode.PRINT_PREVIEW
    ): Result<File> {
        return runCatching {
            val graded = narratives.filter { it.summativeCount > 0 || it.formativeCount > 0 }
            val avgClass = narratives.filter { it.summativeCount > 0 }
                .takeIf { it.isNotEmpty() }
                ?.map { it.weightedAverage }
                ?.average()
                ?.roundToInt() ?: 0

            val rows = narratives.mapIndexed { idx, item ->
                val finalNarrative = customTextOverrides[item.student.id]?.takeIf { it.isNotBlank() }
                    ?: item.combinedNarrative
                listOf(
                    "${idx + 1}",
                    "${item.student.fullName}\nNISN: ${item.student.nisn.ifBlank { "-" }}",
                    if (item.summativeCount == 0) "-" else "${item.roundedScore}",
                    item.predikat,
                    finalNarrative
                )
            }

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(
                exportDir,
                "Deskripsi_Rapor_${sanitizeFileName(classroom.name)}_${System.currentTimeMillis() % 10000}.pdf"
            )

            val writer = A4PdfBuilder(
                schoolName = profile.namaSekolah.ifBlank { "SATUAN PENDIDIKAN" },
                reportTitle = "REKAP DESKRIPSI CAPAIAN KOMPETENSI RAPOR",
                reportSubtitle = "Kurikulum Merdeka • Kelas ${classroom.name} • $subjectLabel"
            )

            writer.drawMetadataTable(
                listOf(
                    listOf("Satuan Pendidikan", profile.namaSekolah.ifBlank { "-" }),
                    listOf("Kelas / Jenjang", "${classroom.name} (${classroom.jenjang.label} - ${classroom.gradeLevel})"),
                    listOf("Mata Pelajaran", subjectLabel),
                    listOf("Tahun Ajaran", classroom.academicYear),
                    listOf("Guru Pengampu", profile.namaGuru.ifBlank { classroom.homeroomTeacher })
                )
            )

            writer.drawSummaryStrip(
                listOf(
                    "Jumlah Siswa" to "${narratives.size}",
                    "Siswa Dinilai" to "${graded.size}",
                    "Rata-rata Rapor" to if (avgClass > 0) "$avgClass" else "-"
                )
            )

            writer.drawSectionHeading("Daftar Nilai Akhir & Narasi Deskripsi Rapor")
            writer.drawBorderedTable(
                headers = listOf("No", "Nama Siswa", "Nilai", "Predikat", "Deskripsi Capaian Kompetensi (Siap Salin e-Rapor)"),
                rows = if (rows.isEmpty()) {
                    listOf(listOf("-", "Belum ada data siswa.", "-", "-", "-"))
                } else {
                    rows
                },
                colWidths = listOf(24f, 118f, 38f, 68f, 263f)
            )

            writer.drawSignatureBlock(
                city = profile.kota.ifBlank { "Indonesia" },
                dateText = formatDateId(),
                principalName = profile.kepalaSekolah.ifBlank { "Kepala Sekolah" },
                principalNip = profile.nipKepalaSekolah.ifBlank { "-" },
                teacherRole = "Guru Mata Pelajaran / Wali Kelas",
                teacherName = profile.namaGuru.ifBlank { classroom.homeroomTeacher },
                teacherNip = profile.nipGuru.ifBlank { "-" }
            )

            writer.finishToFile(pdfFile)
            deliverPdf(
                context = context,
                pdfFile = pdfFile,
                jobTitle = "Deskripsi Rapor ${classroom.name}",
                deliveryMode = deliveryMode
            )
            pdfFile
        }
    }
}

private class A4PdfBuilder(
    schoolName: String,
    reportTitle: String,
    reportSubtitle: String
) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val marginLeft = 42f
    private val marginRight = 42f
    private val marginTop = 44f
    private val marginBottom = 46f
    private val contentWidth = pageWidth - marginLeft - marginRight

    private val pdf = PdfDocument()
    private var pageNumber = 1
    private var page: PdfDocument.Page = pdf.startPage(
        PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    )
    private var canvas: Canvas = page.canvas
    private var y = marginTop

    private val schoolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 41, 59)
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(79, 53, 182)
        textSize = 13.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(71, 85, 105)
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(79, 53, 182)
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 41, 59)
        textSize = 8.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(15, 23, 42)
        textSize = 8.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val headerCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(100, 116, 139)
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
    }
    private val borderPaint = Paint().apply {
        color = Color.rgb(190, 198, 214)
        strokeWidth = 0.75f
        style = Paint.Style.STROKE
    }
    private val thickLinePaint = Paint().apply {
        color = Color.rgb(79, 53, 182)
        strokeWidth = 1.8f
    }
    private val headerBgPaint = Paint().apply {
        color = Color.rgb(79, 53, 182)
        style = Paint.Style.FILL
    }
    private val tintBgPaint = Paint().apply {
        color = Color.rgb(245, 243, 255)
        style = Paint.Style.FILL
    }
    private val zebraBgPaint = Paint().apply {
        color = Color.rgb(248, 250, 252)
        style = Paint.Style.FILL
    }

    init {
        val centerX = pageWidth / 2f
        canvas.drawText(schoolName.uppercase(Locale.getDefault()), centerX, y, schoolPaint)
        y += 16f
        canvas.drawText(reportTitle, centerX, y, titlePaint)
        y += 13f
        canvas.drawText(reportSubtitle, centerX, y, subtitlePaint)
        y += 8f
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, thickLinePaint)
        y += 2.5f
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, borderPaint)
        y += 12f
    }

    private fun drawFooter() {
        canvas.drawLine(marginLeft, pageHeight - 32f, pageWidth - marginRight, pageHeight - 32f, borderPaint)
        canvas.drawText("Dicetak melalui D'SAKU GURU", marginLeft, pageHeight - 19f, footerPaint)
        val rightFooter = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Halaman $pageNumber", pageWidth - marginRight, pageHeight - 19f, rightFooter)
    }

    private fun ensureSpace(neededHeight: Float) {
        if (y + neededHeight > pageHeight - marginBottom) {
            drawFooter()
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page.canvas
            y = marginTop
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return listOf("")
        val words = clean.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    fun drawMetadataTable(rows: List<List<String>>) {
        val widths = listOf(contentWidth * 0.30f, contentWidth * 0.70f)
        drawBorderedTable(
            headers = null,
            rows = rows,
            colWidths = widths,
            shadeFirstCol = true
        )
    }

    fun drawSummaryStrip(items: List<Pair<String, String>>) {
        if (items.isEmpty()) return
        ensureSpace(44f)
        val boxHeight = 36f
        val gap = 6f
        val itemWidth = (contentWidth - gap * (items.size - 1)) / items.size
        val labelPaint = Paint(bodyPaint).apply {
            textSize = 7.6f
            color = Color.rgb(100, 116, 139)
            textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(bodyBoldPaint).apply {
            textSize = 11f
            color = Color.rgb(79, 53, 182)
            textAlign = Paint.Align.CENTER
        }

        items.forEachIndexed { idx, (label, value) ->
            val left = marginLeft + idx * (itemWidth + gap)
            val rect = RectF(left, y, left + itemWidth, y + boxHeight)
            canvas.drawRoundRect(rect, 5f, 5f, tintBgPaint)
            canvas.drawRoundRect(rect, 5f, 5f, borderPaint)
            val cx = left + itemWidth / 2f
            canvas.drawText(label, cx, y + 13f, labelPaint)
            canvas.drawText(value, cx, y + 28f, valuePaint)
        }
        y += boxHeight + 12f
    }

    fun drawSectionHeading(title: String) {
        ensureSpace(22f)
        y += 2f
        canvas.drawText(title, marginLeft, y + 10f, sectionPaint)
        y += 16f
    }

    fun drawBorderedTable(
        headers: List<String>?,
        rows: List<List<String>>,
        colWidths: List<Float>,
        shadeFirstCol: Boolean = false,
        highlightLastRow: Boolean = false
    ) {
        val padH = 5f
        val padV = 4.5f
        val lineH = 11.2f

        fun drawRow(cells: List<String>, isHeader: Boolean, rowIndex: Int, isBoldRow: Boolean) {
            val wrappedCols = colWidths.indices.map { i ->
                val txt = cells.getOrNull(i).orEmpty()
                val paint = when {
                    isHeader -> headerCellPaint
                    isBoldRow || (shadeFirstCol && i == 0) -> bodyBoldPaint
                    else -> bodyPaint
                }
                wrapText(txt, paint, (colWidths[i] - padH * 2).coerceAtLeast(16f))
            }
            val maxLines = wrappedCols.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
            val rowH = maxLines * lineH + padV * 2

            if (y + rowH > pageHeight - marginBottom) {
                ensureSpace(rowH + 20f)
                if (!isHeader && headers != null) {
                    drawRow(headers, isHeader = true, rowIndex = -1, isBoldRow = true)
                }
            }

            var x = marginLeft
            for (i in colWidths.indices) {
                val w = colWidths[i]
                val rect = RectF(x, y, x + w, y + rowH)
                when {
                    isHeader -> canvas.drawRect(rect, headerBgPaint)
                    isBoldRow || (shadeFirstCol && i == 0) -> canvas.drawRect(rect, tintBgPaint)
                    rowIndex % 2 == 1 -> canvas.drawRect(rect, zebraBgPaint)
                }
                canvas.drawRect(rect, borderPaint)

                val paint = when {
                    isHeader -> headerCellPaint
                    isBoldRow || (shadeFirstCol && i == 0) -> bodyBoldPaint
                    else -> bodyPaint
                }
                var ty = y + padV + 8.5f
                for (ln in wrappedCols[i]) {
                    canvas.drawText(ln, x + padH, ty, paint)
                    ty += lineH
                }
                x += w
            }
            y += rowH
        }

        if (headers != null) {
            drawRow(headers, isHeader = true, rowIndex = -1, isBoldRow = true)
        }
        rows.forEachIndexed { idx, row ->
            val isSummary = highlightLastRow && idx == rows.lastIndex
            drawRow(row, isHeader = false, rowIndex = idx, isBoldRow = isSummary)
        }
        y += 10f
    }

    fun drawSignatureBlock(
        city: String,
        dateText: String,
        principalName: String,
        principalNip: String,
        teacherRole: String,
        teacherName: String,
        teacherNip: String
    ) {
        ensureSpace(115f)
        y += 12f
        val leftX = marginLeft + contentWidth * 0.24f
        val rightX = marginLeft + contentWidth * 0.76f
        val sigNormal = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER }
        val sigBold = Paint(bodyBoldPaint).apply {
            textAlign = Paint.Align.CENTER
            isUnderlineText = true
        }

        canvas.drawText("Mengetahui,", leftX, y, sigNormal)
        canvas.drawText("$city, $dateText", rightX, y, sigNormal)
        y += 13f
        canvas.drawText("Kepala Sekolah", leftX, y, sigNormal)
        canvas.drawText(teacherRole, rightX, y, sigNormal)
        y += 48f
        canvas.drawText(principalName, leftX, y, sigBold)
        canvas.drawText(teacherName, rightX, y, sigBold)
        y += 13f
        canvas.drawText("NIP. $principalNip", leftX, y, sigNormal)
        canvas.drawText("NIP. $teacherNip", rightX, y, sigNormal)
    }

    fun drawPhotoGrid(items: List<Pair<String, String>>) {
        if (items.isEmpty()) return
        val cardBgPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val gap = 12f
        val cardW = (contentWidth - gap) / 2f
        val imgH = 128f
        val captionH = 22f
        val cardH = imgH + captionH + 8f

        items.chunked(2).forEach { pair ->
            ensureSpace(cardH + 10f)
            pair.forEachIndexed { colIdx, (caption, path) ->
                val left = marginLeft + colIdx * (cardW + gap)
                val rect = RectF(left, y, left + cardW, y + cardH)
                canvas.drawRoundRect(rect, 6f, 6f, cardBgPaint)
                canvas.drawRoundRect(rect, 6f, 6f, borderPaint)

                val bmp = JournalPhotoHelper.decodeThumbnail(path, maxSizePx = 560)
                if (bmp != null) {
                    val dst = RectF(left + 4f, y + 4f, left + cardW - 4f, y + 4f + imgH)
                    // Center-fit bitmap preserving aspect ratio
                    val bmpRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                    val boxRatio = dst.width() / dst.height()
                    val fitRect = if (bmpRatio > boxRatio) {
                        val fitH = dst.width() / bmpRatio
                        val padY = (dst.height() - fitH) / 2f
                        RectF(dst.left, dst.top + padY, dst.right, dst.bottom - padY)
                    } else {
                        val fitW = dst.height() * bmpRatio
                        val padX = (dst.width() - fitW) / 2f
                        RectF(dst.left + padX, dst.top, dst.right - padX, dst.bottom)
                    }
                    canvas.drawBitmap(bmp, null, fitRect, null)
                    bmp.recycle()
                }
                val captionLines = wrapText(caption, bodyBoldPaint, cardW - 10f).take(2)
                var cy = y + imgH + 14f
                captionLines.forEach { line ->
                    canvas.drawText(line, left + 6f, cy, bodyBoldPaint)
                    cy += 10f
                }
            }
            y += cardH + 10f
        }
    }

    fun finishToFile(file: File) {
        drawFooter()
        pdf.finishPage(page)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
    }
}

private class PdfFilePrintAdapter(
    private val pdfFile: File,
    private val jobTitle: String
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("${jobTitle}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }
        runCatching {
            FileInputStream(pdfFile).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    input.copyTo(output)
                }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        }.onFailure { err ->
            callback.onWriteFailed(err.message ?: "Gagal mencetak file PDF.")
        }
    }
}
