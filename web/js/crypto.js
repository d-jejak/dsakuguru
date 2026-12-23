/**
 * Password hashing & verification compatible 100% with Android's PasswordHasher.kt:
 * Format: "<iterations>:<saltHex>:<derivedHex>"
 * Algorithm: PBKDF2-HMAC-SHA256, 65536 iterations, 256-bit key, 16-byte salt.
 *
 * Uses native Web Crypto (`crypto.subtle`) when available (HTTPS / localhost),
 * and automatically falls back to a pure-JS RFC 6234 SHA-256 / HMAC-SHA256 / PBKDF2
 * implementation when `crypto.subtle` is undefined (e.g., HTTP IP, WebView, file://).
 */

const ITERATIONS = 65536;
const KEY_LENGTH_BITS = 256;
const KEY_LENGTH_BYTES = KEY_LENGTH_BITS / 8;
const SALT_BYTES = 16;

const SHA256_K = new Uint32Array([
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
  0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
  0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
  0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
  0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
  0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
  0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
  0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
]);

function getSubtle() {
  const c = typeof globalThis !== "undefined" ? globalThis.crypto : undefined;
  return c && c.subtle && typeof c.subtle.importKey === "function" ? c.subtle : null;
}

function getRandomBytes(length) {
  const out = new Uint8Array(length);
  const c = typeof globalThis !== "undefined" ? globalThis.crypto : undefined;
  if (c && typeof c.getRandomValues === "function") {
    c.getRandomValues(out);
    return out;
  }
  throw new Error("Browser tidak mendukung generator acak aman (Web Crypto). Buka aplikasi melalui HTTPS.");
}

function bytesToHex(bytes) {
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}

function hexToBytes(hex) {
  if (!hex || hex.length % 2 !== 0) return null;
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    const val = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
    if (Number.isNaN(val)) return null;
    out[i] = val;
  }
  return out;
}

function sha256Compress(state, block, offset, w) {
  for (let i = 0; i < 16; i++) {
    const j = offset + i * 4;
    w[i] = (block[j] << 24) | (block[j + 1] << 16) | (block[j + 2] << 8) | block[j + 3];
  }
  for (let i = 16; i < 64; i++) {
    const x = w[i - 15];
    const y = w[i - 2];
    const s0 = ((x >>> 7) | (x << 25)) ^ ((x >>> 18) | (x << 14)) ^ (x >>> 3);
    const s1 = ((y >>> 17) | (y << 15)) ^ ((y >>> 19) | (y << 13)) ^ (y >>> 10);
    w[i] = (w[i - 16] + s0 + w[i - 7] + s1) | 0;
  }

  let a = state[0];
  let b = state[1];
  let c = state[2];
  let d = state[3];
  let e = state[4];
  let f = state[5];
  let g = state[6];
  let h = state[7];

  for (let i = 0; i < 64; i++) {
    const S1 = ((e >>> 6) | (e << 26)) ^ ((e >>> 11) | (e << 21)) ^ ((e >>> 25) | (e << 7));
    const ch = (e & f) ^ (~e & g);
    const temp1 = (h + S1 + ch + SHA256_K[i] + w[i]) | 0;
    const S0 = ((a >>> 2) | (a << 30)) ^ ((a >>> 13) | (a << 19)) ^ ((a >>> 22) | (a << 10));
    const maj = (a & b) ^ (a & c) ^ (b & c);
    const temp2 = (S0 + maj) | 0;

    h = g;
    g = f;
    f = e;
    e = (d + temp1) | 0;
    d = c;
    c = b;
    b = a;
    a = (temp1 + temp2) | 0;
  }

  state[0] = (state[0] + a) | 0;
  state[1] = (state[1] + b) | 0;
  state[2] = (state[2] + c) | 0;
  state[3] = (state[3] + d) | 0;
  state[4] = (state[4] + e) | 0;
  state[5] = (state[5] + f) | 0;
  state[6] = (state[6] + g) | 0;
  state[7] = (state[7] + h) | 0;
}

function sha256Pure(data) {
  const len = data.length;
  const totalBlocks = ((len + 9 + 63) >> 6);
  const padded = new Uint8Array(totalBlocks * 64);
  padded.set(data);
  padded[len] = 0x80;

  const bitLenHi = Math.floor(len / 0x20000000);
  const bitLenLo = (len << 3) >>> 0;
  const pLen = padded.length;
  padded[pLen - 8] = (bitLenHi >>> 24) & 0xff;
  padded[pLen - 7] = (bitLenHi >>> 16) & 0xff;
  padded[pLen - 6] = (bitLenHi >>> 8) & 0xff;
  padded[pLen - 5] = bitLenHi & 0xff;
  padded[pLen - 4] = (bitLenLo >>> 24) & 0xff;
  padded[pLen - 3] = (bitLenLo >>> 16) & 0xff;
  padded[pLen - 2] = (bitLenLo >>> 8) & 0xff;
  padded[pLen - 1] = bitLenLo & 0xff;

  const state = new Uint32Array([
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
  ]);
  const w = new Uint32Array(64);
  for (let off = 0; off < pLen; off += 64) {
    sha256Compress(state, padded, off, w);
  }

  const out = new Uint8Array(32);
  for (let i = 0; i < 8; i++) {
    out[i * 4] = (state[i] >>> 24) & 0xff;
    out[i * 4 + 1] = (state[i] >>> 16) & 0xff;
    out[i * 4 + 2] = (state[i] >>> 8) & 0xff;
    out[i * 4 + 3] = state[i] & 0xff;
  }
  return out;
}

/**
 * Fast pure-JS PBKDF2-HMAC-SHA256 fallback (bit-exact with Web Crypto & Android PasswordHasher.kt).
 */
function pbkdf2HmacSha256Pure(passwordBytes, saltBytes, iterations, dkLen) {
  const keyBlock = new Uint8Array(64);
  if (passwordBytes.length > 64) {
    keyBlock.set(sha256Pure(passwordBytes));
  } else {
    keyBlock.set(passwordBytes);
  }

  const ipadBlock = new Uint8Array(64);
  const opadBlock = new Uint8Array(64);
  for (let i = 0; i < 64; i++) {
    ipadBlock[i] = keyBlock[i] ^ 0x36;
    opadBlock[i] = keyBlock[i] ^ 0x5c;
  }

  // Precompute SHA-256 midstates after absorbing ipad & opad (major speedup for 65536 rounds)
  const w = new Uint32Array(64);
  const ipadInitState = new Uint32Array([
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
  ]);
  sha256Compress(ipadInitState, ipadBlock, 0, w);

  const opadInitState = new Uint32Array([
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
  ]);
  sha256Compress(opadInitState, opadBlock, 0, w);

  // Reusable padded 64-byte block for 32-byte message (total length = 64 + 32 = 96 bytes = 768 bits = 0x300)
  const innerMsgBlock = new Uint8Array(64);
  innerMsgBlock[32] = 0x80;
  innerMsgBlock[62] = 0x03;
  innerMsgBlock[63] = 0x00;

  const outerMsgBlock = new Uint8Array(64);
  outerMsgBlock[32] = 0x80;
  outerMsgBlock[62] = 0x03;
  outerMsgBlock[63] = 0x00;

  const workState = new Uint32Array(8);
  const out = new Uint8Array(dkLen);
  const blocks = Math.ceil(dkLen / 32);

  for (let b = 1; b <= blocks; b++) {
    // First iteration: HMAC(key, salt || INT_32_BE(b))
    const saltLen = saltBytes.length + 4;
    const totalInnerBytes = 64 + saltLen;
    const padBlocks = ((saltLen + 9 + 63) >> 6);
    const firstBuf = new Uint8Array(padBlocks * 64);
    firstBuf.set(saltBytes);
    firstBuf[saltBytes.length] = (b >>> 24) & 0xff;
    firstBuf[saltBytes.length + 1] = (b >>> 16) & 0xff;
    firstBuf[saltBytes.length + 2] = (b >>> 8) & 0xff;
    firstBuf[saltBytes.length + 3] = b & 0xff;
    firstBuf[saltLen] = 0x80;
    const bitLenHi = Math.floor(totalInnerBytes / 0x20000000);
    const bitLenLo = (totalInnerBytes << 3) >>> 0;
    const fLen = firstBuf.length;
    firstBuf[fLen - 8] = (bitLenHi >>> 24) & 0xff;
    firstBuf[fLen - 7] = (bitLenHi >>> 16) & 0xff;
    firstBuf[fLen - 6] = (bitLenHi >>> 8) & 0xff;
    firstBuf[fLen - 5] = bitLenHi & 0xff;
    firstBuf[fLen - 4] = (bitLenLo >>> 24) & 0xff;
    firstBuf[fLen - 3] = (bitLenLo >>> 16) & 0xff;
    firstBuf[fLen - 2] = (bitLenLo >>> 8) & 0xff;
    firstBuf[fLen - 1] = bitLenLo & 0xff;

    workState.set(ipadInitState);
    for (let off = 0; off < fLen; off += 64) {
      sha256Compress(workState, firstBuf, off, w);
    }
    for (let i = 0; i < 8; i++) {
      outerMsgBlock[i * 4] = (workState[i] >>> 24) & 0xff;
      outerMsgBlock[i * 4 + 1] = (workState[i] >>> 16) & 0xff;
      outerMsgBlock[i * 4 + 2] = (workState[i] >>> 8) & 0xff;
      outerMsgBlock[i * 4 + 3] = workState[i] & 0xff;
    }

    workState.set(opadInitState);
    sha256Compress(workState, outerMsgBlock, 0, w);

    const u = new Uint32Array(workState);
    const t = new Uint32Array(workState);

    for (let iter = 1; iter < iterations; iter++) {
      for (let i = 0; i < 8; i++) {
        innerMsgBlock[i * 4] = (u[i] >>> 24) & 0xff;
        innerMsgBlock[i * 4 + 1] = (u[i] >>> 16) & 0xff;
        innerMsgBlock[i * 4 + 2] = (u[i] >>> 8) & 0xff;
        innerMsgBlock[i * 4 + 3] = u[i] & 0xff;
      }
      workState.set(ipadInitState);
      sha256Compress(workState, innerMsgBlock, 0, w);

      for (let i = 0; i < 8; i++) {
        outerMsgBlock[i * 4] = (workState[i] >>> 24) & 0xff;
        outerMsgBlock[i * 4 + 1] = (workState[i] >>> 16) & 0xff;
        outerMsgBlock[i * 4 + 2] = (workState[i] >>> 8) & 0xff;
        outerMsgBlock[i * 4 + 3] = workState[i] & 0xff;
      }
      workState.set(opadInitState);
      sha256Compress(workState, outerMsgBlock, 0, w);

      for (let i = 0; i < 8; i++) {
        u[i] = workState[i];
        t[i] ^= workState[i];
      }
    }

    const outOffset = (b - 1) * 32;
    for (let i = 0; i < 8 && outOffset + i * 4 < dkLen; i++) {
      const val = t[i];
      if (outOffset + i * 4 < dkLen) out[outOffset + i * 4] = (val >>> 24) & 0xff;
      if (outOffset + i * 4 + 1 < dkLen) out[outOffset + i * 4 + 1] = (val >>> 16) & 0xff;
      if (outOffset + i * 4 + 2 < dkLen) out[outOffset + i * 4 + 2] = (val >>> 8) & 0xff;
      if (outOffset + i * 4 + 3 < dkLen) out[outOffset + i * 4 + 3] = val & 0xff;
    }
  }

  return out;
}

async function deriveKey(password, saltBytes, iterations) {
  const enc = new TextEncoder();
  const pwBytes = enc.encode(password);
  const subtle = getSubtle();
  if (subtle) {
    const baseKey = await subtle.importKey(
      "raw",
      pwBytes,
      { name: "PBKDF2" },
      false,
      ["deriveBits"]
    );
    const bits = await subtle.deriveBits(
      {
        name: "PBKDF2",
        hash: "SHA-256",
        salt: saltBytes,
        iterations
      },
      baseKey,
      KEY_LENGTH_BITS
    );
    return new Uint8Array(bits);
  }
  return pbkdf2HmacSha256Pure(pwBytes, saltBytes, iterations, KEY_LENGTH_BYTES);
}

export async function sha256Hex(raw) {
  const data = new TextEncoder().encode(String(raw || ""));
  const subtle = getSubtle();
  if (subtle && typeof subtle.digest === "function") {
    const digest = await subtle.digest("SHA-256", data);
    return bytesToHex(new Uint8Array(digest));
  }
  return bytesToHex(sha256Pure(data));
}

export async function hashPassword(password) {
  const salt = getRandomBytes(SALT_BYTES);
  const derived = await deriveKey(password, salt, ITERATIONS);
  return `${ITERATIONS}:${bytesToHex(salt)}:${bytesToHex(derived)}`;
}

export async function verifyPassword(password, storedHash) {
  if (!storedHash || typeof storedHash !== "string") return false;
  const parts = storedHash.split(":");
  if (parts.length !== 3) return false;
  const iterations = parseInt(parts[0], 10);
  if (!Number.isFinite(iterations) || iterations < 10000) return false;
  const salt = hexToBytes(parts[1]);
  const expected = hexToBytes(parts[2]);
  if (!salt || !expected) return false;
  const actual = await deriveKey(password, salt, iterations);
  if (actual.length !== expected.length) return false;
  let diff = 0;
  for (let i = 0; i < actual.length; i++) {
    diff |= actual[i] ^ expected[i];
  }
  return diff === 0;
}

export function generateUuid() {
  const c = typeof globalThis !== "undefined" ? globalThis.crypto : undefined;
  if (c && typeof c.randomUUID === "function") {
    return c.randomUUID();
  }
  const bytes = getRandomBytes(16);
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = bytesToHex(bytes);
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}
