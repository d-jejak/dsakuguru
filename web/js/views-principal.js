import { esc, formatShortDate, getLocalProfileExtras, openModal, showToast } from "./helpers.js";
import { sb } from "./supabase.js";

const SUPERVISION_META = {
  MENUNGGU: { label: "Menunggu Supervisi", pill: "pill-amber" },
  DISETUJUI: { label: "Disetujui", pill: "pill-green" },
  PERLU_REVISI: { label: "Perlu Revisi", pill: "pill-rose" }
};

const principalState = {
  npsn: "",
  teachers: [],
  loading: false,
  error: "",
  search: "",
  loadedForNpsn: ""
};

function normalizeNpsn(raw) {
  return String(raw || "").replace(/\D/g, "").slice(0, 8);
}

function isSafeHttpUrl(url) {
  return /^https?:\/\//i.test(String(url || "").trim());
}

function resolvePortfolioUrl(pf, webBaseUrl) {
  if (!pf || !pf.isPublished) return "";
  const shortClean = String(pf.customShortUrl || "").trim();
  if (isSafeHttpUrl(shortClean)) return shortClean;
  const base = String(pf.webBaseUrlOverride || webBaseUrl || "").trim().replace(/\/+$/, "");
  const slug = String(pf.slug || "").trim().toLowerCase().replace(/[^a-z0-9-]/g, "");
  if (!base || !slug || !isSafeHttpUrl(base)) return "";
  return `${base}/#p/${slug}`;
}

async function fetchSchoolTeachers(npsn) {
  const cleanNpsn = normalizeNpsn(npsn);
  if (cleanNpsn.length !== 8) {
    principalState.teachers = [];
    principalState.error = "";
    principalState.loadedForNpsn = "";
    return;
  }
  principalState.loading = true;
  principalState.error = "";
  try {
    const [npsnRows, supRows, pfRows, baseRows] = await Promise.all([
      sb.select("dsaku_app_settings", { key: "like.school_npsn_user_*", limit: 500 }),
      sb.select("dsaku_app_settings", { key: `like.school_supervision_${cleanNpsn}_*`, limit: 500 }),
      sb.select("dsaku_app_settings", { key: "like.portfolio_user_*", limit: 500 }),
      sb.select("dsaku_app_settings", { key: "eq.portfolio_web_base_url", limit: 1 })
    ]);

    const webBaseUrl = Array.isArray(baseRows) && baseRows[0]?.value
      ? String(baseRows[0].value).trim()
      : `${window.location.origin}${window.location.pathname.replace(/\/[^/]*$/, "")}`;

    const matched = [];
    for (const row of Array.isArray(npsnRows) ? npsnRows : []) {
      try {
        const obj = JSON.parse(row.value || "{}");
        if (normalizeNpsn(obj.npsn) === cleanNpsn && obj.userId) {
          matched.push(obj);
        }
      } catch {
        // skip malformed entry
      }
    }

    const supMap = new Map();
    for (const row of Array.isArray(supRows) ? supRows : []) {
      try {
        const obj = JSON.parse(row.value || "{}");
        if (normalizeNpsn(obj.npsn) === cleanNpsn && obj.teacherUserId) {
          supMap.set(obj.teacherUserId, {
            npsn: cleanNpsn,
            teacherUserId: obj.teacherUserId,
            status: SUPERVISION_META[obj.status] ? obj.status : "MENUNGGU",
            note: String(obj.note || ""),
            principalName: String(obj.principalName || ""),
            updatedAtMs: Number(obj.updatedAtMs || 0)
          });
        }
      } catch {
        // skip
      }
    }

    const pfMap = new Map();
    for (const row of Array.isArray(pfRows) ? pfRows : []) {
      try {
        const obj = JSON.parse(row.value || "{}");
        if (obj.userId) pfMap.set(obj.userId, obj);
      } catch {
        // skip
      }
    }

    principalState.teachers = matched
      .map((obj) => {
        const pf = pfMap.get(obj.userId);
        return {
          userId: String(obj.userId),
          fullName: String(obj.fullName || "Guru"),
          nip: String(obj.nip || "-"),
          schoolName: String(obj.schoolName || ""),
          jenjangCode: String(obj.jenjangCode || "SD"),
          subjectsSummary: String(obj.subjectsSummary || ""),
          portfolioPublished: Boolean(pf?.isPublished),
          portfolioUrl: resolvePortfolioUrl(pf, webBaseUrl),
          documentsCount: Number(pf?.documentsCount || 0),
          classroomsCount: Number(pf?.classroomsCount || 0),
          journalsCount: Number(pf?.journalsCount || 0),
          supervision: supMap.get(obj.userId) || null
        };
      })
      .sort((a, b) => a.fullName.toLowerCase().localeCompare(b.fullName.toLowerCase()));

    principalState.loadedForNpsn = cleanNpsn;
  } catch (err) {
    principalState.error = err?.message || "Gagal memuat data guru sekolah.";
  } finally {
    principalState.loading = false;
  }
}

export function getPrincipalOverviewSnapshot(npsn) {
  const cleanNpsn = normalizeNpsn(npsn);
  const hasValidNpsn = cleanNpsn.length === 8;
  const teachers = hasValidNpsn && principalState.loadedForNpsn === cleanNpsn ? principalState.teachers : [];
  return {
    npsn: cleanNpsn,
    hasValidNpsn,
    loading: principalState.loading,
    error: principalState.error,
    totalTeachers: teachers.length,
    publishedPortfolios: teachers.filter((t) => t.portfolioPublished).length,
    totalDocs: teachers.reduce((sum, t) => sum + t.documentsCount, 0),
    approvedCount: teachers.filter((t) => t.supervision?.status === "DISETUJUI").length
  };
}

export function ensurePrincipalStatsLoaded(npsn, onDone) {
  const cleanNpsn = normalizeNpsn(npsn);
  if (cleanNpsn.length !== 8) return;
  if (principalState.loadedForNpsn === cleanNpsn || principalState.loading) return;
  fetchSchoolTeachers(cleanNpsn).then(() => {
    if (typeof onDone === "function") onDone();
  });
}

export function renderPrincipalDashboardView(state) {
  const extras = getLocalProfileExtras(state.user.id);
  const cleanNpsn = normalizeNpsn(extras.npsn);
  principalState.npsn = cleanNpsn;
  const hasValidNpsn = cleanNpsn.length === 8;

  const q = (principalState.search || "").trim().toLowerCase();
  const filtered = principalState.teachers.filter((t) => {
    if (!q) return true;
    return `${t.fullName} ${t.nip} ${t.subjectsSummary}`.toLowerCase().includes(q);
  });

  const publishedCount = principalState.teachers.filter((t) => t.portfolioPublished).length;
  const totalDocs = principalState.teachers.reduce((sum, t) => sum + t.documentsCount, 0);
  const approvedCount = principalState.teachers.filter((t) => t.supervision?.status === "DISETUJUI").length;

  return `
    <div class="stack">
      <div class="hero-card pf-hero-animated">
        <div class="row-between" style="position:relative;z-index:1;gap:14px;flex-wrap:wrap;">
          <div style="min-width:0;flex:1;">
            <span class="pill" style="background:rgba(255,255,255,0.22);color:#fff;">
              ${hasValidNpsn ? `🏫 NPSN: ${esc(cleanNpsn)} • Ruang Sekolah Terisolasi` : "⚠ NPSN Belum Diisi"}
            </span>
            <h2 style="margin:8px 0 4px;font-size:21px;font-weight:900;">${esc(state.user.school_name || "Dashboard Kepala Sekolah")}</h2>
            <p style="margin:0;">Hanya menampilkan guru dengan NPSN yang sama. Data pribadi siswa &amp; nilai individu tidak ditampilkan.</p>
          </div>
          ${hasValidNpsn ? `<button type="button" class="btn" style="background:rgba(255,255,255,0.2);color:#fff;font-weight:800;" id="kepsek-refresh-btn">↻ Muat Ulang</button>` : ""}
        </div>
      </div>

      ${!hasValidNpsn ? `
        <div class="card" style="text-align:center;padding:28px 18px;">
          <div style="font-size:38px;margin-bottom:8px;">🏫</div>
          <h3 style="margin:0 0 6px;font-size:18px;font-weight:900;">Lengkapi NPSN Sekolah (8 Digit)</h3>
          <p class="muted" style="max-width:480px;margin:0 auto 16px;">
            Masukkan 8 digit angka NPSN resmi sekolah Anda di menu <strong>Profil &amp; Pengaturan → Identitas Guru &amp; Sekolah</strong> agar daftar guru di sekolah yang Anda pimpin tampil otomatis.
          </p>
          <button type="button" class="btn btn-primary" id="kepsek-go-profile-btn">Isi NPSN di Profil</button>
        </div>
      ` : `
        <div class="grid-4">
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Total Guru</div>
            <div style="font-size:24px;font-weight:900;margin-top:4px;">${principalState.teachers.length}</div>
          </div>
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Portofolio Publik</div>
            <div style="font-size:24px;font-weight:900;margin-top:4px;">${publishedCount}</div>
          </div>
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Total Perangkat</div>
            <div style="font-size:24px;font-weight:900;margin-top:4px;">${totalDocs}</div>
          </div>
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Disetujui</div>
            <div style="font-size:24px;font-weight:900;margin-top:4px;color:var(--green,#15803d);">${approvedCount}</div>
          </div>
        </div>

        <div class="toolbar">
          <div>
            <h3 style="margin:0;">Daftar Guru Sekolah (${filtered.length})</h3>
            <div class="muted">Pantau portofolio &amp; beri catatan supervisi langsung tersinkron ke cloud.</div>
          </div>
          <input class="input search-input" id="kepsek-search-input" placeholder="Cari nama guru, NIP, atau mapel..." value="${esc(principalState.search)}" />
        </div>

        ${principalState.loading ? `
          <div class="card" style="text-align:center;padding:30px;">⏳ Memuat daftar guru NPSN ${esc(cleanNpsn)}...</div>
        ` : principalState.error ? `
          <div class="card stack" style="gap:8px;">
            <div style="color:var(--rose);font-weight:700;">${esc(principalState.error)}</div>
            <div><button type="button" class="btn btn-outline" id="kepsek-retry-btn">Coba Lagi</button></div>
          </div>
        ` : filtered.length === 0 ? `
          <div class="card">
            <strong>${principalState.teachers.length === 0 ? `Belum ada guru terdaftar di NPSN ${esc(cleanNpsn)}` : `Tidak ada guru yang cocok dengan "${esc(principalState.search)}"`}</strong>
            ${principalState.teachers.length === 0 ? `<div class="muted" style="margin-top:4px;">Minta Bapak/Ibu Guru di sekolah Anda mengisi NPSN <strong>${esc(cleanNpsn)}</strong> di menu Profil → Identitas lalu klik Simpan.</div>` : ""}
          </div>
        ` : `
          <div class="grid-2">
            ${filtered.map((t) => {
              const sup = t.supervision;
              const meta = SUPERVISION_META[sup?.status || "MENUNGGU"] || SUPERVISION_META.MENUNGGU;
              return `
                <div class="card stack" style="gap:10px;">
                  <div class="row-between" style="align-items:flex-start;gap:8px;">
                    <div style="min-width:0;flex:1;">
                      <div style="font-weight:900;font-size:15px;">${esc(t.fullName)}</div>
                      <div class="muted" style="font-size:12px;">
                        ${esc(t.jenjangCode)}${t.nip && t.nip !== "-" ? ` • NIP. ${esc(t.nip)}` : ""}${t.subjectsSummary ? ` • ${esc(t.subjectsSummary)}` : ""}
                      </div>
                    </div>
                    <span class="pill ${meta.pill}">${esc(meta.label)}</span>
                  </div>
                  <div class="toolbar-group" style="gap:6px;">
                    <span class="pill">📁 ${t.documentsCount} Arsip</span>
                    <span class="pill">🏫 ${t.classroomsCount} Kelas</span>
                    <span class="pill">📓 ${t.journalsCount} Jurnal</span>
                    <span class="pill ${t.portfolioPublished ? "pill-teal" : ""}">${t.portfolioPublished ? "🌐 Portofolio Aktif" : "🔒 Privat"}</span>
                  </div>
                  ${sup?.note ? `
                    <div class="card-soft" style="font-size:12.5px;">
                      <strong style="color:var(--primary);font-size:11px;">Catatan Supervisi${sup.updatedAtMs ? ` • ${esc(formatShortDate(sup.updatedAtMs))}` : ""}</strong>
                      <div style="margin-top:3px;">${esc(sup.note)}</div>
                    </div>
                  ` : ""}
                  <div class="toolbar-group">
                    ${t.portfolioUrl && isSafeHttpUrl(t.portfolioUrl) ? `<a class="btn btn-outline btn-sm" href="${esc(t.portfolioUrl)}" target="_blank" rel="noopener">↗ Buka Portofolio</a>` : ""}
                    <button type="button" class="btn btn-primary btn-sm" data-kepsek-review="${esc(t.userId)}">📝 Supervisi</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
      `}
    </div>
  `;
}

export function bindPrincipalDashboardEvents(state, actions) {
  const extras = getLocalProfileExtras(state.user.id);
  const cleanNpsn = normalizeNpsn(extras.npsn);

  if (cleanNpsn.length === 8 && principalState.loadedForNpsn !== cleanNpsn && !principalState.loading) {
    fetchSchoolTeachers(cleanNpsn).then(() => actions.render());
  }

  document.getElementById("kepsek-go-profile-btn")?.addEventListener("click", () => {
    actions.navigate("profil");
  });

  const doRefresh = async () => {
    await fetchSchoolTeachers(cleanNpsn);
    actions.render();
  };
  document.getElementById("kepsek-refresh-btn")?.addEventListener("click", doRefresh);
  document.getElementById("kepsek-retry-btn")?.addEventListener("click", doRefresh);

  document.getElementById("kepsek-search-input")?.addEventListener("input", (e) => {
    principalState.search = e.target.value;
    actions.render();
  });

  document.querySelectorAll("[data-kepsek-review]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = principalState.teachers.find((t) => t.userId === btn.dataset.kepsekReview);
      if (!target) return;
      const currentStatus = target.supervision?.status || "DISETUJUI";
      const currentNote = target.supervision?.note || "";
      openModal({
        title: `Supervisi: ${target.fullName}`,
        bodyHtml: `
          <form id="kepsek-review-form" class="stack" style="gap:10px;">
            <div class="field" style="margin:0;">
              <label>Status Validasi Administrasi</label>
              <select class="select" name="status">
                <option value="DISETUJUI" ${currentStatus === "DISETUJUI" ? "selected" : ""}>Disetujui</option>
                <option value="MENUNGGU" ${currentStatus === "MENUNGGU" ? "selected" : ""}>Menunggu Supervisi</option>
                <option value="PERLU_REVISI" ${currentStatus === "PERLU_REVISI" ? "selected" : ""}>Perlu Revisi</option>
              </select>
            </div>
            <div class="field" style="margin:0;">
              <label>Catatan / Umpan Balik Kepala Sekolah</label>
              <textarea class="textarea" name="note" rows="4" maxlength="600" placeholder="cth: Perangkat ajar lengkap dan rapi. Pertahankan.">${esc(currentNote)}</textarea>
            </div>
          </form>
        `,
        footerHtml: `<button type="button" class="btn btn-outline" id="kp-rev-cancel">Batal</button><button type="submit" form="kepsek-review-form" class="btn btn-primary">💾 Simpan Supervisi</button>`,
        onMount: ({ close }) => {
          document.getElementById("kp-rev-cancel")?.addEventListener("click", close);
          document.getElementById("kepsek-review-form")?.addEventListener("submit", async (e) => {
            e.preventDefault();
            const fd = new FormData(e.target);
            const status = String(fd.get("status") || "MENUNGGU");
            const note = String(fd.get("note") || "").trim().slice(0, 600);
            if (!SUPERVISION_META[status]) return;
            const payload = {
              npsn: cleanNpsn,
              teacherUserId: target.userId,
              status,
              note,
              principalId: state.user.id,
              principalName: state.user.full_name,
              updatedAtMs: Date.now()
            };
            try {
              await sb.upsert("dsaku_app_settings", {
                key: `school_supervision_${cleanNpsn}_${target.userId}`,
                value: JSON.stringify(payload),
                updated_by: state.user.full_name,
                updated_at_ms: payload.updatedAtMs
              }, "key");
              target.supervision = payload;
              close();
              showToast(`Status supervisi ${target.fullName} disimpan.`, "success");
              actions.render();
            } catch (err) {
              showToast(err?.message || "Gagal menyimpan supervisi.", "error");
            }
          });
        }
      });
    });
  });
}
