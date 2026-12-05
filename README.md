<div align="center">

<img src="docs/assets/hero-banner.png" alt="TECH KADAK – App Radar Hero Banner" width="100%" />

# ⚡ TechKadak — App Radar

### **DISCOVER · EXPLORE · UPDATE**

*A next-generation, open-source Android app marketplace & verified discovery platform crafted with the signature **TECH KADAK** neon-lime aesthetic.*

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-7.0%2B_(API_24)-3DDC84?style=for-the-badge&logo=android&logoColor=black)](https://developer.android.com/)
[![Firebase](https://img.shields.io/badge/Firebase-Spark_Free-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](docs/FIREBASE_SETUP.md)
[![Node.js](https://img.shields.io/badge/Backend-Node.js_20_%2B_PostgreSQL-339933?style=for-the-badge&logo=nodedotjs&logoColor=white)](backend/)
[![Build APK](https://github.com/techkadak/tech-kadak-app-radar/actions/workflows/build-apk.yml/badge.svg)](https://github.com/techkadak/tech-kadak-app-radar/actions/workflows/build-apk.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-7CFF00?style=for-the-badge)](LICENSE)

[![Instagram @techkadak](https://img.shields.io/badge/Instagram-%40techkadak-E4405F?style=flat-square&logo=instagram&logoColor=white)](https://www.instagram.com/techkadak/)
[![YouTube @aakuop](https://img.shields.io/badge/YouTube-%40aakuop-FF0000?style=flat-square&logo=youtube&logoColor=white)](https://youtube.com/@aakuop)

</div>

---

## ✨ What Makes TechKadak – App Radar Different

Unlike clone app stores or scraped APK mirrors, **TechKadak (App Radar)** is engineered from the ground up for transparency, performance on 4GB RAM Android phones, and verified official sources:

- ✅ **Zero Fake Data** — Every bundled catalog entry (26 real open-source Android apps across all 20 categories) is verified directly against official **GitHub Releases** and **F-Droid** APIs. Community ratings start honestly at `0` until real users submit reviews.
- ✅ **Safe System Installations** — Streaming OkHttp Download Manager with pause/resume (HTTP Range), SHA-256 verification, and Android `FileProvider` + official system `PackageInstaller` confirmation. Never performs silent installs.
- ✅ **Offline-First & Lightweight** — Room database cache + WorkManager background sync + DataStore preferences keep scrolling buttery smooth even offline.
- ✅ **Full-Stack Ready** — Ships with a free-tier-ready **Node.js (Express) + PostgreSQL** backend (with zero-config local fallback), protected Admin Panel, and AES-256-GCM encrypted custom AI provider proxy.

---

## 🎨 7 Built-in Themes & Custom Theme Studio

<div align="center">
  <img src="docs/assets/themes-showcase.png" alt="TechKadak 7 Themes & Pillars Showcase" width="100%" />
</div>

| # | Theme Preset | Visual Character | Saved Locally |
|:-:|:---|:---|:---:|
| 1 | **TECH KADAK Neon** *(Default)* | Signature carbon black (`#050705`) + electric neon lime (`#7CFF00`) | DataStore |
| 2 | **Pure Black AMOLED** | True `#000000` battery-saving OLED canvas | DataStore |
| 3 | **Dark Glass** | Frosted obsidian cards with subtle luminous borders | DataStore |
| 4 | **Light Premium** | Crisp daylight surfaces with high-contrast forest-lime accents | DataStore |
| 5 | **Midnight Purple** | Deep indigo twilight with neon violet highlights | DataStore |
| 6 | **Ocean Blue** | Abyssal navy palette with electric cyan accents | DataStore |
| 7 | **Custom Theme Studio** | Interactive accent swatch, background, card style, corner radius & dark/light toggle | DataStore |

---

## 🚀 Feature Matrix

| Module | Highlights |
|:---|:---|
| **🎬 Splash & Replaceable Intro** | Smooth neon radar animation backed by `lottie-compose`. Drop any custom Lottie JSON over `app/src/main/assets/intro_animation_placeholder.json` with zero code edits. Followed by Welcome + dismissible Instagram/YouTube Follow popup. |
| **🏠 Home Dashboard (11 Sections)** | Featured Apps, **Today's Top 10 Apps** (date-stamped + archive), Newly Added, Trending, Open Source, AI Recommended, Most Useful, Recently Updated, Editor's Choice, Hidden Gems, and Recommended for You. |
| **📅 Daily 10 Engine** | Timezone-aware (`Asia/Kolkata`) daily drops with duplicate prevention, browsable previous-day archive, and graceful fallback to the last successful drop if offline. |
| **🗂️ All 20 Categories** | AI Applications, AI Tools, Productivity, Android Customization, Privacy & Security, Open Source, Gaming Tools, Photography, Video Editing, Audio Tools, File Managers, Browsers, Communication, Education, Developer Tools, Termux Tools, Automation, Personalization, Offline Applications, Hidden Gems. |
| **🔎 Instant Search & Filters** | Live search, quick suggestions, recent search history (with clear), category/source/free/offline/Android-version filters, and sorting by stars, newest, updated, or rating. |
| **📦 Download Manager & Update Center** | Real OkHttp streaming progress, HTTP Range pause/resume, cancel/retry, SHA-256 verification, `PackageManager` installed-version comparison, catalog update badge, and Live GitHub Open-Source Repo Explorer. |
| **🤖 AI App Radar** | Natural-language queries (`"Suggest offline apps"`, `"Best apps for 4GB RAM phones"`) routed via backend encrypted AI proxy (OpenAI-compatible & Gemini) with zero-hallucination local catalog fallback. |
| **🛡️ Protected Admin Panel** | Accessible via `Settings → Admin Login`. Protected by backend `scrypt` password hashing, signed JWT, login rate limiting, optional TOTP 2FA, and audit logging. Manage metrics, apps, Daily 10 publishing, custom AI API config, and community moderation. |
| **🔒 Privacy & Optional Auth** | Full Guest Mode out of the box. Optional Firebase Spark Email/Google sign-in for cloud-synced reviews. Analytics opt-in OFF by default, granular 6-category notification toggles, and one-tap Account & Data Deletion. |

---

## 🏗️ System Architecture

```mermaid
flowchart LR
    subgraph Android["📱 TechKadak Android App (in.techkadak.appradar)"]
        UI["Jetpack Compose + Material 3\n(7 Themes + Lottie Splash)"]
        VM["AppRadarViewModel\n(Coroutines + StateFlow)"]
        REPO["AppRadarRepository"]
        ROOM["Room DB\n(Offline Catalog, Daily 10,\nDownloads, Reviews, History)"]
        DS["DataStore\n(Themes, Privacy, Notifs)"]
        DL["DownloadManagerEngine\n(OkHttp Range + SHA-256 +\nFileProvider Installer)"]
        UI --> VM --> REPO
        REPO --> ROOM
        REPO --> DS
        REPO --> DL
    end

    subgraph Cloud["☁️ External & Backend Services"]
        GH["GitHub REST API\n(Live Releases + ETag)"]
        FB["Firebase Spark Free\n(Optional Auth + Firestore)"]
        API["Node.js Express Backend\n(scrypt + JWT + TOTP +\nAES-256-GCM AI Vault)"]
        PG["PostgreSQL / Local Store"]
        AI["Custom OpenAI / Gemini\nProvider (Server-Side Only)"]
        API --> PG
        API --> AI
    end

    REPO --> GH
    REPO --> FB
    REPO --> API
```

---

## 🛠️ Tech Stack & Project Structure

| Layer | Technologies |
|:---|:---|
| **Android App** | Kotlin 2.0.20, Jetpack Compose, Material 3, Navigation Compose, Room (KSP), DataStore, WorkManager, Retrofit 2, OkHttp 4, Coil, Lottie Compose, Firebase Spark BOM |
| **Backend API** | Node.js 20, Express 4, PostgreSQL (`pg`) + zero-config local JSON fallback, native Node `crypto` (`scrypt`, `AES-256-GCM`, `HMAC-SHA256`, RFC 6238 TOTP) |
| **CI / Quality** | GitHub Actions (`build-apk.yml`) running JUnit tests, Android Debug APK build, and automated backend smoke tests on every push |

```text
tech-kadak-app-radar/
├── app/
│   ├── build.gradle.kts              # Auto-enables Firebase when app/google-services.json exists
│   ├── google-services.json.example  # Safe template (real file is gitignored)
│   └── src/main/
│       ├── assets/
│       │   ├── catalog_seed.json               # 26 live-verified real open-source Android apps
│       │   └── intro_animation_placeholder.json # Replaceable Lottie splash asset
│       └── java/com/techkadak/appradar/
│           ├── data/ (model, local, remote, download, repository)
│           ├── worker/ (DailyRefreshWorker)
│           └── ui/ (theme, components, navigation, viewmodel, screens)
├── backend/
│   ├── schema.sql                    # Full PostgreSQL schema & indexes
│   ├── .env.example                  # Environment variable template
│   ├── src/ (server.js, db.js, auth.js, cryptoVault.js, aiProxy.js, dailyScheduler.js)
│   └── test/smoke.mjs                # Automated end-to-end REST + auth + encryption test
├── docs/ (ARCHITECTURE.md, API.md, FIREBASE_SETUP.md, ADMIN_SETUP.md, assets/)
└── .github/ (workflows/build-apk.yml, ISSUE_TEMPLATE/)
```

---

## ⚡ Quick Start

<details>
<summary><strong>1. Build the Android APK Locally</strong></summary>

```bash
# Clone the repository
git clone https://github.com/techkadak/tech-kadak-app-radar.git
cd tech-kadak-app-radar

# (Optional) Place your Firebase Spark config for Auth & Firestore cloud sync:
# cp /path/to/google-services.json app/google-services.json

# Run unit tests and compile the Debug APK
./gradlew testDebugUnitTest assembleDebug
```

Built APK output: `app/build/outputs/apk/debug/app-debug.apk`

</details>

<details>
<summary><strong>2. Run or Deploy the Backend API (Free-Tier Ready)</strong></summary>

```bash
cd backend
cp .env.example .env
# Edit .env with strong random JWT_SECRET, VAULT_MASTER_KEY, ADMIN_EMAIL & ADMIN_PASSWORD
npm install
npm test
npm start
```

Deploy directly on **Render**, **Railway**, or **Fly.io** paired with **Neon** or **Supabase** free-tier PostgreSQL. Then set your backend HTTPS URL in **TechKadak → Settings → Backend Server URL**.

</details>

<details>
<summary><strong>3. Replace the Custom Splash Intro Animation</strong></summary>

Replace `app/src/main/assets/intro_animation_placeholder.json` with any Lottie JSON file exported from After Effects / LottieFiles and rebuild — `SplashScreen.kt` loads it automatically with smooth scale/fade transitions.

</details>

---

## 🔐 Security & Privacy Guarantees

- **Zero Secrets in Repository or APK:** `app/google-services.json`, `.env`, keystores (`*.jks`), admin passwords, and AI provider keys are strictly gitignored and never embedded in the APK.
- **Encrypted AI Key Vault:** Custom OpenAI/Gemini API keys entered in the Admin Panel are transmitted only to your backend and encrypted at rest using **AES-256-GCM**.
- **Protected Admin Auth:** Server-side salted `scrypt` password hashing, signed short-lived JWT tokens, brute-force IP rate limiting, optional TOTP 2FA, and immutable audit logs.
- **No Silent Installs / No Spying:** APKs pass through Android's official `FileProvider` and system package installer; installed-app checks stay local on-device.

---

## 📚 Documentation

- [Architecture & Free-Tier Scaling Guide](docs/ARCHITECTURE.md)
- [REST API Reference](docs/API.md)
- [Firebase Spark Free-Tier Setup](docs/FIREBASE_SETUP.md)
- [Admin Panel & Custom AI Setup](docs/ADMIN_SETUP.md)
- [Contributing Guidelines](CONTRIBUTING.md)

---

<div align="center">

Built with ⚡ by **TECH KADAK**  
[Instagram `@techkadak`](https://www.instagram.com/techkadak/) • [YouTube `@aakuop`](https://youtube.com/@aakuop) • [Report an Issue](https://github.com/techkadak/tech-kadak-app-radar/issues)

</div>
