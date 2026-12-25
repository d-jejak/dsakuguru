import { hashPassword, verifyPassword } from "./crypto.js";
import {
  APP_VERSION_LABEL,
  LATEST_CHANGELOG_HIGHLIGHTS,
  SUBJECT_BK,
  SUPABASE_14_TABLES_SQL,
  allowedSubjectsForRoleWeb,
  copyText,
  esc,
  formatShortDate,
  getInitials,
  getLocalProfileExtras,
  jenjangDisplayLabel,
  normalizePhoneId,
  openModal,
  registrationRoleLabel,
  resolveEffectiveJenjangWeb,
  resolveRegistrationRoleType,
  sanitizeSubjectsForRoleWeb,
  saveLocalProfileExtras,
  showToast
} from "./helpers.js";
import { getSupabaseConfig, sb } from "./supabase.js";
import { openAiConfigModal } from "./views-ai.js";

/* ==========================================================================
   PROFIL & PENGATURAN (1:1 Android ProfileSupabaseScreen.kt)
   Catatan: Tombol Keluar Aplikasi tetap di Menu Titik 3 kanan atas.
   ========================================================================== */
export function renderProfilView(state) {
  const u = state.user;
  const extras = getLocalProfileExtras(u.id);
  const cfg = getSupabaseConfig();
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";

  const roleType = resolveRegistrationRoleType(u, extras);
  const roleLabel = registrationRoleLabel(roleType);
  const jenjangCode = resolveEffectiveJenjangWeb(u);

  return `
    <div class="stack">
      <div class="hero-card">
        <div class="row-between" style="position:relative;z-index:1;">
          <div style="display:flex;align-items:center;gap:16px;">
            <div class="hero-avatar-box">${esc(getInitials(u.full_name))}</div>
            <div>
              <span class="pill" style="background:rgba(255,255,255,0.22);color:#fff;">
                ${esc(u.role_code === "ADMIN" ? "🛡 Admin" : u.role_code === "KEPALA_SEKOLAH" ? "🏫 Kepala Sekolah" : u.role_code === "GURU_BK" ? "🤝 Guru BK" : `👩‍🏫 ${roleLabel}`)} • ${esc(jenjangCode)} • ${esc(u.status_code)}
              </span>
              <h2 style="margin:6px 0 2px;font-size:22px;font-weight:900;">${esc(u.full_name)}</h2>
              <p>${esc(u.email)} • ${esc(u.school_name || "Sekolah belum diisi")}</p>
            </div>
          </div>
          <div class="toolbar-group">
            <button class="btn" style="background:rgba(255,255,255,0.2);color:#fff;" id="profil-toggle-theme">
              ${isDark ? "☀ Ganti ke Mode Siang" : "🌙 Ganti ke Mode Malam"}
            </button>
          </div>
        </div>
      </div>

      <div class="grid-2">
        <!-- 1. Identitas Guru & Sekolah -->
        <div class="card">
          <h3 style="margin:0 0 4px;font-size:16.5px;font-weight:900;">👤 Identitas Guru & Sekolah</h3>
          <div class="muted" style="margin-bottom:14px;">Perubahan identitas otomatis tersinkron ke akun D'SAKU GURU di HP Android Anda.</div>
          <form id="profil-identity-form">
            <div class="card-soft row-between" style="margin-bottom:12px;padding:10px 14px;">
              <div>
                <div class="muted" style="font-size:11.5px;">Peran &amp; Jenjang Terdaftar</div>
                <strong id="profil-jenjang-summary-text" style="font-size:14px;color:var(--primary);">${esc(u.role_code === "ADMIN" ? "Admin" : roleLabel)} • ${jenjangDisplayLabel(jenjangCode)}</strong>
              </div>
              <span class="pill pill-primary" id="profil-jenjang-badge">${esc(jenjangCode)}</span>
            </div>
            <div class="field">
              <label>Nama Guru (Lengkap &amp; Gelar)</label>
              <input class="input" name="full_name" required value="${esc(u.full_name)}" />
            </div>
            <div class="grid-2">
              <div class="field">
                <label>NIP Guru</label>
                <input class="input" name="nip" value="${esc(u.nip || "-")}" placeholder="19880512 201503 2 004" />
              </div>
              <div class="field">
                <label>Nomor WhatsApp (WA)</label>
                <input class="input" name="whatsappNumber" id="profil-wa-input" inputmode="tel" value="${esc(extras.whatsappNumber || "")}" placeholder="cth: 081234567890" />
              </div>
            </div>
            ${roleType === "KEPALA_SEKOLAH" ? "" : `
              <div class="smart-autofill-box" id="profil-mapel-section">
                <strong style="font-size:12.5px;color:var(--primary);">📚 Mata Pelajaran yang Diampu</strong>
                <div class="muted" id="profil-mapel-hint" style="font-size:11.5px;margin-top:4px;"></div>
                <div class="smart-chip-row" id="profil-mapel-chips"></div>
              </div>
            `}
            <div class="field">
              <label>Nama Sekolah</label>
              <input class="input" name="school_name" id="profil-school-input" required value="${esc(u.school_name || "")}" />
            </div>
            <div class="field">
              <label>NPSN Sekolah (8 Digit Angka)</label>
              <input class="input" name="npsn" inputmode="numeric" maxlength="8" pattern="\\d{8}" value="${esc(extras.npsn || "")}" placeholder="cth: 20219876" />
              <div class="muted" style="font-size:11.5px;margin-top:3px;">Menghubungkan akun Anda dengan Kepala Sekolah satu instansi (NPSN yang sama).</div>
            </div>
            <div class="grid-2">
              <div class="field">
                <label>Nama Kepala Sekolah</label>
                <input class="input" name="kepalaSekolah" value="${esc(extras.kepalaSekolah)}" placeholder="cth: Ahmad Fauzi, M.Pd." />
              </div>
              <div class="field">
                <label>NIP Kepala Sekolah</label>
                <input class="input" name="nipKepalaSekolah" value="${esc(extras.nipKepalaSekolah)}" placeholder="19750418 200012 1 002" />
              </div>
            </div>
            <div class="grid-2">
              <div class="field">
                <label>Kota / Kabupaten</label>
                <input class="input" name="kota" value="${esc(extras.kota)}" placeholder="cth: Bandung" />
              </div>
              <div class="field">
                <label>Tahun Ajaran Aktif</label>
                <input class="input" name="academicYear" value="${esc(extras.academicYear)}" placeholder="2026/2027" />
              </div>
            </div>
            <div class="field">
              <label>Semester Aktif</label>
              <select class="select" name="semester">
                <option value="Semester 1 (Ganjil)" ${extras.semester.includes("1") ? "selected" : ""}>Semester 1 (Ganjil)</option>
                <option value="Semester 2 (Genap)" ${extras.semester.includes("2") ? "selected" : ""}>Semester 2 (Genap)</option>
              </select>
            </div>
            <button type="submit" class="btn btn-primary">💾 Simpan Identitas</button>
          </form>
        </div>

        <!-- 2. Keamanan Akun (& Sinkronisasi Cloud Supabase khusus Admin) -->
        <div class="card stack" style="gap:12px;">
          ${u.role_code === "ADMIN" ? `
            <div class="row-between">
              <div>
                <h3 style="margin:0;font-size:16.5px;font-weight:900;">☁ Sinkronisasi Cloud Supabase</h3>
                <div class="muted">Menjaga data HP Android & Laptop Web selalu sama secara real-time.</div>
              </div>
              <span class="pill ${cfg.configured ? "pill-green" : "pill-amber"}">
                ${cfg.configured ? "● Terhubung" : "⚠ Belum Diatur"}
              </span>
            </div>

            <div class="card-soft stack" style="gap:8px;">
              <div class="row-between">
                <span class="muted">Sinkron Terakhir</span>
                <strong>${extras.lastSyncMs ? esc(formatShortDate(extras.lastSyncMs)) : "Baru saja"}</strong>
              </div>
              <div class="row-between">
                <span class="muted">Data Tersinkron (Akun Anda)</span>
                <strong>${state.classrooms.length} Kelas • ${state.students.length} Siswa • ${state.documents.length} Arsip</strong>
              </div>
              <div class="row-between">
                <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;cursor:pointer;">
                  <input type="checkbox" id="profil-autosync-chk" ${extras.autoSync ? "checked" : ""} />
                  Sinkron otomatis saat membuka aplikasi
                </label>
              </div>
            </div>

            <div class="toolbar-group">
              <button class="btn btn-primary" id="profil-sync-now">↻ Sinkron Sekarang</button>
              <button class="btn btn-outline" id="profil-open-sb-cfg">⚙ Atur Koneksi Supabase</button>
              <button class="btn btn-outline" id="profil-open-ai-cfg">🔑 Kunci API Asisten AI (Admin)</button>
              <button class="btn btn-outline" id="profil-show-sql">🗄 Skrip SQL 16 Tabel</button>
            </div>

            <hr style="border:0;border-top:1px solid var(--border);width:100%;margin:4px 0;" />
          ` : ""}

          <!-- Ganti Kata Sandi -->
          <div>
            <h4 style="margin:0 0 8px;font-size:15px;font-weight:900;">🔐 Ganti Kata Sandi Akun</h4>
            <form id="profil-password-form" class="stack" style="gap:8px;">
              <div class="field" style="margin:0;">
                <label>Kata Sandi Saat Ini</label>
                <input class="input" type="password" name="old_pw" required placeholder="••••••••" />
              </div>
              <div class="grid-2">
                <div class="field" style="margin:0;">
                  <label>Kata Sandi Baru (min. 6)</label>
                  <input class="input" type="password" name="new_pw" minlength="6" required placeholder="••••••••" />
                </div>
                <div class="field" style="margin:0;">
                  <label>Ulangi Sandi Baru</label>
                  <input class="input" type="password" name="confirm_pw" minlength="6" required placeholder="••••••••" />
                </div>
              </div>
              <div>
                <button type="submit" class="btn btn-outline">Perbarui Kata Sandi</button>
              </div>
            </form>
          </div>
        </div>
      </div>

      <!-- 3. Info Pembaruan & Daftar Fitur Terbaru (Matching Android InAppUpdateDialog.kt) -->
      <div class="card">
        <div class="row-between" style="margin-bottom:14px;">
          <div>
            <h3 style="margin:0;font-size:16.5px;font-weight:900;">✨ ${u.role_code === "ADMIN" ? "Info Pembaruan & Perubahan Fitur Terbaru" : "Ringkasan Fitur Terbaru Aplikasi"}</h3>
            ${u.role_code === "ADMIN" ? `<div class="muted">Ringkasan pembaruan terbaru yang aktif pada D'SAKU GURU Android &amp; Versi Web Laptop.</div>` : ""}
          </div>
          ${u.role_code === "ADMIN" ? `<span class="pill pill-primary">${esc(APP_VERSION_LABEL)}</span>` : ""}
        </div>
        <div class="grid-2">
          ${LATEST_CHANGELOG_HIGHLIGHTS.map((item) => `
            <div class="changelog-item">
              <div class="changelog-dot">${esc(item.icon)}</div>
              <div>
                <div style="font-weight:800;font-size:13.5px;">${esc(item.title)}</div>
                <div class="muted" style="margin-top:2px;">${esc(item.detail)}</div>
              </div>
            </div>
          `).join("")}
        </div>
      </div>
    </div>
  `;
}

export function bindProfilEvents(state, actions) {
  document.getElementById("profil-toggle-theme")?.addEventListener("click", () => actions.toggleTheme());
  document.getElementById("profil-sync-now")?.addEventListener("click", () => {
    if (state.user?.role_code === "ADMIN") actions.refreshAll();
  });
  document.getElementById("profil-open-sb-cfg")?.addEventListener("click", () => {
    if (state.user?.role_code === "ADMIN") actions.openSupabaseConfig();
  });
  document.getElementById("profil-open-ai-cfg")?.addEventListener("click", () => {
    if (state.user?.role_code === "ADMIN") openAiConfigModal(state, () => actions.render());
  });

  document.getElementById("profil-autosync-chk")?.addEventListener("change", (e) => {
    if (state.user?.role_code !== "ADMIN") return;
    saveLocalProfileExtras(state.user.id, { autoSync: e.target.checked });
    showToast(e.target.checked ? "Sinkron otomatis diaktifkan." : "Sinkron otomatis dimatikan.", "success");
  });

  document.getElementById("profil-show-sql")?.addEventListener("click", () => {
    if (state.user?.role_code !== "ADMIN") return;
    openModal({
      title: "Skrip SQL Lengkap 16 Tabel Supabase D'SAKU GURU",
      bodyHtml: `
        <p class="muted" style="margin-top:0;">Salin dan jalankan di <strong>Supabase Dashboard → SQL Editor</strong>. Aman dijalankan ulang pada database lama untuk menambahkan kolom <code>wa_group_link</code> serta tabel <code>dsaku_student_notes</code> &amp; <code>dsaku_calendar_events</code> tanpa menghapus data lama.</p>
        <div class="sql-preview">${esc(SUPABASE_14_TABLES_SQL)}</div>
      `,
      footerHtml: `<button type="button" class="btn btn-outline" id="sql-close">Tutup</button><button type="button" class="btn btn-primary" id="sql-copy">📋 Salin Skrip SQL</button>`,
      onMount: ({ close }) => {
        document.getElementById("sql-close")?.addEventListener("click", close);
        document.getElementById("sql-copy")?.addEventListener("click", async () => {
          await copyText(SUPABASE_14_TABLES_SQL);
          showToast("Skrip SQL 16 tabel disalin ke clipboard!", "success");
        });
      }
    });
  });

  // Role-locked Mata Pelajaran display (SD/SMP inferred from school name for legacy accounts)
  const extrasInit = getLocalProfileExtras(state.user.id);
  const roleType = resolveRegistrationRoleType(state.user, extrasInit);
  const roleLabel = registrationRoleLabel(roleType);
  let fixedJenjang = resolveEffectiveJenjangWeb(state.user);
  const mapelHintEl = document.getElementById("profil-mapel-hint");
  const mapelChipsEl = document.getElementById("profil-mapel-chips");
  const jenjangSummaryEl = document.getElementById("profil-jenjang-summary-text");
  const jenjangBadgeEl = document.getElementById("profil-jenjang-badge");

  let formSelectedSubjects = sanitizeSubjectsForRoleWeb(
    roleType,
    fixedJenjang,
    extrasInit.mataPelajaranDiampu
  );

  document.getElementById("profil-school-input")?.addEventListener("input", (e) => {
    const nextJenjang = resolveEffectiveJenjangWeb(state.user, e.target.value);
    if (nextJenjang !== fixedJenjang) {
      fixedJenjang = nextJenjang;
      if (jenjangSummaryEl) {
        jenjangSummaryEl.textContent = `${roleLabel} • ${jenjangDisplayLabel(fixedJenjang)}`;
      }
      if (jenjangBadgeEl) {
        jenjangBadgeEl.textContent = fixedJenjang;
      }
      formSelectedSubjects = sanitizeSubjectsForRoleWeb(roleType, fixedJenjang, formSelectedSubjects);
      renderProfilMapelChips();
    }
  });

  document.getElementById("profil-wa-input")?.addEventListener("input", (e) => {
    e.target.value = String(e.target.value || "").replace(/\D/g, "").slice(0, 15);
  });

  const renderProfilMapelChips = () => {
    if (!mapelChipsEl || !mapelHintEl) return;
    if (roleType === "KEPALA_SEKOLAH") return;
    const pool = allowedSubjectsForRoleWeb(roleType, fixedJenjang);

    if (roleType === "GURU_KELAS") {
      mapelHintEl.textContent = fixedJenjang === "SD"
        ? `Semua mapel kelas SD otomatis aktif kecuali Pendidikan Agama & PJOK (${pool.length} mapel).`
        : `Semua mata pelajaran ${fixedJenjang} otomatis aktif untuk peran Guru Kelas (${pool.length} mapel).`;
      mapelChipsEl.innerHTML = pool
        .map((m) => `<span class="pill pill-primary" style="font-size:11.5px;">✓ ${esc(m)}</span>`)
        .join("");
      return;
    }

    if (roleType === "GURU_BK") {
      mapelHintEl.textContent = "Sesuai peran Guru BK.";
      mapelChipsEl.innerHTML = `<span class="pill pill-primary" style="font-size:12px;">✓ ${esc(SUBJECT_BK)}</span>`;
      return;
    }

    // GURU_MAPEL
    mapelHintEl.textContent = fixedJenjang === "SD"
      ? "Mata pelajaran khusus Guru Mapel SD (Pendidikan Agama / PJOK):"
      : `Mata pelajaran ${fixedJenjang} yang Anda ampu. Rekomendasi materi pokok Jurnal & Asisten AI menyesuaikan otomatis.`;
    mapelChipsEl.innerHTML = pool
      .map((m) => {
        const active = formSelectedSubjects.some((s) => s.toLowerCase() === m.toLowerCase());
        return `<button type="button" class="smart-chip ${active ? "active" : ""}" data-profil-mapel="${esc(m)}">${active ? "✓ " : ""}${esc(m)}</button>`;
      })
      .join("");
    mapelChipsEl.querySelectorAll("[data-profil-mapel]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const val = btn.dataset.profilMapel;
        const exists = formSelectedSubjects.some((s) => s.toLowerCase() === val.toLowerCase());
        formSelectedSubjects = exists
          ? formSelectedSubjects.filter((s) => s.toLowerCase() !== val.toLowerCase())
          : [...formSelectedSubjects, val];
        renderProfilMapelChips();
      });
    });
  };

  renderProfilMapelChips();

  document.getElementById("profil-identity-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const schoolNameVal = String(fd.get("school_name") || "").trim();
    fixedJenjang = resolveEffectiveJenjangWeb(state.user, schoolNameVal);
    const patch = {
      full_name: String(fd.get("full_name") || "").trim(),
      nip: String(fd.get("nip") || "-").trim() || "-",
      school_name: schoolNameVal,
      jenjang_code: fixedJenjang
    };
    const finalSubjects = sanitizeSubjectsForRoleWeb(roleType, fixedJenjang, formSelectedSubjects);
    if (roleType === "GURU_MAPEL" && finalSubjects.length === 0) {
      showToast("Pilih minimal 1 mata pelajaran yang Anda ampu.", "error");
      return;
    }
    const rawWa = String(fd.get("whatsappNumber") || "").replace(/\D/g, "").slice(0, 15);
    const normalizedWa = rawWa ? normalizePhoneId(rawWa) : "";
    if (rawWa && !normalizedWa) {
      showToast("Nomor WA minimal 10 digit angka (contoh: 081234567890).", "error");
      return;
    }
    const rawNpsn = String(fd.get("npsn") || "").replace(/\D/g, "").slice(0, 8);
    if (rawNpsn.length > 0 && rawNpsn.length !== 8) {
      showToast("NPSN sekolah harus tepat 8 digit angka (atau kosongkan sementara).", "error");
      return;
    }
    const extrasPayload = {
      kepalaSekolah: String(fd.get("kepalaSekolah") || "").trim(),
      nipKepalaSekolah: String(fd.get("nipKepalaSekolah") || "").trim(),
      npsn: rawNpsn,
      kota: String(fd.get("kota") || "").trim(),
      academicYear: String(fd.get("academicYear") || "2026/2027").trim(),
      semester: String(fd.get("semester") || "Semester 1 (Ganjil)"),
      isGuruKelasSd: roleType === "GURU_KELAS" && fixedJenjang === "SD",
      teacherRoleType: state.user?.role_code === "ADMIN" ? "" : roleType,
      whatsappNumber: normalizedWa || "",
      mataPelajaranDiampu: finalSubjects
    };
    try {
      const tasks = [
        sb.patchEq("dsaku_users", "id", state.user.id, patch),
        sb.upsert("dsaku_app_settings", {
          key: `profile_meta_${state.user.id}`,
          value: JSON.stringify(extrasPayload),
          updated_by: patch.full_name,
          updated_at_ms: Date.now()
        }, "key")
      ];
      if (rawNpsn.length === 8) {
        const subjectSummary = roleType === "KEPALA_SEKOLAH"
          ? "Kepala Sekolah"
          : roleType === "GURU_BK"
          ? SUBJECT_BK
          : roleType === "GURU_KELAS"
          ? `Guru Kelas ${fixedJenjang} (${finalSubjects.length} mapel)`
          : (finalSubjects.slice(0, 2).join(", ") + (finalSubjects.length > 2 ? ` +${finalSubjects.length - 2}` : ""));
        const todayStr = new Date().toISOString().slice(0, 10);
        const stuCountByClass = new Map();
        for (const s of state.students || []) {
          stuCountByClass.set(s.classroom_id, (stuCountByClass.get(s.classroom_id) || 0) + 1);
        }
        tasks.push(
          sb.upsert("dsaku_app_settings", {
            key: `school_npsn_user_${state.user.id}`,
            value: JSON.stringify({
              userId: state.user.id,
              npsn: rawNpsn,
              fullName: patch.full_name,
              nip: patch.nip,
              schoolName: patch.school_name,
              jenjangCode: fixedJenjang,
              subjectsSummary: subjectSummary,
              roleCode: state.user.role_code || "GURU",
              teacherRoleType: state.user?.role_code === "ADMIN" ? "" : roleType,
              selectedSubjects: finalSubjects,
              whatsappNumber: normalizedWa || "",
              classroomsCount: (state.classrooms || []).length,
              studentsCount: (state.students || []).length,
              journalsCount: (state.journals || []).length,
              todayJournalsCount: (state.journals || []).filter((j) => j.date_iso === todayStr).length,
              todayAttendanceCount: (state.attendance || []).filter((a) => a.date_iso === todayStr).length,
              todayAttendanceSummary: {
                hadir: (state.attendance || []).filter((a) => a.date_iso === todayStr && a.status_code === "HADIR").length,
                sakit: (state.attendance || []).filter((a) => a.date_iso === todayStr && a.status_code === "SAKIT").length,
                izin: (state.attendance || []).filter((a) => a.date_iso === todayStr && a.status_code === "IZIN").length,
                alpa: (state.attendance || []).filter((a) => a.date_iso === todayStr && a.status_code === "ALPA").length
              },
              documentsCount: (state.documents || []).length,
              lastUpdatedDateIso: todayStr,
              classrooms: (state.classrooms || []).slice(0, 60).map((c) => ({
                name: String(c.name || "").trim().slice(0, 60),
                gradeLevel: String(c.grade_level || "").trim().slice(0, 40),
                studentsCount: stuCountByClass.get(c.id) || 0
              })),
              schedules: (state.schedules || []).slice(0, 150).map((s) => ({
                dayOrder: Number(s.day_order) || 1,
                startTime: String(s.start_time || "").trim().slice(0, 12),
                endTime: String(s.end_time || "").trim().slice(0, 12),
                classroomName: String(s.classroom_name || "").trim().slice(0, 60),
                subject: String(s.subject || "").trim().slice(0, 80),
                room: String(s.room || "").trim().slice(0, 40)
              })),
              updatedAtMs: Date.now()
            }),
            updated_by: patch.full_name,
            updated_at_ms: Date.now()
          }, "key")
        );
      }
      await Promise.all(tasks);
      saveLocalProfileExtras(state.user.id, extrasPayload);
      actions.updateCurrentUser(patch);
      showToast("Identitas guru, NPSN & sekolah berhasil disimpan ke cloud!", "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.getElementById("profil-password-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const oldPw = String(fd.get("old_pw") || "");
    const newPw = String(fd.get("new_pw") || "");
    const confirmPw = String(fd.get("confirm_pw") || "");
    if (newPw.length < 6) {
      showToast("Kata sandi baru minimal 6 karakter.", "error");
      return;
    }
    if (newPw !== confirmPw) {
      showToast("Konfirmasi kata sandi baru tidak cocok.", "error");
      return;
    }
    try {
      const rows = await sb.select("dsaku_users", { id: `eq.${state.user.id}`, limit: 1 });
      const found = Array.isArray(rows) ? rows[0] : null;
      if (!found) {
        showToast("Data akun tidak ditemukan di cloud.", "error");
        return;
      }
      const valid = await verifyPassword(oldPw, found.password_hash);
      if (!valid) {
        showToast("Kata sandi saat ini salah.", "error");
        return;
      }
      const nextHash = await hashPassword(newPw);
      await sb.patchEq("dsaku_users", "id", state.user.id, { password_hash: nextHash });
      e.target.reset();
      showToast("Kata sandi berhasil diperbarui! Berlaku di Web & Android.", "success");
    } catch (err) {
      showToast(err.message, "error");
    }
  });
}

/* ==========================================================================
   PANDUAN LENGKAP APLIKASI (1:1 Android PanduanScreen.kt)
   ========================================================================== */
const PANDUAN_SECTIONS = [
  {
    icon: "☁",
    title: "1. Masuk Akun & Sinkronisasi Otomatis Android ↔ Web",
    items: [
      "Gunakan email dan kata sandi yang sama dengan aplikasi Android D'SAKU GURU.",
      "Setiap data kelas, siswa, jadwal, presensi, jurnal, asesmen formatif/sumatif, dan arsip perangkat ajar terisolasi khusus untuk akun Anda sendiri.",
      "Gunakan tombol Sinkron Cloud di Menu Titik 3 kanan atas kapan saja untuk menarik data terbaru dari HP Android."
    ]
  },
  {
    icon: "🏫",
    title: "2. Kelola Kelas, Import Siswa & Catatan Perkembangan",
    items: [
      "Buat kelas di menu Kelola Kelas dan tempelkan Link Undangan Grup WA Orang Tua (chat.whatsapp.com/...) jika ingin kirim rekap ke grup kelas.",
      "Di menu Data Siswa, Anda dapat menambah siswa satu per satu atau Import Massal dari Excel/CSV sekaligus.",
      "Gunakan tombol Catatan untuk mencatat Prestasi, Sikap, Akademik, atau Konseling dan kabari langsung ke WA Orang Tua."
    ]
  },
  {
    icon: "✓",
    title: "3. Presensi Harian, Rekap Bulanan & Kirim ke Grup WA Kelas",
    items: [
      "Ketuk Semua Hadir untuk mempercepat presensi lalu ubah siswa yang Sakit/Izin/Alpa.",
      "Buka tab Rekap Presensi untuk memantau persentase kehadiran Bulan Ini atau Semua Waktu.",
      "Klik Kirim Grup WA Kelas untuk menyusun pesan rekap rapi secara otomatis, menyalinnya, dan membuka WhatsApp Web atau Grup WA Kelas."
    ]
  },
  {
    icon: "📅",
    title: "4. Jadwal Mengajar Cetak A4 & Kalender Pendidikan",
    items: [
      "Susun jadwal mingguan lalu gunakan tombol Cetak Jadwal A4 atau Ekspor CSV untuk ditempel di kelas/ruang guru.",
      "Buka tab Kalender Pendidikan & Libur lalu klik Isi Libur Nasional Otomatis untuk mencatat hari libur tahun berjalan."
    ]
  },
  {
    icon: "📊",
    title: "5. Penilaian Formatif KKTP, Sumatif & Deskripsi Rapor",
    items: [
      "Tab Formatif KKTP mendukung capaian BB, MB, BSH, dan SB plus catatan umpan balik yang langsung tersinkron ke Supabase.",
      "Tab Asesmen Sumatif menyimpan nilai otomatis saat diketik dan menghitung rata-rata ketuntasan KKTP.",
      "Tab Deskripsi Rapor menyusun narasi Kurikulum Merdeka otomatis per siswa siap salin ke e-Rapor atau kirim ke WA Ortu."
    ]
  },
  {
    icon: "✨",
    title: "6. Asisten AI Perangkat Ajar & Arsip (Baca, Cetak A4 & Unduh Word)",
    items: [
      "Buka menu Asisten AI untuk menyusun RPP, Modul Ajar, ATP, PROTA, PROSEM, LKPD, Soal & Narasi Rapor langsung dari laptop maupun HP Android.",
      "Semua dokumen yang dibuat otomatis tersimpan di menu Arsip Perangkat dan siap dicetak A4 atau diunduh ke Word (.doc) lengkap dengan kop surat & tanda tangan Kepala Sekolah."
    ]
  }
];

export function renderPanduanBodyHtml() {
  return `
    <div class="stack">
      <div class="card-soft" style="display:flex;align-items:center;gap:14px;">
        <img src="./assets/logo_dsaku_guru.png" alt="D'SAKU GURU" style="width:52px;height:52px;border-radius:14px;object-fit:contain;background:linear-gradient(135deg,#9F5BFF,#7C3AED);padding:5px;" />
        <div>
          <strong style="font-size:15px;">D'SAKU GURU — Semua Urusan Guru, Cukup Dari Saku</strong>
          <div class="muted">Panduan ringkas penggunaan versi Web Laptop yang tersinkron penuh dengan aplikasi Android.</div>
        </div>
      </div>
      ${PANDUAN_SECTIONS.map((sec) => `
        <div class="card">
          <h4 style="margin:0 0 8px;font-size:15px;font-weight:900;">${esc(sec.icon)} ${esc(sec.title)}</h4>
          <ul style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:5px;color:var(--text-muted);font-size:13px;line-height:1.55;">
            ${sec.items.map((it) => `<li>${esc(it)}</li>`).join("")}
          </ul>
        </div>
      `).join("")}
    </div>
  `;
}

export function renderPanduanView() {
  return renderPanduanBodyHtml();
}

export function openPanduanModal() {
  openModal({
    title: "📖 Panduan Lengkap D'SAKU GURU",
    bodyHtml: renderPanduanBodyHtml(),
    footerHtml: `<button type="button" class="btn btn-primary" id="panduan-close-btn">Mengerti</button>`,
    onMount: ({ close }) => {
      document.getElementById("panduan-close-btn")?.addEventListener("click", close);
    }
  });
}
