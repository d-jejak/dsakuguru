/**
 * D'SAKU GURU Web — Menu Asisten AI Perangkat Ajar (1:1 Android HomeScreen + GeneratorScreen)
 * Generates Kurikulum Merdeka SD, SMP & SMA documents via Gemini API streaming,
 * renders formatted Markdown tables/headings live, exports Word (.doc) & A4 Print
 * with official school letterhead & Kepala Sekolah/Guru signature block, and
 * auto-saves to Cloud Supabase `perangkat_ajar` so it syncs straight to Android!
 */
import {
  AI_CLOUD_SETTINGS_KEY,
  generatePerangkatStream,
  getAiConfig,
  getDailyQuotaSummary,
  markdownToHtml,
  recordLocalDailyUsage,
  saveAiConfigOverride,
  syncWebAiConfigFromSettings,
  testAiConnection
} from "./ai-service.js";
import { generateUuid } from "./crypto.js";
import {
  copyText,
  downloadWordDoc,
  esc,
  getLocalProfileExtras,
  openModal,
  printOfficialDocA4,
  resolveEffectiveJenjangWeb,
  resolveTeacherSubjectsWeb,
  showToast
} from "./helpers.js";
import { sb, sbRequest } from "./supabase.js";
import { openUpgradePaymentModal } from "./views-upgrade.js";

export const AI_FEATURES = [
  { code: "PAKET_LENGKAP", label: "Paket Lengkap 1-Klik", icon: "✨", cat: "SEMUA", sub: "RPP + Silabus + Bahan Ajar + LKPD + Soal sekaligus", grad: "linear-gradient(135deg,#9F5BFF,#6D28D9)" },
  { code: "CP", label: "Analisis CP", icon: "🎯", cat: "PERENCANAAN", sub: "Analisis Capaian Pembelajaran per fase & elemen", grad: "linear-gradient(135deg,#6366F1,#4338CA)" },
  { code: "TP", label: "Rumusan TP", icon: "🧭", cat: "PERENCANAAN", sub: "Tujuan Pembelajaran operasional & IKTP terukur", grad: "linear-gradient(135deg,#3B82F6,#1D4ED8)" },
  { code: "ATP", label: "Alur ATP", icon: "🗺", cat: "PERENCANAAN", sub: "Alur urutan TP, estimasi JP & peta pertemuan", grad: "linear-gradient(135deg,#0EA5E9,#0369A1)" },
  { code: "PROTA", label: "PROTA", icon: "📆", cat: "PERENCANAAN", sub: "Program Tahunan otomatis standar 2026", grad: "linear-gradient(135deg,#14B8A6,#0F766E)" },
  { code: "PROSEM", label: "PROSEM", icon: "🗓", cat: "PERENCANAAN", sub: "Program Semester terintegrasi PROTA", grad: "linear-gradient(135deg,#10B981,#047857)" },
  { code: "SILABUS", label: "Silabus ATP Plus", icon: "📑", cat: "PERENCANAAN", sub: "Silabus modern & rekomendasi media kreatif", grad: "linear-gradient(135deg,#22C55E,#15803D)" },
  { code: "MODUL_P5", label: "Modul Projek P5", icon: "🌱", cat: "PERENCANAAN", sub: "Modul kokurikuler P5 & 7 Kebiasaan Hebat", grad: "linear-gradient(135deg,#84CC16,#4D7C0F)" },
  { code: "RPP", label: "RPP Deep Learning", icon: "📘", cat: "PELAKSANAAN", sub: "RPP Kurikulum Merdeka 2026 siap ajar", grad: "linear-gradient(135deg,#8B5CF6,#6D28D9)" },
  { code: "MODUL_AJAR", label: "Modul Ajar", icon: "📖", cat: "PELAKSANAAN", sub: "Modul lengkap, peta konsep & aktivitas siswa", grad: "linear-gradient(135deg,#A855F7,#7E22CE)" },
  { code: "BAHAN_AJAR", label: "Bahan Ajar Siswa", icon: "📚", cat: "PELAKSANAAN", sub: "Bacaan siswa, contoh nyata & glosarium", grad: "linear-gradient(135deg,#EC4899,#BE185D)" },
  { code: "LKPD", label: "LKPD Kreatif", icon: "📝", cat: "PELAKSANAAN", sub: "Lembar Kerja individu / kelompok siap cetak", grad: "linear-gradient(135deg,#F43F5E,#BE123C)" },
  { code: "KKTP", label: "KKTP", icon: "📏", cat: "ASESMEN", sub: "Kriteria ketercapaian TP standar 2026", grad: "linear-gradient(135deg,#F97316,#C2410C)" },
  { code: "SOAL", label: "Bank Soal & Paket Ujian", icon: "📋", cat: "ASESMEN", sub: "UH/STS/SAS siap fotokopi: kisi-kisi, kunci terpisah & rubrik", grad: "linear-gradient(135deg,#F59E0B,#B45309)" },
  { code: "RUBRIK_ASESMEN", label: "Rubrik Penilaian", icon: "⭐", cat: "ASESMEN", sub: "Rubrik praktik, proyek, presentasi & sikap", grad: "linear-gradient(135deg,#EAB308,#A16207)" },
  { code: "REMEDIAL_PENGAYAAN", label: "Remedial & Pengayaan", icon: "🔄", cat: "ASESMEN", sub: "Program tindak lanjut & tantangan HOTS", grad: "linear-gradient(135deg,#06B6D4,#0E7490)" },
  { code: "DESKRIPSI_RAPOR", label: "Narasi Rapor", icon: "🎓", cat: "ASESMEN", sub: "Bank kalimat deskripsi capaian siap e-Rapor", grad: "linear-gradient(135deg,#7C3AED,#4C1D95)" }
];

export const BK_SOP_LIST = [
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
];

export const BK_AI_FEATURES = [
  // Baris 1: Asesmen & Perencanaan
  { code: "BK_AKPD_ASESMEN", label: "AKPD / Asesmen", icon: "📋", cat: "BK", sub: "Instrumen kebutuhan peserta didik (AKPD / DCM / Sosiometri)", grad: "linear-gradient(135deg,#F59E0B,#B45309)" },
  { code: "BK_PEMINATAN_KARIER", label: "Peminatan & Karier", icon: "🧭", cat: "BK", sub: "Panduan mapel pilihan SMA & studi lanjut", grad: "linear-gradient(135deg,#EA580C,#C2410C)" },
  { code: "BK_PROTA_PROSEM", label: "PROTA/PROSEM BK", icon: "📆", cat: "BK", sub: "Program tahunan & semester 4 komponen BK", grad: "linear-gradient(135deg,#14B8A6,#0F766E)" },
  // Baris 2: Klasikal, Kelompok & Konseling Individu
  { code: "BK_RPL_KLASIKAL", label: "RPL Klasikal", icon: "👥", cat: "BK", sub: "Rencana pelaksanaan bimbingan klasikal POP BK", grad: "linear-gradient(135deg,#8B5CF6,#6D28D9)" },
  { code: "BK_BIMBINGAN_KELOMPOK", label: "Bimbingan Kel.", icon: "🫂", cat: "BK", sub: "RPL bimbingan kelompok & lintas kelas besar", grad: "linear-gradient(135deg,#0891B2,#0E7490)" },
  { code: "BK_KONSELING_INDIVIDU", label: "Konseling Indiv.", icon: "💬", cat: "BK", sub: "RPL & catatan konseling individual (anonim)", grad: "linear-gradient(135deg,#EC4899,#BE185D)" },
  // Baris 3: Konseling Kelompok, Materi & LKPD/Ice Breaking
  { code: "BK_KONSELING_KELOMPOK", label: "Konseling Kel.", icon: "🤝", cat: "BK", sub: "Skenario dinamika kelompok & lembar refleksi", grad: "linear-gradient(135deg,#0EA5E9,#0369A1)" },
  { code: "BK_MATERI_LAYANAN", label: "Materi & Handout", icon: "📚", cat: "BK", sub: "Bacaan reflektif & studi kasus siswa", grad: "linear-gradient(135deg,#6366F1,#4338CA)" },
  { code: "BK_LKPD_ICE_BREAKING", label: "LKPD & Ice Break", icon: "🧩", cat: "BK", sub: "Lembar kerja siswa & permainan dinamika kelas", grad: "linear-gradient(135deg,#DB2777,#9D174D)" },
  // Baris 4: Pencatatan, Kunjungan Rumah & Anekdot
  { code: "BK_JURNAL_AGENDA", label: "Jurnal & Agenda", icon: "📓", cat: "BK", sub: "Jurnal harian & agenda kerja Guru BK", grad: "linear-gradient(135deg,#65A30D,#3F6212)" },
  { code: "BK_HOME_VISIT", label: "Home Visit", icon: "🏠", cat: "BK", sub: "Surat pemberitahuan & laporan kunjungan rumah", grad: "linear-gradient(135deg,#F43F5E,#BE123C)" },
  { code: "BK_CATATAN_ANEKDOT", label: "Catatan Anekdot", icon: "📝", cat: "BK", sub: "Format observasi perilaku objektif (anonim)", grad: "linear-gradient(135deg,#06B6D4,#0E7490)" },
  // Baris 5: Administrasi Surat, Evaluasi UCA & Laporan
  { code: "BK_ADMINISTRASI_SURAT", label: "Surat BK", icon: "✉", cat: "BK", sub: "Surat panggilan ortu, alih tangan & konferensi kasus", grad: "linear-gradient(135deg,#BE123C,#881337)" },
  { code: "BK_EVALUASI_UCA", label: "Evaluasi UCA", icon: "⭐", cat: "BK", sub: "Instrumen evaluasi proses & hasil penilaian UCA", grad: "linear-gradient(135deg,#0369A1,#075985)" },
  { code: "BK_LAPORAN_LAYANAN", label: "Laporan BK", icon: "📊", cat: "BK", sub: "Rekap semester & evaluasi proses/hasil BK", grad: "linear-gradient(135deg,#10B981,#047857)" },
  // Kartu aksi khusus di bawah grid 5 baris:
  { code: "BK_SOP", label: "SOP Tata Kelola BK", icon: "📜", cat: "SOP", sub: "18 dokumen SOP penyelenggaraan layanan BK", grad: "linear-gradient(135deg,#334155,#1E293B)" }
];

export const PRINCIPAL_AI_FEATURES = [
  // Baris 1: Perencanaan Strategis & Kurikulum
  { code: "KS_RKT_RKJM", label: "RKT / RKJM", icon: "🗺", cat: "PERENCANAAN", sub: "Rencana kerja tahunan & jangka menengah", grad: "linear-gradient(135deg,#7C3AED,#4C1D95)" },
  { code: "KS_KOSP", label: "Draf KOSP / KSP", icon: "📘", cat: "PERENCANAAN", sub: "Kerangka kurikulum operasional satuan pendidikan", grad: "linear-gradient(135deg,#8B5CF6,#6D28D9)" },
  { code: "KS_RKAS_BOS", label: "RKAS & BOS", icon: "💰", cat: "PERENCANAAN", sub: "Perencanaan anggaran, prioritas BOSP & rekap kas", grad: "linear-gradient(135deg,#0F766E,#14B8A6)" },
  // Baris 2: Supervisi & Evaluasi Mutu
  { code: "KS_SUPERVISI_AKADEMIK", label: "Supervisi Guru", icon: "🎯", cat: "SUPERVISI", sub: "Jadwal, rubrik observasi & umpan balik coaching", grad: "linear-gradient(135deg,#0EA5E9,#0369A1)" },
  { code: "KS_SUPERVISI_TENDIK", label: "Supervisi Tendik", icon: "🧑‍💼", cat: "SUPERVISI", sub: "Instrumen penilaian TU, perpus, lab & layanan", grad: "linear-gradient(135deg,#0369A1,#38BDF8)" },
  { code: "KS_EVALUASI_PKG", label: "Evaluasi PKG", icon: "⭐", cat: "SUPERVISI", sub: "Rekap kinerja guru & rencana pembinaan PKB", grad: "linear-gradient(135deg,#F59E0B,#B45309)" },
  // Baris 3: Tata Usaha, SK & Persuratan
  { code: "KS_SK_PEMBAGIAN_TUGAS", label: "SK Sekolah", icon: "📜", cat: "ADMINISTRASI", sub: "22 jenis SK: Tugas, SPMB, KSP, BOSP, TPPK, Ujian, GTK & lainnya", grad: "linear-gradient(135deg,#6366F1,#4338CA)" },
  { code: "KS_SURAT_DINAS", label: "Surat Dinas", icon: "✉", cat: "ADMINISTRASI", sub: "22 jenis surat: edaran, undangan, tugas, SKL, mutasi & berita acara", grad: "linear-gradient(135deg,#14B8A6,#0F766E)" },
  { code: "KS_NOTULEN_RAPAT", label: "Notulen Rapat", icon: "🗒", cat: "ADMINISTRASI", sub: "Notulen, keputusan & action plan rapat", grad: "linear-gradient(135deg,#10B981,#047857)" },
  // Baris 4: Regulasi, SOP & Akreditasi
  { code: "KS_SOP_SEKOLAH", label: "SOP Sekolah", icon: "📋", cat: "MUTU", sub: "Prosedur standar PPDB, izin GTK, K3, aset & BOS", grad: "linear-gradient(135deg,#334155,#64748B)" },
  { code: "KS_PERATURAN_SEKOLAH", label: "Tata Tertib & Pakta", icon: "🛡", cat: "MUTU", sub: "Tata tertib, kode etik GTK & pakta integritas", grad: "linear-gradient(135deg,#9F1239,#F43F5E)" },
  { code: "KS_AKREDITASI_EDS", label: "EDS & Akreditasi", icon: "🏆", cat: "MUTU", sub: "Evaluasi diri sekolah, bukti fisik & RTL mutu", grad: "linear-gradient(135deg,#6D28D9,#A78BFA)" },
  // Baris 5: Kesiswaan, GTK & Sarpras
  { code: "KS_KALENDER_AGENDA", label: "Kalender Agenda", icon: "📅", cat: "OPERASIONAL", sub: "Kalender sekolah, agenda bulanan & jadwal ujian", grad: "linear-gradient(135deg,#4338CA,#6366F1)" },
  { code: "KS_SARPRAS_ASET", label: "Sarpras & Aset", icon: "🏫", cat: "OPERASIONAL", sub: "Inventaris, pemeliharaan, BA aset & K3 sekolah", grad: "linear-gradient(135deg,#B45309,#F59E0B)" },
  { code: "KS_KEPEGAWAIAN_GTK", label: "Kelola GTK", icon: "👥", cat: "OPERASIONAL", sub: "Kombel/IHT, beban kerja, pangkat & disiplin", grad: "linear-gradient(135deg,#1D4ED8,#60A5FA)" },
  // Baris 6: Program Kegiatan, Kemitraan & Komunikasi
  { code: "KS_PROPOSAL_LPJ", label: "Proposal & LPJ", icon: "💼", cat: "KOMUNIKASI", sub: "Proposal kegiatan, contoh RAB & format LPJ", grad: "linear-gradient(135deg,#EC4899,#BE185D)" },
  { code: "KS_MOU_KEMITRAAN", label: "MoU & Komite", icon: "🤝", cat: "KOMUNIKASI", sub: "Draf MoU mitra, program komite & BA kerja sama", grad: "linear-gradient(135deg,#047857,#34D399)" },
  { code: "KS_PIDATO_SAMBUTAN", label: "Pidato & Sambutan", icon: "🎤", cat: "KOMUNIKASI", sub: "Naskah sambutan upacara, rapat & wali murid", grad: "linear-gradient(135deg,#F97316,#C2410C)" }
];

const ALL_AI_FEATURES = [...AI_FEATURES, ...BK_AI_FEATURES, ...PRINCIPAL_AI_FEATURES];
const BIDANG_BK = ["Pribadi", "Sosial", "Belajar", "Karir"];
const BIDANG_BK_UMUM = ["Semua Bidang", "Pribadi", "Sosial", "Belajar", "Karir"];
function getBidangBkFor(code) {
  return ["BK_PROTA_PROSEM", "BK_JURNAL_AGENDA", "BK_LAPORAN_LAYANAN", "BK_ADMINISTRASI_SURAT", "BK_SOP"].includes(code)
    ? BIDANG_BK_UMUM
    : BIDANG_BK;
}
const SASARAN_KEPSEK = ["Seluruh Sekolah", "Dewan Guru & Tendik", "Wali Murid & Komite", "Tim Kurikulum / P5", "Peserta Didik", "Dinas Pendidikan / Mitra"];

const BK_QUICK_TOPICS = {
  Pribadi: ["Mengelola Emosi & Kepercayaan Diri", "Disiplin Positif & Tanggung Jawab", "Mengenal Potensi & Minat Diri"],
  Sosial: ["Pencegahan Perundungan (Anti-Bullying)", "Etika Komunikasi & Pergaulan Sehat", "Bijak Menggunakan Media Sosial"],
  Belajar: ["Strategi Belajar Efektif & Fokus", "Mengatur Waktu & Kebiasaan Positif", "Mengatasi Kecemasan Saat Ujian"],
  Karir: ["Eksplorasi Cita-Cita & Minat Bakat", "Persiapan Transisi Jenjang Lanjutan", "Mengenal Ragam Profesi Masa Depan"]
};

const BK_FEATURE_QUICK_TOPICS = {
  BK_SOP: BK_SOP_LIST,
  BK_PEMINATAN_KARIER: [
    "Panduan Pemilihan Mata Pelajaran Pilihan SMA",
    "Persiapan Studi Lanjut PTN (SNBP / SNBT) & Beasiswa",
    "Eksplorasi Peminatan SMA vs SMK & Studi Lanjut",
    "Pemetaan Minat Bakat (RIASEC) & Karier"
  ],
  BK_BIMBINGAN_KELOMPOK: [
    "Bimbingan Kelompok: Komunikasi Asertif & Empati",
    "Layanan Kelas Besar: Pencegahan Bullying & Kesehatan Mental",
    "Dinamika Kelompok: Manajemen Stres Belajar"
  ],
  BK_LKPD_ICE_BREAKING: [
    "LKPD Refleksi Diri & Mengenal Kekuatan Pribadi",
    "Paket 5 Ice Breaking & Energizer Bimbingan Klasikal",
    "Permainan Dinamika Kelompok & Kerja Sama Tim"
  ],
  BK_JURNAL_AGENDA: [
    "Jurnal Harian Layanan BK Bulanan (Semua Komponen)",
    "Agenda Kerja Mingguan & Kalender Layanan BK Semester",
    "Buku Log Layanan Responsif & Konsultasi Wali Kelas"
  ],
  BK_ADMINISTRASI_SURAT: [
    "Surat Panggilan Orang Tua / Wali Murid",
    "Surat Alih Tangan Kasus (Referral) ke Tenaga Ahli",
    "Surat Undangan & Berita Acara Konferensi Kasus"
  ],
  BK_EVALUASI_UCA: [
    "Instrumen Penilaian Proses & Hasil (UCA) Bimbingan Klasikal",
    "Angket Kepuasan & Evaluasi Layanan Konseling",
    "Rubrik Analisis UCA (Understanding, Comfort, Action)"
  ]
};

const KS_QUICK_TOPICS = {
  "Seluruh Sekolah": ["Penguatan Budaya Positif & Sekolah Ramah Anak", "Rencana Kerja Tahunan Berbasis Rapor Pendidikan", "Peningkatan Literasi & Numerasi Sekolah"],
  "Dewan Guru & Tendik": ["Supervisi Akademik & Coaching Pembelajaran", "Pembagian Tugas Mengajar & Tim Kurikulum", "Rapat Evaluasi Tengah Semester"],
  "Wali Murid & Komite": ["Sosialisasi Program Sekolah & Kalender Akademik", "Kolaborasi Pendampingan Belajar Anak", "Undangan Pertemuan Komite Sekolah"],
  "Tim Kurikulum / P5": ["Review & Penyempurnaan Dokumen KOSP", "Koordinasi Projek Kokurikuler P5", "Penyusunan Jadwal Asesmen Sekolah"],
  "Peserta Didik": ["Amanat Upacara Awal Semester & Disiplin", "Sambutan Pembukaan MPLS / Masa Pengenalan", "Apresiasi Prestasi & Karakter Siswa"],
  "Dinas Pendidikan / Mitra": ["Laporan Capaian Mutu & Rapor Pendidikan", "Nota Kesepahaman (MoU) Kemitraan Sekolah", "Undangan Monitoring & Evaluasi Program"]
};

const KS_SOP_LIST = [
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
];

const KS_FEATURE_QUICK_TOPICS = {
  KS_RKT_RKJM: ["Rencana Kerja Tahunan (RKT) Berbasis Rapor Pendidikan", "Program Peningkatan Literasi & Numerasi Sekolah", "Rencana Kerja Jangka Menengah (RKJM) 4 Tahunan"],
  KS_KOSP: ["Bab I Karakteristik Satuan Pendidikan, Visi, Misi & Tujuan", "Pengorganisasian Pembelajaran Intrakurikuler & P5", "Kalender Pendidikan & Rencana Pendampingan Guru"],
  KS_RKAS_BOS: ["Draf RKAS Tahunan Berbasis Prioritas Rapor Pendidikan", "Alokasi Anggaran BOSP untuk Pembelajaran & Literasi", "Laporan Realisasi & Rekap Penggunaan Dana BOS Semester", "Berita Acara Pemeriksaan Kas & Rekonsiliasi Bendahara"],
  KS_SUPERVISI_AKADEMIK: ["Supervisi Akademik Pembelajaran Mendalam (Deep Learning)", "Observasi Kelas & Pembelajaran Berdiferensiasi", "Supervisi Klinis & Coaching Pasca-Observasi Guru"],
  KS_SUPERVISI_TENDIK: ["Instrumen Supervisi Tenaga Tata Usaha & Arsip", "Evaluasi Layanan Perpustakaan & Literasi Sekolah", "Supervisi Pengelolaan Laboratorium & Keselamatan Kerja"],
  KS_EVALUASI_PKG: ["Laporan Evaluasi Kinerja Guru (PKG) Semester Berjalan", "Rekap Hasil Supervisi Akademik & Rencana Pembinaan", "SKP & Ekspektasi Kinerja GTK Tahun Berjalan"],
  KS_SK_PEMBAGIAN_TUGAS: [
    "SK Pembagian Tugas Mengajar & Tugas Tambahan Guru",
    "SK Panitia SPMB / PPDB Tahun Ajaran Baru",
    "SK Tim Manajemen BOSP & Pengelola Keuangan Sekolah",
    "SK Tim Pencegahan & Penanganan Kekerasan (TPPK)",
    "SK Tim Pengembang Kurikulum Satuan Pendidikan (KSP)",
    "SK Penetapan Kelulusan / Kenaikan Kelas Murid"
  ],
  KS_SURAT_DINAS: [
    "Undangan Rapat Dinas Dewan Guru & Evaluasi Semester",
    "Surat Tugas Guru / Tendik (SPPD / Pelatihan / MGMP)",
    "Surat Edaran Orang Tua: Libur & Agenda Akhir Semester",
    "Surat Keterangan Aktif Belajar / Rekomendasi Siswa",
    "Surat Pindah / Mutasi Siswa & Pengantar Berkas",
    "Surat Pengantar Dokumen Resmi ke Dinas Pendidikan"
  ],
  KS_NOTULEN_RAPAT: ["Notulen Rapat Kenaikan Kelas / Kelulusan Peserta Didik", "Notulen Rapat Persiapan Tahun Ajaran Baru & KSP", "Notulen Rapat Koordinasi Komite & Orang Tua"],
  KS_SOP_SEKOLAH: KS_SOP_LIST,
  KS_PERATURAN_SEKOLAH: ["Tata Tertib Peserta Didik Berbasis Disiplin Positif", "Kode Etik & Disiplin Kerja Guru dan Tendik", "Pakta Integritas GTK & Panitia Asesmen Sekolah"],
  KS_AKREDITASI_EDS: ["Evaluasi Diri Sekolah (EDS) Berbasis Rapor Pendidikan", "Pemetaan Bukti Fisik & Kesiapan Visitasi Akreditasi", "Rencana Tindak Lanjut Perbaikan Mutu Sekolah"],
  KS_KALENDER_AGENDA: ["Kalender Pendidikan Internal Sekolah 1 Tahun Ajaran", "Program Kerja Bulanan Kepala Sekolah & Agenda Rapat", "Jadwal Asesmen Sekolah, P5 & Pembagian Rapor"],
  KS_SARPRAS_ASET: ["Rencana Pengadaan & Pemeliharaan Sarana Prasarana", "Berita Acara Inventarisasi Aset & Perangkat TIK", "Program Kebersihan, Perawatan Gedung & K3 Sekolah"],
  KS_KEPEGAWAIAN_GTK: ["Program Komunitas Belajar (Kombel) & IHT Guru", "Analisis Kebutuhan Guru & Pemetaan Beban Mengajar", "Surat Pengantar Usulan Kenaikan Pangkat / Berkala GTK"],
  KS_PROPOSAL_LPJ: ["Proposal Kegiatan MPLS & Masa Orientasi Peserta Didik", "Proposal & RAB Gelar Karya Projek P5 Sekolah", "Laporan Pertanggungjawaban (LPJ) Kegiatan Sekolah"],
  KS_MOU_KEMITRAAN: ["Draf MoU Kerja Sama Sekolah dengan Puskesmas", "Program Kerja Tahunan Komite Sekolah & Orang Tua", "Berita Acara Koordinasi Sekolah Aman Bersama Babinsa/Polsek"],
  KS_PIDATO_SAMBUTAN: ["Sambutan Upacara Hari Pendidikan Nasional / Pembukaan TA Baru", "Sambutan Rapat Wali Murid & Penguatan Kolaborasi Sekolah", "Sambutan Pelepasan & Wisuda Kelas Akhir"]
};

export function getAiCatalogForRole(roleCode) {
  if (roleCode === "GURU_BK") return BK_AI_FEATURES;
  if (roleCode === "KEPALA_SEKOLAH") return PRINCIPAL_AI_FEATURES;
  return AI_FEATURES;
}

function isBkCode(code) { return String(code || "").startsWith("BK_"); }
function isKsCode(code) { return String(code || "").startsWith("KS_"); }

const KELAS_BY_JENJANG = {
  SD: [
    { label: "Kelas 1 SD", fase: "Fase A" },
    { label: "Kelas 2 SD", fase: "Fase A" },
    { label: "Kelas 3 SD", fase: "Fase B" },
    { label: "Kelas 4 SD", fase: "Fase B" },
    { label: "Kelas 5 SD", fase: "Fase C" },
    { label: "Kelas 6 SD", fase: "Fase C" }
  ],
  SMP: [
    { label: "Kelas 7 SMP", fase: "Fase D" },
    { label: "Kelas 8 SMP", fase: "Fase D" },
    { label: "Kelas 9 SMP", fase: "Fase D" }
  ],
  SMA: [
    { label: "Kelas 10 SMA", fase: "Fase E" },
    { label: "Kelas 11 SMA", fase: "Fase F" },
    { label: "Kelas 12 SMA", fase: "Fase F" }
  ],
  SMK: [
    { label: "Kelas 10 SMK", fase: "Fase E" },
    { label: "Kelas 11 SMK", fase: "Fase F" },
    { label: "Kelas 12 SMK", fase: "Fase F" }
  ]
};

const MAPEL_BY_JENJANG = {
  SD: ["Matematika", "Bahasa Indonesia", "IPAS", "Pendidikan Pancasila", "Seni Budaya", "PJOK", "Bahasa Inggris", "Pendidikan Agama"],
  SMP: ["Matematika", "Bahasa Indonesia", "Bahasa Inggris", "IPA", "IPS", "Pendidikan Pancasila", "Informatika", "Seni Budaya", "PJOK", "Prakarya", "Pendidikan Agama"],
  SMA: ["Matematika", "Bahasa Indonesia", "Bahasa Inggris", "Fisika", "Kimia", "Biologi", "Ekonomi", "Sosiologi", "Geografi", "Sejarah", "Pendidikan Pancasila", "Informatika", "Seni Budaya", "PJOK", "Prakarya dan Kewirausahaan", "Pendidikan Agama"],
  SMK: ["Dasar-Dasar Program Keahlian", "Konsentrasi Keahlian (Produktif)", "Projek Kreatif dan Kewirausahaan (PKK)", "Projek IPAS", "Mata Pelajaran Pilihan Kejuruan", "Praktik Kerja Lapangan (PKL)", "Matematika", "Bahasa Indonesia", "Bahasa Inggris", "Informatika", "Sejarah", "Pendidikan Pancasila", "Seni Budaya", "PJOK", "Pendidikan Agama"]
};

const ALOKASI_BY_JENJANG = {
  SD: ["2 x 35 Menit (1 Pertemuan)", "4 x 35 Menit (2 Pertemuan)", "6 x 35 Menit (3 Pertemuan)"],
  SMP: ["2 x 40 Menit (1 Pertemuan)", "3 x 40 Menit (1 Pertemuan)", "4 x 40 Menit (2 Pertemuan)", "6 x 40 Menit (3 Pertemuan)"],
  SMA: ["2 x 45 Menit (1 Pertemuan)", "3 x 45 Menit (1 Pertemuan)", "4 x 45 Menit (2 Pertemuan)", "5 x 45 Menit (2 Pertemuan)"],
  SMK: ["2 x 45 Menit (1 Pertemuan)", "3 x 45 Menit (1 Pertemuan)", "4 x 45 Menit (2 Pertemuan)", "6 x 45 Menit (Blok Praktik / Kejuruan)"]
};

const MODEL_PEMBELAJARAN = [
  "Problem Based Learning (PBL)",
  "Project Based Learning (PjBL)",
  "Discovery Learning",
  "Inquiry Learning",
  "Cooperative Learning",
  "Pembelajaran Mendalam (Deep Learning)",
  "Pembelajaran Berdiferensiasi"
];

const QUICK_TOPICS = {
  Matematika: ["Bilangan Cacah & Operasi Hitung", "Pecahan, Desimal & Persen", "Bangun Datar & Keliling Luas", "Aljabar & Persamaan Linear", "Eksponen, Logaritma & Trigonometri", "Limit, Turunan & Integral Dasar"],
  "Bahasa Indonesia": ["Teks Narasi & Cerita Pendek", "Teks Deskripsi Lingkungan Sekitar", "Teks Prosedur & Petunjuk", "Teks Laporan Hasil Observasi & Anekdot", "Teks Eksposisi, Artikel Opini & Karya Ilmiah"],
  IPAS: ["Siklus Air & Pelestarian Lingkungan", "Fotosintesis & Bagian Tumbuhan", "Gaya, Gerak & Energi", "Rantai Makanan & Ekosistem", "Keberagaman Budaya Indonesia"],
  IPA: ["Klasifikasi Makhluk Hidup", "Zat & Perubahannya", "Gaya, Usaha & Pesawat Sederhana", "Sistem Pencernaan & Pernapasan Manusia", "Listrik & Kemagnetan"],
  IPS: ["Interaksi Sosial & Lembaga Sosial", "Kegiatan Ekonomi & Pasar", "Sejarah Kemerdekaan Indonesia", "Keragaman Geografis Nusantara"],
  Fisika: ["Pengukuran & Ketidakpastian", "Energi Terbarukan & Pemanasan Global", "Kinematika & Dinamika Gerak", "Fluida, Gelombang & Termodinamika", "Listrik Statis, Arus Searah & Induksi Magnet"],
  Kimia: ["Kimia Hijau & Struktur Atom", "Sistem Periodik & Ikatan Kimia", "Stoikiometri & Hidrokarbon", "Termokimia, Laju Reaksi & Kesetimbangan", "Asam-Basa, Koligatif & Elektrokimia"],
  Biologi: ["Keanekaragaman Hayati & Virus", "Sel & Transpor Membran", "Sistem Transpor, Imunitas & Koordinasi", "Enzim, Metabolisme & Genetika", "Evolusi & Bioteknologi Modern"],
  Ekonomi: ["Kelangkaan, Biaya Peluang & Pasar", "Lembaga Keuangan & Bank Sentral", "Pendapatan Nasional & Inflasi", "Kebijakan Moneter & Fiskal (APBN)", "Pertumbuhan Ekonomi & Siklus Akuntansi"],
  Sosiologi: ["Fungsi Sosiologi & Hubungan Sosial", "Gejala & Lembaga Sosial", "Kelompok Sosial & Konflik Sosial", "Perubahan Sosial & Globalisasi", "Pemberdayaan Komunitas Lokal"],
  Geografi: ["Konsep Geografi, Peta & SIG", "Litosfer, Atmosfer & Hidrosfer", "Posisi Strategis & SDA Indonesia", "Mitigasi Bencana & Kependudukan", "Pengembangan Wilayah & Kerja Sama Global"],
  Sejarah: ["Pengantar Ilmu Sejarah & Jalur Rempah", "Kerajaan Hindu-Buddha & Islam Nusantara", "Kolonialisme & Pergerakan Kebangsaan", "Proklamasi & Perjuangan Kemerdekaan", "Orde Baru hingga Era Reformasi"],
  "Pendidikan Pancasila": ["Nilai-Nilai Pancasila dalam Kehidupan", "Hak dan Kewajiban Warga Sekolah", "Keberagaman dalam Bhinneka Tunggal Ika", "Demokrasi Berdasarkan UUD NRI 1945", "Pancasila dalam Kehidupan Global"],
  "Bahasa Inggris": ["Greeting, Introduction & Daily Routine", "Descriptive Text (People & Places)", "Recount Text (Past Experience)", "Analytical & Hortatory Exposition", "Job Application Letter & Academic Writing"],
  Informatika: ["Berpikir Komputasional & Algoritma", "Literasi Digital & Keamanan Siber", "Pengolahan Data & Spreadsheet", "Pemrograman Python & Analisis Data", "Cloud Computing & Etika Kecerdasan Buatan"],
  "Prakarya dan Kewirausahaan": ["Kerajinan Budaya Lokal & Pasar Global", "Rekayasa Teknologi Terapan & Energi", "Hidroponik & Budi Daya Pangan", "Pengolahan Makanan Khas & Digital Marketing"]
};

let activeAbortController = null;
let activeProgressTimer = null;
let activeCelebrationTimer = null;

const ORB_RING_RADIUS = 94;
const ORB_RING_CIRCUMFERENCE = 2 * Math.PI * ORB_RING_RADIUS;

const ORB_BUBBLES = [
  { x: "18%", s: "7px", d: "3.4s", delay: "0s" },
  { x: "32%", s: "10px", d: "2.9s", delay: "0.7s" },
  { x: "46%", s: "6px", d: "3.8s", delay: "1.4s" },
  { x: "60%", s: "11px", d: "3.1s", delay: "0.3s" },
  { x: "72%", s: "7px", d: "3.6s", delay: "1.9s" },
  { x: "83%", s: "9px", d: "2.7s", delay: "1.1s" },
  { x: "26%", s: "5px", d: "4.0s", delay: "2.2s" }
];

const ORB_SPARKLES = [
  { tx: "0px", ty: "-116px", sz: "10px", sc: "#F5B727", sd: "0.00s", diamond: true },
  { tx: "52px", ty: "-102px", sz: "8px", sc: "#34D399", sd: "0.04s", diamond: false },
  { tx: "94px", ty: "-66px", sz: "11px", sc: "#38BDF8", sd: "0.02s", diamond: true },
  { tx: "118px", ty: "-18px", sz: "8px", sc: "#A78BFA", sd: "0.06s", diamond: false },
  { tx: "112px", ty: "38px", sz: "10px", sc: "#F5B727", sd: "0.03s", diamond: true },
  { tx: "82px", ty: "82px", sz: "9px", sc: "#10B981", sd: "0.07s", diamond: false },
  { tx: "30px", ty: "112px", sz: "8px", sc: "#FB7185", sd: "0.05s", diamond: true },
  { tx: "-28px", ty: "112px", sz: "10px", sc: "#34D399", sd: "0.02s", diamond: false },
  { tx: "-82px", ty: "84px", sz: "8px", sc: "#F5B727", sd: "0.08s", diamond: true },
  { tx: "-114px", ty: "36px", sz: "10px", sc: "#38BDF8", sd: "0.04s", diamond: false },
  { tx: "-118px", ty: "-20px", sz: "9px", sc: "#10B981", sd: "0.01s", diamond: true },
  { tx: "-94px", ty: "-68px", sz: "10px", sc: "#A78BFA", sd: "0.06s", diamond: false },
  { tx: "-50px", ty: "-104px", sz: "8px", sc: "#FB7185", sd: "0.03s", diamond: true },
  { tx: "18px", ty: "-124px", sz: "7px", sc: "#10B981", sd: "0.09s", diamond: false }
];

function stopAiTimers() {
  if (activeProgressTimer) {
    clearInterval(activeProgressTimer);
    activeProgressTimer = null;
  }
  if (activeCelebrationTimer) {
    clearTimeout(activeCelebrationTimer);
    activeCelebrationTimer = null;
  }
}

function expectedCharsForFeature(code) {
  const c = String(code || "");
  if (["PAKET_LENGKAP", "MODUL_AJAR", "SOAL", "KS_KOSP", "KS_RKT_RKJM", "KS_RKAS_BOS", "KS_AKREDITASI_EDS"].includes(c)) return 5200;
  if (["PROTA", "PROSEM", "SILABUS", "ATP", "BK_PROTA_PROSEM", "KS_KALENDER_AGENDA", "KS_SOP_SEKOLAH"].includes(c)) return 4200;
  return 3200;
}

function countWords(text) {
  const trimmed = String(text || "").trim();
  if (!trimmed) return 0;
  return trimmed.split(/\s+/).filter(Boolean).length;
}

function computeAiStageMeta(pct, isComplete, featLabel) {
  if (isComplete) {
    return {
      pill: "Selesai 100%",
      headline: "Dokumen Selesai Dibuat!",
      subtitle: `${featLabel} siap dibaca, disalin, dicetak A4, atau diunduh ke Word.`,
      steps: [
        { label: "Memahami konteks & kurikulum", status: "done" },
        { label: "Menyusun isi & struktur dokumen", status: "done" },
        { label: "Merapikan format & menyimpan hasil", status: "done" }
      ]
    };
  }
  if (pct < 30) {
    return {
      pill: "Tahap 1 dari 3",
      headline: `Menyiapkan ${featLabel}...`,
      subtitle: "Menganalisis topik, jenjang, kelas, dan format dokumen terbaik.",
      steps: [
        { label: "Memahami konteks & kurikulum", status: "active" },
        { label: "Menyusun isi & struktur dokumen", status: "pending" },
        { label: "Merapikan format & menyimpan hasil", status: "pending" }
      ]
    };
  }
  if (pct < 78) {
    return {
      pill: "Tahap 2 dari 3",
      headline: `Menulis ${featLabel} secara langsung...`,
      subtitle: "Konten sedang dirangkai rapi — sebentar lagi dokumen Anda siap!",
      steps: [
        { label: "Memahami konteks & kurikulum", status: "done" },
        { label: "Menyusun isi & struktur dokumen", status: "active" },
        { label: "Merapikan format & menyimpan hasil", status: "pending" }
      ]
    };
  }
  return {
    pill: "Tahap 3 dari 3",
    headline: "Sedikit lagi selesai!",
    subtitle: "Merapikan tabel, poin penting, dan bagian penutup dokumen.",
    steps: [
      { label: "Memahami konteks & kurikulum", status: "done" },
      { label: "Menyusun isi & struktur dokumen", status: "done" },
      { label: "Merapikan format & menyimpan hasil", status: "active" }
    ]
  };
}

function renderStagesHtml(steps) {
  return steps
    .map((s) => {
      const cls = s.status === "done" ? "is-done" : s.status === "active" ? "is-active" : "";
      const ico = s.status === "done" ? "✓" : s.status === "active" ? "●" : "○";
      return `<div class="ai-stage-item ${cls}"><span class="ai-stage-ico">${ico}</span><span>${esc(s.label)}</span></div>`;
    })
    .join("");
}

function renderAiLiquidOrbHtml(ai, feat) {
  const pct = Math.max(0, Math.min(100, Math.round(ai.celebrating ? 100 : (ai.progressPct || 6))));
  const isComplete = Boolean(ai.celebrating);
  const isDeep = isComplete || pct >= 44;
  const dashOffset = (ORB_RING_CIRCUMFERENCE * (1 - pct / 100)).toFixed(2);
  const meta = computeAiStageMeta(pct, isComplete, feat.label);
  const words = ai.wordCount || countWords(ai.outputMarkdown);
  const elapsed = ai.elapsedSec || 0;

  const bubblesHtml = ORB_BUBBLES.map(
    (b) => `<span class="ai-bubble" style="--bx:${b.x};--bs:${b.s};--bd:${b.d};--bdelay:${b.delay};"></span>`
  ).join("");

  const sparklesHtml = ORB_SPARKLES.map(
    (sp) =>
      `<span class="ai-sparkle${sp.diamond ? " is-diamond" : ""}" style="--tx:${sp.tx};--ty:${sp.ty};--sz:${sp.sz};--sc:${sp.sc};--sd:${sp.sd};"></span>`
  ).join("");

  return `
    <div class="ai-orb-card${isComplete ? " is-complete" : ""}" id="ai-orb-card" aria-live="polite">
      <div class="ai-orb-stage-pill" id="ai-orb-stage-pill">
        <span class="ai-orb-live-dot"></span>
        <span id="ai-orb-pill-text">${esc(meta.pill)}</span>
      </div>

      <div class="ai-orb-wrap">
        <div class="ai-orb-aura"></div>
        <div class="ai-ripple ai-ripple-1"></div>
        <div class="ai-ripple ai-ripple-2"></div>
        <div class="ai-sparkle-layer">${sparklesHtml}</div>

        <svg class="ai-orb-ring-svg" viewBox="0 0 212 212" aria-hidden="true">
          <defs>
            <linearGradient id="aiOrbGradActive" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stop-color="#38BDF8" />
              <stop offset="50%" stop-color="#9F5BFF" />
              <stop offset="100%" stop-color="#7C3AED" />
            </linearGradient>
            <linearGradient id="aiOrbGradDone" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stop-color="#F5B727" />
              <stop offset="50%" stop-color="#34D399" />
              <stop offset="100%" stop-color="#059669" />
            </linearGradient>
          </defs>
          <circle class="ai-orb-ring-track" cx="106" cy="106" r="${ORB_RING_RADIUS}" />
          <circle
            class="ai-orb-ring-arc"
            id="ai-orb-ring-arc"
            cx="106"
            cy="106"
            r="${ORB_RING_RADIUS}"
            stroke="url(#${isComplete ? "aiOrbGradDone" : "aiOrbGradActive"})"
            stroke-dasharray="${ORB_RING_CIRCUMFERENCE.toFixed(2)}"
            stroke-dashoffset="${dashOffset}"
          />
        </svg>

        <div class="ai-orb-vessel">
          <div class="ai-orb-liquid" id="ai-orb-liquid" style="height:${pct}%;">
            <div class="ai-wave ai-wave-back">
              <svg viewBox="0 0 800 40" preserveAspectRatio="none">
                <path d="M0,20 Q50,2 100,20 T200,20 T300,20 T400,20 T500,20 T600,20 T700,20 T800,20 L800,40 L0,40 Z" />
              </svg>
            </div>
            <div class="ai-wave ai-wave-front">
              <svg viewBox="0 0 800 40" preserveAspectRatio="none">
                <path d="M0,22 Q50,38 100,22 T200,22 T300,22 T400,22 T500,22 T600,22 T700,22 T800,22 L800,40 L0,40 Z" />
              </svg>
            </div>
            <div class="ai-bubbles">${bubblesHtml}</div>
          </div>
          <div class="ai-orb-center${isDeep ? " is-deep" : ""}" id="ai-orb-center">
            <div class="ai-orb-progress-readout">
              <div class="ai-orb-pct" id="ai-orb-pct">${pct}%</div>
              <div class="ai-orb-subval" id="ai-orb-subval">${words > 0 ? `${words} kata` : "Memproses"}</div>
            </div>
            <div class="ai-check-pop">
              <div class="ai-check-circle">✓</div>
              <div class="ai-check-pct">100%</div>
            </div>
          </div>
        </div>
      </div>

      <div class="ai-orb-copy">
        <div class="ai-orb-headline" id="ai-orb-headline">${esc(meta.headline)}</div>
        <div class="ai-orb-subtitle" id="ai-orb-subtitle">${esc(meta.subtitle)}</div>
      </div>

      <div class="ai-orb-metrics">
        <span class="ai-metric-chip">⏱ <span id="ai-orb-elapsed">${elapsed} dtk</span></span>
        <span class="ai-metric-chip">📝 <span id="ai-orb-words">${words} kata</span></span>
      </div>

      <div class="ai-stage-list" id="ai-orb-stages">
        ${renderStagesHtml(meta.steps)}
      </div>

      ${!isComplete ? `
        <details class="ai-live-peek" id="ai-live-preview-details"${ai.showLivePreview ? " open" : ""}>
          <summary>
            <span>👁 Intip Penulisan Langsung</span>
            <span class="muted" style="font-size:11.5px;">Ketuk untuk buka / tutup</span>
          </summary>
          <div class="md-doc-preview" id="ai-stream-output">
            ${markdownToHtml(ai.outputMarkdown) || `<div class="muted">Menghubungi Asisten AI...</div>`}
          </div>
        </details>
      ` : ""}
    </div>
  `;
}

function syncAiOrbDom(ai, feat) {
  const card = document.getElementById("ai-orb-card");
  if (!card) return;
  const isComplete = Boolean(ai.celebrating);
  const pct = Math.max(0, Math.min(100, Math.round(isComplete ? 100 : (ai.progressPct || 6))));
  const isDeep = isComplete || pct >= 44;
  const meta = computeAiStageMeta(pct, isComplete, feat.label);
  const dashOffset = (ORB_RING_CIRCUMFERENCE * (1 - pct / 100)).toFixed(2);
  const words = ai.wordCount || 0;

  card.classList.toggle("is-complete", isComplete);
  const liquid = document.getElementById("ai-orb-liquid");
  if (liquid) liquid.style.height = `${pct}%`;

  const arc = document.getElementById("ai-orb-ring-arc");
  if (arc) {
    arc.setAttribute("stroke-dashoffset", dashOffset);
    arc.setAttribute("stroke", `url(#${isComplete ? "aiOrbGradDone" : "aiOrbGradActive"})`);
  }

  const center = document.getElementById("ai-orb-center");
  if (center) center.classList.toggle("is-deep", isDeep);

  const pctEl = document.getElementById("ai-orb-pct");
  if (pctEl) pctEl.textContent = `${pct}%`;

  const subvalEl = document.getElementById("ai-orb-subval");
  if (subvalEl) subvalEl.textContent = words > 0 ? `${words} kata` : "Memproses";

  const pillEl = document.getElementById("ai-orb-pill-text");
  if (pillEl) pillEl.textContent = meta.pill;

  const headEl = document.getElementById("ai-orb-headline");
  if (headEl) headEl.textContent = meta.headline;

  const subEl = document.getElementById("ai-orb-subtitle");
  if (subEl) subEl.textContent = meta.subtitle;

  const elapsedEl = document.getElementById("ai-orb-elapsed");
  if (elapsedEl) elapsedEl.textContent = `${ai.elapsedSec || 0} dtk`;

  const wordsEl = document.getElementById("ai-orb-words");
  if (wordsEl) wordsEl.textContent = `${words} kata`;

  const stagesEl = document.getElementById("ai-orb-stages");
  if (stagesEl) stagesEl.innerHTML = renderStagesHtml(meta.steps);
}

function ensureAiState(state) {
  if (!state.ai) {
    const jenjang = resolveEffectiveJenjangWeb(state.user);
    const extras = getLocalProfileExtras(state.user?.id || "");
    const teacherMapel = resolveTeacherSubjectsWeb(state.user, extras, jenjang);
    state.ai = {
      category: "SEMUA",
      selectedFeature: null,
      jenjang,
      kelasLabel: KELAS_BY_JENJANG[jenjang][0].label,
      mapel: teacherMapel[0] || MAPEL_BY_JENJANG[jenjang][0],
      semester: extras.semester || "Semester 1 (Ganjil)",
      topik: "",
      alokasiWaktu: ALOKASI_BY_JENJANG[jenjang][0],
      modelPembelajaran: MODEL_PEMBELAJARAN[0],
      catatanKhusus: "",
      options: {
        jumlahSoal: 15,
        durasiUjian: "90 Menit",
        jenisAsesmen: "Sumatif Lingkup Materi / Ulangan Harian",
        bentukSoal: ["Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"],
        jumlahOpsiPg: "4 Opsi (A–D)",
        tingkatKesulitan: "Campuran Proporsional (LOTS–HOTS)",
        pisahkanKunciJawaban: true,
        kelengkapanSoal: [
          "Kop Naskah & Identitas Siswa",
          "Kisi-Kisi Soal",
          "Kunci Jawaban Terpisah",
          "Pembahasan & Rubrik Skor"
        ],
        formatLkpd: "Kelompok / Kolaboratif",
        jenisAktivitasLkpd: "Eksperimen / Eksplorasi Kontekstual",
        fokusStrategiRpp: "Pembelajaran Mendalam (Deep Learning)",
        jpPerMinggu: "4 JP / Minggu",
        mingguEfektifTahunan: "36 Minggu Efektif",
        mingguEfektifSemester: "18 Minggu Efektif",
        pendekatanKktp: "Rubrik Penilaian (4 Level)",
        batasTuntasKktp: "Minimal 75% (Cakap)",
        temaP5: "Gaya Hidup Berkelanjutan",
        durasiP5: "1 Semester (Blok Mingguan / 40–60 JP)",
        produkP5: "Pameran Karya / Kampanye Aksi Nyata",
        jenisRubrik: "Penilaian Praktik / Unjuk Kerja",
        skalaRubrik: "Skala 1–4 (Perlu Bimbingan s.d. Sangat Baik)",
        fokusRemedial: "Lengkap (Remedial + Pengayaan)",
        gayaBahasaRapor: "Formal, Positif & Memotivasi (Standar e-Rapor)",
        variasiRapor: "3 Variasi per Kategori",
        // Opsi Khusus Layanan Guru BK
        bkAlokasiLayanan: "1 JP (40–45 Menit)",
        bkFungsiLayanan: "Pemahaman & Pencegahan",
        bkMetodeLayanan: "Diskusi Kelompok & Curah Pendapat",
        bkFormatKelompok: "Bimbingan Kelompok (8–12 Siswa)",
        bkPendekatanKonseling: "SFBC (Solusi Singkat)",
        bkUrgensiKasus: "Ringan (Preventif)",
        bkSumberRujukan: "Inisiatif Siswa Sendiri",
        bkJumlahAnggotaKelompok: "6–8 Siswa",
        bkTargetDokumenKonseling: ["RPL & Catatan Konseling", "Lembar Kontrak Perilaku", "Jadwal Tindak Lanjut"],
        bkJenisInstrumenAsesmen: "AKPD (Angket Kebutuhan Peserta Didik)",
        bkJumlahButirAsesmen: 25,
        bkSkalaAsesmen: "Ya / Tidak",
        bkKelengkapanAsesmen: ["Petunjuk Siswa & Kerahasiaan", "Tabel Rekap Persentase", "Prioritas Topik RPL Klasikal"],
        bkFokusPeminatan: "Mapel Pilihan SMA",
        bkPihakTerlibat: ["Peserta Didik", "Orang Tua / Wali", "Wali Kelas"],
        bkOutputPeminatan: ["Panduan Pemetaan Rumpun", "Angket Minat Singkat", "Peta Jalan Karier Siswa"],
        bkCakupanProgram: "PROTA & PROSEM (1 Tahun)",
        bkKomponenLayanan: ["Layanan Dasar", "Layanan Responsif", "Perencanaan Individual", "Dukungan Sistem"],
        bkFormatMateri: "Handout & Ringkasan Siswa",
        bkGayaMateri: "Ramah & Santai",
        bkFokusLkpdIce: "Lengkap (LKPD + Ice Breaking)",
        bkJumlahIceBreaking: 5,
        bkTujuanDinamika: "Pencair Suasana / Energizer",
        bkJenisJurnal: "Lengkap (Jurnal + Agenda Kerja)",
        bkPeriodeRekap: "Bulanan",
        bkAlasanHomeVisit: "Kehadiran Rendah / Membolos",
        bkPaketHomeVisit: ["Surat Pemberitahuan Kunjungan", "Panduan Wawancara Ortu", "Laporan Hasil Home Visit", "Surat Kesepakatan Bersama"],
        bkLokasiAnekdot: "Dalam Kelas",
        bkFokusPerilakuAnekdot: "Disiplin & Tata Tertib",
        bkJenisSurat: "Surat Panggilan Orang Tua / Wali",
        bkSifatSurat: "Biasa / Undangan Kolaborasi",
        bkSasaranEvaluasiUca: "Bimbingan Klasikal",
        bkJenisEvaluasiUca: "Evaluasi Proses + Hasil (UCA)",
        bkKelengkapanEvaluasiUca: ["Skala & Kisi Penskoran", "Pertanyaan Refleksi Siswa", "Tabel Rekapitulasi Kelas"],
        bkFormatLaporan: "Naratif + Tabel Statistik Layanan",
        bkKelengkapanSop: ["Dasar Hukum & Asas Etik BK", "Tabel Prosedur Langkah demi Langkah", "Diagram Alur Ringkas", "Indikator Mutu & Pengendalian", "Daftar Lampiran Formulir & Privasi"],
        // Opsi Khusus Administrasi Kepala Sekolah (18 fitur)
        ksJenisRkt: "RKT (1 Tahun)",
        ksFokusPrioritasRkt: ["Literasi & Numerasi", "Kualitas Pembelajaran", "Karakter & Iklim Aman"],
        ksSumberDana: "BOS Reguler",
        ksBagianKosp: "Dokumen Utuh (Ringkasan KSP)",
        ksFokusKosp: "Kurikulum Merdeka 2026",
        ksKomponenKosp: ["Analisis Konteks", "Visi, Misi & Tujuan", "Struktur Kurikulum / JP", "Projek P5 / Kokurikuler", "Mekanisme Evaluasi & Review"],
        ksJenisRkas: "Draf RKAS Tahunan",
        ksStandarSnp: ["Pembelajaran & Asesmen", "Pengembangan Profesi GTK", "Sarana & Prasarana"],
        ksTahapSupervisi: "Paket Lengkap (Pra–Obs–Pasca)",
        ksFokusSupervisi: "Deep Learning & Keterlibatan",
        ksSkalaPenilaian: "Skala 1–4 (Kurang–Sangat Baik)",
        ksUnitTendik: "Seluruh Tenaga Kependidikan",
        ksFokusTendik: ["Pelayanan Prima", "Ketertiban Arsip & Dapodik", "Disiplin & Kehadiran"],
        ksJenisPkg: "Rekapitulasi PKG / Kinerja GTK",
        ksPeriodeEvaluasi: "Semester Berjalan",
        ksKomponenPkg: ["Pedagogik & Praktik Kinerja", "Perilaku Kerja (BerAKHLAK)", "Kelengkapan Perangkat Ajar", "Pengembangan Kompetensi / PMM", "Rekomendasi Pembinaan"],
        ksJenisSk: "SK Pembagian Tugas Mengajar & Tugas Tambahan",
        ksKelengkapanSk: ["Konsideran Lengkap", "Diktum Penetapan", "Tabel Lampiran Tugas / JP", "Matriks Uraian Tugas", "Tembusan Dinas Pendidikan"],
        ksJenisSurat: "Surat Undangan Rapat Dinas / Dewan Guru",
        ksSifatSurat: "Biasa",
        ksKelengkapanSurat: ["Kop & Nomor Surat", "Lampiran Rundown / Daftar", "Kontak Konfirmasi TU", "Blok Tembusan"],
        ksJenisRapat: "Rapat Dinas Dewan Guru",
        ksFormatNotulen: "Lengkap (Notulen + RTL + Absensi)",
        ksKelengkapanNotulen: ["Identitas & Agenda", "Ringkasan Diskusi", "Keputusan Resmi", "Tabel Action Plan & PJ", "Template Daftar Hadir"],
        ksKelengkapanSop: ["Identitas & Nomor Dokumen", "Dasar Hukum & Tujuan", "Peran & Tanggung Jawab", "Tabel Langkah Prosedur", "Diagram Alur Ringkas", "Indikator Mutu & Evaluasi"],
        ksJenisPeraturan: "Tata Tertib Peserta Didik",
        ksPendekatanPeraturan: "Disiplin Positif / Restitusi",
        ksKelengkapanPeraturan: ["Hak & Kewajiban", "Larangan & Anti-Kekerasan", "Alur Pembinaan Bertahap", "Lembar Pernyataan / TTD"],
        ksJenisAkreditasi: "Evaluasi Diri Sekolah (EDS)",
        ksKomponenAkreditasi: "Semua Komponen (Utuh)",
        ksKelengkapanAkreditasi: ["Analisis Kekuatan & Kelemahan", "Matriks Bukti Fisik", "Skor Estimasi Mandiri", "Jadwal Pembenahan"],
        ksJenisKalender: "Kalender Pendidikan (1 Tahun)",
        ksCakupanKalender: "1 Tahun Ajaran Penuh",
        ksKelengkapanKalender: ["Hari Efektif & Libur", "Jadwal STS / SAS / Ujian", "Agenda P5 & Ekskul", "Rapat Dinas & Supervisi", "Pembagian Rapor"],
        ksJenisSarpras: "Rencana Pengadaan & Pemeliharaan",
        ksKategoriAset: "Seluruh Aset Sekolah",
        ksKelengkapanSarpras: ["Tabel Daftar Inventaris", "Status Kondisi (B/RR/RB)", "Estimasi Kebutuhan Perbaikan", "Jadwal Perawatan Berkala", "Blok Pengesahan"],
        ksJenisGtk: "Program Kombel / IHT Guru",
        ksFokusGtk: "Peningkatan Kompetensi Pedagogik",
        ksKelengkapanGtk: ["Analisis Keadaan GTK", "Matriks Kebutuhan / Jadwal", "Indikator Keberhasilan", "Blok Pengesahan"],
        ksJenisProposal: "Proposal Kegiatan + Contoh RAB",
        ksSkalaKegiatan: "Tingkat Sekolah",
        ksSertakanRab: "Ya, Contoh RAB Realistis",
        ksJenisMou: "Draf MoU / Nota Kesepahaman",
        ksMitra: "Komite Sekolah / Orang Tua",
        ksKelengkapanMou: ["Identitas Para Pihak", "Ruang Lingkup Kerja Sama", "Hak & Kewajiban", "Jangka Waktu & Evaluasi", "Tanda Tangan Kedua Pihak"],
        ksJenisPidato: "Upacara / Pembukaan Tahun Ajaran",
        ksGayaPidato: "Inspiratif & Hangat",
        ksDurasiPidato: "Standar (4–5 Menit)"
      },
      generating: false,
      celebrating: false,
      progressPct: 0,
      elapsedSec: 0,
      wordCount: 0,
      showLivePreview: false,
      activeModelLabel: "",
      outputMarkdown: "",
      savedDoc: null,
      pendingDoc: null,
      cloudSaveError: "",
      errorMsg: ""
    };
  }
  if (state.pendingAiFeature) {
    state.ai.selectedFeature = state.pendingAiFeature;
    if (state.pendingAiFeature === "SOAL") state.ai.category = "ASESMEN";
    state.pendingAiFeature = null;
  }
  return state.ai;
}

export function openAiConfigModal(state, onSaved = null) {
  if (state?.user?.role_code !== "ADMIN") {
    showToast("Pengaturan Kunci API Asisten AI hanya dapat diakses oleh Admin.", "error");
    return;
  }
  const cfg = getAiConfig(state);
  const isDeployKey = cfg.source === "deploy";
  const initialKeys = cfg.localConfigured ? cfg.apiKeys : cfg.cloudConfigured ? cfg.cloudKeys : [];
  const initialProxy = cfg.localConfigured ? cfg.proxyUrl : cfg.cloudConfigured ? cfg.cloudProxyUrl : "";
  const defaultCloudChecked = cfg.cloudConfigured || !cfg.localConfigured;
  const keyCount = Array.isArray(cfg.apiKeys) ? cfg.apiKeys.length : (cfg.apiKey ? 1 : 0);

  const upsertCloudSetting = async (apiKeysArr, proxyStr) => {
    const nowMs = Date.now();
    const payload = {
      GEMINI_API_KEY: apiKeysArr[0] || "",
      GEMINI_API_KEYS: apiKeysArr,
      AI_PROXY_URL: proxyStr,
      updatedBy: state.user?.full_name || "Admin",
      updatedAtMs: nowMs
    };
    await sb.upsert("dsaku_app_settings", {
      key: AI_CLOUD_SETTINGS_KEY,
      value: JSON.stringify(payload),
      updated_by: state.user?.full_name || "Admin",
      updated_at_ms: nowMs
    }, "key");
    const nextRows = Array.isArray(state.appSettings)
      ? state.appSettings.filter((s) => s.key !== AI_CLOUD_SETTINGS_KEY)
      : [];
    nextRows.push({
      key: AI_CLOUD_SETTINGS_KEY,
      value: JSON.stringify(payload),
      updated_by: state.user?.full_name || "Admin",
      updated_at_ms: nowMs
    });
    state.appSettings = nextRows;
    syncWebAiConfigFromSettings(state.appSettings);
  };

  openModal({
    title: "🔑 Pengaturan Kunci API Asisten AI (Khusus Admin)",
    bodyHtml: `
      <form id="ai-cfg-form" class="stack" style="gap:12px;">
        <div class="card-soft" style="font-size:12.5px;line-height:1.55;">
          <strong>Status Aktif Saat Ini:</strong>
          <div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:6px;">
            ${cfg.deployConfigured ? `<span class="pill pill-green">● GitHub Secrets Aktif</span>` : ""}
            ${cfg.cloudConfigured ? `<span class="pill pill-green">● Cloud Aktif (${cfg.cloudProxyUrl ? "Proxy AI" : `${cfg.cloudKeyCount} API Key`})</span>` : `<span class="pill pill-amber">● Cloud Belum Diatur</span>`}
            ${cfg.localConfigured ? `<span class="pill pill-primary">● Lokal Browser Admin</span>` : ""}
          </div>
          <ol style="margin:8px 0 0;padding-left:18px;">
            <li>Dapatkan kunci di <a href="https://aistudio.google.com/apikey" target="_blank" rel="noopener" style="color:var(--primary);font-weight:800;text-decoration:underline;">aistudio.google.com/apikey</a> → klik <strong>Create API Key</strong>.</li>
            <li>Centang <strong>Aktifkan untuk seluruh guru (sinkron Cloud)</strong> agar seluruh akun guru, Kepala Sekolah, dan BK di versi Web bisa langsung generate perangkat ajar tanpa muncul pesan <em>"belum diaktifkan oleh Admin"</em>.</li>
            <li>Untuk keamanan produksi terbaik, gunakan <strong>URL Proxy AI</strong> atau <strong>GitHub Repository Secrets → <code>GEMINI_API_KEY</code></strong>.</li>
          </ol>
        </div>
        <div class="field" style="margin:0;">
          <label>
            Daftar Gemini API Key (1 kunci per baris)
            ${isDeployKey
              ? `<span class="pill pill-green" style="margin-left:6px;">${keyCount} Kunci dari GitHub Secrets</span>`
              : keyCount > 0
                ? `<span class="pill pill-primary" style="margin-left:6px;">${keyCount} Kunci Aktif</span>`
                : ""}
          </label>
          <textarea class="input" rows="3" name="apiKey" id="ai-key-input" autocomplete="off" spellcheck="false" style="font-family:monospace;font-size:12px;" placeholder="${isDeployKey ? "Sudah aktif dari GitHub Secrets (isi untuk menimpa)" : "AQ... atau AIzaSy... (API Key utama)\nAQ... atau AIzaSy... (API Key cadangan 1)"}">${isDeployKey ? "" : esc(initialKeys.join("\n"))}</textarea>
          <div class="muted" style="font-size:11px;margin-top:4px;">Mendukung API Key Gemini terbaru berawalan <code>AQ.</code> maupun format lama <code>AIza...</code>.</div>
        </div>
        <div class="field" style="margin:0;">
          <label>URL Proxy AI (Opsional — paling aman untuk multi-pengguna Web)</label>
          <input class="input" name="proxyUrl" id="ai-proxy-input" autocomplete="off" placeholder="https://..." value="${isDeployKey ? "" : esc(initialProxy)}" />
        </div>
        <label style="display:flex;align-items:flex-start;gap:10px;padding:10px 12px;border-radius:12px;background:var(--surface-alt);border:1px solid var(--border);cursor:pointer;">
          <input type="checkbox" name="syncToCloud" id="ai-sync-cloud-chk" style="margin-top:3px;" ${defaultCloudChecked ? "checked" : ""} />
          <span style="font-size:12.5px;line-height:1.45;">
            <strong>Aktifkan untuk seluruh guru (sinkron ke Cloud Database)</strong><br />
            <span class="muted" style="font-size:11.5px;">Mengaktifkan layanan Asisten AI Web di semua browser &amp; akun guru yang sudah login. (Jika menggunakan API Key langsung, kunci akan terbaca oleh browser pengguna yang masuk; gunakan URL Proxy AI bila ingin kunci tetap tersembunyi.)</span>
          </span>
        </label>
        <div id="ai-cfg-test-result" style="display:none;font-size:12.5px;padding:9px 12px;border-radius:10px;"></div>
      </form>
    `,
    footerHtml: `
      ${cfg.cloudConfigured ? `<button type="button" class="btn btn-danger btn-sm" id="ai-cfg-clear-cloud">Hapus Cloud</button>` : ""}
      ${cfg.localConfigured ? `<button type="button" class="btn btn-outline btn-sm" id="ai-cfg-clear">Hapus Lokal</button>` : ""}
      <button type="button" class="btn btn-outline" id="ai-cfg-test-btn">🔌 Tes Koneksi</button>
      <button type="button" class="btn btn-outline" id="ai-cfg-cancel">Batal</button>
      <button type="submit" form="ai-cfg-form" class="btn btn-primary" id="ai-cfg-save-btn">💾 Simpan &amp; Aktifkan</button>
    `,
    onMount: ({ close }) => {
      document.getElementById("ai-cfg-cancel")?.addEventListener("click", close);
      document.getElementById("ai-cfg-test-btn")?.addEventListener("click", async () => {
        const resEl = document.getElementById("ai-cfg-test-result");
        const keyVal = document.getElementById("ai-key-input")?.value || "";
        const proxyVal = document.getElementById("ai-proxy-input")?.value || "";
        if (resEl) {
          resEl.style.display = "block";
          resEl.style.background = "var(--surface-alt)";
          resEl.style.color = "var(--text)";
          resEl.textContent = "⏳ Menguji koneksi ke layanan AI...";
        }
        try {
          const out = await testAiConnection(keyVal, proxyVal);
          if (resEl) {
            resEl.style.background = "rgba(16,185,129,0.12)";
            resEl.style.color = "#059669";
            resEl.textContent = `✅ ${out.detail}`;
          }
        } catch (err) {
          if (resEl) {
            resEl.style.background = "rgba(225,29,72,0.12)";
            resEl.style.color = "#BE123C";
            resEl.textContent = `❌ ${err.message || "Gagal terhubung ke layanan AI."}`;
          }
        }
      });
      document.getElementById("ai-cfg-clear")?.addEventListener("click", () => {
        saveAiConfigOverride("", "");
        showToast("Kunci AI lokal browser dihapus.", "info");
        close();
        if (onSaved) onSaved();
      });
      document.getElementById("ai-cfg-clear-cloud")?.addEventListener("click", async () => {
        try {
          await upsertCloudSetting([], "");
          showToast("Konfigurasi AI Cloud dinonaktifkan untuk akun guru.", "info");
          close();
          if (onSaved) onSaved();
        } catch (err) {
          showToast(`Gagal menghapus dari Cloud: ${err.message}`, "error");
        }
      });
      document.getElementById("ai-cfg-form")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        const rawKey = String(fd.get("apiKey") || "");
        const rawProxy = String(fd.get("proxyUrl") || "");
        const shouldSyncCloud = Boolean(document.getElementById("ai-sync-cloud-chk")?.checked);
        const saveBtn = document.getElementById("ai-cfg-save-btn");

        saveAiConfigOverride(rawKey, rawProxy);
        const localUpdated = getAiConfig(state);
        const parsedKeys = Array.from(new Set(
          rawKey.split(/[\r\n,;]+/).map((s) => s.trim().replace(/^GEMINI_API_KEY=/i, "").trim().replace(/^["']|["']$/g, "")).filter(Boolean)
        ));
        const cleanProxy = rawProxy.trim().replace(/^AI_PROXY_URL=/i, "").trim().replace(/^["']|["']$/g, "").replace(/\/+$/, "");

        if (shouldSyncCloud && (parsedKeys.length > 0 || cleanProxy)) {
          if (saveBtn) saveBtn.disabled = true;
          try {
            await upsertCloudSetting(parsedKeys, cleanProxy);
            showToast(
              cleanProxy
                ? "Asisten AI Web aktif di Cloud untuk seluruh guru (Proxy AI)!"
                : `Asisten AI Web aktif di Cloud untuk seluruh guru (${parsedKeys.length} API Key)!`,
              "success"
            );
          } catch (err) {
            showToast(`Tersimpan lokal, namun gagal sinkron ke Cloud: ${err.message}`, "error");
          } finally {
            if (saveBtn) saveBtn.disabled = false;
          }
        } else {
          showToast(
            localUpdated.configured
              ? `Pengaturan Asisten AI disimpan lokal (${localUpdated.apiKeys.length || 1} konfigurasi aktif)!`
              : "Pengaturan Asisten AI diperbarui.",
            localUpdated.configured ? "success" : "info"
          );
        }
        close();
        if (onSaved) onSaved();
      });
    }
  });
}

function renderQuotaCard(quota) {
  const pct = quota.isUnlimited ? 100 : Math.min(100, Math.round((quota.usedToday / Math.max(1, quota.dailyLimit)) * 100));
  const upgradeBtnHtml = (!quota.isUnlimited && !quota.isAdminExempt)
    ? `<button type="button" class="btn btn-primary btn-sm" data-ai-upgrade-btn="1" style="padding:4px 10px;font-size:11.5px;border-radius:999px;line-height:1.2;white-space:nowrap;${quota.isExhausted ? "background:#DC2626;" : ""}">🚀 Upgrade</button>`
    : "";
  return `
    <div class="card-soft" style="padding:12px 16px;">
      <div class="row-between" style="gap:10px;align-items:center;">
        <div style="min-width:0;flex:1;">
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
            <strong style="font-size:13.5px;line-height:1.25;">⚡ Kuota Generate AI Hari Ini</strong>
            ${upgradeBtnHtml}
          </div>
          <div class="muted" style="font-size:12px;margin-top:3px;">
            ${quota.isUnlimited
              ? "Akun Anda mendapatkan akses Tanpa Batas harian (kebijakan Admin)."
              : quota.isExhausted
                ? "Kuota harian Anda sudah habis. Akan aktif kembali besok pukul 00.00 WIB."
                : `Terpakai ${quota.usedToday} dari ${quota.dailyLimit} dokumen hari ini (sisa ${quota.remaining} dokumen).`}
          </div>
        </div>
        <span class="pill ${quota.isUnlimited ? "pill-green" : quota.isExhausted ? "pill-rose" : "pill-primary"}" style="flex-shrink:0;">
          ${quota.isUnlimited ? "∞ Tanpa Batas" : `${quota.usedToday}/${quota.dailyLimit} Dok`}
        </span>
      </div>
      ${!quota.isUnlimited ? `
        <div class="ai-quota-track" style="margin-top:9px;">
          <div class="ai-quota-fill ${quota.isExhausted ? "exhausted" : ""}" style="width:${pct}%;"></div>
        </div>
      ` : ""}
    </div>
  `;
}

function renderSpecificFieldsHtml(ai) {
  const o = ai.options;
  switch (ai.selectedFeature) {
    case "SOAL": {
      const kelengkapanList = [
        "Kop Naskah & Identitas Siswa",
        "Kisi-Kisi Soal",
        "Kunci Jawaban Terpisah",
        "Pembahasan & Rubrik Skor",
        "Kartu Soal"
      ];
      const activeKelengkapan = Array.isArray(o.kelengkapanSoal) ? o.kelengkapanSoal : kelengkapanList.slice(0, 4);
      const isUhPreset = /Ulangan Harian/i.test(o.jenisAsesmen || "") && Number(o.jumlahSoal) === 15;
      const isStsPreset = /STS|PTS/i.test(o.jenisAsesmen || "") && Number(o.jumlahSoal) === 25;
      const isSasPreset = /SAS|PAS/i.test(o.jenisAsesmen || "") && Number(o.jumlahSoal) === 35;
      return `
        <div class="field">
          <label>⚡ Paket Ujian Cepat 1-Klik (Siap Fotokopi)</label>
          <div class="chip-bar">
            <button type="button" class="chip ${isUhPreset ? "active" : ""}" data-ai-soal-preset="UH">UH Cepat • 15 Soal (60m)</button>
            <button type="button" class="chip ${isStsPreset ? "active" : ""}" data-ai-soal-preset="STS">STS / PTS • 25 Soal (90m)</button>
            <button type="button" class="chip ${isSasPreset ? "active" : ""}" data-ai-soal-preset="SAS">SAS / PAS • 35 Soal (120m)</button>
          </div>
        </div>
        <div class="grid-3">
          <div class="field">
            <label>Jenis Asesmen / Ujian</label>
            <select class="select" data-ai-opt="jenisAsesmen">
              ${["Sumatif Lingkup Materi / Ulangan Harian", "Sumatif Tengah Semester (STS / PTS)", "Sumatif Akhir Semester (SAS / PAS)", "Asesmen Diagnostik Awal", "Asesmen AKM (Literasi & Numerasi)", "Latihan Pengayaan / HOTS"].map((v) => `<option value="${esc(v)}" ${o.jenisAsesmen === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Total Jumlah Soal</label>
            <select class="select" data-ai-opt="jumlahSoal">
              ${[5, 10, 15, 20, 25, 30, 35, 40].map((n) => `<option value="${n}" ${Number(o.jumlahSoal) === n ? "selected" : ""}>${n} Butir Soal</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Durasi Pengerjaan Ujian</label>
            <select class="select" data-ai-opt="durasiUjian">
              ${["45 Menit", "60 Menit", "90 Menit", "120 Menit"].map((v) => `<option value="${esc(v)}" ${(o.durasiUjian || "90 Menit") === v ? "selected" : ""}>⏱ ${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="grid-2">
          <div class="field">
            <label>Jumlah Opsi Pilihan Ganda</label>
            <select class="select" data-ai-opt="jumlahOpsiPg">
              ${["3 Opsi (A–C)", "4 Opsi (A–D)", "5 Opsi (A–E)"].map((v) => `<option value="${esc(v)}" ${(o.jumlahOpsiPg || "4 Opsi (A–D)") === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Tingkat Kesulitan & Kognitif</label>
            <select class="select" data-ai-opt="tingkatKesulitan">
              ${["Campuran Proporsional (LOTS–HOTS)", "Dasar / Pemahaman (LOTS–MOTS)", "Penalaran Tinggi (Dominan HOTS)"].map((v) => `<option value="${esc(v)}" ${o.tingkatKesulitan === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="field">
          <label>Bentuk Soal (Pilih satu atau lebih)</label>
          <div class="chip-bar">
            ${["Pilihan Ganda (PG)", "PG Kompleks", "Isian Singkat", "Uraian / Esai", "Benar / Salah", "Menjodohkan"].map((b) => `
              <button type="button" class="chip ${(o.bentukSoal || []).includes(b) ? "active" : ""}" data-ai-toggle-bentuk="${esc(b)}">${esc(b)}</button>
            `).join("")}
          </div>
        </div>
        <div class="field">
          <label>Kelengkapan Paket Ujian Siap Cetak</label>
          <div class="chip-bar">
            ${kelengkapanList.map((k) => `
              <button type="button" class="chip ${activeKelengkapan.includes(k) ? "active" : ""}" data-ai-toggle-kelengkapan="${esc(k)}">${esc(k)}</button>
            `).join("")}
            <button type="button" class="chip ${o.pisahkanKunciJawaban !== false ? "active" : ""}" id="ai-toggle-pisahkan-kunci">
              ${o.pisahkanKunciJawaban !== false ? "✓ Kunci Dipisah di Akhir (Khusus Guru)" : "Kunci Digabung di Akhir"}
            </button>
          </div>
        </div>
      `;
    }
    case "LKPD":
      return `
        <div class="grid-2">
          <div class="field">
            <label>Format Pengerjaan</label>
            <select class="select" data-ai-opt="formatLkpd">
              ${["Kelompok / Kolaboratif", "Individu / Mandiri", "Berpasangan (Think-Pair-Share)"].map((v) => `<option value="${esc(v)}" ${o.formatLkpd === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Jenis Aktivitas</label>
            <select class="select" data-ai-opt="jenisAktivitasLkpd">
              ${["Eksperimen / Eksplorasi Kontekstual", "Studi Kasus & Diskusi Masalah", "Observasi Lingkungan Sekolah", "Proyek Kreatif Mini"].map((v) => `<option value="${esc(v)}" ${o.jenisAktivitasLkpd === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
      `;
    case "RPP":
      return `
        <div class="field">
          <label>Fokus Strategi Utama RPP</label>
          <select class="select" data-ai-opt="fokusStrategiRpp">
            ${["Pembelajaran Mendalam (Deep Learning)", "Pembelajaran Berdiferensiasi (Konten, Proses, Produk)", "Literasi & Numerasi Kontekstual", "Penguatan Penalaran Kritis (HOTS)"].map((v) => `<option value="${esc(v)}" ${o.fokusStrategiRpp === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
          </select>
        </div>
      `;
    case "PROTA":
    case "PROSEM":
    case "ATP":
      return `
        <div class="grid-2">
          <div class="field">
            <label>Beban Jam Pelajaran</label>
            <select class="select" data-ai-opt="jpPerMinggu">
              ${["2 JP / Minggu", "3 JP / Minggu", "4 JP / Minggu", "5 JP / Minggu", "6 JP / Minggu"].map((v) => `<option value="${esc(v)}" ${o.jpPerMinggu === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>${ai.selectedFeature === "PROTA" ? "Minggu Efektif Setahun" : "Minggu Efektif Semester"}</label>
            <select class="select" data-ai-opt="${ai.selectedFeature === "PROTA" ? "mingguEfektifTahunan" : "mingguEfektifSemester"}">
              ${(ai.selectedFeature === "PROTA"
                ? ["34 Minggu Efektif", "36 Minggu Efektif", "38 Minggu Efektif"]
                : ["16 Minggu Efektif", "18 Minggu Efektif", "20 Minggu Efektif"]).map((v) => {
                  const cur = ai.selectedFeature === "PROTA" ? o.mingguEfektifTahunan : o.mingguEfektifSemester;
                  return `<option value="${esc(v)}" ${cur === v ? "selected" : ""}>${esc(v)}</option>`;
                }).join("")}
            </select>
          </div>
        </div>
      `;
    case "MODUL_P5":
      return `
        <div class="grid-2">
          <div class="field">
            <label>Tema Projek P5 / Kokurikuler</label>
            <select class="select" data-ai-opt="temaP5">
              ${["Gaya Hidup Berkelanjutan", "Kearifan Lokal", "Bhinneka Tunggal Ika", "Bangunlah Jiwa dan Raganya", "Kewirausahaan", "Rekayasa dan Teknologi"].map((v) => `<option value="${esc(v)}" ${o.temaP5 === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Produk / Aksi Nyata Akhir</label>
            <select class="select" data-ai-opt="produkP5">
              ${["Pameran Karya / Kampanye Aksi Nyata", "Produk Daur Ulang / Kerajinan", "Pentas Seni & Budaya Lokal", "Bazar Kewirausahaan Siswa"].map((v) => `<option value="${esc(v)}" ${o.produkP5 === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
      `;
    case "KKTP":
      return `
        <div class="grid-2">
          <div class="field">
            <label>Pendekatan KKTP</label>
            <select class="select" data-ai-opt="pendekatanKktp">
              ${["Rubrik Penilaian (4 Level)", "Deskripsi Kriteria (Memadai / Belum)", "Interval Nilai (0–100)"].map((v) => `<option value="${esc(v)}" ${o.pendekatanKktp === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Batas Ketuntasan</label>
            <select class="select" data-ai-opt="batasTuntasKktp">
              ${["Minimal 70% (Layak)", "Minimal 75% (Cakap)", "Minimal 80% (Sangat Cakap)"].map((v) => `<option value="${esc(v)}" ${o.batasTuntasKktp === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
      `;
    case "RUBRIK_ASESMEN":
      return `
        <div class="grid-2">
          <div class="field">
            <label>Jenis Instrumen</label>
            <select class="select" data-ai-opt="jenisRubrik">
              ${["Penilaian Praktik / Unjuk Kerja", "Penilaian Proyek & Produk", "Penilaian Presentasi & Diskusi", "Observasi Sikap & Profil Pelajar Pancasila"].map((v) => `<option value="${esc(v)}" ${o.jenisRubrik === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Skala Penilaian</label>
            <select class="select" data-ai-opt="skalaRubrik">
              ${["Skala 1–4 (Perlu Bimbingan s.d. Sangat Baik)", "Skala 1–3 (Kurang, Cukup, Baik)", "Persentase / Skor 0–100"].map((v) => `<option value="${esc(v)}" ${o.skalaRubrik === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
      `;
    case "DESKRIPSI_RAPOR":
      return `
        <div class="grid-2">
          <div class="field">
            <label>Gaya Bahasa Rapor</label>
            <select class="select" data-ai-opt="gayaBahasaRapor">
              ${["Formal, Positif & Memotivasi (Standar e-Rapor)", "Ringkas & Padat (≤ 250 Karakter)", "Hangat & Komunikatif untuk Orang Tua"].map((v) => `<option value="${esc(v)}" ${o.gayaBahasaRapor === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Jumlah Variasi per Kategori</label>
            <select class="select" data-ai-opt="variasiRapor">
              ${["2 Variasi per Kategori", "3 Variasi per Kategori", "5 Variasi per Kategori"].map((v) => `<option value="${esc(v)}" ${o.variasiRapor === v ? "selected" : ""}>${esc(v)}</option>`).join("")}
            </select>
          </div>
        </div>
      `;
    default:
      return "";
  }
}

const BK_ALOKASI_LIST = ["1 JP (40–45 Menit)", "2 JP (80–90 Menit)", "1 Sesi (30–45 Menit)", "1 Pertemuan (60 Menit)"];
const BK_FUNGSI_LIST = ["Pemahaman & Pencegahan", "Pengembangan & Pemeliharaan", "Pengentasan / Pemecahan Masalah", "Advokasi & Penyaluran"];
const BK_METODE_LIST = ["Diskusi Kelompok & Curah Pendapat", "Ceramah Interaktif & Studi Kasus", "Role Playing / Sosiodrama", "Permainan Edukatif & Refleksi"];
const BK_FORMAT_KEL_LIST = ["Bimbingan Kelompok (8–12 Siswa)", "Layanan Kelas Besar (2+ Kelas)", "Lintas Kelas / Angkatan"];
const BK_PENDEKATAN_LIST = ["SFBC (Solusi Singkat)", "CBT (Kognitif Perilaku)", "Person-Centered (Empatik)", "Konseling Realitas (WDEP)", "Behavior (Kontrak Perilaku)"];
const BK_URGENSI_LIST = ["Ringan (Preventif)", "Sedang (Perlu Pendampingan)", "Prioritas / Perlu Rujukan"];
const BK_RUJUKAN_LIST = ["Inisiatif Siswa Sendiri", "Rujukan Wali Kelas", "Rujukan Guru Mapel", "Laporan Orang Tua / Wali", "Temuan / Observasi Guru BK"];
const BK_ANGGOTA_LIST = ["4–6 Siswa", "6–8 Siswa", "8–10 Siswa"];
const BK_TARGET_KONSELING_LIST = ["RPL & Catatan Konseling", "Lembar Kontrak Perilaku", "Panduan Pertanyaan Empatik", "Jadwal Tindak Lanjut"];
const BK_INSTRUMEN_ASESMEN_LIST = ["AKPD (Angket Kebutuhan Peserta Didik)", "DCM (Daftar Cek Masalah)", "Sosiometri Teman Sebaya", "Skala Sikap / Psikologis"];
const BK_SKALA_LIST = ["Ya / Tidak", "Skala Likert 1–4", "Skala Likert 1–5"];
const BK_KELENGKAPAN_ASESMEN_LIST = ["Petunjuk Siswa & Kerahasiaan", "Tabel Rekap Persentase", "Prioritas Topik RPL Klasikal"];
const BK_FOKUS_PEMINATAN_LIST = ["Mapel Pilihan SMA", "Studi Lanjut PTN (SNBP/SNBT) & Karier", "Perbandingan SMA vs SMK", "Minat Bakat (Holland / RIASEC)", "Studi Lanjut & Karier Masa Depan"];
const BK_PIHAK_LIST = ["Peserta Didik", "Orang Tua / Wali", "Wali Kelas", "Guru Mapel Terkait"];
const BK_OUTPUT_PEMINATAN_LIST = ["Panduan Pemetaan Rumpun", "Angket Minat Singkat", "Peta Jalan Karier Siswa"];
const BK_CAKUPAN_PROGRAM_LIST = ["PROTA & PROSEM (1 Tahun)", "PROTA Saja (Tahunan)", "PROSEM Ganjil", "PROSEM Genap"];
const BK_KOMPONEN_LIST = ["Layanan Dasar", "Layanan Responsif", "Perencanaan Individual", "Dukungan Sistem"];
const BK_FORMAT_MATERI_LIST = ["Handout & Ringkasan Siswa", "Kerangka Slide Presentasi", "Cerita & Studi Kasus Diskusi", "Poin Poster / Infografis"];
const BK_GAYA_MATERI_LIST = ["Ramah & Santai", "Inspiratif & Memotivasi", "Formal & Edukatif"];
const BK_FOKUS_LKPD_LIST = ["Lengkap (LKPD + Ice Breaking)", "Khusus LKPD Layanan BK", "Khusus Kumpulan Ice Breaking"];
const BK_TUJUAN_DINAMIKA_LIST = ["Pencair Suasana / Energizer", "Kerja Sama & Kekompakan Tim", "Refleksi Emosi & Empati", "Fokus & Konsentrasi Belajar"];
const BK_JENIS_JURNAL_LIST = ["Lengkap (Jurnal + Agenda Kerja)", "Jurnal Harian Layanan BK", "Agenda Kerja Mingguan / Bulanan", "Buku Log Layanan Responsif"];
const BK_PERIODE_LIST = ["Mingguan", "Bulanan", "Triwulanan", "1 Semester Penuh"];
const BK_ALASAN_HV_LIST = ["Kehadiran Rendah / Membolos", "Penurunan Prestasi Belajar", "Permasalahan Perilaku / Sosial", "Pendampingan Keluarga & Khusus"];
const BK_PAKET_HV_LIST = ["Surat Pemberitahuan Kunjungan", "Panduan Wawancara Ortu", "Laporan Hasil Home Visit", "Surat Kesepakatan Bersama"];
const BK_LOKASI_ANEKDOT_LIST = ["Dalam Kelas", "Lingkungan Sekolah / Kantin", "Ruang BK", "Kegiatan Ekskul / Upacara"];
const BK_FOKUS_ANEKDOT_LIST = ["Disiplin & Tata Tertib", "Interaksi Sosial / Teman Sebaya", "Emosi & Pengelolaan Diri", "Motivasi & Tugas Belajar"];
const BK_JENIS_SURAT_LIST = ["Paket Lengkap (3 Jenis Surat)", "Surat Panggilan Orang Tua / Wali", "Surat Alih Tangan Kasus (Referral)", "Undangan & BA Konferensi Kasus", "Surat Kesepakatan Pendampingan"];
const BK_SIFAT_SURAT_LIST = ["Biasa / Undangan Kolaborasi", "Penting / Segera", "Rahasia / Terbatas"];
const BK_SASARAN_UCA_LIST = ["Bimbingan Klasikal", "Bimbingan Kelompok / Kelas Besar", "Konseling Individu", "Konseling Kelompok"];
const BK_JENIS_UCA_LIST = ["Evaluasi Proses + Hasil (UCA)", "Khusus Evaluasi Hasil (UCA)", "Khusus Evaluasi Proses (Observasi)"];
const BK_KELENGKAPAN_UCA_LIST = ["Skala & Kisi Penskoran", "Pertanyaan Refleksi Siswa", "Tabel Rekapitulasi Kelas"];
const BK_FORMAT_LAPORAN_LIST = ["Naratif + Tabel Statistik Layanan", "Ringkasan Eksekutif Kepala Sekolah", "Evaluasi Capaian & RTL Berikutnya"];
const BK_KELENGKAPAN_SOP_LIST = ["Dasar Hukum & Asas Etik BK", "Tabel Prosedur Langkah demi Langkah", "Diagram Alur Ringkas", "Indikator Mutu & Pengendalian", "Daftar Lampiran Formulir & Privasi"];

function renderBkSelectField(label, optKey, list, currentVal) {
  return `
    <div class="field" style="margin:0;">
      <label>${esc(label)}</label>
      <select class="select" data-ai-opt="${esc(optKey)}">
        ${list.map((v) => `<option value="${esc(v)}" ${String(currentVal) === String(v) ? "selected" : ""}>${esc(v)}</option>`).join("")}
      </select>
    </div>
  `;
}

function renderBkMultiChips(label, optKey, list, currentArr) {
  const active = Array.isArray(currentArr) ? currentArr : [];
  return `
    <div class="field" style="margin:0;">
      <label>${esc(label)}</label>
      <div class="chip-bar">
        ${list.map((item) => `
          <button type="button" class="chip ${active.includes(item) ? "active" : ""}" data-ai-bk-toggle="${esc(optKey)}" data-ai-bk-val="${esc(item)}">${esc(item)}</button>
        `).join("")}
      </div>
    </div>
  `;
}

function renderBkSpecificFieldsHtml(ai) {
  const o = ai.options;
  switch (ai.selectedFeature) {
    case "BK_RPL_KLASIKAL":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Alokasi Waktu Layanan", "bkAlokasiLayanan", BK_ALOKASI_LIST, o.bkAlokasiLayanan)}
          ${renderBkSelectField("Fungsi Layanan BK", "bkFungsiLayanan", BK_FUNGSI_LIST, o.bkFungsiLayanan)}
          ${renderBkSelectField("Metode & Teknik Utama", "bkMetodeLayanan", BK_METODE_LIST, o.bkMetodeLayanan)}
        </div>
        ${renderBkMultiChips("Instrumen Evaluasi yang Disertakan", "bkKelengkapanEvaluasiUca", BK_KELENGKAPAN_UCA_LIST, o.bkKelengkapanEvaluasiUca)}
      `;
    case "BK_BIMBINGAN_KELOMPOK":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Format & Skala Peserta", "bkFormatKelompok", BK_FORMAT_KEL_LIST, o.bkFormatKelompok)}
          ${renderBkSelectField("Alokasi Waktu", "bkAlokasiLayanan", BK_ALOKASI_LIST, o.bkAlokasiLayanan)}
        </div>
        <div class="grid-2">
          ${renderBkSelectField("Teknik Dinamika Kelompok", "bkMetodeLayanan", BK_METODE_LIST, o.bkMetodeLayanan)}
          ${renderBkSelectField("Fungsi Layanan", "bkFungsiLayanan", BK_FUNGSI_LIST, o.bkFungsiLayanan)}
        </div>
      `;
    case "BK_KONSELING_INDIVIDU":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Pendekatan / Teknik Konseling", "bkPendekatanKonseling", BK_PENDEKATAN_LIST, o.bkPendekatanKonseling)}
          ${renderBkSelectField("Urgensi / Prioritas Kasus", "bkUrgensiKasus", BK_URGENSI_LIST, o.bkUrgensiKasus)}
        </div>
        <div class="grid-2">
          ${renderBkSelectField("Sumber Rujukan Konseli", "bkSumberRujukan", BK_RUJUKAN_LIST, o.bkSumberRujukan)}
          ${renderBkSelectField("Durasi Sesi", "bkAlokasiLayanan", BK_ALOKASI_LIST, o.bkAlokasiLayanan)}
        </div>
        ${renderBkMultiChips("Kelengkapan Dokumen Konseling", "bkTargetDokumenKonseling", BK_TARGET_KONSELING_LIST, o.bkTargetDokumenKonseling)}
      `;
    case "BK_KONSELING_KELOMPOK":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jumlah Anggota Kelompok", "bkJumlahAnggotaKelompok", BK_ANGGOTA_LIST, o.bkJumlahAnggotaKelompok)}
          ${renderBkSelectField("Pendekatan Konseling", "bkPendekatanKonseling", BK_PENDEKATAN_LIST, o.bkPendekatanKonseling)}
        </div>
        <div class="grid-2">
          ${renderBkSelectField("Teknik Intervensi", "bkMetodeLayanan", BK_METODE_LIST, o.bkMetodeLayanan)}
          ${renderBkSelectField("Durasi Sesi", "bkAlokasiLayanan", BK_ALOKASI_LIST, o.bkAlokasiLayanan)}
        </div>
      `;
    case "BK_AKPD_ASESMEN":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Jenis Instrumen Asesmen", "bkJenisInstrumenAsesmen", BK_INSTRUMEN_ASESMEN_LIST, o.bkJenisInstrumenAsesmen)}
          <div class="field" style="margin:0;">
            <label>Jumlah Butir Pernyataan</label>
            <select class="select" data-ai-opt="bkJumlahButirAsesmen">
              ${[15, 20, 25, 30, 40].map((n) => `<option value="${n}" ${Number(o.bkJumlahButirAsesmen) === n ? "selected" : ""}>${n} Butir</option>`).join("")}
            </select>
          </div>
          ${renderBkSelectField("Format Skala Jawaban", "bkSkalaAsesmen", BK_SKALA_LIST, o.bkSkalaAsesmen)}
        </div>
        ${renderBkMultiChips("Kelengkapan Instrumen", "bkKelengkapanAsesmen", BK_KELENGKAPAN_ASESMEN_LIST, o.bkKelengkapanAsesmen)}
      `;
    case "BK_PEMINATAN_KARIER":
      return `
        ${renderBkSelectField("Fokus Peminatan & Karier", "bkFokusPeminatan", BK_FOKUS_PEMINATAN_LIST, o.bkFokusPeminatan)}
        ${renderBkMultiChips("Pihak yang Dilibatkan", "bkPihakTerlibat", BK_PIHAK_LIST, o.bkPihakTerlibat)}
        ${renderBkMultiChips("Output Dokumen Peminatan", "bkOutputPeminatan", BK_OUTPUT_PEMINATAN_LIST, o.bkOutputPeminatan)}
      `;
    case "BK_PROTA_PROSEM":
      return `
        ${renderBkSelectField("Cakupan Program BK", "bkCakupanProgram", BK_CAKUPAN_PROGRAM_LIST, o.bkCakupanProgram)}
        ${renderBkMultiChips("Komponen Layanan BK", "bkKomponenLayanan", BK_KOMPONEN_LIST, o.bkKomponenLayanan)}
      `;
    case "BK_MATERI_LAYANAN":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Format Materi / Media BK", "bkFormatMateri", BK_FORMAT_MATERI_LIST, o.bkFormatMateri)}
          ${renderBkSelectField("Gaya Bahasa Penyampaian", "bkGayaMateri", BK_GAYA_MATERI_LIST, o.bkGayaMateri)}
          ${renderBkSelectField("Alokasi Sesi", "bkAlokasiLayanan", BK_ALOKASI_LIST, o.bkAlokasiLayanan)}
        </div>
      `;
    case "BK_LKPD_ICE_BREAKING":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Isi Paket yang Dibuat", "bkFokusLkpdIce", BK_FOKUS_LKPD_LIST, o.bkFokusLkpdIce)}
          ${renderBkSelectField("Format Pengerjaan LKPD", "formatLkpd", ["Kelompok (3–5 Siswa)", "Berpasangan (2 Siswa)", "Individu / Mandiri"], o.formatLkpd)}
        </div>
        <div class="grid-2">
          <div class="field" style="margin:0;">
            <label>Jumlah Permainan Ice Breaking</label>
            <select class="select" data-ai-opt="bkJumlahIceBreaking">
              ${[3, 5, 7].map((n) => `<option value="${n}" ${Number(o.bkJumlahIceBreaking) === n ? "selected" : ""}>${n} Permainan</option>`).join("")}
            </select>
          </div>
          ${renderBkSelectField("Tujuan Dinamika Kelas", "bkTujuanDinamika", BK_TUJUAN_DINAMIKA_LIST, o.bkTujuanDinamika)}
        </div>
      `;
    case "BK_JURNAL_AGENDA":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Pencatatan BK", "bkJenisJurnal", BK_JENIS_JURNAL_LIST, o.bkJenisJurnal)}
          ${renderBkSelectField("Periode Rekapitulasi", "bkPeriodeRekap", BK_PERIODE_LIST, o.bkPeriodeRekap)}
        </div>
        ${renderBkMultiChips("Komponen Layanan yang Dicatat", "bkKomponenLayanan", BK_KOMPONEN_LIST, o.bkKomponenLayanan)}
      `;
    case "BK_HOME_VISIT":
      return `
        ${renderBkSelectField("Alasan / Fokus Kunjungan Rumah", "bkAlasanHomeVisit", BK_ALASAN_HV_LIST, o.bkAlasanHomeVisit)}
        ${renderBkMultiChips("Paket Dokumen yang Disertakan", "bkPaketHomeVisit", BK_PAKET_HV_LIST, o.bkPaketHomeVisit)}
        ${renderBkMultiChips("Pihak yang Terlibat / Hadir", "bkPihakTerlibat", BK_PIHAK_LIST, o.bkPihakTerlibat)}
      `;
    case "BK_CATATAN_ANEKDOT":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Lokasi / Konteks Observasi", "bkLokasiAnekdot", BK_LOKASI_ANEKDOT_LIST, o.bkLokasiAnekdot)}
          ${renderBkSelectField("Fokus Perilaku Teramati", "bkFokusPerilakuAnekdot", BK_FOKUS_ANEKDOT_LIST, o.bkFokusPerilakuAnekdot)}
          ${renderBkSelectField("Periode Pemantauan", "bkPeriodeRekap", BK_PERIODE_LIST, o.bkPeriodeRekap)}
        </div>
      `;
    case "BK_ADMINISTRASI_SURAT":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Surat Resmi BK", "bkJenisSurat", BK_JENIS_SURAT_LIST, o.bkJenisSurat)}
          ${renderBkSelectField("Sifat Surat", "bkSifatSurat", BK_SIFAT_SURAT_LIST, o.bkSifatSurat)}
        </div>
        ${renderBkMultiChips("Pihak Tujuan / Terlibat", "bkPihakTerlibat", BK_PIHAK_LIST, o.bkPihakTerlibat)}
      `;
    case "BK_EVALUASI_UCA":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Sasaran Layanan", "bkSasaranEvaluasiUca", BK_SASARAN_UCA_LIST, o.bkSasaranEvaluasiUca)}
          ${renderBkSelectField("Jenis Evaluasi", "bkJenisEvaluasiUca", BK_JENIS_UCA_LIST, o.bkJenisEvaluasiUca)}
          ${renderBkSelectField("Skala Penilaian", "bkSkalaAsesmen", BK_SKALA_LIST, o.bkSkalaAsesmen)}
        </div>
        ${renderBkMultiChips("Kelengkapan Instrumen UCA", "bkKelengkapanEvaluasiUca", BK_KELENGKAPAN_UCA_LIST, o.bkKelengkapanEvaluasiUca)}
      `;
    case "BK_LAPORAN_LAYANAN":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Periode Laporan", "bkPeriodeRekap", BK_PERIODE_LIST, o.bkPeriodeRekap)}
          ${renderBkSelectField("Format Penyajian Laporan", "bkFormatLaporan", BK_FORMAT_LAPORAN_LIST, o.bkFormatLaporan)}
        </div>
        ${renderBkMultiChips("Komponen Layanan yang Dilaporkan", "bkKomponenLayanan", BK_KOMPONEN_LIST, o.bkKomponenLayanan)}
      `;
    case "BK_SOP":
      return `
        ${renderBkMultiChips("Pihak Terkait dalam SOP", "bkPihakTerlibat", BK_PIHAK_LIST, o.bkPihakTerlibat)}
        ${renderBkMultiChips("Komponen Kelengkapan Dokumen SOP", "bkKelengkapanSop", BK_KELENGKAPAN_SOP_LIST, o.bkKelengkapanSop)}
      `;
    default:
      return "";
  }
}

// --- Opsi & Form Khusus 18 Fitur Kepala Sekolah ---
const KS_JENIS_RKT_LIST = ["RKT (1 Tahun)", "RKJM (4 Tahun)", "Analisis Rapor Pendidikan & PBD"];
const KS_FOKUS_RKT_LIST = ["Literasi & Numerasi", "Kualitas Pembelajaran", "Karakter & Iklim Aman", "Digitalisasi & Kompetensi GTK", "Sarana & Prasarana"];
const KS_SUMBER_DANA_LIST = ["BOS Reguler", "BOS Kinerja / BOSP", "Komite / Swadaya", "APBD / Dana Hibah"];
const KS_BAGIAN_KOSP_LIST = ["Dokumen Utuh (Ringkasan KSP)", "Bab I Karakteristik & Visi-Misi", "Pengorganisasian Intrakurikuler & P5", "Perencanaan & Prinsip Asesmen", "Kalender & Pendampingan GTK"];
const KS_FOKUS_KOSP_LIST = ["Kurikulum Merdeka 2026", "Integrasi Deep Learning", "Sekolah Ramah Anak / Adiwiyata", "Penguatan Literasi-Numerasi"];
const KS_KOMP_KOSP_LIST = ["Analisis Konteks", "Visi, Misi & Tujuan", "Struktur Kurikulum / JP", "Projek P5 / Kokurikuler", "Mekanisme Evaluasi & Review"];
const KS_JENIS_RKAS_LIST = ["Draf RKAS Tahunan", "Alokasi & Prioritas BOSP", "Laporan Realisasi / Rekap BOS", "Berita Acara Pemeriksaan Kas"];
const KS_STANDAR_SNP_LIST = ["Pengembangan Perpustakaan", "Pembelajaran & Asesmen", "Pengembangan Profesi GTK", "Sarana & Prasarana", "Administrasi & Daya Jasa"];
const KS_TAHAP_SUP_LIST = ["Paket Lengkap (Pra–Obs–Pasca)", "Instrumen Pra-Observasi", "Rubrik Observasi Kelas", "Panduan Coaching Pasca-Observasi", "Jadwal Supervisi Semester"];
const KS_FOKUS_SUP_LIST = ["Deep Learning & Keterlibatan", "Pembelajaran Berdiferensiasi", "Asesmen Formatif & Umpan Balik", "Pengelolaan Kelas & Disiplin Positif", "Integrasi Media / TIK"];
const KS_SKALA_LIST = ["Skala 1–4 (Kurang–Sangat Baik)", "Ceklis Ya / Tidak + Catatan", "Rubrik Kualitatif Deskriptif"];
const KS_UNIT_TENDIK_LIST = ["Seluruh Tenaga Kependidikan", "Tata Usaha & Administrasi", "Perpustakaan Sekolah", "Laboratorium / Teknis", "Keamanan & Kebersihan"];
const KS_FOKUS_TENDIK_LIST = ["Pelayanan Prima", "Ketertiban Arsip & Dapodik", "Kebersihan & K3 Sekolah", "Disiplin & Kehadiran", "Pengelolaan Aset / Sarpras"];
const KS_JENIS_PKG_LIST = ["Rekapitulasi PKG / Kinerja GTK", "SKP & Ekspektasi Kinerja Guru", "Rencana Tindak Lanjut & PKB", "Laporan Capaian Kinerja Sekolah"];
const KS_PERIODE_EVAL_LIST = ["Semester Berjalan", "Triwulanan", "Tahunan"];
const KS_KOMP_PKG_LIST = ["Pedagogik & Praktik Kinerja", "Perilaku Kerja (BerAKHLAK)", "Kelengkapan Perangkat Ajar", "Pengembangan Kompetensi / PMM", "Rekomendasi Pembinaan"];
const KS_JENIS_SK_LIST = [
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
];
const KS_KOMP_SK_LIST = ["Konsideran Lengkap", "Diktum Penetapan", "Tabel Lampiran Tugas / JP", "Matriks Uraian Tugas", "Tembusan Dinas Pendidikan", "Lembar Kesediaan / Pernyataan"];
const KS_JENIS_SURAT_LIST = [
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
];
const KS_SIFAT_SURAT_LIST = ["Biasa", "Penting / Segera", "Rahasia / Terbatas"];
const KS_KOMP_SURAT_LIST = ["Kop & Nomor Surat", "Lampiran Rundown / Daftar", "Kontak Konfirmasi TU", "Blok Tembusan", "Kolom Balasan / Tanda Terima"];
const KS_JENIS_RAPAT_LIST = ["Rapat Dinas Dewan Guru", "Rapat Kenaikan / Kelulusan", "Rapat Kerja Awal Tahun / KSP", "Rapat Komite & Wali Murid", "Rapat Evaluasi Bulanan / P5", "Rapat Koordinasi Kasus / TPPK"];
const KS_FORMAT_NOTULEN_LIST = ["Lengkap (Notulen + RTL + Absensi)", "Notulen Resmi & Keputusan", "Ringkasan Eksekutif & RTL"];
const KS_KOMP_NOTULEN_LIST = ["Identitas & Agenda", "Ringkasan Diskusi", "Keputusan Resmi", "Tabel Action Plan & PJ", "Template Daftar Hadir"];
const KS_KOMP_SOP_LIST = ["Identitas & Nomor Dokumen", "Dasar Hukum & Tujuan", "Peran & Tanggung Jawab", "Tabel Langkah Prosedur", "Diagram Alur Ringkas", "Indikator Mutu & Evaluasi"];
const KS_JENIS_PERATURAN_LIST = ["Tata Tertib Peserta Didik", "Kode Etik & Disiplin Guru/Tendik", "Pakta Integritas GTK / Ujian", "Kesepakatan Sekolah Ramah Anak", "Pedoman Disiplin Positif"];
const KS_PENDEKATAN_PER_LIST = ["Disiplin Positif / Restitusi", "Regulatif & Persuasif", "Poin Penghargaan & Pembinaan"];
const KS_KOMP_PER_LIST = ["Hak & Kewajiban", "Larangan & Anti-Kekerasan", "Alur Pembinaan Bertahap", "Lembar Pernyataan / TTD"];
const KS_JENIS_AKR_LIST = ["Evaluasi Diri Sekolah (EDS)", "Pemetaan Bukti Fisik Akreditasi", "Rencana Tindak Lanjut Mutu", "Profil Mutu & Capaian SNP"];
const KS_KOMP_AKR_UTAMA_LIST = ["Semua Komponen (Utuh)", "Mutu Lulusan & Karakter", "Proses Pembelajaran", "Mutu Guru & Kepemimpinan", "Manajemen & Tata Kelola"];
const KS_KOMP_AKR_LIST = ["Analisis Kekuatan & Kelemahan", "Matriks Bukti Fisik", "Skor Estimasi Mandiri", "Jadwal Pembenahan"];
const KS_JENIS_KAL_LIST = ["Kalender Pendidikan (1 Tahun)", "Agenda Bulanan & Program Semester", "Jadwal Asesmen & Kegiatan Besar", "Agenda Kerja Kepsek Mingguan"];
const KS_CAKUPAN_KAL_LIST = ["1 Tahun Ajaran Penuh", "Semester 1 (Ganjil)", "Semester 2 (Genap)"];
const KS_KOMP_KAL_LIST = ["Hari Efektif & Libur", "Jadwal STS / SAS / Ujian", "Agenda P5 & Ekskul", "Rapat Dinas & Supervisi", "Pembagian Rapor"];
const KS_JENIS_SARPRAS_LIST = ["Rencana Pengadaan & Pemeliharaan", "Berita Acara Inventarisasi Aset", "Berita Acara Serah Terima / Hapus", "Program Kebersihan, K3 & Perawatan", "Buku Peminjaman Lab / Perpus"];
const KS_KAT_ASET_LIST = ["Seluruh Aset Sekolah", "Ruang Kelas & Mebel", "Perangkat TIK & Chromebook", "Laboratorium & Alat Peraga", "Perpustakaan & Buku"];
const KS_KOMP_SARPRAS_LIST = ["Tabel Daftar Inventaris", "Status Kondisi (B/RR/RB)", "Estimasi Kebutuhan Perbaikan", "Jadwal Perawatan Berkala", "Blok Pengesahan"];
const KS_JENIS_GTK_LIST = ["Program Kombel / IHT Guru", "Analisis Kebutuhan & Beban Jam", "Pengantar Kenaikan Pangkat / Berkala", "Laporan Pembinaan Disiplin GTK", "Panduan Orientasi Guru Baru"];
const KS_FOKUS_GTK_LIST = ["Peningkatan Kompetensi Pedagogik", "Optimalisasi Kombel / PMM", "Keseimbangan Beban Kerja (24 JP)", "Disiplin & Budaya Kerja Positif"];
const KS_KOMP_GTK_LIST = ["Analisis Keadaan GTK", "Matriks Kebutuhan / Jadwal", "Indikator Keberhasilan", "Blok Pengesahan"];
const KS_JENIS_PROP_LIST = ["Proposal Kegiatan + Contoh RAB", "Laporan Pertanggungjawaban (LPJ)", "Paket Proposal + Format LPJ", "Kerangka Acuan Kerja (KAK / TOR)"];
const KS_SKALA_KEG_LIST = ["Tingkat Sekolah", "Tingkat Kelas / Angkatan", "Antar-Sekolah / Kecamatan / Kab"];
const KS_RAB_LIST = ["Ya, Contoh RAB Realistis", "Tanpa RAB (Format Kosong)"];
const KS_JENIS_MOU_LIST = ["Draf MoU / Nota Kesepahaman", "Program Kerja Komite Sekolah", "Berita Acara Serah Terima Mitra", "Laporan Koordinasi Masyarakat"];
const KS_MITRA_LIST = ["Komite Sekolah / Orang Tua", "Puskesmas / Layanan Kesehatan", "Kepolisian / Babinsa / TPPK", "Perguruan Tinggi / Dunia Usaha", "Lembaga Sosial / Perpus Daerah"];
const KS_KOMP_MOU_LIST = ["Identitas Para Pihak", "Ruang Lingkup Kerja Sama", "Hak & Kewajiban", "Jangka Waktu & Evaluasi", "Tanda Tangan Kedua Pihak"];
const KS_JENIS_PIDATO_LIST = ["Upacara / Pembukaan Tahun Ajaran", "Rapat Komite & Wali Murid", "Pembukaan MPLS / Orientasi", "Pelepasan / Wisuda Kelas Akhir", "Rapat Dinas / Workshop GTK", "Sambutan Tamu / Monitoring Dinas"];
const KS_GAYA_PIDATO_LIST = ["Inspiratif & Hangat", "Formal & Berwibawa", "Ringkas & Energik", "Edukatif & Santai"];
const KS_DURASI_PIDATO_LIST = ["Ringkas (2–3 Menit)", "Standar (4–5 Menit)", "Mendalam (6–8 Menit)"];

function renderKsMultiDropdown(label, optKey, items, selected) {
  const active = Array.isArray(selected) ? selected : [];
  const chosen = items.filter((item) => active.includes(item));
  const summary = chosen.length === 0
    ? "Pilih minimal 1 opsi"
    : chosen.length === items.length
    ? `Semua dipilih (${chosen.length})`
    : chosen.length <= 2
    ? chosen.join(", ")
    : `${chosen.length} dipilih • ${chosen.slice(0, 2).join(", ")}, ...`;
  return `
    <div class="field">
      <label>${esc(label)}</label>
      <details class="ks-multi-dropdown" data-ks-dd="${esc(optKey)}">
        <summary class="input ks-multi-summary">
          <span class="ks-multi-summary-text">${esc(summary)}</span>
          <span class="ks-multi-caret">▾</span>
        </summary>
        <div class="ks-multi-panel">
          ${items.map((item) => {
            const checked = active.includes(item);
            return `
              <label class="ks-multi-option">
                <input type="checkbox" data-ai-ks-multi="${esc(optKey)}" value="${esc(item)}" ${checked ? "checked" : ""} />
                <span>${esc(item)}</span>
              </label>
            `;
          }).join("")}
        </div>
      </details>
    </div>
  `;
}

function renderKsSpecificFieldsHtml(ai) {
  const o = ai.options;
  switch (ai.selectedFeature) {
    case "KS_RKT_RKJM":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Perencanaan", "ksJenisRkt", KS_JENIS_RKT_LIST, o.ksJenisRkt)}
          ${renderBkSelectField("Sumber Anggaran Utama", "ksSumberDana", KS_SUMBER_DANA_LIST, o.ksSumberDana)}
        </div>
        ${renderKsMultiDropdown("Fokus Prioritas Rapor Pendidikan", "ksFokusPrioritasRkt", KS_FOKUS_RKT_LIST, o.ksFokusPrioritasRkt)}
      `;
    case "KS_KOSP":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Bagian Dokumen KOSP / KSP", "ksBagianKosp", KS_BAGIAN_KOSP_LIST, o.ksBagianKosp)}
          ${renderBkSelectField("Pendekatan / Ciri Khas Sekolah", "ksFokusKosp", KS_FOKUS_KOSP_LIST, o.ksFokusKosp)}
        </div>
        ${renderKsMultiDropdown("Komponen Wajib KOSP", "ksKomponenKosp", KS_KOMP_KOSP_LIST, o.ksKomponenKosp)}
      `;
    case "KS_RKAS_BOS":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Keuangan / BOSP", "ksJenisRkas", KS_JENIS_RKAS_LIST, o.ksJenisRkas)}
          ${renderBkSelectField("Sumber Dana", "ksSumberDana", KS_SUMBER_DANA_LIST, o.ksSumberDana)}
        </div>
        ${renderKsMultiDropdown("Prioritas Komponen BOSP / SNP", "ksStandarSnp", KS_STANDAR_SNP_LIST, o.ksStandarSnp)}
      `;
    case "KS_SUPERVISI_AKADEMIK":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Tahapan Supervisi", "ksTahapSupervisi", KS_TAHAP_SUP_LIST, o.ksTahapSupervisi)}
          ${renderBkSelectField("Fokus Pengamatan Kelas", "ksFokusSupervisi", KS_FOKUS_SUP_LIST, o.ksFokusSupervisi)}
          ${renderBkSelectField("Format / Skala Penilaian", "ksSkalaPenilaian", KS_SKALA_LIST, o.ksSkalaPenilaian)}
        </div>
      `;
    case "KS_SUPERVISI_TENDIK":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Unit Tenaga Kependidikan", "ksUnitTendik", KS_UNIT_TENDIK_LIST, o.ksUnitTendik)}
          ${renderBkSelectField("Format / Skala Penilaian", "ksSkalaPenilaian", KS_SKALA_LIST, o.ksSkalaPenilaian)}
        </div>
        ${renderKsMultiDropdown("Aspek Evaluasi Utama", "ksFokusTendik", KS_FOKUS_TENDIK_LIST, o.ksFokusTendik)}
      `;
    case "KS_EVALUASI_PKG":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Kinerja", "ksJenisPkg", KS_JENIS_PKG_LIST, o.ksJenisPkg)}
          ${renderBkSelectField("Periode Penilaian", "ksPeriodeEvaluasi", KS_PERIODE_EVAL_LIST, o.ksPeriodeEvaluasi)}
        </div>
        ${renderKsMultiDropdown("Komponen Evaluasi", "ksKomponenPkg", KS_KOMP_PKG_LIST, o.ksKomponenPkg)}
      `;
    case "KS_SK_PEMBAGIAN_TUGAS":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Pilih Jenis SK Administrasi Sekolah (22 SK)", "ksJenisSk", KS_JENIS_SK_LIST, o.ksJenisSk)}
          ${renderKsMultiDropdown("Kelengkapan Format SK", "ksKelengkapanSk", KS_KOMP_SK_LIST, o.ksKelengkapanSk)}
        </div>
      `;
    case "KS_SURAT_DINAS":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Pilih Jenis Surat Dinas (22 Surat)", "ksJenisSurat", KS_JENIS_SURAT_LIST, o.ksJenisSurat)}
          ${renderBkSelectField("Sifat Surat", "ksSifatSurat", KS_SIFAT_SURAT_LIST, o.ksSifatSurat)}
          ${renderKsMultiDropdown("Kelengkapan Surat", "ksKelengkapanSurat", KS_KOMP_SURAT_LIST, o.ksKelengkapanSurat)}
        </div>
      `;
    case "KS_NOTULEN_RAPAT":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Rapat", "ksJenisRapat", KS_JENIS_RAPAT_LIST, o.ksJenisRapat)}
          ${renderBkSelectField("Format Dokumen", "ksFormatNotulen", KS_FORMAT_NOTULEN_LIST, o.ksFormatNotulen)}
        </div>
        ${renderKsMultiDropdown("Bagian yang Disertakan", "ksKelengkapanNotulen", KS_KOMP_NOTULEN_LIST, o.ksKelengkapanNotulen)}
      `;
    case "KS_SOP_SEKOLAH":
      return renderKsMultiDropdown("Komponen Kelengkapan Dokumen SOP", "ksKelengkapanSop", KS_KOMP_SOP_LIST, o.ksKelengkapanSop);
    case "KS_PERATURAN_SEKOLAH":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Regulasi", "ksJenisPeraturan", KS_JENIS_PERATURAN_LIST, o.ksJenisPeraturan)}
          ${renderBkSelectField("Pendekatan Pembinaan", "ksPendekatanPeraturan", KS_PENDEKATAN_PER_LIST, o.ksPendekatanPeraturan)}
        </div>
        ${renderKsMultiDropdown("Kelengkapan Isi", "ksKelengkapanPeraturan", KS_KOMP_PER_LIST, o.ksKelengkapanPeraturan)}
      `;
    case "KS_AKREDITASI_EDS":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Mutu / Akreditasi", "ksJenisAkreditasi", KS_JENIS_AKR_LIST, o.ksJenisAkreditasi)}
          ${renderBkSelectField("Komponen Mutu Utama", "ksKomponenAkreditasi", KS_KOMP_AKR_UTAMA_LIST, o.ksKomponenAkreditasi)}
        </div>
        ${renderKsMultiDropdown("Kelengkapan Analisis", "ksKelengkapanAkreditasi", KS_KOMP_AKR_LIST, o.ksKelengkapanAkreditasi)}
      `;
    case "KS_KALENDER_AGENDA":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Jadwal", "ksJenisKalender", KS_JENIS_KAL_LIST, o.ksJenisKalender)}
          ${renderBkSelectField("Cakupan Periode", "ksCakupanKalender", KS_CAKUPAN_KAL_LIST, o.ksCakupanKalender)}
        </div>
        ${renderKsMultiDropdown("Agenda yang Wajib Masuk", "ksKelengkapanKalender", KS_KOMP_KAL_LIST, o.ksKelengkapanKalender)}
      `;
    case "KS_SARPRAS_ASET":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Sarpras / Aset", "ksJenisSarpras", KS_JENIS_SARPRAS_LIST, o.ksJenisSarpras)}
          ${renderBkSelectField("Kategori Aset", "ksKategoriAset", KS_KAT_ASET_LIST, o.ksKategoriAset)}
        </div>
        ${renderKsMultiDropdown("Kelengkapan Tabel & Format", "ksKelengkapanSarpras", KS_KOMP_SARPRAS_LIST, o.ksKelengkapanSarpras)}
      `;
    case "KS_KEPEGAWAIAN_GTK":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen GTK", "ksJenisGtk", KS_JENIS_GTK_LIST, o.ksJenisGtk)}
          ${renderBkSelectField("Fokus Tata Kelola", "ksFokusGtk", KS_FOKUS_GTK_LIST, o.ksFokusGtk)}
        </div>
        ${renderKsMultiDropdown("Komponen Dokumen", "ksKelengkapanGtk", KS_KOMP_GTK_LIST, o.ksKelengkapanGtk)}
      `;
    case "KS_PROPOSAL_LPJ":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Jenis Dokumen Kegiatan", "ksJenisProposal", KS_JENIS_PROP_LIST, o.ksJenisProposal)}
          ${renderBkSelectField("Skala Kegiatan", "ksSkalaKegiatan", KS_SKALA_KEG_LIST, o.ksSkalaKegiatan)}
          ${renderBkSelectField("Pengaturan RAB", "ksSertakanRab", KS_RAB_LIST, o.ksSertakanRab)}
        </div>
      `;
    case "KS_MOU_KEMITRAAN":
      return `
        <div class="grid-2">
          ${renderBkSelectField("Jenis Dokumen Kemitraan", "ksJenisMou", KS_JENIS_MOU_LIST, o.ksJenisMou)}
          ${renderBkSelectField("Pihak Mitra", "ksMitra", KS_MITRA_LIST, o.ksMitra)}
        </div>
        ${renderKsMultiDropdown("Klausul / Kelengkapan", "ksKelengkapanMou", KS_KOMP_MOU_LIST, o.ksKelengkapanMou)}
      `;
    case "KS_PIDATO_SAMBUTAN":
      return `
        <div class="grid-3">
          ${renderBkSelectField("Jenis Acara", "ksJenisPidato", KS_JENIS_PIDATO_LIST, o.ksJenisPidato)}
          ${renderBkSelectField("Gaya Bahasa", "ksGayaPidato", KS_GAYA_PIDATO_LIST, o.ksGayaPidato)}
          ${renderBkSelectField("Estimasi Durasi Baca", "ksDurasiPidato", KS_DURASI_PIDATO_LIST, o.ksDurasiPidato)}
        </div>
      `;
    default:
      return "";
  }
}

export function renderAsistenAiView(state) {
  const ai = ensureAiState(state);
  const cfg = getAiConfig(state);
  const quota = getDailyQuotaSummary(state);
  const isAdmin = state.user?.role_code === "ADMIN";

  if (ai.selectedFeature) {
    return renderGeneratorFormView(state, ai, cfg, quota);
  }

  const roleCode = state.user?.role_code || "GURU";
  const isBkRole = roleCode === "GURU_BK";
  const isPrincipalRole = roleCode === "KEPALA_SEKOLAH";
  const catalog = getAiCatalogForRole(roleCode);
  const heroFeat = catalog[0];
  const gridBase = (isBkRole || isPrincipalRole) ? catalog : catalog.slice(1);
  const gridFeats = (isBkRole || isPrincipalRole)
    ? gridBase
    : gridBase.filter((f) => ai.category === "SEMUA" || f.cat === ai.category);

  const bkGridFeats = isBkRole ? catalog.filter((f) => f.code !== "BK_SOP") : [];

  const heroMeta = isBkRole
    ? {
        badge: "🧠 Bimbingan & Konseling • Privasi Aman",
        title: "Asisten AI Guru BK",
        desc: "Pilih 15 layanan BK & administrasi dalam grid 5 baris atau susun 18 SOP Tata Kelola BK dengan placeholder privasi siswa.",
        heroGrad: "linear-gradient(135deg,#0EA5E9 0%,#6366F1 55%,#4C1D95 100%)",
        cats: []
      }
    : isPrincipalRole
    ? {
        badge: "🏫 Manajerial & Administrasi Sekolah Lengkap",
        title: "Asisten AI Kepala Sekolah",
        desc: "18 dokumen administrasi sekolah (6 baris): RKT/RKJM, KOSP, RKAS/BOS, Supervisi Guru & Tendik, PKG, SK, Surat Dinas, Notulen, SOP, Tata Tertib, EDS/Akreditasi, Kalender, Sarpras, GTK, Proposal/LPJ, MoU & Pidato.",
        heroGrad: "linear-gradient(135deg,#4338CA 0%,#6D28D9 55%,#1E1B4B 100%)",
        cats: []
      }
    : {
        badge: "✨ Kurikulum Merdeka SD, SMP, SMA & SMK • Standar 2026",
        title: "Asisten AI Perangkat Ajar",
        desc: "Buat RPP Deep Learning, Modul Ajar, ATP, PROTA, PROSEM, LKPD, Soal & Narasi Rapor siap cetak A4/Word — otomatis tersimpan ke Cloud & HP Android.",
        heroGrad: "linear-gradient(135deg,#9F5BFF 0%,#7C3AED 55%,#4C1D95 100%)",
        cats: [
          { id: "SEMUA", label: "Semua Perangkat (16)" },
          { id: "PERENCANAAN", label: "Perencanaan (CP–P5)" },
          { id: "PELAKSANAAN", label: "Pelaksanaan (RPP–LKPD)" },
          { id: "ASESMEN", label: "Asesmen & Rapor" }
        ]
      };

  return `
    <div class="stack">
      <div class="hero-card" style="background:${heroMeta.heroGrad};">
        <div class="row-between" style="position:relative;z-index:1;">
          <div>
            <span class="pill" style="background:rgba(255,255,255,0.22);color:#fff;">${heroMeta.badge}</span>
            <h2 style="margin:8px 0 4px;font-size:22px;font-weight:900;">${heroMeta.title}</h2>
            <p>${heroMeta.desc}</p>
          </div>
          <div class="toolbar-group">
            <button type="button" class="btn btn-gold" id="ai-open-paket-btn" data-first-code="${esc(heroFeat.code)}">✨ ${esc(heroFeat.label)}</button>
            ${isAdmin ? `
              <button type="button" class="btn" style="background:rgba(255,255,255,0.2);color:#fff;" id="ai-open-cfg-btn">
                ${cfg.configured ? "🔑 Kunci AI Aktif" : "🔑 Atur Kunci API (Admin)"}
              </button>
            ` : ""}
          </div>
        </div>
      </div>

      ${typeof navigator !== "undefined" && navigator.onLine === false ? `
        <div class="card" style="border-color:rgba(217,119,6,0.5);background:var(--amber-soft);color:var(--amber-fg);">
          <strong style="font-size:14.5px;">📡 Mode Offline — Fitur Generate AI Memerlukan Internet</strong>
          <div style="font-size:12.5px;margin-top:4px;opacity:0.95;">
            Pembuatan dokumen baru dengan Asisten AI membutuhkan koneksi jaringan. Anda tetap bisa membuka, membaca, menyalin, dan mencetak dokumen yang sudah tersimpan di menu <strong>Arsip</strong>.
          </div>
        </div>
      ` : ""}

      ${!cfg.configured ? (isAdmin ? `
        <div class="card" style="border-color:rgba(245,158,11,0.45);background:var(--surface);">
          <div class="row-between">
            <div>
              <strong style="font-size:15px;">🔑 Aktifkan Asisten AI Web (Khusus Admin)</strong>
              <div class="muted" style="margin-top:4px;">
                Pasang <strong>Gemini API Key</strong> / <strong>AI Proxy URL</strong> melalui <em>GitHub Secrets → GEMINI_API_KEY</em> (agar aktif untuk semua guru) atau atur sementara di perangkat Admin ini.
              </div>
            </div>
            <button type="button" class="btn btn-primary" id="ai-setup-banner-btn">Atur Kunci Sekarang</button>
          </div>
        </div>
      ` : `
        <div class="card" style="border-color:rgba(245,158,11,0.45);background:var(--surface);">
          <div>
            <strong style="font-size:15px;">⏳ Layanan Asisten AI Belum Diaktifkan</strong>
            <div class="muted" style="margin-top:4px;">
              Pengaturan layanan Asisten AI dikelola terpusat oleh <strong>Admin</strong>. Silakan hubungi Admin untuk mengaktifkan layanan ini.
            </div>
          </div>
        </div>
      `) : ""}

      ${renderQuotaCard(quota)}

      <div class="toolbar">
        ${isBkRole ? `
          <div class="muted" style="font-size:13px;font-weight:700;">15 Tombol Generate Layanan BK (5 Baris)</div>
        ` : isPrincipalRole ? `
          <div class="muted" style="font-size:13px;font-weight:700;">18 Tombol Generate Dokumen Kepsek (6 Baris)</div>
        ` : `
          <div class="chip-bar">
            ${heroMeta.cats.map((c) => `
              <button type="button" class="chip ${ai.category === c.id ? "active" : ""}" data-ai-cat="${c.id}">${esc(c.label)}</button>
            `).join("")}
          </div>
        `}
        <button type="button" class="btn btn-outline btn-sm" data-nav="arsip">📁 Lihat Arsip (${state.documents.length})</button>
      </div>

      ${isBkRole ? `
        <div class="ai-feature-grid">
          ${bkGridFeats.map((f) => `
            <button type="button" class="ai-feature-card" data-ai-pick="${esc(f.code)}" title="${esc(f.sub)}">
              <div class="ai-feature-icon" style="background:${f.grad};">${f.icon}</div>
              <div class="ai-feature-body">
                <div class="ai-feature-title">${esc(f.label)}</div>
              </div>
            </button>
          `).join("")}
        </div>
        <button type="button" class="card row-between" data-ai-pick="BK_SOP" style="width:100%;text-align:left;cursor:pointer;border-color:rgba(124,58,237,0.28);padding:14px 16px;">
          <div style="display:flex;align-items:center;gap:12px;min-width:0;">
            <div class="ai-feature-icon" style="background:linear-gradient(135deg,#334155,#1E293B);width:42px;height:42px;font-size:20px;border-radius:13px;">📜</div>
            <div style="min-width:0;">
              <strong style="font-size:14px;display:block;">SOP Tata Kelola BK (18 Dokumen)</strong>
              <span class="muted" style="font-size:12px;">Pilih 1 dari 18 standar SOP penyelenggaraan layanan BK langsung di dalam form generate.</span>
            </div>
          </div>
          <span class="btn btn-outline btn-sm" style="flex-shrink:0;">Buka SOP →</span>
        </button>
      ` : `
        <div class="ai-feature-grid">
          ${gridFeats.map((f) => `
            <button type="button" class="ai-feature-card" data-ai-pick="${esc(f.code)}" title="${esc(f.sub)}">
              <div class="ai-feature-icon" style="background:${f.grad};">${f.icon}</div>
              <div class="ai-feature-body">
                <div class="ai-feature-title">${esc(f.label)}</div>
              </div>
            </button>
          `).join("")}
        </div>
      `}
    </div>
  `;
}

function renderGeneratorFormView(state, ai, cfg, quota) {
  const isAdmin = state.user?.role_code === "ADMIN";
  const feat = ALL_AI_FEATURES.find((f) => f.code === ai.selectedFeature) || AI_FEATURES[0];
  const isBk = isBkCode(feat.code);
  const isKs = isKsCode(feat.code);
  const kelasList = KELAS_BY_JENJANG[ai.jenjang] || KELAS_BY_JENJANG.SD;
  const currentKelas = kelasList.find((k) => k.label === ai.kelasLabel) || kelasList[0];
  const teacherSubjects = resolveTeacherSubjectsWeb(state.user, getLocalProfileExtras(state.user?.id || ""), ai.jenjang);
  const mapelList = isBk
    ? getBidangBkFor(feat.code)
    : isKs
    ? SASARAN_KEPSEK
    : (teacherSubjects.length ? teacherSubjects : (MAPEL_BY_JENJANG[ai.jenjang] || MAPEL_BY_JENJANG.SD));
  if (!mapelList.includes(ai.mapel)) ai.mapel = mapelList[0];
  const alokasiList = ALOKASI_BY_JENJANG[ai.jenjang] || ALOKASI_BY_JENJANG.SD;
  const hideSemesterForBk = ["BK_ADMINISTRASI_SURAT", "BK_HOME_VISIT", "BK_SOP"].includes(feat.code);
  const hideSemesterForKs = ["KS_SOP_SEKOLAH", "KS_PERATURAN_SEKOLAH", "KS_SURAT_DINAS", "KS_MOU_KEMITRAAN", "KS_PIDATO_SAMBUTAN"].includes(feat.code);
  const isFullYearKs = ["KS_RKT_RKJM", "KS_KOSP", "KS_RKAS_BOS"].includes(feat.code) ||
    (feat.code === "KS_KALENDER_AGENDA" && String(ai.options.ksCakupanKalender || "").includes("1 Tahun"));
  const suggestions = isBk
    ? (BK_FEATURE_QUICK_TOPICS[feat.code] || BK_QUICK_TOPICS[ai.mapel] || BK_QUICK_TOPICS.Pribadi)
    : isKs
    ? (KS_FEATURE_QUICK_TOPICS[feat.code] || KS_QUICK_TOPICS[ai.mapel] || KS_QUICK_TOPICS["Seluruh Sekolah"])
    : (QUICK_TOPICS[ai.mapel] || ["Materi Inti Semester Berjalan", "Penerapan Konsep dalam Kehidupan Sehari-hari", "Evaluasi & Refleksi Bab"]);

  return `
    <div class="stack">
      <div class="row-between">
        <button type="button" class="btn btn-outline" id="ai-back-catalog">← Kembali ke Daftar ${isBk ? "Layanan BK" : isKs ? "Dokumen Kepsek" : "Perangkat"}</button>
        <div class="toolbar-group">
          ${isAdmin ? `
            <button type="button" class="btn btn-outline btn-sm" id="ai-open-cfg-btn">
              ${cfg.configured ? "🔑 Kunci AI Aktif" : "⚠ Atur Kunci AI (Admin)"}
            </button>
          ` : ""}
          <button type="button" class="btn btn-outline btn-sm" data-nav="arsip">📁 Arsip (${state.documents.length})</button>
        </div>
      </div>

      <div class="hero-card" style="background:${feat.grad};padding:20px 24px;">
        <div style="display:flex;align-items:center;gap:14px;position:relative;z-index:1;">
          <div class="hero-avatar-box" style="width:52px;height:52px;font-size:24px;">${feat.icon}</div>
          <div>
            <div style="font-size:12px;font-weight:800;opacity:0.9;">${isBk ? `ASISTEN AI GURU BK • ${esc(ai.jenjang)} (${esc(currentKelas.label)})` : isKs ? `ASISTEN AI KEPALA SEKOLAH • ${esc(ai.jenjang)}` : `GENERATOR ASISTEN AI • ${esc(ai.jenjang)} (${esc(currentKelas.label)} / ${esc(currentKelas.fase)})`}</div>
            <h2 style="margin:2px 0 0;font-size:20px;font-weight:900;">${esc(feat.label)}</h2>
            <p style="margin:2px 0 0;">${esc(feat.sub)}</p>
          </div>
        </div>
      </div>

      ${renderQuotaCard(quota)}

      ${typeof navigator !== "undefined" && navigator.onLine === false ? `
        <div class="card" style="border-color:rgba(217,119,6,0.5);background:var(--amber-soft);color:var(--amber-fg);">
          <strong style="font-size:14px;">📡 Tidak Ada Koneksi Internet</strong>
          <div style="font-size:12.5px;margin-top:4px;">
            Generate dokumen AI wajib terhubung ke internet. Sambungkan jaringan terlebih dahulu, atau buka menu <strong>Arsip</strong> untuk membaca dokumen yang sudah pernah dibuat.
          </div>
        </div>
      ` : ""}

      <div class="card">
        <form id="ai-gen-form" class="stack" style="gap:12px;">
          ${isBk ? `
            <div class="card-soft" style="padding:10px 12px;font-size:12px;">
              🔒 <strong>Kode Etik BK Aktif:</strong> gunakan placeholder <strong>[Nama/Inisial Siswa]</strong>, jangan tulis identitas pribadi asli konseli.
            </div>
          ` : ""}
          <div class="grid-3">
            <div class="field" style="margin:0;">
              <label>${isKs || isBk ? "Jenjang Satuan Pendidikan" : "Jenjang Pendidikan"}</label>
              <select class="select" id="ai-jenjang">
                <option value="SD" ${ai.jenjang === "SD" ? "selected" : ""}>SD / MI</option>
                <option value="SMP" ${ai.jenjang === "SMP" ? "selected" : ""}>SMP / MTs</option>
                <option value="SMA" ${ai.jenjang === "SMA" ? "selected" : ""}>SMA / MA</option>
                <option value="SMK" ${ai.jenjang === "SMK" ? "selected" : ""}>SMK / MAK</option>
              </select>
            </div>
            ${!isKs && feat.code !== "BK_SOP" ? `
              <div class="field" style="margin:0;">
                <label>${isBk ? "Sasaran Kelas & Fase" : "Kelas & Fase"}</label>
                <select class="select" id="ai-kelas">
                  ${kelasList.map((k) => `<option value="${esc(k.label)}" ${k.label === currentKelas.label ? "selected" : ""}>${esc(k.label)} (${esc(k.fase)})</option>`).join("")}
                </select>
              </div>
            ` : (isKs && !hideSemesterForKs) ? `
              <div class="field" style="margin:0;">
                <label>Periode / Semester</label>
                ${isFullYearKs
                  ? `<div class="card-soft" style="padding:10px 12px;font-size:12.5px;">📆 Otomatis mencakup <strong>1 Tahun Ajaran Penuh</strong></div>`
                  : `<select class="select" id="ai-semester">
                      <option value="Semester 1 (Ganjil)" ${ai.semester.includes("1") ? "selected" : ""}>Semester 1 (Ganjil)</option>
                      <option value="Semester 2 (Genap)" ${ai.semester.includes("2") ? "selected" : ""}>Semester 2 (Genap)</option>
                    </select>`}
              </div>
            ` : ""}
            <div class="field" style="margin:0;">
              <label>${feat.code === "BK_SOP" ? "Bidang / Cakupan SOP" : isBk ? "Bidang Layanan BK" : isKs ? "Sasaran / Unit Sekolah" : "Mata Pelajaran"}</label>
              <select class="select" id="ai-mapel">
                ${mapelList.map((m) => `<option value="${esc(m)}" ${m === ai.mapel ? "selected" : ""}>${esc(m)}</option>`).join("")}
              </select>
            </div>
          </div>

          ${!isKs && !isBk ? `
            <div class="grid-3">
              <div class="field" style="margin:0;">
                <label>Semester</label>
                <select class="select" id="ai-semester">
                  <option value="Semester 1 (Ganjil)" ${ai.semester.includes("1") ? "selected" : ""}>Semester 1 (Ganjil)</option>
                  <option value="Semester 2 (Genap)" ${ai.semester.includes("2") ? "selected" : ""}>Semester 2 (Genap)</option>
                </select>
              </div>
              <div class="field" style="margin:0;">
                <label>Alokasi Waktu</label>
                <select class="select" id="ai-alokasi">
                  ${alokasiList.map((a) => `<option value="${esc(a)}" ${a === ai.alokasiWaktu ? "selected" : ""}>${esc(a)}</option>`).join("")}
                </select>
              </div>
              <div class="field" style="margin:0;">
                <label>Model Pembelajaran</label>
                <select class="select" id="ai-model">
                  ${MODEL_PEMBELAJARAN.map((m) => `<option value="${esc(m)}" ${m === ai.modelPembelajaran ? "selected" : ""}>${esc(m)}</option>`).join("")}
                </select>
              </div>
            </div>
          ` : (isBk && !hideSemesterForBk) ? `
            <div class="field" style="margin:0;">
              <label>Semester / Periode</label>
              ${feat.code === "BK_PROTA_PROSEM" && String(ai.options.bkCakupanProgram || "").includes("1 Tahun")
                ? `<div class="card-soft" style="padding:10px 12px;font-size:12.5px;">📆 Otomatis mencakup <strong>Semester 1 &amp; 2</strong> (1 Tahun Ajaran Penuh)</div>`
                : `<select class="select" id="ai-semester">
                    <option value="Semester 1 (Ganjil)" ${ai.semester.includes("1") ? "selected" : ""}>Semester 1 (Ganjil)</option>
                    <option value="Semester 2 (Genap)" ${ai.semester.includes("2") ? "selected" : ""}>Semester 2 (Genap)</option>
                  </select>`}
            </div>
          ` : ""}

          <div class="field" style="margin:0;">
            <label>${feat.code === "BK_SOP" ? "Pilih Dokumen SOP BK (18 Standar — Wajib)" : feat.code === "KS_SOP_SEKOLAH" ? "Pilih Dokumen SOP Sekolah (10 Standar — Wajib)" : feat.code === "BK_ADMINISTRASI_SURAT" ? "Keperluan / Perihal Surat BK (Wajib diisi)" : feat.code === "BK_HOME_VISIT" ? "Fokus Kunjungan Rumah (Wajib diisi)" : isBk ? "Topik / Fokus Layanan BK (Wajib diisi)" : isKs ? "Judul / Agenda Dokumen Sekolah (Wajib diisi)" : "Topik / Materi Pokok (Wajib diisi)"}</label>
            ${feat.code === "BK_SOP" ? `
              <select class="select" id="ai-topik" required>
                ${BK_SOP_LIST.map((sopTitle, idx) => `<option value="${esc(sopTitle)}" ${(ai.topik || BK_SOP_LIST[0]) === sopTitle ? "selected" : ""}>${idx + 1}. ${esc(sopTitle)}</option>`).join("")}
              </select>
            ` : feat.code === "KS_SOP_SEKOLAH" ? `
              <select class="select" id="ai-topik" required>
                ${KS_SOP_LIST.map((sopTitle, idx) => `<option value="${esc(sopTitle)}" ${(ai.topik || KS_SOP_LIST[0]) === sopTitle ? "selected" : ""}>${idx + 1}. ${esc(sopTitle)}</option>`).join("")}
              </select>
            ` : `
              <input class="input" id="ai-topik" required placeholder="${isBk ? "Contoh: Pencegahan Perundungan (Anti-Bullying)" : isKs ? "Contoh: Rapat Evaluasi & Supervisi Semester Ganjil" : "Contoh: Operasi Hitung Pecahan Campuran"}" value="${esc(ai.topik)}" />
              <div class="chip-bar" style="margin-top:8px;">
                ${suggestions.map((s) => `<button type="button" class="chip" data-ai-topic-chip="${esc(s)}">+ ${esc(s)}</button>`).join("")}
              </div>
            `}
          </div>

          ${isBk ? renderBkSpecificFieldsHtml(ai) : (isKs ? renderKsSpecificFieldsHtml(ai) : renderSpecificFieldsHtml(ai))}

          <div class="field" style="margin:0;">
            <label>${isBk ? "Catatan Khusus Guru BK (Opsional — tanpa nama asli siswa)" : isKs ? "Catatan Khusus Kepala Sekolah (Opsional)" : "Catatan Khusus Guru (Opsional)"}</label>
            <textarea class="textarea" id="ai-catatan" style="min-height:68px;" placeholder="${isBk ? "Misal: situasi umum kelas, pendekatan konseling yang diinginkan..." : isKs ? "Misal: poin keputusan rapat, tanggal pelaksanaan, nomor SK/surat..." : "Misal: Sertakan contoh lokal daerah, ramah siswa inklusi, atau fokus literasi numerasi..."}">${esc(ai.catatanKhusus)}</textarea>
          </div>

          <div class="row-between" style="flex-wrap:wrap;gap:10px;padding-top:4px;">
            <div class="muted" style="font-size:12px;">
              Kop surat & pengesahan otomatis memakai identitas <strong>${esc(state.user.full_name)}</strong> (${esc(state.user.school_name || "Sekolah")}).
            </div>
            <div class="toolbar-group">
              ${ai.generating
                ? `<button type="button" class="btn btn-danger" id="ai-stop-btn">⏹ Hentikan</button>`
                : `<button type="submit" class="btn btn-primary" ${quota.isExhausted || (typeof navigator !== "undefined" && navigator.onLine === false) ? "disabled" : ""}>${typeof navigator !== "undefined" && navigator.onLine === false ? "📡 Butuh Internet untuk Generate AI" : `✨ Buat ${esc(feat.label)} dengan AI`}</button>`
              }
            </div>
          </div>
        </form>
      </div>

      ${ai.errorMsg ? `
        <div class="card" style="border-color:rgba(225,29,72,0.45);color:var(--danger);">
          <strong>⚠ Gagal Membuat Perangkat:</strong> ${esc(ai.errorMsg)}
        </div>
      ` : ""}

      ${ai.cloudSaveError ? `
        <div class="card" style="border-color:rgba(245,158,11,0.55);background:var(--surface);">
          <div class="row-between" style="flex-wrap:wrap;gap:10px;">
            <div>
              <strong>⚠ Dokumen Berhasil Disusun, Namun Belum Tersimpan ke Cloud</strong>
              <div class="muted" style="font-size:12.5px;margin-top:3px;">${esc(ai.cloudSaveError)} — Anda tetap bisa menyalin, mencetak A4, atau mengunduh Word sekarang.</div>
            </div>
            <button type="button" class="btn btn-primary btn-sm" id="ai-retry-save-btn">☁ Simpan Ulang ke Cloud</button>
          </div>
        </div>
      ` : ""}

      ${(ai.generating || ai.celebrating)
        ? renderAiLiquidOrbHtml(ai, feat)
        : ai.outputMarkdown ? `
          <div class="card stack ai-doc-reveal" style="gap:12px;" id="ai-result-card">
            <div class="row-between" style="flex-wrap:wrap;gap:10px;">
              <div>
                <strong style="font-size:16px;">
                  ✅ ${esc((ai.savedDoc || ai.pendingDoc)?.judul || feat.label)}
                </strong>
                <div class="muted" style="font-size:12px;">
                  ${ai.savedDoc
                    ? `Otomatis tersimpan ke Arsip Database & langsung tampil di aplikasi Android Anda.`
                    : `Perangkat ajar siap dibaca, disalin, dicetak A4, atau diunduh Word (.doc).`}
                </div>
              </div>
              <div class="toolbar-group">
                <button type="button" class="btn btn-outline btn-sm" id="ai-copy-btn">📋 Salin Teks</button>
                <button type="button" class="btn btn-outline btn-sm" id="ai-print-btn">🖨 Cetak A4</button>
                <button type="button" class="btn btn-primary btn-sm" id="ai-word-btn">📄 Unduh Word (.doc)</button>
              </div>
            </div>
            <div class="md-doc-preview" id="ai-stream-output">
              ${markdownToHtml(ai.outputMarkdown)}
            </div>
          </div>
        ` : ""}
    </div>
  `;
}

export function bindAsistenAiEvents(state, actions) {
  const ai = ensureAiState(state);
  const isAdmin = state.user?.role_code === "ADMIN";

  const openCfg = () => {
    if (!isAdmin) return;
    openAiConfigModal(state, () => actions.render());
  };
  if (isAdmin) {
    document.getElementById("ai-open-cfg-btn")?.addEventListener("click", openCfg);
    document.getElementById("ai-setup-banner-btn")?.addEventListener("click", openCfg);
  }

  document.querySelectorAll("[data-ai-upgrade-btn]").forEach((btn) => {
    btn.addEventListener("click", () => openUpgradePaymentModal(state, actions));
  });

  document.getElementById("ai-open-paket-btn")?.addEventListener("click", (e) => {
    stopAiTimers();
    const firstCode = e.currentTarget?.dataset?.firstCode || getAiCatalogForRole(state.user?.role_code)[0].code;
    ai.selectedFeature = firstCode;
    ai.celebrating = false;
    ai.progressPct = 0;
    ai.elapsedSec = 0;
    ai.wordCount = 0;
    ai.outputMarkdown = "";
    ai.savedDoc = null;
    ai.pendingDoc = null;
    ai.cloudSaveError = "";
    ai.errorMsg = "";
    actions.render();
  });

  document.querySelectorAll("[data-ai-cat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      ai.category = btn.dataset.aiCat;
      actions.render();
    });
  });

  document.querySelectorAll("[data-ai-pick]").forEach((btn) => {
    btn.addEventListener("click", () => {
      stopAiTimers();
      ai.selectedFeature = btn.dataset.aiPick;
      ai.celebrating = false;
      ai.progressPct = 0;
      ai.elapsedSec = 0;
      ai.wordCount = 0;
      ai.outputMarkdown = "";
      ai.savedDoc = null;
      ai.pendingDoc = null;
      ai.cloudSaveError = "";
      ai.errorMsg = "";
      actions.render();
    });
  });

  document.querySelectorAll("[data-bk-sop-pick]").forEach((btn) => {
    btn.addEventListener("click", () => {
      stopAiTimers();
      ai.selectedFeature = "BK_SOP";
      ai.topik = btn.dataset.bkSopPick || BK_SOP_LIST[0];
      ai.celebrating = false;
      ai.progressPct = 0;
      ai.elapsedSec = 0;
      ai.wordCount = 0;
      ai.outputMarkdown = "";
      ai.savedDoc = null;
      ai.pendingDoc = null;
      ai.cloudSaveError = "";
      ai.errorMsg = "";
      actions.render();
    });
  });

  document.getElementById("ai-back-catalog")?.addEventListener("click", () => {
    if (activeAbortController) {
      activeAbortController.abort();
      activeAbortController = null;
    }
    ai.generating = false;
    ai.selectedFeature = null;
    actions.render();
  });

  document.getElementById("ai-jenjang")?.addEventListener("change", (e) => {
    ai.jenjang = e.target.value;
    ai.kelasLabel = (KELAS_BY_JENJANG[ai.jenjang] || KELAS_BY_JENJANG.SD)[0].label;
    if (!isBkCode(ai.selectedFeature) && !isKsCode(ai.selectedFeature)) {
      const filtered = resolveTeacherSubjectsWeb(state.user, getLocalProfileExtras(state.user?.id || ""), ai.jenjang);
      ai.mapel = filtered[0] || (MAPEL_BY_JENJANG[ai.jenjang] || MAPEL_BY_JENJANG.SD)[0];
    }
    ai.alokasiWaktu = (ALOKASI_BY_JENJANG[ai.jenjang] || ALOKASI_BY_JENJANG.SD)[0];
    if (ai.options) {
      ai.options.jumlahOpsiPg = (ai.jenjang === "SMA" || ai.jenjang === "SMK") ? "5 Opsi (A–E)" : "4 Opsi (A–D)";
    }
    actions.render();
  });
  document.getElementById("ai-kelas")?.addEventListener("change", (e) => {
    ai.kelasLabel = e.target.value;
    if (ai.options) {
      if (/Kelas [1-3]\b/.test(ai.kelasLabel)) ai.options.jumlahOpsiPg = "3 Opsi (A–C)";
      else if (/Kelas 1[0-2]\b/.test(ai.kelasLabel)) ai.options.jumlahOpsiPg = "5 Opsi (A–E)";
      else ai.options.jumlahOpsiPg = "4 Opsi (A–D)";
    }
    actions.render();
  });
  document.getElementById("ai-mapel")?.addEventListener("change", (e) => {
    ai.mapel = e.target.value;
    actions.render();
  });
  document.getElementById("ai-semester")?.addEventListener("change", (e) => {
    ai.semester = e.target.value;
  });
  document.getElementById("ai-alokasi")?.addEventListener("change", (e) => {
    ai.alokasiWaktu = e.target.value;
  });
  document.getElementById("ai-model")?.addEventListener("change", (e) => {
    ai.modelPembelajaran = e.target.value;
  });
  document.getElementById("ai-topik")?.addEventListener("input", (e) => {
    ai.topik = e.target.value;
  });
  document.getElementById("ai-catatan")?.addEventListener("input", (e) => {
    ai.catatanKhusus = e.target.value;
  });

  document.querySelectorAll("[data-ai-topic-chip]").forEach((btn) => {
    btn.addEventListener("click", () => {
      ai.topik = btn.dataset.aiTopicChip;
      const inp = document.getElementById("ai-topik");
      if (inp) inp.value = ai.topik;
    });
  });

  document.querySelectorAll("[data-ai-opt]").forEach((el) => {
    el.addEventListener("change", (e) => {
      const k = el.dataset.aiOpt;
      const isNum = k === "jumlahSoal" || k === "bkJumlahButirAsesmen" || k === "bkJumlahIceBreaking";
      ai.options[k] = isNum ? Number(e.target.value) : e.target.value;
      if (k === "bkCakupanProgram" || k === "ksCakupanKalender") actions.render();
    });
  });

  document.getElementById("ai-topik")?.addEventListener("change", (e) => {
    ai.topik = e.target.value;
  });

  document.querySelectorAll("[data-ai-bk-toggle]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const k = btn.dataset.aiBkToggle;
      const val = btn.dataset.aiBkVal;
      const curr = new Set(Array.isArray(ai.options[k]) ? ai.options[k] : []);
      if (curr.has(val) && curr.size > 1) curr.delete(val);
      else curr.add(val);
      ai.options[k] = Array.from(curr);
      actions.render();
    });
  });

  document.querySelectorAll("[data-ai-ks-multi]").forEach((chk) => {
    chk.addEventListener("change", () => {
      const k = chk.dataset.aiKsMulti;
      const val = chk.value;
      const curr = new Set(Array.isArray(ai.options[k]) ? ai.options[k] : []);
      if (chk.checked) {
        curr.add(val);
      } else if (curr.size > 1) {
        curr.delete(val);
      } else {
        chk.checked = true;
        return;
      }
      ai.options[k] = Array.from(curr);
      const dd = chk.closest("details.ks-multi-dropdown");
      if (dd) {
        const allBoxes = Array.from(dd.querySelectorAll("input[type='checkbox'][data-ai-ks-multi]"));
        const chosen = allBoxes.filter((b) => b.checked).map((b) => b.value);
        const textEl = dd.querySelector(".ks-multi-summary-text");
        if (textEl) {
          textEl.textContent = chosen.length === 0
            ? "Pilih minimal 1 opsi"
            : chosen.length === allBoxes.length
            ? `Semua dipilih (${chosen.length})`
            : chosen.length <= 2
            ? chosen.join(", ")
            : `${chosen.length} dipilih • ${chosen.slice(0, 2).join(", ")}, ...`;
        }
      }
    });
  });

  document.querySelectorAll("[data-ai-toggle-bentuk]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const val = btn.dataset.aiToggleBentuk;
      const curr = new Set(ai.options.bentukSoal || []);
      if (curr.has(val) && curr.size > 1) curr.delete(val);
      else curr.add(val);
      ai.options.bentukSoal = Array.from(curr);
      actions.render();
    });
  });

  document.querySelectorAll("[data-ai-toggle-kelengkapan]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const val = btn.dataset.aiToggleKelengkapan;
      const curr = new Set(ai.options.kelengkapanSoal || []);
      if (curr.has(val)) curr.delete(val);
      else curr.add(val);
      ai.options.kelengkapanSoal = Array.from(curr);
      ai.options.pisahkanKunciJawaban = ai.options.kelengkapanSoal.some((x) => /kunci jawaban/i.test(x));
      actions.render();
    });
  });

  document.getElementById("ai-toggle-pisahkan-kunci")?.addEventListener("click", () => {
    ai.options.pisahkanKunciJawaban = !(ai.options.pisahkanKunciJawaban !== false);
    actions.render();
  });

  document.querySelectorAll("[data-ai-soal-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const code = btn.dataset.aiSoalPreset;
      const presets = {
        UH: {
          jenisAsesmen: "Sumatif Lingkup Materi / Ulangan Harian",
          jumlahSoal: 15,
          durasiUjian: "60 Menit"
        },
        STS: {
          jenisAsesmen: "Sumatif Tengah Semester (STS / PTS)",
          jumlahSoal: 25,
          durasiUjian: "90 Menit"
        },
        SAS: {
          jenisAsesmen: "Sumatif Akhir Semester (SAS / PAS)",
          jumlahSoal: 35,
          durasiUjian: "120 Menit"
        }
      };
      const picked = presets[code];
      if (!picked) return;
      Object.assign(ai.options, picked, {
        bentukSoal: ["Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"],
        tingkatKesulitan: "Campuran Proporsional (LOTS–HOTS)",
        pisahkanKunciJawaban: true,
        kelengkapanSoal: [
          "Kop Naskah & Identitas Siswa",
          "Kisi-Kisi Soal",
          "Kunci Jawaban Terpisah",
          "Pembahasan & Rubrik Skor"
        ]
      });
      actions.render();
    });
  });

  document.getElementById("ai-live-preview-details")?.addEventListener("toggle", (e) => {
    ai.showLivePreview = Boolean(e.currentTarget?.open);
    if (ai.showLivePreview) {
      const box = document.getElementById("ai-stream-output");
      if (box && ai.outputMarkdown) box.innerHTML = markdownToHtml(ai.outputMarkdown);
    }
  });

  document.getElementById("ai-stop-btn")?.addEventListener("click", () => {
    stopAiTimers();
    if (activeAbortController) {
      activeAbortController.abort();
      activeAbortController = null;
    }
    ai.generating = false;
    ai.celebrating = false;
    ai.progressPct = 0;
    showToast("Proses pembuatan dihentikan.", "info");
    actions.render();
  });

  document.getElementById("ai-copy-btn")?.addEventListener("click", async () => {
    await copyText(ai.outputMarkdown);
    showToast("Isi perangkat ajar disalin ke clipboard!", "success");
  });

  document.getElementById("ai-print-btn")?.addEventListener("click", () => {
    const extras = getLocalProfileExtras(state.user.id);
    const meta = ai.savedDoc || {
      feature_code: ai.selectedFeature,
      mapel: ai.mapel,
      kelas: ai.kelasLabel,
      semester: ai.semester,
      topik: ai.topik,
      nama_guru: state.user.full_name,
      nama_sekolah: state.user.school_name
    };
    printOfficialDocA4({
      title: meta.judul || `${ai.selectedFeature} ${ai.mapel}`,
      bodyHtml: markdownToHtml(ai.outputMarkdown),
      meta,
      user: state.user,
      extras
    });
  });

  document.getElementById("ai-word-btn")?.addEventListener("click", () => {
    const extras = getLocalProfileExtras(state.user.id);
    const meta = ai.savedDoc || {
      feature_code: ai.selectedFeature,
      mapel: ai.mapel,
      kelas: ai.kelasLabel,
      semester: ai.semester,
      topik: ai.topik,
      nama_guru: state.user.full_name,
      nama_sekolah: state.user.school_name
    };
    const title = meta.judul || `${ai.selectedFeature}_${ai.mapel}`;
    downloadWordDoc(title, title, ai.outputMarkdown, {
      bodyHtml: markdownToHtml(ai.outputMarkdown),
      meta,
      user: state.user,
      extras
    });
  });

  async function savePerangkatToCloudWithRetry(docPayload) {
    let lastErr = null;
    for (let attempt = 1; attempt <= 2; attempt++) {
      try {
        await sbRequest("perangkat_ajar", {
          method: "POST",
          params: { on_conflict: "id" },
          body: [docPayload],
          prefer: "resolution=merge-duplicates,return=minimal"
        });
        return true;
      } catch (err) {
        lastErr = err;
        if (attempt < 2) {
          await new Promise((r) => setTimeout(r, 800));
        }
      }
    }
    throw lastErr;
  }

  document.getElementById("ai-retry-save-btn")?.addEventListener("click", async () => {
    if (!ai.pendingDoc) return;
    try {
      await savePerangkatToCloudWithRetry(ai.pendingDoc);
      if (!state.documents.some((d) => d.id === ai.pendingDoc.id)) {
        state.documents.unshift(ai.pendingDoc);
      }
      ai.savedDoc = ai.pendingDoc;
      ai.cloudSaveError = "";
      showToast("Berhasil disimpan ke Arsip Database!", "success");
      actions.render();
    } catch (err) {
      ai.cloudSaveError = err.message || "Gagal menyimpan ke Database.";
      showToast(ai.cloudSaveError, "error");
      actions.render();
    }
  });

  document.getElementById("ai-gen-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (typeof navigator !== "undefined" && navigator.onLine === false) {
      showToast("Generate dokumen AI membutuhkan koneksi internet. Data arsip tetap bisa dibuka saat offline.", "error");
      return;
    }
    const topik = String(document.getElementById("ai-topik")?.value || "").trim();
    ai.topik = topik;
    ai.catatanKhusus = String(document.getElementById("ai-catatan")?.value || "").trim();
    if (!topik) {
      showToast("Mohon isi Topik / Materi Pokok terlebih dahulu.", "error");
      return;
    }

    let cfg = getAiConfig(state);
    if (!cfg.configured && typeof navigator !== "undefined" && navigator.onLine !== false) {
      try {
        const rows = await sb.select("dsaku_app_settings", { key: `eq.${AI_CLOUD_SETTINGS_KEY}`, limit: "1" });
        if (Array.isArray(rows) && rows[0]) {
          const nextRows = Array.isArray(state.appSettings)
            ? state.appSettings.filter((s) => s.key !== AI_CLOUD_SETTINGS_KEY)
            : [];
          nextRows.push(rows[0]);
          state.appSettings = nextRows;
          syncWebAiConfigFromSettings(state.appSettings);
          cfg = getAiConfig(state);
        }
      } catch {
        // ignore network fallback
      }
    }
    if (!cfg.configured) {
      if (isAdmin) {
        openCfg();
      } else {
        showToast("Layanan Asisten AI belum diaktifkan oleh Admin. Silakan hubungi Admin.", "error");
      }
      return;
    }

    const quota = getDailyQuotaSummary(state);
    if (quota.isExhausted) {
      showToast("Kuota harian Asisten AI Anda sudah habis. Aktif kembali besok pukul 00.00 WIB.", "error");
      return;
    }

    const feat = ALL_AI_FEATURES.find((f) => f.code === ai.selectedFeature) || AI_FEATURES[0];
    const kelasList = KELAS_BY_JENJANG[ai.jenjang] || KELAS_BY_JENJANG.SD;
    const kelasObj = kelasList.find((k) => k.label === ai.kelasLabel) || kelasList[0];
    const extras = getLocalProfileExtras(state.user.id);

    stopAiTimers();
    ai.generating = true;
    ai.celebrating = false;
    ai.progressPct = 6;
    ai.elapsedSec = 0;
    ai.wordCount = 0;
    ai.showLivePreview = false;
    ai.errorMsg = "";
    ai.cloudSaveError = "";
    ai.outputMarkdown = "";
    ai.savedDoc = null;
    ai.pendingDoc = null;
    activeAbortController = new AbortController();
    actions.render();

    setTimeout(() => {
      document.getElementById("ai-orb-card")?.scrollIntoView({ behavior: "smooth", block: "center" });
    }, 70);

    const startedAtMs = Date.now();
    const expectedChars = expectedCharsForFeature(feat.code);
    let lastPreviewRenderMs = 0;

    activeProgressTimer = setInterval(() => {
      if (!ai.generating || ai.celebrating) return;
      const elapsedMs = Date.now() - startedAtMs;
      ai.elapsedSec = Math.floor(elapsedMs / 1000);
      if (!ai.outputMarkdown) {
        // Glide smoothly from 6% -> 28% over ~9 seconds while waiting for first token
        const ratio = Math.min(1, elapsedMs / 9000);
        const eased = 1 - (1 - ratio) * (1 - ratio);
        const target = 6 + eased * 22;
        if (target > ai.progressPct) ai.progressPct = target;
      } else if (ai.progressPct < 96) {
        // Subtle living creep when stream pauses between chunks
        ai.progressPct = Math.min(96, ai.progressPct + 0.15);
      }
      syncAiOrbDom(ai, feat);
    }, 250);

    let generatedResult = null;
    try {
      generatedResult = await generatePerangkatStream(
        {
          featureCode: feat.code,
          featureLabel: feat.label,
          jenjang: ai.jenjang,
          kelasLabel: kelasObj.label,
          fase: kelasObj.fase,
          mapel: ai.mapel,
          topik,
          semester: ai.semester,
          alokasiWaktu: ai.alokasiWaktu,
          modelPembelajaran: ai.modelPembelajaran,
          catatanKhusus: ai.catatanKhusus,
          namaGuru: state.user.full_name,
          nipGuru: state.user.nip || "-",
          namaSekolah: state.user.school_name || "Sekolah",
          kepalaSekolah: extras.kepalaSekolah || "-",
          nipKepalaSekolah: extras.nipKepalaSekolah || "-",
          kota: extras.kota || "-",
          tahunAjaran: extras.academicYear || "2026/2027",
          options: ai.options
        },
        {
          isAdmin,
          state,
          signal: activeAbortController.signal,
          onModelSwitch: (modelLabel) => {
            ai.activeModelLabel = modelLabel;
            syncAiOrbDom(ai, feat);
          },
          onChunk: (md) => {
            ai.outputMarkdown = md;
            ai.wordCount = countWords(md);
            ai.elapsedSec = Math.floor((Date.now() - startedAtMs) / 1000);
            const ratio = Math.min(1, md.length / expectedChars);
            const eased = 1 - (1 - ratio) * (1 - ratio);
            const target = 30 + eased * 65;
            if (target > ai.progressPct) ai.progressPct = target;
            syncAiOrbDom(ai, feat);

            const now = Date.now();
            if (ai.showLivePreview && now - lastPreviewRenderMs >= 140) {
              lastPreviewRenderMs = now;
              const box = document.getElementById("ai-stream-output");
              if (box) box.innerHTML = markdownToHtml(md);
            }
          }
        }
      );
    } catch (err) {
      if (err.name !== "AbortError") {
        // If text already streamed substantially before network error, preserve it!
        if (ai.outputMarkdown && ai.outputMarkdown.length >= 200) {
          generatedResult = { text: ai.outputMarkdown, modelLabel: ai.activeModelLabel || "Gemini AI" };
        } else {
          ai.errorMsg = err.message || "Gagal menghubungi layanan Gemini AI. Periksa koneksi internet Anda.";
          showToast(ai.errorMsg, "error");
        }
      }
    } finally {
      if (activeProgressTimer) {
        clearInterval(activeProgressTimer);
        activeProgressTimer = null;
      }
    }

    if (generatedResult?.text) {
      ai.outputMarkdown = generatedResult.text;
      ai.wordCount = countWords(generatedResult.text);
      ai.elapsedSec = Math.floor((Date.now() - startedAtMs) / 1000);
      ai.progressPct = 100;
      ai.celebrating = true;
      syncAiOrbDom(ai, feat);

      recordLocalDailyUsage(state.user.id);
      const docPayload = {
        id: generateUuid(),
        feature_code: feat.code,
        judul: `${feat.label} ${ai.mapel} ${kelasObj.label} — ${topik}`.slice(0, 160),
        mapel: ai.mapel,
        kelas: kelasObj.label,
        fase: kelasObj.fase,
        semester: ai.semester,
        topik,
        alokasi_waktu: ai.alokasiWaktu || ((ai.jenjang === "SMA" || ai.jenjang === "SMK") ? "2 x 45 Menit (1 Pertemuan)" : ai.jenjang === "SMP" ? "2 x 40 Menit (1 Pertemuan)" : "2 x 35 Menit (1 Pertemuan)"),
        nama_guru: state.user.full_name,
        nama_sekolah: state.user.school_name || "Sekolah",
        konten: generatedResult.text,
        created_at_ms: Date.now(),
        owner_user_id: state.user.id
      };
      ai.pendingDoc = docPayload;

      // Play the 1.35s celebration animation in parallel with saving to cloud
      const celebrationPromise = new Promise((resolve) => {
        activeCelebrationTimer = setTimeout(() => {
          activeCelebrationTimer = null;
          resolve();
        }, 1350);
      });

      const cloudSavePromise = (async () => {
        try {
          await savePerangkatToCloudWithRetry(docPayload);
          state.documents.unshift(docPayload);
          ai.savedDoc = docPayload;
          ai.cloudSaveError = "";

          // Best-effort activity log matching Android dsaku_activity_logs schema
          sb.upsert("dsaku_activity_logs", {
            id: generateUuid(),
            user_id: state.user.id,
            user_name: state.user.full_name,
            user_email: state.user.email,
            school_name: state.user.school_name || "",
            action_type: "GENERATE_AI",
            action_title: `Generate ${feat.label} (Web)`,
            detail: `${docPayload.judul} (${generatedResult.modelLabel})`,
            created_at_ms: Date.now()
          }).catch(() => {});

          showToast("Perangkat ajar selesai dibuat & otomatis tersimpan ke Cloud!", "success");
        } catch (saveErr) {
          ai.cloudSaveError = saveErr.message || "Gagal menyimpan ke Database (cek koneksi internet).";
          showToast("Perangkat berhasil dibuat! Klik 'Simpan Ulang ke Cloud' untuk menyimpan ke Arsip.", "info");
        }
      })();

      await Promise.all([celebrationPromise, cloudSavePromise]);
    }

    stopAiTimers();
    ai.celebrating = false;
    ai.generating = false;
    activeAbortController = null;
    actions.render();

    if (generatedResult?.text) {
      setTimeout(() => {
        document.getElementById("ai-result-card")?.scrollIntoView({ behavior: "smooth", block: "start" });
      }, 60);
    }
  });
}
