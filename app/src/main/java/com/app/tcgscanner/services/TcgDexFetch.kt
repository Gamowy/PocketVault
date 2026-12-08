package com.app.tcgscanner.services

import android.util.Log
import com.app.tcgscanner.models.CardMarketPriceVariant
import com.app.tcgscanner.models.CardMarketPricing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.tcgdex.sdk.Extension
import net.tcgdex.sdk.Quality
import net.tcgdex.sdk.TCGdex
import net.tcgdex.sdk.models.Card
import java.util.concurrent.ConcurrentHashMap

class TcgDexFetch {
    private val api = TCGdex("en")
    private val fetchLock = Any()
    private val cardCache = ConcurrentHashMap<String, Card>()

    fun fetchCard(cardId: String): Card? {
        cardCache[cardId]?.let { return it }
        return synchronized(fetchLock) {
            cardCache[cardId] ?: api.fetchCard(cardId)?.also { fetched ->
                cardCache[cardId] = fetched
            }
        }
    }

    suspend fun fetchCardAsync(cardId: String): Card? = withContext(Dispatchers.IO) {
        runCatching { fetchCard(cardId) }
            .onFailure { error ->
                Log.w(TAG, "Failed to fetch TCGdex card for id=$cardId", error)
            }
            .getOrNull()
    }

    private companion object {
        const val TAG = "TcgDexFetch"
    }
}

fun Card.resolveImageUrl(
    quality: Quality = Quality.HIGH,
    extension: Extension = Extension.WEBP,
): String? = image?.takeIf { it.isNotBlank() }?.let { getImageUrl(quality, extension) }

fun Card.resolveCardMarketPricing(): CardMarketPricing? {
    val cm = pricing?.cardmarket ?: return null
    val normal = CardMarketPriceVariant(
        trend = cm.trend,
        low = cm.low,
        avg = cm.avg,
        avg1 = cm.avg1,
        avg7 = cm.avg7,
        avg30 = cm.avg30,
    )
    val holo = CardMarketPriceVariant(
        trend = cm.trendHolo,
        low = cm.lowHolo,
        avg = cm.avgHolo,
        avg1 = cm.avg1Holo,
        avg7 = cm.avg7Holo,
        avg30 = cm.avg30Holo,
    )
    return CardMarketPricing(
        currency = cm.unit?.takeIf { it.isNotBlank() } ?: "EUR",
        updated = cm.updated?.takeIf { it.isNotBlank() },
        normal = normal,
        holo = holo,
    ).takeIf { it.hasAnyPrice }
}
