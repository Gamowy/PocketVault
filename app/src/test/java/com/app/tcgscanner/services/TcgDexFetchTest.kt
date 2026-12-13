package com.app.tcgscanner.services

import com.app.tcgscanner.testing.FakeCachedCardDao
import com.app.tcgscanner.testing.TestFixtures
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class TcgDexFetchTest {

    private val jsonCodec = TcgDexFetch.createDefaultJsonCodec()

    private fun createMockClient(
        handler: suspend (io.ktor.client.request.HttpRequestData) -> Pair<HttpStatusCode, String>,
    ): HttpClient {
        val engine = MockEngine { request ->
            val (status, body) = handler(request)
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        return HttpClient(engine) {
            install(ContentNegotiation) {
                json(jsonCodec)
            }
        }
    }

    @Test
    fun fetchCardAsync_cachesInMemoryAndRoomAndAvoidsDuplicateHttpCalls() = runTest {
        val dto = TestFixtures.tcgDexCardDto()
        val requestCount = AtomicInteger(0)
        val nowMs = 1_000_000L
        val dao = FakeCachedCardDao()

        val client = createMockClient {
            requestCount.incrementAndGet()
            HttpStatusCode.OK to jsonCodec.encodeToString(dto)
        }
        val fetcher = TcgDexFetch(
            cachedCardDao = dao,
            jsonCodec = jsonCodec,
            client = client,
            clock = { nowMs },
        )

        val first = fetcher.fetchCardAsync(dto.id)
        val second = fetcher.fetchCardAsync(dto.id)

        assertNotNull(first)
        assertEquals(dto.name, first?.name)
        assertEquals(first, second)
        assertEquals(1, requestCount.get())
        assertTrue(dto.id in dao.currentEntries)

        // New instance with empty memory cache reads fresh entry from Room without hitting HTTP
        val secondFetcher = TcgDexFetch(
            cachedCardDao = dao,
            jsonCodec = jsonCodec,
            client = client,
            clock = { nowMs + 10_000L },
        )
        val fromDisk = secondFetcher.fetchCardAsync(dto.id)
        assertEquals(dto.name, fromDisk?.name)
        assertEquals(1, requestCount.get())
    }

    @Test
    fun fetchCardAsync_fallsBackToStaleDiskCacheWhenNetworkFails() = runTest {
        val dto = TestFixtures.tcgDexCardDto()
        val dao = FakeCachedCardDao()
        var nowMs = 1_000_000L
        var shouldFail = false

        val client = createMockClient {
            if (shouldFail) {
                HttpStatusCode.InternalServerError to "{}"
            } else {
                HttpStatusCode.OK to jsonCodec.encodeToString(dto)
            }
        }
        val fetcher = TcgDexFetch(
            cachedCardDao = dao,
            jsonCodec = jsonCodec,
            client = client,
            cacheTtlMs = 60_000L,
            clock = { nowMs },
        )

        assertNotNull(fetcher.fetchCardAsync(dto.id))

        // Expire cache and simulate server failure
        nowMs += 120_000L
        shouldFail = true

        val fallback = fetcher.fetchCardAsync(dto.id)
        assertNotNull(fallback)
        assertEquals(dto.id, fallback?.id)
    }

    @Test
    fun fetchCardAsync_deduplicatesConcurrentInFlightRequests() = runTest {
        val dto = TestFixtures.tcgDexCardDto()
        val requestCount = AtomicInteger(0)
        val client = createMockClient {
            requestCount.incrementAndGet()
            HttpStatusCode.OK to jsonCodec.encodeToString(dto)
        }
        val fetcher = TcgDexFetch(
            cachedCardDao = FakeCachedCardDao(),
            jsonCodec = jsonCodec,
            client = client,
        )

        val results = listOf(
            async { fetcher.fetchCardAsync(dto.id) },
            async { fetcher.fetchCardAsync(dto.id) },
            async { fetcher.fetchCardAsync(dto.id) },
        ).awaitAll()

        assertTrue(results.all { it?.id == dto.id })
        assertEquals(1, requestCount.get())
    }

    @Test
    fun clearCache_removesMemoryAndRoomEntries() = runTest {
        val dto = TestFixtures.tcgDexCardDto()
        val dao = FakeCachedCardDao()
        val requestCount = AtomicInteger(0)
        val client = createMockClient {
            requestCount.incrementAndGet()
            HttpStatusCode.OK to jsonCodec.encodeToString(dto)
        }
        val fetcher = TcgDexFetch(cachedCardDao = dao, jsonCodec = jsonCodec, client = client)

        assertNotNull(fetcher.fetchCardAsync(dto.id))
        assertEquals(1, dao.currentEntries.size)

        fetcher.clearCache()
        assertTrue(dao.currentEntries.isEmpty())

        assertNotNull(fetcher.fetchCardAsync(dto.id))
        assertEquals(2, requestCount.get())
    }

    @Test
    fun searchCardsAsync_routesNumberIdAndNameQueriesSmartly() = runTest {
        val seenParams = mutableListOf<Pair<String?, String?>>()
        val brief = TestFixtures.tcgDexBriefDto()
        val client = createMockClient { request ->
            val nameParam = request.url.parameters["name"]
            val idParam = request.url.parameters["id"]
            val localIdParam = request.url.parameters["localId"]
            when {
                localIdParam != null -> seenParams += "localId" to localIdParam
                idParam != null -> seenParams += "id" to idParam
                nameParam != null -> seenParams += "name" to nameParam
            }
            HttpStatusCode.OK to jsonCodec.encodeToString(listOf(brief))
        }
        val fetcher = TcgDexFetch(cachedCardDao = null, jsonCodec = jsonCodec, client = client)

        assertTrue(fetcher.searchCardsAsync("#136").isSuccess)
        assertTrue(fetcher.searchCardsAsync("swsh3-136").isSuccess)
        assertTrue(fetcher.searchCardsAsync("Ho-Oh").isSuccess)
        assertTrue(fetcher.searchCardsAsync("Charizard").isSuccess)

        assertEquals(
            listOf(
                "localId" to "136",
                "id" to "swsh3-136",
                "name" to "Ho-Oh",
                "name" to "Charizard",
            ),
            seenParams,
        )
    }

    @Test
    fun searchCardsAsync_handles404AsEmptyAnd500AsFailure() = runTest {
        var statusToReturn = HttpStatusCode.NotFound
        val client = createMockClient {
            statusToReturn to "[]"
        }
        val fetcher = TcgDexFetch(cachedCardDao = null, jsonCodec = jsonCodec, client = client)

        val notFoundResult = fetcher.searchCardsAsync("NonExistentCard")
        assertTrue(notFoundResult.isSuccess)
        assertEquals(emptyList<TcgDexCardBriefDto>(), notFoundResult.getOrNull())

        statusToReturn = HttpStatusCode.InternalServerError
        val serverErrorResult = fetcher.searchCardsAsync("AnotherCard")
        assertTrue(serverErrorResult.isFailure)
    }

    @Test
    fun dtoResolvers_buildExpectedImageDetailAndPricingModels() {
        val dto = TestFixtures.tcgDexCardDto()

        assertEquals(
            "https://assets.tcgdex.net/en/swsh/swsh3/136/high.webp",
            dto.resolveImageUrl(highQuality = true),
        )
        assertEquals(
            "https://assets.tcgdex.net/en/swsh/swsh3/136/low.webp",
            dto.resolveImageUrl(highQuality = false),
        )

        val detail = dto.resolveCardDetailInfo()
        assertEquals("Furret", detail.name)
        assertEquals("swsh3", detail.set?.id)
        assertEquals(189, detail.set?.officialCount)

        val pricing = dto.resolveCardPricing()
        assertNotNull(pricing)
        assertEquals(0.25f, pricing?.cardmarket?.normal?.trend)
        assertEquals(0.29f, pricing?.tcgplayer?.primaryVariant?.market)

        val briefNoImage = TestFixtures.tcgDexBriefDto(image = null)
        assertNull(briefNoImage.resolveImageUrl())
    }
}
