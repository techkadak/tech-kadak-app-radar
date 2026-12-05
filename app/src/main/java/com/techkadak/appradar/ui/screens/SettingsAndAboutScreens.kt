package com.techkadak.appradar.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.techkadak.appradar.ui.components.RadarCard
import com.techkadak.appradar.ui.components.SectionHeader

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
    onCheckAppUpdates: () -> Unit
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

        // 5. Backend Server URL & Admin Login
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
                        OutlinedButton(onClick = onCheckAppUpdates, shape = RoundedCornerShape(999.dp)) {
                            Text("Check TechKadak Updates")
                        }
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
