package com.app.tcgscanner.services

import android.util.Log
import com.app.tcgscanner.core.db.CachedCardDao
import com.app.tcgscanner.core.db.CachedCardEntity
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
import io.ktor.client.request.parameter
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

@Serializable
data class TcgDexCardBriefDto(
    val id: String,
    val localId: String,
    val name: String,
    val image: String? = null,
)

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
    private val cachedCardDao: CachedCardDao? = null,
    private val jsonCodec: Json = createDefaultJsonCodec(),
    private val client: HttpClient = createDefaultHttpClient(jsonCodec),
    private val language: String = "en",
    private val cacheTtlMs: Long = CACHE_TTL_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private data class MemoryCacheEntry(
        val card: TcgDexCardDto,
        val fetchedAtMs: Long,
    )

    private val memoryCache = ConcurrentHashMap<String, MemoryCacheEntry>()
    private val searchMemoryCache = ConcurrentHashMap<String, List<TcgDexCardBriefDto>>()
    private val inFlightRequests = ConcurrentHashMap<String, CompletableDeferred<TcgDexCardDto?>>()
    private val cacheGeneration = AtomicLong(0L)

    fun observeCachedCardCount(): Flow<Int> = cachedCardDao?.observeCount() ?: flowOf(0)

    suspend fun clearCache() {
        cacheGeneration.incrementAndGet()
        memoryCache.clear()
        searchMemoryCache.clear()
        withContext(Dispatchers.IO) {
            runCatching { cachedCardDao?.clearAll() }
                .onFailure { error ->
                    Log.w(TAG, "Failed to clear Room card cache", error)
                }
        }
    }

    suspend fun fetchCardAsync(
        cardId: String,
        forceRefresh: Boolean = false,
    ): TcgDexCardDto? {
        val startGeneration = cacheGeneration.get()
        val now = clock()
        if (!forceRefresh) {
            memoryCache[cardId]?.let { entry ->
                if (now - entry.fetchedAtMs < cacheTtlMs) {
                    return entry.card
                }
            }
        }

        val deferred = CompletableDeferred<TcgDexCardDto?>()
        val existing = inFlightRequests.putIfAbsent(cardId, deferred)
        if (existing != null) {
            return existing.await()
        }

        return try {
            val result = withContext(Dispatchers.IO) {
                fetchFromDiskOrNetwork(
                    cardId = cardId,
                    forceRefresh = forceRefresh,
                    now = clock(),
                    startGeneration = startGeneration,
                )
            }
            deferred.complete(result)
            result
        } finally {
            inFlightRequests.remove(cardId, deferred)
            if (!deferred.isCompleted) {
                deferred.complete(null)
            }
        }
    }

    private suspend fun fetchFromDiskOrNetwork(
        cardId: String,
        forceRefresh: Boolean,
        now: Long,
        startGeneration: Long,
    ): TcgDexCardDto? {
        val dao = cachedCardDao
        var staleFallback: TcgDexCardDto? = null

        if (!forceRefresh && dao != null) {
            val cachedEntity = runCatching { dao.getById(cardId) }
                .onFailure { error ->
                    Log.w(TAG, "Failed to read cached card id=$cardId from Room", error)
                }
                .getOrNull()

            if (cachedEntity != null) {
                val decoded = runCatching {
                    jsonCodec.decodeFromString<TcgDexCardDto>(cachedEntity.payloadJson)
                }.onFailure { error ->
                    Log.w(TAG, "Failed to decode cached card id=$cardId", error)
                }.getOrNull()

                if (decoded != null) {
                    if (now - cachedEntity.fetchedAtMs < cacheTtlMs) {
                        memoryCache[cardId] = MemoryCacheEntry(
                            card = decoded,
                            fetchedAtMs = cachedEntity.fetchedAtMs,
                        )
                        return decoded
                    }
                    staleFallback = decoded
                }
            }
        }

        val networkCard = runCatching {
            val url = "$BASE_URL/$language/cards/${cardId.encodeURLPathPart()}"
            val response = client.get(url)
            if (!response.status.isSuccess()) {
                Log.w(TAG, "TCGdex HTTP ${response.status.value} for id=$cardId")
                return@runCatching null
            }
            response.body<TcgDexCardDto>()
        }.onFailure { error ->
            Log.w(TAG, "Failed to fetch TCGdex card for id=$cardId", error)
        }.getOrNull()

        if (networkCard != null) {
            val fetchedAt = clock()
            if (cacheGeneration.get() == startGeneration) {
                memoryCache[cardId] = MemoryCacheEntry(card = networkCard, fetchedAtMs = fetchedAt)
                if (dao != null) {
                    runCatching {
                        dao.upsert(networkCard.toCachedEntity(jsonCodec, fetchedAt))
                        dao.pruneToLimit(MAX_CACHED_CARDS)
                    }.onFailure { error ->
                        Log.w(TAG, "Failed to persist cached card id=$cardId to Room", error)
                    }
                }
            }
            return networkCard
        }

        return staleFallback
    }

    suspend fun searchCardsAsync(
        query: String,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): Result<List<TcgDexCardBriefDto>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())

        val cacheKey = "${trimmed.lowercase()}|$limit"
        searchMemoryCache[cacheKey]?.let { cached ->
            return Result.success(cached)
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val results = when {
                    trimmed.startsWith("#") -> {
                        val number = trimmed.removePrefix("#").trim()
                        if (number.isEmpty()) emptyList() else executeCardSearch("localId", number, limit)
                    }

                    trimmed.all { it.isDigit() } -> {
                        executeCardSearch("localId", trimmed, limit)
                    }

                    LOOKS_LIKE_CARD_ID_REGEX.matches(trimmed) -> {
                        executeCardSearch("id", trimmed.lowercase(), limit)
                            .ifEmpty { executeCardSearch("name", trimmed, limit) }
                    }

                    else -> {
                        executeCardSearch("name", trimmed, limit)
                    }
                }
                if (searchMemoryCache.size >= MAX_SEARCH_CACHE_ENTRIES) {
                    searchMemoryCache.clear()
                }
                searchMemoryCache[cacheKey] = results
                results
            }.onFailure { error ->
                Log.w(TAG, "Failed to search TCGdex cards for query='$trimmed'", error)
            }
        }
    }

    private suspend fun executeCardSearch(
        paramName: String,
        paramValue: String,
        limit: Int,
    ): List<TcgDexCardBriefDto> {
        val response = client.get("$BASE_URL/$language/cards") {
            parameter(paramName, paramValue)
            parameter("pagination:page", 1)
            parameter("pagination:itemsPerPage", limit)
        }
        if (!response.status.isSuccess()) {
            if (response.status.value == 404) return emptyList()
            error("TCGdex HTTP ${response.status.value}")
        }
        return response.body<List<TcgDexCardBriefDto>>()
    }

    fun close() {
        client.close()
    }

    companion object {
        const val CACHE_TTL_MS: Long = 24L * 60L * 60L * 1000L
        const val DEFAULT_SEARCH_LIMIT: Int = 40
        private const val MAX_CACHED_CARDS = 500
        private const val MAX_SEARCH_CACHE_ENTRIES = 60
        private const val TAG = "TcgDexFetch"
        private const val BASE_URL = "https://api.tcgdex.net/v2"
        private val LOOKS_LIKE_CARD_ID_REGEX = Regex("^[A-Za-z0-9.]+-[0-9A-Za-z]*\\d[0-9A-Za-z]*$")

        fun createDefaultJsonCodec(): Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun createDefaultHttpClient(jsonCodec: Json = createDefaultJsonCodec()): HttpClient =
            HttpClient(OkHttp) {
                engine {
                    config {
                        connectTimeout(10, TimeUnit.SECONDS)
                        readTimeout(15, TimeUnit.SECONDS)
                    }
                }
                install(ContentNegotiation) {
                    json(jsonCodec)
                }
            }
    }
}

private fun TcgDexCardDto.toCachedEntity(
    json: Json,
    fetchedAtMs: Long,
): CachedCardEntity {
    val cardmarketPricing = resolveCardMarketPricing()
    val cardmarketPrimary = cardmarketPricing?.let { cm ->
        val variant = if (cm.normal.hasAnyPrice) cm.normal else cm.holo
        variant.primaryPrice
    }
    val tcgplayerPrimary = resolveTcgPlayerPricing()?.primaryVariant?.primaryPrice

    return CachedCardEntity(
        cardId = id,
        name = name,
        setId = set?.id ?: id.substringBefore("-"),
        setName = set?.name.orEmpty(),
        localId = localId,
        rarity = rarity?.takeIf { it.isNotBlank() },
        cardmarketPrice = cardmarketPrimary,
        tcgplayerPrice = tcgplayerPrimary,
        payloadJson = json.encodeToString(this),
        fetchedAtMs = fetchedAtMs,
    )
}

fun TcgDexCardBriefDto.resolveImageUrl(
    highQuality: Boolean = false,
    extension: String = "webp",
): String? = image?.takeIf { it.isNotBlank() }?.let { baseUrl ->
    val quality = if (highQuality) "high" else "low"
    "$baseUrl/$quality.$extension"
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
