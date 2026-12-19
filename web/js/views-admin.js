import { esc, formatShortDate, openModal, showToast } from "./helpers.js";
import { generateUuid, hashPassword } from "./crypto.js";
import { sb } from "./supabase.js";

export function renderAdminUsersView(state) {
  const q = (state.userSearch || "").toLowerCase();
  const filtered = state.allUsers.filter((u) => {
    if (!q) return true;
    return `${u.full_name} ${u.email} ${u.school_name} ${u.status_code}`.toLowerCase().includes(q);
  });

  const quotaSetting = state.appSettings.find((s) => s.key === "daily_ai_quota_per_teacher");
  const currentQuota = quotaSetting?.value || "10";

  return `
    <div class="stack">
      <div class="card row-between">
        <div>
          <strong>⚡ Kuota Harian Asisten AI per Guru</strong>
          <div class="muted">Mengatur batas maksimal dokumen AI per guru per hari (sinkron ke semua HP Android).</div>
        </div>
        <div class="toolbar-group">
          <input type="number" min="1" max="200" class="input" style="width:90px;" id="admin-quota-input" value="${esc(currentQuota)}" />
          <button class="btn btn-primary" id="btn-save-quota">Simpan Kuota</button>
        </div>
      </div>

      <div class="toolbar">
        <div>
          <h3 style="margin:0;">Daftar Akun Guru & Admin (${filtered.length})</h3>
          <div class="muted">Tampilan ringkas per baris untuk memudahkan pencarian & manajemen ratusan akun.</div>
        </div>
        <input class="input" style="width:260px;" id="admin-user-search" placeholder="Cari nama / email / sekolah..." value="${esc(state.userSearch || "")}" />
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
                  <td>${esc(u.email)}</td>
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
    </div>
  `;
}

export function bindAdminUsersEvents(state, actions) {
  document.getElementById("admin-user-search")?.addEventListener("input", (e) => {
    state.userSearch = e.target.value;
    actions.render();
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
          <form id="reset-pw-form">
            <div class="field">
              <label>Kata Sandi Baru (minimal 6 karakter)</label>
              <input class="input" type="password" name="new_pw" minlength="6" required />
            </div>
          </form>
        `,
        footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="reset-pw-form" class="btn btn-primary">Simpan Sandi Baru</button>`,
        onMount: ({ close }) => {
          document.getElementById("m-cancel")?.addEventListener("click", close);
          document.getElementById("reset-pw-form")?.addEventListener("submit", async (e) => {
            e.preventDefault();
            const pw = String(new FormData(e.target).get("new_pw") || "");
            if (pw.length < 6) {
              showToast("Kata sandi minimal 6 karakter.", "error");
              return;
            }
            try {
              const hashed = await hashPassword(pw);
              await sb.patchEq("dsaku_users", "id", target.id, { password_hash: hashed });
              showToast(`Kata sandi ${target.full_name} berhasil direset.`, "success");
              close();
              await actions.refreshAll();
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

export function renderAdminMessagesView(state) {
  return `
    <div class="stack">
      <div class="card">
        <h3 style="margin:0 0 12px;">📢 Kirim Pesan / Pengumuman ke Guru</h3>
        <form id="admin-msg-form" class="stack" style="gap:10px;">
          <div class="grid-2">
            <div class="field"><label>Judul Pesan</label><input class="input" name="title" required placeholder="cth: Rapat Dewan Guru Jumat" /></div>
            <div class="field"><label>Tujuan</label>
              <select class="select" name="scope">
                <option value="ALL">Semua Sekolah</option>
                <option value="SCHOOL">Sekolah Ini (${esc(state.user.school_name || "-")})</option>
              </select>
            </div>
          </div>
          <div class="field"><label>Isi Pesan</label><textarea class="textarea" name="message" required placeholder="Tulis informasi untuk guru..."></textarea></div>
          <div class="row-between">
            <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;">
              <input type="checkbox" name="pinned" /> Sematkan di bagian atas (Pin)
            </label>
            <button type="submit" class="btn btn-primary">Kirim Pesan Sekarang</button>
          </div>
        </form>
      </div>

      <div class="card">
        <h3 style="margin:0 0 12px;">Riwayat Pesan Terkirim (${state.announcements.length})</h3>
        ${state.announcements.length === 0
          ? `<div class="muted">Belum ada pesan terkirim.</div>`
          : `<div class="stack" style="gap:10px;">
              ${state.announcements.map((a) => `
                <div style="padding:12px 14px;border-radius:12px;background:var(--surface-alt);display:flex;justify-content:space-between;gap:12px;">
                  <div>
                    <strong>${a.pinned ? "📌 " : ""}${esc(a.title)}</strong>
                    <div class="muted" style="margin-top:4px;white-space:pre-line;">${esc(a.message)}</div>
                    <div class="muted" style="font-size:11.5px;margin-top:4px;">Oleh ${esc(a.author_name)} • ${esc(formatShortDate(a.created_at_ms))}</div>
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
  document.getElementById("admin-msg-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const payload = {
      id: generateUuid(),
      school_name: fd.get("scope") === "ALL" ? "" : (state.user.school_name || ""),
      author_user_id: state.user.id,
      author_name: state.user.full_name,
      title: String(fd.get("title") || "").trim(),
      message: String(fd.get("message") || "").trim(),
      category_code: "PENGUMUMAN",
      pinned: fd.get("pinned") === "on",
      created_at_ms: Date.now()
    };
    try {
      await sb.upsert("dsaku_announcements", payload);
      showToast("Pesan berhasil dikirim ke seluruh guru.", "success");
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
