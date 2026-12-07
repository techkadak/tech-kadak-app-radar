package com.techkadak.appradar.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.BuildConfig
import com.techkadak.appradar.data.model.*
import com.techkadak.appradar.data.update.AppUpdateState
import com.techkadak.appradar.data.ai.AiProviderConfig
import com.techkadak.appradar.data.ai.AiTestResult
import com.techkadak.appradar.data.local.PreferencesStore
import com.techkadak.appradar.ui.components.RadarCard
import com.techkadak.appradar.ui.components.SectionHeader
import com.techkadak.appradar.ui.components.DownloadAnimation
import com.techkadak.appradar.ui.components.DownloadAnimationType
import java.util.UUID

@Composable
fun SettingsScreen(
    themeConfig: ThemeConfig,
    notificationPrefs: NotificationPrefs,
    privacyPrefs: PrivacyPrefs,
    userProfile: UserProfile,
    backendUrl: String,
    firebaseEnabled: Boolean,
    onBack: () -> Unit,
    onSaveTheme: (ThemeConfig) -> Unit,
    onSaveNotifs: (NotificationPrefs) -> Unit,
    onSavePrivacy: (PrivacyPrefs) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onSignInEmail: (String, String) -> Unit,
    onRegisterEmail: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAllData: () -> Unit,
    onOpenAdmin: () -> Unit,
    onCheckAppUpdates: () -> Unit,
    updateState: AppUpdateState,
    onDownloadUpdate: () -> Unit,
    aiProviders: List<AiProviderConfig>,
    defaultAiProviderId: String,
    aiProviderTest: AiTestResult?,
    onSaveAiProvider: (AiProviderConfig, String) -> Unit,
    onDeleteAiProvider: (String) -> Unit,
    onSetDefaultAiProvider: (String) -> Unit,
    onTestAiProvider: (AiProviderConfig, String) -> Unit,
    performancePrefs: PreferencesStore.PerformancePrefs,
    onSavePerformance: (PreferencesStore.PerformancePrefs) -> Unit,
    downloadAnimationId: String,
    onSelectDownloadAnimation: (String) -> Unit,
    videoBg: PreferencesStore.VideoBgConfig,
    onSaveVideoBg: (PreferencesStore.VideoBgConfig) -> Unit,
    onOpenCleaner: () -> Unit
) {
    val context = LocalContext.current
    var apiUrlDraft by remember(backendUrl) { mutableStateOf(backendUrl) }
    var showLoginDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showLoginDialog) {
        AccountLoginDialog(
            firebaseEnabled = firebaseEnabled,
            onDismiss = { showLoginDialog = false },
            onSignIn = { e, p ->
                onSignInEmail(e, p)
                showLoginDialog = false
            },
            onRegister = { n, e, p ->
                onRegisterEmail(n, e, p)
                showLoginDialog = false
            }
        )
    }

    if (showPrivacyPolicy) {
        InfoModalDialog(
            title = "Privacy Policy — TechKadak",
            body = """TechKadak collects only the minimum information required for features you explicitly use.

• Guest Mode works without registration.
• We NEVER secretly scan or upload your installed apps list, private files, or browsing history.
• Installed version comparison happens 100% locally on your device.
• Optional analytics is OFF by default and can be toggled here anytime.
• You can delete all local & account data immediately from Privacy Controls.""".trimIndent(),
            onDismiss = { showPrivacyPolicy = false }
        )
    }

    if (showTerms) {
        InfoModalDialog(
            title = "Terms of Use — TechKadak",
            body = """TechKadak – App Radar indexes verified official and open-source Android releases from GitHub, F-Droid, and official developer websites.

• We never distribute pirated, cracked, or modified APKs.
• All installations require explicit confirmation via Android's official system installer.
• Third-party applications remain subject to their respective open-source or developer licenses.""".trimIndent(),
            onDismiss = { showTerms = false }
        )
    }

    if (showLicenses) {
        InfoModalDialog(
            title = "Open-Source Licenses",
            body = """TechKadak App Radar is built with open-source libraries including:
• Jetpack Compose, Material 3, Room, DataStore, WorkManager (Apache 2.0)
• Retrofit & OkHttp by Square (Apache 2.0)
• Coil Image Loader (Apache 2.0)
• Lottie Android by Airbnb (Apache 2.0)
• Kotlin Coroutines (Apache 2.0)

Full project license: MIT.""".trimIndent(),
            onDismiss = { showLicenses = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account & Local Data?") },
            text = { Text("This clears your saved apps, search history, download history, local reviews, and signs out/deletes your account session.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllData()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
                Text("Settings & Customization", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            }
        }

        // 1. Theme Selector (All 7 Themes + Custom Theme Studio)
        item {
            SectionHeader("Theme Engine (7 Presets + Custom Studio)", "Saved locally in DataStore")
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreset.entries.forEach { preset ->
                    val selected = themeConfig.preset == preset
                    RadarCard(onClick = { onSaveTheme(themeConfig.copy(preset = preset)) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RadioButton(selected = selected, onClick = { onSaveTheme(themeConfig.copy(preset = preset)) })
                        }
                    }
                }
            }
        }

        // Custom Theme Studio controls
        if (themeConfig.preset == ThemePreset.CUSTOM) {
            item {
                Spacer(Modifier.height(10.dp))
                RadarCard(modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Custom Theme Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)

                        Text("Primary Accent Colour", style = MaterialTheme.typography.labelLarge)
                        val accents = listOf(0xFF7CFF00L, 0xFF00E5FFL, 0xFFFF3D71L, 0xFFFFB300L, 0xFFB388FFL, 0xFF00E676L)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(accents) { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            if (themeConfig.customAccentHex == hex) 3.dp else 1.dp,
                                            Color.White,
                                            CircleShape
                                        )
                                        .clickable { onSaveTheme(themeConfig.copy(customAccentHex = hex)) }
                                )
                            }
                        }

                        Text("Background Tone", style = MaterialTheme.typography.labelLarge)
                        val bgs = listOf(0xFF000000L, 0xFF060806L, 0xFF0A0E17L, 0xFF120B1AL, 0xFF121212L)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(bgs) { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            if (themeConfig.customBackgroundHex == hex) 3.dp else 1.dp,
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                        .clickable { onSaveTheme(themeConfig.copy(customBackgroundHex = hex)) }
                                )
                            }
                        }

                        Text("Card Style", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CardStyle.entries) { st ->
                                FilterChip(
                                    selected = themeConfig.customCardStyle == st,
                                    onClick = { onSaveTheme(themeConfig.copy(customCardStyle = st)) },
                                    label = { Text(st.label) }
                                )
                            }
                        }

                        Text("Corner Roundness: ${themeConfig.cornerRadiusDp}dp", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = themeConfig.cornerRadiusDp.toFloat(),
                            onValueChange = { onSaveTheme(themeConfig.copy(cornerRadiusDp = it.toInt())) },
                            valueRange = 6f..28f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                            Switch(
                                checked = themeConfig.customDarkMode,
                                onCheckedChange = { onSaveTheme(themeConfig.copy(customDarkMode = it)) }
                            )
                        }
                    }
                }
            }
        }

        // 2. Optional User Account
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Account (Optional)", "Full discovery works in Guest Mode")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (userProfile.isSignedIn) "${userProfile.displayName} (${userProfile.email})" else "Guest Mode Active",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (firebaseEnabled) "Firebase Spark Auth active for optional cloud-synced reviews." else "Running offline Guest Mode (Firebase activates automatically when google-services.json is configured).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!userProfile.isSignedIn) {
                            Button(onClick = { showLoginDialog = true }, shape = RoundedCornerShape(999.dp)) {
                                Text("Sign In / Register")
                            }
                        } else {
                            OutlinedButton(onClick = onSignOut, shape = RoundedCornerShape(999.dp)) {
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }

        // 3. Notification Preferences (All 6 categories)
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Notifications", "Granular per-category opt-in controls")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    ToggleRow("Daily 10 Apps Drop", notificationPrefs.daily10Enabled) {
                        onSaveNotifs(notificationPrefs.copy(daily10Enabled = it))
                    }
                    ToggleRow("New GitHub Releases", notificationPrefs.newReleasesEnabled) {
                        onSaveNotifs(notificationPrefs.copy(newReleasesEnabled = it))
                    }
                    ToggleRow("Important Catalog Updates", notificationPrefs.catalogUpdatesEnabled) {
                        onSaveNotifs(notificationPrefs.copy(catalogUpdatesEnabled = it))
                    }
                    ToggleRow("Saved App Updates", notificationPrefs.savedAppUpdatesEnabled) {
                        onSaveNotifs(notificationPrefs.copy(savedAppUpdatesEnabled = it))
                    }
                    ToggleRow("AI Recommendations", notificationPrefs.aiRecsEnabled) {
                        onSaveNotifs(notificationPrefs.copy(aiRecsEnabled = it))
                    }
                    ToggleRow("Featured Apps", notificationPrefs.featuredAppsEnabled) {
                        onSaveNotifs(notificationPrefs.copy(featuredAppsEnabled = it))
                    }
                }
            }
        }

        // 4. Privacy & Analytics Controls
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Privacy & Data Controls", "Zero secret data collection")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow("Anonymous Usage Analytics (Opt-in)", privacyPrefs.analyticsOptIn) {
                        onSavePrivacy(privacyPrefs.copy(analyticsOptIn = it))
                    }
                    ToggleRow("Crash Diagnostics", privacyPrefs.crashReportsOptIn) {
                        onSavePrivacy(privacyPrefs.copy(crashReportsOptIn = it))
                    }
                    ToggleRow("Local Personalized Recommendations", privacyPrefs.personalizeFromHistory) {
                        onSavePrivacy(privacyPrefs.copy(personalizeFromHistory = it))
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete My Account & Local Data")
                    }
                }
            }
        }

        // 4c. Live Video Background
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Live Video Background", "Set a gallery video behind the app")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                        uri?.let { onSaveVideoBg(videoBg.copy(uri = it.toString(), enabled = true)) }
                    }
                    ToggleRow("Enable video background", videoBg.enabled) {
                        onSaveVideoBg(videoBg.copy(enabled = it))
                    }
                    if (videoBg.enabled) {
                        Button(
                            onClick = { videoPicker.launch("video/*") },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (videoBg.uri.isBlank()) "Choose Video from Gallery" else "Change Video")
                        }
                        if (videoBg.uri.isNotBlank()) {
                            Text(
                                "Selected: ${videoBg.uri.substringAfterLast('/').take(30)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Dim level: ${(videoBg.dim * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = videoBg.dim,
                            onValueChange = { onSaveVideoBg(videoBg.copy(dim = it)) },
                            valueRange = 0.1f..0.95f
                        )
                    } else {
                        Text(
                            "Enable to place a video behind the app (like a live wallpaper). Video runs only while the app is open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4b. AI Settings — Custom AI Provider Manager
        item {
            Spacer(Modifier.height(14.dp))
            AiSettingsSection(
                providers = aiProviders,
                defaultId = defaultAiProviderId,
                testResult = aiProviderTest,
                onSave = onSaveAiProvider,
                onDelete = onDeleteAiProvider,
                onSetDefault = onSetDefaultAiProvider,
                onTest = onTestAiProvider
            )
        }

        // 4c. Performance & Mini-Games
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Performance & Mini-Games", "Tune animations, downloads & game settings")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToggleRow("Download Mini-Games", performancePrefs.gamesEnabled) {
                        onSavePerformance(performancePrefs.copy(gamesEnabled = it))
                    }
                    ToggleRow("Game Sound", performancePrefs.gameSound) {
                        onSavePerformance(performancePrefs.copy(gameSound = it))
                    }
                    ToggleRow("Reduced Motion (disable heavy animations)", performancePrefs.reducedMotion) {
                        onSavePerformance(performancePrefs.copy(reducedMotion = it))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Animation quality", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        listOf("low", "medium", "high").forEach { q ->
                            FilterChip(
                                selected = performancePrefs.animationQuality == q,
                                onClick = { onSavePerformance(performancePrefs.copy(animationQuality = q)) },
                                label = { Text(q.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Max concurrent downloads", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        listOf(1, 2, 3).forEach { n ->
                            FilterChip(
                                selected = performancePrefs.maxConcurrentDownloads == n,
                                onClick = { onSavePerformance(performancePrefs.copy(maxConcurrentDownloads = n)) },
                                label = { Text("$n") }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onOpenCleaner,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Storage Cleaner")
                    }
                }
            }
        }

        // 4d. Download Animation Selector (live preview)
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Download Animation", "Pick how downloads animate in the app")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(DownloadAnimationType.entries) { anim ->
                    val selected = downloadAnimationId == anim.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                            .clickable { onSelectDownloadAnimation(anim.id) }
                            .padding(12.dp)
                    ) {
                        DownloadAnimation(
                            type = anim,
                            progress = 0.6f,
                            preview = true,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(anim.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Backend & Admin Console", "Connect your self-hosted or free-tier API")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = apiUrlDraft,
                        onValueChange = { apiUrlDraft = it },
                        label = { Text("Backend Server URL (optional)") },
                        placeholder = { Text("https://your-appradar-api.onrender.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSaveBackendUrl(apiUrlDraft) }, shape = RoundedCornerShape(999.dp)) {
                            Text("Save & Sync")
                        }
                        FilledTonalButton(onClick = onOpenAdmin, shape = RoundedCornerShape(999.dp)) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Admin Login")
                        }
                    }
                }
            }
        }

        // 5b. In-App Update Center
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("App Updates", "Check & install new TechKadak builds")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Current: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AssistChip(
                            onClick = onCheckAppUpdates,
                            enabled = updateState !is AppUpdateState.Checking,
                            label = {
                                Text(
                                    when (updateState) {
                                        is AppUpdateState.Checking -> "Checking…"
                                        is AppUpdateState.Available -> "Check Again"
                                        is AppUpdateState.UpToDate -> "Check Again"
                                        is AppUpdateState.Error -> "Retry"
                                        else -> "Check for Updates"
                                    }
                                )
                            }
                        )
                    }

                    when (updateState) {
                        is AppUpdateState.Idle -> {
                            Text(
                                "Tap Check for Updates to see if a new TechKadak build is published on GitHub.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        is AppUpdateState.Checking -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Checking GitHub for the latest release…", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        is AppUpdateState.Available -> {
                            Text(
                                "Update v${updateState.latestVersion} is available!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (updateState.apkSizeBytes > 0) {
                                Text(
                                    "APK size: ${"%.1f".format(updateState.apkSizeBytes / 1024f / 1024f)} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val notes = updateState.releaseNotes
                            if (notes.isNotBlank()) {
                                Text(
                                    notes.lineSequence().take(5).joinToString("\n").take(220),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = onDownloadUpdate,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download & Install")
                            }
                        }

                        is AppUpdateState.UpToDate -> {
                            Text(
                                "You're on the latest version. 🎉",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        is AppUpdateState.Downloading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LinearProgressIndicator(
                                    progress = { updateState.progress },
                                    modifier = Modifier.weight(1f).height(6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "${(updateState.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                "Downloading update…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        is AppUpdateState.ReadyToInstall -> {
                            Text(
                                "The Android installer has been opened — tap Install / Update there to finish.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        is AppUpdateState.Error -> {
                            Text(
                                updateState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // 5.5 Developer Credits
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("Developer", "The mind behind TechKadak")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "R",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Rohit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                            Text("Founder & Developer", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        """"TechKadak App Radar" ek vision se bana — Rohit ke dimaag se, jo maante hain ki technology har kisi ke liye honi chahiye — easy, accessible aur beautiful.

Rohit ek passionate Android app developer aur tech enthusiast hain. Unka maanna hai ki ek achha app sirf code nahi hota — woh ek experience hota hai, ek silsila. TechKadak unka dream project hai: ek aisa app store jo verified, open-source aur community-first ho — jahan har app bharose ke saath mile.

Jab woh code nahi likh rahe hote, toh ya toh naye Android tools explore kar rahe hote hain, ya YouTube pe tech videos bana rahe hote hain, ya ek naye Indian tech innovator banne ki soch mein khoye rehte hain.

TechKadak — Rohit ka gift sab un logon ke liye jo bharose ke saath technology explore karna chahte hain. ⚡""".trimIndent(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6. About TECH KADAK
        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader("About TechKadak", "v${BuildConfig.VERSION_NAME} • APP RADAR")
            RadarCard(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TechKadak — App Radar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\nBuilt for the TechKadak Android community — discover verified open-source & utility apps safely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/techkadak/"))) },
                            label = { Text("Instagram") }
                        )
                        AssistChip(
                            onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com/@aakuop"))) },
                            label = { Text("YouTube") }
                        )
                        AssistChip(
                            onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}"))) },
                            label = { Text("GitHub") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showPrivacyPolicy = true }) { Text("Privacy Policy") }
                        TextButton(onClick = { showTerms = true }) { Text("Terms") }
                        TextButton(onClick = { showLicenses = true }) { Text("Licenses") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/issues")))
                        }) {
                            Text("Send Feedback")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AccountLoginDialog(
    firebaseEnabled: Boolean,
    onDismiss: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isRegister) "Create TechKadak Account" else "Sign In to TechKadak") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!firebaseEnabled) {
                    Text(
                        "Firebase is not bundled in this build. You can still use every discovery feature in Guest Mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (isRegister) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                TextButton(onClick = { isRegister = !isRegister }) {
                    Text(if (isRegister) "Already have an account? Sign In" else "New here? Create Account")
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (isRegister) onRegister(name, email, password) else onSignIn(email, password) }) {
                Text(if (isRegister) "Register" else "Sign In")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Continue as Guest") }
        }
    )
}

@Composable
private fun InfoModalDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(body, style = MaterialTheme.typography.bodySmall) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun AiSettingsSection(
    providers: List<AiProviderConfig>,
    defaultId: String,
    testResult: AiTestResult?,
    onSave: (AiProviderConfig, String) -> Unit,
    onDelete: (String) -> Unit,
    onSetDefault: (String) -> Unit,
    onTest: (AiProviderConfig, String) -> Unit
) {
    var editing by remember { mutableStateOf<AiProviderConfig?>(null) }
    var adding by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("AI Settings", "Custom AI provider manager")
        if (providers.isEmpty()) {
            Text(
                "No custom AI providers yet. Add an OpenAI-compatible or Gemini endpoint — your API key is encrypted on-device and never shown again after saving.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else {
            providers.forEach { p ->
                RadarCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = p.id == defaultId, onClick = { onSetDefault(p.id) })
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${p.type.replaceFirstChar { it.uppercase() }} • ${p.model.ifBlank { "model not set" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editing = p }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { onDelete(p.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onTest(p, "") },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.WifiTethering, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Test Connection")
                            }
                            if (p.id == defaultId) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        "DEFAULT",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (testResult != null) {
            Text(
                text = if (testResult.ok) "✔ ${testResult.message}" else "✘ ${testResult.message}",
                color = if (testResult.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        Button(
            onClick = { adding = true },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Provider")
        }
    }

    if (adding) {
        AiProviderFormDialog(
            initial = null,
            onDismiss = { adding = false },
            onSubmit = { cfg, key ->
                onSave(cfg, key)
                adding = false
            }
        )
    }
    editing?.let { existing ->
        AiProviderFormDialog(
            initial = existing,
            onDismiss = { editing = null },
            onSubmit = { cfg, key ->
                onSave(cfg, key)
                editing = null
            }
        )
    }
}

@Composable
private fun AiProviderFormDialog(
    initial: AiProviderConfig?,
    onDismiss: () -> Unit,
    onSubmit: (AiProviderConfig, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: "openai") }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: "") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var apiKey by remember { mutableStateOf("") }
    var temperature by remember { mutableFloatStateOf(initial?.temperature?.toFloat() ?: 0.7f) }
    var maxTokens by remember { mutableStateOf((initial?.maxTokens ?: 1024).toString()) }
    var timeout by remember { mutableStateOf((initial?.timeoutSec ?: 60).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add AI Provider" else "Edit AI Provider") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Provider Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("openai" to "OpenAI-compatible", "gemini" to "Gemini").forEach { (id, label) ->
                        FilterChip(selected = type == id, onClick = { type = id }, label = { Text(label) })
                    }
                }
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL (e.g. https://api.openai.com/v1)") },
                    singleLine = true
                )
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model name") }, singleLine = true)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(if (initial == null) "API Key" else "New API Key (blank = keep existing)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Text("Temperature: ${"%.2f".format(temperature)}", style = MaterialTheme.typography.labelMedium)
                Slider(value = temperature, onValueChange = { temperature = it }, valueRange = 0f..1.5f)
                OutlinedTextField(value = maxTokens, onValueChange = { maxTokens = it }, label = { Text("Max output tokens") }, singleLine = true)
                OutlinedTextField(value = timeout, onValueChange = { timeout = it }, label = { Text("Timeout (seconds)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cfg = AiProviderConfig(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        type = type,
                        baseUrl = baseUrl.trim().trimEnd('/'),
                        model = model.trim(),
                        temperature = temperature.toDouble(),
                        maxTokens = maxTokens.toIntOrNull() ?: 1024,
                        timeoutSec = timeout.toIntOrNull() ?: 60,
                        apiKeyEnc = initial?.apiKeyEnc ?: ""
                    )
                    onSubmit(cfg, apiKey)
                },
                enabled = name.isNotBlank() && baseUrl.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
