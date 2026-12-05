import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";
import { hashPassword } from "./auth.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const SEED_PATH = path.resolve(__dirname, "../seed/catalog_seed.json");
const DATA_DIR = path.resolve(__dirname, "../data");
const STORE_PATH = path.join(DATA_DIR, "store.json");

export async function initDatabase({ databaseUrl, adminEmail, adminPassword, storeFileOverride }) {
  const seed = JSON.parse(fs.readFileSync(SEED_PATH, "utf8"));
  const targetStore = storeFileOverride || STORE_PATH;

  if (databaseUrl) {
    try {
      const { default: pg } = await import("pg");
      const pool = new pg.Pool({ connectionString: databaseUrl, max: 5 });
      const schemaSql = fs.readFileSync(path.resolve(__dirname, "../schema.sql"), "utf8");
      await pool.query(schemaSql);
      const countRes = await pool.query("SELECT COUNT(*)::int AS cnt FROM apps");
      if (countRes.rows[0].cnt === 0) {
        for (const app of seed.apps) {
          await pool.query(
            `INSERT INTO apps (id,name,package_name,developer,repo_full_name,icon_url,short_description,description,category,tags,source_type,license,version,release_date,updated_at,apk_size_bytes,apk_file_name,apk_download_url,sha256,min_android_sdk,github_stars,official_website,github_url,fdroid_url,screenshots,permissions,changelog,features,pros,cons,is_featured,is_editor_choice,is_offline_capable,is_free)
             VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19,$20,$21,$22,$23,$24,$25,$26,$27,$28,$29,$30,$31,$32,$33,$34)
             ON CONFLICT (id) DO NOTHING`,
            [
              app.id, app.name, app.packageName, app.developer, app.repoFullName, app.iconUrl,
              app.shortDescription, app.description, app.category, JSON.stringify(app.tags || []),
              app.sourceType, app.license, app.version, app.releaseDate, app.updatedAt,
              app.apkSizeBytes || 0, app.apkFileName || "", app.apkDownloadUrl || "", app.sha256 || "",
              app.minAndroidSdk || 24, app.githubStars || 0, app.officialWebsite || "", app.githubUrl || "",
              app.fdroidUrl || "", JSON.stringify(app.screenshots || []), JSON.stringify(app.permissions || []),
              app.changelog || "", JSON.stringify(app.features || []), JSON.stringify(app.pros || []),
              JSON.stringify(app.cons || []), !!app.isFeatured, !!app.isEditorChoice, !!app.isOfflineCapable, app.isFree !== false
            ]
          );
        }
        for (const col of seed.dailyCollections || []) {
          await pool.query(
            `INSERT INTO daily_collections (date, title, published_at, timezone, app_ids) VALUES ($1,$2,$3,$4,$5) ON CONFLICT (date) DO NOTHING`,
            [col.date, col.title, col.publishedAt, col.timezone, JSON.stringify(col.appIds)]
          );
        }
      }
      if (adminEmail && adminPassword) {
        const exists = await pool.query("SELECT id FROM users WHERE email=$1", [adminEmail]);
        if (exists.rows.length === 0) {
          await pool.query(
            `INSERT INTO users (id, email, display_name, role, password_hash) VALUES ($1,$2,$3,'admin',$4)`,
            ["admin-root", adminEmail, "TechKadak Admin", hashPassword(adminPassword)]
          );
        }
      }
      console.log("[db] Connected to PostgreSQL");
      // Also keep local store mirrored in memory wrapper for uniform API calls
    } catch (err) {
      console.warn("[db] PostgreSQL unavailable, falling back to local persistent store:", err.message);
    }
  }

  // Zero-config persistent JSON store (works immediately on local machine or ephemeral single-node free tier)
  fs.mkdirSync(path.dirname(targetStore), { recursive: true });
  let state;
  if (fs.existsSync(targetStore)) {
    state = JSON.parse(fs.readFileSync(targetStore, "utf8"));
  } else {
    state = {
      catalogVersion: seed.catalogVersion || "2026.12.05.1",
      apps: seed.apps || [],
      dailyCollections: seed.dailyCollections || [],
      users: [],
      reviews: [],
      moderationReports: [],
      aiConfig: {
        enabled: false,
        providerName: "OpenAI-Compatible",
        providerType: "openai_compatible",
        baseUrl: "https://api.openai.com/v1",
        encryptedApiKey: "",
        modelName: "",
        customHeadersJson: "{}",
        temperature: 0.4,
        maxTokens: 700,
        systemPrompt: "You are TechKadak App Radar AI. Recommend ONLY verified Android apps from the provided catalog with clear reasons, honest limitations, and official sources.",
        connectionStatus: "Not configured",
        availableModels: []
      },
      analytics: [],
      auditLog: []
    };
  }

  if (adminEmail && adminPassword && !state.users.some((u) => u.email === adminEmail)) {
    state.users.push({
      id: "admin-root",
      email: adminEmail,
      displayName: "TechKadak Admin",
      role: "admin",
      passwordHash: hashPassword(adminPassword),
      suspended: false,
      createdAt: new Date().toISOString()
    });
  }

  const persist = () => fs.writeFileSync(targetStore, JSON.stringify(state, null, 2));
  persist();

  return {
    driver: databaseUrl ? "postgres+local" : "local_json",
    state,
    persist
  };
}
