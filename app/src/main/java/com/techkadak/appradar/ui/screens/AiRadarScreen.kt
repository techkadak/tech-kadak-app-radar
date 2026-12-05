package com.techkadak.appradar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.model.AiQueryResult
import com.techkadak.appradar.data.model.AppEntry
import com.techkadak.appradar.data.repository.AppRadarRepository
import com.techkadak.appradar.ui.components.AppIconImage
import com.techkadak.appradar.ui.components.RadarCard
import com.techkadak.appradar.ui.components.SectionHeader
import com.techkadak.appradar.ui.components.SourceBadge

@Composable
fun AiRadarScreen(
    result: AiQueryResult?,
    busy: Boolean,
    onAsk: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (AppEntry) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val presets = listOf(
        "Suggest free AI apps",
        "Find open-source video editors",
        "Recommend Android customization tools",
        "Suggest offline apps",
        "Find apps suitable for older 4GB RAM Android phones",
        "Best privacy & firewall apps"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RadarCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("TechKadak AI App Radar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    }
                    Text(
                        "Ask in natural language. Recommendations are grounded strictly in verified catalog apps — never hallucinated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("What kind of Android app do you need?") },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledIconButton(
                            onClick = { onAsk(query) },
                            enabled = !busy && query.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = "Ask AI")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { p ->
                            AssistChip(
                                onClick = {
                                    query = p
                                    onAsk(p)
                                },
                                label = { Text(p) }
                            )
                        }
                    }
                }
            }
        }

        if (busy) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        if (result != null) {
            item {
                RadarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Radar Answer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (result.sourceMode == "backend_ai") "Live Backend AI" else "Verified Local Radar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(result.summary, style = MaterialTheme.typography.bodyMedium)
                        if (result.note.isNotBlank()) {
                            Text(result.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { SectionHeader("Recommended Verified Apps (${result.items.size})") }

            items(result.items, key = { it.app.id }) { item ->
                RadarCard(onClick = { onOpenApp(item.app.id) }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconImage(item.app.iconUrl, item.app.name, sizeDp = 50)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.app.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${item.app.category} • Android ${AppRadarRepository.sdkToAndroidVersion(item.app.minAndroidSdk)}+ • ${AppRadarRepository.formatBytes(item.app.apkSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SourceBadge(item.app.sourceType)
                        }
                        Text("Why it matches: ${item.reason}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onDownloadApp(item.app) }, shape = RoundedCornerShape(999.dp)) {
                                Text("Get Verified APK")
                            }
                            OutlinedButton(onClick = { onOpenApp(item.app.id) }, shape = RoundedCornerShape(999.dp)) {
                                Text("Details")
                            }
                        }
                    }
                }
            }
        }
    }
}
