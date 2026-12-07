package com.techkadak.appradar.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techkadak.appradar.AppRadarApplication
import com.techkadak.appradar.BuildConfig
import com.techkadak.appradar.data.model.*
import com.techkadak.appradar.data.remote.GhRepoDto
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.data.update.AppUpdateChecker
import com.techkadak.appradar.data.update.AppUpdateState
import com.techkadak.appradar.data.ai.AiProviderConfig
import com.techkadak.appradar.data.ai.AiProviderManager
import com.techkadak.appradar.data.ai.AiTestResult
import com.techkadak.appradar.data.local.PreferencesStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchFilterState(
    val query: String = "",
    val category: String = "All",
    val source: String = "All",
    val freeOnly: Boolean = false,
    val offlineOnly: Boolean = false,
    val maxMinSdk: Int = 34,
    val sortBy: String = "stars" // stars | newest | updated | rating
)

class AppRadarViewModel(application: Application) : AndroidViewModel(application) {
    val repo: AppRadarRepository = (application as AppRadarApplication).repository

    val themeConfig: StateFlow<ThemeConfig> = repo.prefs.themeConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeConfig())

    val onboardingDone: StateFlow<Boolean> = repo.prefs.onboardingDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val followPopupDismissed: StateFlow<Boolean> = repo.prefs.followPopupDismissed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val notificationPrefs: StateFlow<NotificationPrefs> = repo.prefs.notificationPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPrefs())

    val privacyPrefs: StateFlow<PrivacyPrefs> = repo.prefs.privacyPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrivacyPrefs())

    val backendBaseUrl: StateFlow<String> = repo.prefs.backendBaseUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val userProfile: StateFlow<UserProfile> = repo.prefs.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val adminSession: StateFlow<AdminSession> = repo.prefs.adminSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminSession())

    val apps: StateFlow<List<AppEntry>> = repo.apps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyCollections: StateFlow<List<DailyCollectionEntity>> = repo.dailyCollections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadRecord>> = repo.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repo.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAppIds: StateFlow<List<String>> = repo.savedAppIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dismissedCatalogVersion: StateFlow<String> = repo.prefs.dismissedCatalogVersion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _isLoadingCatalog = MutableStateFlow(true)
    val isLoadingCatalog: StateFlow<Boolean> = _isLoadingCatalog.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _catalogUpdate = MutableStateFlow<CatalogUpdateInfo?>(null)
    val catalogUpdate: StateFlow<CatalogUpdateInfo?> = _catalogUpdate.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilterState())
    val searchFilter: StateFlow<SearchFilterState> = _searchFilter.asStateFlow()

    private val _installedComparisons = MutableStateFlow<List<InstalledAppComparison>>(emptyList())
    val installedComparisons: StateFlow<List<InstalledAppComparison>> = _installedComparisons.asStateFlow()

    private val _githubExploreResults = MutableStateFlow<List<GhRepoDto>>(emptyList())
    val githubExploreResults: StateFlow<List<GhRepoDto>> = _githubExploreResults.asStateFlow()

    private val _githubExploreBusy = MutableStateFlow(false)
    val githubExploreBusy: StateFlow<Boolean> = _githubExploreBusy.asStateFlow()

    private val _liveReleaseMap = MutableStateFlow<Map<String, GitHubReleaseInfo>>(emptyMap())
    val liveReleaseMap: StateFlow<Map<String, GitHubReleaseInfo>> = _liveReleaseMap.asStateFlow()

    private val _aiResult = MutableStateFlow<AiQueryResult?>(null)
    val aiResult: StateFlow<AiQueryResult?> = _aiResult.asStateFlow()

    private val _aiTextResult = MutableStateFlow<AiTextResult?>(null)
    val aiTextResult: StateFlow<AiTextResult?> = _aiTextResult.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    // Admin State
    private val _adminMetrics = MutableStateFlow<AdminMetrics?>(null)
    val adminMetrics: StateFlow<AdminMetrics?> = _adminMetrics.asStateFlow()

    private val _adminAiConfig = MutableStateFlow(AdminAiConfig())
    val adminAiConfig: StateFlow<AdminAiConfig> = _adminAiConfig.asStateFlow()

    private val _moderationReports = MutableStateFlow<List<ModerationReportItem>>(emptyList())
    val moderationReports: StateFlow<List<ModerationReportItem>> = _moderationReports.asStateFlow()

    private val _adminBusy = MutableStateFlow(false)
    val adminBusy: StateFlow<Boolean> = _adminBusy.asStateFlow()

    val filteredApps: StateFlow<List<AppEntry>> = combine(apps, _searchFilter) { list, f ->
        val q = f.query.trim().lowercase()
        list.filter { app ->
            val matchesQuery = q.isBlank() ||
                app.name.lowercase().contains(q) ||
                app.shortDescription.lowercase().contains(q) ||
                app.category.lowercase().contains(q) ||
                app.developer.lowercase().contains(q) ||
                app.tagsJson.lowercase().contains(q)
            val matchesCat = f.category == "All" || app.category.equals(f.category, ignoreCase = true) || app.tagsJson.contains(f.category, ignoreCase = true)
            val matchesSrc = f.source == "All" || app.sourceType.equals(f.source, ignoreCase = true)
            val matchesFree = !f.freeOnly || app.isFree
            val matchesOffline = !f.offlineOnly || app.isOfflineCapable
            val matchesSdk = app.minAndroidSdk <= f.maxMinSdk
            matchesQuery && matchesCat && matchesSrc && matchesFree && matchesOffline && matchesSdk
        }.let { matched ->
            when (f.sortBy) {
                "newest" -> matched.sortedByDescending { it.releaseDate }
                "updated" -> matched.sortedByDescending { it.updatedAt }
                "rating" -> matched.sortedByDescending { if (it.reviewCount > 0) it.averageRating else it.githubStars / 25000f }
                else -> matched.sortedByDescending { it.githubStars }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repo.ensureSeedCatalogLoaded()
            _isLoadingCatalog.value = false
            // Sync Firebase current user if enabled
            repo.firebase.currentUser()?.let { repo.prefs.saveUserProfile(it) }
            // Check backend sync gently
            repo.syncFromBackendIfConfigured().onSuccess { _catalogUpdate.value = it }
            // Compute installed app comparison
            apps.first { it.isNotEmpty() }.let { loaded ->
                _installedComparisons.value = repo.compareInstalledApps(loaded)
            }
        }
    }

    fun clearToast() { _statusToast.value = null }
    fun showToast(msg: String) { _statusToast.value = msg }

    fun saveTheme(config: ThemeConfig) = viewModelScope.launch { repo.prefs.saveThemeConfig(config) }
    fun completeOnboarding() = viewModelScope.launch { repo.prefs.setOnboardingDone(true) }
    fun dismissFollowPopup() = viewModelScope.launch { repo.prefs.setFollowPopupDismissed(true) }
    fun dismissCatalogBanner(version: String) = viewModelScope.launch { repo.prefs.setDismissedCatalogVersion(version) }
    fun saveNotificationPrefs(p: NotificationPrefs) = viewModelScope.launch { repo.prefs.saveNotificationPrefs(p) }
    fun savePrivacyPrefs(p: PrivacyPrefs) = viewModelScope.launch { repo.prefs.savePrivacyPrefs(p) }
    fun saveBackendUrl(url: String) = viewModelScope.launch {
        repo.prefs.setBackendUrl(url)
        showToast(if (url.isBlank()) "Switched to offline + direct GitHub mode" else "Backend URL saved")
        syncCatalogNow()
    }

    fun syncCatalogNow() = viewModelScope.launch {
        repo.syncFromBackendIfConfigured()
            .onSuccess {
                _catalogUpdate.value = it
                showToast(it.summary)
            }
            .onFailure { showToast("Catalog sync failed: ${it.message}") }
    }

    // ── In-App Update System ──────────────────────────────────────────────
    private val appUpdater = AppUpdateChecker(getApplication(), repo.prefs)

    val appUpdateState: StateFlow<AppUpdateState> = appUpdater.state

    private val _updateDialogHidden = MutableStateFlow(false)
    val updateDialogHidden: StateFlow<Boolean> = _updateDialogHidden.asStateFlow()

    fun dismissUpdateDialogForSession() {
        _updateDialogHidden.value = true
    }

    fun resetUpdateDialogHidden() {
        _updateDialogHidden.value = false
    }

    private var autoUpdateChecked = false

    /** Silent background check on app launch — shows the update pop-up if a new build exists. */
    fun autoCheckAppUpdate() {
        if (autoUpdateChecked) return
        autoUpdateChecked = true
        viewModelScope.launch { appUpdater.checkForUpdate() }
    }

    fun checkForAppUpdate() = viewModelScope.launch {
        appUpdater.checkForUpdate()
        when (val s = appUpdateState.value) {
            is AppUpdateState.Available -> showToast("Update v${s.latestVersion} available!")
            is AppUpdateState.UpToDate -> showToast("You're on the latest version (v${BuildConfig.VERSION_NAME}).")
            is AppUpdateState.Error -> showToast(s.message)
            else -> Unit
        }
    }

    fun downloadAppUpdate() = viewModelScope.launch {
        appUpdater.downloadUpdate()
        when (val s = appUpdateState.value) {
            is AppUpdateState.Downloading -> showToast("Downloading update…")
            is AppUpdateState.Error -> showToast(s.message)
            else -> Unit
        }
    }

    fun installAppUpdate() = viewModelScope.launch {
        appUpdater.installUpdate()
        when (val s = appUpdateState.value) {
            is AppUpdateState.Error -> showToast(s.message)
            else -> Unit
        }
    }

    fun retryUpdateCheck() = viewModelScope.launch {
        appUpdater.checkForUpdate()
        when (val s = appUpdateState.value) {
            is AppUpdateState.Available -> showToast("Update v${s.latestVersion} available!")
            is AppUpdateState.UpToDate -> showToast("You're on the latest version.")
            is AppUpdateState.Error -> showToast(s.message)
            else -> Unit
        }
    }

    // ── Custom AI Provider Manager ────────────────────────────────────────
    private val aiMgr = AiProviderManager()
    private val gson = Gson()
    private val providerListType = object : TypeToken<List<AiProviderConfig>>() {}.type

    init {
        viewModelScope.launch {
            aiMgr.attachStorage(
                load = {
                    val json = repo.prefs.aiProvidersJson.first()
                    val list: List<AiProviderConfig> = try {
                        gson.fromJson(json, providerListType) ?: emptyList()
                    } catch (_: Exception) {
                        emptyList()
                    }
                    list to repo.prefs.aiDefaultProviderId.first()
                },
                save = { list, defId ->
                    repo.prefs.saveAiProviders(gson.toJson(list), defId)
                }
            )
        }
    }

    val aiProviders: StateFlow<List<AiProviderConfig>> = aiMgr.providers
    val defaultAiProviderId: StateFlow<String> = aiMgr.defaultProviderId

    val performancePrefs: StateFlow<PreferencesStore.PerformancePrefs> = repo.prefs.performancePrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreferencesStore.PerformancePrefs())

    fun savePerformancePrefs(prefs: PreferencesStore.PerformancePrefs) = viewModelScope.launch {
        repo.prefs.savePerformancePrefs(prefs)
    }

    val downloadAnimationId: StateFlow<String> = repo.prefs.downloadAnimationId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "radar_sweep")

    fun setDownloadAnimation(id: String) = viewModelScope.launch {
        repo.prefs.setDownloadAnimation(id)
    }

    val videoBg: StateFlow<PreferencesStore.VideoBgConfig> = repo.prefs.videoBg
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreferencesStore.VideoBgConfig())

    fun saveVideoBg(config: PreferencesStore.VideoBgConfig) = viewModelScope.launch {
        repo.prefs.saveVideoBg(config)
    }

    private val _aiProviderTest = MutableStateFlow<AiTestResult?>(null)
    val aiProviderTest: StateFlow<AiTestResult?> = _aiProviderTest.asStateFlow()

    fun saveAiProvider(config: AiProviderConfig, rawKey: String) = viewModelScope.launch {
        val cfg = if (rawKey.isNotBlank()) config.copy(apiKeyEnc = aiMgr.encryptedKey(rawKey)) else config
        aiMgr.saveProvider(cfg)
        showToast("AI provider saved: ${cfg.name}")
    }

    fun deleteAiProvider(id: String) = viewModelScope.launch {
        aiMgr.deleteProvider(id)
        showToast("AI provider removed")
    }

    fun setDefaultAiProvider(id: String) = viewModelScope.launch {
        aiMgr.setDefaultProvider(id)
        showToast("Default AI provider updated")
    }

    fun testAiProvider(config: AiProviderConfig, rawKey: String) = viewModelScope.launch {
        _aiProviderTest.value = aiMgr.testConnection(config, rawKey.takeIf { it.isNotBlank() })
    }

    fun clearAiProviderTest() {
        _aiProviderTest.value = null
    }

    fun updateSearchFilter(transform: (SearchFilterState) -> SearchFilterState) {
        _searchFilter.value = transform(_searchFilter.value)
    }

    fun submitSearchQuery(q: String) = viewModelScope.launch {
        _searchFilter.value = _searchFilter.value.copy(query = q)
        repo.recordSearch(q)
    }

    fun clearSearchHistory() = viewModelScope.launch { repo.clearSearchHistory() }
    fun toggleSaveApp(appId: String) = viewModelScope.launch { repo.toggleSaveApp(appId) }

    fun refreshInstalledApps() = viewModelScope.launch {
        _installedComparisons.value = repo.compareInstalledApps(apps.value)
        showToast("Checked installed apps & catalog versions.")
    }

    fun checkLiveGitHubRelease(app: AppEntry) = viewModelScope.launch {
        repo.fetchLiveGitHubRelease(app)
            .onSuccess { info ->
                _liveReleaseMap.value = _liveReleaseMap.value + (app.id to info)
                showToast("Verified GitHub release ${info.tagName} for ${app.name}")
            }
            .onFailure { showToast(it.message ?: "Could not reach GitHub API") }
    }

    fun searchGitHubRepos(query: String) = viewModelScope.launch {
        if (query.isBlank()) return@launch
        _githubExploreBusy.value = true
        repo.searchGitHubOpenSource(query)
            .onSuccess { _githubExploreResults.value = it }
            .onFailure { showToast(it.message ?: "GitHub search failed") }
        _githubExploreBusy.value = false
    }

    fun startAppDownload(app: AppEntry) {
        val live = _liveReleaseMap.value[app.id]
        repo.downloader.startDownload(
            app = app,
            overrideUrl = live?.apkUrl,
            overrideFileName = live?.apkName,
            overrideSize = live?.apkSizeBytes
        )
        viewModelScope.launch {
            repo.logPrivacyRespectingEvent("download_request", mapOf("appId" to app.id, "version" to app.version))
        }
        showToast(
            if ((live?.apkUrl ?: app.apkDownloadUrl).isNotBlank()) "Downloading ${app.name}..."
            else "No direct APK asset — check Official Source on details page."
        )
    }

    fun pauseDownload(id: String) = repo.downloader.pauseDownload(id)
    fun resumeDownload(id: String) = repo.downloader.resumeDownload(id)
    fun cancelDownload(id: String) = repo.downloader.cancelDownload(id)
    fun retryDownload(id: String) = repo.downloader.retryDownload(id)
    fun installApk(record: DownloadRecord) {
        repo.downloader.launchSystemInstaller(record)
            .onSuccess { showToast(it) }
            .onFailure { showToast(it.message ?: "Could not open installer") }
    }

    fun refreshReviews(appId: String) = viewModelScope.launch { repo.refreshReviews(appId) }
    fun submitReview(appId: String, rating: Int, comment: String) = viewModelScope.launch {
        repo.submitReview(appId, rating, comment)
            .onSuccess { showToast(if (it.syncedToCloud) "Review published & synced!" else "Review saved locally.") }
            .onFailure { showToast(it.message ?: "Could not save review") }
    }
    fun markHelpful(reviewId: String) = viewModelScope.launch { repo.markReviewHelpful(reviewId) }
    fun reportReview(reviewId: String, reason: String) = viewModelScope.launch {
        repo.reportReview(reviewId, reason)
        showToast("Review reported for moderation.")
    }

    fun askAiRadar(query: String) = viewModelScope.launch {
        if (query.isBlank()) return@launch
        _aiBusy.value = true
        val defId = aiMgr.defaultProviderId.value
        val cfg = aiMgr.providers.value.firstOrNull { it.id == defId }
        if (cfg != null) {
            aiMgr.completeText(cfg, query)
                .onSuccess { answer ->
                    _aiTextResult.value = AiTextResult(query, answer, cfg.name, cfg.model)
                    val matched = apps.value.filter { app ->
                        answer.contains(app.name, ignoreCase = true) ||
                            app.name.lowercase() in answer.lowercase()
                    }.take(6).map { app ->
                        AiRecommendationItem(app, "Matched from your AI provider response", 80)
                    }
                    _aiResult.value = AiQueryResult(
                        query = query,
                        summary = answer,
                        sourceMode = "custom_ai_provider",
                        items = matched,
                        note = "Answer generated by ${cfg.name} (${cfg.model})"
                    )
                    showToast("AI answered via ${cfg.name}")
                }
                .onFailure { e ->
                    showToast("Custom AI provider failed: ${e.message ?: "error"} — using fallback.")
                    _aiResult.value = repo.queryAiRecommendations(query, savedAppIds.value)
                }
        } else {
            _aiResult.value = repo.queryAiRecommendations(query, savedAppIds.value)
        }
        _aiBusy.value = false
    }

    // Optional User Auth
    fun signInEmail(email: String, password: String) = viewModelScope.launch {
        repo.firebase.signInWithEmail(email, password)
            .onSuccess {
                repo.prefs.saveUserProfile(it)
                showToast("Signed in as ${it.displayName}")
            }
            .onFailure { showToast(it.message ?: "Sign-in failed") }
    }

    fun registerEmail(name: String, email: String, password: String) = viewModelScope.launch {
        repo.firebase.registerWithEmail(name, email, password)
            .onSuccess {
                repo.prefs.saveUserProfile(it)
                showToast("Account created for ${it.displayName}")
            }
            .onFailure { showToast(it.message ?: "Registration failed") }
    }

    fun signOutUser() = viewModelScope.launch {
        repo.firebase.signOut()
        repo.prefs.saveUserProfile(UserProfile())
        showToast("Switched back to Guest Mode")
    }

    fun deleteAllData() = viewModelScope.launch {
        repo.deleteAllUserData()
            .onSuccess { showToast("All local data and session cleared.") }
            .onFailure { showToast("Data deletion issue: ${it.message}") }
    }

    // Admin actions
    fun adminLogin(email: String, password: String, totpCode: String) = viewModelScope.launch {
        _adminBusy.value = true
        repo.adminLogin(email, password, totpCode)
            .onSuccess {
                showToast("Admin session active")
                loadAdminDashboard(it.token)
            }
            .onFailure { showToast(it.message ?: "Admin login failed") }
        _adminBusy.value = false
    }

    fun loadAdminDashboard(token: String = adminSession.value.token) = viewModelScope.launch {
        if (token.isBlank()) return@launch
        _adminBusy.value = true
        repo.fetchAdminMetrics(token).onSuccess { _adminMetrics.value = it }
        repo.fetchAdminAiConfig(token).onSuccess { _adminAiConfig.value = it }
        repo.fetchModerationReports(token).onSuccess { _moderationReports.value = it }
        _adminBusy.value = false
    }

    fun adminLogout() = viewModelScope.launch {
        repo.adminLogout()
        _adminMetrics.value = null
        showToast("Admin logged out securely.")
    }

    fun adminSaveApp(payload: Map<String, Any>) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        _adminBusy.value = true
        repo.adminSaveApp(token, payload)
            .onSuccess {
                showToast(it)
                loadAdminDashboard(token)
            }
            .onFailure { showToast(it.message ?: "Save failed") }
        _adminBusy.value = false
    }

    fun adminDeleteApp(appId: String) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        repo.adminDeleteApp(token, appId)
            .onSuccess { showToast(it) }
            .onFailure { showToast(it.message ?: "Delete failed") }
    }

    fun adminPublishDaily10(date: String, title: String, appIds: List<String>) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        repo.adminPublishDaily10(token, date, title, appIds)
            .onSuccess { showToast(it) }
            .onFailure { showToast(it.message ?: "Publish failed") }
    }

    fun adminFetchModels(providerType: String, baseUrl: String, apiKey: String) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        _adminBusy.value = true
        repo.adminFetchAiModels(token, providerType, baseUrl, apiKey)
            .onSuccess { models ->
                _adminAiConfig.value = _adminAiConfig.value.copy(availableModels = models)
                showToast("Discovered ${models.size} models")
            }
            .onFailure { showToast(it.message ?: "Model discovery unavailable — enter model manually") }
        _adminBusy.value = false
    }

    fun adminTestAi(providerType: String, baseUrl: String, modelName: String, apiKey: String) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        _adminBusy.value = true
        repo.adminTestAiConfig(token, providerType, baseUrl, modelName, apiKey)
            .onSuccess { msg ->
                _adminAiConfig.value = _adminAiConfig.value.copy(connectionStatus = msg)
                showToast(msg)
            }
            .onFailure { msg ->
                _adminAiConfig.value = _adminAiConfig.value.copy(connectionStatus = "Error: ${msg.message}")
                showToast(msg.message ?: "AI test failed")
            }
        _adminBusy.value = false
    }

    fun adminSaveAiConfig(config: AdminAiConfig, newApiKey: String) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        _adminBusy.value = true
        repo.adminSaveAiConfig(token, config, newApiKey)
            .onSuccess {
                _adminAiConfig.value = config.copy(hasApiKey = config.hasApiKey || newApiKey.isNotBlank())
                showToast(it)
            }
            .onFailure { showToast(it.message ?: "Could not save AI config") }
        _adminBusy.value = false
    }

    fun adminModerate(reportId: String, action: String) = viewModelScope.launch {
        val token = adminSession.value.token
        if (token.isBlank()) return@launch
        repo.adminModerate(token, reportId, action)
            .onSuccess {
                showToast(it)
                loadAdminDashboard(token)
            }
            .onFailure { showToast(it.message ?: "Moderation action failed") }
    }
}
