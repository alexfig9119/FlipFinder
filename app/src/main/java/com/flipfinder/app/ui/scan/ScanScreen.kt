package com.flipfinder.app.ui.scan

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderUiState
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.util.formatCurrency
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScanScreen(
    uiState: FlipFinderUiState,
    viewModel: FlipFinderViewModel,
    onBrowseMarketplace: () -> Unit,
    onAddManual: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }
    var isApiScanning by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Vehicle & Boat Flip Scanner", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Budget ${formatCurrency(uiState.settings.minBudget)}–${formatCurrency(uiState.settings.maxBudget)}. " +
                        "Import listings from Marketplace, then scan for profit after repairs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                uiState.lastScanDate?.let { millis ->
                    Text(
                        text = "Last scan: ${android.text.format.DateFormat.format("MMM d, h:mm a", millis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(
            onClick = {
                isScanning = true
                scope.launch {
                    delay(400)
                    viewModel.runDealScan()
                    isScanning = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isScanning
        ) {
            if (isScanning) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
            } else {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            }
            Text(if (isScanning) "Analyzing…" else "Scan for Good Deals")
        }

        OutlinedButton(
            onClick = {
                isApiScanning = true
                scope.launch {
                    val error = viewModel.scanViaApi(fetchDetails = false)
                    if (error != null) viewModel.showMessage(error)
                    viewModel.runDealScan()
                    isApiScanning = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isApiScanning && !isScanning
        ) {
            if (isApiScanning) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
            } else {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            }
            Text(if (isApiScanning) "Scanning Marketplace…" else "Scan Marketplace via API")
        }

        Text(
            text = "Requires your scanner server (see flipfinder-api). Set URL + API key in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("Import listings", style = MaterialTheme.typography.titleMedium)

        OutlinedButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = clipboard.primaryClip?.let { clip ->
                    if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(context).toString() else null
                }
                if (text.isNullOrBlank()) {
                    viewModel.showMessage("Clipboard is empty. Copy a listing description first.")
                } else {
                    val error = viewModel.importFromText(text)
                    if (error != null) viewModel.showMessage(error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Import from Clipboard")
        }

        OutlinedButton(onClick = onAddManual, modifier = Modifier.fillMaxWidth()) {
            Text("Add Listing Manually")
        }

        Text("Browse Marketplace", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Use the in-app browser to log into Facebook and capture listing pages. " +
                "No store publishing needed — install the APK directly on your tablet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(onClick = onBrowseMarketplace, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Open Marketplace Browser")
        }

        uiState.scanStatusMessage?.let { status ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = if (uiState.goodDeals.isEmpty()) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                )
            ) {
                Text(text = status, modifier = Modifier.padding(16.dp))
            }
        }
    }
}
