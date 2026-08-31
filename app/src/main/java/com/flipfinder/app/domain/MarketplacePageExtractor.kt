package com.flipfinder.app.domain

import com.flipfinder.app.data.model.MarketplaceListing
import com.flipfinder.app.data.model.VehicleType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Extracts listing cards from a Facebook Marketplace search page inside WebView.
 */
object MarketplacePageExtractor {

    val EXTRACT_LISTINGS_JS = """
        (function() {
          function normalizeMarketplaceUrl(href) {
            if (!href) return '';
            var raw = href.trim();
            if (raw.indexOf('/marketplace/item/') >= 0 && raw.indexOf('://') < 0) {
              raw = 'https://www.facebook.com' + (raw.charAt(0) === '/' ? raw : '/' + raw);
            }
            var match = raw.match(/marketplace\/item\/(\d+)/i);
            if (match) {
              return 'https://www.facebook.com/marketplace/item/' + match[1];
            }
            return raw.split('?')[0].split('#')[0];
          }

          const results = [];
          const seen = new Set();
          const anchors = document.querySelectorAll(
            'a[href*="/marketplace/item/"], a[href*="marketplace/item/"]'
          );
          for (const anchor of anchors) {
            const attrHref = anchor.getAttribute('href') || '';
            const resolvedHref = anchor.href || attrHref;
            const href = normalizeMarketplaceUrl(resolvedHref || attrHref);
            if (!href || seen.has(href)) continue;
            seen.add(href);
            let container = anchor;
            for (let i = 0; i < 6 && container.parentElement; i++) {
              container = container.parentElement;
            }
            const blockText = (container.innerText || anchor.innerText || '').trim();
            const lines = blockText.split('\n').map(l => l.trim()).filter(Boolean);
            const title = (anchor.innerText || lines[0] || 'Marketplace listing').trim();
            let priceText = null;
            for (const line of lines) {
              if (line.indexOf('$') >= 0) {
                priceText = line;
                break;
              }
            }
            results.push({
              url: href,
              title: title.substring(0, 200),
              priceText: priceText || blockText,
              blockText: blockText.substring(0, 1500)
            });
          }
          return JSON.stringify(results);
        })()
    """.trimIndent()

    val SCROLL_JS = "window.scrollBy(0, Math.floor(window.innerHeight * 0.85));"

    data class ParsedCard(
        val url: String,
        val title: String,
        val priceText: String,
        val blockText: String
    )

    fun decodeJsJson(raw: String?): List<ParsedCard> {
        if (raw.isNullOrBlank() || raw == "null") return emptyList()
        val json = unwrapJsString(raw)
        return try {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ParsedCard(
                            url = obj.optString("url"),
                            title = obj.optString("title"),
                            priceText = obj.optString("priceText"),
                            blockText = obj.optString("blockText")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun unwrapJsString(raw: String): String {
        if (raw.startsWith("\"") && raw.endsWith("\"")) {
            return raw.substring(1, raw.length - 1)
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\\\", "\\")
        }
        return raw
    }

    fun toListing(card: ParsedCard, hintType: VehicleType): MarketplaceListing? {
        val combined = buildString {
            append(card.title)
            append("\n")
            append(card.priceText)
            append("\n")
            append(card.blockText)
            append("\n")
            append(card.url)
        }
        val parser = MarketplaceImportParser()
        val result = parser.parse(combined)
        val listing = result.listing ?: return null
        val type = if (listing.vehicleType == VehicleType.OTHER) hintType else listing.vehicleType
        val rawUrl = card.url.ifBlank { listing.sourceUrl }
        val normalizedUrl = rawUrl?.let { ListingUrlResolver.normalize(it) }
        return ListingUrlResolver.withResolvedUrl(
            listing.copy(
                vehicleType = type,
                sourceUrl = normalizedUrl ?: rawUrl
            )
        )
    }

    fun buildSearchUrl(
        category: String,
        minPrice: Int,
        maxPrice: Int,
        query: String
    ): String {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        return "https://www.facebook.com/marketplace/category/$category" +
            "?minPrice=$minPrice&maxPrice=$maxPrice&query=$encoded"
    }
}
