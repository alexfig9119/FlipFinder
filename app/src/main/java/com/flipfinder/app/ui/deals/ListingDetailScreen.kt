package com.flipfinder.app.ui.deals

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.domain.ListingUrlResolver
import com.flipfinder.app.util.formatCurrency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    listingId: String,
    viewModel: FlipFinderViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val listing = uiState.listings.find { it.id == listingId }
    val analysis = uiState.analyses.find { it.id == listingId }
        ?: listing?.let { viewModel.analyzeListing(it, it.repairEstimate) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Deal Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (analysis == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp)
            ) {
                Text("Listing not found.", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "It may have been removed. Go back and try again.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val currentListing = uiState.listings.find { it.id == listingId } ?: analysis.listing
        var repairEstimate by remember(currentListing.id, currentListing.repairEstimate) {
            mutableFloatStateOf(currentListing.repairEstimate.toFloat())
        }
        val liveAnalysis = viewModel.analyzeListing(currentListing, repairEstimate.toDouble())
        val marketplaceUrl = ListingUrlResolver.resolve(liveAnalysis.listing)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(liveAnalysis.listing.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                formatCurrency(liveAnalysis.listing.price),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )

            val typeLine = buildString {
                append(liveAnalysis.listing.vehicleType.displayName)
                liveAnalysis.listing.year?.let { append(" • $it") }
                liveAnalysis.listing.make?.let { append(" • $it") }
                liveAnalysis.listing.model?.let { append(" $it") }
            }
            Text(typeLine, color = MaterialTheme.colorScheme.onSurfaceVariant)

            liveAnalysis.listing.hours?.let {
                Text("Engine hours: ${it.toInt()}")
            }
            liveAnalysis.listing.mileage?.let {
                Text("Mileage: ${it.toInt()}")
            }
            liveAnalysis.listing.location?.let {
                Text("Location: $it")
            }

            Text(
                "Imported ${android.text.format.DateFormat.format("MMM d, h:mm a", liveAnalysis.listing.importedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (marketplaceUrl != null) {
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(marketplaceUrl))
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Icon(
                        Icons.Default.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("Open Marketplace Listing")
                }
                Text(
                    text = marketplaceUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Text(
                        text = "No Marketplace link saved for this listing. Open Scan → Marketplace, run Auto-Scan again, or paste the listing URL when adding manually.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            val description = liveAnalysis.listing.descriptionText.trim()
            Text(
                "Listing details",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.titleMedium
            )
            if (description.isNotEmpty()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Text(
                    text = "No extra details were captured. Use Auto-Scan or Import from Clipboard to pull full listing text.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ProfitLine("Purchase price", liveAnalysis.purchasePrice)
                    ProfitLine("Est. repairs (+ buffer)", liveAnalysis.repairCost)
                    ProfitLine("Projected sale", liveAnalysis.projectedSalePrice)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    ProfitLine(
                        "Projected profit",
                        liveAnalysis.projectedProfit,
                        bold = true,
                        color = if (liveAnalysis.projectedProfit > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    Text(
                        "${liveAnalysis.profitMarginPercent.toInt()}% margin • Score ${liveAnalysis.dealScore}/100",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text(
                "Repair estimate: ${formatCurrency(repairEstimate.toDouble())}",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = repairEstimate,
                onValueChange = { value ->
                    repairEstimate = value
                    viewModel.updateListing(liveAnalysis.listing.copy(repairEstimate = value.toDouble()))
                },
                valueRange = 0f..2000f,
                steps = 39
            )

            Text(
                "Similar listings (${liveAnalysis.comparableCount})",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleMedium
            )
            if (liveAnalysis.comparableCount == 0) {
                Text("Add comparables to your library to improve estimates.")
            } else {
                Text("Average comparable: ${formatCurrency(liveAnalysis.comparableAveragePrice)}")
            }

            if (liveAnalysis.reasons.isNotEmpty()) {
                Text(
                    "Why this might work",
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                liveAnalysis.reasons.forEach { reason ->
                    Text("✓ $reason", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (liveAnalysis.warnings.isNotEmpty()) {
                Text("Risks", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
                liveAnalysis.warnings.forEach { warning ->
                    Text("⚠ $warning", color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun ProfitLine(
    label: String,
    value: Double,
    bold: Boolean = false,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
        Text(
            formatCurrency(value),
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = color
        )
    }
}
