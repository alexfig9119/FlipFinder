package com.flipfinder.app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderUiState
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.ui.components.DealRow

@Composable
fun LibraryScreen(
    uiState: FlipFinderUiState,
    onDealClick: (DealAnalysis) -> Unit,
    onAddClick: () -> Unit
) {
    val targets = uiState.listings.filter { !it.isComparableOnly }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = "Add listing")
            }
        }
    ) { padding ->
        if (targets.isEmpty()) {
            Text(
                text = "No listings. Import or add listings you're considering.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(targets, key = { it.id }) { listing ->
                    val analysis = uiState.analyses.find { it.id == listing.id }
                    if (analysis != null) {
                        DealRow(
                            analysis = analysis,
                            modifier = Modifier
                                .clickable { onDealClick(analysis) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    } else {
                        Text(
                            text = listing.title,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}
