package com.techkadak.appradar.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.techkadak.appradar.data.download.DownloadManagerEngine
import com.techkadak.appradar.data.local.*
import com.techkadak.appradar.data.model.*
import com.techkadak.appradar.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class AppRadarRepository(
    private val context: Context,
    private val db: AppRadarDatabase,
    val prefs: PreferencesStore,
    val firebase: FirebaseBridge,
    val downloader: DownloadManagerEngine
) {
    private val gson = Gson()
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "TechKadak-AppRadar/1.0")
                .header("Accept", "application/vnd.github+json")
                .build()
            chain.proceed(req)
        }
        .build()

    private val githubApi: GitHubApiService = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(GitHubApiService::class.java)

    private val etagCache = mutableMapOf<String, String>()

    val apps: Flow<List<AppEntry>> = db.appDao().observeAll()
    val dailyCollections: Flow<List<DailyCollectionEntity>> = db.dailyCollectionDao().observeAll()
    val downloads: Flow<List<DownloadRecord>> = db.downloadDao().observeAll()
    val searchHistory: Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().observeRecent()
    val savedAppIds: Flow<List<String>> = db.savedAppDao().observeSavedIds()

    fun observeApp(id: String): Flow<AppEntry?> = db.appDao().observeById(id)
    fun observeReviews(appId: String): Flow<List<ReviewEntity>> = db.reviewDao().observeForApp(appId)

    private suspend fun backendApiOrNull(): BackendApiService? {
        val base = prefs.backendBaseUrl.first().trim().trimEnd('/')
        if (base.isBlank() || (!base.startsWith("http://") && !base.startsWith("https://"))) return null
        return Retrofit.Builder()
            .baseUrl("$base/")
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(BackendApiService::class.java)
    }

    suspend fun ensureSeedCatalogLoaded() = withContext(Dispatchers.IO) {
        if (db.appDao().count() > 0) return@withContext
        val raw = context.assets.open("catalog_seed.json").bufferedReader().use { it.readText() }
        val root = JsonParser.parseString(raw).asJsonObject
        val catalogVer = root.get("catalogVersion")?.asString ?: "2026.12.05.1"
        prefs.setCatalogVersion(catalogVer)

        val appsArr = root.getAsJsonArray("apps") ?: JsonArray()
        val parsedApps = appsArr.map { parseAppJson(it.asJsonObject) }
        db.appDao().upsertAll(parsedApps)

        val dailyArr = root.getAsJsonArray("dailyCollections") ?: JsonArray()
        val parsedDaily = dailyArr.map { el ->
            val obj = el.asJsonObject
            DailyCollectionEntity(
                date = obj.get("date").asString,
                title = obj.get("title")?.asString ?: "Daily 10 Apps",
                publishedAt = obj.get("publishedAt")?.asString ?: "",
                timezone = obj.get("timezone")?.asString ?: "Asia/Kolkata",
                appIdsJson = obj.getAsJsonArray("appIds")?.toString() ?: "[]"
            )
        }
        db.dailyCollectionDao().upsertAll(parsedDaily)
    }

    suspend fun syncFromBackendIfConfigured(): Result<CatalogUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val currentVer = prefs.catalogVersion.first()
            val api = backendApiOrNull() ?: return@runCatching CatalogUpdateInfo(
                currentVersion = currentVer,
                latestVersion = currentVer,
                hasUpdate = false,
                summary = "Using verified offline & GitHub catalog. Set your Backend Server URL in Settings for live cloud sync."
            )
            val resp = api.getCatalog()
            if (!resp.isSuccessful) error("Backend returned HTTP ${resp.code()}")
            val body = resp.body() ?: error("Empty catalog response")
            val remoteVer = body.get("catalogVersion")?.asString ?: currentVer
            val appsArr = body.getAsJsonArray("apps")
            if (appsArr != null && appsArr.size() > 0) {
                db.appDao().upsertAll(appsArr.map { parseAppJson(it.asJsonObject) })
            }
            val dailyResp = runCatching { api.getDaily10() }.getOrNull()
            if (dailyResp?.isSuccessful == true) {
                val dBody = dailyResp.body()
                val cols = dBody?.getAsJsonArray("collections")
                if (cols != null && cols.size() > 0) {
                    val entities = cols.map { el ->
                        val o = el.asJsonObject
                        DailyCollectionEntity(
                            date = o.get("date").asString,
                            title = o.get("title")?.asString ?: "Daily 10 Apps",
                            publishedAt = o.get("publishedAt")?.asString ?: "",
                            timezone = o.get("timezone")?.asString ?: "Asia/Kolkata",
                            appIdsJson = o.getAsJsonArray("appIds")?.toString() ?: "[]"
                        )
                    }
                    db.dailyCollectionDao().upsertAll(entities)
                }
            }
            val updated = remoteVer != currentVer
            if (updated) prefs.setCatalogVersion(remoteVer)
            CatalogUpdateInfo(
                currentVersion = currentVer,
                latestVersion = remoteVer,
                hasUpdate = updated,
                summary = if (updated) "Catalog updated to $remoteVer" else "Catalog is up to date ($currentVer)"
            )
        }
    }

    suspend fun fetchLiveGitHubRelease(app: AppEntry): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val parts = app.repoFullName.split("/")
            if (parts.size != 2) error("Invalid GitHub repository format: ${app.repoFullName}")
            val key = "rel:${app.repoFullName}"
            val resp = githubApi.getLatestRelease(parts[0], parts[1], etagCache[key])
            if (resp.code() == 304) {
                return@runCatching GitHubReleaseInfo(
                    repoFullName = app.repoFullName,
                    tagName = app.version,
                    releaseName = "${app.name} ${app.version}",
                    publishedAt = app.releaseDate,
                    body = app.changelog,
                    apkName = app.apkFileName,
                    apkUrl = app.apkDownloadUrl,
                    apkSizeBytes = app.apkSizeBytes,
                    htmlUrl = "${app.githubUrl}/releases"
                )
            }
            if (resp.code() == 403 || resp.code() == 429) {
                error("GitHub API rate limit reached — showing cached verified release ${app.version}.")
            }
            if (!resp.isSuccessful) error("GitHub returned HTTP ${resp.code()}")
            resp.headers()["ETag"]?.let { etagCache[key] = it }
            val dto = resp.body() ?: error("Empty GitHub release response")
            val apks = dto.assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
            val chosen = apks.firstOrNull {
                val n = it.name.lowercase()
                n.contains("universal") || n.contains("arm64") || n.contains("release")
            } ?: apks.firstOrNull()

            // Persist refreshed metadata into Room
            val updatedApp = app.copy(
                version = dto.tagName.ifBlank { app.version },
                releaseDate = dto.publishedAt?.take(10) ?: app.releaseDate,
                updatedAt = dto.publishedAt?.take(10) ?: app.updatedAt,
                changelog = dto.body?.take(1500)?.ifBlank { app.changelog } ?: app.changelog,
                apkFileName = chosen?.name ?: app.apkFileName,
                apkDownloadUrl = chosen?.downloadUrl ?: app.apkDownloadUrl,
                apkSizeBytes = chosen?.size ?: app.apkSizeBytes
            )
            db.appDao().upsert(updatedApp)

            GitHubReleaseInfo(
                repoFullName = app.repoFullName,
                tagName = dto.tagName,
                releaseName = dto.name ?: dto.tagName,
                publishedAt = dto.publishedAt?.take(10) ?: "",
                body = dto.body ?: "No release notes provided.",
                apkName = chosen?.name ?: "",
                apkUrl = chosen?.downloadUrl ?: "",
                apkSizeBytes = chosen?.size ?: 0L,
                htmlUrl = dto.htmlUrl
            )
        }
    }

    suspend fun searchGitHubOpenSource(query: String): Result<List<GhRepoDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = "${query.trim()} android apk in:name,description,topics"
            val resp = githubApi.searchAndroidRepos(q)
            if (resp.code() == 403 || resp.code() == 429) {
                error("GitHub API rate limit reached. Try again in a few minutes.")
            }
            if (!resp.isSuccessful) error("GitHub Search HTTP ${resp.code()}")
            resp.body()?.items ?: emptyList()
        }
    }

    /**
     * Daily discovery: pulls up to 20 real Android repos from GitHub and adds
     * them to the catalog (deduped, id-prefixed). Returns number added.
     */
    suspend fun addDailyNewApps(): Int = withContext(Dispatchers.IO) {
        runCatching {
            val resp = githubApi.searchAndroidRepos("android language:kotlin", perPage = 20)
            if (resp.code() == 403 || resp.code() == 429) return@runCatching 0
            if (!resp.isSuccessful) return@runCatching 0
            val repos = resp.body()?.items ?: emptyList()
            val existingIds = db.appDao().observeAll().first().map { it.id }.toSet()
            val today = java.time.LocalDate.now().toString()
            val entries = repos.mapNotNull { repo ->
                val id = "gh_${repo.fullName.replace("/", "_")}"
                if (id in existingIds) return@mapNotNull null
                AppEntry(
                    id = id,
                    name = repo.name.replace("-", " ").replaceFirstChar { it.uppercase() },
                    packageName = "",
                    developer = repo.owner.login,
                    repoFullName = repo.fullName,
                    iconUrl = repo.owner.avatarUrl,
                    shortDescription = (repo.description ?: "Fresh open-source Android project discovered by TechKadak.").take(90),
                    description = repo.description ?: "Automatically discovered open-source Android project. Visit the GitHub repository for details.",
                    category = "New Releases",
                    tagsJson = "[\"Open Source\",\"New Releases\"]",
                    sourceType = "GitHub",
                    license = repo.license?.spdxId ?: "",
                    version = "latest",
                    releaseDate = today,
                    updatedAt = today,
                    apkSizeBytes = 0L,
                    apkFileName = "",
                    apkDownloadUrl = "",
                    sha256 = "",
                    minAndroidSdk = 24,
                    githubStars = repo.stars,
                    officialWebsite = repo.homepage ?: "",
                    githubUrl = repo.htmlUrl,
                    fdroidUrl = "",
                    screenshotsJson = "[]",
                    permissionsJson = "[]",
                    changelog = "Discovered via GitHub — open repository for release details.",
                    featuresJson = "[]",
                    prosJson = "[]",
                    consJson = "[]",
                    isFeatured = false,
                    isEditorChoice = false,
                    isOfflineCapable = true,
                    isFree = true,
                    averageRating = 0.0,
                    reviewCount = 0
                )
            }
            if (entries.isNotEmpty()) db.appDao().upsertAll(entries)
            entries.size
        }.getOrDefault(0)
    }

    fun compareInstalledApps(catalog: List<AppEntry>): List<InstalledAppComparison> {
        val pm = context.packageManager
        return catalog.map { app ->
            val installedVer = runCatching {
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(app.packageName, 0)
                }
                pkgInfo.versionName
            }.getOrNull()
            val hasUpdate = installedVer != null && isNewerVersion(app.version, installedVer)
            InstalledAppComparison(
                app = app,
                installedVersion = installedVer,
                isInstalled = installedVer != null,
                hasUpdate = hasUpdate
            )
        }
    }

    suspend fun toggleSaveApp(appId: String) {
        val current = db.savedAppDao().observeSavedIds().first()
        if (appId in current) {
            db.savedAppDao().remove(appId)
        } else {
            db.savedAppDao().save(SavedAppEntity(appId))
        }
    }

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.length >= 2) {
            db.searchHistoryDao().upsert(SearchHistoryEntity(clean, System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() = db.searchHistoryDao().clearAll()

    suspend fun refreshReviews(appId: String) = withContext(Dispatchers.IO) {
        val cloudReviews = mutableListOf<ReviewEntity>()
        if (firebase.isEnabled) {
            cloudReviews += firebase.fetchFirestoreReviews(appId)
        }
        val api = backendApiOrNull()
        if (api != null) {
            runCatching {
                val resp = api.getReviews(appId)
                if (resp.isSuccessful) {
                    val arr = resp.body()?.getAsJsonArray("reviews") ?: JsonArray()
                    arr.forEach { el ->
                        val o = el.asJsonObject
                        cloudReviews += ReviewEntity(
                            id = o.get("id").asString,
                            appId = appId,
                            authorId = o.get("authorId")?.asString ?: "user",
                            authorName = o.get("authorName")?.asString ?: "User",
                            rating = (o.get("rating")?.asInt ?: 5).coerceIn(1, 5),
                            comment = o.get("comment")?.asString ?: "",
                            helpfulCount = o.get("helpfulCount")?.asInt ?: 0,
                            reported = o.get("reported")?.asBoolean ?: false,
                            syncedToCloud = true,
                            createdAt = o.get("createdAt")?.asString ?: "",
                            updatedAt = o.get("updatedAt")?.asString ?: ""
                        )
                    }
                }
            }
        }
        if (cloudReviews.isNotEmpty()) {
            db.reviewDao().upsertAll(cloudReviews)
            recalculateAppRating(appId)
        }
    }

    suspend fun submitReview(appId: String, rating: Int, comment: String): Result<ReviewEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = comment.trim()
            if (clean.length < 4) error("Please write at least a short review (4+ characters).")
            val profile = prefs.userProfile.first()
            val authorId = if (profile.isSignedIn && profile.uid.isNotBlank()) profile.uid else "local_device_user"
            val authorName = if (profile.isSignedIn) profile.displayName else "Guest Reviewer"
            val existing = db.reviewDao().getByAppAndAuthor(appId, authorId)
            val now = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val review = ReviewEntity(
                id = existing?.id ?: "${appId}_${authorId}",
                appId = appId,
                authorId = authorId,
                authorName = authorName,
                rating = rating.coerceIn(1, 5),
                comment = clean,
                helpfulCount = existing?.helpfulCount ?: 0,
                reported = false,
                syncedToCloud = false,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            var synced = false
            if (firebase.isEnabled) {
                synced = firebase.syncReviewToFirestore(review)
            }
            backendApiOrNull()?.let { api ->
                runCatching {
                    val r = api.submitReview(
                        appId,
                        mapOf(
                            "authorId" to authorId,
                            "authorName" to authorName,
                            "rating" to review.rating,
                            "comment" to review.comment
                        )
                    )
                    if (r.isSuccessful) synced = true
                }
            }
            val finalReview = review.copy(syncedToCloud = synced)
            db.reviewDao().upsert(finalReview)
            recalculateAppRating(appId)
            finalReview
        }
    }

    suspend fun markReviewHelpful(reviewId: String) {
        db.reviewDao().incrementHelpful(reviewId)
        backendApiOrNull()?.let { runCatching { it.markHelpful(reviewId) } }
    }

    suspend fun reportReview(reviewId: String, reason: String) {
        db.reviewDao().markReported(reviewId)
        backendApiOrNull()?.let { runCatching { it.reportReview(reviewId, mapOf("reason" to reason)) } }
    }

    private suspend fun recalculateAppRating(appId: String) {
        val all = db.reviewDao().getForApp(appId).filter { !it.reported }
        val app = db.appDao().getById(appId) ?: return
        val avg = if (all.isEmpty()) 0f else all.map { it.rating }.average().toFloat()
        db.appDao().upsert(app.copy(averageRating = avg, reviewCount = all.size))
    }

    suspend fun queryAiRecommendations(query: String, savedIds: List<String>): AiQueryResult = withContext(Dispatchers.IO) {
        val allApps = db.appDao().getAll()
        val api = backendApiOrNull()
        if (api != null) {
            val remote = runCatching {
                val resp = api.aiRecommend(mapOf("query" to query, "savedAppIds" to savedIds))
                if (!resp.isSuccessful) error("HTTP ${resp.code()}")
                val body = resp.body() ?: error("Empty body")
                val mode = body.get("mode")?.asString ?: "backend_ai"
                val summary = body.get("summary")?.asString ?: "Here are verified catalog recommendations."
                val recsArr = body.getAsJsonArray("recommendations") ?: JsonArray()
                val byId = allApps.associateBy { it.id }
                val items = recsArr.mapNotNull { el ->
                    val o = el.asJsonObject
                    val app = byId[o.get("appId")?.asString] ?: return@mapNotNull null
                    AiRecommendationItem(
                        app = app,
                        reason = o.get("reason")?.asString ?: app.shortDescription,
                        matchScore = o.get("matchScore")?.asInt ?: 85
                    )
                }
                if (items.isNotEmpty()) {
                    AiQueryResult(query, summary, mode, items, body.get("note")?.asString ?: "")
                } else null
            }.getOrNull()
            if (remote != null) return@withContext remote
        }

        // Transparent local verified-catalog matcher fallback (never hallucinates non-existent apps!)
        matchCatalogLocally(query, allApps, savedIds)
    }

    suspend fun logPrivacyRespectingEvent(eventType: String, metadata: Map<String, Any>) {
        if (!prefs.privacyPrefs.first().analyticsOptIn) return
        backendApiOrNull()?.let { api ->
            runCatching { api.logAnalyticsEvent(mapOf("eventType" to eventType, "metadata" to metadata)) }
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val profile = prefs.userProfile.first()
            if (profile.uid.isNotBlank()) {
                db.reviewDao().deleteByAuthor(profile.uid)
            }
            db.reviewDao().deleteByAuthor("local_device_user")
            db.searchHistoryDao().clearAll()
            db.savedAppDao().clearAll()
            db.downloadDao().clearAll()
            firebase.deleteAccount()
            firebase.signOut()
            prefs.clearAllUserData()
        }
    }

    // ---- Admin Operations (always authenticated through backend JWT, zero hardcoded credentials!) ----

    suspend fun adminLogin(email: String, password: String, totpCode: String): Result<AdminSession> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Configure your Backend Server URL in Settings first (e.g. https://your-backend.onrender.com).")
            val resp = api.adminLogin(mapOf("email" to email.trim(), "password" to password, "totpCode" to totpCode.trim()))
            if (!resp.isSuccessful) {
                val errBody = resp.errorBody()?.string().orEmpty()
                error(extractErrorMessage(errBody, "Admin login failed (HTTP ${resp.code()})"))
            }
            val body = resp.body() ?: error("Empty auth response")
            val token = body.get("token")?.asString?.takeIf { it.isNotBlank() } ?: error("No session token issued")
            val session = AdminSession(
                token = token,
                email = body.get("email")?.asString ?: email.trim(),
                role = body.get("role")?.asString ?: "admin",
                isAuthenticated = true
            )
            prefs.saveAdminSession(session)
            session
        }
    }

    suspend fun adminLogout() {
        prefs.saveAdminSession(AdminSession())
    }

    suspend fun fetchAdminMetrics(token: String): Result<AdminMetrics> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminMetrics("Bearer $token")
            if (!resp.isSuccessful) error("Metrics HTTP ${resp.code()}")
            val o = resp.body() ?: error("Empty metrics")
            AdminMetrics(
                registeredUsers = o.get("registeredUsers")?.asInt ?: 0,
                dailyActiveUsers = o.get("dailyActiveUsers")?.asInt ?: 0,
                catalogApps = o.get("catalogApps")?.asInt ?: 0,
                publishedToday = o.get("publishedToday")?.asInt ?: 0,
                appPageViews = o.get("appPageViews")?.asInt ?: 0,
                downloadRequests = o.get("downloadRequests")?.asInt ?: 0,
                reviewCount = o.get("reviewCount")?.asInt ?: 0,
                aiRequests = o.get("aiRequests")?.asInt ?: 0,
                backendStatus = o.get("backendStatus")?.asString ?: "ok",
                databaseDriver = o.get("databaseDriver")?.asString ?: "local"
            )
        }
    }

    suspend fun adminSaveApp(token: String, payload: Map<String, Any>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminUpsertApp("Bearer $token", payload)
            if (!resp.isSuccessful) error(extractErrorMessage(resp.errorBody()?.string().orEmpty(), "Save app failed"))
            syncFromBackendIfConfigured()
            resp.body()?.get("message")?.asString ?: "App saved to catalog"
        }
    }

    suspend fun adminDeleteApp(token: String, appId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminDeleteApp("Bearer $token", appId)
            if (!resp.isSuccessful) error("Delete failed (HTTP ${resp.code()})")
            db.appDao().deleteById(appId)
            "Deleted $appId from catalog"
        }
    }

    suspend fun adminPublishDaily10(token: String, date: String, title: String, appIds: List<String>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminPublishDaily10("Bearer $token", mapOf("date" to date, "title" to title, "appIds" to appIds))
            if (!resp.isSuccessful) error(extractErrorMessage(resp.errorBody()?.string().orEmpty(), "Daily 10 publish failed"))
            syncFromBackendIfConfigured()
            resp.body()?.get("message")?.asString ?: "Published Daily 10 for $date"
        }
    }

    suspend fun fetchAdminAiConfig(token: String): Result<AdminAiConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminGetAiConfig("Bearer $token")
            if (!resp.isSuccessful) error("HTTP ${resp.code()}")
            val o = resp.body() ?: error("Empty AI config")
            AdminAiConfig(
                enabled = o.get("enabled")?.asBoolean ?: false,
                providerName = o.get("providerName")?.asString ?: "OpenAI-Compatible",
                providerType = o.get("providerType")?.asString ?: "openai_compatible",
                baseUrl = o.get("baseUrl")?.asString ?: "https://api.openai.com/v1",
                hasApiKey = o.get("hasApiKey")?.asBoolean ?: false,
                modelName = o.get("modelName")?.asString ?: "",
                customHeadersJson = o.get("customHeadersJson")?.asString ?: "{}",
                temperature = o.get("temperature")?.asFloat ?: 0.4f,
                maxTokens = o.get("maxTokens")?.asInt ?: 700,
                systemPrompt = o.get("systemPrompt")?.asString ?: "",
                connectionStatus = o.get("connectionStatus")?.asString ?: "Not configured",
                availableModels = o.getAsJsonArray("availableModels")?.map { it.asString } ?: emptyList()
            )
        }
    }

    suspend fun adminSaveAiConfig(token: String, config: AdminAiConfig, newApiKey: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val body = mutableMapOf<String, Any>(
                "enabled" to config.enabled,
                "providerName" to config.providerName,
                "providerType" to config.providerType,
                "baseUrl" to config.baseUrl,
                "modelName" to config.modelName,
                "customHeadersJson" to config.customHeadersJson,
                "temperature" to config.temperature,
                "maxTokens" to config.maxTokens,
                "systemPrompt" to config.systemPrompt
            )
            if (newApiKey.isNotBlank()) body["apiKey"] = newApiKey.trim()
            val resp = api.adminSaveAiConfig("Bearer $token", body)
            if (!resp.isSuccessful) error(extractErrorMessage(resp.errorBody()?.string().orEmpty(), "Save AI config failed"))
            resp.body()?.get("message")?.asString ?: "AI configuration encrypted & saved on backend"
        }
    }

    suspend fun adminFetchAiModels(token: String, providerType: String, baseUrl: String, apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val body = mutableMapOf<String, Any>("providerType" to providerType, "baseUrl" to baseUrl)
            if (apiKey.isNotBlank()) body["apiKey"] = apiKey.trim()
            val resp = api.adminFetchAiModels("Bearer $token", body)
            if (!resp.isSuccessful) error(extractErrorMessage(resp.errorBody()?.string().orEmpty(), "Could not fetch models"))
            resp.body()?.getAsJsonArray("models")?.map { it.asString } ?: emptyList()
        }
    }

    suspend fun adminTestAiConfig(token: String, providerType: String, baseUrl: String, modelName: String, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val body = mutableMapOf<String, Any>("providerType" to providerType, "baseUrl" to baseUrl, "modelName" to modelName)
            if (apiKey.isNotBlank()) body["apiKey"] = apiKey.trim()
            val resp = api.adminTestAiConfig("Bearer $token", body)
            if (!resp.isSuccessful) error(extractErrorMessage(resp.errorBody()?.string().orEmpty(), "AI connection test failed"))
            resp.body()?.get("message")?.asString ?: "Connection verified"
        }
    }

    suspend fun fetchModerationReports(token: String): Result<List<ModerationReportItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminGetModeration("Bearer $token")
            if (!resp.isSuccessful) error("HTTP ${resp.code()}")
            val arr = resp.body()?.getAsJsonArray("reports") ?: JsonArray()
            arr.map { el ->
                val o = el.asJsonObject
                ModerationReportItem(
                    id = o.get("id")?.asString ?: "",
                    targetType = o.get("targetType")?.asString ?: "review",
                    targetId = o.get("targetId")?.asString ?: "",
                    reason = o.get("reason")?.asString ?: "",
                    status = o.get("status")?.asString ?: "open",
                    createdAt = o.get("createdAt")?.asString ?: ""
                )
            }
        }
    }

    suspend fun adminModerate(token: String, reportId: String, action: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = backendApiOrNull() ?: error("Backend URL not set")
            val resp = api.adminModerationAction("Bearer $token", mapOf("reportId" to reportId, "action" to action))
            if (!resp.isSuccessful) error("Moderation action failed (HTTP ${resp.code()})")
            resp.body()?.get("message")?.asString ?: "Action applied"
        }
    }

    private fun parseAppJson(o: JsonObject): AppEntry {
        fun str(k: String, d: String = "") = if (o.has(k) && !o.get(k).isJsonNull) o.get(k).asString else d
        fun arrJson(k: String) = if (o.has(k) && o.get(k).isJsonArray) o.getAsJsonArray(k).toString() else "[]"
        return AppEntry(
            id = str("id"),
            name = str("name"),
            packageName = str("packageName"),
            developer = str("developer"),
            repoFullName = str("repoFullName"),
            iconUrl = str("iconUrl"),
            shortDescription = str("shortDescription"),
            description = str("description"),
            category = str("category", "Open Source"),
            tagsJson = arrJson("tags"),
            sourceType = str("sourceType", "GitHub"),
            license = str("license", "Open Source"),
            version = str("version", "1.0.0"),
            releaseDate = str("releaseDate"),
            updatedAt = str("updatedAt"),
            apkSizeBytes = if (o.has("apkSizeBytes") && !o.get("apkSizeBytes").isJsonNull) o.get("apkSizeBytes").asLong else 0L,
            apkFileName = str("apkFileName"),
            apkDownloadUrl = str("apkDownloadUrl"),
            sha256 = str("sha256"),
            minAndroidSdk = if (o.has("minAndroidSdk") && !o.get("minAndroidSdk").isJsonNull) o.get("minAndroidSdk").asInt else 24,
            githubStars = if (o.has("githubStars") && !o.get("githubStars").isJsonNull) o.get("githubStars").asInt else 0,
            officialWebsite = str("officialWebsite"),
            githubUrl = str("githubUrl"),
            fdroidUrl = str("fdroidUrl"),
            screenshotsJson = arrJson("screenshots"),
            permissionsJson = arrJson("permissions"),
            changelog = str("changelog"),
            featuresJson = arrJson("features"),
            prosJson = arrJson("pros"),
            consJson = arrJson("cons"),
            isFeatured = o.get("isFeatured")?.asBoolean ?: false,
            isEditorChoice = o.get("isEditorChoice")?.asBoolean ?: false,
            isOfflineCapable = o.get("isOfflineCapable")?.asBoolean ?: false,
            isFree = o.get("isFree")?.asBoolean ?: true,
            averageRating = o.get("averageRating")?.asFloat ?: 0f,
            reviewCount = o.get("reviewCount")?.asInt ?: 0
        )
    }

    companion object {
        private val listType = object : TypeToken<List<String>>() {}.type
        private val sharedGson = Gson()

        fun decodeStringList(json: String): List<String> =
            runCatching { sharedGson.fromJson<List<String>>(json, listType) ?: emptyList() }.getOrDefault(emptyList())

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "Official Source"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb) else String.format(Locale.US, "%.0f KB", kb)
        }

        fun isNewerVersion(remote: String, installed: String): Boolean {
            fun nums(v: String): List<Int> =
                v.removePrefix("v").removePrefix("V")
                    .split(Regex("[^0-9]+"))
                    .filter { it.isNotBlank() }
                    .take(4)
                    .mapNotNull { it.toIntOrNull() }
            val r = nums(remote)
            val i = nums(installed)
            if (r.isEmpty() || i.isEmpty()) return false
            val max = maxOf(r.size, i.size)
            for (idx in 0 until max) {
                val rv = r.getOrElse(idx) { 0 }
                val iv = i.getOrElse(idx) { 0 }
                if (rv != iv) return rv > iv
            }
            return false
        }

        fun matchCatalogLocally(query: String, apps: List<AppEntry>, savedIds: List<String>): AiQueryResult {
            val q = query.lowercase(Locale.US)
            val tokens = q.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
            val wantsOffline = q.contains("offline") || q.contains("no internet")
            val wantsOlder = q.contains("older") || q.contains("4gb") || q.contains("light") || q.contains("low ram")
            val wantsAi = q.contains("ai") || q.contains("llm") || q.contains("chat")
            val wantsPrivacy = q.contains("privacy") || q.contains("secure") || q.contains("password") || q.contains("dns") || q.contains("firewall")
            val wantsCustom = q.contains("custom") || q.contains("launcher") || q.contains("theme") || q.contains("button")
            val wantsVideo = q.contains("video") || q.contains("youtube") || q.contains("media")
            val wantsPhoto = q.contains("photo") || q.contains("image") || q.contains("gallery")

            val scored = apps.map { app ->
                var score = 0
                val hay = "${app.name} ${app.category} ${app.shortDescription} ${app.description} ${app.tagsJson} ${app.featuresJson}".lowercase(Locale.US)
                for (t in tokens) {
                    if (hay.contains(t)) score += 18
                    if (app.name.lowercase(Locale.US).contains(t)) score += 25
                    if (app.category.lowercase(Locale.US).contains(t)) score += 22
                }
                if (wantsOffline && app.isOfflineCapable) score += 30
                if (wantsOlder && app.minAndroidSdk <= 24 && (app.apkSizeBytes in 1..45_000_000L || app.apkSizeBytes == 0L)) score += 26
                if (wantsAi && (app.category.contains("AI") || app.tagsJson.contains("AI"))) score += 32
                if (wantsPrivacy && (app.category.contains("Privacy") || app.tagsJson.contains("Privacy"))) score += 28
                if (wantsCustom && (app.category.contains("Customization") || app.category.contains("Personalization"))) score += 28
                if (wantsVideo && (app.category.contains("Video") || app.tagsJson.contains("Video"))) score += 28
                if (wantsPhoto && app.category.contains("Photo")) score += 28
                if (app.id in savedIds) score += 4

                val reasons = mutableListOf<String>()
                if (wantsOffline && app.isOfflineCapable) reasons += "Works fully offline"
                if (wantsOlder && app.minAndroidSdk <= 24) reasons += "Android ${sdkToAndroidVersion(app.minAndroidSdk)}+ compatible & lightweight"
                if (app.githubStars > 0) reasons += "${app.githubStars} GitHub stars (${app.license})"
                reasons += app.shortDescription
                Triple(app, score, reasons.joinToString(" • "))
            }.sortedByDescending { it.second }

            val top = scored.filter { it.second > 0 }.take(5).ifEmpty { scored.take(4) }
            return AiQueryResult(
                query = query,
                summary = "Matched ${top.size} verified open-source apps from the TechKadak catalog.",
                sourceMode = "local_catalog_fallback",
                items = top.map { (app, sc, reason) ->
                    AiRecommendationItem(app = app, reason = reason, matchScore = sc.coerceIn(55, 99))
                },
                note = "Running local verified-catalog matcher (connect Backend + Admin AI API in Settings for live LLM responses)."
            )
        }

        fun sdkToAndroidVersion(sdk: Int): String = when (sdk) {
            21 -> "5.0"
            23 -> "6.0"
            24 -> "7.0"
            26 -> "8.0"
            28 -> "9.0"
            29 -> "10"
            30 -> "11"
            31 -> "12"
            else -> "7.0"
        }

        private fun extractErrorMessage(raw: String, fallback: String): String =
            runCatching {
                JsonParser.parseString(raw).asJsonObject.get("error")?.asString ?: fallback
            }.getOrDefault(fallback)
    }
}
