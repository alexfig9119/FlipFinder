package com.flipfinder.app.data.model

import java.util.UUID

data class MarketplaceListing(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val price: Double,
    val vehicleType: VehicleType,
    val year: Int? = null,
    val make: String? = null,
    val model: String? = null,
    val hours: Double? = null,
    val mileage: Double? = null,
    val repairEstimate: Double = 0.0,
    val descriptionText: String = "",
    val sourceUrl: String? = null,
    val imageUrl: String? = null,
    val location: String? = null,
    val importedAt: Long = System.currentTimeMillis(),
    val isComparableOnly: Boolean = false
)
