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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.PlayArrow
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
    onAutoScanMarketplace: () -> Unit,
    onBrowseMarketplace: () -> Unit,
    onAddManual: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }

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
                    text = "No PC required. Use your tablet to auto-scan Marketplace, then rank deals by profit after repairs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Budget ${formatCurrency(uiState.settings.minBudget)}–${formatCurrency(uiState.settings.maxBudget)}",
                    style = MaterialTheme.typography.bodySmall,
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
            onClick = onAutoScanMarketplace,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Auto-Scan Marketplace")
        }

        Text(
            text = "Opens Marketplace in the app. Log into Facebook once, then auto-scan cars, trucks, and boats.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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
            Text(if (isScanning) "Analyzing…" else "Rank Imported Listings")
        }

        Text("Other ways to import", style = MaterialTheme.typography.titleMedium)

        OutlinedButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = clipboard.primaryClip?.let { clip ->
                    if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(context).toString() else null
                }
                if (text.isNullOrBlank()) {
                    viewModel.showMessage("Clipboard is empty.")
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

        OutlinedButton(onClick = onBrowseMarketplace, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Browse Marketplace (manual)")
        }

        Text(
            text = "iPhone tip: find listings on your iPhone, copy the text or link, and paste on the tablet (or AirDrop/share to clipboard).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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
