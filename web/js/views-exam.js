/**
 * D'SAKU GURU Web — EXAM GO (Ujian Online Google Form Anti-Nyontek)
 * Dashboard menampilkan 2 tombol utama: QR Code (kamera tidak langsung aktif) & Link Ujian,
 * serta tombol ikon petunjuk penggunaan.
 */
import { esc, openModal, showToast } from "./helpers.js";

function validateSingleHttpUrl(raw) {
  const txt = String(raw || "").trim();
  if (!txt) return null;
  const lower = txt.toLowerCase();
  const colonIdx = lower.indexOf(":");
  if (colonIdx > 0 && !lower.startsWith("http://") && !lower.startsWith("https://")) {
    const beforeColon = lower.slice(0, colonIdx);
    const isDomainWithPort = (beforeColon.includes(".") || beforeColon === "localhost") &&
      !beforeColon.includes(" ") && !beforeColon.includes("/");
    if (!isDomainWithPort) return null;
  }
  const candidate = /^https?:\/\//i.test(txt) ? txt : `https://${txt}`;
  let u;
  try { u = new URL(candidate); } catch { return null; }
  if (u.protocol !== "https:" && u.protocol !== "http:") return null;
  if (!u.hostname || (!u.hostname.includes(".") && u.hostname !== "localhost")) return null;
  return u.toString();
}

function normalizeExamUrl(raw) {
  const cleaned = String(raw || "").replace(/[\uFEFF\u200B]/g, "").trim();
  if (!cleaned) return null;

  // 1. intent:// fallback URL
  const fbMatch = cleaned.match(/S\.browser_fallback_url=([^;\s]+)/i);
  if (fbMatch?.[1]) {
    try {
      const fb = validateSingleHttpUrl(decodeURIComponent(fbMatch[1]));
      if (fb) return fb;
    } catch { /* ignore */ }
  }

  // 2. Direct URL or bare domain/IP
  const direct = validateSingleHttpUrl(cleaned);
  if (direct) return direct;

  // 3. Embedded URL inside text or JSON
  const emb = cleaned.match(/https?:\/\/[^\s"'<>\]\)]+/i);
  if (emb?.[0]) {
    const trimmed = emb[0].replace(/[.,;)\]"']+$/, "");
    const found = validateSingleHttpUrl(trimmed);
    if (found) return found;
  }

  // 4. Base64-encoded exam URL
  const compact = cleaned.replace(/\s+/g, "");
  if (/^[A-Za-z0-9+/=_-]{16,}$/.test(compact)) {
    try {
      const std = compact.replace(/-/g, "+").replace(/_/g, "/");
      const decoded = atob(std).trim();
      const d1 = validateSingleHttpUrl(decoded);
      if (d1) return d1;
      const dEmb = decoded.match(/https?:\/\/[^\s"'<>\]\)]+/i);
      if (dEmb?.[0]) {
        const d2 = validateSingleHttpUrl(dEmb[0].replace(/[.,;)\]"']+$/, ""));
        if (d2) return d2;
      }
    } catch { /* not valid base64 */ }
  }

  return null;
}

function toEmbedFormUrl(url) {
  try {
    const u = new URL(url);
    if (u.hostname.toLowerCase() === "docs.google.com" && u.pathname.startsWith("/forms/")) {
      if (!u.searchParams.has("embedded")) u.searchParams.set("embedded", "true");
      return u.toString();
    }
  } catch {
    // fallback to original URL
  }
  return url;
}

function formatTimer(sec) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

function launchAntiCheatExamOverlay(formUrl) {
  const existing = document.getElementById("dsaku-exam-lock-overlay");
  if (existing) existing.remove();

  let violations = 0;
  let elapsedSec = 0;
  let closed = false;

  const overlay = document.createElement("div");
  overlay.id = "dsaku-exam-lock-overlay";
  overlay.style.cssText = [
    "position:fixed",
    "inset:0",
    "z-index:99999",
    "background:#0f172a",
    "color:#fff",
    "display:flex",
    "flex-direction:column",
    "user-select:none",
    "-webkit-user-select:none"
  ].join(";");

  const embedUrl = toEmbedFormUrl(formUrl);
  overlay.innerHTML = `
    <div style="display:flex;align-items:center;justify-content:space-between;gap:6px;height:44px;padding:0 8px 0 10px;background:#0f172a;border-bottom:1px solid rgba(255,255,255,.12);flex-shrink:0;">
      <div style="display:flex;align-items:center;gap:6px;min-width:0;overflow:hidden;">
        <img src="./assets/logo_dsaku_guru.png" alt="Logo EXAM GO" style="width:22px;height:22px;object-fit:contain;flex-shrink:0;" />
        <span style="font-weight:900;font-size:12px;letter-spacing:.6px;white-space:nowrap;">EXAM GO</span>
        <span id="exam-timer" style="font-size:11px;font-weight:700;font-variant-numeric:tabular-nums;background:rgba(255,255,255,.12);color:#fff;padding:2px 7px;border-radius:999px;white-space:nowrap;">00:00</span>
        <span id="exam-violation-pill" title="Jumlah pelanggaran pindah layar" style="font-size:11px;font-weight:800;font-variant-numeric:tabular-nums;background:rgba(34,197,94,.2);color:#86efac;padding:2px 6px;border-radius:999px;white-space:nowrap;">🛡 0</span>
      </div>
      <div style="display:flex;align-items:center;gap:4px;flex-shrink:0;">
        <button type="button" id="exam-reload-btn" title="Muat ulang soal" aria-label="Muat ulang soal" style="background:transparent;color:rgba(255,255,255,.9);border:none;border-radius:999px;width:32px;height:32px;cursor:pointer;font-size:16px;display:grid;place-items:center;">↻</button>
        <button type="button" id="exam-exit-btn" style="background:#e11d48;color:#fff;border:none;border-radius:999px;padding:5px 11px;cursor:pointer;font-size:11.5px;font-weight:800;white-space:nowrap;">Selesai</button>
      </div>
    </div>
    <div style="position:relative;flex:1;background:#fff;">
      <iframe id="exam-form-iframe" src="${esc(embedUrl)}" title="Soal Google Form"
        style="width:100%;height:100%;border:0;"
        referrerpolicy="no-referrer-when-downgrade"
        allow="fullscreen"></iframe>
      <div id="exam-warning-banner" style="display:none;position:fixed;inset:0;background:rgba(153,27,27,.95);z-index:100000;align-items:center;justify-content:center;padding:24px;text-align:center;">
        <div style="max-width:420px;background:#1e293b;padding:24px;border-radius:18px;border:2px solid #f43f5e;">
          <div style="font-size:40px;margin-bottom:8px;">🚨</div>
          <h3 style="margin:0 0 8px;color:#fff;">Terdeteksi Keluar / Pindah Layar!</h3>
          <p id="exam-warning-text" style="margin:0 0 16px;color:#fecdd3;font-size:13.5px;"></p>
          <button type="button" id="exam-warning-ok" style="background:#f43f5e;color:#fff;border:none;border-radius:10px;padding:10px 20px;font-weight:700;cursor:pointer;">Kembali ke Soal Ujian</button>
        </div>
      </div>
    </div>
  `;

  document.body.appendChild(overlay);
  if (overlay.requestFullscreen) {
    overlay.requestFullscreen().catch(() => {});
  }

  const recordViolation = (reason) => {
    if (closed) return;
    violations += 1;
    const pill = document.getElementById("exam-violation-pill");
    if (pill) {
      pill.textContent = `⚠ ${violations}`;
      pill.style.background = "rgba(253,230,138,.22)";
      pill.style.color = "#fde68a";
    }
    const banner = document.getElementById("exam-warning-banner");
    const txt = document.getElementById("exam-warning-text");
    if (txt) txt.textContent = `Aktivitas terdeteksi: ${reason}. Total pelanggaran tercatat: ${violations}x. Tetap berada di layar ujian hingga selesai.`;
    if (banner) banner.style.display = "flex";
  };

  const onVisibility = () => { if (document.hidden) recordViolation("berpindah tab / aplikasi"); };
  const onBlur = () => {
    // Clicking inside the embedded Google Form iframe moves focus from parent window
    // to the iframe (firing blur) — do not treat essay typing/interaction as cheating.
    setTimeout(() => {
      if (document.hidden) return;
      if (document.activeElement && document.activeElement.id === "exam-form-iframe") return;
      recordViolation("meninggalkan jendela ujian");
    }, 80);
  };
  const onFullscreenChange = () => {
    if (!document.fullscreenElement && !closed) {
      recordViolation("keluar dari layar penuh");
    }
  };
  const onContext = (e) => e.preventDefault();
  const onCopy = (e) => e.preventDefault();

  document.addEventListener("visibilitychange", onVisibility);
  window.addEventListener("blur", onBlur);
  document.addEventListener("fullscreenchange", onFullscreenChange);
  overlay.addEventListener("contextmenu", onContext);
  overlay.addEventListener("copy", onCopy);
  overlay.addEventListener("cut", onCopy);

  const timerId = setInterval(() => {
    elapsedSec += 1;
    const el = document.getElementById("exam-timer");
    if (el) el.textContent = formatTimer(elapsedSec);
  }, 1000);

  const cleanupAndClose = () => {
    closed = true;
    clearInterval(timerId);
    document.removeEventListener("visibilitychange", onVisibility);
    window.removeEventListener("blur", onBlur);
    document.removeEventListener("fullscreenchange", onFullscreenChange);
    overlay.removeEventListener("contextmenu", onContext);
    overlay.removeEventListener("copy", onCopy);
    overlay.removeEventListener("cut", onCopy);
    if (document.fullscreenElement && document.exitFullscreen) {
      document.exitFullscreen().catch(() => {});
    }
    overlay.remove();
  };

  document.getElementById("exam-warning-ok")?.addEventListener("click", () => {
    const banner = document.getElementById("exam-warning-banner");
    if (banner) banner.style.display = "none";
    if (!document.fullscreenElement && overlay.requestFullscreen) {
      overlay.requestFullscreen().catch(() => {});
    }
  });

  document.getElementById("exam-reload-btn")?.addEventListener("click", () => {
    const iframe = document.getElementById("exam-form-iframe");
    if (iframe) iframe.src = embedUrl;
  });

  document.getElementById("exam-exit-btn")?.addEventListener("click", () => {
    if (window.confirm(`Akhiri ujian dan keluar dari EXAM GO? (Pelanggaran tercatat: ${violations}x)`)) {
      cleanupAndClose();
    }
  });
}

export function openExamScannerModal() {
  let mediaStream = null;
  let scanInterval = null;
  let mode = "DASHBOARD"; // DASHBOARD | QR_CODE | LINK_UJIAN
  let showGuide = false;
  let isCameraActive = false;
  let manualUrl = "";
  let statusMsg = "";
  let statusColor = "var(--muted)";

  const stopCamera = () => {
    isCameraActive = false;
    if (scanInterval) { clearInterval(scanInterval); scanInterval = null; }
    if (mediaStream) {
      mediaStream.getTracks().forEach((t) => t.stop());
      mediaStream = null;
    }
  };

  const hasBarcodeDetector = typeof window.BarcodeDetector === "function";

  const renderContent = () => {
    const guideHtml = showGuide ? `
      <div class="card-soft" style="padding:12px 14px;border:1px solid var(--primary);background:rgba(109,40,217,.06);font-size:12px;line-height:1.5;">
        <div class="row-between" style="margin-bottom:6px;">
          <strong>❓ Petunjuk Penggunaan EXAM GO</strong>
          <button type="button" class="btn btn-outline btn-sm" id="exam-guide-close" style="padding:2px 8px;">Tutup</button>
        </div>
        <div>1. Pilih tombol <strong>QR Code</strong> untuk memindai QR soal dari guru (kamera hanya aktif setelah Anda menekan tombol Buka Kamera).</div>
        <div>2. Atau pilih tombol <strong>Link Ujian</strong> untuk menempel tautan soal ujian (Google Form, Quizizz, Wordwall, CBT sekolah, dll).</div>
        <div>3. Setelah tautan valid, tekan <strong>Mulai Ujian Anti-Nyontek</strong>.</div>
        <div>4. Jawaban pilihan ganda, isian singkat, dan esai tetap bisa diketik normal.</div>
        <div>5. Perpindahan tab/jendela selama ujian tercatat sebagai pelanggaran.</div>
      </div>
    ` : "";

    const validUrl = normalizeExamUrl(manualUrl);

    const headerHtml = `
      <div class="row-between" style="align-items:center;gap:10px;padding:12px 14px;border-radius:16px;background:linear-gradient(135deg,#3b0764,#6d28d9);color:#fff;">
        <div style="display:flex;align-items:center;gap:10px;">
          ${mode !== "DASHBOARD" ? `<button type="button" id="exam-back-dash" style="background:rgba(255,255,255,.16);color:#fff;border:none;border-radius:999px;width:36px;height:36px;cursor:pointer;font-size:16px;">←</button>` : `<img src="./assets/logo_dsaku_guru.png" alt="Logo EXAM GO D'SAKU GURU" style="width:46px;height:46px;object-fit:contain;flex-shrink:0;" />`}
          <div style="line-height:1.15;">
            <div style="font-weight:900;font-size:18px;letter-spacing:1.2px;">EXAM GO</div>
            <div style="font-weight:800;font-size:11px;color:#fbbf24;letter-spacing:1.6px;">D'SAKU GURU</div>
          </div>
        </div>
        <button type="button" id="exam-guide-toggle" title="Petunjuk Penggunaan" aria-label="Petunjuk Penggunaan"
          style="background:rgba(255,255,255,.18);color:#fff;border:none;border-radius:999px;width:38px;height:38px;cursor:pointer;font-weight:900;font-size:16px;">?</button>
      </div>
    `;

    let bodySection = "";
    if (mode === "DASHBOARD") {
      bodySection = `
        <div class="muted" style="font-size:12px;font-weight:700;text-align:center;">Pilih metode membuka soal ujian online</div>
        <div class="grid-2" style="gap:10px;">
          <button type="button" class="card-soft" id="exam-btn-mode-qr"
            style="padding:18px 12px;text-align:center;cursor:pointer;border:1.5px solid rgba(109,40,217,.35);display:flex;flex-direction:column;align-items:center;gap:8px;">
            <span style="font-size:30px;">📷</span>
            <strong style="font-size:14.5px;">QR Code</strong>
            <span class="muted" style="font-size:11.5px;">Aktifkan kamera manual saat siap</span>
          </button>
          <button type="button" class="card-soft" id="exam-btn-mode-link"
            style="padding:18px 12px;text-align:center;cursor:pointer;border:1.5px solid rgba(2,132,199,.35);display:flex;flex-direction:column;align-items:center;gap:8px;">
            <span style="font-size:30px;">🔗</span>
            <strong style="font-size:14.5px;">Link Ujian</strong>
            <span class="muted" style="font-size:11.5px;">Tempel tautan soal ujian</span>
          </button>
        </div>
        ${validUrl ? `
          <div class="card-soft" style="padding:10px 12px;border:1px solid #16a34a;background:rgba(22,163,74,.08);">
            <div style="font-size:12px;font-weight:800;color:#15803d;">✓ Soal siap dibuka:</div>
            <div class="muted" style="font-size:11.5px;word-break:break-all;">${esc(validUrl)}</div>
          </div>
        ` : ""}
        <div class="card-soft" style="padding:10px 12px;font-size:11.5px;line-height:1.5;">
          <strong>Mode Anti-Nyontek:</strong> layar penuh terkunci, klik kanan &amp; salin teks dimatikan, pindah tab tercatat, namun mengetik jawaban <strong>esai</strong> tetap normal.
        </div>
      `;
    } else if (mode === "QR_CODE") {
      bodySection = `
        <div class="card-soft" style="padding:12px;text-align:center;">
          <div id="exam-cam-wrap" style="display:${isCameraActive ? "block" : "none"};position:relative;border-radius:14px;overflow:hidden;background:#0f172a;margin-bottom:10px;">
            <video id="exam-cam-video" playsinline muted style="width:100%;max-height:240px;object-fit:cover;display:block;"></video>
            <div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;pointer-events:none;">
              <div style="width:170px;height:170px;border:3px solid #a78bfa;border-radius:16px;box-shadow:0 0 0 999px rgba(15,23,42,.35);"></div>
            </div>
          </div>
          ${!isCameraActive ? `<div class="muted" style="font-size:12px;padding:18px 8px;">Kamera sedang nonaktif. Tekan tombol di bawah untuk mulai memindai QR Code.</div>` : ""}
          <button type="button" class="btn ${isCameraActive ? "btn-outline" : "btn-primary"}" id="exam-toggle-cam-btn" style="width:100%;">
            ${isCameraActive ? "✕ Matikan Kamera" : (hasBarcodeDetector ? "📷 Buka Kamera Scan QR" : "📷 Scan Kamera (Chrome/Edge/Android)")}
          </button>
          <div id="exam-url-status" style="font-size:11.5px;margin-top:8px;color:${statusColor};">${esc(statusMsg || (validUrl ? "✓ Tautan QR soal valid siap dibuka!" : "Mendukung Google Form, Quizizz, Wordwall, CBT sekolah, dan link soal lainnya."))}</div>
        </div>
      `;
    } else {
      bodySection = `
        <div class="field">
          <label>Link Soal Ujian (Google Form, Quizizz, CBT, dll)</label>
          <input class="input" id="exam-url-input" placeholder="https://..." value="${esc(manualUrl)}" />
          <div id="exam-url-status" style="font-size:11.5px;margin-top:4px;color:${statusColor};">${esc(statusMsg || (validUrl ? "✓ Tautan soal ujian valid & siap dibuka!" : "Masukkan tautan website soal ujian yang valid."))}</div>
        </div>
      `;
    }

    return `<div id="exam-portal-root" class="stack" style="gap:12px;">${headerHtml}${guideHtml}${bodySection}</div>`;
  };

  openModal({
    title: "EXAM GO — D'SAKU GURU",
    bodyHtml: renderContent(),
    footerHtml: `
      <button type="button" class="btn btn-outline" id="exam-modal-cancel">Tutup</button>
      <button type="button" class="btn btn-primary" id="exam-modal-start">🔒 Mulai Ujian Anti-Nyontek</button>
    `,
    onMount: ({ close }) => {
      const rerender = () => {
        const root = document.getElementById("exam-portal-root");
        if (!root) return;
        root.outerHTML = renderContent();
        bindEvents();
      };

      const startCamera = async () => {
        if (!hasBarcodeDetector) {
          showToast("Scan kamera QR otomatis tersedia di Chrome/Edge terbaru atau aplikasi Android. Silakan gunakan menu Link Ujian.", "error");
          return;
        }
        try {
          mediaStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" } });
          isCameraActive = true;
          rerender();
          const video = document.getElementById("exam-cam-video");
          if (!video) return;
          video.srcObject = mediaStream;
          await video.play();
          const detector = new window.BarcodeDetector({ formats: ["qr_code"] });
          scanInterval = setInterval(async () => {
            try {
              const codes = await detector.detect(video);
              if (codes.length && codes[0].rawValue) {
                const valid = normalizeExamUrl(codes[0].rawValue);
                if (valid) {
                  manualUrl = valid;
                  statusMsg = "✓ Tautan QR soal berhasil terdeteksi!";
                  statusColor = "#15803d";
                  stopCamera();
                  showToast("QR Code soal berhasil dipindai!");
                  rerender();
                } else {
                  const preview = String(codes[0].rawValue).trim().slice(0, 120);
                  statusMsg = `QR terbaca sebagai kode/link aplikasi khusus (bukan link web http/https): "${preview}"`;
                  statusColor = "#be123c";
                  stopCamera();
                  rerender();
                }
              }
            } catch {
              // ignore transient frame error
            }
          }, 350);
        } catch {
          stopCamera();
          showToast("Izin kamera ditolak atau tidak tersedia. Gunakan menu Link Ujian.", "error");
          rerender();
        }
      };

      const bindEvents = () => {
        document.getElementById("exam-back-dash")?.addEventListener("click", () => {
          stopCamera();
          mode = "DASHBOARD";
          statusMsg = "";
          rerender();
        });
        document.getElementById("exam-guide-toggle")?.addEventListener("click", () => {
          showGuide = !showGuide;
          rerender();
        });
        document.getElementById("exam-guide-close")?.addEventListener("click", () => {
          showGuide = false;
          rerender();
        });
        document.getElementById("exam-btn-mode-qr")?.addEventListener("click", () => {
          stopCamera();
          mode = "QR_CODE";
          statusMsg = "";
          rerender();
        });
        document.getElementById("exam-btn-mode-link")?.addEventListener("click", () => {
          stopCamera();
          mode = "LINK_UJIAN";
          statusMsg = "";
          rerender();
        });
        document.getElementById("exam-toggle-cam-btn")?.addEventListener("click", () => {
          if (isCameraActive) {
            stopCamera();
            rerender();
          } else {
            startCamera();
          }
        });
        document.getElementById("exam-url-input")?.addEventListener("input", (e) => {
          manualUrl = e.target.value;
          const valid = normalizeExamUrl(manualUrl);
          const el = document.getElementById("exam-url-status");
          if (el) {
            if (!manualUrl.trim()) {
              el.textContent = "Masukkan tautan website soal ujian yang valid.";
              el.style.color = "var(--muted)";
            } else if (valid) {
              el.textContent = "✓ Tautan soal ujian valid & siap dibuka!";
              el.style.color = "#15803d";
            } else {
              el.textContent = "⚠ Format tautan tidak valid (contoh: https://...).";
              el.style.color = "#be123c";
            }
          }
        });
      };

      bindEvents();
      document.getElementById("exam-modal-cancel")?.addEventListener("click", () => {
        stopCamera();
        close();
      });
      document.getElementById("exam-modal-start")?.addEventListener("click", () => {
        const valid = normalizeExamUrl(manualUrl);
        if (!valid) {
          showToast("Pilih QR Code atau masukkan Link Ujian yang valid terlebih dahulu.", "error");
          return;
        }
        stopCamera();
        close();
        launchAntiCheatExamOverlay(valid);
      });
    }
  });
}
