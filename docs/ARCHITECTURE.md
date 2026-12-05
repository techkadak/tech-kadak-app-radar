# Architecture & Free-Tier Scaling Guide

## Android (MVVM + Clean Architecture)
- **UI Layer:** Jetpack Compose + Material 3 + Navigation Compose + Coil + Lottie.
- **State Layer:** `AppRadarViewModel` with Kotlin `StateFlow` + `combine` reactive streams.
- **Data Layer:** Offline-first `AppRadarRepository` combining Room (`apps`, `daily_collections`, `downloads`, `reviews`, `search_history`, `saved_apps`), DataStore Preferences, Retrofit (`GitHubApiService`, `BackendApiService`), `FirebaseBridge`, and OkHttp streaming `DownloadManagerEngine`.
- **Background Sync:** `WorkManager` (`DailyRefreshWorker`) running every 12h on connected networks.

## Backend Free-Tier Limits & Migration Path
- **Starter Free Tier:** Deploy `backend/` on Render Free Web Service or Railway + Neon/Supabase Free PostgreSQL (500 MB DB) + Firebase Spark Free Auth/Firestore.
- **Known Free Limits:** Free web services may cold-start after 15 min idle; unauthenticated GitHub API allows 60 req/hr/IP (set `GITHUB_API_TOKEN` on backend for 5,000 req/hr).
- **Scaling Path:** Move PostgreSQL to a paid managed tier, add Redis response caching for `/api/catalog`, and put Cloudflare CDN in front of static icons/catalog JSON without changing the Android APK.
