package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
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
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Pure-Kotlin OOXML Excel (.xlsx) generator for Attendance Recaps, Kurikulum Merdeka
 * Semester Grade Ledgers (Leger Nilai siap salin ke e-Rapor), and Bulk Student Import Templates.
 */
object ExcelReportExporter {

    private data class ExcelSheetData(
        val sheetName: String,
        val rows: List<List<CellVal>>,
        val colWidths: List<Double>
    )

    private sealed interface CellVal {
        data class Title(val text: String) : CellVal
        data class Header(val text: String) : CellVal
        data class Text(val text: String, val bold: Boolean = false) : CellVal
        data class Number(val value: Double, val bold: Boolean = false) : CellVal
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(42).ifBlank { "laporan" }

    private fun sanitizeSheetName(raw: String): String =
        raw.replace(Regex("[\\\\/*?:\\[\\]]"), " ").trim().take(31).ifBlank { "Sheet1" }

    /**
     * Prevents spreadsheet formula injection when exporting user-entered strings to Excel.
     */
    private fun safeSpreadsheetText(raw: String): String {
        val clean = raw.replace("\u0000", "").trim()
        if (clean.isEmpty()) return ""
        val first = clean[0]
        return if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            "'$clean"
        } else {
            clean
        }
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length + 16)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch >= ' ' || ch == '\n') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun shareXlsx(context: Context, file: File, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Simpan / Bagikan File Excel (.xlsx)")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Generates a clean ready-to-fill Excel (.xlsx) template for Bulk Student Import.
     */
    fun exportStudentImportTemplateExcel(context: Context): Result<File> {
        return runCatching {
            val rows = listOf(
                listOf(
                    CellVal.Header("Nama Lengkap"),
                    CellVal.Header("NISN"),
                    CellVal.Header("L/P"),
                    CellVal.Header("No HP Ortu"),
                    CellVal.Header("Catatan")
                ),
                listOf(
                    CellVal.Text("Ahmad Fauzi"),
                    CellVal.Text("0145678901"),
                    CellVal.Text("L"),
                    CellVal.Text("081234567890"),
                    CellVal.Text("Contoh baris 1 (hapus/ganti)")
                ),
                listOf(
                    CellVal.Text("Siti Aisyah"),
                    CellVal.Text("0145678902"),
                    CellVal.Text("P"),
                    CellVal.Text("081298765432"),
                    CellVal.Text("Contoh baris 2 (hapus/ganti)")
                )
            )
            val sheet = ExcelSheetData(
                sheetName = "Template Siswa",
                rows = rows,
                colWidths = listOf(28.0, 16.0, 8.0, 18.0, 30.0)
            )
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "Template_Import_Siswa_DSakuGuru.xlsx")
            writeWorkbook(file, listOf(sheet))
            shareXlsx(context, file, "Template Import Siswa D'SAKU GURU (.xlsx)")
            file
        }
    }

    /**
     * Exports Attendance Recap to a styled Excel (.xlsx) workbook.
     */
    fun exportAttendanceExcel(
        context: Context,
        classroom: Classroom,
        students: List<Student>,
        attendanceRecords: List<AttendanceRecord>,
        periodLabel: String,
        monthPrefixOrNull: String?,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val scoped = attendanceRecords.filter { rec ->
                rec.classroomId == classroom.id &&
                    (monthPrefixOrNull == null || rec.dateIso.startsWith(monthPrefixOrNull))
            }
            val grouped = scoped.groupBy { it.studentId }
            val classStudents = students
                .filter { it.classroomId == classroom.id }
                .sortedBy { it.fullName.lowercase() }

            val recaps = classStudents.map { st ->
                val list = grouped[st.id].orEmpty()
                StudentAttendanceRecap(
                    student = st,
                    hadir = list.count { it.status == AttendanceStatus.HADIR },
                    sakit = list.count { it.status == AttendanceStatus.SAKIT },
                    izin = list.count { it.status == AttendanceStatus.IZIN },
                    alpa = list.count { it.status == AttendanceStatus.ALPA }
                )
            }

            val totalH = recaps.sumOf { it.hadir }
            val totalS = recaps.sumOf { it.sakit }
            val totalI = recaps.sumOf { it.izin }
            val totalA = recaps.sumOf { it.alpa }
            val totalAll = totalH + totalS + totalI + totalA
            val avgPct = if (totalAll == 0) 0 else ((totalH * 100f) / totalAll).roundToInt()

            val today = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
            val rows = mutableListOf<List<CellVal>>()
            rows.add(listOf(CellVal.Title("REKAP PRESENSI SISWA - ${profile.namaSekolah.ifBlank { "D'SAKU GURU" }}")))
            rows.add(listOf(CellVal.Text("Kelas: ${classroom.name} (${classroom.jenjang.label}) | Periode: $periodLabel | Tahun Ajaran: ${classroom.academicYear}")))
            rows.add(listOf(CellVal.Text("Guru/Wali Kelas: ${profile.namaGuru.ifBlank { classroom.homeroomTeacher }} | Tanggal Ekspor: $today")))
            rows.add(emptyList())
            rows.add(
                listOf(
                    CellVal.Header("No"),
                    CellVal.Header("Nama Lengkap Siswa"),
                    CellVal.Header("NISN"),
                    CellVal.Header("L/P"),
                    CellVal.Header("Hadir (H)"),
                    CellVal.Header("Sakit (S)"),
                    CellVal.Header("Izin (I)"),
                    CellVal.Header("Alpa (A)"),
                    CellVal.Header("Total Hari"),
                    CellVal.Header("% Hadir")
                )
            )

            recaps.forEachIndexed { idx, r ->
                rows.add(
                    listOf(
                        CellVal.Number((idx + 1).toDouble()),
                        CellVal.Text(r.student.fullName),
                        CellVal.Text(r.student.nisn.ifBlank { "-" }),
                        CellVal.Text(r.student.gender),
                        CellVal.Number(r.hadir.toDouble()),
                        CellVal.Number(r.sakit.toDouble()),
                        CellVal.Number(r.izin.toDouble()),
                        CellVal.Number(r.alpa.toDouble()),
                        CellVal.Number(r.totalDays.toDouble()),
                        CellVal.Text("${r.attendancePercent}%")
                    )
                )
            }

            rows.add(
                listOf(
                    CellVal.Text("", bold = true),
                    CellVal.Text("TOTAL KESELURUHAN (${recaps.size} Siswa)", bold = true),
                    CellVal.Text("", bold = true),
                    CellVal.Text("", bold = true),
                    CellVal.Number(totalH.toDouble(), bold = true),
                    CellVal.Number(totalS.toDouble(), bold = true),
                    CellVal.Number(totalI.toDouble(), bold = true),
                    CellVal.Number(totalA.toDouble(), bold = true),
                    CellVal.Number(totalAll.toDouble(), bold = true),
                    CellVal.Text("$avgPct%", bold = true)
                )
            )

            val sheet = ExcelSheetData(
                sheetName = "Rekap Presensi",
                rows = rows,
                colWidths = listOf(6.0, 30.0, 15.0, 7.0, 11.0, 11.0, 11.0, 11.0, 12.0, 12.0)
            )
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(
                exportDir,
                "Rekap_Presensi_${sanitizeFileName(classroom.name)}_${System.currentTimeMillis() % 10000}.xlsx"
            )
            writeWorkbook(file, listOf(sheet))
            shareXlsx(context, file, "Rekap Presensi Excel Kelas ${classroom.name} ($periodLabel)")
            file
        }
    }

    /**
     * Exports a multi-sheet Kurikulum Merdeka Grade Ledger Excel (.xlsx) ready for e-Rapor:
     * Sheet 1: Leger Sumatif Rapor (each assessment column + weighted average + KKTP status + predicate)
     * Sheet 2: Rekap Formatif KKTP (SB, BSH, MB, BB + dominant competency level)
     */
    fun exportAssessmentLegerExcel(
        context: Context,
        classroom: Classroom,
        students: List<Student>,
        formativeAssessments: List<FormativeAssessment>,
        formativeEntries: List<FormativeEntry>,
        summativeAssessments: List<SummativeAssessment>,
        summativeEntries: List<SummativeEntry>,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val classStudents = students
                .filter { it.classroomId == classroom.id }
                .sortedBy { it.fullName.lowercase() }

            val classSummative = summativeAssessments
                .filter { it.classroomId == classroom.id }
                .sortedBy { it.dateIso }
            val sumMap = classSummative.associateBy { it.id }
            val sumEntryLookup = summativeEntries
                .filter { it.assessmentId in sumMap }
                .associateBy { "${it.studentId}_${it.assessmentId}" }

            val classFormative = formativeAssessments.filter { it.classroomId == classroom.id }
            val formIds = classFormative.mapTo(HashSet()) { it.id }
            val formByStudent = formativeEntries
                .filter { it.assessmentId in formIds }
                .groupBy { it.studentId }

            val today = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())

            // Sheet 1: Leger Sumatif Rapor
            val sheet1Rows = mutableListOf<List<CellVal>>()
            sheet1Rows.add(listOf(CellVal.Title("LEGER PENILAIAN SUMATIF (RAPOR) - ${profile.namaSekolah.ifBlank { "D'SAKU GURU" }}")))
            sheet1Rows.add(listOf(CellVal.Text("Kelas: ${classroom.name} (${classroom.jenjang.label} - ${classroom.gradeLevel}) | Mapel: ${classroom.subjectFocus} | TA: ${classroom.academicYear}")))
            sheet1Rows.add(listOf(CellVal.Text("Guru: ${profile.namaGuru.ifBlank { classroom.homeroomTeacher }} | Tanggal Ekspor: $today")))
            sheet1Rows.add(emptyList())

            val sumHeader = mutableListOf<CellVal>(
                CellVal.Header("No"),
                CellVal.Header("Nama Lengkap Siswa"),
                CellVal.Header("NISN")
            )
            classSummative.forEach { a ->
                sumHeader.add(CellVal.Header("${a.category.shortLabel}: ${a.title.take(18)} (B:${a.weightPercent}%)"))
            }
            sumHeader.add(CellVal.Header("Nilai Rapor"))
            sumHeader.add(CellVal.Header("Tuntas KKTP"))
            sumHeader.add(CellVal.Header("Predikat"))
            sheet1Rows.add(sumHeader)

            classStudents.forEachIndexed { idx, student ->
                val row = mutableListOf<CellVal>(
                    CellVal.Number((idx + 1).toDouble()),
                    CellVal.Text(student.fullName),
                    CellVal.Text(student.nisn.ifBlank { "-" })
                )
                var wSum = 0.0
                var wTotal = 0
                var achieved = 0
                var gradedCount = 0

                classSummative.forEach { assessment ->
                    val entry = sumEntryLookup["${student.id}_${assessment.id}"]
                    if (entry != null) {
                        row.add(CellVal.Number(entry.score.toDouble()))
                        wSum += entry.score * assessment.weightPercent
                        wTotal += assessment.weightPercent
                        gradedCount++
                        if (entry.score >= assessment.kktpThreshold) achieved++
                    } else {
                        row.add(CellVal.Text("-"))
                    }
                }

                val finalAvg = if (wTotal > 0) (wSum / wTotal).roundToInt() else -1
                if (finalAvg >= 0) {
                    row.add(CellVal.Number(finalAvg.toDouble(), bold = true))
                } else {
                    row.add(CellVal.Text("-", bold = true))
                }
                row.add(CellVal.Text("$achieved/$gradedCount"))
                val predikat = when {
                    finalAvg < 0 -> "Belum Dinilai"
                    finalAvg >= 90 -> "Sangat Baik (SB)"
                    finalAvg >= 80 -> "Baik (B)"
                    finalAvg >= 70 -> "Cukup (C)"
                    else -> "Perlu Bimbingan"
                }
                row.add(CellVal.Text(predikat))
                sheet1Rows.add(row)
            }

            val sumWidths = mutableListOf(6.0, 30.0, 15.0)
            repeat(classSummative.size) { sumWidths.add(16.0) }
            sumWidths.addAll(listOf(13.0, 13.0, 18.0))

            // Sheet 2: Rekap Formatif KKTP
            val sheet2Rows = mutableListOf<List<CellVal>>()
            sheet2Rows.add(listOf(CellVal.Title("REKAP ASESMEN FORMATIF (KKTP) - ${classroom.name}")))
            sheet2Rows.add(listOf(CellVal.Text("Jumlah Asesmen Formatif: ${classFormative.size} | Tanggal Ekspor: $today")))
            sheet2Rows.add(emptyList())
            sheet2Rows.add(
                listOf(
                    CellVal.Header("No"),
                    CellVal.Header("Nama Lengkap Siswa"),
                    CellVal.Header("NISN"),
                    CellVal.Header("Sangat Berkembang (SB)"),
                    CellVal.Header("Sesuai Harapan (BSH)"),
                    CellVal.Header("Mulai Berkembang (MB)"),
                    CellVal.Header("Belum Berkembang (BB)"),
                    CellVal.Header("Capaian Dominan")
                )
            )
            classStudents.forEachIndexed { idx, student ->
                val list = formByStudent[student.id].orEmpty()
                val sb = list.count { it.level == KktpLevel.SANGAT_BERKEMBANG }
                val bsh = list.count { it.level == KktpLevel.BERKEMBANG_HARAPAN }
                val mb = list.count { it.level == KktpLevel.MULAI_BERKEMBANG }
                val bb = list.count { it.level == KktpLevel.BELUM_BERKEMBANG }
                val dom = when {
                    list.isEmpty() -> "Belum Dinilai"
                    sb >= bsh && sb >= mb && sb >= bb -> "Sangat Berkembang"
                    bsh >= mb && bsh >= bb -> "Sesuai Harapan"
                    mb >= bb -> "Mulai Berkembang"
                    else -> "Belum Berkembang"
                }
                sheet2Rows.add(
                    listOf(
                        CellVal.Number((idx + 1).toDouble()),
                        CellVal.Text(student.fullName),
                        CellVal.Text(student.nisn.ifBlank { "-" }),
                        CellVal.Number(sb.toDouble()),
                        CellVal.Number(bsh.toDouble()),
                        CellVal.Number(mb.toDouble()),
                        CellVal.Number(bb.toDouble()),
                        CellVal.Text(dom)
                    )
                )
            }

            val sheets = listOf(
                ExcelSheetData("Leger Sumatif Rapor", sheet1Rows, sumWidths),
                ExcelSheetData(
                    "Rekap Formatif KKTP",
                    sheet2Rows,
                    listOf(6.0, 30.0, 15.0, 16.0, 16.0, 16.0, 16.0, 22.0)
                )
            )

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(
                exportDir,
                "Leger_Nilai_${sanitizeFileName(classroom.name)}_${System.currentTimeMillis() % 10000}.xlsx"
            )
            writeWorkbook(file, sheets)
            shareXlsx(context, file, "Leger Penilaian Excel Kelas ${classroom.name}")
            file
        }
    }

    /**
     * Exports Teaching Journals (Jurnal Mengajar) to a clean Excel (.xlsx) spreadsheet.
     */
    fun exportJournalExcel(
        context: Context,
        journals: List<TeachingJournal>,
        periodLabel: String,
        classFilterLabel: String,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val ordered = journals.sortedWith(compareBy<TeachingJournal> { it.dateIso }.thenBy { it.lessonPeriod })
            val today = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
            val rows = mutableListOf<List<CellVal>>()
            rows.add(listOf(CellVal.Title("REKAP JURNAL MENGAJAR - ${profile.namaSekolah.ifBlank { "D'SAKU GURU" }}")))
            rows.add(listOf(CellVal.Text("Guru: ${profile.namaGuru.ifBlank { "-" }} | Periode: $periodLabel | Filter: $classFilterLabel")))
            rows.add(listOf(CellVal.Text("Tahun Ajaran: ${profile.tahunAjaran.ifBlank { "-" }} | Tanggal Ekspor: $today")))
            rows.add(emptyList())
            rows.add(
                listOf(
                    CellVal.Header("No"),
                    CellVal.Header("Tanggal"),
                    CellVal.Header("Jam / JP"),
                    CellVal.Header("Kelas"),
                    CellVal.Header("Mata Pelajaran"),
                    CellVal.Header("Materi / TP"),
                    CellVal.Header("Kegiatan Pembelajaran"),
                    CellVal.Header("Hadir"),
                    CellVal.Header("Absen"),
                    CellVal.Header("Refleksi"),
                    CellVal.Header("Tindak Lanjut"),
                    CellVal.Header("Bukti Foto")
                )
            )

            ordered.forEachIndexed { idx, j ->
                rows.add(
                    listOf(
                        CellVal.Number((idx + 1).toDouble()),
                        CellVal.Text(j.dateIso),
                        CellVal.Text(j.lessonPeriod),
                        CellVal.Text(j.classroomName),
                        CellVal.Text(j.subject),
                        CellVal.Text(j.topic),
                        CellVal.Text(j.learningActivities.ifBlank { "-" }),
                        CellVal.Number(j.presentCount.toDouble()),
                        CellVal.Number(j.absentCount.toDouble()),
                        CellVal.Text(j.reflection.ifBlank { "-" }),
                        CellVal.Text(j.followUp.ifBlank { "-" }),
                        CellVal.Text(if (j.photoPath.isNotBlank()) "Terlampir" else "-")
                    )
                )
            }

            val sheet = ExcelSheetData(
                sheetName = "Rekap Jurnal Mengajar",
                rows = rows,
                colWidths = listOf(6.0, 13.0, 12.0, 14.0, 20.0, 26.0, 32.0, 8.0, 8.0, 26.0, 26.0, 12.0)
            )
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(
                exportDir,
                "Jurnal_Mengajar_${sanitizeFileName(periodLabel)}_${System.currentTimeMillis() % 10000}.xlsx"
            )
            writeWorkbook(file, listOf(sheet))
            shareXlsx(context, file, "Rekap Jurnal Mengajar ($periodLabel)")
            file
        }
    }

    /**
     * Exports Weekly Teaching Schedule (Jadwal Mengajar Mingguan) to Excel (.xlsx).
     */
    fun exportScheduleExcel(
        context: Context,
        schedules: List<TeachingSchedule>,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val ordered = schedules.sortedWith(
                compareBy<TeachingSchedule> { it.dayOfWeek.order }.thenBy { it.startTime }
            )
            val today = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
            val rows = mutableListOf<List<CellVal>>()
            rows.add(listOf(CellVal.Title("JADWAL MENGAJAR MINGGUAN - ${profile.namaSekolah.ifBlank { "D'SAKU GURU" }}")))
            rows.add(listOf(CellVal.Text("Guru: ${profile.namaGuru.ifBlank { "-" }} | NIP: ${profile.nipGuru.ifBlank { "-" }} | Tahun Ajaran: ${profile.tahunAjaran.ifBlank { "-" }}")))
            rows.add(listOf(CellVal.Text("Total Sesi: ${ordered.size} sesi/minggu | Tanggal Ekspor: $today")))
            rows.add(emptyList())
            rows.add(
                listOf(
                    CellVal.Header("No"),
                    CellVal.Header("Hari"),
                    CellVal.Header("Jam Mulai"),
                    CellVal.Header("Jam Selesai"),
                    CellVal.Header("Kelas"),
                    CellVal.Header("Mata Pelajaran"),
                    CellVal.Header("Ruang"),
                    CellVal.Header("Catatan")
                )
            )

            ordered.forEachIndexed { idx, s ->
                rows.add(
                    listOf(
                        CellVal.Number((idx + 1).toDouble()),
                        CellVal.Text(s.dayOfWeek.label),
                        CellVal.Text(s.startTime),
                        CellVal.Text(s.endTime),
                        CellVal.Text(s.classroomName.ifBlank { "-" }),
                        CellVal.Text(s.subject),
                        CellVal.Text(s.room.ifBlank { "Ruang Kelas" }),
                        CellVal.Text(s.notes.ifBlank { "-" })
                    )
                )
            }

            val sheet = ExcelSheetData(
                sheetName = "Jadwal Mengajar",
                rows = rows,
                colWidths = listOf(6.0, 12.0, 12.0, 12.0, 16.0, 26.0, 18.0, 28.0)
            )
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(
                exportDir,
                "Jadwal_Mengajar_${sanitizeFileName(profile.namaGuru.ifBlank { "Guru" })}_${System.currentTimeMillis() % 10000}.xlsx"
            )
            writeWorkbook(file, listOf(sheet))
            shareXlsx(context, file, "Jadwal Mengajar Mingguan")
            file
        }
    }

    /**
     * Exports Automatic Kurikulum Merdeka Rapor Competency Descriptions to Excel (.xlsx) ready for e-Rapor.
     */
    fun exportRaporNarrativeExcel(
        context: Context,
        classroom: Classroom,
        narratives: List<StudentRaporNarrative>,
        customTextOverrides: Map<String, String>,
        subjectLabel: String,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val today = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
            val rows = mutableListOf<List<CellVal>>()
            rows.add(listOf(CellVal.Title("DESKRIPSI CAPAIAN KOMPETENSI RAPOR - ${profile.namaSekolah.ifBlank { "D'SAKU GURU" }}")))
            rows.add(listOf(CellVal.Text("Kelas: ${classroom.name} (${classroom.jenjang.label}) | Mapel: $subjectLabel | Tahun Ajaran: ${classroom.academicYear}")))
            rows.add(listOf(CellVal.Text("Guru: ${profile.namaGuru.ifBlank { classroom.homeroomTeacher }} | Tanggal Ekspor: $today")))
            rows.add(emptyList())
            rows.add(
                listOf(
                    CellVal.Header("No"),
                    CellVal.Header("Nama Lengkap Siswa"),
                    CellVal.Header("NISN"),
                    CellVal.Header("Nilai Rapor"),
                    CellVal.Header("Predikat"),
                    CellVal.Header("Capaian Tertinggi"),
                    CellVal.Header("Perlu Bimbingan"),
                    CellVal.Header("Deskripsi Gabungan (Siap Salin e-Rapor)")
                )
            )

            narratives.forEachIndexed { idx, item ->
                val finalNarrative = customTextOverrides[item.student.id]?.takeIf { it.isNotBlank() }
                    ?: item.combinedNarrative
                rows.add(
                    listOf(
                        CellVal.Number((idx + 1).toDouble()),
                        CellVal.Text(item.student.fullName),
                        CellVal.Text(item.student.nisn.ifBlank { "-" }),
                        if (item.summativeCount == 0) CellVal.Text("-") else CellVal.Number(item.roundedScore.toDouble(), bold = true),
                        CellVal.Text(item.predikat),
                        CellVal.Text(item.highestCompetency),
                        CellVal.Text(item.guidanceCompetency.ifBlank { "-" }),
                        CellVal.Text(finalNarrative)
                    )
                )
            }

            val sheet = ExcelSheetData(
                sheetName = "Deskripsi Rapor",
                rows = rows,
                colWidths = listOf(6.0, 28.0, 15.0, 12.0, 18.0, 40.0, 40.0, 56.0)
            )
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(
                exportDir,
                "Deskripsi_Rapor_${sanitizeFileName(classroom.name)}_${System.currentTimeMillis() % 10000}.xlsx"
            )
            writeWorkbook(file, listOf(sheet))
            shareXlsx(context, file, "Deskripsi Rapor Excel Kelas ${classroom.name}")
            file
        }
    }

    private fun writeWorkbook(targetFile: File, sheets: List<ExcelSheetData>) {
        ZipOutputStream(FileOutputStream(targetFile)).use { zip ->
            fun putXml(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }

            // 1. [Content_Types].xml
            val sheetOverrides = sheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            putXml(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$sheetOverrides
</Types>"""
            )

            // 2. _rels/.rels
            putXml(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            // 3. xl/workbook.xml
            val sheetsXml = sheets.mapIndexed { i, s ->
                val safeName = escapeXml(sanitizeSheetName(s.sheetName))
                """    <sheet name="$safeName" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            putXml(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetsXml
  </sheets>
</workbook>"""
            )

            // 4. xl/_rels/workbook.xml.rels
            val sheetRels = sheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            val stylesRelId = sheets.size + 1
            putXml(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$sheetRels
  <Relationship Id="rId$stylesRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            // 5. xl/styles.xml
            // Style 0: Normal text | Style 1: Bold text | Style 2: Purple Header | Style 3: Title Bold
            putXml(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FF4F35B6"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF4F35B6"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD0D7E2"/></left>
      <right style="thin"><color rgb="FFD0D7E2"/></right>
      <top style="thin"><color rgb="FFD0D7E2"/></top>
      <bottom style="thin"><color rgb="FFD0D7E2"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""
            )

            // 6. Worksheets
            sheets.forEachIndexed { idx, sheet ->
                putXml("xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(sheet))
            }
        }
    }

    private fun buildWorksheetXml(sheet: ExcelSheetData): String {
        val sb = StringBuilder(4096)
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        if (sheet.colWidths.isNotEmpty()) {
            sb.append("<cols>")
            sheet.colWidths.forEachIndexed { index, width ->
                val colNum = index + 1
                sb.append("""<col min="$colNum" max="$colNum" width="$width" customWidth="1"/>""")
            }
            sb.append("</cols>")
        }

        sb.append("<sheetData>")
        sheet.rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cell ->
                val colRef = "${columnName(cIdx)}$rowNum"
                when (cell) {
                    is CellVal.Title -> {
                        val txt = escapeXml(safeSpreadsheetText(cell.text))
                        sb.append("""<c r="$colRef" t="inlineStr" s="3"><is><t>$txt</t></is></c>""")
                    }
                    is CellVal.Header -> {
                        val txt = escapeXml(safeSpreadsheetText(cell.text))
                        sb.append("""<c r="$colRef" t="inlineStr" s="2"><is><t>$txt</t></is></c>""")
                    }
                    is CellVal.Text -> {
                        val style = if (cell.bold) 1 else 0
                        val txt = escapeXml(safeSpreadsheetText(cell.text))
                        sb.append("""<c r="$colRef" t="inlineStr" s="$style"><is><t>$txt</t></is></c>""")
                    }
                    is CellVal.Number -> {
                        val style = if (cell.bold) 1 else 0
                        val numStr = if (cell.value % 1.0 == 0.0) {
                            cell.value.toLong().toString()
                        } else {
                            String.format(Locale.US, "%.2f", cell.value)
                        }
                        sb.append("""<c r="$colRef" s="$style"><v>$numStr</v></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun columnName(zeroBasedIndex: Int): String {
        var n = zeroBasedIndex + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }
}
