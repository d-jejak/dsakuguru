/**
 * Offline Snapshot & Write Queue Store for D'SAKU GURU Web (PWA).
 * - Stores read snapshots of user data per account (uid) so the app opens
 *   with classes, students, schedules, attendance, journals & archive offline.
 * - Queues write operations (presensi, jurnal, catatan, dll.) when offline or
 *   when a network failure occurs, then replays them automatically when online.
 */

const LS_SESSION_KEY = "dsaku_web_session_user";
const SNAPSHOT_PREFIX = "dsaku_web_snapshot_";
const QUEUE_PREFIX = "dsaku_web_sync_queue_";

export function getActiveUserIdFromSession() {
  try {
    const raw = localStorage.getItem(LS_SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return parsed?.id || null;
  } catch {
    return null;
  }
}

export function isNetworkError(err) {
  if (typeof navigator !== "undefined" && navigator.onLine === false) return true;
  if (!err) return false;
  const msg = String(err.message || err || "").toLowerCase();
  if (msg.startsWith("supabase http ")) return false;
  if (msg.includes("belum dikonfigurasi")) return false;
  return (
    err instanceof TypeError ||
    msg.includes("failed to fetch") ||
    msg.includes("networkerror") ||
    msg.includes("network request failed") ||
    msg.includes("load failed") ||
    msg.includes("offline")
  );
}

function buildSnapshotPayload(stateObj, { includeActivityLogs = true, maxDocs = 150, stripDocContent = false } = {}) {
  const docs = Array.isArray(stateObj.documents) ? stateObj.documents.slice(0, maxDocs) : [];
  const safeDocs = stripDocContent
    ? docs.map((d) => ({ ...d, isi_markdown: d.isi_markdown || d.content || "", __truncated: false }))
    : docs;

  return {
    savedAtMs: Date.now(),
    selectedClassId: stateObj.selectedClassId || null,
    classrooms: Array.isArray(stateObj.classrooms) ? stateObj.classrooms : [],
    students: Array.isArray(stateObj.students) ? stateObj.students : [],
    schedules: Array.isArray(stateObj.schedules) ? stateObj.schedules : [],
    attendance: Array.isArray(stateObj.attendance) ? stateObj.attendance : [],
    journals: Array.isArray(stateObj.journals) ? stateObj.journals : [],
    formativeAssessments: Array.isArray(stateObj.formativeAssessments) ? stateObj.formativeAssessments : [],
    formativeEntries: Array.isArray(stateObj.formativeEntries) ? stateObj.formativeEntries : [],
    summativeAssessments: Array.isArray(stateObj.summativeAssessments) ? stateObj.summativeAssessments : [],
    summativeEntries: Array.isArray(stateObj.summativeEntries) ? stateObj.summativeEntries : [],
    studentNotes: Array.isArray(stateObj.studentNotes) ? stateObj.studentNotes : [],
    calendarEvents: Array.isArray(stateObj.calendarEvents) ? stateObj.calendarEvents : [],
    documents: safeDocs,
    announcements: Array.isArray(stateObj.announcements) ? stateObj.announcements : [],
    allUsers: Array.isArray(stateObj.allUsers) ? stateObj.allUsers : [],
    appSettings: Array.isArray(stateObj.appSettings) ? stateObj.appSettings : [],
    activityLogs: includeActivityLogs && Array.isArray(stateObj.activityLogs) ? stateObj.activityLogs.slice(0, 120) : []
  };
}

export function saveOfflineSnapshot(uid, stateObj) {
  if (!uid || !stateObj) return 0;
  const key = `${SNAPSHOT_PREFIX}${uid}`;
  const attempts = [
    { includeActivityLogs: true, maxDocs: 150, stripDocContent: false },
    { includeActivityLogs: false, maxDocs: 60, stripDocContent: false },
    { includeActivityLogs: false, maxDocs: 30, stripDocContent: false },
    { includeActivityLogs: false, maxDocs: 0, stripDocContent: false }
  ];
  for (const opts of attempts) {
    try {
      const payload = buildSnapshotPayload(stateObj, opts);
      localStorage.setItem(key, JSON.stringify(payload));
      return payload.savedAtMs;
    } catch {
      // Retry with smaller payload when hitting localStorage quota
    }
  }
  return 0;
}

export function loadOfflineSnapshot(uid) {
  if (!uid) return null;
  try {
    const raw = localStorage.getItem(`${SNAPSHOT_PREFIX}${uid}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" ? parsed : null;
  } catch {
    return null;
  }
}

function emitQueueChanged(uid, count) {
  try {
    window.dispatchEvent(new CustomEvent("dsaku-queue-changed", { detail: { uid, count } }));
  } catch {
    // ignore outside browser window
  }
}

export function getPendingQueue(uid) {
  if (!uid) return [];
  try {
    const raw = localStorage.getItem(`${QUEUE_PREFIX}${uid}`);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function setPendingQueue(uid, items) {
  if (!uid) return;
  const list = Array.isArray(items) ? items : [];
  try {
    if (list.length === 0) {
      localStorage.removeItem(`${QUEUE_PREFIX}${uid}`);
    } else {
      localStorage.setItem(`${QUEUE_PREFIX}${uid}`, JSON.stringify(list));
    }
  } catch {
    // ignore quota error on queue write
  }
  emitQueueChanged(uid, list.length);
}

export function clearPendingQueue(uid) {
  setPendingQueue(uid, []);
}

function getUpsertConflictKey(op) {
  if (op.kind !== "upsert" || !Array.isArray(op.rows) || op.rows.length !== 1) return null;
  const row = op.rows[0];
  if (!row || typeof row !== "object") return null;
  const conflictCol = String(op.onConflict || "id").split(",")[0].trim();
  const cols = String(op.onConflict || "id").split(",").map((c) => c.trim()).filter(Boolean);
  const vals = cols.map((c) => row[c]);
  if (vals.some((v) => v === undefined || v === null || v === "")) return null;
  return `${op.table}::${conflictCol}::${vals.join("|")}`;
}

export function enqueueWrite(uid, op) {
  if (!uid || !op) return 0;
  const queue = getPendingQueue(uid);
  const entry = {
    ...op,
    queuedAtMs: Date.now()
  };

  const newKey = getUpsertConflictKey(entry);
  if (newKey) {
    const existingIdx = queue.findIndex((item) => getUpsertConflictKey(item) === newKey);
    if (existingIdx >= 0) {
      queue[existingIdx] = entry;
      setPendingQueue(uid, queue);
      return queue.length;
    }
  }

  queue.push(entry);
  setPendingQueue(uid, queue);
  return queue.length;
}

export async function flushPendingQueue(uid, rawSendFn) {
  if (!uid) return { synced: 0, remaining: 0, failed: 0, lastError: "" };
  const queue = getPendingQueue(uid);
  if (queue.length === 0) return { synced: 0, remaining: 0, failed: 0, lastError: "" };

  let synced = 0;
  let failed = 0;
  let lastError = "";
  const remaining = [];

  for (let i = 0; i < queue.length; i++) {
    const op = queue[i];
    try {
      await rawSendFn(op);
      synced += 1;
    } catch (err) {
      lastError = err?.message || String(err || "Gagal sinkronisasi");
      const msg = lastError.toLowerCase();
      const isHttp5xx = /supabase http 5\d\d/.test(msg);
      if (isNetworkError(err) || isHttp5xx) {
        // Keep current and all subsequent ops for retry when connection stabilizes
        remaining.push(...queue.slice(i));
        break;
      }
      // Permanent HTTP 4xx error — drop failing op so it doesn't stall the queue
      failed += 1;
    }
  }

  setPendingQueue(uid, remaining);
  return { synced, remaining: remaining.length, failed, lastError };
}
