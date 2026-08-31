package com.flipfinder.app.domain

import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.VehicleType

class MarketplaceDeepLinkService {

    fun searchUrls(settings: AppSettings): List<Pair<VehicleType, String>> {
        return settings.enabledVehicleTypes
            .sortedBy { it.displayName }
            .mapNotNull { type ->
                buildSearchUrl(type, settings)?.let { type to it }
            }
    }

    fun buildSearchUrl(type: VehicleType, settings: AppSettings): String? {
        val minPrice = settings.minBudget.toInt()
        val maxPrice = settings.maxBudget.toInt()
        val query = type.searchQuery
        return "https://www.facebook.com/marketplace/category/${type.marketplaceCategory}" +
            "?minPrice=$minPrice&maxPrice=$maxPrice&query=$query"
    }
}
