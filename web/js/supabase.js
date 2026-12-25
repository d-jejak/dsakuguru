/**
 * Lightweight PostgREST client for D'SAKU GURU's 14 Supabase tables.
 * Matches Android SupabaseClientFactory.kt header rules:
 * - Legacy anon JWT (eyJ...) sends apikey + Authorization Bearer
 * - Modern publishable key (sb_publishable_...) sends apikey only
 */

import {
  enqueueWrite,
  flushPendingQueue,
  getActiveUserIdFromSession,
  isNetworkError
} from "./offline-store.js";

const LS_CFG_KEY = "dsaku_web_supabase_cfg";

function cleanUrl(raw) {
  return String(raw || "")
    .trim()
    .replace(/^SUPABASE_URL=/i, "")
    .trim()
    .replace(/^["']|["']$/g, "")
    .replace(/\/+$/, "")
    .replace(/\/rest\/v1$/i, "");
}

function cleanKey(raw) {
  return String(raw || "")
    .trim()
    .replace(/^SUPABASE_ANON_KEY=/i, "")
    .trim()
    .replace(/^["']|["']$/g, "")
    .replace(/^Bearer\s+/i, "")
    .trim();
}

export function getSupabaseConfig() {
  const fromWindow = window.DSAKU_CONFIG || {};
  let fromLocal = {};
  try {
    fromLocal = JSON.parse(localStorage.getItem(LS_CFG_KEY) || "{}");
  } catch {
    fromLocal = {};
  }
  const url = cleanUrl(fromLocal.SUPABASE_URL || fromWindow.SUPABASE_URL || "");
  const anonKey = cleanKey(fromLocal.SUPABASE_ANON_KEY || fromWindow.SUPABASE_ANON_KEY || "");
  const configured =
    Boolean(url && anonKey) &&
    /^https:\/\/.+/.test(url) &&
    !url.includes("your-project-id") &&
    !anonKey.includes("your-supabase-anon-key");
  return { url, anonKey, configured, isFromOverride: Boolean(fromLocal.SUPABASE_URL) };
}

export function saveSupabaseConfigOverride(url, anonKey) {
  const u = cleanUrl(url);
  const k = cleanKey(anonKey);
  if (!u || !k) {
    localStorage.removeItem(LS_CFG_KEY);
    return;
  }
  localStorage.setItem(LS_CFG_KEY, JSON.stringify({ SUPABASE_URL: u, SUPABASE_ANON_KEY: k }));
}

function isLegacyJwt(key) {
  const parts = key.split(".");
  return parts.length === 3 && parts[0].startsWith("eyJ");
}

function buildHeaders(extra = {}) {
  const { anonKey } = getSupabaseConfig();
  const headers = {
    apikey: anonKey,
    Accept: "application/json",
    "Content-Type": "application/json",
    ...extra
  };
  if (isLegacyJwt(anonKey)) {
    headers.Authorization = `Bearer ${anonKey}`;
  }
  return headers;
}

export async function sbRequest(path, { method = "GET", params = null, body = null, prefer = null } = {}) {
  const { url, configured } = getSupabaseConfig();
  if (!configured) {
    throw new Error("Koneksi Supabase belum dikonfigurasi. Klik Pengaturan Koneksi Supabase.");
  }

  let fullUrl = `${url}/rest/v1/${path}`;
  if (params && Object.keys(params).length > 0) {
    const qs = new URLSearchParams();
    for (const [k, v] of Object.entries(params)) {
      if (v !== undefined && v !== null && v !== "") {
        qs.set(k, String(v));
      }
    }
    const str = qs.toString();
    if (str) fullUrl += `?${str}`;
  }

  const extra = {};
  if (prefer) extra.Prefer = prefer;

  const res = await fetch(fullUrl, {
    method,
    headers: buildHeaders(extra),
    body: body !== null ? JSON.stringify(body) : undefined
  });

  const text = await res.text();
  if (!res.ok) {
    let detail = text;
    try {
      const parsed = JSON.parse(text);
      detail = parsed.message || parsed.hint || parsed.error || text;
    } catch {
      // keep raw text
    }
    throw new Error(`Supabase HTTP ${res.status}: ${detail || res.statusText}`);
  }

  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

function sendQueuedOpRaw(op) {
  switch (op.kind) {
    case "upsert":
      return sbRequest(op.table, {
        method: "POST",
        params: { on_conflict: op.onConflict || "id" },
        body: op.rows,
        prefer: "resolution=merge-duplicates,return=representation"
      });
    case "deleteEq":
      return sbRequest(op.table, {
        method: "DELETE",
        params: { [op.column]: `eq.${op.value}` }
      });
    case "deleteWhere":
      return sbRequest(op.table, {
        method: "DELETE",
        params: op.params
      });
    case "patchEq":
      return sbRequest(op.table, {
        method: "PATCH",
        params: { [op.column]: `eq.${op.value}` },
        body: op.patchObj,
        prefer: "return=representation"
      });
    default:
      return Promise.resolve(null);
  }
}

async function runWriteOrQueue(op, optimisticValue) {
  const uid = getActiveUserIdFromSession();
  const canQueue = Boolean(uid) && op.table !== "dsaku_activity_logs" && op.table !== "dsaku_users";
  if (canQueue && typeof navigator !== "undefined" && navigator.onLine === false) {
    enqueueWrite(uid, op);
    return optimisticValue;
  }
  try {
    return await sendQueuedOpRaw(op);
  } catch (err) {
    if (canQueue && isNetworkError(err)) {
      enqueueWrite(uid, op);
      return optimisticValue;
    }
    throw err;
  }
}

export function flushOfflineQueue(uid) {
  return flushPendingQueue(uid || getActiveUserIdFromSession(), sendQueuedOpRaw);
}

export const sb = {
  select(table, params = {}) {
    return sbRequest(table, { method: "GET", params: { select: "*", ...params } });
  },
  upsert(table, rows, onConflict = "id") {
    const payload = Array.isArray(rows) ? rows : [rows];
    return runWriteOrQueue(
      { kind: "upsert", table, rows: payload, onConflict },
      payload
    );
  },
  deleteEq(table, column, value) {
    return runWriteOrQueue(
      { kind: "deleteEq", table, column, value },
      null
    );
  },
  deleteWhere(table, params) {
    return runWriteOrQueue(
      { kind: "deleteWhere", table, params },
      null
    );
  },
  patchEq(table, column, value, patchObj) {
    return runWriteOrQueue(
      { kind: "patchEq", table, column, value, patchObj },
      [{ [column]: value, ...patchObj }]
    );
  }
};
