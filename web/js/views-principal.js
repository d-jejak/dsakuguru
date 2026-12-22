import { esc, getLocalProfileExtras, normalizePhoneId, openModal, showToast, todayIso } from "./helpers.js";
import { sb } from "./supabase.js";

const DAY_LIST = [
  { order: 1, label: "Senin" },
  { order: 2, label: "Selasa" },
  { order: 3, label: "Rabu" },
  { order: 4, label: "Kamis" },
  { order: 5, label: "Jumat" },
  { order: 6, label: "Sabtu" }
];

const LEAVE_TYPE_LABEL = { IZIN: "Izin", SAKIT: "Sakit", DINAS_LUAR: "Dinas Luar" };
const LEAVE_STATUS_LABEL = { MENUNGGU: "Menunggu", DIKETAHUI: "Diketahui", DIGANTIKAN: "Sudah Inval" };

function getDefaultDayOrder() {
  const dow = new Date().getDay(); // 0=Sun..6=Sat
  return dow >= 1 && dow <= 6 ? dow : 1;
}

function getDayLabel(order) {
  return DAY_LIST.find((d) => d.order === Number(order))?.label || "Senin";
}

function parseMinutes(hhmm) {
  const clean = String(hhmm || "").trim().replace(".", ":");
  const parts = clean.split(":");
  if (parts.length < 2) return null;
  const h = Number(parts[0]);
  const m = Number(parts[1].slice(0, 2));
  if (!Number.isFinite(h) || !Number.isFinite(m) || h < 0 || h > 23 || m < 0 || m > 59) return null;
  return h * 60 + m;
}

function overlapsSlot(sA, eA, sB, eB) {
  const a1 = parseMinutes(sA);
  const b1 = parseMinutes(sB);
  if (a1 === null || b1 === null) return false;
  const a2 = parseMinutes(eA) ?? a1 + 45;
  const b2 = parseMinutes(eB) ?? b1 + 45;
  return a1 < b2 && b1 < a2;
}

const principalState = {
  npsn: "",
  members: [],
  leaves: [],
  notices: [],
  loading: false,
  error: "",
  search: "",
  tab: "ringkasan", // ringkasan | jadwal | kosong | izin | pengumuman | guru
  dayOrder: getDefaultDayOrder(),
  loadedForNpsn: ""
};

function normalizeNpsn(raw) {
  return String(raw || "").replace(/\D/g, "").slice(0, 8);
}

function isSafeHttpUrl(url) {
  return /^https?:\/\//i.test(String(url || "").trim());
}

function isTeacherRole(member) {
  return (
    String(member.roleCode || "").toUpperCase() !== "KEPALA_SEKOLAH" &&
    String(member.teacherRoleType || "").toUpperCase() !== "KEPALA_SEKOLAH"
  );
}

function resolvePortfolioUrl(pf, webBaseUrl) {
  if (!pf || !pf.isPublished) return "";
  const shortClean = String(pf.customShortUrl || "").trim();
  if (isSafeHttpUrl(shortClean)) return shortClean;
  const base = String(pf.webBaseUrlOverride || webBaseUrl || "").trim().replace(/\/+$/, "");
  const slug = String(pf.slug || "").trim().toLowerCase().replace(/[^a-z0-9-]/g, "");
  if (!base || !slug || !isSafeHttpUrl(base)) return "";
  return `${base}/#p/${slug}`;
}

function computeSchoolSnapshot(members, dayOrder, todayStr) {
  const teacherMembers = (Array.isArray(members) ? members : []).filter(isTeacherRole);
  const safeDay = Math.min(6, Math.max(1, Number(dayOrder) || getDefaultDayOrder()));

  const classMap = new Map();
  let ungroupedStudents = 0;

  for (const t of teacherMembers) {
    const clsArr = Array.isArray(t.classrooms) ? t.classrooms : [];
    if (clsArr.length === 0) {
      ungroupedStudents += Math.max(0, Number(t.studentsCount || 0));
    } else {
      for (const c of clsArr) {
        const name = String(c.name || "").trim();
        const key = name.toLowerCase();
        if (!key) continue;
        const existing = classMap.get(key) || {
          name,
          gradeLevel: String(c.gradeLevel || "").trim(),
          maxStudents: 0,
          teachers: new Set()
        };
        const count = Math.max(0, Number(c.studentsCount || 0));
        if (count > existing.maxStudents) existing.maxStudents = count;
        if (!existing.gradeLevel && c.gradeLevel) existing.gradeLevel = String(c.gradeLevel).trim();
        existing.teachers.add(t.fullName);
        classMap.set(key, existing);
      }
    }
  }

  const schedulesOnDay = [];
  const scheduledCountByClassKey = new Map();

  for (const t of teacherMembers) {
    for (const s of Array.isArray(t.schedules) ? t.schedules : []) {
      if (Number(s.dayOrder) !== safeDay) continue;
      const classroomName = String(s.classroomName || "").trim() || "Umum";
      const row = {
        teacherUserId: t.userId,
        teacherName: t.fullName,
        subject: String(s.subject || "").trim() || t.subjectsSummary || "Pembelajaran",
        classroomName,
        startTime: String(s.startTime || "").trim(),
        endTime: String(s.endTime || "").trim(),
        room: String(s.room || "").trim()
      };
      schedulesOnDay.push(row);
      const classKey = classroomName.toLowerCase();
      scheduledCountByClassKey.set(classKey, (scheduledCountByClassKey.get(classKey) || 0) + 1);
      if (!classMap.has(classKey) && classKey !== "umum") {
        classMap.set(classKey, {
          name: classroomName,
          gradeLevel: "",
          maxStudents: 0,
          teachers: new Set([t.fullName])
        });
      }
    }
  }

  schedulesOnDay.sort((a, b) => {
    const tA = a.startTime || "99:99";
    const tB = b.startTime || "99:99";
    if (tA !== tB) return tA.localeCompare(tB);
    return a.classroomName.toLowerCase().localeCompare(b.classroomName.toLowerCase());
  });

  const classroomsStatus = Array.from(classMap.entries())
    .map(([key, agg]) => {
      const count = scheduledCountByClassKey.get(key) || 0;
      return {
        name: agg.name,
        gradeLevel: agg.gradeLevel,
        studentsCount: agg.maxStudents,
        reportedBy: Array.from(agg.teachers),
        scheduleCountOnDay: count,
        isEmptyOnDay: count === 0
      };
    })
    .sort((a, b) => a.name.toLowerCase().localeCompare(b.name.toLowerCase()));

  const emptyClassroomsOnDay = classroomsStatus.filter((c) => c.isEmptyOnDay);
  const totalStudents = classroomsStatus.reduce((sum, c) => sum + c.studentsCount, 0) + ungroupedStudents;
  const totalClassrooms = Math.max(
    classroomsStatus.length,
    teacherMembers.reduce((sum, t) => sum + ((t.classrooms || []).length === 0 ? t.classroomsCount : 0), 0)
  );
  const todayJournalsCount = teacherMembers.reduce(
    (sum, t) => sum + (t.lastUpdatedDateIso === todayStr ? Number(t.todayJournalsCount || 0) : 0),
    0
  );
  const todayAttendanceCount = teacherMembers.reduce(
    (sum, t) => sum + (t.lastUpdatedDateIso === todayStr ? Number(t.todayAttendanceCount || 0) : 0),
    0
  );
  const todayAttendanceTotals = teacherMembers.reduce(
    (acc, t) => {
      if (t.lastUpdatedDateIso === todayStr && t.todayAttendanceSummary) {
        acc.hadir += Math.max(0, Number(t.todayAttendanceSummary.hadir || 0));
        acc.sakit += Math.max(0, Number(t.todayAttendanceSummary.sakit || 0));
        acc.izin += Math.max(0, Number(t.todayAttendanceSummary.izin || 0));
        acc.alpa += Math.max(0, Number(t.todayAttendanceSummary.alpa || 0));
      }
      return acc;
    },
    { hadir: 0, sakit: 0, izin: 0, alpa: 0 }
  );
  todayAttendanceTotals.total =
    todayAttendanceTotals.hadir +
    todayAttendanceTotals.sakit +
    todayAttendanceTotals.izin +
    todayAttendanceTotals.alpa;
  todayAttendanceTotals.presentPercent =
    todayAttendanceTotals.total > 0
      ? Math.round((todayAttendanceTotals.hadir * 100) / todayAttendanceTotals.total)
      : 0;

  const teachersWithoutJournalToday = teacherMembers.filter((t) => {
    const hasSchedToday = (t.schedules || []).some((s) => Number(s.dayOrder) === safeDay);
    return hasSchedToday && (t.lastUpdatedDateIso !== todayStr || Number(t.todayJournalsCount || 0) === 0);
  });

  return {
    totalTeachers: teacherMembers.length,
    totalStudents,
    totalClassrooms,
    totalDocuments: teacherMembers.reduce((sum, t) => sum + t.documentsCount, 0),
    totalJournals: teacherMembers.reduce((sum, t) => sum + t.journalsCount, 0),
    todayJournalsCount,
    todayAttendanceCount,
    todayAttendanceTotals,
    publishedPortfolios: teacherMembers.filter((t) => t.portfolioPublished).length,
    selectedDayOrder: safeDay,
    schedulesOnDay,
    classroomsStatus,
    emptyClassroomsOnDay,
    teachersWithoutJournalToday
  };
}

function findOngoingNeedCheck(snap, teacherMembers, leavesToday, todayStr) {
  if (snap.selectedDayOrder !== getDefaultDayOrder()) return [];
  const now = new Date();
  const nowMin = now.getHours() * 60 + now.getMinutes();
  const byId = new Map(teacherMembers.map((t) => [t.userId, t]));
  const leaveIds = new Set(leavesToday.map((l) => l.userId));
  return snap.schedulesOnDay.filter((row) => {
    const start = parseMinutes(row.startTime);
    if (start === null) return false;
    const end = parseMinutes(row.endTime) ?? start + 45;
    if (nowMin < start || nowMin > end) return false;
    const t = byId.get(row.teacherUserId);
    const logged = t && t.lastUpdatedDateIso === todayStr && (t.todayJournalsCount > 0 || t.todayAttendanceCount > 0);
    return !logged || leaveIds.has(row.teacherUserId);
  });
}

function findAvailableSubstitutes(teacherMembers, excludeUserId, dayOrder, startTime, endTime, leavesOnDate) {
  const onLeaveIds = new Set(leavesOnDate.map((l) => l.userId));
  return teacherMembers.filter((t) => {
    if (!isTeacherRole(t) || t.userId === excludeUserId || onLeaveIds.has(t.userId)) return false;
    return !(t.schedules || []).some(
      (s) => Number(s.dayOrder) === Number(dayOrder) && overlapsSlot(s.startTime, s.endTime, startTime, endTime)
    );
  });
}

async function fetchSchoolTeachers(npsn) {
  const cleanNpsn = normalizeNpsn(npsn);
  if (cleanNpsn.length !== 8) {
    principalState.members = [];
    principalState.leaves = [];
    principalState.notices = [];
    principalState.error = "";
    principalState.loadedForNpsn = "";
    return;
  }
  principalState.loading = true;
  principalState.error = "";
  try {
    const [npsnRows, pfRows, baseRows, leaveRows, noticeRows] = await Promise.all([
      sb.select("dsaku_app_settings", { key: "like.school_npsn_user_*", limit: 500 }),
      sb.select("dsaku_app_settings", { key: "like.portfolio_user_*", limit: 500 }),
      sb.select("dsaku_app_settings", { key: "eq.portfolio_web_base_url", limit: 1 }),
      sb.select("dsaku_app_settings", { key: `like.school_leave_${cleanNpsn}_*`, limit: 200 }).catch(() => []),
      sb.select("dsaku_app_settings", { key: `like.school_notice_${cleanNpsn}_*`, limit: 100 }).catch(() => [])
    ]);

    const webBaseUrl = Array.isArray(baseRows) && baseRows[0]?.value
      ? String(baseRows[0].value).trim()
      : `${window.location.origin}${window.location.pathname.replace(/\/[^/]*$/, "")}`;

    const matched = [];
    for (const row of Array.isArray(npsnRows) ? npsnRows : []) {
      try {
        const obj = JSON.parse(row.value || "{}");
        if (normalizeNpsn(obj.npsn) === cleanNpsn && obj.userId) matched.push(obj);
      } catch {
        // skip
      }
    }

    const pfMap = new Map();
    for (const row of Array.isArray(pfRows) ? pfRows : []) {
      try {
        const obj = JSON.parse(row.value || "{}");
        if (obj.userId) pfMap.set(obj.userId, obj);
      } catch {
        // skip
      }
    }

    principalState.members = matched
      .map((obj) => {
        const pf = pfMap.get(obj.userId);
        const classrooms = Array.isArray(obj.classrooms)
          ? obj.classrooms
              .filter((c) => c && String(c.name || "").trim())
              .map((c) => ({
                name: String(c.name).trim(),
                gradeLevel: String(c.gradeLevel || "").trim(),
                studentsCount: Math.max(0, Number(c.studentsCount || 0))
              }))
          : [];
        const schedules = Array.isArray(obj.schedules)
          ? obj.schedules
              .filter((s) => s && Number(s.dayOrder) >= 1 && Number(s.dayOrder) <= 6)
              .map((s) => ({
                dayOrder: Number(s.dayOrder),
                startTime: String(s.startTime || "").trim(),
                endTime: String(s.endTime || "").trim(),
                classroomName: String(s.classroomName || "").trim(),
                subject: String(s.subject || "").trim(),
                room: String(s.room || "").trim()
              }))
          : [];
        const studentsCount = Number.isFinite(Number(obj.studentsCount))
          ? Math.max(0, Number(obj.studentsCount))
          : classrooms.reduce((sum, c) => sum + c.studentsCount, 0);
        const attSum = obj.todayAttendanceSummary || {};
        return {
          userId: String(obj.userId),
          fullName: String(obj.fullName || "Guru"),
          nip: String(obj.nip || "-"),
          schoolName: String(obj.schoolName || ""),
          jenjangCode: String(obj.jenjangCode || "SD"),
          roleCode: String(obj.roleCode || "GURU"),
          teacherRoleType: String(obj.teacherRoleType || ""),
          whatsappNumber: String(obj.whatsappNumber || "").replace(/\D/g, "").slice(0, 15),
          subjectsSummary: String(obj.subjectsSummary || ""),
          portfolioPublished: Boolean(pf?.isPublished),
          portfolioUrl: resolvePortfolioUrl(pf, webBaseUrl),
          documentsCount: Math.max(Number(obj.documentsCount || 0), Number(pf?.documentsCount || 0)),
          classroomsCount: Math.max(Number(obj.classroomsCount || 0), classrooms.length, Number(pf?.classroomsCount || 0)),
          studentsCount,
          journalsCount: Math.max(Number(obj.journalsCount || 0), Number(pf?.journalsCount || 0)),
          todayJournalsCount: Math.max(0, Number(obj.todayJournalsCount || 0)),
          todayAttendanceCount: Math.max(0, Number(obj.todayAttendanceCount || 0)),
          todayAttendanceSummary: {
            hadir: Math.max(0, Number(attSum.hadir || 0)),
            sakit: Math.max(0, Number(attSum.sakit || 0)),
            izin: Math.max(0, Number(attSum.izin || 0)),
            alpa: Math.max(0, Number(attSum.alpa || 0))
          },
          lastUpdatedDateIso: String(obj.lastUpdatedDateIso || ""),
          classrooms,
          schedules
        };
      })
      .sort((a, b) => a.fullName.toLowerCase().localeCompare(b.fullName.toLowerCase()));

    principalState.leaves = (Array.isArray(leaveRows) ? leaveRows : [])
      .map((r) => {
        try {
          const o = JSON.parse(r.value || "{}");
          if (normalizeNpsn(o.npsn) !== cleanNpsn || !o.userId) return null;
          return o;
        } catch {
          return null;
        }
      })
      .filter(Boolean)
      .sort((a, b) => String(b.dateIso || "").localeCompare(String(a.dateIso || "")) || Number(b.updatedAtMs || 0) - Number(a.updatedAtMs || 0));

    principalState.notices = (Array.isArray(noticeRows) ? noticeRows : [])
      .map((r) => {
        try {
          const o = JSON.parse(r.value || "{}");
          if (normalizeNpsn(o.npsn) !== cleanNpsn || !o.id) return null;
          return o;
        } catch {
          return null;
        }
      })
      .filter(Boolean)
      .sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));

    principalState.loadedForNpsn = cleanNpsn;
  } catch (err) {
    principalState.error = err?.message || "Gagal memuat data operasional sekolah.";
  } finally {
    principalState.loading = false;
  }
}

export function getPrincipalOverviewSnapshot(npsn) {
  const cleanNpsn = normalizeNpsn(npsn);
  const hasValidNpsn = cleanNpsn.length === 8;
  const members = hasValidNpsn && principalState.loadedForNpsn === cleanNpsn ? principalState.members : [];
  const todayStr = todayIso();
  const snap = computeSchoolSnapshot(members, getDefaultDayOrder(), todayStr);
  const leavesTodayCount = hasValidNpsn && principalState.loadedForNpsn === cleanNpsn
    ? principalState.leaves.filter((l) => l.dateIso === todayStr).length
    : 0;
  return {
    npsn: cleanNpsn,
    hasValidNpsn,
    loading: principalState.loading,
    error: principalState.error,
    dayLabel: getDayLabel(snap.selectedDayOrder),
    totalTeachers: snap.totalTeachers,
    totalStudents: snap.totalStudents,
    todaySchedulesCount: snap.schedulesOnDay.length,
    emptyClassesCount: snap.emptyClassroomsOnDay.length,
    leavesTodayCount,
    emptyClassNames: snap.emptyClassroomsOnDay.slice(0, 5).map((c) => c.name),
    previewSchedules: snap.schedulesOnDay.slice(0, 3)
  };
}

export function ensurePrincipalStatsLoaded(npsn, onDone) {
  const cleanNpsn = normalizeNpsn(npsn);
  if (cleanNpsn.length !== 8) return;
  if (principalState.loadedForNpsn === cleanNpsn || principalState.loading) return;
  fetchSchoolTeachers(cleanNpsn).then(() => {
    if (typeof onDone === "function") onDone();
  });
}

export function renderPrincipalDashboardView(state) {
  const extras = getLocalProfileExtras(state.user.id);
  const cleanNpsn = normalizeNpsn(extras.npsn);
  principalState.npsn = cleanNpsn;
  const hasValidNpsn = cleanNpsn.length === 8;
  const todayStr = todayIso();
  const snap = computeSchoolSnapshot(principalState.members, principalState.dayOrder, todayStr);
  const dayLabel = getDayLabel(principalState.dayOrder);
  const teacherMembers = principalState.members.filter(isTeacherRole);
  const teacherById = new Map(teacherMembers.map((t) => [t.userId, t]));
  const leavesToday = principalState.leaves.filter((l) => l.dateIso === todayStr);
  const ongoingNeedCheck = findOngoingNeedCheck(snap, teacherMembers, leavesToday, todayStr);
  const q = (principalState.search || "").trim().toLowerCase();

  const filteredTeachers = teacherMembers.filter((t) => {
    if (!q) return true;
    const classNames = (t.classrooms || []).map((c) => c.name).join(" ");
    return `${t.fullName} ${t.nip} ${t.subjectsSummary} ${classNames}`.toLowerCase().includes(q);
  });

  const filteredSchedules = snap.schedulesOnDay.filter((row) => {
    if (!q) return true;
    return `${row.classroomName} ${row.teacherName} ${row.subject}`.toLowerCase().includes(q);
  });

  const groupedSchedules = new Map();
  for (const row of filteredSchedules) {
    if (!groupedSchedules.has(row.classroomName)) groupedSchedules.set(row.classroomName, []);
    groupedSchedules.get(row.classroomName).push(row);
  }
  const sortedClassGroups = Array.from(groupedSchedules.entries()).sort((a, b) =>
    a[0].toLowerCase().localeCompare(b[0].toLowerCase())
  );

  const att = snap.todayAttendanceTotals;

  return `
    <div class="stack">
      <div class="hero-card pf-hero-animated">
        <div class="row-between" style="position:relative;z-index:1;gap:14px;flex-wrap:wrap;">
          <div style="min-width:0;flex:1;">
            <span class="pill" style="background:rgba(255,255,255,0.22);color:#fff;">
              ${hasValidNpsn ? `🏫 NPSN: ${esc(cleanNpsn)} • Ruang Sekolah Terisolasi` : "⚠ NPSN Belum Diisi"}
            </span>
            <h2 style="margin:8px 0 4px;font-size:21px;font-weight:900;">${esc(state.user.school_name || "Monitoring Sekolah")}</h2>
            <p style="margin:0;">Total guru, siswa, jadwal mengajar, izin &amp; inval, pengumuman internal &amp; cetak laporan.</p>
          </div>
          ${hasValidNpsn ? `
            <div class="toolbar-group no-print" style="gap:8px;">
              <button type="button" class="btn" style="background:rgba(255,255,255,0.2);color:#fff;font-weight:800;" id="kepsek-print-btn">🖨 Cetak / PDF</button>
              <button type="button" class="btn" style="background:rgba(255,255,255,0.2);color:#fff;font-weight:800;" id="kepsek-refresh-btn">↻ Muat Ulang</button>
            </div>
          ` : ""}
        </div>
      </div>

      ${!hasValidNpsn ? `
        <div class="card" style="text-align:center;padding:28px 18px;">
          <div style="font-size:38px;margin-bottom:8px;">🏫</div>
          <h3 style="margin:0 0 6px;font-size:18px;font-weight:900;">Lengkapi NPSN Sekolah (8 Digit)</h3>
          <p class="muted" style="max-width:480px;margin:0 auto 16px;">
            Masukkan 8 digit angka NPSN resmi sekolah Anda di menu <strong>Profil &amp; Pengaturan → Identitas Guru &amp; Sekolah</strong> agar total guru, siswa, jadwal &amp; kelas kosong tampil otomatis.
          </p>
          <button type="button" class="btn btn-primary" id="kepsek-go-profile-btn">Isi NPSN di Profil</button>
        </div>
      ` : `
        <div class="grid-4" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:10px;">
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Total Guru</div>
            <div style="font-size:26px;font-weight:900;color:var(--primary);margin-top:4px;">${snap.totalTeachers}</div>
          </div>
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Total Siswa</div>
            <div style="font-size:26px;font-weight:900;color:#0284C7;margin-top:4px;">${snap.totalStudents}</div>
          </div>
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Jadwal ${esc(dayLabel)}</div>
            <div style="font-size:26px;font-weight:900;color:#D97706;margin-top:4px;">${snap.schedulesOnDay.length}</div>
          </div>
          <div class="card" style="padding:14px;">
            <div class="muted" style="font-size:12px;">Kelas Kosong</div>
            <div style="font-size:26px;font-weight:900;color:${snap.emptyClassroomsOnDay.length > 0 ? "var(--rose,#dc2626)" : "var(--green,#15803d)"};margin-top:4px;">${snap.emptyClassroomsOnDay.length}</div>
          </div>
        </div>

        <div class="card-soft toolbar-group" style="gap:8px;flex-wrap:wrap;padding:10px 14px;">
          <span class="pill">🏫 ${snap.totalClassrooms} Kelas</span>
          <span class="pill">📓 ${snap.todayJournalsCount} Jurnal Hari Ini</span>
          <span class="pill">✓ ${snap.todayAttendanceCount} Presensi Hari Ini</span>
          <span class="pill">📁 ${snap.totalDocuments} Arsip Perangkat</span>
          <span class="pill">🌐 ${snap.publishedPortfolios} Portofolio Aktif</span>
        </div>

        <div class="card stack" style="gap:8px;padding:14px;">
          <div class="row-between">
            <strong style="font-size:14px;">Rekap Kehadiran Siswa Hari Ini (Agregat Non-PII)</strong>
            <span class="pill ${att.total > 0 ? "pill-green" : ""}">${att.total > 0 ? `${att.presentPercent}% Hadir` : "Belum Ada Data"}</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px;text-align:center;">
            <div class="card-soft" style="padding:8px;"><div style="font-size:20px;font-weight:900;color:#15803d;">${att.hadir}</div><div class="muted" style="font-size:11px;">Hadir</div></div>
            <div class="card-soft" style="padding:8px;"><div style="font-size:20px;font-weight:900;color:#d97706;">${att.sakit}</div><div class="muted" style="font-size:11px;">Sakit</div></div>
            <div class="card-soft" style="padding:8px;"><div style="font-size:20px;font-weight:900;color:#4f46e5;">${att.izin}</div><div class="muted" style="font-size:11px;">Izin</div></div>
            <div class="card-soft" style="padding:8px;"><div style="font-size:20px;font-weight:900;color:#dc2626;">${att.alpa}</div><div class="muted" style="font-size:11px;">Alpa</div></div>
          </div>
        </div>

        <div class="toolbar-group no-print" style="gap:6px;flex-wrap:wrap;">
          <button type="button" class="btn btn-sm ${principalState.tab === "ringkasan" ? "btn-primary" : "btn-outline"}" data-kp-tab="ringkasan">Ringkasan</button>
          <button type="button" class="btn btn-sm ${principalState.tab === "jadwal" ? "btn-primary" : "btn-outline"}" data-kp-tab="jadwal">Jadwal (${snap.schedulesOnDay.length})</button>
          <button type="button" class="btn btn-sm ${principalState.tab === "kosong" ? "btn-primary" : "btn-outline"}" data-kp-tab="kosong">Kosong (${snap.emptyClassroomsOnDay.length})</button>
          <button type="button" class="btn btn-sm ${principalState.tab === "izin" ? "btn-primary" : "btn-outline"}" data-kp-tab="izin">Izin &amp; Inval (${leavesToday.length})</button>
          <button type="button" class="btn btn-sm ${principalState.tab === "pengumuman" ? "btn-primary" : "btn-outline"}" data-kp-tab="pengumuman">Pengumuman (${principalState.notices.length})</button>
          <button type="button" class="btn btn-sm ${principalState.tab === "guru" ? "btn-primary" : "btn-outline"}" data-kp-tab="guru">Data Guru (${snap.totalTeachers})</button>
        </div>

        ${["ringkasan", "jadwal", "kosong"].includes(principalState.tab) ? `
          <div class="toolbar-group no-print" style="gap:6px;flex-wrap:wrap;">
            ${DAY_LIST.map((d) => `
              <button type="button" class="btn btn-sm ${principalState.dayOrder === d.order ? "btn-gold" : "btn-outline"}" data-kp-day="${d.order}">${esc(d.label)}</button>
            `).join("")}
          </div>
        ` : ""}

        ${principalState.tab === "jadwal" || principalState.tab === "guru" ? `
          <div class="no-print">
            <input class="input search-input" style="max-width:420px;" id="kepsek-search-input" placeholder="${principalState.tab === "jadwal" ? "Cari kelas, mapel, atau nama guru..." : "Cari nama guru, NIP, mapel, atau kelas..."}" value="${esc(principalState.search)}" />
          </div>
        ` : ""}

        ${principalState.loading ? `
          <div class="card" style="text-align:center;padding:30px;">⏳ Memuat data operasional NPSN ${esc(cleanNpsn)}...</div>
        ` : principalState.error ? `
          <div class="card stack" style="gap:8px;">
            <div style="color:var(--rose);font-weight:700;">${esc(principalState.error)}</div>
            <div><button type="button" class="btn btn-outline" id="kepsek-retry-btn">Coba Lagi</button></div>
          </div>
        ` : teacherMembers.length === 0 ? `
          <div class="card">
            <strong>Belum ada guru terdaftar di NPSN ${esc(cleanNpsn)}</strong>
            <div class="muted" style="margin-top:4px;">Minta Bapak/Ibu Guru mengisi NPSN <strong>${esc(cleanNpsn)}</strong> di menu Profil → Identitas lalu menyinkronkan kelas, siswa &amp; jadwal mengajar.</div>
          </div>
        ` : principalState.tab === "ringkasan" ? `
          ${ongoingNeedCheck.length > 0 ? `
            <div class="card stack" style="gap:8px;border-color:rgba(220,38,38,0.4);">
              <strong style="color:#dc2626;">⚠ Kelas Berlangsung / Perlu Cek (${ongoingNeedCheck.length})</strong>
              <div class="muted" style="font-size:12px;">Jadwal sedang berjalan saat ini, namun guru belum input jurnal/presensi hari ini atau sedang izin:</div>
              ${ongoingNeedCheck.map((row) => {
                const isLeave = leavesToday.some((l) => l.userId === row.teacherUserId);
                return `<div class="card-soft" style="color:#b91c1c;font-weight:700;font-size:13px;">${esc(row.startTime)}–${esc(row.endTime)} • Kls ${esc(row.classroomName)} — ${esc(row.teacherName)} (${esc(row.subject)})${isLeave ? " [IZIN]" : ""}</div>`;
              }).join("")}
            </div>
          ` : ""}

          <div class="card stack" style="gap:10px;">
            <div class="row-between">
              <h3 style="margin:0;font-size:15.5px;font-weight:900;">Kelas Kosong (${esc(dayLabel)})</h3>
              <span class="pill ${snap.emptyClassroomsOnDay.length === 0 ? "pill-green" : "pill-rose"}">
                ${snap.emptyClassroomsOnDay.length === 0 ? "Semua Terjadwal" : `${snap.emptyClassroomsOnDay.length} Kosong`}
              </span>
            </div>
            ${snap.classroomsStatus.length === 0 ? `
              <div class="muted">Belum ada kelas yang disinkronkan oleh guru di NPSN ini.</div>
            ` : snap.emptyClassroomsOnDay.length === 0 ? `
              <div style="color:var(--green,#15803d);font-weight:700;font-size:13px;">Seluruh ${snap.classroomsStatus.length} kelas memiliki jadwal mengajar pada hari ${esc(dayLabel)}.</div>
            ` : `
              <div class="toolbar-group" style="gap:6px;flex-wrap:wrap;">
                ${snap.emptyClassroomsOnDay.map((c) => `<span class="pill pill-amber">${esc(c.name)} (${c.studentsCount} siswa)</span>`).join("")}
              </div>
            `}
          </div>

          <div class="card stack" style="gap:10px;">
            <div class="row-between">
              <h3 style="margin:0;font-size:15.5px;font-weight:900;">Jadwal Mengajar ${esc(dayLabel)} (${snap.schedulesOnDay.length})</h3>
              ${snap.schedulesOnDay.length > 0 ? `<button type="button" class="btn btn-outline btn-sm no-print" data-kp-tab="jadwal">Lihat Semua</button>` : ""}
            </div>
            ${snap.schedulesOnDay.length === 0 ? `
              <div class="muted">Belum ada jadwal mengajar terdata pada hari ${esc(dayLabel)}.</div>
            ` : `
              <div class="stack" style="gap:8px;">
                ${snap.schedulesOnDay.slice(0, 8).map((row) => `
                  <div class="card-soft row-between" style="gap:10px;flex-wrap:wrap;">
                    <div>
                      <strong>${esc(row.subject)}</strong>
                      <div class="muted" style="font-size:12px;">${esc(row.teacherName)} • Kelas ${esc(row.classroomName)}${row.room ? ` • ${esc(row.room)}` : ""}</div>
                    </div>
                    <span class="pill pill-primary">${esc(row.startTime || "--:--")}${row.endTime ? `–${esc(row.endTime)}` : ""}</span>
                  </div>
                `).join("")}
              </div>
            `}
          </div>

          ${snap.teachersWithoutJournalToday.length > 0 ? `
            <div class="card stack" style="gap:6px;">
              <h3 style="margin:0;font-size:15px;font-weight:900;color:#B45309;">Belum Input Jurnal Hari Ini (${snap.teachersWithoutJournalToday.length})</h3>
              <ul style="margin:0;padding-left:18px;font-size:13px;">
                ${snap.teachersWithoutJournalToday.slice(0, 10).map((t) => `<li><strong>${esc(t.fullName)}</strong>${t.subjectsSummary ? ` <span class="muted">(${esc(t.subjectsSummary)})</span>` : ""}</li>`).join("")}
              </ul>
            </div>
          ` : ""}
        ` : principalState.tab === "jadwal" ? `
          ${sortedClassGroups.length === 0 ? `
            <div class="card"><strong>${q ? `Tidak ada jadwal cocok dengan "${esc(principalState.search)}"` : `Belum ada jadwal mengajar pada hari ${esc(dayLabel)}.`}</strong></div>
          ` : `
            <div class="stack" style="gap:12px;">
              ${sortedClassGroups.map(([className, rows]) => `
                <div class="card stack" style="gap:8px;">
                  <div class="row-between">
                    <h3 style="margin:0;font-size:15.5px;font-weight:900;">🏫 Kelas ${esc(className)}</h3>
                    <span class="pill pill-primary">${rows.length} Sesi</span>
                  </div>
                  ${rows.map((row) => `
                    <div class="card-soft row-between" style="gap:10px;flex-wrap:wrap;">
                      <div>
                        <strong>${esc(row.subject)}</strong>
                        <div class="muted" style="font-size:12px;">${esc(row.teacherName)}${row.room ? ` • Ruang ${esc(row.room)}` : ""}</div>
                      </div>
                      <span class="pill">${esc(row.startTime || "--:--")}${row.endTime ? `–${esc(row.endTime)}` : ""}</span>
                    </div>
                  `).join("")}
                </div>
              `).join("")}
            </div>
          `}
        ` : principalState.tab === "kosong" ? `
          ${snap.classroomsStatus.length === 0 ? `
            <div class="card"><strong>Belum ada data kelas yang disinkronkan oleh guru.</strong></div>
          ` : `
            <div class="grid-2">
              ${snap.classroomsStatus.map((c) => `
                <div class="card row-between" style="gap:10px;">
                  <div>
                    <div style="font-weight:900;">Kelas ${esc(c.name)}${c.gradeLevel ? ` (${esc(c.gradeLevel)})` : ""}</div>
                    <div class="muted" style="font-size:12px;">${c.studentsCount} Siswa • ${esc(c.reportedBy.join(", ") || "-")}</div>
                  </div>
                  <span class="pill ${c.isEmptyOnDay ? "pill-rose" : "pill-green"}">
                    ${c.isEmptyOnDay ? `Kosong (${esc(dayLabel)})` : `${c.scheduleCountOnDay} Jadwal`}
                  </span>
                </div>
              `).join("")}
            </div>
          `}
        ` : principalState.tab === "izin" ? `
          ${principalState.leaves.length === 0 ? `
            <div class="card"><strong>Belum ada laporan izin atau sakit dari guru di NPSN ${esc(cleanNpsn)}.</strong></div>
          ` : `
            <div class="stack" style="gap:10px;">
              ${principalState.leaves.map((lv) => {
                const statusLabel = LEAVE_STATUS_LABEL[lv.status] || lv.status || "Menunggu";
                const typeLabel = LEAVE_TYPE_LABEL[lv.type] || lv.type || "Izin";
                const isReplaced = lv.status === "DIGANTIKAN" && lv.substituteName;
                const subTeacher = teacherById.get(lv.substituteUserId);
                const subPhone = normalizePhoneId(subTeacher?.whatsappNumber || "");
                const schText = (lv.affectedSchedules || []).map((s) => `• ${s.startTime}–${s.endTime} Kls ${s.classroomName} (${s.subject})`).join("\n");
                const waMsg = `Assalamu'alaikum / Selamat pagi Bapak/Ibu *${lv.substituteName}*.\n\nMohon kesediaan Bapak/Ibu sebagai *Guru Pengganti (Inval)* pada *${lv.dateIso}* menggantikan *${lv.fullName}* (${typeLabel}).\n${schText || `• Kelas: ${(lv.affectedClasses || []).join(", ") || "-"}`}${lv.note ? `\nTitipan tugas: ${lv.note}` : ""}\n\nTerima kasih. — ${state.user.full_name}, Kepala Sekolah.`;
                return `
                  <div class="card stack" style="gap:8px;">
                    <div class="row-between" style="flex-wrap:wrap;gap:6px;">
                      <div>
                        <strong style="font-size:15px;">${esc(lv.fullName)} • ${esc(typeLabel)}</strong>
                        <div class="muted" style="font-size:12px;">${esc(lv.dateIso)}${lv.subjectsSummary ? ` • ${esc(lv.subjectsSummary)}` : ""}</div>
                      </div>
                      <span class="pill ${isReplaced ? "pill-green" : "pill-amber"}">${esc(statusLabel)}</span>
                    </div>
                    ${lv.note ? `<div style="font-size:13px;">Keterangan: ${esc(lv.note)}</div>` : ""}
                    ${(lv.affectedSchedules || []).length > 0 ? `
                      <div class="card-soft" style="font-size:12.5px;">
                        <strong>Jadwal Terdampak:</strong>
                        ${lv.affectedSchedules.map((s) => `<div>• ${esc(s.startTime)}–${esc(s.endTime)} • Kls ${esc(s.classroomName)} (${esc(s.subject)})</div>`).join("")}
                      </div>
                    ` : ""}
                    ${isReplaced ? `<div class="pill pill-green" style="width:fit-content;">✓ Inval: ${esc(lv.substituteName)}</div>` : ""}
                    <div class="toolbar-group no-print" style="gap:8px;flex-wrap:wrap;">
                      <button type="button" class="btn btn-primary btn-sm" data-assign-inval="${esc(lv.id)}">⇄ ${isReplaced ? "Ubah Pengganti" : "Tugaskan Pengganti (Inval)"}</button>
                      ${lv.status === "MENUNGGU" ? `<button type="button" class="btn btn-outline btn-sm" data-ack-leave="${esc(lv.id)}">✓ Tandai Diketahui</button>` : ""}
                      ${isReplaced && subPhone ? `<a class="btn btn-success btn-sm" href="https://wa.me/${subPhone}?text=${encodeURIComponent(waMsg)}" target="_blank" rel="noopener">💬 Kirim WA Pengganti</a>` : ""}
                    </div>
                  </div>
                `;
              }).join("")}
            </div>
          `}
        ` : principalState.tab === "pengumuman" ? `
          <form id="kepsek-notice-form" class="card stack" style="gap:10px;">
            <strong style="font-size:15px;">📢 Terbitkan Pengumuman / Disposisi Satu NPSN</strong>
            <input class="input" name="title" required maxlength="120" placeholder="Judul (cth: Rapat Dewan Guru Jumat 13.00)" />
            <textarea class="textarea" name="message" required maxlength="1000" style="min-height:80px;" placeholder="Isi instruksi atau disposisi untuk guru satu sekolah..."></textarea>
            <div><button type="submit" class="btn btn-primary">Terbitkan Pengumuman</button></div>
          </form>
          ${principalState.notices.length === 0 ? `
            <div class="card muted">Belum ada pengumuman internal diterbitkan.</div>
          ` : `
            <div class="stack" style="gap:8px;">
              ${principalState.notices.map((n) => `
                <div class="card stack" style="gap:4px;">
                  <div class="row-between" style="flex-wrap:wrap;gap:6px;">
                    <strong>${esc(n.title)}</strong>
                    <span class="pill pill-green">${Array.isArray(n.readBy) ? n.readBy.length : 0}/${Math.max(snap.totalTeachers, Array.isArray(n.readBy) ? n.readBy.length : 0)} dibaca</span>
                  </div>
                  <div style="white-space:pre-line;font-size:13px;">${esc(n.message)}</div>
                </div>
              `).join("")}
            </div>
          `}
        ` : `
          ${filteredTeachers.length === 0 ? `
            <div class="card"><strong>Tidak ada guru yang cocok dengan "${esc(principalState.search)}".</strong></div>
          ` : `
            <div class="grid-2">
              ${filteredTeachers.map((t) => {
                const activeToday = t.lastUpdatedDateIso === todayStr && (t.todayJournalsCount > 0 || t.todayAttendanceCount > 0);
                const tPhone = normalizePhoneId(t.whatsappNumber);
                return `
                  <div class="card stack" style="gap:10px;">
                    <div class="row-between" style="align-items:flex-start;gap:8px;">
                      <div style="min-width:0;flex:1;">
                        <div style="font-weight:900;font-size:15px;">${esc(t.fullName)}</div>
                        <div class="muted" style="font-size:12px;">
                          ${esc(t.jenjangCode)}${t.nip && t.nip !== "-" ? ` • NIP. ${esc(t.nip)}` : ""}${t.subjectsSummary ? ` • ${esc(t.subjectsSummary)}` : ""}
                        </div>
                      </div>
                      <span class="pill ${activeToday ? "pill-green" : ""}">${activeToday ? "Aktif Hari Ini" : `${t.schedules.length} Jadwal`}</span>
                    </div>
                    <div class="toolbar-group" style="gap:6px;flex-wrap:wrap;">
                      <span class="pill">🏫 ${t.classroomsCount} Kelas</span>
                      <span class="pill">👥 ${t.studentsCount} Siswa</span>
                      <span class="pill">⏰ ${t.schedules.length} Sesi/Mgg</span>
                      <span class="pill">📓 ${t.journalsCount} Jurnal</span>
                      <span class="pill">📁 ${t.documentsCount} Arsip</span>
                      <span class="pill ${t.portfolioPublished ? "pill-teal" : ""}">${t.portfolioPublished ? "🌐 Portofolio Publik" : "🔒 Privat"}</span>
                    </div>
                    <div class="toolbar-group no-print" style="gap:8px;flex-wrap:wrap;">
                      ${t.portfolioUrl && isSafeHttpUrl(t.portfolioUrl) ? `<a class="btn btn-outline btn-sm" href="${esc(t.portfolioUrl)}" target="_blank" rel="noopener">↗ Buka Portofolio</a>` : ""}
                      ${tPhone ? `<a class="btn btn-success btn-sm" href="https://wa.me/${tPhone}?text=${encodeURIComponent(`Assalamu'alaikum Bapak/Ibu ${t.fullName}.`)}" target="_blank" rel="noopener">💬 Hubungi WA</a>` : ""}
                    </div>
                  </div>
                `;
              }).join("")}
            </div>
          `}
        `}
      `}
    </div>
  `;
}

export function bindPrincipalDashboardEvents(state, actions) {
  const extras = getLocalProfileExtras(state.user.id);
  const cleanNpsn = normalizeNpsn(extras.npsn);

  if (cleanNpsn.length === 8 && principalState.loadedForNpsn !== cleanNpsn && !principalState.loading) {
    fetchSchoolTeachers(cleanNpsn).then(() => actions.render());
  }

  document.getElementById("kepsek-go-profile-btn")?.addEventListener("click", () => {
    actions.navigate("profil");
  });

  document.getElementById("kepsek-print-btn")?.addEventListener("click", () => {
    window.print();
  });

  const doRefresh = async () => {
    await fetchSchoolTeachers(cleanNpsn);
    actions.render();
  };
  document.getElementById("kepsek-refresh-btn")?.addEventListener("click", doRefresh);
  document.getElementById("kepsek-retry-btn")?.addEventListener("click", doRefresh);

  document.getElementById("kepsek-search-input")?.addEventListener("input", (e) => {
    principalState.search = e.target.value;
    actions.render();
  });

  document.querySelectorAll("[data-kp-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      principalState.tab = btn.dataset.kpTab;
      actions.render();
    });
  });

  document.querySelectorAll("[data-kp-day]").forEach((btn) => {
    btn.addEventListener("click", () => {
      principalState.dayOrder = Number(btn.dataset.kpDay) || getDefaultDayOrder();
      actions.render();
    });
  });

  const saveLeaveUpdate = async (lv, patch) => {
    const updated = { ...lv, ...patch, updatedAtMs: Date.now() };
    await sb.upsert("dsaku_app_settings", {
      key: `school_leave_${cleanNpsn}_${lv.userId}_${lv.dateIso}`,
      value: JSON.stringify(updated),
      updated_by: state.user.full_name,
      updated_at_ms: updated.updatedAtMs
    }, "key");
    principalState.leaves = principalState.leaves.map((x) => (x.id === updated.id ? updated : x));
  };

  document.querySelectorAll("[data-ack-leave]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const lv = principalState.leaves.find((x) => x.id === btn.dataset.ackLeave);
      if (!lv) return;
      try {
        await saveLeaveUpdate(lv, { status: "DIKETAHUI" });
        showToast("Laporan izin ditandai sudah diketahui.", "success");
        actions.render();
      } catch (err) {
        showToast(err.message || "Gagal memperbarui status izin.", "error");
      }
    });
  });

  document.querySelectorAll("[data-assign-inval]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const lv = principalState.leaves.find((x) => x.id === btn.dataset.assignInval);
      if (!lv) return;
      const teacherMembers = principalState.members.filter(isTeacherRole);
      const firstSch = (lv.affectedSchedules || [])[0];
      const leavesOnDate = principalState.leaves.filter((x) => x.dateIso === lv.dateIso);
      const freeList = firstSch
        ? findAvailableSubstitutes(teacherMembers, lv.userId, getDefaultDayOrder(), firstSch.startTime, firstSch.endTime, leavesOnDate)
        : teacherMembers.filter((t) => t.userId !== lv.userId && !leavesOnDate.some((l) => l.userId === t.userId));
      const freeIds = new Set(freeList.map((t) => t.userId));
      const others = teacherMembers.filter((t) => t.userId !== lv.userId && !freeIds.has(t.userId));
      openModal({
        title: `Pilih Guru Pengganti (${lv.fullName})`,
        bodyHtml: `
          <div class="stack" style="gap:8px;">
            <div class="muted" style="font-size:12.5px;">Guru tanpa bentrok jadwal ditampilkan paling atas:</div>
            ${freeList.map((t) => `
              <button type="button" class="card-soft row-between" style="cursor:pointer;text-align:left;width:100%;" data-pick-sub="${esc(t.userId)}">
                <div><strong>${esc(t.fullName)}</strong><div class="muted" style="font-size:11.5px;">${esc(t.subjectsSummary || "Guru")}</div></div>
                <span class="pill pill-green">Bebas</span>
              </button>
            `).join("")}
            ${others.map((t) => `
              <button type="button" class="card-soft row-between" style="cursor:pointer;text-align:left;width:100%;" data-pick-sub="${esc(t.userId)}">
                <div><strong>${esc(t.fullName)}</strong><div class="muted" style="font-size:11.5px;">${esc(t.subjectsSummary || "Guru")}</div></div>
                <span class="pill">Bentrok</span>
              </button>
            `).join("")}
          </div>
        `,
        onMount: ({ close }) => {
          document.querySelectorAll("[data-pick-sub]").forEach((pBtn) => {
            pBtn.addEventListener("click", async () => {
              const picked = teacherMembers.find((t) => t.userId === pBtn.dataset.pickSub);
              if (!picked) return;
              try {
                await saveLeaveUpdate(lv, {
                  substituteUserId: picked.userId,
                  substituteName: picked.fullName,
                  status: "DIGANTIKAN"
                });
                close();
                showToast(`${picked.fullName} ditugaskan sebagai guru pengganti.`, "success");
                actions.render();
              } catch (err) {
                showToast(err.message || "Gagal menyimpan pengganti.", "error");
              }
            });
          });
        }
      });
    });
  });

  document.getElementById("kepsek-notice-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const title = String(fd.get("title") || "").trim().slice(0, 120);
    const message = String(fd.get("message") || "").trim().slice(0, 1000);
    if (!title || !message) return;
    const notice = {
      id: (crypto.randomUUID ? crypto.randomUUID() : `nt_${Date.now()}`),
      npsn: cleanNpsn,
      title,
      message,
      authorId: state.user.id,
      authorName: state.user.full_name,
      createdAtMs: Date.now(),
      readBy: []
    };
    try {
      await sb.upsert("dsaku_app_settings", {
        key: `school_notice_${cleanNpsn}_${notice.id}`,
        value: JSON.stringify(notice),
        updated_by: state.user.full_name,
        updated_at_ms: notice.createdAtMs
      }, "key");
      principalState.notices = [notice, ...principalState.notices];
      showToast(`Pengumuman diterbitkan ke guru NPSN ${cleanNpsn}.`, "success");
      actions.render();
    } catch (err) {
      showToast(err.message || "Gagal menerbitkan pengumuman.", "error");
    }
  });
}
