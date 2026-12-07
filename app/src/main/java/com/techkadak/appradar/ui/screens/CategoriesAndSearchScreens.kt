package com.techkadak.appradar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.AppCategories
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.SearchHistoryEntity
import com.techkadak.appradar.ui.components.*
import com.techkadak.appradar.ui.viewmodel.SearchFilterState
import kotlin.math.abs

private fun categoryIcon(name: String): ImageVector = when (name) {
    "AI Applications" -> Icons.Rounded.AutoAwesome
    "AI Tools" -> Icons.Rounded.Psychology
    "Productivity" -> Icons.Rounded.Bolt
    "Android Customization" -> Icons.Rounded.Tune
    "Privacy & Security" -> Icons.Rounded.Shield
    "Open Source" -> Icons.Rounded.Code
    "Gaming Tools" -> Icons.Rounded.SportsEsports
    "Photography" -> Icons.Rounded.PhotoCamera
    "Video Editing" -> Icons.Rounded.Movie
    "Audio Tools" -> Icons.Rounded.GraphicEq
    "File Managers" -> Icons.Rounded.FolderOpen
    "Browsers" -> Icons.Rounded.Language
    "Communication" -> Icons.Rounded.Forum
    "Education" -> Icons.Rounded.School
    "Developer Tools" -> Icons.Rounded.Terminal
    "Termux Tools" -> Icons.Rounded.Dns
    "Automation" -> Icons.Rounded.SmartToy
    "Personalization" -> Icons.Rounded.Palette
    "Offline Applications" -> Icons.Rounded.WifiOff
    else -> Icons.Rounded.Diamond
}

@Composable
fun CategoriesScreen(
    apps: List<AppEntry>,
    selectedCategory: String?,
    updateIds: Set<String>,
    onSelectCategory: (String?) -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit
) {
    if (selectedCategory != null) {
        val catApps = remember(apps, selectedCategory) {
            apps.filter {
                it.category.equals(selectedCategory, ignoreCase = true) ||
                    it.tagsJson.contains(selectedCategory, ignoreCase = true)
            }
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSelectCategory(null) }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "All Categories")
                }
                Column {
                    Text(selectedCategory, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    Text("${catApps.size} verified apps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (catApps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No apps currently in $selectedCategory.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(catApps, key = { it.id }) { app ->
                        AppRowCard(
                            app = app,
                            hasUpdate = app.id in updateIds,
                            onOpen = { onOpenApp(app.id) },
                            onAction = { onDownloadApp(app) }
                        )
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionHeader("All 20 Categories", "Explore verified Android apps by domain")
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(AppCategories.ALL) { cat ->
                val count = remember(apps, cat) {
                    apps.count { it.category.equals(cat, ignoreCase = true) || it.tagsJson.contains(cat, ignoreCase = true) }
                }
                val tileGradients = listOf(
                    listOf(Color(0xFF1E2A12), Color(0xFF0B1215)),
                    listOf(Color(0xFF0F3640), Color(0xFF080B12)),
                    listOf(Color(0xFF2B1B4E), Color(0xFF07090F)),
                    listOf(Color(0xFF2A1A24), Color(0xFF0A0A0A))
                )
                val gi = abs(cat.hashCode()) % tileGradients.size
                RadarCard(onClick = { onSelectCategory(cat) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(tileGradients[gi]))
                            .padding(14.dp)
                    ) {
                        Column {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = cat,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    filter: SearchFilterState,
    results: List<AppEntry>,
    history: List<SearchHistoryEntity>,
    updateIds: Set<String>,
    onUpdateFilter: ((SearchFilterState) -> SearchFilterState) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit
) {
    val quickSuggestions = listOf("offline", "AI", "privacy", "Termux", "browser", "gallery", "password", "file")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item(key = "search_bar") {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { onUpdateFilter { f -> f.copy(query = it) } },
                    placeholder = { Text("Search apps, developers, licenses, features...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.query.isNotBlank()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onSubmitQuery(filter.query) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Search & Save", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    FilterChip(
                        selected = filter.offlineOnly,
                        onClick = { onUpdateFilter { it.copy(offlineOnly = !it.offlineOnly) } },
                        label = { Text("Offline") }
                    )
                    FilterChip(
                        selected = filter.freeOnly,
                        onClick = { onUpdateFilter { it.copy(freeOnly = !it.freeOnly) } },
                        label = { Text("Free") }
                    )
                    FilterChip(
                        selected = filter.maxMinSdk <= 24,
                        onClick = { onUpdateFilter { it.copy(maxMinSdk = if (it.maxMinSdk <= 24) 34 else 24) } },
                        label = { Text("Android 7+") }
                    )
                }
            }
        }

        // Source & Sort filters
        item(key = "src_sort") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All", "GitHub", "F-Droid", "Official Website")) { src ->
                    FilterChip(
                        selected = filter.source == src,
                        onClick = { onUpdateFilter { it.copy(source = src) } },
                        label = { Text("Source: $src") }
                    )
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sorts = listOf("stars" to "Most Starred", "newest" to "Newest", "updated" to "Recently Updated", "rating" to "Top Rated")
                items(sorts) { (key, label) ->
                    FilterChip(
                        selected = filter.sortBy == key,
                        onClick = { onUpdateFilter { it.copy(sortBy = key) } },
                        label = { Text("Sort: $label") }
                    )
                }
            }
        }

        // Category filter strip
        item(key = "cat_strip") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All") + AppCategories.ALL) { cat ->
                    FilterChip(
                        selected = filter.category == cat,
                        onClick = { onUpdateFilter { it.copy(category = cat) } },
                        label = { Text(cat) }
                    )
                }
            }
        }

        // Suggestions & Search History
        if (filter.query.isBlank()) {
            item(key = "suggestions") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("Quick Suggestions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickSuggestions) { s ->
                            AssistChip(
                                onClick = { onSubmitQuery(s) },
                                label = { Text(s) },
                                leadingIcon = { Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
            if (history.isNotEmpty()) {
                item(key = "history") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onClearHistory) { Text("Clear History") }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(history, key = { it.query }) { item ->
                            InputChip(
                                selected = false,
                                onClick = { onSubmitQuery(item.query) },
                                label = { Text(item.query) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "count_hdr") {
            SectionHeader("Matching Apps (${results.size})")
        }

        if (results.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No verified apps match those filters. Try clearing a filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(results, key = { it.id }) { app ->
                AppRowCard(
                    app = app,
                    hasUpdate = app.id in updateIds,
                    onOpen = { onOpenApp(app.id) },
                    onAction = { onDownloadApp(app) }
                )
            }
        }
    }
}
