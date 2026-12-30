package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GradAtpEnd
import com.example.ui.theme.GradAtpStart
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
import com.example.ui.theme.GradTpEnd
import com.example.ui.theme.GradTpStart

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
    ),
    SMA(
        code = "SMA",
        label = "SMA / MA",
        fullLabel = "Sekolah Menengah Atas (SMA/MA)",
        faseSummary = "Fase E–F • Kelas 10–12",
        jpMinutes = 45
    ),
    SMK(
        code = "SMK",
        label = "SMK / MAK",
        fullLabel = "Sekolah Menengah Kejuruan (SMK/MAK)",
        faseSummary = "Fase E–F • Kelas 10–12",
        jpMinutes = 45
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
    CP(
        code = "CP",
        cardTitle = "AI GENERATE CP",
        shortLabel = "CP",
        subtitle = "Analisis Capaian Pembelajaran per fase & elemen.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradCpStart,
        gradientEnd = GradCpEnd
    ),
    TP(
        code = "TP",
        cardTitle = "AI GENERATE TP",
        shortLabel = "TP",
        subtitle = "Rumusan Tujuan Pembelajaran operasional & terukur.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradTpStart,
        gradientEnd = GradTpEnd
    ),
    ATP(
        code = "ATP",
        cardTitle = "AI GENERATE ATP",
        shortLabel = "ATP",
        subtitle = "Alur urutan TP, estimasi JP & peta pertemuan.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = GradAtpStart,
        gradientEnd = GradAtpEnd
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
        cardTitle = "BANK SOAL & PAKET UJIAN",
        shortLabel = "Bank Soal",
        subtitle = "Paket UH/STS/SAS siap fotokopi: kisi-kisi, kunci terpisah & rubrik.",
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
    ),

    // --- Administrasi Khusus Guru BK (Bimbingan & Konseling) ---
    BK_RPL_KLASIKAL(
        code = "BK_RPL_KLASIKAL",
        cardTitle = "RPL BIMBINGAN KLASIKAL",
        shortLabel = "RPL Klasikal",
        subtitle = "Rencana pelaksanaan layanan bimbingan klasikal.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF0D9488),
        gradientEnd = Color(0xFF2DD4BF)
    ),
    BK_KONSELING_INDIVIDU(
        code = "BK_KONSELING_INDIVIDU",
        cardTitle = "RPL KONSELING INDIVIDU",
        shortLabel = "Konseling Indiv.",
        subtitle = "Panduan & rencana sesi konseling perorangan.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF7C3AED),
        gradientEnd = Color(0xFFA78BFA)
    ),
    BK_KONSELING_KELOMPOK(
        code = "BK_KONSELING_KELOMPOK",
        cardTitle = "RPL KONSELING KELOMPOK",
        shortLabel = "Konseling Kel.",
        subtitle = "Rancangan layanan bimbingan & konseling kelompok.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF2563EB),
        gradientEnd = Color(0xFF60A5FA)
    ),
    BK_PROTA_PROSEM(
        code = "BK_PROTA_PROSEM",
        cardTitle = "PROTA & PROSEM BK",
        shortLabel = "PROTA BK",
        subtitle = "Program tahunan & semester 4 bidang layanan BK.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF059669),
        gradientEnd = Color(0xFF34D399)
    ),
    BK_AKPD_ASESMEN(
        code = "BK_AKPD_ASESMEN",
        cardTitle = "ASESMEN AKPD & KEBUTUHAN",
        shortLabel = "AKPD / Asesmen",
        subtitle = "Angket kebutuhan peserta didik & sosiometri.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFFD97706),
        gradientEnd = Color(0xFFFBBF24)
    ),
    BK_LAPORAN_LAYANAN(
        code = "BK_LAPORAN_LAYANAN",
        cardTitle = "LAPORAN HASIL LAYANAN BK",
        shortLabel = "Laporan BK",
        subtitle = "Evaluasi proses, hasil & tindak lanjut layanan.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFF0284C7),
        gradientEnd = Color(0xFF38BDF8)
    ),
    BK_HOME_VISIT(
        code = "BK_HOME_VISIT",
        cardTitle = "HOME VISIT & PANGGILAN ORTU",
        shortLabel = "Home Visit",
        subtitle = "Surat kunjungan rumah, panggilan & berita acara.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFFE11D48),
        gradientEnd = Color(0xFFFB7185)
    ),
    BK_MATERI_LAYANAN(
        code = "BK_MATERI_LAYANAN",
        cardTitle = "MATERI / MODUL LAYANAN BK",
        shortLabel = "Materi BK",
        subtitle = "Bahan tayang pribadi, sosial, belajar & karir.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF9333EA),
        gradientEnd = Color(0xFFC084FC)
    ),
    BK_CATATAN_ANEKDOT(
        code = "BK_CATATAN_ANEKDOT",
        cardTitle = "CATATAN KASUS & RUJUKAN",
        shortLabel = "Catatan Anekdot",
        subtitle = "Format anekdot, konferensi kasus & alih tangan.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFF4F46E5),
        gradientEnd = Color(0xFF818CF8)
    ),
    BK_PEMINATAN_KARIER(
        code = "BK_PEMINATAN_KARIER",
        cardTitle = "PEMINATAN & PERENCANAAN KARIER",
        shortLabel = "Peminatan & Karier",
        subtitle = "Panduan mapel pilihan SMA & studi lanjut.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFFEA580C),
        gradientEnd = Color(0xFFFB923C)
    ),
    BK_BIMBINGAN_KELOMPOK(
        code = "BK_BIMBINGAN_KELOMPOK",
        cardTitle = "BIMBINGAN KELOMPOK & KELAS BESAR",
        shortLabel = "Bimbingan Kel.",
        subtitle = "RPL bimbingan kelompok & lintas kelas besar.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF0891B2),
        gradientEnd = Color(0xFF22D3EE)
    ),
    BK_LKPD_ICE_BREAKING(
        code = "BK_LKPD_ICE_BREAKING",
        cardTitle = "LKPD & ICE BREAKING BK",
        shortLabel = "LKPD & Ice Break",
        subtitle = "Lembar kerja siswa & permainan dinamika kelas.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFFDB2777),
        gradientEnd = Color(0xFFF472B6)
    ),
    BK_JURNAL_AGENDA(
        code = "BK_JURNAL_AGENDA",
        cardTitle = "JURNAL HARIAN & AGENDA KERJA BK",
        shortLabel = "Jurnal & Agenda",
        subtitle = "Buku harian layanan & jadwal agenda kerja BK.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF65A30D),
        gradientEnd = Color(0xFFA3E635)
    ),
    BK_ADMINISTRASI_SURAT(
        code = "BK_ADMINISTRASI_SURAT",
        cardTitle = "ADMINISTRASI SURAT BK",
        shortLabel = "Surat BK",
        subtitle = "Surat panggilan ortu, alih tangan & konferensi kasus.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFFBE123C),
        gradientEnd = Color(0xFFFB7185)
    ),
    BK_EVALUASI_UCA(
        code = "BK_EVALUASI_UCA",
        cardTitle = "EVALUASI PROSES & HASIL (UCA)",
        shortLabel = "Evaluasi UCA",
        subtitle = "Instrumen penilaian proses & hasil layanan UCA.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFF0369A1),
        gradientEnd = Color(0xFF38BDF8)
    ),
    BK_SOP(
        code = "BK_SOP",
        cardTitle = "SOP TATA KELOLA BK",
        shortLabel = "SOP BK",
        subtitle = "18 dokumen SOP penyelenggaraan layanan BK.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF334155),
        gradientEnd = Color(0xFF64748B)
    ),

    // --- Administrasi Khusus Kepala Sekolah ---
    KS_RKT_RKJM(
        code = "KS_RKT_RKJM",
        cardTitle = "PROGRAM KERJA (RKT / RKJM)",
        shortLabel = "RKT / RKJM",
        subtitle = "Rencana kerja tahunan berbasis Rapor Pendidikan.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF4F46E5),
        gradientEnd = Color(0xFF818CF8)
    ),
    KS_SUPERVISI_AKADEMIK(
        code = "KS_SUPERVISI_AKADEMIK",
        cardTitle = "INSTRUMEN SUPERVISI GURU",
        shortLabel = "Supervisi Guru",
        subtitle = "Pra-observasi, observasi kelas & pasca-observasi.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFF0D9488),
        gradientEnd = Color(0xFF2DD4BF)
    ),
    KS_SK_PEMBAGIAN_TUGAS(
        code = "KS_SK_PEMBAGIAN_TUGAS",
        cardTitle = "KUMPULAN SK KEPALA SEKOLAH",
        shortLabel = "SK Sekolah",
        subtitle = "SK Tugas, SPMB, KSP, BOSP, TPPK, Ujian, GTK & lainnya.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF7C3AED),
        gradientEnd = Color(0xFFA78BFA)
    ),
    KS_SURAT_DINAS(
        code = "KS_SURAT_DINAS",
        cardTitle = "KUMPULAN SURAT DINAS SEKOLAH",
        shortLabel = "Surat Dinas",
        subtitle = "Edaran, undangan, tugas, SKL, mutasi, rekomendasi & berita acara.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF2563EB),
        gradientEnd = Color(0xFF60A5FA)
    ),
    KS_NOTULEN_RAPAT(
        code = "KS_NOTULEN_RAPAT",
        cardTitle = "NOTULEN RAPAT DEWAN GURU",
        shortLabel = "Notulen Rapat",
        subtitle = "Risalah rapat, keputusan & rencana tindak lanjut.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF059669),
        gradientEnd = Color(0xFF34D399)
    ),
    KS_EVALUASI_PKG(
        code = "KS_EVALUASI_PKG",
        cardTitle = "EVALUASI KINERJA GURU (PKG)",
        shortLabel = "Evaluasi PKG",
        subtitle = "Rekap pembinaan, umpan balik & rekomendasi.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFFD97706),
        gradientEnd = Color(0xFFFBBF24)
    ),
    KS_KOSP(
        code = "KS_KOSP",
        cardTitle = "DRAF KOSP / KURIKULUM SEKOLAH",
        shortLabel = "Draf KOSP",
        subtitle = "Visi-misi, karakteristik & pengorganisasian.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF9333EA),
        gradientEnd = Color(0xFFC084FC)
    ),
    KS_PROPOSAL_LPJ(
        code = "KS_PROPOSAL_LPJ",
        cardTitle = "PROPOSAL & LPJ KEGIATAN",
        shortLabel = "Proposal / LPJ",
        subtitle = "Draf proposal program & pertanggungjawaban.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF0284C7),
        gradientEnd = Color(0xFF38BDF8)
    ),
    KS_PIDATO_SAMBUTAN(
        code = "KS_PIDATO_SAMBUTAN",
        cardTitle = "PIDATO & SAMBUTAN RESMI",
        shortLabel = "Pidato Resmi",
        subtitle = "Naskah sambutan upacara, rapat komite & acara.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFFE11D48),
        gradientEnd = Color(0xFFFB7185)
    ),
    KS_RKAS_BOS(
        code = "KS_RKAS_BOS",
        cardTitle = "RKAS & ANGGARAN BOS",
        shortLabel = "RKAS & BOS",
        subtitle = "Perencanaan anggaran, prioritas BOSP & rekap kas.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF0F766E),
        gradientEnd = Color(0xFF14B8A6)
    ),
    KS_SUPERVISI_TENDIK(
        code = "KS_SUPERVISI_TENDIK",
        cardTitle = "SUPERVISI TENAGA KEPENDIDIKAN",
        shortLabel = "Supervisi Tendik",
        subtitle = "Instrumen penilaian TU, perpus, lab & layanan.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFF0369A1),
        gradientEnd = Color(0xFF38BDF8)
    ),
    KS_SOP_SEKOLAH(
        code = "KS_SOP_SEKOLAH",
        cardTitle = "SOP TATA KELOLA SEKOLAH",
        shortLabel = "SOP Sekolah",
        subtitle = "Prosedur standar PPDB, izin GTK, K3, aset & BOS.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF334155),
        gradientEnd = Color(0xFF64748B)
    ),
    KS_PERATURAN_SEKOLAH(
        code = "KS_PERATURAN_SEKOLAH",
        cardTitle = "TATA TERTIB & PAKTA INTEGRITAS",
        shortLabel = "Tata Tertib",
        subtitle = "Tata tertib, kode etik GTK & pakta integritas.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF9F1239),
        gradientEnd = Color(0xFFF43F5E)
    ),
    KS_AKREDITASI_EDS(
        code = "KS_AKREDITASI_EDS",
        cardTitle = "EDS & KESIAPAN AKREDITASI",
        shortLabel = "EDS & Akreditasi",
        subtitle = "Evaluasi diri sekolah, bukti fisik & RTL mutu.",
        category = FeatureCategory.ASESMEN,
        gradientStart = Color(0xFF6D28D9),
        gradientEnd = Color(0xFFA78BFA)
    ),
    KS_KALENDER_AGENDA(
        code = "KS_KALENDER_AGENDA",
        cardTitle = "KALENDER PENDIDIKAN & AGENDA",
        shortLabel = "Kalender Agenda",
        subtitle = "Kalender sekolah, agenda bulanan & jadwal ujian.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF4338CA),
        gradientEnd = Color(0xFF6366F1)
    ),
    KS_SARPRAS_ASET(
        code = "KS_SARPRAS_ASET",
        cardTitle = "SARPRAS & INVENTARIS ASET",
        shortLabel = "Sarpras & Aset",
        subtitle = "Inventaris, pemeliharaan, BA aset & K3 sekolah.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFFB45309),
        gradientEnd = Color(0xFFF59E0B)
    ),
    KS_KEPEGAWAIAN_GTK(
        code = "KS_KEPEGAWAIAN_GTK",
        cardTitle = "PENGELOLAAN & PEMBINAAN GTK",
        shortLabel = "Kelola GTK",
        subtitle = "Kombel/IHT, beban kerja, pengantar pangkat & disiplin.",
        category = FeatureCategory.PERENCANAAN,
        gradientStart = Color(0xFF1D4ED8),
        gradientEnd = Color(0xFF60A5FA)
    ),
    KS_MOU_KEMITRAAN(
        code = "KS_MOU_KEMITRAAN",
        cardTitle = "KEMITRAAN, MOU & KOMITE",
        shortLabel = "MoU & Komite",
        subtitle = "Draf MoU mitra, program komite & BA kerja sama.",
        category = FeatureCategory.PELAKSANAAN,
        gradientStart = Color(0xFF047857),
        gradientEnd = Color(0xFF34D399)
    );

    val isBkFeature: Boolean
        get() = code.startsWith("BK_")

    val isPrincipalFeature: Boolean
        get() = code.startsWith("KS_")

    val isSpecialRoleFeature: Boolean
        get() = isBkFeature || isPrincipalFeature

    companion object {
        val gridFeatures: List<FeatureType> = listOf(
            CP, TP, ATP,
            PROTA, PROSEM, MODUL_P5,
            RPP, MODUL_AJAR, BAHAN_AJAR,
            LKPD, KKTP, SOAL,
            RUBRIK_ASESMEN, REMEDIAL_PENGAYAAN, DESKRIPSI_RAPOR
        )

        /**
         * 15 tombol layanan BK tersusun rapi dalam grid 3 kolom × 5 baris (tanpa sub-menu).
         * Dokumen SOP Tata Kelola BK (18 standar) ditampilkan sebagai kartu aksi terpisah di bawah grid.
         */
        val bkGridFeatures: List<FeatureType> = listOf(
            // Baris 1: Asesmen & Perencanaan
            BK_AKPD_ASESMEN, BK_PEMINATAN_KARIER, BK_PROTA_PROSEM,
            // Baris 2: Klasikal, Kelompok & Konseling Individu
            BK_RPL_KLASIKAL, BK_BIMBINGAN_KELOMPOK, BK_KONSELING_INDIVIDU,
            // Baris 3: Konseling Kelompok, Materi & LKPD/Ice Breaking
            BK_KONSELING_KELOMPOK, BK_MATERI_LAYANAN, BK_LKPD_ICE_BREAKING,
            // Baris 4: Pencatatan, Kunjungan Rumah & Anekdot
            BK_JURNAL_AGENDA, BK_HOME_VISIT, BK_CATATAN_ANEKDOT,
            // Baris 5: Administrasi Surat, Evaluasi UCA & Laporan
            BK_ADMINISTRASI_SURAT, BK_EVALUASI_UCA, BK_LAPORAN_LAYANAN
        )

        /**
         * 18 fitur administrasi Kepala Sekolah tersusun rapi dalam grid 3 kolom × 6 baris.
         */
        val principalGridFeatures: List<FeatureType> = listOf(
            // Baris 1: Perencanaan Strategis & Kurikulum
            KS_RKT_RKJM, KS_KOSP, KS_RKAS_BOS,
            // Baris 2: Supervisi & Evaluasi Mutu
            KS_SUPERVISI_AKADEMIK, KS_SUPERVISI_TENDIK, KS_EVALUASI_PKG,
            // Baris 3: Tata Usaha, SK & Persuratan
            KS_SK_PEMBAGIAN_TUGAS, KS_SURAT_DINAS, KS_NOTULEN_RAPAT,
            // Baris 4: Regulasi, SOP & Akreditasi
            KS_SOP_SEKOLAH, KS_PERATURAN_SEKOLAH, KS_AKREDITASI_EDS,
            // Baris 5: Kesiswaan, GTK & Sarpras
            KS_KALENDER_AGENDA, KS_SARPRAS_ASET, KS_KEPEGAWAIAN_GTK,
            // Baris 6: Program Kegiatan, Kemitraan & Komunikasi
            KS_PROPOSAL_LPJ, KS_MOU_KEMITRAAN, KS_PIDATO_SAMBUTAN
        )

        fun gridFeaturesFor(role: UserRole): List<FeatureType> = when (role) {
            UserRole.GURU_BK -> bkGridFeatures
            UserRole.KEPALA_SEKOLAH -> principalGridFeatures
            UserRole.GURU, UserRole.ADMIN -> gridFeatures
        }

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
    KELAS_9(JenjangPendidikan.SMP, "Kelas 9 SMP", "Fase D"),

    // SMA (Fase E - F)
    KELAS_10(JenjangPendidikan.SMA, "Kelas 10 SMA", "Fase E"),
    KELAS_11(JenjangPendidikan.SMA, "Kelas 11 SMA", "Fase F"),
    KELAS_12(JenjangPendidikan.SMA, "Kelas 12 SMA", "Fase F"),

    // SMK (Fase E - F)
    KELAS_10_SMK(JenjangPendidikan.SMK, "Kelas 10 SMK", "Fase E"),
    KELAS_11_SMK(JenjangPendidikan.SMK, "Kelas 11 SMK", "Fase F"),
    KELAS_12_SMK(JenjangPendidikan.SMK, "Kelas 12 SMK", "Fase F");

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

    val mapelSma: List<String> = listOf(
        "Matematika",
        "Bahasa Indonesia",
        "Bahasa Inggris",
        "Fisika",
        "Kimia",
        "Biologi",
        "Ekonomi",
        "Sosiologi",
        "Geografi",
        "Sejarah",
        "Pendidikan Pancasila",
        "Informatika",
        "Seni Budaya",
        "PJOK",
        "Prakarya dan Kewirausahaan",
        "Pendidikan Agama"
    )

    val mapelSmk: List<String> = listOf(
        "Dasar-Dasar Program Keahlian",
        "Konsentrasi Keahlian (Produktif)",
        "Projek Kreatif dan Kewirausahaan (PKK)",
        "Projek IPAS",
        "Mata Pelajaran Pilihan Kejuruan",
        "Praktik Kerja Lapangan (PKL)",
        "Matematika",
        "Bahasa Indonesia",
        "Bahasa Inggris",
        "Informatika",
        "Sejarah",
        "Pendidikan Pancasila",
        "Seni Budaya",
        "PJOK",
        "Pendidikan Agama"
    )

    /** Mapel default untuk Guru Kelas SD (semua mapel kelas kecuali Pendidikan Agama & PJOK). */
    val mapelGuruKelasSd: List<String> = listOf(
        "Matematika",
        "Bahasa Indonesia",
        "IPAS",
        "Pendidikan Pancasila",
        "Seni Budaya",
        "Bahasa Inggris"
    )

    fun mataPelajaranFor(jenjang: JenjangPendidikan): List<String> = when (jenjang) {
        JenjangPendidikan.SD -> mapelSd
        JenjangPendidikan.SMP -> mapelSmp
        JenjangPendidikan.SMA -> mapelSma
        JenjangPendidikan.SMK -> mapelSmk
    }

    val semesterList: List<String> = listOf(
        "Semester 1 (Ganjil)",
        "Semester 2 (Genap)"
    )

    fun alokasiWaktuFor(jenjang: JenjangPendidikan): List<String> = when (jenjang) {
        JenjangPendidikan.SD -> listOf(
            "2 x 35 Menit (1 Pertemuan)",
            "4 x 35 Menit (2 Pertemuan)",
            "6 x 35 Menit (3 Pertemuan)"
        )
        JenjangPendidikan.SMP -> listOf(
            "2 x 40 Menit (1 Pertemuan)",
            "3 x 40 Menit (1 Pertemuan)",
            "4 x 40 Menit (2 Pertemuan)",
            "6 x 40 Menit (3 Pertemuan)"
        )
        JenjangPendidikan.SMA -> listOf(
            "2 x 45 Menit (1 Pertemuan)",
            "3 x 45 Menit (1 Pertemuan)",
            "4 x 45 Menit (2 Pertemuan)",
            "5 x 45 Menit (2 Pertemuan)"
        )
        JenjangPendidikan.SMK -> listOf(
            "2 x 45 Menit (1 Pertemuan)",
            "3 x 45 Menit (1 Pertemuan)",
            "4 x 45 Menit (2 Pertemuan)",
            "6 x 45 Menit (Blok Praktik / Kejuruan)"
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

    val jumlahSoalList: List<Int> = listOf(5, 10, 15, 20, 25, 30, 35, 40)

    val durasiUjianList: List<String> = listOf(
        "45 Menit",
        "60 Menit",
        "90 Menit",
        "120 Menit"
    )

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
        "Kop Naskah & Identitas Siswa",
        "Kisi-Kisi Soal",
        "Kunci Jawaban Terpisah",
        "Pembahasan & Rubrik Skor",
        "Kartu Soal"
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

    // --- Opsi Khusus CP, TP & ATP (Terpisah & Spesifik) ---
    val cakupanCpList: List<String> = listOf(
        "Elemen Sesuai Materi Pilihan",
        "Seluruh Elemen Fase Lengkap"
    )

    val fokusAnalisisCpList: List<String> = listOf(
        "Kompetensi & Kata Kerja Kunci",
        "Konten / Lingkup Materi Esensial",
        "Keterkaitan Lintas Fase",
        "Pemetaan Profil Pelajar Pancasila"
    )

    val kelengkapanTpList: List<String> = listOf(
        "Kode & Pemetaan Elemen CP",
        "Indikator Ketercapaian (IKTP)",
        "Level Kognitif (LOTS–HOTS)",
        "Saran Asesmen Tiap TP"
    )

    val polaPengurutanAtpList: List<String> = listOf(
        "Konkret ke Abstrak (Bertahap)",
        "Deduktif (Umum ke Khusus)",
        "Hierarki Prasyarat / Prosedural",
        "Spiral (Penguatan Berulang)"
    )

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
        "Pemahaman Bermakna (6 Aspek UbD)",
        "Format ABCD (Audience–Behavior–Condition–Degree)"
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

    val bidangBkList: List<String> = listOf(
        "Pribadi",
        "Sosial",
        "Belajar",
        "Karir"
    )

    val bidangBkUmumList: List<String> = listOf(
        "Semua Bidang",
        "Pribadi",
        "Sosial",
        "Belajar",
        "Karir"
    )

    fun bidangBkFor(featureType: FeatureType): List<String> = when (featureType) {
        FeatureType.BK_PROTA_PROSEM,
        FeatureType.BK_JURNAL_AGENDA,
        FeatureType.BK_LAPORAN_LAYANAN,
        FeatureType.BK_ADMINISTRASI_SURAT,
        FeatureType.BK_SOP -> bidangBkUmumList
        else -> bidangBkList
    }

    // --- Opsi Khusus Form Layanan Guru BK ---
    val bkAlokasiLayananList: List<String> = listOf(
        "1 JP (40–45 Menit)",
        "2 JP (80–90 Menit)",
        "1 Sesi (30–45 Menit)",
        "1 Pertemuan (60 Menit)"
    )

    val bkFungsiLayananList: List<String> = listOf(
        "Pemahaman & Pencegahan",
        "Pengembangan & Pemeliharaan",
        "Pengentasan / Pemecahan Masalah",
        "Advokasi & Penyaluran"
    )

    val bkMetodeLayananList: List<String> = listOf(
        "Diskusi Kelompok & Curah Pendapat",
        "Ceramah Interaktif & Studi Kasus",
        "Role Playing / Sosiodrama",
        "Permainan Edukatif & Refleksi"
    )

    val bkFormatKelompokList: List<String> = listOf(
        "Bimbingan Kelompok (8–12 Siswa)",
        "Layanan Kelas Besar (2+ Kelas)",
        "Lintas Kelas / Angkatan"
    )

    val bkPendekatanKonselingList: List<String> = listOf(
        "SFBC (Solusi Singkat)",
        "CBT (Kognitif Perilaku)",
        "Person-Centered (Empatik)",
        "Konseling Realitas (WDEP)",
        "Behavior (Kontrak Perilaku)"
    )

    val bkUrgensiKasusList: List<String> = listOf(
        "Ringan (Preventif)",
        "Sedang (Perlu Pendampingan)",
        "Prioritas / Perlu Rujukan"
    )

    val bkSumberRujukanList: List<String> = listOf(
        "Inisiatif Siswa Sendiri",
        "Rujukan Wali Kelas",
        "Rujukan Guru Mapel",
        "Laporan Orang Tua / Wali",
        "Temuan / Observasi Guru BK"
    )

    val bkJumlahAnggotaKelompokList: List<String> = listOf(
        "4–6 Siswa",
        "6–8 Siswa",
        "8–10 Siswa"
    )

    val bkTargetDokumenKonselingList: List<String> = listOf(
        "RPL & Catatan Konseling",
        "Lembar Kontrak Perilaku",
        "Panduan Pertanyaan Empatik",
        "Jadwal Tindak Lanjut"
    )

    val bkJenisInstrumenAsesmenList: List<String> = listOf(
        "AKPD (Angket Kebutuhan Peserta Didik)",
        "DCM (Daftar Cek Masalah)",
        "Sosiometri Teman Sebaya",
        "Skala Sikap / Psikologis"
    )

    val bkJumlahButirAsesmenList: List<Int> = listOf(15, 20, 25, 30, 40)

    val bkSkalaAsesmenList: List<String> = listOf(
        "Ya / Tidak",
        "Skala Likert 1–4",
        "Skala Likert 1–5"
    )

    val bkKelengkapanAsesmenList: List<String> = listOf(
        "Petunjuk Siswa & Kerahasiaan",
        "Tabel Rekap Persentase",
        "Prioritas Topik RPL Klasikal"
    )

    val bkFokusPeminatanList: List<String> = listOf(
        "Mapel Pilihan SMA",
        "Studi Lanjut PTN (SNBP/SNBT) & Karier",
        "Perbandingan SMA vs SMK",
        "Minat Bakat (Holland / RIASEC)",
        "Studi Lanjut & Karier Masa Depan"
    )

    val bkPihakTerlibatList: List<String> = listOf(
        "Peserta Didik",
        "Orang Tua / Wali",
        "Wali Kelas",
        "Guru Mapel Terkait"
    )

    val bkOutputPeminatanList: List<String> = listOf(
        "Panduan Pemetaan Rumpun",
        "Angket Minat Singkat",
        "Peta Jalan Karier Siswa"
    )

    val bkCakupanProgramList: List<String> = listOf(
        "PROTA & PROSEM (1 Tahun)",
        "PROTA Saja (Tahunan)",
        "PROSEM Ganjil",
        "PROSEM Genap"
    )

    val bkKomponenLayananList: List<String> = listOf(
        "Layanan Dasar",
        "Layanan Responsif",
        "Perencanaan Individual",
        "Dukungan Sistem"
    )

    val bkFormatMateriList: List<String> = listOf(
        "Handout & Ringkasan Siswa",
        "Kerangka Slide Presentasi",
        "Cerita & Studi Kasus Diskusi",
        "Poin Poster / Infografis"
    )

    val bkGayaMateriList: List<String> = listOf(
        "Ramah & Santai",
        "Inspiratif & Memotivasi",
        "Formal & Edukatif"
    )

    val bkFokusLkpdIceList: List<String> = listOf(
        "Lengkap (LKPD + Ice Breaking)",
        "Khusus LKPD Layanan BK",
        "Khusus Kumpulan Ice Breaking"
    )

    val bkJumlahIceBreakingList: List<Int> = listOf(3, 5, 7)

    val bkTujuanDinamikaList: List<String> = listOf(
        "Pencair Suasana / Energizer",
        "Kerja Sama & Kekompakan Tim",
        "Refleksi Emosi & Empati",
        "Fokus & Konsentrasi Belajar"
    )

    val bkJenisJurnalList: List<String> = listOf(
        "Lengkap (Jurnal + Agenda Kerja)",
        "Jurnal Harian Layanan BK",
        "Agenda Kerja Mingguan / Bulanan",
        "Buku Log Layanan Responsif"
    )

    val bkPeriodeRekapList: List<String> = listOf(
        "Mingguan",
        "Bulanan",
        "Triwulanan",
        "1 Semester Penuh"
    )

    val bkAlasanHomeVisitList: List<String> = listOf(
        "Kehadiran Rendah / Membolos",
        "Penurunan Prestasi Belajar",
        "Permasalahan Perilaku / Sosial",
        "Pendampingan Keluarga & Khusus"
    )

    val bkPaketHomeVisitList: List<String> = listOf(
        "Surat Pemberitahuan Kunjungan",
        "Panduan Wawancara Ortu",
        "Laporan Hasil Home Visit",
        "Surat Kesepakatan Bersama"
    )

    val bkLokasiAnekdotList: List<String> = listOf(
        "Dalam Kelas",
        "Lingkungan Sekolah / Kantin",
        "Ruang BK",
        "Kegiatan Ekskul / Upacara"
    )

    val bkFokusPerilakuAnekdotList: List<String> = listOf(
        "Disiplin & Tata Tertib",
        "Interaksi Sosial / Teman Sebaya",
        "Emosi & Pengelolaan Diri",
        "Motivasi & Tugas Belajar"
    )

    val bkJenisSuratList: List<String> = listOf(
        "Paket Lengkap (3 Jenis Surat)",
        "Surat Panggilan Orang Tua / Wali",
        "Surat Alih Tangan Kasus (Referral)",
        "Undangan & BA Konferensi Kasus",
        "Surat Kesepakatan Pendampingan"
    )

    val bkSifatSuratList: List<String> = listOf(
        "Biasa / Undangan Kolaborasi",
        "Penting / Segera",
        "Rahasia / Terbatas"
    )

    val bkSasaranEvaluasiUcaList: List<String> = listOf(
        "Bimbingan Klasikal",
        "Bimbingan Kelompok / Kelas Besar",
        "Konseling Individu",
        "Konseling Kelompok"
    )

    val bkJenisEvaluasiUcaList: List<String> = listOf(
        "Evaluasi Proses + Hasil (UCA)",
        "Khusus Evaluasi Hasil (UCA)",
        "Khusus Evaluasi Proses (Observasi)"
    )

    val bkKelengkapanEvaluasiUcaList: List<String> = listOf(
        "Skala & Kisi Penskoran",
        "Pertanyaan Refleksi Siswa",
        "Tabel Rekapitulasi Kelas"
    )

    val bkFormatLaporanList: List<String> = listOf(
        "Naratif + Tabel Statistik Layanan",
        "Ringkasan Eksekutif Kepala Sekolah",
        "Evaluasi Capaian & RTL Berikutnya"
    )

    val bkKelengkapanSopList: List<String> = listOf(
        "Dasar Hukum & Asas Etik BK",
        "Tabel Prosedur Langkah demi Langkah",
        "Diagram Alur Ringkas",
        "Indikator Mutu & Pengendalian",
        "Daftar Lampiran Formulir & Privasi"
    )

    val sasaranKepsekList: List<String> = listOf(
        "Seluruh Sekolah",
        "Dewan Guru & Tendik",
        "Wali Murid & Komite",
        "Tim Kurikulum / P5",
        "Peserta Didik",
        "Dinas Pendidikan / Mitra"
    )

    // --- Opsi Dropdown & Chip Khusus Kepala Sekolah ---
    val ksJenisRktList = listOf("RKT (1 Tahun)", "RKJM (4 Tahun)", "Analisis Rapor Pendidikan & PBD")
    val ksFokusPrioritasRktList = listOf(
        "Literasi & Numerasi",
        "Kualitas Pembelajaran",
        "Karakter & Iklim Aman",
        "Digitalisasi & Kompetensi GTK",
        "Sarana & Prasarana"
    )
    val ksSumberDanaList = listOf("BOS Reguler", "BOS Kinerja / BOSP", "Komite / Swadaya", "APBD / Dana Hibah")

    val ksBagianKospList = listOf(
        "Dokumen Utuh (Ringkasan KSP)",
        "Bab I Karakteristik & Visi-Misi",
        "Pengorganisasian Intrakurikuler & P5",
        "Perencanaan & Prinsip Asesmen",
        "Kalender & Pendampingan GTK"
    )
    val ksFokusKospList = listOf(
        "Kurikulum Merdeka 2026",
        "Integrasi Deep Learning",
        "Sekolah Ramah Anak / Adiwiyata",
        "Penguatan Literasi-Numerasi"
    )
    val ksKomponenKospList = listOf(
        "Analisis Konteks",
        "Visi, Misi & Tujuan",
        "Struktur Kurikulum / JP",
        "Projek P5 / Kokurikuler",
        "Mekanisme Evaluasi & Review"
    )

    val ksJenisRkasList = listOf(
        "Draf RKAS Tahunan",
        "Alokasi & Prioritas BOSP",
        "Laporan Realisasi / Rekap BOS",
        "Berita Acara Pemeriksaan Kas"
    )
    val ksStandarSnpList = listOf(
        "Pengembangan Perpustakaan",
        "Pembelajaran & Asesmen",
        "Pengembangan Profesi GTK",
        "Sarana & Prasarana",
        "Administrasi & Daya Jasa"
    )

    val ksTahapSupervisiList = listOf(
        "Paket Lengkap (Pra–Obs–Pasca)",
        "Instrumen Pra-Observasi",
        "Rubrik Observasi Kelas",
        "Panduan Coaching Pasca-Observasi",
        "Jadwal Supervisi Semester"
    )
    val ksFokusSupervisiList = listOf(
        "Deep Learning & Keterlibatan",
        "Pembelajaran Berdiferensiasi",
        "Asesmen Formatif & Umpan Balik",
        "Pengelolaan Kelas & Disiplin Positif",
        "Integrasi Media / TIK"
    )
    val ksSkalaPenilaianList = listOf(
        "Skala 1–4 (Kurang–Sangat Baik)",
        "Ceklis Ya / Tidak + Catatan",
        "Rubrik Kualitatif Deskriptif"
    )

    val ksUnitTendikList = listOf(
        "Seluruh Tenaga Kependidikan",
        "Tata Usaha & Administrasi",
        "Perpustakaan Sekolah",
        "Laboratorium / Teknis",
        "Keamanan & Kebersihan"
    )
    val ksFokusTendikList = listOf(
        "Pelayanan Prima",
        "Ketertiban Arsip & Dapodik",
        "Kebersihan & K3 Sekolah",
        "Disiplin & Kehadiran",
        "Pengelolaan Aset / Sarpras"
    )

    val ksJenisPkgList = listOf(
        "Rekapitulasi PKG / Kinerja GTK",
        "SKP & Ekspektasi Kinerja Guru",
        "Rencana Tindak Lanjut & PKB",
        "Laporan Capaian Kinerja Sekolah"
    )
    val ksPeriodeEvaluasiList = listOf("Semester Berjalan", "Triwulanan", "Tahunan")
    val ksKomponenPkgList = listOf(
        "Pedagogik & Praktik Kinerja",
        "Perilaku Kerja (BerAKHLAK)",
        "Kelengkapan Perangkat Ajar",
        "Pengembangan Kompetensi / PMM",
        "Rekomendasi Pembinaan"
    )

    val ksJenisSkList = listOf(
        "SK Pembagian Tugas Mengajar & Tugas Tambahan",
        "SK Panitia SPMB / PPDB (Penerimaan Murid Baru)",
        "SK Tim Pengembang Kurikulum (KSP / KOSP)",
        "SK Tim Manajemen BOSP / BOS",
        "SK Panitia Asesmen / Ujian Sekolah (STS, SAS, ASAJ)",
        "SK Tim TPPK (Pencegahan & Penanganan Kekerasan)",
        "SK Wali Kelas, Guru Piket & Pembina OSIS",
        "SK Pembina Ekstrakurikuler & Kokurikuler / P5",
        "SK Tim Supervisi Akademik & Tendik",
        "SK Tim Penjaminan Mutu, EDS & Akreditasi",
        "SK Panitia MPLS (Masa Pengenalan Lingkungan Sekolah)",
        "SK Penetapan Kenaikan Kelas / Kelulusan Murid",
        "SK Tim Literasi, Numerasi & Perpustakaan",
        "SK Operator Sekolah, Dapodik & Tim IT",
        "SK Tim Pengelola Aset, Sarpras & K3 Sekolah",
        "SK Tim UKS, Gerakan Sekolah Sehat & Adiwiyata",
        "SK Pengangkatan / Penugasan GTK Non-ASN (GTT/PTT)",
        "SK Tim Penilai Kinerja Guru (PKG) & Kombel / IHT",
        "SK Panitia Kegiatan Besar / Hari Besar Nasional & Agama",
        "SK Tim Bimbingan Konseling (BK) & Layanan Inklusi",
        "SK Tim Humas, Kemitraan & Publikasi Sekolah",
        "SK Tim Pengelola Pengaduan / Layanan Publik Sekolah"
    )
    val ksKelengkapanSkList = listOf(
        "Konsideran Lengkap",
        "Diktum Penetapan",
        "Tabel Lampiran Tugas / JP",
        "Matriks Uraian Tugas",
        "Tembusan Dinas Pendidikan",
        "Lembar Kesediaan / Pernyataan"
    )

    val ksJenisSuratList = listOf(
        "Surat Undangan Rapat Dinas / Dewan Guru",
        "Surat Undangan Orang Tua / Wali Murid & Komite",
        "Surat Edaran Resmi Sekolah (Libur / Kebijakan)",
        "Surat Tugas Guru / Tendik (SPPD / Dinas Luar)",
        "Surat Pemberitahuan Kegiatan / Agenda Sekolah",
        "Surat Keterangan Aktif Belajar Siswa",
        "Surat Keterangan Kelakuan Baik / Disiplin",
        "Surat Keterangan Lulus (SKL)",
        "Surat Pindah / Mutasi Siswa (Keluar & Masuk)",
        "Surat Rekomendasi Siswa (Beasiswa / Lomba / SNBP)",
        "Surat Panggilan Orang Tua / Wali Murid",
        "Surat Teguran / Peringatan & Pembinaan GTK",
        "Surat Permohonan Narasumber / Pemateri",
        "Surat Permohonan Izin / Kerja Sama Instansi",
        "Surat Permohonan Bantuan Sarpras / Beasiswa",
        "Surat Pengantar Dokumen ke Dinas Pendidikan",
        "Surat Balasan Resmi / Konfirmasi Instansi",
        "Surat Keterangan Pengalaman Mengajar / Aktif GTK",
        "Surat Rekomendasi / Izin Tugas Belajar GTK",
        "Surat Kuasa / Mandat Kepala Sekolah",
        "Berita Acara Kegiatan / Serah Terima",
        "Surat Dispensasi Siswa (Lomba / Kegiatan)"
    )
    val ksSifatSuratList = listOf("Biasa", "Penting / Segera", "Rahasia / Terbatas")
    val ksKelengkapanSuratList = listOf(
        "Kop & Nomor Surat",
        "Lampiran Rundown / Daftar",
        "Kontak Konfirmasi TU",
        "Blok Tembusan",
        "Kolom Balasan / Tanda Terima"
    )

    val ksJenisRapatList = listOf(
        "Rapat Dinas Dewan Guru",
        "Rapat Kenaikan / Kelulusan",
        "Rapat Kerja Awal Tahun / KSP",
        "Rapat Komite & Wali Murid",
        "Rapat Evaluasi Bulanan / P5",
        "Rapat Koordinasi Kasus / TPPK"
    )
    val ksFormatNotulenList = listOf(
        "Lengkap (Notulen + RTL + Absensi)",
        "Notulen Resmi & Keputusan",
        "Ringkasan Eksekutif & RTL"
    )
    val ksKelengkapanNotulenList = listOf(
        "Identitas & Agenda",
        "Ringkasan Diskusi",
        "Keputusan Resmi",
        "Tabel Action Plan & PJ",
        "Template Daftar Hadir"
    )

    val ksSopList = listOf(
        "SOP Penerimaan Murid Baru (SPMB / PPDB)",
        "SOP Izin, Sakit & Cuti Guru/Tendik",
        "SOP Pengelolaan Surat Masuk & Keluar",
        "SOP Penggunaan Perpustakaan & Laboratorium",
        "SOP Peminjaman & Inventarisasi Aset Sekolah",
        "SOP Tanggap Bencana, Keselamatan & K3",
        "SOP Pelayanan Tamu & Informasi Publik",
        "SOP Pencegahan & Penanganan Kekerasan (TPPK)",
        "SOP Pelaksanaan Asesmen / Ujian Sekolah",
        "SOP Pengelolaan & Pertanggungjawaban BOS"
    )
    val ksKelengkapanSopList = listOf(
        "Identitas & Nomor Dokumen",
        "Dasar Hukum & Tujuan",
        "Peran & Tanggung Jawab",
        "Tabel Langkah Prosedur",
        "Diagram Alur Ringkas",
        "Indikator Mutu & Evaluasi"
    )

    val ksJenisPeraturanList = listOf(
        "Tata Tertib Peserta Didik",
        "Kode Etik & Disiplin Guru/Tendik",
        "Pakta Integritas GTK / Ujian",
        "Kesepakatan Sekolah Ramah Anak",
        "Pedoman Disiplin Positif"
    )
    val ksPendekatanPeraturanList = listOf(
        "Disiplin Positif / Restitusi",
        "Regulatif & Persuasif",
        "Poin Penghargaan & Pembinaan"
    )
    val ksKelengkapanPeraturanList = listOf(
        "Hak & Kewajiban",
        "Larangan & Anti-Kekerasan",
        "Alur Pembinaan Bertahap",
        "Lembar Pernyataan / TTD"
    )

    val ksJenisAkreditasiList = listOf(
        "Evaluasi Diri Sekolah (EDS)",
        "Pemetaan Bukti Fisik Akreditasi",
        "Rencana Tindak Lanjut Mutu",
        "Profil Mutu & Capaian SNP"
    )
    val ksKomponenAkreditasiList = listOf(
        "Semua Komponen (Utuh)",
        "Mutu Lulusan & Karakter",
        "Proses Pembelajaran",
        "Mutu Guru & Kepemimpinan",
        "Manajemen & Tata Kelola"
    )
    val ksKelengkapanAkreditasiList = listOf(
        "Analisis Kekuatan & Kelemahan",
        "Matriks Bukti Fisik",
        "Skor Estimasi Mandiri",
        "Jadwal Pembenahan"
    )

    val ksJenisKalenderList = listOf(
        "Kalender Pendidikan (1 Tahun)",
        "Agenda Bulanan & Program Semester",
        "Jadwal Asesmen & Kegiatan Besar",
        "Agenda Kerja Kepsek Mingguan"
    )
    val ksCakupanKalenderList = listOf("1 Tahun Ajaran Penuh", "Semester 1 (Ganjil)", "Semester 2 (Genap)")
    val ksKelengkapanKalenderList = listOf(
        "Hari Efektif & Libur",
        "Jadwal STS / SAS / Ujian",
        "Agenda P5 & Ekskul",
        "Rapat Dinas & Supervisi",
        "Pembagian Rapor"
    )

    val ksJenisSarprasList = listOf(
        "Rencana Pengadaan & Pemeliharaan",
        "Berita Acara Inventarisasi Aset",
        "Berita Acara Serah Terima / Hapus",
        "Program Kebersihan, K3 & Perawatan",
        "Buku Peminjaman Lab / Perpus"
    )
    val ksKategoriAsetList = listOf(
        "Seluruh Aset Sekolah",
        "Ruang Kelas & Mebel",
        "Perangkat TIK & Chromebook",
        "Laboratorium & Alat Peraga",
        "Perpustakaan & Buku"
    )
    val ksKelengkapanSarprasList = listOf(
        "Tabel Daftar Inventaris",
        "Status Kondisi (B/RR/RB)",
        "Estimasi Kebutuhan Perbaikan",
        "Jadwal Perawatan Berkala",
        "Blok Pengesahan"
    )

    val ksJenisGtkList = listOf(
        "Program Kombel / IHT Guru",
        "Analisis Kebutuhan & Beban Jam",
        "Pengantar Kenaikan Pangkat / Berkala",
        "Laporan Pembinaan Disiplin GTK",
        "Panduan Orientasi Guru Baru"
    )
    val ksFokusGtkList = listOf(
        "Peningkatan Kompetensi Pedagogik",
        "Optimalisasi Kombel / PMM",
        "Keseimbangan Beban Kerja (24 JP)",
        "Disiplin & Budaya Kerja Positif"
    )
    val ksKelengkapanGtkList = listOf(
        "Analisis Keadaan GTK",
        "Matriks Kebutuhan / Jadwal",
        "Indikator Keberhasilan",
        "Blok Pengesahan"
    )

    val ksJenisProposalList = listOf(
        "Proposal Kegiatan + Contoh RAB",
        "Laporan Pertanggungjawaban (LPJ)",
        "Paket Proposal + Format LPJ",
        "Kerangka Acuan Kerja (KAK / TOR)"
    )
    val ksSkalaKegiatanList = listOf("Tingkat Sekolah", "Tingkat Kelas / Angkatan", "Antar-Sekolah / Kecamatan / Kab")
    val ksSertakanRabList = listOf("Ya, Contoh RAB Realistis", "Tanpa RAB (Format Kosong)")

    val ksJenisMouList = listOf(
        "Draf MoU / Nota Kesepahaman",
        "Program Kerja Komite Sekolah",
        "Berita Acara Serah Terima Mitra",
        "Laporan Koordinasi Masyarakat"
    )
    val ksMitraList = listOf(
        "Komite Sekolah / Orang Tua",
        "Puskesmas / Layanan Kesehatan",
        "Kepolisian / Babinsa / TPPK",
        "Perguruan Tinggi / Dunia Usaha",
        "Lembaga Sosial / Perpus Daerah"
    )
    val ksKelengkapanMouList = listOf(
        "Identitas Para Pihak",
        "Ruang Lingkup Kerja Sama",
        "Hak & Kewajiban",
        "Jangka Waktu & Evaluasi",
        "Tanda Tangan Kedua Pihak"
    )

    val ksJenisPidatoList = listOf(
        "Upacara / Pembukaan Tahun Ajaran",
        "Rapat Komite & Wali Murid",
        "Pembukaan MPLS / Orientasi",
        "Pelepasan / Wisuda Kelas Akhir",
        "Rapat Dinas / Workshop GTK",
        "Sambutan Tamu / Monitoring Dinas"
    )
    val ksGayaPidatoList = listOf("Inspiratif & Hangat", "Formal & Berwibawa", "Ringkas & Energik", "Edukatif & Santai")
    val ksDurasiPidatoList = listOf("Ringkas (2–3 Menit)", "Standar (4–5 Menit)", "Mendalam (6–8 Menit)")

    val bkSopList: List<String> = listOf(
        "Penyusunan Program Bimbingan Konseling",
        "Asesmen Kebutuhan Murid",
        "Pembagian Tugas Guru BK",
        "Bimbingan Klasikal",
        "Bimbingan Kelompok",
        "Konseling Individu",
        "Konseling Kelompok",
        "Layanan Konsultasi",
        "Penerimaan dan Identifikasi Masalah",
        "Penanganan Masalah Murid",
        "Penanganan Kasus Perlindungan",
        "Alih Tangan Kasus",
        "Konferensi Kasus",
        "Kunjungan Rumah",
        "Kolaborasi dengan Guru Lain",
        "Konsultasi dengan Orang Tua/Wali Murid",
        "Evaluasi Pelaporan & Tindak Lanjut",
        "Pengelolaan & Perlindungan Data"
    )

    fun bkTopikSuggestions(featureType: FeatureType, bidang: String): List<String> {
        val byBidang = when (bidang) {
            "Sosial" -> listOf(
                "Pencegahan Perundungan (Anti-Bullying) & Empati",
                "Komunikasi Asertif & Etika Pergaulan Remaja",
                "Resolusi Konflik Teman Sebaya Secara Positif",
                "Etika Digital & Bahaya Cyberbullying di Media Sosial",
                "Kerja Sama Tim & Menghargai Perbedaan"
            )
            "Belajar" -> listOf(
                "Strategi Belajar Efektif & Manajemen Waktu",
                "Mengatasi Prokrastinasi & Rasa Malas Belajar",
                "Mengenali Gaya Belajar (Visual, Auditori, Kinestetik)",
                "Kesiapan Mental Menghadapi Ujian / Asesmen",
                "Menumbuhkan Motivasi & Fokus Belajar"
            )
            "Karir" -> listOf(
                "Mengenali Minat, Bakat & Cita-Cita Masa Depan",
                "Perencanaan Studi Lanjut Pasca SD / SMP / SMA",
                "Eksplorasi Profesi Abad 21 & Literasi Karir",
                "Menyusun Target & Peta Jalan Diri (Life Plan)",
                "Pengambilan Keputusan Pilihan Sekolah / Jurusan / PTN"
            )
            else -> listOf(
                "Mengenali Emosi & Mengelola Stres Secara Sehat",
                "Membangun Kepercayaan Diri & Konsep Diri Positif",
                "Disiplin Diri, Tanggung Jawab & Kejujuran",
                "Kebersihan Diri, Kesehatan Mental & 7 Kebiasaan Hebat",
                "Mengatasi Kecemasan Sosial & Menjaga Batasan Diri"
            )
        }
        return when (featureType) {
            FeatureType.BK_SOP -> bkSopList
            FeatureType.BK_PEMINATAN_KARIER -> listOf(
                "Panduan Pemilihan Mata Pelajaran Pilihan SMA",
                "Persiapan Studi Lanjut PTN (SNBP / SNBT) & Beasiswa",
                "Eksplorasi Peminatan SMA vs SMK & Studi Lanjut",
                "Pemetaan Minat Bakat (Holland / RIASEC) & Karier",
                "Peta Rencana Studi & Karier Pasca Lulus"
            ) + byBidang
            FeatureType.BK_BIMBINGAN_KELOMPOK -> listOf(
                "Bimbingan Kelompok: Komunikasi Asertif & Empati",
                "Layanan Kelas Besar: Pencegahan Bullying & Kesehatan Mental",
                "Layanan Lintas Kelas: Pengenalan Peminatan & Studi Lanjut",
                "Dinamika Kelompok: Manajemen Stres Belajar"
            ) + byBidang
            FeatureType.BK_LKPD_ICE_BREAKING -> listOf(
                "LKPD Refleksi Diri & Mengenal Kekuatan Pribadi",
                "Paket 5 Ice Breaking & Energizer Bimbingan Klasikal",
                "LKPD Diskusi Kasus Anti-Bullying & Pergaulan Sehat",
                "Permainan Dinamika Kelompok & Kerja Sama Tim"
            ) + byBidang
            FeatureType.BK_JURNAL_AGENDA -> listOf(
                "Jurnal Harian Layanan BK Bulanan (Semua Komponen)",
                "Agenda Kerja Mingguan & Kalender Layanan BK Semester",
                "Buku Log Layanan Responsif & Konsultasi Wali Kelas"
            ) + byBidang
            FeatureType.BK_ADMINISTRASI_SURAT -> listOf(
                "Surat Panggilan Orang Tua / Wali Murid",
                "Surat Alih Tangan Kasus (Referral) ke Tenaga Ahli",
                "Surat Undangan & Berita Acara Konferensi Kasus",
                "Surat Kesepakatan Pendampingan & Komitmen Bersama"
            )
            FeatureType.BK_EVALUASI_UCA -> listOf(
                "Instrumen Penilaian Proses & Hasil (UCA) Bimbingan Klasikal",
                "Angket Kepuasan & Evaluasi Layanan Konseling Individu/Kelompok",
                "Rubrik Analisis UCA (Understanding, Comfort, Action) Semester"
            ) + byBidang
            FeatureType.BK_PROTA_PROSEM -> listOf(
                "Program Tahunan & Semester BK Lengkap 4 Bidang",
                "Rencana Layanan Semester Ganjil Berbasis AKPD",
                "Rencana Layanan Semester Genap & Evaluasi"
            ) + byBidang
            FeatureType.BK_HOME_VISIT -> listOf(
                "Kunjungan Rumah Siswa dengan Kehadiran Rendah",
                "Undangan Pertemuan Orang Tua / Wali Siswa",
                "Berita Acara Kolaborasi Guru BK & Orang Tua"
            ) + byBidang
            FeatureType.BK_AKPD_ASESMEN -> listOf(
                "Angket Kebutuhan Peserta Didik (AKPD) Awal Tahun",
                "Instrumen Sosiometri Hubungan Teman Sebaya",
                "Daftar Cek Masalah (DCM) Bidang $bidang"
            ) + byBidang
            else -> byBidang
        }
    }

    fun principalTopikSuggestions(featureType: FeatureType, sasaran: String): List<String> = when (featureType) {
        FeatureType.KS_RKT_RKJM -> listOf(
            "Rencana Kerja Tahunan (RKT) Berbasis Rapor Pendidikan",
            "Program Peningkatan Literasi & Numerasi Sekolah",
            "Pengembangan Sekolah Ramah Anak & Anti-Bullying",
            "Rencana Kerja Jangka Menengah (RKJM) 4 Tahunan"
        )
        FeatureType.KS_SUPERVISI_AKADEMIK -> listOf(
            "Supervisi Akademik Pembelajaran Mendalam (Deep Learning)",
            "Observasi Kelas & Pembelajaran Berdiferensiasi",
            "Supervisi Perangkat Ajar Kurikulum Merdeka (ATP, RPP, KKTP)",
            "Supervisi Klinis & Coaching Pasca-Observasi Guru"
        )
        FeatureType.KS_SK_PEMBAGIAN_TUGAS -> listOf(
            "SK Pembagian Tugas Mengajar & Tugas Tambahan Guru",
            "SK Panitia SPMB / PPDB Tahun Ajaran Baru",
            "SK Tim Manajemen BOSP & Pengelola Keuangan Sekolah",
            "SK Tim Pencegahan & Penanganan Kekerasan (TPPK)",
            "SK Tim Pengembang Kurikulum Satuan Pendidikan (KSP)",
            "SK Penetapan Kelulusan / Kenaikan Kelas Murid"
        )
        FeatureType.KS_SURAT_DINAS -> listOf(
            "Undangan Rapat Dinas Dewan Guru & Evaluasi Semester",
            "Surat Tugas Guru / Tendik (SPPD / Pelatihan / MGMP)",
            "Surat Edaran Orang Tua: Libur & Agenda Akhir Semester",
            "Surat Keterangan Aktif Belajar / Rekomendasi Siswa",
            "Surat Pindah / Mutasi Siswa & Pengantar Berkas",
            "Surat Pengantar Dokumen Resmi ke Dinas Pendidikan"
        )
        FeatureType.KS_NOTULEN_RAPAT -> listOf(
            "Notulen Rapat Kenaikan Kelas / Kelulusan Peserta Didik",
            "Notulen Rapat Persiapan Tahun Ajaran Baru & KOSP",
            "Notulen Rapat Evaluasi Bulanan Kinerja Guru ($sasaran)",
            "Notulen Rapat Koordinasi Komite & Orang Tua"
        )
        FeatureType.KS_EVALUASI_PKG -> listOf(
            "Laporan Evaluasi Kinerja Guru (PKG) Semester Berjalan",
            "Rekap Hasil Supervisi Akademik & Rencana Pembinaan",
            "Refleksi Capaian Kinerja Satuan Pendidikan & RKAS"
        )
        FeatureType.KS_KOSP -> listOf(
            "Bab I Karakteristik Satuan Pendidikan, Visi, Misi & Tujuan",
            "Pengorganisasian Pembelajaran Intrakurikuler & P5",
            "Kalender Pendidikan & Rencana Pendampingan Guru"
        )
        FeatureType.KS_PROPOSAL_LPJ -> listOf(
            "Proposal Kegiatan MPLS & Masa Orientasi Peserta Didik",
            "Proposal & RAB Gelar Karya Projek P5 Sekolah",
            "Laporan Pertanggungjawaban (LPJ) Kegiatan Sekolah"
        )
        FeatureType.KS_RKAS_BOS -> listOf(
            "Draf RKAS Tahunan Berbasis Prioritas Rapor Pendidikan",
            "Alokasi Anggaran BOSP untuk Pembelajaran & Literasi",
            "Laporan Realisasi & Rekap Penggunaan Dana BOS Semester",
            "Berita Acara Pemeriksaan Kas & Rekonsiliasi Bendahara"
        )
        FeatureType.KS_SUPERVISI_TENDIK -> listOf(
            "Instrumen Supervisi Kinerja Tenaga Tata Usaha & Arsip",
            "Evaluasi Layanan Perpustakaan & Literasi Sekolah",
            "Supervisi Pengelolaan Laboratorium & Keselamatan Kerja",
            "Penilaian Kebersihan, Keamanan & Pelayanan Prima Sekolah"
        )
        FeatureType.KS_SOP_SEKOLAH -> ksSopList
        FeatureType.KS_PERATURAN_SEKOLAH -> listOf(
            "Tata Tertib Peserta Didik Berbasis Disiplin Positif",
            "Kode Etik & Disiplin Kerja Guru dan Tendik",
            "Pakta Integritas GTK & Panitia Asesmen Sekolah",
            "Kesepakatan Bersama Sekolah Ramah Anak & Anti-Bullying"
        )
        FeatureType.KS_AKREDITASI_EDS -> listOf(
            "Evaluasi Diri Sekolah (EDS) Berbasis Rapor Pendidikan",
            "Pemetaan Bukti Fisik & Kesiapan Visitasi Akreditasi",
            "Rencana Tindak Lanjut Perbaikan Mutu Sekolah",
            "Profil Mutu & Ringkasan Capaian 8 Standar Nasional"
        )
        FeatureType.KS_KALENDER_AGENDA -> listOf(
            "Kalender Pendidikan Internal Sekolah 1 Tahun Ajaran",
            "Program Kerja Bulanan Kepala Sekolah & Agenda Rapat",
            "Jadwal Asesmen Sekolah, P5 & Pembagian Rapor",
            "Rencana Kegiatan Semester & Hari Efektif Belajar"
        )
        FeatureType.KS_SARPRAS_ASET -> listOf(
            "Rencana Pengadaan & Pemeliharaan Sarana Prasarana",
            "Berita Acara Inventarisasi Aset & Perangkat TIK",
            "Program Kebersihan, Perawatan Gedung & K3 Sekolah",
            "Buku Pengawasan & Peminjaman Ruang Lab / Perpustakaan"
        )
        FeatureType.KS_KEPEGAWAIAN_GTK -> listOf(
            "Program Komunitas Belajar (Kombel) & IHT Guru",
            "Analisis Kebutuhan Guru & Pemetaan Beban Mengajar",
            "Surat Pengantar Usulan Kenaikan Pangkat / Berkala GTK",
            "Laporan Pembinaan Disiplin & Kehadiran Bulanan GTK"
        )
        FeatureType.KS_MOU_KEMITRAAN -> listOf(
            "Draf MoU Kerja Sama Sekolah dengan Puskesmas",
            "Program Kerja Tahunan Komite Sekolah & Orang Tua",
            "Draf Nota Kesepahaman Kemitraan Dunia Usaha / Kampus",
            "Berita Acara Koordinasi Sekolah Aman Bersama Babinsa/Polsek"
        )
        FeatureType.KS_PIDATO_SAMBUTAN -> listOf(
            "Sambutan Upacara Hari Pendidikan Nasional / Pembukaan TA Baru",
            "Sambutan Rapat Wali Murid & Penguatan Kolaborasi Sekolah",
            "Sambutan Pembukaan MPLS & Motivasi Peserta Didik",
            "Sambutan Pelepasan & Wisuda Kelas Akhir"
        )
        else -> listOf("Program Kerja Prioritas Sekolah ($sasaran)")
    }

    fun topikSuggestions(
        mapel: String,
        kelas: KelasJenjang,
        semester: String = semesterList.first(),
        featureType: FeatureType = FeatureType.RPP,
        temaP5: String = temaP5List.first()
    ): List<String> = when {
        featureType.isBkFeature -> bkTopikSuggestions(featureType, mapel)
        featureType.isPrincipalFeature -> principalTopikSuggestions(featureType, mapel)
        else -> KurikulumMerdekaCatalog.topicsForFeature(
            featureType = featureType,
            kelas = kelas,
            mapel = mapel,
            semester = semester,
            temaP5 = temaP5
        )
    }
}

data class PerangkatSpecificOptions(
    // SOAL (Bank Soal & Paket Ujian Lengkap)
    val jenisAsesmen: String = CurriculumData.jenisAsesmenList.first(),
    val bentukSoal: Set<String> = setOf("Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"),
    val jumlahSoal: Int = 15,
    val durasiUjian: String = "90 Menit",
    val jumlahOpsiPg: String = "4 Opsi (A–D)",
    val tingkatKesulitan: String = "Campuran Proporsional (LOTS–HOTS)",
    val pisahkanKunciJawaban: Boolean = true,
    val kelengkapanSoal: Set<String> = setOf(
        "Kop Naskah & Identitas Siswa",
        "Kisi-Kisi Soal",
        "Kunci Jawaban Terpisah",
        "Pembahasan & Rubrik Skor"
    ),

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
    val cakupanCp: String = CurriculumData.cakupanCpList.first(),
    val fokusAnalisisCp: Set<String> = setOf(
        "Kompetensi & Kata Kerja Kunci",
        "Konten / Lingkup Materi Esensial",
        "Pemetaan Profil Pelajar Pancasila"
    ),
    val kelengkapanTp: Set<String> = setOf(
        "Kode & Pemetaan Elemen CP",
        "Indikator Ketercapaian (IKTP)",
        "Level Kognitif (LOTS–HOTS)"
    ),
    val polaPengurutanAtp: String = CurriculumData.polaPengurutanAtpList.first(),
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
    val variasiRapor: String = "3 Variasi per Kategori",

    // --- Opsi Khusus Layanan Guru BK ---
    val bkAlokasiLayanan: String = CurriculumData.bkAlokasiLayananList.first(),
    val bkFungsiLayanan: String = CurriculumData.bkFungsiLayananList.first(),
    val bkMetodeLayanan: String = CurriculumData.bkMetodeLayananList.first(),
    val bkFormatKelompok: String = CurriculumData.bkFormatKelompokList.first(),
    val bkPendekatanKonseling: String = CurriculumData.bkPendekatanKonselingList.first(),
    val bkUrgensiKasus: String = CurriculumData.bkUrgensiKasusList.first(),
    val bkSumberRujukan: String = CurriculumData.bkSumberRujukanList.first(),
    val bkJumlahAnggotaKelompok: String = CurriculumData.bkJumlahAnggotaKelompokList[1],
    val bkTargetDokumenKonseling: Set<String> = setOf(
        "RPL & Catatan Konseling",
        "Lembar Kontrak Perilaku",
        "Jadwal Tindak Lanjut"
    ),
    val bkJenisInstrumenAsesmen: String = CurriculumData.bkJenisInstrumenAsesmenList.first(),
    val bkJumlahButirAsesmen: Int = 25,
    val bkSkalaAsesmen: String = CurriculumData.bkSkalaAsesmenList.first(),
    val bkKelengkapanAsesmen: Set<String> = CurriculumData.bkKelengkapanAsesmenList.toSet(),
    val bkFokusPeminatan: String = CurriculumData.bkFokusPeminatanList.first(),
    val bkPihakTerlibat: Set<String> = setOf("Peserta Didik", "Orang Tua / Wali", "Wali Kelas"),
    val bkOutputPeminatan: Set<String> = CurriculumData.bkOutputPeminatanList.toSet(),
    val bkCakupanProgram: String = CurriculumData.bkCakupanProgramList.first(),
    val bkKomponenLayanan: Set<String> = CurriculumData.bkKomponenLayananList.toSet(),
    val bkFormatMateri: String = CurriculumData.bkFormatMateriList.first(),
    val bkGayaMateri: String = CurriculumData.bkGayaMateriList.first(),
    val bkFokusLkpdIce: String = CurriculumData.bkFokusLkpdIceList.first(),
    val bkJumlahIceBreaking: Int = 5,
    val bkTujuanDinamika: String = CurriculumData.bkTujuanDinamikaList.first(),
    val bkJenisJurnal: String = CurriculumData.bkJenisJurnalList.first(),
    val bkPeriodeRekap: String = CurriculumData.bkPeriodeRekapList[1],
    val bkAlasanHomeVisit: String = CurriculumData.bkAlasanHomeVisitList.first(),
    val bkPaketHomeVisit: Set<String> = CurriculumData.bkPaketHomeVisitList.toSet(),
    val bkLokasiAnekdot: String = CurriculumData.bkLokasiAnekdotList.first(),
    val bkFokusPerilakuAnekdot: String = CurriculumData.bkFokusPerilakuAnekdotList.first(),
    val bkJenisSurat: String = CurriculumData.bkJenisSuratList[1],
    val bkSifatSurat: String = CurriculumData.bkSifatSuratList.first(),
    val bkSasaranEvaluasiUca: String = CurriculumData.bkSasaranEvaluasiUcaList.first(),
    val bkJenisEvaluasiUca: String = CurriculumData.bkJenisEvaluasiUcaList.first(),
    val bkKelengkapanEvaluasiUca: Set<String> = CurriculumData.bkKelengkapanEvaluasiUcaList.toSet(),
    val bkFormatLaporan: String = CurriculumData.bkFormatLaporanList.first(),
    val bkKelengkapanSop: Set<String> = CurriculumData.bkKelengkapanSopList.toSet(),

    // --- Opsi Khusus Administrasi Kepala Sekolah ---
    val ksJenisRkt: String = CurriculumData.ksJenisRktList.first(),
    val ksFokusPrioritasRkt: Set<String> = setOf("Literasi & Numerasi", "Kualitas Pembelajaran", "Karakter & Iklim Aman"),
    val ksSumberDana: String = CurriculumData.ksSumberDanaList.first(),
    val ksBagianKosp: String = CurriculumData.ksBagianKospList.first(),
    val ksFokusKosp: String = CurriculumData.ksFokusKospList.first(),
    val ksKomponenKosp: Set<String> = CurriculumData.ksKomponenKospList.toSet(),
    val ksJenisRkas: String = CurriculumData.ksJenisRkasList.first(),
    val ksStandarSnp: Set<String> = setOf("Pembelajaran & Asesmen", "Pengembangan Profesi GTK", "Sarana & Prasarana"),
    val ksTahapSupervisi: String = CurriculumData.ksTahapSupervisiList.first(),
    val ksFokusSupervisi: String = CurriculumData.ksFokusSupervisiList.first(),
    val ksSkalaPenilaian: String = CurriculumData.ksSkalaPenilaianList.first(),
    val ksUnitTendik: String = CurriculumData.ksUnitTendikList.first(),
    val ksFokusTendik: Set<String> = setOf("Pelayanan Prima", "Ketertiban Arsip & Dapodik", "Disiplin & Kehadiran"),
    val ksJenisPkg: String = CurriculumData.ksJenisPkgList.first(),
    val ksPeriodeEvaluasi: String = CurriculumData.ksPeriodeEvaluasiList.first(),
    val ksKomponenPkg: Set<String> = CurriculumData.ksKomponenPkgList.toSet(),
    val ksJenisSk: String = CurriculumData.ksJenisSkList.first(),
    val ksKelengkapanSk: Set<String> = CurriculumData.ksKelengkapanSkList.toSet(),
    val ksJenisSurat: String = CurriculumData.ksJenisSuratList.first(),
    val ksSifatSurat: String = CurriculumData.ksSifatSuratList.first(),
    val ksKelengkapanSurat: Set<String> = CurriculumData.ksKelengkapanSuratList.toSet(),
    val ksJenisRapat: String = CurriculumData.ksJenisRapatList.first(),
    val ksFormatNotulen: String = CurriculumData.ksFormatNotulenList.first(),
    val ksKelengkapanNotulen: Set<String> = CurriculumData.ksKelengkapanNotulenList.toSet(),
    val ksKelengkapanSop: Set<String> = CurriculumData.ksKelengkapanSopList.toSet(),
    val ksJenisPeraturan: String = CurriculumData.ksJenisPeraturanList.first(),
    val ksPendekatanPeraturan: String = CurriculumData.ksPendekatanPeraturanList.first(),
    val ksKelengkapanPeraturan: Set<String> = CurriculumData.ksKelengkapanPeraturanList.toSet(),
    val ksJenisAkreditasi: String = CurriculumData.ksJenisAkreditasiList.first(),
    val ksKomponenAkreditasi: String = CurriculumData.ksKomponenAkreditasiList.first(),
    val ksKelengkapanAkreditasi: Set<String> = CurriculumData.ksKelengkapanAkreditasiList.toSet(),
    val ksJenisKalender: String = CurriculumData.ksJenisKalenderList.first(),
    val ksCakupanKalender: String = CurriculumData.ksCakupanKalenderList.first(),
    val ksKelengkapanKalender: Set<String> = CurriculumData.ksKelengkapanKalenderList.toSet(),
    val ksJenisSarpras: String = CurriculumData.ksJenisSarprasList.first(),
    val ksKategoriAset: String = CurriculumData.ksKategoriAsetList.first(),
    val ksKelengkapanSarpras: Set<String> = CurriculumData.ksKelengkapanSarprasList.toSet(),
    val ksJenisGtk: String = CurriculumData.ksJenisGtkList.first(),
    val ksFokusGtk: String = CurriculumData.ksFokusGtkList.first(),
    val ksKelengkapanGtk: Set<String> = CurriculumData.ksKelengkapanGtkList.toSet(),
    val ksJenisProposal: String = CurriculumData.ksJenisProposalList.first(),
    val ksSkalaKegiatan: String = CurriculumData.ksSkalaKegiatanList.first(),
    val ksSertakanRab: String = CurriculumData.ksSertakanRabList.first(),
    val ksJenisMou: String = CurriculumData.ksJenisMouList.first(),
    val ksMitra: String = CurriculumData.ksMitraList.first(),
    val ksKelengkapanMou: Set<String> = CurriculumData.ksKelengkapanMouList.toSet(),
    val ksJenisPidato: String = CurriculumData.ksJenisPidatoList.first(),
    val ksGayaPidato: String = CurriculumData.ksGayaPidatoList.first(),
    val ksDurasiPidato: String = CurriculumData.ksDurasiPidatoList[1]
)

data class TeacherProfile(
    val namaGuru: String = "Ibu Siti Rahmawati, S.Pd.",
    val nipGuru: String = "19880512 201503 2 004",
    val namaSekolah: String = "SDN / SMPN / SMAN 01 Nusantara",
    val kepalaSekolah: String = "Bapak Ahmad Fauzi, M.Pd.",
    val nipKepalaSekolah: String = "19750418 200012 1 002",
    val kota: String = "Bandung",
    val tahunAjaran: String = "2026/2027",
    val defaultJenjang: JenjangPendidikan = JenjangPendidikan.SD,
    val isGuruKelasSd: Boolean = true,
    val mataPelajaranDiampu: List<String> = emptyList(),
    val npsn: String = "",
    val teacherRoleType: String = "",
    val whatsappNumber: String = "",
    val kopBaris1: String = "",
    val kopBaris2: String = "",
    val kopNamaSekolah: String = "",
    val kopAlamat: String = "",
    val kopKontak: String = "",
    val kopLogoPath: String = "",
    val kopLogoKananPath: String = "",
    val roleConfirmedLocked: Boolean = false,
    val roleConfirmedAtMs: Long = 0L
) {
    fun hasCustomKop(): Boolean =
        kopBaris1.isNotBlank() ||
            kopBaris2.isNotBlank() ||
            kopNamaSekolah.isNotBlank() ||
            kopAlamat.isNotBlank() ||
            kopKontak.isNotBlank() ||
            kopLogoPath.isNotBlank() ||
            kopLogoKananPath.isNotBlank()

    fun resolvedKopSchoolName(fallback: String = namaSekolah): String =
        kopNamaSekolah.trim().ifBlank { fallback.trim() }.ifBlank { namaSekolah.trim() }

    fun effectiveRoleType(userRole: UserRole? = null): RegistrationRoleType =
        RegistrationRoleType.fromCode(
            code = teacherRoleType.ifBlank { null },
            fallbackUserRole = userRole ?: UserRole.GURU,
            fallbackIsGuruKelas = isGuruKelasSd
        )

    fun resolvedSubjects(
        forJenjang: JenjangPendidikan = defaultJenjang,
        userRole: UserRole? = null
    ): List<String> {
        val roleType = effectiveRoleType(userRole)
        return when (roleType) {
            RegistrationRoleType.GURU_KELAS -> RegistrationRoleType.allowedSubjectsFor(roleType, forJenjang)
            RegistrationRoleType.GURU_BK -> listOf(RegistrationRoleType.SUBJECT_BK)
            RegistrationRoleType.KEPALA_SEKOLAH -> emptyList()
            RegistrationRoleType.GURU_MAPEL -> {
                val sanitized = RegistrationRoleType.sanitizeSelectedSubjects(
                    roleType = roleType,
                    jenjang = forJenjang,
                    selected = mataPelajaranDiampu
                )
                sanitized.ifEmpty { RegistrationRoleType.allowedSubjectsFor(roleType, forJenjang) }
            }
        }
    }

    fun subjectSummaryLabel(userRole: UserRole? = null): String {
        val roleType = effectiveRoleType(userRole)
        val list = resolvedSubjects(defaultJenjang, userRole)
        return when (roleType) {
            RegistrationRoleType.KEPALA_SEKOLAH -> "Kepala Sekolah"
            RegistrationRoleType.GURU_BK -> RegistrationRoleType.SUBJECT_BK
            RegistrationRoleType.GURU_KELAS -> "Guru Kelas ${defaultJenjang.code} (${list.size} mapel)"
            RegistrationRoleType.GURU_MAPEL -> {
                val chosen = RegistrationRoleType.sanitizeSelectedSubjects(roleType, defaultJenjang, mataPelajaranDiampu)
                val target = chosen.ifEmpty { list }
                target.take(2).joinToString(", ") +
                    if (target.size > 2) " +${target.size - 2}" else ""
            }
        }
    }
}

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
    val syncedToSupabase: Boolean,
    val ownerUserId: String = ""
)

sealed interface SupabaseConnectionState {
    data object NotConfigured : SupabaseConnectionState
    data object Checking : SupabaseConnectionState
    data class Connected(val message: String) : SupabaseConnectionState
    data class Error(val message: String) : SupabaseConnectionState
}
