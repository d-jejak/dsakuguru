/**
 * D'SAKU GURU Web — Upgrade Kuota AI via Transfer BRI / QRIS + Konfirmasi Admin
 * Sinkron 1:1 dengan Android melalui Supabase `dsaku_app_settings`:
 *  - key: `upgrade_payment_config`
 *  - key: `upgrade_req_{userId}`
 *  - approval otomatis memperbarui `ai_quota_policy.perUserLimits[userId]`
 */
import { generateUuid } from "./crypto.js";
import { copyText, esc, formatShortDate, openModal, showToast } from "./helpers.js";
import { sb } from "./supabase.js";

const CLOUD_CONFIG_KEY = "upgrade_payment_config";
const CLOUD_REQ_PREFIX = "upgrade_req_";
const QUOTA_POLICY_KEY = "ai_quota_policy";
const DEFAULT_MEMBER_GROUP_URL = "https://chat.whatsapp.com/CGGzg6OoQZnLnBgmOkmFo9";

export const DEFAULT_UPGRADE_PACKAGES = [
  { id: "HEMAT_5", name: "Paket Hemat", dailyLimit: 5, priceRupiah: 15000, durationLabel: "30 Hari", description: "Cocok untuk kebutuhan harian normal guru." },
  { id: "PRO_15", name: "Paket Pro", dailyLimit: 15, priceRupiah: 25000, durationLabel: "30 Hari", description: "Lega untuk wali kelas, mapel, ujian & rapor." },
  { id: "FAIR_30", name: "Paket Tanpa Batas (Fair Use)", dailyLimit: 30, priceRupiah: 49000, durationLabel: "30 Hari", description: "Kuota tinggi 30 dok/hari (fair use) untuk pemakaian intensif." }
];

function formatRupiah(amount) {
  return "Rp " + Number(amount || 0).toLocaleString("id-ID");
}

function quotaLabel(limit) {
  return Number(limit) === -1 ? "Tanpa Batas / hari" : `${limit} dokumen / hari`;
}

function computeUniqueCode(userId, tsMs) {
  const s = String(userId || "");
  let h = 0;
  for (let i = 0; i < s.length; i++) {
    h = ((h << 5) - h + s.charCodeAt(i)) | 0;
  }
  const seed = (Math.abs(h) + Math.floor(tsMs / 1000)) % 900;
  return 100 + seed;
}

function stripDataUrlPrefix(b64) {
  const raw = String(b64 || "").trim();
  const idx = raw.indexOf("base64,");
  return idx >= 0 ? raw.slice(idx + 7) : raw;
}

function toImgSrc(b64) {
  const raw = String(b64 || "").trim();
  if (!raw) return "";
  if (raw.startsWith("data:image/")) return raw;
  return `data:image/jpeg;base64,${raw}`;
}

function normalizeWaPhone(num) {
  const d = String(num || "").replace(/\D/g, "");
  if (!d) return "";
  if (d.startsWith("0")) return "62" + d.slice(1);
  return d;
}

export function getUpgradeConfigFromState(state) {
  const row = (state.appSettings || []).find((s) => s.key === CLOUD_CONFIG_KEY);
  const base = {
    bankName: "BRI",
    accountNumber: "",
    accountHolder: "",
    adminWhatsapp: "",
    qrisImageBase64: "",
    memberGroupUrl: DEFAULT_MEMBER_GROUP_URL,
    note: "Sertakan nominal persis (termasuk 3 digit kode unik) agar verifikasi Admin lebih cepat.",
    packages: DEFAULT_UPGRADE_PACKAGES,
    updatedBy: "",
    updatedAtMs: 0
  };
  if (!row?.value) return base;
  try {
    const p = JSON.parse(row.value);
    if (!p || typeof p !== "object") return base;
    return {
      ...base,
      bankName: p.bankName || "BRI",
      accountNumber: p.accountNumber || "",
      accountHolder: p.accountHolder || "",
      adminWhatsapp: p.adminWhatsapp || "",
      qrisImageBase64: p.qrisImageBase64 || "",
      memberGroupUrl: String(p.memberGroupUrl || "").trim() || DEFAULT_MEMBER_GROUP_URL,
      note: p.note || base.note,
      packages: Array.isArray(p.packages) && p.packages.length ? p.packages : DEFAULT_UPGRADE_PACKAGES,
      updatedBy: p.updatedBy || "",
      updatedAtMs: Number(p.updatedAtMs || 0)
    };
  } catch {
    return base;
  }
}

export function getUpgradeRequestsFromState(state) {
  const list = [];
  for (const row of state.appSettings || []) {
    if (!String(row.key || "").startsWith(CLOUD_REQ_PREFIX)) continue;
    try {
      const p = JSON.parse(row.value || "{}");
      if (p && p.userId) list.push(p);
    } catch {
      // ignore malformed row
    }
  }
  return list.sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));
}

function upsertSettingInState(state, key, value, updatedBy, updatedAtMs) {
  if (!Array.isArray(state.appSettings)) state.appSettings = [];
  const idx = state.appSettings.findIndex((s) => s.key === key);
  const item = { key, value, updated_by: updatedBy, updated_at_ms: updatedAtMs };
  if (idx >= 0) state.appSettings[idx] = item;
  else state.appSettings.push(item);
}

async function compressImageToRawBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Gagal membaca file gambar."));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("Format gambar QRIS tidak valid."));
      img.onload = () => {
        const maxSide = 720;
        const scale = Math.min(1, maxSide / Math.max(img.width, img.height));
        const canvas = document.createElement("canvas");
        canvas.width = Math.max(1, Math.round(img.width * scale));
        canvas.height = Math.max(1, Math.round(img.height * scale));
        const ctx = canvas.getContext("2d");
        ctx.fillStyle = "#FFFFFF";
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        const dataUrl = canvas.toDataURL("image/jpeg", 0.78);
        resolve(stripDataUrlPrefix(dataUrl));
      };
      img.src = String(reader.result || "");
    };
    reader.readAsDataURL(file);
  });
}

function buildWaConfirmUrl(config, req) {
  const wa = normalizeWaPhone(config.adminWhatsapp);
  if (!wa) return "";
  const msg =
    `Halo Admin D'SAKU GURU, saya ingin konfirmasi pembayaran upgrade kuota AI:\n` +
    `• Nama: ${req.userName}\n` +
    `• Email: ${req.userEmail}\n` +
    `• Paket: ${req.packageName} (${quotaLabel(req.dailyLimit)})\n` +
    `• Metode: ${req.method === "QRIS" ? "QRIS" : config.bankName}\n` +
    `• Total Transfer: ${formatRupiah(req.totalAmountRupiah)}\n` +
    `• Nama Pengirim: ${req.senderName || "-"}\n` +
    (req.note ? `• Catatan: ${req.note}\n` : "") +
    `Mohon diverifikasi. Terima kasih!`;
  return `https://wa.me/${wa}?text=${encodeURIComponent(msg)}`;
}

/* ==========================================================================
   TEACHER MODAL: UPGRADE KUOTA AI (BRI / QRIS)
   ========================================================================== */
export async function openUpgradePaymentModal(state, actions) {
  const user = state.user;
  if (!user) return;

  try {
    const fresh = await sb.select("dsaku_app_settings", {
      key: `in.("${CLOUD_CONFIG_KEY}","${CLOUD_REQ_PREFIX}${user.id}")`
    });
    if (Array.isArray(fresh)) {
      for (const row of fresh) {
        upsertSettingInState(state, row.key, row.value, row.updated_by, row.updated_at_ms);
      }
    }
  } catch {
    // use cached appSettings
  }

  const config = getUpgradeConfigFromState(state);
  const existingRow = (state.appSettings || []).find((s) => s.key === `${CLOUD_REQ_PREFIX}${user.id}`);
  let latestReq = null;
  if (existingRow?.value) {
    try { latestReq = JSON.parse(existingRow.value); } catch { latestReq = null; }
  }

  let selectedPkgId = config.packages[1]?.id || config.packages[0]?.id || "PRO_15";
  let selectedMethod = config.accountNumber ? "BRI" : (config.qrisImageBase64 ? "QRIS" : "BRI");
  const sessionCode = computeUniqueCode(user.id, Date.now());

  const getSelectedPkg = () => config.packages.find((p) => p.id === selectedPkgId) || config.packages[0];

  const renderBody = () => {
    const pkg = getSelectedPkg();
    const total = Number(pkg.priceRupiah || 0) + sessionCode;
    const isBriReady = Boolean(config.accountNumber && config.accountHolder);
    const isQrisReady = Boolean(config.qrisImageBase64);
    const memberUrl = String(config.memberGroupUrl || "").trim() || DEFAULT_MEMBER_GROUP_URL;
    const statusBadge = latestReq
      ? latestReq.status === "APPROVED"
        ? `<div class="card-soft" style="padding:12px;border:1px solid #16a34a;background:rgba(22,163,74,.08);margin-bottom:12px;display:flex;flex-direction:column;gap:8px;">
             <div>
               <strong style="color:#15803d;">✅ Pengajuan terakhir disetujui</strong>
               <div class="muted" style="font-size:12px;">${esc(latestReq.packageName)} (${esc(quotaLabel(latestReq.dailyLimit))}) aktif.</div>
             </div>
             <div style="border-top:1px solid rgba(22,163,74,.25);padding-top:8px;display:flex;flex-direction:column;gap:6px;">
               <strong style="color:#15803d;font-size:12.5px;">👥 Grup WhatsApp Khusus Member</strong>
               <div class="muted" style="font-size:11.5px;">Terima kasih sudah upgrade &amp; disetujui Admin. Gabung ke grup khusus member melalui tautan berikut:</div>
               <div style="display:flex;gap:8px;flex-wrap:wrap;">
                 <a class="btn btn-success btn-sm" target="_blank" rel="noopener" href="${esc(memberUrl)}">Gabung Grup Member WA</a>
                 <button type="button" class="btn btn-outline btn-sm" id="upg-copy-member-group" data-member-url="${esc(memberUrl)}">Salin Link Grup</button>
               </div>
             </div>
           </div>`
        : latestReq.status === "REJECTED"
          ? `<div class="card-soft" style="padding:10px 12px;border:1px solid #e11d48;background:rgba(225,29,72,.08);margin-bottom:12px;">
               <strong style="color:#be123c;">⚠ Pengajuan terakhir ditolak</strong>
               <div class="muted" style="font-size:12px;">Silakan periksa transfer dan ajukan ulang atau hubungi Admin.</div>
             </div>`
          : `<div class="card-soft" style="padding:10px 12px;border:1px solid #d97706;background:rgba(217,119,6,.08);margin-bottom:12px;">
               <strong style="color:#b45309;">⏳ Menunggu konfirmasi Admin</strong>
               <div class="muted" style="font-size:12px;">${esc(latestReq.packageName)} • ${esc(formatRupiah(latestReq.totalAmountRupiah))}</div>
               ${buildWaConfirmUrl(config, latestReq) ? `<a class="btn btn-success btn-sm" style="margin-top:8px;display:inline-flex;" target="_blank" rel="noopener" href="${esc(buildWaConfirmUrl(config, latestReq))}">💬 Konfirmasi WA Admin</a>` : ""}
             </div>`
      : "";

    return `
      <div id="upg-modal-content" class="stack" style="gap:12px;">
        ${statusBadge}
        ${(!isBriReady && !isQrisReady) ? `
          <div class="card-soft" style="padding:12px;border:1px solid #d97706;background:rgba(217,119,6,.08);">
            <strong>⚠ Rekening BRI / QRIS belum diatur Admin</strong>
            <div class="muted" style="font-size:12px;">Admin perlu mengisi nomor rekening BRI atau gambar QRIS di menu <strong>Admin → Upgrade</strong>.</div>
          </div>
        ` : ""}
        <div>
          <label style="font-size:12.5px;font-weight:800;display:block;margin-bottom:6px;">1. Pilih Paket Kuota Harian</label>
          <div class="stack" style="gap:8px;">
            ${config.packages.map((p) => {
              const active = p.id === selectedPkgId;
              return `
                <button type="button" class="card-soft" data-upg-pkg="${esc(p.id)}"
                  style="width:100%;text-align:left;padding:10px 12px;cursor:pointer;border:2px solid ${active ? "var(--primary)" : "var(--border)"};background:${active ? "rgba(109,40,217,.08)" : "var(--surface)"};">
                  <div class="row-between" style="gap:8px;">
                    <div>
                      <strong style="font-size:13.5px;">${esc(p.name)}</strong>
                      <div class="muted" style="font-size:11.5px;">${esc(quotaLabel(p.dailyLimit))} • ${esc(p.durationLabel || "30 Hari")}</div>
                    </div>
                    <span class="pill pill-primary">${esc(formatRupiah(p.priceRupiah))}</span>
                  </div>
                </button>
              `;
            }).join("")}
          </div>
        </div>

        <div>
          <label style="font-size:12.5px;font-weight:800;display:block;margin-bottom:6px;">2. Metode Pembayaran</label>
          <div class="subtab-bar">
            <button type="button" class="subtab-btn ${selectedMethod === "BRI" ? "active" : ""}" data-upg-method="BRI">🏦 Transfer ${esc(config.bankName)}</button>
            <button type="button" class="subtab-btn ${selectedMethod === "QRIS" ? "active" : ""}" data-upg-method="QRIS">📱 Scan QRIS</button>
          </div>
        </div>

        <div class="card-soft" style="padding:12px;">
          <div class="row-between" style="gap:8px;margin-bottom:8px;">
            <div>
              <div class="muted" style="font-size:11.5px;">Total Transfer (termasuk kode unik ${sessionCode})</div>
              <strong style="font-size:18px;color:var(--primary);">${esc(formatRupiah(total))}</strong>
            </div>
            <button type="button" class="btn btn-outline btn-sm" id="upg-copy-total">Salin Nominal</button>
          </div>
          ${selectedMethod === "BRI" ? (
            isBriReady ? `
              <div style="border-top:1px solid var(--border);padding-top:8px;">
                <div class="muted" style="font-size:11.5px;">Bank ${esc(config.bankName)} • a.n. <strong>${esc(config.accountHolder)}</strong></div>
                <div class="row-between" style="gap:8px;margin-top:4px;">
                  <strong style="font-size:16px;letter-spacing:.5px;">${esc(config.accountNumber)}</strong>
                  <button type="button" class="btn btn-outline btn-sm" id="upg-copy-rek">Salin Rek</button>
                </div>
              </div>
            ` : `<div class="muted" style="font-size:12px;">Rekening transfer belum diatur oleh Admin.</div>`
          ) : (
            isQrisReady ? `
              <div style="border-top:1px solid var(--border);padding-top:8px;text-align:center;">
                <img src="${esc(toImgSrc(config.qrisImageBase64))}" alt="QRIS Pembayaran" style="max-width:220px;width:100%;border-radius:12px;border:1px solid var(--border);background:#fff;padding:6px;" />
              </div>
            ` : `<div class="muted" style="font-size:12px;">Gambar QRIS belum diunggah oleh Admin.</div>`
          )}
          <div class="muted" style="font-size:11.5px;margin-top:8px;">${esc(config.note)}</div>
        </div>

        <div class="field">
          <label>Nama Pengirim / Pemilik Rekening</label>
          <input class="input" id="upg-sender-name" placeholder="Contoh: Budi Santoso" value="${esc(user.full_name || "")}" />
        </div>
        <div class="field">
          <label>Catatan (Opsional)</label>
          <input class="input" id="upg-note" placeholder="Contoh: Transfer via BRImo jam 09.15" />
        </div>
      </div>
    `;
  };

  openModal({
    title: "💳 Upgrade Kuota AI (BRI / QRIS)",
    bodyHtml: renderBody(),
    footerHtml: `
      <button type="button" class="btn btn-outline" id="upg-close">Tutup</button>
      <button type="button" class="btn btn-primary" id="upg-submit">Kirim Konfirmasi</button>
    `,
    onMount: ({ close }) => {
      const rerender = () => {
        const container = document.getElementById("upg-modal-content");
        if (!container) return;
        const senderVal = document.getElementById("upg-sender-name")?.value || "";
        const noteVal = document.getElementById("upg-note")?.value || "";
        container.outerHTML = renderBody();
        const sInp = document.getElementById("upg-sender-name");
        const nInp = document.getElementById("upg-note");
        if (sInp && senderVal) sInp.value = senderVal;
        if (nInp && noteVal) nInp.value = noteVal;
        bindDynamic();
      };

      const bindDynamic = () => {
        document.querySelectorAll("[data-upg-pkg]").forEach((btn) => {
          btn.addEventListener("click", () => {
            selectedPkgId = btn.dataset.upgPkg;
            rerender();
          });
        });
        document.querySelectorAll("[data-upg-method]").forEach((btn) => {
          btn.addEventListener("click", () => {
            selectedMethod = btn.dataset.upgMethod;
            rerender();
          });
        });
        document.getElementById("upg-copy-total")?.addEventListener("click", () => {
          const pkg = getSelectedPkg();
          copyText(String(Number(pkg.priceRupiah || 0) + sessionCode));
          showToast("Nominal transfer disalin!");
        });
        document.getElementById("upg-copy-rek")?.addEventListener("click", () => {
          copyText(config.accountNumber.replace(/\s+/g, ""));
          showToast("Nomor rekening disalin!");
        });
        document.getElementById("upg-copy-member-group")?.addEventListener("click", (e) => {
          const url = e.currentTarget?.dataset?.memberUrl || DEFAULT_MEMBER_GROUP_URL;
          copyText(url);
          showToast("Link Grup WA Khusus Member disalin!");
        });
      };

      bindDynamic();
      document.getElementById("upg-close")?.addEventListener("click", close);
      document.getElementById("upg-submit")?.addEventListener("click", async () => {
        const pkg = getSelectedPkg();
        const senderName = (document.getElementById("upg-sender-name")?.value || "").trim();
        const note = (document.getElementById("upg-note")?.value || "").trim();
        if (!senderName) {
          showToast("Isi nama pengirim terlebih dahulu.", "error");
          return;
        }
        const total = Number(pkg.priceRupiah || 0) + sessionCode;
        const req = {
          id: generateUuid(),
          userId: user.id,
          userName: user.full_name || "Guru",
          userEmail: user.email || "",
          schoolName: user.school_name || "",
          packageId: pkg.id,
          packageName: pkg.name,
          dailyLimit: pkg.dailyLimit,
          basePriceRupiah: pkg.priceRupiah,
          uniqueCode: sessionCode,
          totalAmountRupiah: total,
          method: selectedMethod,
          senderName,
          note,
          status: "PENDING",
          createdAtMs: Date.now(),
          reviewedBy: "",
          reviewedAtMs: 0
        };
        const btn = document.getElementById("upg-submit");
        if (btn) { btn.disabled = true; btn.textContent = "Mengirim..."; }
        try {
          const key = `${CLOUD_REQ_PREFIX}${user.id}`;
          const val = JSON.stringify(req);
          await sb.upsert("dsaku_app_settings", {
            key,
            value: val,
            updated_by: user.full_name || "Guru",
            updated_at_ms: req.createdAtMs
          }, "key");
          upsertSettingInState(state, key, val, req.userName, req.createdAtMs);
          latestReq = req;
          showToast("Permintaan upgrade dikirim! Menunggu konfirmasi Admin.");
          const waUrl = buildWaConfirmUrl(config, req);
          if (waUrl) {
            window.open(waUrl, "_blank", "noopener");
          }
          actions?.render?.();
          rerender();
        } catch (err) {
          showToast(err.message || "Gagal mengirim permintaan upgrade.", "error");
        } finally {
          if (btn) { btn.disabled = false; btn.textContent = "Kirim Konfirmasi"; }
        }
      });
    }
  });
}

/* ==========================================================================
   ADMIN SUB-TAB: PENGATURAN BRI / QRIS & PERSETUJUAN UPGRADE
   ========================================================================== */
export function renderAdminUpgradeTabHtml(state) {
  const cfg = getUpgradeConfigFromState(state);
  const requests = getUpgradeRequestsFromState(state);
  const pendingCount = requests.filter((r) => r.status === "PENDING").length;

  return `
    <div class="stack">
      <div class="card">
        <h3 style="margin:0 0 4px;">💳 Pengaturan Pembayaran Upgrade (BRI & QRIS)</h3>
        <div class="muted" style="margin-bottom:12px;">Perubahan langsung tersinkron ke seluruh HP Android &amp; Web guru.</div>
        <div class="grid-2" style="gap:10px;">
          <div class="field">
            <label>Nama Bank</label>
            <input class="input" id="adm-upg-bank" value="${esc(cfg.bankName)}" placeholder="BRI" />
          </div>
          <div class="field">
            <label>Nomor Rekening</label>
            <input class="input" id="adm-upg-rek" value="${esc(cfg.accountNumber)}" placeholder="Contoh: 123401000123500" />
          </div>
          <div class="field">
            <label>Atas Nama Pemilik Rekening</label>
            <input class="input" id="adm-upg-holder" value="${esc(cfg.accountHolder)}" placeholder="Nama pemilik rekening" />
          </div>
          <div class="field">
            <label>Nomor WhatsApp Admin (Konfirmasi)</label>
            <input class="input" id="adm-upg-wa" value="${esc(cfg.adminWhatsapp)}" placeholder="081234567890" />
          </div>
        </div>
        <div class="field" style="margin-top:10px;">
          <label>Catatan Pembayaran</label>
          <input class="input" id="adm-upg-note" value="${esc(cfg.note)}" />
        </div>
        <div class="field" style="margin-top:10px;">
          <label>Link Grup WA Khusus Member (Tampil Setelah Disetujui)</label>
          <input class="input" id="adm-upg-member-group" value="${esc(cfg.memberGroupUrl || DEFAULT_MEMBER_GROUP_URL)}" placeholder="${esc(DEFAULT_MEMBER_GROUP_URL)}" />
        </div>
        <div class="field" style="margin-top:10px;">
          <label>Gambar QRIS (Opsional)</label>
          <div class="row-between" style="gap:12px;flex-wrap:wrap;align-items:center;">
            <input type="file" accept="image/*" id="adm-upg-qris-file" class="input" style="max-width:300px;" />
            ${cfg.qrisImageBase64 ? `
              <div style="display:flex;align-items:center;gap:10px;">
                <img src="${esc(toImgSrc(cfg.qrisImageBase64))}" alt="Preview QRIS" style="height:64px;width:64px;object-fit:contain;border-radius:8px;border:1px solid var(--border);background:#fff;" />
                <button type="button" class="btn btn-outline btn-sm" id="adm-upg-clear-qris">Hapus QRIS</button>
              </div>
            ` : `<span class="muted" style="font-size:12px;">Belum ada gambar QRIS.</span>`}
          </div>
        </div>
        <div class="field" style="margin-top:14px;">
          <label style="font-size:13.5px;font-weight:900;">💰 Edit Harga &amp; Kuota Paket Upgrade</label>
          <div class="muted" style="font-size:11.5px;margin-bottom:8px;">Isi kuota <code>-1</code> untuk Tanpa Batas. Perubahan harga langsung berlaku di Android &amp; Web.</div>
          <div class="stack" style="gap:8px;">
            ${cfg.packages.map((p, idx) => `
              <div class="card-soft" style="padding:10px 12px;" data-adm-pkg-row="${idx}" data-pkg-id="${esc(p.id)}" data-pkg-desc="${esc(p.description || "")}">
                <div class="row-between" style="margin-bottom:6px;">
                  <strong style="font-size:12.5px;color:var(--primary);">Paket ${idx + 1} (${esc(p.id)})</strong>
                  <span class="pill pill-primary">${esc(formatRupiah(p.priceRupiah))}</span>
                </div>
                <div class="grid-2" style="gap:8px;">
                  <div class="field" style="margin:0;">
                    <label style="font-size:11px;">Nama Paket</label>
                    <input class="input" data-pkg-field="name" value="${esc(p.name)}" />
                  </div>
                  <div class="field" style="margin:0;">
                    <label style="font-size:11px;">Harga (Rp)</label>
                    <input type="number" min="1000" step="1000" class="input" data-pkg-field="price" value="${esc(p.priceRupiah)}" />
                  </div>
                  <div class="field" style="margin:0;">
                    <label style="font-size:11px;">Kuota / Hari (-1 = ∞)</label>
                    <input type="number" min="-1" class="input" data-pkg-field="limit" value="${esc(p.dailyLimit)}" />
                  </div>
                  <div class="field" style="margin:0;">
                    <label style="font-size:11px;">Durasi</label>
                    <input class="input" data-pkg-field="duration" value="${esc(p.durationLabel || "30 Hari")}" placeholder="30 Hari / 1 Semester" />
                  </div>
                </div>
              </div>
            `).join("")}
          </div>
        </div>
        <div style="margin-top:12px;">
          <button type="button" class="btn btn-primary" id="adm-upg-save-cfg">💾 Simpan Pengaturan &amp; Harga Paket</button>
        </div>
      </div>

      <div class="card">
        <div class="row-between" style="margin-bottom:10px;gap:8px;flex-wrap:wrap;">
          <div>
            <h3 style="margin:0;">📥 Permintaan Upgrade Guru (${requests.length})</h3>
            <div class="muted">Menyetujui permintaan akan otomatis menaikkan batas kuota AI harian guru tersebut.</div>
          </div>
          ${pendingCount > 0 ? `<span class="pill pill-amber">Menunggu: ${pendingCount}</span>` : ""}
        </div>
        ${requests.length === 0
          ? `<div class="empty-box">Belum ada permintaan upgrade dari guru.</div>`
          : `<div class="table-wrap">
              <table>
                <thead><tr><th>Guru</th><th>Paket & Total</th><th>Metode / Pengirim</th><th>Status</th><th>Aksi</th></tr></thead>
                <tbody>
                  ${requests.map((r) => {
                    const badge = r.status === "APPROVED" ? "pill-green" : r.status === "REJECTED" ? "pill-rose" : "pill-amber";
                    return `
                      <tr>
                        <td>
                          <strong>${esc(r.userName)}</strong>
                          <div class="muted" style="font-size:11.5px;">${esc(r.userEmail)} • ${esc(r.schoolName || "-")}</div>
                          <div class="muted" style="font-size:11px;">${esc(formatShortDate(r.createdAtMs))}</div>
                        </td>
                        <td>
                          <strong>${esc(r.packageName)}</strong>
                          <div class="muted" style="font-size:11.5px;">${esc(quotaLabel(r.dailyLimit))} • <strong>${esc(formatRupiah(r.totalAmountRupiah))}</strong></div>
                        </td>
                        <td>
                          <span class="pill pill-primary">${esc(r.method || "BRI")}</span>
                          <div class="muted" style="font-size:11.5px;margin-top:2px;">${esc(r.senderName || "-")} ${r.note ? `• ${esc(r.note)}` : ""}</div>
                        </td>
                        <td><span class="pill ${badge}">${esc(r.status)}</span></td>
                        <td>
                          ${r.status === "PENDING" ? `
                            <div class="toolbar-group">
                              <button type="button" class="btn btn-success btn-sm" data-upg-approve="${esc(r.userId)}">Setujui & Aktifkan</button>
                              <button type="button" class="btn btn-danger btn-sm" data-upg-reject="${esc(r.userId)}">Tolak</button>
                            </div>
                          ` : `<span class="muted" style="font-size:11.5px;">Diproses ${esc(r.reviewedBy || "")}</span>`}
                        </td>
                      </tr>
                    `;
                  }).join("")}
                </tbody>
              </table>
            </div>`
        }
      </div>
    </div>
  `;
}

export function bindAdminUpgradeTabEvents(state, actions) {
  let draftQris = getUpgradeConfigFromState(state).qrisImageBase64 || "";

  document.getElementById("adm-upg-qris-file")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      draftQris = await compressImageToRawBase64(file);
      showToast("Gambar QRIS siap disimpan. Klik Simpan Pengaturan.");
    } catch (err) {
      showToast(err.message || "Gagal memproses gambar QRIS.", "error");
    }
  });

  document.getElementById("adm-upg-clear-qris")?.addEventListener("click", () => {
    draftQris = "";
    showToast("QRIS dihapus dari draf. Klik Simpan Pengaturan.");
  });

  document.getElementById("adm-upg-save-cfg")?.addEventListener("click", async () => {
    const current = getUpgradeConfigFromState(state);
    const pkgNodes = Array.from(document.querySelectorAll("[data-adm-pkg-row]"));
    const editedPackages = pkgNodes.length
      ? pkgNodes.map((node, idx) => {
          const fallback = current.packages[idx] || DEFAULT_UPGRADE_PACKAGES[idx] || {};
          const name = (node.querySelector('[data-pkg-field="name"]')?.value || fallback.name || "Paket Upgrade").trim();
          const priceRaw = parseInt(node.querySelector('[data-pkg-field="price"]')?.value || "", 10);
          const limitRaw = parseInt(node.querySelector('[data-pkg-field="limit"]')?.value || "", 10);
          const duration = (node.querySelector('[data-pkg-field="duration"]')?.value || fallback.durationLabel || "30 Hari").trim();
          return {
            id: node.dataset.pkgId || fallback.id || `PKG_${idx}`,
            name,
            dailyLimit: limitRaw === -1 ? -1 : (Number.isFinite(limitRaw) && limitRaw > 0 ? limitRaw : 5),
            priceRupiah: Number.isFinite(priceRaw) && priceRaw >= 1000 ? priceRaw : (fallback.priceRupiah || 15000),
            durationLabel: duration,
            description: node.dataset.pkgDesc || fallback.description || ""
          };
        })
      : current.packages;

    const payload = {
      ...current,
      bankName: (document.getElementById("adm-upg-bank")?.value || "BRI").trim(),
      accountNumber: (document.getElementById("adm-upg-rek")?.value || "").replace(/[^\d\s-]/g, "").trim(),
      accountHolder: (document.getElementById("adm-upg-holder")?.value || "").trim(),
      adminWhatsapp: (document.getElementById("adm-upg-wa")?.value || "").replace(/\D/g, ""),
      memberGroupUrl: (document.getElementById("adm-upg-member-group")?.value || "").trim() || DEFAULT_MEMBER_GROUP_URL,
      note: (document.getElementById("adm-upg-note")?.value || "").trim(),
      qrisImageBase64: stripDataUrlPrefix(draftQris),
      packages: editedPackages,
      updatedBy: state.user?.full_name || "Admin",
      updatedAtMs: Date.now()
    };
    try {
      const val = JSON.stringify(payload);
      await sb.upsert("dsaku_app_settings", {
        key: CLOUD_CONFIG_KEY,
        value: val,
        updated_by: payload.updatedBy,
        updated_at_ms: payload.updatedAtMs
      }, "key");
      upsertSettingInState(state, CLOUD_CONFIG_KEY, val, payload.updatedBy, payload.updatedAtMs);
      showToast("Pengaturan BRI, QRIS & harga paket berhasil disimpan ke Database!");
      actions.render();
    } catch (err) {
      showToast(err.message || "Gagal menyimpan pengaturan pembayaran.", "error");
    }
  });

  const handleReview = async (userId, approve) => {
    const key = `${CLOUD_REQ_PREFIX}${userId}`;
    const row = (state.appSettings || []).find((s) => s.key === key);
    if (!row?.value) return;
    let req;
    try { req = JSON.parse(row.value); } catch { return; }

    const now = Date.now();
    const reviewer = state.user?.full_name || "Admin";
    req.status = approve ? "APPROVED" : "REJECTED";
    req.reviewedBy = reviewer;
    req.reviewedAtMs = now;

    try {
      const reqVal = JSON.stringify(req);
      await sb.upsert("dsaku_app_settings", {
        key,
        value: reqVal,
        updated_by: reviewer,
        updated_at_ms: now
      }, "key");
      upsertSettingInState(state, key, reqVal, reviewer, now);

      if (approve) {
        let policy = { defaultDailyLimit: 2, adminExempt: true, perUserLimits: {} };
        const polRow = (state.appSettings || []).find((s) => s.key === QUOTA_POLICY_KEY);
        if (polRow?.value) {
          try {
            const p = JSON.parse(polRow.value);
            if (p && typeof p === "object") {
              policy = {
                defaultDailyLimit: Number(p.defaultDailyLimit) > 0 ? Number(p.defaultDailyLimit) : 2,
                adminExempt: typeof p.adminExempt === "boolean" ? p.adminExempt : true,
                perUserLimits: p.perUserLimits && typeof p.perUserLimits === "object" ? { ...p.perUserLimits } : {}
              };
            }
          } catch {
            // keep default
          }
        }
        policy.perUserLimits[userId] = Number(req.dailyLimit);
        const polVal = JSON.stringify(policy);
        await sb.upsert("dsaku_app_settings", {
          key: QUOTA_POLICY_KEY,
          value: polVal,
          updated_by: reviewer,
          updated_at_ms: now
        }, "key");
        upsertSettingInState(state, QUOTA_POLICY_KEY, polVal, reviewer, now);
      }

      showToast(approve
        ? `Upgrade disetujui! Kuota ${req.userName} diatur ke ${quotaLabel(req.dailyLimit)}.`
        : `Permintaan upgrade ${req.userName} ditolak.`
      );
      actions.render();
    } catch (err) {
      showToast(err.message || "Gagal memperbarui status upgrade.", "error");
    }
  };

  document.querySelectorAll("[data-upg-approve]").forEach((btn) => {
    btn.addEventListener("click", () => handleReview(btn.dataset.upgApprove, true));
  });
  document.querySelectorAll("[data-upg-reject]").forEach((btn) => {
    btn.addEventListener("click", () => handleReview(btn.dataset.upgReject, false));
  });
}
