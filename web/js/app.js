import { generateUuid, hashPassword, verifyPassword } from "./crypto.js";
import {
  ANDROID_UPDATE_SETTINGS_KEY,
  REGISTRATION_ROLE_OPTIONS,
  SUBJECT_BK,
  allowedSubjectsForRoleWeb,
  esc,
  formatShortDate,
  getInitials,
  getLocalProfileExtras,
  getSavedLoginAccounts,
  normalizeJenjangCode,
  normalizePhoneId,
  openModal,
  rememberLoginAccount,
  resolveAndroidApkConfig,
  resolveEffectiveJenjangWeb,
  resolveRegistrationRoleType,
  sanitizeSubjectsForRoleWeb,
  saveCachedAndroidApkConfig,
  saveLocalProfileExtras,
  showToast,
  todayIso
} from "./helpers.js";
import { flushOfflineQueue, getSupabaseConfig, saveSupabaseConfigOverride, sb } from "./supabase.js";
import {
  getPendingQueue,
  isNetworkError,
  loadOfflineSnapshot,
  saveOfflineSnapshot
} from "./offline-store.js";
import {
  bindArsipEvents,
  bindJadwalEvents,
  bindJurnalEvents,
  bindKelasEvents,
  bindPenilaianEvents,
  bindPresensiEvents,
  bindSiswaEvents,
  bindTeacherCoordinationEvents,
  ensureTeacherCoordinationLoaded,
  renderArsipView,
  renderDashboardView,
  renderJadwalView,
  renderJurnalView,
  renderKelasView,
  renderPenilaianView,
  renderPresensiView,
  renderSiswaView
} from "./views-guru.js";
import {
  bindAdminMessagesEvents,
  bindAdminUsersEvents,
  renderAdminMessagesView,
  renderAdminUsersView
} from "./views-admin.js";
import {
  ADMIN_FEEDBACK_PREFIX,
  bindUserFeedbackEvents,
  renderUserFeedbackView
} from "./views-feedback.js";
import {
  bindProfilEvents,
  openPanduanModal,
  openRoleConfirmationModalWeb,
  renderPanduanView,
  renderProfilView
} from "./views-profile.js";
import {
  clearCloudAiConfigCache,
  syncWebAiConfigFromSettings
} from "./ai-service.js";
import {
  bindAsistenAiEvents,
  openAiConfigModal,
  renderAsistenAiView
} from "./views-ai.js";
import { openMonthlyBundleModal } from "./monthly-bundle.js";
import {
  bindPortofolioManagerEvents,
  extractPublicPortfolioSlugFromUrl,
  mountPublicPortfolioPage,
  renderPortofolioManagerView
} from "./views-portfolio.js";
import {
  bindPrincipalDashboardEvents,
  ensurePrincipalStatsLoaded,
  renderPrincipalDashboardView
} from "./views-principal.js";
import { openExamScannerModal } from "./views-exam.js";

const LS_SESSION_KEY = "dsaku_web_session_user";
const LS_THEME_KEY = "dsaku_web_theme";

const state = {
  user: null,
  authTab: "login",
  activePage: "dashboard",
  loading: false,
  online: typeof navigator !== "undefined" ? navigator.onLine !== false : true,
  pendingSyncCount: 0,
  syncingQueue: false,
  lastOfflineSnapshotMs: 0,
  installPromptEvent: null,
  isStandalone: false,
  menuOpen: false,
  sidebarOpen: false,
  openSubMenus: {},
  selectedClassId: null,
  selectedFormativeId: null,
  attendanceDate: todayIso(),
  presensiTab: "harian",
  presensiRecapPeriod: "month",
  jadwalTab: "mingguan",
  penilaianTab: "sumatif",
  adminUsersTab: "accounts",
  adminMsgScope: "ALL",
  docTypeFilter: "ALL",
  studentSearch: "",
  docSearch: "",
  userSearch: "",
  classrooms: [],
  students: [],
  schedules: [],
  attendance: [],
  journals: [],
  formativeAssessments: [],
  formativeEntries: [],
  summativeAssessments: [],
  summativeEntries: [],
  studentNotes: [],
  calendarEvents: [],
  documents: [],
  announcements: [],
  readAnnouncementIds: new Set(),
  activityLogs: [],
  allUsers: [],
  appSettings: []
};

function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  localStorage.setItem(LS_THEME_KEY, theme);
}

function toggleTheme() {
  const curr = document.documentElement.getAttribute("data-theme") || "light";
  applyTheme(curr === "dark" ? "light" : "dark");
  render();
}

function openSupabaseConfigModal() {
  const cfg = getSupabaseConfig();
  openModal({
    title: "Pengaturan Koneksi Database",
    bodyHtml: `
      <form id="sb-cfg-form">
        <p class="muted" style="margin-top:0;">
          Masukkan <strong>SUPABASE_URL</strong> dan <strong>SUPABASE_ANON_KEY</strong> (Publishable/Anon key) yang sama dengan aplikasi Android Anda.
        </p>
        <div class="field">
          <label>Supabase Project URL</label>
          <input class="input" name="url" placeholder="https://xxxxx.supabase.co" value="${esc(cfg.url)}" required />
        </div>
        <div class="field">
          <label>Supabase Anon / Publishable Key</label>
          <input class="input" name="key" placeholder="sb_publishable_... atau eyJ..." value="${esc(cfg.anonKey)}" required />
        </div>
      </form>
    `,
    footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="submit" form="sb-cfg-form" class="btn btn-primary">Simpan Koneksi</button>`,
    onMount: ({ close }) => {
      document.getElementById("m-cancel")?.addEventListener("click", close);
      document.getElementById("sb-cfg-form")?.addEventListener("submit", (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        saveSupabaseConfigOverride(fd.get("url"), fd.get("key"));
        showToast("Koneksi Database disimpan!", "success");
        close();
        render();
      });
    }
  });
}

function clearLoadedData() {
  state.selectedClassId = null;
  state.selectedFormativeId = null;
  state.docTypeFilter = "ALL";
  state.studentSearch = "";
  state.docSearch = "";
  state.userSearch = "";
  state.classrooms = [];
  state.students = [];
  state.schedules = [];
  state.attendance = [];
  state.journals = [];
  state.formativeAssessments = [];
  state.formativeEntries = [];
  state.summativeAssessments = [];
  state.summativeEntries = [];
  state.studentNotes = [];
  state.calendarEvents = [];
  state.documents = [];
  state.announcements = [];
  state.readAnnouncementIds = new Set();
  state.activityLogs = [];
  state.allUsers = [];
  state.appSettings = [];
  clearCloudAiConfigCache();
  state.ai = null;
  state.portfolioDraft = null;
  state.pendingSyncCount = 0;
  state.lastOfflineSnapshotMs = 0;
}

function applyOfflineSnapshot(uid) {
  const snap = loadOfflineSnapshot(uid);
  if (!snap) return false;
  state.classrooms = Array.isArray(snap.classrooms) ? snap.classrooms : [];
  state.students = Array.isArray(snap.students) ? snap.students : [];
  state.schedules = Array.isArray(snap.schedules) ? snap.schedules : [];
  state.attendance = Array.isArray(snap.attendance) ? snap.attendance : [];
  state.journals = Array.isArray(snap.journals) ? snap.journals : [];
  state.formativeAssessments = Array.isArray(snap.formativeAssessments) ? snap.formativeAssessments : [];
  state.formativeEntries = Array.isArray(snap.formativeEntries) ? snap.formativeEntries : [];
  state.summativeAssessments = Array.isArray(snap.summativeAssessments) ? snap.summativeAssessments : [];
  state.summativeEntries = Array.isArray(snap.summativeEntries) ? snap.summativeEntries : [];
  state.studentNotes = Array.isArray(snap.studentNotes) ? snap.studentNotes : [];
  state.calendarEvents = Array.isArray(snap.calendarEvents) ? snap.calendarEvents : [];
  state.documents = Array.isArray(snap.documents) ? snap.documents : [];
  state.announcements = Array.isArray(snap.announcements) ? snap.announcements : [];
  state.allUsers = Array.isArray(snap.allUsers) ? snap.allUsers : [];
  state.appSettings = Array.isArray(snap.appSettings) ? snap.appSettings : [];
  syncWebAiConfigFromSettings(state.appSettings);
  state.activityLogs = Array.isArray(snap.activityLogs) ? snap.activityLogs : [];
  state.lastOfflineSnapshotMs = Number(snap.savedAtMs) || 0;
  if (!state.selectedClassId || !state.classrooms.some((c) => c.id === state.selectedClassId)) {
    state.selectedClassId = snap.selectedClassId || state.classrooms[0]?.id || null;
  }
  return true;
}

function updatePendingSyncCount() {
  state.pendingSyncCount = state.user ? getPendingQueue(state.user.id).length : 0;
}

async function syncOfflineQueueNow({ silent = false } = {}) {
  if (!state.user || state.syncingQueue || !navigator.onLine) return { synced: 0, remaining: state.pendingSyncCount, failed: 0 };
  const uid = state.user.id;
  if (getPendingQueue(uid).length === 0) {
    state.pendingSyncCount = 0;
    return { synced: 0, remaining: 0, failed: 0 };
  }
  state.syncingQueue = true;
  render();
  try {
    const result = await flushOfflineQueue(uid);
    state.pendingSyncCount = result.remaining;
    if (!silent) {
      if (result.synced > 0 && result.remaining === 0) {
        showToast(`${result.synced} perubahan offline berhasil disinkronkan ke Cloud.`, "success");
      } else if (result.remaining > 0) {
        showToast(`Sebagian perubahan belum terkirim (${result.remaining} tersisa).`, "error");
      } else if (result.failed > 0) {
        showToast(`${result.failed} perubahan gagal dikirim: ${result.lastError}`, "error");
      }
    }
    return result;
  } finally {
    state.syncingQueue = false;
    render();
  }
}

async function promptInstallPwa() {
  const evt = state.installPromptEvent;
  if (!evt) {
    showToast("Buka menu titik tiga Chrome/Edge → Instal D'SAKU GURU untuk memasang di laptop.", "info");
    return;
  }
  try {
    evt.prompt();
    const choice = await evt.userChoice;
    state.installPromptEvent = null;
    if (choice?.outcome === "accepted") {
      showToast("D'SAKU GURU sedang dipasang di laptop Anda.", "success");
    }
  } catch {
    state.installPromptEvent = null;
  }
  render();
}

function isDocumentOwnedByUserWeb(doc, user) {
  if (!user || !user.id) return false;
  return String(doc?.owner_user_id || "").trim() === String(user.id).trim();
}

function readAnnouncementsStorageKey(userId) {
  return `dsaku_read_announcements_${userId}`;
}

function loadReadAnnouncementIds(userId) {
  if (!userId) return new Set();
  try {
    const raw = localStorage.getItem(readAnnouncementsStorageKey(userId));
    const arr = raw ? JSON.parse(raw) : [];
    return new Set(Array.isArray(arr) ? arr : []);
  } catch {
    return new Set();
  }
}

function persistReadAnnouncementIds(userId, set) {
  if (!userId) return;
  try {
    const arr = Array.from(set).slice(-300);
    localStorage.setItem(readAnnouncementsStorageKey(userId), JSON.stringify(arr));
  } catch {
    // ignore storage errors
  }
}

function getVisibleAnnouncementsForUser(user) {
  if (!user) return [];
  return user.role_code === "ADMIN"
    ? state.announcements
    : state.announcements.filter((a) => !String(a.school_name || "").startsWith(ADMIN_FEEDBACK_PREFIX));
}

function getUnreadAnnouncementsForUser(user) {
  if (!user) return [];
  const readSet = state.readAnnouncementIds instanceof Set
    ? state.readAnnouncementIds
    : loadReadAnnouncementIds(user.id);
  return getVisibleAnnouncementsForUser(user).filter(
    (a) => a.author_user_id !== user.id && !readSet.has(a.id)
  );
}

function markAnnouncementReadWeb(id) {
  const uid = state.user?.id;
  if (!uid || !id) return;
  const next = state.readAnnouncementIds instanceof Set
    ? new Set(state.readAnnouncementIds)
    : loadReadAnnouncementIds(uid);
  if (next.has(id)) return;
  next.add(id);
  state.readAnnouncementIds = next;
  persistReadAnnouncementIds(uid, next);
}

function markAllAnnouncementsReadWeb() {
  const uid = state.user?.id;
  if (!uid) return;
  const next = state.readAnnouncementIds instanceof Set
    ? new Set(state.readAnnouncementIds)
    : loadReadAnnouncementIds(uid);
  getVisibleAnnouncementsForUser(state.user).forEach((a) => {
    if (a?.id) next.add(a.id);
  });
  state.readAnnouncementIds = next;
  persistReadAnnouncementIds(uid, next);
}

function isAnnouncementVisibleToUser(item, user) {
  if (user.role_code === "ADMIN") return true;
  const target = String(item.school_name || "").trim();
  if (target.startsWith(ADMIN_FEEDBACK_PREFIX)) {
    return item.author_user_id === user.id;
  }
  if (target.startsWith("USER:")) {
    const recipientUid = target.slice(5).split("|")[0].trim();
    return recipientUid === user.id;
  }
  if (!target) return true;
  const userSchool = String(user.school_name || "").trim().toLowerCase();
  if (!userSchool) return true;
  return target.toLowerCase() === userSchool;
}

async function safeSelect(table, params) {
  try {
    return await sb.select(table, params);
  } catch {
    return [];
  }
}

async function refreshAll() {
  if (!state.user) return;
  const uid = state.user.id;
  state.online = navigator.onLine !== false;
  updatePendingSyncCount();
  if (!state.online) {
    const loaded = applyOfflineSnapshot(uid);
    state.loading = false;
    render();
    showToast(
      loaded
        ? "Mode Offline — Menampilkan data tersimpan di laptop."
        : "Mode Offline — Sambungkan internet sekali untuk menyimpan data ke laptop.",
      "info"
    );
    return;
  }
  if (state.pendingSyncCount > 0) {
    await syncOfflineQueueNow({ silent: true });
  }
  state.loading = true;
  render();
  try {
    const isAdmin = state.user.role_code === "ADMIN";
    // Isolasi ketat per akun: SEMUA user (termasuk Admin) hanya menarik kelas/siswa/presensi/penilaian miliknya sendiri
    const ownerFilter = { owner_user_id: `eq.${uid}` };

    const [
      classrooms,
      schedules,
      journals,
      formatives,
      summatives,
      studentNotes,
      calendarEvents,
      documents,
      announcements,
      allUsers,
      settings,
      activityLogs,
      ownUserRows
    ] = await Promise.all([
      sb.select("dsaku_classrooms", { ...ownerFilter, order: "created_at_ms.desc" }),
      sb.select("dsaku_schedules", { ...ownerFilter, order: "day_order.asc" }),
      sb.select("dsaku_journals", { ...ownerFilter, order: "date_iso.desc" }),
      safeSelect("dsaku_formative_assessments", { ...ownerFilter, order: "created_at_ms.desc" }),
      sb.select("dsaku_summative_assessments", { ...ownerFilter, order: "created_at_ms.desc" }),
      safeSelect("dsaku_student_notes", { ...ownerFilter, order: "date_iso.desc,created_at_ms.desc", limit: 500 }),
      safeSelect("dsaku_calendar_events", { ...ownerFilter, order: "date_iso.asc,created_at_ms.asc", limit: 500 }),
      safeSelect("perangkat_ajar", { ...ownerFilter, order: "created_at_ms.desc", limit: 500 }),
      sb.select("dsaku_announcements", { order: "pinned.desc,created_at_ms.desc", limit: 100 }),
      isAdmin ? sb.select("dsaku_users", { order: "created_at_ms.desc" }) : Promise.resolve([]),
      sb.select("dsaku_app_settings"),
      isAdmin ? safeSelect("dsaku_activity_logs", { order: "created_at_ms.desc", limit: 200 }) : Promise.resolve([]),
      safeSelect("dsaku_users", { id: `eq.${uid}`, limit: 1 })
    ]);

    const freshUser = Array.isArray(ownUserRows) ? ownUserRows[0] : null;
    if (freshUser && freshUser.id === uid && state.user) {
      state.user = {
        ...state.user,
        full_name: freshUser.full_name || state.user.full_name,
        nip: freshUser.nip ?? state.user.nip,
        school_name: freshUser.school_name || state.user.school_name,
        jenjang_code: freshUser.jenjang_code || state.user.jenjang_code
      };
      localStorage.setItem(LS_SESSION_KEY, JSON.stringify(state.user));
    }

    state.classrooms = (Array.isArray(classrooms) ? classrooms : []).filter((c) => c.owner_user_id === uid);
    state.schedules = (Array.isArray(schedules) ? schedules : []).filter((s) => s.owner_user_id === uid);
    state.journals = (Array.isArray(journals) ? journals : []).filter((j) => j.owner_user_id === uid);
    state.formativeAssessments = (Array.isArray(formatives) ? formatives : []).filter((f) => f.owner_user_id === uid);
    state.summativeAssessments = (Array.isArray(summatives) ? summatives : []).filter((a) => a.owner_user_id === uid);
    state.studentNotes = (Array.isArray(studentNotes) ? studentNotes : []).filter((n) => n.owner_user_id === uid);
    state.calendarEvents = (Array.isArray(calendarEvents) ? calendarEvents : []).filter((e) => e.owner_user_id === uid);
    state.documents = (Array.isArray(documents) ? documents : []).filter((d) =>
      isDocumentOwnedByUserWeb(d, state.user)
    );
    state.announcements = (Array.isArray(announcements) ? announcements : []).filter((a) =>
      isAnnouncementVisibleToUser(a, state.user)
    );
    state.readAnnouncementIds = loadReadAnnouncementIds(uid);
    state.allUsers = Array.isArray(allUsers) ? allUsers : [];
    state.appSettings = Array.isArray(settings) ? settings : [];
    syncWebAiConfigFromSettings(state.appSettings);
    state.activityLogs = Array.isArray(activityLogs) ? activityLogs : [];

    const classIdSet = new Set(state.classrooms.map((c) => c.id));
    const classIds = Array.from(classIdSet);
    if (!state.selectedClassId || !classIdSet.has(state.selectedClassId)) {
      state.selectedClassId = classIds[0] || null;
    }

    if (classIds.length > 0) {
      const inClasses = `in.(${classIds.map((id) => `"${id}"`).join(",")})`;
      const [students, attendance] = await Promise.all([
        sb.select("dsaku_students", { classroom_id: inClasses, order: "full_name.asc" }),
        sb.select("dsaku_attendance", { classroom_id: inClasses, order: "date_iso.desc", limit: 1500 })
      ]);
      state.students = (Array.isArray(students) ? students : []).filter((s) => classIdSet.has(s.classroom_id));
      state.attendance = (Array.isArray(attendance) ? attendance : []).filter((a) => classIdSet.has(a.classroom_id));
    } else {
      state.students = [];
      state.attendance = [];
    }

    const formIdSet = new Set(state.formativeAssessments.map((f) => f.id));
    const formIds = Array.from(formIdSet);
    if (formIds.length > 0) {
      const inForms = `in.(${formIds.map((id) => `"${id}"`).join(",")})`;
      const fEntries = await safeSelect("dsaku_formative_entries", { assessment_id: inForms });
      state.formativeEntries = (Array.isArray(fEntries) ? fEntries : []).filter((e) => formIdSet.has(e.assessment_id));
    } else {
      state.formativeEntries = [];
    }

    const sumIdSet = new Set(state.summativeAssessments.map((a) => a.id));
    const sumIds = Array.from(sumIdSet);
    if (sumIds.length > 0) {
      const inSums = `in.(${sumIds.map((id) => `"${id}"`).join(",")})`;
      const entries = await sb.select("dsaku_summative_entries", { assessment_id: inSums });
      state.summativeEntries = (Array.isArray(entries) ? entries : []).filter((e) => sumIdSet.has(e.assessment_id));
    } else {
      state.summativeEntries = [];
    }

    const profileMetaRow = state.appSettings.find((s) => s.key === `profile_meta_${uid}`);
    const npsnMetaRow = state.appSettings.find((s) => s.key === `school_npsn_user_${uid}`);
    let cloudExtras = {};
    if (npsnMetaRow?.value) {
      try {
        const np = JSON.parse(npsnMetaRow.value);
        if (np && typeof np === "object") {
          cloudExtras = {
            ...cloudExtras,
            ...(np.npsn ? { npsn: String(np.npsn).replace(/\D/g, "").slice(0, 8) } : {}),
            ...(np.teacherRoleType ? { teacherRoleType: String(np.teacherRoleType).toUpperCase() } : {}),
            ...(np.whatsappNumber ? { whatsappNumber: String(np.whatsappNumber).replace(/\D/g, "").slice(0, 15) } : {}),
            ...(Array.isArray(np.selectedSubjects) ? { mataPelajaranDiampu: np.selectedSubjects } : {}),
            ...(typeof np.roleConfirmedLocked === "boolean" ? { roleConfirmedLocked: np.roleConfirmedLocked } : {}),
            ...(Number(np.roleConfirmedAtMs || 0) > 0 ? { roleConfirmedAtMs: Number(np.roleConfirmedAtMs) } : {})
          };
          if ((np.jenjangCode === "SD" || np.jenjangCode === "SMP" || np.jenjangCode === "SMA" || np.jenjangCode === "SMK") && state.user) {
            state.user.jenjang_code = np.jenjangCode;
          }
        }
      } catch {
        // ignore malformed setting
      }
    }
    if (state.user) {
      state.user.jenjang_code = resolveEffectiveJenjangWeb(state.user);
    }
    if (profileMetaRow?.value) {
      try {
        const parsed = JSON.parse(profileMetaRow.value);
        if (parsed && typeof parsed === "object") {
          cloudExtras = {
            ...cloudExtras,
            kepalaSekolah: parsed.kepalaSekolah ?? "",
            nipKepalaSekolah: parsed.nipKepalaSekolah ?? "",
            kota: parsed.kota ?? "",
            academicYear: parsed.academicYear || "2026/2027",
            semester: parsed.semester || "Semester 1 (Ganjil)",
            ...(parsed.npsn ? { npsn: String(parsed.npsn).replace(/\D/g, "").slice(0, 8) } : {}),
            ...(parsed.teacherRoleType ? { teacherRoleType: String(parsed.teacherRoleType).toUpperCase() } : {}),
            ...(parsed.whatsappNumber ? { whatsappNumber: String(parsed.whatsappNumber).replace(/\D/g, "").slice(0, 15) } : {}),
            ...(typeof parsed.isGuruKelasSd === "boolean" ? { isGuruKelasSd: parsed.isGuruKelasSd } : {}),
            ...(Array.isArray(parsed.mataPelajaranDiampu) ? { mataPelajaranDiampu: parsed.mataPelajaranDiampu } : {}),
            ...(parsed.roleConfirmedLocked === true ? { roleConfirmedLocked: true } : {}),
            ...(Number(parsed.roleConfirmedAtMs || 0) > 0 ? { roleConfirmedAtMs: Number(parsed.roleConfirmedAtMs) } : {})
          };
        }
      } catch {
        // ignore malformed setting
      }
    }
    saveLocalProfileExtras(uid, { ...cloudExtras, lastSyncMs: Date.now() });

    // Publish non-PII operational school snapshot for same-NPSN Principal monitoring
    const cleanOwnNpsn = String(cloudExtras.npsn || "").replace(/\D/g, "").slice(0, 8);
    if (cleanOwnNpsn.length === 8 && state.user) {
      const todayStr = todayIso();
      const stuCountByClass = new Map();
      for (const s of state.students) {
        stuCountByClass.set(s.classroom_id, (stuCountByClass.get(s.classroom_id) || 0) + 1);
      }
      const roleType = resolveRegistrationRoleType(state.user, cloudExtras);
      const jenjangCode = resolveEffectiveJenjangWeb(state.user);
      const subjectsArr = Array.isArray(cloudExtras.mataPelajaranDiampu) ? cloudExtras.mataPelajaranDiampu : [];
      const subjectsSummary = roleType === "KEPALA_SEKOLAH"
        ? "Kepala Sekolah"
        : roleType === "GURU_BK"
        ? "Bimbingan & Konseling"
        : roleType === "GURU_KELAS"
        ? `Guru Kelas ${jenjangCode} (${subjectsArr.length} mapel)`
        : subjectsArr.slice(0, 2).join(", ");
      const operationalPayload = {
        userId: uid,
        npsn: cleanOwnNpsn,
        fullName: state.user.full_name,
        nip: state.user.nip || "-",
        schoolName: state.user.school_name || "",
        jenjangCode,
        subjectsSummary,
        roleCode: state.user.role_code || "GURU",
        teacherRoleType: roleType,
        selectedSubjects: subjectsArr,
        whatsappNumber: cloudExtras.whatsappNumber || "",
        classroomsCount: state.classrooms.length,
        studentsCount: state.students.length,
        journalsCount: state.journals.length,
        todayJournalsCount: state.journals.filter((j) => j.date_iso === todayStr).length,
        todayAttendanceCount: state.attendance.filter((a) => a.date_iso === todayStr).length,
        todayAttendanceSummary: {
          hadir: state.attendance.filter((a) => a.date_iso === todayStr && a.status_code === "HADIR").length,
          sakit: state.attendance.filter((a) => a.date_iso === todayStr && a.status_code === "SAKIT").length,
          izin: state.attendance.filter((a) => a.date_iso === todayStr && a.status_code === "IZIN").length,
          alpa: state.attendance.filter((a) => a.date_iso === todayStr && a.status_code === "ALPA").length
        },
        documentsCount: state.documents.length,
        lastUpdatedDateIso: todayStr,
        classrooms: state.classrooms.slice(0, 60).map((c) => ({
          name: String(c.name || "").trim().slice(0, 60),
          gradeLevel: String(c.grade_level || "").trim().slice(0, 40),
          studentsCount: stuCountByClass.get(c.id) || 0
        })),
        schedules: state.schedules.slice(0, 150).map((s) => ({
          dayOrder: Number(s.day_order) || 1,
          startTime: String(s.start_time || "").trim().slice(0, 12),
          endTime: String(s.end_time || "").trim().slice(0, 12),
          classroomName: String(s.classroom_name || "").trim().slice(0, 60),
          subject: String(s.subject || "").trim().slice(0, 80),
          room: String(s.room || "").trim().slice(0, 40)
        })),
        ...(cloudExtras.roleConfirmedLocked ? {
          roleConfirmedLocked: true,
          roleConfirmedAtMs: Number(cloudExtras.roleConfirmedAtMs || 0) || Date.now()
        } : {}),
        updatedAtMs: Date.now()
      };
      sb.upsert("dsaku_app_settings", {
        key: `school_npsn_user_${uid}`,
        value: JSON.stringify(operationalPayload),
        updated_by: state.user.full_name,
        updated_at_ms: Date.now()
      }, "key").catch(() => {});
    }
    const latestExtras = getLocalProfileExtras(uid);
    if (
      state.user &&
      state.user.role_code !== "ADMIN" &&
      state.user.status_code === "APPROVED" &&
      !latestExtras.roleConfirmedLocked &&
      sessionStorage.getItem(`dsaku_role_prompt_dismissed_${uid}`) !== "1"
    ) {
      setTimeout(() => openRoleConfirmationModalWeb(state, actions), 250);
    }
    const savedAt = saveOfflineSnapshot(uid, state);
    if (savedAt) state.lastOfflineSnapshotMs = savedAt;
  } catch (err) {
    if (isNetworkError(err)) {
      state.online = navigator.onLine !== false;
      const loaded = applyOfflineSnapshot(state.user?.id);
      showToast(
        loaded
          ? "Koneksi terputus — Menampilkan data tersimpan di laptop."
          : "Koneksi internet terputus. Coba sinkronkan lagi saat online.",
        "info"
      );
    } else {
      showToast(err.message || "Gagal menyinkronkan data dari Database.", "error");
    }
  } finally {
    updatePendingSyncCount();
    state.loading = false;
    render();
  }
}

function logout() {
  const unsyncedWarning = state.pendingSyncCount > 0
    ? `<p style="margin:10px 0 0;color:var(--amber-fg);font-weight:700;font-size:12.5px;">⚠ Masih ada ${state.pendingSyncCount} perubahan offline yang belum terkirim ke Cloud. Sambungkan internet sebelum keluar agar perubahan tersebut tersinkron.</p>`
    : "";
  openModal({
    title: "Keluar dari Aplikasi?",
    bodyHtml: `<p class="muted" style="margin:0;">Anda akan keluar dari sesi D'SAKU GURU Web dan kembali ke halaman masuk. Semua data tersinkron tetap aman di Database.</p>${unsyncedWarning}`,
    footerHtml: `<button type="button" class="btn btn-outline" id="m-cancel">Batal</button><button type="button" class="btn btn-danger" id="m-logout">Keluar</button>`,
    onMount: ({ close }) => {
      document.getElementById("m-cancel")?.addEventListener("click", close);
      document.getElementById("m-logout")?.addEventListener("click", () => {
        close();
        state.user = null;
        state.menuOpen = false;
        state.activePage = "dashboard";
        clearLoadedData();
        localStorage.removeItem(LS_SESSION_KEY);
        render();
      });
    }
  });
}

function openNotificationsModal() {
  const isAdmin = state.user?.role_code === "ADMIN";
  state.readAnnouncementIds = loadReadAnnouncementIds(state.user?.id);
  const items = getVisibleAnnouncementsForUser(state.user);
  const unreadItems = getUnreadAnnouncementsForUser(state.user);
  openModal({
    title: isAdmin ? "Notifikasi, Masukan & Pengumuman" : "Notifikasi & Pengumuman Sekolah",
    bodyHtml: items.length === 0
      ? `<div class="muted">Belum ada pengumuman dari Admin.</div>`
      : `<div class="stack" style="gap:10px;">
          ${unreadItems.length > 0 ? `
            <div class="row-between">
              <span class="pill pill-rose">${unreadItems.length} belum dibaca</span>
              <button type="button" class="btn btn-outline btn-sm" id="btn-mark-all-notif-read">✓ Tandai Semua Dibaca</button>
            </div>
          ` : ""}
          ${items.map((a) => {
            const isUnread = a.author_user_id !== state.user?.id && !state.readAnnouncementIds.has(a.id);
            return `
              <div class="card-soft" data-notif-read-id="${esc(a.id)}" style="${isUnread ? "border:1.5px solid rgba(225,29,72,0.45);cursor:pointer;" : ""}">
                <div class="row-between">
                  <strong>${isUnread ? `<span class="pill pill-rose" style="margin-right:6px;font-size:10px;padding:1px 7px;">BARU</span>` : ""}${a.pinned ? "📌 " : ""}${esc(a.title)}</strong>
                  <span class="muted" style="font-size:11px;">${esc(formatShortDate(a.created_at_ms))}</span>
                </div>
                <div class="muted" style="margin-top:4px;white-space:pre-line;">${esc(a.message)}</div>
                <div class="muted" style="font-size:11px;margin-top:4px;">Pengirim: ${esc(a.author_name)}</div>
              </div>
            `;
          }).join("")}
        </div>`,
    onMount: ({ close }) => {
      document.getElementById("btn-mark-all-notif-read")?.addEventListener("click", () => {
        markAllAnnouncementsReadWeb();
        close();
        render();
        showToast("Semua pesan ditandai sudah dibaca.", "success");
      });
      document.querySelectorAll("[data-notif-read-id]").forEach((el) => {
        el.addEventListener("click", () => {
          const id = el.dataset.notifReadId;
          if (id && !state.readAnnouncementIds.has(id)) {
            markAnnouncementReadWeb(id);
            el.style.border = "";
            el.querySelector(".pill-rose")?.remove();
            render();
          }
        });
      });
    }
  });
}

/* ==========================================================================
   AUTH SCREEN (1:1 Android AuthScreen.kt — Official Logo + Claymorphic Hero)
   ========================================================================== */
let authIntroHasPlayed = false;
let authIntroTimerIds = [];

function clearAuthIntroTimers() {
  authIntroTimerIds.forEach((id) => clearTimeout(id));
  authIntroTimerIds = [];
}

function shouldShowDoorIntro() {
  try {
    sessionStorage.removeItem("dsaku_auth_intro_done");
  } catch {
    // ignore storage errors
  }
  return !authIntroHasPlayed;
}

function markDoorIntroDone() {
  authIntroHasPlayed = true;
}

let heroStageTimers = [];
let heroCyclistRafId = null;

function clearHeroStageTimers() {
  heroStageTimers.forEach((id) => clearTimeout(id));
  heroStageTimers = [];
  if (heroCyclistRafId !== null) {
    cancelAnimationFrame(heroCyclistRafId);
    heroCyclistRafId = null;
  }
}

function renderDoorIntroOverlay() {
  return `
    <div class="door-intro-overlay logo-intro-overlay" id="door-intro-overlay" role="dialog" aria-label="Animasi Logo D'SAKU GURU">
      <div class="logo-intro-center">
        <div class="logo-intro-ring ring-outer" aria-hidden="true"></div>
        <div class="logo-intro-ring ring-inner" aria-hidden="true"></div>
        <span class="door-sparkle lsp-1" aria-hidden="true">✦</span>
        <span class="door-sparkle lsp-2" aria-hidden="true">✧</span>
        <span class="door-sparkle lsp-3" aria-hidden="true">✦</span>
        <span class="door-sparkle lsp-4" aria-hidden="true">✧</span>

        <div class="logo-intro-badge">
          <img src="./assets/logo_dsaku_guru.png" alt="Logo Resmi D'SAKU GURU" />
        </div>
        <div class="logo-intro-title">D'SAKU GURU</div>
        <div class="logo-intro-tagline">Semua Urusan Guru, Cukup Dari Saku</div>
      </div>

      <div class="door-intro-hud">
        <button type="button" class="door-intro-skip" id="door-intro-skip">Lewati →</button>
      </div>
    </div>
  `;
}

function renderHeroTeacherStage() {
  return `
    <div class="hero-teacher-stage" id="hero-teacher-stage" aria-hidden="true">
      <div class="hero-stage-floor"></div>
      <div class="hs-track-line"></div>
      <div class="hs-center-glow"></div>
      <span class="hs-sparkle hs-1">✦</span>
      <span class="hs-sparkle hs-2">✧</span>
      <span class="hs-sparkle hs-3">✦</span>
      <span class="hs-sparkle hs-4">✧</span>

      <div class="hs-center-logo-card">
        <img src="./assets/logo_dsaku_guru.png" alt="Logo Resmi D'SAKU GURU" />
      </div>

      <div class="hs-cyclist" id="hs-cyclist">
        <svg viewBox="0 0 150 170" class="cyclist-svg" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <radialGradient id="hsSkinGrad" cx="35%" cy="30%" r="68%">
              <stop offset="0%" stop-color="#FFE0C8" />
              <stop offset="60%" stop-color="#F4C2A1" />
              <stop offset="100%" stop-color="#D99870" />
            </radialGradient>
            <linearGradient id="hsBlazerGrad" x1="0%" y1="0%" x2="100%" y2="0%">
              <stop offset="0%" stop-color="#C084FC" />
              <stop offset="50%" stop-color="#9F5BFF" />
              <stop offset="100%" stop-color="#5B21B6" />
            </linearGradient>
          </defs>

          <!-- Ground shadow spanning both wheels -->
          <ellipse cx="76" cy="162" rx="54" ry="5.5" fill="rgba(25,9,62,0.36)" />

          <!-- Subtle motion wind lines -->
          <g id="cyc-wind">
            <line id="cyc-wind-1" x1="2" y1="96" x2="17" y2="96" stroke="rgba(255,255,255,0.48)" stroke-width="2.2" stroke-linecap="round" />
            <line id="cyc-wind-2" x1="6" y1="74" x2="19" y2="74" stroke="rgba(245,183,39,0.58)" stroke-width="2" stroke-linecap="round" />
          </g>

          <g id="cyc-bike-tilt">
            <!-- Back leg (morphs seamlessly from back pedal -> ground support foot) -->
            <path id="cyc-back-leg" d="M56 92 L68 116 L64 134" stroke="#2A1B52" stroke-width="9.2" stroke-linecap="round" stroke-linejoin="round" fill="none" />
            <ellipse id="cyc-back-shoe" cx="69" cy="136" rx="9" ry="4.5" fill="#180F33" />

            <!-- Rear spoked wheel -->
            <g id="cyc-wheel-rear">
              <circle cx="40" cy="140" r="21" fill="none" stroke="#1A1033" stroke-width="5.2" />
              <circle cx="40" cy="140" r="18" fill="none" stroke="#F5B727" stroke-width="2.1" />
              <line x1="40" y1="122" x2="40" y2="158" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <line x1="22" y1="140" x2="58" y2="140" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <line x1="27" y1="127" x2="53" y2="153" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <line x1="53" y1="127" x2="27" y2="153" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <circle cx="55" cy="140" r="2.4" fill="#F5B727" />
              <circle cx="40" cy="140" r="3.4" fill="#FFFFFF" />
            </g>

            <!-- Front spoked wheel -->
            <g id="cyc-wheel-front">
              <circle cx="114" cy="140" r="21" fill="none" stroke="#1A1033" stroke-width="5.2" />
              <circle cx="114" cy="140" r="18" fill="none" stroke="#F5B727" stroke-width="2.1" />
              <line x1="114" y1="122" x2="114" y2="158" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <line x1="96" y1="140" x2="132" y2="140" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <line x1="101" y1="127" x2="127" y2="153" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <line x1="127" y1="127" x2="101" y2="153" stroke="rgba(255,255,255,0.58)" stroke-width="1.2" />
              <circle cx="129" cy="140" r="2.4" fill="#F5B727" />
              <circle cx="114" cy="140" r="3.4" fill="#FFFFFF" />
            </g>

            <!-- Cruiser bicycle frame, headlight, rear fender, saddle & handlebar -->
            <path d="M19 130 A24 24 0 0 1 56 121" fill="none" stroke="rgba(245,183,39,0.85)" stroke-width="2.6" stroke-linecap="round" />
            <line x1="40" y1="140" x2="73" y2="141" stroke="#7C3AED" stroke-width="4.2" stroke-linecap="round" />
            <line x1="40" y1="140" x2="58" y2="108" stroke="#C084FC" stroke-width="4.2" stroke-linecap="round" />
            <line x1="73" y1="141" x2="58" y2="108" stroke="#C084FC" stroke-width="4.2" stroke-linecap="round" />
            <line x1="58" y1="108" x2="102" y2="103" stroke="#C084FC" stroke-width="4.4" stroke-linecap="round" />
            <line x1="73" y1="141" x2="104" y2="112" stroke="#7C3AED" stroke-width="4.2" stroke-linecap="round" />
            <line x1="102" y1="100" x2="114" y2="140" stroke="#E9D5FF" stroke-width="4" stroke-linecap="round" />
            <circle cx="109" cy="106" r="3.6" fill="#FDE68A" />
            <line x1="58" y1="108" x2="55" y2="96" stroke="#FFFFFF" stroke-width="3.2" stroke-linecap="round" />
            <rect x="43" y="92" width="23" height="8" rx="4" fill="#78350F" />
            <rect x="46" y="92.5" width="17" height="3" rx="1.5" fill="#B45309" />
            <line x1="102" y1="100" x2="104" y2="85" stroke="#FFFFFF" stroke-width="3.4" stroke-linecap="round" />
            <line x1="104" y1="85" x2="94" y2="87" stroke="#FFFFFF" stroke-width="3.4" stroke-linecap="round" />
            <rect x="89" y="84" width="10" height="5.5" rx="2.75" fill="#78350F" />
            <circle cx="103" cy="81" r="3" fill="#F5B727" />

            <!-- Crankset gear & front pedal -->
            <circle cx="73" cy="141" r="6.5" fill="#F5B727" />
            <circle cx="73" cy="141" r="2.8" fill="#1A1033" />
            <line id="cyc-crank-arm" x1="73" y1="141" x2="73" y2="152" stroke="#FFFFFF" stroke-width="2.6" stroke-linecap="round" />
            <rect id="cyc-pedal" x="67" y="150" width="12" height="5" rx="2.5" fill="#1A1033" />

            <!-- Front leg (always stays locked continuously to the front pedal) -->
            <path id="cyc-front-leg" d="M58 92 L76 117 L73 145" stroke="#3D2778" stroke-width="9.5" stroke-linecap="round" stroke-linejoin="round" fill="none" />
            <ellipse id="cyc-front-shoe" cx="78" cy="147" rx="9.5" ry="4.8" fill="#180F33" />

            <!-- SINGLE UNIFIED UPPER BODY RIG (smoothly turns upright, widens chest, lifts arm & waves!) -->
            <g id="cyc-upper">
              <!-- Back arm stays pinned to handlebar grip -->
              <path id="cyc-back-arm" d="M64 62 Q78 78 94 86" stroke="#5B21B6" stroke-width="8" stroke-linecap="round" fill="none" />
              <circle id="cyc-back-hand" cx="94" cy="86" r="4.6" fill="#F4C2A1" />

              <!-- Morphing violet blazer torso -->
              <path id="cyc-torso" d="M44 58 Q58 50 72 58 L71 95 L45 95 Z" fill="url(#hsBlazerGrad)" />
              <path id="cyc-shirt" d="M60 53 L68 53 L66 86 L61 86 Z" fill="#FFFFFF" />
              <path id="cyc-tie" d="M63 56 L66 56 L67 74 L64.5 79 L62 74 Z" fill="#F5B727" />
              <circle id="cyc-pin" cx="70" cy="68" r="0" fill="#FDE68A" />

              <!-- Morphing neck & head -->
              <rect id="cyc-neck" x="53.5" y="42" width="10" height="12" rx="4" fill="#E8A67E" />
              <circle id="cyc-head" cx="59" cy="30" r="16" fill="url(#hsSkinGrad)" />
              <path id="cyc-hair" d="M42 29 C42 12 76 12 76 28 C73 21 66 17 58 18 C51 19 45 23 42 29 Z" fill="#2A1D3D" />

              <!-- Cheeks, glasses, bridge, pupils & smile turning smoothly side -> front -->
              <ellipse id="cyc-cheek-r" cx="67" cy="35" rx="3.2" ry="1.9" fill="rgba(244,63,94,0.24)" />
              <ellipse id="cyc-cheek-l" cx="50" cy="35" rx="3.2" ry="1.9" fill="rgba(244,63,94,0)" />
              <ellipse id="cyc-lens-l" cx="62" cy="30" rx="1" ry="4.3" fill="none" stroke="#2A1D3D" stroke-width="1.8" opacity="0" />
              <circle id="cyc-pupil-l" cx="62" cy="30" r="1.6" fill="#2A1D3D" opacity="0" />
              <line id="cyc-bridge" x1="58" y1="30" x2="62" y2="30" stroke="#2A1D3D" stroke-width="1.6" opacity="0" />
              <circle id="cyc-lens-r" cx="66.5" cy="30" r="4.3" fill="none" stroke="#2A1D3D" stroke-width="1.8" />
              <circle id="cyc-pupil-r" cx="67.5" cy="30" r="1.65" fill="#2A1D3D" />
              <path id="cyc-smile" d="M64 36.5 Q68 40.5 72 36" stroke="#8C4B35" stroke-width="1.9" stroke-linecap="round" fill="none" />

              <!-- Front arm lifts seamlessly off handlebar & waves open friendly palm -->
              <path id="cyc-front-arm" d="M64 62 L81 75 L94 86" stroke="#D8B4FE" stroke-width="8.4" stroke-linecap="round" stroke-linejoin="round" fill="none" />
              <g id="cyc-palm-group" transform="translate(94 86)">
                <rect id="cyc-palm" x="-5" y="-5" width="10" height="10" rx="4.2" fill="#F4C2A1" />
                <g id="cyc-fingers" opacity="0">
                  <line x1="-4.2" y1="-4.5" x2="-5.4" y2="-12.5" stroke="#FFE0C8" stroke-width="2.6" stroke-linecap="round" />
                  <line x1="-1.4" y1="-5" x2="-1.6" y2="-14.2" stroke="#FFE0C8" stroke-width="2.6" stroke-linecap="round" />
                  <line x1="1.6" y1="-5" x2="2.1" y2="-13.6" stroke="#FFE0C8" stroke-width="2.6" stroke-linecap="round" />
                  <line x1="4.4" y1="-4" x2="5.8" y2="-10.8" stroke="#FFE0C8" stroke-width="2.6" stroke-linecap="round" />
                  <line x1="5.2" y1="0.5" x2="10.2" y2="-3" stroke="#FFE0C8" stroke-width="2.7" stroke-linecap="round" />
                </g>
                <text id="cyc-sp1" x="-16" y="-12" font-size="11" fill="#F5B727" opacity="0">✦</text>
                <text id="cyc-sp2" x="8" y="-15" font-size="9" fill="#FFFFFF" opacity="0">✧</text>
              </g>
            </g>
          </g>
        </svg>
      </div>
    </div>
  `;
}

function startHeroCyclistLoop() {
  const stage = document.getElementById("hero-teacher-stage");
  const cyclist = document.getElementById("hs-cyclist");
  if (!stage || !cyclist) return;

  const $ = (id) => document.getElementById(id);
  const el = {
    wind: $("cyc-wind"),
    wind1: $("cyc-wind-1"),
    wind2: $("cyc-wind-2"),
    tilt: $("cyc-bike-tilt"),
    backLeg: $("cyc-back-leg"),
    backShoe: $("cyc-back-shoe"),
    wheelR: $("cyc-wheel-rear"),
    wheelF: $("cyc-wheel-front"),
    crankArm: $("cyc-crank-arm"),
    pedal: $("cyc-pedal"),
    frontLeg: $("cyc-front-leg"),
    frontShoe: $("cyc-front-shoe"),
    upper: $("cyc-upper"),
    backArm: $("cyc-back-arm"),
    backHand: $("cyc-back-hand"),
    torso: $("cyc-torso"),
    shirt: $("cyc-shirt"),
    tie: $("cyc-tie"),
    pin: $("cyc-pin"),
    neck: $("cyc-neck"),
    head: $("cyc-head"),
    hair: $("cyc-hair"),
    cheekR: $("cyc-cheek-r"),
    cheekL: $("cyc-cheek-l"),
    lensL: $("cyc-lens-l"),
    pupilL: $("cyc-pupil-l"),
    bridge: $("cyc-bridge"),
    lensR: $("cyc-lens-r"),
    pupilR: $("cyc-pupil-r"),
    smile: $("cyc-smile"),
    frontArm: $("cyc-front-arm"),
    palmGroup: $("cyc-palm-group"),
    palm: $("cyc-palm"),
    fingers: $("cyc-fingers"),
    sp1: $("cyc-sp1"),
    sp2: $("cyc-sp2")
  };

  const lerp = (a, b, f) => a + (b - a) * f;
  const clamp = (x, lo = 0, hi = 1) => Math.max(lo, Math.min(hi, x));
  const easeOutQuad = (x) => 1 - (1 - x) * (1 - x);
  const easeInQuad = (x) => x * x;
  const easeInOutSine = (x) => -(Math.cos(Math.PI * x) - 1) / 2;

  const crankX = 73, crankY = 141, crankLen = 11;
  const gripX = 94, gripY = 86;
  const DURATION = 10500;
  const reducedMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  function renderFrame(t) {
    const stageW = stage.clientWidth || 360;
    const bikeW = 128;
    const scale = bikeW / 150;
    const logoLeft = (stageW - 96) / 2;
    const stopLeft = Math.max(-12, logoLeft - 138 * scale - 4);
    const startLeft = -bikeW - 14;
    const endLeft = stageW + 20;

    // Overlapping smooth easeInOutSine blends (zero jump, zero ghosting!)
    let poseBlend = 0;
    if (t >= 0.22 && t < 0.34) poseBlend = easeInOutSine((t - 0.22) / 0.12);
    else if (t >= 0.34 && t < 0.54) poseBlend = 1;
    else if (t >= 0.54 && t < 0.67) poseBlend = 1 - easeInOutSine((t - 0.54) / 0.13);

    let armWaveBlend = 0;
    if (t >= 0.25 && t < 0.36) armWaveBlend = easeInOutSine((t - 0.25) / 0.11);
    else if (t >= 0.36 && t < 0.54) armWaveBlend = 1;
    else if (t >= 0.54 && t < 0.65) armWaveBlend = 1 - easeInOutSine((t - 0.54) / 0.11);

    let footGroundBlend = 0;
    if (t >= 0.23 && t < 0.33) footGroundBlend = easeInOutSine((t - 0.23) / 0.10);
    else if (t >= 0.33 && t < 0.55) footGroundBlend = 1;
    else if (t >= 0.55 && t < 0.65) footGroundBlend = 1 - easeInOutSine((t - 0.55) / 0.10);

    const wp = clamp((t - 0.30) / 0.28);
    const waveOsc = armWaveBlend > 0.01 ? Math.sin(wp * 5 * Math.PI) * armWaveBlend : 0;

    let leftPx;
    if (t < 0.28) leftPx = lerp(startLeft, stopLeft, easeOutQuad(t / 0.28));
    else if (t < 0.59) leftPx = stopLeft;
    else leftPx = lerp(stopLeft, endLeft, easeInQuad((t - 0.59) / 0.41));
    cyclist.style.left = `${leftPx.toFixed(2)}px`;

    // Roll-matched wheel & crank angles so tires never skid
    const traveled = t < 0.28
      ? (leftPx - startLeft)
      : t < 0.59
        ? (stopLeft - startLeft)
        : (stopLeft - startLeft) + (leftPx - stopLeft);
    const wheelRpx = 21 * scale;
    const wheelDeg = (traveled / (2 * Math.PI * wheelRpx)) * 360;
    const crankRad = (traveled / (2 * Math.PI * (wheelRpx * 1.38))) * 2 * Math.PI;

    el.wheelR?.setAttribute("transform", `rotate(${wheelDeg.toFixed(1)} 40 140)`);
    el.wheelF?.setAttribute("transform", `rotate(${wheelDeg.toFixed(1)} 114 140)`);

    const fPedX = crankX + Math.cos(crankRad) * crankLen;
    const fPedY = crankY + Math.sin(crankRad) * crankLen;
    const bPedX = crankX + Math.cos(crankRad + Math.PI) * crankLen;
    const bPedY = crankY + Math.sin(crankRad + Math.PI) * crankLen;
    el.crankArm?.setAttribute("x2", fPedX.toFixed(1));
    el.crankArm?.setAttribute("y2", fPedY.toFixed(1));
    el.pedal?.setAttribute("x", (fPedX - 6).toFixed(1));
    el.pedal?.setAttribute("y", (fPedY - 2.5).toFixed(1));

    // Gentle wind lines fade cleanly when braking
    const windAlpha = clamp(1 - poseBlend * 1.6) * 0.9;
    el.wind?.setAttribute("opacity", windAlpha.toFixed(2));
    const dashShift = (t * 80) % 10;
    el.wind1?.setAttribute("transform", `translate(${(-dashShift).toFixed(1)} 0)`);
    el.wind2?.setAttribute("transform", `translate(${(-dashShift * 0.7).toFixed(1)} 0)`);

    // Subtle brake dip
    const brakeTilt = (t >= 0.22 && t <= 0.28) ? -Math.sin(((t - 0.22) / 0.06) * Math.PI) * 2.4 : 0;
    el.tilt?.setAttribute("transform", `rotate(${brakeTilt.toFixed(2)} 114 160)`);

    // Soft riding bob blends into calm gentle breathing while stopped
    const bob = Math.abs(Math.sin(crankRad)) * 2.4 * (1 - poseBlend) + Math.sin(t * 14) * 0.9 * poseBlend;
    const hipX = lerp(57, 60, poseBlend);
    const hipY = 92 - bob;

    // Back leg morphs seamlessly pedal -> ground foot
    const bHipX = hipX - lerp(1, 7, poseBlend);
    const bFootX = lerp(bPedX, 44, footGroundBlend);
    const bFootY = lerp(bPedY, 155, footGroundBlend);
    const bKneeX = (bHipX + bFootX) / 2 + lerp(11, -2, footGroundBlend);
    const bKneeY = (hipY + bFootY) / 2 - 4;
    el.backLeg?.setAttribute("d", `M${bHipX.toFixed(1)} ${hipY.toFixed(1)} L${bKneeX.toFixed(1)} ${bKneeY.toFixed(1)} L${bFootX.toFixed(1)} ${(bFootY - 2).toFixed(1)}`);
    el.backShoe?.setAttribute("cx", (bFootX + lerp(4, -2, footGroundBlend)).toFixed(1));
    el.backShoe?.setAttribute("cy", bFootY.toFixed(1));

    // Front leg stays pinned continuously on front pedal
    const fHipX = hipX + lerp(1, 6, poseBlend);
    const fKneeX = (fHipX + fPedX) / 2 + lerp(12, 7, poseBlend);
    const fKneeY = (hipY + fPedY) / 2 - 4;
    el.frontLeg?.setAttribute("d", `M${fHipX.toFixed(1)} ${hipY.toFixed(1)} L${fKneeX.toFixed(1)} ${fKneeY.toFixed(1)} L${fPedX.toFixed(1)} ${(fPedY - 2).toFixed(1)}`);
    el.frontShoe?.setAttribute("cx", (fPedX + 4.5).toFixed(1));
    el.frontShoe?.setAttribute("cy", (fPedY - 1).toFixed(1));

    // Unified upper body tilt upright smoothly (13deg -> 0deg)
    const tiltDeg = lerp(13, 0, poseBlend);
    el.upper?.setAttribute("transform", `rotate(${tiltDeg.toFixed(2)} ${hipX.toFixed(1)} ${hipY.toFixed(1)})`);

    const halfSW = lerp(13, 20.5, poseBlend);
    const halfWW = lerp(12, 16.5, poseBlend);
    const shY = hipY - lerp(33, 35, poseBlend);

    // Transform handlebar grip into upper-body local coords so back hand NEVER slips!
    const gRad = (-tiltDeg * Math.PI) / 180;
    const dx = gripX - hipX, dy = gripY - hipY;
    const lgX = hipX + dx * Math.cos(gRad) - dy * Math.sin(gRad);
    const lgY = hipY + dx * Math.sin(gRad) + dy * Math.cos(gRad);

    const bShX = hipX + lerp(5, halfSW - 4, poseBlend);
    const bShY = shY + 5;
    const bElX = (bShX + lgX) / 2 + 3;
    const bElY = (bShY + lgY) / 2 + 5;
    el.backArm?.setAttribute("d", `M${bShX.toFixed(1)} ${bShY.toFixed(1)} Q${bElX.toFixed(1)} ${bElY.toFixed(1)} ${lgX.toFixed(1)} ${lgY.toFixed(1)}`);
    el.backHand?.setAttribute("cx", lgX.toFixed(1));
    el.backHand?.setAttribute("cy", lgY.toFixed(1));

    // Morphing blazer torso
    el.torso?.setAttribute("d", `M${(hipX - halfSW).toFixed(1)} ${shY.toFixed(1)} Q${hipX.toFixed(1)} ${(shY - 7).toFixed(1)} ${(hipX + halfSW).toFixed(1)} ${shY.toFixed(1)} L${(hipX + halfWW).toFixed(1)} ${(hipY + 5).toFixed(1)} L${(hipX - halfWW).toFixed(1)} ${(hipY + 5).toFixed(1)} Z`);

    // Shirt V-neck & golden tie glide smoothly to center chest
    const fcX = hipX + lerp(6.8, 0, poseBlend);
    const sTop = lerp(3.6, 8.6, poseBlend);
    const sBot = lerp(2.2, 4.0, poseBlend);
    el.shirt?.setAttribute("d", `M${(fcX - sTop).toFixed(1)} ${(shY - 1).toFixed(1)} L${(fcX + sTop).toFixed(1)} ${(shY - 1).toFixed(1)} L${(fcX + sBot).toFixed(1)} ${(hipY - 4).toFixed(1)} L${(fcX - sBot).toFixed(1)} ${(hipY - 4).toFixed(1)} Z`);
    const tW = lerp(1.8, 3.2, poseBlend);
    el.tie?.setAttribute("d", `M${(fcX - tW * 0.7).toFixed(1)} ${(shY + 2).toFixed(1)} L${(fcX + tW * 0.7).toFixed(1)} ${(shY + 2).toFixed(1)} L${(fcX + tW).toFixed(1)} ${(hipY - 12).toFixed(1)} L${fcX.toFixed(1)} ${(hipY - 6).toFixed(1)} L${(fcX - tW).toFixed(1)} ${(hipY - 12).toFixed(1)} Z`);
    el.pin?.setAttribute("cx", (hipX + 10.5).toFixed(1));
    el.pin?.setAttribute("cy", (shY + 12).toFixed(1));
    el.pin?.setAttribute("r", (poseBlend > 0.1 ? clamp((poseBlend - 0.1) / 0.6) * 2.8 : 0).toFixed(2));

    // Neck & head turn smoothly
    const headX = hipX + lerp(1.5, 0, poseBlend);
    const headY = shY - lerp(23, 25, poseBlend);
    const headR = lerp(15.5, 17.2, poseBlend);
    el.neck?.setAttribute("x", (hipX - 5).toFixed(1));
    el.neck?.setAttribute("y", (shY - 11).toFixed(1));
    el.head?.setAttribute("cx", headX.toFixed(1));
    el.head?.setAttribute("cy", headY.toFixed(1));
    el.head?.setAttribute("r", headR.toFixed(1));
    el.hair?.setAttribute("d", `M${(headX - headR * 1.03).toFixed(1)} ${(headY - 1).toFixed(1)} C${(headX - headR * 1.03).toFixed(1)} ${(headY - headR * 1.25).toFixed(1)} ${(headX + headR * 1.03).toFixed(1)} ${(headY - headR * 1.25).toFixed(1)} ${(headX + headR * 1.03).toFixed(1)} ${(headY - 2).toFixed(1)} C${(headX + headR * 0.85).toFixed(1)} ${(headY - headR * 0.56).toFixed(1)} ${(headX + headR * 0.42).toFixed(1)} ${(headY - headR * 0.78).toFixed(1)} ${headX.toFixed(1)} ${(headY - headR * 0.75).toFixed(1)} C${(headX - headR * 0.45).toFixed(1)} ${(headY - headR * 0.72).toFixed(1)} ${(headX - headR * 0.85).toFixed(1)} ${(headY - headR * 0.48).toFixed(1)} ${(headX - headR * 1.03).toFixed(1)} ${(headY - 1).toFixed(1)} Z`);

    // Glasses, pupils, rosy cheeks & smile glide seamlessly into front view
    const eyeY = headY - 1.5;
    const rEyeX = headX + lerp(7.8, 6.2, poseBlend);
    const lEyeX = headX + lerp(4.5, -6.2, poseBlend);
    const farOp = poseBlend > 0.08 ? clamp((poseBlend - 0.08) / 0.55) : 0;
    const farRx = lerp(0.9, 4.3, poseBlend);

    el.cheekR?.setAttribute("cx", (rEyeX + 1.5).toFixed(1));
    el.cheekR?.setAttribute("cy", (headY + 5).toFixed(1));
    el.cheekL?.setAttribute("cx", (lEyeX - 1.5).toFixed(1));
    el.cheekL?.setAttribute("cy", (headY + 5).toFixed(1));
    el.cheekL?.setAttribute("fill", `rgba(244,63,94,${(0.28 * farOp).toFixed(2)})`);

    el.lensL?.setAttribute("cx", lEyeX.toFixed(1));
    el.lensL?.setAttribute("cy", eyeY.toFixed(1));
    el.lensL?.setAttribute("rx", farRx.toFixed(2));
    el.lensL?.setAttribute("opacity", farOp.toFixed(2));
    el.pupilL?.setAttribute("cx", lEyeX.toFixed(1));
    el.pupilL?.setAttribute("cy", eyeY.toFixed(1));
    el.pupilL?.setAttribute("opacity", farOp.toFixed(2));
    el.bridge?.setAttribute("x1", (lEyeX + farRx - 0.2).toFixed(1));
    el.bridge?.setAttribute("x2", (rEyeX - 4.1).toFixed(1));
    el.bridge?.setAttribute("y1", eyeY.toFixed(1));
    el.bridge?.setAttribute("y2", eyeY.toFixed(1));
    el.bridge?.setAttribute("opacity", farOp.toFixed(2));

    el.lensR?.setAttribute("cx", rEyeX.toFixed(1));
    el.lensR?.setAttribute("cy", eyeY.toFixed(1));
    el.pupilR?.setAttribute("cx", (rEyeX + lerp(0.9, 0, poseBlend)).toFixed(1));
    el.pupilR?.setAttribute("cy", eyeY.toFixed(1));

    const sL = headX + lerp(5.2, -6.2, poseBlend);
    const sR = headX + lerp(12.2, 6.2, poseBlend);
    const sDip = headY + lerp(9.5, 13.0, poseBlend);
    el.smile?.setAttribute("d", `M${sL.toFixed(1)} ${(headY + 5.8).toFixed(1)} Q${((sL + sR) / 2).toFixed(1)} ${sDip.toFixed(1)} ${sR.toFixed(1)} ${(headY + 5.8).toFixed(1)}`);

    // Front arm lifts smoothly off handlebar & waves open friendly palm
    const fShX = hipX + lerp(5.5, -halfSW + 4, poseBlend);
    const fShY = shY + 5;
    const gElX = (fShX + lgX) / 2 + 1;
    const gElY = (fShY + lgY) / 2 + 6;
    const wElX = hipX - 28;
    const wElY = shY + 13;
    const wWristBaseX = hipX - 31;
    const wWristBaseY = shY - 12;

    const waveDeg = waveOsc * 22;
    const wRad = (waveDeg * Math.PI) / 180;
    const wdx = wWristBaseX - wElX, wdy = wWristBaseY - wElY;
    const wWrX = wElX + wdx * Math.cos(wRad) - wdy * Math.sin(wRad);
    const wWrY = wElY + wdx * Math.sin(wRad) + wdy * Math.cos(wRad);

    const elX = lerp(gElX, wElX, armWaveBlend);
    const elY = lerp(gElY, wElY, armWaveBlend);
    const wrX = lerp(lgX, wWrX, armWaveBlend);
    const wrY = lerp(lgY, wWrY, armWaveBlend);

    el.frontArm?.setAttribute("d", `M${fShX.toFixed(1)} ${fShY.toFixed(1)} L${elX.toFixed(1)} ${elY.toFixed(1)} L${wrX.toFixed(1)} ${wrY.toFixed(1)}`);
    el.palmGroup?.setAttribute("transform", `translate(${wrX.toFixed(1)} ${wrY.toFixed(1)}) rotate(${(waveDeg * armWaveBlend).toFixed(1)})`);

    const pW = lerp(9.4, 11.4, armWaveBlend);
    const pH = lerp(9.4, 10.6, armWaveBlend);
    el.palm?.setAttribute("x", (-pW / 2).toFixed(1));
    el.palm?.setAttribute("y", (-pH / 2).toFixed(1));
    el.palm?.setAttribute("width", pW.toFixed(1));
    el.palm?.setAttribute("height", pH.toFixed(1));

    const fOp = armWaveBlend > 0.16 ? clamp((armWaveBlend - 0.16) / 0.65) : 0;
    el.fingers?.setAttribute("opacity", fOp.toFixed(2));
    el.fingers?.setAttribute("transform", `scale(${lerp(0.35, 1, fOp).toFixed(2)})`);

    const spOp = armWaveBlend > 0.6 ? clamp((armWaveBlend - 0.6) / 0.35) : 0;
    el.sp1?.setAttribute("opacity", (spOp * (0.65 + Math.abs(waveOsc) * 0.35)).toFixed(2));
    el.sp2?.setAttribute("opacity", (spOp * (0.55 + Math.abs(waveOsc) * 0.45)).toFixed(2));
  }

  if (reducedMotion) {
    renderFrame(0.44);
    return;
  }

  const startTs = performance.now();
  const tick = (now) => {
    if (!document.getElementById("hero-teacher-stage")) {
      heroCyclistRafId = null;
      return;
    }
    const t = ((now - startTs) % DURATION) / DURATION;
    renderFrame(t);
    heroCyclistRafId = requestAnimationFrame(tick);
  };
  renderFrame(0);
  heroCyclistRafId = requestAnimationFrame(tick);
}

function renderAuthScreen() {
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";
  const savedAccounts = getSavedLoginAccounts();
  const apkCfg = resolveAndroidApkConfig(state.appSettings);
  const androidApkDownloadUrl = apkCfg.downloadUrl;
  const androidApkFileName = apkCfg.fileName;
  const showIntro = shouldShowDoorIntro();

  return `
    <div class="auth-page ${showIntro ? "auth-intro-active" : "auth-revealed"}" id="auth-page-root">
      <div class="auth-wrap">
        <div class="auth-topbar">
          <button
            type="button"
            class="panduan-pill-btn"
            id="auth-download-android-btn"
            data-apk-url="${esc(androidApkDownloadUrl)}"
            data-apk-filename="${esc(androidApkFileName)}"
            title="Unduh Aplikasi Android (${esc(androidApkFileName)})"
          >📲 Unduh Versi Android</button>
          <div class="toolbar-group">
            <button type="button" class="icon-btn" id="auth-panduan-btn" aria-label="Panduan Aplikasi" title="Panduan Aplikasi">📖</button>
            <button type="button" class="icon-btn" id="auth-theme-btn" aria-label="Mode Siang/Malam" title="Mode Siang/Malam">${isDark ? "☀" : "🌙"}</button>
          </div>
        </div>

        <div class="auth-brand-hero auth-brand-hero-stage">
          ${renderHeroTeacherStage()}
          <h1 class="brand-title-gold">D'SAKU GURU</h1>
          <div class="brand-tagline-pill">Semua Urusan Guru, Cukup Dari Saku</div>
        </div>

        <div class="auth-card" id="auth-card">
          <div class="auth-tabs">
            <button class="auth-tab ${state.authTab === "login" ? "active" : ""}" data-auth-tab="login">Masuk Akun</button>
            <button class="auth-tab ${state.authTab === "register" ? "active" : ""}" data-auth-tab="register">Daftar Guru</button>
          </div>

          ${state.authTab === "login" ? `
            ${savedAccounts.length > 0 ? `
              <div class="muted" style="margin-bottom:6px;font-weight:700;">Akun tersimpan di perangkat ini:</div>
              <div class="saved-account-chips">
                ${savedAccounts.map((acc) => `
                  <button type="button" class="saved-account-chip" data-fill-email="${esc(acc.email)}">
                    👤 ${esc(acc.fullName || acc.email)}
                  </button>
                `).join("")}
              </div>
            ` : ""}
            <form id="login-form">
              <div class="field">
                <label>Email Terdaftar</label>
                <input class="input" type="email" name="email" id="login-email-input" required placeholder="nama@sekolah.sch.id" value="${esc(savedAccounts[0]?.email || "")}" />
              </div>
              <div class="field">
                <label>Kata Sandi</label>
                <div class="pw-wrap">
                  <input class="input" type="password" name="password" id="login-pw-input" required placeholder="••••••••" />
                  <button type="button" class="pw-toggle-btn" id="toggle-login-pw" aria-label="Lihat Sandi">👁</button>
                </div>
              </div>
              <div class="row-between" style="margin-bottom:14px;">
                <label style="display:flex;align-items:center;gap:7px;font-size:12.5px;font-weight:700;cursor:pointer;">
                  <input type="checkbox" name="remember" checked /> Ingat akun saya
                </label>
                <button type="button" class="btn btn-sm auth-link-btn" style="background:transparent;color:var(--primary);padding:4px 6px;" id="btn-forgot-pw">Lupa sandi?</button>
              </div>
              <button type="submit" class="btn btn-primary btn-auth-submit auth-btn-shimmer" id="login-submit-btn" style="width:100%;">LOGIN</button>
              <div style="margin-top:12px;padding-top:12px;border-top:1px solid var(--border);text-align:center;">
                <button type="button" class="btn btn-primary auth-btn-shimmer auth-btn-exam" id="btn-open-exam-qr" style="width:100%;">
                  🛡️ EXAM GO
                </button>
                <div class="muted" style="font-size:11px;margin-top:6px;">Ujian online anti-nyontek (QR Code &amp; semua link soal) tanpa login guru.</div>
              </div>
            </form>
          ` : `
            <form id="register-form">
              <div class="field"><label>Nama Lengkap &amp; Gelar</label><input class="input" name="full_name" required placeholder="cth: Budi Santoso, S.Pd." /></div>
              <div class="grid-2">
                <div class="field">
                  <label>Peran / Jenis Akun</label>
                  <select class="select" name="teacher_role_type" id="reg-role-select" required>
                    <option value="GURU_KELAS" selected>Guru Kelas</option>
                    <option value="GURU_MAPEL">Guru Mapel</option>
                    <option value="GURU_BK">Guru BK</option>
                    <option value="KEPALA_SEKOLAH">Kepala Sekolah</option>
                  </select>
                </div>
                <div class="field">
                  <label>Jenjang</label>
                  <select class="select" name="jenjang_code" id="reg-jenjang-select" required>
                    <option value="SD" selected>SD / MI</option>
                    <option value="SMP">SMP / MTs</option>
                    <option value="SMA">SMA / MA</option>
                    <option value="SMK">SMK / MAK</option>
                  </select>
                </div>
              </div>
              <div class="smart-autofill-box" id="reg-mapel-section" style="margin-bottom:12px;">
                <strong style="font-size:12.5px;color:var(--primary);">📚 Mata Pelajaran yang Diampu</strong>
                <div class="muted" id="reg-mapel-hint" style="font-size:11.5px;margin-top:4px;"></div>
                <div class="smart-chip-row" id="reg-mapel-chips"></div>
              </div>
              <div class="muted" style="font-size:11.5px;margin:-4px 0 10px;">Peran yang diajukan akan diverifikasi Admin sebelum akun aktif.</div>
              <div class="field"><label>Nama Sekolah</label><input class="input" name="school_name" required placeholder="cth: SDN 01 Nusantara" /></div>
              <div class="grid-2">
                <div class="field">
                  <label>NPSN Sekolah (8 Digit) *</label>
                  <input class="input" name="npsn" id="reg-npsn-input" inputmode="numeric" maxlength="8" pattern="\\d{8}" required placeholder="cth: 20219876" />
                </div>
                <div class="field">
                  <label>Nomor WA *</label>
                  <input class="input" name="whatsapp_number" id="reg-wa-input" inputmode="tel" required placeholder="cth: 081234567890" />
                </div>
              </div>
              <div class="field"><label>NIP (Opsional)</label><input class="input" name="nip" placeholder="-" /></div>
              <div class="field"><label>Email</label><input class="input" type="email" name="email" required /></div>
              <div class="field"><label>Kata Sandi (min. 6 karakter)</label><input class="input" type="password" name="password" minlength="6" required /></div>
              <button type="submit" class="btn btn-primary btn-auth-submit auth-btn-shimmer" style="width:100%;margin-top:6px;">Ajukan Pendaftaran</button>
            </form>
          `}

        </div>
      </div>
      ${showIntro ? renderDoorIntroOverlay() : ""}
    </div>
  `;
}

function bindAuthEvents() {
  clearAuthIntroTimers();
  clearHeroStageTimers();
  startHeroCyclistLoop();

  const introOverlay = document.getElementById("door-intro-overlay");
  const authRoot = document.getElementById("auth-page-root");
  if (introOverlay && authRoot) {
    const finishIntro = () => {
      clearAuthIntroTimers();
      markDoorIntroDone();
      authRoot.classList.remove("auth-intro-active");
      authRoot.classList.add("auth-revealed");
      introOverlay.classList.add("is-leaving");
      authIntroTimerIds.push(setTimeout(() => introOverlay.remove(), 420));
    };
    authIntroTimerIds.push(setTimeout(finishIntro, 2200));
    document.getElementById("door-intro-skip")?.addEventListener("click", finishIntro);
  }

  document.getElementById("auth-download-android-btn")?.addEventListener("click", async (e) => {
    const btn = e.currentTarget;
    const url = btn.dataset.apkUrl;
    if (!url || btn.dataset.downloading === "1") return;
    const originalLabel = "📲 Unduh Versi Android";
    const fileName = btn.dataset.apkFilename || resolveAndroidApkConfig(state.appSettings).fileName;
    btn.dataset.downloading = "1";
    btn.disabled = true;
    btn.textContent = "⏳ Menyiapkan unduhan...";

    try {
      const resp = await fetch(url, { mode: "cors", credentials: "omit", cache: "no-store" });
      const contentType = String(resp.headers.get("content-type") || "").toLowerCase();
      if (!resp.ok || contentType.includes("text/html")) {
        throw new Error("Server mengembalikan halaman konfirmasi.");
      }

      const total = parseInt(resp.headers.get("content-length") || "0", 10);
      let blob;
      if (resp.body && typeof resp.body.getReader === "function") {
        const reader = resp.body.getReader();
        const chunks = [];
        let received = 0;
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          chunks.push(value);
          received += value.byteLength;
          if (total > 0) {
            const pct = Math.min(99, Math.round((received / total) * 100));
            btn.textContent = `⏳ Mengunduh ${pct}%...`;
          } else {
            const mb = (received / (1024 * 1024)).toFixed(1);
            btn.textContent = `⏳ Mengunduh ${mb} MB...`;
          }
        }
        blob = new Blob(chunks, { type: "application/vnd.android.package-archive" });
      } else {
        blob = await resp.blob();
      }

      const blobUrl = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = blobUrl;
      a.download = fileName;
      a.style.display = "none";
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(blobUrl), 60_000);

      btn.textContent = "✅ Unduhan selesai!";
      showToast(`${fileName} berhasil diunduh langsung!`, "success");
      setTimeout(() => {
        btn.textContent = originalLabel;
        btn.disabled = false;
        btn.dataset.downloading = "0";
      }, 3000);
    } catch {
      btn.textContent = originalLabel;
      btn.disabled = false;
      btn.dataset.downloading = "0";
      showToast("Membuka tautan unduhan cadangan...", "info");
      window.open(url, "_blank", "noopener,noreferrer");
    }
  });
  document.getElementById("auth-panduan-btn")?.addEventListener("click", openPanduanModal);
  document.getElementById("auth-theme-btn")?.addEventListener("click", toggleTheme);
  document.getElementById("btn-open-exam-qr")?.addEventListener("click", openExamScannerModal);

  document.querySelectorAll("[data-auth-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.authTab = btn.dataset.authTab;
      render();
    });
  });

  document.querySelectorAll("[data-fill-email]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const inp = document.getElementById("login-email-input");
      if (inp) inp.value = btn.dataset.fillEmail;
      document.getElementById("login-pw-input")?.focus();
    });
  });

  document.getElementById("toggle-login-pw")?.addEventListener("click", (e) => {
    const inp = document.getElementById("login-pw-input");
    const btn = e.currentTarget;
    if (!inp) return;
    inp.type = inp.type === "password" ? "text" : "password";
    btn.classList.toggle("is-toggled", inp.type === "text");
    btn.classList.remove("pw-pop");
    void btn.offsetWidth;
    btn.classList.add("pw-pop");
  });

  document.getElementById("btn-forgot-pw")?.addEventListener("click", () => {
    openModal({
      title: "Lupa Kata Sandi?",
      bodyHtml: `<p class="muted" style="margin:0;">Demi keamanan akun sekolah, silakan hubungi <strong>Admin</strong> Anda untuk melakukan <em>Reset Sandi</em> melalui menu <strong>Akun & Kuota AI</strong> di aplikasi Android atau Web D'SAKU GURU.</p>`,
      footerHtml: `<button type="button" class="btn btn-primary" id="fp-ok">Mengerti</button>`,
      onMount: ({ close }) => document.getElementById("fp-ok")?.addEventListener("click", close)
    });
  });

  const triggerAuthShake = () => {
    const card = document.getElementById("auth-card");
    if (!card) return;
    card.classList.remove("auth-shake");
    void card.offsetWidth;
    card.classList.add("auth-shake");
  };

  document.getElementById("login-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const submitBtn = document.getElementById("login-submit-btn");
    const defaultLabel = "LOGIN";
    const fd = new FormData(e.target);
    const email = String(fd.get("email") || "").trim().toLowerCase();
    const password = String(fd.get("password") || "");
    const remember = fd.get("remember") === "on";

    if (submitBtn) {
      submitBtn.disabled = true;
      submitBtn.classList.remove("is-success");
      submitBtn.classList.add("is-loading");
      submitBtn.textContent = "Memverifikasi...";
    }

    const resetSubmitBtn = () => {
      if (!submitBtn) return;
      submitBtn.disabled = false;
      submitBtn.classList.remove("is-loading", "is-success");
      submitBtn.textContent = defaultLabel;
    };

    try {
      const rows = await sb.select("dsaku_users", { email: `eq.${email}`, limit: 1 });
      const found = Array.isArray(rows) ? rows[0] : null;
      if (!found) {
        resetSubmitBtn();
        triggerAuthShake();
        showToast("Email tidak ditemukan di cloud. Pastikan sudah sinkron dari Android atau daftar akun baru.", "error");
        return;
      }
      const ok = await verifyPassword(password, found.password_hash);
      if (!ok) {
        resetSubmitBtn();
        triggerAuthShake();
        showToast("Kata sandi salah.", "error");
        return;
      }
      if (found.status_code !== "APPROVED") {
        resetSubmitBtn();
        triggerAuthShake();
        showToast(`Status akun Anda: ${found.status_code}. Hubungi Admin untuk persetujuan.`, "error");
        return;
      }
      const safeUser = { ...found };
      delete safeUser.password_hash;

      if (submitBtn) {
        submitBtn.classList.remove("is-loading");
        submitBtn.classList.add("is-success");
        submitBtn.textContent = "✅ Berhasil Masuk!";
      }
      await new Promise((r) => setTimeout(r, 380));

      clearLoadedData();
      state.activePage = "dashboard";
      state.user = safeUser;
      localStorage.setItem(LS_SESSION_KEY, JSON.stringify(safeUser));
      if (remember) rememberLoginAccount(safeUser.email, safeUser.full_name);
      showToast(`Selamat datang, ${safeUser.full_name}!`, "success");
      await refreshAll();
    } catch (err) {
      resetSubmitBtn();
      triggerAuthShake();
      showToast(err.message, "error");
    }
  });

  document.getElementById("reg-npsn-input")?.addEventListener("input", (e) => {
    e.target.value = String(e.target.value || "").replace(/\D/g, "").slice(0, 8);
  });
  document.getElementById("reg-wa-input")?.addEventListener("input", (e) => {
    e.target.value = String(e.target.value || "").replace(/\D/g, "").slice(0, 15);
  });

  const regRoleSelect = document.getElementById("reg-role-select");
  const regJenjangSelect = document.getElementById("reg-jenjang-select");
  const regMapelSection = document.getElementById("reg-mapel-section");
  const regMapelHint = document.getElementById("reg-mapel-hint");
  const regMapelChips = document.getElementById("reg-mapel-chips");
  let regSelectedSubjects = [];

  const renderRegMapelSection = () => {
    if (!regRoleSelect || !regJenjangSelect || !regMapelSection || !regMapelHint || !regMapelChips) return;
    const roleType = String(regRoleSelect.value || "GURU_KELAS").toUpperCase();
    const jenjang = normalizeJenjangCode(regJenjangSelect.value || "SD");

    if (roleType === "KEPALA_SEKOLAH") {
      regMapelSection.style.display = "none";
      regSelectedSubjects = [];
      return;
    }
    regMapelSection.style.display = "";
    const pool = allowedSubjectsForRoleWeb(roleType, jenjang);

    if (roleType === "GURU_KELAS") {
      regMapelHint.textContent = jenjang === "SD"
        ? `Semua mapel kelas SD otomatis aktif kecuali Pendidikan Agama & PJOK (${pool.length} mapel).`
        : `Semua mata pelajaran ${jenjang} otomatis tampil & aktif di aplikasi (${pool.length} mapel).`;
      regMapelChips.innerHTML = pool
        .map((m) => `<span class="pill pill-primary" style="font-size:11.5px;">✓ ${esc(m)}</span>`)
        .join("");
      regSelectedSubjects = [...pool];
      return;
    }

    if (roleType === "GURU_BK") {
      regMapelHint.textContent = "Otomatis ditetapkan untuk peran Guru BK.";
      regMapelChips.innerHTML = `<span class="pill pill-primary" style="font-size:12px;">✓ ${esc(SUBJECT_BK)}</span>`;
      regSelectedSubjects = [SUBJECT_BK];
      return;
    }

    // GURU_MAPEL
    regSelectedSubjects = sanitizeSubjectsForRoleWeb(roleType, jenjang, regSelectedSubjects);
    regMapelHint.textContent = jenjang === "SD"
      ? "Pilih mata pelajaran Guru Mapel SD yang Anda ampu (Pendidikan Agama / PJOK):"
      : `Pilih 1 atau lebih mata pelajaran ${jenjang} yang Anda ampu:`;
    regMapelChips.innerHTML = pool
      .map((m) => {
        const active = regSelectedSubjects.some((s) => s.toLowerCase() === m.toLowerCase());
        return `<button type="button" class="smart-chip ${active ? "active" : ""}" data-reg-mapel="${esc(m)}">${active ? "✓ " : ""}${esc(m)}</button>`;
      })
      .join("");
    regMapelChips.querySelectorAll("[data-reg-mapel]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const val = btn.dataset.regMapel;
        const exists = regSelectedSubjects.some((s) => s.toLowerCase() === val.toLowerCase());
        regSelectedSubjects = exists
          ? regSelectedSubjects.filter((s) => s.toLowerCase() !== val.toLowerCase())
          : [...regSelectedSubjects, val];
        renderRegMapelSection();
      });
    });
  };

  renderRegMapelSection();
  regRoleSelect?.addEventListener("change", () => {
    regSelectedSubjects = [];
    renderRegMapelSection();
  });
  regJenjangSelect?.addEventListener("change", () => {
    regSelectedSubjects = [];
    renderRegMapelSection();
  });

  document.getElementById("register-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const fullName = String(fd.get("full_name") || "").trim();
    const schoolName = String(fd.get("school_name") || "").trim();
    const nip = String(fd.get("nip") || "-").trim() || "-";
    const jenjangCode = normalizeJenjangCode(fd.get("jenjang_code") || "SD");
    const email = String(fd.get("email") || "").trim().toLowerCase();
    const password = String(fd.get("password") || "");
    const cleanNpsn = String(fd.get("npsn") || "").replace(/\D/g, "").slice(0, 8);
    const normalizedWa = normalizePhoneId(fd.get("whatsapp_number") || "");
    // Security invariant: self-registration can NEVER grant ADMIN role
    const requestedTypeRaw = String(fd.get("teacher_role_type") || "GURU_KELAS").toUpperCase();
    const roleOption = REGISTRATION_ROLE_OPTIONS.find((r) => r.code === requestedTypeRaw) || REGISTRATION_ROLE_OPTIONS[0];
    const safeRole = roleOption.roleCode;
    const roleLabel = roleOption.label;
    const sanitizedSubjects = sanitizeSubjectsForRoleWeb(roleOption.code, jenjangCode, regSelectedSubjects);

    if (fullName.length < 3) {
      showToast("Nama lengkap minimal 3 karakter.", "error");
      return;
    }
    if (schoolName.length < 3) {
      showToast("Nama sekolah wajib diisi (minimal 3 karakter).", "error");
      return;
    }
    if (!/^\d{8}$/.test(cleanNpsn)) {
      showToast("NPSN sekolah wajib diisi tepat 8 digit angka.", "error");
      return;
    }
    if (!normalizedWa) {
      showToast("Nomor WA aktif wajib diisi dengan benar (contoh: 081234567890).", "error");
      return;
    }
    if (roleOption.code === "GURU_MAPEL" && sanitizedSubjects.length === 0) {
      showToast(
        jenjangCode === "SD"
          ? "Pilih minimal 1 mata pelajaran Guru Mapel SD (Pendidikan Agama / PJOK)."
          : `Pilih minimal 1 mata pelajaran ${jenjangCode} yang Anda ampu.`,
        "error"
      );
      return;
    }
    if (password.length < 6) {
      showToast("Kata sandi minimal 6 karakter.", "error");
      return;
    }
    try {
      const existing = await sb.select("dsaku_users", { email: `eq.${email}`, limit: 1 });
      if (Array.isArray(existing) && existing.length > 0) {
        showToast("Email sudah terdaftar. Silakan masuk.", "error");
        return;
      }
      const hashed = await hashPassword(password);
      const newUserId = generateUuid();
      const nowMs = Date.now();
      const subjectsSummary = roleOption.code === "KEPALA_SEKOLAH"
        ? "Kepala Sekolah"
        : roleOption.code === "GURU_BK"
        ? SUBJECT_BK
        : roleOption.code === "GURU_KELAS"
        ? `Guru Kelas ${jenjangCode} (${sanitizedSubjects.length} mapel)`
        : (sanitizedSubjects.slice(0, 2).join(", ") + (sanitizedSubjects.length > 2 ? ` +${sanitizedSubjects.length - 2}` : ""));

      await sb.upsert("dsaku_users", {
        id: newUserId,
        full_name: fullName,
        email,
        password_hash: hashed,
        nip,
        school_name: schoolName,
        jenjang_code: jenjangCode,
        role_code: safeRole,
        status_code: "PENDING",
        created_at_ms: nowMs
      });
      await Promise.all([
        sb.upsert("dsaku_app_settings", {
          key: `school_npsn_user_${newUserId}`,
          value: JSON.stringify({
            userId: newUserId,
            fullName,
            email,
            nip,
            schoolName,
            jenjangCode,
            npsn: cleanNpsn,
            roleCode: safeRole,
            teacherRoleType: roleOption.code,
            selectedSubjects: sanitizedSubjects,
            subjectsSummary,
            whatsappNumber: normalizedWa,
            statusCode: "PENDING",
            updatedAtMs: nowMs
          }),
          updated_by: fullName,
          updated_at_ms: nowMs
        }, "key").catch(() => {}),
        sb.upsert("dsaku_app_settings", {
          key: `profile_meta_${newUserId}`,
          value: JSON.stringify({
            npsn: cleanNpsn,
            teacherRoleType: roleOption.code,
            whatsappNumber: normalizedWa,
            isGuruKelasSd: roleOption.code === "GURU_KELAS" && jenjangCode === "SD",
            mataPelajaranDiampu: sanitizedSubjects,
            academicYear: "2026/2027",
            semester: "Semester 1 (Ganjil)"
          }),
          updated_by: fullName,
          updated_at_ms: nowMs
        }, "key").catch(() => {})
      ]);
      // Automatically assign 2/day AI daily quota to newly registered accounts
      try {
        const polRows = await sb.select("dsaku_app_settings", { key: "eq.ai_quota_policy", limit: "1" });
        let policy = { defaultDailyLimit: 2, adminExempt: true, perUserLimits: {} };
        if (Array.isArray(polRows) && polRows[0]?.value) {
          const parsed = JSON.parse(polRows[0].value);
          if (parsed && typeof parsed === "object") {
            policy = {
              defaultDailyLimit: Number(parsed.defaultDailyLimit) > 0 ? Number(parsed.defaultDailyLimit) : 2,
              adminExempt: typeof parsed.adminExempt === "boolean" ? parsed.adminExempt : true,
              perUserLimits: parsed.perUserLimits && typeof parsed.perUserLimits === "object" ? { ...parsed.perUserLimits } : {}
            };
          }
        }
        if (policy.perUserLimits[newUserId] == null) {
          policy.perUserLimits[newUserId] = 2;
          await sb.upsert("dsaku_app_settings", {
            key: "ai_quota_policy",
            value: JSON.stringify(policy),
            updated_by: "Sistem (Registrasi Baru)",
            updated_at_ms: nowMs
          }, "key");
        }
      } catch {
        // ignore offline fallback
      }
      showToast(`Pendaftaran sebagai ${roleLabel} • ${jenjangCode} (NPSN ${cleanNpsn}) berhasil! Akun menunggu verifikasi Admin.`, "success");
      state.authTab = "login";
      render();
      const adminConfirmName = "Asari S. Ali";
      const adminConfirmWaDisplay = "082311485049";
      const adminConfirmWaUrl = "6282311485049";
      const waMsg = [
        `Halo Admin ${adminConfirmName},`,
        `Saya baru saja berhasil mendaftar akun D'SAKU GURU dan memohon persetujuan pendaftaran akun.`,
        ``,
        `Nama : ${fullName}`,
        `Email : ${email}`,
        `Peran : ${roleLabel}`,
        `Jenjang : ${jenjangCode}`,
        `Sekolah : ${schoolName}`,
        `NPSN : ${cleanNpsn}`,
        `No. WA : ${normalizedWa}`,
        ``,
        `Terima kasih atas bantuannya.`
      ].join("\n");
      const waHref = `https://wa.me/${adminConfirmWaUrl}?text=${encodeURIComponent(waMsg)}`;
      openModal({
        title: "✅ Pendaftaran Berhasil!",
        bodyHtml: `
          <div class="stack" style="gap:12px;">
            <div class="muted" style="font-size:13.5px;line-height:1.5;">
              Akun Anda telah terdaftar dan menunggu persetujuan Admin sebelum dapat digunakan untuk masuk. Silakan hubungi Admin untuk mempercepat verifikasi pendaftaran.
            </div>
            <div class="card-soft" style="border:1.5px solid rgba(16,185,129,0.45);background:rgba(16,185,129,0.08);padding:12px 14px;">
              <div style="font-size:11px;font-weight:700;letter-spacing:0.6px;color:#059669;margin-bottom:4px;">KONTAK ADMIN PERSETUJUAN</div>
              <div style="font-size:14.5px;font-weight:700;">Nama Admin : ${esc(adminConfirmName)}</div>
              <div style="font-size:14px;font-weight:600;margin-top:2px;">Nomor WA : ${esc(adminConfirmWaDisplay)}</div>
            </div>
            <div class="muted" style="font-size:12px;">
              Klik tombol <strong>Konfirmasi Pendaftaran</strong> di bawah untuk langsung menghubungi Admin melalui WhatsApp dengan data pendaftaran Anda.
            </div>
          </div>
        `,
        footerHtml: `
          <button type="button" class="btn btn-outline" id="reg-success-close">Mengerti / Masuk</button>
          <a class="btn btn-success" href="${esc(waHref)}" target="_blank" rel="noopener" id="reg-confirm-wa-btn">💬 Konfirmasi Pendaftaran</a>
        `,
        onMount: ({ close, root }) => {
          root.querySelector("#reg-success-close")?.addEventListener("click", close);
        }
      });
    } catch (err) {
      showToast(err.message, "error");
    }
  });
}

const PAGES_META = {
  dashboard: { title: "Beranda", sub: "Semua Urusan Guru, Cukup Dari Saku" },
  asisten_ai: { title: "Asisten AI Perangkat Ajar", sub: "Susun RPP, Modul Ajar, ATP, PROTA, LKPD, Soal & Narasi Rapor Kurikulum Merdeka" },
  kelas: { title: "Kelola Kelas", sub: "Daftar kelas diampu & tautan Grup WA Orang Tua" },
  siswa: { title: "Data Siswa", sub: "Import massal CSV, catatan perkembangan & kontak WA orang tua" },
  presensi: { title: "Presensi & Grup WA", sub: "Input harian, rekap bulanan, kirim Grup WA & cetak A4" },
  jadwal: { title: "Jadwal & Kalender Pendidikan", sub: "Jadwal mengajar A4 & kalender hari libur sekolah" },
  jurnal: { title: "Jurnal Mengajar", sub: "Catatan pembelajaran harian, refleksi & cetak A4" },
  penilaian: { title: "Penilaian & Rapor", sub: "Asesmen formatif KKTP, sumatif & deskripsi rapor otomatis" },
  arsip: { title: "Arsip Perangkat Ajar", sub: "Baca, cetak A4 & unduh Word (.doc) dokumen AI dari Web & Android" },
  portofolio: { title: "Portofolio & Arsip Digital Guru", sub: "Link khusus CV pribadi, etalase perangkat ajar, link pendek & kartu QR" },
  profil: { title: "Profil & Pengaturan", sub: "Identitas guru, sandi akun & pembaruan fitur" },
  panduan: { title: "Panduan Aplikasi", sub: "Petunjuk lengkap penggunaan D'SAKU GURU Android & Web" },
  admin_users: { title: "Kelola Akun, Kuota AI & Log", sub: "Persetujuan guru, reset sandi, kuota AI & pantau aktivitas" },
  admin_messages: { title: "Kirim Pesan Admin", sub: "Kirim pengumuman & kelola saran masukan pengguna" },
  pesan: { title: "Pesan ke Admin", sub: "Saran, masukan & laporan kendala untuk perbaikan dan pengembangan aplikasi" },
  kepala_sekolah: { title: "Monitoring Sekolah", sub: "Total guru, total siswa, jadwal mengajar & kelas kosong (NPSN)" }
};

function getPageMeta(page, roleCode) {
  if (roleCode === "KEPALA_SEKOLAH") {
    const ksMap = {
      dashboard: { title: "Beranda Kepala Sekolah", sub: "Administrasi individu, SK, Surat Dinas & arsip pribadi" },
      asisten_ai: { title: "Asisten AI Kepala Sekolah", sub: "18 Dokumen: RKT, RKAS/BOS, Supervisi, SK, Surat Dinas, SOP Sekolah, EDS, Sarpras, GTK & MoU" },
      kelas: { title: "Data Kelas & Rombel", sub: "Catatan kelas pribadi satuan pendidikan" },
      jadwal: { title: "Kalender & Agenda Pribadi", sub: "Kalender pendidikan, hari libur & agenda kegiatan" },
      arsip: { title: "Arsip Dokumen Kepsek", sub: "Baca, cetak A4 & unduh Word (.doc) dokumen pribadi pimpinan" },
      portofolio: { title: "Portofolio & Profil Pimpinan", sub: "Link khusus CV pimpinan & kartu QR profil" }
    };
    if (ksMap[page]) return ksMap[page];
  }
  if (roleCode === "GURU_BK") {
    const bkMap = {
      dashboard: { title: "Beranda Guru BK", sub: "Ringkasan layanan Bimbingan & Konseling" },
      asisten_ai: { title: "Asisten AI Guru BK", sub: "Susun RPL Klasikal, Konseling, PROTA/PROSEM BK, AKPD, Home Visit & Laporan" },
      kelas: { title: "Kelas Binaan BK", sub: "Daftar rombel sasaran layanan BK & tautan Grup WA" },
      siswa: { title: "Siswa & Catatan Kasus BK", sub: "Catatan perkembangan, konseling & kontak WA orang tua" },
      presensi: { title: "Pantau Kehadiran Siswa", sub: "Deteksi dini ketidakhadiran & rekap bulanan" },
      jadwal: { title: "Jadwal Layanan BK", sub: "Agenda bimbingan klasikal, konseling & kalender sekolah" },
      jurnal: { title: "Jurnal Layanan BK", sub: "Catatan pelaksanaan layanan, refleksi & cetak A4" },
      penilaian: { title: "Asesmen & Sikap BK", sub: "Rekap observasi, asesmen layanan & catatan sikap" },
      arsip: { title: "Arsip Dokumen BK", sub: "Baca, cetak A4 & unduh Word (.doc) dokumen layanan BK" },
      portofolio: { title: "Portofolio & Profil Guru BK", sub: "Link khusus CV Guru BK & kartu QR tanpa data pribadi siswa" }
    };
    if (bkMap[page]) return bkMap[page];
  }
  return PAGES_META[page] || PAGES_META.dashboard;
}

function renderAppShell() {
  const roleCode = state.user.role_code;
  const isAdmin = roleCode === "ADMIN";
  const isPrincipalOnly = roleCode === "KEPALA_SEKOLAH";
  const isBk = roleCode === "GURU_BK";
  const isPrincipal = isPrincipalOnly || isAdmin;
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";
  const meta = getPageMeta(state.activePage, roleCode);
  const pendingCount = state.allUsers.filter((u) => u.status_code === "PENDING").length;
  state.readAnnouncementIds = loadReadAnnouncementIds(state.user?.id);
  const bellCount = getUnreadAnnouncementsForUser(state.user).length;

  let pageHtml = "";
  switch (state.activePage) {
    case "asisten_ai": pageHtml = renderAsistenAiView(state); break;
    case "kelas": pageHtml = renderKelasView(state); break;
    case "siswa": pageHtml = renderSiswaView(state); break;
    case "presensi": pageHtml = renderPresensiView(state); break;
    case "jadwal": pageHtml = renderJadwalView(state); break;
    case "jurnal": pageHtml = renderJurnalView(state); break;
    case "penilaian": pageHtml = renderPenilaianView(state); break;
    case "arsip": pageHtml = renderArsipView(state); break;
    case "portofolio": pageHtml = renderPortofolioManagerView(state); break;
    case "kepala_sekolah": pageHtml = isPrincipal ? renderPrincipalDashboardView(state) : renderDashboardView(state); break;
    case "profil": pageHtml = renderProfilView(state); break;
    case "panduan": pageHtml = renderPanduanView(); break;
    case "admin_users": pageHtml = isAdmin ? renderAdminUsersView(state) : renderDashboardView(state); break;
    case "admin_messages": pageHtml = isAdmin ? renderAdminMessagesView(state) : renderUserFeedbackView(state); break;
    case "pesan": pageHtml = isAdmin ? renderAdminMessagesView(state) : renderUserFeedbackView(state); break;
    default: pageHtml = renderDashboardView(state); break;
  }

  const msgPageKey = isAdmin ? "admin_messages" : "pesan";
  const msgMenuLabel = isAdmin ? "Kirim Pesan" : "Pesan";
  const mainNavItems = [
    { page: "dashboard", icon: "🏠", label: "Beranda" },
    { page: "asisten_ai", icon: "✨", label: "Asisten AI" },
    { page: msgPageKey, icon: "📨", label: msgMenuLabel, isCenterAccent: true },
    { page: "arsip", icon: "📁", label: "Arsip" },
    { page: "profil", icon: "👤", label: "Profil" }
  ];

  const primaryMenuHtml = `
    <div class="nav-group-label">Menu Utama</div>
    ${mainNavItems.map((item) => `
      <button class="nav-item ${state.activePage === item.page ? "active" : ""} ${item.isCenterAccent ? "nav-item-accent" : ""}" data-nav="${item.page}">
        <span class="nav-icon-dot">${item.icon}</span>
        <span>${item.label}</span>
      </button>
    `).join("")}
  `;

  const subMenuGroups = [];
  if (isAdmin) {
    subMenuGroups.push({
      key: "admin",
      icon: "🛡",
      label: "Administrasi",
      badge: pendingCount,
      items: [
        { page: "admin_users", icon: "🛡", label: "Akun & Kuota AI", badge: pendingCount },
        { page: "kepala_sekolah", icon: "🏫", label: "Monitoring NPSN" }
      ]
    });
  }
  if (isPrincipalOnly) {
    subMenuGroups.push({
      key: "kepsek",
      icon: "📂",
      label: "Administrasi Pimpinan",
      items: [
        { page: "jadwal", icon: "📅", label: "Kalender & Agenda" },
        { page: "portofolio", icon: "🌐", label: "Portofolio Pimpinan" },
        { page: "panduan", icon: "📖", label: "Panduan Aplikasi" }
      ]
    });
  } else if (isBk) {
    subMenuGroups.push({
      key: "bk",
      icon: "📂",
      label: "Layanan BK",
      items: [
        { page: "kelas", icon: "🏫", label: "Kelas Binaan" },
        { page: "siswa", icon: "🧠", label: "Siswa & Catatan BK" },
        { page: "presensi", icon: "✓", label: "Pantau Kehadiran" },
        { page: "jadwal", icon: "📅", label: "Jadwal Layanan BK" },
        { page: "jurnal", icon: "📘", label: "Jurnal Layanan BK" },
        { page: "penilaian", icon: "📊", label: "Asesmen & Sikap" },
        { page: "portofolio", icon: "🌐", label: "Portofolio Guru BK" },
        { page: "panduan", icon: "📖", label: "Panduan Aplikasi" }
      ]
    });
  } else {
    subMenuGroups.push({
      key: "kinerja",
      icon: "📂",
      label: "Kinerja Guru",
      items: [
        { page: "kelas", icon: "🏫", label: "Kelola Kelas" },
        { page: "siswa", icon: "👥", label: "Data Siswa" },
        { page: "presensi", icon: "✓", label: "Presensi & Grup WA" },
        { page: "jadwal", icon: "📅", label: "Jadwal & Kalender" },
        { page: "jurnal", icon: "📘", label: "Jurnal Mengajar" },
        { page: "penilaian", icon: "📊", label: "Penilaian & Rapor" },
        { page: "portofolio", icon: "🌐", label: "Portofolio Digital" },
        { page: "panduan", icon: "📖", label: "Panduan Aplikasi" }
      ]
    });
  }

  const subMenuHtml = `
    <div class="nav-group-label">Sub Menu</div>
    ${subMenuGroups.map((group) => {
      const hasActiveChild = group.items.some((it) => it.page === state.activePage);
      const isOpen = state.openSubMenus?.[group.key] !== undefined
        ? Boolean(state.openSubMenus[group.key])
        : (hasActiveChild || (group.key === "admin" && (group.badge || 0) > 0));
      return `
        <div class="nav-submenu-group ${isOpen ? "open" : ""}">
          <button type="button" class="nav-submenu-toggle ${hasActiveChild ? "has-active" : ""}" data-submenu-toggle="${group.key}" aria-expanded="${isOpen ? "true" : "false"}">
            <span class="nav-icon-dot">${group.icon}</span>
            <span class="nav-submenu-label">${esc(group.label)}</span>
            ${group.badge > 0 && !isOpen ? `<span class="nav-badge">${group.badge}</span>` : ""}
            <span class="nav-submenu-caret" aria-hidden="true">▸</span>
          </button>
          ${isOpen ? `
            <div class="nav-submenu-list">
              ${group.items.map((it) => `
                <button type="button" class="nav-subitem ${state.activePage === it.page ? "active" : ""}" data-nav="${it.page}" data-parent-submenu="${group.key}">
                  <span class="nav-subitem-ico">${it.icon}</span>
                  <span>${esc(it.label)}</span>
                  ${it.badge > 0 ? `<span class="nav-badge">${it.badge}</span>` : ""}
                </button>
              `).join("")}
            </div>
          ` : ""}
        </div>
      `;
    }).join("")}
  `;

  return `
    <div class="shell">
      ${state.sidebarOpen ? `<div class="sidebar-backdrop" id="sidebar-backdrop" aria-hidden="true"></div>` : ""}
      <aside class="sidebar ${state.sidebarOpen ? "open" : ""}" id="sidebar">
        <div class="sidebar-brand">
          <img src="./assets/logo_dsaku_guru.png" alt="Logo D'SAKU GURU" class="sidebar-logo-img" />
          <div style="min-width:0;flex:1;">
            <div class="sidebar-title">D'SAKU GURU</div>
            <div class="sidebar-sub">HP • Tablet • Laptop</div>
          </div>
          <button type="button" class="icon-btn sidebar-close-btn" id="btn-close-sidebar" aria-label="Tutup Menu">✕</button>
        </div>

        ${primaryMenuHtml}

        ${subMenuHtml}

        ${state.installPromptEvent && !state.isStandalone ? `
          <button type="button" class="pwa-install-btn" id="btn-install-pwa">💻 Instal di Laptop</button>
        ` : ""}

        <div class="sidebar-footer-card" data-nav="profil" title="Buka Profil & Pengaturan">
          <div class="avatar-circle">${esc(getInitials(state.user.full_name))}</div>
          <div style="min-width:0;">
            <div style="font-size:13px;font-weight:800;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(state.user.full_name)}</div>
            <div class="muted" style="font-size:11px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(state.user.school_name || state.user.role_code)}</div>
          </div>
        </div>
      </aside>

      <div class="main-area">
        <header class="topbar">
          <div class="topbar-left">
            <button class="icon-btn mobile-menu-btn" id="btn-mobile-sidebar" aria-label="Menu">☰</button>
            <div>
              <h2 class="topbar-title">${esc(meta.title)}</h2>
              <p class="topbar-subtitle">${esc(meta.sub)}</p>
            </div>
          </div>

          <div class="topbar-actions">
            ${!state.online ? `<span class="offline-status-pill" title="Tidak ada koneksi internet">📡 Offline</span>` : ""}
            ${state.loading || state.syncingQueue ? `<div class="spinner" style="width:20px;height:20px;border-width:2px;"></div>` : ""}
            <button class="icon-btn" id="btn-overflow-menu" aria-label="Menu Cepat" title="Menu Cepat">
              ${state.menuOpen ? "✕" : "⋮"}
              ${bellCount > 0 ? `<span class="dot-badge">${Math.min(bellCount, 99)}</span>` : ""}
            </button>
            ${state.menuOpen ? `
              <div class="dropdown-menu" id="overflow-dropdown">
                <button class="dropdown-item" data-action="sync"><span>↻ Sinkron Cloud</span></button>
                ${state.installPromptEvent && !state.isStandalone ? `
                  <div class="dropdown-sep"></div>
                  <button class="dropdown-item" data-action="install-pwa"><span>💻 Instal di Laptop</span></button>
                ` : ""}
                <div class="dropdown-sep"></div>
                <button class="dropdown-item" data-action="theme"><span>${isDark ? "☀ Mode Siang" : "🌙 Mode Malam"}</span></button>
                <div class="dropdown-sep"></div>
                <button class="dropdown-item" data-action="notifs">
                  <span>🔔 Notifikasi Pesan</span>
                  ${bellCount ? `<span class="pill pill-rose">${bellCount}</span>` : ""}
                </button>
                <div class="dropdown-sep"></div>
                <button class="dropdown-item" data-action="profil"><span>⚙ Profil & Pengaturan</span></button>
                ${isAdmin ? `
                  <div class="dropdown-sep"></div>
                  <button class="dropdown-item" data-action="sb-cfg"><span>☁ Koneksi Database (Admin)</span></button>
                  <div class="dropdown-sep"></div>
                  <button class="dropdown-item" data-action="ai-cfg"><span>🔑 Kunci API Asisten AI (Admin)</span></button>
                ` : ""}
                <div class="dropdown-sep"></div>
                <button class="dropdown-item danger" data-action="logout"><span>↪ Keluar Aplikasi</span></button>
              </div>
            ` : ""}
          </div>
        </header>

        <main class="content">
          ${!state.online ? `
            <div class="offline-banner no-print" role="status">
              <div class="offline-banner-main">
                <span>📡</span>
                <span>
                  Mode Offline — Data yang sudah dimuat tetap bisa dibuka & perubahan seperti presensi/jurnal disimpan di laptop${state.pendingSyncCount > 0 ? ` (${state.pendingSyncCount} antrean sinkron)` : ""}. Fitur Generate Asisten AI butuh internet.
                </span>
              </div>
            </div>
          ` : state.pendingSyncCount > 0 ? `
            <div class="offline-banner sync-ready no-print" role="status">
              <div class="offline-banner-main">
                <span>☁</span>
                <span>Ada <strong>${state.pendingSyncCount}</strong> perubahan offline siap dikirim ke Database.</span>
              </div>
              <button type="button" class="btn btn-primary btn-sm" id="btn-flush-sync" ${state.syncingQueue ? "disabled" : ""}>
                ${state.syncingQueue ? "Menyinkronkan..." : "Sinkronkan Sekarang"}
              </button>
            </div>
          ` : ""}
          ${pageHtml}
        </main>
      </div>

      <nav class="mobile-bottom-nav no-print" aria-label="Navigasi Utama Mobile">
        <button type="button" class="mob-nav-btn ${state.activePage === "dashboard" ? "active" : ""}" data-nav="dashboard">
          <span class="mob-nav-ico">🏠</span><span>Beranda</span>
        </button>
        <button type="button" class="mob-nav-btn ${state.activePage === "asisten_ai" ? "active" : ""}" data-nav="asisten_ai">
          <span class="mob-nav-ico">✨</span><span>Asisten AI</span>
        </button>
        <button type="button" class="mob-nav-btn mob-nav-btn-accent ${state.activePage === msgPageKey ? "active" : ""}" data-nav="${msgPageKey}">
          <span class="mob-nav-ico mob-nav-ico-circle">📨</span><span>${msgMenuLabel}</span>
        </button>
        <button type="button" class="mob-nav-btn ${state.activePage === "arsip" ? "active" : ""}" data-nav="arsip">
          <span class="mob-nav-ico">📁</span><span>Arsip</span>
        </button>
        <button type="button" class="mob-nav-btn ${state.activePage === "profil" ? "active" : ""}" data-nav="profil">
          <span class="mob-nav-ico">👤</span><span>Profil</span>
        </button>
      </nav>
    </div>
  `;
}

const actions = {
  render,
  refreshAll,
  toggleTheme,
  openSupabaseConfig: openSupabaseConfigModal,
  updateCurrentUser(patch) {
    state.user = { ...state.user, ...patch };
    localStorage.setItem(LS_SESSION_KEY, JSON.stringify(state.user));
    render();
  },
  navigate(page) {
    state.activePage = page;
    state.sidebarOpen = false;
    state.menuOpen = false;
    render();
  }
};

function bindShellEvents() {
  document.querySelectorAll("[data-nav]").forEach((el) => {
    el.addEventListener("click", () => {
      const parentKey = el.dataset.parentSubmenu;
      if (parentKey) {
        state.openSubMenus = { ...(state.openSubMenus || {}), [parentKey]: true };
      }
      actions.navigate(el.dataset.nav);
    });
  });
  document.querySelectorAll("[data-submenu-toggle]").forEach((el) => {
    el.addEventListener("click", () => {
      const key = el.dataset.submenuToggle;
      if (!key) return;
      const currentlyExpanded = el.getAttribute("aria-expanded") === "true";
      state.openSubMenus = { ...(state.openSubMenus || {}), [key]: !currentlyExpanded };
      render();
    });
  });
  document.getElementById("btn-mobile-sidebar")?.addEventListener("click", () => {
    state.sidebarOpen = !state.sidebarOpen;
    render();
  });
  document.getElementById("btn-close-sidebar")?.addEventListener("click", () => {
    state.sidebarOpen = false;
    render();
  });
  document.getElementById("sidebar-backdrop")?.addEventListener("click", () => {
    state.sidebarOpen = false;
    render();
  });
  document.getElementById("btn-overflow-menu")?.addEventListener("click", (e) => {
    e.stopPropagation();
    state.menuOpen = !state.menuOpen;
    render();
  });
  document.querySelectorAll("[data-action]").forEach((el) => {
    el.addEventListener("click", () => {
      const act = el.dataset.action;
      state.menuOpen = false;
      if (act === "sync") refreshAll();
      else if (act === "install-pwa") promptInstallPwa();
      else if (act === "theme") toggleTheme();
      else if (act === "notifs") openNotificationsModal();
      else if (act === "profil") actions.navigate("profil");
      else if (act === "sb-cfg" && state.user?.role_code === "ADMIN") openSupabaseConfigModal();
      else if (act === "ai-cfg" && state.user?.role_code === "ADMIN") openAiConfigModal(state, () => render());
      else if (act === "logout") logout();
    });
  });
  document.getElementById("btn-install-pwa")?.addEventListener("click", promptInstallPwa);
  document.getElementById("btn-flush-sync")?.addEventListener("click", async () => {
    await syncOfflineQueueNow();
    await refreshAll();
  });

  document.getElementById("btn-open-monthly-bundle")?.addEventListener("click", () => {
    openMonthlyBundleModal(state);
  });
  document.getElementById("btn-quick-bank-soal")?.addEventListener("click", () => {
    state.activePage = "asisten_ai";
    state.sidebarOpen = false;
    state.menuOpen = false;
    if (state.ai) {
      state.ai.selectedFeature = "SOAL";
      state.ai.category = "ASESMEN";
    } else {
      state.pendingAiFeature = "SOAL";
    }
    render();
  });

  document.getElementById("btn-beranda-mark-all-read")?.addEventListener("click", () => {
    markAllAnnouncementsReadWeb();
    render();
    showToast("Semua pengumuman ditandai sudah dibaca.", "success");
  });
  document.querySelectorAll("[data-beranda-read-id]").forEach((el) => {
    el.addEventListener("click", () => {
      const id = el.dataset.berandaReadId;
      if (id) {
        markAnnouncementReadWeb(id);
        render();
        openNotificationsModal();
      }
    });
  });

  document.querySelectorAll("[data-open-role-confirm]").forEach((el) => {
    el.addEventListener("click", () => {
      openRoleConfirmationModalWeb(state, actions);
    });
  });

  switch (state.activePage) {
    case "dashboard":
      if (state.user?.role_code === "KEPALA_SEKOLAH") {
        bindPrincipalDashboardEvents(state, actions);
      } else if (state.user) {
        ensureTeacherCoordinationLoaded(state, () => render());
        bindTeacherCoordinationEvents(state, actions);
      }
      break;
    case "asisten_ai": bindAsistenAiEvents(state, actions); break;
    case "kelas": bindKelasEvents(state, actions); break;
    case "siswa": bindSiswaEvents(state, actions); break;
    case "presensi": bindPresensiEvents(state, actions); break;
    case "jadwal": bindJadwalEvents(state, actions); break;
    case "jurnal": bindJurnalEvents(state, actions); break;
    case "penilaian": bindPenilaianEvents(state, actions); break;
    case "arsip": bindArsipEvents(state, actions); break;
    case "portofolio": bindPortofolioManagerEvents(state, actions); break;
    case "kepala_sekolah": bindPrincipalDashboardEvents(state, actions); break;
    case "profil": bindProfilEvents(state, actions); break;
    case "admin_users": bindAdminUsersEvents(state, actions); break;
    case "admin_messages":
      if (state.user?.role_code === "ADMIN") bindAdminMessagesEvents(state, actions);
      else bindUserFeedbackEvents(state, actions);
      break;
    case "pesan":
      if (state.user?.role_code === "ADMIN") bindAdminMessagesEvents(state, actions);
      else bindUserFeedbackEvents(state, actions);
      break;
  }
}

// Close overflow dropdown on outside click & Escape key
document.addEventListener("click", (e) => {
  if (state.menuOpen && !e.target.closest("#overflow-dropdown") && !e.target.closest("#btn-overflow-menu")) {
    state.menuOpen = false;
    render();
  }
});

document.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && (state.sidebarOpen || state.menuOpen)) {
    state.sidebarOpen = false;
    state.menuOpen = false;
    render();
  }
});

let activePublicSlug = "";

function render() {
  const root = document.getElementById("app");
  if (!root) return;
  const pubSlug = extractPublicPortfolioSlugFromUrl();
  if (pubSlug) {
    if (activePublicSlug !== pubSlug) {
      activePublicSlug = pubSlug;
      mountPublicPortfolioPage(pubSlug, root, () => {
        activePublicSlug = "";
        document.title = "D'SAKU GURU — Semua Urusan Guru, Cukup Dari Saku";
        render();
      });
    }
    return;
  }
  activePublicSlug = "";
  if (!state.user) {
    root.innerHTML = renderAuthScreen();
    bindAuthEvents();
  } else {
    root.innerHTML = renderAppShell();
    bindShellEvents();
  }
}

window.addEventListener("hashchange", () => {
  const nextSlug = extractPublicPortfolioSlugFromUrl();
  if (nextSlug || activePublicSlug) {
    activePublicSlug = "";
    render();
  }
});

// Boot
(function init() {
  state.isStandalone =
    window.matchMedia?.("(display-mode: standalone)")?.matches ||
    window.navigator.standalone === true;
  state.online = navigator.onLine !== false;

  const savedTheme = localStorage.getItem(LS_THEME_KEY) || "light";
  applyTheme(savedTheme);
  try {
    const raw = localStorage.getItem(LS_SESSION_KEY);
    if (raw) state.user = JSON.parse(raw);
  } catch {
    state.user = null;
  }

  if (state.user) {
    applyOfflineSnapshot(state.user.id);
    updatePendingSyncCount();
  }

  window.addEventListener("online", async () => {
    state.online = true;
    render();
    if (state.user) {
      showToast("Kembali online — Menyinkronkan data...", "success");
      await syncOfflineQueueNow({ silent: false });
      await refreshAll();
    }
  });

  window.addEventListener("offline", () => {
    state.online = false;
    render();
    showToast("Mode Offline — Perubahan disimpan sementara di laptop.", "info");
  });

  window.addEventListener("dsaku-queue-changed", (e) => {
    if (!state.user || (e?.detail?.uid && e.detail.uid !== state.user.id)) return;
    state.pendingSyncCount = Number(e.detail?.count) || 0;
    saveOfflineSnapshot(state.user.id, state);
    if (!document.querySelector(".modal-backdrop")) {
      render();
    }
  });

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.installPromptEvent = e;
    render();
  });

  window.addEventListener("appinstalled", () => {
    state.installPromptEvent = null;
    state.isStandalone = true;
    showToast("D'SAKU GURU berhasil dipasang di laptop Anda.", "success");
    render();
  });

  if (
    "serviceWorker" in navigator &&
    (window.location.protocol === "https:" || window.location.protocol === "http:")
  ) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  render();
  // Sync latest Google Drive APK link from Cloud even before login (updates Auth Screen button)
  (async () => {
    try {
      const rows = await sb.select("dsaku_app_settings", {
        key: `eq.${ANDROID_UPDATE_SETTINGS_KEY}`,
        limit: "1"
      });
      const row = Array.isArray(rows) ? rows[0] : null;
      if (row?.value) {
        const idx = state.appSettings.findIndex((s) => s.key === ANDROID_UPDATE_SETTINGS_KEY);
        if (idx >= 0) state.appSettings[idx] = row;
        else state.appSettings.push(row);
        const resolved = resolveAndroidApkConfig(state.appSettings);
        saveCachedAndroidApkConfig(resolved);
        const btn = document.getElementById("auth-download-android-btn");
        if (btn) {
          btn.dataset.apkUrl = resolved.downloadUrl;
          btn.dataset.apkFilename = resolved.fileName;
          btn.title = `Unduh Aplikasi Android (${resolved.fileName})`;
        }
      }
    } catch {
      // keep cached or default APK link
    }
  })();
  if (state.user && !extractPublicPortfolioSlugFromUrl()) {
    refreshAll();
  }
  // Auto-advance live teaching schedule & motivation card on Beranda every 60s
  setInterval(() => {
    if (
      !activePublicSlug &&
      state.user &&
      state.activePage === "dashboard" &&
      !document.querySelector(".modal-backdrop") &&
      !state.menuOpen
    ) {
      render();
    }
  }, 60_000);
})();
