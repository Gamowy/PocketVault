package com.app.tcgscanner.services

import android.util.Log
import com.app.tcgscanner.models.CardDetailInfo
import com.app.tcgscanner.models.CardMarketPriceVariant
import com.app.tcgscanner.models.CardMarketPricing
import com.app.tcgscanner.models.CardPricing
import com.app.tcgscanner.models.CardSetInfo
import com.app.tcgscanner.models.TcgPlayerPriceVariant
import com.app.tcgscanner.models.TcgPlayerPricing
import com.app.tcgscanner.models.TcgPlayerVariantType
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Serializable
data class TcgDexCardDto(
    val id: String,
    val localId: String,
    val name: String,
    val category: String? = null,
    val image: String? = null,
    val illustrator: String? = null,
    val rarity: String? = null,
    val set: TcgDexSetResumeDto? = null,
    val types: List<String>? = null,
    val stage: String? = null,
    val evolveFrom: String? = null,
    val description: String? = null,
    val pricing: TcgDexPricingDto? = null,
)

@Serializable
data class TcgDexSetResumeDto(
    val id: String,
    val name: String,
    val logo: String? = null,
    val symbol: String? = null,
    val cardCount: TcgDexCardCountDto? = null,
)

@Serializable
data class TcgDexCardCountDto(
    val official: Int? = null,
    val total: Int? = null,
)

@Serializable
data class TcgDexPricingDto(
    val cardmarket: TcgDexCardMarketDto? = null,
    val tcgplayer: TcgDexTcgPlayerDto? = null,
)

@Serializable
data class TcgDexCardMarketDto(
    val updated: String? = null,
    val unit: String? = null,
    val avg: Float? = null,
    val low: Float? = null,
    val trend: Float? = null,
    val avg1: Float? = null,
    val avg7: Float? = null,
    val avg30: Float? = null,
    @SerialName("avg-holo") val avgHolo: Float? = null,
    @SerialName("low-holo") val lowHolo: Float? = null,
    @SerialName("trend-holo") val trendHolo: Float? = null,
    @SerialName("avg1-holo") val avg1Holo: Float? = null,
    @SerialName("avg7-holo") val avg7Holo: Float? = null,
    @SerialName("avg30-holo") val avg30Holo: Float? = null,
)

@Serializable
data class TcgDexTcgPlayerDto(
    val updated: String? = null,
    val unit: String? = null,
    val normal: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("holofoil") val holofoil: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("reverse-holofoil") val reverseHolofoil: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("1st-edition") val firstEdition: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("1st-edition-normal") val firstEditionNormal: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("1st-edition-holofoil") val firstEditionHolofoil: TcgDexTcgPlayerVariantDto? = null,
    val unlimited: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("unlimited-normal") val unlimitedNormal: TcgDexTcgPlayerVariantDto? = null,
    @SerialName("unlimited-holofoil") val unlimitedHolofoil: TcgDexTcgPlayerVariantDto? = null,
)

@Serializable
data class TcgDexTcgPlayerVariantDto(
    val lowPrice: Float? = null,
    val midPrice: Float? = null,
    val highPrice: Float? = null,
    val marketPrice: Float? = null,
    val directLowPrice: Float? = null,
)

class TcgDexFetch(
    private val language: String = "en",
) {
    private val cardCache = ConcurrentHashMap<String, TcgDexCardDto>()
    private val client = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(10, TimeUnit.SECONDS)
                readTimeout(15, TimeUnit.SECONDS)
            }
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                },
            )
        }
    }

    suspend fun fetchCardAsync(cardId: String): TcgDexCardDto? {
        cardCache[cardId]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = "$BASE_URL/$language/cards/${cardId.encodeURLPathPart()}"
                val response = client.get(url)
                if (!response.status.isSuccess()) {
                    Log.w(TAG, "TCGdex HTTP ${response.status.value} for id=$cardId")
                    return@runCatching null
                }
                response.body<TcgDexCardDto>().also { fetched ->
                    cardCache[cardId] = fetched
                }
            }.onFailure { error ->
                Log.w(TAG, "Failed to fetch TCGdex card for id=$cardId", error)
            }.getOrNull()
        }
    }

    fun close() {
        client.close()
    }

    private companion object {
        const val TAG = "TcgDexFetch"
        const val BASE_URL = "https://api.tcgdex.net/v2"
    }
}

fun TcgDexCardDto.resolveImageUrl(
    highQuality: Boolean = true,
    extension: String = "webp",
): String? = image?.takeIf { it.isNotBlank() }?.let { baseUrl ->
    val quality = if (highQuality) "high" else "low"
    "$baseUrl/$quality.$extension"
}

fun TcgDexCardDto.resolveCardDetailInfo(): CardDetailInfo {
    val setResume = set
    val setInfo = CardSetInfo(
        id = setResume?.id ?: id.substringBefore("-"),
        name = setResume?.name.orEmpty(),
        logoUrl = setResume?.logo?.takeIf { it.isNotBlank() }?.let { "$it.webp" },
        symbolUrl = setResume?.symbol?.takeIf { it.isNotBlank() }?.let { "$it.webp" },
        officialCount = setResume?.cardCount?.official?.takeIf { it > 0 },
        totalCount = setResume?.cardCount?.total?.takeIf { it > 0 },
    )
    return CardDetailInfo(
        id = id,
        localId = localId,
        name = name,
        category = category?.takeIf { it.isNotBlank() },
        illustrator = illustrator?.takeIf { it.isNotBlank() },
        rarity = rarity?.takeIf { it.isNotBlank() },
        set = setInfo,
        types = types.orEmpty().filter { it.isNotBlank() },
        stage = stage?.takeIf { it.isNotBlank() },
        evolveFrom = evolveFrom?.takeIf { it.isNotBlank() },
        description = description?.takeIf { it.isNotBlank() },
    )
}

fun TcgDexCardDto.resolveCardMarketPricing(): CardMarketPricing? {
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

fun TcgDexCardDto.resolveTcgPlayerPricing(): TcgPlayerPricing? {
    val tp = pricing?.tcgplayer ?: return null
    val variants = listOfNotNull(
        tp.normal.toVariant(TcgPlayerVariantType.NORMAL),
        tp.holofoil.toVariant(TcgPlayerVariantType.HOLOFOIL),
        tp.reverseHolofoil.toVariant(TcgPlayerVariantType.REVERSE_HOLOFOIL),
        (tp.firstEdition ?: tp.firstEditionNormal).toVariant(TcgPlayerVariantType.FIRST_EDITION),
        tp.firstEditionHolofoil.toVariant(TcgPlayerVariantType.FIRST_EDITION_HOLOFOIL),
        (tp.unlimited ?: tp.unlimitedNormal).toVariant(TcgPlayerVariantType.UNLIMITED),
        tp.unlimitedHolofoil.toVariant(TcgPlayerVariantType.UNLIMITED_HOLOFOIL),
    )
    return TcgPlayerPricing(
        currency = tp.unit?.takeIf { it.isNotBlank() } ?: "USD",
        updated = tp.updated?.takeIf { it.isNotBlank() },
        variants = variants,
    ).takeIf { it.hasAnyPrice }
}

fun TcgDexCardDto.resolveCardPricing(): CardPricing? {
    val cardmarket = resolveCardMarketPricing()
    val tcgplayer = resolveTcgPlayerPricing()
    return CardPricing(
        cardmarket = cardmarket,
        tcgplayer = tcgplayer,
    ).takeIf { it.hasAnyPrice }
}

private fun TcgDexTcgPlayerVariantDto?.toVariant(
    type: TcgPlayerVariantType,
): TcgPlayerPriceVariant? {
    if (this == null) return null
    return TcgPlayerPriceVariant(
        type = type,
        market = marketPrice,
        low = lowPrice,
        mid = midPrice,
        high = highPrice,
        directLow = directLowPrice,
    ).takeIf { it.hasAnyPrice }
}
