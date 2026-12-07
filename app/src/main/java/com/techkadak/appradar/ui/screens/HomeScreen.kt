package com.techkadak.appradar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.CatalogUpdateInfo
import com.techkadak.appradar.data.model.DailyCollectionEntity
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.data.update.AppUpdateState
import com.techkadak.appradar.ui.components.*

@Composable
fun HomeScreen(
    apps: List<AppEntry>,
    dailyCollections: List<DailyCollectionEntity>,
    savedIds: List<String>,
    updateAvailableIds: Set<String>,
    isLoading: Boolean,
    catalogUpdate: CatalogUpdateInfo?,
    dismissedCatalogVersion: String,
    updateState: AppUpdateState,
    onSyncCatalog: () -> Unit,
    onDismissBanner: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenAi: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    var selectedDailyIdx by remember { mutableIntStateOf(0) }
    val appById = remember(apps) { apps.associateBy { it.id } }

    val activeDaily = dailyCollections.getOrNull(selectedDailyIdx)
    val dailyApps = remember(activeDaily, appById) {
        if (activeDaily == null) emptyList()
        else AppRadarRepository.decodeStringList(activeDaily.appIdsJson).distinct().mapNotNull { appById[it] }
    }

    val featured = remember(apps) { apps.filter { it.isFeatured }.take(10) }
    val newlyAdded = remember(apps) { apps.sortedByDescending { it.releaseDate }.take(10) }
    val trending = remember(apps) { apps.sortedByDescending { it.githubStars }.take(10) }
    val openSource = remember(apps) { apps.filter { it.sourceType == "GitHub" || it.sourceType == "F-Droid" }.take(10) }
    val aiRecommended = remember(apps) {
        apps.filter { it.category.contains("AI") || it.tagsJson.contains("AI") || it.isEditorChoice }.take(8)
    }
    val mostUseful = remember(apps) {
        apps.filter { it.category in listOf("Productivity", "File Managers", "Privacy & Security", "Termux Tools", "Automation") }.take(10)
    }
    val recentlyUpdated = remember(apps) { apps.sortedByDescending { it.updatedAt }.take(10) }
    val editorsChoice = remember(apps) { apps.filter { it.isEditorChoice }.take(10) }
    val hiddenGems = remember(apps) {
        apps.filter { it.category == "Hidden Gems" || it.tagsJson.contains("Hidden Gems") }.take(10)
    }
    val recommendedForYou = remember(apps, savedIds) {
        val savedCats = savedIds.mapNotNull { appById[it]?.category }.toSet()
        if (savedCats.isNotEmpty()) {
            apps.sortedByDescending { (if (it.category in savedCats) 100000 else 0) + it.githubStars }.take(8)
        } else {
            apps.filter { it.isOfflineCapable }.take(8)
        }
    }

    val categories = remember(apps) { apps.map { it.category }.distinct().sorted() }

    val customizationApps = remember(apps) {
        apps.filter { it.category == "Android Customization" || it.tagsJson.contains("Android Customization") }.take(10)
    }
    val privacyApps = remember(apps) {
        apps.filter { it.category == "Privacy & Security" || it.tagsJson.contains("Privacy & Security") }.take(10)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Premium marketplace header: logo + badge + quick shortcuts
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TECH KADAK",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "APP RADAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onOpenBrowser) {
                    Icon(Icons.Rounded.Public, contentDescription = "Browser")
                }
                IconButton(onClick = onOpenDownloads) {
                    Icon(Icons.Rounded.Download, contentDescription = "Downloads")
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
        }
        // Optional dismissible catalog update banner
        if (catalogUpdate != null && catalogUpdate.hasUpdate && dismissedCatalogVersion != catalogUpdate.latestVersion) {
            item(key = "update_banner") {
                CatalogUpdateBanner(
                    version = catalogUpdate.latestVersion,
                    summary = catalogUpdate.summary,
                    onUpdateNow = onSyncCatalog,
                    onDismiss = { onDismissBanner(catalogUpdate.latestVersion) }
                )
            }
        }

        // In-app TechKadak update banner (shows on Home whenever a new build is released)
        if (updateState is AppUpdateState.Available || updateState is AppUpdateState.Downloading || updateState is AppUpdateState.ReadyToInstall) {
            item(key = "update_app_banner") {
                UpdateAvailableBanner(
                    state = updateState,
                    onDownload = onDownloadUpdate,
                    onInstall = onInstallUpdate
                )
            }
        }

        // Play Store-style Featured Carousel
        item(key = "hero_carousel") {
            if (featured.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { featured.size })
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val app = featured[page]
                    FeaturedCarouselItem(
                        app = app,
                        gradientIndex = page,
                        hasUpdate = app.id in updateAvailableIds,
                        onOpen = { onOpenApp(app.id) },
                        onDownload = { onDownloadApp(app) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(featured.size) { i ->
                        val selected = pagerState.currentPage == i
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (selected) 18.dp else 7.dp, height = 7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        // Category quick chips (Play Store style)
        item(key = "sec_categories") {
            SectionHeader("Categories", "Browse by what you need", "See all") { onOpenCategory("All") }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it }) { cat ->
                    FilterChip(
                        selected = false,
                        onClick = { onOpenCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (isLoading) {
            item { ShimmerSkeletonRow() }
            item { ShimmerSkeletonRow() }
            return@LazyColumn
        }

        // 1. Trending Apps
        item(key = "sec_featured") {
            SectionHeader("Trending Apps", "Most popular picks right now")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(trending, key = { "feat_${it.id}" }) { app ->
                    AppHorizontalCard(
                        app = app,
                        hasUpdate = app.id in updateAvailableIds,
                        onOpen = { onOpenApp(app.id) },
                        onAction = { onDownloadApp(app) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 2. Today's Top 10 Apps (Daily 10 System with Date & Previous Days Archive!)
        item(key = "sec_daily10") {
            SectionHeader(
                title = "Today's Top 10 Apps",
                subtitle = activeDaily?.let { "${it.date} • ${it.title} (${it.timezone})" } ?: "Daily verified drop"
            )
            if (dailyCollections.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(dailyCollections) { idx, col ->
                        FilterChip(
                            selected = selectedDailyIdx == idx,
                            onClick = { selectedDailyIdx = idx },
                            label = {
                                Text(if (idx == 0) "Today (${col.date})" else col.date)
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(dailyApps, key = { i, a -> "d10_${activeDaily?.date}_${i}_${a.id}" }) { idx, app ->
                        AppHorizontalCard(
                            app = app,
                            rankBadge = idx + 1,
                            hasUpdate = app.id in updateAvailableIds,
                            onOpen = { onOpenApp(app.id) },
                            onAction = { onDownloadApp(app) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 3. Latest Applications
        item(key = "sec_new") {
            SectionHeader("Latest Applications", "Fresh additions to the catalog")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(newlyAdded, key = { "new_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 4. Trending Apps
        item(key = "sec_trending") {
            SectionHeader("Trending Apps", "Highest community GitHub momentum")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(trending, key = { "tr_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 5. Open Source Essentials
        item(key = "sec_oss") {
            SectionHeader("Open Source Essentials", "Auditable code & transparent licenses", "See all") {
                onOpenCategory("Open Source")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(openSource, key = { "oss_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 5b. Android Customization
        item(key = "sec_custom") {
            SectionHeader("Android Customization", "Make your phone truly yours", "See all") {
                onOpenCategory("Android Customization")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(customizationApps, key = { "cust_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 5c. Privacy & Security
        item(key = "sec_privacy") {
            SectionHeader("Privacy & Security", "Stay safe with vetted tools", "See all") {
                onOpenCategory("Privacy & Security")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(privacyApps, key = { "priv_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 6. AI Recommended Apps
        item(key = "sec_ai") {
            SectionHeader("AI Recommended Apps", "Smart picks matched to your radar", "Ask AI") { onOpenAi() }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(aiRecommended, key = { "ai_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 7. Most Useful Apps
        item(key = "sec_useful") {
            SectionHeader("Most Useful Apps", "Everyday power utilities worth installing")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(mostUseful, key = { "use_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 8. Recently Updated
        item(key = "sec_updated") {
            SectionHeader("Recently Updated", "Active upstream builds")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recentlyUpdated, key = { "upd_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 9. Editor's Choice
        item(key = "sec_editors") {
            SectionHeader("Editor's Choice", "TechKadak verified standouts")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(editorsChoice, key = { "ed_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 10. Hidden Gems
        item(key = "sec_gems") {
            SectionHeader("Hidden Gems", "Underrated tools most people miss", "Explore") {
                onOpenCategory("Hidden Gems")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(hiddenGems, key = { "gem_${it.id}" }) { app ->
                    AppHorizontalCard(app = app, hasUpdate = app.id in updateAvailableIds, onOpen = { onOpenApp(app.id) }, onAction = { onDownloadApp(app) })
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 11. Recommended for You (Vertical list)
        item(key = "sec_foryou_hdr") {
            SectionHeader("Recommended for You", "Personalized from your saved & offline picks")
        }
        items(recommendedForYou, key = { "rec_${it.id}" }) { app ->
            AppRowCard(
                app = app,
                hasUpdate = app.id in updateAvailableIds,
                badgeText = if (app.isOfflineCapable) "Offline" else null,
                onOpen = { onOpenApp(app.id) },
                onAction = { onDownloadApp(app) }
            )
        }
    }
}

@Composable
private fun FeaturedCarouselItem(
    app: AppEntry,
    gradientIndex: Int,
    hasUpdate: Boolean,
    onOpen: () -> Unit,
    onDownload: () -> Unit
) {
    val gradients = listOf(
        listOf(Color(0xFF0B1F00), Color(0xFF1E4A00)),
        listOf(Color(0xFF001A26), Color(0xFF004D66)),
        listOf(Color(0xFF140729), Color(0xFF3D1E70)),
        listOf(Color(0xFF2A0A1B), Color(0xFF5E1543)),
        listOf(Color(0xFF17260D), Color(0xFF334D18))
    )
    val gradient = gradients[gradientIndex % gradients.size]
    RadarCard(modifier = Modifier.fillMaxWidth().height(176.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradient))
                .padding(16.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconImage(app.iconUrl, app.name, sizeDp = 56)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
                            maxLines = 1
                        )
                    }
                    if (hasUpdate) {
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "UPDATE",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = app.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDownload,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpen,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Details", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateAvailableBanner(
    state: AppUpdateState,
    onDownload: () -> Unit,
    onInstall: () -> Unit
) {
    RadarCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        when (state) {
            is AppUpdateState.Available -> {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp).size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TechKadak Update Available",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Version ${state.latestVersion} • ${"%.1f".format(state.apkSizeBytes / 1024f / 1024f)} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                "NEW",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (state.releaseNotes.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "What's new in v${state.latestVersion}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                state.releaseNotes.lineSequence()
                                    .filter { it.isNotBlank() }
                                    .take(5)
                                    .forEach { line ->
                                        Text(
                                            text = "• ${line.trim().removePrefix("-").removePrefix("*").trim()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onDownload,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download & Install", fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onInstall) {
                            Text("Install", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            is AppUpdateState.Downloading -> {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DownloadAnimation(
                        type = DownloadAnimationType.CIRCULAR_RING,
                        progress = state.progress,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Downloading update…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                        Text(
                            "${(state.progress * 100).toInt()}% • ${(state.progress * state.bytesTotal / (1024 * 1024)).toInt()} MB / ${(state.bytesTotal / (1024 * 1024)).toInt()} MB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            is AppUpdateState.ReadyToInstall -> {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Update downloaded", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                        Text("Tap Install to complete the update.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onInstall, shape = RoundedCornerShape(12.dp)) {
                        Text("Install")
                    }
                }
            }

            else -> {}
        }
    }
}
