package com.flipfinder.app.domain

import com.flipfinder.app.data.model.MarketplaceListing

object ListingMerge {

    fun merge(existing: MarketplaceListing, incoming: MarketplaceListing): MarketplaceListing {
        val resolvedUrl = ListingUrlResolver.resolve(incoming)
            ?: ListingUrlResolver.resolve(existing)

        return existing.copy(
            title = longer(existing.title, incoming.title),
            price = if (incoming.price > 0) incoming.price else existing.price,
            vehicleType = if (incoming.vehicleType != com.flipfinder.app.data.model.VehicleType.OTHER) {
                incoming.vehicleType
            } else {
                existing.vehicleType
            },
            year = existing.year ?: incoming.year,
            make = existing.make ?: incoming.make,
            model = existing.model ?: incoming.model,
            hours = existing.hours ?: incoming.hours,
            mileage = existing.mileage ?: incoming.mileage,
            repairEstimate = if (incoming.repairEstimate > 0) incoming.repairEstimate else existing.repairEstimate,
            descriptionText = longer(existing.descriptionText, incoming.descriptionText),
            sourceUrl = resolvedUrl ?: existing.sourceUrl ?: incoming.sourceUrl,
            imageUrl = existing.imageUrl ?: incoming.imageUrl,
            location = existing.location ?: incoming.location,
            isComparableOnly = existing.isComparableOnly && incoming.isComparableOnly
        )
    }

    fun findMatch(
        existing: List<MarketplaceListing>,
        incoming: MarketplaceListing
    ): MarketplaceListing? {
        val incomingUrl = ListingUrlResolver.resolve(incoming)
        val incomingItemId = incomingUrl?.let { ListingUrlResolver.extractItemId(it) }

        if (incomingUrl != null) {
            val byUrl = existing.find { listing ->
                ListingUrlResolver.resolve(listing) == incomingUrl
            }
            if (byUrl != null) return byUrl
        }

        if (incomingItemId != null) {
            val byItemId = existing.find { listing ->
                ListingUrlResolver.extractItemId(
                    ListingUrlResolver.resolve(listing) ?: listing.descriptionText
                ) == incomingItemId
            }
            if (byItemId != null) return byItemId
        }

        return existing.find { listing ->
            listing.title.equals(incoming.title, ignoreCase = true) &&
                kotlin.math.abs(listing.price - incoming.price) < 1.0
        }
    }

    private fun longer(a: String, b: String): String =
        if (b.length > a.length) b else a
}
