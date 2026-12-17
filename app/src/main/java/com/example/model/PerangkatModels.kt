package com.example.model

import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.GradProsemEnd
import com.example.ui.theme.GradProsemStart
import com.example.ui.theme.GradProtaEnd
import com.example.ui.theme.GradProtaStart
import com.example.ui.theme.GradRppEnd
import com.example.ui.theme.GradRppStart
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
    );

    companion object {
        val gridFeatures: List<FeatureType> = listOf(
            CP_TP_ATP, PROTA, PROSEM,
            KKTP, SILABUS, LKPD,
            RPP, SOAL, MODUL_AJAR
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
    val teacherProfile: TeacherProfile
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
