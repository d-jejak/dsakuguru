package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.DayOfWeekId
import com.example.model.SchoolTeacherLeave
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates an official, strictly non-PII A4 PDF executive summary for the Principal
 * (totals of teachers, students, classes, empty classes, leave/inval, daily attendance aggregates).
 */
object SchoolPdfReportExporter {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f

    fun exportAndShare(
        context: Context,
        schoolName: String,
        npsn: String,
        principalName: String,
        snapshot: SchoolOperationalSnapshot,
        leavesToday: List<SchoolTeacherLeave>
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = 48f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 27, 75)
            textSize = 15f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(67, 56, 202)
            textSize = 11.5f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            isFakeBoldText = true
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - 50f) {
                pdf.finishPage(page)
                pageNum += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        val printDate = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(Date())
        val dayLabel = DayOfWeekId.fromOrder(snapshot.selectedDayOrder).label

        canvas.drawText("LAPORAN OPERASIONAL SEKOLAH", MARGIN, y, titlePaint)
        y += 17f
        canvas.drawText("${schoolName.ifBlank { "Satuan Pendidikan" }}  •  NPSN: $npsn", MARGIN, y, boldPaint)
        y += 14f
        canvas.drawText("Kepala Sekolah: $principalName  •  Dicetak: $printDate", MARGIN, y, subPaint)
        y += 10f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 20f

        canvas.drawText("1. RINGKASAN STATISTIK UTAMA", MARGIN, y, sectionPaint)
        y += 16f
        val summaryLines = listOf(
            "Total Guru Terdata : ${snapshot.totalTeachers} guru",
            "Total Siswa (Agregat Kelas) : ${snapshot.totalStudents} siswa",
            "Total Rombel / Kelas : ${snapshot.totalClassrooms} kelas",
            "Jadwal Mengajar ($dayLabel) : ${snapshot.schedulesOnDay.size} sesi",
            "Kelas Kosong ($dayLabel) : ${snapshot.emptyClassroomsOnDay.size} kelas",
            "Jurnal Mengajar Hari Ini : ${snapshot.todayJournalsCount} entri",
            "Presensi Hari Ini : H ${snapshot.todayAttendanceTotals.hadir} | S ${snapshot.todayAttendanceTotals.sakit} | I ${snapshot.todayAttendanceTotals.izin} | A ${snapshot.todayAttendanceTotals.alpa} (${snapshot.todayAttendanceTotals.presentPercent}% hadir)",
            "Total Arsip Perangkat Ajar : ${snapshot.totalDocuments} dokumen"
        )
        summaryLines.forEach {
            ensureSpace(15f)
            canvas.drawText("• $it", MARGIN + 6f, y, bodyPaint)
            y += 14f
        }

        y += 10f
        ensureSpace(36f)
        canvas.drawText("2. LAPORAN IZIN / SAKIT GURU (${leavesToday.size})", MARGIN, y, sectionPaint)
        y += 16f
        if (leavesToday.isEmpty()) {
            canvas.drawText("Tidak ada laporan izin atau sakit guru pada hari ini.", MARGIN + 6f, y, subPaint)
            y += 14f
        } else {
            leavesToday.forEach { lv ->
                ensureSpace(26f)
                val subText = if (lv.substituteName.isNotBlank()) "Inval: ${lv.substituteName}" else "Belum ada guru pengganti"
                canvas.drawText("• ${lv.fullName} (${lv.type.label}) — ${lv.status.label} | $subText", MARGIN + 6f, y, boldPaint)
                y += 12f
                val classesTxt = if (lv.affectedClasses.isNotEmpty()) "Kelas terdampak: ${lv.affectedClasses.joinToString(", ")}" else "Tidak ada kelas terjadwal"
                canvas.drawText("  $classesTxt${if (lv.note.isNotBlank()) " • Catatan: ${lv.note.take(70)}" else ""}", MARGIN + 6f, y, subPaint)
                y += 14f
            }
        }

        y += 10f
        ensureSpace(36f)
        canvas.drawText("3. DAFTAR KELAS KOSONG — $dayLabel (${snapshot.emptyClassroomsOnDay.size})", MARGIN, y, sectionPaint)
        y += 16f
        if (snapshot.emptyClassroomsOnDay.isEmpty()) {
            canvas.drawText("Seluruh kelas sudah memiliki jadwal mengajar pada hari $dayLabel.", MARGIN + 6f, y, subPaint)
            y += 14f
        } else {
            snapshot.emptyClassroomsOnDay.forEach { cls ->
                ensureSpace(15f)
                canvas.drawText("• Kelas ${cls.name} (${cls.studentsCount} siswa)", MARGIN + 6f, y, bodyPaint)
                y += 13f
            }
        }

        y += 10f
        ensureSpace(36f)
        canvas.drawText("4. JADWAL GURU MENGAJAR — $dayLabel (${snapshot.schedulesOnDay.size})", MARGIN, y, sectionPaint)
        y += 16f
        if (snapshot.schedulesOnDay.isEmpty()) {
            canvas.drawText("Belum ada jadwal mengajar terdata untuk hari $dayLabel.", MARGIN + 6f, y, subPaint)
            y += 14f
        } else {
            snapshot.schedulesOnDay.take(40).forEach { row ->
                ensureSpace(14f)
                val line = "${row.startTime}–${row.endTime}  |  Kls ${row.classroomName}  |  ${row.subject}  —  ${row.teacherName}"
                canvas.drawText(line.take(95), MARGIN + 6f, y, bodyPaint)
                y += 13f
            }
        }

        y += 16f
        ensureSpace(20f)
        canvas.drawText("Catatan Privasi: Laporan ini hanya berisi rekap operasional agregat tanpa data pribadi siswa.", MARGIN, y, subPaint)

        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileTag = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val outFile = File(outDir, "Laporan_Sekolah_${npsn}_$fileTag.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan Operasional Sekolah $schoolName ($npsn)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Bagikan Laporan PDF Sekolah"))
        outFile
    }
}
