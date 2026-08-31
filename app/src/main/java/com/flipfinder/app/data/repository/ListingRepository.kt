package com.flipfinder.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.MileageUnit
import com.flipfinder.app.data.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "flipfinder")

class ListingRepository(private val context: Context) {

    private val listingsKey = stringPreferencesKey("listings_json")
    private val settingsKey = stringPreferencesKey("settings_json")

    val listingsFlow: Flow<List<MarketplaceListing>> = context.dataStore.data.map { prefs ->
        decodeListings(prefs[listingsKey])
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        decodeSettings(prefs[settingsKey])
    }

    suspend fun saveListings(listings: List<MarketplaceListing>) {
        context.dataStore.edit { prefs ->
            prefs[listingsKey] = encodeListings(listings)
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[settingsKey] = encodeSettings(settings)
        }
    }

    fun seedSamplesIfEmpty(listings: List<MarketplaceListing>): List<MarketplaceListing> {
        if (listings.isNotEmpty()) return listings
        return listOf(
            MarketplaceListing(
                title = "1998 Honda Civic — runs great",
                price = 1800.0,
                vehicleType = VehicleType.CAR,
                year = 1998,
                make = "Honda",
                model = "Civic",
                mileage = 145000.0,
                isComparableOnly = true
            ),
            MarketplaceListing(
                title = "2001 Toyota Camry",
                price = 2200.0,
                vehicleType = VehicleType.CAR,
                year = 2001,
                make = "Toyota",
                model = "Camry",
                mileage = 168000.0,
                isComparableOnly = true
            ),
            MarketplaceListing(
                title = "14ft Jon Boat w/ trailer",
                price = 1600.0,
                vehicleType = VehicleType.BOAT,
                year = 2005,
                hours = 120.0,
                isComparableOnly = true
            ),
            MarketplaceListing(
                title = "Pontoon boat 22ft",
                price = 3500.0,
                vehicleType = VehicleType.BOAT,
                year = 1999,
                hours = 450.0,
                isComparableOnly = true
            ),
            MarketplaceListing(
                title = "Ford F-150 needs work",
                price = 2500.0,
                vehicleType = VehicleType.TRUCK,
                year = 2003,
                make = "Ford",
                model = "F-150",
                mileage = 198000.0,
                isComparableOnly = true
            )
        )
    }

    private fun encodeListings(listings: List<MarketplaceListing>): String {
        val array = JSONArray()
        listings.forEach { listing ->
            array.put(
                JSONObject().apply {
                    put("id", listing.id)
                    put("title", listing.title)
                    put("price", listing.price)
                    put("vehicleType", listing.vehicleType.name)
                    put("year", listing.year)
                    put("make", listing.make)
                    put("model", listing.model)
                    put("hours", listing.hours)
                    put("mileage", listing.mileage)
                    put("repairEstimate", listing.repairEstimate)
                    put("descriptionText", listing.descriptionText)
                    put("sourceUrl", listing.sourceUrl)
                    put("imageUrl", listing.imageUrl)
                    put("location", listing.location)
                    put("importedAt", listing.importedAt)
                    put("isComparableOnly", listing.isComparableOnly)
                }
            )
        }
        return array.toString()
    }

    private fun decodeListings(json: String?): List<MarketplaceListing> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        MarketplaceListing(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            price = obj.optDouble("price"),
                            vehicleType = VehicleType.valueOf(obj.optString("vehicleType", VehicleType.OTHER.name)),
                            year = obj.optInt("year").takeIf { obj.has("year") && !obj.isNull("year") },
                            make = obj.optString("make").takeIf { it.isNotBlank() },
                            model = obj.optString("model").takeIf { it.isNotBlank() },
                            hours = obj.optDouble("hours").takeIf { obj.has("hours") && !obj.isNull("hours") },
                            mileage = obj.optDouble("mileage").takeIf { obj.has("mileage") && !obj.isNull("mileage") },
                            repairEstimate = obj.optDouble("repairEstimate", 0.0),
                            descriptionText = obj.optString("descriptionText", ""),
                            sourceUrl = obj.optString("sourceUrl").takeIf { it.isNotBlank() },
                            imageUrl = obj.optString("imageUrl").takeIf { it.isNotBlank() },
                            location = obj.optString("location").takeIf { it.isNotBlank() },
                            importedAt = obj.optLong("importedAt", System.currentTimeMillis()),
                            isComparableOnly = obj.optBoolean("isComparableOnly", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeSettings(settings: AppSettings): String {
        return JSONObject().apply {
            put("minBudget", settings.minBudget)
            put("maxBudget", settings.maxBudget)
            put("minProfitThreshold", settings.minProfitThreshold)
            put("mileageUnit", settings.mileageUnit.name)
            put("searchRadiusMiles", settings.searchRadiusMiles)
            put("defaultRepairBufferPercent", settings.defaultRepairBufferPercent)
            put(
                "enabledVehicleTypes",
                JSONArray(settings.enabledVehicleTypes.map { it.name })
            )
            put("apiBaseUrl", settings.apiBaseUrl)
            put("apiKey", settings.apiKey)
        }.toString()
    }

    private fun decodeSettings(json: String?): AppSettings {
        if (json.isNullOrBlank()) return AppSettings()
        return try {
            val obj = JSONObject(json)
            val typesArray = obj.optJSONArray("enabledVehicleTypes")
            val types = if (typesArray != null) {
                buildSet {
                    for (i in 0 until typesArray.length()) {
                        add(VehicleType.valueOf(typesArray.getString(i)))
                    }
                }
            } else {
                setOf(VehicleType.CAR, VehicleType.TRUCK, VehicleType.BOAT)
            }
            AppSettings(
                minBudget = obj.optDouble("minBudget", 500.0),
                maxBudget = obj.optDouble("maxBudget", 1500.0),
                minProfitThreshold = obj.optDouble("minProfitThreshold", 200.0),
                mileageUnit = MileageUnit.valueOf(obj.optString("mileageUnit", MileageUnit.MILES.name)),
                searchRadiusMiles = obj.optInt("searchRadiusMiles", 50),
                enabledVehicleTypes = types,
                defaultRepairBufferPercent = obj.optDouble("defaultRepairBufferPercent", 10.0),
                apiBaseUrl = obj.optString("apiBaseUrl", ""),
                apiKey = obj.optString("apiKey", "")
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }
}
