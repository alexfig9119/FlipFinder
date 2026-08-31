package com.flipfinder.app.domain

import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType

class ComparableMatcher {

    data class MatchResult(
        val comparables: List<MarketplaceListing>,
        val averagePrice: Double
    )

    fun findComparables(
        listing: MarketplaceListing,
        pool: List<MarketplaceListing>,
        settings: AppSettings
    ): MatchResult {
        val candidates = pool.filter { candidate ->
            candidate.id != listing.id &&
                candidate.vehicleType == listing.vehicleType &&
                !candidate.isComparableOnly &&
                settings.enabledVehicleTypes.contains(candidate.vehicleType)
        }

        val scored = candidates
            .map { candidate -> candidate to similarityScore(listing, candidate) }
            .filter { it.second >= 0.45 }
            .sortedByDescending { it.second }

        val comparables = scored.take(8).map { it.first }
        val average = if (comparables.isEmpty()) 0.0
        else comparables.map { it.price }.average()

        return MatchResult(comparables = comparables, averagePrice = average)
    }

    private fun similarityScore(listing: MarketplaceListing, candidate: MarketplaceListing): Double {
        var score = 0.0
        var weightTotal = 0.0

        if (listing.year != null && candidate.year != null) {
            val yearDiff = kotlin.math.abs(listing.year - candidate.year)
            val yearScore = maxOf(0.0, 1.0 - yearDiff / 8.0)
            score += yearScore * 0.25
            weightTotal += 0.25
        }

        val makeModelScore = tokenOverlapScore(tokensFor(listing), tokensFor(candidate))
        score += makeModelScore * 0.30
        weightTotal += 0.30

        if (listing.vehicleType.usesHours) {
            val hoursA = listing.hours
            val hoursB = candidate.hours
            if (hoursA != null && hoursB != null && hoursA > 0 && hoursB > 0) {
                val ratio = minOf(hoursA, hoursB) / maxOf(hoursA, hoursB)
                score += ratio * 0.35
                weightTotal += 0.35
            }
        } else if (listing.vehicleType.usesMileage) {
            val milesA = listing.mileage
            val milesB = candidate.mileage
            if (milesA != null && milesB != null && milesA > 0 && milesB > 0) {
                val ratio = minOf(milesA, milesB) / maxOf(milesA, milesB)
                score += ratio * 0.35
                weightTotal += 0.35
            }
        }

        val priceRatio = minOf(listing.price, candidate.price) / maxOf(listing.price, candidate.price)
        if (priceRatio > 0.5) {
            score += priceRatio * 0.20
            weightTotal += 0.20
        }

        if (weightTotal <= 0) return 0.0
        return score / weightTotal
    }

    private fun tokensFor(listing: MarketplaceListing): Set<String> {
        val combined = "${listing.title} ${listing.make.orEmpty()} ${listing.model.orEmpty()}".lowercase()
        return combined.split(Regex("[^a-z0-9]+"))
            .filter { it.length > 2 }
            .toSet()
    }

    private fun tokenOverlapScore(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.3
        val intersection = a.intersect(b)
        val union = a.union(b)
        return intersection.size.toDouble() / union.size
    }
}
