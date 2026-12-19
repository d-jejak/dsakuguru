import { generateUuid, hashPassword, verifyPassword } from "./crypto.js";
import { esc, formatShortDate, openModal, showToast, todayIso } from "./helpers.js";
import { getSupabaseConfig, saveSupabaseConfigOverride, sb } from "./supabase.js";
import {
  bindArsipEvents,
  bindJadwalEvents,
  bindJurnalEvents,
  bindKelasEvents,
  bindPenilaianEvents,
  bindPresensiEvents,
  bindSiswaEvents,
  renderArsipView,
  renderDashboardView,
  renderJadwalView,
  renderJurnalView,
  renderKelasView,
  renderPenilaianView,
  renderPresensiView,
  renderSiswaView
} from "./views-guru.js";
import {
  bindAdminMessagesEvents,
  bindAdminUsersEvents,
  renderAdminMessagesView,
  renderAdminUsersView
} from "./views-admin.js";

const LS_SESSION_KEY = "dsaku_web_session_user";
const LS_THEME_KEY = "dsaku_web_theme";

const state = {
  user: null,
  authTab: "login",
  activePage: "dashboard",
  loading: false,
  menuOpen: false,
  sidebarOpen: false,
  selectedClassId: null,
  attendanceDate: todayIso(),
  studentSearch: "",
  docSearch: "",
  userSearch: "",
  classrooms: [],
  students: [],
  schedules: [],
  attendance: [],
  journals: [],
  summativeAssessments: [],
  summativeEntries: [],
  documents: [],
  announcements: [],
  allUsers: [],
  appSettings: []
};

function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  localStorage.setItem(LS_THEME_KEY, theme);
}

function toggleTheme() {
  const curr = document.documentElement.getAttribute("data-theme") || "light";
  applyTheme(curr === "dark" ? "light" : "dark");
  render();
}

function openSupabaseConfigModal() {
  const cfg = getSupabaseConfig();
  openModal({
    title: "Pengaturan Koneksi Supabase",
    bodyHtml: `
      <form id="sb-cfg-form">
        <p class="muted" style="margin-top:0;">
          Masukkan <strong>SUPABASE_URL</strong> dan <strong>SUPABASE_ANON_KEY</strong> (Publishable/Anon key) yang sama dengan aplikasi Android Anda.
        </p>
        <div class="field">
          <label>Supabase Project URL</label>
          <input class="input" name="url" placeholder="https://xxxxx.supabase.co" value="${esc(cfg.url)}" required />
        </div>
        <div class="field">
          <label>Supabase Anon / Publishable Key</label>
          <input class="input" name="key" placeholder="sb_publishable_... atau eyJ..." value="${esc(cfg.anonKey)}" required />
        </div>
      </form>
    `,
    footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="sb-cfg-form" class="btn btn-primary">Simpan Koneksi</button>`,
    onMount: ({ close }) => {
      document.getElementById("m-cancel")?.addEventListener("click", close);
      document.getElementById("sb-cfg-form")?.addEventListener("submit", (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        saveSupabaseConfigOverride(fd.get("url"), fd.get("key"));
        showToast("Koneksi Supabase disimpan!", "success");
        close();
        render();
      });
    }
  });
}

async function refreshAll() {
  if (!state.user) return;
  state.loading = true;
  render();
  try {
    const uid = state.user.id;
    const isAdmin = state.user.role_code === "ADMIN";
    const ownerFilter = isAdmin ? {} : { owner_user_id: `eq.${uid}` };

    const [classrooms, schedules, journals, summatives, documents, announcements, allUsers, settings] =
      await Promise.all([
        sb.select("dsaku_classrooms", { ...ownerFilter, order: "created_at_ms.desc" }),
        sb.select("dsaku_schedules", { ...ownerFilter, order: "day_order.asc" }),
        sb.select("dsaku_journals", { ...ownerFilter, order: "date_iso.desc" }),
        sb.select("dsaku_summative_assessments", { ...ownerFilter, order: "created_at_ms.desc" }),
        sb.select("perangkat_ajar", { order: "created_at_ms.desc", limit: 150 }),
        sb.select("dsaku_announcements", { order: "pinned.desc,created_at_ms.desc", limit: 60 }),
        isAdmin ? sb.select("dsaku_users", { order: "created_at_ms.desc" }) : Promise.resolve([]),
        sb.select("dsaku_app_settings")
      ]);

    state.classrooms = Array.isArray(classrooms) ? classrooms : [];
    state.schedules = Array.isArray(schedules) ? schedules : [];
    state.journals = Array.isArray(journals) ? journals : [];
    state.summativeAssessments = Array.isArray(summatives) ? summatives : [];
    state.documents = Array.isArray(documents) ? documents : [];
    state.announcements = Array.isArray(announcements) ? announcements : [];
    state.allUsers = Array.isArray(allUsers) ? allUsers : [];
    state.appSettings = Array.isArray(settings) ? settings : [];

    const classIds = state.classrooms.map((c) => c.id);
    if (!state.selectedClassId || !classIds.includes(state.selectedClassId)) {
      state.selectedClassId = classIds[0] || null;
    }

    if (classIds.length > 0) {
      const inClasses = `in.(${classIds.map((id) => `"${id}"`).join(",")})`;
      const [students, attendance] = await Promise.all([
        sb.select("dsaku_students", { classroom_id: inClasses, order: "full_name.asc" }),
        sb.select("dsaku_attendance", { classroom_id: inClasses, order: "date_iso.desc", limit: 1500 })
      ]);
      state.students = Array.isArray(students) ? students : [];
      state.attendance = Array.isArray(attendance) ? attendance : [];
    } else {
      state.students = [];
      state.attendance = [];
    }

    const sumIds = state.summativeAssessments.map((a) => a.id);
    if (sumIds.length > 0) {
      const inSums = `in.(${sumIds.map((id) => `"${id}"`).join(",")})`;
      const entries = await sb.select("dsaku_summative_entries", { assessment_id: inSums });
      state.summativeEntries = Array.isArray(entries) ? entries : [];
    } else {
      state.summativeEntries = [];
    }
  } catch (err) {
    showToast(err.message || "Gagal menyinkronkan data dari Supabase.", "error");
  } finally {
    state.loading = false;
    render();
  }
}

function logout() {
  openModal({
    title: "Keluar dari Aplikasi?",
    bodyHtml: `<p class="muted" style="margin:0;">Anda akan keluar dari sesi D'SAKU GURU Web dan kembali ke halaman masuk. Semua data tetap aman di Supabase.</p>`,
    footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="button" class="btn btn-danger" id="m-logout">Keluar</button>`,
    onMount: ({ close }) => {
      document.getElementById("m-cancel")?.addEventListener("click", close);
      document.getElementById("m-logout")?.addEventListener("click", () => {
        close();
        state.user = null;
        state.menuOpen = false;
        localStorage.removeItem(LS_SESSION_KEY);
        render();
      });
    }
  });
}

function openNotificationsModal() {
  openModal({
    title: "Notifikasi & Pengumuman Sekolah",
    bodyHtml: state.announcements.length === 0
      ? `<div class="muted">Belum ada pengumuman dari Admin Sekolah.</div>`
      : `<div class="stack" style="gap:10px;">
          ${state.announcements.map((a) => `
            <div style="padding:12px;border-radius:12px;background:var(--surface-alt);">
              <div class="row-between">
                <strong>${a.pinned ? "📌 " : ""}${esc(a.title)}</strong>
                <span class="muted" style="font-size:11px;">${esc(formatShortDate(a.created_at_ms))}</span>
              </div>
              <div class="muted" style="margin-top:4px;white-space:pre-line;">${esc(a.message)}</div>
              <div class="muted" style="font-size:11px;margin-top:4px;">Pengirim: ${esc(a.author_name)}</div>
            </div>
          `).join("")}
        </div>`
  });
}

function renderAuthScreen() {
  const cfg = getSupabaseConfig();
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";

  return `
    <div class="auth-page">
      <div class="auth-card">
        <div class="row-between" style="margin-bottom:8px;">
          <span class="pill ${cfg.configured ? "pill-green" : "pill-amber"}">
            ${cfg.configured ? "● Cloud Siap" : "⚠ Koneksi Belum Diisi"}
          </span>
          <div class="toolbar-group">
            <button class="icon-btn" id="auth-theme-btn" title="Mode Siang/Malam">${isDark ? "☀" : "🌙"}</button>
            <button class="icon-btn" id="auth-sb-cfg-btn" title="Pengaturan Supabase">⚙</button>
          </div>
        </div>

        <div class="auth-brand">
          <div class="brand-logo">DG</div>
          <h1 class="brand-title-gradient">D'SAKU GURU</h1>
          <p class="brand-tagline-gradient">Semua Urusan Guru, Cukup Dari Saku • Versi Web Laptop</p>
        </div>

        <div class="auth-tabs">
          <button class="auth-tab ${state.authTab === "login" ? "active" : ""}" data-auth-tab="login">Masuk Akun</button>
          <button class="auth-tab ${state.authTab === "register" ? "active" : ""}" data-auth-tab="register">Daftar Guru</button>
        </div>

        ${state.authTab === "login" ? `
          <form id="login-form">
            <div class="field"><label>Email Terdaftar</label><input class="input" type="email" name="email" required placeholder="nama@sekolah.sch.id" /></div>
            <div class="field"><label>Kata Sandi</label><input class="input" type="password" name="password" required placeholder="••••••••" /></div>
            <button type="submit" class="btn btn-primary" style="width:100%;margin-top:6px;">Masuk ke D'SAKU GURU Web</button>
          </form>
        ` : `
          <form id="register-form">
            <div class="field"><label>Nama Lengkap & Gelar</label><input class="input" name="full_name" required placeholder="cth: Budi Santoso, S.Pd." /></div>
            <div class="field"><label>Nama Sekolah</label><input class="input" name="school_name" required placeholder="cth: SDN 01 Nusantara" /></div>
            <div class="grid-2">
              <div class="field"><label>Jenjang</label>
                <select class="select" name="jenjang_code"><option value="SD">SD / MI</option><option value="SMP">SMP / MTs</option></select>
              </div>
              <div class="field"><label>NIP (Opsional)</label><input class="input" name="nip" placeholder="-" /></div>
            </div>
            <div class="field"><label>Email</label><input class="input" type="email" name="email" required /></div>
            <div class="field"><label>Kata Sandi (min. 6 karakter)</label><input class="input" type="password" name="password" minlength="6" required /></div>
            <button type="submit" class="btn btn-primary" style="width:100%;margin-top:6px;">Daftar Akun Guru</button>
          </form>
        `}

        <p class="muted" style="text-align:center;margin-top:16px;font-size:12px;">
          Gunakan email & kata sandi yang sama dengan aplikasi Android D'SAKU GURU.
        </p>
      </div>
    </div>
  `;
}

function bindAuthEvents() {
  document.getElementById("auth-theme-btn")?.addEventListener("click", toggleTheme);
  document.getElementById("auth-sb-cfg-btn")?.addEventListener("click", openSupabaseConfigModal);
  document.querySelectorAll("[data-auth-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.authTab = btn.dataset.authTab;
      render();
    });
  });

  document.getElementById("login-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const email = String(fd.get("email") || "").trim().toLowerCase();
    const password = String(fd.get("password") || "");
    try {
      const rows = await sb.select("dsaku_users", { email: `eq.${email}`, limit: 1 });
      const found = Array.isArray(rows) ? rows[0] : null;
      if (!found) {
        showToast("Email tidak ditemukan di cloud. Pastikan sudah sinkron dari Android atau daftar akun baru.", "error");
        return;
      }
      const ok = await verifyPassword(password, found.password_hash);
      if (!ok) {
        showToast("Kata sandi salah.", "error");
        return;
      }
      if (found.status_code !== "APPROVED") {
        showToast(`Status akun Anda: ${found.status_code}. Hubungi Admin Sekolah untuk persetujuan.`, "error");
        return;
      }
      const safeUser = { ...found };
      delete safeUser.password_hash;
      state.user = safeUser;
      localStorage.setItem(LS_SESSION_KEY, JSON.stringify(safeUser));
      showToast(`Selamat datang, ${safeUser.full_name}!`, "success");
      await refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.getElementById("register-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const email = String(fd.get("email") || "").trim().toLowerCase();
    const password = String(fd.get("password") || "");
    try {
      const existing = await sb.select("dsaku_users", { email: `eq.${email}`, limit: 1 });
      if (Array.isArray(existing) && existing.length > 0) {
        showToast("Email sudah terdaftar. Silakan masuk.", "error");
        return;
      }
      const hashed = await hashPassword(password);
      await sb.upsert("dsaku_users", {
        id: generateUuid(),
        full_name: String(fd.get("full_name") || "").trim(),
        email,
        password_hash: hashed,
        nip: String(fd.get("nip") || "-").trim() || "-",
        school_name: String(fd.get("school_name") || "").trim(),
        jenjang_code: String(fd.get("jenjang_code") || "SD"),
        role_code: "GURU",
        status_code: "PENDING",
        created_at_ms: Date.now()
      });
      showToast("Pendaftaran berhasil! Tunggu persetujuan Admin Sekolah lalu masuk.", "success");
      state.authTab = "login";
      render();
    } catch (err) {
      showToast(err.message, "error");
    }
  });
}

const PAGES_META = {
  dashboard: { title: "Beranda", sub: "Ringkasan kegiatan mengajar & sinkronisasi cloud" },
  kelas: { title: "Kelola Kelas", sub: "Daftar kelas diampu & tautan Grup WA Orang Tua" },
  siswa: { title: "Data Siswa", sub: "Daftar peserta didik & kontak WhatsApp orang tua" },
  presensi: { title: "Presensi Harian", sub: "Input kehadiran, kirim ke Grup WA Kelas & cetak A4" },
  jadwal: { title: "Jadwal Mengajar", sub: "Jadwal mingguan siap cetak A4 & ekspor CSV" },
  jurnal: { title: "Jurnal Mengajar", sub: "Catatan pembelajaran harian, refleksi & cetak A4" },
  penilaian: { title: "Penilaian & Rapor", sub: "Input nilai sumatif & deskripsi rapor otomatis" },
  arsip: { title: "Arsip Perangkat Ajar", sub: "Baca, cetak, dan unduh dokumen AI dari HP Android" },
  admin_users: { title: "Kelola Akun & Kuota AI", sub: "Persetujuan guru, reset sandi & batas kuota harian" },
  admin_messages: { title: "Pesan & Pengumuman Admin", sub: "Kirim informasi ke seluruh guru sekolah" }
};

function renderAppShell() {
  const isAdmin = state.user.role_code === "ADMIN";
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";
  const meta = PAGES_META[state.activePage] || PAGES_META.dashboard;
  const pendingCount = state.allUsers.filter((u) => u.status_code === "PENDING").length;

  let pageHtml = "";
  switch (state.activePage) {
    case "kelas": pageHtml = renderKelasView(state); break;
    case "siswa": pageHtml = renderSiswaView(state); break;
    case "presensi": pageHtml = renderPresensiView(state); break;
    case "jadwal": pageHtml = renderJadwalView(state); break;
    case "jurnal": pageHtml = renderJurnalView(state); break;
    case "penilaian": pageHtml = renderPenilaianView(state); break;
    case "arsip": pageHtml = renderArsipView(state); break;
    case "admin_users": pageHtml = isAdmin ? renderAdminUsersView(state) : renderDashboardView(state); break;
    case "admin_messages": pageHtml = isAdmin ? renderAdminMessagesView(state) : renderDashboardView(state); break;
    default: pageHtml = renderDashboardView(state); break;
  }

  return `
    <div class="shell">
      <aside class="sidebar ${state.sidebarOpen ? "open" : ""}" id="sidebar">
        <div class="sidebar-brand">
          <div class="sidebar-logo">DG</div>
          <div>
            <div class="sidebar-title">D'SAKU GURU</div>
            <div class="sidebar-sub">Versi Web Laptop</div>
          </div>
        </div>

        <div class="nav-group-label">Utama</div>
        <button class="nav-item ${state.activePage === "dashboard" ? "active" : ""}" data-nav="dashboard">🏠 Beranda</button>
        <button class="nav-item ${state.activePage === "kelas" ? "active" : ""}" data-nav="kelas">🏫 Kelola Kelas</button>
        <button class="nav-item ${state.activePage === "siswa" ? "active" : ""}" data-nav="siswa">👥 Data Siswa</button>
        <button class="nav-item ${state.activePage === "presensi" ? "active" : ""}" data-nav="presensi">✓ Presensi & Grup WA</button>
        <button class="nav-item ${state.activePage === "jadwal" ? "active" : ""}" data-nav="jadwal">📅 Jadwal Mengajar</button>
        <button class="nav-item ${state.activePage === "jurnal" ? "active" : ""}" data-nav="jurnal">📘 Jurnal Mengajar</button>
        <button class="nav-item ${state.activePage === "penilaian" ? "active" : ""}" data-nav="penilaian">📊 Penilaian & Rapor</button>
        <button class="nav-item ${state.activePage === "arsip" ? "active" : ""}" data-nav="arsip">📁 Arsip Perangkat</button>

        ${isAdmin ? `
          <div class="nav-group-label">Administrasi</div>
          <button class="nav-item ${state.activePage === "admin_users" ? "active" : ""}" data-nav="admin_users">
            🛡 Akun & Kuota AI
            ${pendingCount > 0 ? `<span class="nav-badge">${pendingCount}</span>` : ""}
          </button>
          <button class="nav-item ${state.activePage === "admin_messages" ? "active" : ""}" data-nav="admin_messages">📢 Kirim Pesan</button>
        ` : ""}
      </aside>

      <div class="main-area">
        <header class="topbar">
          <div class="topbar-left">
            <button class="icon-btn mobile-menu-btn" id="btn-mobile-sidebar" aria-label="Menu">☰</button>
            <div>
              <h2 class="topbar-title">${esc(meta.title)}</h2>
              <p class="topbar-subtitle">${esc(meta.sub)}</p>
            </div>
          </div>

          <div class="topbar-actions">
            ${state.loading ? `<div class="spinner" style="width:20px;height:20px;border-width:2px;"></div>` : ""}
            <button class="icon-btn" id="btn-overflow-menu" aria-label="Menu Cepat" title="Menu Cepat">
              ${state.menuOpen ? "✕" : "⋮"}
              ${state.announcements.length > 0 ? `<span class="dot-badge">${Math.min(state.announcements.length, 99)}</span>` : ""}
            </button>
            ${state.menuOpen ? `
              <div class="dropdown-menu" id="overflow-dropdown">
                <button class="dropdown-item" data-action="sync"><span>↻ Sinkron Cloud</span></button>
                <div class="dropdown-sep"></div>
                <button class="dropdown-item" data-action="theme"><span>${isDark ? "☀ Mode Siang" : "🌙 Mode Malam"}</span></button>
                <div class="dropdown-sep"></div>
                <button class="dropdown-item" data-action="notifs">
                  <span>🔔 Notifikasi Pesan</span>
                  ${state.announcements.length ? `<span class="pill pill-rose">${state.announcements.length}</span>` : ""}
                </button>
                <div class="dropdown-sep"></div>
                <button class="dropdown-item" data-action="sb-cfg"><span>⚙ Koneksi Supabase</span></button>
                <div class="dropdown-sep"></div>
                <button class="dropdown-item danger" data-action="logout"><span>↪ Keluar Aplikasi</span></button>
              </div>
            ` : ""}
          </div>
        </header>

        <main class="content">
          ${pageHtml}
        </main>
      </div>
    </div>
  `;
}

const actions = {
  render,
  refreshAll,
  navigate(page) {
    state.activePage = page;
    state.sidebarOpen = false;
    state.menuOpen = false;
    render();
  }
};

function bindShellEvents() {
  document.querySelectorAll("[data-nav]").forEach((el) => {
    el.addEventListener("click", () => actions.navigate(el.dataset.nav));
  });
  document.getElementById("btn-mobile-sidebar")?.addEventListener("click", () => {
    state.sidebarOpen = !state.sidebarOpen;
    render();
  });
  document.getElementById("btn-overflow-menu")?.addEventListener("click", (e) => {
    e.stopPropagation();
    state.menuOpen = !state.menuOpen;
    render();
  });
  document.querySelectorAll("[data-action]").forEach((el) => {
    el.addEventListener("click", () => {
      const act = el.dataset.action;
      state.menuOpen = false;
      if (act === "sync") refreshAll();
      else if (act === "theme") toggleTheme();
      else if (act === "notifs") openNotificationsModal();
      else if (act === "sb-cfg") openSupabaseConfigModal();
      else if (act === "logout") logout();
    });
  });

  switch (state.activePage) {
    case "kelas": bindKelasEvents(state, actions); break;
    case "siswa": bindSiswaEvents(state, actions); break;
    case "presensi": bindPresensiEvents(state, actions); break;
    case "jadwal": bindJadwalEvents(state, actions); break;
    case "jurnal": bindJurnalEvents(state, actions); break;
    case "penilaian": bindPenilaianEvents(state, actions); break;
    case "arsip": bindArsipEvents(state, actions); break;
    case "admin_users": bindAdminUsersEvents(state, actions); break;
    case "admin_messages": bindAdminMessagesEvents(state, actions); break;
  }
}

function render() {
  const root = document.getElementById("app");
  if (!root) return;
  if (!state.user) {
    root.innerHTML = renderAuthScreen();
    bindAuthEvents();
  } else {
    root.innerHTML = renderAppShell();
    bindShellEvents();
  }
}

// Boot
(function init() {
  const savedTheme = localStorage.getItem(LS_THEME_KEY) || "light";
  applyTheme(savedTheme);
  try {
    const raw = localStorage.getItem(LS_SESSION_KEY);
    if (raw) state.user = JSON.parse(raw);
  } catch {
    state.user = null;
  }
  render();
  if (state.user) {
    refreshAll();
  }
})();
