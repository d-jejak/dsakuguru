package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.Student
import com.example.model.StudentAttendanceRecap
import com.example.model.StudentDevelopmentNote
import com.example.model.TeacherProfile

enum class ParentWaTemplate(val label: String) {
    ATTENDANCE_SUMMARY("Info Kehadiran"),
    DEVELOPMENT_UPDATE("Laporan Perkembangan"),
    PARENT_MEETING("Undangan Diskusi")
}

object ParentWhatsAppHelper {

    /**
     * Normalizes an Indonesian phone number to international WhatsApp format without '+'.
     * Examples: "0812-3456-7890" -> "6281234567890", "+62 812..." -> "62812...", "812..." -> "62812..."
     * Returns null if the input does not contain a valid phone number (9..15 digits).
     */
    fun normalizeIndonesiaPhone(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 9) return null
        val normalized = when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
        return normalized.takeIf { it.length in 10..15 }
    }

    fun buildTemplateMessage(
        template: ParentWaTemplate,
        student: Student,
        classroomName: String,
        teacherProfile: TeacherProfile,
        hadirCount: Int,
        sakitCount: Int,
        izinCount: Int,
        alpaCount: Int,
        latestNote: StudentDevelopmentNote?
    ): String {
        val teacherName = teacherProfile.namaGuru.ifBlank { "Wali Kelas / Guru" }
        val schoolName = teacherProfile.namaSekolah.ifBlank { "Sekolah" }
        val kelasText = classroomName.ifBlank { "-" }

        return when (template) {
            ParentWaTemplate.ATTENDANCE_SUMMARY -> buildString {
                appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali dari *${student.fullName}* (Kelas $kelasText).")
                appendLine()
                appendLine("Perkenalkan, saya $teacherName dari $schoolName. Berikut kami sampaikan rekap kehadiran ananda di kelas:")
                appendLine("• Hadir : $hadirCount hari")
                appendLine("• Sakit : $sakitCount hari")
                appendLine("• Izin  : $izinCount hari")
                appendLine("• Alpa  : $alpaCount hari")
                if (alpaCount > 0) {
                    appendLine()
                    appendLine("Mohon konfirmasi dan kerja sama Bapak/Ibu terkait ketidakhadiran ananda agar proses belajar tetap optimal.")
                }
                appendLine()
                append("Terima kasih atas perhatian dan dukungan Bapak/Ibu. Hormat kami, $teacherName.")
            }

            ParentWaTemplate.DEVELOPMENT_UPDATE -> buildString {
                appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali dari *${student.fullName}* (Kelas $kelasText).")
                appendLine()
                appendLine("Saya $teacherName ($schoolName) ingin menyampaikan catatan perkembangan ananda di sekolah:")
                if (latestNote != null) {
                    appendLine("• Kategori : ${latestNote.category.label} (${latestNote.dateIso})")
                    appendLine("• Hal      : ${latestNote.title}")
                    if (latestNote.content.isNotBlank()) {
                        appendLine("• Uraian   : ${latestNote.content}")
                    }
                    if (latestNote.followUp.isNotBlank()) {
                        appendLine("• Tindak Lanjut : ${latestNote.followUp}")
                    }
                } else if (student.notes.isNotBlank()) {
                    appendLine("• Catatan Guru : ${student.notes}")
                } else {
                    appendLine("Ananda mengikuti kegiatan belajar di kelas dengan baik. Mari terus kita dukung kebiasaan belajar positifnya di rumah.")
                }
                appendLine()
                append("Terima kasih atas kerja sama Bapak/Ibu. Hormat kami, $teacherName.")
            }

            ParentWaTemplate.PARENT_MEETING -> buildString {
                appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali dari *${student.fullName}* (Kelas $kelasText).")
                appendLine()
                appendLine("Saya $teacherName dari $schoolName bermaksud mengajak Bapak/Ibu untuk berdiskusi singkat mengenai perkembangan belajar ananda.")
                appendLine("Mohon kiranya Bapak/Ibu dapat menginformasikan waktu luang yang sesuai untuk berkomunikasi atau bertemu di sekolah.")
                appendLine()
                append("Atas perhatian dan kerja samanya, kami ucapkan terima kasih. Hormat kami, $teacherName.")
            }
        }
    }

    fun buildNoteShareMessage(
        student: Student,
        classroomName: String,
        teacherProfile: TeacherProfile,
        note: StudentDevelopmentNote
    ): String {
        val teacherName = teacherProfile.namaGuru.ifBlank { "Guru" }
        val schoolName = teacherProfile.namaSekolah.ifBlank { "Sekolah" }
        return buildString {
            appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali dari *${student.fullName}* (Kelas $classroomName).")
            appendLine()
            appendLine("Berikut catatan perkembangan ananda pada ${note.dateIso}:")
            appendLine("• Kategori : ${note.category.label}")
            appendLine("• Judul    : ${note.title}")
            if (note.content.isNotBlank()) {
                appendLine("• Catatan  : ${note.content}")
            }
            if (note.followUp.isNotBlank()) {
                appendLine("• Saran / Tindak Lanjut : ${note.followUp}")
            }
            appendLine()
            append("Terima kasih atas pendampingannya di rumah. Salam hangat, $teacherName ($schoolName).")
        }
    }

    fun buildRaporShareMessage(
        student: Student,
        classroomName: String,
        teacherProfile: TeacherProfile,
        subjectLabel: String,
        finalScoreText: String,
        predikat: String,
        narrative: String
    ): String {
        val teacherName = teacherProfile.namaGuru.ifBlank { "Guru" }
        val schoolName = teacherProfile.namaSekolah.ifBlank { "Sekolah" }
        return buildString {
            appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali dari *${student.fullName}* (Kelas $classroomName).")
            appendLine()
            appendLine("Berikut ringkasan capaian belajar ananda pada mata pelajaran *$subjectLabel*:")
            appendLine("• Nilai Akhir : $finalScoreText ($predikat)")
            appendLine("• Deskripsi Capaian :")
            appendLine(narrative)
            appendLine()
            append("Terima kasih atas dukungan Bapak/Ibu dalam mendampingi belajar ananda. Hormat kami, $teacherName ($schoolName).")
        }
    }

    fun openWhatsApp(context: Context, rawPhone: String, message: String): Result<Unit> {
        val normalized = normalizeIndonesiaPhone(rawPhone)
            ?: return Result.failure(
                IllegalArgumentException("Nomor WhatsApp orang tua belum valid. Contoh format: 081234567890.")
            )
        val encoded = Uri.encode(message.trim())
        val uri = Uri.parse("https://wa.me/$normalized?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(
                IllegalStateException("WhatsApp atau peramban tidak ditemukan di perangkat ini.")
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Gagal membuka WhatsApp: ${e.message ?: "terjadi kendala."}")
            )
        }
    }

    private val waGroupUrlRegex = Regex(
        pattern = "(?:https?://)?(?:www\\.)?chat\\.whatsapp\\.com/([A-Za-z0-9_-]{8,})",
        option = RegexOption.IGNORE_CASE
    )

    /**
     * Extracts and normalizes a WhatsApp Group invite link from raw user input
     * (handles pasted invite text, missing https://, or full URL).
     */
    fun normalizeWhatsAppGroupLink(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val match = waGroupUrlRegex.find(trimmed) ?: return null
        val inviteCode = match.groupValues.getOrNull(1)?.trim().orEmpty()
        if (inviteCode.length < 8) return null
        return "https://chat.whatsapp.com/$inviteCode"
    }

    /**
     * Builds a neat daily class attendance recap ready to post into the Class WhatsApp Group.
     */
    fun buildDailyClassAttendanceMessage(
        classroom: Classroom,
        dateDisplay: String,
        students: List<Student>,
        dayRecordMap: Map<String, AttendanceRecord>,
        teacherProfile: TeacherProfile,
        includeAbsentNames: Boolean = true
    ): String {
        val schoolName = teacherProfile.namaSekolah.ifBlank { "Sekolah" }
        val teacherName = teacherProfile.namaGuru.ifBlank { classroom.homeroomTeacher.ifBlank { "Wali Kelas" } }

        val hadirList = students.filter { dayRecordMap[it.id]?.status == AttendanceStatus.HADIR }
        val sakitList = students.filter { dayRecordMap[it.id]?.status == AttendanceStatus.SAKIT }
        val izinList = students.filter { dayRecordMap[it.id]?.status == AttendanceStatus.IZIN }
        val alpaList = students.filter { dayRecordMap[it.id]?.status == AttendanceStatus.ALPA }
        val unfilledCount = (students.size - (hadirList.size + sakitList.size + izinList.size + alpaList.size)).coerceAtLeast(0)

        return buildString {
            appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali siswa *Kelas ${classroom.name}*.")
            appendLine()
            appendLine("*INFO KEHADIRAN SISWA HARIAN*")
            appendLine("Sekolah : $schoolName")
            appendLine("Kelas   : ${classroom.name} (${classroom.jenjang.code})")
            appendLine("Hari/Tgl: $dateDisplay")
            appendLine()
            appendLine("*Ringkasan Kehadiran (${students.size} siswa):*")
            appendLine("• Hadir : ${hadirList.size} siswa")
            appendLine("• Sakit : ${sakitList.size} siswa")
            appendLine("• Izin  : ${izinList.size} siswa")
            appendLine("• Alpa  : ${alpaList.size} siswa")
            if (unfilledCount > 0) {
                appendLine("• Belum tercatat : $unfilledCount siswa")
            }

            val totalAbsent = sakitList.size + izinList.size + alpaList.size
            if (totalAbsent == 0 && hadirList.isNotEmpty() && unfilledCount == 0) {
                appendLine()
                appendLine("Alhamdulillah, seluruh siswa *Kelas ${classroom.name}* hadir lengkap hari ini.")
            } else if (includeAbsentNames && totalAbsent > 0) {
                appendLine()
                appendLine("*Rincian Siswa Tidak Hadir:*")
                if (sakitList.isNotEmpty()) {
                    appendLine("• Sakit : ${sakitList.joinToString(", ") { it.fullName }}")
                }
                if (izinList.isNotEmpty()) {
                    appendLine("• Izin  : ${izinList.joinToString(", ") { it.fullName }}")
                }
                if (alpaList.isNotEmpty()) {
                    appendLine("• Alpa  : ${alpaList.joinToString(", ") { it.fullName }}")
                }
            }

            appendLine()
            if (alpaList.isNotEmpty()) {
                appendLine("Bagi orang tua ananda yang belum ada keterangan (Alpa), mohon konfirmasi ke wali kelas. Bagi yang sakit, semoga lekas sembuh.")
                appendLine()
            } else if (sakitList.isNotEmpty()) {
                appendLine("Semoga ananda yang sedang sakit segera diberi kesembuhan dan dapat kembali belajar bersama.")
                appendLine()
            }
            append("Terima kasih atas perhatian dan kerja sama Bapak/Ibu. Hormat kami, *$teacherName*.")
        }
    }

    /**
     * Builds a class attendance summary for a period (Bulan Ini / Semua Waktu) for the Class WA Group.
     */
    fun buildPeriodRecapClassAttendanceMessage(
        classroom: Classroom,
        periodLabel: String,
        recaps: List<StudentAttendanceRecap>,
        teacherProfile: TeacherProfile,
        includeAttentionNames: Boolean = true
    ): String {
        val schoolName = teacherProfile.namaSekolah.ifBlank { "Sekolah" }
        val teacherName = teacherProfile.namaGuru.ifBlank { classroom.homeroomTeacher.ifBlank { "Wali Kelas" } }

        val totalH = recaps.sumOf { it.hadir }
        val totalS = recaps.sumOf { it.sakit }
        val totalI = recaps.sumOf { it.izin }
        val totalA = recaps.sumOf { it.alpa }
        val grandTotal = totalH + totalS + totalI + totalA
        val overallPercent = if (grandTotal == 0) 0 else ((totalH * 100f) / grandTotal).toInt()
        val attentionStudents = recaps.filter { it.alpa > 0 || (it.totalDays > 0 && it.attendancePercent < 80) }

        return buildString {
            appendLine("Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali siswa *Kelas ${classroom.name}*.")
            appendLine()
            appendLine("*REKAP KEHADIRAN KELAS ($periodLabel)*")
            appendLine("Sekolah : $schoolName")
            appendLine("Kelas   : ${classroom.name} (${recaps.size} siswa)")
            appendLine("Persentase Kehadiran : *$overallPercent%*")
            appendLine("• Total Hadir : $totalH")
            appendLine("• Total Sakit : $totalS")
            appendLine("• Total Izin  : $totalI")
            appendLine("• Total Alpa  : $totalA")

            if (includeAttentionNames && attentionStudents.isNotEmpty()) {
                appendLine()
                appendLine("*Catatan Ketidakhadiran Perlu Perhatian:*")
                attentionStudents.take(15).forEach { r ->
                    appendLine("• ${r.student.fullName} (H:${r.hadir}, S:${r.sakit}, I:${r.izin}, A:${r.alpa})")
                }
            }

            appendLine()
            append("Mari bersama kita jaga kedisiplinan dan semangat kehadiran ananda. Terima kasih, *$teacherName*.")
        }
    }

    /**
     * Opens WhatsApp (or WhatsApp Business) directly with pre-filled message so the teacher
     * simply taps their Class Group and sends (2 taps, no server/bot needed).
     * Falls back to Android's share chooser if WhatsApp is not installed.
     */
    fun shareTextToWhatsAppChooser(context: Context, message: String): Result<Unit> {
        val cleanText = message.trim()
        if (cleanText.isBlank()) {
            return Result.failure(IllegalArgumentException("Isi pesan tidak boleh kosong."))
        }

        val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in waPackages) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, cleanText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(waIntent)
                return Result.success(Unit)
            } catch (_: ActivityNotFoundException) {
                // Try next WhatsApp package or fallback to system chooser
            }
        }

        return try {
            val genericIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, cleanText)
            }
            val chooser = Intent.createChooser(genericIntent, "Bagikan Rekap Kehadiran ke Grup WA").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Gagal membuka menu berbagi: ${e.message ?: "terjadi kendala."}")
            )
        }
    }

    /**
     * Copies the recap text to clipboard and jumps directly into the saved WhatsApp Group link,
     * so the teacher only needs to tap Paste -> Send inside the group.
     */
    fun copyMessageAndOpenWhatsAppGroup(
        context: Context,
        rawGroupLink: String,
        message: String
    ): Result<Unit> {
        val normalizedUrl = normalizeWhatsAppGroupLink(rawGroupLink)
            ?: return Result.failure(
                IllegalArgumentException("Link Grup WA belum valid. Contoh: https://chat.whatsapp.com/AbCdEfGh1234")
            )
        copyToClipboard(context, "Rekap Kehadiran Kelas", message.trim())
        return openWhatsAppGroupOnly(context, normalizedUrl)
    }

    fun openWhatsAppGroupOnly(context: Context, rawGroupLink: String): Result<Unit> {
        val normalizedUrl = normalizeWhatsAppGroupLink(rawGroupLink)
            ?: return Result.failure(
                IllegalArgumentException("Link Grup WA belum valid. Contoh: https://chat.whatsapp.com/AbCdEfGh1234")
            )
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("WhatsApp atau peramban tidak ditemukan di perangkat ini."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal membuka Grup WA: ${e.message ?: "terjadi kendala."}"))
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

