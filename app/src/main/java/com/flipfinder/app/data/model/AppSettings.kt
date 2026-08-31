package com.flipfinder.app.data.model

data class AppSettings(
    val minBudget: Double = 500.0,
    val maxBudget: Double = 1500.0,
    val minProfitThreshold: Double = 200.0,
    val mileageUnit: MileageUnit = MileageUnit.MILES,
    val searchRadiusMiles: Int = 50,
    val enabledVehicleTypes: Set<VehicleType> = setOf(VehicleType.CAR, VehicleType.TRUCK, VehicleType.BOAT),
    val defaultRepairBufferPercent: Double = 10.0,
    val apiBaseUrl: String = "",
    val apiKey: String = ""
) {
    companion object {
        const val BUDGET_MIN_LIMIT = 100.0
        const val BUDGET_MAX_LIMIT = 50000.0
    }
}

enum class MileageUnit(val label: String, val shortLabel: String) {
    MILES("Miles", "mi"),
    KILOMETERS("Kilometers", "km")
}
