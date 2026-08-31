package com.flipfinder.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flipfinder.app.data.model.AppSettings
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType
import com.flipfinder.app.data.repository.ListingRepository
import com.flipfinder.app.data.remote.FlipFinderApiClient
import com.flipfinder.app.domain.DealAnalyzer
import com.flipfinder.app.domain.ListingMerge
import com.flipfinder.app.domain.ListingUrlResolver
import com.flipfinder.app.domain.MarketplaceDeepLinkService
import com.flipfinder.app.domain.MarketplaceImportParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FlipFinderViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ListingRepository(application)
    private val analyzer = DealAnalyzer()
    private val parser = MarketplaceImportParser()
    private val deepLinkService = MarketplaceDeepLinkService()

    private val listings = MutableStateFlow<List<MarketplaceListing>>(emptyList())
    private val settings = MutableStateFlow(AppSettings())
    private val lastScanDate = MutableStateFlow<Long?>(null)
    private val scanStatusMessage = MutableStateFlow<String?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FlipFinderUiState> = combine(
        listings,
        settings,
        lastScanDate,
        scanStatusMessage,
        snackbarMessage
    ) { list, cfg, scanDate, statusMsg, snackMsg ->
        val seeded = if (list.isEmpty()) repository.seedSamplesIfEmpty(list) else list
        val analyses = analyzer.analyzeAll(seeded, cfg)
        FlipFinderUiState(
            listings = seeded,
            settings = cfg,
            analyses = analyses,
            goodDeals = analyses.filter {
                it.isGoodDeal && it.listing.price in cfg.minBudget..cfg.maxBudget
            },
            savedDeals = analyses
                .filter { !it.listing.isComparableOnly }
                .sortedByDescending { it.dealScore },
            marketplaceUrls = deepLinkService.searchUrls(cfg),
            lastScanDate = scanDate,
            scanStatusMessage = statusMsg,
            snackbarMessage = snackMsg
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FlipFinderUiState()
    )

    init {
        viewModelScope.launch {
            repository.listingsFlow.collect { loaded ->
                val normalized = loaded.map { ListingUrlResolver.withResolvedUrl(it) }
                val current = if (normalized.isEmpty()) {
                    val samples = repository.seedSamplesIfEmpty(normalized)
                    repository.saveListings(samples)
                    samples
                } else {
                    if (normalized != loaded) {
                        repository.saveListings(normalized)
                    }
                    normalized
                }
                listings.value = current
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings.value = it }
        }
    }

    fun runDealScan() {
        lastScanDate.value = System.currentTimeMillis()
        val state = uiState.value
        if (state.goodDeals.isEmpty()) {
            scanStatusMessage.value =
                "No strong deals yet. Browse Marketplace in the app browser, capture listings, or add comparables."
        } else {
            scanStatusMessage.value =
                "Found ${state.goodDeals.size} potential flip(s) matching your budget and profit targets."
        }
    }

    fun importFromText(text: String): String? {
        val result = parser.parse(text)
        if (result.error != null) return result.error
        val listing = result.listing ?: return "Could not parse listing."
        addListing(listing)
        showMessage("Listing imported.")
        return null
    }

    fun addListing(listing: MarketplaceListing) {
        viewModelScope.launch {
            val normalized = ListingUrlResolver.withResolvedUrl(listing)
            val updated = listings.value + normalized
            listings.value = updated
            repository.saveListings(updated)
        }
    }

    fun updateListing(listing: MarketplaceListing) {
        viewModelScope.launch {
            val updated = listings.value.map { if (it.id == listing.id) listing else it }
            listings.value = updated
            repository.saveListings(updated)
        }
    }

    fun deleteListing(listing: MarketplaceListing) {
        viewModelScope.launch {
            val updated = listings.value.filter { it.id != listing.id }
            listings.value = updated
            repository.saveListings(updated)
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            settings.value = newSettings
            repository.saveSettings(newSettings)
        }
    }

    fun showMessage(message: String) {
        snackbarMessage.value = message
    }

    fun clearMessage() {
        snackbarMessage.value = null
    }

    fun analyzeListing(listing: MarketplaceListing, repairEstimate: Double): DealAnalysis {
        val withRepair = listing.copy(repairEstimate = repairEstimate)
        return analyzer.analyze(withRepair, listings.value, settings.value)
    }

    fun findAnalysis(listingId: String): DealAnalysis? {
        val state = uiState.value
        return state.analyses.find { it.id == listingId }
            ?: state.listings.find { it.id == listingId }?.let { listing ->
                analyzer.analyze(listing, state.listings, state.settings)
            }
    }

    suspend fun importFromParsedCards(
        cards: List<com.flipfinder.app.domain.MarketplacePageExtractor.ParsedCard>,
        hintType: VehicleType
    ): Pair<Int, Int> {
        val parsed = cards.mapNotNull {
            com.flipfinder.app.domain.MarketplacePageExtractor.toListing(it, hintType)
        }
        if (parsed.isEmpty()) {
            lastScanDate.value = System.currentTimeMillis()
            return 0 to 0
        }

        var current = listings.value
        var importedOrUpdated = 0

        for (incoming in parsed) {
            val match = ListingMerge.findMatch(current, incoming)
            if (match != null) {
                val merged = ListingMerge.merge(match, incoming)
                if (merged != match) {
                    current = current.map { if (it.id == match.id) merged else it }
                    importedOrUpdated++
                }
            } else {
                current = current + ListingUrlResolver.withResolvedUrl(incoming)
                importedOrUpdated++
            }
        }

        if (importedOrUpdated > 0) {
            listings.value = current
            repository.saveListings(current)
        }
        lastScanDate.value = System.currentTimeMillis()
        return importedOrUpdated to parsed.size
    }

    suspend fun scanViaApi(fetchDetails: Boolean = false): String? {
        val cfg = settings.value
        if (cfg.apiBaseUrl.isBlank()) {
            return "Set your scanner API URL in Settings (e.g. http://192.168.1.50:8080)"
        }
        if (cfg.apiKey.isBlank()) {
            return "Set your API key in Settings (same as FLIPFINDER_API_KEY on server)"
        }

        val client = FlipFinderApiClient(cfg.apiBaseUrl, cfg.apiKey)
        val result = client.scan(
            minPrice = cfg.minBudget.toInt(),
            maxPrice = cfg.maxBudget.toInt(),
            fetchDetails = fetchDetails
        )

        result.onFailure { return it.message ?: "API scan failed" }

        val scanResult = result.getOrThrow()
        val existingUrls = listings.value.mapNotNull { it.sourceUrl }.toSet()
        val toAdd = scanResult.listings.filter { remote ->
            remote.sourceUrl == null || remote.sourceUrl !in existingUrls
        }
        if (toAdd.isNotEmpty()) {
            val updated = listings.value + toAdd
            listings.value = updated
            repository.saveListings(updated)
        }

        lastScanDate.value = System.currentTimeMillis()
        val warningNote = if (scanResult.warnings.isNotEmpty()) {
            " Warnings: ${scanResult.warnings.take(2).joinToString("; ")}"
        } else {
            ""
        }
        scanStatusMessage.value =
            "API scan complete: ${scanResult.listings.size} found, ${toAdd.size} new imported.$warningNote"
        return null
    }

    suspend fun testApiConnection(): String {
        val cfg = settings.value
        if (cfg.apiBaseUrl.isBlank()) return "Enter API URL first"
        if (cfg.apiKey.isBlank()) return "Enter API key first"
        val client = FlipFinderApiClient(cfg.apiBaseUrl, cfg.apiKey)
        val health = client.healthCheck()
        health.onFailure { return "Connection failed: ${it.message}" }
        val sessionOk = health.getOrDefault(false)
        return if (sessionOk) {
            "Connected. Facebook session is ready on server."
        } else {
            "Connected, but Facebook login needed on server (run scripts/login.py)."
        }
    }
}

data class FlipFinderUiState(
    val listings: List<MarketplaceListing> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val analyses: List<DealAnalysis> = emptyList(),
    val goodDeals: List<DealAnalysis> = emptyList(),
    val savedDeals: List<DealAnalysis> = emptyList(),
    val marketplaceUrls: List<Pair<VehicleType, String>> = emptyList(),
    val lastScanDate: Long? = null,
    val scanStatusMessage: String? = null,
    val snackbarMessage: String? = null
)
