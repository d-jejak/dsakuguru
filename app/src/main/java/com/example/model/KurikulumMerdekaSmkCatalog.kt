package com.example.model

/**
 * Katalog lengkap Bab & Topik Materi Kurikulum Merdeka jenjang SMK/MAK (Fase E Kelas 10 & Fase F Kelas 11–12).
 * Menggabungkan mata pelajaran kejuruan khas SMK (Projek IPAS, Dasar Program Keahlian,
 * Konsentrasi Keahlian, PKK, Mapel Pilihan Kejuruan, PKL) serta mata pelajaran umum.
 */
internal object KurikulumMerdekaSmkCatalog {

    fun topicsFor(kelas: KelasJenjang, mapel: String, isSemester1: Boolean): List<String> {
        val mappedKelas = when (kelas) {
            KelasJenjang.KELAS_10_SMK -> KelasJenjang.KELAS_10
            KelasJenjang.KELAS_11_SMK -> KelasJenjang.KELAS_11
            KelasJenjang.KELAS_12_SMK -> KelasJenjang.KELAS_12
            else -> kelas
        }
        return when (mapel) {
            "Projek IPAS" -> projekIpasSmk(mappedKelas, isSemester1)
            "Dasar-Dasar Program Keahlian" -> dasarKeahlianSmk(mappedKelas, isSemester1)
            "Konsentrasi Keahlian (Produktif)" -> konsentrasiKeahlianSmk(mappedKelas, isSemester1)
            "Projek Kreatif dan Kewirausahaan (PKK)" -> pkkSmk(mappedKelas, isSemester1)
            "Mata Pelajaran Pilihan Kejuruan" -> mapelPilihanSmk(mappedKelas, isSemester1)
            "Praktik Kerja Lapangan (PKL)" -> pklSmk(mappedKelas, isSemester1)
            else -> KurikulumMerdekaSmaCatalog.topicsFor(mappedKelas, mapel, isSemester1)
        }
    }

    private fun projekIpasSmk(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Makhluk Hidup dan Lingkungannya",
            "Bab 2: Zat dan Perubahannya (Fisika & Kimia Terapan)",
            "Bab 3: Energi dan Perubahannya dalam Kehidupan & Industri",
            "Bab 4: Bumi dan Antariksa (Mitigasi Bencana & Iklim)"
        ) else listOf(
            "Bab 5: Keruangan serta Konektivitas Antarruang dan Waktu",
            "Bab 6: Interaksi, Komunikasi, Sosialisasi & Dinamika Sosial",
            "Bab 7: Perilaku Ekonomi dan Kesejahteraan Masyarakat"
        )
        else -> if (sem1) listOf(
            "Proyek Terapan IPAS: Analisis Efisiensi Energi & Limbah Bengkel",
            "Proyek Terapan IPAS: Audit Dampak Lingkungan & Ekonomi Lokal"
        ) else listOf(
            "Proyek Terapan IPAS: Inovasi Teknologi Tepat Guna Berbasis Keahlian",
            "Proyek Terapan IPAS: Presentasi Laporan Riset & Prototipe"
        )
    }

    private fun dasarKeahlianSmk(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Proses Bisnis Menyeluruh Bidang Keahlian di Industri",
            "Bab 2: Perkembangan Teknologi, Industri 4.0 & Isu Global",
            "Bab 3: Profesi, Kewirausahaan (Job-Profile & Technopreneurship)",
            "Bab 4: Keselamatan dan Kesehatan Kerja Lingkungan Hidup (K3LH) & 5R"
        ) else listOf(
            "Bab 5: Teknik Dasar Pengoperasian Peralatan & Standar Operasional (SOP)",
            "Bab 6: Dasar Pemeliharaan, Pengukuran & Kontrol Kualitas Produk",
            "Bab 7: Dokumentasi Kerja, Gambar Teknik & Etika Profesi",
            "Bab 8: Mini Project Praktik Terpadu Dasar Program Keahlian"
        )
        else -> if (sem1) listOf(
            "Penguatan Standar Kompetensi Kerja Nasional (SKKNI) & K3LH",
            "Praktik Penggunaan Peralatan Kerja Standar Industri"
        ) else listOf(
            "Troubleshooting Dasar & Pemeliharaan Preventif Peralatan",
            "Evaluasi Kinerja Praktik & Portofolio Kompetensi"
        )
    }

    private fun konsentrasiKeahlianSmk(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Unit 1: Perencanaan Pekerjaan, SOP Industri & Persiapan Alat/Bahan",
            "Unit 2: Pelaksanaan Proses Produksi / Layanan Inti Tahap 1",
            "Unit 3: Pengujian Mutu (Quality Control) & Analisis Kesalahan"
        ) else listOf(
            "Unit 4: Penyelesaian Proyek Produktif / Teaching Factory (TeFa)",
            "Unit 5: Perawatan, Perbaikan & Pemecahan Masalah Teknis (Troubleshooting)",
            "Unit 6: Pelaporan Kerja, Presentasi Produk & Uji Kompetensi Tengah Fase"
        )
        else -> if (sem1) listOf(
            "Unit 1: Proyek Konsentrasi Keahlian Tingkat Lanjut (Skala Industri)",
            "Unit 2: Optimasi Proses, Efisiensi Biaya & Standar Layanan Prima",
            "Unit 3: Simulasi Uji Sertifikasi Kompetensi (UKK / LSP)"
        ) else listOf(
            "Unit 4: Persiapan & Pelaksanaan Uji Kompetensi Keahlian (UKK)",
            "Unit 5: Finalisasi Portofolio Karya & Kesiapan Kerja / BMW",
            "Unit 6: Evaluasi Kompetensi Akhir & Simulasi Wawancara Industri"
        )
    }

    private fun pkkSmk(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Peluang Usaha, Riset Pasar & Validasi Masalah Konsumen",
            "Bab 2: Perencanaan Produk, Prototipe & Desain Kemasan (Branding)",
            "Bab 3: Hak Atas Kekayaan Intelektual (HaKI) & Legalitas Usaha"
        ) else listOf(
            "Bab 4: Proses Produksi Massal, SOP & Perhitungan HPP / BEP",
            "Bab 5: Strategi Pemasaran Digital, E-Commerce & Layanan Pelanggan",
            "Bab 6: Pengujian Produk, Umpan Balik Pasar & Laporan Keuangan Sederhana"
        )
        else -> if (sem1) listOf(
            "Bab 1: Pengembangan Usaha Berkelanjutan & Business Model Canvas (BMC)",
            "Bab 2: Manajemen Produksi, Rantai Pasok & Kontrol Kualitas",
            "Bab 3: Strategi Distribusi, Kemitraan & Ekspansi Pasar Digital"
        ) else listOf(
            "Bab 4: Laporan Keuangan Usaha (Laba Rugi, Arus Kas & Evaluasi ROI)",
            "Bab 5: Pitch Deck, Pameran Produk & Presentasi Investor/Mitra",
            "Bab 6: Rencana Tindak Lanjut Wirausaha Pasca Lulus SMK"
        )
    }

    private fun mapelPilihanSmk(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Modul 1: Penguatan Keterampilan Pendukung Keahlian & Literasi Digital",
            "Modul 2: Penerapan Teknologi Terkini (AI / Otomasi / Bahasa Asing Profesi)"
        ) else listOf(
            "Modul 3: Proyek Kolaboratif Lintas Program Keahlian",
            "Modul 4: Analisis Kasus Industri & Penyusunan Laporan Teknis"
        )
        else -> if (sem1) listOf(
            "Modul 1: Spesialisasi Kompetensi Pilihan Sesuai Peminatan Industri",
            "Modul 2: Integrasi Keterampilan Digital & Komunikasi Profesional"
        ) else listOf(
            "Modul 3: Persiapan Karir (Bekerja, Melanjutkan Studi, Wirausaha / BMW)",
            "Modul 4: Portofolio Kompetensi Pilihan & Presentasi Akhir"
        )
    }

    private fun pklSmk(kelas: KelasJenjang, sem1: Boolean): List<String> = if (sem1) listOf(
        "Tahap 1: Pembekalan PKL, Budaya Kerja DUDIKA, K3LH & Etika Profesi",
        "Tahap 2: Orientasi Lingkungan Industri & Penyusunan Rencana Kerja (Logbook)",
        "Tahap 3: Penerapan Kompetensi Teknis & Soft Skills di Tempat PKL"
    ) else listOf(
        "Tahap 4: Monitoring, Supervisi Pembimbing & Refleksi Pengalaman Kerja",
        "Tahap 5: Penyusunan Laporan Akhir Praktik Kerja Lapangan (PKL)",
        "Tahap 6: Seminar / Presentasi Hasil PKL & Evaluasi Kesiapan Kerja"
    )
}
