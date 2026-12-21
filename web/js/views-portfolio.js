import { markdownToHtml } from "./ai-service.js";
import {
  copyText,
  downloadWordDoc,
  esc,
  formatShortDate,
  getInitials,
  getLocalProfileExtras,
  normalizePhoneId,
  openModal,
  printOfficialDocA4,
  resolveTeacherSubjectsWeb,
  showToast
} from "./helpers.js";
import { sb } from "./supabase.js";

/* ==========================================================================
   SHARED HELPERS: SLUG, SHA-256 PIN, PUBLIC ROUTE PARSER & SHORTLINK
   ========================================================================== */
export function sanitizePortfolioSlug(raw) {
  return String(raw || "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/-{2,}/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 42);
}

export function suggestPortfolioSlug(fullName, fallbackSeed = "guru") {
  const withoutTitle = String(fullName || "")
    .split(",")[0]
    .replace(/\b(ibu|bapak|pak|bu|drs|dr|prof|hj|h)\.?\s*/gi, "")
    .trim();
  const token = withoutTitle
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .join("-")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/-{2,}/g, "-")
    .replace(/^-+|-+$/g, "");
  return sanitizePortfolioSlug(`dsakuguru-${token || String(fallbackSeed).slice(0, 6) || "guru"}`);
}

export function extractPublicPortfolioSlugFromUrl() {
  try {
    const params = new URLSearchParams(window.location.search || "");
    const qSlug = params.get("p") || params.get("portofolio");
    if (qSlug && sanitizePortfolioSlug(qSlug).length >= 3) {
      return sanitizePortfolioSlug(qSlug);
    }
    const rawHash = String(window.location.hash || "").replace(/^#\/?/, "").trim();
    if (rawHash.startsWith("p/")) {
      const s = sanitizePortfolioSlug(rawHash.slice(2).split("?")[0]);
      if (s.length >= 3) return s;
    }
    if (rawHash.startsWith("portofolio/")) {
      const s = sanitizePortfolioSlug(rawHash.slice(11).split("?")[0]);
      if (s.length >= 3) return s;
    }
    if (rawHash.startsWith("dsakuguru-")) {
      const s = sanitizePortfolioSlug(rawHash.split("?")[0]);
      if (s.length >= 4) return s;
    }
  } catch {
    return "";
  }
  return "";
}

export function getWebBaseUrl() {
  const origin = window.location.origin || "";
  let pathname = window.location.pathname || "/";
  if (pathname.endsWith("index.html")) pathname = pathname.slice(0, -10);
  return (origin + pathname).replace(/\/+$/, "");
}

export async function sha256HexWeb(raw) {
  const data = new TextEncoder().encode(String(raw || ""));
  const digest = await crypto.subtle.digest("SHA-256", data);
  return Array.from(new Uint8Array(digest), (b) => b.toString(16).padStart(2, "0")).join("");
}

function toIsGdAlias(slug) {
  return sanitizePortfolioSlug(slug).replace(/-/g, "_").slice(0, 30).replace(/^_+|_+$/g, "");
}

function requestIsGdJsonp(longUrl, customAlias = "") {
  return new Promise((resolve) => {
    const cbName = `__dsakuIsGd_${Date.now()}_${Math.floor(Math.random() * 100000)}`;
    const script = document.createElement("script");
    let settled = false;
    const finish = (val) => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      try {
        delete window[cbName];
      } catch {
        window[cbName] = undefined;
      }
      script.remove();
      resolve(val);
    };
    window[cbName] = (resp) => {
      if (resp && typeof resp.shorturl === "string" && resp.shorturl.startsWith("http")) {
        finish({ ok: true, shortUrl: resp.shorturl, usedCustomAlias: Boolean(customAlias) });
      } else {
        finish({ ok: false, error: resp?.errormessage || "Alias tidak tersedia" });
      }
    };
    const timer = setTimeout(() => finish({ ok: false, error: "Waktu habis" }), 9000);
    const aliasParam = customAlias ? `&shorturl=${encodeURIComponent(customAlias)}` : "";
    script.src = `https://is.gd/create.php?format=json&callback=${cbName}&url=${encodeURIComponent(longUrl)}${aliasParam}`;
    script.onerror = () => finish({ ok: false, error: "Gagal menghubungi is.gd" });
    document.head.appendChild(script);
  });
}

async function generateShortLinkWeb(longUrl, slug) {
  const alias = toIsGdAlias(slug);
  if (alias.length >= 5) {
    const custom = await requestIsGdJsonp(longUrl, alias);
    if (custom.ok) return custom;
  }
  const autoRes = await requestIsGdJsonp(longUrl, "");
  if (autoRes.ok) return autoRes;
  return {
    ok: false,
    error: "Layanan pemendek link sedang sibuk. Anda dapat membagikan link lengkap atau menempelkan link s.id pribadi."
  };
}

/* ==========================================================================
   PURE-JS ISO/IEC 18004 QR CODE MATRIX ENCODER (BYTE MODE, ECC-L, V1..V10)
   ========================================================================== */
const QR_SPECS = [
  { v: 1, data: 19, ec: 7, g1b: 1, g1d: 19, g2b: 0, g2d: 0, align: [] },
  { v: 2, data: 34, ec: 10, g1b: 1, g1d: 34, g2b: 0, g2d: 0, align: [6, 18] },
  { v: 3, data: 55, ec: 15, g1b: 1, g1d: 55, g2b: 0, g2d: 0, align: [6, 22] },
  { v: 4, data: 80, ec: 20, g1b: 1, g1d: 80, g2b: 0, g2d: 0, align: [6, 26] },
  { v: 5, data: 108, ec: 26, g1b: 1, g1d: 108, g2b: 0, g2d: 0, align: [6, 30] },
  { v: 6, data: 136, ec: 18, g1b: 2, g1d: 68, g2b: 0, g2d: 0, align: [6, 34] },
  { v: 7, data: 156, ec: 20, g1b: 2, g1d: 78, g2b: 0, g2d: 0, align: [6, 22, 38] },
  { v: 8, data: 194, ec: 24, g1b: 2, g1d: 97, g2b: 0, g2d: 0, align: [6, 24, 42] },
  { v: 9, data: 232, ec: 30, g1b: 2, g1d: 116, g2b: 0, g2d: 0, align: [6, 26, 46] },
  { v: 10, data: 274, ec: 18, g1b: 2, g1d: 68, g2b: 2, g2d: 69, align: [6, 28, 50] }
];

const GF_EXP = new Uint8Array(512);
const GF_LOG = new Uint8Array(256);
(function initGf() {
  let x = 1;
  for (let i = 0; i < 255; i++) {
    GF_EXP[i] = x;
    GF_LOG[x] = i;
    x <<= 1;
    if (x & 0x100) x ^= 0x11d;
  }
  for (let i = 255; i < 512; i++) GF_EXP[i] = GF_EXP[i - 255];
})();

function gfMul(a, b) {
  return a === 0 || b === 0 ? 0 : GF_EXP[GF_LOG[a] + GF_LOG[b]];
}

function rsComputeEcc(data, ecLen) {
  let gen = [1];
  for (let i = 0; i < ecLen; i++) {
    const next = new Array(gen.length + 1).fill(0);
    const factor = GF_EXP[i];
    for (let j = 0; j < gen.length; j++) {
      next[j] ^= gen[j];
      next[j + 1] ^= gfMul(gen[j], factor);
    }
    gen = next;
  }
  const rem = new Array(ecLen).fill(0);
  for (const b of data) {
    const factor = (b & 0xff) ^ rem[0];
    rem.shift();
    rem.push(0);
    if (factor !== 0) {
      for (let j = 0; j < ecLen; j++) rem[j] ^= gfMul(gen[j + 1], factor);
    }
  }
  return rem;
}

function encodeQrMatrix(text) {
  const bytes = Array.from(new TextEncoder().encode(String(text || "")));
  const spec = QR_SPECS.find((s) => 4 + (s.v <= 9 ? 8 : 16) + bytes.length * 8 <= s.data * 8);
  if (!spec) return null;

  const bits = [];
  const pushBits = (val, count) => {
    for (let i = count - 1; i >= 0; i--) bits.push((val >>> i) & 1);
  };
  pushBits(0b0100, 4);
  pushBits(bytes.length, spec.v <= 9 ? 8 : 16);
  for (const b of bytes) pushBits(b, 8);
  const capBits = spec.data * 8;
  for (let i = 0; i < Math.min(4, capBits - bits.length); i++) bits.push(0);
  while (bits.length % 8 !== 0) bits.push(0);
  let padToggle = true;
  while (bits.length < capBits) {
    pushBits(padToggle ? 0xec : 0x11, 8);
    padToggle = !padToggle;
  }

  const rawData = [];
  for (let i = 0; i < spec.data; i++) {
    let v = 0;
    for (let b = 0; b < 8; b++) v = (v << 1) | bits[i * 8 + b];
    rawData.push(v);
  }

  const dataBlocks = [];
  const eccBlocks = [];
  let off = 0;
  for (let i = 0; i < spec.g1b; i++) {
    const blk = rawData.slice(off, off + spec.g1d);
    off += spec.g1d;
    dataBlocks.push(blk);
    eccBlocks.push(rsComputeEcc(blk, spec.ec));
  }
  for (let i = 0; i < spec.g2b; i++) {
    const blk = rawData.slice(off, off + spec.g2d);
    off += spec.g2d;
    dataBlocks.push(blk);
    eccBlocks.push(rsComputeEcc(blk, spec.ec));
  }

  const codewords = [];
  const maxD = Math.max(spec.g1d, spec.g2d);
  for (let i = 0; i < maxD; i++) {
    for (const blk of dataBlocks) if (i < blk.length) codewords.push(blk[i]);
  }
  for (let i = 0; i < spec.ec; i++) {
    for (const ecc of eccBlocks) codewords.push(ecc[i]);
  }

  const size = 17 + 4 * spec.v;
  const m = Array.from({ length: size }, () => new Uint8Array(size));
  const f = Array.from({ length: size }, () => new Uint8Array(size));
  const setFunc = (r, c, dark) => {
    if (r >= 0 && r < size && c >= 0 && c < size) {
      m[r][c] = dark ? 1 : 0;
      f[r][c] = 1;
    }
  };

  for (let i = 0; i < size; i++) {
    setFunc(6, i, i % 2 === 0);
    setFunc(i, 6, i % 2 === 0);
  }
  const drawFinder = (top, left) => {
    for (let dr = -1; dr <= 7; dr++) {
      for (let dc = -1; dc <= 7; dc++) {
        const dist = Math.max(Math.abs(dr - 3), Math.abs(dc - 3));
        setFunc(top + dr, left + dc, dist !== 2 && dist !== 4);
      }
    }
  };
  drawFinder(0, 0);
  drawFinder(0, size - 7);
  drawFinder(size - 7, 0);

  for (const cr of spec.align) {
    for (const cc of spec.align) {
      const last = spec.align[spec.align.length - 1];
      if ((cr === 6 && cc === 6) || (cr === 6 && cc === last) || (cr === last && cc === 6)) continue;
      for (let dr = -2; dr <= 2; dr++) {
        for (let dc = -2; dc <= 2; dc++) {
          setFunc(cr + dr, cc + dc, Math.max(Math.abs(dr), Math.abs(dc)) !== 1);
        }
      }
    }
  }

  for (let i = 0; i <= 8; i++) {
    if (i !== 6) {
      setFunc(8, i, false);
      setFunc(i, 8, false);
    }
  }
  for (let i = 0; i <= 7; i++) {
    setFunc(8, size - 1 - i, false);
    setFunc(size - 1 - i, 8, false);
  }
  setFunc(size - 8, 8, true);

  if (spec.v >= 7) {
    let rem = spec.v;
    for (let i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1f25);
    const vBits = (spec.v << 12) | rem;
    for (let i = 0; i < 18; i++) {
      const dark = ((vBits >>> i) & 1) !== 0;
      const a = size - 11 + (i % 3);
      const b = Math.floor(i / 3);
      setFunc(a, b, dark);
      setFunc(b, a, dark);
    }
  }

  let bitIdx = 0;
  const totalBits = codewords.length * 8;
  let upward = true;
  for (let col = size - 1; col >= 1; col -= 2) {
    if (col === 6) col--;
    for (let i = 0; i < size; i++) {
      const row = upward ? size - 1 - i : i;
      for (let dc = 0; dc <= 1; dc++) {
        const c = col - dc;
        if (!f[row][c]) {
          m[row][c] = bitIdx < totalBits ? (codewords[bitIdx >>> 3] >>> (7 - (bitIdx & 7))) & 1 : 0;
          bitIdx++;
        }
      }
    }
    upward = !upward;
  }

  const drawFormat = (grid, mask) => {
    const data = (0b01 << 3) | mask;
    let rem = data;
    for (let i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
    const fBits = ((data << 10) | rem) ^ 0x5412;
    for (let i = 0; i <= 5; i++) grid[i][8] = (fBits >>> i) & 1;
    grid[7][8] = (fBits >>> 6) & 1;
    grid[8][8] = (fBits >>> 7) & 1;
    grid[8][7] = (fBits >>> 8) & 1;
    for (let i = 9; i <= 14; i++) grid[8][14 - i] = (fBits >>> i) & 1;
    for (let i = 0; i <= 7; i++) grid[8][size - 1 - i] = (fBits >>> i) & 1;
    for (let i = 8; i <= 14; i++) grid[size - 15 + i][8] = (fBits >>> i) & 1;
  };

  let bestGrid = null;
  let bestPenalty = Infinity;
  for (let mask = 0; mask < 8; mask++) {
    const cand = m.map((row) => row.slice());
    for (let r = 0; r < size; r++) {
      for (let c = 0; c < size; c++) {
        if (!f[r][c]) {
          let inv = false;
          if (mask === 0) inv = (r + c) % 2 === 0;
          else if (mask === 1) inv = r % 2 === 0;
          else if (mask === 2) inv = c % 3 === 0;
          else if (mask === 3) inv = (r + c) % 3 === 0;
          else if (mask === 4) inv = (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0;
          else if (mask === 5) inv = ((r * c) % 2) + ((r * c) % 3) === 0;
          else if (mask === 6) inv = (((r * c) % 2) + ((r * c) % 3)) % 2 === 0;
          else if (mask === 7) inv = (((r + c) % 2) + ((r * c) % 3)) % 2 === 0;
          if (inv) cand[r][c] ^= 1;
        }
      }
    }
    drawFormat(cand, mask);
    let pen = 0;
    for (let r = 0; r < size; r++) {
      let run = 1;
      for (let c = 1; c < size; c++) {
        if (cand[r][c] === cand[r][c - 1]) run++;
        else {
          if (run >= 5) pen += 3 + (run - 5);
          run = 1;
        }
      }
      if (run >= 5) pen += 3 + (run - 5);
    }
    for (let c = 0; c < size; c++) {
      let run = 1;
      for (let r = 1; r < size; r++) {
        if (cand[r][c] === cand[r - 1][c]) run++;
        else {
          if (run >= 5) pen += 3 + (run - 5);
          run = 1;
        }
      }
      if (run >= 5) pen += 3 + (run - 5);
    }
    for (let r = 0; r < size - 1; r++) {
      for (let c = 0; c < size - 1; c++) {
        const v = cand[r][c];
        if (cand[r][c + 1] === v && cand[r + 1][c] === v && cand[r + 1][c + 1] === v) pen += 3;
      }
    }
    if (pen < bestPenalty) {
      bestPenalty = pen;
      bestGrid = cand;
    }
  }
  return bestGrid;
}

function drawQrOnCanvas(canvas, text, darkColor = "#1E1145") {
  if (!canvas || !text) return false;
  const matrix = encodeQrMatrix(text);
  if (!matrix) return false;
  const dim = matrix.length;
  const quiet = 4;
  const total = dim + quiet * 2;
  const scale = Math.max(4, Math.floor(canvas.width / total));
  const actual = scale * total;
  canvas.width = actual;
  canvas.height = actual;
  const ctx = canvas.getContext("2d");
  ctx.fillStyle = "#FFFFFF";
  ctx.fillRect(0, 0, actual, actual);
  ctx.fillStyle = darkColor;
  for (let r = 0; r < dim; r++) {
    for (let c = 0; c < dim; c++) {
      if (matrix[r][c]) {
        ctx.fillRect((c + quiet) * scale, (r + quiet) * scale, scale, scale);
      }
    }
  }
  return true;
}

function downloadQrPosterPng(config, shareUrl) {
  const matrix = encodeQrMatrix(shareUrl);
  if (!matrix) {
    showToast("Link terlalu panjang atau tidak valid untuk QR Code.", "error");
    return;
  }
  const width = 1080;
  const height = 1420;
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext("2d");

  const roundRect = (x, y, w, h, r) => {
    ctx.beginPath();
    ctx.moveTo(x + r, y);
    ctx.arcTo(x + w, y, x + w, y + h, r);
    ctx.arcTo(x + w, y + h, x, y + h, r);
    ctx.arcTo(x, y + h, x, y, r);
    ctx.arcTo(x, y, x + w, y, r);
    ctx.closePath();
  };

  // Background
  const bg = ctx.createLinearGradient(0, 0, width, height);
  bg.addColorStop(0, "#F5F3FF");
  bg.addColorStop(0.5, "#EDE9FE");
  bg.addColorStop(1, "#FFFDF7");
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, width, height);

  // Header
  const headerH = 385;
  const hg = ctx.createLinearGradient(0, 0, width, headerH);
  hg.addColorStop(0, "#4C1D95");
  hg.addColorStop(0.55, "#6D28D9");
  hg.addColorStop(1, "#7C3AED");
  ctx.fillStyle = hg;
  roundRect(0, -40, width, headerH + 40, 54);
  ctx.fill();

  ctx.fillStyle = "rgba(255,255,255,0.14)";
  ctx.beginPath();
  ctx.arc(width - 90, 70, 150, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = "rgba(245,196,67,0.18)";
  ctx.beginPath();
  ctx.arc(110, headerH - 35, 115, 0, Math.PI * 2);
  ctx.fill();

  // Top gold pill
  const badgeText = "D'SAKU GURU  •  PORTOFOLIO & ARSIP DIGITAL";
  ctx.font = "800 22px 'Plus Jakarta Sans', system-ui, sans-serif";
  const bw = ctx.measureText(badgeText).width + 64;
  ctx.fillStyle = "#F5C443";
  roundRect((width - bw) / 2, 48, bw, 52, 26);
  ctx.fill();
  ctx.fillStyle = "#3B1676";
  ctx.textAlign = "center";
  ctx.fillText(badgeText, width / 2, 82);

  // Teacher Name & School
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "900 46px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText((config.fullName || "Guru D'Saku Guru").slice(0, 36), width / 2, 182);

  ctx.fillStyle = "#EDE9FE";
  ctx.font = "600 28px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText(`${config.schoolName || "Satuan Pendidikan"}  •  Jenjang ${config.jenjangCode || "SD"}`, width / 2, 236);

  ctx.fillStyle = "#FDE68A";
  ctx.font = "italic 600 23px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText((config.headline || "CV Profesional & Etalase Perangkat Ajar Kurikulum Merdeka").slice(0, 62), width / 2, 286);

  // Center QR Card
  const cardTop = headerH - 42;
  ctx.fillStyle = "rgba(76, 29, 149, 0.10)";
  roundRect(90, cardTop + 10, width - 180, 1175 - cardTop, 42);
  ctx.fill();
  ctx.fillStyle = "#FFFFFF";
  roundRect(90, cardTop, width - 180, 1175 - cardTop, 42);
  ctx.fill();
  ctx.strokeStyle = "#DDD6FE";
  ctx.lineWidth = 3;
  ctx.stroke();

  ctx.fillStyle = "#5B21B6";
  ctx.font = "800 30px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText("Pindai QR untuk Membuka Portofolio", width / 2, cardTop + 68);

  // Draw QR inside card
  const qrSize = 510;
  const qrLeft = (width - qrSize) / 2;
  const qrTop = cardTop + 98;
  ctx.fillStyle = "#F5F3FF";
  roundRect(qrLeft - 18, qrTop - 18, qrSize + 36, qrSize + 36, 28);
  ctx.fill();
  ctx.fillStyle = "#FFFFFF";
  ctx.fillRect(qrLeft, qrTop, qrSize, qrSize);

  const dim = matrix.length;
  const quiet = 4;
  const total = dim + quiet * 2;
  const cell = qrSize / total;
  ctx.fillStyle = "#1E1145";
  for (let r = 0; r < dim; r++) {
    for (let c = 0; c < dim; c++) {
      if (matrix[r][c]) {
        ctx.fillRect(qrLeft + (c + quiet) * cell, qrTop + (r + quiet) * cell, Math.ceil(cell), Math.ceil(cell));
      }
    }
  }

  // Link box
  ctx.fillStyle = "#F5F3FF";
  roundRect(136, 1015, width - 272, 116, 22);
  ctx.fill();
  ctx.fillStyle = "#4C1D95";
  ctx.font = "700 24px ui-monospace, SFMono-Regular, monospace";
  const cleanDisp = shareUrl.replace(/^https?:\/\//, "");
  ctx.fillText(cleanDisp.length > 48 ? cleanDisp.slice(0, 48) + "…" : cleanDisp, width / 2, 1082);

  // Footer summary
  const parts = [];
  if (config.stats?.documentsCount > 0) parts.push(`${config.stats.documentsCount} Perangkat Ajar`);
  if (config.stats?.classroomsCount > 0) parts.push(`${config.stats.classroomsCount} Kelas Diampu`);
  if (config.stats?.journalsCount > 0) parts.push(`${config.stats.journalsCount} Jurnal Mengajar`);
  ctx.fillStyle = "#4C1D95";
  ctx.font = "800 26px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText(parts.join("  •  ") || "CV Pribadi  •  Arsip Perangkat Ajar  •  Siap Supervisi", width / 2, 1248);

  ctx.fillStyle = "#64748B";
  ctx.font = "500 22px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText(
    config.accessPinHash
      ? "🔒 Dilindungi PIN Akses Kepala Sekolah / Pengawas"
      : "🌐 Dapat diakses langsung tanpa login • Siap Cetak A4 & Unduh Word",
    width / 2,
    1296
  );
  ctx.fillText("Dibuat otomatis dengan Aplikasi D'SAKU GURU", width / 2, 1344);

  const a = document.createElement("a");
  a.href = canvas.toDataURL("image/png");
  a.download = `QR_Portofolio_${config.slug || "guru"}.png`;
  a.click();
  showToast("Kartu QR Portofolio PNG berhasil diunduh! Siap kirim ke WA.", "success");
}

/* ==========================================================================
   LOGGED-IN TEACHER PORTFOLIO MANAGER VIEW (ANDROID 1:1 PARITY)
   ========================================================================== */
function getPortfolioDraft(state) {
  const u = state.user;
  const extras = getLocalProfileExtras(u.id);
  const settingRow = (state.appSettings || []).find((s) => s.key === `portfolio_user_${u.id}`);
  let saved = null;
  if (settingRow?.value) {
    try {
      saved = JSON.parse(settingRow.value);
    } catch {
      saved = null;
    }
  }
  const subjects = resolveTeacherSubjectsWeb(u, extras);
  const scheduleSummary = (state.schedules || [])
    .slice()
    .sort((a, b) => (a.day_order - b.day_order) || String(a.start_time).localeCompare(String(b.start_time)))
    .slice(0, 18)
    .map((s) => {
      const days = { 1: "Senin", 2: "Selasa", 3: "Rabu", 4: "Kamis", 5: "Jumat", 6: "Sabtu" };
      return `${days[s.day_order] || "Hari"} • ${s.start_time}–${s.end_time} • ${s.subject} • ${s.classroom_name}`;
    });

  if (!state.portfolioDraft || state.portfolioDraft.userId !== u.id) {
    state.portfolioDraft = {
      userId: u.id,
      slug: saved?.slug || suggestPortfolioSlug(u.full_name, u.id.slice(0, 4)),
      previousSlug: saved?.slug || "",
      isPublished: saved ? Boolean(saved.isPublished) : true,
      fullName: saved?.fullName || u.full_name || "",
      nip: saved?.nip || u.nip || "-",
      schoolName: saved?.schoolName || u.school_name || "",
      jenjangCode: u.jenjang_code || "SD",
      kota: extras.kota || "",
      academicYear: extras.academicYear || "2026/2027",
      subjectsTaught: subjects,
      headline: saved?.headline || (u.jenjang_code === "SD" && extras.isGuruKelasSd !== false
        ? "Guru Kelas SD • Pendidik Kurikulum Merdeka"
        : `Guru ${subjects.slice(0, 2).join(", ")} • Kurikulum Merdeka`),
      bio: saved?.bio || "Mendidik dengan hati, menumbuhkan karakter Profil Pelajar Pancasila, dan menghadirkan pembelajaran bermakna setiap hari.",
      education: saved?.education || "",
      experience: saved?.experience || "",
      certifications: saved?.certifications || "",
      achievements: saved?.achievements || "",
      contactEmail: saved?.contactEmail ?? (u.email || ""),
      contactWhatsapp: saved?.contactWhatsapp || "",
      shareAllDocuments: saved ? saved.shareAllDocuments !== false : true,
      selectedDocumentIds: Array.isArray(saved?.selectedDocumentIds) ? saved.selectedDocumentIds : [],
      showTeachingStats: saved ? saved.showTeachingStats !== false : true,
      showScheduleSummary: saved ? saved.showScheduleSummary !== false : true,
      accessPinHash: saved?.accessPinHash || "",
      customShortUrl: saved?.customShortUrl || "",
      webBaseUrlOverride: saved?.webBaseUrlOverride || "",
      authorNameForDocs: u.full_name || "",
      tab: "link"
    };
  }

  const draft = state.portfolioDraft;
  const docsCount = draft.shareAllDocuments
    ? (state.documents || []).length
    : (draft.selectedDocumentIds || []).filter((id) => (state.documents || []).some((d) => d.id === id)).length;

  draft.stats = {
    classroomsCount: (state.classrooms || []).length,
    journalsCount: (state.journals || []).length,
    schedulesCount: (state.schedules || []).length,
    documentsCount: docsCount
  };
  draft.scheduleSummary = scheduleSummary;
  draft.subjectsTaught = subjects;
  draft.fullName = u.full_name || draft.fullName;
  draft.nip = u.nip || draft.nip;
  draft.schoolName = u.school_name || draft.schoolName;
  draft.jenjangCode = u.jenjang_code || draft.jenjangCode;
  draft.kota = extras.kota || draft.kota;
  draft.academicYear = extras.academicYear || draft.academicYear;
  draft.authorNameForDocs = u.full_name || draft.authorNameForDocs;
  return draft;
}

function resolvePortfolioUrlsWeb(draft) {
  const base = (draft.webBaseUrlOverride || getWebBaseUrl()).replace(/\/+$/, "");
  const slug = sanitizePortfolioSlug(draft.slug);
  const fullUrl = base && slug ? `${base}/#p/${slug}` : "";
  const shortClean = String(draft.customShortUrl || "").trim();
  const shareUrl = /^https?:\/\//i.test(shortClean) ? shortClean : fullUrl;
  return { base, slug, fullUrl, shareUrl };
}

export function renderPortofolioManagerView(state) {
  const draft = getPortfolioDraft(state);
  const { fullUrl, shareUrl } = resolvePortfolioUrlsWeb(draft);
  const tab = draft.tab || "link";

  return `
    <div class="stack">
      <div class="hero-card">
        <div class="row-between" style="position:relative;z-index:1;gap:14px;flex-wrap:wrap;">
          <div>
            <span class="pill" style="background:${draft.isPublished ? "rgba(16,185,129,0.28)" : "rgba(245,158,11,0.32)"};color:#fff;">
              ${draft.isPublished ? "🌐 Portofolio Publik Aktif" : "🔒 Portofolio Nonaktif (Privat)"}
              ${draft.accessPinHash ? " • PIN Aktif" : ""}
            </span>
            <h2 style="margin:6px 0 4px;font-size:22px;font-weight:900;">Portofolio &amp; Arsip Digital Guru</h2>
            <p style="margin:0;">Satu tautan profesional berisi CV pribadi, perangkat ajar siap cetak/unduh Word, &amp; bukti kinerja untuk Kepala Sekolah atau Pengawas.</p>
          </div>
          <div class="toolbar-group">
            <label class="pf-switch-pill">
              <input type="checkbox" id="pf-publish-toggle" ${draft.isPublished ? "checked" : ""} />
              <span>${draft.isPublished ? "Aktif di Publik" : "Nonaktifkan"}</span>
            </label>
            <button type="button" class="btn" style="background:#F5C443;color:#3B1676;font-weight:900;" id="pf-save-top-btn">
              💾 Simpan &amp; Publikasikan
            </button>
          </div>
        </div>
      </div>

      <div class="toolbar">
        <div class="toolbar-group">
          <button type="button" class="btn ${tab === "link" ? "btn-primary" : "btn-outline"}" data-pf-tab="link">🔗 Link Khusus &amp; QR</button>
          <button type="button" class="btn ${tab === "cv" ? "btn-primary" : "btn-outline"}" data-pf-tab="cv">👤 CV &amp; Biodata Guru</button>
          <button type="button" class="btn ${tab === "privacy" ? "btn-primary" : "btn-outline"}" data-pf-tab="privacy">📁 Arsip &amp; Privasi (${draft.stats.documentsCount})</button>
        </div>
        ${fullUrl ? `
          <a class="btn btn-outline" href="${esc(fullUrl)}" target="_blank" rel="noopener">👁 Pratinjau Halaman Publik</a>
        ` : ""}
      </div>

      ${tab === "link" ? `
        <div class="grid-2">
          <div class="card stack" style="gap:12px;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16.5px;font-weight:900;">🔗 Alamat Link Khusus &amp; Shortlink</h3>
              <div class="muted">Buat nama link unik Anda sendiri (contoh: <strong>dsakuguru-budi</strong>), lalu perpendek otomatis 1-klik atau tempel link s.id pribadi.</div>
            </div>

            <div class="field" style="margin:0;">
              <label>Nama Link Khusus (Slug)</label>
              <input class="input" id="pf-slug-input" value="${esc(draft.slug)}" placeholder="dsakuguru-budi" />
            </div>

            <div class="pf-url-box">
              <div class="muted" style="font-size:11.5px;font-weight:800;color:var(--primary);">Link Lengkap Portofolio:</div>
              <div class="pf-url-mono" id="pf-full-url-preview">${esc(fullUrl || "-")}</div>
            </div>

            <div class="row-between" style="gap:8px;flex-wrap:wrap;">
              <button type="button" class="btn btn-primary" id="pf-shorten-btn">⚡ Buat Link Pendek Otomatis (Gratis)</button>
              <span class="muted" style="font-size:11.5px;">Menggunakan is.gd tanpa perlu daftar/login</span>
            </div>

            <div class="field" style="margin:0;">
              <label>Link Pendek Aktif (is.gd / s.id opsional)</label>
              <input class="input" id="pf-shorturl-input" value="${esc(draft.customShortUrl)}" placeholder="https://is.gd/dsakuguru_budi atau https://s.id/budisantoso" />
            </div>

            <div class="toolbar-group">
              <button type="button" class="btn btn-outline" id="pf-copy-btn">📋 Salin Link</button>
              <button type="button" class="btn btn-primary" id="pf-wa-btn">💬 Kirim via WhatsApp</button>
              ${shareUrl ? `<a class="btn btn-outline" href="${esc(shareUrl)}" target="_blank" rel="noopener">↗ Buka Link</a>` : ""}
            </div>
          </div>

          <div class="card stack" style="gap:12px;align-items:center;text-align:center;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16.5px;font-weight:900;">📱 Kartu QR Portofolio Digital</h3>
              <div class="muted">Pindai langsung dari HP Kepala Sekolah / Pengawas atau cetak di sampul map supervisi.</div>
            </div>
            <div class="pf-qr-frame">
              <canvas id="pf-qr-canvas" width="240" height="240"></canvas>
            </div>
            <div class="muted" style="font-size:12px;font-family:ui-monospace,monospace;word-break:break-all;">
              ${esc(shareUrl || "")}
            </div>
            <button type="button" class="btn btn-primary" id="pf-download-qr-btn">🖼 Unduh Kartu QR Poster (PNG)</button>
          </div>
        </div>
      ` : ""}

      ${tab === "cv" ? `
        <div class="card stack" style="gap:12px;">
          <div>
            <h3 style="margin:0 0 4px;font-size:16.5px;font-weight:900;">👤 CV &amp; Profil Profesional Guru</h3>
            <div class="muted">Nama (${esc(draft.fullName)}), NIP (${esc(draft.nip)}), Sekolah (${esc(draft.schoolName || "-")}), dan Mapel Diampu otomatis tersinkron dari menu Profil.</div>
          </div>
          <div class="field" style="margin:0;">
            <label>Jabatan / Tagline Profesional</label>
            <input class="input" id="pf-headline" value="${esc(draft.headline)}" placeholder="Guru Kelas SD • Penggerak Literasi" />
          </div>
          <div class="field" style="margin:0;">
            <label>Tentang Saya / Moto Mengajar</label>
            <textarea class="textarea" id="pf-bio" rows="3" placeholder="Tuliskan filosofi atau moto mengajar Anda...">${esc(draft.bio)}</textarea>
          </div>
          <div class="grid-2">
            <div class="field" style="margin:0;">
              <label>Riwayat Pendidikan (1 baris per jenjang)</label>
              <textarea class="textarea" id="pf-education" rows="4" placeholder="S1 PGSD - UPI Bandung (2015)&#10;PPG Dalam Jabatan (2022)">${esc(draft.education)}</textarea>
            </div>
            <div class="field" style="margin:0;">
              <label>Pengalaman Mengajar &amp; Tugas Tambahan</label>
              <textarea class="textarea" id="pf-experience" rows="4" placeholder="Guru Kelas SDN 01 Nusantara (2016 – Sekarang)&#10;Koordinator Literasi Sekolah">${esc(draft.experience)}</textarea>
            </div>
          </div>
          <div class="grid-2">
            <div class="field" style="margin:0;">
              <label>Sertifikat, Diklat &amp; Pelatihan (PMM / Guru Penggerak)</label>
              <textarea class="textarea" id="pf-certifications" rows="4" placeholder="Guru Penggerak Angkatan 9&#10;Sertifikat Kurikulum Merdeka PMM">${esc(draft.certifications)}</textarea>
            </div>
            <div class="field" style="margin:0;">
              <label>Prestasi &amp; Karya Inovatif (Opsional)</label>
              <textarea class="textarea" id="pf-achievements" rows="4" placeholder="Juara 1 Guru Berprestasi Tingkat Kecamatan 2025">${esc(draft.achievements)}</textarea>
            </div>
          </div>
          <div class="grid-2">
            <div class="field" style="margin:0;">
              <label>Email Publik (kosongkan jika ingin disembunyikan)</label>
              <input class="input" id="pf-contact-email" value="${esc(draft.contactEmail)}" placeholder="nama@sekolah.id" />
            </div>
            <div class="field" style="margin:0;">
              <label>Nomor WhatsApp Publik (Opsional)</label>
              <input class="input" id="pf-contact-wa" value="${esc(draft.contactWhatsapp)}" placeholder="0812xxxxxxxx" />
            </div>
          </div>
        </div>
      ` : ""}

      ${tab === "privacy" ? `
        <div class="grid-2">
          <div class="card stack" style="gap:12px;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16.5px;font-weight:900;">🛡 Privasi Data &amp; PIN Supervisi</h3>
              <div class="muted" style="color:var(--teal);font-weight:700;">✓ Data pribadi siswa (nama, nilai individu, presensi, kontak ortu) TIDAK PERNAH ditampilkan di halaman publik.</div>
            </div>
            <label class="pf-check-row">
              <input type="checkbox" id="pf-show-stats" ${draft.showTeachingStats ? "checked" : ""} />
              <div>
                <strong>Tampilkan Ringkasan Statistik Kinerja</strong>
                <div class="muted" style="font-size:12px;">${draft.stats.classroomsCount} Kelas • ${draft.stats.journalsCount} Jurnal • ${draft.stats.schedulesCount} Sesi Jadwal</div>
              </div>
            </label>
            <label class="pf-check-row">
              <input type="checkbox" id="pf-show-schedule" ${draft.showScheduleSummary ? "checked" : ""} />
              <div>
                <strong>Tampilkan Ringkasan Jadwal Mengajar</strong>
                <div class="muted" style="font-size:12px;">Menampilkan hari, jam, mapel &amp; nama kelas saja</div>
              </div>
            </label>

            <div class="smart-autofill-box" style="margin-top:4px;">
              <strong style="font-size:13px;">🔒 PIN Akses Kepala Sekolah / Pengawas (Opsional)</strong>
              <div class="muted" style="font-size:12px;margin:4px 0 8px;">
                ${draft.accessPinHash
                  ? "Status: <strong>PIN AKTIF</strong> — Pengunjung wajib memasukkan PIN untuk membuka portofolio."
                  : "Status: <strong>Terbuka Tanpa PIN</strong> — Siapa pun pemilik link bisa langsung melihat portofolio."}
              </div>
              <div class="toolbar-group">
                <input class="input" id="pf-pin-input" type="password" inputmode="numeric" maxlength="6" placeholder="PIN 4–6 angka" style="max-width:160px;" />
                <button type="button" class="btn btn-primary" id="pf-set-pin-btn">Pasang PIN</button>
                ${draft.accessPinHash ? `<button type="button" class="btn btn-outline" id="pf-clear-pin-btn">Hapus PIN</button>` : ""}
              </div>
            </div>
          </div>

          <div class="card stack" style="gap:10px;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16.5px;font-weight:900;">📁 Etalase Perangkat Ajar (${(state.documents || []).length} Dokumen)</h3>
              <div class="muted">Dokumen yang dipilih dapat langsung dibaca, dicetak PDF A4, dan diunduh Word (.doc) oleh Kepala Sekolah / Pengawas.</div>
            </div>
            <label class="pf-check-row">
              <input type="checkbox" id="pf-share-all-docs" ${draft.shareAllDocuments ? "checked" : ""} />
              <div>
                <strong>Tampilkan Semua Perangkat Ajar Saya</strong>
                <div class="muted" style="font-size:12px;">Otomatis menampilkan seluruh RPP, Modul Ajar, ATP, LKPD &amp; Bank Soal terbaru</div>
              </div>
            </label>
            ${!draft.shareAllDocuments ? `
              <div class="stack" style="gap:6px;max-height:320px;overflow:auto;">
                ${(state.documents || []).length === 0
                  ? `<div class="muted">Belum ada perangkat ajar tersimpan. Buat dokumen di menu Asisten AI terlebih dahulu.</div>`
                  : (state.documents || []).map((d) => {
                      const checked = (draft.selectedDocumentIds || []).includes(d.id);
                      return `
                        <label class="pf-check-row">
                          <input type="checkbox" class="pf-doc-checkbox" data-doc-id="${esc(d.id)}" ${checked ? "checked" : ""} />
                          <div style="min-width:0;">
                            <strong style="display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(d.judul)}</strong>
                            <div class="muted" style="font-size:11.5px;">${esc(d.feature_code)} • ${esc(d.mapel)} • ${esc(d.kelas)}</div>
                          </div>
                        </label>
                      `;
                    }).join("")}
              </div>
            ` : ""}
          </div>
        </div>
      ` : ""}

      <div class="row-between card" style="flex-wrap:wrap;gap:10px;">
        <div class="muted">Jangan lupa klik Simpan setelah mengubah slug, CV, PIN, atau link pendek agar tersinkron ke Cloud &amp; Android.</div>
        <button type="button" class="btn btn-primary" id="pf-save-bottom-btn">💾 Simpan &amp; Publikasikan Portofolio</button>
      </div>
    </div>
  `;
}

export function bindPortofolioManagerEvents(state, actions) {
  const draft = getPortfolioDraft(state);
  const { fullUrl, shareUrl } = resolvePortfolioUrlsWeb(draft);

  // Render live QR preview on canvas if visible
  const qrCanvas = document.getElementById("pf-qr-canvas");
  if (qrCanvas && shareUrl) {
    drawQrOnCanvas(qrCanvas, shareUrl);
  }

  document.querySelectorAll("[data-pf-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      draft.tab = btn.dataset.pfTab;
      actions.render();
    });
  });

  document.getElementById("pf-publish-toggle")?.addEventListener("change", (e) => {
    draft.isPublished = e.target.checked;
    actions.render();
  });

  document.getElementById("pf-slug-input")?.addEventListener("input", (e) => {
    draft.slug = e.target.value.toLowerCase();
    const preview = document.getElementById("pf-full-url-preview");
    const urls = resolvePortfolioUrlsWeb(draft);
    if (preview) preview.textContent = urls.fullUrl || "-";
    const c = document.getElementById("pf-qr-canvas");
    if (c && urls.shareUrl) drawQrOnCanvas(c, urls.shareUrl);
  });

  document.getElementById("pf-shorturl-input")?.addEventListener("input", (e) => {
    draft.customShortUrl = e.target.value.trim();
    const urls = resolvePortfolioUrlsWeb(draft);
    const c = document.getElementById("pf-qr-canvas");
    if (c && urls.shareUrl) drawQrOnCanvas(c, urls.shareUrl);
  });

  document.getElementById("pf-shorten-btn")?.addEventListener("click", async (e) => {
    const urls = resolvePortfolioUrlsWeb(draft);
    if (!urls.fullUrl) {
      showToast("Isi nama link khusus terlebih dahulu.", "error");
      return;
    }
    const btn = e.currentTarget;
    btn.disabled = true;
    btn.textContent = "⏳ Memproses link pendek...";
    const res = await generateShortLinkWeb(urls.fullUrl, urls.slug);
    btn.disabled = false;
    btn.textContent = "⚡ Buat Link Pendek Otomatis (Gratis)";
    if (res.ok) {
      draft.customShortUrl = res.shortUrl;
      showToast(`Link pendek siap: ${res.shortUrl}. Klik Simpan agar tersinkron!`, "success");
      actions.render();
    } else {
      showToast(res.error || "Gagal membuat link pendek.", "error");
    }
  });

  document.getElementById("pf-copy-btn")?.addEventListener("click", async () => {
    const urls = resolvePortfolioUrlsWeb(draft);
    if (!urls.shareUrl) return;
    await copyText(urls.shareUrl);
    showToast(`Link disalin: ${urls.shareUrl}`, "success");
  });

  document.getElementById("pf-wa-btn")?.addEventListener("click", () => {
    const urls = resolvePortfolioUrlsWeb(draft);
    if (!urls.shareUrl) return;
    const pinNote = draft.accessPinHash ? "\n(Dilindungi PIN akses khusus)" : "";
    const text = `Assalamu'alaikum / Selamat pagi.\nBerikut tautan *Portofolio & Arsip Perangkat Ajar Digital* saya:\n\n👤 Guru: ${draft.fullName}\n🏫 Sekolah: ${draft.schoolName || "-"}\n🔗 Link: ${urls.shareUrl}${pinNote}\n\nDapat langsung dibuka, dicetak PDF A4, atau diunduh format Word (.doc) tanpa login. Terima kasih.`;
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, "_blank", "noopener");
  });

  document.getElementById("pf-download-qr-btn")?.addEventListener("click", () => {
    const urls = resolvePortfolioUrlsWeb(draft);
    if (!urls.shareUrl) return;
    downloadQrPosterPng(draft, urls.shareUrl);
  });

  // CV inputs
  const bindVal = (id, key) => {
    document.getElementById(id)?.addEventListener("input", (e) => {
      draft[key] = e.target.value;
    });
  };
  bindVal("pf-headline", "headline");
  bindVal("pf-bio", "bio");
  bindVal("pf-education", "education");
  bindVal("pf-experience", "experience");
  bindVal("pf-certifications", "certifications");
  bindVal("pf-achievements", "achievements");
  bindVal("pf-contact-email", "contactEmail");
  bindVal("pf-contact-wa", "contactWhatsapp");

  // Privacy & Document checkboxes
  document.getElementById("pf-show-stats")?.addEventListener("change", (e) => {
    draft.showTeachingStats = e.target.checked;
  });
  document.getElementById("pf-show-schedule")?.addEventListener("change", (e) => {
    draft.showScheduleSummary = e.target.checked;
  });
  document.getElementById("pf-share-all-docs")?.addEventListener("change", (e) => {
    draft.shareAllDocuments = e.target.checked;
    if (!draft.shareAllDocuments && (!draft.selectedDocumentIds || draft.selectedDocumentIds.length === 0)) {
      draft.selectedDocumentIds = (state.documents || []).map((d) => d.id);
    }
    actions.render();
  });
  document.querySelectorAll(".pf-doc-checkbox").forEach((cb) => {
    cb.addEventListener("change", () => {
      const id = cb.dataset.docId;
      const set = new Set(draft.selectedDocumentIds || []);
      if (cb.checked) set.add(id);
      else set.delete(id);
      draft.selectedDocumentIds = Array.from(set);
    });
  });

  document.getElementById("pf-set-pin-btn")?.addEventListener("click", async () => {
    const raw = String(document.getElementById("pf-pin-input")?.value || "").replace(/\D/g, "");
    if (raw.length < 4) {
      showToast("PIN minimal 4 angka.", "error");
      return;
    }
    draft.accessPinHash = await sha256HexWeb(raw);
    showToast("PIN dipasang. Klik Simpan agar aktif di halaman publik.", "success");
    actions.render();
  });

  document.getElementById("pf-clear-pin-btn")?.addEventListener("click", () => {
    draft.accessPinHash = "";
    showToast("PIN dihapus. Klik Simpan untuk menerapkan.", "info");
    actions.render();
  });

  const handleSave = async () => {
    const cleanSlug = sanitizePortfolioSlug(draft.slug);
    if (cleanSlug.length < 4) {
      showToast("Nama link khusus minimal 4 karakter.", "error");
      return;
    }
    try {
      // Check slug collision
      const existing = await sb.select("dsaku_app_settings", { key: `eq.portfolio_slug_${cleanSlug}`, limit: 1 });
      if (Array.isArray(existing) && existing.length > 0) {
        try {
          const parsed = JSON.parse(existing[0].value || "{}");
          if (parsed.userId && parsed.userId !== draft.userId) {
            showToast(`Nama link "${cleanSlug}" sudah dipakai guru lain. Tambahkan angka atau nama sekolah.`, "error");
            return;
          }
        } catch {
          // ignore malformed
        }
      }

      const now = Date.now();
      draft.slug = cleanSlug;
      const payloadJson = {
        userId: draft.userId,
        slug: cleanSlug,
        isPublished: Boolean(draft.isPublished),
        fullName: draft.fullName,
        nip: draft.nip,
        schoolName: draft.schoolName,
        jenjangCode: draft.jenjangCode,
        kota: draft.kota,
        academicYear: draft.academicYear,
        subjectsTaught: draft.subjectsTaught || [],
        headline: draft.headline || "",
        bio: draft.bio || "",
        education: draft.education || "",
        experience: draft.experience || "",
        certifications: draft.certifications || "",
        achievements: draft.achievements || "",
        contactEmail: draft.contactEmail || "",
        contactWhatsapp: draft.contactWhatsapp || "",
        shareAllDocuments: Boolean(draft.shareAllDocuments),
        selectedDocumentIds: draft.selectedDocumentIds || [],
        showTeachingStats: Boolean(draft.showTeachingStats),
        showScheduleSummary: Boolean(draft.showScheduleSummary),
        accessPinHash: draft.accessPinHash || "",
        customShortUrl: draft.customShortUrl || "",
        webBaseUrlOverride: draft.webBaseUrlOverride || "",
        stats: draft.stats,
        scheduleSummary: draft.scheduleSummary || [],
        authorNameForDocs: draft.authorNameForDocs || draft.fullName,
        updatedAtMs: now
      };

      const rows = [
        {
          key: `portfolio_user_${draft.userId}`,
          value: JSON.stringify(payloadJson),
          updated_by: draft.fullName,
          updated_at_ms: now
        },
        {
          key: `portfolio_slug_${cleanSlug}`,
          value: JSON.stringify({
            userId: draft.userId,
            slug: cleanSlug,
            fullName: draft.fullName,
            isPublished: Boolean(draft.isPublished),
            updatedAtMs: now
          }),
          updated_by: draft.fullName,
          updated_at_ms: now
        }
      ];

      // Auto-register live hosted HTTPS base URL so Android knows the live GitHub Pages URL
      const liveBase = getWebBaseUrl();
      if (/^https:\/\//i.test(liveBase) && !/localhost|127\.0\.0\.1/i.test(liveBase)) {
        rows.push({
          key: "portfolio_web_base_url",
          value: liveBase,
          updated_by: draft.fullName,
          updated_at_ms: now
        });
      }

      if (draft.previousSlug && draft.previousSlug !== cleanSlug) {
        rows.push({
          key: `portfolio_slug_${sanitizePortfolioSlug(draft.previousSlug)}`,
          value: JSON.stringify({
            userId: draft.userId,
            slug: sanitizePortfolioSlug(draft.previousSlug),
            fullName: draft.fullName,
            isPublished: false,
            redirectSlug: cleanSlug,
            updatedAtMs: now
          }),
          updated_by: draft.fullName,
          updated_at_ms: now
        });
      }

      await sb.upsert("dsaku_app_settings", rows, "key");
      draft.previousSlug = cleanSlug;
      // Keep local state.appSettings in sync
      state.appSettings = [
        ...(state.appSettings || []).filter((s) => s.key !== `portfolio_user_${draft.userId}`),
        rows[0]
      ];
      showToast(
        draft.isPublished
          ? "Portofolio berhasil disimpan & aktif di publik!"
          : "Portofolio disimpan (status privat / nonaktif).",
        "success"
      );
      actions.render();
    } catch (err) {
      showToast("Gagal menyimpan portofolio: " + err.message, "error");
    }
  };

  document.getElementById("pf-save-top-btn")?.addEventListener("click", handleSave);
  document.getElementById("pf-save-bottom-btn")?.addEventListener("click", handleSave);
}

/* ==========================================================================
   PUBLIC PORTFOLIO VIEWER (ZERO LOGIN REQUIRED — FOR PRINCIPALS & SUPERVISORS)
   ========================================================================== */
const publicViewState = {
  slug: "",
  loading: false,
  error: "",
  portfolio: null,
  documents: [],
  unlocked: false,
  docFilter: "ALL",
  docSearch: ""
};

export async function mountPublicPortfolioPage(slug, rootEl, onExitToLogin) {
  publicViewState.slug = slug;
  publicViewState.loading = true;
  publicViewState.error = "";
  publicViewState.portfolio = null;
  publicViewState.documents = [];
  publicViewState.unlocked = false;
  publicViewState.docFilter = "ALL";
  publicViewState.docSearch = "";

  const paint = () => {
    rootEl.innerHTML = renderPublicHtml();
    bindPublicEvents(paint, onExitToLogin);
  };
  paint();

  try {
    const slugRows = await sb.select("dsaku_app_settings", {
      key: `eq.portfolio_slug_${slug}`,
      limit: 1
    });
    if (!Array.isArray(slugRows) || slugRows.length === 0) {
      publicViewState.loading = false;
      publicViewState.error = `Portofolio dengan alamat "${slug}" tidak ditemukan.`;
      paint();
      return;
    }
    let pointer = JSON.parse(slugRows[0].value || "{}");
    if (pointer.redirectSlug && !pointer.isPublished) {
      const redirRows = await sb.select("dsaku_app_settings", {
        key: `eq.portfolio_slug_${sanitizePortfolioSlug(pointer.redirectSlug)}`,
        limit: 1
      });
      if (Array.isArray(redirRows) && redirRows.length > 0) {
        pointer = JSON.parse(redirRows[0].value || "{}");
      }
    }
    if (!pointer.userId) {
      publicViewState.loading = false;
      publicViewState.error = "Data portofolio tidak lengkap.";
      paint();
      return;
    }

    const userRows = await sb.select("dsaku_app_settings", {
      key: `eq.portfolio_user_${pointer.userId}`,
      limit: 1
    });
    if (!Array.isArray(userRows) || userRows.length === 0) {
      publicViewState.loading = false;
      publicViewState.error = "Profil portofolio guru belum tersedia.";
      paint();
      return;
    }

    const pf = JSON.parse(userRows[0].value || "{}");
    if (!pf.isPublished) {
      publicViewState.loading = false;
      publicViewState.error = "Portofolio ini sedang dinonaktifkan (mode privat) oleh guru pemiliknya.";
      paint();
      return;
    }

    publicViewState.portfolio = pf;
    const savedPinUnlock = sessionStorage.getItem(`dsaku_pf_unlock_${pf.userId}`);
    publicViewState.unlocked = !pf.accessPinHash || savedPinUnlock === pf.accessPinHash;

    if (publicViewState.unlocked) {
      await loadPublicPortfolioDocuments(pf);
    }
    publicViewState.loading = false;
    document.title = `${pf.fullName || "Portofolio Guru"} — Portofolio Digital D'SAKU GURU`;
    paint();
  } catch (err) {
    publicViewState.loading = false;
    publicViewState.error = "Gagal memuat portofolio dari Cloud: " + (err.message || "Periksa koneksi internet.");
    paint();
  }
}

async function loadPublicPortfolioDocuments(pf) {
  try {
    const authorName = String(pf.authorNameForDocs || pf.fullName || "").trim().replace(/[*%,()]/g, "");
    if (!authorName) {
      publicViewState.documents = [];
      return;
    }
    const docs = await sb.select("perangkat_ajar", {
      nama_guru: `ilike.${authorName}`,
      order: "created_at_ms.desc",
      limit: 150
    });
    const norm = authorName.toLowerCase();
    let filtered = (Array.isArray(docs) ? docs : []).filter(
      (d) => String(d.nama_guru || "").trim().toLowerCase() === norm
    );
    if (pf.shareAllDocuments === false) {
      const allowed = new Set(Array.isArray(pf.selectedDocumentIds) ? pf.selectedDocumentIds : []);
      filtered = filtered.filter((d) => allowed.has(d.id));
    }
    publicViewState.documents = filtered;
  } catch {
    publicViewState.documents = [];
  }
}

function renderLinesList(text) {
  const lines = String(text || "")
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean);
  if (lines.length === 0) return "";
  return `<ul class="pf-cv-list">${lines.map((l) => `<li>${esc(l.replace(/^[-•*]\s*/, ""))}</li>`).join("")}</ul>`;
}

function renderPublicHtml() {
  if (publicViewState.loading) {
    return `
      <div class="boot-loader">
        <img src="./assets/logo_dsaku_guru.png" alt="Logo D'SAKU GURU" class="boot-logo" />
        <div class="spinner"></div>
        <p>Membuka Portofolio Digital Guru...</p>
      </div>
    `;
  }

  if (publicViewState.error || !publicViewState.portfolio) {
    return `
      <div class="pf-public-shell">
        <div class="card" style="max-width:520px;margin:60px auto;text-align:center;padding:32px 24px;">
          <img src="./assets/logo_dsaku_guru.png" alt="Logo" style="width:64px;height:64px;margin-bottom:12px;" />
          <h2 style="margin:0 0 8px;">Portofolio Tidak Tersedia</h2>
          <p class="muted" style="margin-bottom:20px;">${esc(publicViewState.error || "Halaman tidak ditemukan.")}</p>
          <button type="button" class="btn btn-primary" id="pf-pub-go-app">Masuk ke Aplikasi D'SAKU GURU</button>
        </div>
      </div>
    `;
  }

  const pf = publicViewState.portfolio;

  if (!publicViewState.unlocked) {
    return `
      <div class="pf-public-shell">
        <div class="card" style="max-width:440px;margin:64px auto;text-align:center;padding:30px 24px;">
          <div class="hero-avatar-box" style="margin:0 auto 14px;background:linear-gradient(135deg,#5B21B6,#7C3AED);color:#fff;">
            ${esc(getInitials(pf.fullName))}
          </div>
          <span class="pill pill-primary">🔒 Portofolio Dilindungi PIN</span>
          <h2 style="margin:10px 0 4px;">${esc(pf.fullName)}</h2>
          <div class="muted" style="margin-bottom:18px;">${esc(pf.schoolName || "Satuan Pendidikan")}</div>
          <form id="pf-pub-pin-form" class="stack" style="gap:10px;">
            <input class="input" id="pf-pub-pin-input" type="password" inputmode="numeric" maxlength="6" placeholder="Masukkan PIN Akses (4–6 angka)" required style="text-align:center;font-size:18px;letter-spacing:4px;" />
            <button type="submit" class="btn btn-primary">🔓 Buka Portofolio</button>
          </form>
        </div>
      </div>
    `;
  }

  const docs = publicViewState.documents || [];
  const categories = ["ALL", ...Array.from(new Set(docs.map((d) => d.feature_code).filter(Boolean)))];
  const q = publicViewState.docSearch.trim().toLowerCase();
  const visibleDocs = docs.filter((d) => {
    const matchType = publicViewState.docFilter === "ALL" || d.feature_code === publicViewState.docFilter;
    const matchQ = !q || `${d.judul} ${d.mapel} ${d.kelas} ${d.topik}`.toLowerCase().includes(q);
    return matchType && matchQ;
  });
  const waPhone = normalizePhoneId(pf.contactWhatsapp);

  return `
    <div class="pf-public-shell">
      <div class="pf-public-topbar no-print">
        <div style="display:flex;align-items:center;gap:10px;">
          <img src="./assets/logo_dsaku_guru.png" alt="Logo D'SAKU GURU" style="width:34px;height:34px;" />
          <div>
            <div style="font-weight:900;font-size:14px;color:var(--primary);">D'SAKU GURU</div>
            <div class="muted" style="font-size:11px;">Portofolio &amp; Arsip Perangkat Ajar Digital</div>
          </div>
        </div>
        <div class="toolbar-group">
          <button type="button" class="btn btn-outline" id="pf-pub-print-cv">🖨 Cetak CV (PDF)</button>
          <button type="button" class="btn btn-primary" id="pf-pub-go-app">Masuk Aplikasi</button>
        </div>
      </div>

      <!-- Educator Hero Banner -->
      <div class="hero-card pf-public-hero">
        <div class="pf-hero-flex">
          <div class="hero-avatar-box" style="width:78px;height:78px;font-size:28px;">${esc(getInitials(pf.fullName))}</div>
          <div style="flex:1;min-width:220px;">
            <div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:6px;">
              <span class="pill" style="background:rgba(245,196,67,0.92);color:#3B1676;">✓ Portofolio Terverifikasi D'SAKU GURU</span>
              <span class="pill" style="background:rgba(255,255,255,0.2);color:#fff;">Jenjang ${esc(pf.jenjangCode || "SD")} • TA ${esc(pf.academicYear || "2026/2027")}</span>
            </div>
            <h1 style="margin:4px 0 4px;font-size:26px;font-weight:900;line-height:1.2;">${esc(pf.fullName)}</h1>
            <div style="font-size:14.5px;font-weight:700;color:#FDE68A;margin-bottom:6px;">${esc(pf.headline || "Pendidik Kurikulum Merdeka")}</div>
            <div style="font-size:13.5px;opacity:0.94;">
              🏫 ${esc(pf.schoolName || "Satuan Pendidikan")}
              ${pf.kota ? ` • 📍 ${esc(pf.kota)}` : ""}
              ${pf.nip && pf.nip !== "-" ? ` • 🆔 NIP. ${esc(pf.nip)}` : ""}
            </div>
            ${Array.isArray(pf.subjectsTaught) && pf.subjectsTaught.length > 0 ? `
              <div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:10px;">
                ${pf.subjectsTaught.map((m) => `<span class="pill" style="background:rgba(255,255,255,0.18);color:#fff;font-size:11.5px;">📚 ${esc(m)}</span>`).join("")}
              </div>
            ` : ""}
          </div>
        </div>
      </div>

      <!-- Aggregate Teaching Stats (Zero Student PII) -->
      ${pf.showTeachingStats !== false ? `
        <div class="grid-4" style="margin-top:16px;">
          <div class="stat-card">
            <div class="stat-label">Perangkat Ajar Publik</div>
            <div class="stat-value">${docs.length}</div>
            <div class="muted" style="font-size:11.5px;">Siap baca, cetak &amp; Word</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">Kelas Diampu</div>
            <div class="stat-value">${Number(pf.stats?.classroomsCount || 0)}</div>
            <div class="muted" style="font-size:11.5px;">Rombel aktif</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">Jurnal Mengajar</div>
            <div class="stat-value">${Number(pf.stats?.journalsCount || 0)}</div>
            <div class="muted" style="font-size:11.5px;">Rekam pembelajaran</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">Sesi Jadwal / Pekan</div>
            <div class="stat-value">${Number(pf.stats?.schedulesCount || 0)}</div>
            <div class="muted" style="font-size:11.5px;">Agenda mengajar rutin</div>
          </div>
        </div>
      ` : ""}

      <!-- CV & Professional Profile Section -->
      <div class="grid-2" style="margin-top:16px;">
        <div class="card stack" style="gap:12px;">
          <h3 style="margin:0;font-size:16.5px;font-weight:900;">👤 Profil &amp; Moto Mengajar</h3>
          <p style="margin:0;line-height:1.65;">${esc(pf.bio || "Pendidik profesional yang berkomitmen menghadirkan pembelajaran aktif, bermakna, dan berpihak pada murid.")}</p>
          ${pf.education ? `
            <div>
              <strong style="font-size:13.5px;color:var(--primary);">🎓 Riwayat Pendidikan</strong>
              ${renderLinesList(pf.education)}
            </div>
          ` : ""}
          ${pf.experience ? `
            <div>
              <strong style="font-size:13.5px;color:var(--primary);">💼 Pengalaman Mengajar &amp; Tugas Tambahan</strong>
              ${renderLinesList(pf.experience)}
            </div>
          ` : ""}
        </div>

        <div class="card stack" style="gap:12px;">
          <h3 style="margin:0;font-size:16.5px;font-weight:900;">🏅 Sertifikasi, Prestasi &amp; Kontak</h3>
          ${pf.certifications ? `
            <div>
              <strong style="font-size:13.5px;color:var(--primary);">📜 Sertifikat &amp; Pelatihan</strong>
              ${renderLinesList(pf.certifications)}
            </div>
          ` : `<div class="muted">Informasi sertifikasi &amp; pelatihan dapat dilengkapi guru melalui aplikasi.</div>`}
          ${pf.achievements ? `
            <div>
              <strong style="font-size:13.5px;color:var(--primary);">🏆 Prestasi &amp; Karya Inovatif</strong>
              ${renderLinesList(pf.achievements)}
            </div>
          ` : ""}
          ${(pf.contactEmail || waPhone) ? `
            <div class="toolbar-group no-print" style="margin-top:4px;">
              ${pf.contactEmail ? `<a class="btn btn-outline" href="mailto:${esc(pf.contactEmail)}">✉ ${esc(pf.contactEmail)}</a>` : ""}
              ${waPhone ? `<a class="btn btn-primary" href="https://wa.me/${esc(waPhone)}" target="_blank" rel="noopener">💬 Hubungi via WhatsApp</a>` : ""}
            </div>
          ` : ""}
        </div>
      </div>

      <!-- Optional Teaching Schedule Summary -->
      ${pf.showScheduleSummary && Array.isArray(pf.scheduleSummary) && pf.scheduleSummary.length > 0 ? `
        <div class="card" style="margin-top:16px;">
          <h3 style="margin:0 0 10px;font-size:16px;font-weight:900;">📅 Ringkasan Jadwal Mengajar Mingguan</h3>
          <div style="display:flex;flex-wrap:wrap;gap:8px;">
            ${pf.scheduleSummary.map((line) => `<span class="pill pill-primary">${esc(line)}</span>`).join("")}
          </div>
        </div>
      ` : ""}

      <!-- Etalase Perangkat Ajar Digital -->
      <div class="card stack" style="margin-top:16px;gap:12px;">
        <div class="row-between" style="flex-wrap:wrap;gap:10px;">
          <div>
            <h3 style="margin:0;font-size:17px;font-weight:900;">📁 Etalase Perangkat Ajar Digital (${docs.length} Dokumen)</h3>
            <div class="muted">Kepala Sekolah / Pengawas dapat langsung membaca, mencetak PDF A4, atau mengunduh versi Word (.doc).</div>
          </div>
          <input class="input no-print" id="pf-pub-doc-search" placeholder="Cari judul, mapel, kelas..." value="${esc(publicViewState.docSearch)}" style="max-width:260px;" />
        </div>

        ${categories.length > 1 ? `
          <div class="smart-chip-row no-print">
            ${categories.map((cat) => `
              <button type="button" class="smart-chip ${publicViewState.docFilter === cat ? "active" : ""}" data-pub-cat="${esc(cat)}">
                ${cat === "ALL" ? `Semua (${docs.length})` : esc(cat)}
              </button>
            `).join("")}
          </div>
        ` : ""}

        ${visibleDocs.length === 0 ? `
          <div class="empty-state">
            <p>${docs.length === 0 ? "Belum ada perangkat ajar yang dipublikasikan pada etalase ini." : "Tidak ada dokumen yang cocok dengan pencarian."}</p>
          </div>
        ` : `
          <div class="grid-2">
            ${visibleDocs.map((d) => `
              <div class="card" style="padding:14px;border:1px solid var(--border);background:var(--surface-alt);">
                <div class="row-between" style="gap:8px;margin-bottom:6px;">
                  <span class="pill pill-primary">${esc(d.feature_code)}</span>
                  <span class="muted" style="font-size:11px;">${esc(formatShortDate(d.created_at_ms))}</span>
                </div>
                <div style="font-weight:800;font-size:14.5px;margin-bottom:4px;">${esc(d.judul)}</div>
                <div class="muted" style="font-size:12px;margin-bottom:10px;">
                  ${esc(d.mapel)} • ${esc(d.kelas)} ${d.fase ? `(${esc(d.fase)})` : ""} • ${esc(d.semester || "")}
                </div>
                <div class="toolbar-group no-print">
                  <button type="button" class="btn btn-primary" data-pub-view="${esc(d.id)}">👁 Baca</button>
                  <button type="button" class="btn btn-outline" data-pub-print="${esc(d.id)}">🖨 PDF A4</button>
                  <button type="button" class="btn btn-outline" data-pub-word="${esc(d.id)}">⬇ Word</button>
                </div>
              </div>
            `).join("")}
          </div>
        `}
      </div>

      <footer class="muted" style="text-align:center;padding:24px 12px 36px;font-size:12px;">
        Portofolio &amp; Arsip Digital ini diterbitkan secara resmi melalui <strong>D'SAKU GURU</strong> • Terakhir diperbarui ${esc(formatShortDate(pf.updatedAtMs))}
      </footer>
    </div>
  `;
}

function bindPublicEvents(paint, onExitToLogin) {
  document.getElementById("pf-pub-go-app")?.addEventListener("click", () => {
    window.history.replaceState(null, "", window.location.pathname);
    onExitToLogin();
  });

  document.getElementById("pf-pub-print-cv")?.addEventListener("click", () => {
    window.print();
  });

  document.getElementById("pf-pub-pin-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const raw = String(document.getElementById("pf-pub-pin-input")?.value || "").trim();
    const hash = await sha256HexWeb(raw);
    const pf = publicViewState.portfolio;
    if (pf && hash === pf.accessPinHash) {
      sessionStorage.setItem(`dsaku_pf_unlock_${pf.userId}`, pf.accessPinHash);
      publicViewState.unlocked = true;
      publicViewState.loading = true;
      paint();
      await loadPublicPortfolioDocuments(pf);
      publicViewState.loading = false;
      paint();
    } else {
      showToast("PIN salah. Silakan konfirmasi PIN kepada guru pemilik portofolio.", "error");
    }
  });

  document.getElementById("pf-pub-doc-search")?.addEventListener("input", (e) => {
    publicViewState.docSearch = e.target.value;
    paint();
    const input = document.getElementById("pf-pub-doc-search");
    if (input) {
      input.focus();
      input.setSelectionRange(input.value.length, input.value.length);
    }
  });

  document.querySelectorAll("[data-pub-cat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      publicViewState.docFilter = btn.dataset.pubCat;
      paint();
    });
  });

  const pf = publicViewState.portfolio;
  const userStub = pf ? { full_name: pf.fullName, nip: pf.nip, school_name: pf.schoolName } : null;
  const extrasStub = pf ? { kota: pf.kota, academicYear: pf.academicYear } : null;

  document.querySelectorAll("[data-pub-view]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = publicViewState.documents.find((d) => d.id === btn.dataset.pubView);
      if (!doc) return;
      const bodyHtml = markdownToHtml(doc.konten || "");
      openModal({
        title: doc.judul,
        bodyHtml: `
          <div class="muted" style="margin-bottom:10px;">
            ${esc(doc.feature_code)} • ${esc(doc.mapel)} • ${esc(doc.kelas)} • Guru: ${esc(doc.nama_guru)}
          </div>
          <div class="ai-preview-box">${bodyHtml}</div>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="pub-m-word">⬇ Unduh Word (.doc)</button>
          <button type="button" class="btn btn-primary" id="pub-m-print">🖨 Cetak PDF A4</button>
        `,
        onMount: () => {
          document.getElementById("pub-m-word")?.addEventListener("click", () => {
            downloadWordDoc(doc.judul, doc.judul, doc.konten, { bodyHtml, meta: doc, user: userStub, extras: extrasStub });
          });
          document.getElementById("pub-m-print")?.addEventListener("click", () => {
            printOfficialDocA4({ title: doc.judul, bodyHtml, meta: doc, user: userStub, extras: extrasStub });
          });
        }
      });
    });
  });

  document.querySelectorAll("[data-pub-print]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = publicViewState.documents.find((d) => d.id === btn.dataset.pubPrint);
      if (!doc) return;
      printOfficialDocA4({
        title: doc.judul,
        bodyHtml: markdownToHtml(doc.konten || ""),
        meta: doc,
        user: userStub,
        extras: extrasStub
      });
    });
  });

  document.querySelectorAll("[data-pub-word]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const doc = publicViewState.documents.find((d) => d.id === btn.dataset.pubWord);
      if (!doc) return;
      downloadWordDoc(doc.judul, doc.judul, doc.konten, {
        bodyHtml: markdownToHtml(doc.konten || ""),
        meta: doc,
        user: userStub,
        extras: extrasStub
      });
    });
  });
}
