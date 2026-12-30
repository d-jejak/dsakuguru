package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.TeacherWorkspaceDestination
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MenuJadwalEnd
import com.example.ui.theme.MenuJadwalStart
import com.example.ui.theme.MenuJurnalEnd
import com.example.ui.theme.MenuJurnalStart
import com.example.ui.theme.MenuKelasEnd
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.MenuNilaiEnd
import com.example.ui.theme.MenuNilaiStart
import com.example.ui.theme.MenuPresensiEnd
import com.example.ui.theme.MenuPresensiStart
import com.example.ui.theme.MenuSiswaEnd
import com.example.ui.theme.MenuSiswaStart
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary

private enum class GuideCategory(val label: String) {
    SEMUA("Semua"),
    MULAI("Mulai & Akun"),
    KINERJA("Kinerja Guru"),
    AI("Asisten AI"),
    CLOUD_INSTAL("Cloud & HP")
}

private enum class GuideShortcutTarget {
    NONE,
    ADMIN_USERS,
    PROFILE,
    KELAS,
    SISWA,
    JADWAL,
    PRESENSI,
    JURNAL,
    PENILAIAN,
    AI_ASSISTANT
}

private data class GuideTopic(
    val id: String,
    val stepBadge: String,
    val title: String,
    val summary: String,
    val category: GuideCategory,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color,
    val steps: List<String>,
    val tip: String,
    val shortcutLabel: String? = null,
    val shortcutTarget: GuideShortcutTarget = GuideShortcutTarget.NONE
)

private val GUIDE_TOPICS = listOf(
    GuideTopic(
        id = "registrasi_admin",
        stepBadge = "BAB 1",
        title = "Registrasi Guru & Persetujuan Admin",
        summary = "Cara mendaftar akun guru baru, masuk dengan Google Admin, dan mengelola akses pengguna.",
        category = GuideCategory.MULAI,
        icon = Icons.Rounded.AdminPanelSettings,
        gradientStart = MenuKelasStart,
        gradientEnd = MenuKelasEnd,
        steps = listOf(
            "Saat pertama kali memakai aplikasi, ketuk tombol Aktivasi Akun Admin (Pertama Kali) di halaman masuk untuk membuat akun Admin dengan Email dan Kata Sandi pilihan Anda (min. 8 karakter). Setelah aktif, menu aktivasi ini otomatis terkunci.",
            "Guru baru membuka tab Daftar Guru di halaman masuk, lalu mengisi Nama Lengkap, Email, Nama Sekolah, dan Kata Sandi (minimal 6 karakter). Status awal akun guru adalah Menunggu Persetujuan.",
            "Admin masuk menggunakan Email dan Kata Sandi Admin di formulir masuk (tanpa perlu akun Google), lalu membuka kartu Dashboard Admin Pengguna di Beranda atau menu Profil.",
            "Di Dashboard Admin, ketuk Setujui agar guru bisa langsung masuk, atau gunakan opsi Nonaktifkan, Ubah Peran, maupun Reset Akun jika dibutuhkan.",
            "Admin dapat mengubah kata sandinya kapan saja melalui menu Profil > Ubah Sandi, sedangkan guru yang lupa kata sandi dapat memakai menu Lupa Sandi di halaman masuk."
        ),
        tip = "Akun guru yang sudah disetujui dapat langsung login kapan saja menggunakan email dan kata sandi yang didaftarkan.",
        shortcutLabel = "Buka Dashboard Admin",
        shortcutTarget = GuideShortcutTarget.ADMIN_USERS
    ),
    GuideTopic(
        id = "profil_cloud",
        stepBadge = "BAB 2",
        title = "Identitas Guru, Tema & Sinkronisasi Cloud",
        summary = "Lengkapi identitas kop dokumen dan aktifkan sinkronisasi otomatis ke Database.",
        category = GuideCategory.CLOUD_INSTAL,
        icon = Icons.Rounded.CloudSync,
        gradientStart = VioletPrimary,
        gradientEnd = VioletBright,
        steps = listOf(
            "Buka tab Profil di bilah bawah untuk mengisi Identitas Guru & Sekolah (Nama Guru, NIP, Nama Sekolah, Kepala Sekolah, Kota, Tahun Ajaran, dan Jenjang SD/SMP/SMA).",
            "Ketuk Simpan Profil Guru. Data ini otomatis mengisi kop surat dan kolom tanda tangan pada setiap perangkat ajar yang dibuat Asisten AI.",
            "Atur kenyamanan mata melalui pilihan Mode Siang, Malam, atau Sistem (juga tersedia tombol cepat bulan/matahari di pojok kanan atas Beranda).",
            "Aktifkan sakelar Sinkronisasi Otomatis (1-Klik) agar arsip perangkat ajar otomatis diunggah dan disinkronkan ke Database setiap kali membuka aplikasi, membuat dokumen baru, atau jaringan internet pulih.",
            "Gunakan tombol Sinkron Sekarang (atau ikon sinkron di Beranda) kapan pun ingin melakukan sinkronisasi manual."
        ),
        tip = "Lengkapi profil guru minimal sekali di awal agar tidak perlu mengetik ulang nama sekolah dan NIP saat membuat RPP/Modul Ajar.",
        shortcutLabel = "Buka Profil & Cloud",
        shortcutTarget = GuideShortcutTarget.PROFILE
    ),
    GuideTopic(
        id = "kelola_kelas",
        stepBadge = "BAB 3",
        title = "Kelola Kelas (Rombel & Mapel)",
        summary = "Langkah pertama menata rombongan belajar sebelum mengisi data siswa, presensi, dan nilai.",
        category = GuideCategory.KINERJA,
        icon = Icons.Rounded.Class,
        gradientStart = MenuKelasStart,
        gradientEnd = MenuKelasEnd,
        steps = listOf(
            "Di Beranda, ketuk tombol Kelola Kelas lalu ketuk tombol + di pojok kanan atas untuk menambah kelas baru.",
            "Isi nama kelas (misal: 4A, 7B, 10 IPA 1, 10 TKJ 1), pilih Jenjang SD/MI, SMP/MTs, SMA/MA, atau SMK/MAK, tingkat kelas, fokus mata pelajaran, wali kelas, dan tahun ajaran.",
            "Setiap kartu kelas dilengkapi 3 tombol pintasan warna-warni: Data Siswa, Presensi, dan Penilaian agar Anda bisa langsung melompat ke kelas tersebut tanpa memilih ulang.",
            "Gunakan ikon pensil untuk mengubah informasi kelas atau ikon tempat sampah untuk menghapus kelas yang sudah tidak aktif."
        ),
        tip = "Buat seluruh kelas yang Anda ampu terlebih dahulu agar menu Siswa, Jadwal, Presensi, Jurnal, dan Penilaian langsung terhubung rapi.",
        shortcutLabel = "Buka Kelola Kelas",
        shortcutTarget = GuideShortcutTarget.KELAS
    ),
    GuideTopic(
        id = "data_siswa",
        stepBadge = "BAB 4",
        title = "Data Siswa & Kontak Orang Tua",
        summary = "Kelola daftar peserta didik per kelas lengkap dengan NISN dan nomor HP orang tua.",
        category = GuideCategory.KINERJA,
        icon = Icons.Rounded.Groups,
        gradientStart = MenuSiswaStart,
        gradientEnd = MenuSiswaEnd,
        steps = listOf(
            "Buka menu Data Siswa dari Beranda atau langsung dari pintasan Data Siswa pada kartu kelas.",
            "Pilih kelas di bagian atas (chip kelas), lalu ketuk tombol + untuk menambahkan peserta didik baru.",
            "Isi Nama Lengkap, NISN, pilih Jenis Kelamin (Laki-laki / Perempuan), dan Nomor HP Orang Tua/Wali untuk kemudahan komunikasi.",
            "Gunakan kotak pencarian untuk menemukan siswa dengan cepat berdasarkan nama atau NISN."
        ),
        tip = "Nama siswa yang ditambahkan di sini otomatis muncul pada daftar Presensi Harian dan daftar Penilaian Formatif maupun Sumatif.",
        shortcutLabel = "Buka Data Siswa",
        shortcutTarget = GuideShortcutTarget.SISWA
    ),
    GuideTopic(
        id = "jadwal_mengajar",
        stepBadge = "BAB 5",
        title = "Jadwal Mengajar Senin – Sabtu",
        summary = "Susun agenda mengajar mingguan yang otomatis tampil di ringkasan Beranda hari ini.",
        category = GuideCategory.KINERJA,
        icon = Icons.Rounded.CalendarMonth,
        gradientStart = MenuJadwalStart,
        gradientEnd = MenuJadwalEnd,
        steps = listOf(
            "Buka menu Jadwal Mengajar lalu pilih tab hari (Senin sampai Sabtu).",
            "Ketuk tombol + untuk menambahkan sesi mengajar: pilih hari, kelas, jam mulai & selesai (misal 07:30 – 09:00), mata pelajaran, dan ruang/keterangan.",
            "Jadwal akan otomatis diurutkan berdasarkan jam paling pagi hingga paling siang.",
            "Setiap hari, kartu Jadwal Hari Ini di halaman Beranda akan otomatis menampilkan sesi mengajar Anda pada hari tersebut."
        ),
        tip = "Periksa kartu Jadwal di Beranda setiap pagi untuk melihat jam mengajar dan kelas yang harus disiapkan.",
        shortcutLabel = "Buka Jadwal Mengajar",
        shortcutTarget = GuideShortcutTarget.JADWAL
    ),
    GuideTopic(
        id = "presensi_harian",
        stepBadge = "BAB 6",
        title = "Presensi Harian & Rekap Otomatis",
        summary = "Catat kehadiran siswa harian dalam hitungan detik lengkap dengan rekap persentase.",
        category = GuideCategory.KINERJA,
        icon = Icons.Rounded.FactCheck,
        gradientStart = MenuPresensiStart,
        gradientEnd = MenuPresensiEnd,
        steps = listOf(
            "Buka menu Presensi Harian, pilih kelas, lalu pastikan tanggal sudah sesuai (gunakan panah kiri/kanan untuk berpindah tanggal).",
            "Untuk input super cepat, ketuk tombol Tandai Semua Hadir — seluruh siswa otomatis berstatus Hadir.",
            "Setelah itu, cukup ubah siswa yang berhalangan dengan mengetuk tombol Sakit, Izin, atau Alpa pada kartu siswa tersebut.",
            "Pindah ke tab Rekap Presensi untuk melihat ringkasan otomatis jumlah H, S, I, A serta persentase kehadiran tiap siswa secara real-time."
        ),
        tip = "Cincin persentase Presensi Hari Ini di Beranda otomatis terbarui setiap kali Anda mengisi presensi.",
        shortcutLabel = "Buka Presensi Harian",
        shortcutTarget = GuideShortcutTarget.PRESENSI
    ),
    GuideTopic(
        id = "jurnal_mengajar",
        stepBadge = "BAB 7",
        title = "Jurnal Mengajar Harian",
        summary = "Dokumentasikan materi, kegiatan belajar, catatan refleksi, dan keterlaksanaan kelas.",
        category = GuideCategory.KINERJA,
        icon = Icons.Rounded.MenuBook,
        gradientStart = MenuJurnalStart,
        gradientEnd = MenuJurnalEnd,
        steps = listOf(
            "Buka menu Jurnal Mengajar, pilih kelas, lalu ketuk tombol + untuk menulis jurnal pertemuan baru.",
            "Isi Tanggal, Mata Pelajaran, Topik/Materi Pokok, Ringkasan Kegiatan Pembelajaran, dan Catatan Refleksi atau Tindak Lanjut.",
            "Jumlah siswa hadir dapat diisikan otomatis berdasarkan data Presensi Harian pada kelas dan tanggal yang sama.",
            "Semua riwayat jurnal tersusun rapi dari yang terbaru sebagai bukti fisik kinerja mengajar Anda."
        ),
        tip = "Biasakan mengisi presensi terlebih dahulu sebelum menulis jurnal agar ringkasan kehadiran langsung sinkron.",
        shortcutLabel = "Buka Jurnal Mengajar",
        shortcutTarget = GuideShortcutTarget.JURNAL
    ),
    GuideTopic(
        id = "penilaian_km",
        stepBadge = "BAB 8",
        title = "Penilaian Kurikulum Merdeka (Formatif & Sumatif)",
        summary = "Dua jenis penilaian dipisah sesuai panduan Kurikulum Merdeka: Formatif untuk umpan balik, Sumatif untuk nilai rapor.",
        category = GuideCategory.KINERJA,
        icon = Icons.Rounded.Grading,
        gradientStart = MenuNilaiStart,
        gradientEnd = MenuNilaiEnd,
        steps = listOf(
            "Buka menu Penilaian KM dan pilih kelas terlebih dahulu. Anda akan melihat 2 tab utama yang sengaja dipisahkan: Formatif dan Sumatif.",
            "Pada tab Formatif (TIDAK masuk nilai rapor): ketuk Tambah Formatif lalu pilih instrumen fleksibel yang dibutuhkan — Skala KKTP 4 Tingkat (BB, MB, BSH, SB), Checklist Tujuan Pembelajaran (Tercapai / Belum), atau Catatan Anekdot & Umpan Balik.",
            "Ketuk kartu penilaian formatif untuk memberi penilaian per siswa beserta catatan umpan balik perbaikan belajar.",
            "Pada tab Sumatif (KHUSUS pengolahan Nilai Rapor): ketuk Tambah Sumatif, pilih kategori (Lingkup Materi, STS, atau SAS), tentukan Bobot (%), lalu masukkan nilai angka 0–100 tiap siswa.",
            "Ketuk Rekap Nilai Rapor pada tab Sumatif untuk melihat perhitungan rata-rata berbobot otomatis setiap siswa."
        ),
        tip = "Sesuai Kurikulum Merdeka, nilai Formatif berfungsi memantau perkembangan belajar, sedangkan Nilai Rapor dihitung murni dari asesmen Sumatif.",
        shortcutLabel = "Buka Penilaian KM",
        shortcutTarget = GuideShortcutTarget.PENILAIAN
    ),
    GuideTopic(
        id = "asisten_ai",
        stepBadge = "BAB 9",
        title = "Asisten AI Perangkat Ajar & Ekspor Word / PDF",
        summary = "Buat RPP, Modul Ajar, Silabus, LKPD, Soal, hingga Paket Lengkap dalam 1 klik dan ekspor siap cetak.",
        category = GuideCategory.AI,
        icon = Icons.Rounded.AutoAwesome,
        gradientStart = VioletPrimary,
        gradientEnd = VioletDeep,
        steps = listOf(
            "Buka tab Asisten AI di bilah bawah (atau ketuk kartu ungu Generator Perangkat Ajar di Beranda).",
            "Pilih jenjang SD/MI, SMP/MTs, SMA/MA, atau SMK/MAK, lalu pilih kategori perangkat ajar yang ingin dibuat (Paket Lengkap, Modul Ajar, RPP, Silabus/ATP, LKPD, Bank Soal + Kisi-Kisi, Rubrik, Prota/Promes, KKTP, dll.).",
            "Lengkapi Kelas, Mata Pelajaran, Topik/Materi, Semester, Alokasi Waktu, Model Pembelajaran, dan Catatan Khusus jika ada.",
            "Ketuk Buat Perangkat Ajar dan tunggu beberapa detik hingga AI menyusun dokumen terstruktur sesuai Kurikulum Merdeka. Hasil otomatis tersimpan di tab Arsip.",
            "Buka dokumen di tab Arsip untuk membaca, menyalin teks, atau mengekspor menjadi file Microsoft Word (.docx) dan PDF A4 siap cetak yang bisa langsung dibagikan lewat WhatsApp atau Google Drive."
        ),
        tip = "Semakin spesifik Topik dan Catatan Khusus yang Anda tulis (misal: berbasis proyek lokal atau diferensiasi siswa), semakin tajam hasil perangkat ajarnya.",
        shortcutLabel = "Buka Asisten AI Guru",
        shortcutTarget = GuideShortcutTarget.AI_ASSISTANT
    ),
    GuideTopic(
        id = "pasang_di_hp",
        stepBadge = "BAB 10",
        title = "Cara Pasang di HP Android Gratis (USB & APK)",
        summary = "Panduan memasang aplikasi ke HP Android tanpa perlu membayar biaya Play Console $25.",
        category = GuideCategory.CLOUD_INSTAL,
        icon = Icons.Rounded.PhoneAndroid,
        gradientStart = MenuPresensiStart,
        gradientEnd = MenuSiswaEnd,
        steps = listOf(
            "Biaya $25 hanyalah biaya pendaftaran akun Google Play Console bila ingin merilis aplikasi secara publik di Play Store. Untuk pemakaian pribadi atau internal sekolah, Anda TIDAK perlu membayarnya.",
            "Cara 1 — Build & Rilis APK Otomatis di GitHub (Paling Praktis): push proyek ke repositori GitHub (Public). Workflow GitHub Actions yang sudah tertanam otomatis membuat file APK baru dan menerbitkannya di menu Releases setiap kali ada perubahan.",
            "Cara 2 — Pembaruan 1-Klik di HP Guru: APK hasil build GitHub sudah otomatis terhubung ke repositori Anda. Setiap ada versi baru, banner 'Pembaruan Tersedia' muncul di Beranda atau bisa dicek lewat menu Profil > Pembaruan Aplikasi > Cek Pembaruan. Guru tinggal ketuk Unduh APK Terbaru lalu pilih Perbarui (tanpa uninstall, data aman).",
            "Cara 3 — Instal via USB dari komputer: aktifkan Opsi Pengembang (Pengaturan > Tentang Ponsel > ketuk Nomor Bentukan 7x) dan USB Debugging, hubungkan HP ke komputer dengan kabel data USB, lalu klik Instal via USB."
        ),
        tip = "Agar tombol Cek Pembaruan 1-Klik bisa diakses langsung oleh seluruh HP guru tanpa login GitHub, pastikan repositori GitHub Anda disetel sebagai Public."
    )
)

@Composable
fun PanduanScreen(
    onBack: () -> Unit,
    isAdmin: Boolean = false,
    onOpenWorkspace: ((TeacherWorkspaceDestination) -> Unit)? = null,
    onOpenAiAssistant: (() -> Unit)? = null,
    onOpenProfile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf(GuideCategory.SEMUA) }
    var expandedIds by remember { mutableStateOf(setOf(GUIDE_TOPICS.first().id)) }

    val filteredTopics = remember(selectedCategory) {
        if (selectedCategory == GuideCategory.SEMUA) {
            GUIDE_TOPICS
        } else {
            GUIDE_TOPICS.filter { it.category == selectedCategory }
        }
    }
    val allExpanded = filteredTopics.isNotEmpty() && filteredTopics.all { it.id in expandedIds }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        modifier = Modifier.testTag("panduan_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panduan Penggunaan",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Buku saku lengkap fitur D'SAKU GURU",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SoftIconCircleButton(
                        icon = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                        contentDescription = if (allExpanded) "Tutup Semua Bab" else "Buka Semua Bab",
                        onClick = {
                            expandedIds = if (allExpanded) {
                                emptySet()
                            } else {
                                filteredTopics.map { it.id }.toSet()
                            }
                        },
                        tint = VioletPrimary,
                        modifier = Modifier.testTag("panduan_toggle_all_button")
                    )
                }
            }

            // Quick-Start Hero Banner
            item {
                val heroShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = heroShape,
                            ambientColor = MenuKelasStart.copy(alpha = 0.35f),
                            spotColor = MenuKelasStart.copy(alpha = 0.4f)
                        )
                        .clip(heroShape)
                        .background(
                            Brush.linearGradient(listOf(MenuKelasStart, VioletPrimary, MenuSiswaStart))
                        )
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Alur Cepat Mulai Menggunakan",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "4 langkah praktis untuk langsung produktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val quickFlow = listOf(
                        "1" to "Lengkapi Profil & Aktivasi Akun",
                        "2" to "Buat Kelas & Input Data Siswa",
                        "3" to "Isi Jadwal, Presensi, Jurnal & Nilai",
                        "4" to "Generate Perangkat AI & Ekspor Word/PDF"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickFlow.forEach { (num, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = num,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF1F1638)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuideCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("panduan_filter_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Expandable Guide Topic Cards
            items(filteredTopics, key = { it.id }) { topic ->
                val isExpanded = topic.id in expandedIds
                val shortcutAction: (() -> Unit)? = when (topic.shortcutTarget) {
                    GuideShortcutTarget.NONE -> null
                    GuideShortcutTarget.ADMIN_USERS -> if (isAdmin && onOpenWorkspace != null) {
                        { onOpenWorkspace(TeacherWorkspaceDestination.ADMIN_USERS) }
                    } else null
                    GuideShortcutTarget.PROFILE -> onOpenProfile
                    GuideShortcutTarget.KELAS -> onOpenWorkspace?.let { fn -> { fn(TeacherWorkspaceDestination.KELAS) } }
                    GuideShortcutTarget.SISWA -> onOpenWorkspace?.let { fn -> { fn(TeacherWorkspaceDestination.SISWA) } }
                    GuideShortcutTarget.JADWAL -> onOpenWorkspace?.let { fn -> { fn(TeacherWorkspaceDestination.JADWAL) } }
                    GuideShortcutTarget.PRESENSI -> onOpenWorkspace?.let { fn -> { fn(TeacherWorkspaceDestination.PRESENSI) } }
                    GuideShortcutTarget.JURNAL -> onOpenWorkspace?.let { fn -> { fn(TeacherWorkspaceDestination.JURNAL) } }
                    GuideShortcutTarget.PENILAIAN -> onOpenWorkspace?.let { fn -> { fn(TeacherWorkspaceDestination.PENILAIAN) } }
                    GuideShortcutTarget.AI_ASSISTANT -> onOpenAiAssistant
                }
                GuideTopicCard(
                    topic = topic,
                    isExpanded = isExpanded,
                    onToggle = {
                        expandedIds = if (isExpanded) {
                            expandedIds - topic.id
                        } else {
                            expandedIds + topic.id
                        }
                    },
                    onShortcutClick = shortcutAction
                )
            }

            // Footer Support Note
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MenuPresensiStart.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TipsAndUpdates,
                                contentDescription = null,
                                tint = MenuPresensiStart,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Data Tersimpan Aman Offline & Online",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Semua data kelas, siswa, presensi, jurnal, dan penilaian tersimpan langsung di perangkat Anda dan tetap bisa diakses tanpa internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideTopicCard(
    topic: GuideTopic,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onShortcutClick: (() -> Unit)? = null
) {
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isExpanded) 1.4.dp else 1.dp,
            color = if (isExpanded) topic.gradientStart.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        shadowElevation = if (isExpanded) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panduan_topic_${topic.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row (tappable, >= 48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(topic.gradientStart, topic.gradientEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = topic.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = topic.gradientStart.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = topic.stepBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = topic.gradientStart,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = topic.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Tutup detail" else "Lihat langkah",
                    tint = topic.gradientStart,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Expandable Step-by-Step Content
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(topic.gradientStart.copy(alpha = 0.18f))
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    topic.steps.forEachIndexed { index, stepText ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(topic.gradientStart.copy(alpha = 0.15f))
                                    .border(1.dp, topic.gradientStart.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = topic.gradientStart
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Practical Tip Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(topic.gradientStart.copy(alpha = 0.09f))
                            .border(1.dp, topic.gradientStart.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = topic.gradientStart,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tips: ${topic.tip}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (onShortcutClick != null && !topic.shortcutLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            onClick = onShortcutClick,
                            shape = RoundedCornerShape(50),
                            color = topic.gradientStart.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, topic.gradientStart.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("panduan_jump_${topic.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = topic.shortcutLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = topic.gradientStart
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = topic.gradientStart,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
