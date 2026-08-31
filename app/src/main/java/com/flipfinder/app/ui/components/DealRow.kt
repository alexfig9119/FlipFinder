package com.flipfinder.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.util.formatCurrency

@Composable
fun DealRow(analysis: DealAnalysis, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier.padding(vertical = 4.dp)
    ) {
        androidx.compose.foundation.layout.Row {
            Text(
                text = analysis.listing.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            ScoreBadge(score = analysis.dealScore)
        }
        androidx.compose.foundation.layout.Row {
            Text(
                text = formatCurrency(analysis.listing.price),
                style = MaterialTheme.typography.bodyMedium
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Profit ${formatCurrency(analysis.projectedProfit)}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (analysis.projectedProfit > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
        if (analysis.repairCost > 0) {
            Text(
                text = "After ${formatCurrency(analysis.repairCost)} repairs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ScoreBadge(score: Int) {
    val color = if (score >= 70) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    Surface(color = color, shape = MaterialTheme.shapes.small) {
        Text(
            text = score.toString(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}
