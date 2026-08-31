package com.flipfinder.app.data.model

data class DealAnalysis(
    val listing: MarketplaceListing,
    val projectedSalePrice: Double,
    val repairCost: Double,
    val purchasePrice: Double,
    val projectedProfit: Double,
    val profitMarginPercent: Double,
    val dealScore: Int,
    val comparableCount: Int,
    val comparableAveragePrice: Double,
    val reasons: List<String>,
    val warnings: List<String>,
    val analyzedAt: Long = System.currentTimeMillis()
) {
    val id: String get() = listing.id

    val isGoodDeal: Boolean
        get() = projectedProfit > 0 && dealScore >= 60
}
