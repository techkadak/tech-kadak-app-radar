package com.techkadak.appradar.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.UUID

/**
 * Chrome-style in-app browser: tabs, omnibox, bookmarks, history,
 * incognito mode, and a speed-dial home page.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen() {
    val context = LocalContext.current

    data class BrowserTab(val id: String, val title: String, val url: String, val incognito: Boolean)

    var tabs by remember { mutableStateOf(listOf(BrowserTab(UUID.randomUUID().toString(), "Start", "about:blank", false))) }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    var inputUrl by remember { mutableStateOf("") }
    var bookmarks by remember { mutableStateOf(listOf("github.com", "google.com", "youtube.com", "fdroid.org")) }
    var history by remember { mutableStateOf(listOf<String>()) }
    var incognito by remember { mutableStateOf(false) }
    var showTabs by remember { mutableStateOf(false) }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val webViewState = remember { mutableStateOf<WebView?>(null) }

    fun openUrl(raw: String) {
        var url = raw.trim()
        if (url.isBlank()) return
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = if (url.contains(".")) "https://$url" else "https://www.google.com/search?q=${url.replace(" ", "+")}"
        }
        if (url == "about:blank") return
        val tab = BrowserTab(UUID.randomUUID().toString(), url.removePrefix("https://").removePrefix("http://").take(24), url, incognito)
        tabs = tabs + tab
        activeTabId = tab.id
        inputUrl = url
        history = (listOf(url) + history).distinct().take(30)
        webViewState.value?.loadUrl(url)
    }

    fun updateActiveTab(url: String, title: String) {
        tabs = tabs.map { if (it.id == activeTabId) it.copy(url = url, title = title.ifBlank { url.removePrefix("https://").removePrefix("http://").take(24) }) else it }
        inputUrl = url
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Omnibox + actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = inputUrl,
                onValueChange = { inputUrl = it },
                placeholder = { Text("Search or enter address") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (inputUrl.isNotBlank()) {
                        IconButton(onClick = { inputUrl = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Go),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { openUrl(inputUrl) })
            )
            IconButton(onClick = { openUrl(inputUrl) }) {
                Icon(Icons.Rounded.ArrowForward, contentDescription = "Go")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(onClick = { showTabs = !showTabs }) { Text("Tabs (${tabs.size})") }
            TextButton(onClick = { incognito = !incognito }) {
                Text(if (incognito) "Incognito ON" else "Incognito")
            }
            TextButton(onClick = { openUrl("https://www.google.com") }) { Text("Google") }
            TextButton(onClick = { openUrl("https://github.com") }) { Text("GitHub") }
            TextButton(onClick = { openUrl("https://www.youtube.com") }) { Text("YouTube") }
        }

        if (showTabs) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(8.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (tab.id == activeTabId) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent)
                            .clickable {
                                activeTabId = tab.id
                                showTabs = false
                                webViewState.value?.loadUrl(tab.url)
                                inputUrl = tab.url
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (tab.incognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (tab.incognito) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tab.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        if (tab.id == activeTabId) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            tabs = tabs.filterNot { it.id == tab.id }
                            if (activeTabId == tab.id) {
                                val next = tabs.firstOrNull() ?: BrowserTab(UUID.randomUUID().toString(), "Start", "about:blank", false)
                                activeTabId = next.id
                                webViewState.value?.loadUrl(next.url)
                                inputUrl = next.url
                            }
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close tab", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (activeTab.url == "about:blank") {
            // Speed dial home
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Quick Links", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                }
                item {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(bookmarks) { bm ->
                            Surface(
                                onClick = { openUrl("https://$bm") },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(bm, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Recent History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(history.take(12)) { h ->
                    Text(
                        h,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openUrl(h) }
                            .padding(vertical = 6.dp)
                    )
                }
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                return false
                            }
                            override fun onPageFinished(view: WebView?, url: String?) {
                                url?.let { updateActiveTab(it, view?.title ?: "") }
                            }
                        }
                        webChromeClient = WebChromeClient()
                        webViewState.value = this
                        loadUrl(activeTab.url)
                    }
                },
                update = { view ->
                    if (view.url != activeTab.url && activeTab.url != "about:blank") {
                        view.loadUrl(activeTab.url)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
