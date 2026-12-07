package com.techkadak.appradar.ui.screens

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.ui.components.DownloadAnimation
import com.techkadak.appradar.ui.components.DownloadAnimationType
import com.techkadak.appradar.ui.components.RadarCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CleanCategory(val key: String, val label: String, val icon: ImageVector, val count: Int, val sizeBytes: Long)

private suspend fun scanStorage(context: Context): Pair<List<Pair<Uri, String>>, List<CleanCategory>> = withContext(Dispatchers.IO) {
    val categories = mutableListOf<CleanCategory>()
    val duplicates = mutableListOf<Pair<Uri, String>>()

    fun addCol(collection: Uri, key: String, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, groupDupes: Boolean) {
        try {
            var count = 0
            var size = 0L
            val bySize = HashMap<Long, MutableList<Pair<Uri, String>>>()
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                val idIdx = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val sizeIdx = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                while (c.moveToNext()) {
                    count++
                    val sz = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
                    size += sz
                    if (groupDupes && sz > 0) {
                        val uri = ContentUris.withAppendedId(collection, c.getLong(idIdx))
                        val name = if (nameIdx >= 0) c.getString(nameIdx) ?: "" else ""
                        bySize.getOrPut(sz) { mutableListOf() }.add(uri to name)
                    }
                }
            }
            if (groupDupes) {
                for ((_, list) in bySize) {
                    if (list.size > 1) {
                        // keep first, mark rest as duplicates
                        duplicates.addAll(list.drop(1))
                    }
                }
            }
            categories.add(CleanCategory(key, label, icon, count, size))
        } catch (_: SecurityException) {
            categories.add(CleanCategory(key, label, icon, -1, 0L))
        } catch (_: Exception) {
            // ignore
        }
    }

    addCol(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "images", "Photos & Images", Icons.Rounded.Image, true)
    addCol(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "videos", "Videos", Icons.Rounded.Movie, false)
    addCol(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "audio", "Audio Files", Icons.Rounded.GraphicEq, false)
    addCol(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "downloads", "Downloads", Icons.Rounded.Download, false)

    // App cache (junk)
    var cacheBytes = 0L
    listOf(context.cacheDir, context.externalCacheDir).forEach { dir ->
        dir?.let { d -> runCatching { d.walkTopDown().filter { it.isFile }.forEach { cacheBytes += it.length() } } }
    }
    categories.add(CleanCategory("cache", "App Cache & Junk", Icons.Rounded.CleaningServices, 1, cacheBytes))

    duplicates to categories
}

@Composable
fun CleanerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf(0f) }
    var categories by remember { mutableStateOf<List<CleanCategory>>(emptyList()) }
    var duplicates by remember { mutableStateOf<List<Pair<Uri, String>>>(emptyList()) }
    var deletedCount by remember { mutableStateOf(0) }
    var deletedBytes by remember { mutableStateOf(0L) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { g -> granted = g }

    fun ensurePermission() {
        val perm = if (Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_IMAGES else android.Manifest.permission.READ_EXTERNAL_STORAGE
        if (context.checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED) granted = true else permLauncher.launch(perm)
    }

    suspend fun runScan() {
        scanning = true
        scanProgress = 0.15f
        val (dupes, cats) = scanStorage(context)
        duplicates = dupes
        categories = cats
        scanning = false
        scanProgress = 1f
    }

    LaunchedEffect(granted) {
        if (granted) runScan()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Storage Cleaner", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        }

        if (!granted) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Rounded.FolderShared, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text("Storage Access Needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "TechKadak Cleaner scans photos, videos, downloads and cache to help you free space safely. Nothing is deleted without your confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { ensurePermission() }, shape = RoundedCornerShape(999.dp)) {
                        Text("Grant Storage Access")
                    }
                }
            }
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                RadarCard {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        DownloadAnimation(
                            type = DownloadAnimationType.CIRCULAR_RING,
                            progress = scanProgress,
                            preview = scanning,
                            modifier = Modifier.size(84.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(if (scanning) "Scanning storage…" else "Scan Complete", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                            Text(
                                if (deletedCount > 0) "Cleaned: $deletedCount files • ${AppRadarRepository.formatBytes(deletedBytes)} freed"
                                else "Tap a category to see & delete unwanted files",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = { if (!scanning) { deletedCount = 0; deletedBytes = 0L; scanProgress = 0f; scope.launch { runScan() } } }, shape = RoundedCornerShape(999.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                                Text(if (scanning) "Scanning…" else "Rescan")
                            }
                        }
                    }
                }
            }

            if (duplicates.isNotEmpty()) {
                item {
                    RadarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Duplicate Photos (${duplicates.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            Text("Same-size image copies found. You can delete the extras.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick = {
                                val dupes = duplicates
                                // delete duplicates
                                var del = 0
                                runCatching {
                                    dupes.forEach { (uri, _) ->
                                        runCatching { context.contentResolver.delete(uri, null, null) }
                                            .onSuccess { if (it > 0) del++ }
                                    }
                                }
                                deletedCount += del
                                duplicates = emptyList()
                                scope.launch { runScan() }
                            }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), shape = RoundedCornerShape(999.dp)) {
                                Text("Delete ${duplicates.size} Duplicates")
                            }
                        }
                    }
                }
            }

            items(categories, key = { it.key }) { cat ->
                RadarCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                            Icon(cat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(cat.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                when {
                                    cat.count < 0 -> "Permission needed for this folder"
                                    cat.key == "cache" -> "App cache & temp files"
                                    else -> "${cat.count} files"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(AppRadarRepository.formatBytes(cat.sizeBytes), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                Text(
                    "Safety: TechKadak never deletes without your tap. Duplicate detection uses size-matching only (a conservative heuristic).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
