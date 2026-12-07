package com.techkadak.appradar.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.techkadak.appradar.data.update.AppUpdateState
import com.techkadak.appradar.ui.components.BrandTopBar
import com.techkadak.appradar.ui.components.DownloadAnimationType
import com.techkadak.appradar.ui.screens.*
import com.techkadak.appradar.ui.viewmodel.AppRadarViewModel

private enum class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    CATEGORIES("categories", "Categories", Icons.Rounded.GridView),
    SEARCH("search", "Search", Icons.Rounded.Search),
    UPDATES("updates", "Updates", Icons.Rounded.Download),
    AI("ai", "AI Radar", Icons.Rounded.AutoAwesome),
    BROWSER("browser", "Browser", Icons.Rounded.Public)
}

@Composable
fun AppRadarNavigation(vm: AppRadarViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "splash"

    val onboardingDone by vm.onboardingDone.collectAsState()
    val followDismissed by vm.followPopupDismissed.collectAsState()
    val apps by vm.apps.collectAsState()
    val dailyCollections by vm.dailyCollections.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val searchHistory by vm.searchHistory.collectAsState()
    val savedIds by vm.savedAppIds.collectAsState()
    val isLoading by vm.isLoadingCatalog.collectAsState()
    val catalogUpdate by vm.catalogUpdate.collectAsState()
    val dismissedCatalogVersion by vm.dismissedCatalogVersion.collectAsState()
    val searchFilter by vm.searchFilter.collectAsState()
    val filteredApps by vm.filteredApps.collectAsState()
    val installedComparisons by vm.installedComparisons.collectAsState()
    val githubResults by vm.githubExploreResults.collectAsState()
    val githubBusy by vm.githubExploreBusy.collectAsState()
    val liveReleaseMap by vm.liveReleaseMap.collectAsState()
    val aiResult by vm.aiResult.collectAsState()
    val aiBusy by vm.aiBusy.collectAsState()
    val themeConfig by vm.themeConfig.collectAsState()
    val notifPrefs by vm.notificationPrefs.collectAsState()
    val privacyPrefs by vm.privacyPrefs.collectAsState()
    val userProfile by vm.userProfile.collectAsState()
    val backendUrl by vm.backendBaseUrl.collectAsState()
    val adminSession by vm.adminSession.collectAsState()
    val adminMetrics by vm.adminMetrics.collectAsState()
    val adminAiConfig by vm.adminAiConfig.collectAsState()
    val moderationReports by vm.moderationReports.collectAsState()
    val adminBusy by vm.adminBusy.collectAsState()
    val toast by vm.statusToast.collectAsState()
    val appUpdateState by vm.appUpdateState.collectAsState()

    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        if (!toast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toast!!)
            vm.clearToast()
        }
    }

    // ── In-app update auto-check + pop-up ────────────────────────────────
    LaunchedEffect(Unit) { vm.autoCheckAppUpdate() }
    var updateDialogDismissed by rememberSaveable { mutableStateOf(false) }
    if (appUpdateState is AppUpdateState.Available && !updateDialogDismissed) {
        UpdateAvailableDialog(
            state = appUpdateState as AppUpdateState.Available,
            onDismiss = { updateDialogDismissed = true },
            onDownload = {
                updateDialogDismissed = true
                vm.downloadAppUpdate()
            }
        )
    }

    val updateIds = remember(installedComparisons) {
        installedComparisons.filter { it.hasUpdate }.map { it.app.id }.toSet()
    }
    val showChrome = currentRoute in BottomTab.entries.map { it.route }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showChrome) {
                BrandTopBar(
                    hasCatalogUpdate = (catalogUpdate?.hasUpdate == true) || updateIds.isNotEmpty(),
                    onOpenUpdates = { navController.navigate(BottomTab.UPDATES.route) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                NavigationBar {
                    BottomTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (tab == BottomTab.CATEGORIES) selectedCategory = null
                                navController.navigate(tab.route) {
                                    popUpTo(BottomTab.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = navController, startDestination = "splash") {
                composable("splash") {
                    SplashScreen(
                        onFinished = {
                            val next = if (onboardingDone) BottomTab.HOME.route else "welcome"
                            navController.navigate(next) {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    )
                }

                composable("welcome") {
                    WelcomeScreen(
                        followDismissed = followDismissed,
                        onDismissFollow = { vm.dismissFollowPopup() },
                        onContinue = {
                            vm.completeOnboarding()
                            navController.navigate(BottomTab.HOME.route) {
                                popUpTo("welcome") { inclusive = true }
                            }
                        }
                    )
                }

                composable(BottomTab.HOME.route) {
                    HomeScreen(
                        apps = apps,
                        dailyCollections = dailyCollections,
                        savedIds = savedIds,
                        updateAvailableIds = updateIds,
                        isLoading = isLoading,
                        catalogUpdate = catalogUpdate,
                        dismissedCatalogVersion = dismissedCatalogVersion,
                        onSyncCatalog = { vm.syncCatalogNow() },
                        onDismissBanner = { vm.dismissCatalogBanner(it) },
                        onOpenApp = { id -> navController.navigate("detail/$id") },
                        onDownloadApp = { app ->
                            vm.startAppDownload(app)
                            if (app.apkDownloadUrl.isNotBlank()) {
                                navController.navigate(BottomTab.UPDATES.route) { launchSingleTop = true }
                            } else {
                                navController.navigate("detail/${app.id}")
                            }
                        },
                        onOpenCategory = { cat ->
                            selectedCategory = cat
                            navController.navigate(BottomTab.CATEGORIES.route) { launchSingleTop = true }
                        },
                        onOpenAi = { navController.navigate(BottomTab.AI.route) { launchSingleTop = true } },
                        updateState = appUpdateState,
                        onDownloadUpdate = { vm.downloadAppUpdate() },
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenDownloads = { navController.navigate(BottomTab.UPDATES.route) { launchSingleTop = true } }
                    )
                }

                composable(BottomTab.CATEGORIES.route) {
                    CategoriesScreen(
                        apps = apps,
                        selectedCategory = selectedCategory,
                        updateIds = updateIds,
                        onSelectCategory = { selectedCategory = it },
                        onOpenApp = { id -> navController.navigate("detail/$id") },
                        onDownloadApp = { app -> vm.startAppDownload(app) }
                    )
                }

                composable(BottomTab.SEARCH.route) {
                    SearchScreen(
                        filter = searchFilter,
                        results = filteredApps,
                        history = searchHistory,
                        updateIds = updateIds,
                        onUpdateFilter = { vm.updateSearchFilter(it) },
                        onSubmitQuery = { vm.submitSearchQuery(it) },
                        onClearHistory = { vm.clearSearchHistory() },
                        onOpenApp = { id -> navController.navigate("detail/$id") },
                        onDownloadApp = { app -> vm.startAppDownload(app) }
                    )
                }

                composable(BottomTab.UPDATES.route) {
                    UpdatesAndDownloadsScreen(
                        downloads = downloads,
                        installedComparisons = installedComparisons,
                        githubResults = githubResults,
                        githubBusy = githubBusy,
                        animationType = DownloadAnimationType.fromId(vm.downloadAnimationId.collectAsState().value),
                        onPause = { vm.pauseDownload(it) },
                        onResume = { vm.resumeDownload(it) },
                        onCancel = { vm.cancelDownload(it) },
                        onRetry = { vm.retryDownload(it) },
                        onInstall = { vm.installApk(it) },
                        onCheckUpdates = { vm.refreshInstalledApps() },
                        onSyncCatalog = { vm.syncCatalogNow() },
                        onDownloadApp = { vm.startAppDownload(it) },
                        onCheckLiveRelease = { vm.checkLiveGitHubRelease(it) },
                        onSearchGitHub = { vm.searchGitHubRepos(it) },
                        onOpenApp = { id -> navController.navigate("detail/$id") }
                    )
                }

                composable(BottomTab.AI.route) {
                    AiRadarScreen(
                        result = aiResult,
                        busy = aiBusy,
                        onAsk = { vm.askAiRadar(it) },
                        onOpenApp = { id -> navController.navigate("detail/$id") },
                        onDownloadApp = { vm.startAppDownload(it) }
                    )
                }

                composable(BottomTab.BROWSER.route) {
                    BrowserScreen()
                }

                composable("cleaner") {
                    CleanerScreen(onBack = { navController.popBackStack() })
                }

                composable(
                    route = "detail/{appId}",
                    arguments = listOf(navArgument("appId") { type = NavType.StringType })
                ) { entry ->
                    val appId = entry.arguments?.getString("appId") ?: ""
                    val app by vm.repo.observeApp(appId).collectAsState(initial = apps.find { it.id == appId })
                    val reviews by vm.repo.observeReviews(appId).collectAsState(initial = emptyList())
                    LaunchedEffect(appId) { vm.refreshReviews(appId) }
                    AppDetailScreen(
                        app = app,
                        allApps = apps,
                        reviews = reviews,
                        isSaved = appId in savedIds,
                        liveRelease = liveReleaseMap[appId],
                        onBack = { navController.popBackStack() },
                        onToggleSave = { vm.toggleSaveApp(appId) },
                        onDownload = { a ->
                            vm.startAppDownload(a)
                            navController.navigate(BottomTab.UPDATES.route) { launchSingleTop = true }
                        },
                        onCheckLiveGitHub = { vm.checkLiveGitHubRelease(it) },
                        onSubmitReview = { r, c -> vm.submitReview(appId, r, c) },
                        onMarkHelpful = { vm.markHelpful(it) },
                        onReportReview = { id, reason -> vm.reportReview(id, reason) },
                        onOpenSimilar = { simId -> navController.navigate("detail/$simId") }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        themeConfig = themeConfig,
                        notificationPrefs = notifPrefs,
                        privacyPrefs = privacyPrefs,
                        userProfile = userProfile,
                        backendUrl = backendUrl,
                        firebaseEnabled = vm.repo.firebase.isEnabled,
                        onBack = { navController.popBackStack() },
                        onSaveTheme = { vm.saveTheme(it) },
                        onSaveNotifs = { vm.saveNotificationPrefs(it) },
                        onSavePrivacy = { vm.savePrivacyPrefs(it) },
                        onSaveBackendUrl = { vm.saveBackendUrl(it) },
                        onSignInEmail = { e, p -> vm.signInEmail(e, p) },
                        onRegisterEmail = { n, e, p -> vm.registerEmail(n, e, p) },
                        onSignOut = { vm.signOutUser() },
                        onDeleteAllData = { vm.deleteAllData() },
                        onOpenAdmin = { navController.navigate("admin") },
                        onCheckAppUpdates = { vm.checkForAppUpdate() },
                        updateState = vm.appUpdateState.collectAsState().value,
                        onDownloadUpdate = { vm.downloadAppUpdate() },
                        aiProviders = vm.aiProviders.collectAsState().value,
                        defaultAiProviderId = vm.defaultAiProviderId.collectAsState().value,
                        aiProviderTest = vm.aiProviderTest.collectAsState().value,
                        onSaveAiProvider = { cfg, key -> vm.saveAiProvider(cfg, key) },
                        onDeleteAiProvider = { vm.deleteAiProvider(it) },
                        onSetDefaultAiProvider = { vm.setDefaultAiProvider(it) },
                        onTestAiProvider = { cfg, key -> vm.testAiProvider(cfg, key) },
                        performancePrefs = vm.performancePrefs.collectAsState().value,
                        onSavePerformance = { vm.savePerformancePrefs(it) },
                        downloadAnimationId = vm.downloadAnimationId.collectAsState().value,
                        onSelectDownloadAnimation = { vm.setDownloadAnimation(it) },
                        videoBg = vm.videoBg.collectAsState().value,
                        onSaveVideoBg = { vm.saveVideoBg(it) },
                        onOpenCleaner = { navController.navigate("cleaner") }
                    )
                }

                composable("admin") {
                    AdminPanelScreen(
                        session = adminSession,
                        backendUrl = backendUrl,
                        metrics = adminMetrics,
                        apps = apps,
                        aiConfig = adminAiConfig,
                        reports = moderationReports,
                        busy = adminBusy,
                        onBack = { navController.popBackStack() },
                        onLogin = { e, p, t -> vm.adminLogin(e, p, t) },
                        onLogout = { vm.adminLogout() },
                        onRefresh = { vm.loadAdminDashboard() },
                        onSaveApp = { vm.adminSaveApp(it) },
                        onDeleteApp = { vm.adminDeleteApp(it) },
                        onPublishDaily10 = { d, title, ids -> vm.adminPublishDaily10(d, title, ids) },
                        onFetchAiModels = { pt, url, key -> vm.adminFetchModels(pt, url, key) },
                        onTestAi = { pt, url, model, key -> vm.adminTestAi(pt, url, model, key) },
                        onSaveAiConfig = { cfg, key -> vm.adminSaveAiConfig(cfg, key) },
                        onModerate = { id, act -> vm.adminModerate(id, act) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    state: AppUpdateState.Available,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Update available — v${state.latestVersion}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A new TechKadak build is ready to install.")
                if (state.releaseNotes.isNotBlank()) {
                    Text(
                        text = state.releaseNotes.lineSequence().take(4).joinToString("\n").take(180),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.apkSizeBytes > 0) {
                    Text(
                        text = "Size: ${"%.1f".format(state.apkSizeBytes / 1024f / 1024f)} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDownload) { Text("Download & Install") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Later") }
        }
    )
}
