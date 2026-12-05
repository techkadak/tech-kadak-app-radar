import express from "express";
import crypto from "crypto";
import { initDatabase } from "./db.js";
import { verifyPassword, signJwt, verifyJwt, verifyTotp, createLoginRateLimiter } from "./auth.js";
import { encryptSecret, decryptSecret } from "./cryptoVault.js";
import { fetchAvailableModels, testAiConnection, runAiCatalogRecommendation } from "./aiProxy.js";
import { ensureDaily10ForToday } from "./dailyScheduler.js";

export async function createServer(options = {}) {
  const env = { ...process.env, ...options.env };
  const jwtSecret = env.JWT_SECRET || "dev-jwt-secret-change-in-prod";
  const vaultKey = env.VAULT_MASTER_KEY || "dev-vault-key-change-in-prod";
  const timezone = env.DAILY_TIMEZONE || "Asia/Kolkata";
  const totpSecret = env.ADMIN_TOTP_SECRET || "";

  const db = await initDatabase({
    databaseUrl: env.DATABASE_URL || "",
    adminEmail: env.ADMIN_EMAIL || "",
    adminPassword: env.ADMIN_PASSWORD || "",
    storeFileOverride: options.storeFileOverride
  });

  ensureDaily10ForToday(db, timezone);

  const app = express();
  app.use(express.json({ limit: "1mb" }));

  const loginLimiter = createLoginRateLimiter(8, 15 * 60 * 1000);

  function requireAdmin(req, res, next) {
    const auth = req.headers.authorization || "";
    const token = auth.startsWith("Bearer ") ? auth.slice(7).trim() : "";
    const claims = verifyJwt(token, jwtSecret);
    if (!claims || claims.role !== "admin") {
      return res.status(401).json({ error: "Admin authentication required." });
    }
    req.admin = claims;
    next();
  }

  function audit(adminEmail, action, details = {}) {
    db.state.auditLog.push({ adminEmail, action, details, at: new Date().toISOString() });
    if (db.state.auditLog.length > 500) db.state.auditLog = db.state.auditLog.slice(-500);
    db.persist();
  }

  // Health
  app.get("/api/health", (_req, res) => {
    res.json({
      status: "ok",
      service: "TechKadak App Radar Backend",
      databaseDriver: db.driver,
      catalogVersion: db.state.catalogVersion,
      appsCount: db.state.apps.length,
      timestamp: new Date().toISOString()
    });
  });

  // Catalog
  app.get("/api/catalog", (_req, res) => {
    const enriched = db.state.apps.map((a) => {
      const revs = db.state.reviews.filter((r) => r.appId === a.id && !r.hidden);
      const avg = revs.length ? revs.reduce((s, r) => s + r.rating, 0) / revs.length : 0;
      return { ...a, averageRating: Number(avg.toFixed(2)), reviewCount: revs.length };
    });
    res.json({ catalogVersion: db.state.catalogVersion, apps: enriched });
  });

  // Daily 10 + Archive
  app.get("/api/daily-10", (req, res) => {
    ensureDaily10ForToday(db, timezone);
    const { date } = req.query;
    if (date) {
      const match = db.state.dailyCollections.find((c) => c.date === date);
      if (!match) return res.status(404).json({ error: "Collection not found for date", fallback: db.state.dailyCollections[0] || null });
      return res.json({ collection: match, collections: db.state.dailyCollections });
    }
    res.json({ latest: db.state.dailyCollections[0] || null, collections: db.state.dailyCollections });
  });

  // Reviews
  app.get("/api/apps/:id/reviews", (req, res) => {
    const list = db.state.reviews.filter((r) => r.appId === req.params.id && !r.hidden);
    res.json({ reviews: list });
  });

  app.post("/api/apps/:id/reviews", (req, res) => {
    const { authorId, authorName, rating, comment } = req.body || {};
    const rVal = Number(rating);
    const text = String(comment || "").trim();
    if (!authorId || text.length < 4 || text.length > 1000 || !(rVal >= 1 && rVal <= 5)) {
      return res.status(400).json({ error: "Valid authorId, rating (1-5), and comment (4-1000 chars) required." });
    }
    const existingIdx = db.state.reviews.findIndex((r) => r.appId === req.params.id && r.authorId === authorId);
    const now = new Date().toISOString().slice(0, 10);
    const item = {
      id: existingIdx >= 0 ? db.state.reviews[existingIdx].id : `${req.params.id}_${authorId}`,
      appId: req.params.id,
      authorId: String(authorId),
      authorName: String(authorName || "User").slice(0, 60),
      rating: rVal,
      comment: text,
      helpfulCount: existingIdx >= 0 ? db.state.reviews[existingIdx].helpfulCount : 0,
      reported: false,
      hidden: false,
      createdAt: existingIdx >= 0 ? db.state.reviews[existingIdx].createdAt : now,
      updatedAt: now
    };
    if (existingIdx >= 0) db.state.reviews[existingIdx] = item;
    else db.state.reviews.push(item);
    db.persist();
    res.json({ review: item });
  });

  app.post("/api/reviews/:id/helpful", (req, res) => {
    const rev = db.state.reviews.find((r) => r.id === req.params.id);
    if (!rev) return res.status(404).json({ error: "Review not found" });
    rev.helpfulCount += 1;
    db.persist();
    res.json({ review: rev });
  });

  app.post("/api/reviews/:id/report", (req, res) => {
    const rev = db.state.reviews.find((r) => r.id === req.params.id);
    if (!rev) return res.status(404).json({ error: "Review not found" });
    rev.reported = true;
    db.state.moderationReports.push({
      id: `rep_${crypto.randomBytes(6).toString("hex")}`,
      targetType: "review",
      targetId: rev.id,
      reason: String(req.body?.reason || "User report").slice(0, 200),
      status: "open",
      createdAt: new Date().toISOString()
    });
    db.persist();
    res.json({ ok: true });
  });

  // Privacy-respecting opt-in analytics
  app.post("/api/analytics/event", (req, res) => {
    const { eventType, metadata } = req.body || {};
    if (!eventType) return res.status(400).json({ error: "eventType required" });
    db.state.analytics.push({ eventType: String(eventType).slice(0, 50), metadata: metadata || {}, at: new Date().toISOString() });
    if (db.state.analytics.length > 5000) db.state.analytics = db.state.analytics.slice(-5000);
    db.persist();
    res.json({ ok: true });
  });

  // AI Recommendations Proxy (never exposes API keys to client; gracefully falls back when disabled)
  app.post("/api/ai/recommend", async (req, res) => {
    const query = String(req.body?.query || "").trim();
    if (!query) return res.status(400).json({ error: "query required" });

    db.state.analytics.push({ eventType: "ai_request", metadata: { qLen: query.length }, at: new Date().toISOString() });
    db.persist();

    const cfg = db.state.aiConfig;
    const apiKey = decryptSecret(cfg.encryptedApiKey, vaultKey);
    if (cfg.enabled && apiKey && cfg.modelName) {
      try {
        const aiOut = await runAiCatalogRecommendation({ config: cfg, apiKey, query, apps: db.state.apps });
        return res.json(aiOut);
      } catch (err) {
        console.warn("[ai] Provider call failed, falling back to deterministic catalog matcher:", err.message);
      }
    }

    // Deterministic verified catalog matcher fallback
    const tokens = query.toLowerCase().split(/[^a-z0-9]+/).filter((t) => t.length >= 2);
    const ranked = db.state.apps
      .map((a) => {
        const hay = `${a.name} ${a.category} ${a.shortDescription} ${(a.tags || []).join(" ")}`.toLowerCase();
        let score = 0;
        for (const t of tokens) if (hay.includes(t)) score += 20;
        if (query.toLowerCase().includes("offline") && a.isOfflineCapable) score += 25;
        return { app: a, score };
      })
      .sort((x, y) => y.score - x.score)
      .slice(0, 5);

    res.json({
      mode: "catalog_fallback",
      summary: `Found ${ranked.length} verified apps matching "${query}".`,
      note: "Configure & enable a custom AI provider in Admin Panel for LLM-powered answers.",
      recommendations: ranked.map(({ app: a, score }) => ({
        appId: a.id,
        reason: `${a.category} • ${a.shortDescription}`,
        matchScore: Math.min(98, Math.max(60, score))
      }))
    });
  });

  // ---- SECURE ADMIN ROUTES ----

  app.post("/api/admin/login", (req, res) => {
    const ip = req.ip || "local";
    if (!loginLimiter.check(ip)) {
      return res.status(429).json({ error: "Too many failed login attempts. Try again later." });
    }
    const { email, password, totpCode } = req.body || {};
    const admin = db.state.users.find((u) => u.email === String(email || "").trim() && u.role === "admin");
    if (!admin || !verifyPassword(String(password || ""), admin.passwordHash)) {
      return res.status(401).json({ error: "Invalid admin credentials." });
    }
    if (!verifyTotp(String(totpCode || ""), totpSecret)) {
      return res.status(401).json({ error: "Invalid 2FA TOTP code." });
    }
    loginLimiter.reset(ip);
    const token = signJwt({ sub: admin.id, email: admin.email, role: admin.role }, jwtSecret);
    audit(admin.email, "admin_login");
    res.json({ token, email: admin.email, role: admin.role });
  });

  app.get("/api/admin/metrics", requireAdmin, (_req, res) => {
    const today = new Date().toISOString().slice(0, 10);
    res.json({
      registeredUsers: db.state.users.length,
      dailyActiveUsers: new Set(db.state.analytics.filter((e) => e.at.startsWith(today)).map((e) => e.metadata?.userId || "anon")).size,
      catalogApps: db.state.apps.length,
      publishedToday: db.state.dailyCollections.find((c) => c.date === today)?.appIds?.length || 0,
      appPageViews: db.state.analytics.filter((e) => e.eventType === "app_view").length,
      downloadRequests: db.state.analytics.filter((e) => e.eventType === "download_request").length,
      reviewCount: db.state.reviews.length,
      aiRequests: db.state.analytics.filter((e) => e.eventType === "ai_request").length,
      backendStatus: "healthy",
      databaseDriver: db.driver
    });
  });

  app.post("/api/admin/apps", requireAdmin, (req, res) => {
    const body = req.body || {};
    if (!body.id || !body.name) return res.status(400).json({ error: "id and name are required." });
    const idx = db.state.apps.findIndex((a) => a.id === body.id);
    const entry = {
      ...(idx >= 0 ? db.state.apps[idx] : {}),
      ...body,
      updatedAt: new Date().toISOString().slice(0, 10)
    };
    if (idx >= 0) db.state.apps[idx] = entry;
    else db.state.apps.unshift(entry);
    db.state.catalogVersion = `${new Date().toISOString().slice(0, 10).replace(/-/g, ".")}.${Date.now() % 1000}`;
    db.persist();
    audit(req.admin.email, "upsert_app", { appId: entry.id });
    res.json({ message: `Saved ${entry.name} (${entry.id})`, app: entry });
  });

  app.delete("/api/admin/apps/:id", requireAdmin, (req, res) => {
    const before = db.state.apps.length;
    db.state.apps = db.state.apps.filter((a) => a.id !== req.params.id);
    if (db.state.apps.length === before) return res.status(404).json({ error: "App not found" });
    db.persist();
    audit(req.admin.email, "delete_app", { appId: req.params.id });
    res.json({ message: `Deleted ${req.params.id}` });
  });

  app.post("/api/admin/daily-10/publish", requireAdmin, (req, res) => {
    const { date, title, appIds } = req.body || {};
    const unique = [...new Set(Array.isArray(appIds) ? appIds : [])].slice(0, 10);
    if (!date || unique.length === 0) return res.status(400).json({ error: "date and appIds required." });
    const col = { date, title: title || `Daily 10 — ${date}`, publishedAt: new Date().toISOString(), timezone, appIds: unique };
    db.state.dailyCollections = [col, ...db.state.dailyCollections.filter((c) => c.date !== date)];
    db.persist();
    audit(req.admin.email, "publish_daily10", { date, count: unique.length });
    res.json({ message: `Published Daily 10 for ${date}`, collection: col });
  });

  app.get("/api/admin/ai-config", requireAdmin, (_req, res) => {
    const c = db.state.aiConfig;
    res.json({
      enabled: !!c.enabled,
      providerName: c.providerName,
      providerType: c.providerType,
      baseUrl: c.baseUrl,
      hasApiKey: Boolean(c.encryptedApiKey),
      modelName: c.modelName,
      customHeadersJson: c.customHeadersJson,
      temperature: c.temperature,
      maxTokens: c.maxTokens,
      systemPrompt: c.systemPrompt,
      connectionStatus: c.connectionStatus,
      availableModels: c.availableModels || []
    });
  });

  app.put("/api/admin/ai-config", requireAdmin, (req, res) => {
    const b = req.body || {};
    const c = db.state.aiConfig;
    c.enabled = Boolean(b.enabled);
    if (b.providerName !== undefined) c.providerName = String(b.providerName);
    if (b.providerType !== undefined) c.providerType = String(b.providerType);
    if (b.baseUrl !== undefined) c.baseUrl = String(b.baseUrl);
    if (b.modelName !== undefined) c.modelName = String(b.modelName);
    if (b.customHeadersJson !== undefined) c.customHeadersJson = String(b.customHeadersJson);
    if (b.temperature !== undefined) c.temperature = Number(b.temperature);
    if (b.maxTokens !== undefined) c.maxTokens = Number(b.maxTokens);
    if (b.systemPrompt !== undefined) c.systemPrompt = String(b.systemPrompt);
    if (b.apiKey && String(b.apiKey).trim()) {
      c.encryptedApiKey = encryptSecret(String(b.apiKey).trim(), vaultKey);
      c.connectionStatus = "Key saved (encrypted)";
    }
    db.persist();
    audit(req.admin.email, "update_ai_config", { provider: c.providerName, model: c.modelName, enabled: c.enabled });
    res.json({ message: "AI configuration encrypted and saved on backend." });
  });

  app.post("/api/admin/ai-config/models", requireAdmin, async (req, res) => {
    try {
      const apiKey = req.body?.apiKey?.trim() || decryptSecret(db.state.aiConfig.encryptedApiKey, vaultKey);
      const models = await fetchAvailableModels({
        providerType: req.body?.providerType || db.state.aiConfig.providerType,
        baseUrl: req.body?.baseUrl || db.state.aiConfig.baseUrl,
        apiKey
      });
      db.state.aiConfig.availableModels = models;
      db.persist();
      res.json({ models });
    } catch (err) {
      res.status(400).json({ error: err.message });
    }
  });

  app.post("/api/admin/ai-config/test", requireAdmin, async (req, res) => {
    try {
      const apiKey = req.body?.apiKey?.trim() || decryptSecret(db.state.aiConfig.encryptedApiKey, vaultKey);
      const message = await testAiConnection({
        providerType: req.body?.providerType || db.state.aiConfig.providerType,
        baseUrl: req.body?.baseUrl || db.state.aiConfig.baseUrl,
        modelName: req.body?.modelName || db.state.aiConfig.modelName,
        apiKey
      });
      db.state.aiConfig.connectionStatus = message;
      db.persist();
      res.json({ message });
    } catch (err) {
      db.state.aiConfig.connectionStatus = `Failed: ${err.message}`;
      db.persist();
      res.status(400).json({ error: err.message });
    }
  });

  app.get("/api/admin/moderation", requireAdmin, (_req, res) => {
    res.json({ reports: db.state.moderationReports });
  });

  app.post("/api/admin/moderation/action", requireAdmin, (req, res) => {
    const { reportId, action } = req.body || {};
    const rep = db.state.moderationReports.find((r) => r.id === reportId);
    if (!rep) return res.status(404).json({ error: "Report not found" });
    if (action === "hide_content") {
      const rev = db.state.reviews.find((r) => r.id === rep.targetId);
      if (rev) rev.hidden = true;
      rep.status = "hidden";
    } else if (action === "suspend_user") {
      rep.status = "suspended";
    } else {
      rep.status = "dismissed";
    }
    db.persist();
    audit(req.admin.email, "moderation_action", { reportId, action });
    res.json({ message: `Moderation action '${action}' applied.` });
  });

  return { app, db };
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const port = Number(process.env.PORT || 8787);
  createServer().then(({ app }) => {
    app.listen(port, () => console.log(`[TechKadak App Radar Backend] listening on :${port}`));
  });
}
