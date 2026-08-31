package com.flipfinder.app.ui.add

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.flipfinder.app.FlipFinderViewModel
import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddListingScreen(
    viewModel: FlipFinderViewModel,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf(VehicleType.CAR) }
    var year by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var mileage by remember { mutableStateOf("") }
    var repairEstimate by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var isComparableOnly by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Listing") },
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Price") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )

            Text("Type: ${vehicleType.displayName}", modifier = Modifier.padding(top = 8.dp))
            VehicleType.entries.forEach { type ->
                Button(
                    onClick = { vehicleType = type },
                    modifier = Modifier.padding(top = 4.dp),
                    enabled = vehicleType != type
                ) { Text(type.displayName) }
            }

            androidx.compose.foundation.layout.Row(modifier = Modifier.padding(top = 8.dp)) {
                Text("Comparable only")
                Switch(checked = isComparableOnly, onCheckedChange = { isComparableOnly = it })
            }

            OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            if (vehicleType.usesHours) {
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Engine hours") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            if (vehicleType.usesMileage) {
                OutlinedTextField(value = mileage, onValueChange = { mileage = it }, label = { Text("Mileage") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            OutlinedTextField(value = repairEstimate, onValueChange = { repairEstimate = it }, label = { Text("Repair estimate") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text("Source URL") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))

            Button(
                onClick = {
                    val priceValue = price.toDoubleOrNull() ?: return@Button
                    viewModel.addListing(
                        MarketplaceListing(
                            title = title.trim(),
                            price = priceValue,
                            vehicleType = vehicleType,
                            year = year.toIntOrNull(),
                            hours = hours.toDoubleOrNull(),
                            mileage = mileage.toDoubleOrNull(),
                            repairEstimate = repairEstimate.toDoubleOrNull() ?: 0.0,
                            descriptionText = description,
                            sourceUrl = sourceUrl.takeIf { it.isNotBlank() },
                            isComparableOnly = isComparableOnly
                        )
                    )
                    onBack()
                },
                enabled = title.isNotBlank() && price.toDoubleOrNull() != null,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                Text("Save")
            }
        }
    }
}
