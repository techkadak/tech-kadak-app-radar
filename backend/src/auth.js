import crypto from "crypto";

export function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = crypto.scryptSync(password, salt, 64).toString("hex");
  return `scrypt:${salt}:${hash}`;
}

export function verifyPassword(password, stored) {
  if (!stored || !stored.startsWith("scrypt:")) return false;
  const [, salt, keyHex] = stored.split(":");
  const derived = crypto.scryptSync(password, salt, 64);
  const expected = Buffer.from(keyHex, "hex");
  return derived.length === expected.length && crypto.timingSafeEqual(derived, expected);
}

function b64url(input) {
  return Buffer.from(input).toString("base64url");
}

export function signJwt(payload, secret, ttlSec = 60 * 60 * 12) {
  const header = b64url(JSON.stringify({ alg: "HS256", typ: "JWT" }));
  const exp = Math.floor(Date.now() / 1000) + ttlSec;
  const body = b64url(JSON.stringify({ ...payload, exp }));
  const sig = crypto.createHmac("sha256", secret).update(`${header}.${body}`).digest("base64url");
  return `${header}.${body}.${sig}`;
}

export function verifyJwt(token, secret) {
  if (!token) return null;
  const parts = token.split(".");
  if (parts.length !== 3) return null;
  const [header, body, sig] = parts;
  const expected = crypto.createHmac("sha256", secret).update(`${header}.${body}`).digest("base64url");
  const a = Buffer.from(sig);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
  const payload = JSON.parse(Buffer.from(body, "base64url").toString("utf8"));
  if (!payload.exp || payload.exp < Math.floor(Date.now() / 1000)) return null;
  return payload;
}

// RFC 6238 TOTP (SHA-1, 30s window, 6 digits) for optional Admin 2FA
function base32Decode(str) {
  const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  const clean = str.toUpperCase().replace(/[^A-Z2-7]/g, "");
  let bits = "";
  for (const ch of clean) {
    const idx = alphabet.indexOf(ch);
    if (idx >= 0) bits += idx.toString(2).padStart(5, "0");
  }
  const bytes = [];
  for (let i = 0; i + 8 <= bits.length; i += 8) {
    bytes.push(parseInt(bits.slice(i, i + 8), 2));
  }
  return Buffer.from(bytes);
}

export function verifyTotp(code, base32Secret) {
  if (!base32Secret) return true;
  if (!code || !/^[0-9]{6}$/.test(code.trim())) return false;
  const key = base32Decode(base32Secret);
  const nowStep = Math.floor(Date.now() / 1000 / 30);
  for (const delta of [-1, 0, 1]) {
    const counter = Buffer.alloc(8);
    counter.writeBigUInt64BE(BigInt(nowStep + delta));
    const hmac = crypto.createHmac("sha1", key).update(counter).digest();
    const offset = hmac[hmac.length - 1] & 0x0f;
    const bin =
      ((hmac[offset] & 0x7f) << 24) |
      ((hmac[offset + 1] & 0xff) << 16) |
      ((hmac[offset + 2] & 0xff) << 8) |
      (hmac[offset + 3] & 0xff);
    const otp = String(bin % 1_000_000).padStart(6, "0");
    if (otp === code.trim()) return true;
  }
  return false;
}

export function createLoginRateLimiter(maxAttempts = 8, windowMs = 15 * 60 * 1000) {
  const hits = new Map();
  return {
    check(ip) {
      const now = Date.now();
      const rec = hits.get(ip) || { count: 0, resetAt: now + windowMs };
      if (now > rec.resetAt) {
        rec.count = 0;
        rec.resetAt = now + windowMs;
      }
      if (rec.count >= maxAttempts) return false;
      rec.count += 1;
      hits.set(ip, rec);
      return true;
    },
    reset(ip) {
      hits.delete(ip);
    }
  };
}
