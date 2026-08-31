package com.flipfinder.app.domain

import com.flipfinder.app.data.model.MarketplaceListing

/**
 * Resolves a canonical Facebook Marketplace listing URL from stored fields.
 * WebView scans often leave [MarketplaceListing.sourceUrl] null while the item id
 * is still present in description text or a relative href.
 */
object ListingUrlResolver {

    private val FULL_URL = Regex("https?://(?:www\\.|m\\.)?facebook\\.com/marketplace/item/\\d+", RegexOption.IGNORE_CASE)
    private val ITEM_ID = Regex("/marketplace/item/(\\d+)", RegexOption.IGNORE_CASE)
    private val ANY_HTTP = Regex("https?://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)

    fun canonicalItemUrl(itemId: String): String =
        "https://www.facebook.com/marketplace/item/$itemId"

    fun extractItemId(text: String): String? =
        ITEM_ID.find(text)?.groupValues[1]

    fun normalize(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null

        val withHost = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("/marketplace/item/", ignoreCase = true) ->
                "https://www.facebook.com$trimmed"
            trimmed.contains("marketplace/item/", ignoreCase = true) &&
                !trimmed.contains("://") ->
                "https://www.facebook.com/${trimmed.removePrefix("/")}"
            else -> trimmed
        }

        val withoutQuery = withHost.split('?')[0].split('#')[0]
        val itemId = extractItemId(withoutQuery)
        return if (itemId != null) canonicalItemUrl(itemId) else withoutQuery
    }

    fun extractFromText(text: String): String? {
        if (text.isBlank()) return null
        FULL_URL.find(text)?.value?.let { return normalize(it) }
        extractItemId(text)?.let { return canonicalItemUrl(it) }
        ANY_HTTP.find(text)?.value?.let { return normalize(it) }
        return null
    }

    fun resolve(listing: MarketplaceListing): String? {
        listing.sourceUrl?.let { normalize(it) }?.let { return it }
        extractFromText(listing.descriptionText)?.let { return it }
        extractFromText(listing.title)?.let { return it }
        return null
    }

    fun withResolvedUrl(listing: MarketplaceListing): MarketplaceListing {
        val resolved = resolve(listing)
        return if (resolved != null && listing.sourceUrl != resolved) {
            listing.copy(sourceUrl = resolved)
        } else {
            listing
        }
    }
}
