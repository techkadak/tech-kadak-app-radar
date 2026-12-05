-- TechKadak – App Radar PostgreSQL Schema (Free-Tier Compatible: Neon / Supabase / Render)
-- Migration 001: Core Marketplace, Daily 10, Reviews, Admin RBAC, Encrypted AI Config & Audit Log

CREATE TABLE IF NOT EXISTS apps (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    package_name TEXT NOT NULL,
    developer TEXT NOT NULL,
    repo_full_name TEXT DEFAULT '',
    icon_url TEXT DEFAULT '',
    short_description TEXT DEFAULT '',
    description TEXT DEFAULT '',
    category TEXT NOT NULL,
    tags JSONB DEFAULT '[]'::jsonb,
    source_type TEXT NOT NULL DEFAULT 'GitHub',
    license TEXT DEFAULT 'Open Source',
    version TEXT NOT NULL DEFAULT '1.0.0',
    release_date TEXT DEFAULT '',
    updated_at TEXT DEFAULT '',
    apk_size_bytes BIGINT DEFAULT 0,
    apk_file_name TEXT DEFAULT '',
    apk_download_url TEXT DEFAULT '',
    sha256 TEXT DEFAULT '',
    min_android_sdk INTEGER DEFAULT 24,
    github_stars INTEGER DEFAULT 0,
    official_website TEXT DEFAULT '',
    github_url TEXT DEFAULT '',
    fdroid_url TEXT DEFAULT '',
    screenshots JSONB DEFAULT '[]'::jsonb,
    permissions JSONB DEFAULT '[]'::jsonb,
    changelog TEXT DEFAULT '',
    features JSONB DEFAULT '[]'::jsonb,
    pros JSONB DEFAULT '[]'::jsonb,
    cons JSONB DEFAULT '[]'::jsonb,
    is_featured BOOLEAN DEFAULT FALSE,
    is_editor_choice BOOLEAN DEFAULT FALSE,
    is_offline_capable BOOLEAN DEFAULT FALSE,
    is_free BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_apps_category ON apps(category);
CREATE INDEX IF NOT EXISTS idx_apps_updated_at ON apps(updated_at DESC);

CREATE TABLE IF NOT EXISTS daily_collections (
    date TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    published_at TEXT NOT NULL,
    timezone TEXT NOT NULL DEFAULT 'Asia/Kolkata',
    app_ids JSONB NOT NULL DEFAULT '[]'::jsonb
);

CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY,
    email TEXT UNIQUE,
    display_name TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'user', -- user | moderator | admin
    password_hash TEXT DEFAULT '',
    suspended BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS reviews (
    id TEXT PRIMARY KEY,
    app_id TEXT NOT NULL REFERENCES apps(id) ON DELETE CASCADE,
    author_id TEXT NOT NULL,
    author_name TEXT NOT NULL,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT NOT NULL,
    helpful_count INTEGER DEFAULT 0,
    reported BOOLEAN DEFAULT FALSE,
    hidden BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (app_id, author_id)
);

CREATE TABLE IF NOT EXISTS moderation_reports (
    id TEXT PRIMARY KEY,
    target_type TEXT NOT NULL,
    target_id TEXT NOT NULL,
    reason TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'open', -- open | hidden | suspended | dismissed
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS ai_config (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    enabled BOOLEAN DEFAULT FALSE,
    provider_name TEXT DEFAULT 'OpenAI-Compatible',
    provider_type TEXT DEFAULT 'openai_compatible',
    base_url TEXT DEFAULT 'https://api.openai.com/v1',
    encrypted_api_key TEXT DEFAULT '',
    model_name TEXT DEFAULT '',
    custom_headers_json TEXT DEFAULT '{}',
    temperature REAL DEFAULT 0.4,
    max_tokens INTEGER DEFAULT 700,
    system_prompt TEXT DEFAULT '',
    connection_status TEXT DEFAULT 'Not configured',
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS analytics_events (
    id BIGSERIAL PRIMARY KEY,
    event_type TEXT NOT NULL,
    metadata JSONB DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS admin_audit_log (
    id BIGSERIAL PRIMARY KEY,
    admin_email TEXT NOT NULL,
    action TEXT NOT NULL,
    details JSONB DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
