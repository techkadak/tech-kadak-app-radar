package com.techkadak.appradar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.DownloadRecord
import com.techkadak.appradar.data.model.InstalledAppComparison
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.ui.components.AppRowCard
import com.techkadak.appradar.ui.components.RadarCard
import com.techkadak.appradar.ui.components.SectionHeader
import com.techkadak.appradar.ui.components.DownloadAnimation
import com.techkadak.appradar.ui.components.DownloadAnimationType

@Composable
fun WishlistScreen(
    savedIds: List<String>,
    apps: List<AppEntry>,
    updateIds: Set<String>,
    onToggleSave: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit
) {
    val items = remember(savedIds, apps) { savedIds.mapNotNull { id -> apps.find { it.id == id } } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            SectionHeader("Wishlist", "${items.size} saved apps")
        }
        if (items.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Your wishlist is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap the heart on any app to save it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { app ->
                AppRowCard(
                    app = app,
                    hasUpdate = app.id in updateIds,
                    badgeText = if (app.id in updateIds) "Update" else null,
                    onOpen = { onOpenApp(app.id) },
                    onAction = { onDownloadApp(app) }
                )
            }
        }
    }
}

@Composable
fun MyAppsScreen(
    installedComparisons: List<InstalledAppComparison>,
    downloads: List<DownloadRecord>,
    animationType: DownloadAnimationType,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onInstall: (DownloadRecord) -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit,
    onCheckUpdates: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val installed = installedComparisons.filter { it.isInstalled }
    val updates = installed.filter { it.hasUpdate }
    val tabs = listOf("Installed (${installed.size})", "Updates (${updates.size})", "Downloads (${downloads.size})", "History")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label, maxLines = 1) })
            }
        }

        when (activeTab) {
            0 -> {
                if (installed.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Text("No installed catalog apps detected", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("App visibility can be restricted by Android. Downloads & updates still work.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp))
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(installed, key = { "i_${it.app.id}" }) { cmp ->
                            RadarCard(onClick = { onOpenApp(cmp.app.id) }, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(cmp.app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("Installed ${cmp.installedVersion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (cmp.hasUpdate) {
                                        Button(onClick = { onDownloadApp(cmp.app) }, shape = RoundedCornerShape(10.dp)) { Text("Update") }
                                    } else {
                                        Text("Up to date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (updates.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(10.dp))
                                    Text("Everything is up to date", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        items(updates, key = { "u_${it.app.id}" }) { cmp ->
                            RadarCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(cmp.app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text("${cmp.installedVersion} → ${cmp.app.version}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Button(onClick = { onDownloadApp(cmp.app) }, shape = RoundedCornerShape(10.dp)) { Text("Update") }
                                    }
                                    if (cmp.app.changelog.isNotBlank()) {
                                        Text(cmp.app.changelog.take(120), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (downloads.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Text("No downloads yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(downloads, key = { it.id }) { rec ->
                            RadarCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (rec.status == "DOWNLOADING") {
                                            DownloadAnimation(
                                                type = animationType,
                                                progress = if (rec.totalBytes > 0) rec.downloadedBytes.toFloat() / rec.totalBytes else 0f,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(rec.appName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${AppRadarRepository.formatBytes(rec.downloadedBytes)} / ${AppRadarRepository.formatBytes(rec.totalBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(rec.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        when (rec.status) {
                                            "DOWNLOADING" -> {
                                                OutlinedButton(onClick = { onPause(rec.id) }, shape = RoundedCornerShape(10.dp)) { Text("Pause") }
                                                TextButton(onClick = { onCancel(rec.id) }) { Text("Cancel") }
                                            }
                                            "PAUSED" -> {
                                                Button(onClick = { onResume(rec.id) }, shape = RoundedCornerShape(10.dp)) { Text("Resume") }
                                                TextButton(onClick = { onCancel(rec.id) }) { Text("Cancel") }
                                            }
                                            "COMPLETED", "INSTALL_PROMPTED" -> {
                                                Button(onClick = { onInstall(rec) }, shape = RoundedCornerShape(10.dp)) { Text("Install APK") }
                                            }
                                            else -> {
                                                OutlinedButton(onClick = { onRetry(rec.id) }, shape = RoundedCornerShape(10.dp)) { Text("Retry") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        RadarCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                                Text("Completed downloads and past installs appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = onCheckUpdates, shape = RoundedCornerShape(10.dp)) {
                                    Text("Check for Updates")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
