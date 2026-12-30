import {
  ANDROID_UPDATE_SETTINGS_KEY,
  SUBJECT_BK,
  allowedSubjectsForRoleWeb,
  buildDriveApkDownloadUrl,
  buildDriveApkFileName,
  copyText,
  esc,
  extractGoogleDriveFileId,
  formatShortDate,
  jenjangDisplayLabel,
  openModal,
  resolveAndroidApkConfig,
  resolveEffectiveJenjangWeb,
  sanitizeSubjectsForRoleWeb,
  saveCachedAndroidApkConfig,
  showToast
} from "./helpers.js";
import { generateUuid, hashPassword } from "./crypto.js";
import { sb } from "./supabase.js";
import { getAiConfig } from "./ai-service.js";
import { openAiConfigModal } from "./views-ai.js";
import {
  bindAdminUpgradeTabEvents,
  getUpgradeRequestsFromState,
  renderAdminUpgradeTabHtml
} from "./views-upgrade.js";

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

const ADMIN_ROLE_OPTIONS = [
  { code: "GURU_KELAS", label: "Guru Kelas", shortLabel: "Guru Kelas", roleCode: "GURU", pillClass: "pill-primary" },
  { code: "GURU_MAPEL", label: "Guru Mata Pelajaran", shortLabel: "Guru Mapel", roleCode: "GURU", pillClass: "pill-teal" },
  { code: "GURU_BK", label: "Guru BK", shortLabel: "Guru BK", roleCode: "GURU_BK", pillClass: "pill-blue" },
  { code: "KEPALA_SEKOLAH", label: "Kepala Sekolah", shortLabel: "Kepsek", roleCode: "KEPALA_SEKOLAH", pillClass: "pill-amber" },
  { code: "ADMIN", label: "Admin", shortLabel: "Admin", roleCode: "ADMIN", pillClass: "pill-rose" }
];

function safeParseJsonObj(raw) {
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" ? parsed : null;
  } catch {
    return null;
  }
}

function resolveAdminUserRoleMetaWeb(user, appSettings = []) {
  const rows = Array.isArray(appSettings) ? appSettings : [];
  const npsnObj = safeParseJsonObj(rows.find((s) => s.key === `school_npsn_user_${user.id}`)?.value);
  const metaObj = safeParseJsonObj(rows.find((s) => s.key === `profile_meta_${user.id}`)?.value);
  const npsnTs = Number(npsnObj?.updatedAtMs || 0);
  const metaTs = Number(metaObj?.updatedAtMs || 0);
  const primary = metaTs > npsnTs ? metaObj : npsnObj;
  const secondary = metaTs > npsnTs ? npsnObj : metaObj;

  const effJenjang = resolveEffectiveJenjangWeb({
    ...user,
    jenjang_code: primary?.jenjangCode || secondary?.jenjangCode || user.jenjang_code || "SD"
  });
  const roleCode = String(user.role_code || "GURU").toUpperCase();
  const explicitType = String(primary?.teacherRoleType || secondary?.teacherRoleType || "").toUpperCase();
  let selectableCode = "GURU_KELAS";
  if (roleCode === "ADMIN") selectableCode = "ADMIN";
  else if (roleCode === "KEPALA_SEKOLAH") selectableCode = "KEPALA_SEKOLAH";
  else if (roleCode === "GURU_BK") selectableCode = "GURU_BK";
  else if (explicitType === "GURU_MAPEL") selectableCode = "GURU_MAPEL";
  else if (explicitType === "GURU_KELAS") selectableCode = "GURU_KELAS";
  else if (primary?.isGuruKelasSd === false || secondary?.isGuruKelasSd === false) selectableCode = "GURU_MAPEL";

  const rawSubjects = Array.isArray(primary?.selectedSubjects) && primary.selectedSubjects.length
    ? primary.selectedSubjects
    : Array.isArray(primary?.mataPelajaranDiampu) && primary.mataPelajaranDiampu.length
    ? primary.mataPelajaranDiampu
    : Array.isArray(secondary?.selectedSubjects) && secondary.selectedSubjects.length
    ? secondary.selectedSubjects
    : Array.isArray(secondary?.mataPelajaranDiampu)
    ? secondary.mataPelajaranDiampu
    : [];

  const opt = ADMIN_ROLE_OPTIONS.find((o) => o.code === selectableCode) || ADMIN_ROLE_OPTIONS[0];
  const subjects = roleCode === "GURU"
    ? sanitizeSubjectsForRoleWeb(selectableCode, effJenjang, rawSubjects)
    : roleCode === "GURU_BK"
    ? [SUBJECT_BK]
    : [];
  return { opt, effJenjang, subjects, explicitType };
}

function normalizeLogType(log) {
  const raw = String(log.action_type || log.action_code || "AKTIVITAS").toUpperCase();
  if (raw === "AI_GENERATE_WEB") return "GENERATE_AI";
  return raw;
}

function computeFunUserAwardsWeb(logs, allUsers = []) {
  if (!Array.isArray(logs) || logs.length === 0) {
    return { spotlightAwards: [], userLabelMap: {} };
  }

  // Strictly exclude Admin accounts so only teacher users appear in Fun Awards
  const adminUsers = (Array.isArray(allUsers) ? allUsers : []).filter(
    (u) => String(u.role_code || "").toUpperCase() === "ADMIN"
  );
  const adminIds = new Set(adminUsers.map((u) => String(u.id || "").trim().toLowerCase()).filter(Boolean));
  const adminEmails = new Set(adminUsers.map((u) => String(u.email || "").trim().toLowerCase()).filter(Boolean));
  const adminNames = new Set(adminUsers.map((u) => String(u.full_name || "").trim().toLowerCase()).filter(Boolean));

  const isAdminLog = (log) => {
    const uid = String(log.user_id || "").trim().toLowerCase();
    const email = String(log.user_email || "").trim().toLowerCase();
    const name = String(log.user_name || "").trim().toLowerCase();
    if (uid && adminIds.has(uid)) return true;
    if (email && adminEmails.has(email)) return true;
    if (name && adminNames.has(name)) return true;
    if (email.startsWith("admin@")) return true;
    if (name === "admin" || name === "administrator" || name === "admin sekolah") return true;
    return false;
  };

  const accMap = new Map();
  for (const log of logs) {
    if (isAdminLog(log)) continue;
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

function drawRoundedRectWeb(ctx, x, y, w, h, r) {
  const rad = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + rad, y);
  ctx.arcTo(x + w, y, x + w, y + h, rad);
  ctx.arcTo(x + w, y + h, x, y + h, rad);
  ctx.arcTo(x, y + h, x, y, rad);
  ctx.arcTo(x, y, x + w, y, rad);
  ctx.closePath();
}

function wrapCanvasLinesWeb(ctx, text, maxWidth) {
  const words = String(text || "").split(/\s+/).filter(Boolean);
  const lines = [];
  let current = "";
  for (const word of words) {
    const test = current ? `${current} ${word}` : word;
    if (ctx.measureText(test).width > maxWidth && current) {
      lines.push(current);
      current = word;
    } else {
      current = test;
    }
  }
  if (current) lines.push(current);
  return lines.length ? lines : [""];
}

function renderAwardsPosterDataUrlWeb(awards, schoolName) {
  const width = 1080;
  const sidePad = 60;
  const headerHeight = 350;
  const cardGap = 24;
  const footerHeight = 160;
  const accents = ["#D97706", "#7C3AED", "#0F766E", "#2563EB", "#16A34A", "#CA8A04", "#9333EA"];
  const safeSchool = String(schoolName || "").trim() || "Komunitas Guru Aktif";
  const monthLabel = new Intl.DateTimeFormat("id-ID", { month: "long", year: "numeric" }).format(new Date());

  const measureCanvas = document.createElement("canvas");
  const mctx = measureCanvas.getContext("2d");
  const textMaxW = width - sidePad * 2 - 170;

  const cards = awards.map((aw, idx) => {
    mctx.font = "800 34px system-ui, -apple-system, Segoe UI, sans-serif";
    const nameLines = wrapCanvasLinesWeb(mctx, aw.userName, textMaxW);
    mctx.font = "700 28px system-ui, -apple-system, Segoe UI, sans-serif";
    const titleLines = wrapCanvasLinesWeb(mctx, aw.title, textMaxW);
    mctx.font = "600 24px system-ui, -apple-system, Segoe UI, sans-serif";
    const statLines = wrapCanvasLinesWeb(mctx, aw.statText, textMaxW);
    const innerH = nameLines.length * 42 + titleLines.length * 36 + statLines.length * 32 + 16;
    const h = Math.max(154, innerH + 54);
    return { aw, nameLines, titleLines, statLines, h, accent: accents[idx % accents.length] };
  });

  const cardsH = cards.reduce((sum, c) => sum + c.h, 0) + Math.max(0, cards.length - 1) * cardGap;
  const totalHeight = Math.max(1080, headerHeight + 44 + cardsH + footerHeight);

  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = totalHeight;
  const ctx = canvas.getContext("2d");

  // 1. Background gradient
  const bg = ctx.createLinearGradient(0, 0, width, totalHeight);
  bg.addColorStop(0, "#F7F5FF");
  bg.addColorStop(0.55, "#F1EDFF");
  bg.addColorStop(1, "#FFFDF7");
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, width, totalHeight);

  // 2. Header Banner
  const hdr = ctx.createLinearGradient(0, 0, width, headerHeight);
  hdr.addColorStop(0, "#4C1D95");
  hdr.addColorStop(0.55, "#6D28D9");
  hdr.addColorStop(1, "#7C3AED");
  drawRoundedRectWeb(ctx, 0, -40, width, headerHeight + 40, 48);
  ctx.fillStyle = hdr;
  ctx.fill();

  // Decorative circles
  ctx.fillStyle = "rgba(255,255,255,0.14)";
  ctx.beginPath();
  ctx.arc(width - 90, 72, 145, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = "rgba(245,183,39,0.2)";
  ctx.beginPath();
  ctx.arc(110, headerHeight - 32, 105, 0, Math.PI * 2);
  ctx.fill();

  // Top gold pill
  const badgeTxt = "D'SAKU GURU  •  APRESIASI PENGGUNA";
  ctx.font = "800 23px system-ui, -apple-system, Segoe UI, sans-serif";
  const badgeW = ctx.measureText(badgeTxt).width + 64;
  drawRoundedRectWeb(ctx, (width - badgeW) / 2, 46, badgeW, 52, 26);
  ctx.fillStyle = "#F5C443";
  ctx.fill();
  ctx.fillStyle = "#3B1676";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.fillText(badgeTxt, width / 2, 72);

  // Main Title
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "900 50px system-ui, -apple-system, Segoe UI, sans-serif";
  ctx.fillText("🏆 GELAR GURU TERAKTIF", width / 2, 168);

  // School & Period
  ctx.fillStyle = "#EDE9FE";
  ctx.font = "600 29px system-ui, -apple-system, Segoe UI, sans-serif";
  ctx.fillText(`${safeSchool}  •  ${monthLabel}`, width / 2, 232);

  ctx.fillStyle = "#FDE68A";
  ctx.font = "italic 600 24px system-ui, -apple-system, Segoe UI, sans-serif";
  ctx.fillText("Julukan seru otomatis berdasarkan keaktifan guru di aplikasi", width / 2, 282);

  // 3. Award cards
  let y = headerHeight + 36;
  ctx.textBaseline = "alphabetic";
  for (const c of cards) {
    // Shadow
    drawRoundedRectWeb(ctx, sidePad, y + 8, width - sidePad * 2, c.h, 30);
    ctx.fillStyle = "rgba(76, 29, 149, 0.09)";
    ctx.fill();

    // Card surface
    drawRoundedRectWeb(ctx, sidePad, y, width - sidePad * 2, c.h, 30);
    ctx.fillStyle = "#FFFFFF";
    ctx.fill();
    ctx.strokeStyle = "#E5DFF7";
    ctx.lineWidth = 2.5;
    ctx.stroke();

    // Left accent stripe
    drawRoundedRectWeb(ctx, sidePad + 12, y + 20, 12, c.h - 40, 6);
    ctx.fillStyle = c.accent;
    ctx.fill();

    // Emoji badge
    const cx = sidePad + 88;
    const cy = y + c.h / 2;
    ctx.fillStyle = `${c.accent}22`;
    ctx.beginPath();
    ctx.arc(cx, cy, 44, 0, Math.PI * 2);
    ctx.fill();
    ctx.font = "46px system-ui, Apple Color Emoji, Segoe UI Emoji, sans-serif";
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    ctx.fillText(c.aw.emoji || "🏆", cx, cy + 2);

    // Texts
    const tx = sidePad + 154;
    const totalTxtH = c.nameLines.length * 42 + c.titleLines.length * 36 + c.statLines.length * 32 + 8;
    let ty = cy - totalTxtH / 2 + 30;
    ctx.textAlign = "left";
    ctx.textBaseline = "alphabetic";

    ctx.fillStyle = "#1D2440";
    ctx.font = "800 34px system-ui, -apple-system, Segoe UI, sans-serif";
    for (const line of c.nameLines) {
      ctx.fillText(line, tx, ty);
      ty += 42;
    }

    ctx.fillStyle = c.accent;
    ctx.font = "700 28px system-ui, -apple-system, Segoe UI, sans-serif";
    for (const line of c.titleLines) {
      ctx.fillText(line, tx, ty);
      ty += 36;
    }

    ctx.fillStyle = "#64748B";
    ctx.font = "600 24px system-ui, -apple-system, Segoe UI, sans-serif";
    ty += 4;
    for (const line of c.statLines) {
      ctx.fillText(line, tx, ty);
      ty += 32;
    }

    y += c.h + cardGap;
  }

  // 4. Footer
  const footerTop = y + 14;
  ctx.strokeStyle = "#DDD6FE";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(sidePad + 60, footerTop);
  ctx.lineTo(width - sidePad - 60, footerTop);
  ctx.stroke();

  ctx.textAlign = "center";
  ctx.fillStyle = "#4C1D95";
  ctx.font = "800 28px system-ui, -apple-system, Segoe UI, sans-serif";
  ctx.fillText("Terima kasih atas semangat & dedikasi Bapak/Ibu Guru! 🎉", width / 2, footerTop + 56);

  ctx.fillStyle = "#64748B";
  ctx.font = "600 23px system-ui, -apple-system, Segoe UI, sans-serif";
  ctx.fillText("Dicetak otomatis dari Aplikasi D'SAKU GURU", width / 2, footerTop + 98);

  return canvas.toDataURL("image/png");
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

  const androidPolicyRow = state.appSettings.find((s) => s.key === "ai_quota_policy");
  let policyQuota = null;
  if (androidPolicyRow?.value) {
    try {
      const p = JSON.parse(androidPolicyRow.value);
      if (Number(p?.defaultDailyLimit) > 0) policyQuota = String(p.defaultDailyLimit);
    } catch { /* ignore */ }
  }
  const quotaSetting = state.appSettings.find((s) => s.key === "daily_ai_quota_per_teacher");
  const currentQuota = policyQuota || quotaSetting?.value || "2";
  const aiCfg = getAiConfig(state);
  const apkCfg = resolveAndroidApkConfig(state.appSettings);
  const pendingCount = state.allUsers.filter((u) => u.status_code === "PENDING").length;
  const approvedCount = state.allUsers.filter((u) => u.status_code === "APPROVED").length;
  const pendingUpgradeCount = getUpgradeRequestsFromState(state).filter((r) => r.status === "PENDING").length;

  return `
    <div class="stack">
      <div class="row-between">
        <div class="subtab-bar">
          <button class="subtab-btn ${tab === "accounts" ? "active" : ""}" data-admin-utab="accounts">🛡 Akun & Kuota AI (${state.allUsers.length})</button>
          <button class="subtab-btn ${tab === "upgrade" ? "active" : ""}" data-admin-utab="upgrade">💳 Upgrade BRI/QRIS${pendingUpgradeCount > 0 ? ` (${pendingUpgradeCount})` : ""}</button>
          <button class="subtab-btn ${tab === "logs" ? "active" : ""}" data-admin-utab="logs">📈 Log Aktivitas Guru (${state.activityLogs.length})</button>
        </div>
        <div class="toolbar-group">
          <span class="pill pill-green">Aktif: ${approvedCount}</span>
          ${pendingCount > 0 ? `<span class="pill pill-amber">Menunggu: ${pendingCount}</span>` : ""}
          ${pendingUpgradeCount > 0 ? `<span class="pill pill-amber">Upgrade: ${pendingUpgradeCount}</span>` : ""}
        </div>
      </div>

      ${tab === "upgrade" ? renderAdminUpgradeTabHtml(state) : tab === "accounts" ? `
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
              ${aiCfg.source === "deploy" ? "● Aktif (GitHub Secrets)" : aiCfg.source === "cloud" ? "● Aktif (Cloud • Semua Guru)" : aiCfg.source === "browser" ? "● Aktif (Perangkat Admin)" : "⚠ Belum Diatur"}
            </span>
            <button class="btn btn-outline" id="btn-admin-open-ai-cfg">⚙ Atur Kunci API</button>
          </div>
        </div>

        <div class="card row-between">
          <div style="min-width:0;">
            <strong>📲 Link Update Aplikasi Android (Google Drive)</strong>
            <div class="muted">File aktif: <strong>${esc(apkCfg.fileName)}</strong> • ID: <code>${esc(apkCfg.driveFileId)}</code></div>
          </div>
          <div class="toolbar-group">
            <span class="pill pill-green">● ${esc(apkCfg.versionLabel)}</span>
            <button class="btn btn-outline" id="btn-admin-open-apk-cfg">🔗 Atur Link Update</button>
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
                const roleInfo = resolveAdminUserRoleMetaWeb(u, state.appSettings);
                return `
                  <tr>
                    <td><strong>${esc(u.full_name)}</strong><div class="muted">${esc(u.school_name || "-")} • ${esc(roleInfo.effJenjang)}</div></td>
                    <td>
                      <div>${esc(u.email)}</div>
                      <div class="muted" style="font-size:11px;">🔒 Sandi terenkripsi (PBKDF2)</div>
                    </td>
                    <td>
                      <div style="display:flex;flex-direction:column;gap:4px;align-items:flex-start;">
                        <span class="pill ${roleInfo.opt.pillClass}">${esc(roleInfo.opt.shortLabel)}</span>
                        ${roleInfo.opt.code === "GURU_MAPEL" && roleInfo.subjects.length
                          ? `<div class="muted" style="font-size:11px;line-height:1.3;">${esc(roleInfo.subjects.join(", "))}</div>`
                          : roleInfo.opt.code === "GURU_KELAS" && roleInfo.effJenjang === "SD"
                          ? `<div class="muted" style="font-size:11px;">Non-Agama &amp; Non-PJOK</div>`
                          : ""}
                      </div>
                    </td>
                    <td><span class="pill ${badge}">${esc(u.status_code)}</span></td>
                    <td>
                      <div class="toolbar-group">
                        ${!isSelf ? `<button class="btn btn-outline btn-sm" data-u-edit-role="${esc(u.id)}">Ubah Peran</button>` : ""}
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
        const { spotlightAwards, userLabelMap } = computeFunUserAwardsWeb(state.activityLogs, state.allUsers);
        return `
        ${spotlightAwards.length > 0 ? `
          <div class="card">
            <div class="row-between" style="margin-bottom:12px;gap:10px;flex-wrap:wrap;">
              <div>
                <h3 style="margin:0;font-size:16px;font-weight:900;">🏆 Gelar Lucu Pengguna Teraktif</h3>
                <div class="muted">Khusus guru pengguna aplikasi (akun Admin tidak diikutkan).</div>
              </div>
              <button type="button" class="btn btn-primary btn-sm" id="btn-admin-export-awards-poster">🖼️ Cetak Poster PNG (Share WA)</button>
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

  if (state.adminUsersTab === "upgrade") {
    bindAdminUpgradeTabEvents(state, actions);
  }

  document.getElementById("admin-user-search")?.addEventListener("input", (e) => {
    state.userSearch = e.target.value;
    actions.render();
  });

  document.getElementById("btn-admin-export-awards-poster")?.addEventListener("click", () => {
    const { spotlightAwards } = computeFunUserAwardsWeb(state.activityLogs, state.allUsers);
    if (!spotlightAwards.length) {
      showToast("Belum ada data gelar guru untuk dicetak.", "error");
      return;
    }
    const schoolName = (state.allUsers || []).find((u) => u.school_name)?.school_name || state.user?.school_name || "D'SAKU GURU";
    const dataUrl = renderAwardsPosterDataUrlWeb(spotlightAwards, schoolName);
    const fileName = `Poster-Gelar-Guru-${new Date().toISOString().slice(0, 10)}.png`;

    const triggerDownload = () => {
      const a = document.createElement("a");
      a.href = dataUrl;
      a.download = fileName;
      document.body.appendChild(a);
      a.click();
      a.remove();
      showToast("Poster PNG berhasil diunduh! Siap dikirim ke Grup WA.", "success");
    };

    openModal({
      title: "🖼️ Poster PNG Gelar Guru Teraktif",
      bodyHtml: `
        <div class="stack" style="gap:10px;align-items:center;">
          <div class="muted" style="width:100%;">Pratinjau poster PNG siap unduh &amp; dibagikan langsung ke Grup WhatsApp sekolah.</div>
          <img src="${dataUrl}" alt="Poster Gelar Guru Teraktif" style="width:100%;max-height:62vh;object-fit:contain;border-radius:16px;border:1px solid var(--border);box-shadow:var(--shadow-neu-sm);" />
        </div>
      `,
      footerHtml: `
        <button type="button" class="btn btn-outline" id="poster-close-btn">Tutup</button>
        <button type="button" class="btn btn-success" id="poster-share-btn">📤 Share ke WA</button>
        <button type="button" class="btn btn-primary" id="poster-download-btn">⬇ Unduh PNG</button>
      `,
      onMount: ({ close }) => {
        document.getElementById("poster-close-btn")?.addEventListener("click", close);
        document.getElementById("poster-download-btn")?.addEventListener("click", triggerDownload);
        document.getElementById("poster-share-btn")?.addEventListener("click", async () => {
          const caption = `🏆 Apresiasi Gelar Guru Teraktif ${schoolName} — D'SAKU GURU! Terima kasih atas dedikasi Bapak/Ibu Guru! 🎉`;
          try {
            const resp = await fetch(dataUrl);
            const blob = await resp.blob();
            const file = new File([blob], fileName, { type: "image/png" });
            if (navigator.canShare && navigator.canShare({ files: [file] })) {
              await navigator.share({ title: "Gelar Guru Teraktif D'SAKU GURU", text: caption, files: [file] });
              return;
            }
          } catch (err) {
            if (err && err.name === "AbortError") return;
          }
          triggerDownload();
          await copyText(caption);
          showToast("Poster diunduh & caption disalin! Lampirkan file PNG di Grup WA.", "success");
        });
      }
    });
  });

  document.getElementById("btn-admin-open-ai-cfg")?.addEventListener("click", () => {
    if (state.user?.role_code === "ADMIN") {
      openAiConfigModal(state, () => actions.render());
    }
  });

  document.getElementById("btn-admin-open-apk-cfg")?.addEventListener("click", () => {
    if (state.user?.role_code !== "ADMIN") return;
    const current = resolveAndroidApkConfig(state.appSettings);
    openModal({
      title: "📲 Link Update Aplikasi Android (Google Drive)",
      bodyHtml: `
        <form id="admin-apk-update-form" class="stack" style="gap:12px;">
          <div class="card-soft" style="padding:10px 12px;font-size:12.5px;">
            Tempel <strong>File ID</strong> atau <strong>tautan share Google Drive</strong> file APK terbaru. Perubahan langsung tersinkron ke tombol <strong>Unduh Versi Android</strong> di Web dan menu Pembaruan Aplikasi di HP guru.
          </div>
          <div class="field" style="margin:0;">
            <label>File ID atau Link Google Drive APK</label>
            <input class="input" id="apk-drive-input" required value="${esc(current.driveFileId)}" placeholder="Contoh: 1hkDcjOREuT0JoandIRH10N27Xhupeb16 atau https://drive.google.com/file/d/..." />
            <div class="muted" id="apk-drive-preview" style="font-size:12px;margin-top:4px;word-break:break-all;"></div>
          </div>
          <div class="field" style="margin:0;">
            <label>Label Versi APK</label>
            <input class="input" id="apk-version-input" value="${esc(current.versionLabel)}" placeholder="Contoh: v1.0.75" />
            <div class="muted" id="apk-filename-preview" style="font-size:12px;margin-top:4px;"></div>
          </div>
          <div class="field" style="margin:0;">
            <label>Catatan Rilis Singkat (Opsional)</label>
            <textarea class="textarea" id="apk-notes-input" rows="2" placeholder="Contoh: Tambah jenjang SMK & perbaikan unduh Word">${esc(current.releaseNotes || "")}</textarea>
          </div>
        </form>
      `,
      footerHtml: `
        <button type="button" class="btn btn-outline" id="apk-copy-link">📋 Salin Link</button>
        <button type="button" class="btn btn-outline" id="apk-test-link">↗ Tes Unduh</button>
        <button type="submit" form="admin-apk-update-form" class="btn btn-primary" id="apk-save-btn">Simpan &amp; Sinkron Cloud</button>
      `,
      onMount: ({ close }) => {
        const inp = document.getElementById("apk-drive-input");
        const verInp = document.getElementById("apk-version-input");
        const prev = document.getElementById("apk-drive-preview");
        const fnamePrev = document.getElementById("apk-filename-preview");
        const saveBtn = document.getElementById("apk-save-btn");

        const refreshPreview = () => {
          const id = extractGoogleDriveFileId(inp?.value || "");
          if (id) {
            const url = buildDriveApkDownloadUrl(id);
            if (prev) prev.innerHTML = `<span style="color:var(--success,#16A34A);font-weight:700;">✅ ID terdeteksi: ${esc(id)}</span><br/>${esc(url)}`;
            if (saveBtn) saveBtn.disabled = false;
          } else {
            if (prev) prev.innerHTML = `<span style="color:var(--danger,#DC2626);font-weight:700;">⚠ File ID atau link Google Drive tidak valid.</span>`;
            if (saveBtn) saveBtn.disabled = true;
          }
          if (fnamePrev) fnamePrev.textContent = `Nama file unduhan: ${buildDriveApkFileName(verInp?.value || "")}`;
        };
        inp?.addEventListener("input", refreshPreview);
        verInp?.addEventListener("input", refreshPreview);
        refreshPreview();

        document.getElementById("apk-copy-link")?.addEventListener("click", async () => {
          const id = extractGoogleDriveFileId(inp?.value || "");
          if (!id) return showToast("Masukkan File ID / link Google Drive yang valid dulu.", "error");
          await copyText(buildDriveApkDownloadUrl(id));
          showToast("Link unduhan langsung berhasil disalin.", "success");
        });

        document.getElementById("apk-test-link")?.addEventListener("click", () => {
          const id = extractGoogleDriveFileId(inp?.value || "");
          if (!id) return showToast("Masukkan File ID / link Google Drive yang valid dulu.", "error");
          window.open(buildDriveApkDownloadUrl(id), "_blank", "noopener,noreferrer");
        });

        document.getElementById("admin-apk-update-form")?.addEventListener("submit", async (e) => {
          e.preventDefault();
          const cleanId = extractGoogleDriveFileId(inp?.value || "");
          if (!cleanId) {
            showToast("File ID atau tautan Google Drive tidak valid.", "error");
            return;
          }
          const cleanVersion = String(verInp?.value || "").trim().replace(/[^A-Za-z0-9._-]/g, "") || "v1.0.74";
          const cleanNotes = String(document.getElementById("apk-notes-input")?.value || "").trim().slice(0, 500);
          const payload = {
            driveFileId: cleanId,
            versionLabel: cleanVersion,
            releaseNotes: cleanNotes,
            updatedBy: state.user?.full_name || "Admin",
            updatedAtMs: Date.now()
          };
          if (saveBtn) {
            saveBtn.disabled = true;
            saveBtn.textContent = "Menyimpan...";
          }
          try {
            const row = {
              key: ANDROID_UPDATE_SETTINGS_KEY,
              value: JSON.stringify(payload),
              updated_by: payload.updatedBy,
              updated_at_ms: payload.updatedAtMs
            };
            await sb.upsert("dsaku_app_settings", row, "key");
            const idx = state.appSettings.findIndex((s) => s.key === ANDROID_UPDATE_SETTINGS_KEY);
            if (idx >= 0) state.appSettings[idx] = row;
            else state.appSettings.push(row);
            saveCachedAndroidApkConfig(payload);
            close();
            showToast(`Link update ${buildDriveApkFileName(cleanVersion)} berhasil disinkronkan ke Cloud!`, "success");
            actions.render();
          } catch (err) {
            showToast(`Gagal menyimpan link update: ${err.message}`, "error");
            if (saveBtn) {
              saveBtn.disabled = false;
              saveBtn.textContent = "Simpan & Sinkron Cloud";
            }
          }
        });
      }
    });
  });

  document.getElementById("btn-save-quota")?.addEventListener("click", async () => {
    const val = Math.max(1, Math.min(100, parseInt(document.getElementById("admin-quota-input")?.value, 10) || 2));
    try {
      const existingRow = state.appSettings.find((s) => s.key === "ai_quota_policy");
      let policy = { defaultDailyLimit: val, adminExempt: true, perUserLimits: {} };
      if (existingRow?.value) {
        try {
          const parsed = JSON.parse(existingRow.value);
          if (parsed && typeof parsed === "object") policy = { ...policy, ...parsed };
        } catch { /* ignore */ }
      }
      policy.defaultDailyLimit = val;
      policy.updatedBy = state.user.full_name;
      policy.updatedAtMs = Date.now();
      await sb.upsert("dsaku_app_settings", {
        key: "ai_quota_policy",
        value: JSON.stringify(policy),
        updated_by: state.user.full_name,
        updated_at_ms: Date.now()
      }, "key");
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

  document.querySelectorAll("[data-u-edit-role]").forEach((btn) => {
    btn.addEventListener("click", () => {
      if (state.user?.role_code !== "ADMIN") return;
      const targetId = btn.dataset.uEditRole;
      const target = state.allUsers.find((u) => u.id === targetId);
      if (!target || target.id === state.user.id) return;

      const roleInfo = resolveAdminUserRoleMetaWeb(target, state.appSettings);
      const effJenjang = roleInfo.effJenjang;
      const allowedKelas = allowedSubjectsForRoleWeb("GURU_KELAS", effJenjang);
      const allowedMapel = allowedSubjectsForRoleWeb("GURU_MAPEL", effJenjang);
      let chosenRoleCode = roleInfo.opt.code;
      let chosenMapelSubjects = sanitizeSubjectsForRoleWeb("GURU_MAPEL", effJenjang, roleInfo.subjects);

      const renderRoleModalContent = (container, saveBtn) => {
        container.querySelectorAll("[data-pick-role]").forEach((card) => {
          const active = card.dataset.pickRole === chosenRoleCode;
          card.style.borderColor = active ? "var(--primary)" : "var(--border)";
          card.style.background = active ? "rgba(108, 71, 255, 0.08)" : "var(--surface)";
          const radio = card.querySelector("input[type='radio']");
          if (radio) radio.checked = active;
        });

        const detailBox = container.querySelector("#admin-role-subject-panel");
        if (!detailBox) return;
        if (chosenRoleCode === "GURU_MAPEL") {
          detailBox.innerHTML = `
            <div class="card-soft" style="border:1px solid rgba(108,71,255,0.25);background:rgba(108,71,255,0.05);">
              <div style="font-size:12.5px;font-weight:800;margin-bottom:8px;">Pilih Mata Pelajaran (${esc(jenjangDisplayLabel(effJenjang))}):</div>
              <div style="display:flex;flex-wrap:wrap;gap:8px;">
                ${allowedMapel.map((subj) => {
                  const checked = chosenMapelSubjects.some((s) => s.toLowerCase() === subj.toLowerCase());
                  return `
                    <label style="display:inline-flex;align-items:center;gap:6px;padding:7px 11px;border-radius:999px;border:1px solid ${checked ? "var(--primary)" : "var(--border)"};background:${checked ? "rgba(108,71,255,0.14)" : "var(--surface)"};cursor:pointer;font-size:12.5px;font-weight:${checked ? "700" : "500"};">
                      <input type="checkbox" data-pick-mapel="${esc(subj)}" ${checked ? "checked" : ""} />
                      <span>${esc(subj)}</span>
                    </label>
                  `;
                }).join("")}
              </div>
              ${chosenMapelSubjects.length === 0
                ? `<div style="color:#dc2626;font-size:12px;margin-top:8px;font-weight:600;">Pilih minimal 1 mata pelajaran sebelum menyimpan.</div>`
                : ""}
            </div>
          `;
          detailBox.querySelectorAll("[data-pick-mapel]").forEach((chk) => {
            chk.addEventListener("change", () => {
              const subj = chk.dataset.pickMapel;
              if (chk.checked) {
                if (!chosenMapelSubjects.some((s) => s.toLowerCase() === subj.toLowerCase())) {
                  chosenMapelSubjects = [...chosenMapelSubjects, subj];
                }
              } else {
                chosenMapelSubjects = chosenMapelSubjects.filter((s) => s.toLowerCase() !== subj.toLowerCase());
              }
              renderRoleModalContent(container, saveBtn);
            });
          });
        } else if (chosenRoleCode === "GURU_KELAS") {
          detailBox.innerHTML = `
            <div class="card-soft" style="border:1px solid rgba(16,185,129,0.28);background:rgba(16,185,129,0.06);">
              <div style="font-size:12.5px;font-weight:800;color:#047857;margin-bottom:4px;">
                ${effJenjang === "SD"
                  ? "Otomatis seluruh mata pelajaran kelas SD kecuali Pendidikan Agama &amp; PJOK:"
                  : `Otomatis seluruh mata pelajaran ${esc(jenjangDisplayLabel(effJenjang))}:`}
              </div>
              <div style="font-size:12.5px;line-height:1.5;color:var(--text-muted);">${esc(allowedKelas.join(", "))}</div>
            </div>
          `;
        } else {
          detailBox.innerHTML = "";
        }

        if (saveBtn) {
          saveBtn.disabled = chosenRoleCode === "GURU_MAPEL" && chosenMapelSubjects.length === 0;
        }
      };

      openModal({
        title: `Ubah Peran: ${target.full_name}`,
        bodyHtml: `
          <div id="admin-role-modal-body" class="stack" style="gap:10px;">
            <div class="muted" style="font-size:12.5px;">
              ${esc(target.school_name || "-")} • <strong>${esc(jenjangDisplayLabel(effJenjang))}</strong>
            </div>
            <div class="stack" style="gap:8px;">
              ${ADMIN_ROLE_OPTIONS.map((opt) => `
                <label data-pick-role="${opt.code}" style="display:flex;align-items:center;gap:10px;padding:10px 12px;border-radius:12px;border:1.5px solid var(--border);cursor:pointer;transition:all 0.15s;">
                  <input type="radio" name="admin-role-opt" value="${opt.code}" ${chosenRoleCode === opt.code ? "checked" : ""} />
                  <div>
                    <div style="font-size:13.5px;font-weight:700;">${esc(opt.label)}</div>
                    <div class="muted" style="font-size:11.5px;">
                      ${opt.code === "GURU_KELAS"
                        ? (effJenjang === "SD" ? "Otomatis semua mapel SD kecuali Pendidikan Agama & PJOK" : `Wali / guru kelas (${jenjangDisplayLabel(effJenjang)})`)
                        : opt.code === "GURU_MAPEL"
                        ? "Pilih mata pelajaran yang diampu guru ini"
                        : opt.code === "GURU_BK"
                        ? "Layanan Bimbingan & Konseling"
                        : opt.code === "KEPALA_SEKOLAH"
                        ? "Monitoring sekolah, SK, & Surat Dinas"
                        : "Akses penuh pengelola sistem"}
                    </div>
                  </div>
                </label>
              `).join("")}
            </div>
            <div id="admin-role-subject-panel"></div>
          </div>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="admin-role-cancel-btn">Batal</button>
          <button type="button" class="btn btn-primary" id="admin-role-save-btn">Simpan Peran</button>
        `,
        onMount: ({ close }) => {
          const container = document.getElementById("admin-role-modal-body");
          const saveBtn = document.getElementById("admin-role-save-btn");
          document.getElementById("admin-role-cancel-btn")?.addEventListener("click", close);

          container.querySelectorAll("[data-pick-role]").forEach((card) => {
            card.addEventListener("click", () => {
              chosenRoleCode = card.dataset.pickRole;
              renderRoleModalContent(container, saveBtn);
            });
          });
          renderRoleModalContent(container, saveBtn);

          saveBtn?.addEventListener("click", async () => {
            const opt = ADMIN_ROLE_OPTIONS.find((o) => o.code === chosenRoleCode);
            if (!opt) return;
            if (chosenRoleCode === "GURU_MAPEL" && chosenMapelSubjects.length === 0) {
              showToast("Pilih minimal 1 mata pelajaran untuk Guru Mata Pelajaran.", "error");
              return;
            }
            const nextRole = opt.roleCode;
            const newRoleType = nextRole === "ADMIN" ? "" : opt.code;
            const finalSubjects = chosenRoleCode === "GURU_KELAS"
              ? allowedKelas
              : chosenRoleCode === "GURU_MAPEL"
              ? sanitizeSubjectsForRoleWeb("GURU_MAPEL", effJenjang, chosenMapelSubjects)
              : chosenRoleCode === "GURU_BK"
              ? [SUBJECT_BK]
              : [];
            const isGuruKelasSd = chosenRoleCode === "GURU_KELAS" && effJenjang === "SD";
            const summary = nextRole === "ADMIN"
              ? "Administrator"
              : nextRole === "KEPALA_SEKOLAH"
              ? "Kepala Sekolah"
              : nextRole === "GURU_BK"
              ? SUBJECT_BK
              : chosenRoleCode === "GURU_MAPEL"
              ? `Guru Mapel • ${finalSubjects.join(", ")}`
              : isGuruKelasSd
              ? "Guru Kelas SD (Tematik & Mapel Umum)"
              : "Guru Kelas";

            saveBtn.disabled = true;
            saveBtn.textContent = "Menyimpan...";
            try {
              await sb.patchEq("dsaku_users", "id", targetId, { role_code: nextRole });
              const nowMs = Date.now();
              for (const metaKey of [`profile_meta_${targetId}`, `school_npsn_user_${targetId}`]) {
                try {
                  const rows = await sb.select("dsaku_app_settings", { key: `eq.${metaKey}`, limit: "1" });
                  const raw = rows?.[0]?.value;
                  const parsed = safeParseJsonObj(raw) || { userId: targetId };
                  if (metaKey.startsWith("school_npsn_user_")) {
                    parsed.userId = parsed.userId || targetId;
                    parsed.roleCode = nextRole;
                    parsed.selectedSubjects = finalSubjects;
                    parsed.subjectsSummary = summary.slice(0, 120);
                  } else {
                    parsed.mataPelajaranDiampu = finalSubjects;
                    parsed.selectedSubjects = finalSubjects;
                  }
                  parsed.teacherRoleType = newRoleType;
                  parsed.isGuruKelasSd = isGuruKelasSd;
                  parsed.jenjangCode = parsed.jenjangCode || effJenjang;
                  parsed.roleConfirmedLocked = true;
                  parsed.roleConfirmedAtMs = Number(parsed.roleConfirmedAtMs || 0) || nowMs;
                  parsed.updatedAtMs = nowMs;
                  await sb.upsert("dsaku_app_settings", {
                    key: metaKey,
                    value: JSON.stringify(parsed),
                    updated_by: state.user.full_name,
                    updated_at_ms: nowMs
                  }, "key");
                } catch {
                  // Non-blocking metadata sync
                }
              }
              close();
              const msgLabel = chosenRoleCode === "GURU_MAPEL"
                ? `Guru Mata Pelajaran (${finalSubjects.join(", ")})`
                : chosenRoleCode === "GURU_KELAS" && effJenjang === "SD"
                ? "Guru Kelas SD"
                : opt.label;
              showToast(`Peran pengguna diubah menjadi ${msgLabel}.`, "success");
              await actions.refreshAll();
            } catch (err) {
              saveBtn.disabled = false;
              saveBtn.textContent = "Simpan Peran";
              showToast(err.message || "Gagal memperbarui peran.", "error");
            }
          });
        }
      });
    });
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
                `Kata sandi akun D'SAKU GURU Anda telah direset oleh Admin.`,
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
  if (s.startsWith("ADMIN_FEEDBACK:")) {
    const meta = s.slice(15).split("|").map((p) => p.trim()).filter(Boolean).join(" • ");
    return `<span class="pill pill-gold">💬 Masukan • ${esc(meta || "Pengguna")}</span>`;
  }
  if (s.startsWith("USER:")) {
    const parts = s.slice(5).split("|");
    const name = parts[1] || parts[0];
    return `<span class="pill pill-gold">👤 Khusus: ${esc(name)}</span>`;
  }
  return `<span class="pill pill-blue">🏫 ${esc(s)}</span>`;
}

const FEEDBACK_CAT_LABELS = {
  SARAN_FITUR: "Saran Fitur Baru",
  BUG_PERBAIKAN: "Laporan Bug / Kendala",
  TAMPILAN_UI: "Masukan Tampilan & UX",
  KONTEN_AI: "Pengembangan Asisten AI",
  MASUKAN_LAIN: "Masukan Lainnya"
};

export function renderAdminMessagesView(state) {
  const scope = state.adminMsgScope || "ALL";
  const selectedReplyUid = state.adminMsgTargetUserId || "";
  const prefillTitle = state.adminMsgPrefillTitle || "";
  const teachers = state.allUsers.filter((u) => u.id !== state.user.id);
  const incomingFeedback = (state.announcements || [])
    .filter((a) => String(a.school_name || "").trim().startsWith("ADMIN_FEEDBACK:"))
    .sort((a, b) => (b.created_at_ms || 0) - (a.created_at_ms || 0));
  const sentAnnouncements = (state.announcements || [])
    .filter((a) => !String(a.school_name || "").trim().startsWith("ADMIN_FEEDBACK:"));

  return `
    <div class="stack">
      <div class="card">
        <h3 style="margin:0 0 12px;font-weight:900;">📢 Kirim Pesan / Pengumuman ke Guru</h3>
        <form id="admin-msg-form" class="stack" style="gap:10px;">
          <div class="grid-2">
            <div class="field" style="margin:0;"><label>Judul Pesan</label><input class="input" name="title" required value="${esc(prefillTitle)}" placeholder="cth: Rapat Dewan Guru Jumat" /></div>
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
                    : teachers.map((t) => `<option value="${esc(t.id)}|${esc(t.full_name)}" ${selectedReplyUid === t.id ? "selected" : ""}>${esc(t.full_name)} (${esc(t.school_name || t.email)})</option>`).join("")}
                </select>
              </div>
            ` : `<div></div>`}
          </div>

          <div class="field" style="margin:0;"><label>Isi Pesan</label><textarea class="textarea" name="message" required placeholder="Tulis informasi untuk guru..."></textarea></div>
          <div class="row-between">
            <label style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:700;">
              <input type="checkbox" name="pinned" ${prefillTitle ? "" : "checked"} /> Sematkan di bagian atas (Pin)
            </label>
            <button type="submit" class="btn btn-primary">📨 Kirim Pesan Sekarang</button>
          </div>
        </form>
      </div>

      <div class="card">
        <div class="row-between" style="margin-bottom:12px;">
          <h3 style="margin:0;font-weight:900;">📥 Saran &amp; Masukan Masuk (${incomingFeedback.length})</h3>
          <span class="pill pill-gold">${incomingFeedback.length} Masuk</span>
        </div>
        ${incomingFeedback.length === 0
          ? `<div class="muted">Belum ada saran atau masukan masuk dari pengguna.</div>`
          : `<div class="stack" style="gap:10px;">
              ${incomingFeedback.map((fb) => `
                <div class="card-soft" style="display:flex;justify-content:space-between;gap:12px;align-items:flex-start;flex-wrap:wrap;">
                  <div style="min-width:0;flex:1;">
                    <div style="display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin-bottom:4px;">
                      <strong>${esc(fb.title)}</strong>
                      <span class="pill pill-primary">${esc(FEEDBACK_CAT_LABELS[fb.category_code] || fb.category_code || "Masukan")}</span>
                      ${formatRecipientBadge(fb.school_name)}
                    </div>
                    <div class="muted" style="white-space:pre-line;">${esc(fb.message)}</div>
                    <div class="muted" style="font-size:11.5px;margin-top:5px;">Dari <strong>${esc(fb.author_name)}</strong> • ${esc(formatShortDate(fb.created_at_ms))}</div>
                  </div>
                  <div style="display:flex;gap:6px;flex-shrink:0;">
                    <button type="button" class="btn btn-outline btn-sm" data-reply-uid="${esc(fb.author_user_id)}" data-reply-title="${esc(fb.title)}">↩ Balas</button>
                    <button type="button" class="btn btn-danger btn-sm" data-del-msg="${esc(fb.id)}">Hapus</button>
                  </div>
                </div>
              `).join("")}
            </div>`
        }
      </div>

      <div class="card">
        <h3 style="margin:0 0 12px;font-weight:900;">Riwayat Pesan Terkirim (${sentAnnouncements.length})</h3>
        ${sentAnnouncements.length === 0
          ? `<div class="muted">Belum ada pesan terkirim.</div>`
          : `<div class="stack" style="gap:10px;">
              ${sentAnnouncements.map((a) => `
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
    if (e.target.value !== "USER") {
      state.adminMsgTargetUserId = "";
      state.adminMsgPrefillTitle = "";
    }
    actions.render();
  });

  document.querySelectorAll("[data-reply-uid]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const rawTitle = String(btn.dataset.replyTitle || "").trim();
      state.adminMsgScope = "USER";
      state.adminMsgTargetUserId = btn.dataset.replyUid || "";
      state.adminMsgPrefillTitle = /^re:/i.test(rawTitle) ? rawTitle : `Re: ${rawTitle}`;
      actions.render();
      document.getElementById("admin-msg-form")?.scrollIntoView({ behavior: "smooth", block: "start" });
    });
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
      state.adminMsgTargetUserId = "";
      state.adminMsgPrefillTitle = "";
      showToast("Pesan berhasil dikirim!", "success");
      await actions.refreshAll();
    } catch (err) {
      showToast(err.message, "error");
    }
  });

  document.querySelectorAll("[data-del-msg]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Hapus pesan ini?")) return;
      try {
        await sb.deleteEq("dsaku_announcements", "id", btn.dataset.delMsg);
        showToast("Pesan dihapus.", "success");
        await actions.refreshAll();
      } catch (err) {
        showToast(err.message, "error");
      }
    });
  });
}
