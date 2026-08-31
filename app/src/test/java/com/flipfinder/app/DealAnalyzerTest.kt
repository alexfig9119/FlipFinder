package com.flipfinder.app

import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType
import com.flipfinder.app.domain.DealAnalyzer
import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.domain.MarketplaceImportParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DealAnalyzerTest {

    @Test
    fun profitAfterRepairs() {
        val comparables = listOf(
            MarketplaceListing(title = "1998 Civic sold", price = 2000.0, vehicleType = VehicleType.CAR, year = 1998, mileage = 150000.0, isComparableOnly = true),
            MarketplaceListing(title = "1999 Civic", price = 1900.0, vehicleType = VehicleType.CAR, year = 1999, mileage = 155000.0, isComparableOnly = true)
        )
        val target = MarketplaceListing(
            title = "1998 Honda Civic needs battery",
            price = 900.0,
            vehicleType = VehicleType.CAR,
            year = 1998,
            make = "Honda",
            model = "Civic",
            mileage = 148000.0,
            repairEstimate = 150.0,
            descriptionText = "dead battery"
        )
        val analyzer = DealAnalyzer()
        val analysis = analyzer.analyze(target, comparables + target, AppSettings())

        assertTrue(analysis.comparableCount > 0)
        assertTrue(analysis.projectedSalePrice > target.price)
        assertEquals(900.0, analysis.purchasePrice, 0.01)
        assertTrue(analysis.repairCost > 150.0)
    }

    @Test
    fun parserReadsPriceAndMileage() {
        val text = """
            2002 Toyota Camry
            $1,250
            168,000 miles
            needs minor repair
            https://facebook.com/marketplace/item/123
        """.trimIndent()
        val result = MarketplaceImportParser().parse(text)
        assertNotNull(result.listing)
        assertEquals(1250.0, result.listing!!.price, 0.01)
        assertEquals(168000.0, result.listing!!.mileage!!, 0.01)
        assertEquals(VehicleType.CAR, result.listing!!.vehicleType)
        assertTrue(result.listing!!.repairEstimate > 0)
    }
}
