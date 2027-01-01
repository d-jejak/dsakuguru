/**
 * Service Worker for D'SAKU GURU Web (Offline-Capable PWA).
 * - Precaches the complete app shell so the app opens reliably with zero internet.
 * - Never caches Supabase API calls or Gemini AI generation requests.
 */

const CACHE_NAME = "dsaku-guru-pwa-v56";

const PRECACHE_URLS = [
  "./",
  "./index.html",
  "./styles.css",
  "./config.js",
  "./manifest.webmanifest",
  "./assets/logo_dsaku_guru.png",
  "./js/ai-service.js",
  "./js/app.js",
  "./js/crypto.js",
  "./js/helpers.js",
  "./js/monthly-bundle.js",
  "./js/offline-store.js",
  "./js/supabase.js",
  "./js/views-admin.js",
  "./js/views-ai.js",
  "./js/views-exam.js",
  "./js/views-feedback.js",
  "./js/views-guru.js",
  "./js/views-map.js",
  "./js/views-portfolio.js",
  "./js/views-principal.js",
  "./js/views-profile.js",
  "./js/views-upgrade.js"
];

function isApiRequest(url) {
  const host = url.hostname.toLowerCase();
  const path = url.pathname.toLowerCase();
  if (host.includes("supabase.co") || path.includes("/rest/v1/")) return true;
  if (host.includes("generativelanguage.googleapis.com")) return true;
  if (host.includes("groq.com") || host.includes("openai.com")) return true;
  if (path.startsWith("/api/")) return true;
  return false;
}

function isFontRequest(url) {
  const host = url.hostname.toLowerCase();
  return host === "fonts.googleapis.com" || host === "fonts.gstatic.com";
}

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches
      .open(CACHE_NAME)
      .then((cache) => cache.addAll(PRECACHE_URLS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((k) => k.startsWith("dsaku-guru-pwa-") && k !== CACHE_NAME)
            .map((k) => caches.delete(k))
        )
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;

  let url;
  try {
    url = new URL(req.url);
  } catch {
    return;
  }

  if (url.protocol !== "http:" && url.protocol !== "https:") return;

  // Never cache live cloud database or AI endpoints
  if (isApiRequest(url)) return;

  // Navigation requests: network-first, fall back to cached app shell
  if (req.mode === "navigate") {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res && res.ok) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((c) => c.put("./index.html", copy)).catch(() => {});
          }
          return res;
        })
        .catch(() => caches.match("./index.html").then((cached) => cached || caches.match("./")))
    );
    return;
  }

  // Google Fonts: network-first with cache fallback
  if (isFontRequest(url)) {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res && (res.ok || res.type === "opaque")) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((c) => c.put(req, copy)).catch(() => {});
          }
          return res;
        })
        .catch(() => caches.match(req))
    );
    return;
  }

  // Same-origin static assets: stale-while-revalidate for instant offline open
  if (url.origin === self.location.origin) {
    event.respondWith(
      caches.match(req).then((cached) => {
        const networkFetch = fetch(req)
          .then((res) => {
            if (res && res.ok) {
              const copy = res.clone();
              caches.open(CACHE_NAME).then((c) => c.put(req, copy)).catch(() => {});
            }
            return res;
          })
          .catch(() => cached);
        return cached || networkFetch;
      })
    );
  }
});
