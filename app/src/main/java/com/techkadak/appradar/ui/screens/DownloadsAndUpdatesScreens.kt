package com.techkadak.appradar.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.DownloadRecord
import com.techkadak.appradar.data.model.InstalledAppComparison
import com.techkadak.appradar.data.remote.GhRepoDto
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.ui.components.RadarCard
import com.techkadak.appradar.ui.components.SectionHeader
import com.techkadak.appradar.ui.components.DownloadAnimation
import com.techkadak.appradar.ui.components.DownloadAnimationType
import kotlin.math.hypot
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun UpdatesAndDownloadsScreen(
    downloads: List<DownloadRecord>,
    installedComparisons: List<InstalledAppComparison>,
    githubResults: List<GhRepoDto>,
    githubBusy: Boolean,
    animationType: DownloadAnimationType,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onInstall: (DownloadRecord) -> Unit,
    onCheckUpdates: () -> Unit,
    onSyncCatalog: () -> Unit,
    onDownloadApp: (AppEntry) -> Unit,
    onCheckLiveRelease: (AppEntry) -> Unit,
    onSearchGitHub: (String) -> Unit,
    onOpenApp: (String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Downloads (${downloads.size})", "Update Center", "GitHub Live")
    var ghQuery by remember { mutableStateOf("material3") }
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label, maxLines = 1) })
            }
        }

        when (activeTab) {
            0 -> {
                if (downloads.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(10.dp))
                            Text("No APK Downloads Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Download verified GitHub release APKs from any app page. Every download verifies SHA-256 and opens Android's official installer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(downloads, key = { it.id }) { rec ->
                            DownloadItemCard(rec, animationType, onPause, onResume, onCancel, onRetry, onInstall)
                        }
                    }
                }
            }

            1 -> {
                val installed = installedComparisons.filter { it.isInstalled }
                val updates = installed.filter { it.hasUpdate }
                LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
                    item {
                        RadarCard(modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Update Center", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                                Text(
                                    "Installed catalog apps detected: ${installed.size}  •  Updates available: ${updates.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = onCheckUpdates, shape = RoundedCornerShape(999.dp)) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Check Updates")
                                    }
                                    OutlinedButton(onClick = onSyncCatalog, shape = RoundedCornerShape(999.dp)) {
                                        Text("Sync Catalog")
                                    }
                                }
                            }
                        }
                    }

                    if (updates.isNotEmpty()) {
                        item { SectionHeader("Updates Available (${updates.size})") }
                        items(updates, key = { "u_${it.app.id}" }) { cmp ->
                            InstalledCompareCard(cmp, onDownloadApp, onCheckLiveRelease, onOpenApp)
                        }
                    }

                    item { SectionHeader("Installed Catalog Apps (${installed.size})") }
                    if (installed.isEmpty()) {
                        item {
                            Text(
                                "None of the catalog apps are currently installed on this phone (or Android visibility is restricted). Tap any app below to check live GitHub releases.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        items(installed, key = { "i_${it.app.id}" }) { cmp ->
                            InstalledCompareCard(cmp, onDownloadApp, onCheckLiveRelease, onOpenApp)
                        }
                    }

                    item { SectionHeader("Catalog GitHub Live Release Check") }
                    items(installedComparisons.take(12), key = { "c_${it.app.id}" }) { cmp ->
                        InstalledCompareCard(cmp, onDownloadApp, onCheckLiveRelease, onOpenApp)
                    }
                }
            }

            2 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("Live GitHub Open-Source Android Explorer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = ghQuery,
                                onValueChange = { ghQuery = it },
                                placeholder = { Text("e.g. notes, music, camera, launcher") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { onSearchGitHub(ghQuery) }, enabled = !githubBusy) {
                                Text(if (githubBusy) "..." else "Scan")
                            }
                        }
                    }
                    items(githubResults, key = { it.fullName }) { repo ->
                        RadarCard(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.htmlUrl)))
                        }) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(repo.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("★ ${repo.stars}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(repo.description ?: "No repository description.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("License: ${repo.license?.spdxId ?: "See Repo"}  •  Tap to inspect releases on GitHub", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadItemCard(
    rec: DownloadRecord,
    animationType: DownloadAnimationType,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onInstall: (DownloadRecord) -> Unit
) {
    val progress = if (rec.totalBytes > 0L) (rec.downloadedBytes.toFloat() / rec.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    var playGame by remember { mutableStateOf(false) }
    RadarCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${rec.appName} (${rec.version})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(rec.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
            }
            Text(rec.fileName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (rec.status == "DOWNLOADING" || rec.status == "PAUSED") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DownloadAnimation(
                        type = animationType,
                        progress = progress,
                        modifier = Modifier.size(64.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${(progress * 100).toInt()}% • ${AppRadarRepository.formatBytes(rec.downloadedBytes)} / ${AppRadarRepository.formatBytes(rec.totalBytes)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (rec.status == "PAUSED") "Paused — resume to continue" else "Downloading…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (rec.actualSha256.isNotBlank()) {
                val badge = when (rec.sha256Verified) {
                    true -> "SHA-256 Verified ✓"
                    false -> "SHA-256 MISMATCH (Blocked)"
                    null -> "SHA-256: ${rec.actualSha256.take(16)}..."
                }
                Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (rec.errorMessage.isNotBlank()) {
                Text(rec.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (rec.status) {
                    "DOWNLOADING" -> {
                        OutlinedButton(onClick = { onPause(rec.id) }) { Text("Pause") }
                        TextButton(onClick = { onCancel(rec.id) }) { Text("Cancel") }
                        FilledTonalButton(onClick = { playGame = true }) {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play Game")
                        }
                    }
                    "PAUSED" -> {
                        Button(onClick = { onResume(rec.id) }) { Text("Resume") }
                        TextButton(onClick = { onCancel(rec.id) }) { Text("Cancel") }
                    }
                    "COMPLETED", "INSTALL_PROMPTED" -> {
                        Button(onClick = { onInstall(rec) }) { Text("Install APK") }
                    }
                    else -> {
                        OutlinedButton(onClick = { onRetry(rec.id) }) { Text("Retry") }
                    }
                }
            }
        }
    }
    if (playGame && (rec.status == "DOWNLOADING" || rec.status == "PAUSED")) {
        TapChallengeDialog(record = rec, onDismiss = { playGame = false })
    }
}

@Composable
private fun InstalledCompareCard(
    cmp: InstalledAppComparison,
    onDownload: (AppEntry) -> Unit,
    onCheckLive: (AppEntry) -> Unit,
    onOpen: (String) -> Unit
) {
    RadarCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        onClick = { onOpen(cmp.app.id) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(cmp.app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = if (cmp.isInstalled) "Installed: ${cmp.installedVersion} → Catalog: ${cmp.app.version}" else "Catalog: ${cmp.app.version} (${cmp.app.updatedAt})",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cmp.hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { onCheckLive(cmp.app) }) {
                    Icon(Icons.Rounded.Sync, contentDescription = "Live Check")
                }
                if (cmp.hasUpdate || cmp.app.apkDownloadUrl.isNotBlank()) {
                    FilledTonalButton(onClick = { onDownload(cmp.app) }) {
                        Text(if (cmp.hasUpdate) "Update" else "APK")
                    }
                }
            }
        }
    }
}

/**
 * Optional mini-game while a download is in progress. Runs fully independently
 * of the download engine — the download continues even when the game is
 * open or closed. Shows real download progress in a floating widget.
 */
@Composable
private fun TapChallengeDialog(
    record: DownloadRecord,
    onDismiss: () -> Unit
) {
    var score by remember { mutableIntStateOf(0) }
    var timeLeftMs by remember { mutableLongStateOf(30_000L) }
    var targetF by remember { mutableStateOf(Offset(0.5f, 0.45f)) }
    val running = timeLeftMs > 0

    val progress = if (record.totalBytes > 0L) {
        (record.downloadedBytes.toFloat() / record.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        while (true) {
            delay(100)
            val left = 30_000L - (System.currentTimeMillis() - start)
            timeLeftMs = left.coerceAtLeast(0L)
            if (left <= 0L) break
        }
    }

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.75f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "p"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tap Challenge — ${record.appName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Score: $score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        if (running) "${(timeLeftMs / 1000).toInt()}s" else "Time's up!",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (timeLeftMs < 10_000L && running) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Floating mini download widget — reflects actual bytes
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp))
                )
                Text(
                    "Download: ${(progress * 100).toInt()}% • ${AppRadarRepository.formatBytes(record.downloadedBytes)} / ${AppRadarRepository.formatBytes(record.totalBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .pointerInput(Unit) {
                            detectTapGestures { _ ->
                                if (running) {
                                    score += 1
                                    targetF = Offset(Random.nextFloat() * 0.8f + 0.1f, Random.nextFloat() * 0.8f + 0.1f)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = targetF.x * size.width
                        val cy = targetF.y * size.height
                        val r = size.minDimension * 0.13f * pulse
                        drawCircle(Color(0xFFB7FF2A).copy(alpha = 0.22f), radius = r * 1.7f, center = Offset(cx, cy))
                        drawCircle(Color(0xFFB7FF2A), radius = r, center = Offset(cx, cy))
                        drawCircle(Color.White.copy(alpha = 0.92f), radius = r * 0.35f, center = Offset(cx, cy))
                    }
                    if (!running) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Final score: $score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                                Spacer(Modifier.height(6.dp))
                                Button(onClick = {
                                    score = 0
                                    timeLeftMs = 30_000L
                                    targetF = Offset(0.5f, 0.45f)
                                }) {
                                    Text("Play Again")
                                }
                            }
                        }
                    }
                }
                Text(
                    "The download keeps running in the background — this game is just for fun.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Exit Game") }
        }
    )
}
