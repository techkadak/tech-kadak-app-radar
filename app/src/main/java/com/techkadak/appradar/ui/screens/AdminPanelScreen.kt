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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.*
import com.techkadak.appradar.ui.components.RadarCard
import com.techkadak.appradar.ui.components.SectionHeader

@Composable
fun AdminPanelScreen(
    session: AdminSession,
    backendUrl: String,
    metrics: AdminMetrics?,
    apps: List<AppEntry>,
    aiConfig: AdminAiConfig,
    reports: List<ModerationReportItem>,
    busy: Boolean,
    onBack: () -> Unit,
    onLogin: (String, String, String) -> Unit,
    onLogout: () -> Unit,
    onRefresh: () -> Unit,
    onSaveApp: (Map<String, Any>) -> Unit,
    onDeleteApp: (String) -> Unit,
    onPublishDaily10: (String, String, List<String>) -> Unit,
    onFetchAiModels: (String, String, String) -> Unit,
    onTestAi: (String, String, String, String) -> Unit,
    onSaveAiConfig: (AdminAiConfig, String) -> Unit,
    onModerate: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var totp by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
                Text("TechKadak Admin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            }
            if (session.isAuthenticated) {
                Row {
                    IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, contentDescription = "Refresh") }
                    IconButton(onClick = onLogout) { Icon(Icons.Rounded.Logout, contentDescription = "Logout") }
                }
            }
        }

        if (!session.isAuthenticated) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    RadarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Protected Backend Admin Login", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                            }
                            Text(
                                "Credentials are NEVER hardcoded in the APK. Authentication runs against your TechKadak backend with scrypt password hashing, rate limiting, JWT sessions, and optional TOTP 2FA.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Active Backend: ${backendUrl.ifBlank { "Not configured (set in Settings)" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Admin Email") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Admin Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = totp,
                                onValueChange = { totp = it },
                                label = { Text("2FA TOTP Code (if enabled on backend)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onLogin(email, password, totp) },
                                enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(if (busy) "Authenticating..." else "Sign In Securely", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
            return
        }

        LaunchedEffect(session.token) { onRefresh() }

        val tabs = listOf("Metrics", "Apps & Daily 10", "AI Config", "Moderation")
        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label) })
            }
        }

        when (activeTab) {
            0 -> AdminMetricsTab(metrics, session)
            1 -> AdminAppsTab(apps, busy, onSaveApp, onDeleteApp, onPublishDaily10)
            2 -> AdminAiConfigTab(aiConfig, busy, onFetchAiModels, onTestAi, onSaveAiConfig)
            3 -> AdminModerationTab(reports, onModerate)
        }
    }
}

@Composable
private fun AdminMetricsTab(metrics: AdminMetrics?, session: AdminSession) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Signed in: ${session.email} (${session.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Backend Health: ${metrics?.backendStatus ?: "loading..."} • DB: ${metrics?.databaseDriver ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        val rows = listOf(
            "Registered Users" to (metrics?.registeredUsers ?: 0),
            "Daily Active Users" to (metrics?.dailyActiveUsers ?: 0),
            "Catalog Apps" to (metrics?.catalogApps ?: 0),
            "Published Today" to (metrics?.publishedToday ?: 0),
            "App Page Views" to (metrics?.appPageViews ?: 0),
            "Download Requests" to (metrics?.downloadRequests ?: 0),
            "Community Reviews" to (metrics?.reviewCount ?: 0),
            "AI Requests" to (metrics?.aiRequests ?: 0)
        )
        items(rows) { (label, value) ->
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun AdminAppsTab(
    apps: List<AppEntry>,
    busy: Boolean,
    onSaveApp: (Map<String, Any>) -> Unit,
    onDeleteApp: (String) -> Unit,
    onPublishDaily10: (String, String, List<String>) -> Unit
) {
    var appId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var pkg by remember { mutableStateOf("") }
    var dev by remember { mutableStateOf("") }
    var repo by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Open Source") }
    var desc by remember { mutableStateOf("") }
    var apkUrl by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("1.0.0") }
    var featured by remember { mutableStateOf(false) }

    var dailyDate by remember { mutableStateOf("2026-12-05") }
    var dailyTitle by remember { mutableStateOf("Daily 10 — Curated Drop") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add or Update Catalog App", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = appId, onValueChange = { appId = it }, label = { Text("Slug ID (e.g. my-app)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("App Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text("Package Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dev, onValueChange = { dev = it }, label = { Text("Developer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = repo, onValueChange = { repo = it }, label = { Text("GitHub Repo (owner/repo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("Version") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = apkUrl, onValueChange = { apkUrl = it }, label = { Text("Official HTTPS APK URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = featured, onCheckedChange = { featured = it })
                        Text("Feature on Home Dashboard")
                    }
                    Button(
                        onClick = {
                            onSaveApp(
                                mapOf(
                                    "id" to appId.trim(),
                                    "name" to name.trim(),
                                    "packageName" to pkg.trim(),
                                    "developer" to dev.trim(),
                                    "repoFullName" to repo.trim(),
                                    "category" to cat.trim(),
                                    "version" to version.trim(),
                                    "apkDownloadUrl" to apkUrl.trim(),
                                    "shortDescription" to desc.trim().take(140),
                                    "description" to desc.trim(),
                                    "sourceType" to if (repo.contains("/")) "GitHub" else "Official Website",
                                    "isFeatured" to featured
                                )
                            )
                        },
                        enabled = !busy && appId.isNotBlank() && name.isNotBlank(),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Save App to Backend") }
                }
            }
        }

        item {
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish Daily 10 Collection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = dailyDate, onValueChange = { dailyDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dailyTitle, onValueChange = { dailyTitle = it }, label = { Text("Collection Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onPublishDaily10(dailyDate, dailyTitle, apps.take(10).map { it.id }) },
                        enabled = !busy && apps.size >= 10,
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Publish Top 10 for $dailyDate") }
                }
            }
        }

        item { SectionHeader("Catalog Entries (${apps.size})") }
        items(apps, key = { it.id }) { app ->
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${app.version} • ${app.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteApp(app.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAiConfigTab(
    config: AdminAiConfig,
    busy: Boolean,
    onFetchModels: (String, String, String) -> Unit,
    onTest: (String, String, String, String) -> Unit,
    onSave: (AdminAiConfig, String) -> Unit
) {
    var enabled by remember(config) { mutableStateOf(config.enabled) }
    var providerName by remember(config) { mutableStateOf(config.providerName) }
    var providerType by remember(config) { mutableStateOf(config.providerType) }
    var baseUrl by remember(config) { mutableStateOf(config.baseUrl) }
    var apiKey by remember { mutableStateOf("") }
    var modelName by remember(config) { mutableStateOf(config.modelName) }
    var temperature by remember(config) { mutableFloatStateOf(config.temperature) }
    var maxTokens by remember(config) { mutableStateOf(config.maxTokens.toString()) }
    var systemPrompt by remember(config) { mutableStateOf(config.systemPrompt) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Backend AI Proxy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Text(
                        "Status: ${config.connectionStatus} • Stored Key: ${if (config.hasApiKey) "Encrypted on backend ✓" else "Not set"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = providerType == "openai_compatible",
                            onClick = {
                                providerType = "openai_compatible"
                                if (baseUrl.contains("googleapis")) baseUrl = "https://api.openai.com/v1"
                            },
                            label = { Text("OpenAI-Compatible") }
                        )
                        FilterChip(
                            selected = providerType == "gemini",
                            onClick = {
                                providerType = "gemini"
                                baseUrl = "https://generativelanguage.googleapis.com/v1beta"
                            },
                            label = { Text("Google Gemini") }
                        )
                    }
                    OutlinedTextField(value = providerName, onValueChange = { providerName = it }, label = { Text("Provider Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("API Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key (encrypted on backend, never saved in APK)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onFetchModels(providerType, baseUrl, apiKey) },
                            enabled = !busy
                        ) { Text("Fetch Models") }
                        OutlinedButton(
                            onClick = { onTest(providerType, baseUrl, modelName, apiKey) },
                            enabled = !busy
                        ) { Text("Test Connection") }
                    }
                    if (config.availableModels.isNotEmpty()) {
                        Text("Discovered Models (tap to select):", style = MaterialTheme.typography.labelMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            config.availableModels.take(8).forEach { m ->
                                FilterChip(selected = modelName == m, onClick = { modelName = m }, label = { Text(m) })
                            }
                        }
                    }
                    OutlinedTextField(value = modelName, onValueChange = { modelName = it }, label = { Text("Model Name (select or type manually)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Temperature: ${"%.2f".format(temperature)}", style = MaterialTheme.typography.labelMedium)
                    Slider(value = temperature, onValueChange = { temperature = it }, valueRange = 0f..1.2f)
                    OutlinedTextField(value = maxTokens, onValueChange = { maxTokens = it }, label = { Text("Max Output Tokens") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = systemPrompt, onValueChange = { systemPrompt = it }, label = { Text("System Prompt Instructions") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSave(
                                config.copy(
                                    enabled = enabled,
                                    providerName = providerName.trim(),
                                    providerType = providerType,
                                    baseUrl = baseUrl.trim(),
                                    modelName = modelName.trim(),
                                    temperature = temperature,
                                    maxTokens = maxTokens.toIntOrNull() ?: 700,
                                    systemPrompt = systemPrompt.trim()
                                ),
                                apiKey
                            )
                            apiKey = ""
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Encrypt & Save AI Config on Backend", fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}

@Composable
private fun AdminModerationTab(
    reports: List<ModerationReportItem>,
    onModerate: (String, String) -> Unit
) {
    if (reports.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No open moderation reports.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(reports, key = { it.id }) { rep ->
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${rep.targetType.uppercase()} • ${rep.targetId}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Reason: ${rep.reason} • Status: ${rep.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onModerate(rep.id, "hide_content") }) { Text("Hide Content") }
                        OutlinedButton(onClick = { onModerate(rep.id, "suspend_user") }) { Text("Suspend User") }
                        TextButton(onClick = { onModerate(rep.id, "dismiss") }) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}
