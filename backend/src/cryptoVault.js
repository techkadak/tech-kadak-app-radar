import crypto from "crypto";

function deriveKey(secret) {
  const material = (secret && secret.trim()) || "dev-only-ephemeral-key-set-VAULT_MASTER_KEY";
  return crypto.createHash("sha256").update(material).digest();
}

export function encryptSecret(plaintext, masterKey) {
  if (!plaintext) return "";
  const iv = crypto.randomBytes(12);
  const key = deriveKey(masterKey);
  const cipher = crypto.createCipheriv("aes-256-gcm", key, iv);
  const enc = Buffer.concat([cipher.update(plaintext, "utf8"), cipher.final()]);
  const tag = cipher.getAuthTag();
  return `${iv.toString("base64")}.${tag.toString("base64")}.${enc.toString("base64")}`;
}

export function decryptSecret(encoded, masterKey) {
  if (!encoded) return "";
  const parts = encoded.split(".");
  if (parts.length !== 3) return "";
  const [ivB64, tagB64, dataB64] = parts;
  const key = deriveKey(masterKey);
  const decipher = crypto.createDecipheriv("aes-256-gcm", key, Buffer.from(ivB64, "base64"));
  decipher.setAuthTag(Buffer.from(tagB64, "base64"));
  const dec = Buffer.concat([decipher.update(Buffer.from(dataB64, "base64")), decipher.final()]);
  return dec.toString("utf8");
}
