package com.flipfinder.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderUiState
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.MileageUnit
import com.flipfinder.app.data.model.VehicleType
import com.flipfinder.app.util.formatCurrency

@Composable
fun SettingsScreen(
    uiState: FlipFinderUiState,
    viewModel: FlipFinderViewModel
) {
    val settings = uiState.settings
    val scope = rememberCoroutineScope()
    var apiUrl by remember(settings.apiBaseUrl) { mutableStateOf(settings.apiBaseUrl) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Budget", style = MaterialTheme.typography.titleMedium)
        BudgetStepper(
            label = "Min",
            value = settings.minBudget,
            onDecrease = {
                val newMin = maxOf(AppSettings.BUDGET_MIN_LIMIT, settings.minBudget - 50)
                viewModel.updateSettings(settings.copy(minBudget = newMin))
            },
            onIncrease = {
                val newMin = minOf(settings.maxBudget, settings.minBudget + 50)
                viewModel.updateSettings(settings.copy(minBudget = newMin))
            }
        )
        BudgetStepper(
            label = "Max",
            value = settings.maxBudget,
            onDecrease = {
                val newMax = maxOf(settings.minBudget, settings.maxBudget - 50)
                viewModel.updateSettings(settings.copy(maxBudget = newMax))
            },
            onIncrease = {
                val newMax = minOf(AppSettings.BUDGET_MAX_LIMIT, settings.maxBudget + 50)
                viewModel.updateSettings(settings.copy(maxBudget = newMax))
            }
        )

        Text("Profit target", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
        BudgetStepper(
            label = "Min profit",
            value = settings.minProfitThreshold,
            onDecrease = {
                viewModel.updateSettings(settings.copy(minProfitThreshold = maxOf(50.0, settings.minProfitThreshold - 50)))
            },
            onIncrease = {
                viewModel.updateSettings(settings.copy(minProfitThreshold = minOf(5000.0, settings.minProfitThreshold + 50)))
            }
        )
        BudgetStepper(
            label = "Repair buffer %",
            value = settings.defaultRepairBufferPercent,
            onDecrease = {
                viewModel.updateSettings(settings.copy(defaultRepairBufferPercent = maxOf(0.0, settings.defaultRepairBufferPercent - 5)))
            },
            onIncrease = {
                viewModel.updateSettings(settings.copy(defaultRepairBufferPercent = minOf(50.0, settings.defaultRepairBufferPercent + 5)))
            },
            formatAsPercent = true
        )

        Text("Categories", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
        VehicleType.entries.forEach { type ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(type.displayName, modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.enabledVehicleTypes.contains(type),
                    onCheckedChange = { enabled ->
                        val types = settings.enabledVehicleTypes.toMutableSet()
                        if (enabled) types.add(type) else types.remove(type)
                        viewModel.updateSettings(settings.copy(enabledVehicleTypes = types))
                    }
                )
            }
        }

        Text("Mileage unit", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
        MileageUnit.entries.forEach { unit ->
            Button(
                onClick = { viewModel.updateSettings(settings.copy(mileageUnit = unit)) },
                enabled = settings.mileageUnit != unit,
                modifier = Modifier.padding(top = 4.dp)
            ) { Text(unit.label) }
        }

        Text("Scanner API", modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = apiUrl,
            onValueChange = { apiUrl = it },
            label = { Text("API URL (e.g. http://192.168.1.50:8080)") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("API Key") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            singleLine = true
        )
        Button(
            onClick = {
                viewModel.updateSettings(settings.copy(apiBaseUrl = apiUrl.trim(), apiKey = apiKey.trim()))
                viewModel.showMessage("API settings saved")
            },
            modifier = Modifier.padding(top = 8.dp)
        ) { Text("Save API settings") }
        Button(
            onClick = {
                scope.launch {
                    viewModel.updateSettings(settings.copy(apiBaseUrl = apiUrl.trim(), apiKey = apiKey.trim()))
                    viewModel.showMessage(viewModel.testApiConnection())
                }
            },
            modifier = Modifier.padding(top = 4.dp)
        ) { Text("Test API connection") }

        Text(
            text = "Optional: remote scanner API if you run flipfinder-api on a VPS. " +
                "Not needed for tablet-only use — see NO_PC_SETUP.md.",
            modifier = Modifier.padding(top = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BudgetStepper(
    label: String,
    value: Double,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    formatAsPercent: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = if (formatAsPercent) "$label: ${value.toInt()}%" else "$label: ${formatCurrency(value)}",
            modifier = Modifier.weight(1f)
        )
        Button(onClick = onDecrease) { Text("-") }
        Button(onClick = onIncrease, modifier = Modifier.padding(start = 4.dp)) { Text("+") }
    }
}
