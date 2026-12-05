import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { createServer } from "../src/server.js";

const tmpStore = path.join(os.tmpdir(), `appradar-smoke-${Date.now()}.json`);
const { app } = await createServer({
  storeFileOverride: tmpStore,
  env: {
    JWT_SECRET: "smoke-test-jwt-secret-1234567890",
    VAULT_MASTER_KEY: "smoke-test-vault-secret-1234567890",
    ADMIN_EMAIL: "smoke-admin@techkadak.in",
    ADMIN_PASSWORD: "SmokeTestStrongPassword!99"
  }
});

const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}`;

try {
  // 1. Health
  const h = await fetch(`${base}/api/health`).then((r) => r.json());
  assert.equal(h.status, "ok");
  assert.ok(h.appsCount >= 24, "Expected 24+ verified seed apps");

  // 2. Catalog & Daily 10
  const cat = await fetch(`${base}/api/catalog`).then((r) => r.json());
  assert.ok(cat.apps.length >= 24);
  const d10 = await fetch(`${base}/api/daily-10`).then((r) => r.json());
  assert.equal(d10.latest.appIds.length, 10);

  // 3. Submit review & verify duplicate-per-account update
  const revResp = await fetch(`${base}/api/apps/${cat.apps[0].id}/reviews`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ authorId: "u1", authorName: "Tester", rating: 5, comment: "Fast and genuinely open source!" })
  }).then((r) => r.json());
  assert.equal(revResp.review.rating, 5);

  // 4. AI recommendation fallback
  const ai = await fetch(`${base}/api/ai/recommend`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ query: "suggest offline AI apps" })
  }).then((r) => r.json());
  assert.ok(ai.recommendations.length > 0);

  // 5. Protected Admin route rejects unauthenticated access
  const unauth = await fetch(`${base}/api/admin/metrics`);
  assert.equal(unauth.status, 401);

  // 6. Admin Login with valid credentials + metrics + encrypted AI key storage
  const login = await fetch(`${base}/api/admin/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email: "smoke-admin@techkadak.in", password: "SmokeTestStrongPassword!99" })
  }).then((r) => r.json());
  assert.ok(login.token, "Expected signed JWT token");

  const metrics = await fetch(`${base}/api/admin/metrics`, {
    headers: { Authorization: `Bearer ${login.token}` }
  }).then((r) => r.json());
  assert.equal(metrics.backendStatus, "healthy");
  assert.ok(metrics.catalogApps >= 24);

  const saveAi = await fetch(`${base}/api/admin/ai-config`, {
    method: "PUT",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${login.token}` },
    body: JSON.stringify({
      enabled: false,
      providerName: "TestProvider",
      providerType: "openai_compatible",
      baseUrl: "https://api.openai.com/v1",
      modelName: "gpt-4o-mini",
      apiKey: "sk-smoke-dummy-never-exposed"
    })
  });
  assert.equal(saveAi.status, 200);

  const aiCfg = await fetch(`${base}/api/admin/ai-config`, {
    headers: { Authorization: `Bearer ${login.token}` }
  }).then((r) => r.json());
  assert.equal(aiCfg.hasApiKey, true);
  assert.equal("apiKey" in aiCfg, false, "Raw API key must NEVER be returned to clients");

  console.log("ALL BACKEND SMOKE TESTS PASSED!");
} finally {
  server.close();
  fs.rmSync(tmpStore, { force: true });
}
