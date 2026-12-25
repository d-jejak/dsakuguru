package com.example.model

/**
 * Katalog lengkap Bab & Topik Materi Kurikulum Merdeka jenjang SMA/MA (Fase E Kelas 10 & Fase F Kelas 11–12)
 * yang dikelompokkan per Mata Pelajaran dan Semester (Ganjil & Genap).
 */
internal object KurikulumMerdekaSmaCatalog {

    fun topicsFor(kelas: KelasJenjang, mapel: String, isSemester1: Boolean): List<String> {
        return when (mapel) {
            "Matematika" -> matematikaSma(kelas, isSemester1)
            "Bahasa Indonesia" -> bahasaIndonesiaSma(kelas, isSemester1)
            "Bahasa Inggris" -> bahasaInggrisSma(kelas, isSemester1)
            "Fisika" -> fisikaSma(kelas, isSemester1)
            "Kimia" -> kimiaSma(kelas, isSemester1)
            "Biologi" -> biologiSma(kelas, isSemester1)
            "Ekonomi" -> ekonomiSma(kelas, isSemester1)
            "Sosiologi" -> sosiologiSma(kelas, isSemester1)
            "Geografi" -> geografiSma(kelas, isSemester1)
            "Sejarah" -> sejarahSma(kelas, isSemester1)
            "Pendidikan Pancasila" -> pendidikanPancasilaSma(kelas, isSemester1)
            "Informatika" -> informatikaSma(kelas, isSemester1)
            "Seni Budaya" -> seniBudayaSma(kelas, isSemester1)
            "PJOK" -> pjokSma(kelas, isSemester1)
            "Prakarya dan Kewirausahaan" -> pkwuSma(kelas, isSemester1)
            "Pendidikan Agama" -> pendidikanAgamaSma(kelas, isSemester1)
            else -> fallbackSma(kelas, isSemester1)
        }
    }

    private fun matematikaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Eksponen dan Logaritma",
            "Bab 2: Barisan dan Deret (Aritmetika & Geometri)",
            "Bab 3: Vektor dan Operasinya",
            "Bab 4: Trigonometri (Perbandingan & Segitiga Siku-Siku)"
        ) else listOf(
            "Bab 5: Sistem Persamaan dan Pertidaksamaan Linear (SPLTV)",
            "Bab 6: Fungsi Kuadrat & Grafik Parabola",
            "Bab 7: Statistika (Pemusatan, Letak & Penyebaran Data)",
            "Bab 8: Peluang (Kejadian Saling Lepas & Majemuk)"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Komposisi Fungsi dan Fungsi Invers",
            "Bab 2: Lingkaran (Persamaan, Tali Busur & Garis Singgung)",
            "Bab 3: Statistika Lanjutan (Diagram Pencar & Regresi Linear)"
        ) else listOf(
            "Bab 4: Transformasi Geometri dan Matriks",
            "Bab 5: Polinomial (Suku Banyak & Teorema Sisa)",
            "Bab 6: Fungsi Trigonometri & Pemodelan Gelombang"
        )

        else -> if (sem1) listOf(
            "Bab 1: Transformasi Fungsi & Grafik Lanjutan",
            "Bab 2: Busur dan Juring Lingkaran serta Aplikasinya",
            "Bab 3: Kombinatorika (Permutasi, Kombinasi & Binomial)"
        ) else listOf(
            "Bab 4: Limit Fungsi Aljabar & Trigonometri",
            "Bab 5: Turunan Fungsi & Aplikasi Optimasi",
            "Bab 6: Integral Dasar & Luas Daerah / Persiapan SNBT"
        )
    }

    private fun bahasaIndonesiaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Mengungkap Fakta Alam Secara Objektif (Teks LHO)",
            "Bab 2: Mengungkapkan Kritik Lewat Senyuman (Teks Anekdot)",
            "Bab 3: Menyusuri Nilai dalam Cerita Lintas Zaman (Hikayat)"
        ) else listOf(
            "Bab 4: Belajar Menjadi Negosiator Ulung (Teks Negosiasi)",
            "Bab 5: Memetik Keteladanan dari Biografi Pahlawan",
            "Bab 6: Berkarya dan Berekspresi melalui Puisi"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Mengenalkan dan Mempromosikan Produk Pangan Lokal (Teks Argumentasi)",
            "Bab 2: Menyajikan Berita Inovasi yang Menghibur (Teks Berita)",
            "Bab 3: Menggali Nilai Sejarah Bangsa Lewat Cerita Pendek"
        ) else listOf(
            "Bab 4: Menulis Puisi yang Menginspirasikan Kesempatan untuk Semua",
            "Bab 5: Mengenal Keberagaman Indonesia Lewat Pertunjukan Drama",
            "Bab 6: Berperan dalam Konservasi Alam Indonesia (Karya Ilmiah)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Mengkritisi Informasi dari Berbagai Sumber",
            "Bab 2: Menimbang dan Memaparkan Ide Kewirausahaan (Teks Prosedur/Proposal)",
            "Bab 3: Memahami dan Mendiskusikan Fenomena Kecerdasan Buatan"
        ) else listOf(
            "Bab 4: Menyampaikan Opini tentang Sekolah Masa Depan (Artikel Opini)",
            "Bab 5: Mengungkapkan Kekaguman dalam Narasi Kearifan Lokal (Esai & Novel)",
            "Bab 6: Menulis Cerita dan Praktik Berbicara di Depan Umum (Surat Lamaran Kerja)"
        )
    }

    private fun bahasaInggrisSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Chapter 1: Great Athletes (Descriptive Text & Present Tense)",
            "Chapter 2: Sports Events (Recount Text & Past Tense)",
            "Chapter 3: Sports and Health (Procedure Text & Tips)"
        ) else listOf(
            "Chapter 4: Healthy Foods (Procedure & Analytical Exposition Intro)",
            "Chapter 5: Graffiti (Expository Text & Giving Opinions)",
            "Chapter 6: Fractured Stories (Narrative Text & Moral Values)"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Unit 1: Legend (Narrative Text & Direct/Indirect Speech)",
            "Unit 2: Fairy Tale (Complex Narrative & Figurative Language)",
            "Unit 3: Fantasy (Creative Writing & Story Elements)"
        ) else listOf(
            "Unit 4: Analytical Exposition Text (Argumentation & Modals)",
            "Unit 5: Hortatory Exposition Text (Digital Citizenship & Persuasion)",
            "Unit 6: Academic Discussion, Presentation & Critical Reading"
        )

        else -> if (sem1) listOf(
            "Unit 1: Narrative Text — Environmental Awareness",
            "Unit 2: Argumentative Text — E-Money & Financial Literacy",
            "Unit 3: Hortatory Exposition — Social Media & Well-being"
        ) else listOf(
            "Unit 4: Discussion Text — Technology & Future Careers",
            "Unit 5: Job Application Letter, CV & Interview Skills",
            "Unit 6: Academic Writing & University Readiness (Literasi Bahasa Inggris)"
        )
    }

    private fun fisikaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Pengukuran dalam Kerja Ilmiah (Angka Penting & Ketidakpastian)",
            "Bab 2: Energi Terbarukan & Transformasi Energi"
        ) else listOf(
            "Bab 3: Pemanasan Global: Konsep dan Solusi",
            "Bab 4: Gejala Gelombang & Aplikasi dalam Teknologi"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Vektor dalam Fisika",
            "Bab 2: Kinematika (Gerak Lurus, Parabola & Melingkar)",
            "Bab 3: Dinamika Gerak Partikel (Hukum Newton & Momentum)",
            "Bab 4: Fluida Statis dan Fluida Dinamis"
        ) else listOf(
            "Bab 5: Gelombang, Bunyi dan Cahaya",
            "Bab 6: Kalor dan Perpindahan Kalor",
            "Bab 7: Termodinamika & Mesin Kalor"
        )

        else -> if (sem1) listOf(
            "Bab 1: Listrik Statis (Hukum Coulomb, Medan & Potensial Listrik)",
            "Bab 2: Listrik Arus Searah (Rangkaian DC & Hukum Kirchhoff)",
            "Bab 3: Kemagnetan & Induksi Elektromagnetik (Hukum Faraday)"
        ) else listOf(
            "Bab 4: Arus Bolak-Balik (AC) & Rangkaian RLC",
            "Bab 5: Gelombang Elektromagnetik & Teori Relativitas Khusus",
            "Bab 6: Fisika Kuantum, Inti Atom & Teknologi Digital"
        )
    }

    private fun kimiaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Kimia Hijau dalam Pembangunan Berkelanjutan 2030",
            "Bab 2: Struktur Atom & Konfigurasi Elektron (Fakta Nanomaterial)"
        ) else listOf(
            "Bab 3: Sistem Periodik Unsur & Sifat Keperiodikan",
            "Bab 4: Hukum Dasar Kimia & Pengantar Stoikiometri"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Struktur Atom, Ikatan Kimia & Bentuk Molekul",
            "Bab 2: Stoikiometri Reaksi & Kadar Zat",
            "Bab 3: Hidrokarbon & Minyak Bumi"
        ) else listOf(
            "Bab 4: Termokimia & Perubahan Entalpi",
            "Bab 5: Laju Reaksi & Faktor yang Memengaruhinya",
            "Bab 6: Kesetimbangan Kimia & Prinsip Le Chatelier"
        )

        else -> if (sem1) listOf(
            "Bab 1: Larutan dan Koloid (Asam-Basa, Buffer, Hidrolisis & Ksp)",
            "Bab 2: Sifat Koligatif Larutan",
            "Bab 3: Elektrokimia (Sel Volta, Elektrolisis & Korosi)"
        ) else listOf(
            "Bab 4: Gugus Fungsi dalam Senyawa Karbon",
            "Bab 5: Benzena, Makromolekul & Polimer",
            "Bab 6: Kimia Unsur & Aplikasi Industri Ramah Lingkungan"
        )
    }

    private fun biologiSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Keanekaragaman Hayati & Klasifikasi Makhluk Hidup",
            "Bab 2: Virus dan Peranannya dalam Kehidupan"
        ) else listOf(
            "Bab 3: Inovasi Teknologi Biologi (Bioteknologi Dasar)",
            "Bab 4: Ekosistem, Interaksi & Perubahan Lingkungan"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Menjelajah Sel (Struktur, Organel & Transpor Membran)",
            "Bab 2: Pergerakan Zat melalui Membran Sel",
            "Bab 3: Proses Pengaturan pada Tumbuhan (Jaringan & Fisiologi)"
        ) else listOf(
            "Bab 4: Sistem Transpor dan Pertukaran Zat pada Manusia",
            "Bab 5: Sistem Pertahanan Tubuh terhadap Penyakit (Imunitas)",
            "Bab 6: Sistem Koordinasi, Reproduksi & Tumbuh Kembang"
        )

        else -> if (sem1) listOf(
            "Bab 1: Enzim dan Metabolisme (Katabolisme & Anabolisme)",
            "Bab 2: Genetika dan Pewarisan Sifat (DNA, RNA & Sintesis Protein)",
            "Bab 3: Pola Hereditas Mendel & Mutasi"
        ) else listOf(
            "Bab 4: Evolusi & Bukti-Bukti Evolusi",
            "Bab 5: Inovasi Bioteknologi Modern & Etika Hayati",
            "Bab 6: Review Integratif Biologi Fase F"
        )
    }

    private fun ekonomiSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Pengantar Ilmu Ekonomi, Kelangkaan & Biaya Peluang",
            "Bab 2: Kegiatan Ekonomi, Pasar & Terbentuknya Harga Keseimbangan"
        ) else listOf(
            "Bab 3: Lembaga Keuangan, Bank Sentral & OJK",
            "Bab 4: Literasi Keuangan, Alat Pembayaran & Sistem Ekonomi"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Badan Usaha dalam Perekonomian (BUMN, BUMS & Koperasi)",
            "Bab 2: Pendapatan Nasional dan Kesenjangan Ekonomi",
            "Bab 3: Ketenagakerjaan & Pengangguran"
        ) else listOf(
            "Bab 4: Teori Uang, Indeks Harga & Inflasi",
            "Bab 5: Kebijakan Moneter dan Kebijakan Fiskal (APBN/APBD)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Pertumbuhan dan Pembangunan Ekonomi",
            "Bab 2: Ekonomi Internasional (Perdagangan, Kurs & Neraca Pembayaran)",
            "Bab 3: Persamaan Dasar Akuntansi Perusahaan Jasa"
        ) else listOf(
            "Bab 4: Siklus Akuntansi Perusahaan Jasa & Jurnal Penyesuaian",
            "Bab 5: Laporan Keuangan & Penutupan Akuntansi",
            "Bab 6: Akuntansi Perusahaan Dagang Dasar"
        )
    }

    private fun sosiologiSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Fungsi Sosiologi & Perkembangan Ilmu Sosiologi",
            "Bab 2: Individu, Kelompok Sosial & Hubungan Sosial"
        ) else listOf(
            "Bab 3: Gejala Sosial & Lembaga Sosial di Masyarakat",
            "Bab 4: Pengantar Penelitian Sosial Sederhana"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Kelompok Sosial & Dinamika Masyarakat",
            "Bab 2: Permasalahan Sosial Akibat Pengelompokan Sosial"
        ) else listOf(
            "Bab 3: Konflik Sosial & Resolusi Konflik",
            "Bab 4: Membangun Harmoni Sosial & Integrasi"
        )

        else -> if (sem1) listOf(
            "Bab 1: Perubahan Sosial di Era Kontemporer",
            "Bab 2: Globalisasi dan Masyarakat Digital"
        ) else listOf(
            "Bab 3: Masalah Sosial Akibat Globalisasi & Ketimpangan",
            "Bab 4: Pemberdayaan Komunitas Berbasis Kearifan Lokal"
        )
    }

    private fun geografiSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Konsep, Pendekatan & Prinsip Ilmu Geografi",
            "Bab 2: Pengantar Peta, Penginderaan Jauh & SIG"
        ) else listOf(
            "Bab 3: Penelitian Geografi & Fenomena Geosfer",
            "Bab 4: Litosfer, Atmosfer & Hidrosfer bagi Kehidupan"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Posisi Strategis Indonesia & Potensi Sumber Daya Alam",
            "Bab 2: Keragaman Hayati (Flora & Fauna Dunia serta Indonesia)"
        ) else listOf(
            "Bab 3: Lingkungan Hidup & Kependudukan Indonesia",
            "Bab 4: Mitigasi dan Adaptasi Bencana Alam"
        )

        else -> if (sem1) listOf(
            "Bab 1: Pengembangan Wilayah, Tata Ruang & Pengaruhnya",
            "Bab 2: Pembangunan Wilayah, Revolusi Industri & Kesejahteraan"
        ) else listOf(
            "Bab 3: Dinamika Kerja Sama Antarnegara (Negara Maju & Berkembang)",
            "Bab 4: Pemanfaatan SIG untuk Perencanaan Wilayah Berkelanjutan"
        )
    }

    private fun sejarahSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Pengantar Ilmu Sejarah (Konsep, Ruang, Waktu & Penelitian)",
            "Bab 2: Asal Usul Nenek Moyang & Jalur Rempah Nusantara"
        ) else listOf(
            "Bab 3: Kerajaan Hindu-Buddha di Indonesia",
            "Bab 4: Kerajaan Islam & Jaringan Maritim Nusantara"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Kolonialisme dan Perlawanan Bangsa Indonesia",
            "Bab 2: Pergerakan Kebangsaan Indonesia"
        ) else listOf(
            "Bab 3: Pendudukan Jepang di Indonesia",
            "Bab 4: Proklamasi Kemerdekaan Indonesia"
        )

        else -> if (sem1) listOf(
            "Bab 1: Perjuangan Mempertahankan Kemerdekaan",
            "Bab 2: Demokrasi Liberal hingga Demokrasi Terpimpin"
        ) else listOf(
            "Bab 3: Pemerintahan Masa Orde Baru",
            "Bab 4: Era Reformasi & Peran Indonesia di Dunia Internasional"
        )
    }

    private fun pendidikanPancasilaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Pancasila sebagai Pemersatu Bangsa",
            "Bab 2: Membangun Budaya Taat Hukum & UUD NRI 1945"
        ) else listOf(
            "Bab 3: Mengelola Kebinekaan sebagai Modal Sosial Pembangunan Nasional",
            "Bab 4: Menjadi Warga Negara yang Baik (NKRI & Hak/Kewajiban)"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Menjiwai Pancasila dalam Kehidupan Berbangsa",
            "Bab 2: Demokrasi Berdasarkan UUD NRI Tahun 1945"
        ) else listOf(
            "Bab 3: Harmoni dalam Keberagaman",
            "Bab 4: Menjaga Keutuhan Negara Kesatuan Republik Indonesia"
        )

        else -> if (sem1) listOf(
            "Bab 1: Ber-Pancasila dalam Keseharian di Masyarakat",
            "Bab 2: Ber-Pancasila dalam Kehidupan Global"
        ) else listOf(
            "Bab 3: Kesadaran Warga Negara Menghadapi Kasus Pelanggaran Hak",
            "Bab 4: Praktik Gotong Royong & Partisipasi Publik Berkelanjutan"
        )
    }

    private fun informatikaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Informatika dan Keterampilan Generik",
            "Bab 2: Berpikir Komputasional (Pencarian, Pengurutan, Stack & Queue)",
            "Bab 3: Teknologi Informasi dan Komunikasi (Integrasi Perkantoran)",
            "Bab 4: Sistem Komputer (Hardware, OS & Interaksi Manusia-Komputer)"
        ) else listOf(
            "Bab 5: Jaringan Komputer dan Internet (TCP/IP & Enkripsi)",
            "Bab 6: Analisis Data (Web Scraping & Visualisasi dengan Python/Spreadsheet)",
            "Bab 7: Algoritma dan Pemrograman (Bahasa C / Python Dasar)",
            "Bab 8: Dampak Sosial Informatika & Praktika Lintas Bidang"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Berpikir Komputasional (Strategi Algoritmik & Rekursi)",
            "Bab 2: Jaringan Komputer dan Internet Lanjutan (Topologi & Protokol)"
        ) else listOf(
            "Bab 3: Dampak Sosial Informatika (Keamanan Siber & Etika AI)",
            "Bab 4: Pemrograman Terstruktur & Proyek Aplikasi Kolaboratif"
        )

        else -> if (sem1) listOf(
            "Bab 1: Berpikir Komputasional (Optimasi & Pemodelan Masalah)",
            "Bab 2: Jaringan Komputer, Cloud Computing & Keamanan Data"
        ) else listOf(
            "Bab 3: Dampak Sosial Informatika (Regulasi Digital & Karier TI)",
            "Bab 4: Praktika Lintas Bidang: Rekayasa Solusi Digital & AI Terapan"
        )
    }

    private fun seniBudayaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Apresiasi & Pengenalan Seni Rupa / Musik / Tari / Teater",
            "Bab 2: Eksplorasi Konsep, Teknik & Medium Berkarya Seni"
        ) else listOf(
            "Bab 3: Kreasi Karya Seni Berbasis Kearifan Lokal & Isu Sosial",
            "Bab 4: Pameran / Pertunjukan & Kritik Seni Sederhana"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Analisis Unsur Estetis & Aliran Seni Kontemporer",
            "Bab 2: Perancangan Konsep Karya Seni Orisinal"
        ) else listOf(
            "Bab 3: Kolaborasi Seni Lintas Disiplin & Media Digital",
            "Bab 4: Kurasi, Publikasi & Evaluasi Karya Seni"
        )

        else -> if (sem1) listOf(
            "Bab 1: Manajemen Produksi Pameran / Pertunjukan Seni",
            "Bab 2: Penciptaan Karya Seni Akhir (Portofolio Kreatif)"
        ) else listOf(
            "Bab 3: Kritik Seni, Esai Kuratorial & Dokumentasi",
            "Bab 4: Gelar Karya / Pagelaran Seni SMA"
        )
    }

    private fun pjokSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Strategi Permainan Invasi (Sepak Bola, Basket & Futsal)",
            "Bab 2: Strategi Permainan Net (Bola Voli, Bulu Tangkis & Tenis Meja)",
            "Bab 3: Atletik & Keterampilan Gerak Dasar"
        ) else listOf(
            "Bab 4: Senam Lantai & Aktivitas Gerak Berirama",
            "Bab 5: Kebugaran Jasmani Terkait Kesehatan & Keterampilan",
            "Bab 6: Kesehatan Reproduksi, Pergaulan Sehat & Pencegahan NAPZA"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Analisis Taktik & Strategi Permainan Invasi dan Net",
            "Bab 2: Pencak Silat / Bela Diri & Permainan Lapangan"
        ) else listOf(
            "Bab 3: Perancangan Program Kebugaran Jasmani Individu",
            "Bab 4: Aktivitas Air (Renang & Keselamatan) serta Bahaya HIV/AIDS & IMS"
        )

        else -> if (sem1) listOf(
            "Bab 1: Pengembangan Pola Penyerangan & Pertahanan Permainan Beregu",
            "Bab 2: Evaluasi Gerak Senam & Koreografi Kebugaran"
        ) else listOf(
            "Bab 3: Manajemen Gaya Hidup Aktif & Nutrisi Olahraga",
            "Bab 4: P3K, Pencegahan Cedera Olahraga & Kepemimpinan Tim"
        )
    }

    private fun pkwuSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Kerajinan & Wirausaha Karakteristik Budaya Nonbenda",
            "Bab 2: Rekayasa Teknologi Terapan & Transportasi/Logistik"
        ) else listOf(
            "Bab 3: Budi Daya Tanaman Pangan & Hidroponik Modern",
            "Bab 4: Pengolahan Makanan Awetan dari Bahan Nabati"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Kerajinan Bahan Limbah Berbentuk Bangun Datar & Ruang",
            "Bab 2: Rekayasa Sistem Teknik & Energi Terbarukan"
        ) else listOf(
            "Bab 3: Budi Daya Pembenihan Ikan Konsumsi / Tanaman Hias",
            "Bab 4: Pengolahan Makanan Khas Daerah yang Dimodifikasi"
        )

        else -> if (sem1) listOf(
            "Bab 1: Wirausaha Kerajinan Pasar Lokal & Pasar Global",
            "Bab 2: Rekayasa Jasa Profesi, Profesionalisme & Teknologi Tepat Guna"
        ) else listOf(
            "Bab 3: Budi Daya Unggas & Perencanaan Bisnis Pangan",
            "Bab 4: Pengolahan Makanan Fungsional & Pemasaran Digital (Pitch Deck)"
        )
    }

    private fun pendidikanAgamaSma(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_10 -> if (sem1) listOf(
            "Bab 1: Meraih Kesuksesan dengan Kompetisi dalam Kebaikan & Etos Kerja",
            "Bab 2: Memahami Hakikat dan Mewujudkan Ketauhidan (Syu'abul Iman)",
            "Bab 3: Menjalani Hidup Penuh Manfaat dengan Menghindari Berfoya-foya, Riya & Hasad"
        ) else listOf(
            "Bab 4: Asuransi, Bank, dan Koperasi Syariah untuk Perekonomian Umat",
            "Bab 5: Meneladani Peran Ulama Penyebar Ajaran Islam di Indonesia",
            "Bab 6: Menjauhi Pergaulan Bebas & Perbuatan Zina serta Hakikat Mencintai Allah"
        )

        KelasJenjang.KELAS_11 -> if (sem1) listOf(
            "Bab 1: Membiasakan Berpikir Kritis dan Semangat Mencintai Iptek",
            "Bab 2: Bukti Beriman: Memenuhi Janji, Mensyukuri Nikmat, Menjaga Lisan & Aib",
            "Bab 3: Menghindari Perkelahian Pelajar, Miras dan Narkoba"
        ) else listOf(
            "Bab 4: Menebarkan Islam dengan Santun & Damai melalui Dakwah, Khutbah & Tablig",
            "Bab 5: Meneladani Jejak Langkah Ulama Indonesia yang Mendunia",
            "Bab 6: Menguatkan Kerukunan melalui Toleransi & Pernikahan dalam Islam"
        )

        else -> if (sem1) listOf(
            "Bab 1: Sabar Menghadapi Musibah dan Ujian serta Berpikir Kritis",
            "Bab 2: Hakikat Iman, Islam & Ihsan serta Etika Berorganisasi",
            "Bab 3: Mawaris (Ketentuan Pembagian Waris dalam Islam)"
        ) else listOf(
            "Bab 4: Perkembangan Peradaban Islam di Dunia Modern",
            "Bab 5: Cinta Tanah Air & Moderasi Beragama dalam Bingkai NKRI",
            "Bab 6: Etika Digital, Kewirausahaan Syariah & Kepemimpinan"
        )
    }

    private fun fallbackSma(kelas: KelasJenjang, sem1: Boolean): List<String> = if (sem1) {
        listOf(
            "Bab 1: Konsep Esensial & Analisis Kritis ${kelas.label} (Semester 1)",
            "Bab 2: Pemecahan Masalah Kompleks & Penalaran ${kelas.fase}",
            "Bab 3: Proyek Riset Kolaboratif & Presentasi Ilmiah"
        )
    } else {
        listOf(
            "Bab 4: Pendalaman Konsep & Aplikasi Nyata ${kelas.label} (Semester 2)",
            "Bab 5: Studi Kasus Kontemporer & Evaluasi Kritis ${kelas.fase}",
            "Bab 6: Asesmen Sumatif & Refleksi Kesiapan Studi Lanjut"
        )
    }
}
