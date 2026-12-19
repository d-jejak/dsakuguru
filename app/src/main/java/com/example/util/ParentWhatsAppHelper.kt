package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.Student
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
}
