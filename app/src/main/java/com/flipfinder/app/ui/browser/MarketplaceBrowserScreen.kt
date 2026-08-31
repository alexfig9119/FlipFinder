package com.flipfinder.app.ui.browser

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.data.model.AppSettings

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MarketplaceBrowserScreen(
    settings: AppSettings,
    viewModel: FlipFinderViewModel,
    onBack: () -> Unit
) {
    val webViewHolder = remember { mutableStateOf<WebView?>(null) }
    val startUrl = remember(settings) {
        "https://www.facebook.com/marketplace/category/vehicles" +
            "?minPrice=${settings.minBudget.toInt()}&maxPrice=${settings.maxBudget.toInt()}&query=car"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Marketplace Browser") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val webView = webViewHolder.value
                            if (webView == null) {
                                viewModel.showMessage("Page not ready yet.")
                                return@IconButton
                            }
                            webView.evaluateJavascript(
                                "(function(){ return document.body ? document.body.innerText : ''; })();",
                                { raw ->
                                    val text = raw
                                        ?.trim('"')
                                        ?.replace("\\n", "\n")
                                        ?.replace("\\\"", "\"")
                                        ?: ""
                                    if (text.isBlank()) {
                                        viewModel.showMessage("Could not read page text. Try scrolling the listing details.")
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
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Capture listing")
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
                text = "Log into Facebook, open a listing, then tap the capture icon to import it.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall
            )
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(startUrl)
                        webViewHolder.value = this
                    }
                },
                update = { webView ->
                    webViewHolder.value = webView
                }
            )
        }
    }
}
