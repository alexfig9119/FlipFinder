package com.flipfinder.app.ui.deals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderUiState
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.ui.components.DealRow

@Composable
fun DealsScreen(
    uiState: FlipFinderUiState,
    onDealClick: (DealAnalysis) -> Unit
) {
    val deals = uiState.savedDeals

    if (deals.isEmpty()) {
        Text(
            text = "No saved listings yet. Scan Marketplace, then tap Rank Imported Listings.",
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(deals, key = { it.id }) { analysis ->
                DealRow(
                    analysis = analysis,
                    modifier = Modifier
                        .clickable { onDealClick(analysis) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
