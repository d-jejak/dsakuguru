package com.example.util

import com.example.model.Classroom
import com.example.model.FeatureType
import com.example.model.JenjangPendidikan
import com.example.model.KelasJenjang
import com.example.model.KurikulumMerdekaCatalog
import com.example.model.PerangkatDocument

/**
 * Generates instant, editable pedagogical recommendations for Teaching Journals
 * (Materi/TP, Kegiatan Pembelajaran, Refleksi & Hambatan Siswa, and Tindak Lanjut)
 * so teachers can pick a topic, attach class proof photo, and save in seconds.
 */
object SmartJournalAutofill {

    enum class ActivityStyle(val label: String) {
        DISKUSI_LKPD("Diskusi & LKPD"),
        PRAKTIK("Praktik / Eksplorasi"),
        PBL_KASUS("PBL / Studi Kasus"),
        KUIS_EVALUASI("Latihan & Asesmen")
    }

    enum class ReflectionMood(val label: String) {
        KONDUSIF("Kondusif & Antusias"),
        SEBAGIAN_BIMBINGAN("Sebagian Perlu Bimbingan"),
        KENDALA_WAKTU("Kendala Waktu / Media")
    }

    enum class FollowUpPlan(val label: String) {
        PENGAYAAN_REMEDIAL("Pengayaan & Remedial"),
        LATIHAN_MANDIRI("Latihan Mandiri"),
        PENDAMPINGAN_KHUSUS("Pendampingan Khusus")
    }

    fun inferKelasJenjang(
        classroom: Classroom?,
        fallbackJenjang: JenjangPendidikan = JenjangPendidikan.SD
    ): KelasJenjang {
        val jenjang = classroom?.jenjang ?: fallbackJenjang
        val raw = "${classroom?.gradeLevel.orEmpty()} ${classroom?.name.orEmpty()}"
        val digit = Regex("1[0-2]|[1-9]").find(raw)?.value?.toIntOrNull()
        return when (jenjang) {
            JenjangPendidikan.SD -> when (digit) {
                1 -> KelasJenjang.KELAS_1
                2 -> KelasJenjang.KELAS_2
                3 -> KelasJenjang.KELAS_3
                4 -> KelasJenjang.KELAS_4
                5 -> KelasJenjang.KELAS_5
                6 -> KelasJenjang.KELAS_6
                else -> KelasJenjang.KELAS_4
            }
            JenjangPendidikan.SMP -> when (digit) {
                7 -> KelasJenjang.KELAS_7
                8 -> KelasJenjang.KELAS_8
                9 -> KelasJenjang.KELAS_9
                else -> KelasJenjang.KELAS_7
            }
            JenjangPendidikan.SMA -> when (digit) {
                10 -> KelasJenjang.KELAS_10
                11 -> KelasJenjang.KELAS_11
                12 -> KelasJenjang.KELAS_12
                else -> KelasJenjang.KELAS_10
            }
            JenjangPendidikan.SMK -> when (digit) {
                10 -> KelasJenjang.KELAS_10_SMK
                11 -> KelasJenjang.KELAS_11_SMK
                12 -> KelasJenjang.KELAS_12_SMK
                else -> KelasJenjang.KELAS_10_SMK
            }
        }
    }

    fun suggestedTopics(
        classroom: Classroom?,
        subject: String,
        savedDocuments: List<PerangkatDocument> = emptyList(),
        fallbackJenjang: JenjangPendidikan = JenjangPendidikan.SD
    ): List<String> {
        val cleanSubject = subject.trim().ifBlank { classroom?.subjectFocus?.trim().orEmpty() }
        val kelas = inferKelasJenjang(classroom, fallbackJenjang)
        val month = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        val currentSemester = if (month in java.util.Calendar.JULY..java.util.Calendar.DECEMBER) {
            "Semester 1 (Ganjil)"
        } else {
            "Semester 2 (Genap)"
        }
        val fromDocs = savedDocuments
            .filter { doc ->
                cleanSubject.isBlank() ||
                    doc.mapel.contains(cleanSubject, ignoreCase = true) ||
                    cleanSubject.contains(doc.mapel, ignoreCase = true)
            }
            .map { it.topik.trim() }
            .filter { it.isNotBlank() }

        val catalogTopics = if (cleanSubject.isNotBlank()) {
            KurikulumMerdekaCatalog.topicsForFeature(
                featureType = FeatureType.RPP,
                kelas = kelas,
                mapel = cleanSubject,
                semester = currentSemester
            )
        } else {
            listOf(
                "Pemahaman Konsep Inti & Diskusi Kontekstual",
                "Eksplorasi Masalah Sehari-hari & Presentasi",
                "Praktik Terbimbing & Pemecahan Masalah",
                "Penguatan Literasi, Numerasi & Asesmen Formatif"
            )
        }

        return (fromDocs + catalogTopics)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)
    }

    fun buildActivities(
        subject: String,
        topic: String,
        style: ActivityStyle = ActivityStyle.DISKUSI_LKPD
    ): String {
        val mapel = subject.trim().ifBlank { "pelajaran" }
        val tp = topic.trim().ifBlank { "materi pokok hari ini" }
        return when (style) {
            ActivityStyle.DISKUSI_LKPD ->
                "Apersepsi & penyampaian tujuan belajar $mapel tentang $tp; siswa menyimak penjelasan konsep inti, berdiskusi kelompok mengerjakan LKPD, mempresentasikan hasil, lalu menyimpulkan bersama."
            ActivityStyle.PRAKTIK ->
                "Guru mendemonstrasikan langkah inti pada materi $tp; siswa melakukan praktik/eksplorasi terbimbing secara berkelompok, mencatat temuan, dan merefleksikan hasilnya di depan kelas."
            ActivityStyle.PBL_KASUS ->
                "Guru menyajikan pemantik studi kasus nyata terkait $tp; siswa menganalisis masalah, merumuskan solusi bersama kelompok, memaparkan gagasan, dan menerima penguatan konsep."
            ActivityStyle.KUIS_EVALUASI ->
                "Review cepat materi $tp melalui tanya jawab interaktif, dilanjutkan latihan soal/asesmen formatif mandiri serta pembahasan langsung untuk meluruskan miskonsepsi."
        }
    }

    fun buildReflection(
        topic: String,
        presentCount: Int,
        absentCount: Int,
        mood: ReflectionMood = ReflectionMood.KONDUSIF
    ): String {
        val tp = topic.trim().ifBlank { "materi hari ini" }
        val attendanceNote = when {
            presentCount > 0 && absentCount > 0 -> " ($presentCount siswa hadir, $absentCount tidak hadir)"
            presentCount > 0 -> " ($presentCount siswa hadir penuh)"
            else -> ""
        }
        return when (mood) {
            ReflectionMood.KONDUSIF ->
                "Pembelajaran $tp berlangsung kondusif dan interaktif$attendanceNote. Mayoritas siswa antusias berpartisipasi serta mampu memahami konsep utama dengan baik."
            ReflectionMood.SEBAGIAN_BIMBINGAN ->
                "Sebagian besar siswa memahami $tp$attendanceNote, namun beberapa siswa masih memerlukan bimbingan konkret dan latihan bertahap pada soal penerapan."
            ReflectionMood.KENDALA_WAKTU ->
                "Antusiasme siswa cukup baik pada materi $tp$attendanceNote, namun waktu diskusi kelompok sedikit padat sehingga sesi presentasi perlu dioptimalkan pada pertemuan berikutnya."
        }
    }

    fun buildFollowUp(
        topic: String,
        absentCount: Int,
        plan: FollowUpPlan = FollowUpPlan.PENGAYAAN_REMEDIAL
    ): String {
        val tp = topic.trim().ifBlank { "materi hari ini" }
        val absentSuffix = if (absentCount > 0) {
            " Materi ringkas & tugas susulan dikirimkan bagi $absentCount siswa yang tidak hadir."
        } else {
            ""
        }
        val base = when (plan) {
            FollowUpPlan.PENGAYAAN_REMEDIAL ->
                "Memberikan soal pengayaan HOTS untuk siswa yang sudah tuntas dan bimbingan remedial singkat bagi siswa yang masih kesulitan pada materi $tp."
            FollowUpPlan.LATIHAN_MANDIRI ->
                "Memberikan latihan mandiri terarah di rumah tentang $tp serta menyiapkan penguatan apersepsi di awal pertemuan berikutnya."
            FollowUpPlan.PENDAMPINGAN_KHUSUS ->
                "Menjadwalkan pendampingan kelompok kecil dan tutor sebaya agar seluruh siswa mencapai ketercapaian TP pada materi $tp."
        }
        return base + absentSuffix
    }
}
