package com.techkadak.appradar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.CatalogUpdateInfo
import com.techkadak.appradar.data.model.DailyCollectionEntity
import com.techkadak.appradar.data.repository.AppRadarRepository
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
    onSyncCatalog: () -> Unit,
    onDismissBanner: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenAi: () -> Unit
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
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

        // Futuristic Hero Radar Banner
        item(key = "hero") {
            RadarCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "LIVE VERIFIED RADAR • ${apps.size} APPS",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(onClick = onSyncCatalog, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Catalog", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Discover Real Open-Source & Power Android Apps",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Direct GitHub releases, verified APK sizes, zero fake ratings, built for smooth 4GB RAM performance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenAi,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ask AI Radar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenCategory("Open Source") },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Browse Open Source", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item { ShimmerSkeletonRow() }
            item { ShimmerSkeletonRow() }
            return@LazyColumn
        }

        // 1. Featured Apps
        item(key = "sec_featured") {
            SectionHeader("Featured Apps", "Handpicked flagship tools on TechKadak")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(featured, key = { "feat_${it.id}" }) { app ->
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

        // 3. Newly Added
        item(key = "sec_new") {
            SectionHeader("Newly Added", "Latest releases added to the catalog")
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

        // 5. Open Source Apps
        item(key = "sec_oss") {
            SectionHeader("Open Source Apps", "Auditable code & transparent licenses", "See all") {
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
