package com.flipfinder.app.ui.deals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.util.formatCurrency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    initialAnalysis: DealAnalysis,
    viewModel: FlipFinderViewModel,
    onBack: () -> Unit
) {
    var repairEstimate by remember(initialAnalysis.listing.id) {
        mutableFloatStateOf(initialAnalysis.listing.repairEstimate.toFloat())
    }
    val analysis = remember(repairEstimate, initialAnalysis.listing) {
        viewModel.analyzeListing(initialAnalysis.listing, repairEstimate.toDouble())
    }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(analysis.listing.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${analysis.listing.vehicleType.displayName}" +
                    (analysis.listing.year?.let { " • $it" } ?: ""),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            analysis.listing.hours?.let {
                Text("Engine hours: ${it.toInt()}")
            }
            analysis.listing.mileage?.let {
                Text("Mileage: ${it.toInt()}")
            }

            Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ProfitLine("Purchase price", analysis.purchasePrice)
                    ProfitLine("Est. repairs (+ buffer)", analysis.repairCost)
                    ProfitLine("Projected sale", analysis.projectedSalePrice)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    ProfitLine(
                        "Projected profit",
                        analysis.projectedProfit,
                        bold = true,
                        color = if (analysis.projectedProfit > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    Text(
                        "${analysis.profitMarginPercent.toInt()}% margin • Score ${analysis.dealScore}/100",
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
                    viewModel.updateListing(analysis.listing.copy(repairEstimate = value.toDouble()))
                },
                valueRange = 0f..2000f,
                steps = 39
            )

            Text(
                "Similar listings (${analysis.comparableCount})",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleMedium
            )
            if (analysis.comparableCount == 0) {
                Text("Add comparables to your library to improve estimates.")
            } else {
                Text("Average comparable: ${formatCurrency(analysis.comparableAveragePrice)}")
            }

            if (analysis.reasons.isNotEmpty()) {
                Text("Why this might work", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
                analysis.reasons.forEach { reason ->
                    Text("✓ $reason", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (analysis.warnings.isNotEmpty()) {
                Text("Risks", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
                analysis.warnings.forEach { warning ->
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
