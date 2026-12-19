/**
 * Safe HTML escaping, CSV/Word export, WhatsApp Web helpers,
 * and automatic Kurikulum Merdeka Rapor narrative generator.
 */

export function esc(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function todayIso() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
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

export const DAYS_MAP = {
  1: "Senin",
  2: "Selasa",
  3: "Rabu",
  4: "Kamis",
  5: "Jumat",
  6: "Sabtu"
};

export function showToast(message, type = "info") {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const el = document.createElement("div");
  el.className = `toast ${type}`;
  el.textContent = message;
  root.appendChild(el);
  setTimeout(() => {
    el.remove();
  }, 3400);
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

export function downloadWordDoc(filename, title, bodyText) {
  const html = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
    body { font-family: "Times New Roman", serif; font-size: 12pt; line-height: 1.5; margin: 2cm; }
    h1 { font-size: 14pt; text-align: center; margin-bottom: 16pt; }
    pre { font-family: inherit; white-space: pre-wrap; margin: 0; }
  </style></head><body><h1>${esc(title)}</h1><pre>${esc(bodyText)}</pre></body></html>`;
  const blob = new Blob(["\uFEFF" + html], { type: "application/msword;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename.replace(/[^\w\-]+/g, "_") + ".doc";
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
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
