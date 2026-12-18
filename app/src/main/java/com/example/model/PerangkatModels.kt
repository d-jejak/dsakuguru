package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GradBahanEnd
import com.example.ui.theme.GradBahanStart
import com.example.ui.theme.GradCpEnd
import com.example.ui.theme.GradCpStart
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.GradKktpEnd
import com.example.ui.theme.GradKktpStart
import com.example.ui.theme.GradLkpdEnd
import com.example.ui.theme.GradLkpdStart
import com.example.ui.theme.GradModulEnd
import com.example.ui.theme.GradModulStart
import com.example.ui.theme.GradP5End
import com.example.ui.theme.GradP5Start
import com.example.ui.theme.GradProsemEnd
import com.example.ui.theme.GradProsemStart
import com.example.ui.theme.GradProtaEnd
import com.example.ui.theme.GradProtaStart
import com.example.ui.theme.GradRaporEnd
import com.example.ui.theme.GradRaporStart
import com.example.ui.theme.GradRemedialEnd
import com.example.ui.theme.GradRemedialStart
import com.example.ui.theme.GradRppEnd
import com.example.ui.theme.GradRppStart
import com.example.ui.theme.GradRubrikEnd
import com.example.ui.theme.GradRubrikStart
import com.example.ui.theme.GradSilabusEnd
import com.example.ui.theme.GradSilabusStart
import com.example.ui.theme.GradSoalEnd
import com.example.ui.theme.GradSoalStart

enum class AppThemeMode(val code: String, val label: String) {
    LIGHT("LIGHT", "Siang"),
    DARK("DARK", "Malam"),
    SYSTEM("SYSTEM", "Otomatis");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}

enum class JenjangPendidikan(
    val code: String,
    val label: String,
    val fullLabel: String,
    val faseSummary: String,
    val jpMinutes: Int
) {
    SD(
        code = "SD",
        label = "SD / MI",
        fullLabel = "Sekolah Dasar (SD/MI)",
        faseSummary = "Fase A–C • Kelas 1–6",
        jpMinutes = 35
    ),
    SMP(
        code = "SMP",
        label = "SMP / MTs",
        fullLabel = "Sekolah Menengah Pertama (SMP/MTs)",
        faseSummary = "Fase D • Kelas 7–9",
        jpMinutes = 40
    );

    companion object {
        fun fromCode(code: String?): JenjangPendidikan =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SD
    }
}

enum class FeatureCategory(val label: String) {
    SEMUA("Semua"),
    PERENCANAAN("Perencanaan"),
    PELAKSANAAN("Pelaksanaan"),
    ASESMEN("Asesmen")
}

enum class FeatureType(
    val code: String,
    val cardTitle: String,
    val shortLabel: String,
    val subtitle: String,
    val category: FeatureCategory,
    val gradientStart: Color,
    val gradientEnd: Color
) {
    PAKET_LENGKAP(
        code = "PAKET_LENGKAP",
        cardTitle = "PAKET LENGKAP 1-KLIK",
        shortLabel = "Paket Lengkap",
        subtitle = "RPP + Silabus + Bahan Ajar / Modul Ajar lengkap sekaligus.",
        category = FeatureCategory.SEMUA,
        gradientStart = GradHeroStart,
        gradientEnd = GradHeroEnd
    ),
    CP_TP_ATP(
        code = "CP_TP_ATP",
        cardTitle = "AI GENERATE CP, TP & ATP",
        shortLabel = "CP, TP & ATP",
        subtitle = "Ekstrak perangkat ajar otomatis.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradCpStart,
        gradientEnd = GradCpEnd
    ),
    PROTA(
        code = "PROTA",
        cardTitle = "AI GENERATE PROTA",
        shortLabel = "PROTA",
        subtitle = "Program Tahunan otomatis standar 2026.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradProtaStart,
        gradientEnd = GradProtaEnd
    ),
    PROSEM(
        code = "PROSEM",
        cardTitle = "AI GENERATE PROSEM",
        shortLabel = "PROSEM",
        subtitle = "Program Semester otomatis terintegrasi PROTA.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradProsemStart,
        gradientEnd = GradProsemEnd
    ),
    KKTP(
        code = "KKTP",
        cardTitle = "AI GENERATE KKTP",
        shortLabel = "KKTP",
        subtitle = "Kriteria ketuntasan standar 2026.",
        category = FeatureCategory.ASESMEN,
        gradientStart = GradKktpStart,
        gradientEnd = GradKktpEnd
    ),
    SILABUS(
        code = "SILABUS",
        cardTitle = "AI GENERATE SILABUS",
        shortLabel = "Silabus",
        subtitle = "Silabus Modern berformat ATP Plus & Rekomendasi Media Kreatif.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradSilabusStart,
        gradientEnd = GradSilabusEnd
    ),
    LKPD(
        code = "LKPD",
        cardTitle = "AI GENERATE LKPD KELOMPOK",
        shortLabel = "LKPD",
        subtitle = "Buat LKPD Kreatif mu dalam Satu Klik.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = GradLkpdStart,
        gradientEnd = GradLkpdEnd
    ),
    RPP(
        code = "RPP",
        cardTitle = "AI GENERATE RPP",
        shortLabel = "RPP",
        subtitle = "Susun perangkat ajar kreatif otomatis.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = GradRppStart,
        gradientEnd = GradRppEnd
    ),
    SOAL(
        code = "SOAL",
        cardTitle = "AI GENERATE SOAL",
        shortLabel = "Soal",
        subtitle = "Instrumen evaluasi detail & terarah.",
        category = FeatureCategory.ASESMEN,
        gradientStart = GradSoalStart,
        gradientEnd = GradSoalEnd
    ),
    MODUL_AJAR(
        code = "MODUL_AJAR",
        cardTitle = "AI GENERATE MODUL AJAR",
        shortLabel = "Modul Ajar",
        subtitle = "Materi interaktif & aktivitas siswa.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = GradModulStart,
        gradientEnd = GradModulEnd
    ),
    MODUL_P5(
        code = "MODUL_P5",
        cardTitle = "AI GENERATE MODUL PROJEK P5",
        shortLabel = "Modul P5",
        subtitle = "Modul projek kokurikuler P5 & 7 Kebiasaan Hebat.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradP5Start,
        gradientEnd = GradP5End
    ),
    BAHAN_AJAR(
        code = "BAHAN_AJAR",
        cardTitle = "AI GENERATE BAHAN AJAR",
        shortLabel = "Bahan Ajar",
        subtitle = "Bacaan siswa, peta konsep, contoh nyata & glosarium.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = GradBahanStart,
        gradientEnd = GradBahanEnd
    ),
    RUBRIK_ASESMEN(
        code = "RUBRIK_ASESMEN",
        cardTitle = "AI GENERATE RUBRIK & ASESMEN",
        shortLabel = "Rubrik Nilai",
        subtitle = "Rubrik praktik, presentasi, proyek, sikap & diagnostik.",
        category = FeatureCategory.ASESMEN,
        gradientStart = GradRubrikStart,
        gradientEnd = GradRubrikEnd
    ),
    REMEDIAL_PENGAYAAN(
        code = "REMEDIAL_PENGAYAAN",
        cardTitle = "AI GENERATE REMEDIAL & PENGAYAAN",
        shortLabel = "Remedial",
        subtitle = "Program pendampingan ulang & tantangan siswa mahir.",
        category = FeatureCategory.ASESMEN,
        gradientStart = GradRemedialStart,
        gradientEnd = GradRemedialEnd
    ),
    DESKRIPSI_RAPOR(
        code = "DESKRIPSI_RAPOR",
        cardTitle = "AI GENERATE DESKRIPSI RAPOR",
        shortLabel = "Narasi Rapor",
        subtitle = "Narasi capaian kompetensi rapor Kurikulum Merdeka.",
        category = FeatureCategory.ASESMEN,
        gradientStart = GradRaporStart,
        gradientEnd = GradRaporEnd
    );

    companion object {
        val gridFeatures: List<FeatureType> = listOf(
            CP_TP_ATP, PROTA, PROSEM,
            MODUL_P5, RPP, MODUL_AJAR,
            BAHAN_AJAR, LKPD, KKTP,
            SOAL, RUBRIK_ASESMEN, REMEDIAL_PENGAYAAN,
            DESKRIPSI_RAPOR
        )

        fun fromCode(code: String): FeatureType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RPP
    }
}

enum class KelasJenjang(
    val jenjang: JenjangPendidikan,
    val label: String,
    val fase: String
) {
    // SD (Fase A - C)
    KELAS_1(JenjangPendidikan.SD, "Kelas 1 SD", "Fase A"),
    KELAS_2(JenjangPendidikan.SD, "Kelas 2 SD", "Fase A"),
    KELAS_3(JenjangPendidikan.SD, "Kelas 3 SD", "Fase B"),
    KELAS_4(JenjangPendidikan.SD, "Kelas 4 SD", "Fase B"),
    KELAS_5(JenjangPendidikan.SD, "Kelas 5 SD", "Fase C"),
    KELAS_6(JenjangPendidikan.SD, "Kelas 6 SD", "Fase C"),

    // SMP (Fase D)
    KELAS_7(JenjangPendidikan.SMP, "Kelas 7 SMP", "Fase D"),
    KELAS_8(JenjangPendidikan.SMP, "Kelas 8 SMP", "Fase D"),
    KELAS_9(JenjangPendidikan.SMP, "Kelas 9 SMP", "Fase D");

    companion object {
        fun forJenjang(jenjang: JenjangPendidikan): List<KelasJenjang> =
            entries.filter { it.jenjang == jenjang }
    }
}

object CurriculumData {
    val mapelSd: List<String> = listOf(
        "Matematika",
        "Bahasa Indonesia",
        "IPAS",
        "Pendidikan Pancasila",
        "Seni Budaya",
        "PJOK",
        "Bahasa Inggris",
        "Pendidikan Agama"
    )

    val mapelSmp: List<String> = listOf(
        "Matematika",
        "Bahasa Indonesia",
        "Bahasa Inggris",
        "IPA",
        "IPS",
        "Pendidikan Pancasila",
        "Informatika",
        "Seni Budaya",
        "PJOK",
        "Prakarya",
        "Pendidikan Agama"
    )

    fun mataPelajaranFor(jenjang: JenjangPendidikan): List<String> =
        if (jenjang == JenjangPendidikan.SD) mapelSd else mapelSmp

    val semesterList: List<String> = listOf(
        "Semester 1 (Ganjil)",
        "Semester 2 (Genap)"
    )

    fun alokasiWaktuFor(jenjang: JenjangPendidikan): List<String> =
        if (jenjang == JenjangPendidikan.SD) {
            listOf(
                "2 x 35 Menit (1 Pertemuan)",
                "4 x 35 Menit (2 Pertemuan)",
                "6 x 35 Menit (3 Pertemuan)"
            )
        } else {
            listOf(
                "2 x 40 Menit (1 Pertemuan)",
                "3 x 40 Menit (1 Pertemuan)",
                "4 x 40 Menit (2 Pertemuan)",
                "6 x 40 Menit (3 Pertemuan)"
            )
        }

    val modelPembelajaranList: List<String> = listOf(
        "Problem Based Learning (PBL)",
        "Project Based Learning (PjBL)",
        "Discovery Learning",
        "Inquiry Learning",
        "Cooperative Learning",
        "Deep Learning (Mindful, Meaningful, Joyful)"
    )

    // --- Opsi Khusus Soal & Asesmen ---
    val jenisAsesmenList: List<String> = listOf(
        "Ulangan Harian / Formatif",
        "STS / PTS (Tengah Semester)",
        "SAS / PAS (Akhir Semester)",
        "Latihan / Remedial",
        "Asesmen AKM (Literasi & Numerasi)"
    )

    val bentukSoalList: List<String> = listOf(
        "Pilihan Ganda (PG)",
        "PG Kompleks",
        "Isian Singkat",
        "Uraian / Esai",
        "Benar / Salah",
        "Menjodohkan"
    )

    val jumlahSoalList: List<Int> = listOf(5, 10, 15, 20, 25, 30)

    val jumlahOpsiPgList: List<String> = listOf(
        "3 Opsi (A–C)",
        "4 Opsi (A–D)",
        "5 Opsi (A–E)"
    )

    val tingkatKesulitanSoalList: List<String> = listOf(
        "Mudah (C1–C2 / LOTS)",
        "Sedang (C3 / MOTS)",
        "Campuran Proporsional (LOTS–HOTS)",
        "HOTS & Penalaran (C4–C6)"
    )

    val kelengkapanSoalList: List<String> = listOf(
        "Kisi-Kisi Soal",
        "Kunci Jawaban",
        "Pembahasan & Rubrik Skor"
    )

    // --- Opsi Khusus LKPD ---
    val formatLkpdList: List<String> = listOf(
        "Kelompok (3–5 Siswa)",
        "Berpasangan (2 Siswa)",
        "Individu / Mandiri"
    )

    val jenisAktivitasLkpdList: List<String> = listOf(
        "Studi Kasus & Diskusi",
        "Eksperimen / Praktikum",
        "Proyek Mini & Karya",
        "Observasi Lingkungan",
        "Permainan / Teka-Teki Edukatif"
    )

    val kelengkapanLkpdList: List<String> = listOf(
        "Alat & Bahan",
        "Rubrik Penilaian",
        "Kunci Jawaban Guru"
    )

    // --- Opsi Khusus RPP & Modul Ajar ---
    val fokusStrategiRppList: List<String> = listOf(
        "Pembelajaran Berdiferensiasi",
        "Deep Learning (Mindful, Meaningful, Joyful)",
        "Integrasi Profil Pelajar Pancasila",
        "Berbasis Literasi & Numerasi",
        "Berbasis Media Digital / Interaktif"
    )

    val kelengkapanModulList: List<String> = listOf(
        "Peta Konsep",
        "Bahan Bacaan Siswa",
        "LKPD Mini",
        "Glosarium",
        "Refleksi & Uji Pemahaman",
        "Pengayaan & Remedial"
    )

    // --- Opsi Khusus PROTA & PROSEM ---
    val jpPerMingguList: List<String> = listOf(
        "2 JP / Minggu",
        "3 JP / Minggu",
        "4 JP / Minggu",
        "5 JP / Minggu",
        "6 JP / Minggu"
    )

    val mingguEfektifTahunanList: List<String> = listOf(
        "34 Minggu Efektif",
        "36 Minggu Efektif",
        "38 Minggu Efektif"
    )

    val mingguEfektifSemesterList: List<String> = listOf(
        "16 Minggu Efektif",
        "18 Minggu Efektif",
        "20 Minggu Efektif"
    )

    val agendaEvaluasiProsemList: List<String> = listOf(
        "Asesmen Formatif",
        "Sumatif Lingkup Materi",
        "STS / PTS",
        "SAS / PAS",
        "Remedial & Pengayaan"
    )

    // --- Opsi Khusus CP, TP & ATP ---
    val cakupanAtpList: List<String> = listOf(
        "Satu Topik / Unit Materi",
        "Satu Semester Penuh",
        "Satu Tahun Ajaran Penuh"
    )

    val jumlahTpTargetList: List<String> = listOf(
        "3–4 TP",
        "5–6 TP",
        "7–10 TP"
    )

    val orientasiTpList: List<String> = listOf(
        "Kombinasi Bloom + Profil Pelajar Pancasila",
        "Taksonomi Bloom Revisi (C1–C6)",
        "Pemahaman Bermakna (6 Aspek UbD)"
    )

    // --- Opsi Khusus KKTP ---
    val pendekatanKktpList: List<String> = listOf(
        "Lengkap (3 Pendekatan Sekaligus)",
        "Deskripsi Kriteria",
        "Rubrik 4 Tingkat (BB–Mahir)",
        "Interval Nilai (0–100%)"
    )

    val batasTuntasKktpList: List<String> = listOf(
        "Minimal 70% (Cakap)",
        "Minimal 75% (Cakap)",
        "Minimal 80% (Cakap)"
    )

    val tindakLanjutKktpList: List<String> = listOf(
        "Remedial & Pengayaan",
        "Rekapitulasi Nilai Kelas",
        "Instrumen Observasi"
    )

    // --- Opsi Khusus Silabus ---
    val cakupanSilabusList: List<String> = listOf(
        "Semester 1 (Ganjil)",
        "Semester 2 (Genap)",
        "1 Tahun Penuh (Sem 1 & 2)"
    )

    val fokusMediaSilabusList: List<String> = listOf(
        "Kombinasi Konkret + Digital",
        "Media Konkret & Alat Peraga",
        "Media Digital & Interaktif",
        "Berbasis Lingkungan Sekitar"
    )

    // --- Opsi Khusus Paket Lengkap ---
    val komponenPaketList: List<String> = listOf(
        "RPP / Modul Ajar",
        "Silabus ATP Plus",
        "Bahan Ajar Siswa",
        "Mini LKPD",
        "Soal Evaluasi & Kunci"
    )

    // --- Opsi Khusus Modul Projek P5 / Kokurikuler ---
    val temaP5List: List<String> = listOf(
        "Gaya Hidup Berkelanjutan",
        "Kearifan Lokal",
        "Bhinneka Tunggal Ika",
        "Bangunlah Jiwa dan Raganya",
        "Kewirausahaan",
        "Rekayasa dan Teknologi",
        "7 Kebiasaan Anak Indonesia Hebat"
    )

    val dimensiP5List: List<String> = listOf(
        "Beriman & Berakhlak Mulia",
        "Berkebinekaan Global",
        "Bergotong Royong",
        "Mandiri",
        "Bernalar Kritis",
        "Kreatif"
    )

    val durasiP5List: List<String> = listOf(
        "1 Pekan Blok (18–20 JP)",
        "2 Pekan Blok (36 JP)",
        "1 Bulan Terjadwal (32 JP)",
        "1 Semester (64 JP)"
    )

    val produkP5List: List<String> = listOf(
        "Pameran Karya / Poster",
        "Pentas / Presentasi Kelompok",
        "Produk Nyata / Daur Ulang",
        "Kampanye Digital / Video Pendek",
        "Aksi Sosial Lingkungan"
    )

    // --- Opsi Khusus Bahan Ajar & Ringkasan Materi ---
    val gayaBahanAjarList: List<String> = listOf(
        "Naratif Ramah Siswa & Contoh Nyata",
        "Ringkasan Poin Padat & Terstruktur",
        "Berbasis Cerita / Studi Kasus Kontekstual",
        "Tanya-Jawab Interaktif (FAQ Konsep)"
    )

    val kedalamanBahanAjarList: List<String> = listOf(
        "Dasar / Pengenalan Konsep",
        "Menengah / Standar Kurikulum",
        "Pengayaan / Pendalaman Lanjutan"
    )

    val komponenBahanAjarList: List<String> = listOf(
        "Peta Konsep",
        "Uraian Materi & Contoh",
        "Fakta Menarik / Tahukah Kamu",
        "Glosarium Kosakata",
        "Rangkuman Inti",
        "Latihan Cepat & Kunci"
    )

    // --- Opsi Khusus Rubrik & Asesmen Praktik/Proyek ---
    val jenisRubrikList: List<String> = listOf(
        "Rubrik Penilaian Proyek / Produk",
        "Rubrik Presentasi & Diskusi",
        "Rubrik Praktikum / Unjuk Kerja",
        "Lembar Observasi Sikap & Kolaborasi",
        "Asesmen Diagnostik Awal"
    )

    val skalaRubrikList: List<String> = listOf(
        "Skala 1–4 (Perlu Bimbingan – Sangat Baik)",
        "Skala 4 Tingkat KM (Baru Berkembang – Mahir)",
        "Daftar Ceklis (Ya / Belum)"
    )

    val kelengkapanRubrikList: List<String> = listOf(
        "Aspek & Indikator Terukur",
        "Format Lembar Pengamatan Kelas",
        "Rumus Konversi Nilai 0–100",
        "Panduan Umpan Balik Siswa"
    )

    // --- Opsi Khusus Program Remedial & Pengayaan ---
    val fokusRemedialList: List<String> = listOf(
        "Lengkap (Remedial + Pengayaan)",
        "Khusus Program Remedial Saja",
        "Khusus Program Pengayaan Saja"
    )

    val strategiRemedialList: List<String> = listOf(
        "Bimbingan Perorangan / Kelompok Kecil",
        "Pembelajaran Ulang Metode Sederhana",
        "Tutor Sebaya (Peer Teaching)",
        "Latihan Soal Bertahap (Scaffolding)"
    )

    val tantanganPengayaanList: List<String> = listOf(
        "Soal HOTS & Pemecahan Masalah",
        "Mini Riset / Proyek Mandiri",
        "Eksplorasi Studi Kasus Nyata",
        "Tutor Sebaya & Presentasi"
    )

    val formatRemedialList: List<String> = listOf(
        "Soal Latihan Remedial & Kunci",
        "Tugas Tantangan Pengayaan",
        "Tabel Nilai Sebelum & Sesudah"
    )

    // --- Opsi Khusus Deskripsi Rapor Kurikulum Merdeka ---
    val kategoriCapaianRaporList: List<String> = listOf(
        "Sangat Baik / Mahir (90–100)",
        "Baik / Cakap (80–89)",
        "Cukup / Layak (70–79)",
        "Perlu Bimbingan (< 70)"
    )

    val gayaBahasaRaporList: List<String> = listOf(
        "Resmi & Positif Standar e-Rapor",
        "Hangat & Memotivasi (Ramah Orang Tua)",
        "Ringkas Padat (Siap Copy ≤ 300 Karakter)"
    )

    val variasiRaporList: List<String> = listOf(
        "2 Variasi per Kategori",
        "3 Variasi per Kategori",
        "5 Variasi per Kategori"
    )

    fun topikSuggestions(mapel: String, kelas: KelasJenjang): List<String> {
        if (kelas.jenjang == JenjangPendidikan.SMP) {
            return when (mapel) {
                "Matematika" -> when (kelas) {
                    KelasJenjang.KELAS_7 -> listOf("Bilangan Bulat & Pecahan Aljabar", "Persamaan & Pertidaksamaan Linear Satu Variabel", "Perbandingan Senilai & Berbalik Nilai")
                    KelasJenjang.KELAS_8 -> listOf("Teorema Pythagoras & Aplikasinya", "Sistem Persamaan Linear Dua Variabel (SPLDV)", "Statistika: Mean, Median, Modus")
                    else -> listOf("Fungsi Kuadrat & Grafik Parabola", "Transformasi Geometri (Refleksi, Rotasi, Dilatasi)", "Bangun Ruang Sisi Lengkung & Peluang")
                }
                "IPA" -> listOf(
                    "Klasifikasi Makhluk Hidup & Ekosistem",
                    "Sistem Pencernaan & Pernapasan Manusia",
                    "Hukum Newton, Gaya, Usaha dan Energi",
                    "Listrik Dinamis & Kemagnetan"
                )
                "IPS" -> listOf(
                    "Konektivitas Antarruang & Interaksi Sosial",
                    "Aktivitas Ekonomi, Permintaan & Penawaran",
                    "Keragaman Budaya & Sejarah Pergerakan Nasional",
                    "Globalisasi & Ekonomi Kreatif Indonesia"
                )
                "Bahasa Indonesia" -> listOf(
                    "Menulis Teks Deskripsi & Teks Eksposisi",
                    "Menganalisis Struktur Teks Berita & Persuasi",
                    "Teks Laporan Hasil Observasi & Diskusi"
                )
                "Bahasa Inggris" -> listOf(
                    "Descriptive Text: Describing People & Places",
                    "Recount Text: Unforgettable Experience",
                    "Procedure Text & Imperative Sentences"
                )
                "Informatika" -> listOf(
                    "Berpikir Komputasional, Algoritma & Dekomposisi",
                    "Analisis Data & Pengolahan Lembar Kerja",
                    "Keamanan Digital & Etika Bermedia Sosial"
                )
                "Pendidikan Pancasila" -> listOf(
                    "Norma, UUD 1945 & Hak Kewajiban Warga Negara",
                    "Bhinneka Tunggal Ika & Toleransi di Era Digital",
                    "Demokrasi Pancasila & Sumpah Pemuda"
                )
                else -> listOf(
                    "Eksplorasi Konsep & Proyek Kolaboratif SMP",
                    "Analisis Studi Kasus Kontekstual Fase D",
                    "Praktik Keterampilan & Presentasi Karya"
                )
            }
        }

        return when (mapel) {
            "Matematika" -> when (kelas) {
                KelasJenjang.KELAS_1, KelasJenjang.KELAS_2 -> listOf("Penjumlahan & Pengurangan Bilangan Cacah", "Mengenal Bangun Datar", "Pengukuran Panjang dengan Satuan Tidak Baku")
                KelasJenjang.KELAS_3, KelasJenjang.KELAS_4 -> listOf("Pecahan Senilai & Desimal", "Keliling dan Luas Bangun Datar", "Perkalian & Pembagian Bilangan Cacah")
                else -> listOf("Volume Kubus dan Balok", "Operasi Hitung Pecahan Campuran", "Penyajian Data Diagram Batang & Lingkaran")
            }
            "IPAS" -> listOf(
                "Siklus Air dan Pelestarian Lingkungan",
                "Bagian Tubuh Tumbuhan dan Fotosintesis",
                "Perubahan Wujud Benda dalam Kehidupan Sehari-hari",
                "Sistem Tata Surya dan Rotasi Bumi"
            )
            "Bahasa Indonesia" -> listOf(
                "Memahami Gagasan Pokok Teks Narasi",
                "Menulis Teks Prosedur Sederhana",
                "Kalimat Efektif dan Kosakata Baru",
                "Membaca Nyaring dan Cerita Fabel"
            )
            "Pendidikan Pancasila" -> listOf(
                "Pengamalan Nilai Pancasila di Sekolah",
                "Keberagaman Budaya dan Gotong Royong",
                "Hak dan Kewajiban Anak di Rumah & Sekolah"
            )
            else -> listOf(
                "Eksplorasi Konsep Dasar & Praktik Kontekstual",
                "Proyek Kreatif Kolaboratif Siswa SD",
                "Penerapan Materi dalam Kehidupan Sehari-hari"
            )
        }
    }
}

data class PerangkatSpecificOptions(
    // SOAL (Asesmen & Bank Soal)
    val jenisAsesmen: String = CurriculumData.jenisAsesmenList.first(),
    val bentukSoal: Set<String> = setOf("Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"),
    val jumlahSoal: Int = 15,
    val jumlahOpsiPg: String = "4 Opsi (A–D)",
    val tingkatKesulitan: String = "Campuran Proporsional (LOTS–HOTS)",
    val kelengkapanSoal: Set<String> = setOf("Kisi-Kisi Soal", "Kunci Jawaban", "Pembahasan & Rubrik Skor"),

    // LKPD
    val formatLkpd: String = CurriculumData.formatLkpdList.first(),
    val jenisAktivitasLkpd: String = CurriculumData.jenisAktivitasLkpdList.first(),
    val kelengkapanLkpd: Set<String> = setOf("Alat & Bahan", "Rubrik Penilaian", "Kunci Jawaban Guru"),

    // RPP
    val fokusStrategiRpp: String = CurriculumData.fokusStrategiRppList.first(),

    // MODUL AJAR
    val kelengkapanModul: Set<String> = setOf(
        "Peta Konsep",
        "Bahan Bacaan Siswa",
        "LKPD Mini",
        "Glosarium",
        "Refleksi & Uji Pemahaman"
    ),

    // PROTA & PROSEM
    val jpPerMinggu: String = "4 JP / Minggu",
    val mingguEfektifTahunan: String = "36 Minggu Efektif",
    val mingguEfektifSemester: String = "18 Minggu Efektif",
    val sertakanKokurikulerP5: Boolean = true,
    val agendaEvaluasiProsem: Set<String> = setOf(
        "Asesmen Formatif",
        "Sumatif Lingkup Materi",
        "STS / PTS",
        "SAS / PAS"
    ),

    // CP, TP & ATP
    val cakupanAtp: String = "Satu Semester Penuh",
    val jumlahTpTarget: String = "5–6 TP",
    val orientasiTp: String = CurriculumData.orientasiTpList.first(),

    // KKTP
    val pendekatanKktp: String = CurriculumData.pendekatanKktpList.first(),
    val batasTuntasKktp: String = "Minimal 75% (Cakap)",
    val tindakLanjutKktp: Set<String> = setOf("Remedial & Pengayaan", "Rekapitulasi Nilai Kelas"),

    // SILABUS
    val cakupanSilabus: String = CurriculumData.cakupanSilabusList.first(),
    val fokusMediaSilabus: String = CurriculumData.fokusMediaSilabusList.first(),

    // PAKET LENGKAP
    val komponenPaket: Set<String> = setOf(
        "RPP / Modul Ajar",
        "Silabus ATP Plus",
        "Bahan Ajar Siswa",
        "Mini LKPD",
        "Soal Evaluasi & Kunci"
    ),

    // MODUL PROJEK P5 / KOKURIKULER
    val temaP5: String = CurriculumData.temaP5List.first(),
    val dimensiP5: Set<String> = setOf("Bergotong Royong", "Bernalar Kritis", "Kreatif"),
    val durasiP5: String = CurriculumData.durasiP5List.first(),
    val produkP5: String = CurriculumData.produkP5List.first(),

    // BAHAN AJAR & RINGKASAN MATERI
    val gayaBahanAjar: String = CurriculumData.gayaBahanAjarList.first(),
    val kedalamanBahanAjar: String = "Menengah / Standar Kurikulum",
    val komponenBahanAjar: Set<String> = setOf(
        "Peta Konsep",
        "Uraian Materi & Contoh",
        "Glosarium Kosakata",
        "Rangkuman Inti",
        "Latihan Cepat & Kunci"
    ),

    // RUBRIK & ASESMEN PRAKTIK/PROYEK
    val jenisRubrik: String = CurriculumData.jenisRubrikList.first(),
    val skalaRubrik: String = CurriculumData.skalaRubrikList.first(),
    val kelengkapanRubrik: Set<String> = setOf(
        "Aspek & Indikator Terukur",
        "Format Lembar Pengamatan Kelas",
        "Rumus Konversi Nilai 0–100"
    ),

    // REMEDIAL & PENGAYAAN
    val fokusRemedial: String = CurriculumData.fokusRemedialList.first(),
    val strategiRemedial: String = CurriculumData.strategiRemedialList.first(),
    val tantanganPengayaan: String = CurriculumData.tantanganPengayaanList.first(),
    val formatRemedial: Set<String> = setOf(
        "Soal Latihan Remedial & Kunci",
        "Tugas Tantangan Pengayaan",
        "Tabel Nilai Sebelum & Sesudah"
    ),

    // DESKRIPSI RAPOR KURIKULUM MERDEKA
    val kategoriCapaianRapor: Set<String> = setOf(
        "Sangat Baik / Mahir (90–100)",
        "Baik / Cakap (80–89)",
        "Cukup / Layak (70–79)",
        "Perlu Bimbingan (< 70)"
    ),
    val gayaBahasaRapor: String = CurriculumData.gayaBahasaRaporList.first(),
    val variasiRapor: String = "3 Variasi per Kategori"
)

data class TeacherProfile(
    val namaGuru: String = "Ibu Siti Rahmawati, S.Pd.",
    val nipGuru: String = "19880512 201503 2 004",
    val namaSekolah: String = "SDN / SMPN 01 Nusantara",
    val kepalaSekolah: String = "Bapak Ahmad Fauzi, M.Pd.",
    val nipKepalaSekolah: String = "19750418 200012 1 002",
    val kota: String = "Bandung",
    val tahunAjaran: String = "2026/2027",
    val defaultJenjang: JenjangPendidikan = JenjangPendidikan.SD
)

data class GenerationRequest(
    val featureType: FeatureType,
    val jenjang: JenjangPendidikan,
    val kelas: KelasJenjang,
    val mapel: String,
    val topik: String,
    val semester: String,
    val alokasiWaktu: String,
    val modelPembelajaran: String,
    val catatanKhusus: String,
    val teacherProfile: TeacherProfile,
    val specificOptions: PerangkatSpecificOptions = PerangkatSpecificOptions()
)

data class PerangkatDocument(
    val id: String,
    val featureType: FeatureType,
    val judul: String,
    val kelas: String,
    val fase: String,
    val mapel: String,
    val semester: String,
    val topik: String,
    val alokasiWaktu: String,
    val konten: String,
    val namaGuru: String,
    val namaSekolah: String,
    val createdAt: Long,
    val syncedToSupabase: Boolean
)

sealed interface SupabaseConnectionState {
    data object NotConfigured : SupabaseConnectionState
    data object Checking : SupabaseConnectionState
    data class Connected(val message: String) : SupabaseConnectionState
    data class Error(val message: String) : SupabaseConnectionState
}
