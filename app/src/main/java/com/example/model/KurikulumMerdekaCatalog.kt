package com.example.model

/**
 * Facade katalog topik materi Kurikulum Merdeka (SD Fase A–C & SMP Fase D)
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
        return if (kelas.jenjang == JenjangPendidikan.SD) {
            KurikulumMerdekaSdCatalog.topicsFor(kelas, mapel, sem1)
        } else {
            KurikulumMerdekaSmpCatalog.topicsFor(kelas, mapel, sem1)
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
        val isSd = jenjang == JenjangPendidikan.SD
        return when {
            temaP5.contains("Berkelanjutan", ignoreCase = true) -> if (isSd) listOf(
                "Sampahku Tanggung Jawabku: Pilah Sampah & Kompos Mini",
                "Kebun Sayur Organik & Apotek Hidup di Kelas",
                "Hemat Air dan Listrik: Pahlawan Energi Cilik",
                "Kreasi Ecobrick & Daur Ulang Botol Plastik"
            ) else listOf(
                "Zero Waste School: Bank Sampah Digital & Komposting",
                "Aksi Mitigasi Perubahan Iklim & Jejak Karbon Remaja",
                "Hidroponik & Kebun Pangan Berkelanjutan Sekolah",
                "Kampanye Pengurangan Plastik Sekali Pakai"
            )

            temaP5.contains("Kearifan Lokal", ignoreCase = true) -> if (isSd) listOf(
                "Eksplorasi Permainan Tradisional Nusantara",
                "Kuliner Sehat & Jajanan Tradisional Daerahku",
                "Cerita Rakyat & Dongeng Warisan Leluhur",
                "Batik Jumputan & Motif Khas Daerah"
            ) else listOf(
                "Dokumentasi Warisan Budaya & Sejarah Lokal Daerah",
                "Revitalisasi Kuliner & Jamu Tradisional Bernilai Ekonomi",
                "Festival Seni, Bahasa Daerah & Aksara Nusantara",
                "Arsitektur & Kearifan Ekologi Masyarakat Lokal"
            )

            temaP5.contains("Bhinneka", ignoreCase = true) -> if (isSd) listOf(
                "Indahnya Berteman dalam Keberagaman Budaya",
                "Festival Pakaian, Lagu & Tari Nusantara di Sekolah",
                "Pohon Toleransi & Anti Perundungan Kelas"
            ) else listOf(
                "Dialog Lintas Budaya & Moderasi Beragama Pelajar",
                "Membangun Sekolah Ramah Keberagaman & Anti-Intoleransi",
                "Kampanye Digital: Bersatu dalam Perbedaan"
            )

            temaP5.contains("Jiwa dan Raganya", ignoreCase = true) -> if (isSd) listOf(
                "Sekolahku Ramah Anak: Stop Bullying Sejak Dini",
                "Bekal Sehat Bergizi & Senam Ceria Bersama",
                "Mengelola Emosi & Kebiasaan Hidup Bersih Sehat"
            ) else listOf(
                "Duta Anti-Perundungan (Anti-Bullying) & Kesehatan Mental",
                "Gaya Hidup Sehat Remaja: Gizi Seimbang & Anti-Rokok",
                "Detoks Digital & Keseimbangan Waktu Layar"
            )

            temaP5.contains("Kewirausahaan", ignoreCase = true) -> if (isSd) listOf(
                "Market Day Cilik: Olahan Pangan Sehat Buatan Sendiri",
                "Kreasi Suvenir & Kerajinan Ramah Lingkungan",
                "Belajar Menabung, Berhitung & Berwirausaha Jujur"
            ) else listOf(
                "Startup Pelajar: Produk Kreatif Berbasis Potensi Lokal",
                "Pemasaran Digital & Kemasan Kreatif Produk UMKM Sekolah",
                "Wirausaha Sosial: Produk Daur Ulang Bernilai Jual"
            )

            temaP5.contains("Rekayasa", ignoreCase = true) -> if (isSd) listOf(
                "Merancang Filter Air Sederhana dari Bahan Sekitar",
                "Prototipe Mainan Edukatif Berbasis Sains Sederhana",
                "Poster & Video Edukasi Digital Ramah Anak"
            ) else listOf(
                "Inovasi Teknologi Tepat Guna: Penyiram Tanaman Otomatis",
                "Aplikasi / Media Edukasi Digital untuk Masalah Sekolah",
                "Rekayasa Pengolahan Air Hujan & Energi Surya Mini"
            )

            else -> if (isSd) listOf(
                "Gerakan 7 Kebiasaan Anak Indonesia Hebat di Rumah & Sekolah",
                "Jurnal Harian: Bangun Pagi, Beribadah, Gemar Belajar & Olahraga",
                "Aksi Bermasyarakat & Tidur Cepat Anak Hebat"
            ) else listOf(
                "Implementasi 7 Kebiasaan Anak Indonesia Hebat bagi Remaja",
                "Tantangan 21 Hari Kebiasaan Positif, Literasi & Olahraga",
                "Konten Kampanye Pelajar Hebat Berkarakter"
            )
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
