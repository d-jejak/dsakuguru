import {
  DAYS_MAP,
  buildDailyAttendanceWaText,
  buildRaporNarrative,
  copyText,
  downloadCsv,
  downloadWordDoc,
  esc,
  formatDateId,
  formatShortDate,
  getSavedWaGroupLinks,
  normalizePhoneId,
  normalizeWaGroupLink,
  openModal,
  saveWaGroupLink,
  showToast
} from "./helpers.js";
import { generateUuid } from "./crypto.js";
import { sb } from "./supabase.js";

export function renderDashboardView(state, actions) {
  const u = state.user;
  const todayDow = new Date().getDay(); // 1..6 (0=Sun)
  const todaySchedules = state.schedules
    .filter((s) => Number(s.day_order) === todayDow)
    .sort((a, b) => String(a.start_time).localeCompare(String(b.start_time)));
  const todayAtt = state.attendance.filter((a) => a.date_iso === state.attendanceDate);
  const hadirToday = todayAtt.filter((a) => a.status_code === "HADIR").length;

  return `
    <div class="stack">
      <div class="hero-card">
        <div class="row-between">
          <div>
            <span class="pill" style="background:rgba(255,255,255,0.2);color:#fff;">
              ${esc(u.role_code === "ADMIN" ? "Admin Sekolah" : "Guru")} • ${esc(u.jenjang_code || "SD")}
            </span>
            <h2 style="margin:10px 0 2px;font-size:24px;font-weight:900;">Selamat datang, ${esc(u.full_name)}</h2>
            <p>${esc(u.school_name || "Sekolah Anda")} • Data tersinkron real-time dengan HP Android melalui Supabase</p>
          </div>
          <div class="toolbar-group no-print">
            <button class="btn" style="background:rgba(255,255,255,0.2);color:#fff;" data-action="sync">↻ Sinkron Sekarang</button>
            <button class="btn" style="background:#fff;color:#4c3fd1;" data-nav="presensi">✓ Presensi Hari Ini</button>
          </div>
        </div>
      </div>

      <div class="grid-4">
        <div class="card stat-card" data-nav="kelas">
          <div class="stat-icon" style="background:var(--primary-soft);color:var(--primary);">🏫</div>
          <div><div class="stat-value">${state.classrooms.length}</div><div class="stat-label">Kelas Diampu</div></div>
        </div>
        <div class="card stat-card" data-nav="siswa">
          <div class="stat-icon" style="background:var(--blue-soft);color:var(--blue);">👥</div>
          <div><div class="stat-value">${state.students.length}</div><div class="stat-label">Total Siswa</div></div>
        </div>
        <div class="card stat-card" data-nav="presensi">
          <div class="stat-icon" style="background:var(--teal-soft);color:var(--teal);">✓</div>
          <div><div class="stat-value">${hadirToday}/${todayAtt.length || state.students.length}</div><div class="stat-label">Hadir (${esc(state.attendanceDate)})</div></div>
        </div>
        <div class="card stat-card" data-nav="arsip">
          <div class="stat-icon" style="background:var(--amber-soft);color:var(--amber);">📄</div>
          <div><div class="stat-value">${state.documents.length}</div><div class="stat-label">Arsip Perangkat Ajar</div></div>
        </div>
      </div>

      <div class="grid-2">
        <div class="card">
          <div class="row-between" style="margin-bottom:12px;">
            <h3 style="margin:0;font-size:16px;">📅 Jadwal Mengajar Hari Ini</h3>
            <button class="btn btn-outline btn-sm" data-nav="jadwal">Lihat Semua</button>
          </div>
          ${todaySchedules.length === 0
            ? `<div class="muted">Tidak ada jadwal tercatat untuk hari ini.</div>`
            : `<div class="stack" style="gap:8px;">
                ${todaySchedules.map((s) => `
                  <div style="padding:10px 12px;border-radius:12px;background:var(--surface-alt);display:flex;justify-content:space-between;align-items:center;gap:10px;">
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
            <h3 style="margin:0;font-size:16px;">📢 Pesan & Pengumuman Sekolah</h3>
            ${u.role_code === "ADMIN" ? `<button class="btn btn-outline btn-sm" data-nav="admin_messages">Kirim Pesan</button>` : ""}
          </div>
          ${state.announcements.length === 0
            ? `<div class="muted">Belum ada pengumuman sekolah.</div>`
            : `<div class="stack" style="gap:8px;">
                ${state.announcements.slice(0, 4).map((a) => `
                  <div style="padding:10px 12px;border-radius:12px;background:var(--surface-alt);">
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
    </div>
  `;
}

export function renderKelasView(state) {
  const waLinks = getSavedWaGroupLinks();
  return `
    <div class="stack">
      <div class="toolbar">
        <div>
          <h3 style="margin:0;">Daftar Kelas (${state.classrooms.length})</h3>
          <div class="muted">Tambahkan kelas & simpan Link Grup WA Orang Tua agar rekap kehadiran mudah dibagikan.</div>
        </div>
        <button class="btn btn-primary" id="btn-add-kelas">+ Tambah Kelas</button>
      </div>

      ${state.classrooms.length === 0
        ? `<div class="card empty-box">Belum ada data kelas. Klik <strong>+ Tambah Kelas</strong> untuk memulai.</div>`
        : `<div class="grid-3">
            ${state.classrooms.map((c) => {
              const stuCount = state.students.filter((s) => s.classroom_id === c.id).length;
              const waLink = waLinks[c.id] || "";
              return `
                <div class="card stack" style="gap:10px;">
                  <div class="row-between">
                    <div>
                      <strong style="font-size:17px;">Kelas ${esc(c.name)}</strong>
                      <div style="margin-top:4px;">
                        <span class="pill pill-primary">${esc(c.jenjang_code)} • ${esc(c.grade_level)}</span>
                        ${waLink ? `<span class="pill pill-green">Grup WA Terhubung</span>` : ""}
                      </div>
                    </div>
                  </div>
                  <div class="muted">
                    ${esc(c.subject_focus)} • TA ${esc(c.academic_year)}<br/>
                    Wali/Guru: <strong>${esc(c.homeroom_teacher)}</strong> • <strong>${stuCount} siswa</strong>
                  </div>
                  <div class="toolbar-group">
                    <button class="btn btn-outline btn-sm" data-open-class-siswa="${esc(c.id)}">Siswa</button>
                    <button class="btn btn-outline btn-sm" data-open-class-presensi="${esc(c.id)}">Presensi</button>
                    ${waLink ? `<a class="btn btn-success btn-sm" href="${esc(waLink)}" target="_blank" rel="noopener">Grup WA</a>` : ""}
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
    const existingWa = existing ? (waLinks[existing.id] || "") : "";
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
            <div class="field"><label>Tahun Ajaran</label><input class="input" name="academic_year" value="${esc(existing?.academic_year || "2026/2027")}" /></div>
          </div>
          <div class="grid-2">
            <div class="field"><label>Mapel / Fokus Ampu</label><input class="input" name="subject_focus" value="${esc(existing?.subject_focus || "Guru Kelas")}" /></div>
            <div class="field"><label>Wali / Pengampu</label><input class="input" name="homeroom_teacher" value="${esc(existing?.homeroom_teacher || state.user.full_name)}" /></div>
          </div>
          <div class="field">
            <label>Link Grup WA Orang Tua (Opsional)</label>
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
          const payload = {
            id,
            owner_user_id: state.user.id,
            name: String(fd.get("name") || "").trim(),
            jenjang_code: String(fd.get("jenjang_code") || "SD"),
            grade_level: String(fd.get("grade_level") || "Kelas 4").trim(),
            subject_focus: String(fd.get("subject_focus") || "Guru Kelas").trim(),
            academic_year: String(fd.get("academic_year") || "2026/2027").trim(),
            homeroom_teacher: String(fd.get("homeroom_teacher") || state.user.full_name).trim(),
            created_at_ms: existing?.created_at_ms || Date.now()
          };
          const rawWa = String(fd.get("wa_link") || "").trim();
          const normWa = normalizeWaGroupLink(rawWa);
          if (rawWa && !normWa) {
            showToast("Format Link Grup WA tidak valid (harus chat.whatsapp.com/...)", "error");
            return;
          }
          try {
            await sb.upsert("dsaku_classrooms", payload);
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
          <input class="input" style="width:220px;" id="siswa-search" placeholder="Cari nama / NISN..." value="${esc(state.studentSearch || "")}" />
          <button class="btn btn-outline" id="btn-export-siswa">⬇ Ekspor CSV</button>
          <button class="btn btn-primary" id="btn-add-siswa" ${!activeClassId ? "disabled" : ""}>+ Tambah Siswa</button>
        </div>
      </div>

      ${!activeClassId
        ? `<div class="card empty-box">Tambahkan kelas terlebih dahulu di menu <strong>Kelola Kelas</strong>.</div>`
        : filtered.length === 0
          ? `<div class="card empty-box">Belum ada siswa di kelas ini.</div>`
          : `<div class="table-wrap">
              <table>
                <thead>
                  <tr><th>No</th><th>Nama Siswa</th><th>NISN</th><th>L/P</th><th>No. WA Orang Tua</th><th>Catatan</th><th class="no-print">Aksi</th></tr>
                </thead>
                <tbody>
                  ${filtered.map((s, idx) => {
                    const phone = normalizePhoneId(s.parent_phone);
                    const waUrl = phone
                      ? `https://wa.me/${phone}?text=${encodeURIComponent(`Assalamu'alaikum Bapak/Ibu orang tua dari ${s.full_name}, saya ${state.user.full_name} dari ${state.user.school_name || "sekolah"}.`)}`
                      : null;
                    return `
                      <tr>
                        <td>${idx + 1}</td>
                        <td><strong>${esc(s.full_name)}</strong></td>
                        <td>${esc(s.nisn || "-")}</td>
                        <td><span class="pill ${s.gender === "P" ? "pill-rose" : "pill-blue"}">${esc(s.gender || "L")}</span></td>
                        <td>${esc(s.parent_phone || "-")}</td>
                        <td class="muted">${esc(s.notes || "-")}</td>
                        <td class="no-print">
                          <div class="toolbar-group">
                            ${waUrl ? `<a class="btn btn-success btn-sm" href="${esc(waUrl)}" target="_blank" rel="noopener">WA Ortu</a>` : ""}
                            <button class="btn btn-outline btn-sm" data-edit-siswa="${esc(s.id)}">Edit</button>
                            <button class="btn btn-danger btn-sm" data-del-siswa="${esc(s.id)}">Hapus</button>
                          </div>
                        </td>
                      </tr>
                    `;
                  }).join("")}
                </tbody>
              </table>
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

export function renderPresensiView(state) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const activeClass = state.classrooms.find((c) => c.id === activeClassId);
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const dayMap = {};
  state.attendance
    .filter((a) => a.classroom_id === activeClassId && a.date_iso === state.attendanceDate)
    .forEach((a) => { dayMap[a.student_id] = a; });

  const h = classStudents.filter((s) => dayMap[s.id]?.status_code === "HADIR").length;
  const sa = classStudents.filter((s) => dayMap[s.id]?.status_code === "SAKIT").length;
  const iz = classStudents.filter((s) => dayMap[s.id]?.status_code === "IZIN").length;
  const al = classStudents.filter((s) => dayMap[s.id]?.status_code === "ALPA").length;

  return `
    <div class="stack">
      <div class="toolbar no-print">
        <div class="chip-bar">
          ${state.classrooms.map((c) => `
            <button class="chip ${c.id === activeClassId ? "active" : ""}" data-select-class="${esc(c.id)}">Kelas ${esc(c.name)}</button>
          `).join("")}
        </div>
        <div class="toolbar-group">
          <input type="date" class="input" style="width:170px;" id="presensi-date" value="${esc(state.attendanceDate)}" />
          <button class="btn btn-primary" id="btn-all-present" ${!classStudents.length ? "disabled" : ""}>✓ Semua Hadir</button>
          <button class="btn btn-success" id="btn-wa-group-presensi" ${!classStudents.length ? "disabled" : ""}>💬 Kirim Grup WA</button>
          <button class="btn btn-outline" id="btn-export-presensi" ${!classStudents.length ? "disabled" : ""}>⬇ CSV</button>
          <button class="btn btn-outline" id="btn-print-page">🖨 Cetak A4</button>
        </div>
      </div>

      ${activeClass ? `
        <div class="card row-between">
          <div>
            <strong>Presensi Kelas ${esc(activeClass.name)}</strong>
            <div class="muted">${esc(formatDateId(state.attendanceDate))} (${esc(state.attendanceDate)})</div>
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
        : `<div class="table-wrap">
            <table>
              <thead><tr><th>No</th><th>Nama Siswa</th><th>NISN</th><th>Status</th><th class="no-print">Ubah Kehadiran</th></tr></thead>
              <tbody>
                ${classStudents.map((s, idx) => {
                  const st = dayMap[s.id]?.status_code || "";
                  return `
                    <tr>
                      <td>${idx + 1}</td>
                      <td><strong>${esc(s.full_name)}</strong></td>
                      <td>${esc(s.nisn || "-")}</td>
                      <td>${st ? `<span class="pill pill-${st === "HADIR" ? "teal" : st === "SAKIT" ? "amber" : st === "IZIN" ? "blue" : "rose"}">${esc(st)}</span>` : `<span class="muted">Belum diisi</span>`}</td>
                      <td class="no-print">
                        <div class="att-group">
                          ${["HADIR", "SAKIT", "IZIN", "ALPA"].map((code) => `
                            <button class="att-btn ${st === code ? "active-" + code : ""}" data-att-stu="${esc(s.id)}" data-att-code="${code}">${code[0]}</button>
                          `).join("")}
                        </div>
                      </td>
                    </tr>
                  `;
                }).join("")}
              </tbody>
            </table>
          </div>`
      }
    </div>
  `;
}

export function bindPresensiEvents(state, actions) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const activeClass = state.classrooms.find((c) => c.id === activeClassId);
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const dayMap = {};
  state.attendance
    .filter((a) => a.classroom_id === activeClassId && a.date_iso === state.attendanceDate)
    .forEach((a) => { dayMap[a.student_id] = a; });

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
    const savedLink = getSavedWaGroupLinks()[activeClass.id] || "";
    const initialMsg = buildDailyAttendanceWaText({
      classroom: activeClass,
      dateIso: state.attendanceDate,
      students: classStudents,
      dayMap,
      user: state.user,
      includeNames: true
    });
    openModal({
      title: `Kirim Info Kehadiran ke Grup WA Kelas ${activeClass.name}`,
      bodyHtml: `
        <div class="stack">
          <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;">
            <input type="checkbox" id="wa-inc-names" checked /> Sertakan nama siswa Sakit / Izin / Alpa
          </label>
          <div class="field">
            <label>Isi Pesan (Bisa diedit sebelum dikirim)</label>
            <textarea class="textarea" id="wa-msg-box" style="min-height:190px;">${esc(initialMsg)}</textarea>
          </div>
          <div class="field">
            <label>Link Grup WA Kelas (Opsional — untuk buka grup langsung di WhatsApp Web)</label>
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
        document.getElementById("wa-inc-names")?.addEventListener("change", (e) => {
          msgBox.value = buildDailyAttendanceWaText({
            classroom: activeClass,
            dateIso: state.attendanceDate,
            students: classStudents,
            dayMap,
            user: state.user,
            includeNames: e.target.checked
          });
        });
        document.getElementById("wa-save-link-btn")?.addEventListener("click", () => {
          const norm = normalizeWaGroupLink(linkBox.value);
          if (linkBox.value.trim() && !norm) {
            showToast("Link Grup WA harus mengandung chat.whatsapp.com/...", "error");
            return;
          }
          saveWaGroupLink(activeClass.id, norm || "");
          linkBox.value = norm || "";
          showToast("Link Grup WA kelas disimpan di browser ini.", "success");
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
          saveWaGroupLink(activeClass.id, norm);
          await copyText(msgBox.value);
          showToast("Teks disalin! Tinggal Tempel (Ctrl+V) lalu Kirim di Grup WA.", "success");
          window.open(norm, "_blank", "noopener");
          close();
        });
      }
    });
  });
}

export function renderJadwalView(state) {
  const ordered = [...state.schedules].sort(
    (a, b) => (Number(a.day_order) - Number(b.day_order)) || String(a.start_time).localeCompare(String(b.start_time))
  );
  return `
    <div class="stack">
      <div class="toolbar no-print">
        <div>
          <h3 style="margin:0;">Jadwal Mengajar Mingguan (${ordered.length} sesi)</h3>
          <div class="muted">Sinkron otomatis dengan pengingat HP Android. Siap cetak A4 atau ekspor Excel/CSV.</div>
        </div>
        <div class="toolbar-group">
          <button class="btn btn-outline" id="btn-export-jadwal">⬇ Ekspor CSV</button>
          <button class="btn btn-outline" id="btn-print-jadwal">🖨 Cetak Jadwal A4</button>
          <button class="btn btn-primary" id="btn-add-jadwal">+ Tambah Jadwal</button>
        </div>
      </div>

      ${ordered.length === 0
        ? `<div class="card empty-box">Belum ada jadwal mengajar.</div>`
        : `<div class="table-wrap">
            <table>
              <thead><tr><th>Hari</th><th>Jam</th><th>Kelas</th><th>Mata Pelajaran</th><th>Ruang</th><th>Catatan</th><th class="no-print">Aksi</th></tr></thead>
              <tbody>
                ${ordered.map((s) => `
                  <tr>
                    <td><span class="pill pill-primary">${esc(DAYS_MAP[s.day_order] || "Senin")}</span></td>
                    <td><strong>${esc(s.start_time)} - ${esc(s.end_time)}</strong></td>
                    <td>Kelas ${esc(s.classroom_name)}</td>
                    <td><strong>${esc(s.subject)}</strong></td>
                    <td>${esc(s.room || "-")}</td>
                    <td class="muted">${esc(s.notes || "-")}</td>
                    <td class="no-print"><button class="btn btn-danger btn-sm" data-del-jadwal="${esc(s.id)}">Hapus</button></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`
      }
    </div>
  `;
}

export function bindJadwalEvents(state, actions) {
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
}

export function renderJurnalView(state) {
  const ordered = [...state.journals].sort((a, b) => String(b.date_iso).localeCompare(String(a.date_iso)));
  return `
    <div class="stack">
      <div class="toolbar no-print">
        <div>
          <h3 style="margin:0;">Jurnal Mengajar (${ordered.length} catatan)</h3>
          <div class="muted">Catat materi, kegiatan, dan refleksi kelas lalu cetak A4 atau ekspor CSV.</div>
        </div>
        <div class="toolbar-group">
          <button class="btn btn-outline" id="btn-export-jurnal">⬇ Ekspor CSV</button>
          <button class="btn btn-outline" id="btn-print-jurnal">🖨 Cetak A4</button>
          <button class="btn btn-primary" id="btn-add-jurnal">+ Catat Jurnal</button>
        </div>
      </div>

      ${ordered.length === 0
        ? `<div class="card empty-box">Belum ada jurnal mengajar.</div>`
        : `<div class="table-wrap">
            <table>
              <thead><tr><th>Tanggal</th><th>Kelas & Mapel</th><th>Materi / Topik</th><th>Kegiatan & Refleksi</th><th>Kehadiran</th><th class="no-print">Aksi</th></tr></thead>
              <tbody>
                ${ordered.map((j) => `
                  <tr>
                    <td><strong>${esc(j.date_iso)}</strong><div class="muted">${esc(j.lesson_period || "-")}</div></td>
                    <td><strong>Kelas ${esc(j.classroom_name)}</strong><div class="muted">${esc(j.subject)}</div></td>
                    <td><strong>${esc(j.topic)}</strong></td>
                    <td class="muted">${esc(j.learning_activities || "-")}${j.reflection ? `<br/><em>Refleksi: ${esc(j.reflection)}</em>` : ""}</td>
                    <td><span class="pill pill-teal">H:${j.present_count}</span> <span class="pill pill-rose">TH:${j.absent_count}</span></td>
                    <td class="no-print"><button class="btn btn-danger btn-sm" data-del-jurnal="${esc(j.id)}">Hapus</button></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
          </div>`
      }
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

export function renderPenilaianView(state) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const classSummatives = state.summativeAssessments.filter((a) => a.classroom_id === activeClassId);

  return `
    <div class="stack">
      <div class="toolbar no-print">
        <div class="chip-bar">
          ${state.classrooms.map((c) => `
            <button class="chip ${c.id === activeClassId ? "active" : ""}" data-select-class="${esc(c.id)}">Kelas ${esc(c.name)}</button>
          `).join("")}
        </div>
        <div class="toolbar-group">
          <button class="btn btn-outline" id="btn-export-rapor" ${!classStudents.length ? "disabled" : ""}>⬇ Ekspor Nilai & Deskripsi Rapor CSV</button>
          <button class="btn btn-outline" id="btn-print-nilai">🖨 Cetak A4</button>
          <button class="btn btn-primary" id="btn-add-sumatif" ${!activeClassId ? "disabled" : ""}>+ Buat Asesmen Sumatif</button>
        </div>
      </div>

      ${!classStudents.length
        ? `<div class="card empty-box">Pilih kelas yang memiliki daftar siswa untuk melihat dan mengisi nilai.</div>`
        : classSummatives.length === 0
          ? `<div class="card empty-box">Belum ada asesmen sumatif di kelas ini. Klik <strong>+ Buat Asesmen Sumatif</strong>.</div>`
          : `<div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>No</th>
                    <th>Nama Siswa</th>
                    ${classSummatives.map((a) => `<th>${esc(a.title)}<div class="muted" style="font-size:10px;">${esc(a.subject)} (KKTP ${a.kktp_threshold})</div></th>`).join("")}
                    <th>Rata-rata</th>
                    <th>Deskripsi Rapor Otomatis</th>
                  </tr>
                </thead>
                <tbody>
                  ${classStudents.map((stu, i) => {
                    const scores = classSummatives.map((a) => {
                      const entry = state.summativeEntries.find((e) => e.assessment_id === a.id && e.student_id === stu.id);
                      return { assessment: a, entry };
                    });
                    const filled = scores.filter((x) => x.entry !== undefined);
                    const avg = filled.length ? Math.round(filled.reduce((acc, x) => acc + Number(x.entry.score), 0) / filled.length) : null;
                    const primarySubject = classSummatives[0]?.subject || "Pelajaran";
                    const narrative = avg !== null ? buildRaporNarrative(stu.full_name, primarySubject, avg, classSummatives[0]?.kktp_threshold || 75) : "-";
                    return `
                      <tr>
                        <td>${i + 1}</td>
                        <td><strong>${esc(stu.full_name)}</strong></td>
                        ${scores.map(({ assessment, entry }) => `
                          <td>
                            <input
                              type="number"
                              min="0"
                              max="100"
                              class="input"
                              style="width:76px;padding:6px 8px;text-align:center;font-weight:700;"
                              value="${entry ? esc(entry.score) : ""}"
                              placeholder="-"
                              data-score-aid="${esc(assessment.id)}"
                              data-score-sid="${esc(stu.id)}"
                              data-score-eid="${esc(entry?.id || "")}"
                            />
                          </td>
                        `).join("")}
                        <td>${avg !== null ? `<span class="pill ${avg >= 75 ? "pill-green" : "pill-amber"}">${avg}</span>` : "-"}</td>
                        <td style="min-width:260px;font-size:12.5px;">
                          ${esc(narrative)}
                          ${avg !== null ? `<br/><button class="btn btn-outline btn-sm no-print" style="margin-top:4px;" data-copy-rapor="${esc(narrative)}">📋 Salin</button>` : ""}
                        </td>
                      </tr>
                    `;
                  }).join("")}
                </tbody>
              </table>
            </div>`
      }
    </div>
  `;
}

export function bindPenilaianEvents(state, actions) {
  const activeClassId = state.selectedClassId || state.classrooms[0]?.id || "";
  const activeClass = state.classrooms.find((c) => c.id === activeClassId);
  const classStudents = state.students.filter((s) => s.classroom_id === activeClassId);
  const classSummatives = state.summativeAssessments.filter((a) => a.classroom_id === activeClassId);

  document.querySelectorAll("[data-select-class]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedClassId = btn.dataset.selectClass;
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

export function renderArsipView(state) {
  const q = (state.docSearch || "").toLowerCase();
  const filtered = state.documents.filter((d) => {
    if (!q) return true;
    return `${d.judul} ${d.mapel} ${d.kelas} ${d.topik} ${d.feature_code}`.toLowerCase().includes(q);
  });

  return `
    <div class="stack">
      <div class="toolbar">
        <div>
          <h3 style="margin:0;">Arsip Perangkat Ajar (${filtered.length})</h3>
          <div class="muted">Dokumen RPP, Modul Ajar, ATP, LKPD & Soal yang dibuat di HP Android siap dibaca, dicetak, atau diunduh ke Word (.doc) di laptop.</div>
        </div>
        <input class="input" style="width:260px;" id="arsip-search" placeholder="Cari judul / mapel / kelas..." value="${esc(state.docSearch || "")}" />
      </div>

      ${filtered.length === 0
        ? `<div class="card empty-box">Belum ada dokumen perangkat ajar di cloud Supabase.</div>`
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
  document.querySelectorAll("[data-word-doc]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = state.documents.find((d) => d.id === btn.dataset.wordDoc);
      if (doc) downloadWordDoc(doc.judul, doc.judul, doc.konten);
    });
  });
  document.querySelectorAll("[data-view-doc]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = state.documents.find((d) => d.id === btn.dataset.viewDoc);
      if (!doc) return;
      openModal({
        title: doc.judul,
        bodyHtml: `
          <div class="muted" style="margin-bottom:10px;">
            ${esc(doc.mapel)} • Kelas ${esc(doc.kelas)} • ${esc(doc.nama_guru)} (${esc(doc.nama_sekolah)})
          </div>
          <div class="doc-preview">${esc(doc.konten)}</div>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="doc-copy">📋 Salin Teks</button>
          <button type="button" class="btn btn-primary" id="doc-word">📄 Unduh Word (.doc)</button>
        `,
        onMount: () => {
          document.getElementById("doc-copy")?.addEventListener("click", async () => {
            await copyText(doc.konten);
            showToast("Isi dokumen disalin!", "success");
          });
          document.getElementById("doc-word")?.addEventListener("click", () => {
            downloadWordDoc(doc.judul, doc.judul, doc.konten);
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
