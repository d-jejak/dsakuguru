import { generateUuid } from "./crypto.js";
import { esc, formatShortDate, showToast } from "./helpers.js";
import { sb } from "./supabase.js";

export const ADMIN_FEEDBACK_PREFIX = "ADMIN_FEEDBACK:";

export const FEEDBACK_CATEGORIES = [
  { code: "SARAN_FITUR", label: "Saran Fitur Baru" },
  { code: "BUG_PERBAIKAN", label: "Laporan Bug / Kendala" },
  { code: "TAMPILAN_UI", label: "Masukan Tampilan & UX" },
  { code: "KONTEN_AI", label: "Pengembangan Asisten AI" },
  { code: "MASUKAN_LAIN", label: "Masukan Lainnya" }
];

const FEEDBACK_LABEL_MAP = Object.fromEntries(
  FEEDBACK_CATEGORIES.map((c) => [c.code, c.label])
);

const ROLE_LABELS = {
  GURU: "Guru",
  GURU_BK: "Guru BK",
  KEPALA_SEKOLAH: "Kepala Sekolah",
  ADMIN: "Admin"
};

export function isFeedbackToAdmin(item) {
  return String(item?.school_name || "").trim().startsWith(ADMIN_FEEDBACK_PREFIX);
}

export function encodeFeedbackMeta(roleCode, schoolName) {
  const safeRole = String(ROLE_LABELS[roleCode] || roleCode || "Pengguna").replace(/\|/g, " ").trim().slice(0, 40);
  const safeSchool = String(schoolName || "-").replace(/\|/g, " ").trim().slice(0, 80);
  return `${ADMIN_FEEDBACK_PREFIX}${safeRole}|${safeSchool}`;
}

export function getFeedbackCategoryLabel(code) {
  return FEEDBACK_LABEL_MAP[code] || code || "Saran & Masukan";
}

export function parseFeedbackMeta(schoolName) {
  const raw = String(schoolName || "").trim();
  if (!raw.startsWith(ADMIN_FEEDBACK_PREFIX)) return "Pengguna";
  const parts = raw.slice(ADMIN_FEEDBACK_PREFIX.length).split("|").map((p) => p.trim()).filter(Boolean);
  return parts.length ? parts.join(" • ") : "Pengguna";
}

export function renderUserFeedbackView(state) {
  const user = state.user || {};
  const roleLabel = ROLE_LABELS[user.role_code] || user.role_code || "Pengguna";
  const mySentFeedback = (state.announcements || [])
    .filter((a) => isFeedbackToAdmin(a) && a.author_user_id === user.id)
    .sort((a, b) => (b.created_at_ms || 0) - (a.created_at_ms || 0));

  const adminReplies = (state.announcements || [])
    .filter((a) => {
      const target = String(a.school_name || "").trim();
      if (!target.startsWith("USER:")) return false;
      const recipientUid = target.slice(5).split("|")[0].trim();
      return recipientUid === user.id;
    })
    .sort((a, b) => (b.created_at_ms || 0) - (a.created_at_ms || 0));

  return `
    <div class="stack">
      <div class="card" style="background:linear-gradient(135deg,#8b5cf6,#6d28d9);color:#fff;border:none;">
        <div class="row-between" style="flex-wrap:wrap;gap:12px;">
          <div style="display:flex;align-items:center;gap:14px;">
            <div style="width:48px;height:48px;border-radius:16px;background:linear-gradient(135deg,#fbbf24,#d97706);display:flex;align-items:center;justify-content:center;font-size:22px;box-shadow:0 6px 14px rgba(0,0,0,0.2);">
              💬
            </div>
            <div>
              <h3 style="margin:0;font-weight:900;font-size:20px;">Pesan ke Admin</h3>
              <div style="font-size:13px;opacity:0.92;margin-top:2px;">
                Saran, masukan &amp; laporan kendala untuk perbaikan dan pengembangan aplikasi
              </div>
            </div>
          </div>
          <span class="pill" style="background:rgba(255,255,255,0.2);color:#fff;border:1px solid rgba(255,255,255,0.3);">
            ${mySentFeedback.length} Terkirim • ${adminReplies.length} Balasan
          </span>
        </div>
      </div>

      <div class="card">
        <h3 style="margin:0 0 6px;font-weight:900;">Kirim Saran &amp; Masukan</h3>
        <div class="muted" style="font-size:13px;margin-bottom:12px;">
          Pesan bersifat privat dan dikirim langsung hanya kepada Admin pengembang aplikasi.
        </div>

        <div class="card-soft" style="margin-bottom:12px;font-size:12.5px;font-weight:700;color:var(--primary);">
          🛡 Tujuan: Admin Aplikasi &nbsp;•&nbsp; Pengirim: ${esc(user.full_name || "-")} (${esc(roleLabel)})
        </div>

        <form id="user-feedback-form" class="stack" style="gap:10px;">
          <div class="grid-2">
            <div class="field" style="margin:0;">
              <label>Kategori Masukan</label>
              <select class="select" name="category_code" required>
                ${FEEDBACK_CATEGORIES.map((c) => `<option value="${esc(c.code)}">${esc(c.label)}</option>`).join("")}
              </select>
            </div>
            <div class="field" style="margin:0;">
              <label>Subjek / Judul Masukan *</label>
              <input class="input" name="title" required minlength="3" maxlength="120" placeholder="cth: Usulan fitur ekspor jadwal / kendala login" />
            </div>
          </div>

          <div class="field" style="margin:0;">
            <label>Detail Saran / Masukan *</label>
            <textarea class="textarea" name="message" required minlength="5" maxlength="1500" rows="4" placeholder="Tuliskan saran fitur baru, masukan tampilan, atau kendala yang Anda temui..."></textarea>
          </div>

          <div class="row-between" style="justify-content:flex-end;">
            <button type="submit" class="btn btn-primary" ${!state.online ? "disabled" : ""}>
              📨 ${state.online ? "Kirim ke Admin" : "Butuh Koneksi Internet"}
            </button>
          </div>
        </form>
      </div>

      ${adminReplies.length > 0 ? `
        <div class="card">
          <div class="row-between" style="margin-bottom:12px;">
            <h3 style="margin:0;font-weight:900;">📬 Balasan &amp; Pesan dari Admin</h3>
            <span class="pill pill-emerald">${adminReplies.length} Balasan</span>
          </div>
          <div class="stack" style="gap:10px;">
            ${adminReplies.map((r) => `
              <div class="card-soft">
                <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin-bottom:4px;">
                  <strong>${esc(r.title)}</strong>
                  <span class="pill pill-gold">Balasan Admin</span>
                </div>
                <div class="muted" style="white-space:pre-line;">${esc(r.message)}</div>
                <div class="muted" style="font-size:11.5px;margin-top:5px;">Dari ${esc(r.author_name)} • ${esc(formatShortDate(r.created_at_ms))}</div>
              </div>
            `).join("")}
          </div>
        </div>
      ` : ""}

      <div class="card">
        <div class="row-between" style="margin-bottom:12px;">
          <h3 style="margin:0;font-weight:900;">Riwayat Masukan Terkirim</h3>
          <span class="pill pill-primary">${mySentFeedback.length} Pesan</span>
        </div>
        ${mySentFeedback.length === 0
          ? `<div class="muted">Belum ada saran atau masukan yang dikirim. Tulis masukan Anda di atas untuk membantu pengembangan aplikasi.</div>`
          : `<div class="stack" style="gap:10px;">
              ${mySentFeedback.map((fb) => `
                <div class="card-soft">
                  <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;justify-content:space-between;margin-bottom:4px;">
                    <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;">
                      <strong>${esc(fb.title)}</strong>
                      <span class="pill pill-primary">${esc(getFeedbackCategoryLabel(fb.category_code))}</span>
                    </div>
                    <span class="pill pill-blue">Terkirim ke Admin</span>
                  </div>
                  <div class="muted" style="white-space:pre-line;">${esc(fb.message)}</div>
                  <div class="muted" style="font-size:11.5px;margin-top:5px;">Dikirim pada ${esc(formatShortDate(fb.created_at_ms))}</div>
                </div>
              `).join("")}
            </div>`
        }
      </div>
    </div>
  `;
}

export function bindUserFeedbackEvents(state, actions) {
  document.getElementById("user-feedback-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.online) {
      showToast("Kirim pesan ke Admin memerlukan koneksi internet.", "error");
      return;
    }
    const fd = new FormData(e.target);
    const title = String(fd.get("title") || "").trim();
    const message = String(fd.get("message") || "").trim();
    const categoryCode = String(fd.get("category_code") || "SARAN_FITUR");
    if (title.length < 3 || message.length < 5) {
      showToast("Judul dan isi saran/masukan wajib diisi.", "error");
      return;
    }
    const payload = {
      id: generateUuid(),
      school_name: encodeFeedbackMeta(state.user.role_code, state.user.school_name),
      author_user_id: state.user.id,
      author_name: state.user.full_name,
      title: title.slice(0, 120),
      message: message.slice(0, 1500),
      category_code: categoryCode,
      pinned: false,
      created_at_ms: Date.now()
    };
    try {
      await sb.upsert("dsaku_announcements", payload);
      showToast("Terima kasih! Saran dan masukan Anda telah dikirim ke Admin.", "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message || "Gagal mengirim masukan ke Admin.", "error");
    }
  });
}
