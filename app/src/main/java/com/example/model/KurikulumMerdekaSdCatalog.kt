package com.example.model

/**
 * Katalog lengkap Bab & Topik Materi Kurikulum Merdeka jenjang SD/MI (Fase A–C, Kelas 1–6)
 * yang dikelompokkan per Mata Pelajaran dan Semester (Ganjil & Genap).
 */
internal object KurikulumMerdekaSdCatalog {

    fun topicsFor(kelas: KelasJenjang, mapel: String, isSemester1: Boolean): List<String> {
        return when (mapel) {
            "Matematika" -> matematikaSd(kelas, isSemester1)
            "Bahasa Indonesia" -> bahasaIndonesiaSd(kelas, isSemester1)
            "IPAS" -> ipasSd(kelas, isSemester1)
            "Pendidikan Pancasila" -> pendidikanPancasilaSd(kelas, isSemester1)
            "Seni Budaya" -> seniBudayaSd(kelas, isSemester1)
            "PJOK" -> pjokSd(kelas, isSemester1)
            "Bahasa Inggris" -> bahasaInggrisSd(kelas, isSemester1)
            "Pendidikan Agama" -> pendidikanAgamaSd(kelas, isSemester1)
            else -> fallbackSd(kelas, isSemester1)
        }
    }

    private fun matematikaSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1 -> if (sem1) listOf(
            "Bab 1: Ayo Membilang sampai dengan 10",
            "Bab 2: Penjumlahan sampai dengan 10",
            "Bab 3: Pengurangan sampai dengan 10",
            "Bab 4: Mengenal Bentuk Bangun Datar & Bangun Ruang"
        ) else listOf(
            "Bab 5: Ayo Membilang sampai dengan 20",
            "Bab 6: Penjumlahan & Pengurangan sampai dengan 20",
            "Bab 7: Mengukur Panjang Benda (Satuan Tidak Baku)",
            "Bab 8: Mengenal Diagram Gambar & Mengelompokkan Data"
        )

        KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Ayo Membilang sampai dengan 50",
            "Bab 2: Penjumlahan & Pengurangan Bilangan Cacah sampai 20",
            "Bab 3: Bentuk di Sekitar Kita (Bangun Datar & Ruang)",
            "Bab 4: Posisi Benda & Pola di Sekitar Kita"
        ) else listOf(
            "Bab 5: Pecahan Sederhana (Setengah & Seperempat)",
            "Bab 6: Pengukuran Berat & Waktu (Jam)",
            "Bab 7: Ayo Membilang sampai dengan 100",
            "Bab 8: Penyajian Data dengan Turus & Diagram Gambar"
        )

        KelasJenjang.KELAS_3 -> if (sem1) listOf(
            "Bab 1: Bilangan Cacah sampai 1.000 & Nilai Tempat",
            "Bab 2: Penjumlahan, Pengurangan, Perkalian & Pembagian Cacah",
            "Bab 3: Kalimat Matematika Penjumlahan & Pengurangan",
            "Bab 4: Pengukuran Panjang & Berat (Satuan Baku)"
        ) else listOf(
            "Bab 5: Unsur-Unsur Bangun Datar (Sisi, Sudut & Garis)",
            "Bab 6: Pengenalan Pecahan & Perbandingan Pecahan",
            "Bab 7: Penyajian Data dalam Tabel & Diagram Batang",
            "Bab 8: Keliling Bangun Datar Sederhana"
        )

        KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Bilangan Cacah sampai 10.000 & Operasi Hitungnya",
            "Bab 2: Pecahan Senilai, Desimal & Persen",
            "Bab 3: Pola Gambar dan Pola Bilangan",
            "Bab 4: Faktor, Kelipatan, KPK dan FPB"
        ) else listOf(
            "Bab 5: Pengukuran Luas & Volume (Satuan Baku & Tidak Baku)",
            "Bab 6: Ciri-Ciri Bangun Datar (Segitiga & Segi Empat)",
            "Bab 7: Piktogram & Diagram Batang",
            "Bab 8: Sudut & Pengukuran Sudut dengan Busur Derajat"
        )

        KelasJenjang.KELAS_5 -> if (sem1) listOf(
            "Bab 1: Bilangan Cacah sampai 100.000 & Uang",
            "Bab 2: KPK dan FPB dalam Pemecahan Masalah",
            "Bab 3: Operasi Hitung Pecahan & Pecahan Campuran",
            "Bab 4: Keliling & Luas Daerah Bangun Datar"
        ) else listOf(
            "Bab 5: Sudut pada Bangun Datar & Pengukurannya",
            "Bab 6: Membandingkan Ciri-Ciri Bangun Datar",
            "Bab 7: Pengolahan Data (Tabel, Piktogram & Diagram Batang)",
            "Bab 8: Bilangan Cacah sampai 1.000.000 & Volume Kubus/Balok"
        )

        else -> if (sem1) listOf(
            "Bab 1: Perkalian & Pembagian Pecahan dan Desimal",
            "Bab 2: Rasio, Perbandingan & Skala dalam Kehidupan",
            "Bab 3: Bilangan Bulat & Operasi Hitung Campuran",
            "Bab 4: Lingkaran (Unsur, Keliling & Luas)"
        ) else listOf(
            "Bab 5: Kubus, Balok & Visualisasi Spasial Bangun Ruang",
            "Bab 6: Peluang & Skala Kemungkinan Kejadian",
            "Bab 7: Statistika: Mean, Median, Modus & Diagram Lingkaran",
            "Bab 8: Penalaran Numerasi & Pemecahan Masalah Kontekstual"
        )
    }

    private fun bahasaIndonesiaSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1 -> if (sem1) listOf(
            "Bab 1: Bunyi Apa? (Mengenal Huruf, Suku Kata & Bunyi)",
            "Bab 2: Ayo Bermain! (Kalimat Tanya, Seru & Aturan Bermain)",
            "Bab 3: Awas Kuman! (Suku Kata 'k' & Kebersihan Diri)",
            "Bab 4: Aku Bisa! (Gerakan Tubuh & Suku Kata 'l')"
        ) else listOf(
            "Bab 5: Teman Baru (Tanda Titik & Kata Ajaib: Maaf, Tolong, Terima Kasih)",
            "Bab 6: Berbeda Itu Tak Apa (Keberagaman & Berhitung Benda)",
            "Bab 7: Aku Ingin (Keinginan vs Kebutuhan & Mengenal Uang)",
            "Bab 8: Di Sekitar Rumah (Arah, Letak Benda & Profesi)"
        )

        KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Mengenal Perasaan (Kosakata Emosi & Huruf Kapital)",
            "Bab 2: Menjaga Kesehatan (Kalimat SPO & Olahraga)",
            "Bab 3: Berhati-Hati di Mana Saja (Tanda Seru & Rambu Tempat Umum)",
            "Bab 4: Keluargaku Unik (Kalimat Aktif-Pasif & Tradisi Keluarga)"
        ) else listOf(
            "Bab 5: Berteman dalam Keragaman (Tanda Koma & Fabel)",
            "Bab 6: Bijak Memakai Uang (Teks Prosedur & Pantun Sederhana)",
            "Bab 7: Sayang Lingkungan (Kalimat Imbauan & Daur Ulang)",
            "Bab 8: Hobi yang Jadi Prestasi (Teks Prosedur & Cerita Pengalaman)"
        )

        KelasJenjang.KELAS_3 -> if (sem1) listOf(
            "Bab 1: Ayo Main! (Ide Pokok, Tanda Baca & Denah Permainan)",
            "Bab 2: Kawan Seiring (Kalimat Tunggal SPOK & Kerja Sama)",
            "Bab 3: Pengobar Semangat (Majas Hiperbola & Cerita Inspiratif)",
            "Bab 4: Senyum di Sekitarku (Kalimat Aktif-Pasif & Profesi)"
        ) else listOf(
            "Bab 5: Bola-Bola Cokelat (Poster Promosi & Wawancara Sederhana)",
            "Bab 6: Tersesat (Kalimat Larangan, Anjuran & Petunjuk Arah)",
            "Bab 7: Aku dan Si Merah (Teks Laporan Pengamatan Hewan)",
            "Bab 8: Sahabat dari Seberang (Surat Pribadi & Keamanan Internet)"
        )

        KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Sudah Besar (Kalimat Transitif, Intransitif & Kamus)",
            "Bab 2: Di Bawah Atap (Awalan 'me-', Homonim & Kalimat Majemuk)",
            "Bab 3: Lihat Sekitar (Teks Argumentasi, Denah & Awalan 'ber-')",
            "Bab 4: Meliuk dan Menerjang (Ide Pokok, Ide Pendukung & Wawancara)"
        ) else listOf(
            "Bab 5: Bertukar atau Membayar (Infografik, Nilai Uang & Teks Prosedur)",
            "Bab 6: Satu Titik (Teks Deskripsi Keindahan Alam & Kalimat Efektif)",
            "Bab 7: Asal-Usul (Rima, Syair Lagu & Konjungsi Antarkalimat)",
            "Bab 8: Sehatlah Ragaku (Teks Narasi, Fakta vs Opini & Paragraf Deduktif)"
        )

        KelasJenjang.KELAS_5 -> if (sem1) listOf(
            "Bab 1: Aku yang Unik (Kata Sifat, Sinonim, Antonim & Teks Deskripsi)",
            "Bab 2: Buku Jendela Dunia (Unsur Intrinsik Cerita, Majas & Teks Fiksi/Nonfiksi)",
            "Bab 3: Ekspresi Diri Melalui Hobi (Teks Prosedur, Awalan 'me-' & Surat Pribadi)",
            "Bab 4: Belajar Berwirausaha (Ide Pokok, Idiom & Teks Wawancara)"
        ) else listOf(
            "Bab 5: Menjadi Warga Dunia (Singkatan, Akronim, Fakta-Opini & Surel)",
            "Bab 6: Cinta Indonesia (Huruf Kapital, Kalimat Perintah & Teks Pengumuman)",
            "Bab 7: Sayangi Bumi (Hubungan Sebab-Akibat, Ringkasan & Teks Eksposisi)",
            "Bab 8: Bergerak Bersama (Imbuhan 'ter-', Pantun Nasihat & Teks Pidato)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Bangga Menjadi Anak Indonesia (Unsur Intrinsik, Surat Resmi & Formulir)",
            "Bab 2: Musisi Indonesia di Pentas Dunia (Artikel, Peta Pikiran & Wawancara)",
            "Bab 3: Taman Nasional dan Situs Warisan Dunia (Legenda, Laporan Pengamatan & Majas)",
            "Bab 4: Jeda untuk Iklim (Teks Eksplanasi, Poster & Infografik Lingkungan)"
        ) else listOf(
            "Bab 5: Anak-Anak yang Mengubah Dunia (Biografi, Peta Pikiran & Teks Pidato)",
            "Bab 6: Liburan Perpisahan Kelas (Teks Argumentasi, Debat & Kuitansi)",
            "Bab 7: Aku Bisa Berempati (Ungkapan, Peribahasa, Puisi & Resensi Buku)",
            "Bab 8: Aman di Dunia Maya (Teks Fiksi-Nonfiksi, Daftar Pustaka & Esai)"
        )
    }

    private fun ipasSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1 -> if (sem1) listOf(
            "Bab 1: Mengenal Bagian Tubuhku & Pancaindra",
            "Bab 2: Kebutuhan Makhluk Hidup di Sekitarku",
            "Bab 3: Mengenal Benda di Rumah & Sifatnya",
            "Bab 4: Keluargaku & Lingkungan Rumah Sehat"
        ) else listOf(
            "Bab 5: Hewan dan Tumbuhan di Sekitar Rumah",
            "Bab 6: Cuaca, Siang dan Malam Hari",
            "Bab 7: Kebersihan Lingkungan & Memilah Sampah",
            "Bab 8: Perubahan Benda & Energi Cahaya di Sekitar"
        )

        KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Pertumbuhan Hewan dan Tumbuhan",
            "Bab 2: Habitat & Tempat Hidup Makhluk Hidup",
            "Bab 3: Wujud Benda Padat, Cair dan Gas di Sekitar",
            "Bab 4: Lingkungan Sekolah & Cara Merawatnya"
        ) else listOf(
            "Bab 5: Sumber Energi Cahaya, Panas dan Bunyi",
            "Bab 6: Musim Hujan, Kemarau & Dampaknya",
            "Bab 7: Kegiatan Ekonomi Sederhana di Sekitar Rumah",
            "Bab 8: Peta Sederhana Lingkungan Rumah & Sekolah"
        )

        KelasJenjang.KELAS_3 -> if (sem1) listOf(
            "Bab 1: Mari Kenali Hewan di Sekitar Kita",
            "Bab 2: Ayo, Mengenal Siklus pada Makhluk Hidup (Metamorfosis)",
            "Bab 3: Hidup Bersama Alam (Ekosistem & Interaksi)",
            "Bab 4: Berkenalan dengan Energi dan Sumbernya"
        ) else listOf(
            "Bab 5: Aku dan Lingkungan Sekitarku (Denah & Kenampakan Alam)",
            "Bab 6: Aku Bagian dari Masyarakat (Tata Kelola Daerah)",
            "Bab 7: Cerita dari Kampung Halaman (Tradisi & Kearifan Lokal)",
            "Bab 8: Bentang Alam Indonesia & Adaptasi Masyarakat"
        )

        KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Mengubah Bentuk Energi (Fotosintesis & Transformasi Energi)",
            "Bab 2: Gaya di Sekitar Kita (Gaya Otot, Gesek, Magnet & Gravitasi)",
            "Bab 3: Di Sini Tempat Tinggalku (Peta & Bentang Alam Daerah)",
            "Bab 4: Iklim dan Perubahannya (Musim, Cuaca & Efek Rumah Kaca)"
        ) else listOf(
            "Bab 5: Ini Khas Daerahku (Sumber Daya Alam & Keanekaragaman Hayati)",
            "Bab 6: Peranku di Lingkungan Sekolah dan Masyarakat",
            "Bab 7: Keragaman Budaya dan Kearifan Lokal Indonesia",
            "Bab 8: Menjadi Pahlawan Lingkungan (Pelestarian & Daur Ulang)"
        )

        KelasJenjang.KELAS_5 -> if (sem1) listOf(
            "Bab 1: Melihat karena Cahaya, Mendengar karena Bunyi",
            "Bab 2: Harmoni dalam Ekosistem (Rantai Makanan & Jaring-Jaring)",
            "Bab 3: Magnet, Listrik, dan Teknologi untuk Kehidupan",
            "Bab 4: Berkenalan dengan Bumi Kita (Lapisan Bumi & Siklus Air)"
        ) else listOf(
            "Bab 5: Bagaimana Kita Hidup dan Bertumbuh (Pernapasan & Pencernaan)",
            "Bab 6: Indonesiaku Kaya Raya (Kondisi Geografis & Maritim)",
            "Bab 7: Daerahku Kebanggaanku (Warisan Budaya & Aktivitas Ekonomi)",
            "Bab 8: Bumiku Sayang, Bumiku Malang (Bencana Alam & Sampah)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Bagaimana Tubuh Kita Bergerak? (Rangka, Sendi, Otot & Saraf)",
            "Bab 2: Cerita tentang Indonesia Kita (Sejarah Kemerdekaan)",
            "Bab 3: Pelesir Keliling Dunia (Enam Benua & Kondisi Geografis)",
            "Bab 4: Indonesia dan Masyarakat Dunia (Globalisasi & Kerja Sama)"
        ) else listOf(
            "Bab 5: Menjelajahi Bumi dan Antariksa (Rotasi, Revolusi & Tata Surya)",
            "Bab 6: Gawat! Benarkah Energi di Bumi Akan Habis? (Energi Terbarukan)",
            "Bab 7: Bumi Kita Terancam Bahaya (Pemanasan Global & Krisis Iklim)",
            "Bab 8: Proyek Akhir IPAS: Aksi Nyata Menjaga Bumi"
        )
    }

    private fun pendidikanPancasilaSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1 -> if (sem1) listOf(
            "Bab 1: Aku Cinta Pancasila (Simbol & Bunyi Sila Pancasila)",
            "Bab 2: Aku Anak yang Patuh Aturan di Rumah & Sekolah"
        ) else listOf(
            "Bab 3: Aku Mengenal Diriku dan Teman-Temanku",
            "Bab 4: Aku Cinta Lingkungan Tempat Tinggalku & Gotong Royong"
        )

        KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Pancasila Dasar Negaraku (Makna Simbol & Penerapan Sila)",
            "Bab 2: Menaati Aturan di Sekitarku (Rumah & Sekolah)"
        ) else listOf(
            "Bab 3: Kita Beragam Tetapi Tetap Satu (Bhinneka Tunggal Ika)",
            "Bab 4: Negara Kesatuan Republik Indonesia & Kerja Sama"
        )

        KelasJenjang.KELAS_3 -> if (sem1) listOf(
            "Bab 1: Aku Anak Indonesia (Identitas Diri, Keluarga & Teman)",
            "Bab 2: Aku Patuh pada Aturan (Hak dan Kewajiban di Sekolah)"
        ) else listOf(
            "Bab 3: Berbeda Itu Indah (Keragaman Suku, Bahasa & Budaya)",
            "Bab 4: Ayo Mengenal Pancasila & Makna Sila dalam Keseharian"
        )

        KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Mengenal Lingkungan Sekitar (Perangkat Desa/Kelurahan)",
            "Bab 2: Aku Anak yang Disiplin (Aturan, Hak dan Kewajiban)"
        ) else listOf(
            "Bab 3: Kerja Sama di Lingkunganku (Gotong Royong & Musyawarah)",
            "Bab 4: Pancasila dalam Diriku (Sejarah Perumusan & Nilai Pancasila)"
        )

        KelasJenjang.KELAS_5 -> if (sem1) listOf(
            "Bab 1: Pancasila dalam Kehidupanku (Nilai Luhur & Teladan Tokoh)",
            "Bab 2: Norma dalam Kehidupanku (Norma Agama, Kesusilaan, Hukum)"
        ) else listOf(
            "Bab 3: Jati Diri dan Lingkunganku (Keragaman Budaya Nusantara)",
            "Bab 4: Negaraku Indonesia (Wilayah NKRI, Provinsi & Gotong Royong)"
        )

        else -> if (sem1) listOf(
            "Bab 1: Belajar Pancasila dengan Menyenangkan (Keterkaitan Antar-Sila)",
            "Bab 2: Mengamalkan Pancasila untuk Kebahagiaan Bersama",
            "Bab 3: Mengenal Norma, Hak, dan Kewajiban dalam Kehidupan Berbangsa"
        ) else listOf(
            "Bab 4: Belajar Bermusyawarah untuk Mufakat",
            "Bab 5: Menghormati Perbedaan Budaya dan Agama di Indonesia",
            "Bab 6: Provinsiku Bagian dari Wilayah NKRI & Menjaga Persatuan"
        )
    }

    private fun seniBudayaSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1, KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Seni Rupa: Garis, Bentuk, dan Warna di Sekitarku",
            "Bab 2: Seni Musik: Mengenal Bunyi, Irama & Lagu Anak",
            "Bab 3: Seni Tari: Gerak Anggota Tubuh & Meniru Alam",
            "Bab 4: Kolase & Menggunting Tempel Bahan Sederhana"
        ) else listOf(
            "Bab 5: Seni Rupa: Tekstur, Pola & Menggambar Imajinatif",
            "Bab 6: Seni Musik: Bermain Pola Irama dengan Alat Sederhana",
            "Bab 7: Seni Tari: Gerak Tari Bertema Lingkungan",
            "Bab 8: Seni Teater: Bermain Peran & Ekspresi Wajah"
        )

        KelasJenjang.KELAS_3, KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Seni Rupa: Sketsa Lingkungan & Eksplorasi Warna",
            "Bab 2: Seni Rupa: Karya Daur Ulang Plastik & Tekstur",
            "Bab 3: Seni Musik: Bunyi, Nada & Menyanyikan Lagu Daerah",
            "Bab 4: Seni Tari: Ruang, Tenaga, dan Waktu dalam Gerak Tari"
        ) else listOf(
            "Bab 5: Seni Rupa: Membuat Karya Dekoratif & Stempel/Cetak",
            "Bab 6: Seni Musik: Memainkan Alat Musik Ritmis & Melodis",
            "Bab 7: Seni Tari: Tari Kreasi Daerah & Pola Lantai",
            "Bab 8: Seni Teater: Pantomim & Pementasan Cerita Rakyat"
        )

        else -> if (sem1) listOf(
            "Bab 1: Seni Rupa: Prinsip Ritme, Keseimbangan & Menggambar Objek",
            "Bab 2: Seni Rupa: Seni Makrame, Simpul & Anyaman Nusantara",
            "Bab 3: Seni Musik: Jenis Suara Manusia, Tangga Nada & Lagu Wajib",
            "Bab 4: Seni Tari: Unsur Pendukung Tari Tradisi (Tata Busana & Properti)"
        ) else listOf(
            "Bab 5: Seni Rupa: Ragam Hias Nusantara & Karya Kriya Daur Ulang",
            "Bab 6: Seni Musik: Ansambel Musik Sederhana & Apresiasi Musik Daerah",
            "Bab 7: Seni Tari: Merancang Karya Tari Kreasi Berkelompok",
            "Bab 8: Seni Teater: Naskah Drama Pendek & Pementasan Kelas"
        )
    }

    private fun pjokSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1, KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Aktivitas Pola Gerak Dasar Lokomotor (Berjalan, Berlari, Melompat)",
            "Bab 2: Aktivitas Pola Gerak Dasar Nonlokomotor (Memutar, Mengayun)",
            "Bab 3: Aktivitas Pola Gerak Dasar Manipulatif (Melempar & Menangkap Bola)",
            "Bab 4: Aktivitas Senam Lantai Sederhana & Keseimbangan"
        ) else listOf(
            "Bab 5: Aktivitas Gerak Berirama (Senam Irama Anak)",
            "Bab 6: Pengenalan Aktivitas Air & Keselamatan di Kolam",
            "Bab 7: Kebugaran Jasmani: Sikap Tubuh & Kelenturan",
            "Bab 8: Kebersihan Tubuh, Bagian Pribadi & Makanan Sehat"
        )

        KelasJenjang.KELAS_3, KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Variasi Pola Gerak Dasar Lokomotor & Nonlokomotor",
            "Bab 2: Permainan Invasi Sederhana (Sepak Bola / Bola Tangan Mini)",
            "Bab 3: Permainan Net & Lapangan (Bola Voli Mini / Kasti)",
            "Bab 4: Aktivitas Bela Diri Pencak Silat (Kuda-Kuda & Pukulan Dasar)"
        ) else listOf(
            "Bab 5: Aktivitas Senam Lantai (Guling Depan & Sikap Lilin)",
            "Bab 6: Aktivitas Gerak Berirama (Langkah & Ayunan Lengan)",
            "Bab 7: Aktivitas Kebugaran Jasmani (Daya Tahan & Kekuatan)",
            "Bab 8: Kesehatan: Pemeliharaan Kebersihan & Pencegahan Cedera"
        )

        else -> if (sem1) listOf(
            "Bab 1: Permainan Invasi (Modifikasi Sepak Bola & Bola Basket)",
            "Bab 2: Permainan Net (Modifikasi Bola Voli & Bulu Tangkis)",
            "Bab 3: Permainan Lapangan (Kasti / Rounders)",
            "Bab 4: Atletik: Lari Jarak Pendek, Lompat Jauh & Tolak Peluru Mini"
        ) else listOf(
            "Bab 5: Pencak Silat: Variasi Kuda-Kuda, Tangkisan & Elakan",
            "Bab 6: Senam Lantai & Gerak Berirama Berkelompok",
            "Bab 7: Pengukuran Kebugaran Jasmani & Aktivitas Air (Renang Gaya Dada)",
            "Bab 8: Kesehatan: Bahaya Rokok, Napza & Pemeliharaan Kebersihan Reproduksi"
        )
    }

    private fun bahasaInggrisSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1 -> if (sem1) listOf(
            "Unit 1: How Are You? (Greetings & Farewell)",
            "Unit 2: Hi, I Am Kimi (Self Introduction)",
            "Unit 3: My Name Is Joshua & Numbers 1–10",
            "Unit 4: My Number Is Ten & Colors Around Us"
        ) else listOf(
            "Unit 5: I Have Four Books (Classroom Objects)",
            "Unit 6: My Garden Is Colorful (Shapes & Colors)",
            "Unit 7: It Is a Big Circle & Animals Around Us",
            "Unit 8: I Have Two Pencils (Family & Fruits)"
        )

        KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Unit 1: Do You Like Apple? (Fruits & Preferences)",
            "Unit 2: My Father Likes Watermelon (Family Likes)",
            "Unit 3: Where Is My Pen? (Prepositions: In, On, Under)",
            "Unit 4: How Many Books Are There? (Numbers 11–20)"
        ) else listOf(
            "Unit 5: Where Is My Pencil? (Rooms in a House)",
            "Unit 6: It Is My Family (Family Members)",
            "Unit 7: She Is My Sister (He/She & Adjectives)",
            "Unit 8: The Elephant Is Big (Animals & Descriptions)"
        )

        KelasJenjang.KELAS_3 -> if (sem1) listOf(
            "Unit 1: I Like Mi Aceh (Food and Drinks)",
            "Unit 2: I Don't Like Rice (Expressing Likes & Dislikes)",
            "Unit 3: I Have Fried Chicken for Breakfast (Meals)",
            "Unit 4: Do You Like Swimming? (Hobbies)"
        ) else listOf(
            "Unit 5: I Like Riding a Bike on Sunday (Days of the Week)",
            "Unit 6: Is It the Canteen? (Rooms at School)",
            "Unit 7: My Class Is Behind the Office (Prepositions of Place)",
            "Unit 8: I Drink Orange Juice in the Canteen (Daily Activities)"
        )

        KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Unit 1: What Are You Doing? (Present Continuous Tense)",
            "Unit 2: There Are 67 English Books (Numbers 50–100)",
            "Unit 3: My Living Room Is Beside Kitchen (House & Prepositions)",
            "Unit 4: Cici Cooks in the Kitchen (Daily Activities at Home)"
        ) else listOf(
            "Unit 5: Be On Time! (Telling the Time)",
            "Unit 6: I Go to School After Having Breakfast (Daily Routines)",
            "Unit 7: He Always Gets Up at 5 O'clock (Adverbs of Frequency)",
            "Unit 8: How Do You Go to School? (Transportation)"
        )

        KelasJenjang.KELAS_5 -> if (sem1) listOf(
            "Unit 1: What Delicious Bakso! (Taste of Food & Drinks)",
            "Unit 2: I Want an Ice Cream Cone (Quantifiers & Food)",
            "Unit 3: How Much Is It? (Prices & Shopping)",
            "Unit 4: I've Got a Stomachache (Health Problems)"
        ) else listOf(
            "Unit 5: What a Nice Skirt! (Clothes & Describing Outfits)",
            "Unit 6: Parts of Our Body That Work Together",
            "Unit 7: How Tall Are You? (Comparative Adjectives)",
            "Unit 8: The Giraffe Is Taller Than the Deer (Superlative & Dates)"
        )

        else -> if (sem1) listOf(
            "Unit 1: I Studied Last Night, But My Sister Didn't (Past Tense)",
            "Unit 2: We Went to a Museum Last Week (Past Activities)",
            "Unit 3: I Was in Bali Last Week (Was/Were)",
            "Unit 4: How Did Cici Feel Yesterday? (Past Feelings)"
        ) else listOf(
            "Unit 5: What Did You Do Yesterday? (Wh-Questions Past Tense)",
            "Unit 6: My Friend's Experience (Short Recount Story)",
            "Unit 7: I Will Go to Bromo (Future Tense: Will)",
            "Unit 8: I Want to Be a Pilot (Future Dreams & Professions)"
        )
    }

    private fun pendidikanAgamaSd(kelas: KelasJenjang, sem1: Boolean): List<String> = when (kelas) {
        KelasJenjang.KELAS_1 -> if (sem1) listOf(
            "Bab 1: Aku Cinta Al-Qur'an (Huruf Hijaiah & Q.S. Al-Fatihah)",
            "Bab 2: Mengenal Rukun Iman",
            "Bab 3: Aku Suka Membaca Basmalah dan Hamdalah",
            "Bab 4: Mengenal Rukun Islam & Syahadatain"
        ) else listOf(
            "Bab 5: Nabi dan Rasul Panutanku (Kisah Nabi Adam a.s.)",
            "Bab 6: Al-Qur'an Pedoman Hidupku (Harakat & Q.S. Al-Ikhlas)",
            "Bab 7: Kasih Sayang terhadap Sesama (Asmaulhusna Ar-Rahman & Ar-Rahim)",
            "Bab 8: Aku Suka Berterima Kasih, Disiplin & Hidup Bersih"
        )

        KelasJenjang.KELAS_2 -> if (sem1) listOf(
            "Bab 1: Ayo Belajar Al-Qur'an (Q.S. An-Nas & Huruf Hijaiah Bersambung)",
            "Bab 2: Mari Mengenal Allah Swt. (Asmaulhusna Al-Hafiz, Al-Wali, Al-Alim)",
            "Bab 3: Ayo Berperilaku Terpuji (Sayang Sesama, Empati & Jujur)",
            "Bab 4: Alhamdulillah, Aku Bisa Salat (Azan, Ikamah & Salat Fardu)"
        ) else listOf(
            "Bab 5: Asyiknya Belajar Kisah Nabi Nuh a.s.",
            "Bab 6: Senang Bisa Membaca Al-Qur'an (Q.S. Al-Falaq & Al-Kausar)",
            "Bab 7: Mari Mengenal Malaikat-Malaikat Allah",
            "Bab 8: Aku Senang Bisa Berakhlak Terpuji & Zikir Setelah Salat"
        )

        KelasJenjang.KELAS_3 -> if (sem1) listOf(
            "Bab 1: Asyiknya Belajar Surah Al-'Alaq Ayat 1–5",
            "Bab 2: Ayo Mengenal Tuhan Kita (Sifat Wajib & Asmaulhusna)",
            "Bab 3: Perilaku Terpuji Adalah Kepribadianku (Berbakti kepada Orang Tua & Guru)",
            "Bab 4: Aku Bangga Mampu Berpuasa (Ketentuan & Hikmah Puasa)"
        ) else listOf(
            "Bab 5: Aku Suka Belajar Sejarah Islam (Kisah Masa Kanak-Kanak Nabi Muhammad saw.)",
            "Bab 6: Senangnya Belajar Hadis Salat Berjamaah",
            "Bab 7: Ayo Beriman kepada Kitab-Kitab Allah Swt.",
            "Bab 8: Aku Senang Berkalimat Tayibah & Salat Rawatib"
        )

        KelasJenjang.KELAS_4 -> if (sem1) listOf(
            "Bab 1: Mari Kita Mengaji dan Mengkaji Q.S. Al-Hujurat Ayat 13",
            "Bab 2: Teladan Mulia Asmaulhusna (Al-Malik, Al-Aziz, Al-Quddus, As-Salam)",
            "Bab 3: Indahnya Saling Menghargai dalam Keragaman",
            "Bab 4: Menyambut Usia Balig (Tanda-Tanda & Kewajiban)"
        ) else listOf(
            "Bab 5: Kisah Hijrah Nabi Muhammad saw. ke Madinah",
            "Bab 6: Mari Mengaji dan Mengkaji Q.S. At-Tin & Hadis Silaturahmi",
            "Bab 7: Beriman kepada Rasul-Rasul Allah",
            "Bab 8: Aku Anak Saleh (Salam, Senang Menolong) & Salat Jumat, Duha, Tahajud"
        )

        KelasJenjang.KELAS_5 -> if (sem1) listOf(
            "Bab 1: Menyayangi Anak Yatim (Q.S. Al-Ma'un)",
            "Bab 2: Lebih Dekat dengan Nama-Nama Allah (Asmaulhusna)",
            "Bab 3: Aku Anak Saleh (Indahnya Saling Menghargai & Khalifah di Bumi)",
            "Bab 4: Hidup Lapang dengan Berbagi (Zakat, Infak, Sedekah & Hadiah)"
        ) else listOf(
            "Bab 5: Meneladani Perjuangan Rasulullah (Fathu Makkah & Haji Wada)",
            "Bab 6: Hidup Damai dalam Kebersamaan (Q.S. Ali Imran: 64 & Al-Baqarah: 256)",
            "Bab 7: Ketika Kehidupan Telah Berhenti (Iman kepada Hari Akhir)",
            "Bab 8: Senangnya Berteman, Ibadah Haji, Kurban & Khulafaurasyidin"
        )

        else -> if (sem1) listOf(
            "Bab 1: Belajar Al-Qur'an dan Hadis (Q.S. Ad-Duha)",
            "Bab 2: Allah Swt. Maha Segalanya (Asmaulhusna Al-Gaffar, Al-Afuw, Al-Wahid)",
            "Bab 3: Hidup Damai dengan Saling Memaafkan",
            "Bab 4: Hukum Halal dan Haram dalam Kehidupan"
        ) else listOf(
            "Bab 5: Jasa Khulafaurasyidin untuk Dunia (Abu Bakar & Umar bin Khattab)",
            "Bab 6: Mengaji Al-Qur'an Surah Al-A'la",
            "Bab 7: Indahnya Ketetapan Allah (Iman kepada Qada dan Qadar)",
            "Bab 8: Peduli Lingkungan, Mengamalkan Puasa Sunah & Jasa Utsman-Ali"
        )
    }

    private fun fallbackSd(kelas: KelasJenjang, sem1: Boolean): List<String> = if (sem1) {
        listOf(
            "Bab 1: Pengenalan Konsep Inti ${kelas.label} (Semester 1)",
            "Bab 2: Eksplorasi & Praktik Kontekstual ${kelas.fase}",
            "Bab 3: Pemecahan Masalah Sehari-hari & Diskusi Kelompok"
        )
    } else {
        listOf(
            "Bab 4: Pendalaman Materi & Proyek Karya ${kelas.label} (Semester 2)",
            "Bab 5: Penerapan Nilai & Refleksi Pembelajaran ${kelas.fase}",
            "Bab 6: Evaluasi & Presentasi Hasil Belajar"
        )
    }
}
