package com.example.model

/**
 * Katalog lengkap Bab & Topik Materi Kurikulum Merdeka jenjang SMP/MTs (Fase D, Kelas 7–9)
 * yang dikelompokkan per Mata Pelajaran dan Semester (Ganjil & Genap).
 */
internal object KurikulumMerdekaSmpCatalog {

    fun topicsFor(kelas: KelasJenjang, mapel: String, isSemester1: Boolean): List<String> {
        return when (mapel) {
            "Matematika" -> matematikaSmp(kelas, isSemester1)
            "Bahasa Indonesia" -> bahasaIndonesiaSmp(kelas, isSemester1)
            "Bahasa Inggris" -> bahasaInggrisSmp(kelas, isSemester1)
            "IPA" -> ipaSmp(kelas, isSemester1)
            "IPS" -> ipsSmp(kelas, isSemester1)
            "Pendidikan Pancasila" -> pendidikanPancasilaSmp(kelas, isSemester1)
            "Informatika" -> informatikaSmp(kelas, isSemester1)
            "Seni Budaya" -> seniBudayaSmp(kelas, isSemester1)
            "PJOK" -> pjokSmp(kelas, isSemester1)
            "Prakarya" -> prakaryaSmp(kelas, isSemester1)
            "Pendidikan Agama" -> pendidikanAgamaSmp(kelas, isSemester1)
            else -> fallbackSmp(kelas, isSemester1)
        }
    }

    private fun matematikaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Bilangan Bulat & Operasi Hitungnya",
            "Bab 2: Bilangan Rasional (Pecahan & Desimal)",
            "Bab 3: Rasio, Perbandingan Senilai & Berbalik Nilai",
            "Bab 4: Bentuk Aljabar & Sifat-Sifat Operasinya"
        ) else listOf(
            "Bab 5: Kesebangunan, Garis dan Sudut",
            "Bab 6: Persamaan & Pertidaksamaan Linear Satu Variabel (PLSV/PtLSV)",
            "Bab 7: Data dan Diagram (Diagram Batang, Garis & Lingkaran)",
            "Bab 8: Aritmetika Sosial dalam Kehidupan Sehari-hari"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Bilangan Berpangkat & Bentuk Akar",
            "Bab 2: Teorema Pythagoras & Aplikasinya",
            "Bab 3: Persamaan Linear dan Pertidaksamaan Linear Satu Variabel",
            "Bab 4: Relasi dan Fungsi"
        ) else listOf(
            "Bab 5: Persamaan Garis Lurus (Gradien & Grafik)",
            "Bab 6: Sistem Persamaan Linear Dua Variabel (SPLDV)",
            "Bab 7: Statistika (Pemusatan & Penyebaran Data)",
            "Bab 8: Bangun Ruang Sisi Datar (Prisma, Limas, Kubus & Balok)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Sistem Persamaan Linear Dua Variabel (Pendalaman & Aplikasi)",
            "Bab 2: Bangun Ruang Sisi Lengkung (Tabung, Kerucut & Bola)",
            "Bab 3: Transformasi Geometri (Translasi, Refleksi, Rotasi & Dilatasi)",
            "Bab 4: Kekongruenan dan Kesebangunan Bangun Datar"
        ) else listOf(
            "Bab 5: Fungsi Kuadrat & Grafik Parabola",
            "Bab 6: Peluang, Ruang Sampel & Frekuensi Harapan",
            "Bab 7: Pemilihan Sampel & Analisis Data Statistika",
            "Bab 8: Pemecahan Masalah Numerasi & Literasi Matematika Fase D"
        )
    }

    private fun bahasaIndonesiaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Jelajah Nusantara (Teks Deskripsi)",
            "Bab 2: Berkelana di Dunia Imajinasi (Puisi Rakyat & Cerita Fantasi)",
            "Bab 3: Hal yang Baik bagi Tubuh (Teks Prosedur)"
        ) else listOf(
            "Bab 4: Aksi Nyata Para Pelindung Bumi (Teks Berita)",
            "Bab 5: Membuka Gerbang Dunia (Teks Tanggapan Buku Fiksi & Nonfiksi)",
            "Bab 6: Sampaikan Melalui Surat (Surat Pribadi & Surat Resmi)"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Menulis Teks Laporan Hasil Observasi (LHO)",
            "Bab 2: Membuat Iklan, Slogan, dan Poster",
            "Bab 3: Menulis Artikel Ilmiah Populer"
        ) else listOf(
            "Bab 4: Mengulas Karya Fiksi (Resensi & Unsur Intrinsik)",
            "Bab 5: Menciptakan Puisi (Puisi Diafan & Prismatis)",
            "Bab 6: Menulis Teks Pidato Persuasif"
        )

        else -> if (sem1) listOf(
            "Bab 1: Demi Keluarga (Teks Deskripsi & Infografik)",
            "Bab 2: Buku-Buku Berbicara (Teks Prosedur & Proses Kreatif)",
            "Bab 3: Komunikasi Ujung Jari (Teks Rekon & Etika Digital)"
        ) else listOf(
            "Bab 4: Dari Hobi Menjadi Pundi-Pundi (Teks Eksplanasi & Poster)",
            "Bab 5: Menuju Laut (Teks Laporan & Teks Diskusi)",
            "Bab 6: Merencanakan Masa Depan (Teks Argumentasi & Peta Pikiran)"
        )
    }

    private fun bahasaInggrisSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Chapter 1: About Me (Introducing Self, Hobbies & Describing People)",
            "Chapter 2: Culinary and Me (Food, Drinks, Recipe & Procedure Text)",
            "Chapter 3: Home Sweet Home (Rooms in a House & Chores)"
        ) else listOf(
            "Chapter 4: My School Activities (Class Schedule & Online Learning)",
            "Chapter 5: This Is My School (School Buildings & Extracurriculars)",
            "Chapter 6: Simple Present Tense & Descriptive Text Practice"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Chapter 1: Celebrating Independence Day (Recount Text & Past Tense)",
            "Chapter 2: Kindness Begins with Me (Narrative Text: Fable & Folktale)",
            "Chapter 3: Love Our World (Giving Instructions, Posters & Environment)"
        ) else listOf(
            "Chapter 4: No Littering (Past Continuous & Recount of Environmental Action)",
            "Chapter 5: Embrace Yourself (Asking & Giving Opinion, Complimenting)",
            "Chapter 6: Expressing Wishes, Congratulations & Short Functional Text"
        )

        else -> if (sem1) listOf(
            "Chapter 1: Exploring Fauna of Indonesia (Report Text & Passive Voice)",
            "Chapter 2: Taking Trips (Recount Text: Holiday Experience)",
            "Chapter 3: Journeys to the Fantasy Worlds (Narrative Text)"
        ) else listOf(
            "Chapter 4: Upcycling Used Materials (Descriptive & Price Expressions)",
            "Chapter 5: Digital Life (Procedure Text: Using Apps & Digital Safety)",
            "Chapter 6: Presentation Skills & Reviewing Short Texts"
        )
    }

    private fun ipaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Hakikat Ilmu Sains dan Metode Ilmiah (Pengukuran)",
            "Bab 2: Zat dan Perubahannya (Wujud Zat, Perubahan Fisika & Kimia)",
            "Bab 3: Suhu, Kalor, dan Pemuaian",
            "Bab 4: Gerak dan Gaya (Hukum Newton)"
        ) else listOf(
            "Bab 5: Klasifikasi Makhluk Hidup (Taksonomi & Kunci Dikotomi)",
            "Bab 6: Ekologi dan Keanekaragaman Hayati Indonesia",
            "Bab 7: Bumi dan Tata Surya (Rotasi, Revolusi & Gerhana)"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Pengenalan Sel dan Mikroskop",
            "Bab 2: Struktur dan Fungsi Tubuh Makhluk Hidup (Pencernaan, Pernapasan, Peredaran Darah & Ekskresi)",
            "Bab 3: Usaha, Energi, dan Pesawat Sederhana"
        ) else listOf(
            "Bab 4: Getaran, Gelombang, dan Cahaya (Alat Optik)",
            "Bab 5: Unsur, Senyawa, dan Campuran",
            "Bab 6: Struktur Bumi dan Perkembangannya (Lempeng Tektonik & Gunung Api)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Pertumbuhan dan Perkembangan Makhluk Hidup",
            "Bab 2: Sistem Koordinasi, Reproduksi, dan Homeostasis Manusia",
            "Bab 3: Tekanan (Zat Padat, Hidrostatis, Hukum Pascal & Archimedes)",
            "Bab 4: Listrik, Magnet, dan Sumber Energi Alternatif"
        ) else listOf(
            "Bab 5: Reaksi-Reaksi Kimia dan Dinamikanya (Asam, Basa & Garam)",
            "Bab 6: Pewarisan Sifat dan Bioteknologi (Hukum Mendel & Pangan)",
            "Bab 7: Isu-Isu Lingkungan (Pemanasan Global, Krisis Energi & Pangan)"
        )
    }

    private fun ipsSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Tema 1: Keluarga Awal Kehidupan (Lokasi, Peta & Sosialisasi)",
            "Tema 2: Keberagaman Lingkungan Sekitar (Interaksi Sosial & Zaman Praaksara)"
        ) else listOf(
            "Tema 3: Potensi Ekonomi Lingkungan (Sumber Daya Alam, Permintaan & Penawaran)",
            "Tema 4: Pemberdayaan Masyarakat (Keragaman Sosial Budaya & Literasi Keuangan)"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Tema 1: Kondisi Geografis dan Pelestarian Sumber Daya Alam",
            "Tema 2: Kemajemukan Masyarakat Indonesia (Mobilitas Sosial & Keragaman)"
        ) else listOf(
            "Tema 3: Nasionalisme dan Jati Diri Bangsa (Penjajahan hingga Pergerakan Nasional)",
            "Tema 4: Pembangunan Perekonomian Indonesia (Perdagangan & Ekspor-Impor)"
        )

        else -> if (sem1) listOf(
            "Tema 1: Manusia dan Perubahan (Perubahan Sosial & Modernisasi)",
            "Tema 2: Perkembangan Ekonomi Digital (Uang, Lembaga Keuangan & Fintech)"
        ) else listOf(
            "Tema 3: Tantangan Pembangunan Indonesia (Dari Orde Lama hingga Reformasi)",
            "Tema 4: Kerja Sama Dunia (Globalisasi, SDGs & Peran Indonesia)"
        )
    }

    private fun pendidikanPancasilaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Sejarah Kelahiran Pancasila (BPUPK, PPKI & Nilai Pancasila)",
            "Bab 2: Penerapan Nilai-Nilai Pancasila dalam Kehidupan",
            "Bab 3: Patuh Terhadap Norma dan UUD NRI Tahun 1945"
        ) else listOf(
            "Bab 4: Keberagaman Bangsa Indonesia dalam Bingkai Bhinneka Tunggal Ika",
            "Bab 5: Wilayah Negara Kesatuan Republik Indonesia (NKRI)",
            "Bab 6: Kerja Sama dan Gotong Royong dalam Kehidupan Bermasyarakat"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Pancasila dalam Kehidupan Bangsaku (Dasar Negara & Pandangan Hidup)",
            "Bab 2: Pedoman Negaraku (Fungsi & Kedudukan UUD NRI Tahun 1945)",
            "Bab 3: Tata Urutan Peraturan Perundang-Undangan di Indonesia"
        ) else listOf(
            "Bab 4: Melestarikan Budaya Bangsaku (Identitas & Kearifan Lokal)",
            "Bab 5: Merawat Keutuhan Bangsa dan Negaraku (Wawasan Nusantara)",
            "Bab 6: Literasi Digital & Etika Kewarganegaraan di Era Modern"
        )

        else -> if (sem1) listOf(
            "Bab 1: Hubungan Pancasila dengan UUD NRI 1945, Bhinneka Tunggal Ika & NKRI",
            "Bab 2: Hak dan Kewajiban Warga Negara Indonesia",
            "Bab 3: Kemerdekaan Berpendapat Warga Negara pada Era Keterbukaan Informasi"
        ) else listOf(
            "Bab 4: Menjaga dan Melestarikan Tradisi, Kearifan Lokal serta Budaya",
            "Bab 5: Menjaga Keutuhan Wilayah NKRI & Bela Negara",
            "Bab 6: Demokrasi Pancasila dan Partisipasi Generasi Muda"
        )
    }

    private fun informatikaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Informatika dan Keterampilan Generik",
            "Bab 2: Berpikir Komputasional (Algoritma, Dekomposisi & Pola)",
            "Bab 3: Teknologi Informasi dan Komunikasi (Pengolah Kata & Surel)",
            "Bab 4: Sistem Komputer (Perangkat Keras, Lunak & Biner)"
        ) else listOf(
            "Bab 5: Jaringan Komputer dan Internet (Koneksi & Proteksi Data)",
            "Bab 6: Analisis Data dengan Lembar Kerja (Spreadsheet)",
            "Bab 7: Algoritma dan Pemrograman Visual (Scratch)",
            "Bab 8: Dampak Sosial Informatika & Praktika Lintas Bidang"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Informatika dan Pembelajarannya",
            "Bab 2: Berpikir Komputasional (Fungsi, Himpunan & Representasi Data)",
            "Bab 3: Teknologi Informasi dan Komunikasi (Integrasi Aplikasi Perkantoran)",
            "Bab 4: Sistem Komputer (Pengalamatan Memori & Gerbang Logika)"
        ) else listOf(
            "Bab 5: Jaringan Komputer dan Internet (Routing & Keamanan Jaringan)",
            "Bab 6: Analisis Data (Pencarian, Ringkasan & Visualisasi Grafik)",
            "Bab 7: Algoritma dan Pemrograman (Scratch / Blockly Lanjutan)",
            "Bab 8: Dampak Sosial Media & Keamanan Siber"
        )

        else -> if (sem1) listOf(
            "Bab 1: Informatika SMP & Refleksi Pembelajaran",
            "Bab 2: Berpikir Komputasional (Struktur Data Graf & Pohon)",
            "Bab 3: Teknologi Informasi dan Komunikasi (Blog, Vlog & Integrasi Konten)",
            "Bab 4: Sistem Komputer & Mekanisme Eksekusi Program"
        ) else listOf(
            "Bab 5: Analisis Data & Pengambilan Keputusan Berbasis Data",
            "Bab 6: Algoritma & Pemrograman Prosedural (Scratch / Python Dasar)",
            "Bab 7: Dampak Sosial Informatika (Keamanan Data, Privasi & Hoaks)",
            "Bab 8: Praktika Lintas Bidang: Proyek Solusi Digital Sekolah"
        )
    }

    private fun seniBudayaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Seni Rupa: Menggambar Flora, Fauna & Alam Benda",
            "Bab 2: Seni Rupa: Mendesain Ragam Hias & Tipografi Sederhana",
            "Bab 3: Seni Musik: Bernyanyi Solo & Teknik Vokal (Pernapasan & Artikulasi)",
            "Bab 4: Seni Tari: Sejarah, Fungsi & Unsur Gerak Tari Tradisi"
        ) else listOf(
            "Bab 5: Seni Rupa: Membuat Logo & Karya Daur Ulang Kreatif",
            "Bab 6: Seni Musik: Bermain Alat Musik Sederhana & Ansambel",
            "Bab 7: Seni Tari: Komposisi Tari & Desain Pola Lantai",
            "Bab 8: Seni Teater: Dasar Pemeranan, Olah Tubuh & Olah Vokal"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Seni Rupa: Menggambar Perspektif & Skala Grid",
            "Bab 2: Seni Rupa: Menggambar Ilustrasi & Poster",
            "Bab 3: Seni Musik: Apresiasi Ragam Lagu & Musik Tradisional Nusantara",
            "Bab 4: Seni Tari: Nilai Estetis & Ragam Gerak Tari Tradisional"
        ) else listOf(
            "Bab 5: Seni Rupa: Ragam Hias Nusantara & Karya Kriya Fungsional",
            "Bab 6: Seni Musik: Membuat Aransemen & Pertunjukan Musik Sederhana",
            "Bab 7: Seni Tari: Penciptaan Karya Tari Kreasi Berbasis Tradisi",
            "Bab 8: Seni Teater: Menulis Naskah & Pementasan Pantomim / Drama"
        )

        else -> if (sem1) listOf(
            "Bab 1: Seni Rupa: Seni Lukis, Gaya/Aliran & Teknik Berkarya",
            "Bab 2: Seni Rupa: Seni Patung & Seni Grafis (Cetak Tinggi/Saring)",
            "Bab 3: Seni Musik: Menyanyikan Lagu Modern & Aransemen Vokal Grup",
            "Bab 4: Seni Tari: Ragam Tari Kreasi Nusantara & Tata Pentas"
        ) else listOf(
            "Bab 5: Seni Rupa: Merancang Pameran Karya Seni Sekolah",
            "Bab 6: Seni Musik: Pertunjukan Ansambel Musik Modern/Tradisi",
            "Bab 7: Seni Tari: Kritik Tari & Pementasan Tari Kreasi",
            "Bab 8: Seni Teater: Manajemen Produksi & Pementasan Teater Modern"
        )
    }

    private fun pjokSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Permainan Invasi (Sepak Bola & Bola Basket)",
            "Bab 2: Permainan Net (Bola Voli & Bulu Tangkis)",
            "Bab 3: Permainan Lapangan (Kasti / Softball)",
            "Bab 4: Bela Diri Pencak Silat (Sikap, Kuda-Kuda & Serangan Dasar)"
        ) else listOf(
            "Bab 5: Atletik: Lari Jarak Pendek, Lompat Jauh & Tolak Peluru",
            "Bab 6: Senam Lantai & Aktivitas Gerak Berirama",
            "Bab 7: Aktivitas Kebugaran Jasmani Terkait Kesehatan",
            "Bab 8: Pola Makan Sehat, Bergizi & Seimbang"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Variasi & Kombinasi Permainan Invasi (Sepak Bola & Basket)",
            "Bab 2: Variasi & Kombinasi Permainan Net (Bola Voli & Tenis Meja)",
            "Bab 3: Variasi Permainan Lapangan & Bela Diri Pencak Silat",
            "Bab 4: Atletik: Lari Estafet, Lompat Jauh & Lempar Cakram"
        ) else listOf(
            "Bab 5: Senam Lantai (Meroda & Guling Lenting) serta Senam Irama",
            "Bab 6: Aktivitas Air (Renang Gaya Dada & Keselamatan Air)",
            "Bab 7: Peningkatan Kebugaran Jasmani (Kelincahan & Daya Tahan)",
            "Bab 8: Pencegahan Pergaulan Bebas & Keselamatan di Jalan Raya"
        )

        else -> if (sem1) listOf(
            "Bab 1: Strategi & Taktik Permainan Invasi (Sepak Bola & Basket)",
            "Bab 2: Strategi & Taktik Permainan Net (Bola Voli & Bulu Tangkis)",
            "Bab 3: Bela Diri Pencak Silat (Kombinasi Serangan & Belaan)",
            "Bab 4: Atletik: Lari Jarak Menengah, Lompat Tinggi & Lempar Lembing"
        ) else listOf(
            "Bab 5: Rangkaian Gerak Senam Lantai & Koreografi Senam Irama",
            "Bab 6: Renang Gaya Bebas / Punggung & Penyelamatan di Air",
            "Bab 7: Program Latihan Kebugaran Jasmani Mandiri",
            "Bab 8: Pertolongan Pertama Pada Kecelakaan (P3K) & Peran Aktivitas Fisik"
        )
    }

    private fun prakaryaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Kerajinan Bahan Alam Lunak (Tanah Liat, Serat & Pelepah)",
            "Bab 2: Rekayasa: Miniatur Bangunan & Jembatan Sederhana",
            "Bab 3: Budi Daya Tanaman Sayuran Organik",
            "Bab 4: Pengolahan Bahan Pangan Buah & Sayuran Segar"
        ) else listOf(
            "Bab 5: Kerajinan Bahan Limbah Lunak (Kertas, Plastik & Kain Perca)",
            "Bab 6: Rekayasa: Alat Penjernih Air Sederhana",
            "Bab 7: Budi Daya Tanaman Obat Keluarga (TOGA)",
            "Bab 8: Pengolahan Hasil Samping Buah & Sayuran Menjadi Produk Pangan"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Kerajinan Bahan Limbah Organik (Tempurung, Kulit Jagung & Kayu)",
            "Bab 2: Rekayasa: Teknologi Informasi & Rangkaian Lampu Otomatis",
            "Bab 3: Budi Daya Ternak Kesayangan / Unggas Petelur",
            "Bab 4: Pengolahan Bahan Pangan Serealia, Kacang-Kacangan & Umbi"
        ) else listOf(
            "Bab 5: Kerajinan Bahan Limbah Anorganik (Kaca, Logam & Botol Plastik)",
            "Bab 6: Rekayasa: Alat Pengukur Suhu / Detektor Sederhana",
            "Bab 7: Budi Daya Satwa Harapan & Hidroponik",
            "Bab 8: Pengolahan Bahan Pangan Setengah Jadi dari Serealia & Umbi"
        )

        else -> if (sem1) listOf(
            "Bab 1: Kerajinan Bahan Alam Semi Keras & Keras (Kayu, Bambu & Rotan)",
            "Bab 2: Rekayasa: Instalasi Listrik Rumah Tangga & Pengaman Arus",
            "Bab 3: Budi Daya Ikan Konsumsi (Lele, Nila & Gurame)",
            "Bab 4: Pengolahan Hasil Peternakan dan Perikanan Menjadi Pangan Siap Saji"
        ) else listOf(
            "Bab 5: Kerajinan Berbasis Media Campuran & Kemasan Produk",
            "Bab 6: Rekayasa: Dasar Elektronika & Otomatisasi Lampu/Sensor",
            "Bab 7: Budi Daya Ikan Hias & Pengemasan Wirausaha",
            "Bab 8: Pengolahan Pangan Setengah Jadi & Hasil Samping Perikanan/Peternakan"
        )
    }

    private fun pendidikanAgamaSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_7 -> if (sem1) listOf(
            "Bab 1: Al-Qur'an dan Sunah sebagai Pedoman Hidup (Q.S. An-Nisa: 59 & An-Nahl: 64)",
            "Bab 2: Meneladani Nama dan Sifat Allah (Asmaulhusna Al-Alim, Al-Khabir, As-Sami, Al-Basir)",
            "Bab 3: Menghadirkan Salat dan Zikir dalam Kehidupan",
            "Bab 4: Mengagungkan Allah Swt. dengan Tunduk pada Perintah-Nya (Sujud Syukur, Sahwi & Tilawah)"
        ) else listOf(
            "Bab 5: Damaskus: Pusat Peradaban Timur Islam (Bani Umayyah)",
            "Bab 6: Alam Semesta sebagai Tanda Kekuasaan Allah (Q.S. Al-Anbiya: 30 & Al-A'raf: 54)",
            "Bab 7: Mawas Diri dan Intropeksi (Iman kepada Malaikat)",
            "Bab 8: Menghindari Gibah, Melaksanakan Tabayun & Rukhsah dalam Ibadah"
        )

        KelasJenjang.KELAS_8 -> if (sem1) listOf(
            "Bab 1: Inspirasi Al-Qur'an: Melestarikan Alam & Menjaga Kehidupan (Q.S. Ar-Rum: 41)",
            "Bab 2: Meyakini Kitab-Kitab Allah: Menjadi Generasi Pecinta Al-Qur'an",
            "Bab 3: Menjadi Pribadi Berintegritas dengan Sifat Amanah dan Jujur",
            "Bab 4: Ibadah dengan Disiplin: Salat Gerhana, Istiska & Jenazah"
        ) else listOf(
            "Bab 5: Meneladani Produktivitas dalam Berkarya (Masa Keemasan Bani Abbasiyah)",
            "Bab 6: Inspirasi Al-Qur'an: Indahnya Beragama Secara Moderat (Q.S. Al-Baqarah: 143)",
            "Bab 7: Meyakini Nabi dan Rasul Allah: Menjadi Generasi Digital Berkarakter",
            "Bab 8: Menjadi Generasi Toleran & Transaksi Jual Beli, Hutang Piutang, Riba"
        )

        else -> if (sem1) listOf(
            "Bab 1: Al-Qur'an Menginspirasi: Meraih Kesuksesan dengan Semangat Mencari Ilmu",
            "Bab 2: Meyakini Hari Akhir dengan Mawas Diri",
            "Bab 3: Indahnya Etika Pergaulan dan Komunikasi Islami",
            "Bab 4: Bersyukur dengan Akikah, Peduli Sesama dengan Berkurban"
        ) else listOf(
            "Bab 5: Mengapresiasi Peradaban Daulah Usmani",
            "Bab 6: Al-Qur'an Menginspirasi: Menjadi Khalifatullah Fil 'Ard Penebar Kasih Sayang",
            "Bab 7: Meraih Ketenangan Jiwa dengan Meyakini Qada dan Qadar",
            "Bab 8: Seni Islami sebagai Sarana Dakwah & Mazhab Fikih dalam Islam"
        )
    }

    private fun fallbackSmp(kelas: KelasJenjang, sem1: Boolean): List<String> = if (sem1) {
        listOf(
            "Bab 1: Konsep Esensial & Pengamatan Kontekstual ${kelas.label} (Semester 1)",
            "Bab 2: Analisis Masalah & Penalaran Kritis ${kelas.fase}",
            "Bab 3: Proyek Kolaboratif & Presentasi Karya"
        )
    } else {
        listOf(
            "Bab 4: Pendalaman Konsep & Penerapan Nyata ${kelas.label} (Semester 2)",
            "Bab 5: Studi Kasus Kontemporer & Pemecahan Masalah ${kelas.fase}",
            "Bab 6: Evaluasi Sumatif & Refleksi Pembelajaran"
        )
    }
}
