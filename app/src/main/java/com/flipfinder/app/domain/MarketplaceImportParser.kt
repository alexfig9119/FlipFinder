package com.flipfinder.app.domain

import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType

class MarketplaceImportParser {

    data class ParseResult(
        val listing: MarketplaceListing?,
        val error: String?
    )

    fun parse(text: String): ParseResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return ParseResult(null, "Nothing to import.")
        }

        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val title = lines.firstOrNull { !it.startsWith("http") } ?: "Marketplace Listing"

        val price = extractPrice(trimmed)
        if (price == null || price <= 0) {
            return ParseResult(
                null,
                "Could not detect a price. Include something like \"\$1,200\" in the pasted text."
            )
        }

        val listing = MarketplaceListing(
            title = title,
            price = price,
            vehicleType = inferVehicleType(trimmed),
            year = extractYear(trimmed),
            hours = extractHours(trimmed),
            mileage = extractMileage(trimmed),
            repairEstimate = extractRepairHints(trimmed),
            descriptionText = trimmed,
            sourceUrl = extractUrl(trimmed)
        )

        return ParseResult(listing, null)
    }

    private fun extractPrice(text: String): Double? {
        val patterns = listOf(
            Regex("\\$\\s*([\\d,]+(?:\\.\\d{2})?)", RegexOption.IGNORE_CASE),
            Regex("USD\\s*([\\d,]+(?:\\.\\d{2})?)", RegexOption.IGNORE_CASE),
            Regex("([\\d,]+)\\s*dollars?", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                val cleaned = match.groupValues[1].replace(",", "")
                return cleaned.toDoubleOrNull()
            }
        }
        return null
    }

    private fun extractYear(text: String): Int? {
        val pattern = Regex("(?<![\\d])(19|20)\\d{2}(?![\\d])")
        return pattern.find(text)?.value?.toIntOrNull()
    }

    private fun extractHours(text: String): Double? {
        val patterns = listOf(
            Regex("(\\d+(?:\\.\\d+)?)\\s*(?:engine\\s*)?hours?", RegexOption.IGNORE_CASE),
            Regex("(\\d+(?:\\.\\d+)?)\\s*hrs?", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(text.lowercase())
            if (match != null) return match.groupValues[1].toDoubleOrNull()
        }
        return null
    }

    private fun extractMileage(text: String): Double? {
        val patterns = listOf(
            Regex("(\\d{1,3}(?:,\\d{3})+)\\s*(?:miles?|mi)\\b", RegexOption.IGNORE_CASE),
            Regex("(\\d{1,3}(?:,\\d{3})+)\\s*(?:kilometers?|kms?|km)\\b", RegexOption.IGNORE_CASE),
            Regex("(\\d{4,6})\\s*(?:miles?|mi)\\b", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(text.lowercase())
            if (match != null) {
                return match.groupValues[1].replace(",", "").toDoubleOrNull()
            }
        }
        return null
    }

    private fun extractUrl(text: String): String? {
        return Regex("https?://[^\\s]+").find(text)?.value
    }

    private fun inferVehicleType(text: String): VehicleType {
        val lower = text.lowercase()
        return when {
            lower.contains("boat") || lower.contains("pontoon") ||
                lower.contains("jet ski") || lower.contains("kayak") -> VehicleType.BOAT
            lower.contains("motorcycle") || lower.contains("dirt bike") || lower.contains("atv") ->
                VehicleType.MOTORCYCLE
            lower.contains("truck") || lower.contains("pickup") ||
                lower.contains("f-150") || lower.contains("silverado") -> VehicleType.TRUCK
            lower.contains("car") || lower.contains("sedan") ||
                lower.contains("honda") || lower.contains("toyota") -> VehicleType.CAR
            else -> VehicleType.OTHER
        }
    }

    private fun extractRepairHints(text: String): Double {
        val lower = text.lowercase()
        var estimate = 0.0
        val keywordCosts = listOf(
            "needs engine" to 800.0,
            "bad engine" to 1000.0,
            "blown head gasket" to 600.0,
            "transmission" to 500.0,
            "salvage" to 400.0,
            "not running" to 500.0,
            "doesn't run" to 500.0,
            "won't start" to 300.0,
            "dead battery" to 150.0,
            "rust" to 250.0,
            "hull damage" to 400.0,
            "soft floor" to 350.0,
            "leak" to 200.0,
            "oil leak" to 200.0,
            "cosmetic" to 100.0,
            "minor repair" to 150.0
        )
        for ((keyword, cost) in keywordCosts) {
            if (lower.contains(keyword)) estimate += cost
        }
        return minOf(estimate, 1500.0)
    }
}
