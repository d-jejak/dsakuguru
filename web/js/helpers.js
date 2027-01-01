/**
 * Safe HTML escaping, CSV/Word export, WhatsApp Web helpers,
 * Kurikulum Merdeka Rapor narrative generator, local preference storage,
 * Android Changelog highlights, and 14-table Supabase SQL reference.
 */

export const APP_VERSION_LABEL = "v1.7 • Sinkron Android & Web";

export const LATEST_CHANGELOG_HIGHLIGHTS = [
  {
    icon: "🌐",
    title: "Portofolio & Arsip Digital Guru",
    detail: "Bagikan CV pribadi lengkap (Foto Profil, Identitas, Moto Diri, Kontak Person Email & WhatsApp, Riwayat Kerja, Organisasi, Karya & Inovasi, Penghargaan, dan Administrasi Pembelajaran) lewat link khusus, link pendek, dan Kartu QR PNG."
  },
  {
    icon: "📁",
    title: "Kontrol Aktif/Nonaktif Dokumen Arsip Portofolio",
    detail: "Pilih dokumen perangkat ajar tertentu yang ingin ditampilkan atau disembunyikan di halaman portofolio publik dengan tombol cepat Aktifkan/Nonaktifkan Semua."
  },
  {
    icon: "📘",
    title: "Jurnal Mengajar Dropdown & Isi Manual",
    detail: "Pilih kelas, materi pokok sesuai mapel SD/SMP/SMA/SMK yang diampu, ringkasan kegiatan, refleksi, dan tindak lanjut lewat tombol dropdown atau isi manual."
  },
  {
    icon: "🗓",
    title: "Motivasi Hari Libur & Menu Kinerja Guru Responsif",
    detail: "Tambahan sapaan dan kata motivasi di hari libur (Sabtu & Minggu) serta penyempurnaan tombol menu kinerja guru agar rapi tanpa teks terpotong."
  },
  {
    icon: "🏆",
    title: "Cetak Poster Gelar Guru PNG (Admin)",
    detail: "Bagikan poster peringkat gelar keaktifan guru berformat PNG langsung ke Grup WA dari Dashboard Admin."
  },
  {
    icon: "💬",
    title: "Presensi Harian, Rekap Bulanan & Deskripsi Rapor Otomatis",
    detail: "Batalkan salah pilih status kehadiran dengan ketuk ulang, pantau rekap bulanan per kelas, kirim laporan ke Grup WA, dan susun deskripsi rapor Kurikulum Merdeka otomatis."
  }
];

export const KKTP_LEVELS = [
  { code: "BB", label: "BB", full: "Belum Berkembang" },
  { code: "MB", label: "MB", full: "Mulai Berkembang" },
  { code: "BSH", label: "BSH", full: "Berkembang Sesuai Harapan" },
  { code: "SB", label: "SB", full: "Sangat Berkembang" }
];

export const DAYS_MAP = {
  1: "Senin",
  2: "Selasa",
  3: "Rabu",
  4: "Kamis",
  5: "Jumat",
  6: "Sabtu"
};

export function esc(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function getGreetingId() {
  const h = new Date().getHours();
  if (h < 11) return "Selamat Pagi";
  if (h < 15) return "Selamat Siang";
  if (h < 18) return "Selamat Sore";
  return "Selamat Malam";
}

const DAILY_MOTIVATION_ALL_ROLES = [
  "Setiap langkah kecil yang Anda lakukan hari ini sedang membentuk masa depan hebat generasi bangsa.",
  "Mendidik dengan hati menyalakan rasa ingin tahu dan kepercayaan diri yang tak mudah padam.",
  "Ketulusan, kesabaran, dan teladan Anda adalah pelajaran terindah yang selalu dikenang sepanjang masa.",
  "Hari baru adalah kesempatan baru untuk menghadirkan energi positif, solusi kreatif, dan keberkahan.",
  "Tidak ada usaha baik di dunia pendidikan yang sia-sia; setiap benih kebaikan akan tumbuh pada waktunya.",
  "Kolaborasi yang hangat antara pendidik dan sekolah melahirkan lingkungan belajar yang aman dan membahagiakan.",
  "Kehebatan sebuah sekolah dimulai dari semangat belajar warganya — teruslah menjadi sumber inspirasi hari ini.",
  "Tetap jaga kesehatan dan syukuri setiap pencapaian kecil hari ini; Anda sedang melakukan pekerjaan mulia."
];

export function getDailyMotivationQuoteWeb(now = new Date()) {
  const start = new Date(now.getFullYear(), 0, 0);
  const dayOfYear = Math.floor((now - start) / 86400000);
  const seed = now.getFullYear() * 366 + dayOfYear;
  return DAILY_MOTIVATION_ALL_ROLES[Math.abs(seed) % DAILY_MOTIVATION_ALL_ROLES.length];
}

export function renderDailyMotivationCardHtml(now = new Date()) {
  const quote = getDailyMotivationQuoteWeb(now);
  return `
    <div class="card daily-motivation-strip" style="display:flex;align-items:flex-start;gap:12px;padding:14px 16px;">
      <div style="width:36px;height:36px;min-width:36px;border-radius:12px;background:linear-gradient(135deg,#7C3AED,#F5B727);display:grid;place-items:center;color:#fff;font-size:17px;box-shadow:0 6px 14px rgba(124,58,237,0.28);">✨</div>
      <div style="min-width:0;flex:1;">
        <div style="font-size:11.5px;font-weight:900;color:var(--primary);letter-spacing:0.2px;margin-bottom:2px;">Motivasi Hari Ini</div>
        <div style="font-size:13px;line-height:1.45;color:var(--text);">“${esc(quote)}”</div>
      </div>
    </div>
  `;
}

export function getInitials(name) {
  const parts = String(name || "DG").trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "DG";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[1][0]).toUpperCase();
}

export function todayIso() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function currentMonthPrefix() {
  return todayIso().slice(0, 7); // YYYY-MM
}

export function formatDateId(isoOrMs) {
  if (!isoOrMs) return "-";
  const d = typeof isoOrMs === "number" ? new Date(isoOrMs) : new Date(isoOrMs);
  if (Number.isNaN(d.getTime())) return String(isoOrMs);
  return new Intl.DateTimeFormat("id-ID", {
    weekday: "long",
    day: "2-digit",
    month: "short",
    year: "numeric"
  }).format(d);
}

export function formatShortDate(ms) {
  if (!ms) return "-";
  const d = new Date(Number(ms));
  if (Number.isNaN(d.getTime())) return "-";
  return new Intl.DateTimeFormat("id-ID", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit"
  }).format(d);
}

export function showToast(message, type = "info") {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const el = document.createElement("div");
  el.className = `toast ${type}`;
  el.textContent = message;
  root.appendChild(el);
  setTimeout(() => {
    el.remove();
  }, 3500);
}

export function openModal({ title, bodyHtml, footerHtml = "", onMount = null }) {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.innerHTML = `
    <div class="modal-backdrop" id="active-modal-backdrop">
      <div class="modal-card" role="dialog" aria-modal="true">
        <div class="modal-head">
          <h3>${esc(title)}</h3>
          <button type="button" class="icon-btn" id="modal-close-btn" aria-label="Tutup">✕</button>
        </div>
        <div class="modal-body">${bodyHtml}</div>
        ${footerHtml ? `<div class="modal-foot">${footerHtml}</div>` : ""}
      </div>
    </div>
  `;
  const close = () => {
    root.innerHTML = "";
  };
  document.getElementById("modal-close-btn")?.addEventListener("click", close);
  document.getElementById("active-modal-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "active-modal-backdrop") close();
  });
  if (typeof onMount === "function") onMount({ close, root });
  return close;
}

export function normalizePhoneId(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  if (digits.length < 9) return null;
  let norm = digits;
  if (digits.startsWith("0")) norm = "62" + digits.slice(1);
  else if (digits.startsWith("8")) norm = "62" + digits;
  return norm.length >= 10 && norm.length <= 15 ? norm : null;
}

export function normalizeWaGroupLink(raw) {
  const m = String(raw || "").match(/(?:https?:\/\/)?(?:www\.)?chat\.whatsapp\.com\/([A-Za-z0-9_-]{8,})/i);
  return m ? `https://chat.whatsapp.com/${m[1]}` : null;
}

const LS_WA_GROUPS_KEY = "dsaku_web_wa_group_links";
export function getSavedWaGroupLinks() {
  try {
    return JSON.parse(localStorage.getItem(LS_WA_GROUPS_KEY) || "{}");
  } catch {
    return {};
  }
}

export function saveWaGroupLink(classroomId, link) {
  const map = getSavedWaGroupLinks();
  if (!link) delete map[classroomId];
  else map[classroomId] = link;
  localStorage.setItem(LS_WA_GROUPS_KEY, JSON.stringify(map));
}

/* Saved Quick-Login Accounts (Remember Me — matches Android AuthScreen.kt) */
const LS_SAVED_ACCOUNTS = "dsaku_web_saved_accounts";
export function getSavedLoginAccounts() {
  try {
    const arr = JSON.parse(localStorage.getItem(LS_SAVED_ACCOUNTS) || "[]");
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

export function rememberLoginAccount(email, fullName) {
  const cleanEmail = String(email || "").trim().toLowerCase();
  if (!cleanEmail) return;
  const list = getSavedLoginAccounts().filter((a) => a.email !== cleanEmail);
  list.unshift({ email: cleanEmail, fullName: fullName || cleanEmail, savedAt: Date.now() });
  localStorage.setItem(LS_SAVED_ACCOUNTS, JSON.stringify(list.slice(0, 5)));
}

export const MAPEL_SD_ALL = [
  "Matematika",
  "Bahasa Indonesia",
  "IPAS",
  "Pendidikan Pancasila",
  "Seni Budaya",
  "Bahasa Inggris",
  "PJOK",
  "Pendidikan Agama"
];

export const MAPEL_GURU_KELAS_SD = [
  "Matematika",
  "Bahasa Indonesia",
  "IPAS",
  "Pendidikan Pancasila",
  "Seni Budaya",
  "Bahasa Inggris"
];

export const MAPEL_SMP_ALL = [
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
];

export const MAPEL_SMA_ALL = [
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
];

export const MAPEL_SMK_ALL = [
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
];

export const MAPEL_GURU_MAPEL_SD = ["Pendidikan Agama", "PJOK"];
export const SUBJECT_BK = "Bimbingan & Konseling";

export function normalizeJenjangCode(raw) {
  const code = String(raw || "SD").trim().toUpperCase();
  if (code === "SMK" || code === "MAK") return "SMK";
  if (code === "SMA" || code === "MA") return "SMA";
  if (code === "SMP" || code === "MTS") return "SMP";
  return "SD";
}

export function jenjangDisplayLabel(raw) {
  const code = normalizeJenjangCode(raw);
  if (code === "SMK") return "SMK / MAK";
  if (code === "SMA") return "SMA / MA";
  if (code === "SMP") return "SMP / MTs";
  return "SD / MI";
}

export const REGISTRATION_ROLE_OPTIONS = [
  { code: "GURU_KELAS", label: "Guru Kelas", roleCode: "GURU" },
  { code: "GURU_MAPEL", label: "Guru Mapel", roleCode: "GURU" },
  { code: "GURU_BK", label: "Guru BK", roleCode: "GURU_BK" },
  { code: "KEPALA_SEKOLAH", label: "Kepala Sekolah", roleCode: "KEPALA_SEKOLAH" }
];

export function resolveRegistrationRoleType(user, extras) {
  const rc = String(user?.role_code || "GURU").toUpperCase();
  if (rc === "KEPALA_SEKOLAH") return "KEPALA_SEKOLAH";
  if (rc === "GURU_BK") return "GURU_BK";
  const explicit = String(extras?.teacherRoleType || "").toUpperCase();
  if (explicit === "GURU_MAPEL") return "GURU_MAPEL";
  if (explicit === "GURU_KELAS") return "GURU_KELAS";
  return extras?.isGuruKelasSd === false ? "GURU_MAPEL" : "GURU_KELAS";
}

export function registrationRoleLabel(roleType) {
  return REGISTRATION_ROLE_OPTIONS.find((r) => r.code === roleType)?.label || "Guru Kelas";
}

export function allowedSubjectsForRoleWeb(roleType, jenjang = "SD") {
  const j = normalizeJenjangCode(jenjang);
  if (roleType === "KEPALA_SEKOLAH") return [];
  if (roleType === "GURU_BK") return [SUBJECT_BK];
  if (roleType === "GURU_MAPEL") {
    if (j === "SD") return [...MAPEL_GURU_MAPEL_SD];
    if (j === "SMK") return [...MAPEL_SMK_ALL];
    return j === "SMA" ? [...MAPEL_SMA_ALL] : [...MAPEL_SMP_ALL];
  }
  if (j === "SD") return [...MAPEL_GURU_KELAS_SD];
  if (j === "SMK") return [...MAPEL_SMK_ALL];
  return j === "SMA" ? [...MAPEL_SMA_ALL] : [...MAPEL_SMP_ALL];
}

export function sanitizeSubjectsForRoleWeb(roleType, jenjang, selected) {
  const allowed = allowedSubjectsForRoleWeb(roleType, jenjang);
  if (roleType === "KEPALA_SEKOLAH") return [];
  if (roleType === "GURU_BK") return [SUBJECT_BK];
  if (roleType === "GURU_KELAS") return [...allowed];
  const arr = Array.isArray(selected) ? selected : [];
  const mapped = arr
    .map((s) => String(s || "").trim())
    .map((s) => allowed.find((a) => a.toLowerCase() === s.toLowerCase()))
    .filter(Boolean);
  return [...new Set(mapped)];
}

const SMK_NAME_REGEX = /\b(smk|smkn|smks|smkit|smki|smkk|smkm|mak|makn|maks)\d*\b|\bsekolah\s+menengah\s+kejuruan\b|\bmadrasah\s+aliyah\s+kejuruan\b/i;
const SMA_NAME_REGEX = /\b(sma|sman|smas|smait|smai|smak|smam|ma|man|mas|mam)\d*\b|\bsekolah\s+menengah\s+atas\b|\bmadrasah\s+aliyah\b/i;
const SMP_NAME_REGEX = /\b(smp|smpn|smps|smpit|smpi|smpk|smpm|mts|mtsn|mtss|mtsm)\d*\b|\bsekolah\s+menengah\s+pertama\b|\bmadrasah\s+tsanawiyah\b/i;
const SD_NAME_REGEX = /\b(sd|sdn|sds|sdit|sdi|sdk|sdm|mi|min|mis|mit)\d*\b|\bsekolah\s+dasar\b|\bmadrasah\s+ibtidaiyah\b/i;

export function inferJenjangFromSchoolName(schoolName) {
  const text = String(schoolName || "").trim();
  if (!text) return null;
  const isSmk = SMK_NAME_REGEX.test(text);
  const isSma = SMA_NAME_REGEX.test(text);
  const isSmp = SMP_NAME_REGEX.test(text);
  const isSd = SD_NAME_REGEX.test(text);
  if (isSmk && !isSma && !isSmp && !isSd) return "SMK";
  if (isSma && !isSmk && !isSmp && !isSd) return "SMA";
  if (isSmp && !isSd && !isSma && !isSmk) return "SMP";
  if (isSd && !isSmp && !isSma && !isSmk) return "SD";
  return null;
}

export function resolveEffectiveJenjangWeb(user, overrideSchoolName = "") {
  const schoolName = overrideSchoolName || user?.school_name || "";
  const inferred = inferJenjangFromSchoolName(schoolName);
  if (inferred) return inferred;
  return normalizeJenjangCode(user?.jenjang_code || "SD");
}

export function resolveTeacherSubjectsWeb(user, extras, overrideJenjang = "") {
  const jenjang = overrideJenjang
    ? normalizeJenjangCode(overrideJenjang)
    : resolveEffectiveJenjangWeb(user);
  const roleType = resolveRegistrationRoleType(user, extras);
  if (roleType === "KEPALA_SEKOLAH") return [];
  if (roleType === "GURU_BK") return [SUBJECT_BK];
  if (roleType === "GURU_KELAS") return allowedSubjectsForRoleWeb(roleType, jenjang);
  const sanitized = sanitizeSubjectsForRoleWeb(roleType, jenjang, extras?.mataPelajaranDiampu);
  return sanitized.length ? sanitized : allowedSubjectsForRoleWeb(roleType, jenjang);
}

/* Local Profile Extras per User (Kepala Sekolah, NIP Kepsek, Kota, Tahun Ajaran, Semester, Mapel Diampu, Auto-Sync, RoleType, WA) */
export function getLocalProfileExtras(uid) {
  try {
    const parsed = JSON.parse(localStorage.getItem(`dsaku_web_profile_extras_${uid}`) || "{}");
    return {
      kepalaSekolah: parsed.kepalaSekolah || "",
      nipKepalaSekolah: parsed.nipKepalaSekolah || "",
      npsn: String(parsed.npsn || "").replace(/\D/g, "").slice(0, 8),
      kota: parsed.kota || "",
      academicYear: parsed.academicYear || "2026/2027",
      semester: parsed.semester || "Semester 1 (Ganjil)",
      isGuruKelasSd: parsed.isGuruKelasSd !== false,
      teacherRoleType: String(parsed.teacherRoleType || "").toUpperCase(),
      whatsappNumber: String(parsed.whatsappNumber || "").replace(/\D/g, "").slice(0, 15),
      mataPelajaranDiampu: Array.isArray(parsed.mataPelajaranDiampu) ? parsed.mataPelajaranDiampu : [],
      autoSync: parsed.autoSync !== false,
      lastSyncMs: parsed.lastSyncMs || 0,
      kopBaris1: String(parsed.kopBaris1 || "").trim(),
      kopBaris2: String(parsed.kopBaris2 || "").trim(),
      kopNamaSekolah: String(parsed.kopNamaSekolah || "").trim(),
      kopAlamat: String(parsed.kopAlamat || "").trim(),
      kopKontak: String(parsed.kopKontak || "").trim(),
      kopLogoDataUrl: String(parsed.kopLogoDataUrl || "").trim(),
      kopLogoKananDataUrl: String(parsed.kopLogoKananDataUrl || "").trim(),
      roleConfirmedLocked: Boolean(parsed.roleConfirmedLocked),
      roleConfirmedAtMs: Number(parsed.roleConfirmedAtMs || 0)
    };
  } catch {
    return {
      kepalaSekolah: "",
      nipKepalaSekolah: "",
      npsn: "",
      kota: "",
      academicYear: "2026/2027",
      semester: "Semester 1 (Ganjil)",
      isGuruKelasSd: true,
      teacherRoleType: "",
      whatsappNumber: "",
      mataPelajaranDiampu: [],
      autoSync: true,
      lastSyncMs: 0,
      kopBaris1: "",
      kopBaris2: "",
      kopNamaSekolah: "",
      kopAlamat: "",
      kopKontak: "",
      kopLogoDataUrl: "",
      kopLogoKananDataUrl: "",
      roleConfirmedLocked: false,
      roleConfirmedAtMs: 0
    };
  }
}

export function renderPrintSignatureBlock(user, extras) {
  const kota = (extras?.kota || "").trim() || "....................";
  const tgl = new Intl.DateTimeFormat("id-ID", { day: "2-digit", month: "long", year: "numeric" }).format(new Date());
  const kepsek = (extras?.kepalaSekolah || "").trim() || "....................................";
  const nipKepsek = (extras?.nipKepalaSekolah || "").trim() || "-";
  const guru = (user?.full_name || "").trim() || "....................................";
  const nipGuru = (user?.nip || "").trim() || "-";
  return `
    <div class="print-only print-sig-wrap">
      <div class="print-sig-col">
        <div>Mengetahui,</div>
        <div>Kepala ${esc(user?.school_name || "Sekolah")}</div>
        <div class="print-sig-space"></div>
        <div style="font-weight:700;text-decoration:underline;">${esc(kepsek)}</div>
        <div>NIP. ${esc(nipKepsek)}</div>
      </div>
      <div class="print-sig-col">
        <div>${esc(kota)}, ${esc(tgl)}</div>
        <div>Guru / Pengampu</div>
        <div class="print-sig-space"></div>
        <div style="font-weight:700;text-decoration:underline;">${esc(guru)}</div>
        <div>NIP. ${esc(nipGuru)}</div>
      </div>
    </div>
  `;
}

export function saveLocalProfileExtras(uid, patch) {
  const next = { ...getLocalProfileExtras(uid), ...patch };
  localStorage.setItem(`dsaku_web_profile_extras_${uid}`, JSON.stringify(next));
  return next;
}

/* Student Development Notes (per-user localStorage matching Android Room StudentNote) */
export function getAllStudentNotes(uid) {
  try {
    return JSON.parse(localStorage.getItem(`dsaku_web_student_notes_${uid}`) || "{}");
  } catch {
    return {};
  }
}

export function getStudentNotes(uid, studentId) {
  const all = getAllStudentNotes(uid);
  return Array.isArray(all[studentId]) ? all[studentId] : [];
}

export function addStudentNote(uid, studentId, { category, title, content, dateIso }) {
  const all = getAllStudentNotes(uid);
  const list = Array.isArray(all[studentId]) ? all[studentId] : [];
  list.unshift({
    id: `note_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
    category: category || "AKADEMIK",
    title: String(title || "").trim(),
    content: String(content || "").trim(),
    dateIso: dateIso || todayIso(),
    createdAt: Date.now()
  });
  all[studentId] = list;
  localStorage.setItem(`dsaku_web_student_notes_${uid}`, JSON.stringify(all));
}

export function deleteStudentNote(uid, studentId, noteId) {
  const all = getAllStudentNotes(uid);
  all[studentId] = (all[studentId] || []).filter((n) => n.id !== noteId);
  localStorage.setItem(`dsaku_web_student_notes_${uid}`, JSON.stringify(all));
}

/* School Holidays / Kalender Pendidikan (per-user localStorage matching Android SchoolHoliday) */
export function getSchoolHolidays(uid) {
  try {
    const arr = JSON.parse(localStorage.getItem(`dsaku_web_holidays_${uid}`) || "[]");
    return Array.isArray(arr) ? arr.sort((a, b) => String(a.dateIso).localeCompare(String(b.dateIso))) : [];
  } catch {
    return [];
  }
}

export function saveSchoolHolidays(uid, list) {
  localStorage.setItem(`dsaku_web_holidays_${uid}`, JSON.stringify(list));
}

export const CALENDAR_CATEGORIES = {
  LIBUR_NASIONAL: { label: "Libur Nasional", defaultHoliday: true, pill: "pill-rose" },
  LIBUR_SEKOLAH: { label: "Libur Sekolah / Cuti", defaultHoliday: true, pill: "pill-amber" },
  PTS_STS: { label: "PTS / STS", defaultHoliday: false, pill: "pill-primary" },
  PAS_SAS: { label: "PAS / SAS", defaultHoliday: false, pill: "pill-primary" },
  RAPAT_AGENDA: { label: "Rapat & Agenda Sekolah", defaultHoliday: false, pill: "pill-blue" },
  HARI_EFEKTIF: { label: "Hari Efektif Khusus", defaultHoliday: false, pill: "pill-teal" }
};

export function getIndonesianNationalHolidaysSeed(ownerUserId, year = new Date().getFullYear()) {
  const y = String(year);
  const now = Date.now();
  return [
    { id: `hol_${ownerUserId}_${y}_0101`, owner_user_id: ownerUserId, date_iso: `${y}-01-01`, end_date_iso: "", title: "Tahun Baru Masehi", category_code: "LIBUR_NASIONAL", is_holiday: true, notes: "Libur Nasional", created_at_ms: now },
    { id: `hol_${ownerUserId}_${y}_0501`, owner_user_id: ownerUserId, date_iso: `${y}-05-01`, end_date_iso: "", title: "Hari Buruh Internasional", category_code: "LIBUR_NASIONAL", is_holiday: true, notes: "Libur Nasional", created_at_ms: now + 1 },
    { id: `hol_${ownerUserId}_${y}_0601`, owner_user_id: ownerUserId, date_iso: `${y}-06-01`, end_date_iso: "", title: "Hari Lahir Pancasila", category_code: "LIBUR_NASIONAL", is_holiday: true, notes: "Libur Nasional", created_at_ms: now + 2 },
    { id: `hol_${ownerUserId}_${y}_0817`, owner_user_id: ownerUserId, date_iso: `${y}-08-17`, end_date_iso: "", title: "Hari Kemerdekaan RI", category_code: "LIBUR_NASIONAL", is_holiday: true, notes: "Libur Nasional", created_at_ms: now + 3 },
    { id: `hol_${ownerUserId}_${y}_1225`, owner_user_id: ownerUserId, date_iso: `${y}-12-25`, end_date_iso: "", title: "Hari Raya Natal", category_code: "LIBUR_NASIONAL", is_holiday: true, notes: "Libur Nasional", created_at_ms: now + 4 },
    { id: `hol_${ownerUserId}_${y}_1226`, owner_user_id: ownerUserId, date_iso: `${y}-12-26`, end_date_iso: "", title: "Cuti Bersama / Libur Semester", category_code: "LIBUR_SEKOLAH", is_holiday: true, notes: "Libur Sekolah", created_at_ms: now + 5 }
  ];
}

export function buildDailyAttendanceWaText({ classroom, dateIso, students, dayMap, user, includeNames = true }) {
  const hadir = students.filter((s) => dayMap[s.id]?.status_code === "HADIR");
  const sakit = students.filter((s) => dayMap[s.id]?.status_code === "SAKIT");
  const izin = students.filter((s) => dayMap[s.id]?.status_code === "IZIN");
  const alpa = students.filter((s) => dayMap[s.id]?.status_code === "ALPA");
  const belum = Math.max(0, students.length - (hadir.length + sakit.length + izin.length + alpa.length));
  const lines = [
    `Assalamu'alaikum / Selamat pagi Bapak/Ibu orang tua/wali siswa *Kelas ${classroom.name}*.`,
    "",
    "*INFO KEHADIRAN SISWA HARIAN*",
    `Sekolah : ${user.school_name || "Sekolah"}`,
    `Kelas   : ${classroom.name} (${classroom.jenjang_code})`,
    `Hari/Tgl: ${formatDateId(dateIso)}`,
    "",
    `*Ringkasan Kehadiran (${students.length} siswa):*`,
    `• Hadir : ${hadir.length} siswa`,
    `• Sakit : ${sakit.length} siswa`,
    `• Izin  : ${izin.length} siswa`,
    `• Alpa  : ${alpa.length} siswa`
  ];
  if (belum > 0) lines.push(`• Belum tercatat : ${belum} siswa`);

  const absentTotal = sakit.length + izin.length + alpa.length;
  if (absentTotal === 0 && hadir.length > 0 && belum === 0) {
    lines.push("", `Alhamdulillah, seluruh siswa *Kelas ${classroom.name}* hadir lengkap hari ini.`);
  } else if (includeNames && absentTotal > 0) {
    lines.push("", "*Rincian Siswa Tidak Hadir:*");
    if (sakit.length) lines.push(`• Sakit : ${sakit.map((s) => s.full_name).join(", ")}`);
    if (izin.length) lines.push(`• Izin  : ${izin.map((s) => s.full_name).join(", ")}`);
    if (alpa.length) lines.push(`• Alpa  : ${alpa.map((s) => s.full_name).join(", ")}`);
  }

  lines.push("", `Terima kasih atas perhatian dan kerja sama Bapak/Ibu. Hormat kami, *${user.full_name}*.`);
  return lines.join("\n");
}

export function buildRecapAttendanceWaText({ classroom, periodLabel, recapRows, user, includeAttention = true }) {
  const totalH = recapRows.reduce((a, r) => a + r.hadir, 0);
  const totalS = recapRows.reduce((a, r) => a + r.sakit, 0);
  const totalI = recapRows.reduce((a, r) => a + r.izin, 0);
  const totalA = recapRows.reduce((a, r) => a + r.alpa, 0);
  const grand = totalH + totalS + totalI + totalA;
  const avgPct = grand > 0 ? Math.round((totalH / grand) * 100) : 0;

  const lines = [
    `Assalamu'alaikum Bapak/Ibu orang tua/wali siswa *Kelas ${classroom.name}*.`,
    "",
    `*REKAP KEHADIRAN SISWA (${periodLabel.toUpperCase()})*`,
    `Sekolah : ${user.school_name || "Sekolah"}`,
    `Kelas   : ${classroom.name} (${classroom.jenjang_code})`,
    `Total Siswa : ${recapRows.length} siswa`,
    "",
    `*Ringkasan Kehadiran Kelas:*`,
    `• Persentase Hadir : *${avgPct}%*`,
    `• Total Hadir : ${totalH} kali`,
    `• Total Sakit : ${totalS} kali`,
    `• Total Izin  : ${totalI} kali`,
    `• Total Alpa  : ${totalA} kali`
  ];

  const needAttention = recapRows.filter((r) => r.alpa > 0 || (r.total > 0 && r.pct < 85));
  if (includeAttention && needAttention.length > 0) {
    lines.push("", "*Perlu Perhatian Kehadiran:*");
    needAttention.slice(0, 12).forEach((r) => {
      lines.push(`• ${r.student.full_name} (H:${r.hadir}, S:${r.sakit}, I:${r.izin}, A:${r.alpa} — ${r.pct}%)`);
    });
  }

  lines.push("", `Terima kasih atas pendampingan Bapak/Ibu. Hormat kami, *${user.full_name}*.`);
  return lines.join("\n");
}

export function buildRaporNarrative(studentName, subject, avgScore, kktp = 75) {
  const s = Math.round(avgScore);
  const mapel = subject || "mata pelajaran";
  if (s >= 90) {
    return `${studentName} menunjukkan penguasaan sangat baik pada materi ${mapel} dengan pemahaman konsep yang kuat, mandiri, serta mampu menerapkan keterampilan secara konsisten.`;
  }
  if (s >= kktp) {
    return `${studentName} menunjukkan penguasaan baik pada materi ${mapel} sesuai kriteria ketercapaian tujuan pembelajaran, dan berpotensi semakin berkembang melalui latihan pengayaan.`;
  }
  if (s >= kktp - 12) {
    return `${studentName} mulai berkembang dalam memahami materi ${mapel}; perlu pendampingan dan latihan terarah pada konsep inti agar mencapai kriteria ketercapaian secara optimal.`;
  }
  return `${studentName} memerlukan bimbingan intensif pada materi dasar ${mapel} melalui pendampingan bertahap di sekolah dan dukungan latihan rutin di rumah.`;
}

export function downloadCsv(filename, headers, rows) {
  const escapeCell = (c) => `"${String(c ?? "").replace(/"/g, '""')}"`;
  const csv = [headers.map(escapeCell).join(","), ...rows.map((r) => r.map(escapeCell).join(","))].join("\r\n");
  const blob = new Blob(["\uFEFF" + csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename.endsWith(".csv") ? filename : `${filename}.csv`;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function buildOfficialDocHtml({ title, bodyHtml, bodyText, meta = null, user = null, extras = null }) {
  const customSchoolName = String(extras?.kopNamaSekolah || "").trim();
  const kopSekolah = (customSchoolName || meta?.nama_sekolah || user?.school_name || "SATUAN PENDIDIKAN").toUpperCase();
  const kopBaris1 = String(extras?.kopBaris1 || "").trim();
  const kopBaris2 = String(extras?.kopBaris2 || "").trim();
  const kopAlamat = String(extras?.kopAlamat || "").trim();
  const kopKontak = String(extras?.kopKontak || "").trim();
  const kopLogoKiriUrl = String(extras?.kopLogoDataUrl || "").trim();
  const kopLogoKananUrl = String(extras?.kopLogoKananDataUrl || "").trim();
  const hasLogoKiri = /^data:image\/(png|jpeg|jpg|webp);base64,/i.test(kopLogoKiriUrl);
  const hasLogoKanan = /^data:image\/(png|jpeg|jpg|webp);base64,/i.test(kopLogoKananUrl);
  const hasAnyLogo = hasLogoKiri || hasLogoKanan;
  const hasCustomKop = Boolean(kopBaris1 || kopBaris2 || customSchoolName || kopAlamat || kopKontak || hasAnyLogo);
  const kota = (extras?.kota || "").trim() || "[Kota]";
  const tgl = new Intl.DateTimeFormat("id-ID", { day: "2-digit", month: "long", year: "numeric" }).format(new Date());
  const isKepsekRole = String(user?.role_code || "").toUpperCase() === "KEPALA_SEKOLAH";
  const kepsek = isKepsekRole
    ? ((meta?.nama_guru || user?.full_name || extras?.kepalaSekolah || "").trim() || "[Nama Kepala Sekolah]")
    : ((extras?.kepalaSekolah || meta?.nama_guru || user?.full_name || "").trim() || "[Nama Kepala Sekolah]");
  const nipKepsek = isKepsekRole
    ? ((user?.nip || extras?.nipKepalaSekolah || "").trim() || "-")
    : ((extras?.nipKepalaSekolah || user?.nip || "").trim() || "-");
  const guru = (meta?.nama_guru || user?.full_name || "").trim() || "....................................";
  const nipGuru = (user?.nip || "").trim() || "-";
  const featureCode = String(meta?.feature_code || "").toUpperCase();
  const isOfficialSk = featureCode === "KS_SK_PEMBAGIAN_TUGAS";
  const isOfficialSurat = featureCode === "KS_SURAT_DINAS";
  const isOfficial = isOfficialSk || isOfficialSurat;

  const enhanceContentForWord = (rawHtml) => {
    if (!rawHtml) return "";
    return String(rawHtml)
      .replace(/<table\b([^>]*)>/gi, (m, attrs) => {
        if (/class=["'][^"']*(kop-tbl|meta-tbl|sig-tbl)/i.test(attrs)) return m;
        const cleanAttrs = attrs
          .replace(/\b(border|cellspacing|cellpadding|width)\s*=\s*["'][^"']*["']/gi, "")
          .trim();
        return `<table border="1" cellspacing="0" cellpadding="4" width="100%" ${cleanAttrs} style="width:100%;border-collapse:collapse;mso-table-lspace:0pt;mso-table-rspace:0pt;margin:6pt 0 10pt;font-size:10pt;line-height:1.28;border:0.75pt solid #333333;">`;
      })
      .replace(/<tr\b([^>]*)>/gi, '<tr$1 style="page-break-inside:avoid;mso-yfti-irow:0;">')
      .replace(/<th\b([^>]*)>/gi, (m, attrs) => {
        if (/style=/i.test(attrs)) return m;
        return `<th${attrs} style="border:0.75pt solid #333333;mso-border-alt:solid #333333 .5pt;background:#EFEFEF;padding:4pt 5pt;font-weight:bold;text-align:center;vertical-align:middle;font-size:10pt;">`;
      })
      .replace(/<td\b([^>]*)>/gi, (m, attrs) => {
        if (/style=/i.test(attrs)) return m;
        return `<td${attrs} style="border:0.75pt solid #333333;mso-border-alt:solid #333333 .5pt;padding:3.5pt 5pt;text-align:left;vertical-align:top;font-size:10pt;word-wrap:break-word;">`;
      });
  };

  const renderKopWrapper = (innerHtml, lineColor = "#000000") => {
    const ruleStyle = `border-bottom:3pt double ${lineColor};mso-border-bottom-alt:double ${lineColor} 2.25pt;padding-bottom:6pt;margin-bottom:12pt;`;
    if (!hasAnyLogo) {
      return `<table width="100%" border="0" cellspacing="0" cellpadding="0" class="kop-tbl" style="width:100%;border-collapse:collapse;border:none;${ruleStyle}"><tr><td style="border:none;mso-border-alt:none;text-align:center;padding:0 0 6pt;vertical-align:middle;">${innerHtml}</td></tr></table>`;
    }
    return `<table width="100%" border="0" cellspacing="0" cellpadding="0" class="kop-tbl" style="width:100%;border-collapse:collapse;border:none;${ruleStyle}"><tr>
      <td width="72" class="kop-logo-cell" style="width:54pt;border:none;mso-border-alt:none;text-align:center;vertical-align:middle;padding:0 4pt 6pt 0;">${hasLogoKiri ? `<img src="${esc(kopLogoKiriUrl)}" width="62" height="62" alt="Logo Kiri" style="width:46pt;height:auto;max-height:50pt;" />` : "&nbsp;"}</td>
      <td class="kop-text-cell" style="border:none;mso-border-alt:none;text-align:center;vertical-align:middle;padding:0 4pt 6pt 4pt;">${innerHtml}</td>
      <td width="72" class="kop-logo-cell" style="width:54pt;border:none;mso-border-alt:none;text-align:center;vertical-align:middle;padding:0 0 6pt 4pt;">${hasLogoKanan ? `<img src="${esc(kopLogoKananUrl)}" width="62" height="62" alt="Logo Kanan" style="width:46pt;height:auto;max-height:50pt;" />` : "&nbsp;"}</td>
    </tr></table>`;
  };

  const wordHeadOpen = `<!DOCTYPE html>
<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:w="urn:schemas-microsoft-com:office:word" xmlns="http://www.w3.org/TR/REC-html40" lang="id">
<head>
<meta charset="utf-8" />
<meta http-equiv="Content-Type" content="text/html; charset=utf-8" />
<title>${esc(title)}</title>
<!--[if gte mso 9]><xml>
<w:WordDocument>
  <w:View>Print</w:View>
  <w:Zoom>100</w:Zoom>
  <w:DoNotOptimizeForBrowser/>
  <w:ValidateAgainstSchemas/>
  <w:SaveIfXMLInvalid>false</w:SaveIfXMLInvalid>
</w:WordDocument>
</xml><![endif]-->`;

  const pageSetupCss = `
  @page { size: 21.0cm 29.7cm; margin: 1.5cm 1.8cm 1.5cm 1.8cm; }
  @page WordSection1 {
    size: 21.0cm 29.7cm;
    margin: 1.5cm 1.8cm 1.5cm 1.8cm;
    mso-header-margin: 0.8cm;
    mso-footer-margin: 0.8cm;
    mso-paper-source: 0;
  }
  div.WordSection1 { page: WordSection1; }
  body { font-family: "Times New Roman", Times, Georgia, serif; font-size: 11pt; line-height: 1.35; color: #000000; margin: 0; padding: 0; }
  .kop-tbl { width: 100%; border-collapse: collapse; border: none; mso-table-lspace: 0pt; mso-table-rspace: 0pt; }
  .kop-instansi { font-size: 11pt; font-weight: bold; letter-spacing: 0.2pt; line-height: 1.25; margin: 0; }
  .kop-title { font-size: 14pt; font-weight: bold; letter-spacing: 0.3pt; line-height: 1.25; margin: 1pt 0; }
  .kop-addr { font-size: 8.5pt; line-height: 1.25; margin: 1pt 0 0; color: #222222; }
  .kop-sub { font-size: 9.5pt; line-height: 1.25; margin: 2pt 0 0; color: #222222; }
  h1, h2, h3, h4 { page-break-after: avoid; mso-pagination: lines-together; font-family: "Times New Roman", Times, serif; }
  h1.doc-title { font-size: 12.5pt; font-weight: bold; text-align: center; text-transform: uppercase; margin: 6pt 0 10pt; line-height: 1.3; }
  .meta-tbl { width: 100%; border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; margin: 0 0 11pt; font-size: 10.5pt; }
  .meta-tbl td { border: 0.75pt solid #666666; mso-border-alt: solid #666666 .5pt; padding: 3pt 6pt; vertical-align: top; line-height: 1.28; }
  .doc-body p { margin: 0 0 4.5pt; line-height: 1.35; text-align: justify; mso-pagination: widow-orphan; }
  .doc-body ul, .doc-body ol { margin: 2pt 0 6pt 18pt; padding-left: 14pt; }
  .doc-body li { margin: 0 0 2.5pt; line-height: 1.32; text-align: justify; }
  .doc-body h1 { font-size: 11.5pt; font-weight: bold; margin: 10pt 0 4pt; }
  .doc-body h2 { font-size: 11pt; font-weight: bold; margin: 8pt 0 3pt; }
  .doc-body h3, .doc-body h4 { font-size: 10.5pt; font-weight: bold; margin: 6pt 0 2pt; }
  .doc-body table { width: 100%; border-collapse: collapse; margin: 6pt 0 10pt; font-size: 10pt; }
  .doc-body th, .doc-body td { border: 0.75pt solid #333333; padding: 3.5pt 5pt; text-align: left; vertical-align: top; }
  .doc-body th { background: #EFEFEF; font-weight: bold; text-align: center; }
  .doc-body hr { border: none; border-top: 0.75pt solid #999999; margin: 8pt 0; }
  .sig-tbl { width: 100%; border-collapse: collapse; border: none; mso-table-lspace: 0pt; mso-table-rspace: 0pt; margin-top: 22pt; page-break-inside: avoid; }
  .sig-tbl td { border: none; mso-border-alt: none; width: 50%; vertical-align: top; font-size: 10.5pt; line-height: 1.3; padding: 0; }
  .sig-space { height: 48pt; line-height: 48pt; }
  @media screen {
    body { max-width: 21cm; margin: 0 auto; padding: 1.5cm 1.8cm; background: #fff; }
  }
  @media print {
    body { margin: 0; padding: 0; }
  }
`;

  if (isOfficial) {
    const isPrivate = kopSekolah.includes("SWASTA") || kopSekolah.includes("YAYASAN");
    const kotaRaw = (extras?.kota || "").trim();
    const instansiLine = kopBaris1
      ? kopBaris1.toUpperCase()
      : isPrivate
      ? "YAYASAN / PENYELENGGARA PENDIDIKAN [NAMA YAYASAN]"
      : kotaRaw
      ? (/^(kota|kab)/i.test(kotaRaw) ? `PEMERINTAH ${kotaRaw.toUpperCase()}` : `PEMERINTAH KABUPATEN/KOTA ${kotaRaw.toUpperCase()}`)
      : "PEMERINTAH KABUPATEN/KOTA [NAMA DAERAH]";
    const subInstansi = kopBaris2
      ? kopBaris2.toUpperCase()
      : (isPrivate ? "SATUAN PENDIDIKAN SWASTA" : "DINAS PENDIDIKAN");
    const npsn = String(extras?.npsn || user?.npsn || "").trim();
    const addrText = kopAlamat
      ? kopAlamat
      : kopKontak
      ? (npsn ? `NPSN: ${npsn} • ${kota}` : kota)
      : `Alamat: [Alamat Lengkap Sekolah] • NPSN: ${npsn || "[NPSN]"} • ${kota} • Email: [email@sekolah.sch.id]`;
    const contactText = kopKontak
      ? ((npsn && !/npsn/i.test(kopKontak) && !/npsn/i.test(addrText)) ? `NPSN: ${npsn} • ${kopKontak}` : kopKontak)
      : (kopAlamat && npsn ? `NPSN: ${npsn}` : "");
    const rawContent = bodyHtml || `<p style="white-space:pre-wrap;margin:0;">${esc(bodyText || "")}</p>`;
    const plainCheck = String(bodyText || bodyHtml || "").replace(/<[^>]+>/g, "\n");
    const hasEmbeddedSig = /(nip\.?\s*[:\s]|tanda tangan|meterai)/i.test(plainCheck.slice(-600)) && /(kepala |ditetapkan di|pihak pertama|pihak kedua)/i.test(plainCheck.slice(-800));
    const isDualSig = /(kuasa|mandat|berita acara)/i.test(`${meta?.alokasi_waktu || ""} ${title || ""}`);

    const officialBodyHtml = enhanceContentForWord(
      rawContent
        .replace(/<hr\s*\/?>\s*(<h1[^>]*>\s*LAMPIRAN)/gi, "$1")
        .replace(/<h1([^>]*)>(\s*LAMPIRAN[^<]*)<\/h1>/gi, '<h1$1 class="lampiran-break" style="page-break-before:always;margin-top:0;font-size:11.5pt;">$2</h1>')
        .replace(/<h1([^>]*)>(\s*(?:KEPUTUSAN KEPALA|SURAT KEPUTUSAN|SURAT TUGAS|SURAT PERINTAH TUGAS|SURAT KETERANGAN|SURAT DISPENSASI|SURAT REKOMENDASI|SURAT KUASA|SURAT MANDAT|SURAT EDARAN|BERITA ACARA|NOMOR\s*:|TENTANG|MEMUTUSKAN|MENUGASKAN|MEMERINTAHKAN|LULUS|KEPALA\s+)[^<]*)<\/h1>/gi, (m, attrs, txt) => {
          const clean = txt.trim();
          const underline = /^(SURAT TUGAS|SURAT KETERANGAN|SURAT DISPENSASI|SURAT KUASA|BERITA ACARA|MEMUTUSKAN|MENUGASKAN)/i.test(clean);
          return `<h1${attrs} class="decree-center${underline ? " decree-underline" : ""}" style="text-align:center;margin:${underline ? "8pt 0 4pt" : "2pt 0"};font-size:11.5pt;${underline ? "text-decoration:underline;" : ""}">${clean}</h1>`;
        })
    );

    const fallbackSig = !hasEmbeddedSig && !isDualSig
      ? `<table width="100%" border="0" cellspacing="0" cellpadding="0" class="sig-tbl" style="width:100%;border-collapse:collapse;border:none;margin-top:22pt;page-break-inside:avoid;">
          <tr>
            <td width="52%" style="width:52%;border:none;mso-border-alt:none;">&nbsp;</td>
            <td width="48%" style="width:48%;border:none;mso-border-alt:none;vertical-align:top;font-size:10.5pt;line-height:1.3;">
              ${isOfficialSk ? `<div>Ditetapkan di : ${esc(kota)}</div><div>Pada tanggal : ${esc(tgl)}</div>` : `<div>${esc(kota)}, ${esc(tgl)}</div>`}
              <div>Kepala ${esc(meta?.nama_sekolah || user?.school_name || "Sekolah")},</div>
              <div class="sig-space">&nbsp;</div>
              <div style="font-weight:bold;text-decoration:underline;">${esc(kepsek)}</div>
              <div>NIP. ${esc(nipKepsek)}</div>
            </td>
          </tr>
        </table>`
      : "";

    const officialKopInner = `
      <div class="kop-instansi">${esc(instansiLine)}</div>
      <div class="kop-instansi">${esc(subInstansi)}</div>
      <div class="kop-title">${esc(kopSekolah)}</div>
      <div class="kop-addr">${esc(addrText)}</div>
      ${contactText ? `<div class="kop-addr">${esc(contactText)}</div>` : ""}
    `;

    return `${wordHeadOpen}<style>${pageSetupCss}</style></head><body><div class="WordSection1">
      ${renderKopWrapper(officialKopInner, "#000000")}
      <div class="doc-body">${officialBodyHtml}</div>
      ${fallbackSig}
    </div></body></html>`;
  }

  const metaRows = meta
    ? `<table width="100%" border="1" cellspacing="0" cellpadding="4" class="meta-tbl" style="width:100%;border-collapse:collapse;margin:0 0 11pt;font-size:10.5pt;">
        <tr><td width="27%" style="width:27%;background:#F8FAFC;font-weight:bold;border:0.75pt solid #666666;padding:3pt 6pt;">Satuan Pendidikan</td><td width="3%" style="width:3%;text-align:center;border:0.75pt solid #666666;padding:3pt 2pt;">:</td><td width="70%" style="width:70%;border:0.75pt solid #666666;padding:3pt 6pt;">${esc(meta.nama_sekolah || user?.school_name || "-")}</td></tr>
        <tr><td style="background:#F8FAFC;font-weight:bold;border:0.75pt solid #666666;padding:3pt 6pt;">Mata Pelajaran</td><td style="text-align:center;border:0.75pt solid #666666;padding:3pt 2pt;">:</td><td style="border:0.75pt solid #666666;padding:3pt 6pt;">${esc(meta.mapel || "-")}</td></tr>
        <tr><td style="background:#F8FAFC;font-weight:bold;border:0.75pt solid #666666;padding:3pt 6pt;">Kelas / Fase</td><td style="text-align:center;border:0.75pt solid #666666;padding:3pt 2pt;">:</td><td style="border:0.75pt solid #666666;padding:3pt 6pt;">${esc(meta.kelas || "-")} ${meta.fase ? `(${esc(meta.fase)})` : ""}</td></tr>
        <tr><td style="background:#F8FAFC;font-weight:bold;border:0.75pt solid #666666;padding:3pt 6pt;">Semester / Topik</td><td style="text-align:center;border:0.75pt solid #666666;padding:3pt 2pt;">:</td><td style="border:0.75pt solid #666666;padding:3pt 6pt;">${esc(meta.semester || "-")} — ${esc(meta.topik || "-")}</td></tr>
        <tr><td style="background:#F8FAFC;font-weight:bold;border:0.75pt solid #666666;padding:3pt 6pt;">Guru Pengampu</td><td style="text-align:center;border:0.75pt solid #666666;padding:3pt 2pt;">:</td><td style="border:0.75pt solid #666666;padding:3pt 6pt;">${esc(guru)} (NIP. ${esc(nipGuru)})</td></tr>
      </table>`
    : "";
  const contentBlock = enhanceContentForWord(
    bodyHtml || `<p style="white-space:pre-wrap;margin:0;">${esc(bodyText || "")}</p>`
  );
  const stdKopInner = hasCustomKop
    ? `
      ${kopBaris1 ? `<div class="kop-instansi">${esc(kopBaris1.toUpperCase())}</div>` : ""}
      ${kopBaris2 ? `<div class="kop-instansi">${esc(kopBaris2.toUpperCase())}</div>` : ""}
      <div class="kop-title">${esc(kopSekolah)}</div>
      ${kopAlamat ? `<div class="kop-addr">${esc(kopAlamat)}</div>` : ""}
      ${kopKontak ? `<div class="kop-addr">${esc(kopKontak)}</div>` : ""}
      <div class="kop-sub">PERANGKAT PEMBELAJARAN KURIKULUM MERDEKA • TAHUN AJARAN ${esc(extras?.academicYear || "2026/2027")}</div>
    `
    : `
      <div class="kop-title">${esc(kopSekolah)}</div>
      <div class="kop-sub">PERANGKAT PEMBELAJARAN KURIKULUM MERDEKA • TAHUN AJARAN ${esc(extras?.academicYear || "2026/2027")}</div>
    `;

  return `${wordHeadOpen}<style>${pageSetupCss}</style></head><body><div class="WordSection1">
    ${renderKopWrapper(stdKopInner, "#111111")}
    <h1 class="doc-title">${esc(title)}</h1>
    ${metaRows}
    <div class="doc-body">${contentBlock}</div>
    <table width="100%" border="0" cellspacing="0" cellpadding="0" class="sig-tbl" style="width:100%;border-collapse:collapse;border:none;margin-top:24pt;page-break-inside:avoid;">
      <tr>
        <td width="50%" style="width:50%;border:none;mso-border-alt:none;vertical-align:top;padding:0 12pt 0 0;font-size:10.5pt;line-height:1.3;">
          <div>Mengetahui,</div>
          <div>Kepala ${esc(meta?.nama_sekolah || user?.school_name || "Sekolah")}</div>
          <div class="sig-space">&nbsp;</div>
          <div style="font-weight:bold;text-decoration:underline;">${esc(kepsek)}</div>
          <div>NIP. ${esc(nipKepsek)}</div>
        </td>
        <td width="50%" style="width:50%;border:none;mso-border-alt:none;vertical-align:top;padding:0 0 0 28pt;font-size:10.5pt;line-height:1.3;">
          <div>${esc(kota)}, ${esc(tgl)}</div>
          <div>Guru / Pengampu</div>
          <div class="sig-space">&nbsp;</div>
          <div style="font-weight:bold;text-decoration:underline;">${esc(guru)}</div>
          <div>NIP. ${esc(nipGuru)}</div>
        </td>
      </tr>
    </table>
  </div></body></html>`;
}

export function downloadWordDoc(filename, title, bodyText, extraOpts = {}) {
  const html = buildOfficialDocHtml({ title, bodyText, ...extraOpts });
  const blob = new Blob(["\uFEFF" + html], { type: "application/msword;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename.replace(/[^\w\-]+/g, "_") + ".doc";
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function printOfficialDocA4({ title, bodyHtml, bodyText, meta = null, user = null, extras = null }) {
  const w = window.open("", "_blank");
  if (!w) {
    showToast("Izinkan pop-up browser agar dapat mencetak dokumen A4.", "error");
    return;
  }
  w.document.write(buildOfficialDocHtml({ title, bodyHtml, bodyText, meta, user, extras }));
  w.document.close();
  setTimeout(() => w.print(), 250);
}

export async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    const ta = document.createElement("textarea");
    ta.value = text;
    document.body.appendChild(ta);
    ta.select();
    const ok = document.execCommand("copy");
    ta.remove();
    return ok;
  }
}

export const SUPABASE_14_TABLES_SQL = `-- D'SAKU GURU — Skrip SQL Lengkap 16 Tabel Cloud Supabase (Android + Web)
-- Aman dijalankan ulang pada database lama (CREATE IF NOT EXISTS + ALTER ADD COLUMN IF NOT EXISTS)

create table if not exists public.perangkat_ajar (
  id text primary key,
  feature_code text not null,
  judul text not null,
  mapel text not null,
  kelas text not null,
  fase text not null,
  semester text not null,
  topik text not null,
  alokasi_waktu text not null default '',
  nama_guru text not null,
  nama_sekolah text not null,
  konten text not null,
  created_at_ms bigint not null,
  owner_user_id text not null default ''
);

alter table public.perangkat_ajar
  add column if not exists owner_user_id text not null default '';

create index if not exists idx_perangkat_ajar_owner
  on public.perangkat_ajar (owner_user_id);

create table if not exists public.dsaku_users (
  id text primary key,
  full_name text not null,
  email text not null unique,
  password_hash text not null,
  nip text not null default '-',
  school_name text not null default '',
  jenjang_code text not null default 'SD',
  role_code text not null default 'GURU',
  status_code text not null default 'PENDING',
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_classrooms (
  id text primary key,
  owner_user_id text not null,
  name text not null,
  jenjang_code text not null,
  grade_level text not null,
  subject_focus text not null,
  academic_year text not null,
  homeroom_teacher text not null,
  wa_group_link text not null default '',
  created_at_ms bigint not null default 0
);
alter table public.dsaku_classrooms add column if not exists wa_group_link text not null default '';

create table if not exists public.dsaku_students (
  id text primary key,
  classroom_id text not null,
  nisn text not null default '-',
  full_name text not null,
  gender text not null default 'L',
  parent_phone text not null default '',
  notes text not null default '',
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_schedules (
  id text primary key,
  owner_user_id text not null,
  classroom_id text not null,
  classroom_name text not null,
  day_order integer not null,
  start_time text not null,
  end_time text not null,
  subject text not null,
  room text not null default '',
  notes text not null default ''
);

create table if not exists public.dsaku_attendance (
  id text primary key,
  classroom_id text not null,
  student_id text not null,
  date_iso text not null,
  status_code text not null,
  note text not null default '',
  updated_at_ms bigint not null default 0
);

create table if not exists public.dsaku_journals (
  id text primary key,
  owner_user_id text not null,
  classroom_id text not null,
  classroom_name text not null,
  date_iso text not null,
  lesson_period text not null,
  subject text not null,
  topic text not null,
  learning_activities text not null default '',
  reflection text not null default '',
  follow_up text not null default '',
  present_count integer not null default 0,
  absent_count integer not null default 0,
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_formative_assessments (
  id text primary key,
  owner_user_id text not null,
  classroom_id text not null,
  classroom_name text not null,
  subject text not null,
  title text not null,
  learning_objective text not null default '-',
  mode_code text not null,
  date_iso text not null,
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_formative_entries (
  id text primary key,
  assessment_id text not null,
  student_id text not null,
  level_code text not null,
  optional_score integer,
  feedback_note text not null default '',
  updated_at_ms bigint not null default 0
);

create table if not exists public.dsaku_summative_assessments (
  id text primary key,
  owner_user_id text not null,
  classroom_id text not null,
  classroom_name text not null,
  subject text not null,
  title text not null,
  category_code text not null,
  kktp_threshold integer not null default 75,
  weight_percent integer not null default 100,
  date_iso text not null,
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_summative_entries (
  id text primary key,
  assessment_id text not null,
  student_id text not null,
  score integer not null default 0,
  description_note text not null default '',
  updated_at_ms bigint not null default 0
);

create table if not exists public.dsaku_announcements (
  id text primary key,
  school_name text not null default '',
  author_user_id text not null,
  author_name text not null,
  title text not null,
  message text not null,
  category_code text not null default 'PENGUMUMAN',
  pinned boolean not null default false,
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_activity_logs (
  id text primary key,
  user_id text not null,
  user_name text not null,
  user_email text not null default '',
  school_name text not null default '',
  action_type text not null default 'GENERATE_AI',
  action_title text not null default '',
  detail text not null default '',
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_app_settings (
  key text primary key,
  value text not null,
  updated_by text not null default '',
  updated_at_ms bigint not null default 0
);

create table if not exists public.dsaku_student_notes (
  id text primary key,
  owner_user_id text not null,
  student_id text not null,
  classroom_id text not null,
  date_iso text not null,
  category_code text not null default 'AKADEMIK',
  title text not null,
  content text not null default '',
  follow_up text not null default '',
  created_at_ms bigint not null default 0
);

create table if not exists public.dsaku_calendar_events (
  id text primary key,
  owner_user_id text not null,
  date_iso text not null,
  end_date_iso text not null default '',
  title text not null,
  category_code text not null default 'LIBUR_NASIONAL',
  is_holiday boolean not null default true,
  notes text not null default '',
  created_at_ms bigint not null default 0
);

create index if not exists idx_dsaku_student_notes_owner on public.dsaku_student_notes (owner_user_id, student_id);
create index if not exists idx_dsaku_calendar_events_owner on public.dsaku_calendar_events (owner_user_id, date_iso);

grant usage on schema public to anon, authenticated;
do $$
declare
  t text;
  tables text[] := array[
    'perangkat_ajar',
    'dsaku_users',
    'dsaku_classrooms',
    'dsaku_students',
    'dsaku_schedules',
    'dsaku_attendance',
    'dsaku_journals',
    'dsaku_formative_assessments',
    'dsaku_formative_entries',
    'dsaku_summative_assessments',
    'dsaku_summative_entries',
    'dsaku_announcements',
    'dsaku_activity_logs',
    'dsaku_app_settings',
    'dsaku_student_notes',
    'dsaku_calendar_events'
  ];
begin
  foreach t in array tables loop
    execute format('grant select, insert, update, delete on table public.%I to anon, authenticated', t);
    execute format('alter table public.%I enable row level security', t);
    execute format('drop policy if exists "Allow anon all %s" on public.%I', t, t);
    execute format('create policy "Allow anon all %s" on public.%I for all to anon, authenticated using (true) with check (true)', t, t);
  end loop;
end $$;`;

/* ==========================================================================
   ANDROID APK UPDATE LINK (GOOGLE DRIVE) — SYNCED VIA dsaku_app_settings
   ========================================================================== */
export const ANDROID_UPDATE_SETTINGS_KEY = "android_apk_update_config";
export const DEFAULT_ANDROID_DRIVE_FILE_ID = "1hkDcjOREuT0JoandIRH10N27Xhupeb16";
export const DEFAULT_ANDROID_VERSION_LABEL = "v1.0.74";
const ANDROID_UPDATE_CACHE_KEY = "dsaku_android_apk_update_cache_v1";

const PURE_DRIVE_ID_RE = /^[A-Za-z0-9_-]{15,80}$/;
const DRIVE_PATH_ID_RE = /\/file\/d\/([A-Za-z0-9_-]{15,80})/;
const DRIVE_QUERY_ID_RE = /[?&]id=([A-Za-z0-9_-]{15,80})/;

export function extractGoogleDriveFileId(rawInput) {
  const cleaned = String(rawInput || "").trim();
  if (!cleaned) return null;
  if (PURE_DRIVE_ID_RE.test(cleaned)) return cleaned;
  const pathMatch = cleaned.match(DRIVE_PATH_ID_RE);
  if (pathMatch?.[1]) return pathMatch[1];
  const queryMatch = cleaned.match(DRIVE_QUERY_ID_RE);
  if (queryMatch?.[1]) return queryMatch[1];
  return null;
}

export function buildDriveApkDownloadUrl(fileId) {
  const safeId = extractGoogleDriveFileId(fileId) || DEFAULT_ANDROID_DRIVE_FILE_ID;
  return `https://drive.usercontent.google.com/download?id=${safeId}&export=download&confirm=t`;
}

export function buildDriveApkFileName(versionLabel) {
  const clean = String(versionLabel || "").trim().replace(/[^A-Za-z0-9._-]/g, "");
  return `DSakuGuru-${clean || DEFAULT_ANDROID_VERSION_LABEL}.apk`;
}

export function readCachedAndroidApkConfig() {
  try {
    const raw = localStorage.getItem(ANDROID_UPDATE_CACHE_KEY);
    if (!raw) return null;
    const obj = JSON.parse(raw);
    const id = extractGoogleDriveFileId(obj?.driveFileId);
    if (!id) return null;
    return {
      driveFileId: id,
      versionLabel: String(obj.versionLabel || DEFAULT_ANDROID_VERSION_LABEL).trim() || DEFAULT_ANDROID_VERSION_LABEL,
      releaseNotes: String(obj.releaseNotes || "").trim(),
      updatedBy: String(obj.updatedBy || "").trim(),
      updatedAtMs: Number(obj.updatedAtMs || 0)
    };
  } catch {
    return null;
  }
}

export function saveCachedAndroidApkConfig(cfg) {
  try {
    if (!cfg?.driveFileId) return;
    localStorage.setItem(ANDROID_UPDATE_CACHE_KEY, JSON.stringify({
      driveFileId: cfg.driveFileId,
      versionLabel: cfg.versionLabel || DEFAULT_ANDROID_VERSION_LABEL,
      releaseNotes: cfg.releaseNotes || "",
      updatedBy: cfg.updatedBy || "",
      updatedAtMs: Number(cfg.updatedAtMs || Date.now())
    }));
  } catch {
    // ignore storage quota errors
  }
}

export function resolveAndroidApkConfig(appSettings = []) {
  const row = Array.isArray(appSettings)
    ? appSettings.find((s) => s.key === ANDROID_UPDATE_SETTINGS_KEY)
    : null;
  let parsed = null;
  if (row?.value) {
    try {
      const obj = JSON.parse(row.value);
      const id = extractGoogleDriveFileId(obj?.driveFileId);
      if (id) {
        parsed = {
          driveFileId: id,
          versionLabel: String(obj.versionLabel || DEFAULT_ANDROID_VERSION_LABEL).trim() || DEFAULT_ANDROID_VERSION_LABEL,
          releaseNotes: String(obj.releaseNotes || "").trim(),
          updatedBy: String(obj.updatedBy || row.updated_by || "").trim(),
          updatedAtMs: Number(obj.updatedAtMs || row.updated_at_ms || 0)
        };
      }
    } catch {
      parsed = null;
    }
  }
  const effective = parsed || readCachedAndroidApkConfig() || {
    driveFileId: DEFAULT_ANDROID_DRIVE_FILE_ID,
    versionLabel: DEFAULT_ANDROID_VERSION_LABEL,
    releaseNotes: "",
    updatedBy: "",
    updatedAtMs: 0
  };
  return {
    ...effective,
    downloadUrl: buildDriveApkDownloadUrl(effective.driveFileId),
    fileName: buildDriveApkFileName(effective.versionLabel)
  };
}

