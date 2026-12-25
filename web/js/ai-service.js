/**
 * D'SAKU GURU Web — Asisten AI Perangkat Ajar Service
 * Uses Gemini API streaming (SSE) with automatic model fallback,
 * 1:1 Kurikulum Merdeka 2026 prompts matching Android PerangkatAiService.kt,
 * safe Markdown-to-HTML renderer (headings, lists, tables), and
 * daily per-teacher AI quota checking synchronized with Supabase dsaku_app_settings.
 */
import { esc } from "./helpers.js";

const LS_AI_CFG_KEY = "dsaku_web_ai_cfg";
const LS_AI_USAGE_KEY = "dsaku_web_ai_daily_usage";

const GEMINI_MODELS = [
  { id: "gemini-3.8-flash", label: "Gemini 3.8 Flash (Utama)" },
  { id: "gemini-4-hydrogen", label: "Gemini 4 Hydrogen (Cadangan 1)" },
  { id: "gemini-3.5-flash-lite", label: "Gemini 3.5 Flash-Lite (Cadangan 2)" },
  { id: "gemini-2.5-flash", label: "Gemini 2.5 Flash (Cadangan 3)" }
];

const SYSTEM_PROMPT = `Anda adalah pakar kurikulum pendidikan dasar dan menengah Indonesia (Kurikulum Merdeka SD, SMP & SMA standar 2026 serta pendekatan Pembelajaran Mendalam / Deep Learning).
Tugas Anda menyusun perangkat pembelajaran Guru SD (Kelas 1-6, Fase A/B/C, 35 menit/JP), Guru SMP (Kelas 7-9, Fase D, 40 menit/JP), dan Guru SMA (Kelas 10-12, Fase E/F, 45 menit/JP) yang TERSUSUN SANGAT RAPI DAN SIAP CETAK (untuk ekspor Word .doc dan PDF A4):
1. Mulai langsung dari isi dokumen resmi tanpa kata pengantar percakapan (jangan tulis "Halo", "Berikut ini...", atau emoji).
2. Gunakan struktur hierarki resmi yang rapi dengan Markdown murni: # untuk judul bagian utama, ## untuk subbagian (A., B., C., dst.), ### untuk rincian, serta daftar bernomor/poin (-) yang sistematis.
3. Gunakan tabel Markdown standar (| Kolom 1 | Kolom 2 |) untuk rincian yang cocok berbentuk tabel seperti Langkah Pembelajaran & Alokasi Waktu, Silabus ATP Plus, Kisi-Kisi Soal, Rubrik Penilaian, PROTA, dan PROSEM.
4. DILARANG KERAS menggunakan tag atau kode HTML apa pun di seluruh dokumen (JANGAN pernah menulis <br>, <br/>, <p>, <b>, <i>, <u>, <ul>, <li>, <ol>, <table>, <tr>, <td>, <div>, <span>, <hr>, <h1>-<h6>, <sup>, <sub>, maupun entitas HTML seperti &nbsp; atau &amp;). Di dalam sel tabel Markdown, pisahkan poin dengan tanda titik koma (;) atau penomoran biasa dalam satu baris tanpa <br>.
5. JANGAN menulis ulang kop surat atau blok tanda tangan ASCII di bagian akhir karena sistem cetak A4 dan ekspor Word akan menempelkan Kop Surat Sekolah, Tabel Identitas resmi, dan Blok Pengesahan Kepala Sekolah & Guru 2 kolom secara otomatis.
6. Sesuaikan kedalaman materi, gaya bahasa, dan kompleksitas HOTS dengan jenjang (SD konkret & ramah anak; SMP analitis, kontekstual, kritis & kolaboratif; SMA kritis mendalam, berbasis riset/bukti, dan berorientasi kesiapan studi lanjut/dunia kerja).`;

function cleanSecret(raw, prefix) {
  return String(raw || "")
    .trim()
    .replace(new RegExp(`^${prefix}=`, "i"), "")
    .trim()
    .replace(/^["']|["']$/g, "");
}

function parseApiKeyList(raw) {
  const parts = String(raw || "")
    .split(/[\r\n,;]+/)
    .map((item) => cleanSecret(item, "GEMINI_API_KEY"))
    .filter(Boolean);
  return Array.from(new Set(parts));
}

export function getAiConfig() {
  const fromWindow = window.DSAKU_CONFIG || {};
  let fromLocal = {};
  try {
    fromLocal = JSON.parse(localStorage.getItem(LS_AI_CFG_KEY) || "{}");
  } catch {
    fromLocal = {};
  }
  const localKeys = [
    ...parseApiKeyList(fromLocal.GEMINI_API_KEY),
    ...(Array.isArray(fromLocal.GEMINI_API_KEYS) ? parseApiKeyList(fromLocal.GEMINI_API_KEYS.join("\n")) : [])
  ];
  const deployKeys = [
    ...parseApiKeyList(fromWindow.GEMINI_API_KEY),
    ...(Array.isArray(fromWindow.GEMINI_API_KEYS) ? parseApiKeyList(fromWindow.GEMINI_API_KEYS.join("\n")) : [])
  ];
  const apiKeys = Array.from(new Set(localKeys.length ? localKeys : deployKeys));
  const apiKey = apiKeys[0] || "";
  const proxyUrl = cleanSecret(fromLocal.AI_PROXY_URL || fromWindow.AI_PROXY_URL || "", "AI_PROXY_URL").replace(/\/+$/, "");
  const configured = Boolean(apiKeys.length || proxyUrl);
  return {
    apiKey,
    apiKeys,
    proxyUrl,
    configured,
    source: localKeys.length || fromLocal.AI_PROXY_URL ? "browser" : configured ? "deploy" : "none"
  };
}

export function saveAiConfigOverride(apiKeyOrList, proxyUrl = "") {
  const keys = parseApiKeyList(apiKeyOrList);
  const p = cleanSecret(proxyUrl, "AI_PROXY_URL").replace(/\/+$/, "");
  if (!keys.length && !p) {
    localStorage.removeItem(LS_AI_CFG_KEY);
    return;
  }
  localStorage.setItem(LS_AI_CFG_KEY, JSON.stringify({
    GEMINI_API_KEY: keys[0] || "",
    GEMINI_API_KEYS: keys,
    AI_PROXY_URL: p
  }));
}

/* ==========================================================================
   DAILY QUOTA TRACKING (Synced with Android TeacherDailyQuotaManager.kt)
   ========================================================================== */
function getTodayKey() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

function getLocalDailyUsage(uid) {
  try {
    const map = JSON.parse(localStorage.getItem(LS_AI_USAGE_KEY) || "{}");
    const rec = map[uid];
    if (rec && rec.date === getTodayKey()) return Number(rec.count || 0);
  } catch {
    // ignore
  }
  return 0;
}

export function recordLocalDailyUsage(uid) {
  try {
    const map = JSON.parse(localStorage.getItem(LS_AI_USAGE_KEY) || "{}");
    const today = getTodayKey();
    const prev = map[uid]?.date === today ? Number(map[uid].count || 0) : 0;
    map[uid] = { date: today, count: prev + 1 };
    localStorage.setItem(LS_AI_USAGE_KEY, JSON.stringify(map));
  } catch {
    // ignore
  }
}

export function getDailyQuotaSummary(state) {
  const u = state.user;
  if (!u) return { usedToday: 0, dailyLimit: 2, isUnlimited: false, isAdminExempt: false, isExhausted: false, remaining: 2 };

  let defaultLimit = 2;
  let adminExempt = true;
  let perUserLimits = {};

  const androidPolicyRow = (state.appSettings || []).find((s) => s.key === "ai_quota_policy");
  if (androidPolicyRow?.value) {
    try {
      const parsed = JSON.parse(androidPolicyRow.value);
      if (parsed && typeof parsed === "object") {
        if (Number(parsed.defaultDailyLimit) > 0) defaultLimit = Number(parsed.defaultDailyLimit);
        if (typeof parsed.adminExempt === "boolean") adminExempt = parsed.adminExempt;
        if (parsed.perUserLimits && typeof parsed.perUserLimits === "object") perUserLimits = parsed.perUserLimits;
      }
    } catch {
      // ignore
    }
  } else {
    const webQuotaRow = (state.appSettings || []).find((s) => s.key === "daily_ai_quota_per_teacher");
    if (webQuotaRow?.value && Number(webQuotaRow.value) > 0) {
      defaultLimit = Number(webQuotaRow.value);
    }
  }

  const isAdmin = u.role_code === "ADMIN";
  const override = perUserLimits[u.id];
  const isUnlimited = (adminExempt && isAdmin) || Number(override) === -1;
  const dailyLimit = !isUnlimited && Number(override) > 0 ? Number(override) : defaultLimit;

  const startOfDayMs = new Date().setHours(0, 0, 0, 0);
  const cloudUsedToday = (state.documents || []).filter((d) => Number(d.created_at_ms || 0) >= startOfDayMs).length;
  const usedToday = Math.max(cloudUsedToday, getLocalDailyUsage(u.id));
  const remaining = isUnlimited ? 9999 : Math.max(0, dailyLimit - usedToday);

  return {
    usedToday,
    dailyLimit,
    isUnlimited,
    isAdminExempt: adminExempt && isAdmin,
    isExhausted: !isUnlimited && usedToday >= dailyLimit,
    remaining
  };
}

/* ==========================================================================
   MARKDOWN SANITIZER & SAFE HTML RENDERER (Tables, Headings, Lists, Bold)
   ========================================================================== */
export function sanitizeMarkdownHtml(raw) {
  return String(raw || "")
    .replace(/<br\s*\/?>/gi, "; ")
    .replace(/<\/?(?:p|div|span|b|strong|i|em|u|ul|ol|li|table|thead|tbody|tr|th|td|hr|h[1-6]|sup|sub)[^>]*>/gi, "")
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .trim();
}

function renderInlineMd(text) {
  let s = esc(text);
  s = s.replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>");
  s = s.replace(/__(.+?)__/g, "<strong>$1</strong>");
  s = s.replace(/(?<!\*)\*(?!\s)(.+?)(?<!\s)\*(?!\*)/g, "<em>$1</em>");
  s = s.replace(/`([^`]+)`/g, "<code>$1</code>");
  return s;
}

export function markdownToHtml(rawMarkdown) {
  const clean = sanitizeMarkdownHtml(rawMarkdown);
  if (!clean) return "";
  const lines = clean.split(/\r?\n/);
  const out = [];
  let i = 0;

  const isTableSep = (line) => /^\s*\|?[\s:-]+\|[\s|:-]*$/.test(line);
  const splitRow = (line) => {
    const trimmed = line.trim().replace(/^\|/, "").replace(/\|$/, "");
    return trimmed.split("|").map((c) => c.trim());
  };

  while (i < lines.length) {
    const line = lines[i];
    const trimmed = line.trim();

    if (!trimmed) {
      i++;
      continue;
    }

    // Horizontal rule
    if (/^(-{3,}|\*{3,}|_{3,})$/.test(trimmed)) {
      out.push("<hr />");
      i++;
      continue;
    }

    // Markdown Table
    if (trimmed.includes("|") && i + 1 < lines.length && isTableSep(lines[i + 1])) {
      const headers = splitRow(trimmed);
      i += 2;
      const rows = [];
      while (i < lines.length && lines[i].trim().includes("|") && lines[i].trim() !== "") {
        rows.push(splitRow(lines[i]));
        i++;
      }
      out.push(
        `<div class="md-table-wrap"><table class="md-table"><thead><tr>${headers
          .map((h) => `<th>${renderInlineMd(h)}</th>`)
          .join("")}</tr></thead><tbody>${rows
          .map((r) => `<tr>${headers.map((_, idx) => `<td>${renderInlineMd(r[idx] || "")}</td>`).join("")}</tr>`)
          .join("")}</tbody></table></div>`
      );
      continue;
    }

    // Headings
    const hMatch = trimmed.match(/^(#{1,4})\s+(.+)$/);
    if (hMatch) {
      const lvl = Math.min(4, hMatch[1].length);
      out.push(`<h${lvl}>${renderInlineMd(hMatch[2])}</h${lvl}>`);
      i++;
      continue;
    }

    // Unordered list
    if (/^[-*•]\s+/.test(trimmed)) {
      const items = [];
      while (i < lines.length && /^[-*•]\s+/.test(lines[i].trim())) {
        items.push(`<li>${renderInlineMd(lines[i].trim().replace(/^[-*•]\s+/, ""))}</li>`);
        i++;
      }
      out.push(`<ul>${items.join("")}</ul>`);
      continue;
    }

    // Ordered list
    if (/^\d+[.)]\s+/.test(trimmed)) {
      const items = [];
      while (i < lines.length && /^\d+[.)]\s+/.test(lines[i].trim())) {
        items.push(`<li>${renderInlineMd(lines[i].trim().replace(/^\d+[.)]\s+/, ""))}</li>`);
        i++;
      }
      out.push(`<ol>${items.join("")}</ol>`);
      continue;
    }

    // Paragraph
    const pLines = [renderInlineMd(trimmed)];
    i++;
    while (
      i < lines.length &&
      lines[i].trim() !== "" &&
      !/^(#{1,4}\s+|[-*•]\s+|\d+[.)]\s+|-{3,}$)/.test(lines[i].trim()) &&
      !(lines[i].includes("|") && i + 1 < lines.length && isTableSep(lines[i + 1]))
    ) {
      pLines.push(renderInlineMd(lines[i].trim()));
      i++;
    }
    out.push(`<p>${pLines.join("<br />")}</p>`);
  }

  return out.join("\n");
}

/* ==========================================================================
   CURRICULUM PROMPT BUILDER (1:1 Android PerangkatAiService.kt)
   ========================================================================== */
function getSkStructureGuidance(jenisSk) {
  const j = String(jenisSk || "").toLowerCase();
  if (j.includes("spmb") || j.includes("ppdb")) {
    return "Lampiran I: Susunan Panitia SPMB/PPDB (No, Nama, NIP, Jabatan Dinas, Jabatan Panitia, Uraian Tugas); Lampiran II: Jadwal Pelaksanaan & Jalur Pendaftaran (Domisili/Afirmasi/Prestasi/Mutasi), Kuota `[...]`, dan Daftar Berkas Persyaratan.";
  }
  if (j.includes("pembagian tugas")) {
    return "Lampiran I: Rekapitulasi Pembagian Tugas Mengajar (No, Nama/Placeholder, NIP, Gol/Status, Mapel, Rombel, Total JP/Minggu); Lampiran II: Daftar Tugas Tambahan (Wakasek, Wali Kelas, Kepala Perpus/Lab, Guru Piket) & Jadwal Pengawasan.";
  }
  if (j.includes("bosp") || j.includes("bos")) {
    return "Lampiran I: Susunan Tim Manajemen BOSP/BOS (Penanggung Jawab, Bendahara, Anggota/Perwakilan Komite); Lampiran II: Matriks Uraian Tugas Pengelolaan, Pengadministrasian, Pelaporan & Pemeriksaan Kas.";
  }
  if (j.includes("tppk")) {
    return "Lampiran I: Susunan Tim TPPK (unsur Pendidik, Komite/Orang Tua, Tendik sesuai ketentuan pencegahan kekerasan di satuan pendidikan); Lampiran II: Alur Penanganan Laporan, Perlindungan Korban & Kontak Pengaduan Sekolah.";
  }
  if (j.includes("asesmen") || j.includes("ujian")) {
    return "Lampiran I: Susunan Panitia Asesmen/Ujian (Penanggung Jawab, Ketua, Sekretaris, Bendahara, Seksi Naskah/Pengawas/Korektor); Lampiran II: Rincian Tugas, Jadwal Pelaksanaan & Pakta Integritas Pengawas.";
  }
  if (j.includes("kurikulum") || j.includes("ksp") || j.includes("kosp")) {
    return "Lampiran I: Susunan Tim Pengembang Kurikulum Satuan Pendidikan (Kepala Sekolah, Guru, BK, Komite, Pengawas/Narasumber); Lampiran II: Jadwal Review, Revisi & Pengesahan KSP.";
  }
  if (j.includes("kelulusan") || j.includes("kenaikan")) {
    return "Lampiran I: Kriteria Kelulusan/Kenaikan Kelas & Rekap Hasil Rapat Pleno Dewan Guru (`[Jumlah Peserta]`, `[Lulus/Naik]`, `[Persentase]`); Lampiran II: Daftar Penetapan Peserta Didik dengan placeholder `[Nama Siswa]`, `[NISN]`, `[Keterangan]`.";
  }
  if (j.includes("mpls")) {
    return "Lampiran I: Susunan Panitia MPLS & Pendamping; Lampiran II: Rancangan Rundown Kegiatan Ramah Anak (Bebas Perpeloncoan) Hari 1–3.";
  }
  if (j.includes("operator") || j.includes("dapodik") || j.includes(" it")) {
    return "Lampiran I: Penugasan Operator Sekolah, Admin Dapodik/ARKAS/Rapor & Tim IT; Lampiran II: Matriks Sistem Aplikasi, Tanggung Jawab Keamanan Data & Jadwal Pemutakhiran.";
  }
  if (j.includes("non-asn") || j.includes("gtt") || j.includes("ptt") || j.includes("pengangkatan")) {
    return "Lampiran I: Data Penugasan GTK Non-ASN (`[Nama]`, `[NUPTK/NIK]`, `[Pendidikan]`, `[Tugas/Mapel]`, `[Sumber Honor]`, `[TMT]`) serta Klausul Evaluasi Kinerja Berkala.";
  }
  if (j.includes("ekstrakurikuler") || j.includes("p5") || j.includes("kokurikuler")) {
    return "Lampiran I: Daftar Pembina Ekstrakurikuler & Koordinator Projek P5/Kokurikuler (No, Nama, NIP, Bidang/Tema, Hari Latihan, Target Capaian); Lampiran II: Uraian Tugas & Format Jurnal Pembinaan.";
  }
  if (j.includes("wali kelas") || j.includes("piket") || j.includes("osis")) {
    return "Lampiran I: Daftar Wali Kelas & Rombel Binaan; Lampiran II: Jadwal Guru Piket Harian & Susunan Pembina OSIS/MPK.";
  }
  if (j.includes("akreditasi") || j.includes("eds") || j.includes("mutu")) {
    return "Lampiran I: Susunan Tim Penjaminan Mutu, EDS & Akreditasi; Lampiran II: Pembagian Koordinator Bukti Fisik per Komponen Mutu & Jadwal Persiapan Visitasi.";
  }
  return "Lampiran I: Tabel Susunan Tim / Penugasan (No, Nama/Placeholder, NIP, Jabatan Dinas, Jabatan Tim/Panitia, Uraian Tugas Pokok); Lampiran II: Jadwal Pelaksanaan & Indikator Pelaporan.";
}

function getSuratStructureGuidance(jenisSurat) {
  const j = String(jenisSurat || "").toLowerCase();
  if (j.includes("keterangan lulus") || j.includes("skl")) {
    return "1. Kop Surat Sekolah & Judul SURAT KETERANGAN LULUS (`[Nomor Surat]`); 2. Pernyataan resmi 'Yang bertanda tangan di bawah ini...' + Biodata (`[Nama]`, `[TTL]`, `[NIS/NISN]`, `[Asal Sekolah]`); 3. Dasar rapat pleno & pernyataan LULUS; 4. Tabel Daftar Nilai Rata-rata Ujian/Rapor placeholder; 5. Tanggal, Tanda Tangan Kepala Sekolah & Pas Foto `[3x4]`.";
  }
  if (j.includes("keterangan aktif") || j.includes("kelakuan baik") || j.includes("pengalaman mengajar")) {
    return "1. Kop Surat Sekolah & Judul Surat Keterangan (`[Nomor Surat]`); 2. Identitas Kepala Sekolah (pemberi keterangan); 3. Biodata lengkap yang diterangkan (`[Nama]`, `[TTL]`, `[NIS/NISN atau NIP/NUPTK]`, `[Kelas/Jabatan]`); 4. Pernyataan resmi status aktif/berkelakuan baik/pengalaman mengajar & keperluan surat; 5. Penutup & Blok Tanda Tangan Kepala Sekolah.";
  }
  if (j.includes("surat tugas") || j.includes("sppd")) {
    return "1. Kop Surat Sekolah & Judul SURAT TUGAS (`[Nomor Surat]`); 2. Bagian **Dasar** (undangan/surat dinas terkait); 3. Bagian **MEMERINTAHKAN / MENUGASKAN Kepada** (Tabel: No, Nama/Placeholder, NIP, Pangkat/Gol, Jabatan); 4. Bagian **Untuk** (uraian tugas, hari/tanggal, waktu, tempat, kewajiban laporan hasil); 5. Penutup, Tanda Tangan Kepala Sekolah & Opsional Kolom Verifikasi Tujuan (SPPD).";
  }
  if (j.includes("pindah") || j.includes("mutasi")) {
    return "1. Kop Surat Sekolah & Metadata (`Nomor`, `Perihal: Surat Keterangan Pindah/Mutasi Sekolah`); 2. Identitas Siswa (`[Nama]`, `[TTL]`, `[NIS/NISN]`, `[Kelas]`, `[Nama Orang Tua]`); 3. Sekolah Tujuan (`[Nama Sekolah Tujuan]`, `[Alamat]`, `[Alasan Mutasi]`); 4. Pernyataan kelengkapan berkas (Rapor, Buku Induk, Validasi Dapodik); 5. Penutup, Tanda Tangan Kepala Sekolah & Tembusan.";
  }
  if (j.includes("kuasa") || j.includes("mandat")) {
    return "1. Kop Surat Sekolah & Judul SURAT KUASA (`[Nomor Surat]`); 2. Identitas Pihak Pertama (Pemberi Kuasa — Kepala Sekolah); 3. Identitas Pihak Kedua (Penerima Kuasa — `[Nama/NIP/Jabatan]`); 4. Uraian batas kewenangan & jangka waktu berlaku; 5. Klausul pertanggungjawaban & Blok Tanda Tangan Kedua Pihak beserta `[Meterai Rp10.000]`.";
  }
  if (j.includes("berita acara")) {
    return "1. Kop Surat Sekolah & Judul BERITA ACARA (`[Nomor]`); 2. Kalimat pembuka ('Pada hari ini [Hari], tanggal [Tanggal]...'); 3. Identitas Pihak Pertama & Pihak Kedua (atau pimpinan kegiatan); 4. Uraian hasil kegiatan / daftar barang serah terima dalam tabel; 5. Penutup & Blok Tanda Tangan Pihak Pertama, Pihak Kedua, Saksi-saksi & Kepala Sekolah.";
  }
  if (j.includes("panggilan orang tua") || j.includes("teguran")) {
    return "1. Kop Surat Sekolah & Metadata (`Nomor`, `Sifat: Penting/Rahasia`, `Lampiran`, `Perihal`, `Kepada Yth.`); 2. Pembuka formal, empatik namun tegas; 3. Uraian keperluan/pembinaan secara objektif tanpa mencantumkan stigma/nama siswa lain; 4. Jadwal pertemuan (`[Hari/Tanggal]`, `[Waktu]`, `[Tempat]`) atau langkah perbaikan yang diharapkan; 5. Penutup, Tanda Tangan & Tembusan.";
  }
  if (j.includes("dispensasi")) {
    return "1. Kop Surat Sekolah & Judul SURAT DISPENSASI (`[Nomor Surat]`); 2. Dasar pelaksanaan lomba/kegiatan resmi; 3. Tabel daftar siswa yang diberi dispensasi (`[No]`, `[Nama]`, `[NISN]`, `[Kelas]`, `[Keterangan]`); 4. Rentang tanggal/jam dispensasi & keterangan tetap mengikuti penilaian susulan bila diperlukan; 5. Tanda Tangan Kepala Sekolah.";
  }
  return "1. Kop Surat Sekolah Lengkap & Metadata Surat (Nomor, Sifat, Lampiran, Perihal, Kepada Yth.); 2. Paragraf Pembuka formal, santun, dan jelas; 3. Isi Pokok / Rincian Jadwal / Permohonan / Daftar Lampiran Terstruktur; 4. Paragraf Penutup & Kontak Konfirmasi Tata Usaha; 5. Blok Tanda Tangan Kepala Sekolah & Tembusan.";
}

export function buildPerangkatPrompt(req) {
  const jenjangCode = String(req.jenjang || "SD").toUpperCase();
  const isSd = jenjangCode === "SD";
  const isSma = jenjangCode === "SMA";
  const jpMinutes = isSd ? 35 : isSma ? 45 : 40;
  const jenjangFullLabel = isSd
    ? "Sekolah Dasar (SD/MI)"
    : isSma
    ? "Sekolah Menengah Atas (SMA/MA)"
    : "Sekolah Menengah Pertama (SMP/MTs)";
  const peranGuru = isSd ? "Guru Kelas" : "Guru Mata Pelajaran";
  const karakterSiswa = isSd
    ? "ramah anak SD, konkret, visual, dan menyenangkan"
    : isSma
    ? `analitis dan mendalam untuk peserta didik SMA ${req.fase || "Fase E/F"}, mendorong berpikir kritis tingkat tinggi (HOTS), riset berbasis bukti, serta kesiapan studi lanjut/karier`
    : "kontekstual untuk remaja SMP Fase D, mendorong penalaran kritis, literasi-numerasi, dan pemecahan masalah nyata";
  const o = req.options || {};

  let detailKhusus = `- Semester: ${req.semester}\n- Alokasi Waktu: ${req.alokasiWaktu}\n- Model / Pendekatan Pembelajaran: ${req.modelPembelajaran}`;
  let tugasSpesifik = "";

  switch (req.featureCode) {
    case "PAKET_LENGKAP": {
      const komponen = o.komponenPaket?.length ? o.komponenPaket : ["RPP / Modul Ajar", "Silabus ATP Plus", "Bahan Ajar Siswa", "Mini LKPD", "Soal Evaluasi & Kunci"];
      detailKhusus += `\n- Komponen Paket Dipilih: ${komponen.join(", ")}`;
      tugasSpesifik = `Buat **PAKET PERANGKAT PEMBELAJARAN LENGKAP ${req.jenjang} (1-KLIK)** dalam satu dokumen terstruktur untuk ${req.kelasLabel} (${req.fase}) memuat komponen: ${komponen.join(", ")}. Susun utuh, rapi, operasional, ${karakterSiswa}, lengkap dengan langkah pembelajaran (${req.modelPembelajaran}), tabel alokasi waktu, materi inti, aktivitas kelompok, serta evaluasi & kunci jawaban.`;
      break;
    }
    case "CP": {
      const cakupan = o.cakupanCp || "Satu Elemen / Topik Pilihan";
      detailKhusus = `- Semester: ${req.semester}\n- Cakupan Analisis CP: ${cakupan}`;
      tugasSpesifik = `Buat **DOKUMEN ANALISIS CAPAIAN PEMBELAJARAN (CP) KURIKULUM MERDEKA ${req.jenjang} 2026** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) dengan cakupan **${cakupan}**:\n1. Identitas Dokumen CP, Rasional Mata Pelajaran & Deskripsi Umum ${req.fase}\n2. Rumusan Resmi Capaian Pembelajaran (CP) per Elemen terkait "${req.topik}"\n3. Tabel Bedah / Analisis CP memuat Kompetensi & Kata Kerja Operasional, Konten / Lingkup Materi Esensial, Keterkaitan Lintas Fase, dan Pemetaan Profil Pelajar Pancasila\n4. Rekomendasi Strategi Pencapaian CP & Catatan Diferensiasi bagi Guru ${req.jenjang}.`;
      break;
    }
    case "TP": {
      const target = o.jumlahTpTarget || "5–6 TP";
      const orientasi = o.orientasiTp || "Kompetensi + Lingkup Materi (Standar)";
      detailKhusus = `- Semester: ${req.semester}\n- Target Jumlah TP: ${target}\n- Pendekatan Perumusan TP: ${orientasi}`;
      tugasSpesifik = `Buat **DOKUMEN RUMUSAN TUJUAN PEMBELAJARAN (TP) KURIKULUM MERDEKA ${req.jenjang} 2026** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) ${req.semester} materi "${req.topik}":\n1. Identitas Dokumen & Kutipan Singkat CP Acuan\n2. Rumuskan **${target}** Tujuan Pembelajaran operasional & terukur dengan pendekatan **${orientasi}**\n3. Sajikan dalam tabel Markdown lengkap: Kode TP, Elemen CP, Rumusan TP, Level Kognitif (LOTS–HOTS), Indikator Ketercapaian (IKTP), dan Saran Asesmen\n4. Catatan Penguatan Pemahaman Bermakna & Kesiapan Belajar Siswa.`;
      break;
    }
    case "ATP": {
      const cakupan = o.cakupanAtp || "Satu Semester Penuh";
      const jp = o.jpPerMinggu || "4 JP / Minggu";
      const pola = o.polaPengurutanAtp || "Konkret ke Abstrak / Mudah ke Kompleks";
      detailKhusus = `- Cakupan Alur ATP: ${cakupan}\n- Beban Jam Pelajaran: ${jp}\n- Pola Pengurutan Alur: ${pola}`;
      tugasSpesifik = `Buat **ALUR TUJUAN PEMBELAJARAN (ATP) KURIKULUM MERDEKA ${req.jenjang} 2026** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) cakupan **${cakupan}**, beban **${jp}** (${jpMinutes} menit/JP), pola **${pola}**:\n1. Identitas ATP, Rasional Pengurutan & Total Estimasi JP\n2. Tabel Alur Tujuan Pembelajaran lengkap berurutan: No/Urutan, Kode TP, Elemen CP & Rumusan TP terkait "${req.topik}", Lingkup Materi & Kata Kunci, Alokasi Waktu (JP), Minggu Pelaksanaan, Profil Pelajar Pancasila, dan Asesmen\n3. Diagram Alur Ringkas (Tahap 1 -> Tahap 2 -> dst.).`;
      break;
    }
    case "PROTA": {
      const jp = o.jpPerMinggu || "4 JP / Minggu";
      const minggu = o.mingguEfektifTahunan || "36 Minggu Efektif";
      const p5 = o.sertakanKokurikulerP5 !== false;
      detailKhusus = `- Beban Jam Pelajaran: ${jp}\n- Minggu Efektif Setahun: ${minggu}\n- Alokasi Kokurikuler / P5: ${p5 ? "Sertakan proporsi P5/Kokurikuler" : "Fokus Intrakurikuler saja"}`;
      tugasSpesifik = `Buat **PROGRAM TAHUNAN (PROTA) STANDAR 2026** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) beban **${jp}** dan **${minggu}**:\n1. Identitas PROTA & Perhitungan Rincian Minggu Efektif serta Total JP Tahun Ajaran ${req.tahunAjaran}\n2. Tabel Distribusi Materi & TP Semester 1 (Ganjil) lengkap Alokasi JP (memuat fokus "${req.topik}")\n3. Tabel Distribusi Materi & TP Semester 2 (Genap) lengkap Alokasi JP\n4. Rekapitulasi Total Jam Pelajaran (JP) ${p5 ? "Intrakurikuler dan Kokurikuler/P5 secara proporsional" : "Intrakurikuler murni"}.`;
      break;
    }
    case "PROSEM": {
      const jp = o.jpPerMinggu || "4 JP / Minggu";
      const minggu = o.mingguEfektifSemester || "18 Minggu Efektif";
      detailKhusus = `- Semester: ${req.semester}\n- Beban Jam Pelajaran: ${jp}\n- Minggu Efektif Semester: ${minggu}`;
      tugasSpesifik = `Buat **PROGRAM SEMESTER (PROSEM) TERINTEGRASI PROTA STANDAR 2026** untuk ${req.semester} jenjang ${req.jenjang} beban **${jp}** dan **${minggu}**:\n1. Identitas PROSEM & Analisis Hari/Minggu Efektif ${req.semester}\n2. Tabel Pemetaan TP, Topik/Subtopik (memuat "${req.topik}"), Alokasi JP, dan Distribusi Jadwal per Bulan & Minggu (M1–M4)\n3. Jadwal Agenda Evaluasi (Asesmen Formatif, Sumatif Lingkup Materi, STS/PTS, SAS/PAS)\n4. Catatan Fleksibilitas Kurikulum.`;
      break;
    }
    case "SILABUS": {
      const cakupan = o.cakupanSilabus || "Satu Semester Penuh";
      const media = o.fokusMediaSilabus || "Kombinasi Digital & Alat Peraga Konkret";
      detailKhusus = `- Cakupan Silabus: ${cakupan}\n- Model Pembelajaran Utama: ${req.modelPembelajaran}\n- Fokus Rekomendasi Media: ${media}`;
      tugasSpesifik = `Buat **SILABUS MODERN BERFORMAT ATP PLUS & REKOMENDASI MEDIA KREATIF** untuk Guru ${req.jenjang} cakupan **${cakupan}**:\n1. Identitas Silabus & Deskripsi Umum ${req.fase}\n2. Tabel Pemetaan Elemen, CP, TP, dan ATP\n3. Rincian Unit Pembelajaran dalam tabel: Materi Pokok, Indikator Pencapaian, Kegiatan Pembelajaran Aktif (${req.modelPembelajaran}), Profil Pelajar Pancasila, Asesmen, dan Alokasi Waktu\n4. Rekomendasi Media Pembelajaran Kreatif fokus **${media}** & Daftar Sumber Belajar.`;
      break;
    }
    case "RPP": {
      const fokus = o.fokusStrategiRpp || "Pembelajaran Mendalam (Deep Learning)";
      detailKhusus += `\n- Fokus Strategi Utama: ${fokus}`;
      tugasSpesifik = `Buat **RENCANA PELAKSANAAN PEMBELAJARAN (RPP) KURIKULUM MERDEKA ${req.jenjang} 2026** dengan fokus utama **${fokus}** yang rinci, kreatif, dan siap ajar:\n1. Identitas RPP lengkap (${req.kelasLabel} / ${req.fase})\n2. Capaian Pembelajaran (CP) & Tujuan Pembelajaran (TP) terukur (ABCD)\n3. Profil Pelajar Pancasila & Pemahaman Bermakna\n4. Sarana, Prasarana, dan Media Pembelajaran Kreatif\n5. Langkah Pembelajaran fokus **${fokus}** dengan model ${req.modelPembelajaran} (Pendahuluan, Inti dengan sintaks lengkap, Penutup & Refleksi Guru/Siswa) lengkap dalam tabel estimasi menit\n6. Instrumen Asesmen (Diagnostik, Formatif, Sumatif) + Rubrik Penilaian Sikap, Pengetahuan, Keterampilan\n7. Tindak Lanjut Remedial & Pengayaan.`;
      break;
    }
    case "MODUL_AJAR": {
      const bag = o.kelengkapanModul?.length ? o.kelengkapanModul : ["Peta Konsep", "Bahan Bacaan Siswa", "LKPD Mini", "Glosarium", "Refleksi & Uji Pemahaman"];
      detailKhusus += `\n- Komponen Modul Wajib: ${bag.join(", ")}`;
      tugasSpesifik = `Buat **MODUL AJAR & BAHAN AJAR INTERAKTIF ${req.jenjang}** yang lengkap dan ${karakterSiswa} menggunakan model ${req.modelPembelajaran}, mencakup: ${bag.join(", ")}. Sertakan Informasi Umum, TP, Pertanyaan Pemantik, Langkah Pembelajaran, Uraian Materi + contoh nyata, LKPD Mini, Glosarium, Uji Pemahaman + Kunci Jawaban, serta Refleksi & Remedial/Pengayaan.`;
      break;
    }
    case "BAHAN_AJAR": {
      const gaya = o.gayaBahanAjar || "Narasi Ringkas & Contoh Nyata";
      const dalam = o.kedalamanBahanAjar || "Menengah / Standar Kurikulum";
      detailKhusus = `- Gaya Penyajian: ${gaya}\n- Tingkat Kedalaman: ${dalam}`;
      tugasSpesifik = `Buat **BAHAN AJAR & RINGKASAN MATERI SISWA ${req.jenjang}** gaya **${gaya}** dan kedalaman **${dalam}** yang ${karakterSiswa}:\n1. Judul Bahan Ajar, Tujuan Belajar & Pengantar Kontekstual\n2. Peta Konsep / Kerangka Materi terstruktur\n3. Uraian Materi Lengkap disertai contoh konkret kehidupan sehari-hari\n4. Rubrik 'Tahukah Kamu?' berisi fakta menarik\n5. Glosarium Istilah Penting & Rangkuman Poin Inti\n6. Latihan Pemahaman Cepat (5 soal) + Kunci Jawaban Singkat.`;
      break;
    }
    case "LKPD": {
      const format = o.formatLkpd || "Kelompok / Kolaboratif";
      const akt = o.jenisAktivitasLkpd || "Eksperimen / Eksplorasi Kontekstual";
      detailKhusus = `- Format Pengerjaan: ${format}\n- Jenis Aktivitas: ${akt}\n- Alokasi Waktu: ${req.alokasiWaktu}`;
      tugasSpesifik = `Buat **LEMBAR KERJA PESERTA DIDIK (LKPD) — ${format.toUpperCase()}** bertema **${akt}** siap cetak untuk ${req.kelasLabel}:\n1. Header LKPD (${format.toLowerCase().includes("individu") ? "Nama Siswa, Kelas, Tanggal" : "Nama Kelompok, Anggota, Kelas, Tanggal"}, Tujuan Aktivitas)\n2. Petunjuk Pengerjaan yang jelas dan ${karakterSiswa}\n3. Daftar Alat, Bahan, atau Sumber Data yang Dibutuhkan\n4. Langkah Kegiatan / Tantangan terstruktur dengan ruang pengamatan/jawaban\n5. Pertanyaan Pemandu Diskusi / Refleksi & Kotak Kesimpulan\n6. Tabel Rubrik Penilaian Aktivitas & Kunci Jawaban Panduan Guru.`;
      break;
    }
    case "KKTP": {
      const pend = o.pendekatanKktp || "Rubrik Penilaian (4 Level)";
      const batas = o.batasTuntasKktp || "Minimal 75% (Cakap)";
      detailKhusus = `- Pendekatan KKTP: ${pend}\n- Batas Ketuntasan: ${batas}`;
      tugasSpesifik = `Buat **KRITERIA KETERCAPAIAN TUJUAN PEMBELAJARAN (KKTP) STANDAR 2026** jenjang ${req.jenjang} dengan pendekatan **${pend}** dan batas ketuntasan **${batas}**:\n1. Identitas Dokumen & Tujuan Pembelajaran terkait "${req.topik}"\n2. Penyusunan KKTP sesuai pendekatan **${pend}** dalam tabel yang sangat konkret dan operasional untuk ${req.kelasLabel}\n3. Penetapan kriteria ketuntasan pada batas **${batas}**\n4. Tindak lanjut Remedial, Pengayaan, dan Format Rekapitulasi Nilai Kelas.`;
      break;
    }
    case "SOAL": {
      const jenis = o.jenisAsesmen || "Sumatif Lingkup Materi / Ulangan Harian";
      const bentuk = o.bentukSoal?.length ? o.bentukSoal : ["Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"];
      const jumlah = Number(o.jumlahSoal) || 15;
      const durasi = o.durasiUjian || "90 Menit";
      const opsiPg = o.jumlahOpsiPg || "4 Opsi (A–D)";
      const tingkat = o.tingkatKesulitan || "Campuran Proporsional (LOTS–HOTS)";
      const pisahKunci = o.pisahkanKunciJawaban !== false;
      const kelengkapan = Array.isArray(o.kelengkapanSoal) && o.kelengkapanSoal.length
        ? o.kelengkapanSoal
        : ["Kop Naskah & Identitas Siswa", "Kisi-Kisi Soal", "Kunci Jawaban Terpisah", "Pembahasan & Rubrik Skor"];
      const hasPg = bentuk.some((b) => /pilihan ganda|pg/i.test(b));
      const wantKop = kelengkapan.some((k) => /kop naskah/i.test(k));
      const wantKisi = kelengkapan.some((k) => /kisi-kisi/i.test(k));
      const wantKunci = kelengkapan.some((k) => /kunci jawaban/i.test(k)) || pisahKunci;
      const wantRubrik = kelengkapan.some((k) => /pembahasan|rubrik/i.test(k));
      const wantKartu = kelengkapan.some((k) => /kartu soal/i.test(k));

      detailKhusus = `- Jenis Asesmen / Ujian: ${jenis}\n- Bentuk Soal: ${bentuk.join(", ")}\n- Total Jumlah Soal: ${jumlah} butir\n- Durasi Pengerjaan: ${durasi}\n${hasPg ? `- Jumlah Opsi PG: ${opsiPg}\n` : ""}- Tingkat Kesulitan: ${tingkat}\n- Format Kunci: ${pisahKunci ? "Dipisah di akhir khusus guru (siap fotokopi siswa)" : "Ringkas di akhir naskah"}\n- Kelengkapan Paket: ${kelengkapan.join(", ")}`;
      tugasSpesifik = [
        `Buat **PAKET UJIAN & BANK SOAL LENGKAP SIAP CETAK (${jenis.toUpperCase()})** jenjang ${req.jenjang} (${req.kelasLabel} / ${req.fase}):`,
        `- Total HARUS TEPAT **${jumlah} butir soal** yang didistribusikan proporsional HANYA pada bentuk soal: **${bentuk.join(", ")}** (JANGAN membuat bentuk di luar daftar).`,
        `- Alokasi waktu pengerjaan: **${durasi}**.`,
        hasPg ? `- Untuk Pilihan Ganda / PG Kompleks, gunakan tepat **${opsiPg}**.` : "",
        `- Tingkat kognitif: **${tingkat}**, kontekstual, bebas bias, dan ${karakterSiswa}.`,
        `- JANGAN mencantumkan kunci jawaban di dalam naskah soal siswa agar langsung siap dicetak & difotokopi untuk peserta didik.`,
        "",
        "Susunan Dokumen:",
        wantKop
          ? `1. **LEMBAR NASKAH UJIAN SISWA (SIAP FOTOKOPI)** — Kop ujian (${jenis}, Mata Pelajaran, Kelas/Semester, Waktu ${durasi}), kolom isian **Nama Siswa, No. Absen, Hari/Tanggal**, dan Petunjuk Umum Pengerjaan.`
          : `1. Identitas Asesmen (${jenis}, Waktu ${durasi}) & Petunjuk Pengerjaan Siswa.`,
        `2. **NASKAH SOAL LENGKAP (${jumlah} Butir)** — Dikelompokkan rapi per bagian (misal: **A. Pilihan Ganda**, **B. Isian Singkat**, **C. Uraian / Esai**) sesuai bentuk (${bentuk.join(", ")}). Beri garis isian \`........\` untuk soal isian/uraian.`,
        `---`,
        `*(Beri penanda pemisah jelas: \`--- BAGIAN KHUSUS GURU (PISAHKAN SEBELUM DIBAGIKAN KE SISWA) ---\`)*`,
        wantKisi ? `3. **TABEL KISI-KISI SOAL LENGKAP** (Kolom: No, Elemen/TP, Materi Pokok, Indikator Soal, Bentuk Soal, Level Kognitif C1–C6, Nomor Soal).` : "",
        wantKunci ? `4. **KUNCI JAWABAN LENGKAP** untuk seluruh ${jumlah} butir soal (terpisah rapi di bagian guru).` : "",
        wantRubrik ? `5. **PEMBAHASAN SINGKAT & PEDOMAN PENSKORAN** (bobot skor per bentuk soal, rubrik penilaian uraian, & rumus Nilai Akhir 0–100).` : "",
        wantKartu ? `6. **RINGKASAN KARTU SOAL** (contoh kartu soal HOTS terpilih lengkap stimulus, indikator & kunci).` : ""
      ].filter(Boolean).join("\n");
      break;
    }
    case "MODUL_P5": {
      const tema = o.temaP5 || "Gaya Hidup Berkelanjutan";
      const dimensi = o.dimensiP5?.length ? o.dimensiP5 : ["Bergotong Royong", "Bernalar Kritis", "Kreatif"];
      const durasi = o.durasiP5 || "1 Semester (Blok Mingguan / 40–60 JP)";
      const produk = o.produkP5 || "Pameran Karya / Kampanye Aksi Nyata";
      detailKhusus = `- Tema Projek P5 / Kokurikuler: ${tema}\n- Dimensi Profil Pelajar Pancasila: ${dimensi.join(", ")}\n- Durasi Projek: ${durasi}\n- Produk / Aksi Nyata Akhir: ${produk}`;
      tugasSpesifik = `Buat **MODUL PROJEK KOKURIKULER / P5 KURIKULUM MERDEKA ${req.jenjang} 2026** bertema **${tema}** untuk ${req.kelasLabel} (${req.fase}):\n1. Identitas Modul Projek, Deskripsi Singkat & Relevansi bagi Sekolah\n2. Tabel Pemetaan Dimensi, Elemen, Sub-Elemen & Target Pencapaian ${req.fase} untuk dimensi: **${dimensi.join(", ")}**\n3. Tabel Alur Tahapan Projek (**${durasi}**): Pengenalan, Kontekstualisasi, Aksi Nyata (**${produk}**), Refleksi, dan Tindak Lanjut lengkap rincian JP\n4. Panduan Aktivitas Pendampingan Guru yang ${karakterSiswa}\n5. Tabel Rubrik Asesmen Projek (MB, SB, BSH, SAB) & Lembar Refleksi Siswa.`;
      break;
    }
    case "RUBRIK_ASESMEN": {
      const jenis = o.jenisRubrik || "Penilaian Praktik / Unjuk Kerja";
      const skala = o.skalaRubrik || "Skala 1–4 (Perlu Bimbingan s.d. Sangat Baik)";
      detailKhusus = `- Jenis Instrumen: ${jenis}\n- Skala Penilaian: ${skala}`;
      tugasSpesifik = `Buat **INSTRUMEN & RUBRIK PENILAIAN (${jenis.toUpperCase()})** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) menggunakan **${skala}**:\n1. Identitas Instrumen, Tujuan Penilaian & Petunjuk Penggunaan\n2. Tabel Rubrik Penilaian Detail (Aspek, Indikator Konkret, Deskripsi tiap level pada ${skala}, Bobot Skor)\n3. Tabel Format Lembar Pengamatan / Rekap Nilai Kelas\n4. Pedoman Penskoran & Rumus Konversi Nilai 0–100 + Contoh Kalimat Umpan Balik Konstruktif.`;
      break;
    }
    case "REMEDIAL_PENGAYAAN": {
      const fokus = o.fokusRemedial || "Lengkap (Remedial + Pengayaan)";
      const strat = o.strategiRemedial || "Bimbingan Perorangan / Kelompok Kecil";
      const peng = o.tantanganPengayaan || "Proyek Mini & Soal HOTS";
      detailKhusus = `- Fokus Program: ${fokus}\n- Strategi Remedial: ${strat}\n- Tantangan Pengayaan: ${peng}`;
      tugasSpesifik = `Buat **PROGRAM TINDAK LANJUT (${fokus.toUpperCase()})** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) topik "${req.topik}":\n1. Identitas Program, TP & Analisis Kebutuhan Tindak Lanjut\n2. Rencana Program Remedial dengan strategi **${strat}**, identifikasi miskonsepsi & 5 Soal Latihan Remedial Terbimbing + Kunci\n3. Rencana Program Pengayaan berbentuk **${peng}** beserta Lembar Tantangan HOTS & Kriteria Penilaian\n4. Tabel Format Administrasi & Rekap Nilai Sebelum–Sesudah.`;
      break;
    }
    case "DESKRIPSI_RAPOR": {
      const gaya = o.gayaBahasaRapor || "Formal, Positif & Memotivasi (Standar e-Rapor)";
      const variasi = o.variasiRapor || "3 Variasi per Kategori";
      detailKhusus = `- Semester Rapor: ${req.semester}\n- Gaya Bahasa: ${gaya}\n- Jumlah Variasi: ${variasi}`;
      tugasSpesifik = `Buat **BANK NARASI & DESKRIPSI RAPOR KURIKULUM MERDEKA (${req.jenjang})** untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) ${req.semester} materi "${req.topik}" dengan gaya bahasa **${gaya}**:\n- Buat **${variasi}** untuk tiap kategori: Sangat Baik (90–100), Baik (80–89), Cukup (70–79), dan Perlu Bimbingan (<70).\n- Setiap variasi wajib memuat kompetensi tertinggi yang dikuasai & kompetensi yang perlu pendampingan secara positif.\n- Gunakan placeholder [Nama Siswa] agar siap salin ke e-Rapor.\n- Sajikan rapi dalam tabel Markdown (Kategori Capaian | Variasi | Kalimat Deskripsi Siap Copy e-Rapor) + 3 contoh Catatan Wali Kelas.`;
      break;
    }
    // ===================== GURU BK =====================
    case "BK_RPL_KLASIKAL":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Semester: ${req.semester}\n- Alokasi Waktu: ${o.bkAlokasiLayanan || req.alokasiWaktu}\n- Fungsi Layanan: ${o.bkFungsiLayanan || "Pemahaman & Pencegahan"}\n- Metode Utama: ${o.bkMetodeLayanan || "Diskusi Kelompok & Curah Pendapat"}\n- Evaluasi: ${(o.bkKelengkapanEvaluasiUca || []).join(", ") || "Proses & Hasil UCA"}\n- Privasi: WAJIB gunakan placeholder [Nama Siswa] / [Inisial Konseli].`;
      tugasSpesifik = `Buat **RENCANA PELAKSANAAN LAYANAN (RPL) BIMBINGAN KLASIKAL** sesuai standar POP BK Kurikulum Merdeka Bidang **${req.mapel}** pada **${req.kelasLabel}** (${req.fase}) topik "${req.topik}":\n1. Identitas Layanan (Layanan Dasar, Bidang ${req.mapel}, Fungsi: **${o.bkFungsiLayanan || "Pemahaman & Pencegahan"}**, Waktu **${o.bkAlokasiLayanan || req.alokasiWaktu}**)\n2. Tujuan Umum & Tujuan Khusus (pengenalan, akomodasi, tindakan)\n3. Materi Layanan Inti yang ${karakterSiswa}\n4. Metode (**${o.bkMetodeLayanan || "Diskusi Kelompok & Curah Pendapat"}**), Media & Alat Layanan\n5. Tabel Langkah Kegiatan (Awal, Inti, Penutup + estimasi menit)\n6. Instrumen Evaluasi sesuai pilihan: **${(o.bkKelengkapanEvaluasiUca || []).join(", ") || "Evaluasi Proses & Hasil UCA"}**\n7. Lembar Refleksi Singkat Siswa & Tindak Lanjut.`;
      break;
    case "BK_KONSELING_INDIVIDU":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Pendekatan: ${o.bkPendekatanKonseling || "SFBC (Solusi Singkat)"}\n- Urgensi: ${o.bkUrgensiKasus || "Ringan (Preventif)"}\n- Sumber Rujukan: ${o.bkSumberRujukan || "Inisiatif Siswa Sendiri"}\n- Durasi: ${o.bkAlokasiLayanan || "1 Sesi (30–45 Menit)"}\n- Privasi: WAJIB gunakan placeholder [Nama/Inisial Konseli] dan [Kelas].`;
      tugasSpesifik = `Buat **RPL & LEMBAR CATATAN KONSELING INDIVIDUAL** berstandar kode etik kerahasiaan BK dengan pendekatan **${o.bkPendekatanKonseling || "SFBC (Solusi Singkat)"}** (Urgensi: **${o.bkUrgensiKasus || "Ringan"}**, Rujukan: **${o.bkSumberRujukan || "Inisiatif Siswa"}**) Bidang **${req.mapel}** topik "${req.topik}":\n- Komponen dipilih: **${(o.bkTargetDokumenKonseling || []).join(", ") || "RPL & Catatan Konseling"}**.\n1. Identitas Layanan Responsif & Pendekatan Konseling\n2. Deskripsi Awal Permasalahan & Analisis Sementara\n3. Tujuan Konseling & Target Perubahan Perilaku\n4. Tahapan Konseling (Rapport, Eksplorasi, Alternatif Solusi, Keputusan, Komitmen & Terminasi)\n5. Contoh Pertanyaan Pemantik Empatik\n6. Kontrak Perilaku & Jadwal Tindak Lanjut.`;
      break;
    case "BK_KONSELING_KELOMPOK":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Jumlah Anggota: ${o.bkJumlahAnggotaKelompok || "6–8 Siswa"}\n- Pendekatan: ${o.bkPendekatanKonseling || "SFBC (Solusi Singkat)"}\n- Teknik: ${o.bkMetodeLayanan || "Diskusi Kelompok & Curah Pendapat"}\n- Durasi: ${o.bkAlokasiLayanan || "1 JP (40–45 Menit)"}\n- Privasi: Gunakan placeholder [Anggota 1], [Anggota 2], dst.`;
      tugasSpesifik = `Buat **RPL BIMBINGAN & KONSELING KELOMPOK** (**${o.bkJumlahAnggotaKelompok || "6–8 Siswa"}**, Pendekatan **${o.bkPendekatanKonseling || "SFBC"}**, Teknik **${o.bkMetodeLayanan || "Diskusi Kelompok"}**) Bidang **${req.mapel}** kelas **${req.kelasLabel}** topik "${req.topik}":\n1. Identitas & Kriteria Kelompok\n2. Tujuan Umum & Khusus Dinamika Kelompok\n3. Skenario Tahapan Lengkap (Pembentukan, Peralihan, Kegiatan/Inti, Pengakhiran) (${o.bkAlokasiLayanan || req.alokasiWaktu})\n4. Pertanyaan Pemandu Diskusi & Ice Breaking yang ${karakterSiswa}\n5. Evaluasi Proses, Hasil & Tindak Lanjut.`;
      break;
    case "BK_PROTA_PROSEM":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Cakupan Program: ${o.bkCakupanProgram || "PROTA & PROSEM (1 Tahun)"}\n- Komponen Layanan: ${(o.bkKomponenLayanan || []).join(", ") || "4 Komponen POP BK"}\n- Tahun Ajaran: ${req.tahunAjaran}`;
      tugasSpesifik = `Buat **PROGRAM LAYANAN BK (${(o.bkCakupanProgram || "PROTA & PROSEM (1 Tahun)").toUpperCase()})** sesuai SKKPD & Kurikulum Merdeka untuk **${req.kelasLabel}** (${req.fase}) bidang **${req.mapel}** — "${req.topik}":\n- Komponen wajib: **${(o.bkKomponenLayanan || []).join(", ") || "Layanan Dasar, Responsif, Perencanaan Individual, Dukungan Sistem"}**.\n1. Identitas & Rasional Kebutuhan Siswa\n2. Struktur Komponen Layanan BK\n3. Tabel Distribusi Jadwal (${o.bkCakupanProgram || "PROTA & PROSEM"}) (Bidang, Topik, Komponen, Strategi, Sasaran, Bulan/Minggu, Alokasi)\n4. Rencana Kolaborasi Wali Kelas/Orang Tua & Evaluasi.`;
      break;
    case "BK_AKPD_ASESMEN":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Jenis Instrumen: ${o.bkJenisInstrumenAsesmen || "AKPD"}\n- Jumlah Butir: ${o.bkJumlahButirAsesmen || 25} butir\n- Skala Jawaban: ${o.bkSkalaAsesmen || "Ya / Tidak"}\n- Privasi: Gunakan kolom [Nama/Kode Siswa].`;
      tugasSpesifik = `Buat **${(o.bkJenisInstrumenAsesmen || "AKPD").toUpperCase()}** Bidang **${req.mapel}** untuk **${req.kelasLabel}** (${req.fase}) fokus "${req.topik}":\n- Buat tepat **${o.bkJumlahButirAsesmen || 25} butir pernyataan** dengan skala **${o.bkSkalaAsesmen || "Ya / Tidak"}**.\n- Kelengkapan: **${(o.bkKelengkapanAsesmen || []).join(", ") || "Petunjuk, Rekapitulasi, Prioritas RPL"}**.\n1. Petunjuk Pengisian Ramah Siswa & Penegasan Kerahasiaan\n2. Tabel **${o.bkJumlahButirAsesmen || 25} Butir Instrumen** (No, Sub-Bidang, Pernyataan, Jawaban ${o.bkSkalaAsesmen || "Ya / Tidak"})\n3. Panduan Rekapitulasi Persentase & Prioritas Kebutuhan\n4. Template Interpretasi ke Rencana RPL Klasikal & Layanan Responsif.`;
      break;
    case "BK_LAPORAN_LAYANAN":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Periode: ${o.bkPeriodeRekap || req.semester}\n- Format Laporan: ${o.bkFormatLaporan || "Naratif + Tabel Statistik"}\n- Komponen: ${(o.bkKomponenLayanan || []).join(", ") || "4 Komponen POP BK"}\n- Privasi: Gunakan placeholder [Inisial Siswa].`;
      tugasSpesifik = `Buat **LAPORAN PELAKSANAAN & EVALUASI LAYANAN BK** periode **${o.bkPeriodeRekap || req.semester}** (Format: **${o.bkFormatLaporan || "Naratif + Tabel Statistik"}**) Bidang **${req.mapel}** fokus "${req.topik}":\n1. Identitas & Pendahuluan\n2. Tabel Rekapitulasi Keterlaksanaan Komponen Layanan BK\n3. Analisis Evaluasi Proses & Hasil\n4. Rekomendasi Tindak Lanjut & Koordinasi\n5. Blok Tanda Tangan Guru BK & Kepala Sekolah.`;
      break;
    case "BK_HOME_VISIT":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Alasan Kunjungan: ${o.bkAlasanHomeVisit || "Pendampingan"}\n- Pihak Hadir: ${(o.bkPihakTerlibat || []).join(", ") || "Guru BK, Orang Tua/Wali"}\n- Privasi: Gunakan placeholder [Nama Siswa], [Nama Orang Tua/Wali], [Alamat Rumah].`;
      tugasSpesifik = `Buat **PAKET KUNJUNGAN RUMAH (HOME VISIT)** dengan alasan **${o.bkAlasanHomeVisit || "Pendampingan"}** Bidang **${req.mapel}** fokus "${req.topik}":\n- Susun HANYA bagian paket yang dipilih: **${(o.bkPaketHomeVisit || []).join(", ") || "Surat Pemberitahuan, Panduan Wawancara, Laporan Hasil, Surat Kesepakatan"}**.\n- Bahasa santun, empatik, kolaboratif, tidak menghakimi, akhiri dengan blok tanda tangan Guru BK, Orang Tua/Wali & Kepala Sekolah.`;
      break;
    case "BK_MATERI_LAYANAN":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Format Materi: ${o.bkFormatMateri || "Handout & Ringkasan Siswa"}\n- Gaya Bahasa: ${o.bkGayaMateri || "Ramah & Santai"}\n- Durasi: ${o.bkAlokasiLayanan || req.alokasiWaktu}`;
      tugasSpesifik = `Buat **MATERI LAYANAN BK** berformat **${o.bkFormatMateri || "Handout Siswa"}** gaya **${o.bkGayaMateri || "Ramah & Santai"}** Bidang **${req.mapel}** untuk **${req.kelasLabel}** topik "${req.topik}":\n1. Judul Menarik & Tujuan Pengenalan Diri\n2. Cerita Pengantar (${karakterSiswa})\n3. Poin Materi Inti & Tips Praktis\n4. Aktivitas Refleksi / Studi Kasus Diskusi\n5. Kotak Komitmen Positif & Pesan Motivasi.`;
      break;
    case "BK_CATATAN_ANEKDOT":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Lokasi Observasi: ${o.bkLokasiAnekdot || "Dalam Kelas"}\n- Fokus Perilaku: ${o.bkFokusPerilakuAnekdot || "Disiplin & Tata Tertib"}\n- Periode: ${o.bkPeriodeRekap || "Bulanan"}\n- Privasi: WAJIB gunakan placeholder [Inisial Siswa] / [Kode Peserta].`;
      tugasSpesifik = `Buat **FORMAT CATATAN ANEKDOT & PEMANTAUAN PERKEMBANGAN SISWA** (Lokasi: **${o.bkLokasiAnekdot || "Dalam Kelas"}**, Fokus: **${o.bkFokusPerilakuAnekdot || "Disiplin"}**, Periode: **${o.bkPeriodeRekap || "Bulanan"}**) Bidang **${req.mapel}** — "${req.topik}":\n1. Panduan Pengisian Objektif (fakta teramati vs interpretasi)\n2. Tabel Catatan Anekdot + 3 contoh pengisian realistis bertema "${req.topik}"\n3. Ringkasan Pola Perkembangan & Rekomendasi Kolaborasi\n4. Lembar Evaluasi Berkala.`;
      break;
    case "BK_PEMINATAN_KARIER":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Fokus Peminatan: ${o.bkFokusPeminatan || "Mapel Pilihan SMA"}\n- Pihak Terlibat: ${(o.bkPihakTerlibat || []).join(", ") || "Peserta Didik, Orang Tua"}\n- Output: ${(o.bkOutputPeminatan || []).join(", ") || "Panduan Pemetaan"}\n- Privasi: Gunakan placeholder [Nama/Inisial Siswa].`;
      tugasSpesifik = `Buat **DOKUMEN PANDUAN PEMINATAN & PERENCANAAN KARIER** fokus **${o.bkFokusPeminatan || "Mapel Pilihan SMA"}** Bidang **${req.mapel}** untuk **${req.kelasLabel}** (${req.fase}) — "${req.topik}":\n- Output wajib: **${(o.bkOutputPeminatan || []).join(", ") || "Panduan Pemetaan, Angket Minat, Peta Jalan Karier"}**.\n1. Identitas Layanan Peminatan & Perencanaan Individual\n2. Tabel Pemetaan Minat, Bakat, Nilai & Rumpun Studi / Mapel Pilihan SMA/SMK\n3. Lembar Eksplorasi Studi Lanjut & Karier\n4. Template Peta Jalan Karier Siswa & Tindak Lanjut.`;
      break;
    case "BK_BIMBINGAN_KELOMPOK":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Format: ${o.bkFormatKelompok || "Bimbingan Kelompok (8–12 Siswa)"}\n- Alokasi Waktu: ${o.bkAlokasiLayanan || req.alokasiWaktu}\n- Teknik: ${o.bkMetodeLayanan || "Diskusi Kelompok"}\n- Fungsi: ${o.bkFungsiLayanan || "Pemahaman & Pencegahan"}`;
      tugasSpesifik = `Buat **RPL ${(o.bkFormatKelompok || "BIMBINGAN KELOMPOK").toUpperCase()}** (Fungsi: **${o.bkFungsiLayanan || "Pemahaman"}**, Teknik: **${o.bkMetodeLayanan || "Diskusi"}**, Waktu: **${o.bkAlokasiLayanan || req.alokasiWaktu}**) Bidang **${req.mapel}** untuk **${req.kelasLabel}** (${req.fase}) topik "${req.topik}":\n1. Identitas Layanan\n2. Tujuan Umum & Khusus (Pengenalan, Akomodasi, Tindakan)\n3. Materi Ringkas yang ${karakterSiswa}\n4. Tabel Skenario Tahapan Lengkap (+ estimasi menit)\n5. Pertanyaan Pemandu & Penutup Reflektif\n6. Evaluasi Proses, Hasil (UCA) & Tindak Lanjut.`;
      break;
    case "BK_LKPD_ICE_BREAKING": {
      const fokus = o.bkFokusLkpdIce || "Lengkap (LKPD + Ice Breaking)";
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Fokus Paket: ${fokus}\n- Format LKPD: ${o.formatLkpd || "Kelompok"}\n- Jumlah Ice Breaking: ${o.bkJumlahIceBreaking || 5} permainan\n- Tujuan Dinamika: ${o.bkTujuanDinamika || "Pencair Suasana"}`;
      tugasSpesifik = `Buat **${fokus.toUpperCase()}** siap pakai Bidang **${req.mapel}** untuk **${req.kelasLabel}** (${req.fase}) topik "${req.topik}":\n${!/Khusus Ice/i.test(fokus) ? `1. **LKPD BK** format **${o.formatLkpd || "Kelompok"}**: Identitas, Petunjuk, Aktivitas Eksplorasi, Refleksi & Komitmen Positif\n` : ""}${!/Khusus LKPD/i.test(fokus) ? `2. **Tepat ${o.bkJumlahIceBreaking || 5} Permainan Ice Breaking / Energizer BK** bertujuan **${o.bkTujuanDinamika || "Pencair Suasana"}**: Nama, Tujuan, Durasi, Alat, Langkah, Pesan Refleksi\n` : ""}3. Tips Fasilitasi Guru BK agar kelas aktif, aman & inklusif.`;
      break;
    }
    case "BK_JURNAL_AGENDA":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Jenis Pencatatan: ${o.bkJenisJurnal || "Lengkap (Jurnal + Agenda Kerja)"}\n- Periode Rekap: ${o.bkPeriodeRekap || "Bulanan"}\n- Komponen: ${(o.bkKomponenLayanan || []).join(", ") || "4 Komponen POP BK"}\n- Privasi: Gunakan placeholder [Inisial Siswa] / [Kode Kelompok].`;
      tugasSpesifik = `Buat **${(o.bkJenisJurnal || "JURNAL & AGENDA KERJA BK").toUpperCase()}** periode **${o.bkPeriodeRekap || "Bulanan"}** fokus **${req.mapel}** — "${req.topik}":\n1. Identitas Dokumen & Ringkasan Komponen Layanan BK\n2. Tabel **Jurnal Harian Pelaksanaan Layanan BK** + 5 contoh baris realistis\n3. Tabel **Agenda Kerja (${o.bkPeriodeRekap || "Bulanan"}) Guru BK**\n4. Rekapitulasi Capaian & Catatan Evaluasi Berkala untuk Kepala Sekolah.`;
      break;
    case "BK_ADMINISTRASI_SURAT":
      detailKhusus = `- Bidang Kasus: ${req.mapel}\n- Jenis Surat: ${o.bkJenisSurat || "Surat Panggilan Orang Tua / Wali"}\n- Sifat Surat: ${o.bkSifatSurat || "Biasa"}\n- Pihak Tujuan: ${(o.bkPihakTerlibat || []).join(", ") || "Orang Tua / Wali"}\n- Privasi: WAJIB gunakan placeholder [Nomor Surat], [Nama Siswa], [Inisial Siswa], [Kelas], [Nama Orang Tua/Wali], [Tanggal], [Waktu], [Tempat].`;
      tugasSpesifik = `Buat **${(o.bkJenisSurat || "SURAT RESMI BK").toUpperCase()}** (Sifat: **${o.bkSifatSurat || "Biasa"}**) fokus "${req.topik}" Bidang **${req.mapel}**:\n- WAJIB gunakan placeholder agar siap diedit tanpa memaparkan data pribadi.\n- Susun naskah surat resmi yang santun, kolaboratif, bebas stigma, lengkap dengan nomor/perihal, isi pokok, lembar konfirmasi/berita acara jika relevan, dan blok tanda tangan Guru BK / Mengetahui Kepala Sekolah.`;
      break;
    case "BK_EVALUASI_UCA":
      detailKhusus = `- Bidang Layanan BK: ${req.mapel}\n- Sasaran Layanan: ${o.bkSasaranEvaluasiUca || "Bimbingan Klasikal"}\n- Jenis Evaluasi: ${o.bkJenisEvaluasiUca || "Evaluasi Proses + Hasil (UCA)"}\n- Skala: ${o.bkSkalaAsesmen || "Skala Likert 1–4"}`;
      tugasSpesifik = `Buat **${(o.bkJenisEvaluasiUca || "INSTRUMEN EVALUASI PROSES & HASIL (UCA)").toUpperCase()}** untuk layanan **${o.bkSasaranEvaluasiUca || "Bimbingan Klasikal"}** (Skala: **${o.bkSkalaAsesmen || "Likert 1–4"}**) Bidang **${req.mapel}** pada **${req.kelasLabel}** (${req.fase}) topik "${req.topik}":\n- Kelengkapan: **${(o.bkKelengkapanEvaluasiUca || []).join(", ") || "Skala Penskoran, Refleksi Siswa, Rekap Kelas"}**.\n1. Identitas Instrumen Evaluasi\n2. Tabel **Evaluasi Proses** (skala ${o.bkSkalaAsesmen || "Likert 1–4"})\n3. Tabel **Evaluasi Hasil — UCA** (Understanding, Comfort, Action) + 3 pertanyaan terbuka refleksi siswa\n4. Panduan Penskoran, Kategori Capaian & Rekapitulasi Kelas.`;
      break;
    case "BK_SOP":
      detailKhusus = `- Bidang / Cakupan: ${req.mapel}\n- Pihak Terkait: ${(o.bkPihakTerlibat || []).join(", ") || "Guru BK, Wali Kelas, Kepala Sekolah"}\n- Komponen SOP: ${(o.bkKelengkapanSop || []).join(", ") || "Lengkap"}\n- Privasi: Gunakan placeholder [Nomor Dokumen], [Tanggal Berlaku], [Revisi], [Nama Guru BK], [Nama Kepala Sekolah].`;
      tugasSpesifik = `Buat **STANDAR OPERASIONAL PROSEDUR (SOP) TATA KELOLA PENYELENGGARAAN BIMBINGAN & KONSELING** dengan judul resmi: **"SOP ${req.topik}"** (Cakupan: **${req.mapel}**):\n- Komponen wajib dipilih: **${(o.bkKelengkapanSop || []).join(", ") || "Lengkap"}**.\n1. **Identitas Dokumen SOP**\n2. **Tujuan & Ruang Lingkup** jenjang ${req.jenjang}\n3. **Dasar Hukum, Prinsip Etik & Kerahasiaan BK**\n4. **Peran & Tanggung Jawab** (${(o.bkPihakTerlibat || []).join(", ") || "Guru BK, Wali Kelas, Kepala Sekolah, Orang Tua"})\n5. **Tabel Prosedur Operasional Langkah demi Langkah** (minimal 8–12 langkah konkret)\n6. **Diagram Alur Ringkas** (Langkah 1 -> Langkah 2 -> ...)\n7. **Pengendalian Mutu, Evaluasi & Indikator Keberhasilan**\n8. **Daftar Lampiran Formulir & Perlindungan Data / Arsip Rahasia**.`;
      break;
    // ===================== KEPALA SEKOLAH (18 DOKUMEN) =====================
    case "KS_RKT_RKJM": {
      const jenis = o.ksJenisRkt || "RKT (1 Tahun)";
      const fokus = (o.ksFokusPrioritasRkt || []).join(", ") || "Literasi & Numerasi";
      const dana = o.ksSumberDana || "BOS Reguler";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Fokus Prioritas: ${fokus}\n- Sumber Dana Utama: ${dana}\n- Sasaran / Unit: ${req.mapel}`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** jenjang ${req.jenjang} sasaran **${req.mapel}** fokus "${req.topik}":\n- Prioritas Rapor Pendidikan: **${fokus}** | Sumber Dana: **${dana}**.\n1. Pendahuluan, Visi–Misi & Analisis SWOT / Rapor Pendidikan Ringkas\n2. Sasaran Strategis & IKU Berbasis Data\n3. Tabel Matriks Program Kerja (Pilar/SNP, Program, Tujuan, Kegiatan, PJ, Jadwal, Estimasi Anggaran / ${dana}, Indikator)\n4. Strategi Monitoring & Evaluasi Triwulanan\n5. Blok Pengesahan Kepala Sekolah & Komite Sekolah.`;
      break;
    }
    case "KS_KOSP": {
      const bagian = o.ksBagianKosp || "Dokumen Utuh (Ringkasan KSP)";
      const fokus = o.ksFokusKosp || "Kurikulum Merdeka 2026";
      const komp = (o.ksKomponenKosp || []).join(", ") || "Lengkap";
      detailKhusus = `- Bagian KOSP: ${bagian}\n- Pendekatan/Ciri Khas: ${fokus}\n- Komponen Wajib: ${komp}\n- Tahun Ajaran: ${req.tahunAjaran}`;
      tugasSpesifik = `Buat **${bagian.toUpperCase()} (KOSP / KSP)** jenjang ${req.jenjang} fokus "${req.topik}" untuk **${req.mapel}**:\n- Pendekatan: **${fokus}** | Komponen wajib: **${komp}**.\n1. Analisis Karakteristik Satuan Pendidikan\n2. Visi, Misi & Tujuan Satuan Pendidikan\n3. Pengorganisasian Pembelajaran (Intrakurikuler, P5, Ekstrakurikuler & Layanan BK)\n4. Perencanaan Pembelajaran & Prinsip Asesmen\n5. Pendampingan, Evaluasi & Pengembangan Profesional Guru.`;
      break;
    }
    case "KS_RKAS_BOS": {
      const jenis = o.ksJenisRkas || "Draf RKAS Tahunan";
      const dana = o.ksSumberDana || "BOS Reguler";
      const snp = (o.ksStandarSnp || []).join(", ") || "Pembelajaran & Asesmen";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Sumber Dana: ${dana}\n- Prioritas BOSP/SNP: ${snp}\n- Catatan: Tandai angka anggaran sebagai contoh estimasi.`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** jenjang ${req.jenjang} sumber dana **${dana}** fokus "${req.topik}":\n- Prioritas SNP/BOSP: **${snp}**.\n1. Identitas Sekolah, Pagu Estimasi & Asumsi \`[Jumlah Siswa]\`\n2. Ringkasan Prioritas Penggunaan Dana Berdasarkan Rapor Pendidikan\n3. Tabel Rincian Anggaran / Realisasi (No, Kode/Komponen, Kegiatan, Volume, Satuan, Harga Contoh, Jumlah, Tahap)\n4. Rekapitulasi Per Komponen & Keseimbangan Anggaran\n5. Catatan Akuntabilitas SPJ & Blok Pengesahan Kepala Sekolah, Bendahara & Komite.`;
      break;
    }
    case "KS_SUPERVISI_AKADEMIK": {
      const tahap = o.ksTahapSupervisi || "Paket Lengkap (Pra–Obs–Pasca)";
      const fokus = o.ksFokusSupervisi || "Deep Learning & Keterlibatan";
      const skala = o.ksSkalaPenilaian || "Skala 1–4 (Kurang–Sangat Baik)";
      detailKhusus = `- Tahapan: ${tahap}\n- Fokus Pengamatan: ${fokus}\n- Format Penilaian: ${skala}\n- Privasi: Gunakan placeholder [Nama Guru], [NIP], [Mapel/Kelas].`;
      tugasSpesifik = `Buat **${tahap.toUpperCase()} — SUPERVISI AKADEMIK** jenjang ${req.jenjang} sasaran **${req.mapel}** fokus "${req.topik}":\n- Fokus: **${fokus}** | Format: **${skala}**.\n1. Rasional, Tujuan & Prinsip Supervisi Coaching\n2. Jadwal Pra-Observasi, Observasi Kelas & Pasca-Observasi\n3. Tabel Rubrik Observasi Pembelajaran (${skala} + Catatan Bukti)\n4. Template Umpan Balik Coaching (Kekuatan, Area Penguatan, RTL)\n5. Format Rekapitulasi & Tanda Tangan.`;
      break;
    }
    case "KS_SUPERVISI_TENDIK": {
      const unit = o.ksUnitTendik || "Seluruh Tenaga Kependidikan";
      const fokus = (o.ksFokusTendik || []).join(", ") || "Pelayanan Prima";
      const skala = o.ksSkalaPenilaian || "Skala 1–4 (Kurang–Sangat Baik)";
      detailKhusus = `- Unit Tendik: ${unit}\n- Aspek Evaluasi: ${fokus}\n- Format: ${skala}\n- Privasi: Gunakan placeholder [Nama Tendik], [NIP/NUPTK], [Jabatan].`;
      tugasSpesifik = `Buat **INSTRUMEN SUPERVISI TENAGA KEPENDIDIKAN** unit **${unit}** fokus "${req.topik}":\n- Aspek: **${fokus}** | Format: **${skala}**.\n1. Tujuan & Ruang Lingkup Evaluasi\n2. Tabel Instrumen Penilaian Kinerja (${skala} + Bukti Dokumen)\n3. Rekap Skor, Predikat & Catatan Pembinaan\n4. Rencana Tindak Lanjut Layanan Sekolah\n5. Blok Pengesahan Kepala Sekolah & Tendik.`;
      break;
    }
    case "KS_EVALUASI_PKG": {
      const jenis = o.ksJenisPkg || "Rekapitulasi PKG / Kinerja GTK";
      const periode = o.ksPeriodeEvaluasi || "Semester Berjalan";
      const komp = (o.ksKomponenPkg || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Periode: ${periode}\n- Komponen: ${komp}\n- Privasi: Gunakan placeholder [Nama Guru/Tendik], [NIP].`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** (${periode}) sasaran **${req.mapel}** fokus "${req.topik}":\n- Komponen wajib: **${komp}**.\n1. Pendahuluan & Kriteria Penilaian Kinerja GTK\n2. Tabel Rekapitulasi Capaian & Kelengkapan Perangkat\n3. Analisis Kekuatan & Area Prioritas Pembinaan\n4. Rencana PKB / Workshop / Kombel\n5. Kesimpulan, Rekomendasi & Tanda Tangan Kepala Sekolah.`;
      break;
    }
    case "KS_SK_PEMBAGIAN_TUGAS": {
      const jenis = o.ksJenisSk || "SK Pembagian Tugas Mengajar & Tugas Tambahan";
      const komp = (o.ksKelengkapanSk || []).join(", ") || "Lengkap";
      const panduan = getSkStructureGuidance(jenis);
      detailKhusus = `- Jenis SK: ${jenis}\n- Kelengkapan: ${komp}\n- Periode: ${req.semester}\n- Privasi: Gunakan placeholder [Nomor SK], [Nama Kepala Sekolah], [Nama Guru/Tendik], [NIP], [Pangkat/Gol], [Jabatan], [Tanggal Penetapan].`;
      tugasSpesifik = `Buat **DRAFT ${jenis.toUpperCase()}** tentang "${req.topik}" untuk **${req.mapel}** (${req.semester}):\n- Kelengkapan wajib: **${komp}**.\n1. Kop Surat Resmi Sekolah & Judul Keputusan Lengkap\n2. Konsideran Lengkap (Menimbang, Mengingat regulasi pendidikan yang relevan secara akurat/umum, Memperhatikan)\n3. Diktum MEMUTUSKAN / MENETAPKAN (KESATU, KEDUA, KETIGA, KEEMPAT, dst. sesuai substansi SK)\n4. Blok Penetapan Tanggal, Tanda Tangan Kepala Sekolah & Tembusan\n5. Lampiran Resmi Khusus:\n   ${panduan}`;
      break;
    }
    case "KS_SURAT_DINAS": {
      const jenis = o.ksJenisSurat || "Surat Undangan Rapat Dinas / Dewan Guru";
      const sifat = o.ksSifatSurat || "Biasa";
      const komp = (o.ksKelengkapanSurat || []).join(", ") || "Kop & Nomor Surat";
      const panduan = getSuratStructureGuidance(jenis);
      detailKhusus = `- Jenis Surat: ${jenis}\n- Sifat: ${sifat}\n- Kelengkapan: ${komp}\n- Placeholder: Gunakan [Nomor Surat], [Tanggal], [Waktu], [Tempat], [Penerima], [Nama/NISN/NIP].`;
      tugasSpesifik = `Buat **DRAFT ${jenis.toUpperCase()}** (Sifat: **${sifat}**) untuk **${req.mapel}** perihal "${req.topik}":\n- Kelengkapan: **${komp}**.\n- Ikuti format resmi tata naskah dinas sesuai jenis surat berikut:\n  ${panduan}`;
      break;
    }
    case "KS_NOTULEN_RAPAT": {
      const jenis = o.ksJenisRapat || "Rapat Dinas Dewan Guru";
      const format = o.ksFormatNotulen || "Lengkap (Notulen + RTL + Absensi)";
      const komp = (o.ksKelengkapanNotulen || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Rapat: ${jenis}\n- Format: ${format}\n- Bagian Wajib: ${komp}\n- Placeholder: Gunakan [Hari/Tanggal], [Nama Notulis], [Nama PJ].`;
      tugasSpesifik = `Buat **${format.toUpperCase()} — ${jenis.toUpperCase()}** sasaran **${req.mapel}** agenda "${req.topik}":\n- Bagian wajib: **${komp}**.\n1. Identitas Rapat (Tanggal, Waktu, Tempat, Pimpinan, Notulis, Jumlah Hadir)\n2. Agenda Pembahasan\n3. Ringkasan Diskusi & Masukan Peserta\n4. Keputusan Rapat Resmi\n5. Tabel Action Plan (Tugas, PJ, Target Waktu, Status)\n6. Template Daftar Hadir (bila dipilih) & Blok Pengesahan.`;
      break;
    }
    case "KS_SOP_SEKOLAH": {
      const komp = (o.ksKelengkapanSop || []).join(", ") || "Lengkap";
      detailKhusus = `- Kategori / Unit: ${req.mapel}\n- Komponen Wajib SOP: ${komp}\n- Placeholder: Gunakan [Nomor SOP], [Tanggal Berlaku], [Revisi], [Nama Kepala Sekolah].`;
      tugasSpesifik = `Buat **STANDAR OPERASIONAL PROSEDUR (SOP) TATA KELOLA SEKOLAH** berjudul **"${req.topik}"** (Cakupan: **${req.mapel}**):\n- Komponen wajib: **${komp}**.\n1. Identitas Dokumen SOP\n2. Tujuan, Ruang Lingkup & Dasar Hukum (jenjang ${req.jenjang})\n3. Peran & Tanggung Jawab Unit Terkait\n4. Tabel Prosedur Langkah demi Langkah (minimal 8–10 langkah)\n5. Diagram Alur Ringkas (Langkah 1 -> Langkah 2 -> ...)\n6. Indikator Mutu, Evaluasi & Arsip.`;
      break;
    }
    case "KS_PERATURAN_SEKOLAH": {
      const jenis = o.ksJenisPeraturan || "Tata Tertib Peserta Didik";
      const pendekatan = o.ksPendekatanPeraturan || "Disiplin Positif / Restitusi";
      const komp = (o.ksKelengkapanPeraturan || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Regulasi: ${jenis}\n- Pendekatan: ${pendekatan}\n- Komponen: ${komp}`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** jenjang ${req.jenjang} pendekatan **${pendekatan}** topik "${req.topik}":\n- Komponen wajib: **${komp}**.\n1. Pendahuluan, Tujuan & Nilai Sekolah Ramah Anak\n2. Ketentuan Umum, Hak & Kewajiban (${req.mapel})\n3. Norma Perilaku, Larangan & Anti-Kekerasan\n4. Mekanisme Pembinaan Bertahap (${pendekatan})\n5. Lembar Pernyataan Kesepakatan / Pakta Integritas & Tanda Tangan.`;
      break;
    }
    case "KS_AKREDITASI_EDS": {
      const jenis = o.ksJenisAkreditasi || "Evaluasi Diri Sekolah (EDS)";
      const kompUtama = o.ksKomponenAkreditasi || "Semua Komponen (Utuh)";
      const komp = (o.ksKelengkapanAkreditasi || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Komponen Mutu: ${kompUtama}\n- Kelengkapan: ${komp}`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** jenjang ${req.jenjang} komponen **${kompUtama}** fokus "${req.topik}":\n- Kelengkapan wajib: **${komp}**.\n1. Ringkasan Profil Mutu & Konteks Rapor Pendidikan\n2. Tabel Evaluasi & Pemetaan Bukti Fisik (Indikator, Kondisi, Bukti Fisik, Status, Skor Estimasi)\n3. Analisis Kekuatan, Kesenjangan & Akar Masalah\n4. Tabel RTL Perbaikan Mutu (Prioritas, Program, PJ, Target)\n5. Blok Pengesahan Kepala Sekolah & Tim Mutu.`;
      break;
    }
    case "KS_KALENDER_AGENDA": {
      const jenis = o.ksJenisKalender || "Kalender Pendidikan (1 Tahun)";
      const cakupan = o.ksCakupanKalender || "1 Tahun Ajaran Penuh";
      const komp = (o.ksKelengkapanKalender || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Jadwal: ${jenis}\n- Cakupan: ${cakupan}\n- Agenda Wajib: ${komp}`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** jenjang ${req.jenjang} cakupan **${cakupan}** fokus "${req.topik}":\n- Agenda wajib: **${komp}**.\n1. Ketentuan Umum & Estimasi Minggu Efektif (${req.tahunAjaran})\n2. Tabel Matriks Per Bulan (Bulan, Minggu Efektif, Libur/Jeda, Asesmen, P5/Ekskul, Rapat/Supervisi)\n3. Ringkasan Jadwal Kegiatan Utama Sekolah\n4. Catatan Penyesuaian Daerah & Blok Pengesahan.`;
      break;
    }
    case "KS_SARPRAS_ASET": {
      const jenis = o.ksJenisSarpras || "Rencana Pengadaan & Pemeliharaan";
      const kat = o.ksKategoriAset || "Seluruh Aset Sekolah";
      const komp = (o.ksKelengkapanSarpras || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Kategori Aset: ${kat}\n- Kelengkapan: ${komp}\n- Placeholder: [Kode Barang], [Tahun Perolehan], [Nama PJ].`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** kategori **${kat}** fokus "${req.topik}":\n- Kelengkapan wajib: **${komp}**.\n1. Identitas & Tujuan Pengelolaan Sarpras / K3\n2. Tabel Inventaris / Pemeliharaan (No, Kode, Nama Aset, Jumlah, Kondisi B/RR/RB, Tindakan, Jadwal/Estimasi)\n3. Prosedur Pengawasan, Peminjaman & Pencegahan Kerusakan\n4. Rekomendasi Prioritas Perbaikan\n5. Blok Pengesahan Kepala Sekolah & Pengurus Barang.`;
      break;
    }
    case "KS_KEPEGAWAIAN_GTK": {
      const jenis = o.ksJenisGtk || "Program Kombel / IHT Guru";
      const fokus = o.ksFokusGtk || "Peningkatan Kompetensi Pedagogik";
      const komp = (o.ksKelengkapanGtk || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Fokus: ${fokus}\n- Kelengkapan: ${komp}\n- Privasi: [Nama Guru/Tendik], [NIP], [Pangkat/Gol].`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** sasaran **${req.mapel}** fokus **${fokus}** topik "${req.topik}":\n- Kelengkapan wajib: **${komp}**.\n1. Latar Belakang & Analisis Keadaan GTK\n2. Tujuan, Sasaran & Strategi (${fokus})\n3. Tabel Matriks Rencana / Rekap GTK\n4. Indikator Keberhasilan & Monitoring\n5. Blok Pengesahan Kepala Sekolah.`;
      break;
    }
    case "KS_PROPOSAL_LPJ": {
      const jenis = o.ksJenisProposal || "Proposal Kegiatan + Contoh RAB";
      const skala = o.ksSkalaKegiatan || "Tingkat Sekolah";
      const rab = o.ksSertakanRab || "Ya, Contoh RAB Realistis";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Skala: ${skala}\n- Pengaturan RAB: ${rab}\n- Privasi: Gunakan placeholder [Nama Panitia].`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** skala **${skala}** untuk **${req.mapel}** kegiatan "${req.topik}":\n1. Ringkasan Kegiatan\n2. Latar Belakang, Dasar Hukum & Tujuan\n3. Sasaran, Waktu, Tempat & Susunan Panitia\n4. Tabel Rundown Kegiatan\n5. ${rab.startsWith("Ya") ? "Tabel RAB proporsional bertanda contoh estimasi" : "Format Tabel RAB Kosong siap diisi bendahara"}\n6. Indikator Keberhasilan, Format Evaluasi LPJ & Pengesahan.`;
      break;
    }
    case "KS_MOU_KEMITRAAN": {
      const jenis = o.ksJenisMou || "Draf MoU / Nota Kesepahaman";
      const mitra = o.ksMitra || "Komite Sekolah / Orang Tua";
      const komp = (o.ksKelengkapanMou || []).join(", ") || "Lengkap";
      detailKhusus = `- Jenis Dokumen: ${jenis}\n- Pihak Mitra: ${mitra}\n- Klausul Wajib: ${komp}\n- Placeholder: [Nomor MoU], [Nama Pimpinan Mitra], [Alamat Mitra].`;
      tugasSpesifik = `Buat **${jenis.toUpperCase()}** antara sekolah dan **${mitra}** topik "${req.topik}":\n- Klausul wajib: **${komp}**.\n1. Judul, Nomor & Identitas Para Pihak\n2. Latar Belakang, Maksud & Tujuan\n3. Ruang Lingkup, Hak & Kewajiban\n4. Jangka Waktu, Pembiayaan & Evaluasi\n5. Blok Tanda Tangan Kedua Pihak & Saksi.`;
      break;
    }
    case "KS_PIDATO_SAMBUTAN": {
      const acara = o.ksJenisPidato || "Upacara / Pembukaan Tahun Ajaran";
      const gaya = o.ksGayaPidato || "Inspiratif & Hangat";
      const durasi = o.ksDurasiPidato || "Standar (4–5 Menit)";
      detailKhusus = `- Acara: ${acara}\n- Gaya Bahasa: ${gaya}\n- Durasi: ${durasi}\n- Audiens: ${req.mapel}`;
      tugasSpesifik = `Buat **NASKAH PIDATO / SAMBUTAN RESMI KEPALA SEKOLAH** untuk acara **${acara}** (Audiens: **${req.mapel}**, Tema: "${req.topik}"):\n- Gaya: **${gaya}** | Durasi: **${durasi}**.\n1. Salam Pembuka Formal & Penghormatan Audiens\n2. Pembuka sesuai nuansa ${gaya}\n3. Tiga Pesan Utama yang Inspiratif\n4. Ajakan Kolaborasi & Motivasi\n5. Penutup Formal, Doa Singkat & Tips Intonasi.`;
      break;
    }
    default: {
      tugasSpesifik = `Buat dokumen perangkat pembelajaran **${req.featureLabel}** Kurikulum Merdeka ${req.jenjang} 2026 yang sangat lengkap, sistematis, dan siap cetak untuk ${req.mapel} ${req.kelasLabel} (${req.fase}) topik "${req.topik}".`;
    }
  }

  const isBk = String(req.featureCode || "").startsWith("BK_");
  const isKs = String(req.featureCode || "").startsWith("KS_");

  if (isBk) {
    return `IDENTITAS DOKUMEN LAYANAN BIMBINGAN & KONSELING (BK):
- Satuan Pendidikan: ${req.namaSekolah || "Sekolah"}
- Jenjang Pendidikan: ${jenjangFullLabel}
- Nama Guru BK / Konselor: ${req.namaGuru} (NIP: ${req.nipGuru || "-"})
- Kepala Sekolah: ${req.kepalaSekolah || "-"} (NIP: ${req.nipKepalaSekolah || "-"})
- Kota & Tahun Ajaran: ${req.kota || "-"}, ${req.tahunAjaran || "2026/2027"}
- Sasaran Kelas / Fase: ${req.kelasLabel} / ${req.fase}
- Bidang Layanan BK: ${req.mapel}
- Topik / Fokus Layanan: ${req.topik}
${detailKhusus}
${req.catatanKhusus ? `- Catatan Khusus Guru BK: ${req.catatanKhusus}` : ""}

INSTRUKSI PENYUSUNAN:
${tugasSpesifik}`;
  }

  if (isKs) {
    return `IDENTITAS DOKUMEN MANAJERIAL KEPALA SEKOLAH:
- Satuan Pendidikan: ${req.namaSekolah || "Sekolah"}
- Jenjang Pendidikan: ${jenjangFullLabel}
- Nama Kepala Sekolah: ${req.namaGuru} (NIP: ${req.nipGuru || "-"})
- Kota & Tahun Ajaran: ${req.kota || "-"}, ${req.tahunAjaran || "2026/2027"}
- Sasaran / Unit Kerja: ${req.mapel}
- Judul / Agenda Utama: ${req.topik}
${detailKhusus}
${req.catatanKhusus ? `- Catatan Khusus Kepala Sekolah: ${req.catatanKhusus}` : ""}

INSTRUKSI PENYUSUNAN:
${tugasSpesifik}`;
  }

  return `IDENTITAS PERANGKAT:
- Satuan Pendidikan: ${req.namaSekolah || "Sekolah"}
- Jenjang Pendidikan: ${jenjangFullLabel} (${jpMinutes} menit/JP)
- Nama ${peranGuru}: ${req.namaGuru} (NIP: ${req.nipGuru || "-"})
- Kepala Sekolah: ${req.kepalaSekolah || "-"} (NIP: ${req.nipKepalaSekolah || "-"})
- Kota & Tahun Ajaran: ${req.kota || "-"}, ${req.tahunAjaran || "2026/2027"}
- Kelas / Fase: ${req.kelasLabel} / ${req.fase}
- Mata Pelajaran: ${req.mapel}
- Topik / Materi Pokok: ${req.topik}
${detailKhusus}
${req.catatanKhusus ? `- Catatan Khusus Guru: ${req.catatanKhusus}` : ""}

INSTRUKSI PENYUSUNAN:
${tugasSpesifik}`;
}

/* ==========================================================================
   GEMINI API SSE STREAMING WITH AUTOMATIC MODEL FALLBACK
   ========================================================================== */
async function generateNonStreamingGemini({ apiKey, proxyUrl, modelId, body, signal }) {
  const endpoint = proxyUrl
    ? `${proxyUrl}`
    : `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(modelId)}:generateContent`;

  const headers = { "Content-Type": "application/json" };
  if (!proxyUrl && apiKey) {
    headers["x-goog-api-key"] = apiKey;
  }

  const res = await fetch(endpoint, {
    method: "POST",
    headers,
    body: JSON.stringify(proxyUrl ? { model: modelId, ...body } : body),
    signal
  });

  if (!res.ok) {
    let errMsg = `HTTP ${res.status}`;
    try {
      const j = await res.json();
      errMsg = j?.error?.message || j?.message || errMsg;
    } catch {
      const txt = await res.text().catch(() => "");
      if (txt) errMsg = txt.slice(0, 200);
    }
    const err = new Error(errMsg);
    err.status = res.status;
    throw err;
  }

  const data = await res.json();
  const txt = data?.candidates?.[0]?.content?.parts?.map((p) => p.text || "").join("") || "";
  return sanitizeMarkdownHtml(txt);
}

async function streamSingleGeminiModel({ apiKey, proxyUrl, modelId, prompt, onChunk, signal }) {
  const endpoint = proxyUrl
    ? `${proxyUrl}`
    : `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(modelId)}:streamGenerateContent?alt=sse`;

  const headers = { "Content-Type": "application/json" };
  if (!proxyUrl && apiKey) {
    headers["x-goog-api-key"] = apiKey;
  }

  const body = {
    system_instruction: { parts: [{ text: SYSTEM_PROMPT }] },
    contents: [{ role: "user", parts: [{ text: prompt }] }],
    generationConfig: { temperature: 0.65 }
  };

  let res;
  try {
    res = await fetch(endpoint, {
      method: "POST",
      headers,
      body: JSON.stringify(proxyUrl ? { model: modelId, ...body } : body),
      signal
    });
  } catch (fetchErr) {
    if (fetchErr.name === "AbortError") throw fetchErr;
    // Fallback to standard non-streaming POST if SSE fetch fails on school Wi-Fi / proxy
    if (!proxyUrl) {
      const fallbackText = await generateNonStreamingGemini({ apiKey, proxyUrl, modelId, body, signal });
      if (fallbackText) {
        if (onChunk) onChunk(fallbackText);
        return fallbackText;
      }
    }
    throw fetchErr;
  }

  if (!res.ok) {
    let errMsg = `HTTP ${res.status}`;
    try {
      const j = await res.json();
      errMsg = j?.error?.message || j?.message || errMsg;
    } catch {
      const txt = await res.text().catch(() => "");
      if (txt) errMsg = txt.slice(0, 200);
    }
    const err = new Error(errMsg);
    err.status = res.status;
    throw err;
  }

  if (!res.body) {
    const data = await res.json();
    const txt = data?.candidates?.[0]?.content?.parts?.map((p) => p.text || "").join("") || "";
    const cleaned = sanitizeMarkdownHtml(txt);
    if (cleaned && onChunk) onChunk(cleaned);
    return cleaned;
  }

  const reader = res.body.getReader();
  const decoder = new TextDecoder("utf-8");
  let buffer = "";
  let accumulated = "";

  const processLines = (lines) => {
    for (const rawLine of lines) {
      const line = rawLine.trim();
      if (!line.startsWith("data:")) continue;
      const jsonStr = line.slice(5).trim();
      if (!jsonStr || jsonStr === "[DONE]") continue;
      try {
        const chunk = JSON.parse(jsonStr);
        const parts = chunk?.candidates?.[0]?.content?.parts || [];
        let delta = "";
        for (const p of parts) {
          if (typeof p.text === "string") delta += p.text;
        }
        if (delta) {
          accumulated += delta;
          if (onChunk) onChunk(sanitizeMarkdownHtml(accumulated));
        }
      } catch {
        // ignore partial SSE JSON frames
      }
    }
  };

  try {
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split("\n");
      buffer = lines.pop() || "";
      processLines(lines);
    }
    if (buffer.trim()) processLines([buffer]);
  } catch (streamErr) {
    if (streamErr.name === "AbortError") throw streamErr;
    // If substantial content was already streamed before HTTP/2 stream closed, keep it!
    const partialClean = sanitizeMarkdownHtml(accumulated);
    if (partialClean.length >= 200) {
      if (onChunk) onChunk(partialClean);
      return partialClean;
    }
    // Otherwise try non-streaming fallback once
    if (!proxyUrl) {
      const fallbackText = await generateNonStreamingGemini({ apiKey, proxyUrl, modelId, body, signal });
      if (fallbackText) {
        if (onChunk) onChunk(fallbackText);
        return fallbackText;
      }
    }
    throw streamErr;
  }

  const finalClean = sanitizeMarkdownHtml(accumulated);
  if (!finalClean) {
    throw new Error("Respons AI kosong. Silakan coba lagi.");
  }
  return finalClean;
}

async function discoverAvailableGeminiModels(apiKey, signal) {
  if (!apiKey) return [];
  try {
    const res = await fetch("https://generativelanguage.googleapis.com/v1beta/models?pageSize=50", {
      method: "GET",
      headers: { "x-goog-api-key": apiKey },
      signal
    });
    if (!res.ok) return [];
    const data = await res.json();
    const list = Array.isArray(data?.models) ? data.models : [];
    const candidates = list
      .filter((m) => Array.isArray(m.supportedGenerationMethods) && m.supportedGenerationMethods.includes("generateContent"))
      .map((m) => String(m.name || "").replace(/^models\//, ""))
      .filter((id) => id.startsWith("gemini-") && !/embedding|imagen|veo|tts|audio|live|aqa|robotics/i.test(id));
    // Prefer flash / lite / hydrogen / newest versions first
    candidates.sort((a, b) => {
      const score = (id) => {
        let s = 0;
        if (/flash/i.test(id)) s += 40;
        if (/hydrogen/i.test(id)) s += 35;
        if (/lite/i.test(id)) s += 10;
        if (/preview|exp/i.test(id)) s -= 5;
        const ver = id.match(/gemini-(\d+(?:\.\d+)?)/);
        if (ver) s += parseFloat(ver[1]) * 10;
        return s;
      };
      return score(b) - score(a);
    });
    return candidates.slice(0, 3).map((id) => ({ id, label: `${id} (Auto)` }));
  } catch {
    return [];
  }
}

export async function generatePerangkatStream(req, { onChunk, onModelSwitch, signal, isAdmin = false } = {}) {
  const cfg = getAiConfig();
  if (!cfg.configured) {
    const err = new Error(
      isAdmin
        ? "Kunci API Gemini belum terpasang. Klik tombol 'Atur Kunci API' di halaman Admin atau Asisten AI terlebih dahulu."
        : "Layanan Asisten AI belum diaktifkan oleh Admin. Silakan hubungi Admin."
    );
    err.code = "NO_API_KEY";
    throw err;
  }

  const prompt = buildPerangkatPrompt(req);
  const keyPool = cfg.proxyUrl ? [""] : (cfg.apiKeys && cfg.apiKeys.length ? cfg.apiKeys : [cfg.apiKey].filter(Boolean));
  let lastError = null;
  let quotaError = null;
  let invalidKeyCount = 0;

  for (let kIdx = 0; kIdx < keyPool.length; kIdx++) {
    const activeKey = keyPool[kIdx];
    const keyTag = keyPool.length > 1 ? ` • API #${kIdx + 1}` : "";
    const triedIds = new Set();
    const queue = [...GEMINI_MODELS];
    let discovered = false;

    while (queue.length > 0) {
      const model = queue.shift();
      if (!model || triedIds.has(model.id)) continue;
      triedIds.add(model.id);

      if (onModelSwitch) onModelSwitch(`${model.label}${keyTag}`);
      try {
        const text = await streamSingleGeminiModel({
          apiKey: activeKey,
          proxyUrl: cfg.proxyUrl,
          modelId: model.id,
          prompt,
          onChunk,
          signal
        });
        return { text, modelLabel: `${model.label}${keyTag}` };
      } catch (err) {
        if (err.name === "AbortError") throw err;
        lastError = err;
        const status = Number(err.status || 0);
        const msg = String(err.message || "").toLowerCase();
        // If one key is invalid and we have backup keys, rotate to the next key
        if (status === 401 || status === 403 || msg.includes("api key not valid") || msg.includes("api_key_invalid")) {
          invalidKeyCount += 1;
          break;
        }
        if (status === 429 || /quota|rate limit|resource_exhausted/.test(msg)) {
          quotaError = err;
        }
        if (queue.length === 0 && !discovered && !cfg.proxyUrl && activeKey) {
          discovered = true;
          const autoModels = await discoverAvailableGeminiModels(activeKey, signal);
          for (const am of autoModels) {
            if (!triedIds.has(am.id)) queue.push(am);
          }
        }
      }
    }
  }

  if (invalidKeyCount === keyPool.length && !quotaError) {
    throw new Error(
      isAdmin
        ? "Seluruh Kunci API Gemini tidak valid atau belum aktif. Periksa kembali pengaturan Kunci API di menu Admin."
        : "Layanan Asisten AI sedang tidak aktif. Silakan hubungi Admin untuk memeriksa konfigurasi."
    );
  }
  if (quotaError) {
    throw new Error("Seluruh API Key sedang padat atau kuota sementara tercapai. Tambahkan API Key cadangan di menu Admin atau tunggu beberapa menit.");
  }
  const msg = String(lastError?.message || "Gagal menghubungi layanan Asisten AI.");
  throw new Error(msg);
}
