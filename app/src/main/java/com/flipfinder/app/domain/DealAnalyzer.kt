package com.flipfinder.app.domain

import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType

class DealAnalyzer(private val matcher: ComparableMatcher = ComparableMatcher()) {

    fun analyze(
        listing: MarketplaceListing,
        comparablesPool: List<MarketplaceListing>,
        settings: AppSettings
    ): DealAnalysis {
        val match = matcher.findComparables(listing, comparablesPool, settings)
        val repairCost = listing.repairEstimate +
            (listing.repairEstimate * settings.defaultRepairBufferPercent / 100.0)
        val purchasePrice = listing.price

        var projectedSale = match.averagePrice
        val reasons = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (match.comparables.isEmpty()) {
            projectedSale = estimateFallbackSalePrice(listing)
            warnings.add("No similar listings in your library yet — using category baseline estimate.")
            reasons.add("Add more Marketplace listings as comparables to improve accuracy.")
        } else {
            reasons.add(
                "Based on ${match.comparables.size} similar listing(s) averaging ${formatCurrency(match.averagePrice)}."
            )
            adjustProjectedSaleForUsage(
                listing, match.comparables, projectedSale, reasons, warnings
            ).also { projectedSale = it }
        }

        val projectedProfit = projectedSale - purchasePrice - repairCost
        val totalCost = purchasePrice + repairCost
        val margin = if (totalCost > 0) (projectedProfit / totalCost) * 100.0 else 0.0

        val score = computeDealScore(
            profit = projectedProfit,
            margin = margin,
            comparableCount = match.comparables.size,
            listing = listing,
            settings = settings
        )

        if (repairCost > 0) {
            reasons.add(
                "Includes ${formatCurrency(repairCost)} estimated repairs (+ ${settings.defaultRepairBufferPercent.toInt()}% buffer)."
            )
        }

        when {
            projectedProfit >= settings.minProfitThreshold ->
                reasons.add("Meets your minimum profit target of ${formatCurrency(settings.minProfitThreshold)}.")
            projectedProfit > 0 ->
                warnings.add("Profit below your ${formatCurrency(settings.minProfitThreshold)} target.")
            else ->
                warnings.add("Projected loss after purchase and repairs.")
        }

        if (listing.price < settings.minBudget || listing.price > settings.maxBudget) {
            warnings.add(
                "Price outside your ${formatCurrency(settings.minBudget)}–${formatCurrency(settings.maxBudget)} budget."
            )
        }

        return DealAnalysis(
            listing = listing,
            projectedSalePrice = projectedSale,
            repairCost = repairCost,
            purchasePrice = purchasePrice,
            projectedProfit = projectedProfit,
            profitMarginPercent = margin,
            dealScore = score,
            comparableCount = match.comparables.size,
            comparableAveragePrice = match.averagePrice,
            reasons = reasons,
            warnings = warnings
        )
    }

    fun analyzeAll(listings: List<MarketplaceListing>, settings: AppSettings): List<DealAnalysis> {
        return listings
            .filter { !it.isComparableOnly }
            .map { analyze(it, listings, settings) }
            .sortedByDescending { it.dealScore }
    }

    private fun adjustProjectedSaleForUsage(
        listing: MarketplaceListing,
        comparables: List<MarketplaceListing>,
        projectedSale: Double,
        reasons: MutableList<String>,
        warnings: MutableList<String>
    ): Double {
        var adjusted = projectedSale

        if (listing.vehicleType.usesHours) {
            val hours = listing.hours
            if (hours != null) {
                val compHours = comparables.mapNotNull { it.hours }.filter { it > 0 }
                if (compHours.isNotEmpty()) {
                    val avgHours = compHours.average()
                    val delta = (avgHours - hours) / avgHours
                    when {
                        delta > 0.15 -> {
                            adjusted *= 1.0 + minOf(delta * 0.5, 0.15)
                            reasons.add(
                                "Lower engine hours (${hours.toInt()}h vs ~${avgHours.toInt()}h avg) may support higher resale."
                            )
                        }
                        delta < -0.15 -> {
                            adjusted *= 1.0 + maxOf(delta * 0.5, -0.20)
                            warnings.add(
                                "Higher hours (${hours.toInt()}h vs ~${avgHours.toInt()}h avg) may reduce resale value."
                            )
                        }
                    }
                }
            }
        }

        if (listing.vehicleType.usesMileage) {
            val mileage = listing.mileage
            if (mileage != null) {
                val compMileage = comparables.mapNotNull { it.mileage }.filter { it > 0 }
                if (compMileage.isNotEmpty()) {
                    val avgMileage = compMileage.average()
                    val delta = (avgMileage - mileage) / avgMileage
                    when {
                        delta > 0.15 -> {
                            adjusted *= 1.0 + minOf(delta * 0.4, 0.12)
                            reasons.add(
                                "Lower mileage (${mileage.toInt()} vs ~${avgMileage.toInt()} avg) may support higher resale."
                            )
                        }
                        delta < -0.15 -> {
                            adjusted *= 1.0 + maxOf(delta * 0.4, -0.18)
                            warnings.add(
                                "Higher mileage (${mileage.toInt()} vs ~${avgMileage.toInt()} avg) may reduce resale value."
                            )
                        }
                    }
                }
            }
        }

        return adjusted
    }

    private fun estimateFallbackSalePrice(listing: MarketplaceListing): Double {
        val multiplier = when (listing.vehicleType) {
            VehicleType.BOAT -> 1.35
            VehicleType.MOTORCYCLE -> 1.30
            VehicleType.TRUCK -> 1.25
            VehicleType.CAR -> 1.28
            VehicleType.OTHER -> 1.20
        }
        return listing.price * multiplier
    }

    private fun computeDealScore(
        profit: Double,
        margin: Double,
        comparableCount: Int,
        listing: MarketplaceListing,
        settings: AppSettings
    ): Int {
        var score = 0.0

        if (profit > 0) {
            score += minOf(profit / settings.minProfitThreshold * 25, 25.0)
            score += minOf(margin / 50.0 * 20, 20.0)
        } else {
            score -= minOf(kotlin.math.abs(profit) / 200.0 * 15, 15.0)
        }

        score += minOf(comparableCount * 4.0, 16.0)
        if (listing.year != null) score += 3
        if (listing.vehicleType.usesHours && listing.hours != null) score += 4
        if (listing.vehicleType.usesMileage && listing.mileage != null) score += 4

        if (listing.price in settings.minBudget..settings.maxBudget) score += 10

        return maxOf(0, minOf(100, score.roundToInt()))
    }

    private fun Double.roundToInt(): Int = kotlin.math.round(this).toInt()

    private fun formatCurrency(value: Double): String = "$%.0f".format(value)
}
