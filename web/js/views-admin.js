import { copyText, esc, formatShortDate, openModal, showToast } from "./helpers.js";
import { generateUuid, hashPassword } from "./crypto.js";
import { sb } from "./supabase.js";
import { getAiConfig } from "./ai-service.js";
import { openAiConfigModal } from "./views-ai.js";

function generateTempPasswordWeb() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = new Uint8Array(6);
  crypto.getRandomValues(bytes);
  let code = "";
  for (let i = 0; i < bytes.length; i++) {
    code += chars[bytes[i] % chars.length];
  }
  return `DSK-${code}`;
}

const PERF_ACTION_TYPES = new Set(["KELAS", "SISWA", "JADWAL", "PRESENSI", "JURNAL", "PENILAIAN"]);

function normalizeLogType(log) {
  const raw = String(log.action_type || log.action_code || "AKTIVITAS").toUpperCase();
  if (raw === "AI_GENERATE_WEB") return "GENERATE_AI";
  return raw;
}

function computeFunUserAwardsWeb(logs) {
  if (!Array.isArray(logs) || logs.length === 0) {
    return { spotlightAwards: [], userLabelMap: {} };
  }

  const accMap = new Map();
  for (const log of logs) {
    const key = String(log.user_id || log.user_email || log.user_name || "").trim().toLowerCase();
    if (!key) continue;
    const displayName = String(log.user_name || "Guru").trim() || "Guru";
    let acc = accMap.get(key);
    if (!acc) {
      acc = {
        userKey: key,
        userName: displayName,
        totalActions: 0,
        loginCount: 0,
        aiCount: 0,
        perfCount: 0,
        presensiCount: 0,
        earlyBirdCount: 0,
        nightOwlCount: 0,
        distinctTypes: new Set(),
        distinctDays: new Set()
      };
      accMap.set(key, acc);
    }
    if (acc.userName === "Guru" && displayName !== "Guru") acc.userName = displayName;
    const type = normalizeLogType(log);
    acc.totalActions += 1;
    acc.distinctTypes.add(type);
    if (type === "LOGIN") acc.loginCount += 1;
    if (type === "GENERATE_AI") acc.aiCount += 1;
    if (PERF_ACTION_TYPES.has(type)) acc.perfCount += 1;
    if (type === "PRESENSI") acc.presensiCount += 1;

    const ts = Number(log.created_at_ms || 0);
    if (ts > 0) {
      const d = new Date(ts);
      const dayKey = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
      acc.distinctDays.add(dayKey);
      const h = d.getHours();
      if (h >= 4 && h <= 7) acc.earlyBirdCount += 1;
      if (h >= 20 || h <= 3) acc.nightOwlCount += 1;
    }
  }

  const stats = Array.from(accMap.values());
  const spotlightAwards = [];
  const userLabelMap = {};

  const maxBy = (arr, scoreFn) => {
    let best = null;
    let bestScore = -1;
    for (const item of arr) {
      const s = scoreFn(item);
      if (s > bestScore) {
        bestScore = s;
        best = item;
      }
    }
    return best;
  };

  // 1. Si Paling Rajin Buka Aplikasi
  const mostActive = maxBy(stats, (a) => a.loginCount * 10000 + a.totalActions);
  if (mostActive && (mostActive.loginCount > 0 || mostActive.totalActions > 0)) {
    spotlightAwards.push({
      emoji: "🔥",
      userName: mostActive.userName,
      title: "Si Paling Rajin Buka Aplikasi",
      statText: mostActive.loginCount > 0
        ? `${mostActive.loginCount}x buka • ${mostActive.totalActions} aksi`
        : `${mostActive.totalActions} aktivitas`
    });
    userLabelMap[mostActive.userKey] = "🔥 Si Paling Rajin Buka Aplikasi";
  }

  // 2. Si Paling Banyak Buat Perangkat Ajar
  const topAi = maxBy(stats.filter((a) => a.aiCount > 0), (a) => a.aiCount);
  if (topAi) {
    spotlightAwards.push({
      emoji: "✨",
      userName: topAi.userName,
      title: "Si Paling Banyak Buat Perangkat Ajar",
      statText: `${topAi.aiCount} perangkat AI`
    });
    userLabelMap[topAi.userKey] = "✨ Si Paling Banyak Buat Perangkat Ajar";
  }

  // 3. Si Paling Disiplin Administrasi
  const topPerf = maxBy(stats.filter((a) => a.perfCount > 0), (a) => a.perfCount);
  if (topPerf) {
    spotlightAwards.push({
      emoji: "📋",
      userName: topPerf.userName,
      title: "Si Paling Disiplin Administrasi",
      statText: `${topPerf.perfCount} catatan kinerja`
    });
    if (!userLabelMap[topPerf.userKey]) userLabelMap[topPerf.userKey] = "📋 Si Paling Disiplin Administrasi";
  }

  // 4. Si Paling Serba Bisa
  const topVersatile = maxBy(stats.filter((a) => a.distinctTypes.size >= 2), (a) => a.distinctTypes.size);
  if (topVersatile) {
    spotlightAwards.push({
      emoji: "🎯",
      userName: topVersatile.userName,
      title: "Si Paling Serba Bisa",
      statText: `${topVersatile.distinctTypes.size} jenis fitur dipakai`
    });
    if (!userLabelMap[topVersatile.userKey]) userLabelMap[topVersatile.userKey] = "🎯 Si Paling Serba Bisa";
  }

  // 5. Si Paling Konsisten Tiap Hari
  const topConsistent = maxBy(stats.filter((a) => a.distinctDays.size >= 2), (a) => a.distinctDays.size);
  if (topConsistent) {
    spotlightAwards.push({
      emoji: "📅",
      userName: topConsistent.userName,
      title: "Si Paling Konsisten Tiap Hari",
      statText: `Aktif di ${topConsistent.distinctDays.size} hari berbeda`
    });
    if (!userLabelMap[topConsistent.userKey]) userLabelMap[topConsistent.userKey] = "📅 Si Paling Konsisten";
  }

  // 6. Si Paling Subuh
  const topEarly = maxBy(stats.filter((a) => a.earlyBirdCount > 0), (a) => a.earlyBirdCount);
  if (topEarly) {
    spotlightAwards.push({
      emoji: "🌅",
      userName: topEarly.userName,
      title: "Si Paling Subuh (Pejuang Pagi)",
      statText: `${topEarly.earlyBirdCount}x aktif sebelum 08.00`
    });
    if (!userLabelMap[topEarly.userKey]) userLabelMap[topEarly.userKey] = "🌅 Si Paling Subuh";
  }

  // 7. Si Paling Lembur
  const topNight = maxBy(stats.filter((a) => a.nightOwlCount > 0), (a) => a.nightOwlCount);
  if (topNight) {
    spotlightAwards.push({
      emoji: "🦉",
      userName: topNight.userName,
      title: "Si Paling Lembur (Pejuang Malam)",
      statText: `${topNight.nightOwlCount}x aktif di atas 20.00`
    });
    if (!userLabelMap[topNight.userKey]) userLabelMap[topNight.userKey] = "🦉 Si Paling Lembur";
  }

  // Fun fallback badges for every other active teacher
  for (const acc of stats) {
    if (!userLabelMap[acc.userKey]) {
      if (acc.aiCount >= 2) userLabelMap[acc.userKey] = "🤖 Sobat Setia Asisten AI";
      else if (acc.presensiCount >= 1) userLabelMap[acc.userKey] = "✅ Juragan Absensi Kelas";
      else if (acc.perfCount >= 2) userLabelMap[acc.userKey] = "📘 Guru Tertib & Rapi";
      else if (acc.nightOwlCount >= 1) userLabelMap[acc.userKey] = "🌙 Pejuang Persiapan Malam";
      else if (acc.earlyBirdCount >= 1) userLabelMap[acc.userKey] = "☀️ Guru Semangat Pagi";
      else if (acc.loginCount >= 2) userLabelMap[acc.userKey] = "⚡ Guru Gercep Pantau Aplikasi";
      else userLabelMap[acc.userKey] = "🌟 Bintang Guru Aktif";
    }
  }

  return { spotlightAwards, userLabelMap };
}

/* ==========================================================================
   ADMIN: KELOLA AKUN, KUOTA AI & LOG AKTIVITAS GURU (1:1 Android Admin)
   ========================================================================== */
export function renderAdminUsersView(state) {
  const tab = state.adminUsersTab || "accounts";
  const q = (state.userSearch || "").toLowerCase();
  const filtered = state.allUsers.filter((u) => {
    if (!q) return true;
    return `${u.full_name} ${u.email} ${u.school_name} ${u.status_code}`.toLowerCase().includes(q);
  });

  const quotaSetting = state.appSettings.find((s) => s.key === "daily_ai_quota_per_teacher");
  const currentQuota = quotaSetting?.value || "10";
  const aiCfg = getAiConfig();
  const pendingCount = state.allUsers.filter((u) => u.status_code === "PENDING").length;
  const approvedCount = state.allUsers.filter((u) => u.status_code === "APPROVED").length;

  return `
    <div class="stack">
      <div class="row-between">
        <div class="subtab-bar">
          <button class="subtab-btn ${tab === "accounts" ? "active" : ""}" data-admin-utab="accounts">🛡 Akun & Kuota AI (${state.allUsers.length})</button>
          <button class="subtab-btn ${tab === "logs" ? "active" : ""}" data-admin-utab="logs">📈 Log Aktivitas Guru (${state.activityLogs.length})</button>
        </div>
        <div class="toolbar-group">
          <span class="pill pill-green">Aktif: ${approvedCount}</span>
          ${pendingCount > 0 ? `<span class="pill pill-amber">Menunggu: ${pendingCount}</span>` : ""}
        </div>
      </div>

      ${tab === "accounts" ? `
        <div class="card row-between">
          <div>
            <strong>⚡ Kuota Harian Asisten AI per Guru</strong>
            <div class="muted">Mengatur batas maksimal dokumen AI per guru per hari (sinkron ke seluruh HP Android).</div>
          </div>
          <div class="toolbar-group">
            <input type="number" min="1" max="200" class="input" style="width:90px;" id="admin-quota-input" value="${esc(currentQuota)}" />
            <button class="btn btn-primary" id="btn-save-quota">Simpan Kuota</button>
          </div>
        </div>

        <div class="card row-between">
          <div>
            <strong>🔑 Pengaturan Kunci API Asisten AI (Khusus Admin)</strong>
            <div class="muted">Hanya Admin yang dapat melihat &amp; mengatur kunci API Gemini / Proxy AI. Pengaturan ini disembunyikan dari seluruh akun guru.</div>
          </div>
          <div class="toolbar-group">
            <span class="pill ${aiCfg.configured ? "pill-green" : "pill-amber"}">
              ${aiCfg.source === "deploy" ? "● Aktif (GitHub Secrets)" : aiCfg.source === "browser" ? "● Aktif (Perangkat Admin)" : "⚠ Belum Diatur"}
            </span>
            <button class="btn btn-outline" id="btn-admin-open-ai-cfg">⚙ Atur Kunci API</button>
          </div>
        </div>

        <div class="toolbar">
          <div>
            <h3 style="margin:0;">Daftar Akun Guru & Admin (${filtered.length})</h3>
            <div class="muted">Tampilan ringkas per baris untuk mengelola ratusan akun guru dengan cepat.</div>
          </div>
          <input class="input search-input" id="admin-user-search" placeholder="Cari nama / email / sekolah..." value="${esc(state.userSearch || "")}" />
        </div>

        <div class="table-wrap">
          <table>
            <thead><tr><th>Nama & Sekolah</th><th>Email</th><th>Peran</th><th>Status</th><th>Aksi</th></tr></thead>
            <tbody>
              ${filtered.map((u) => {
                const badge = u.status_code === "APPROVED" ? "pill-green" : u.status_code === "PENDING" ? "pill-amber" : "pill-rose";
                const isSelf = u.id === state.user.id;
                return `
                  <tr>
                    <td><strong>${esc(u.full_name)}</strong><div class="muted">${esc(u.school_name || "-")} • ${esc(u.jenjang_code || "SD")}</div></td>
                    <td>
                      <div>${esc(u.email)}</div>
                      <div class="muted" style="font-size:11px;">🔒 Sandi terenkripsi (PBKDF2)</div>
                    </td>
                    <td><span class="pill pill-primary">${esc(u.role_code)}</span></td>
                    <td><span class="pill ${badge}">${esc(u.status_code)}</span></td>
                    <td>
                      <div class="toolbar-group">
                        ${u.status_code !== "APPROVED" ? `<button class="btn btn-success btn-sm" data-u-status="${esc(u.id)}" data-val="APPROVED">Setujui</button>` : ""}
                        ${!isSelf && u.status_code === "APPROVED" ? `<button class="btn btn-outline btn-sm" data-u-status="${esc(u.id)}" data-val="SUSPENDED">Nonaktifkan</button>` : ""}
                        <button class="btn btn-outline btn-sm" data-u-reset="${esc(u.id)}">Reset Sandi</button>
                        ${!isSelf ? `<button class="btn btn-danger btn-sm" data-u-del="${esc(u.id)}">Hapus</button>` : ""}
                      </div>
                    </td>
                  </tr>
                `;
              }).join("")}
            </tbody>
          </table>
        </div>
      ` : (() => {
        const { spotlightAwards, userLabelMap } = computeFunUserAwardsWeb(state.activityLogs);
        return `
        ${spotlightAwards.length > 0 ? `
          <div class="card">
            <div style="margin-bottom:12px;">
              <h3 style="margin:0;font-size:16px;font-weight:900;">🏆 Gelar Lucu Pengguna Teraktif</h3>
              <div class="muted">Julukan seru otomatis berdasarkan keaktifan guru di aplikasi Web &amp; Android.</div>
            </div>
            <div class="award-spotlight-grid">
              ${spotlightAwards.map((aw) => `
                <div class="award-card">
                  <div class="award-emoji">${aw.emoji}</div>
                  <div style="min-width:0;">
                    <div style="font-size:13px;font-weight:900;line-height:1.3;">${esc(aw.userName)}, ${esc(aw.title)}</div>
                    <div class="muted" style="font-size:11.5px;margin-top:2px;font-weight:700;">${esc(aw.statText)}</div>
                  </div>
                </div>
              `).join("")}
            </div>
          </div>
        ` : ""}

        <div class="card">
          <div class="row-between" style="margin-bottom:12px;">
            <div>
              <h3 style="margin:0;font-size:16px;font-weight:900;">📈 Riwayat Aktivitas Guru Terbaru</h3>
              <div class="muted">Memantau pembuatan perangkat ajar AI dan aktivitas guru yang tersinkron dari Android &amp; Web.</div>
            </div>
            <button class="btn btn-outline btn-sm" data-action="sync">↻ Segarkan Log</button>
          </div>
          ${state.activityLogs.length === 0
            ? `<div class="empty-box">Belum ada catatan aktivitas di tabel <code>dsaku_activity_logs</code>.</div>`
            : `<div class="table-wrap">
                <table>
                  <thead><tr><th>Waktu</th><th>Guru &amp; Gelar Lucu</th><th>Jenis Aktivitas</th><th>Judul &amp; Detail</th></tr></thead>
                  <tbody>
                    ${state.activityLogs.map((log) => {
                      const uKey = String(log.user_id || log.user_email || log.user_name || "").trim().toLowerCase();
                      const funBadge = userLabelMap[uKey] || "";
                      const typeLabel = normalizeLogType(log);
                      const titleText = log.action_title || log.feature_code || "-";
                      return `
                        <tr>
                          <td class="muted" style="white-space:nowrap;">${esc(formatShortDate(log.created_at_ms))}</td>
                          <td>
                            <strong>${esc(log.user_name || "Guru")}</strong>
                            ${funBadge ? `<div><span class="award-label-pill">${esc(funBadge)}</span></div>` : ""}
                            <div class="muted" style="font-size:11.5px;margin-top:2px;">${esc(log.school_name || log.user_email || "-")}</div>
                          </td>
                          <td><span class="pill pill-primary">${esc(typeLabel)}</span></td>
                          <td><strong>${esc(titleText)}</strong><div class="muted">${esc(log.detail || "")}</div></td>
                        </tr>
                      `;
                    }).join("")}
                  </tbody>
                </table>
              </div>`
          }
        </div>
        `;
      })()}
    </div>
  `;
}

export function bindAdminUsersEvents(state, actions) {
  document.querySelectorAll("[data-admin-utab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.adminUsersTab = btn.dataset.adminUtab;
      actions.render();
    });
  });

  document.getElementById("admin-user-search")?.addEventListener("input", (e) => {
    state.userSearch = e.target.value;
    actions.render();
  });

  document.getElementById("btn-admin-open-ai-cfg")?.addEventListener("click", () => {
    if (state.user?.role_code === "ADMIN") {
      openAiConfigModal(state, () => actions.render());
    }
  });

  document.getElementById("btn-save-quota")?.addEventListener("click", async () => {
    const val = Math.max(1, Math.min(200, parseInt(document.getElementById("admin-quota-input")?.value, 10) || 10));
    try {
      await sb.upsert("dsaku_app_settings", {
        key: "daily_ai_quota_per_teacher",
        value: String(val),
        updated_by: state.user.full_name,
        updated_at_ms: Date.now()
      }, "key");
      showToast(`Kuota AI harian diperbarui menjadi ${val} dokumen/hari.`, "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.querySelectorAll("[data-u-status]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        await sb.patchEq("dsaku_users", "id", btn.dataset.uStatus, { status_code: btn.dataset.val });
        showToast("Status akun diperbarui.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });

  document.querySelectorAll("[data-u-reset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = state.allUsers.find((u) => u.id === btn.dataset.uReset);
      if (!target) return;
      openModal({
        title: `Reset Sandi: ${target.full_name}`,
        bodyHtml: `
          <form id="reset-pw-form" class="stack" style="gap:10px;">
            <div class="card-soft" style="font-size:12.5px;line-height:1.5;">
              🔒 <strong>Keamanan Privasi:</strong> Kata sandi lama guru tersimpan dalam bentuk <em>hash</em> satu arah sehingga tidak dapat dilihat siapa pun. Buat sandi sementara baru di bawah lalu bagikan ke guru.
            </div>
            <div class="field" style="margin:0;">
              <label>Kata Sandi Sementara Baru (min. 6 karakter)</label>
              <div style="display:flex;gap:8px;align-items:center;">
                <div class="pw-wrap" style="flex:1;">
                  <input class="input" type="text" name="new_pw" id="admin-reset-pw-input" minlength="6" required placeholder="Ketik atau klik Buat Otomatis" />
                  <button type="button" class="pw-toggle-btn" id="admin-toggle-reset-pw" aria-label="Lihat/Sembunyikan Sandi">👁</button>
                </div>
                <button type="button" class="btn btn-outline btn-sm" id="admin-gen-temp-pw">🎲 Buat Otomatis</button>
              </div>
            </div>
          </form>
        `,
        footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="reset-pw-form" class="btn btn-primary">💾 Simpan Sandi Baru</button>`,
        onMount: ({ close }) => {
          const inp = document.getElementById("admin-reset-pw-input");
          document.getElementById("m-cancel")?.addEventListener("click", close);
          document.getElementById("admin-toggle-reset-pw")?.addEventListener("click", () => {
            if (!inp) return;
            inp.type = inp.type === "password" ? "text" : "password";
          });
          document.getElementById("admin-gen-temp-pw")?.addEventListener("click", () => {
            if (!inp) return;
            inp.type = "text";
            inp.value = generateTempPasswordWeb();
          });
          document.getElementById("reset-pw-form")?.addEventListener("submit", async (e) => {
            e.preventDefault();
            const pw = String(new FormData(e.target).get("new_pw") || "").trim();
            if (pw.length < 6) {
              showToast("Kata sandi minimal 6 karakter.", "error");
              return;
            }
            try {
              const hashed = await hashPassword(pw);
              await sb.patchEq("dsaku_users", "id", target.id, { password_hash: hashed });
              await actions.refreshAll();
              const shareText = [
                `Halo Bapak/Ibu ${target.full_name},`,
                `Kata sandi akun D'SAKU GURU Anda telah direset oleh Admin Sekolah.`,
                ``,
                `Email: ${target.email}`,
                `Sandi Sementara: ${pw}`,
                ``,
                `Silakan masuk lalu segera ganti kata sandi Anda di menu Profil & Pengaturan.`
              ].join("\n");
              openModal({
                title: "✅ Sandi Sementara Berhasil Disimpan",
                bodyHtml: `
                  <div class="stack" style="gap:10px;">
                    <div class="muted">Sandi ini hanya ditampilkan <strong>sekali</strong> di layar ini dan tersimpan terenkripsi di server. Segera salin atau kirim ke guru:</div>
                    <div class="card-soft stack" style="gap:6px;">
                      <div><span class="muted">Nama:</span> <strong>${esc(target.full_name)}</strong></div>
                      <div><span class="muted">Email:</span> <strong>${esc(target.email)}</strong></div>
                      <div><span class="muted">Sandi Sementara:</span> <strong style="font-size:16px;letter-spacing:0.6px;color:var(--primary);">${esc(pw)}</strong></div>
                    </div>
                  </div>
                `,
                footerHtml: `
                  <button type="button" class="btn btn-outline" id="res-copy-btn">📋 Salin Info Login</button>
                  <button type="button" class="btn btn-success" id="res-wa-btn">💬 Kirim via WhatsApp</button>
                  <button type="button" class="btn btn-primary" id="res-done-btn">Selesai</button>
                `,
                onMount: ({ close: closeResult }) => {
                  document.getElementById("res-copy-btn")?.addEventListener("click", async () => {
                    await copyText(shareText);
                    showToast("Info login sementara disalin ke clipboard!", "success");
                  });
                  document.getElementById("res-wa-btn")?.addEventListener("click", () => {
                    window.open(`https://api.whatsapp.com/send?text=${encodeURIComponent(shareText)}`, "_blank", "noopener");
                  });
                  document.getElementById("res-done-btn")?.addEventListener("click", closeResult);
                }
              });
            } catch (err) {
              showToast(err.message, "error");
            }
          });
        }
      });
    });
  });

  document.querySelectorAll("[data-u-del]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus akun guru ini secara permanen?")) return;
      try {
        await sb.deleteEq("dsaku_users", "id", btn.dataset.uDel);
        showToast("Akun dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}

/* ==========================================================================
   ADMIN: KIRIM PESAN — Semua Sekolah, Sekolah Ini, atau Guru Tertentu
   ========================================================================== */
function formatRecipientBadge(schoolName) {
  const s = String(schoolName || "").trim();
  if (!s) return `<span class="pill pill-primary">Semua Guru</span>`;
  if (s.startsWith("USER:")) {
    const parts = s.slice(5).split("|");
    const name = parts[1] || parts[0];
    return `<span class="pill pill-gold">👤 Khusus: ${esc(name)}</span>`;
  }
  return `<span class="pill pill-blue">🏫 ${esc(s)}</span>`;
}

export function renderAdminMessagesView(state) {
  const scope = state.adminMsgScope || "ALL";
  const teachers = state.allUsers.filter((u) => u.id !== state.user.id);

  return `
    <div class="stack">
      <div class="card">
        <h3 style="margin:0 0 12px;font-weight:900;">📢 Kirim Pesan / Pengumuman ke Guru</h3>
        <form id="admin-msg-form" class="stack" style="gap:10px;">
          <div class="grid-2">
            <div class="field" style="margin:0;"><label>Judul Pesan</label><input class="input" name="title" required placeholder="cth: Rapat Dewan Guru Jumat" /></div>
            <div class="field" style="margin:0;"><label>Kategori</label>
              <select class="select" name="category_code">
                <option value="PENGUMUMAN">📢 Pengumuman</option>
                <option value="PENTING">⚠ Penting / Mendesak</option>
                <option value="INFORMASI">ℹ Informasi Umum</option>
                <option value="TUGAS">📋 Tugas / Administrasi</option>
              </select>
            </div>
          </div>

          <div class="grid-2">
            <div class="field" style="margin:0;"><label>Tujuan Penerima</label>
              <select class="select" name="scope" id="admin-msg-scope">
                <option value="ALL" ${scope === "ALL" ? "selected" : ""}>🌐 Semua Guru (Semua Sekolah)</option>
                <option value="SCHOOL" ${scope === "SCHOOL" ? "selected" : ""}>🏫 Sekolah Ini (${esc(state.user.school_name || "-")})</option>
                <option value="USER" ${scope === "USER" ? "selected" : ""}>👤 Guru Tertentu (Pesan Pribadi)</option>
              </select>
            </div>
            ${scope === "USER" ? `
              <div class="field" style="margin:0;"><label>Pilih Guru Penerima</label>
                <select class="select" name="target_user" required>
                  ${teachers.length === 0
                    ? `<option value="">Belum ada akun guru lain</option>`
                    : teachers.map((t) => `<option value="${esc(t.id)}|${esc(t.full_name)}">${esc(t.full_name)} (${esc(t.school_name || t.email)})</option>`).join("")}
                </select>
              </div>
            ` : `<div></div>`}
          </div>

          <div class="field" style="margin:0;"><label>Isi Pesan</label><textarea class="textarea" name="message" required placeholder="Tulis informasi untuk guru..."></textarea></div>
          <div class="row-between">
            <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;">
              <input type="checkbox" name="pinned" /> Sematkan di bagian atas (Pin)
            </label>
            <button type="submit" class="btn btn-primary">📨 Kirim Pesan Sekarang</button>
          </div>
        </form>
      </div>

      <div class="card">
        <h3 style="margin:0 0 12px;font-weight:900;">Riwayat Pesan Terkirim (${state.announcements.length})</h3>
        ${state.announcements.length === 0
          ? `<div class="muted">Belum ada pesan terkirim.</div>`
          : `<div class="stack" style="gap:10px;">
              ${state.announcements.map((a) => `
                <div class="card-soft" style="display:flex;justify-content:space-between;gap:12px;align-items:flex-start;">
                  <div>
                    <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin-bottom:4px;">
                      <strong>${a.pinned ? "📌 " : ""}${esc(a.title)}</strong>
                      <span class="pill pill-primary">${esc(a.category_code || "PENGUMUMAN")}</span>
                      ${formatRecipientBadge(a.school_name)}
                    </div>
                    <div class="muted" style="white-space:pre-line;">${esc(a.message)}</div>
                    <div class="muted" style="font-size:11.5px;margin-top:5px;">Oleh ${esc(a.author_name)} • ${esc(formatShortDate(a.created_at_ms))}</div>
                  </div>
                  <button class="btn btn-danger btn-sm" data-del-msg="${esc(a.id)}">Hapus</button>
                </div>
              `).join("")}
            </div>`
        }
      </div>
    </div>
  `;
}

export function bindAdminMessagesEvents(state, actions) {
  document.getElementById("admin-msg-scope")?.addEventListener("change", (e) => {
    state.adminMsgScope = e.target.value;
    actions.render();
  });

  document.getElementById("admin-msg-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const scope = String(fd.get("scope") || "ALL");
    let targetSchoolName = "";
    if (scope === "SCHOOL") {
      targetSchoolName = state.user.school_name || "";
    } else if (scope === "USER") {
      const targetUser = String(fd.get("target_user") || "").trim();
      if (!targetUser) {
        showToast("Pilih guru penerima terlebih dahulu.", "error");
        return;
      }
      targetSchoolName = `USER:${targetUser}`;
    }

    const payload = {
      id: generateUuid(),
      school_name: targetSchoolName,
      author_user_id: state.user.id,
      author_name: state.user.full_name,
      title: String(fd.get("title") || "").trim(),
      message: String(fd.get("message") || "").trim(),
      category_code: String(fd.get("category_code") || "PENGUMUMAN"),
      pinned: fd.get("pinned") === "on",
      created_at_ms: Date.now()
    };
    try {
      await sb.upsert("dsaku_announcements", payload);
      showToast("Pesan berhasil dikirim!", "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.querySelectorAll("[data-del-msg]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus pengumuman ini?")) return;
      try {
        await sb.deleteEq("dsaku_announcements", "id", btn.dataset.delMsg);
        showToast("Pengumuman dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}
