package com.flipfinder.app.ui.browser

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.VehicleType
import com.flipfinder.app.domain.MarketplacePageExtractor
import kotlinx.coroutines.launch

private data class SearchTab(
    val label: String,
    val category: String,
    val query: String,
    val vehicleType: VehicleType
)

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MarketplaceBrowserScreen(
    appSettings: AppSettings,
    viewModel: FlipFinderViewModel,
    onBack: () -> Unit,
    startAutoScan: Boolean = false
) {
    val tabs = remember {
        listOf(
            SearchTab("Cars", "vehicles", "car", VehicleType.CAR),
            SearchTab("Trucks", "vehicles", "truck", VehicleType.TRUCK),
            SearchTab("Boats", "boats", "boat", VehicleType.BOAT)
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val webViewHolder = remember { mutableStateOf<WebView?>(null) }
    var isAutoScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val handler = remember { Handler(Looper.getMainLooper()) }

    val currentTab = tabs[selectedTab]
    val searchUrl = remember(selectedTab, appSettings) {
        MarketplacePageExtractor.buildSearchUrl(
            currentTab.category,
            appSettings.minBudget.toInt(),
            appSettings.maxBudget.toInt(),
            currentTab.query
        )
    }

    fun loadSearch(webView: WebView) {
        webView.loadUrl(searchUrl)
    }

    fun captureCurrentPage(webView: WebView) {
        webView.evaluateJavascript(
            "(function(){ return document.body ? document.body.innerText : ''; })();",
            { raw ->
                val text = unwrapJsString(raw)
                if (text.isBlank()) {
                    viewModel.showMessage("Could not read page. Open a listing or search results first.")
                } else {
                    val captureText = buildString {
                        append(webView.url ?: "")
                        append("\n\n")
                        append(text.take(8000))
                    }
                    val error = viewModel.importFromText(captureText)
                    if (error != null) viewModel.showMessage(error)
                }
            }
        )
    }

    fun runAutoScan(webView: WebView) {
        if (isAutoScanning) return
        isAutoScanning = true
        scanProgress = "Loading page…"
        val scrollRounds = 6
        var round = 0

        fun scrollNext() {
            if (round >= scrollRounds) {
                scanProgress = "Extracting listings…"
                webView.evaluateJavascript(MarketplacePageExtractor.EXTRACT_LISTINGS_JS) { raw ->
                    val cards = MarketplacePageExtractor.decodeJsJson(raw)
                    scope.launch {
                        val (imported, found) = viewModel.importFromParsedCards(
                            cards,
                            currentTab.vehicleType
                        )
                        viewModel.runDealScan()
                        isAutoScanning = false
                        scanProgress = null
                        if (found == 0) {
                            viewModel.showMessage(
                                "No listings found. Log into Facebook, then try again or scroll manually."
                            )
                        } else {
                            viewModel.showMessage(
                                "Auto-scan: $found on page, $imported new imported."
                            )
                        }
                    }
                }
                return
            }
            round++
            scanProgress = "Scrolling… $round/$scrollRounds"
            webView.evaluateJavascript(MarketplacePageExtractor.SCROLL_JS, null)
            handler.postDelayed({ scrollNext() }, 1400)
        }

        scrollNext()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Marketplace Scanner") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isAutoScanning) {
                        IconButton(onClick = {
                            webViewHolder.value?.let { captureCurrentPage(it) }
                        }) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Capture page")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                text = "Log into Facebook below. No PC needed — auto-scan runs on your tablet.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, tab ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = {
                            if (!isAutoScanning) {
                                selectedTab = index
                                webViewHolder.value?.let { loadSearch(it) }
                            }
                        },
                        label = { Text(tab.label) }
                    )
                }
            }

            Button(
                onClick = { webViewHolder.value?.let { runAutoScan(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                enabled = !isAutoScanning
            ) {
                if (isAutoScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        strokeWidth = 2.dp
                    )
                    Text(scanProgress ?: "Scanning…")
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Auto-Scan This Category")
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(searchUrl)
                        webViewHolder.value = this
                    }
                },
                update = { webView ->
                    webViewHolder.value = webView
                }
            )
        }
    }

    if (startAutoScan && !isAutoScanning) {
        androidx.compose.runtime.LaunchedEffect(webViewHolder.value) {
            webViewHolder.value?.let { webView ->
                kotlinx.coroutines.delay(3500)
                runAutoScan(webView)
            }
        }
    }
}

private fun unwrapJsString(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return ""
    if (raw.startsWith("\"") && raw.endsWith("\"")) {
        return raw.substring(1, raw.length - 1)
            .replace("\\\"", "\"")
            .replace("\\n", "\n")
            .replace("\\\\", "\\")
    }
    return raw
}
