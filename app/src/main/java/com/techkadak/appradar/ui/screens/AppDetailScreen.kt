package com.techkadak.appradar.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.model.GitHubReleaseInfo
import com.techkadak.appradar.data.model.ReviewEntity
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.ui.components.*

@Composable
fun AppDetailScreen(
    app: AppEntry?,
    allApps: List<AppEntry>,
    reviews: List<ReviewEntity>,
    isSaved: Boolean,
    liveRelease: GitHubReleaseInfo?,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onDownload: (AppEntry) -> Unit,
    onCheckLiveGitHub: (AppEntry) -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onMarkHelpful: (String) -> Unit,
    onReportReview: (String, String) -> Unit,
    onOpenSimilar: (String) -> Unit
) {
    val context = LocalContext.current
    if (app == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("App not found.")
        }
        return
    }

    val screenshots = remember(app.screenshotsJson) { AppRadarRepository.decodeStringList(app.screenshotsJson) }
    val permissions = remember(app.permissionsJson) { AppRadarRepository.decodeStringList(app.permissionsJson) }
    val features = remember(app.featuresJson) { AppRadarRepository.decodeStringList(app.featuresJson) }
    val pros = remember(app.prosJson) { AppRadarRepository.decodeStringList(app.prosJson) }
    val cons = remember(app.consJson) { AppRadarRepository.decodeStringList(app.consJson) }
    val similar = remember(allApps, app) {
        allApps.filter { it.id != app.id && (it.category == app.category || it.isOfflineCapable == app.isOfflineCapable) }.take(6)
    }

    var myRating by remember { mutableIntStateOf(5) }
    var myComment by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // Top header bar
        item(key = "top") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                }
                Row {
                    IconButton(onClick = onToggleSave) {
                        Icon(
                            if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save App",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Check out ${app.name} (${app.version}) on TechKadak App Radar: ${app.githubUrl}")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share ${app.name}"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share")
                    }
                }
            }
        }

        // Identity & Action Hero
        item(key = "identity") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconImage(app.iconUrl, app.name, sizeDp = 76)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                        Text("by ${app.developer}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SourceBadge(app.sourceType)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    app.license,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                // Action Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if ((liveRelease?.apkUrl ?: app.apkDownloadUrl).isNotBlank()) {
                                onDownload(app)
                            } else {
                                val target = app.fdroidUrl.ifBlank { app.officialWebsite.ifBlank { app.githubUrl } }
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if ((liveRelease?.apkUrl ?: app.apkDownloadUrl).isNotBlank()) "Download Verified APK"
                            else "Open Official Source",
                            fontWeight = FontWeight.Black
                        )
                    }
                    OutlinedButton(
                        onClick = { onCheckLiveGitHub(app) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = "Live GitHub Check")
                    }
                }

                if (liveRelease != null) {
                    Spacer(Modifier.height(8.dp))
                    RadarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Live GitHub Release Verified: ${liveRelease.tagName}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            if (liveRelease.apkName.isNotBlank()) {
                                Text("APK Asset: ${liveRelease.apkName} (${AppRadarRepository.formatBytes(liveRelease.apkSizeBytes)})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Key Metadata Grid
                Spacer(Modifier.height(12.dp))
                RadarCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetaStat("Version", (liveRelease?.tagName ?: app.version).take(14))
                        MetaStat("Size", AppRadarRepository.formatBytes(liveRelease?.apkSizeBytes ?: app.apkSizeBytes))
                        MetaStat("Min OS", "Android ${AppRadarRepository.sdkToAndroidVersion(app.minAndroidSdk)}+")
                        MetaStat("GitHub", "★ ${app.githubStars}")
                    }
                }
            }
        }

        // Screenshots Carousel
        if (screenshots.isNotEmpty()) {
            item(key = "shots") {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Official Preview & Repository Card")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(screenshots) { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = "${app.name} preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(290.dp)
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
            }
        }

        // Description & Dates
        item(key = "desc") {
            Spacer(Modifier.height(14.dp))
            SectionHeader("About ${app.name}")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(app.description, style = MaterialTheme.typography.bodyMedium)
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text("Package: ${app.packageName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Released: ${app.releaseDate}  •  Last Updated: ${app.updatedAt}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (app.githubUrl.isNotBlank()) {
                            AssistChip(
                                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.githubUrl))) },
                                label = { Text("GitHub Repo") },
                                leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        if (app.officialWebsite.isNotBlank()) {
                            AssistChip(
                                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.officialWebsite))) },
                                label = { Text("Official Site") },
                                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        if (app.fdroidUrl.isNotBlank()) {
                            AssistChip(
                                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.fdroidUrl))) },
                                label = { Text("F-Droid") },
                                leadingIcon = { Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Features, Pros & Cons
        item(key = "features_pros_cons") {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Features, Pros & Honest Cons")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (features.isNotEmpty()) {
                        Text("Key Features", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        features.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (pros.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Pros", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        pros.forEach { Text("✓ $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (cons.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Honest Limitations", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                        cons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }

        // Permissions & Changelog
        item(key = "perms_changelog") {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Permissions & Release Changelog")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Declared Android Permissions", style = MaterialTheme.typography.titleSmall)
                    if (permissions.isEmpty()) {
                        Text("No special permissions listed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        permissions.forEach { p ->
                            Text("• android.permission.$p", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text("Changelog (${liveRelease?.tagName ?: app.version})", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = (liveRelease?.body ?: app.changelog).ifBlank { "No changelog published for this release." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Ratings & Reviews Section (100% honest — zero fabricated reviews!)
        item(key = "reviews_section") {
            Spacer(Modifier.height(14.dp))
            val visibleReviews = reviews.filter { !it.reported }
            SectionHeader(
                "Ratings & Community Reviews",
                if (visibleReviews.isEmpty()) "0 community reviews yet — be the first!" else "${"%.1f".format(app.averageRating)} ★ across ${visibleReviews.size} verified reviews"
            )

            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Rating distribution bars
                    for (star in 5 downTo 1) {
                        val cnt = visibleReviews.count { it.rating == star }
                        val frac = if (visibleReviews.isEmpty()) 0f else cnt.toFloat() / visibleReviews.size
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("$star★", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(22.dp))
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                            Text("$cnt", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(20.dp))
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text("Write or Update Your Review", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 1..5) {
                            IconButton(onClick = { myRating = s }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    if (s <= myRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$s stars",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = myComment,
                        onValueChange = { myComment = it },
                        placeholder = { Text("Share your real experience on Android...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = {
                            onSubmitReview(myRating, myComment)
                            myComment = ""
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Post Review", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(reviews.filter { !it.reported }, key = { it.id }) { rev ->
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rev.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${"★".repeat(rev.rating)}  ${rev.updatedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onMarkHelpful(rev.id) }) {
                            Text("Helpful (${rev.helpfulCount})", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onReportReview(rev.id, "Reported by user") }) {
                            Text("Report", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Similar Apps
        if (similar.isNotEmpty()) {
            item(key = "similar") {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Similar Verified Apps")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(similar, key = { it.id }) { sim ->
                        AppHorizontalCard(app = sim, onOpen = { onOpenSimilar(sim.id) }, onAction = { onDownload(sim) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
