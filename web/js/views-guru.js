import {
  CALENDAR_CATEGORIES,
  DAYS_MAP,
  KKTP_LEVELS,
  buildDailyAttendanceWaText,
  buildRaporNarrative,
  buildRecapAttendanceWaText,
  copyText,
  currentMonthPrefix,
  downloadCsv,
  downloadWordDoc,
  esc,
  formatDateId,
  formatShortDate,
  getGreetingId,
  getIndonesianNationalHolidaysSeed,
  getInitials,
  getLocalProfileExtras,
  getSavedWaGroupLinks,
  normalizePhoneId,
  normalizeWaGroupLink,
  openModal,
  printOfficialDocA4,
  renderPrintSignatureBlock,
  saveWaGroupLink,
  showToast,
  todayIso
} from "./helpers.js";
import { markdownToHtml } from "./ai-service.js";
import { generateUuid } from "./crypto.js";
import { sb } from "./supabase.js";

/* ==========================================================================
   1. BERANDA — Plush Violet Profile Hero + 6 Colorful Menu Kinerja Guru
   ========================================================================== */
export function renderDashboardView(state) {
  const u = state.user;
  const extras = getLocalProfileExtras(u.id);
  const todayDow = new Date().getDay(); // 1..6 (0=Sun)
  const todaySchedules = state.schedules
    .filter((s) => Number(s.day_order) === todayDow)
    .sort((a, b) => String(a.start_time).localeCompare(String(b.start_time)));
  const todayAtt = state.attendance.filter((a) => a.date_iso === state.attendanceDate);
  const hadirToday = todayAtt.filter((a) => a.status_code === "HADIR").length;
  const totalAssessments = state.formativeAssessments.length + state.summativeAssessments.length;

  return `
    <div class="stack">
      <div class="hero-card">
        <div class="row-between" style="position:relative;z-index:1;">
          <div style="display:flex;align-items:center;gap:16px;min-width:0;">
            <div class="hero-avatar-box">${esc(getInitials(u.full_name))}</div>
            <div>
              <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;">
                <span class="pill" style="background:rgba(255,255,255,0.22);color:#fff;">
                  ${esc(u.role_code === "ADMIN" ? "🛡 Admin" : "👩‍🏫 Guru")} • ${esc(u.jenjang_code || "SD")}
                </span>
                <span class="pill" style="background:rgba(245,183,39,0.28);color:#FFF5CC;">
                  TA ${esc(extras.academicYear)} • ${esc(extras.semester)}
                </span>
              </div>
              <h2 style="margin:8px 0 2px;font-size:23px;font-weight:900;">${esc(getGreetingId())}, ${esc(u.full_name)}</h2>
              <p>${esc(u.school_name || "Sekolah Anda")} ${u.nip && u.nip !== "-" ? "• NIP " + esc(u.nip) : ""} • Sinkron langsung dengan Android</p>
            </div>
          </div>
          <div class="toolbar-group no-print">
            <button class="btn" style="background:rgba(255,255,255,0.2);color:#fff;" data-action="sync">↻ Sinkron Cloud</button>
            <button class="btn btn-gold" data-nav="profil">⚙ Profil & Pengaturan</button>
          </div>
        </div>
      </div>

      <div>
        <div class="row-between" style="margin-bottom:10px;">
          <div>
            <h3 style="margin:0;font-size:16.5px;font-weight:900;">Menu Kinerja Guru</h3>
            <div class="muted">Daftar ringkas 6 modul utama — lega &amp; nyaman di HP, Tablet, dan Laptop</div>
          </div>
          <button class="btn btn-outline btn-sm no-print" data-nav="panduan">📖 Panduan</button>
        </div>

        <div class="menu-row-list">
          <button type="button" class="menu-row-item tile-kelas" data-nav="kelas">
            <div class="menu-row-icon">🏫</div>
            <div class="menu-row-body">
              <div class="menu-row-title">Kelola Kelas</div>
              <div class="menu-row-sub">Rombel, tingkat &amp; tautan Grup WA</div>
            </div>
            <span class="menu-row-badge">${state.classrooms.length} Kelas</span>
            <span class="menu-row-chevron" aria-hidden="true">›</span>
          </button>

          <button type="button" class="menu-row-item tile-siswa" data-nav="siswa">
            <div class="menu-row-icon">👥</div>
            <div class="menu-row-body">
              <div class="menu-row-title">Data Siswa</div>
              <div class="menu-row-sub">Biodata, import CSV, WA ortu &amp; catatan</div>
            </div>
            <span class="menu-row-badge">${state.students.length} Siswa</span>
            <span class="menu-row-chevron" aria-hidden="true">›</span>
          </button>

          <button type="button" class="menu-row-item tile-jadwal" data-nav="jadwal">
            <div class="menu-row-icon">📅</div>
            <div class="menu-row-body">
              <div class="menu-row-title">Jadwal Mengajar</div>
              <div class="menu-row-sub">Agenda mingguan, kalender &amp; hari libur</div>
            </div>
            <span class="menu-row-badge">${state.schedules.length} Sesi</span>
            <span class="menu-row-chevron" aria-hidden="true">›</span>
          </button>

          <button type="button" class="menu-row-item tile-presensi" data-nav="presensi">
            <div class="menu-row-icon">✓</div>
            <div class="menu-row-body">
              <div class="menu-row-title">Presensi Harian</div>
              <div class="menu-row-sub">Input harian, rekap bulanan &amp; Grup WA</div>
            </div>
            <span class="menu-row-badge">${hadirToday}/${todayAtt.length || state.students.length} Hadir</span>
            <span class="menu-row-chevron" aria-hidden="true">›</span>
          </button>

          <button type="button" class="menu-row-item tile-jurnal" data-nav="jurnal">
            <div class="menu-row-icon">📘</div>
            <div class="menu-row-body">
              <div class="menu-row-title">Jurnal Mengajar</div>
              <div class="menu-row-sub">Materi, kegiatan, refleksi &amp; cetak A4</div>
            </div>
            <span class="menu-row-badge">${state.journals.length} Jurnal</span>
            <span class="menu-row-chevron" aria-hidden="true">›</span>
          </button>

          <button type="button" class="menu-row-item tile-nilai" data-nav="penilaian">
            <div class="menu-row-icon">📊</div>
            <div class="menu-row-body">
              <div class="menu-row-title">Penilaian KM</div>
              <div class="menu-row-sub">Formatif KKTP, Sumatif &amp; Narasi Rapor</div>
            </div>
            <span class="menu-row-badge">${state.formativeAssessments.length}F • ${state.summativeAssessments.length}S</span>
            <span class="menu-row-chevron" aria-hidden="true">›</span>
          </button>
        </div>
      </div>

      <div class="grid-2">
        <div class="card">
          <div class="row-between" style="margin-bottom:12px;">
            <h3 style="margin:0;font-size:16px;font-weight:900;">📅 Jadwal Mengajar Hari Ini</h3>
            <button class="btn btn-outline btn-sm" data-nav="jadwal">Lihat Semua</button>
          </div>
          ${todaySchedules.length === 0
            ? `<div class="muted">Tidak ada jadwal tercatat untuk hari ini.</div>`
            : `<div class="stack" style="gap:8px;">
                ${todaySchedules.map((s) => `
                  <div class="card-soft row-between">
                    <div>
                      <div style="font-weight:800;">${esc(s.subject)} • Kelas ${esc(s.classroom_name)}</div>
                      <div class="muted">${esc(s.room || "Ruang Kelas")} ${s.notes ? "• " + esc(s.notes) : ""}</div>
                    </div>
                    <span class="pill pill-primary">${esc(s.start_time)} - ${esc(s.end_time)}</span>
                  </div>
                `).join("")}
              </div>`
          }
        </div>

        <div class="card">
          <div class="row-between" style="margin-bottom:12px;">
            <h3 style="margin:0;font-size:16px;font-weight:900;">📢 Pesan & Pengumuman Sekolah</h3>
            ${u.role_code === "ADMIN" ? `<button class="btn btn-outline btn-sm" data-nav="admin_messages">Kirim Pesan</button>` : ""}
          </div>
          ${state.announcements.length === 0
            ? `<div class="muted">Belum ada pengumuman atau pesan untuk Anda.</div>`
            : `<div class="stack" style="gap:8px;">
                ${state.announcements.slice(0, 4).map((a) => `
                  <div class="card-soft">
                    <div class="row-between">
                      <strong style="font-size:13.5px;">${a.pinned ? "📌 " : ""}${esc(a.title)}</strong>
                      <span class="muted" style="font-size:11px;">${esc(formatShortDate(a.created_at_ms))}</span>
                    </div>
                    <div class="muted" style="margin-top:4px;white-space:pre-line;">${esc(a.message)}</div>
                  </div>
                `).join("")}
              </div>`
          }
        </div>
      </div>

      <div class="grid-2">
        <div class="card row-between" style="background:linear-gradient(135deg,rgba(159,91,255,0.12),rgba(124,58,237,0.06));border-color:rgba(124,58,237,0.28);">
          <div>
            <strong>✨ Asisten AI Perangkat Ajar</strong>
            <div class="muted">Buat RPP, Modul Ajar, ATP, PROTA, PROSEM, LKPD, Soal & Narasi Rapor langsung dari laptop.</div>
          </div>
          <button class="btn btn-primary" data-nav="asisten_ai">Buka Asisten AI</button>
        </div>

        <div class="card row-between">
          <div>
            <strong>📁 Arsip Perangkat Ajar (${state.documents.length} dokumen)</strong>
            <div class="muted">Semua dokumen AI dari HP Android & Laptop Web siap dibaca, dicetak A4, atau diunduh Word (.doc).</div>
          </div>
          <button class="btn btn-outline" data-nav="arsip">Buka Arsip</button>
        </div>
      </div>
    </div>
  `;
}

/* ==========================================================================
   2. KELOLA KELAS
   ========================================================================== */
export function renderKelasView(state) {
  const waLinks = getSavedWaGroupLinks();
  return `
    <div class="stack">
      <div class="toolbar">
        <div>
          <h3 style="margin:0;">Daftar Kelas Diampu (${state.classrooms.length})</h3>
          <div class="muted">Tambahkan kelas & simpan Link Grup WA Orang Tua agar info kehadiran harian langsung siap dikirim.</div>
        </div>
        <button class="btn btn-primary" id="btn-add-kelas">+ Tambah Kelas</button>
      </div>

      ${state.classrooms.length === 0
        ? `<div class="card empty-box">Belum ada data kelas. Klik <strong>+ Tambah Kelas</strong> untuk memulai.</div>`
        : `<div class="slim-list">
            ${state.classrooms.map((c) => {
              const stuCount = state.students.filter((s) => s.classroom_id === c.id).length;
              const waLink = c.wa_group_link || waLinks[c.id] || "";
              const codeBadge = String(c.name || "?").trim().slice(0, 4).toUpperCase();
              return `
                <div class="slim-row wrap-mobile">
                  <div class="slim-row-badge">
                    <span>${esc(codeBadge)}</span>
                    <small>${esc(c.jenjang_code || "SD")}</small>
                  </div>
                  <div class="slim-row-body">
                    <div class="slim-row-title">
                      <span>Kelas ${esc(c.name)}</span>
                      <span class="pill pill-primary">${stuCount} siswa</span>
                      ${waLink ? `<span class="pill pill-green">💬 WA</span>` : ""}
                    </div>
                    <div class="slim-row-sub">
                      ${esc(c.grade_level)} • ${esc(c.subject_focus)} • ${esc(c.homeroom_teacher)} • TA ${esc(c.academic_year)}
                    </div>
                  </div>
                  <div class="slim-row-actions">
                    <button class="btn btn-outline btn-sm" data-open-class-siswa="${esc(c.id)}">👥 Siswa</button>
                    <button class="btn btn-outline btn-sm" data-open-class-presensi="${esc(c.id)}">✓ Presensi</button>
                    ${waLink ? `<a class="btn btn-success btn-sm" href="${esc(waLink)}" target="_blank" rel="noopener">💬 WA</a>` : ""}
                    <button class="btn btn-outline btn-sm" data-edit-kelas="${esc(c.id)}">Edit</button>
                    <button class="btn btn-danger btn-sm" data-del-kelas="${esc(c.id)}">Hapus</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>`
      }
    </div>
  `;
}

export function bindKelasEvents(state, actions) {
  const openKelasForm = (existing = null) => {
    const waLinks = getSavedWaGroupLinks();
    const existingWa = existing ? (existing.wa_group_link || waLinks[existing.id] || "") : "";
    const extras = getLocalProfileExtras(state.user.id);
    openModal({
      title: existing ? `Edit Kelas ${existing.name}` : "Tambah Kelas Baru",
      bodyHtml: `
        <form id="kelas-form">
          <div class="grid-2">
            <div class="field"><label>Nama Kelas (cth: 4A / 7B)</label><input class="input" name="name" required value="${esc(existing?.name || "")}" /></div>
            <div class="field"><label>Jenjang</label>
              <select class="select" name="jenjang_code">
                <option value="SD" ${(existing?.jenjang_code || state.user.jenjang_code) === "SD" ? "selected" : ""}>SD / MI</option>
                <option value="SMP" ${(existing?.jenjang_code || state.user.jenjang_code) === "SMP" ? "selected" : ""}>SMP / MTs</option>
              </select>
            </div>
          </div>
          <div class="grid-2">
            <div class="field"><label>Tingkat</label><input class="input" name="grade_level" value="${esc(existing?.grade_level || "Kelas 4")}" /></div>
            <div class="field"><label>Tahun Ajaran</label><input class="input" name="academic_year" value="${esc(existing?.academic_year || extras.academicYear)}" /></div>
          </div>
          <div class="grid-2">
            <div class="field"><label>Mapel / Fokus Ampu</label><input class="input" name="subject_focus" value="${esc(existing?.subject_focus || "Guru Kelas")}" /></div>
            <div class="field"><label>Wali / Pengampu</label><input class="input" name="homeroom_teacher" value="${esc(existing?.homeroom_teacher || state.user.full_name)}" /></div>
          </div>
          <div class="field">
            <label>Link Undangan Grup WA Orang Tua (Tersinkron ke Cloud)</label>
            <input class="input" name="wa_link" placeholder="https://chat.whatsapp.com/..." value="${esc(existingWa)}" />
          </div>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="kelas-form" class="btn btn-primary">Simpan Kelas</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("kelas-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const id = existing?.id || generateUuid();
          const rawWa = String(fd.get("wa_link") || "").trim();
          const normWa = normalizeWaGroupLink(rawWa);
          if (rawWa && !normWa) {
            showToast("Format Link Grup WA tidak valid (harus chat.whatsapp.com/...)", "error");
            return;
          }
          const payload = {
            id,
            owner_user_id: state.user.id,
            name: String(fd.get("name") || "").trim(),
            jenjang_code: String(fd.get("jenjang_code") || "SD"),
            grade_level: String(fd.get("grade_level") || "Kelas 4").trim(),
            subject_focus: String(fd.get("subject_focus") || "Guru Kelas").trim(),
            academic_year: String(fd.get("academic_year") || extras.academicYear).trim(),
            homeroom_teacher: String(fd.get("homeroom_teacher") || state.user.full_name).trim(),
            wa_group_link: normWa || "",
            created_at_ms: existing?.created_at_ms || Date.now()
          };
          try {
            try {
              await sb.upsert("dsaku_classrooms", payload);
            } catch (colErr) {
              // Backward-safe fallback if user has not yet run ALTER TABLE wa_group_link in Supabase
              if (String(colErr.message || "").includes("wa_group_link")) {
                const legacyPayload = { ...payload };
                delete legacyPayload.wa_group_link;
                await sb.upsert("dsaku_classrooms", legacyPayload);
                showToast("Kelas tersimpan (jalankan Skrip SQL 16 Tabel di Profil agar Link WA ikut ke cloud).", "info");
              } else {
                throw colErr;
              }
            }
            saveWaGroupLink(id, normWa || "");
            showToast(`Kelas ${payload.name} berhasil disimpan.`, "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  };

  document.getElementById("btn-add-kelas")?.addEventListener("click", () => openKelasForm(null));
  document.querySelectorAll("[data-edit-kelas]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const room = state.classrooms.find((c) => c.id === btn.dataset.editKelas);
      if (room) openKelasForm(room);
    });
  });
  document.querySelectorAll("[data-del-kelas]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const id = btn.dataset.delKelas;
      if (!confirm("Hapus kelas ini beserta seluruh data terkaitnya?")) return;
      try {
        await sb.deleteEq("dsaku_classrooms", "id", id);
        showToast("Kelas dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
  document.querySelectorAll("[data-open-class-siswa]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedClassId = btn.dataset.openClassSiswa;
      actions.navigate("siswa");
    });
  });
  document.querySelectorAll("[data-open-class-presensi]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedClassId = btn.dataset.openClassPresensi;
      actions.navigate("presensi");
    });
  });
}

/* ==========================================================================
   3. DATA SISWA — Import CSV/Excel Massal + Catatan Perkembangan + WA Ortu
   ========================================================================== */
export function renderSiswaView(state) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const q = (state.studentSearch || "").toLowerCase();
  const filtered = state.students.filter((s) => {
    if (activeClassId && s.classroom_id !== activeClassId) return false;
    if (!q) return true;
    return `${s.full_name} ${s.nisn} ${s.parent_phone}`.toLowerCase().includes(q);
  });

  return `
    <div class="stack">
      <div class="toolbar">
        <div class="chip-bar">
          ${state.classrooms.map((c) => `
            <button class="chip ${c.id === activeClassId ? "active" : ""}" data-select-class="${esc(c.id)}">Kelas ${esc(c.name)}</button>
          `).join("")}
        </div>
        <div class="toolbar-group">
          <input class="input search-input" id="siswa-search" placeholder="Cari nama / NISN..." value="${esc(state.studentSearch || "")}" />
          <button class="btn btn-outline" id="btn-import-siswa" ${!activeClassId ? "disabled" : ""}>⬆ Import CSV/Excel</button>
          <button class="btn btn-outline" id="btn-export-siswa" ${!filtered.length ? "disabled" : ""}>⬇ Ekspor CSV</button>
          <button class="btn btn-primary" id="btn-add-siswa" ${!activeClassId ? "disabled" : ""}>+ Tambah Siswa</button>
        </div>
      </div>

      ${!activeClassId
        ? `<div class="card empty-box">Tambahkan kelas terlebih dahulu di menu <strong>Kelola Kelas</strong>.</div>`
        : filtered.length === 0
          ? `<div class="card empty-box">Belum ada siswa di kelas ini. Klik <strong>+ Tambah Siswa</strong> atau <strong>Import CSV/Excel</strong>.</div>`
          : `<div class="slim-list">
              ${filtered.map((s, idx) => {
                const phone = normalizePhoneId(s.parent_phone);
                const waUrl = phone
                  ? `https://wa.me/${phone}?text=${encodeURIComponent(`Assalamu'alaikum Bapak/Ibu orang tua dari ${s.full_name}, saya ${state.user.full_name} dari ${state.user.school_name || "sekolah"}.`)}`
                  : null;
                const noteCount = state.studentNotes.filter((n) => n.student_id === s.id).length;
                const isFemale = s.gender === "P";
                return `
                  <div class="slim-row wrap-mobile">
                    <div class="slim-row-badge ${isFemale ? "badge-rose" : "badge-blue"}">
                      <span>${idx + 1}</span>
                      <small>${esc(s.gender || "L")}</small>
                    </div>
                    <div class="slim-row-body">
                      <div class="slim-row-title">
                        <span>${esc(s.full_name)}</span>
                        ${noteCount ? `<span class="pill pill-primary">${noteCount} catatan</span>` : ""}
                      </div>
                      <div class="slim-row-sub">
                        NISN: ${esc(s.nisn || "-")}${s.parent_phone ? ` • WA: ${esc(s.parent_phone)}` : ""}${s.notes ? ` • ${esc(s.notes)}` : ""}
                      </div>
                    </div>
                    <div class="slim-row-actions no-print">
                      <button class="btn btn-outline btn-sm" data-notes-siswa="${esc(s.id)}">📝 Catatan</button>
                      ${waUrl ? `<a class="btn btn-success btn-sm" href="${esc(waUrl)}" target="_blank" rel="noopener">💬 WA</a>` : ""}
                      <button class="btn btn-outline btn-sm" data-edit-siswa="${esc(s.id)}">Edit</button>
                      <button class="btn btn-danger btn-sm" data-del-siswa="${esc(s.id)}">Hapus</button>
                    </div>
                  </div>
                `;
              }).join("")}
            </div>`
      }
    </div>
  `;
}

export function bindSiswaEvents(state, actions) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  document.querySelectorAll("[data-select-class]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedClassId = btn.dataset.selectClass;
      actions.render();
    });
  });
  document.getElementById("siswa-search")?.addEventListener("input", (e) => {
    state.studentSearch = e.target.value;
    actions.render();
  });
  document.getElementById("btn-export-siswa")?.addEventListener("click", () => {
    const room = state.classrooms.find((c) => c.id === activeClassId);
    const list = state.students.filter((s) => !activeClassId || s.classroom_id === activeClassId);
    downloadCsv(
      `Data_Siswa_Kelas_${room?.name || "Semua"}`,
      ["No", "Nama Lengkap", "NISN", "L/P", "WA Orang Tua", "Catatan"],
      list.map((s, i) => [i + 1, s.full_name, s.nisn, s.gender, s.parent_phone, s.notes])
    );
  });

  // Import CSV / Paste Excel Massal
  document.getElementById("btn-import-siswa")?.addEventListener("click", () => {
    const room = state.classrooms.find((c) => c.id === activeClassId);
    openModal({
      title: `Import Massal Siswa — Kelas ${room?.name || ""}`,
      bodyHtml: `
        <div class="stack">
          <p class="muted" style="margin:0;">
            Unggah file <strong>.csv</strong> atau tempel daftar dari Excel (1 baris per siswa). Format kolom: <code>Nama Lengkap, NISN, L/P, No WA Ortu</code> (dipisah koma, titik koma, atau tab).
          </p>
          <div class="field">
            <label>Pilih File CSV (Opsional)</label>
            <input type="file" accept=".csv,.txt" class="input" id="csv-file-input" />
          </div>
          <div class="field">
            <label>Atau Tempel Langsung Daftar Siswa</label>
            <textarea class="textarea" id="csv-paste-area" style="min-height:150px;" placeholder="Ahmad Fauzi, 0123456789, L, 081234567890&#10;Siti Aisyah, 0123456790, P, 081298765432"></textarea>
          </div>
        </div>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="button" class="btn btn-primary" id="btn-run-import">Import Sekarang</button>`,
      onMount: ({ close }) => {
        const area = document.getElementById("csv-paste-area");
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("csv-file-input")?.addEventListener("change", (e) => {
          const file = e.target.files?.[0];
          if (!file) return;
          const reader = new FileReader();
          reader.onload = () => { area.value = String(reader.result || ""); };
          reader.readAsText(file, "utf-8");
        });
        document.getElementById("btn-run-import")?.addEventListener("click", async () => {
          const raw = String(area.value || "").trim();
          if (!raw) {
            showToast("Masukkan minimal 1 baris data siswa.", "error");
            return;
          }
          const lines = raw.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
          const rows = [];
          const now = Date.now();
          lines.forEach((line, idx) => {
            const cols = line.split(/[,\t;]/).map((c) => c.replace(/^"|"$/g, "").trim());
            const first = (cols[0] || "").toLowerCase();
            if (idx === 0 && (first.includes("nama") || first === "no")) return; // skip header
            const isNumbered = /^\d+$/.test(cols[0]) && cols.length >= 2;
            const name = isNumbered ? cols[1] : cols[0];
            if (!name) return;
            const nisn = (isNumbered ? cols[2] : cols[1]) || "-";
            const gRaw = ((isNumbered ? cols[3] : cols[2]) || "L").toUpperCase();
            const gender = gRaw.startsWith("P") || gRaw.startsWith("W") ? "P" : "L";
            const phone = (isNumbered ? cols[4] : cols[3]) || "";
            rows.push({
              id: generateUuid(),
              classroom_id: activeClassId,
              nisn,
              full_name: name,
              gender,
              parent_phone: phone,
              notes: "",
              created_at_ms: now + idx
            });
          });
          if (!rows.length) {
            showToast("Tidak ada baris siswa valid yang terdeteksi.", "error");
            return;
          }
          try {
            await sb.upsert("dsaku_students", rows);
            showToast(`Berhasil mengimpor ${rows.length} siswa ke Kelas ${room?.name || ""}!`, "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  });

  // Catatan Perkembangan Siswa (Tersinkron Cloud via dsaku_student_notes)
  const openStudentNotesModal = (student) => {
    const notes = state.studentNotes
      .filter((n) => n.student_id === student.id)
      .sort((a, b) => String(b.date_iso).localeCompare(String(a.date_iso)) || (Number(b.created_at_ms) - Number(a.created_at_ms)));
    const phone = normalizePhoneId(student.parent_phone);
    openModal({
      title: `Catatan Perkembangan: ${student.full_name}`,
      bodyHtml: `
        <div class="stack">
          <form id="student-note-form" class="card-soft">
            <div class="grid-2">
              <div class="field" style="margin-bottom:8px;">
                <label>Kategori</label>
                <select class="select" name="category_code">
                  <option value="PRESTASI">🏆 Prestasi</option>
                  <option value="SIKAP">💚 Sikap & Karakter</option>
                  <option value="AKADEMIK">📘 Akademik</option>
                  <option value="KONSELING">🤝 Konseling / Perhatian</option>
                </select>
              </div>
              <div class="field" style="margin-bottom:8px;">
                <label>Tanggal</label>
                <input class="input" type="date" name="date_iso" value="${esc(todayIso())}" />
              </div>
            </div>
            <div class="field" style="margin-bottom:8px;">
              <label>Judul Singkat</label>
              <input class="input" name="title" required placeholder="cth: Juara 1 Lomba Membaca / Aktif berdiskusi" />
            </div>
            <div class="field" style="margin-bottom:8px;">
              <label>Keterangan Perkembangan</label>
              <textarea class="textarea" name="content" required style="min-height:66px;" placeholder="Tuliskan catatan perkembangan siswa..."></textarea>
            </div>
            <div class="field" style="margin-bottom:10px;">
              <label>Tindak Lanjut (Opsional)</label>
              <input class="input" name="follow_up" placeholder="cth: Beri pengayaan / diskusi dengan wali murid" />
            </div>
            <button type="submit" class="btn btn-primary btn-sm">☁ Simpan Catatan ke Cloud</button>
          </form>

          <div>
            <strong style="font-size:13.5px;">Riwayat Catatan Cloud (${notes.length})</strong>
            ${notes.length === 0
              ? `<div class="muted" style="margin-top:6px;">Belum ada catatan perkembangan untuk siswa ini.</div>`
              : `<div class="stack" style="gap:8px;margin-top:8px;">
                  ${notes.map((n) => {
                    const waText = `Assalamu'alaikum Bapak/Ibu orang tua dari *${student.full_name}*.\n\n*Catatan Perkembangan (${n.category_code}) — ${n.date_iso}:*\n*${n.title}*\n${n.content}${n.follow_up ? `\nTindak Lanjut: ${n.follow_up}` : ""}\n\nHormat kami, ${state.user.full_name} (${state.user.school_name || "Sekolah"}).`;
                    const waHref = phone ? `https://wa.me/${phone}?text=${encodeURIComponent(waText)}` : `https://api.whatsapp.com/send?text=${encodeURIComponent(waText)}`;
                    return `
                      <div class="card-soft">
                        <div class="row-between">
                          <span class="pill pill-primary">${esc(n.category_code)}</span>
                          <span class="muted" style="font-size:11px;">${esc(n.date_iso)}</span>
                        </div>
                        <div style="font-weight:800;margin-top:5px;">${esc(n.title)}</div>
                        <div class="muted" style="margin-top:3px;white-space:pre-line;">${esc(n.content)}</div>
                        ${n.follow_up ? `<div class="muted" style="margin-top:3px;"><em>Tindak lanjut: ${esc(n.follow_up)}</em></div>` : ""}
                        <div class="toolbar-group" style="margin-top:8px;">
                          <a class="btn btn-success btn-sm" href="${esc(waHref)}" target="_blank" rel="noopener">💬 Kabari WA Ortu</a>
                          <button type="button" class="btn btn-danger btn-sm" data-del-stu-note="${esc(n.id)}">Hapus</button>
                        </div>
                      </div>
                    `;
                  }).join("")}
                </div>`
            }
          </div>
        </div>
      `,
      onMount: () => {
        document.getElementById("student-note-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const payload = {
            id: generateUuid(),
            owner_user_id: state.user.id,
            student_id: student.id,
            classroom_id: student.classroom_id,
            date_iso: String(fd.get("date_iso") || todayIso()),
            category_code: String(fd.get("category_code") || "AKADEMIK"),
            title: String(fd.get("title") || "").trim(),
            content: String(fd.get("content") || "").trim(),
            follow_up: String(fd.get("follow_up") || "").trim(),
            created_at_ms: Date.now()
          };
          try {
            await sb.upsert("dsaku_student_notes", payload);
            state.studentNotes.unshift(payload);
            showToast("Catatan perkembangan tersimpan ke Cloud Supabase!", "success");
            actions.render();
            openStudentNotesModal(student);
          } catch (err) {
            showToast(`Gagal simpan ke cloud (pastikan sudah jalankan Skrip SQL 16 Tabel di Profil): ${err.message}`, "error");
          }
        });
        document.querySelectorAll("[data-del-stu-note]").forEach((b) => {
          b.addEventListener("click", async () => {
            const noteId = b.dataset.delStuNote;
            try {
              await sb.deleteEq("dsaku_student_notes", "id", noteId);
              state.studentNotes = state.studentNotes.filter((n) => n.id !== noteId);
              showToast("Catatan dihapus dari cloud.", "success");
              actions.render();
              openStudentNotesModal(student);
            } catch (err) {
              showToast(err.message, "error");
            }
          });
        });
      }
    });
  };

  document.querySelectorAll("[data-notes-siswa]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const s = state.students.find((x) => x.id === btn.dataset.notesSiswa);
      if (s) openStudentNotesModal(s);
    });
  });

  const openSiswaForm = (existing = null) => {
    openModal({
      title: existing ? `Edit Siswa: ${existing.full_name}` : "Tambah Siswa Baru",
      bodyHtml: `
        <form id="siswa-form">
          <div class="field"><label>Nama Lengkap Siswa</label><input class="input" name="full_name" required value="${esc(existing?.full_name || "")}" /></div>
          <div class="grid-2">
            <div class="field"><label>NISN</label><input class="input" name="nisn" value="${esc(existing?.nisn || "")}" /></div>
            <div class="field"><label>Jenis Kelamin</label>
              <select class="select" name="gender">
                <option value="L" ${(existing?.gender || "L") === "L" ? "selected" : ""}>Laki-laki (L)</option>
                <option value="P" ${existing?.gender === "P" ? "selected" : ""}>Perempuan (P)</option>
              </select>
            </div>
          </div>
          <div class="field"><label>Nomor WhatsApp Orang Tua</label><input class="input" name="parent_phone" placeholder="081234567890" value="${esc(existing?.parent_phone || "")}" /></div>
          <div class="field"><label>Catatan Singkat</label><textarea class="textarea" name="notes">${esc(existing?.notes || "")}</textarea></div>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="siswa-form" class="btn btn-primary">Simpan Siswa</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("siswa-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const payload = {
            id: existing?.id || generateUuid(),
            classroom_id: existing?.classroom_id || activeClassId,
            nisn: String(fd.get("nisn") || "-").trim() || "-",
            full_name: String(fd.get("full_name") || "").trim(),
            gender: String(fd.get("gender") || "L"),
            parent_phone: String(fd.get("parent_phone") || "").trim(),
            notes: String(fd.get("notes") || "").trim(),
            created_at_ms: existing?.created_at_ms || Date.now()
          };
          try {
            await sb.upsert("dsaku_students", payload);
            showToast(`Data siswa ${payload.full_name} tersimpan.`, "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  };

  document.getElementById("btn-add-siswa")?.addEventListener("click", () => openSiswaForm(null));
  document.querySelectorAll("[data-edit-siswa]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const s = state.students.find((x) => x.id === btn.dataset.editSiswa);
      if (s) openSiswaForm(s);
    });
  });
  document.querySelectorAll("[data-del-siswa]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus data siswa ini?")) return;
      try {
        await sb.deleteEq("dsaku_students", "id", btn.dataset.delSiswa);
        showToast("Siswa dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}

/* ==========================================================================
   4. PRESENSI — 2 Sub-Tab Android: Input Harian + Rekap Presensi Bulanan + Grup WA
   ========================================================================== */
const MONTH_NAMES_ID = [
  "Januari", "Februari", "Maret", "April", "Mei", "Juni",
  "Juli", "Agustus", "September", "Oktober", "November", "Desember"
];

function getRecapMonthYear(state) {
  const now = new Date();
  const month = Number(state.presensiRecapMonth) || (now.getMonth() + 1);
  const year = Number(state.presensiRecapYear) || now.getFullYear();
  const prefix = `${year}-${String(month).padStart(2, "0")}`;
  const daysInMonth = new Date(year, month, 0).getDate();
  const label = `${MONTH_NAMES_ID[month - 1] || `Bulan ${month}`} ${year}`;
  return { month, year, prefix, daysInMonth, label };
}

function getAvailableRecapYears(state) {
  const curr = new Date().getFullYear();
  const set = new Set([curr - 2, curr - 1, curr, curr + 1]);
  (state.attendance || []).forEach((a) => {
    const yr = parseInt(String(a.date_iso || "").slice(0, 4), 10);
    if (!Number.isNaN(yr) && yr >= 2020 && yr <= 2035) set.add(yr);
  });
  return Array.from(set).sort((a, b) => b - a);
}

function computeAttendanceRecap(state, classId, period, monthPrefix = currentMonthPrefix()) {
  const students = state.students.filter((s) => s.classroom_id === classId);
  const records = state.attendance.filter((a) => {
    if (a.classroom_id !== classId) return false;
    if (period === "month") return String(a.date_iso || "").startsWith(monthPrefix);
    return true;
  });
  return students.map((student) => {
    const mine = records.filter((r) => r.student_id === student.id);
    const dayStatus = {};
    mine.forEach((r) => {
      const dayNum = parseInt(String(r.date_iso || "").split("-")[2], 10);
      if (dayNum >= 1 && dayNum <= 31) {
        dayStatus[dayNum] = r.status_code;
      }
    });
    const hadir = mine.filter((r) => r.status_code === "HADIR").length;
    const sakit = mine.filter((r) => r.status_code === "SAKIT").length;
    const izin = mine.filter((r) => r.status_code === "IZIN").length;
    const alpa = mine.filter((r) => r.status_code === "ALPA").length;
    const total = hadir + sakit + izin + alpa;
    const pct = total > 0 ? Math.round((hadir / total) * 100) : 0;
    return { student, dayStatus, hadir, sakit, izin, alpa, total, pct };
  });
}

export function renderPresensiView(state) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const activeClass = state.classrooms.find((c) => c.id === activeClassId);
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const tab = state.presensiTab || "harian";
  const period = state.presensiRecapPeriod || "month";

  const dayMap = {};
  state.attendance
    .filter((a) => a.classroom_id === activeClassId && a.date_iso === state.attendanceDate)
    .forEach((a) => { dayMap[a.student_id] = a; });

  const h = classStudents.filter((s) => dayMap[s.id]?.status_code === "HADIR").length;
  const sa = classStudents.filter((s) => dayMap[s.id]?.status_code === "SAKIT").length;
  const iz = classStudents.filter((s) => dayMap[s.id]?.status_code === "IZIN").length;
  const al = classStudents.filter((s) => dayMap[s.id]?.status_code === "ALPA").length;

  const recapMeta = getRecapMonthYear(state);
  const availableYears = getAvailableRecapYears(state);
  const recapRows = tab === "rekap" ? computeAttendanceRecap(state, activeClassId, period, recapMeta.prefix) : [];
  const totalHRecap = recapRows.reduce((acc, r) => acc + r.hadir, 0);
  const totalSRecap = recapRows.reduce((acc, r) => acc + r.sakit, 0);
  const totalIRecap = recapRows.reduce((acc, r) => acc + r.izin, 0);
  const totalARecap = recapRows.reduce((acc, r) => acc + r.alpa, 0);
  const grandTotalRecap = totalHRecap + totalSRecap + totalIRecap + totalARecap;
  const overallPctRecap = grandTotalRecap > 0 ? Math.round((totalHRecap / grandTotalRecap) * 100) : 0;

  return `
    <div class="stack">
      <div class="row-between no-print">
        <div class="subtab-bar">
          <button class="subtab-btn ${tab === "harian" ? "active" : ""}" data-presensi-tab="harian">✓ Input Harian</button>
          <button class="subtab-btn ${tab === "rekap" ? "active" : ""}" data-presensi-tab="rekap">📊 Rekap Presensi</button>
        </div>
        <div class="chip-bar">
          ${state.classrooms.map((c) => `
            <button class="chip ${c.id === activeClassId ? "active" : ""}" data-select-class="${esc(c.id)}">Kelas ${esc(c.name)}</button>
          `).join("")}
        </div>
      </div>

      ${tab === "harian" ? `
        <div class="toolbar no-print">
          <div class="toolbar-group">
            <input type="date" class="input date-input" id="presensi-date" value="${esc(state.attendanceDate)}" />
            <button class="btn btn-primary" id="btn-all-present" ${!classStudents.length ? "disabled" : ""}>✓ Semua Hadir</button>
            ${Object.keys(dayMap).length > 0 ? `<button class="btn btn-danger" id="btn-clear-day-presensi">↺ Batal Semua (${Object.keys(dayMap).length})</button>` : ""}
          </div>
          <div class="toolbar-group">
            <button class="btn btn-success" id="btn-wa-group-presensi" ${!classStudents.length ? "disabled" : ""}>💬 Kirim Grup WA Kelas</button>
            <button class="btn btn-outline" id="btn-export-presensi" ${!classStudents.length ? "disabled" : ""}>⬇ CSV</button>
            <button class="btn btn-outline" id="btn-print-page">🖨 Cetak A4</button>
          </div>
        </div>

        ${activeClass ? `
          <div class="card row-between">
            <div>
              <strong>Presensi Kelas ${esc(activeClass.name)}</strong>
              <div class="muted">${esc(formatDateId(state.attendanceDate))} (${esc(state.attendanceDate)}) • Klik lagi tombol H/S/I/A yang aktif untuk batal pilih.</div>
            </div>
            <div class="toolbar-group">
              <span class="pill pill-teal">Hadir: ${h}</span>
              <span class="pill pill-amber">Sakit: ${sa}</span>
              <span class="pill pill-blue">Izin: ${iz}</span>
              <span class="pill pill-rose">Alpa: ${al}</span>
            </div>
          </div>
        ` : ""}

        ${!classStudents.length
          ? `<div class="card empty-box">Belum ada siswa di kelas yang dipilih.</div>`
          : `<div class="slim-list">
              ${classStudents.map((s, idx) => {
                const st = dayMap[s.id]?.status_code || "";
                return `
                  <div class="slim-row">
                    <div class="slim-row-body">
                      <div class="slim-row-title">
                        <span>${idx + 1}. ${esc(s.full_name)}</span>
                        ${st ? `<span class="pill pill-${st === "HADIR" ? "teal" : st === "SAKIT" ? "amber" : st === "IZIN" ? "blue" : "rose"}">${esc(st)}</span>` : ""}
                      </div>
                      <div class="slim-row-sub">NISN: ${esc(s.nisn || "-")}</div>
                    </div>
                    <div class="slim-row-actions no-print">
                      <div class="att-group">
                        ${["HADIR", "SAKIT", "IZIN", "ALPA"].map((code) => `
                          <button class="att-btn ${st === code ? "active-" + code : ""}" title="${st === code ? `Klik lagi untuk batalkan ${code}` : code}" data-att-stu="${esc(s.id)}" data-att-code="${code}">${code[0]}</button>
                        `).join("")}
                      </div>
                    </div>
                  </div>
                `;
              }).join("")}
            </div>`
        }
      ` : `
        <div class="toolbar no-print">
          <div class="chip-bar">
            <button class="chip ${period === "month" ? "active" : ""}" data-recap-period="month">📅 Rekap Bulanan</button>
            <button class="chip ${period === "all" ? "active" : ""}" data-recap-period="all">📊 Semua Waktu</button>
          </div>
          <div class="toolbar-group">
            <button class="btn btn-success" id="btn-wa-group-recap" ${!recapRows.length ? "disabled" : ""}>💬 Bagikan ke Grup WA</button>
            <button class="btn btn-outline" id="btn-export-recap" ${!recapRows.length ? "disabled" : ""}>⬇ Ekspor CSV</button>
            <button class="btn btn-outline" id="btn-print-page">🖨 Cetak A4</button>
          </div>
        </div>

        ${period === "month" ? `
          <div class="card row-between no-print" style="padding:12px 16px;">
            <div class="toolbar-group">
              <button type="button" class="btn btn-outline btn-sm" id="btn-recap-prev-month" aria-label="Bulan sebelumnya">‹</button>
              <select class="select" id="recap-month-select" style="width:auto;min-width:136px;">
                ${MONTH_NAMES_ID.map((name, idx) => `<option value="${idx + 1}" ${recapMeta.month === idx + 1 ? "selected" : ""}>${esc(name)}</option>`).join("")}
              </select>
              <select class="select" id="recap-year-select" style="width:auto;min-width:96px;">
                ${availableYears.map((yr) => `<option value="${yr}" ${recapMeta.year === yr ? "selected" : ""}>${yr}</option>`).join("")}
              </select>
              <button type="button" class="btn btn-outline btn-sm" id="btn-recap-next-month" aria-label="Bulan berikutnya">›</button>
            </div>
            <div class="toolbar-group">
              <span class="pill pill-teal">H: ${totalHRecap}</span>
              <span class="pill pill-amber">S: ${totalSRecap}</span>
              <span class="pill pill-blue">I: ${totalIRecap}</span>
              <span class="pill pill-rose">A: ${totalARecap}</span>
              <span class="pill pill-green">${grandTotalRecap > 0 ? `${overallPctRecap}% Hadir` : "0%"}</span>
            </div>
          </div>
        ` : ""}

        ${!recapRows.length
          ? `<div class="card empty-box">Belum ada siswa di kelas ini.</div>`
          : period === "month"
            ? `<div class="card stack" style="gap:10px;padding:16px;">
                <div class="row-between">
                  <div>
                    <strong style="font-size:15.5px;">Tabel Rekap Presensi Bulanan — ${activeClass ? `Kelas ${esc(activeClass.name)} • ` : ""}${esc(recapMeta.label)}</strong>
                    <div class="muted" style="font-size:12px;">H = Hadir • S = Sakit • I = Izin • A = Alpa • Geser tabel ke kanan untuk melihat tanggal 1–${recapMeta.daysInMonth}</div>
                  </div>
                </div>
                <div class="table-wrap">
                  <table class="monthly-att-table">
                    <thead>
                      <tr>
                        <th class="col-sticky-no">No</th>
                        <th class="col-sticky-name">Nama Siswa</th>
                        ${Array.from({ length: recapMeta.daysInMonth }, (_, idx) => `<th>${idx + 1}</th>`).join("")}
                        <th>H</th>
                        <th>S</th>
                        <th>I</th>
                        <th>A</th>
                        <th>%</th>
                      </tr>
                    </thead>
                    <tbody>
                      ${recapRows.map((r, i) => `
                        <tr>
                          <td class="col-sticky-no muted">${i + 1}</td>
                          <td class="col-sticky-name" title="${esc(r.student.full_name)}"><strong>${esc(r.student.full_name)}</strong></td>
                          ${Array.from({ length: recapMeta.daysInMonth }, (_, idx) => {
                            const code = r.dayStatus[idx + 1] || "";
                            const letter = code ? code[0] : "";
                            return `<td>${letter ? `<span class="att-cell att-cell-${letter}">${letter}</span>` : `<span class="att-cell-empty">·</span>`}</td>`;
                          }).join("")}
                          <td><strong>${r.hadir}</strong></td>
                          <td><strong>${r.sakit}</strong></td>
                          <td><strong>${r.izin}</strong></td>
                          <td><strong>${r.alpa}</strong></td>
                          <td>
                            <span class="pill ${r.total === 0 ? "pill-primary" : r.pct >= 85 ? "pill-green" : r.pct >= 70 ? "pill-amber" : "pill-rose"}">
                              ${r.total > 0 ? `${r.pct}%` : "-"}
                            </span>
                          </td>
                        </tr>
                      `).join("")}
                    </tbody>
                    <tfoot>
                      <tr>
                        <td class="col-sticky-no"></td>
                        <td class="col-sticky-name">TOTAL KELAS (${recapRows.length} siswa)</td>
                        <td colspan="${recapMeta.daysInMonth}" class="muted" style="text-align:right;padding-right:10px;">Ringkasan ${esc(recapMeta.label)}</td>
                        <td>${totalHRecap}</td>
                        <td>${totalSRecap}</td>
                        <td>${totalIRecap}</td>
                        <td>${totalARecap}</td>
                        <td>${grandTotalRecap > 0 ? `${overallPctRecap}%` : "-"}</td>
                      </tr>
                    </tfoot>
                  </table>
                </div>
              </div>`
            : `<div class="slim-list">
                ${recapRows.map((r, i) => `
                  <div class="slim-row">
                    <div class="slim-row-body">
                      <div class="slim-row-title">${i + 1}. ${esc(r.student.full_name)}</div>
                      <div class="slim-row-sub">H: ${r.hadir} • S: ${r.sakit} • I: ${r.izin} • A: ${r.alpa}</div>
                    </div>
                    <div class="slim-row-actions">
                      <span class="pill ${r.total === 0 ? "pill-primary" : r.pct >= 85 ? "pill-green" : r.pct >= 70 ? "pill-amber" : "pill-rose"}">
                        ${r.total > 0 ? `${r.pct}%` : "-"}
                      </span>
                    </div>
                  </div>
                `).join("")}
              </div>`
        }
      `}
      ${renderPrintSignatureBlock(state.user, getLocalProfileExtras(state.user.id))}
    </div>
  `;
}

function openWaGroupShareModal({ classroom, title, buildMessageFn, checkboxLabel }) {
  const savedLink = classroom.wa_group_link || getSavedWaGroupLinks()[classroom.id] || "";
  const initialMsg = buildMessageFn(true);
  const persistWaLinkCloud = async (normLink) => {
    saveWaGroupLink(classroom.id, normLink || "");
    classroom.wa_group_link = normLink || "";
    try {
      await sb.patchEq("dsaku_classrooms", "id", classroom.id, { wa_group_link: normLink || "" });
    } catch {
      // keep local link if ALTER TABLE not yet executed
    }
  };
  openModal({
    title,
    bodyHtml: `
      <div class="stack">
        <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;">
          <input type="checkbox" id="wa-inc-opt" checked /> ${esc(checkboxLabel)}
        </label>
        <div class="field">
          <label>Isi Pesan (Bisa diedit sebelum dikirim)</label>
          <textarea class="textarea" id="wa-msg-box" style="min-height:190px;">${esc(initialMsg)}</textarea>
        </div>
        <div class="field">
          <label>Link Grup WA Kelas (Tersinkron ke Cloud Supabase & HP Android)</label>
          <div style="display:flex;gap:8px;">
            <input class="input" id="wa-group-link-box" placeholder="https://chat.whatsapp.com/..." value="${esc(savedLink)}" />
            <button type="button" class="btn btn-outline" id="wa-save-link-btn">Simpan</button>
          </div>
        </div>
      </div>
    `,
    footerHtml: `
      <button type="button" class="btn btn-outline" id="wa-copy-btn">📋 Salin Teks</button>
      <button type="button" class="btn btn-primary" id="wa-web-share-btn">💬 Buka WhatsApp Web</button>
      <button type="button" class="btn btn-success" id="wa-open-group-btn">🔗 Salin & Buka Grup WA</button>
    `,
    onMount: ({ close }) => {
      const msgBox = document.getElementById("wa-msg-box");
      const linkBox = document.getElementById("wa-group-link-box");
      document.getElementById("wa-inc-opt")?.addEventListener("change", (e) => {
        msgBox.value = buildMessageFn(e.target.checked);
      });
      document.getElementById("wa-save-link-btn")?.addEventListener("click", async () => {
        const norm = normalizeWaGroupLink(linkBox.value);
        if (linkBox.value.trim() && !norm) {
          showToast("Link Grup WA harus mengandung chat.whatsapp.com/...", "error");
          return;
        }
        await persistWaLinkCloud(norm || "");
        linkBox.value = norm || "";
        showToast("Link Grup WA kelas disimpan ke cloud!", "success");
      });
      document.getElementById("wa-copy-btn")?.addEventListener("click", async () => {
        await copyText(msgBox.value);
        showToast("Teks rekap disalin ke clipboard!", "success");
      });
      document.getElementById("wa-web-share-btn")?.addEventListener("click", () => {
        window.open(`https://api.whatsapp.com/send?text=${encodeURIComponent(msgBox.value)}`, "_blank", "noopener");
        close();
      });
      document.getElementById("wa-open-group-btn")?.addEventListener("click", async () => {
        const norm = normalizeWaGroupLink(linkBox.value);
        if (!norm) {
          showToast("Masukkan Link Grup WA kelas terlebih dahulu.", "error");
          return;
        }
        await persistWaLinkCloud(norm);
        await copyText(msgBox.value);
        showToast("Teks disalin! Tinggal Tempel (Ctrl+V) lalu Kirim di Grup WA.", "success");
        window.open(norm, "_blank", "noopener");
        close();
      });
    }
  });
}

export function bindPresensiEvents(state, actions) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const activeClass = state.classrooms.find((c) => c.id === activeClassId);
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const dayMap = {};
  state.attendance
    .filter((a) => a.classroom_id === activeClassId && a.date_iso === state.attendanceDate)
    .forEach((a) => { dayMap[a.student_id] = a; });

  document.querySelectorAll("[data-presensi-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.presensiTab = btn.dataset.presensiTab;
      actions.render();
    });
  });
  document.querySelectorAll("[data-recap-period]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.presensiRecapPeriod = btn.dataset.recapPeriod;
      actions.render();
    });
  });
  document.querySelectorAll("[data-select-class]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedClassId = btn.dataset.selectClass;
      actions.render();
    });
  });
  document.getElementById("presensi-date")?.addEventListener("change", (e) => {
    state.attendanceDate = e.target.value;
    actions.render();
  });
  document.getElementById("btn-print-page")?.addEventListener("click", () => window.print());

  document.querySelectorAll("[data-att-stu]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const studentId = btn.dataset.attStu;
      const statusCode = btn.dataset.attCode;
      const existing = dayMap[studentId];

      // Toggle off (cancel) when clicking the already-active status button
      if (existing && existing.status_code === statusCode) {
        try {
          await sb.deleteEq("dsaku_attendance", "id", existing.id);
          state.attendance = state.attendance.filter((a) => a.id !== existing.id);
          showToast("Pilihan kehadiran dibatalkan.", "info");
          actions.render();
        } catch (err) {
          showToast(err.message, "error");
        }
        return;
      }

      const payload = {
        id: existing?.id || `${activeClassId}_${studentId}_${state.attendanceDate}`,
        classroom_id: activeClassId,
        student_id: studentId,
        date_iso: state.attendanceDate,
        status_code: statusCode,
        note: existing?.note || "",
        updated_at_ms: Date.now()
      };
      try {
        await sb.upsert("dsaku_attendance", payload);
        const idx = state.attendance.findIndex((a) => a.id === payload.id);
        if (idx >= 0) state.attendance[idx] = payload;
        else state.attendance.push(payload);
        actions.render();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  document.getElementById("btn-clear-day-presensi")?.addEventListener("click", async () => {
    const count = Object.keys(dayMap).length;
    if (!count) return;
    if (!confirm(`Batalkan seluruh pilihan presensi (${count} siswa) pada tanggal ${state.attendanceDate}?`)) return;
    try {
      await sb.deleteWhere("dsaku_attendance", {
        classroom_id: `eq.${activeClassId}`,
        date_iso: `eq.${state.attendanceDate}`
      });
      state.attendance = state.attendance.filter(
        (a) => !(a.classroom_id === activeClassId && a.date_iso === state.attendanceDate)
      );
      showToast(`Semua presensi pada ${state.attendanceDate} dibatalkan.`, "success");
      actions.render();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.getElementById("btn-all-present")?.addEventListener("click", async () => {
    const now = Date.now();
    const rows = classStudents.map((s) => ({
      id: dayMap[s.id]?.id || `${activeClassId}_${s.id}_${state.attendanceDate}`,
      classroom_id: activeClassId,
      student_id: s.id,
      date_iso: state.attendanceDate,
      status_code: "HADIR",
      note: dayMap[s.id]?.note || "",
      updated_at_ms: now
    }));
    try {
      await sb.upsert("dsaku_attendance", rows);
      showToast(`Seluruh ${rows.length} siswa ditandai Hadir.`, "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.getElementById("btn-export-presensi")?.addEventListener("click", () => {
    downloadCsv(
      `Presensi_Kelas_${activeClass?.name || ""}_${state.attendanceDate}`,
      ["No", "Nama Siswa", "NISN", "Tanggal", "Status"],
      classStudents.map((s, i) => [i + 1, s.full_name, s.nisn, state.attendanceDate, dayMap[s.id]?.status_code || "BELUM"])
    );
  });

  document.getElementById("btn-wa-group-presensi")?.addEventListener("click", () => {
    if (!activeClass) return;
    openWaGroupShareModal({
      classroom: activeClass,
      title: `Kirim Info Kehadiran Harian ke Grup WA Kelas ${activeClass.name}`,
      checkboxLabel: "Sertakan nama siswa Sakit / Izin / Alpa",
      buildMessageFn: (includeNames) => buildDailyAttendanceWaText({
        classroom: activeClass,
        dateIso: state.attendanceDate,
        students: classStudents,
        dayMap,
        user: state.user,
        includeNames
      })
    });
  });

  document.getElementById("recap-month-select")?.addEventListener("change", (e) => {
    state.presensiRecapMonth = parseInt(e.target.value, 10) || (new Date().getMonth() + 1);
    actions.render();
  });
  document.getElementById("recap-year-select")?.addEventListener("change", (e) => {
    state.presensiRecapYear = parseInt(e.target.value, 10) || new Date().getFullYear();
    actions.render();
  });
  document.getElementById("btn-recap-prev-month")?.addEventListener("click", () => {
    const meta = getRecapMonthYear(state);
    if (meta.month === 1) {
      state.presensiRecapMonth = 12;
      state.presensiRecapYear = meta.year - 1;
    } else {
      state.presensiRecapMonth = meta.month - 1;
      state.presensiRecapYear = meta.year;
    }
    actions.render();
  });
  document.getElementById("btn-recap-next-month")?.addEventListener("click", () => {
    const meta = getRecapMonthYear(state);
    if (meta.month === 12) {
      state.presensiRecapMonth = 1;
      state.presensiRecapYear = meta.year + 1;
    } else {
      state.presensiRecapMonth = meta.month + 1;
      state.presensiRecapYear = meta.year;
    }
    actions.render();
  });

  document.getElementById("btn-export-recap")?.addEventListener("click", () => {
    const period = state.presensiRecapPeriod || "month";
    const meta = getRecapMonthYear(state);
    const rows = computeAttendanceRecap(state, activeClassId, period, meta.prefix);
    if (period === "month") {
      const dayHeaders = Array.from({ length: meta.daysInMonth }, (_, i) => String(i + 1));
      downloadCsv(
        `Rekap_Bulanan_Kelas_${activeClass?.name || ""}_${meta.prefix}`,
        ["No", "Nama Siswa", ...dayHeaders, "Hadir", "Sakit", "Izin", "Alpa", "Persentase"],
        rows.map((r, i) => [
          i + 1,
          r.student.full_name,
          ...Array.from({ length: meta.daysInMonth }, (_, d) => (r.dayStatus[d + 1] ? r.dayStatus[d + 1][0] : "")),
          r.hadir,
          r.sakit,
          r.izin,
          r.alpa,
          `${r.pct}%`
        ])
      );
    } else {
      downloadCsv(
        `Rekap_Presensi_Kelas_${activeClass?.name || ""}_Semua_Waktu`,
        ["No", "Nama Siswa", "Hadir", "Sakit", "Izin", "Alpa", "Persentase"],
        rows.map((r, i) => [i + 1, r.student.full_name, r.hadir, r.sakit, r.izin, r.alpa, `${r.pct}%`])
      );
    }
  });

  document.getElementById("btn-wa-group-recap")?.addEventListener("click", () => {
    if (!activeClass) return;
    const period = state.presensiRecapPeriod || "month";
    const meta = getRecapMonthYear(state);
    const periodLabel = period === "month" ? meta.label : "Semua Waktu";
    const recapRows = computeAttendanceRecap(state, activeClassId, period, meta.prefix);
    openWaGroupShareModal({
      classroom: activeClass,
      title: `Bagikan Rekap Kehadiran ke Grup WA Kelas ${activeClass.name}`,
      checkboxLabel: "Sertakan daftar siswa yang perlu perhatian kehadiran",
      buildMessageFn: (includeAttention) => buildRecapAttendanceWaText({
        classroom: activeClass,
        periodLabel,
        recapRows,
        user: state.user,
        includeAttention
      })
    });
  });
}

/* ==========================================================================
   5. JADWAL — 2 Sub-Tab Android: Jadwal Mingguan + Kalender Pendidikan & Libur
   ========================================================================== */
export function renderJadwalView(state) {
  const tab = state.jadwalTab || "mingguan";
  const ordered = [...state.schedules].sort(
    (a, b) => (Number(a.day_order) - Number(b.day_order)) || String(a.start_time).localeCompare(String(b.start_time))
  );
  const holidays = [...state.calendarEvents].sort((a, b) => String(a.date_iso).localeCompare(String(b.date_iso)));

  return `
    <div class="stack">
      <div class="row-between no-print">
        <div class="subtab-bar">
          <button class="subtab-btn ${tab === "mingguan" ? "active" : ""}" data-jadwal-tab="mingguan">📅 Jadwal Mingguan (${ordered.length})</button>
          <button class="subtab-btn ${tab === "libur" ? "active" : ""}" data-jadwal-tab="libur">🗓 Kalender Pendidikan & Libur (${holidays.length})</button>
        </div>
        ${tab === "mingguan" ? `
          <div class="toolbar-group">
            <button class="btn btn-outline" id="btn-export-jadwal">⬇ Ekspor CSV</button>
            <button class="btn btn-outline" id="btn-print-jadwal">🖨 Cetak Jadwal A4</button>
            <button class="btn btn-primary" id="btn-add-jadwal">+ Tambah Jadwal</button>
          </div>
        ` : `
          <div class="toolbar-group">
            <button class="btn btn-outline" id="btn-seed-holidays">✨ Isi Libur Nasional Otomatis</button>
            <button class="btn btn-primary" id="btn-add-holiday">+ Tambah Agenda / Libur</button>
          </div>
        `}
      </div>

      ${tab === "mingguan" ? (
        ordered.length === 0
          ? `<div class="card empty-box">Belum ada jadwal mengajar. Klik <strong>+ Tambah Jadwal</strong>.</div>`
          : `<div class="slim-list">
              ${ordered.map((s) => `
                <div class="slim-row">
                  <div class="slim-row-badge badge-amber">
                    <span>${esc((DAYS_MAP[s.day_order] || "Sen").slice(0, 3))}</span>
                    <small>${esc(s.start_time)}</small>
                  </div>
                  <div class="slim-row-body">
                    <div class="slim-row-title">
                      <span>${esc(s.subject)}</span>
                      <span class="pill pill-primary">Kls ${esc(s.classroom_name)}</span>
                    </div>
                    <div class="slim-row-sub">
                      ${esc(DAYS_MAP[s.day_order] || "Senin")}, ${esc(s.start_time)}–${esc(s.end_time)}${s.room ? ` • ${esc(s.room)}` : ""}${s.notes ? ` • ${esc(s.notes)}` : ""}
                    </div>
                  </div>
                  <div class="slim-row-actions no-print">
                    <button class="btn btn-danger btn-sm" data-del-jadwal="${esc(s.id)}">Hapus</button>
                  </div>
                </div>
              `).join("")}
            </div>`
      ) : (
        holidays.length === 0
          ? `<div class="card empty-box">Belum ada hari libur di Kalender Pendidikan Cloud. Klik <strong>✨ Isi Libur Nasional Otomatis</strong> atau <strong>+ Tambah Agenda / Libur</strong>.</div>`
          : `<div class="slim-list">
              ${holidays.map((h) => {
                const cat = CALENDAR_CATEGORIES[h.category_code] || { label: h.category_code || "AGENDA", pill: "pill-amber" };
                const parts = String(h.date_iso || "").split("-");
                const shortDate = parts.length === 3 ? `${parts[2]}/${parts[1]}` : (h.date_iso || "-");
                return `
                  <div class="slim-row wrap-mobile">
                    <div class="slim-row-badge ${h.is_holiday ? "badge-rose" : "badge-amber"}">
                      <span>${esc(shortDate)}</span>
                      <small>${esc(parts[0] || "")}</small>
                    </div>
                    <div class="slim-row-body">
                      <div class="slim-row-title">
                        <span>${esc(h.title)}</span>
                        <span class="pill ${cat.pill}">${esc(cat.label)}</span>
                        ${h.is_holiday ? `<span class="pill pill-rose">Libur</span>` : ""}
                      </div>
                      <div class="slim-row-sub">
                        ${esc(formatDateId(h.date_iso))}${h.end_date_iso ? ` s/d ${esc(formatDateId(h.end_date_iso))}` : ""}${h.notes ? ` • ${esc(h.notes)}` : ""}
                      </div>
                    </div>
                    <div class="slim-row-actions no-print">
                      <button class="btn btn-danger btn-sm" data-del-holiday="${esc(h.id)}">Hapus</button>
                    </div>
                  </div>
                `;
              }).join("")}
            </div>`
      )}
      ${renderPrintSignatureBlock(state.user, getLocalProfileExtras(state.user.id))}
    </div>
  `;
}

export function bindJadwalEvents(state, actions) {
  document.querySelectorAll("[data-jadwal-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.jadwalTab = btn.dataset.jadwalTab;
      actions.render();
    });
  });

  document.getElementById("btn-print-jadwal")?.addEventListener("click", () => window.print());
  document.getElementById("btn-export-jadwal")?.addEventListener("click", () => {
    downloadCsv(
      "Jadwal_Mengajar_DSakuGuru",
      ["Hari", "Jam Mulai", "Jam Selesai", "Kelas", "Mata Pelajaran", "Ruang", "Catatan"],
      state.schedules.map((s) => [DAYS_MAP[s.day_order] || s.day_order, s.start_time, s.end_time, s.classroom_name, s.subject, s.room, s.notes])
    );
  });

  document.getElementById("btn-add-jadwal")?.addEventListener("click", () => {
    openModal({
      title: "Tambah Jadwal Mengajar",
      bodyHtml: `
        <form id="jadwal-form">
          <div class="grid-2">
            <div class="field"><label>Hari</label>
              <select class="select" name="day_order">
                ${Object.entries(DAYS_MAP).map(([k, v]) => `<option value="${k}">${v}</option>`).join("")}
              </select>
            </div>
            <div class="field"><label>Kelas</label>
              <select class="select" name="classroom_id">
                ${state.classrooms.length
                  ? state.classrooms.map((c) => `<option value="${esc(c.id)}">Kelas ${esc(c.name)}</option>`).join("")
                  : `<option value="umum">Umum</option>`}
              </select>
            </div>
          </div>
          <div class="grid-2">
            <div class="field"><label>Jam Mulai</label><input class="input" type="time" name="start_time" value="07:30" required /></div>
            <div class="field"><label>Jam Selesai</label><input class="input" type="time" name="end_time" value="09:00" required /></div>
          </div>
          <div class="grid-2">
            <div class="field"><label>Mata Pelajaran</label><input class="input" name="subject" required placeholder="Matematika / IPAS" /></div>
            <div class="field"><label>Ruang</label><input class="input" name="room" placeholder="Ruang 4A" /></div>
          </div>
          <div class="field"><label>Catatan</label><input class="input" name="notes" placeholder="Opsional" /></div>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="jadwal-form" class="btn btn-primary">Simpan Jadwal</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("jadwal-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const cid = String(fd.get("classroom_id") || "");
          const roomObj = state.classrooms.find((c) => c.id === cid);
          const payload = {
            id: generateUuid(),
            owner_user_id: state.user.id,
            classroom_id: cid,
            classroom_name: roomObj?.name || "Umum",
            day_order: Number(fd.get("day_order") || 1),
            start_time: String(fd.get("start_time") || "07:30"),
            end_time: String(fd.get("end_time") || "09:00"),
            subject: String(fd.get("subject") || "").trim(),
            room: String(fd.get("room") || "").trim(),
            notes: String(fd.get("notes") || "").trim()
          };
          try {
            await sb.upsert("dsaku_schedules", payload);
            showToast("Jadwal mengajar disimpan.", "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  });

  document.querySelectorAll("[data-del-jadwal]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus sesi jadwal ini?")) return;
      try {
        await sb.deleteEq("dsaku_schedules", "id", btn.dataset.delJadwal);
        showToast("Jadwal dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  // Academic Calendar & Holidays (Cloud Sync via dsaku_calendar_events)
  document.getElementById("btn-seed-holidays")?.addEventListener("click", async () => {
    const seed = getIndonesianNationalHolidaysSeed(state.user.id);
    const existingDates = new Set(state.calendarEvents.map((e) => e.date_iso));
    const toInsert = seed.filter((h) => !existingDates.has(h.date_iso));
    if (!toInsert.length) {
      showToast("Libur nasional tahun ini sudah ada di Kalender Pendidikan.", "info");
      return;
    }
    try {
      await sb.upsert("dsaku_calendar_events", toInsert);
      showToast(`${toInsert.length} hari libur nasional disimpan ke Cloud Supabase!`, "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(`Gagal simpan ke cloud (pastikan sudah jalankan Skrip SQL 16 Tabel di Profil): ${err.message}`, "error");
    }
  });

  document.getElementById("btn-add-holiday")?.addEventListener("click", () => {
    openModal({
      title: "Tambah Agenda / Hari Libur Kalender Pendidikan",
      bodyHtml: `
        <form id="holiday-form">
          <div class="grid-2">
            <div class="field"><label>Tanggal Mulai</label><input class="input" type="date" name="date_iso" value="${esc(todayIso())}" required /></div>
            <div class="field"><label>Tanggal Selesai (Opsional)</label><input class="input" type="date" name="end_date_iso" /></div>
          </div>
          <div class="field"><label>Nama Hari Libur / Agenda</label><input class="input" name="title" required placeholder="cth: Libur Awal Ramadhan / PTS Semester 1" /></div>
          <div class="field"><label>Kategori</label>
            <select class="select" name="category_code">
              ${Object.entries(CALENDAR_CATEGORIES).map(([k, v]) => `<option value="${k}">${esc(v.label)}</option>`).join("")}
            </select>
          </div>
          <div class="field"><label>Catatan (Opsional)</label><input class="input" name="notes" placeholder="Keterangan tambahan..." /></div>
          <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;">
            <input type="checkbox" name="is_holiday" checked /> Tandai sebagai Hari Libur (jeda pengingat jadwal di Android)
          </label>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="holiday-form" class="btn btn-primary">☁ Simpan ke Cloud</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("holiday-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const payload = {
            id: generateUuid(),
            owner_user_id: state.user.id,
            date_iso: String(fd.get("date_iso") || todayIso()),
            end_date_iso: String(fd.get("end_date_iso") || "").trim(),
            title: String(fd.get("title") || "").trim(),
            category_code: String(fd.get("category_code") || "LIBUR_NASIONAL"),
            is_holiday: fd.get("is_holiday") === "on",
            notes: String(fd.get("notes") || "").trim(),
            created_at_ms: Date.now()
          };
          try {
            await sb.upsert("dsaku_calendar_events", payload);
            showToast("Agenda Kalender Pendidikan tersimpan ke Cloud Supabase!", "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(`Gagal simpan ke cloud (pastikan sudah jalankan Skrip SQL 16 Tabel di Profil): ${err.message}`, "error");
          }
        });
      }
    });
  });

  document.querySelectorAll("[data-del-holiday]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus agenda/hari libur ini dari cloud?")) return;
      try {
        await sb.deleteEq("dsaku_calendar_events", "id", btn.dataset.delHoliday);
        showToast("Agenda dihapus dari cloud.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}

/* ==========================================================================
   6. JURNAL MENGAJAR
   ========================================================================== */
export function renderJurnalView(state) {
  const ordered = [...state.journals].sort((a, b) => String(b.date_iso).localeCompare(String(a.date_iso)));
  return `
    <div class="stack">
      <div class="toolbar no-print">
        <div>
          <h3 style="margin:0;">Jurnal Mengajar (${ordered.length} catatan)</h3>
          <div class="muted">Catat materi, kegiatan, dan refleksi kelas lalu cetak A4 atau ekspor Excel/CSV.</div>
        </div>
        <div class="toolbar-group">
          <button class="btn btn-outline" id="btn-export-jurnal">⬇ Ekspor CSV</button>
          <button class="btn btn-outline" id="btn-print-jurnal">🖨 Cetak A4</button>
          <button class="btn btn-primary" id="btn-add-jurnal">+ Catat Jurnal</button>
        </div>
      </div>

      ${ordered.length === 0
        ? `<div class="card empty-box">Belum ada jurnal mengajar.</div>`
        : `<div class="slim-list">
            ${ordered.map((j) => {
              const parts = String(j.date_iso || "").split("-");
              const shortDate = parts.length === 3 ? `${parts[2]}/${parts[1]}` : (j.date_iso || "-");
              return `
                <div class="slim-row wrap-mobile">
                  <div class="slim-row-badge badge-teal">
                    <span>${esc(shortDate)}</span>
                    <small>${esc(String(j.lesson_period || "JP").replace("Jam ke ", "JP ").slice(0, 7))}</small>
                  </div>
                  <div class="slim-row-body">
                    <div class="slim-row-title">
                      <span>${esc(j.subject)} • Kls ${esc(j.classroom_name)}</span>
                      <span class="pill pill-teal">H:${j.present_count}</span>
                      ${Number(j.absent_count) > 0 ? `<span class="pill pill-rose">TH:${j.absent_count}</span>` : ""}
                    </div>
                    <div class="slim-row-sub">
                      <strong>${esc(j.topic)}</strong>${j.learning_activities ? ` — ${esc(j.learning_activities)}` : ""}${j.reflection ? ` • <em>Refleksi: ${esc(j.reflection)}</em>` : ""}
                    </div>
                  </div>
                  <div class="slim-row-actions no-print">
                    <button class="btn btn-danger btn-sm" data-del-jurnal="${esc(j.id)}">Hapus</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>`
      }
      ${renderPrintSignatureBlock(state.user, getLocalProfileExtras(state.user.id))}
    </div>
  `;
}

export function bindJurnalEvents(state, actions) {
  document.getElementById("btn-print-jurnal")?.addEventListener("click", () => window.print());
  document.getElementById("btn-export-jurnal")?.addEventListener("click", () => {
    downloadCsv(
      "Jurnal_Mengajar_DSakuGuru",
      ["Tanggal", "Jam Ke", "Kelas", "Mapel", "Topik", "Kegiatan", "Refleksi", "Tindak Lanjut", "Hadir", "Tidak Hadir"],
      state.journals.map((j) => [j.date_iso, j.lesson_period, j.classroom_name, j.subject, j.topic, j.learning_activities, j.reflection, j.follow_up, j.present_count, j.absent_count])
    );
  });
  document.getElementById("btn-add-jurnal")?.addEventListener("click", () => {
    openModal({
      title: "Catat Jurnal Mengajar",
      bodyHtml: `
        <form id="jurnal-form">
          <div class="grid-2">
            <div class="field"><label>Tanggal</label><input class="input" type="date" name="date_iso" value="${esc(state.attendanceDate)}" required /></div>
            <div class="field"><label>Kelas</label>
              <select class="select" name="classroom_id">
                ${state.classrooms.length
                  ? state.classrooms.map((c) => `<option value="${esc(c.id)}">Kelas ${esc(c.name)}</option>`).join("")
                  : `<option value="umum">Umum</option>`}
              </select>
            </div>
          </div>
          <div class="grid-2">
            <div class="field"><label>Mata Pelajaran</label><input class="input" name="subject" required placeholder="Matematika" /></div>
            <div class="field"><label>Jam Pelajaran</label><input class="input" name="lesson_period" value="Jam ke 1-2" /></div>
          </div>
          <div class="field"><label>Materi / Topik</label><input class="input" name="topic" required /></div>
          <div class="field"><label>Kegiatan Pembelajaran</label><textarea class="textarea" name="learning_activities"></textarea></div>
          <div class="field"><label>Refleksi & Tindak Lanjut</label><textarea class="textarea" name="reflection"></textarea></div>
          <div class="grid-2">
            <div class="field"><label>Jumlah Hadir</label><input class="input" type="number" name="present_count" value="25" min="0" /></div>
            <div class="field"><label>Jumlah Tidak Hadir</label><input class="input" type="number" name="absent_count" value="0" min="0" /></div>
          </div>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="jurnal-form" class="btn btn-primary">Simpan Jurnal</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("jurnal-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const cid = String(fd.get("classroom_id") || "");
          const roomObj = state.classrooms.find((c) => c.id === cid);
          const payload = {
            id: generateUuid(),
            owner_user_id: state.user.id,
            classroom_id: cid,
            classroom_name: roomObj?.name || "Umum",
            date_iso: String(fd.get("date_iso") || state.attendanceDate),
            lesson_period: String(fd.get("lesson_period") || "Jam ke 1-2").trim(),
            subject: String(fd.get("subject") || "").trim(),
            topic: String(fd.get("topic") || "").trim(),
            learning_activities: String(fd.get("learning_activities") || "").trim(),
            reflection: String(fd.get("reflection") || "").trim(),
            follow_up: "",
            present_count: Number(fd.get("present_count") || 0),
            absent_count: Number(fd.get("absent_count") || 0),
            created_at_ms: Date.now()
          };
          try {
            await sb.upsert("dsaku_journals", payload);
            showToast("Jurnal mengajar disimpan.", "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  });
  document.querySelectorAll("[data-del-jurnal]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus catatan jurnal ini?")) return;
      try {
        await sb.deleteEq("dsaku_journals", "id", btn.dataset.delJurnal);
        showToast("Jurnal dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}

/* ==========================================================================
   7. PENILAIAN & RAPOR — 3 Sub-Tab Android:
      Formatif (KKTP) + Sumatif + Deskripsi Rapor Otomatis
   ========================================================================== */
export function renderPenilaianView(state) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const classFormatives = state.formativeAssessments.filter((a) => a.classroom_id === activeClassId);
  const classSummatives = state.summativeAssessments.filter((a) => a.classroom_id === activeClassId);
  const tab = state.penilaianTab || "sumatif";
  const activeFormId = state.selectedFormativeId && classFormatives.some((f) => f.id === state.selectedFormativeId)
    ? state.selectedFormativeId
    : (classFormatives[0]?.id || "");
  const activeFormative = classFormatives.find((f) => f.id === activeFormId);

  return `
    <div class="stack">
      <div class="row-between no-print">
        <div class="subtab-bar">
          <button class="subtab-btn ${tab === "formatif" ? "active" : ""}" data-penilaian-tab="formatif">🎯 Formatif KKTP (${classFormatives.length})</button>
          <button class="subtab-btn ${tab === "sumatif" ? "active" : ""}" data-penilaian-tab="sumatif">📊 Asesmen Sumatif (${classSummatives.length})</button>
          <button class="subtab-btn ${tab === "rapor" ? "active" : ""}" data-penilaian-tab="rapor">📝 Deskripsi Rapor</button>
        </div>
        <div class="chip-bar">
          ${state.classrooms.map((c) => `
            <button class="chip ${c.id === activeClassId ? "active" : ""}" data-select-class="${esc(c.id)}">Kelas ${esc(c.name)}</button>
          `).join("")}
        </div>
      </div>

      ${tab === "formatif" ? `
        <div class="toolbar no-print">
          <div class="chip-bar">
            ${classFormatives.map((f) => `
              <button class="chip ${f.id === activeFormId ? "active" : ""}" data-select-formative="${esc(f.id)}">${esc(f.title)} (${esc(f.subject)})</button>
            `).join("")}
          </div>
          <div class="toolbar-group">
            ${activeFormative ? `<button class="btn btn-danger btn-sm" id="btn-del-formatif">Hapus Formatif</button>` : ""}
            <button class="btn btn-primary" id="btn-add-formatif" ${!activeClassId ? "disabled" : ""}>+ Buat Formatif KKTP</button>
          </div>
        </div>

        ${!classStudents.length
          ? `<div class="card empty-box">Pilih kelas yang memiliki daftar siswa terlebih dahulu.</div>`
          : !activeFormative
            ? `<div class="card empty-box">Belum ada asesmen formatif KKTP di kelas ini. Klik <strong>+ Buat Formatif KKTP</strong>.</div>`
            : `
              <div class="card-soft row-between">
                <div>
                  <strong style="font-size:14px;">${esc(activeFormative.title)} — ${esc(activeFormative.subject)}</strong>
                  <div class="muted">TP: ${esc(activeFormative.learning_objective || "-")} • ${esc(activeFormative.date_iso)}</div>
                </div>
                <div class="toolbar-group">
                  <span class="pill pill-rose">BB</span>
                  <span class="pill pill-amber">MB</span>
                  <span class="pill pill-blue">BSH</span>
                  <span class="pill pill-teal">SB</span>
                </div>
              </div>
              <div class="slim-list">
                ${classStudents.map((stu, i) => {
                  const entry = state.formativeEntries.find((e) => e.assessment_id === activeFormative.id && e.student_id === stu.id);
                  const lv = entry?.level_code || "";
                  return `
                    <div class="slim-row wrap-mobile">
                      <div class="slim-row-body">
                        <div class="slim-row-title">${i + 1}. ${esc(stu.full_name)}</div>
                        <div class="slim-row-sub">${lv ? `Capaian: ${esc(lv)}` : "Pilih level KKTP"}</div>
                      </div>
                      <div class="slim-row-actions">
                        <div class="att-group">
                          ${KKTP_LEVELS.map((k) => `
                            <button class="kktp-btn ${lv === k.code ? "active-" + k.code : ""}"
                              title="${esc(k.full)}"
                              data-form-aid="${esc(activeFormative.id)}"
                              data-form-sid="${esc(stu.id)}"
                              data-form-lv="${esc(k.code)}"
                              data-form-eid="${esc(entry?.id || "")}">${k.label}</button>
                          `).join("")}
                        </div>
                        <input class="input slim-note-input" placeholder="Catatan umpan balik..."
                          value="${esc(entry?.feedback_note || "")}"
                          data-form-note-aid="${esc(activeFormative.id)}"
                          data-form-note-sid="${esc(stu.id)}"
                          data-form-note-eid="${esc(entry?.id || "")}" />
                      </div>
                    </div>
                  `;
                }).join("")}
              </div>
            `
        }
      ` : tab === "sumatif" ? `
        <div class="toolbar no-print">
          <div class="muted">Isi nilai di baris siswa untuk langsung tersimpan otomatis ke cloud.</div>
          <div class="toolbar-group">
            <button class="btn btn-outline" id="btn-export-rapor" ${!classStudents.length ? "disabled" : ""}>⬇ Ekspor CSV</button>
            <button class="btn btn-outline" id="btn-print-nilai">🖨 Cetak A4</button>
            <button class="btn btn-primary" id="btn-add-sumatif" ${!activeClassId ? "disabled" : ""}>+ Buat Sumatif</button>
          </div>
        </div>

        ${classSummatives.length > 0 ? `
          <div class="chip-bar no-print">
            ${classSummatives.map((a) => `
              <span class="pill pill-primary" style="gap:6px;padding:5px 8px 5px 10px;">
                <span>${esc(a.title)} • ${esc(a.subject)} (KKTP ${a.kktp_threshold})</span>
                <button class="btn btn-danger btn-sm" style="min-height:24px;padding:1px 7px;font-size:10.5px;" data-del-sumatif="${esc(a.id)}">✕</button>
              </span>
            `).join("")}
          </div>
        ` : ""}

        ${!classStudents.length
          ? `<div class="card empty-box">Pilih kelas yang memiliki daftar siswa untuk melihat dan mengisi nilai.</div>`
          : classSummatives.length === 0
            ? `<div class="card empty-box">Belum ada asesmen sumatif di kelas ini. Klik <strong>+ Buat Sumatif</strong>.</div>`
            : `<div class="slim-list">
                ${classStudents.map((stu, i) => {
                  const scores = classSummatives.map((a) => ({
                    assessment: a,
                    entry: state.summativeEntries.find((e) => e.assessment_id === a.id && e.student_id === stu.id)
                  }));
                  const filled = scores.filter((x) => x.entry !== undefined);
                  const avg = filled.length ? Math.round(filled.reduce((acc, x) => acc + Number(x.entry.score), 0) / filled.length) : null;
                  const kktp = classSummatives[0]?.kktp_threshold || 75;
                  return `
                    <div class="slim-row-block">
                      <div class="row-between">
                        <div class="slim-row-title">${i + 1}. ${esc(stu.full_name)}</div>
                        ${avg !== null
                          ? `<span class="pill ${avg >= kktp ? "pill-green" : "pill-amber"}">Rata: ${avg} ${avg >= kktp ? "• Tuntas" : "• Bimbingan"}</span>`
                          : `<span class="pill pill-primary">Belum Dinilai</span>`}
                      </div>
                      <div class="slim-score-grid">
                        ${scores.map(({ assessment, entry }) => `
                          <label class="slim-score-chip">
                            <span>${esc(assessment.title)}</span>
                            <input type="number" min="0" max="100" class="input"
                              value="${entry ? esc(entry.score) : ""}" placeholder="-"
                              data-score-aid="${esc(assessment.id)}"
                              data-score-sid="${esc(stu.id)}"
                              data-score-eid="${esc(entry?.id || "")}" />
                          </label>
                        `).join("")}
                      </div>
                    </div>
                  `;
                }).join("")}
              </div>`
        }
      ` : `
        <div class="toolbar no-print">
          <div>
            <strong>Deskripsi Rapor Kurikulum Merdeka Otomatis</strong>
            <div class="muted">Disusun otomatis dari nilai sumatif, siap salin ke e-Rapor atau kirim ke WA Ortu.</div>
          </div>
          <div class="toolbar-group">
            <button class="btn btn-outline" id="btn-export-rapor" ${!classStudents.length ? "disabled" : ""}>⬇ Ekspor CSV</button>
            <button class="btn btn-outline" id="btn-print-nilai">🖨 Cetak A4</button>
          </div>
        </div>

        ${!classStudents.length || !classSummatives.length
          ? `<div class="card empty-box">Isi minimal satu Asesmen Sumatif terlebih dahulu untuk menyusun Deskripsi Rapor otomatis.</div>`
          : `<div class="slim-list">
              ${classStudents.map((stu, i) => {
                const filled = classSummatives
                  .map((a) => state.summativeEntries.find((e) => e.assessment_id === a.id && e.student_id === stu.id))
                  .filter(Boolean);
                const avg = filled.length ? Math.round(filled.reduce((acc, e) => acc + Number(e.score), 0) / filled.length) : null;
                const subject = classSummatives[0]?.subject || "Mata Pelajaran";
                const kktp = classSummatives[0]?.kktp_threshold || 75;
                const narrative = avg !== null ? buildRaporNarrative(stu.full_name, subject, avg, kktp) : "Belum ada nilai sumatif tercatat.";
                const phone = normalizePhoneId(stu.parent_phone);
                const waText = `Assalamu'alaikum Bapak/Ibu orang tua *${stu.full_name}*.\n\n*Laporan Capaian ${subject}:*\nNilai Rata-rata: *${avg ?? "-"}*\nDeskripsi: ${narrative}\n\nHormat kami, ${state.user.full_name}.`;
                const waUrl = phone ? `https://wa.me/${phone}?text=${encodeURIComponent(waText)}` : null;
                return `
                  <div class="slim-row-block">
                    <div class="row-between">
                      <div class="slim-row-title">
                        <span>${i + 1}. ${esc(stu.full_name)}</span>
                        ${avg !== null ? `<span class="pill ${avg >= kktp ? "pill-green" : "pill-amber"}">${avg}</span>` : `<span class="pill pill-primary">-</span>`}
                      </div>
                      ${avg !== null ? `
                        <div class="slim-row-actions no-print">
                          <button class="btn btn-outline btn-sm" data-copy-rapor="${esc(narrative)}">📋 Salin</button>
                          ${waUrl ? `<a class="btn btn-success btn-sm" href="${esc(waUrl)}" target="_blank" rel="noopener">💬 WA</a>` : ""}
                        </div>
                      ` : ""}
                    </div>
                    <div class="slim-row-sub" style="color:var(--text);font-size:12.5px;line-height:1.5;">${esc(narrative)}</div>
                  </div>
                `;
              }).join("")}
            </div>`
        }
      `}
      ${renderPrintSignatureBlock(state.user, getLocalProfileExtras(state.user.id))}
    </div>
  `;
}

export function bindPenilaianEvents(state, actions) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const activeClass = state.classrooms.find((c) => c.id === activeClassId);
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const classSummatives = state.summativeAssessments.filter((a) => a.classroom_id === activeClassId);

  document.querySelectorAll("[data-penilaian-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.penilaianTab = btn.dataset.penilaianTab;
      actions.render();
    });
  });
  document.querySelectorAll("[data-select-class]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedClassId = btn.dataset.selectClass;
      actions.render();
    });
  });
  document.querySelectorAll("[data-select-formative]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedFormativeId = btn.dataset.selectFormative;
      actions.render();
    });
  });
  document.getElementById("btn-print-nilai")?.addEventListener("click", () => window.print());

  document.querySelectorAll("[data-copy-rapor]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      await copyText(btn.dataset.copyRapor);
      showToast("Deskripsi rapor disalin!", "success");
    });
  });

  // Formative KKTP toggle
  document.querySelectorAll("[data-form-aid]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const aid = btn.dataset.formAid;
      const sid = btn.dataset.formSid;
      const lv = btn.dataset.formLv;
      const existing = state.formativeEntries.find((e) => e.assessment_id === aid && e.student_id === sid);
      const payload = {
        id: existing?.id || `${aid}_${sid}`,
        assessment_id: aid,
        student_id: sid,
        level_code: lv,
        optional_score: existing?.optional_score ?? null,
        feedback_note: existing?.feedback_note || "",
        updated_at_ms: Date.now()
      };
      try {
        await sb.upsert("dsaku_formative_entries", payload);
        const idx = state.formativeEntries.findIndex((e) => e.id === payload.id);
        if (idx >= 0) state.formativeEntries[idx] = payload;
        else state.formativeEntries.push(payload);
        actions.render();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  // Formative Feedback Note blur/change
  document.querySelectorAll("[data-form-note-aid]").forEach((inp) => {
    inp.addEventListener("change", async () => {
      const aid = inp.dataset.formNoteAid;
      const sid = inp.dataset.formNoteSid;
      const existing = state.formativeEntries.find((e) => e.assessment_id === aid && e.student_id === sid);
      const payload = {
        id: existing?.id || `${aid}_${sid}`,
        assessment_id: aid,
        student_id: sid,
        level_code: existing?.level_code || "BSH",
        optional_score: existing?.optional_score ?? null,
        feedback_note: inp.value.trim(),
        updated_at_ms: Date.now()
      };
      try {
        await sb.upsert("dsaku_formative_entries", payload);
        const idx = state.formativeEntries.findIndex((e) => e.id === payload.id);
        if (idx >= 0) state.formativeEntries[idx] = payload;
        else state.formativeEntries.push(payload);
        showToast("Catatan formatif tersimpan.", "success");
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  document.getElementById("btn-add-formatif")?.addEventListener("click", () => {
    openModal({
      title: `Buat Asesmen Formatif KKTP (Kelas ${activeClass?.name || ""})`,
      bodyHtml: `
        <form id="formatif-form">
          <div class="field"><label>Judul Asesmen Formatif</label><input class="input" name="title" required placeholder="cth: Observasi Diskusi Bab 2" /></div>
          <div class="grid-2">
            <div class="field"><label>Mata Pelajaran</label><input class="input" name="subject" required value="${esc(activeClass?.subject_focus || "")}" /></div>
            <div class="field"><label>Tanggal</label><input class="input" type="date" name="date_iso" value="${esc(state.attendanceDate)}" /></div>
          </div>
          <div class="field"><label>Tujuan Pembelajaran (TP)</label><textarea class="textarea" name="learning_objective" placeholder="Peserta didik mampu..."></textarea></div>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="formatif-form" class="btn btn-primary">Simpan Formatif</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("formatif-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const id = generateUuid();
          const payload = {
            id,
            owner_user_id: state.user.id,
            classroom_id: activeClassId,
            classroom_name: activeClass?.name || "",
            subject: String(fd.get("subject") || "").trim(),
            title: String(fd.get("title") || "").trim(),
            learning_objective: String(fd.get("learning_objective") || "-").trim() || "-",
            mode_code: "RUBRIK_KKTP",
            date_iso: String(fd.get("date_iso") || state.attendanceDate),
            created_at_ms: Date.now()
          };
          try {
            await sb.upsert("dsaku_formative_assessments", payload);
            state.selectedFormativeId = id;
            showToast("Asesmen formatif KKTP dibuat.", "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  });

  document.getElementById("btn-del-formatif")?.addEventListener("click", async () => {
    const classFormatives = state.formativeAssessments.filter((a) => a.classroom_id === activeClassId);
    const id = state.selectedFormativeId || classFormatives[0]?.id;
    if (!id || !confirm("Hapus asesmen formatif ini?")) return;
    try {
      await sb.deleteEq("dsaku_formative_assessments", "id", id);
      showToast("Asesmen formatif dihapus.", "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  // Summative score input
  document.querySelectorAll("[data-score-aid]").forEach((inp) => {
    inp.addEventListener("change", async () => {
      const val = Math.max(0, Math.min(100, parseInt(inp.value, 10) || 0));
      inp.value = String(val);
      const aid = inp.dataset.scoreAid;
      const sid = inp.dataset.scoreSid;
      const eid = inp.dataset.scoreEid || `${aid}_${sid}`;
      const payload = {
        id: eid,
        assessment_id: aid,
        student_id: sid,
        score: val,
        description_note: "",
        updated_at_ms: Date.now()
      };
      try {
        await sb.upsert("dsaku_summative_entries", payload);
        const idx = state.summativeEntries.findIndex((e) => e.id === payload.id);
        if (idx >= 0) state.summativeEntries[idx] = payload;
        else state.summativeEntries.push(payload);
        showToast("Nilai tersimpan ke Supabase.", "success");
        actions.render();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  document.querySelectorAll("[data-del-sumatif]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus asesmen sumatif ini?")) return;
      try {
        await sb.deleteEq("dsaku_summative_assessments", "id", btn.dataset.delSumatif);
        showToast("Asesmen sumatif dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  document.getElementById("btn-export-rapor")?.addEventListener("click", () => {
    const headers = ["No", "Nama Siswa", ...classSummatives.map((a) => a.title), "Rata-rata", "Deskripsi Rapor"];
    const rows = classStudents.map((stu, i) => {
      const vals = classSummatives.map((a) => state.summativeEntries.find((e) => e.assessment_id === a.id && e.student_id === stu.id)?.score ?? "");
      const nums = vals.filter((v) => v !== "").map(Number);
      const avg = nums.length ? Math.round(nums.reduce((a, b) => a + b, 0) / nums.length) : "";
      const nar = avg !== "" ? buildRaporNarrative(stu.full_name, classSummatives[0]?.subject, avg, classSummatives[0]?.kktp_threshold || 75) : "";
      return [i + 1, stu.full_name, ...vals, avg, nar];
    });
    downloadCsv(`Nilai_Rapor_Kelas_${activeClass?.name || ""}`, headers, rows);
  });

  document.getElementById("btn-add-sumatif")?.addEventListener("click", () => {
    openModal({
      title: `Buat Asesmen Sumatif (Kelas ${activeClass?.name || ""})`,
      bodyHtml: `
        <form id="sumatif-form">
          <div class="field"><label>Judul Asesmen (cth: Sumatif Bab 1 / STS)</label><input class="input" name="title" required /></div>
          <div class="grid-2">
            <div class="field"><label>Mata Pelajaran</label><input class="input" name="subject" required value="${esc(activeClass?.subject_focus || "")}" /></div>
            <div class="field"><label>KKTP (Nilai Ketuntasan)</label><input class="input" type="number" name="kktp_threshold" value="75" min="1" max="100" /></div>
          </div>
          <div class="field"><label>Tanggal</label><input class="input" type="date" name="date_iso" value="${esc(state.attendanceDate)}" /></div>
        </form>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="sumatif-form" class="btn btn-primary">Simpan Asesmen</button>`,
      onMount: ({ close }) => {
        document.getElementById("m-cancel")?.addEventListener("click", close);
        document.getElementById("sumatif-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          const payload = {
            id: generateUuid(),
            owner_user_id: state.user.id,
            classroom_id: activeClassId,
            classroom_name: activeClass?.name || "",
            subject: String(fd.get("subject") || "").trim(),
            title: String(fd.get("title") || "").trim(),
            category_code: "LINGKUP_MATERI",
            kktp_threshold: Number(fd.get("kktp_threshold") || 75),
            weight_percent: 100,
            date_iso: String(fd.get("date_iso") || state.attendanceDate),
            created_at_ms: Date.now()
          };
          try {
            await sb.upsert("dsaku_summative_assessments", payload);
            showToast("Asesmen sumatif dibuat.", "success");
            close();
            await actions.refreshAll();
          } catch (err) {
            showToast(err.message, "error");
          }
        });
      }
    });
  });
}

/* ==========================================================================
   8. ARSIP PERANGKAT AJAR — Filter Chip per Jenis Dokumen (Matching Android)
   ========================================================================== */
export function renderArsipView(state) {
  const q = (state.docSearch || "").toLowerCase();
  const activeType = state.docTypeFilter || "ALL";
  const featureTypes = Array.from(new Set(state.documents.map((d) => d.feature_code).filter(Boolean)));
  const filtered = state.documents.filter((d) => {
    if (activeType !== "ALL" && d.feature_code !== activeType) return false;
    if (!q) return true;
    return `${d.judul} ${d.mapel} ${d.kelas} ${d.topik} ${d.feature_code}`.toLowerCase().includes(q);
  });

  return `
    <div class="stack">
      <div class="toolbar">
        <div>
          <h3 style="margin:0;">Arsip Perangkat Ajar (${filtered.length})</h3>
          <div class="muted">Dokumen RPP, Modul Ajar, ATP, LKPD & Soal yang Anda buat lewat Asisten AI di Web Laptop & HP Android siap dibaca, dicetak A4, atau diunduh Word (.doc).</div>
        </div>
        <div class="toolbar-group">
          <input class="input search-input" id="arsip-search" placeholder="Cari judul / mapel / kelas..." value="${esc(state.docSearch || "")}" />
          <button class="btn btn-primary" data-nav="asisten_ai">✨ Buat Baru (AI)</button>
        </div>
      </div>

      ${featureTypes.length > 0 ? `
        <div class="chip-bar">
          <button class="chip ${activeType === "ALL" ? "active" : ""}" data-doc-type="ALL">Semua (${state.documents.length})</button>
          ${featureTypes.map((ft) => `
            <button class="chip ${activeType === ft ? "active" : ""}" data-doc-type="${esc(ft)}">${esc(ft)}</button>
          `).join("")}
        </div>
      ` : ""}

      ${filtered.length === 0
        ? `<div class="card empty-box">Belum ada dokumen perangkat ajar yang cocok di cloud Supabase.</div>`
        : `<div class="grid-2">
            ${filtered.map((d) => `
              <div class="card stack" style="gap:8px;">
                <div class="row-between">
                  <span class="pill pill-primary">${esc(d.feature_code)}</span>
                  <span class="muted" style="font-size:11.5px;">${esc(formatShortDate(d.created_at_ms))}</span>
                </div>
                <strong style="font-size:15.5px;">${esc(d.judul)}</strong>
                <div class="muted">${esc(d.mapel)} • Kelas ${esc(d.kelas)} (${esc(d.fase)}) • ${esc(d.semester)}</div>
                <div class="toolbar-group" style="margin-top:4px;">
                  <button class="btn btn-primary btn-sm" data-view-doc="${esc(d.id)}">👁 Baca & Cetak</button>
                  <button class="btn btn-outline btn-sm" data-word-doc="${esc(d.id)}">📄 Unduh Word</button>
                  <button class="btn btn-danger btn-sm" data-del-doc="${esc(d.id)}">Hapus</button>
                </div>
              </div>
            `).join("")}
          </div>`
      }
    </div>
  `;
}

export function bindArsipEvents(state, actions) {
  document.getElementById("arsip-search")?.addEventListener("input", (e) => {
    state.docSearch = e.target.value;
    actions.render();
  });
  document.querySelectorAll("[data-doc-type]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.docTypeFilter = btn.dataset.docType;
      actions.render();
    });
  });
  document.querySelectorAll("[data-word-doc]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = state.documents.find((d) => d.id === btn.dataset.wordDoc);
      if (doc) {
        downloadWordDoc(doc.judul, doc.judul, doc.konten, {
          bodyHtml: markdownToHtml(doc.konten),
          meta: doc,
          user: state.user,
          extras: getLocalProfileExtras(state.user.id)
        });
      }
    });
  });
  document.querySelectorAll("[data-view-doc]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = state.documents.find((d) => d.id === btn.dataset.viewDoc);
      if (!doc) return;
      const renderedHtml = markdownToHtml(doc.konten);
      openModal({
        title: doc.judul,
        bodyHtml: `
          <div class="muted" style="margin-bottom:10px;">
            ${esc(doc.mapel)} • ${esc(doc.kelas)} • ${esc(doc.nama_guru)} (${esc(doc.nama_sekolah)})
          </div>
          <div class="md-doc-preview" style="max-height:56vh;">${renderedHtml}</div>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="doc-copy">📋 Salin Teks</button>
          <button type="button" class="btn btn-outline" id="doc-print">🖨 Cetak A4</button>
          <button type="button" class="btn btn-primary" id="doc-word">📄 Unduh Word (.doc)</button>
        `,
        onMount: () => {
          document.getElementById("doc-copy")?.addEventListener("click", async () => {
            await copyText(doc.konten);
            showToast("Isi dokumen disalin!", "success");
          });
          document.getElementById("doc-print")?.addEventListener("click", () => {
            printOfficialDocA4({
              title: doc.judul,
              bodyHtml: renderedHtml,
              meta: doc,
              user: state.user,
              extras: getLocalProfileExtras(state.user.id)
            });
          });
          document.getElementById("doc-word")?.addEventListener("click", () => {
            downloadWordDoc(doc.judul, doc.judul, doc.konten, {
              bodyHtml: renderedHtml,
              meta: doc,
              user: state.user,
              extras: getLocalProfileExtras(state.user.id)
            });
          });
        }
      });
    });
  });
  document.querySelectorAll("[data-del-doc]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus dokumen arsip ini dari cloud?")) return;
      try {
        await sb.deleteEq("perangkat_ajar", "id", btn.dataset.delDoc);
        showToast("Dokumen dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}
