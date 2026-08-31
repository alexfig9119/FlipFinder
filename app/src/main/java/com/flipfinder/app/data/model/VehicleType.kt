package com.flipfinder.app.data.model

enum class VehicleType(val displayName: String) {
    CAR("Car"),
    TRUCK("Truck"),
    MOTORCYCLE("Motorcycle"),
    BOAT("Boat"),
    OTHER("Other");

    val usesHours: Boolean get() = this == BOAT
    val usesMileage: Boolean get() = this == CAR || this == TRUCK || this == MOTORCYCLE

    val marketplaceCategory: String
        get() = when (this) {
            BOAT -> "boats"
            CAR, TRUCK, MOTORCYCLE, OTHER -> "vehicles"
        }

    val searchQuery: String
        get() = when (this) {
            BOAT -> "boat"
            TRUCK -> "truck"
            MOTORCYCLE -> "motorcycle"
            CAR -> "car"
            OTHER -> "vehicle"
        }
}
