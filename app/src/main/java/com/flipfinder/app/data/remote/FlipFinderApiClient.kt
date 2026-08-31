package com.flipfinder.app.data.remote

import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType
import com.flipfinder.app.domain.MarketplaceImportParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RemoteScanResult(
    val listings: List<MarketplaceListing>,
    val newCount: Int,
    val warnings: List<String>
)

class FlipFinderApiClient(
    private val baseUrl: String,
    private val apiKey: String
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val parser = MarketplaceImportParser()

    suspend fun scan(
        minPrice: Int,
        maxPrice: Int,
        fetchDetails: Boolean = false
    ): Result<RemoteScanResult> = withContext(Dispatchers.IO) {
        try {
            val normalizedBase = baseUrl.trim().removeSuffix("/")
            val body = JSONObject().apply {
                put("min_price", minPrice)
                put("max_price", maxPrice)
                put(
                    "categories",
                    JSONArray().apply {
                        put("vehicles")
                        put("boats")
                    }
                )
                put("fetch_details", fetchDetails)
            }
            val request = Request.Builder()
                .url("$normalizedBase/v1/scan")
                .addHeader("X-API-Key", apiKey)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                val detail = try {
                    JSONObject(responseBody).optString("detail", responseBody)
                } catch (_: Exception) {
                    responseBody
                }
                return@withContext Result.failure(Exception("API error ${response.code}: $detail"))
            }

            val json = JSONObject(responseBody)
            val warnings = json.optJSONArray("warnings")?.let { array ->
                buildList {
                    for (i in 0 until array.length()) {
                        add(array.getString(i))
                    }
                }
            } ?: emptyList()

            val listingsArray = json.optJSONArray("listings") ?: JSONArray()
            val listings = buildList {
                for (i in 0 until listingsArray.length()) {
                    val item = listingsArray.getJSONObject(i)
                    add(mapListing(item))
                }
            }

            Result.success(
                RemoteScanResult(
                    listings = listings,
                    newCount = json.optInt("new_listings", listings.size),
                    warnings = warnings
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun healthCheck(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val normalizedBase = baseUrl.trim().removeSuffix("/")
            val request = Request.Builder()
                .url("$normalizedBase/v1/health")
                .get()
                .build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Health check failed: ${response.code}"))
            }
            val json = JSONObject(response.body?.string() ?: "{}")
            Result.success(json.optBoolean("session_configured", false))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapListing(item: JSONObject): MarketplaceListing {
        val description = item.optString("description_text", "")
        val repairFromText = parser.parse(description).listing?.repairEstimate ?: 0.0
        val typeString = item.optString("vehicle_type", "other")
        val vehicleType = when (typeString.lowercase()) {
            "boat" -> VehicleType.BOAT
            "truck" -> VehicleType.TRUCK
            "motorcycle" -> VehicleType.MOTORCYCLE
            "car" -> VehicleType.CAR
            else -> VehicleType.OTHER
        }
        return MarketplaceListing(
            title = item.optString("title", "Marketplace listing"),
            price = item.optDouble("price"),
            vehicleType = vehicleType,
            year = item.optInt("year").takeIf { item.has("year") && !item.isNull("year") },
            hours = item.optDouble("hours").takeIf { item.has("hours") && !item.isNull("hours") },
            mileage = item.optDouble("mileage").takeIf { item.has("mileage") && !item.isNull("mileage") },
            repairEstimate = repairFromText,
            descriptionText = description,
            sourceUrl = item.optString("source_url"),
            imageUrl = item.optString("image_url").takeIf { it.isNotBlank() },
            location = item.optString("location").takeIf { it.isNotBlank() }
        )
    }
}
