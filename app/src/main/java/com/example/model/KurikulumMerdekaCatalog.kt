package com.example.model

/**
 * Facade katalog topik materi Kurikulum Merdeka (SD Fase A–C, SMP Fase D & SMA Fase E–F)
 * yang otomatis menyesuaikan Jenjang, Kelas, Mata Pelajaran, Semester, dan Jenis Perangkat.
 */
object KurikulumMerdekaCatalog {

    private fun isSemester1(semester: String): Boolean =
        semester.contains("1") || semester.contains("Ganjil", ignoreCase = true)

    /**
     * Daftar Bab/Topik Kurikulum Merdeka untuk kombinasi Kelas, Mapel, dan Semester tertentu.
     */
    fun topicsFor(kelas: KelasJenjang, mapel: String, semester: String): List<String> {
        val sem1 = isSemester1(semester)
        return when (kelas.jenjang) {
            JenjangPendidikan.SD -> KurikulumMerdekaSdCatalog.topicsFor(kelas, mapel, sem1)
            JenjangPendidikan.SMP -> KurikulumMerdekaSmpCatalog.topicsFor(kelas, mapel, sem1)
            JenjangPendidikan.SMA -> KurikulumMerdekaSmaCatalog.topicsFor(kelas, mapel, sem1)
            JenjangPendidikan.SMK -> KurikulumMerdekaSmkCatalog.topicsFor(kelas, mapel, sem1)
        }
    }

    /**
     * Daftar lengkap Bab/Topik untuk 1 Tahun Ajaran (Semester 1 & 2) — ideal untuk PROTA / CP-TP-ATP tahunan.
     */
    fun fullYearTopicsFor(kelas: KelasJenjang, mapel: String): List<String> {
        val sem1 = topicsFor(kelas, mapel, CurriculumData.semesterList[0])
        val sem2 = topicsFor(kelas, mapel, CurriculumData.semesterList[1])
        val summary = "Seluruh Bab Semester 1 & 2 (${sem1.size + sem2.size} Bab Kurikulum Merdeka)"
        return buildList {
            add(summary)
            sem1.forEach { add("[Sem 1] $it") }
            sem2.forEach { add("[Sem 2] $it") }
        }
    }

    /**
     * Daftar judul projek kokurikuler P5 / 7 Kebiasaan Hebat sesuai Tema P5 & Jenjang.
     */
    fun p5TopicsFor(temaP5: String, jenjang: JenjangPendidikan): List<String> {
        return when {
            temaP5.contains("Berkelanjutan", ignoreCase = true) -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Sampahku Tanggung Jawabku: Pilah Sampah & Kompos Mini",
                    "Kebun Sayur Organik & Apotek Hidup di Kelas",
                    "Hemat Air dan Listrik: Pahlawan Energi Cilik",
                    "Kreasi Ecobrick & Daur Ulang Botol Plastik"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Zero Waste School: Bank Sampah Digital & Komposting",
                    "Aksi Mitigasi Perubahan Iklim & Jejak Karbon Remaja",
                    "Hidroponik & Kebun Pangan Berkelanjutan Sekolah",
                    "Kampanye Pengurangan Plastik Sekali Pakai"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Audit Jejak Karbon Sekolah & Peta Jalan Net-Zero Emission",
                    "Inovasi Bioenergi, Kompos Cerdas & Ekonomi Sirkular SMA",
                    "Kampanye Advokasi Perubahan Iklim & Krisis Air Berbasis Riset",
                    "Smart Vertical Farming & Ketahanan Pangan Kampus Sekolah"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Eco-Workshop: Pengelolaan Limbah Bengkel & Daur Ulang Industri",
                    "Audit Efisiensi Energi, K3LH & Bengkel Hijau (Green Factory)",
                    "Pengembangan Produk Ramah Lingkungan Berbasis Teaching Factory",
                    "Kampanye Energi Terbarukan & Ekonomi Sirkular di Lingkungan SMK"
                )
            }

            temaP5.contains("Kearifan Lokal", ignoreCase = true) -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Eksplorasi Permainan Tradisional Nusantara",
                    "Kuliner Sehat & Jajanan Tradisional Daerahku",
                    "Cerita Rakyat & Dongeng Warisan Leluhur",
                    "Batik Jumputan & Motif Khas Daerah"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Dokumentasi Warisan Budaya & Sejarah Lokal Daerah",
                    "Revitalisasi Kuliner & Jamu Tradisional Bernilai Ekonomi",
                    "Festival Seni, Bahasa Daerah & Aksara Nusantara",
                    "Arsitektur & Kearifan Ekologi Masyarakat Lokal"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Riset Etnografi & Arsip Digital Warisan Budaya Daerah",
                    "Branding Modern Produk Kearifan Lokal untuk Pasar Global",
                    "Film Dokumenter Pendek Sejarah & Tradisi Masyarakat Lokal",
                    "Kajian Kearifan Ekologis Tradisional & Pelestarian Lingkungan"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Digitalisasi & Branding Kemasan Produk Unggulan Daerah",
                    "Inovasi Kuliner, Kriya & Busana Berbasis Motif Kearifan Lokal",
                    "Video Promosi & Konten Wisata Budaya Lokal untuk UMKM"
                )
            }

            temaP5.contains("Bhinneka", ignoreCase = true) -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Indahnya Berteman dalam Keberagaman Budaya",
                    "Festival Pakaian, Lagu & Tari Nusantara di Sekolah",
                    "Pohon Toleransi & Anti Perundungan Kelas"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Dialog Lintas Budaya & Moderasi Beragama Pelajar",
                    "Membangun Sekolah Ramah Keberagaman & Anti-Intoleransi",
                    "Kampanye Digital: Bersatu dalam Perbedaan"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Forum Debat & Moderasi Beragama Generasi Muda di Era Digital",
                    "Riset Harmoni Sosial & Pencegahan Ujaran Kebencian di Media Sosial",
                    "Kolaborasi Lintas Sekolah: Festival Inklusi & Kebinekaan"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Etika Kerja Multikultural & Inklusi di Dunia Usaha / Industri",
                    "Kampanye Toleransi & Kolaborasi Tim Lintas Latar Belakang",
                    "Festival Karya Keberagaman & Budaya Kerja Profesional SMK"
                )
            }

            temaP5.contains("Jiwa dan Raganya", ignoreCase = true) -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Sekolahku Ramah Anak: Stop Bullying Sejak Dini",
                    "Bekal Sehat Bergizi & Senam Ceria Bersama",
                    "Mengelola Emosi & Kebiasaan Hidup Bersih Sehat"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Duta Anti-Perundungan (Anti-Bullying) & Kesehatan Mental",
                    "Gaya Hidup Sehat Remaja: Gizi Seimbang & Anti-Rokok",
                    "Detoks Digital & Keseimbangan Waktu Layar"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Peer Counselor SMA: Kesehatan Mental, Resiliensi & Anti-Stigma",
                    "Riset Gaya Hidup Sehat, Nutrisi & Manajemen Stres Akademik",
                    "Kampanye Keselamatan Digital, Anti-Bullying & Pencegahan NAPZA"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Budaya Kerja Sehat, Keselamatan K3LH & Pencegahan Kecelakaan Kerja",
                    "Manajemen Stres, Resiliensi & Kesiapan Mental Memasuki Dunia Kerja",
                    "Kampanye Anti-Perundungan & Ergonomi Praktik di Bengkel/Lab"
                )
            }

            temaP5.contains("Kewirausahaan", ignoreCase = true) -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Market Day Cilik: Olahan Pangan Sehat Buatan Sendiri",
                    "Kreasi Suvenir & Kerajinan Ramah Lingkungan",
                    "Belajar Menabung, Berhitung & Berwirausaha Jujur"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Startup Pelajar: Produk Kreatif Berbasis Potensi Lokal",
                    "Pemasaran Digital & Kemasan Kreatif Produk UMKM Sekolah",
                    "Wirausaha Sosial: Produk Daur Ulang Bernilai Jual"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Inkubasi Startup SMA: Business Model Canvas & Pitch Deck",
                    "Digital Marketing & E-Commerce untuk UMKM Lokal",
                    "Sociopreneurship: Solusi Ekonomi Berkelanjutan Berbasis Riset"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Inkubasi Teaching Factory (TeFa): Produksi & Penjualan Produk Keahlian",
                    "Digital Marketing, Marketplace & Layanan Pelanggan UMKM Mitra",
                    "Business Model Canvas & Pitch Deck Wirausaha Muda SMK"
                )
            }

            temaP5.contains("Rekayasa", ignoreCase = true) -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Merancang Filter Air Sederhana dari Bahan Sekitar",
                    "Prototipe Mainan Edukatif Berbasis Sains Sederhana",
                    "Poster & Video Edukasi Digital Ramah Anak"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Inovasi Teknologi Tepat Guna: Penyiram Tanaman Otomatis",
                    "Aplikasi / Media Edukasi Digital untuk Masalah Sekolah",
                    "Rekayasa Pengolahan Air Hujan & Energi Surya Mini"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Prototipe IoT & Energi Terbarukan untuk Efisiensi Sekolah",
                    "Pengembangan Aplikasi / Solusi AI Sederhana Berdampak Sosial",
                    "Riset Rekayasa Material Ramah Lingkungan & Teknologi Tepat Guna"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Otomasi Industri, IoT & Sistem Pemantauan Bengkel Cerdas",
                    "Perancangan Aplikasi / Layanan Digital untuk Efisiensi UMKM",
                    "Inovasi Alat Tepat Guna & Perbaikan Peralatan Berstandar K3LH"
                )
            }

            else -> when (jenjang) {
                JenjangPendidikan.SD -> listOf(
                    "Gerakan 7 Kebiasaan Anak Indonesia Hebat di Rumah & Sekolah",
                    "Jurnal Harian: Bangun Pagi, Beribadah, Gemar Belajar & Olahraga",
                    "Aksi Bermasyarakat & Tidur Cepat Anak Hebat"
                )
                JenjangPendidikan.SMP -> listOf(
                    "Implementasi 7 Kebiasaan Anak Indonesia Hebat bagi Remaja",
                    "Tantangan 21 Hari Kebiasaan Positif, Literasi & Olahraga",
                    "Konten Kampanye Pelajar Hebat Berkarakter"
                )
                JenjangPendidikan.SMA -> listOf(
                    "Kepemimpinan & 7 Kebiasaan Pelajar Indonesia Hebat di SMA",
                    "Aksi Sosial & Pengabdian Masyarakat Berbasis Kebiasaan Positif",
                    "Refleksi Karakter & Manajemen Diri Menuju Perguruan Tinggi"
                )
                JenjangPendidikan.SMK -> listOf(
                    "Budaya Kerja 5R & Kebekerjaan: 7 Kebiasaan Pelajar SMK Hebat",
                    "Disiplin Waktu, Tanggung Jawab & Etos Kerja Siap Industri (BMW)",
                    "Aksi Sosial & Pelayanan Masyarakat Berbasis Kompetensi Keahlian"
                )
            }
        }
    }

    /**
     * Mengembalikan daftar pilihan topik otomatis paling sesuai dengan jenis perangkat ajar yang dipilih.
     */
    fun topicsForFeature(
        featureType: FeatureType,
        kelas: KelasJenjang,
        mapel: String,
        semester: String,
        temaP5: String = CurriculumData.temaP5List.first()
    ): List<String> {
        return when {
            featureType.isBkFeature -> CurriculumData.bkTopikSuggestions(featureType, mapel)
            featureType.isPrincipalFeature -> CurriculumData.principalTopikSuggestions(featureType, mapel)
            featureType == FeatureType.MODUL_P5 -> p5TopicsFor(temaP5, kelas.jenjang)
            featureType == FeatureType.PROTA -> fullYearTopicsFor(kelas, mapel)
            featureType == FeatureType.PROSEM ||
                featureType == FeatureType.CP ||
                featureType == FeatureType.TP ||
                featureType == FeatureType.ATP ||
                featureType == FeatureType.CP_TP_ATP ||
                featureType == FeatureType.DESKRIPSI_RAPOR -> {
                val base = topicsFor(kelas, mapel, semester)
                val semLabel = if (isSemester1(semester)) "Semester 1" else "Semester 2"
                val combined = "Seluruh Bab $semLabel (${base.size} Bab Lengkap): ${
                    base.joinToString("; ") { it.substringAfter(": ").ifBlank { it } }
                }"
                listOf(combined) + base
            }
            else -> topicsFor(kelas, mapel, semester)
        }
    }
}
