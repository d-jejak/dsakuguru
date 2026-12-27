import {
  esc,
  getGreetingId,
  getInitials,
  getLocalProfileExtras,
  resolveEffectiveJenjangWeb
} from "./helpers.js";

/* ==========================================================================
   BERANDA KEPALA SEKOLAH — ADMINISTRASI INDIVIDU
   Kepala Sekolah kini fokus untuk administrasi individu masing-masing
   (SK, Surat Dinas, dokumen manajerial AI, Kop Sekolah, kalender, arsip &
   portofolio pribadi) tanpa terhubung atau memonitor akun guru lain via NPSN.
   ========================================================================== */

export function getPrincipalOverviewSnapshot(npsn) {
  return {
    npsn: String(npsn || "").replace(/\D/g, "").slice(0, 8),
    hasValidNpsn: false,
    loading: false,
    error: "",
    loaded: true,
    totalTeachers: 0,
    totalStudents: 0,
    todayJournals: 0,
    schedulesToday: 0,
    emptyClassroomsToday: 0,
    leavesToday: 0
  };
}

export function ensurePrincipalStatsLoaded(_npsn, _onDone) {
  // Cross-teacher NPSN monitoring is disabled; Kepala Sekolah manages individual data only.
}

export function renderPrincipalDashboardView(state) {
  const u = state.user || {};
  const extras = getLocalProfileExtras(u.id);
  const jenjang = resolveEffectiveJenjangWeb(u);
  const cleanNpsn = String(extras.npsn || "").replace(/\D/g, "").slice(0, 8);
  const docsCount = Array.isArray(state.documents) ? state.documents.length : 0;
  const calCount = Array.isArray(state.calendarEvents) ? state.calendarEvents.length : 0;
  const hasCustomKop = Boolean(
    extras.kopBaris1 ||
    extras.kopBaris2 ||
    extras.kopNamaSekolah ||
    extras.kopAlamat ||
    extras.kopKontak ||
    extras.kopLogoDataUrl ||
    extras.kopLogoKananDataUrl
  );
  const needsConfirm = u.role_code !== "ADMIN" && !extras.roleConfirmedLocked;

  return `
    <div class="stack">
      ${needsConfirm ? `
        <div class="card-soft" style="border:1.5px solid rgba(217,119,6,0.45);background:rgba(245,158,11,0.1);display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;">
          <div>
            <strong style="color:#b45309;font-size:14px;">⚠ Konfirmasi Peran &amp; Mata Pelajaran (1x Kesempatan)</strong>
            <div class="muted" style="font-size:12.5px;margin-top:2px;">Setelah dikonfirmasi, peran terkunci otomatis oleh sistem dan hanya Admin yang dapat mengubahnya.</div>
          </div>
          <button type="button" class="btn btn-primary btn-sm" data-open-role-confirm="1">Konfirmasi &amp; Kunci</button>
        </div>
      ` : ""}

      <div class="hero-card">
        <div class="row-between" style="position:relative;z-index:1;gap:12px;flex-wrap:wrap;">
          <div style="display:flex;align-items:center;gap:16px;min-width:0;">
            <div class="hero-avatar-box">${esc(getInitials(u.full_name || "KS"))}</div>
            <div>
              <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;">
                <span class="pill" style="background:rgba(255,255,255,0.22);color:#fff;">
                  🏫 Kepala Sekolah • ${esc(jenjang)}
                </span>
                ${extras.roleConfirmedLocked ? `
                  <span class="pill" style="background:rgba(245,183,39,0.3);color:#FFF5CC;">
                    🔒 Peran Terkunci
                  </span>
                ` : ""}
                <span class="pill" style="background:rgba(255,255,255,0.16);color:#fff;">
                  TA ${esc(extras.academicYear)} • ${esc(extras.semester)}
                </span>
              </div>
              <h2 style="margin:8px 0 2px;font-size:22px;font-weight:900;">${esc(getGreetingId())}, ${esc(u.full_name || "Kepala Sekolah")}</h2>
              <p>${esc(u.school_name || "Sekolah Anda")}${cleanNpsn.length === 8 ? ` • NPSN ${esc(cleanNpsn)}` : ""}${u.nip && u.nip !== "-" ? ` • NIP ${esc(u.nip)}` : ""}</p>
            </div>
          </div>
          <div class="toolbar-group no-print">
            <button type="button" class="btn" style="background:rgba(255,255,255,0.2);color:#fff;" data-nav="profil">⚙ Profil &amp; Kop</button>
            <button type="button" class="btn btn-gold" data-nav="asisten_ai">✨ Asisten AI KS</button>
          </div>
        </div>
      </div>

      <div class="grid-2">
        <div class="card" style="cursor:pointer;" data-nav="arsip">
          <div class="muted" style="font-size:12px;font-weight:700;">Dokumen Pribadi Tersimpan</div>
          <div style="font-size:28px;font-weight:900;color:var(--primary);margin-top:4px;">${docsCount}</div>
          <div class="muted" style="font-size:12px;margin-top:2px;">Klik untuk membuka arsip, cetak PDF/A4 &amp; unduh Word</div>
        </div>
        <div class="card" style="cursor:pointer;" data-nav="jadwal">
          <div class="muted" style="font-size:12px;font-weight:700;">Kalender &amp; Agenda Pribadi</div>
          <div style="font-size:28px;font-weight:900;color:#059669;margin-top:4px;">${calCount}</div>
          <div class="muted" style="font-size:12px;margin-top:2px;">Agenda rapat, supervisi &amp; kegiatan sekolah Anda</div>
        </div>
      </div>

      <div>
        <h3 style="margin:0 0 10px;font-size:16.5px;font-weight:900;">Administrasi Individu Kepala Sekolah</h3>
        <div class="menu-bento-grid">
          <button type="button" class="menu-bento-card tile-kelas" data-nav="asisten_ai">
            <div class="menu-bento-icon">✨</div>
            <div class="menu-bento-title">Asisten AI Kepsek</div>
            <span class="menu-bento-badge">18 Dokumen</span>
          </button>

          <button type="button" class="menu-bento-card tile-jurnal" data-nav="asisten_ai">
            <div class="menu-bento-icon">📜</div>
            <div class="menu-bento-title">SK &amp; Surat Dinas</div>
            <span class="menu-bento-badge">Tata Naskah</span>
          </button>

          <button type="button" class="menu-bento-card tile-nilai" data-nav="arsip">
            <div class="menu-bento-icon">📁</div>
            <div class="menu-bento-title">Arsip Dokumen KS</div>
            <span class="menu-bento-badge">${docsCount} File</span>
          </button>

          <button type="button" class="menu-bento-card tile-jadwal" data-nav="jadwal">
            <div class="menu-bento-icon">📅</div>
            <div class="menu-bento-title">Kalender &amp; Agenda</div>
            <span class="menu-bento-badge">${calCount} Agenda</span>
          </button>

          <button type="button" class="menu-bento-card tile-presensi" data-nav="profil">
            <div class="menu-bento-icon">🏛</div>
            <div class="menu-bento-title">Kop Sekolah</div>
            <span class="menu-bento-badge">${hasCustomKop ? "Aktif" : "Atur Logo"}</span>
          </button>

          <button type="button" class="menu-bento-card tile-siswa" data-nav="portofolio">
            <div class="menu-bento-icon">🌐</div>
            <div class="menu-bento-title">Portofolio Pimpinan</div>
            <span class="menu-bento-badge">CV &amp; QR</span>
          </button>
        </div>
      </div>

      <div class="card-soft" style="border:1px solid rgba(16,185,129,0.28);background:rgba(16,185,129,0.06);font-size:12.5px;line-height:1.55;">
        ✅ <strong>Mode Administrasi Individu:</strong> Akun Kepala Sekolah kini berdiri sendiri dan tidak lagi terhubung ke akun guru lain melalui NPSN. Seluruh dokumen, SK, Surat Dinas, agenda, dan arsip berfokus penuh untuk kebutuhan administrasi pribadi Kepala Sekolah.
      </div>
    </div>
  `;
}

export function bindPrincipalDashboardEvents(_state, _actions) {
  // Navigation buttons use standard [data-nav] delegation and [data-open-role-confirm] handled in app.js.
}
