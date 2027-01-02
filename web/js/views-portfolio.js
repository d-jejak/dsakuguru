import { markdownToHtml } from "./ai-service.js";
import { generateUuid, sha256Hex } from "./crypto.js";
import {
  MAPEL_SD_ALL,
  MAPEL_SMA_ALL,
  MAPEL_SMK_ALL,
  MAPEL_SMP_ALL,
  copyText,
  downloadWordDoc,
  esc,
  formatShortDate,
  getInitials,
  getLocalProfileExtras,
  jenjangDisplayLabel,
  normalizePhoneId,
  openModal,
  printOfficialDocA4,
  resolveTeacherSubjectsWeb,
  showToast
} from "./helpers.js";
import { sb } from "./supabase.js";

/* ==========================================================================
   SHARED HELPERS: SLUG, SHA-256 PIN, IMAGE COMPRESSOR, PUBLIC ROUTE & SHORTLINK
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

const RESERVED_PORTFOLIO_SLUGS = new Set([
  "index", "index-html", "login", "masuk", "daftar", "register", "beranda", "home",
  "sebaran", "profil", "profile", "arsip", "jadwal", "jurnal", "kelas", "nilai",
  "presensi", "admin", "pesan", "messages", "exam", "examgo", "portofolio", "portfolio",
  "assets", "css", "js", "api", "config", "styles", "manifest", "favicon",
  "robots", "sitemap", "static", "public", "sw", "app"
]);

export function isReservedPortfolioSlug(raw) {
  const clean = sanitizePortfolioSlug(raw);
  return !clean || RESERVED_PORTFOLIO_SLUGS.has(clean);
}

export function extractPublicPortfolioSlugFromUrl() {
  try {
    const params = new URLSearchParams(window.location.search || "");
    const qSlug = params.get("p") || params.get("portofolio");
    if (qSlug && sanitizePortfolioSlug(qSlug).length >= 3) {
      return sanitizePortfolioSlug(qSlug);
    }

    // Legacy hash-based routes (#p/slug, #portofolio/slug, #dsakuguru-slug)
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

    // Clean path-based routes: https://dsakuguru.my.id/asari (also supports /p/asari & /portofolio/asari)
    const segments = String(window.location.pathname || "/")
      .split("/")
      .map((seg) => seg.trim())
      .filter(Boolean);

    if (segments.length === 1) {
      const first = segments[0];
      if (!first.includes(".")) {
        const clean = sanitizePortfolioSlug(first);
        if (clean.length >= 3 && !isReservedPortfolioSlug(clean)) {
          return clean;
        }
      }
    } else if (segments.length === 2) {
      const prefix = segments[0].toLowerCase();
      if ((prefix === "p" || prefix === "portofolio") && !segments[1].includes(".")) {
        const clean = sanitizePortfolioSlug(segments[1]);
        if (clean.length >= 3) return clean;
      }
    }
  } catch {
    return "";
  }
  return "";
}

export function getWebBaseUrl() {
  return String(window.location.origin || "").replace(/\/+$/, "");
}

export async function sha256HexWeb(raw) {
  return sha256Hex(raw);
}

function compressPhotoFileToDataUrl(file, maxDim = 220, quality = 0.78) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const sq = Math.min(img.width, img.height);
        const sx = Math.floor((img.width - sq) / 2);
        const sy = Math.floor((img.height - sq) / 2);
        const size = Math.min(sq, maxDim);
        const canvas = document.createElement("canvas");
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, sx, sy, sq, sq, 0, 0, size, size);
        resolve(canvas.toDataURL("image/jpeg", quality));
      };
      img.onerror = () => reject(new Error("Format gambar tidak didukung."));
      img.src = reader.result;
    };
    reader.onerror = () => reject(new Error("Gagal membaca file foto."));
    reader.readAsDataURL(file);
  });
}

function normalizeEntryList(arr, legacyText = "") {
  if (Array.isArray(arr) && arr.length > 0) {
    return arr
      .map((item) => ({
        id: String(item?.id || generateUuid()),
        title: String(item?.title || "").trim(),
        subtitle: String(item?.subtitle || "").trim(),
        period: String(item?.period || "").trim(),
        description: String(item?.description || "").trim(),
        isPublished: item?.isPublished !== false
      }))
      .filter((item) => item.title.length > 0);
  }
  const lines = String(legacyText || "")
    .split(/\r?\n/)
    .map((l) => l.trim().replace(/^[-•*]\s*/, ""))
    .filter(Boolean);
  return lines.map((line) => ({
    id: generateUuid(),
    title: line,
    subtitle: "",
    period: "",
    description: "",
    isPublished: true
  }));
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

function drawWrappedCenterText(ctx, text, cx, startY, maxWidth, lineHeight, maxLines = 2) {
  const words = String(text || "").split(/\s+/).filter(Boolean);
  const lines = [];
  let current = "";
  for (const w of words) {
    const test = current ? `${current} ${w}` : w;
    if (ctx.measureText(test).width > maxWidth && current) {
      lines.push(current);
      current = w;
      if (lines.length >= maxLines - 1) break;
    } else {
      current = test;
    }
  }
  if (current) lines.push(current);
  lines.slice(0, maxLines).forEach((ln, idx) => {
    ctx.fillText(ln, cx, startY + idx * lineHeight);
  });
  return Math.max(1, Math.min(lines.length, maxLines)) * lineHeight;
}

async function downloadQrPosterPng(config, shareUrl) {
  const matrix = encodeQrMatrix(shareUrl);
  if (!matrix) {
    showToast("Link terlalu panjang atau tidak valid untuk QR Code.", "error");
    return;
  }
  const width = 1080;
  const height = 1620; // Exact 2:3 portrait ratio — roomy, balanced, print-ready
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

  const drawTrackedCenterText = (text, cx, y, trackingPx) => {
    if ("letterSpacing" in ctx) {
      ctx.letterSpacing = `${trackingPx}px`;
      ctx.fillText(text, cx, y);
      ctx.letterSpacing = "0px";
      return;
    }
    const chars = Array.from(text);
    const widths = chars.map((ch) => ctx.measureText(ch).width);
    const totalW = widths.reduce((sum, w) => sum + w, 0) + Math.max(0, chars.length - 1) * trackingPx;
    let x = cx - totalW / 2;
    ctx.textAlign = "left";
    chars.forEach((ch, idx) => {
      ctx.fillText(ch, x, y);
      x += widths[idx] + trackingPx;
    });
    ctx.textAlign = "center";
  };

  const measureWrappedHeight = (text, maxWidth, lineHeight, maxLines) => {
    const words = String(text || "").split(/\s+/).filter(Boolean);
    if (words.length === 0) return lineHeight;
    let line = "";
    let lines = 1;
    for (const w of words) {
      const test = line ? `${line} ${w}` : w;
      if (ctx.measureText(test).width > maxWidth && line) {
        if (lines >= maxLines) break;
        lines++;
        line = w;
      } else {
        line = test;
      }
    }
    return lines * lineHeight;
  };

  // 1. Subtle print backdrop
  const bg = ctx.createLinearGradient(0, 0, width, height);
  bg.addColorStop(0, "#F5F4FB");
  bg.addColorStop(0.5, "#ECEAF7");
  bg.addColorStop(1, "#F8F7FC");
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, width, height);

  // Outer printable credential card frame
  const cardM = 40;
  const cardW = width - cardM * 2;
  const cardH = height - cardM * 2;
  const cardR = 42;

  ctx.fillStyle = "rgba(30, 17, 69, 0.09)";
  roundRect(cardM, cardM + 10, cardW, cardH, cardR);
  ctx.fill();
  ctx.fillStyle = "#FFFFFF";
  roundRect(cardM, cardM, cardW, cardH, cardR);
  ctx.fill();

  // Clip inner card contents cleanly to rounded corners
  ctx.save();
  roundRect(cardM, cardM, cardW, cardH, cardR);
  ctx.clip();

  // Measure identity block dynamically so nothing collides for long names
  const safeName = String(config.fullName || "Guru D'Saku Guru").trim();
  const safeSchool = String(config.schoolName || "Satuan Pendidikan").trim();
  const schoolLine = `${safeSchool}  •  Jenjang ${config.jenjangCode || "SD"}`;
  const mapelStr = (config.subjectsTaught || []).slice(0, 4).join(" • ") || "Portofolio & Administrasi Pembelajaran";

  ctx.font = "800 46px 'Plus Jakarta Sans', system-ui, sans-serif";
  const nameH = measureWrappedHeight(safeName, cardW - 120, 54, 2);
  ctx.font = "500 25px 'Plus Jakarta Sans', system-ui, sans-serif";
  const schoolH = measureWrappedHeight(schoolLine, cardW - 120, 34, 2);

  const textStartY = 536;
  const headerBottom = Math.max(674, textStartY + nameH + 2 + schoolH + 12 + 32);

  // 2. Refined Royal Indigo-Violet Header (clipped tightly so accents never bleed!)
  ctx.save();
  ctx.beginPath();
  ctx.rect(cardM, cardM, cardW, headerBottom - cardM);
  ctx.clip();

  const hg = ctx.createLinearGradient(cardM, cardM, cardM + cardW, headerBottom);
  hg.addColorStop(0, "#2E1065");
  hg.addColorStop(0.55, "#4C1D95");
  hg.addColorStop(1, "#6D28D9");
  ctx.fillStyle = hg;
  ctx.fillRect(cardM, cardM, cardW, headerBottom - cardM);

  // Subtle geometric credential rings strictly inside header
  const avCx = width / 2;
  const avCy = 324;
  ctx.strokeStyle = "rgba(255,255,255,0.09)";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.arc(avCx, avCy, 270, 0, Math.PI * 2);
  ctx.stroke();
  ctx.strokeStyle = "rgba(255,255,255,0.05)";
  ctx.beginPath();
  ctx.arc(avCx, avCy, 385, 0, Math.PI * 2);
  ctx.stroke();
  ctx.fillStyle = "rgba(255,255,255,0.07)";
  ctx.beginPath();
  ctx.arc(cardM + cardW - 70, cardM + 60, 185, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = "rgba(233,196,106,0.06)";
  ctx.beginPath();
  ctx.arc(cardM + 80, headerBottom - 30, 165, 0, Math.PI * 2);
  ctx.fill();

  // Clean Header Title — NO yellow pill shape
  ctx.textAlign = "center";
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "800 32px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawTrackedCenterText("KARTU DIGITAL GURU", width / 2, 114, 6);

  ctx.fillStyle = "#E9C46A";
  roundRect(width / 2 - 66, 134, 132, 4, 2);
  ctx.fill();

  ctx.fillStyle = "#DDD6FE";
  ctx.font = "700 18px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawTrackedCenterText("D'SAKU GURU", width / 2, 166, 4.4);

  // Large Balanced Circular Portrait (260px diameter — center-cropped!)
  const avRadius = 130;
  ctx.fillStyle = "rgba(255,255,255,0.11)";
  ctx.beginPath();
  ctx.arc(avCx, avCy, avRadius + 18, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = "#FFFFFF";
  ctx.beginPath();
  ctx.arc(avCx, avCy, avRadius + 9, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = "#E9C46A";
  ctx.beginPath();
  ctx.arc(avCx, avCy, avRadius + 3.5, 0, Math.PI * 2);
  ctx.fill();

  let drewPhoto = false;
  if (config.photoDataUrl && config.photoDataUrl.startsWith("data:image")) {
    await new Promise((resolve) => {
      const img = new Image();
      img.onload = () => {
        ctx.save();
        ctx.beginPath();
        ctx.arc(avCx, avCy, avRadius, 0, Math.PI * 2);
        ctx.clip();
        const iw = img.naturalWidth || img.width || 1;
        const ih = img.naturalHeight || img.height || 1;
        const side = Math.min(iw, ih);
        const sx = (iw - side) / 2;
        const sy = (ih - side) / 2;
        ctx.drawImage(img, sx, sy, side, side, avCx - avRadius, avCy - avRadius, avRadius * 2, avRadius * 2);
        ctx.restore();
        drewPhoto = true;
        resolve();
      };
      img.onerror = resolve;
      img.src = config.photoDataUrl;
    });
  }

  if (!drewPhoto) {
    const mg = ctx.createLinearGradient(avCx - avRadius, avCy - avRadius, avCx + avRadius, avCy + avRadius);
    mg.addColorStop(0, "#5B21B6");
    mg.addColorStop(1, "#7C3AED");
    ctx.fillStyle = mg;
    ctx.beginPath();
    ctx.arc(avCx, avCy, avRadius, 0, Math.PI * 2);
    ctx.fill();
    const initials = safeName.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("") || "G";
    ctx.fillStyle = "#FFFFFF";
    ctx.font = "800 88px 'Plus Jakarta Sans', system-ui, sans-serif";
    ctx.textBaseline = "middle";
    ctx.fillText(initials, avCx, avCy + 2);
    ctx.textBaseline = "alphabetic";
  }

  // Identity text block
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "800 46px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawWrappedCenterText(ctx, safeName, width / 2, textStartY, cardW - 120, 54, 2);

  ctx.fillStyle = "#EDE9FE";
  ctx.font = "500 25px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawWrappedCenterText(ctx, schoolLine, width / 2, textStartY + nameH + 2, cardW - 120, 34, 2);

  ctx.fillStyle = "#FDE68A";
  ctx.font = "700 22px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawWrappedCenterText(ctx, mapelStr, width / 2, textStartY + nameH + schoolH + 12, cardW - 140, 28, 1);

  ctx.restore(); // end header clip

  // Re-establish centered text alignment because ctx.restore() resets it to default "start"
  ctx.textAlign = "center";

  // 3. Thin Champagne-Gold Accent Strip
  const goldStrip = ctx.createLinearGradient(cardM, headerBottom, cardM + cardW, headerBottom);
  goldStrip.addColorStop(0, "#D4A94B");
  goldStrip.addColorStop(0.5, "#F5DF98");
  goldStrip.addColorStop(1, "#D4A94B");
  ctx.fillStyle = goldStrip;
  ctx.fillRect(cardM, headerBottom, cardW, 6);

  // 4. Lower Crisp White Body — Guaranteed non-overlapping spacing!
  const bodyTop = headerBottom + 6;
  const cardBottom = cardM + cardH;
  const footerAreaH = 116;
  const metricsAreaH = 126;
  const metricsTop = cardBottom - footerAreaH - metricsAreaH;
  const availableQrSpace = metricsTop - bodyTop;

  // Total group height = label (26) + gap (22) + qrFrame (380) + gap (28) + linkPill (68) = 524px
  const scanLabelH = 26;
  const labelToFrameGap = 22;
  const qrFrameSize = 380;
  const frameToLinkGap = 28;
  const linkPillH = 68;
  const totalQrGroupH = scanLabelH + labelToFrameGap + qrFrameSize + frameToLinkGap + linkPillH;
  const groupTop = bodyTop + Math.max(16, (availableQrSpace - totalQrGroupH) / 2);

  ctx.fillStyle = "#4C1D95";
  ctx.font = "800 21px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawTrackedCenterText("PINDAI QR UNTUK MEMBUKA PORTOFOLIO", width / 2, groupTop + 21, 2.4);

  const qrFrameLeft = (width - qrFrameSize) / 2;
  const qrFrameTop = groupTop + scanLabelH + labelToFrameGap;

  ctx.fillStyle = "rgba(76, 29, 149, 0.06)";
  roundRect(qrFrameLeft, qrFrameTop + 6, qrFrameSize, qrFrameSize, 30);
  ctx.fill();
  ctx.fillStyle = "#F5F3FF";
  roundRect(qrFrameLeft, qrFrameTop, qrFrameSize, qrFrameSize, 30);
  ctx.fill();
  ctx.strokeStyle = "#DDD6FE";
  ctx.lineWidth = 2.5;
  ctx.stroke();

  const qrSize = 334;
  const qrLeft = (width - qrSize) / 2;
  const qrTop = qrFrameTop + (qrFrameSize - qrSize) / 2;
  ctx.fillStyle = "#FFFFFF";
  roundRect(qrLeft, qrTop, qrSize, qrSize, 14);
  ctx.fill();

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

  // Clean URL Pill
  const linkPillW = 690;
  const linkPillLeft = (width - linkPillW) / 2;
  const linkPillTop = qrFrameTop + qrFrameSize + frameToLinkGap;
  ctx.fillStyle = "#F5F3FF";
  roundRect(linkPillLeft, linkPillTop, linkPillW, linkPillH, 18);
  ctx.fill();
  ctx.strokeStyle = "#DDD6FE";
  ctx.lineWidth = 1.5;
  ctx.stroke();

  ctx.fillStyle = "#3B1676";
  ctx.font = "700 25px ui-monospace, SFMono-Regular, monospace";
  const cleanDisp = shareUrl.replace(/^https?:\/\//, "");
  ctx.textBaseline = "middle";
  ctx.fillText(cleanDisp, width / 2, linkPillTop + linkPillH / 2 + 1, linkPillW - 44);
  ctx.textBaseline = "alphabetic";

  // 5. Balanced 3-Column Metrics Strip
  ctx.strokeStyle = "#E6E2F3";
  ctx.lineWidth = 1.8;
  ctx.beginPath();
  ctx.moveTo(cardM + 68, metricsTop);
  ctx.lineTo(cardM + cardW - 68, metricsTop);
  ctx.moveTo(cardM + 68, metricsTop + metricsAreaH);
  ctx.lineTo(cardM + cardW - 68, metricsTop + metricsAreaH);
  ctx.stroke();

  const docsCount = config.stats?.documentsCount || 0;
  const workCount = (config.workHistory || []).length;
  const awardsCount = (config.awardsAndAchievements || []).length;
  const colW = (cardW - 136) / 3;
  const colStart = cardM + 68;
  const metrics = [
    { num: docsCount, label: "Administrasi" },
    { num: workCount || config.stats?.classroomsCount || 0, label: workCount > 0 || !(config.stats?.classroomsCount) ? "Riwayat Kerja" : "Kelas Diampu" },
    { num: awardsCount || config.stats?.journalsCount || 0, label: awardsCount > 0 || !(config.stats?.journalsCount) ? "Prestasi" : "Jurnal" }
  ];

  metrics.forEach((m, idx) => {
    const cx = colStart + colW * idx + colW / 2;
    ctx.fillStyle = "#2E1065";
    ctx.font = "800 40px 'Plus Jakarta Sans', system-ui, sans-serif";
    ctx.fillText(String(m.num), cx, metricsTop + 56);
    ctx.fillStyle = "#64748B";
    ctx.font = "500 20px 'Plus Jakarta Sans', system-ui, sans-serif";
    ctx.fillText(m.label, cx, metricsTop + 92);
    if (idx > 0) {
      const sepX = colStart + colW * idx;
      ctx.beginPath();
      ctx.moveTo(sepX, metricsTop + 28);
      ctx.lineTo(sepX, metricsTop + metricsAreaH - 28);
      ctx.stroke();
    }
  });

  // 6. Clean Minimal Footer
  ctx.fillStyle = "#64748B";
  ctx.font = "500 20px 'Plus Jakarta Sans', system-ui, sans-serif";
  ctx.fillText(
    config.accessPinHash
      ? "Dilindungi PIN akses supervisi  •  Siap cetak A4 & unduh Word"
      : "Dapat diakses langsung tanpa login  •  Siap cetak A4 & unduh Word",
    width / 2,
    cardBottom - 66
  );
  ctx.fillStyle = "#94A3B8";
  ctx.font = "700 17px 'Plus Jakarta Sans', system-ui, sans-serif";
  drawTrackedCenterText("D'SAKU GURU  •  PORTOFOLIO DIGITAL PENDIDIK", width / 2, cardBottom - 32, 2.2);

  ctx.restore(); // end card clip

  // Crisp subtle outer border for print cut edge
  ctx.strokeStyle = "#DCD7EE";
  ctx.lineWidth = 2;
  roundRect(cardM, cardM, cardW, cardH, cardR);
  ctx.stroke();

  const a = document.createElement("a");
  a.href = canvas.toDataURL("image/png");
  a.download = `QR_Portofolio_${config.slug || "guru"}.png`;
  a.click();
  showToast("Kartu Digital Guru (PNG) berhasil diunduh!", "success");
}

/* ==========================================================================
   LOGGED-IN TEACHER PORTFOLIO MANAGER VIEW (ALL 10 STRUCTURED SECTIONS)
   ========================================================================== */
const DYNAMIC_SECTIONS_META = {
  workHistory: {
    num: "6",
    title: "6. Riwayat Kerja",
    hint: "Input semua riwayat mengajar atau jabatan kerja Anda.",
    addLabel: "+ Tambah Riwayat Kerja",
    empty: "Belum ada riwayat kerja ditambahkan.",
    titleLabel: "Jabatan / Posisi (cth: Guru Kelas V)",
    subtitleLabel: "Nama Instansi / Sekolah",
    periodLabel: "Tahun / Periode (cth: 2018 – Sekarang)",
    descLabel: "Uraian Tugas / Keterangan (Opsional)",
    icon: "💼"
  },
  organizations: {
    num: "7",
    title: "7. Pengalaman Organisasi",
    hint: "Input organisasi profesi/komunitas (PGRI, KKG/MGMP, Komunitas Belajar, Pramuka, dll).",
    addLabel: "+ Tambah Pengalaman Organisasi",
    empty: "Belum ada pengalaman organisasi ditambahkan.",
    titleLabel: "Nama Organisasi",
    subtitleLabel: "Jabatan / Peran",
    periodLabel: "Tahun / Periode",
    descLabel: "Kegiatan / Kontribusi (Opsional)",
    icon: "🤝"
  },
  worksAndInnovations: {
    num: "8",
    title: "8. Karya & Inovasi",
    hint: "Input buku, artikel, media ajar, PTK, video pembelajaran, atau inovasi kelas Anda.",
    addLabel: "+ Tambah Karya & Inovasi",
    empty: "Belum ada karya & inovasi ditambahkan.",
    titleLabel: "Judul Karya / Inovasi",
    subtitleLabel: "Jenis / Media (cth: Buku, PTK, Media Ajar Digital)",
    periodLabel: "Tahun",
    descLabel: "Deskripsi Singkat / Tautan (Opsional)",
    icon: "💡"
  },
  awardsAndAchievements: {
    num: "10",
    title: "10. Penghargaan & Prestasi",
    hint: "Input semua penghargaan, juara lomba guru, atau apresiasi profesional Anda.",
    addLabel: "+ Tambah Penghargaan & Prestasi",
    empty: "Belum ada penghargaan & prestasi ditambahkan.",
    titleLabel: "Nama Penghargaan / Prestasi",
    subtitleLabel: "Penyelenggara / Tingkat",
    periodLabel: "Tahun",
    descLabel: "Keterangan Tambahan (Opsional)",
    icon: "🏆"
  }
};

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
  const defaultSubjects = resolveTeacherSubjectsWeb(u, extras);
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
      photoDataUrl: saved?.photoDataUrl || "",
      fullName: saved?.fullName || u.full_name || "",
      nip: saved?.nip || u.nip || "-",
      schoolName: saved?.schoolName || u.school_name || "",
      jenjangCode: saved?.jenjangCode || u.jenjang_code || "SD",
      kota: extras.kota || "",
      academicYear: extras.academicYear || "2026/2027",
      subjectsTaught: Array.isArray(saved?.subjectsTaught) && saved.subjectsTaught.length > 0 ? saved.subjectsTaught : defaultSubjects,
      headline: saved?.headline || "",
      bio: saved?.bio || "Mendidik dengan hati, menumbuhkan karakter Profil Pelajar Pancasila, dan menghadirkan pembelajaran bermakna.",
      workHistory: normalizeEntryList(saved?.workHistory, saved?.experience),
      organizations: normalizeEntryList(saved?.organizations),
      worksAndInnovations: normalizeEntryList(saved?.worksAndInnovations),
      awardsAndAchievements: normalizeEntryList(saved?.awardsAndAchievements, saved?.achievements),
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
  draft.authorNameForDocs = u.full_name || draft.authorNameForDocs;
  return draft;
}

function resolvePortfolioUrlsWeb(draft) {
  const rawOverride = String(draft.webBaseUrlOverride || "").trim();
  const isLegacyOverride = /\.github\.io\/dsakuguru/i.test(rawOverride);
  const rawBase = rawOverride && !isLegacyOverride ? rawOverride : getWebBaseUrl();
  const base = (/\.github\.io\/dsakuguru/i.test(rawBase) ? "https://dsakuguru.my.id" : rawBase).replace(/\/+$/, "");
  const slug = sanitizePortfolioSlug(draft.slug);
  const fullUrl = base && slug ? `${base}/${slug}` : "";
  const shareUrl = fullUrl;
  return { base, slug, fullUrl, shareUrl };
}

function renderDynamicSectionEditor(sectionKey, items) {
  const m = DYNAMIC_SECTIONS_META[sectionKey];
  const pubCount = items.filter((it) => it.isPublished !== false).length;
  return `
    <div class="card stack" style="gap:10px;">
      <div class="row-between" style="flex-wrap:wrap;gap:8px;">
        <div style="min-width:0;flex:1;">
          <h3 style="margin:0 0 2px;font-size:16px;font-weight:900;">${m.icon} ${esc(m.title)}</h3>
          <div class="muted" style="${items.length > 0 ? "color:var(--primary);font-weight:700;" : ""}">
            ${items.length > 0 ? `${pubCount} dari ${items.length} item aktif dipublikasikan` : esc(m.hint)}
          </div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" data-pf-add="${sectionKey}">${esc(m.addLabel)}</button>
      </div>
      ${items.length === 0
        ? `<div class="pf-empty-box">${esc(m.empty)}</div>`
        : `
          ${items.length >= 2 ? `
            <div class="toolbar-group">
              <button type="button" class="btn btn-outline btn-sm" data-pf-sec-all="${sectionKey}" data-pf-sec-val="1">✓ Aktifkan Semua</button>
              <button type="button" class="btn btn-outline btn-sm" data-pf-sec-all="${sectionKey}" data-pf-sec-val="0">✕ Nonaktifkan Semua</button>
            </div>
          ` : ""}
          <div class="stack" style="gap:8px;">
            ${items.map((it) => {
              const active = it.isPublished !== false;
              return `
                <div class="pf-entry-card" style="opacity:${active ? "1" : "0.7"};">
                  <div style="display:flex;align-items:flex-start;gap:10px;min-width:0;flex:1;">
                    <input
                      type="checkbox"
                      style="margin-top:4px;width:17px;height:17px;accent-color:var(--primary);flex-shrink:0;cursor:pointer;"
                      data-pf-toggle-pub="${sectionKey}"
                      data-entry-id="${esc(it.id)}"
                      ${active ? "checked" : ""}
                      title="Aktifkan / nonaktifkan untuk publikasi"
                    />
                    <div style="min-width:0;flex:1;">
                      <div style="display:flex;align-items:center;flex-wrap:wrap;gap:6px;">
                        <div class="pf-entry-title">${esc(it.title)}</div>
                        <span class="pill ${active ? "pill-teal" : ""}" style="${active ? "" : "background:var(--border);color:var(--text-muted);"}">
                          ${active ? "Publik" : "Nonaktif"}
                        </span>
                      </div>
                      ${(it.subtitle || it.period) ? `<div class="pf-entry-meta">${esc([it.subtitle, it.period].filter(Boolean).join(" • "))}</div>` : ""}
                      ${it.description ? `<div class="pf-entry-desc">${esc(it.description)}</div>` : ""}
                    </div>
                  </div>
                  <div class="toolbar-group" style="flex-shrink:0;">
                    <button type="button" class="btn btn-outline btn-sm" data-pf-edit="${sectionKey}" data-entry-id="${esc(it.id)}">✏ Ubah</button>
                    <button type="button" class="btn btn-outline btn-sm" style="color:var(--rose);" data-pf-del="${sectionKey}" data-entry-id="${esc(it.id)}">🗑</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
    </div>
  `;
}

export function renderPortofolioManagerView(state) {
  const draft = getPortfolioDraft(state);
  const { fullUrl, shareUrl } = resolvePortfolioUrlsWeb(draft);
  const tab = draft.tab || "link";
  const allSubjectChoices = Array.from(
    new Set([
      ...(draft.jenjangCode === "SMK" ? MAPEL_SMK_ALL : draft.jenjangCode === "SMA" ? MAPEL_SMA_ALL : draft.jenjangCode === "SMP" ? MAPEL_SMP_ALL : MAPEL_SD_ALL),
      ...(draft.subjectsTaught || [])
    ])
  );

  return `
    <div class="stack">
      <div class="hero-card pf-hero-animated">
        <div class="row-between" style="position:relative;z-index:1;gap:14px;flex-wrap:wrap;">
          <div style="min-width:0;flex:1;">
            <span class="pill" style="background:${draft.isPublished ? "rgba(16,185,129,0.28)" : "rgba(245,158,11,0.32)"};color:#fff;">
              ${draft.isPublished ? "🌐 Portofolio Publik Aktif" : "🔒 Portofolio Nonaktif (Privat)"}
              ${draft.accessPinHash ? " • PIN Aktif" : ""}
            </span>
            <h2 style="margin:6px 0 4px;font-size:21px;font-weight:900;">Portofolio Digital &amp; Administrasi Guru</h2>
            <p style="margin:0;">Memuat Foto Profil, Identitas, Riwayat Kerja, Organisasi, Karya &amp; Inovasi, Administrasi Pembelajaran dari Arsip, serta Penghargaan.</p>
          </div>
          <div class="toolbar-group">
            <label class="pf-switch-pill">
              <input type="checkbox" id="pf-publish-toggle" ${draft.isPublished ? "checked" : ""} />
              <span>${draft.isPublished ? "Aktif di Publik" : "Privat"}</span>
            </label>
            <button type="button" class="btn" style="background:#F5C443;color:#3B1676;font-weight:900;" id="pf-save-top-btn">
              💾 Simpan &amp; Publikasikan
            </button>
          </div>
        </div>
      </div>

      <div class="pf-tab-bar">
        <button type="button" class="btn ${tab === "link" ? "btn-primary" : "btn-outline"}" data-pf-tab="link">🔗 Link &amp; QR</button>
        <button type="button" class="btn ${tab === "cv" ? "btn-primary" : "btn-outline"}" data-pf-tab="cv">👤 Biodata &amp; CV (1–8, 10)</button>
        <button type="button" class="btn ${tab === "privacy" ? "btn-primary" : "btn-outline"}" data-pf-tab="privacy">📁 9. Administrasi (${draft.stats.documentsCount})</button>
        ${fullUrl ? `<a class="btn btn-outline" href="${esc(fullUrl)}" target="_blank" rel="noopener">👁 Pratinjau Publik</a>` : ""}
      </div>

      ${tab === "link" ? `
        <div class="pf-two-col">
          <div class="card stack" style="gap:12px;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16px;font-weight:900;">🔗 Alamat Link Khusus</h3>
              <div class="muted">Buat nama link pribadi Anda (contoh: <strong>nama-anda</strong>). Kepala sekolah atau pengawas cukup klik link ini tanpa login.</div>
            </div>

            <div class="field" style="margin:0;">
              <label>Nama Link Khusus (Slug)</label>
              <input class="input" id="pf-slug-input" value="${esc(draft.slug)}" placeholder="nama-anda" />
            </div>

            <div class="pf-url-box">
              <div class="muted" style="font-size:11.5px;font-weight:800;color:var(--primary);">Link Lengkap Portofolio:</div>
              <div class="pf-url-mono" id="pf-full-url-preview">${esc(fullUrl || "-")}</div>
            </div>

            <div class="toolbar-group">
              <button type="button" class="btn btn-outline" id="pf-copy-btn">📋 Salin Link</button>
              <button type="button" class="btn btn-primary" id="pf-wa-btn">💬 Kirim WA</button>
              ${shareUrl ? `<a class="btn btn-outline" href="${esc(shareUrl)}" target="_blank" rel="noopener">↗ Buka</a>` : ""}
            </div>
          </div>

          <div class="card stack" style="gap:12px;align-items:center;text-align:center;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16px;font-weight:900;">📱 Kartu QR Portofolio Digital</h3>
              <div class="muted">Pindai langsung dari HP Kepala Sekolah / Pengawas atau cetak di sampul map supervisi.</div>
            </div>
            <div class="pf-qr-frame">
              <canvas id="pf-qr-canvas" width="240" height="240"></canvas>
            </div>
            <div class="muted" style="font-size:12px;font-family:ui-monospace,monospace;overflow-wrap:anywhere;">
              ${esc(shareUrl || "")}
            </div>
            <div class="stack" style="gap:8px;width:100%;max-width:300px;">
              <button type="button" class="btn btn-primary" style="width:100%;" id="pf-download-qr-btn">🖼 Cetak Kartu QR Poster (PNG)</button>
              <button type="button" class="btn btn-outline" style="width:100%;" id="pf-print-cv-pdf-btn">🖨 Cetak PDF</button>
            </div>
          </div>
        </div>
      ` : ""}

      ${tab === "cv" ? `
        <div class="stack" style="gap:14px;">
          <!-- 1–5: Foto Profil, Nama, Instansi Kerja, Mata Pelajaran, Jenjang -->
          <div class="card stack" style="gap:14px;">
            <h3 style="margin:0;font-size:16.5px;font-weight:900;">👤 1–5. Foto Profil &amp; Identitas Utama</h3>

            <div class="pf-avatar-upload-row">
              <div class="pf-avatar-circle">
                ${draft.photoDataUrl
                  ? `<img src="${esc(draft.photoDataUrl)}" alt="Foto Profil Guru" />`
                  : `<span>${esc(getInitials(draft.fullName))}</span>`}
              </div>
              <div style="flex:1;min-width:200px;">
                <strong style="display:block;margin-bottom:3px;">1. Foto Profil Portofolio</strong>
                <div class="muted" style="font-size:12px;margin-bottom:8px;">Otomatis tersinkron ke halaman publik, Web &amp; Android.</div>
                <div class="toolbar-group">
                  <label class="btn btn-primary btn-sm" style="cursor:pointer;">
                    📷 ${draft.photoDataUrl ? "Ganti Foto Profil" : "Unggah Foto Profil"}
                    <input type="file" id="pf-photo-file" accept="image/*" style="display:none;" />
                  </label>
                  ${draft.photoDataUrl ? `<button type="button" class="btn btn-outline btn-sm" id="pf-photo-remove">Hapus Foto</button>` : ""}
                </div>
              </div>
            </div>

            <div class="pf-two-col">
              <div class="field" style="margin:0;">
                <label>2. Nama Lengkap &amp; Gelar</label>
                <input class="input" id="pf-fullname" value="${esc(draft.fullName)}" placeholder="Budi Santoso, S.Pd." />
              </div>
              <div class="field" style="margin:0;">
                <label>3. Nama Instansi Kerja / Sekolah</label>
                <input class="input" id="pf-schoolname" value="${esc(draft.schoolName)}" placeholder="SDN 01 Nusantara" />
              </div>
            </div>

            <div class="pf-two-col">
              <div class="field" style="margin:0;">
                <label>5. Jenjang Pendidikan</label>
                <select class="select" id="pf-jenjang">
                  <option value="SD" ${draft.jenjangCode === "SD" ? "selected" : ""}>SD / MI</option>
                  <option value="SMP" ${draft.jenjangCode === "SMP" ? "selected" : ""}>SMP / MTs</option>
                  <option value="SMA" ${draft.jenjangCode === "SMA" ? "selected" : ""}>SMA / MA</option>
                  <option value="SMK" ${draft.jenjangCode === "SMK" ? "selected" : ""}>SMK / MAK</option>
                </select>
              </div>
              <div class="field" style="margin:0;">
                <label>NIP (Opsional)</label>
                <input class="input" id="pf-nip" value="${esc(draft.nip)}" placeholder="-" />
              </div>
            </div>

            <div>
              <label style="display:block;font-weight:800;font-size:13px;margin-bottom:4px;">4. Mata Pelajaran yang Diampu</label>
              <div class="muted" style="font-size:12px;margin-bottom:8px;">Klik untuk memilih/membatalkan atau tambahkan mapel lainnya.</div>
              <div class="smart-chip-row">
                ${allSubjectChoices.map((m) => {
                  const active = (draft.subjectsTaught || []).some((x) => x.toLowerCase() === m.toLowerCase());
                  return `<button type="button" class="smart-chip ${active ? "active" : ""}" data-pf-mapel="${esc(m)}">${esc(m)}</button>`;
                }).join("")}
              </div>
              <div class="toolbar-group" style="margin-top:8px;">
                <input class="input" id="pf-custom-mapel-input" placeholder="Tambah mapel lain (mis. Bahasa Daerah)" style="max-width:280px;" />
                <button type="button" class="btn btn-outline btn-sm" id="pf-add-mapel-btn">+ Tambah Mapel</button>
              </div>
            </div>

            <div class="field" style="margin:0;">
              <label>Moto / Profil Singkat Guru (Opsional)</label>
              <textarea class="textarea" id="pf-bio" rows="2">${esc(draft.bio)}</textarea>
            </div>

            <div class="pf-two-col">
              <div class="field" style="margin:0;">
                <label>Email Publik (opsional)</label>
                <input class="input" id="pf-contact-email" value="${esc(draft.contactEmail)}" />
              </div>
              <div class="field" style="margin:0;">
                <label>Nomor WhatsApp Publik (opsional)</label>
                <input class="input" id="pf-contact-wa" value="${esc(draft.contactWhatsapp)}" placeholder="0812xxxxxxxx" />
              </div>
            </div>
          </div>

          ${renderDynamicSectionEditor("workHistory", draft.workHistory || [])}
          ${renderDynamicSectionEditor("organizations", draft.organizations || [])}
          ${renderDynamicSectionEditor("worksAndInnovations", draft.worksAndInnovations || [])}
          ${renderDynamicSectionEditor("awardsAndAchievements", draft.awardsAndAchievements || [])}
        </div>
      ` : ""}

      ${tab === "privacy" ? `
        <div class="pf-two-col">
          <div class="card stack" style="gap:10px;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16px;font-weight:900;">📁 9. Administrasi Pembelajaran</h3>
              <div class="muted" style="color:var(--primary);font-weight:700;">
                ${draft.stats.documentsCount} dari ${(state.documents || []).length} dokumen Arsip aktif ditampilkan di halaman publik.
              </div>
            </div>
            <label class="pf-check-row">
              <input type="checkbox" id="pf-share-all-docs" ${draft.shareAllDocuments ? "checked" : ""} />
              <div>
                <strong>Tampilkan Semua Dokumen di Arsip (Otomatis)</strong>
                <div class="muted" style="font-size:12px;">Centang untuk otomatis menampilkan semua, atau aktifkan/nonaktifkan dokumen tertentu di bawah.</div>
              </div>
            </label>
            ${(state.documents || []).length === 0
              ? `<div class="pf-empty-box">Belum ada perangkat pembelajaran di menu Arsip.</div>`
              : `
                <div class="toolbar-group">
                  <button type="button" class="btn btn-outline btn-sm" id="pf-docs-select-all">✓ Aktifkan Semua</button>
                  <button type="button" class="btn btn-outline btn-sm" id="pf-docs-clear-all">✕ Nonaktifkan Semua</button>
                </div>
                <div class="stack" style="gap:6px;max-height:420px;overflow:auto;">
                  ${(state.documents || []).map((d) => {
                    const checked = draft.shareAllDocuments || (draft.selectedDocumentIds || []).includes(d.id);
                    return `
                      <label class="pf-check-row" style="justify-content:space-between;align-items:center;">
                        <div style="display:flex;align-items:flex-start;gap:10px;min-width:0;flex:1;">
                          <input type="checkbox" class="pf-doc-checkbox" data-doc-id="${esc(d.id)}" ${checked ? "checked" : ""} />
                          <div style="min-width:0;">
                            <strong style="display:block;overflow-wrap:anywhere;">${esc(d.judul)}</strong>
                            <div class="muted" style="font-size:11.5px;">${esc(d.feature_code)} • ${esc(d.mapel)} • ${esc(d.kelas)}</div>
                          </div>
                        </div>
                        <span class="pill ${checked ? "pill-teal" : ""}" style="flex-shrink:0;${checked ? "" : "background:var(--border);color:var(--text-muted);"}">
                          ${checked ? "Aktif" : "Nonaktif"}
                        </span>
                      </label>
                    `;
                  }).join("")}
                </div>
              `}
          </div>

          <div class="card stack" style="gap:12px;">
            <div>
              <h3 style="margin:0 0 4px;font-size:16px;font-weight:900;">🛡 Privasi Data &amp; PIN Supervisi</h3>
              <div class="muted" style="color:var(--teal);font-weight:700;">✓ Data pribadi siswa (nama, nilai, presensi, kontak ortu) TIDAK PERNAH ditampilkan di halaman publik.</div>
            </div>

            <div class="smart-autofill-box" style="margin-top:4px;">
              <strong style="font-size:13px;">🔒 PIN Akses Kepala Sekolah / Pengawas (Opsional)</strong>
              <div class="muted" style="font-size:12px;margin:4px 0 8px;">
                ${draft.accessPinHash
                  ? "Status: <strong>PIN AKTIF</strong> — Pengunjung wajib memasukkan PIN."
                  : "Status: <strong>Terbuka Tanpa PIN</strong>."}
              </div>
              <div class="toolbar-group">
                <input class="input" id="pf-pin-input" type="password" inputmode="numeric" maxlength="6" placeholder="PIN 4–6 angka" style="max-width:160px;" />
                <button type="button" class="btn btn-primary btn-sm" id="pf-set-pin-btn">Pasang PIN</button>
                ${draft.accessPinHash ? `<button type="button" class="btn btn-outline btn-sm" id="pf-clear-pin-btn">Hapus PIN</button>` : ""}
              </div>
            </div>
          </div>
        </div>
      ` : ""}

      <div class="row-between card" style="flex-wrap:wrap;gap:10px;">
        <div class="muted">Klik Simpan setelah mengubah biodata, foto, riwayat, karya, atau link agar tersinkron ke Cloud &amp; Android.</div>
        <button type="button" class="btn btn-primary" id="pf-save-bottom-btn">💾 Simpan &amp; Publikasikan Portofolio</button>
      </div>
    </div>
  `;
}

function openEntryEditorModal(sectionKey, existingItem, draft, actions) {
  const m = DYNAMIC_SECTIONS_META[sectionKey];
  const isNew = !existingItem;
  const item = existingItem || { id: generateUuid(), title: "", subtitle: "", period: "", description: "" };
  openModal({
    title: isNew ? m.addLabel.replace(/^\+\s*/, "") : `Ubah ${m.title}`,
    bodyHtml: `
      <form id="pf-entry-modal-form" class="stack" style="gap:10px;">
        <div class="field" style="margin:0;">
          <label>${esc(m.titleLabel)} *</label>
          <input class="input" name="title" required value="${esc(item.title)}" />
        </div>
        <div class="field" style="margin:0;">
          <label>${esc(m.subtitleLabel)}</label>
          <input class="input" name="subtitle" value="${esc(item.subtitle)}" />
        </div>
        <div class="field" style="margin:0;">
          <label>${esc(m.periodLabel)}</label>
          <input class="input" name="period" value="${esc(item.period)}" />
        </div>
        <div class="field" style="margin:0;">
          <label>${esc(m.descLabel)}</label>
          <textarea class="textarea" name="description" rows="3">${esc(item.description)}</textarea>
        </div>
      </form>
    `,
    footerHtml: `
      <button type="button" class="btn btn-outline" id="pf-entry-cancel">Batal</button>
      <button type="submit" form="pf-entry-modal-form" class="btn btn-primary">Simpan Item</button>
    `,
    onMount: ({ close }) => {
      document.getElementById("pf-entry-cancel")?.addEventListener("click", close);
      document.getElementById("pf-entry-modal-form")?.addEventListener("submit", (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        const title = String(fd.get("title") || "").trim();
        if (!title) return;
        const updated = {
          id: item.id,
          title,
          subtitle: String(fd.get("subtitle") || "").trim(),
          period: String(fd.get("period") || "").trim(),
          description: String(fd.get("description") || "").trim(),
          isPublished: item.isPublished !== false
        };
        const list = Array.isArray(draft[sectionKey]) ? [...draft[sectionKey]] : [];
        if (isNew) list.push(updated);
        else {
          const idx = list.findIndex((x) => x.id === updated.id);
          if (idx >= 0) list[idx] = updated;
          else list.push(updated);
        }
        draft[sectionKey] = list;
        close();
        actions.render();
      });
    }
  });
}

export function bindPortofolioManagerEvents(state, actions) {
  const draft = getPortfolioDraft(state);
  const { shareUrl } = resolvePortfolioUrlsWeb(draft);

  const qrCanvas = document.getElementById("pf-qr-canvas");
  if (qrCanvas && shareUrl) drawQrOnCanvas(qrCanvas, shareUrl);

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
    const text = `Assalamu'alaikum / Selamat pagi.\nBerikut tautan *Portofolio Digital & Administrasi Pembelajaran* saya:\n\n👤 Nama: ${draft.fullName}\n🏫 Instansi: ${draft.schoolName || "-"} (${draft.jenjangCode})\n🔗 Link: ${urls.shareUrl}${pinNote}\n\nDapat langsung dibuka, dicetak PDF A4, atau diunduh Word (.doc) tanpa login. Terima kasih.`;
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, "_blank", "noopener");
  });

  document.getElementById("pf-download-qr-btn")?.addEventListener("click", () => {
    const urls = resolvePortfolioUrlsWeb(draft);
    if (!urls.shareUrl) return;
    downloadQrPosterPng(draft, urls.shareUrl);
  });

  document.getElementById("pf-print-cv-pdf-btn")?.addEventListener("click", () => {
    const urls = resolvePortfolioUrlsWeb(draft);
    const activeDocs = draft.shareAllDocuments
      ? (state.documents || [])
      : (state.documents || []).filter((d) => (draft.selectedDocumentIds || []).includes(d.id));
    printPortfolioCvA4(draft, activeDocs, urls.shareUrl);
  });

  // 1. Foto Profil upload & remove
  document.getElementById("pf-photo-file")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      draft.photoDataUrl = await compressPhotoFileToDataUrl(file);
      showToast("Foto profil diunggah. Klik Simpan agar tampil di halaman publik!", "success");
      actions.render();
    } catch (err) {
      showToast(err.message || "Gagal mengunggah foto.", "error");
    }
  });
  document.getElementById("pf-photo-remove")?.addEventListener("click", () => {
    draft.photoDataUrl = "";
    actions.render();
  });

  // 2–5. Identitas fields
  const bindVal = (id, key) => {
    document.getElementById(id)?.addEventListener("input", (e) => {
      draft[key] = e.target.value;
    });
  };
  bindVal("pf-fullname", "fullName");
  bindVal("pf-schoolname", "schoolName");
  bindVal("pf-nip", "nip");
  bindVal("pf-bio", "bio");
  bindVal("pf-contact-email", "contactEmail");
  bindVal("pf-contact-wa", "contactWhatsapp");

  document.getElementById("pf-jenjang")?.addEventListener("change", (e) => {
    draft.jenjangCode = e.target.value;
    actions.render();
  });

  document.querySelectorAll("[data-pf-mapel]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const m = btn.dataset.pfMapel;
      const list = Array.isArray(draft.subjectsTaught) ? [...draft.subjectsTaught] : [];
      const exists = list.some((x) => x.toLowerCase() === m.toLowerCase());
      draft.subjectsTaught = exists ? list.filter((x) => x.toLowerCase() !== m.toLowerCase()) : [...list, m];
      actions.render();
    });
  });

  document.getElementById("pf-add-mapel-btn")?.addEventListener("click", () => {
    const inp = document.getElementById("pf-custom-mapel-input");
    const val = String(inp?.value || "").trim();
    if (!val) return;
    const list = Array.isArray(draft.subjectsTaught) ? [...draft.subjectsTaught] : [];
    if (!list.some((x) => x.toLowerCase() === val.toLowerCase())) list.push(val);
    draft.subjectsTaught = list;
    actions.render();
  });

  // 6, 7, 8, 10 Dynamic List Actions (Add, Edit, Delete, Per-item Publish Toggle)
  document.querySelectorAll("[data-pf-add]").forEach((btn) => {
    btn.addEventListener("click", () => openEntryEditorModal(btn.dataset.pfAdd, null, draft, actions));
  });
  document.querySelectorAll("[data-pf-edit]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const key = btn.dataset.pfEdit;
      const item = (draft[key] || []).find((x) => x.id === btn.dataset.entryId);
      if (item) openEntryEditorModal(key, item, draft, actions);
    });
  });
  document.querySelectorAll("[data-pf-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const key = btn.dataset.pfDel;
      draft[key] = (draft[key] || []).filter((x) => x.id !== btn.dataset.entryId);
      actions.render();
    });
  });
  document.querySelectorAll("[data-pf-toggle-pub]").forEach((cb) => {
    cb.addEventListener("change", () => {
      const key = cb.dataset.pfTogglePub;
      const id = cb.dataset.entryId;
      draft[key] = (draft[key] || []).map((x) => (x.id === id ? { ...x, isPublished: cb.checked } : x));
      actions.render();
    });
  });
  document.querySelectorAll("[data-pf-sec-all]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const key = btn.dataset.pfSecAll;
      const val = btn.dataset.pfSecVal === "1";
      draft[key] = (draft[key] || []).map((x) => ({ ...x, isPublished: val }));
      actions.render();
    });
  });

  // 9. Administrasi Pembelajaran & Privasi
  document.getElementById("pf-share-all-docs")?.addEventListener("change", (e) => {
    draft.shareAllDocuments = e.target.checked;
    if (draft.shareAllDocuments || !draft.selectedDocumentIds || draft.selectedDocumentIds.length === 0) {
      draft.selectedDocumentIds = (state.documents || []).map((d) => d.id);
    }
    actions.render();
  });
  document.getElementById("pf-docs-select-all")?.addEventListener("click", () => {
    draft.shareAllDocuments = true;
    draft.selectedDocumentIds = (state.documents || []).map((d) => d.id);
    actions.render();
  });
  document.getElementById("pf-docs-clear-all")?.addEventListener("click", () => {
    draft.shareAllDocuments = false;
    draft.selectedDocumentIds = [];
    actions.render();
  });
  document.querySelectorAll(".pf-doc-checkbox").forEach((cb) => {
    cb.addEventListener("change", () => {
      const id = cb.dataset.docId;
      const baseIds = draft.shareAllDocuments
        ? (state.documents || []).map((d) => d.id)
        : (draft.selectedDocumentIds || []);
      const set = new Set(baseIds);
      if (cb.checked) set.add(id);
      else set.delete(id);
      draft.shareAllDocuments = false;
      draft.selectedDocumentIds = Array.from(set);
      actions.render();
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
    if (isReservedPortfolioSlug(cleanSlug)) {
      showToast(`Nama link "${cleanSlug}" dicadangkan oleh sistem. Pilih nama lain.`, "error");
      return;
    }
    try {
      const existing = await sb.select("dsaku_app_settings", { key: `eq.portfolio_slug_${cleanSlug}`, limit: 1 });
      if (Array.isArray(existing) && existing.length > 0) {
        try {
          const parsed = JSON.parse(existing[0].value || "{}");
          if (parsed.userId && parsed.userId !== draft.userId) {
            showToast(`Nama link "${cleanSlug}" sudah dipakai guru lain. Tambahkan angka atau nama sekolah.`, "error");
            return;
          }
        } catch {
          // ignore
        }
      }

      const now = Date.now();
      draft.slug = cleanSlug;
      const payloadJson = {
        userId: draft.userId,
        slug: cleanSlug,
        isPublished: Boolean(draft.isPublished),
        photoDataUrl: draft.photoDataUrl || "",
        fullName: draft.fullName,
        nip: draft.nip,
        schoolName: draft.schoolName,
        jenjangCode: draft.jenjangCode,
        kota: draft.kota,
        academicYear: draft.academicYear,
        subjectsTaught: draft.subjectsTaught || [],
        headline: draft.headline || "",
        bio: draft.bio || "",
        workHistory: draft.workHistory || [],
        organizations: draft.organizations || [],
        worksAndInnovations: draft.worksAndInnovations || [],
        awardsAndAchievements: draft.awardsAndAchievements || [],
        contactEmail: draft.contactEmail || "",
        contactWhatsapp: draft.contactWhatsapp || "",
        shareAllDocuments: Boolean(draft.shareAllDocuments),
        selectedDocumentIds: draft.selectedDocumentIds || [],
        showTeachingStats: Boolean(draft.showTeachingStats),
        showScheduleSummary: Boolean(draft.showScheduleSummary),
        accessPinHash: draft.accessPinHash || "",
        customShortUrl: "",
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
   PUBLIC PORTFOLIO VIEWER (ALL 10 SECTIONS, ZERO LOGIN, FULLY RESPONSIVE)
   ========================================================================== */
const publicViewState = {
  slug: "",
  loading: false,
  error: "",
  portfolio: null,
  documents: [],
  unlocked: false,
  docFilter: "ALL"
};

export async function mountPublicPortfolioPage(slug, rootEl, onExitToLogin) {
  publicViewState.slug = slug;
  publicViewState.loading = true;
  publicViewState.error = "";
  publicViewState.portfolio = null;
  publicViewState.documents = [];
  publicViewState.unlocked = false;
  publicViewState.docFilter = "ALL";

  const paint = () => {
    rootEl.innerHTML = renderPublicHtml();
    bindPublicEvents(paint, onExitToLogin);
  };
  paint();

  try {
    const slugRows = await sb.select("dsaku_app_settings", { key: `eq.portfolio_slug_${slug}`, limit: 1 });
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

    const userRows = await sb.select("dsaku_app_settings", { key: `eq.portfolio_user_${pointer.userId}`, limit: 1 });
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
    const ownerId = String(pf.userId || "").trim();
    if (!ownerId) {
      publicViewState.documents = [];
      return;
    }
    const docs = await sb.select("perangkat_ajar", {
      owner_user_id: `eq.${ownerId}`,
      order: "created_at_ms.desc",
      limit: 500
    });
    let filtered = (Array.isArray(docs) ? docs : []).filter(
      (d) => String(d?.owner_user_id || "").trim() === ownerId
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

function renderPublicColoredSection(icon, title, bannerClass, items, emptyNote) {
  return `
    <section class="pf-section-block">
      <div class="pf-section-banner ${bannerClass}">
        <span class="pf-section-banner-icon">${icon}</span>
        <span>${esc(title)}</span>
      </div>
      ${items.length === 0
        ? `<div class="pf-plain-empty">${esc(emptyNote)}</div>`
        : `<ul class="pf-plain-list">
            ${items.map((it) => `
              <li class="pf-plain-item">
                <div class="pf-entry-title">${esc(it.title)}</div>
                ${(it.subtitle || it.period) ? `<div class="pf-entry-meta">${esc([it.subtitle, it.period].filter(Boolean).join(" • "))}</div>` : ""}
                ${it.description ? `<div class="pf-entry-desc">${esc(it.description)}</div>` : ""}
              </li>
            `).join("")}
          </ul>`}
    </section>
  `;
}

function renderPublicHtml() {
  if (publicViewState.loading) {
    return `
      <div class="boot-loader">
        <img src="/assets/logo_dsaku_guru.png" alt="Logo D'SAKU GURU" class="boot-logo" />
        <div class="spinner"></div>
        <p>Membuka Portofolio Digital Guru...</p>
      </div>
    `;
  }

  if (publicViewState.error || !publicViewState.portfolio) {
    return `
      <div class="pf-public-shell">
        <div class="card" style="max-width:520px;margin:48px auto;text-align:center;padding:28px 20px;">
          <img src="/assets/logo_dsaku_guru.png" alt="Logo" style="width:60px;height:60px;margin-bottom:12px;" />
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
        <div class="card" style="max-width:440px;margin:56px auto;text-align:center;padding:28px 20px;">
          <div class="pf-avatar-circle" style="margin:0 auto 14px;">
            ${pf.photoDataUrl ? `<img src="${esc(pf.photoDataUrl)}" alt="Foto Profil" />` : `<span>${esc(getInitials(pf.fullName))}</span>`}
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

  const allWork = normalizeEntryList(pf.workHistory, pf.experience);
  const allOrg = normalizeEntryList(pf.organizations);
  const allWorks = normalizeEntryList(pf.worksAndInnovations);
  const allAwards = normalizeEntryList(pf.awardsAndAchievements, pf.achievements);
  const workHistory = allWork.filter((it) => it.isPublished !== false);
  const organizations = allOrg.filter((it) => it.isPublished !== false);
  const worksAndInnovations = allWorks.filter((it) => it.isPublished !== false);
  const awardsAndAchievements = allAwards.filter((it) => it.isPublished !== false);
  const docs = publicViewState.documents || [];
  const categories = ["ALL", ...Array.from(new Set(docs.map((d) => d.feature_code).filter(Boolean)))];
  const visibleDocs = docs.filter((d) => publicViewState.docFilter === "ALL" || d.feature_code === publicViewState.docFilter);
  const waPhone = normalizePhoneId(pf.contactWhatsapp);
  const jenjangShort = jenjangDisplayLabel(pf.jenjangCode);
  const subjectsList = Array.isArray(pf.subjectsTaught) ? pf.subjectsTaught.filter(Boolean) : [];

  return `
    <div class="pf-public-shell pf-public-clean">
      <!-- 1–5: Foto Profil (tanpa form) -> Nama Guru -> Nama Sekolah -> Mata Pelajaran -->
      <header class="pf-clean-header">
        <div class="pf-clean-photo">
          ${pf.photoDataUrl
            ? `<img src="${esc(pf.photoDataUrl)}" alt="Foto Profil ${esc(pf.fullName)}" />`
            : `<span>${esc(getInitials(pf.fullName))}</span>`}
        </div>
        <h1 class="pf-clean-name">${esc(pf.fullName || "Guru D'SAKU GURU")}</h1>
        <div class="pf-clean-school">
          ${esc(pf.schoolName || "Satuan Pendidikan")}
          <span class="pf-clean-jenjang-tag">${esc(jenjangShort)}</span>
        </div>
        ${pf.nip && pf.nip !== "-" ? `<div class="pf-clean-nip">NIP. ${esc(pf.nip)}</div>` : ""}
        ${subjectsList.length > 0 ? `
          <div class="pf-clean-subjects">
            ${subjectsList.map((m) => `<span class="pf-subject-chip">${esc(m)}</span>`).join("")}
          </div>
        ` : ""}
      </header>

      <!-- Deskripsi / Moto Diri di dalam form -->
      ${pf.bio ? `
        <div class="pf-moto-card">
          <div class="pf-moto-label">Moto Diri</div>
          <p class="pf-moto-text">“${esc(pf.bio)}”</p>
        </div>
      ` : ""}

      <!-- Kontak Person: Email & Tombol WhatsApp -->
      ${(pf.contactEmail || waPhone) ? `
        <section class="pf-contact-box">
          <h2 class="pf-contact-title">Kontak Person</h2>
          <div class="pf-contact-actions">
            ${pf.contactEmail ? `
              <a class="pf-contact-email" href="mailto:${esc(pf.contactEmail)}">
                <span>✉</span>
                <span>${esc(pf.contactEmail)}</span>
              </a>
            ` : ""}
            ${waPhone ? `
              <a class="pf-contact-wa no-print" href="https://wa.me/${esc(waPhone)}" target="_blank" rel="noopener">
                <span>💬</span>
                <span>WhatsApp</span>
              </a>
            ` : ""}
          </div>
        </section>
      ` : ""}

      <!-- 6. Riwayat Kerja -->
      ${(allWork.length === 0 || workHistory.length > 0)
        ? renderPublicColoredSection("💼", "Riwayat Kerja", "pf-banner-indigo", workHistory, "Belum ada riwayat kerja yang ditambahkan.")
        : ""}

      <!-- 7. Pengalaman Organisasi -->
      ${(allOrg.length === 0 || organizations.length > 0)
        ? renderPublicColoredSection("🤝", "Pengalaman Organisasi", "pf-banner-teal", organizations, "Belum ada pengalaman organisasi yang ditambahkan.")
        : ""}

      <!-- 8. Karya & Inovasi -->
      ${(allWorks.length === 0 || worksAndInnovations.length > 0)
        ? renderPublicColoredSection("💡", "Karya & Inovasi", "pf-banner-blue", worksAndInnovations, "Belum ada karya & inovasi yang ditambahkan.")
        : ""}

      <!-- 10. Penghargaan & Prestasi -->
      ${(allAwards.length === 0 || awardsAndAchievements.length > 0)
        ? renderPublicColoredSection("🏆", "Penghargaan & Prestasi", "pf-banner-amber", awardsAndAchievements, "Belum ada penghargaan & prestasi yang ditambahkan.")
        : ""}

      <!-- 9. Administrasi Pembelajaran (Judul di form warna, tanpa deskripsi & tanpa pencarian) -->
      <section class="pf-section-block">
        <div class="pf-section-banner pf-banner-violet">
          <span class="pf-section-banner-icon">📁</span>
          <span>Administrasi Pembelajaran</span>
        </div>

        ${categories.length > 1 ? `
          <div class="smart-chip-row no-print" style="margin-top:10px;">
            ${categories.map((cat) => `
              <button type="button" class="smart-chip ${publicViewState.docFilter === cat ? "active" : ""}" data-pub-cat="${esc(cat)}">
                ${cat === "ALL" ? `Semua (${docs.length})` : esc(cat)}
              </button>
            `).join("")}
          </div>
        ` : ""}

        ${visibleDocs.length === 0 ? `
          <div class="pf-plain-empty">Belum ada dokumen administrasi pembelajaran yang dipublikasikan.</div>
        ` : `
          <div class="pf-doc-list">
            ${visibleDocs.map((d) => `
              <div class="pf-doc-card">
                <div class="row-between" style="gap:8px;flex-wrap:wrap;margin-bottom:6px;">
                  <span class="pill pill-primary">${esc(d.feature_code)}</span>
                  <span class="muted" style="font-size:11px;">${esc(formatShortDate(d.created_at_ms))}</span>
                </div>
                <div class="pf-doc-title">${esc(d.judul)}</div>
                <div class="muted" style="font-size:12px;margin-bottom:10px;overflow-wrap:anywhere;">
                  ${esc(d.mapel)} • ${esc(d.kelas)} ${d.fase ? `(${esc(d.fase)})` : ""} ${d.semester ? `• ${esc(d.semester)}` : ""}
                </div>
                <div class="toolbar-group no-print">
                  <button type="button" class="btn btn-primary btn-sm" data-pub-view="${esc(d.id)}">👁 Baca</button>
                  <button type="button" class="btn btn-outline btn-sm" data-pub-print="${esc(d.id)}">🖨 PDF A4</button>
                  <button type="button" class="btn btn-outline btn-sm" data-pub-word="${esc(d.id)}">⬇ Word</button>
                </div>
              </div>
            `).join("")}
          </div>
        `}
      </section>

      <footer class="muted" style="text-align:center;padding:24px 12px 36px;font-size:12px;">
        Portofolio Digital &amp; Administrasi Pembelajaran • <strong>D'SAKU GURU</strong> • Diperbarui ${esc(formatShortDate(pf.updatedAtMs))}
      </footer>
    </div>
  `;
}

function bindPublicEvents(paint, onExitToLogin) {
  document.getElementById("pf-pub-go-app")?.addEventListener("click", () => {
    window.history.replaceState(null, "", "/");
    onExitToLogin();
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

function printPortfolioCvA4(draft, activeDocs, shareUrl) {
  const work = (draft.workHistory || []).filter((it) => it.isPublished !== false);
  const org = (draft.organizations || []).filter((it) => it.isPublished !== false);
  const works = (draft.worksAndInnovations || []).filter((it) => it.isPublished !== false);
  const awards = (draft.awardsAndAchievements || []).filter((it) => it.isPublished !== false);
  const jenjang = jenjangDisplayLabel(draft.jenjangCode);
  const subjects = Array.isArray(draft.subjectsTaught) ? draft.subjectsTaught.filter(Boolean) : [];

  const renderSec = (title, bg, list) => {
    if (!list.length) return "";
    return `
      <section class="sec">
        <div class="banner" style="background:${bg};">${esc(title)}</div>
        <ul class="list">
          ${list.map((it) => `
            <li>
              <div class="t">${esc(it.title)}</div>
              ${(it.subtitle || it.period) ? `<div class="m">${esc([it.subtitle, it.period].filter(Boolean).join(" • "))}</div>` : ""}
              ${it.description ? `<div class="d">${esc(it.description)}</div>` : ""}
            </li>
          `).join("")}
        </ul>
      </section>
    `;
  };

  const docsHtml = activeDocs.length === 0 ? "" : `
    <section class="sec">
      <div class="banner" style="background:#6d28d9;">Administrasi Pembelajaran</div>
      <ul class="list">
        ${activeDocs.map((d) => `
          <li>
            <div class="t">${esc(d.judul)}</div>
            <div class="m">${esc([d.feature_code, d.mapel, d.kelas, d.semester].filter(Boolean).join(" • "))}</div>
          </li>
        `).join("")}
      </ul>
    </section>
  `;

  const w = window.open("", "_blank", "width=880,height=980");
  if (!w) {
    showToast("Izinkan pop-up browser untuk mencetak CV PDF.", "error");
    return;
  }
  w.document.open();
  w.document.write(`<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="UTF-8" />
<title>CV Portofolio — ${esc(draft.fullName || "Guru")}</title>
<style>
  @page { size: A4; margin: 14mm 15mm; }
  * { box-sizing: border-box; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
  body { font-family: 'Plus Jakarta Sans', 'Segoe UI', Arial, sans-serif; color: #0f172a; margin: 0; line-height: 1.5; }
  .head { text-align: center; margin-bottom: 14px; }
  .photo { width: 92px; height: 92px; border-radius: 50%; margin: 0 auto 10px; overflow: hidden; border: 3px solid #7c3aed; display: flex; align-items: center; justify-content: center; background: #6d28d9; color: #fff; font-size: 28px; font-weight: 900; }
  .photo img { width: 100%; height: 100%; object-fit: cover; display: block; }
  h1 { margin: 0; font-size: 22px; font-weight: 900; color: #1e1b4b; }
  .school { margin-top: 4px; font-size: 13.5px; font-weight: 700; color: #475569; }
  .nip { font-size: 11.5px; color: #64748b; margin-top: 2px; }
  .mapel { margin-top: 8px; display: flex; flex-wrap: wrap; justify-content: center; gap: 5px; }
  .chip { padding: 3px 10px; border-radius: 999px; background: #f5f3ff; color: #6d28d9; border: 1px solid #ddd6fe; font-size: 11px; font-weight: 700; }
  .moto { margin: 14px 0 12px; padding: 12px 16px; border-radius: 12px; background: #f5f3ff; border: 1px solid #ddd6fe; border-left: 4px solid #7c3aed; text-align: center; }
  .moto-lbl { font-size: 10px; font-weight: 800; letter-spacing: 0.08em; text-transform: uppercase; color: #6d28d9; margin-bottom: 4px; }
  .moto p { margin: 0; font-style: italic; font-size: 12.5px; font-weight: 600; }
  .contact { margin-bottom: 14px; padding: 10px 14px; border-radius: 12px; background: #f8fafc; border: 1px solid #e2e8f0; text-align: center; font-size: 12px; }
  .contact strong { display: block; font-size: 12px; margin-bottom: 4px; color: #0f172a; }
  .sec { margin-top: 14px; page-break-inside: avoid; }
  .banner { padding: 8px 13px; border-radius: 9px; color: #fff; font-size: 13px; font-weight: 900; }
  .list { list-style: none; margin: 6px 0 0; padding: 0 4px; }
  .list li { padding: 8px 4px 8px 18px; border-bottom: 1px solid #e2e8f0; position: relative; }
  .list li:last-child { border-bottom: 0; }
  .list li::before { content: ""; position: absolute; left: 4px; top: 14px; width: 6px; height: 6px; border-radius: 50%; background: #7c3aed; }
  .t { font-size: 12.5px; font-weight: 800; color: #0f172a; }
  .m { font-size: 11px; font-weight: 700; color: #6d28d9; margin-top: 1px; }
  .d { font-size: 11.5px; color: #475569; margin-top: 3px; }
</style>
</head>
<body>
  <div class="head">
    <div class="photo">
      ${draft.photoDataUrl ? `<img src="${esc(draft.photoDataUrl)}" alt="Foto" />` : `<span>${esc(getInitials(draft.fullName))}</span>`}
    </div>
    <h1>${esc(draft.fullName || "Guru D'SAKU GURU")}</h1>
    <div class="school">${esc(draft.schoolName || "Satuan Pendidikan")} • ${esc(jenjang)}</div>
    ${draft.nip && draft.nip !== "-" ? `<div class="nip">NIP. ${esc(draft.nip)}</div>` : ""}
    ${subjects.length > 0 ? `<div class="mapel">${subjects.map((m) => `<span class="chip">${esc(m)}</span>`).join("")}</div>` : ""}
  </div>
  ${draft.bio ? `<div class="moto"><div class="moto-lbl">Moto Diri</div><p>“${esc(draft.bio)}”</p></div>` : ""}
  ${(draft.contactEmail || draft.contactWhatsapp || shareUrl) ? `
    <div class="contact">
      <strong>Kontak Person</strong>
      ${[
        draft.contactEmail ? `Email: ${esc(draft.contactEmail)}` : "",
        draft.contactWhatsapp ? `WhatsApp: ${esc(draft.contactWhatsapp)}` : "",
        shareUrl ? `Link: ${esc(shareUrl.replace(/^https?:\/\//, ""))}` : ""
      ].filter(Boolean).join(" &nbsp;•&nbsp; ")}
    </div>
  ` : ""}
  ${renderSec("Riwayat Kerja", "#4f46e5", work)}
  ${renderSec("Pengalaman Organisasi", "#0d9488", org)}
  ${renderSec("Karya & Inovasi", "#2563eb", works)}
  ${renderSec("Penghargaan & Prestasi", "#d97706", awards)}
  ${docsHtml}
  <script>window.onload = function(){ setTimeout(function(){ window.print(); }, 250); };</script>
</body>
</html>`);
  w.document.close();
}
