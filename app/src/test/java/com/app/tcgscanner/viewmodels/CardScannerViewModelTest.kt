package com.app.tcgscanner.viewmodels

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.app.tcgscanner.core.ml.CardEmbedder
import com.app.tcgscanner.core.ml.CardEmbedderFactory
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.repositories.CardIndexData
import com.app.tcgscanner.services.TcgDexFetch
import com.app.tcgscanner.testing.FakeCachedCardDao
import com.app.tcgscanner.testing.FakeCardEmbeddingEngine
import com.app.tcgscanner.testing.MainDispatcherRule
import com.app.tcgscanner.testing.TestFixtures
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.LiteRtException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class CardScannerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val jsonCodec = TcgDexFetch.createDefaultJsonCodec()

    private fun createSyntheticIndex(): CardIndexData {
        val cards = TestFixtures.sampleCatalog
        return CardIndexData(
            cards = cards,
            embeddings = FloatArray(cards.size * CardEmbedder.EMB_DIM),
            phashFull = LongArray(cards.size * 4),
            phashArt = LongArray(cards.size * 4),
        )
    }

    private fun createMockFetcher(
        dao: FakeCachedCardDao = FakeCachedCardDao(),
        dtoBody: String = jsonCodec.encodeToString(TestFixtures.tcgDexCardDto()),
        status: HttpStatusCode = HttpStatusCode.OK,
    ): TcgDexFetch {
        val engine = MockEngine {
            respond(
                content = dtoBody,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) {
                json(jsonCodec)
            }
        }
        return TcgDexFetch(cachedCardDao = dao, jsonCodec = jsonCodec, client = client)
    }

    @Test
    fun load_fallsBackFromGpuToCpuWhenGpuThrowsLiteRtException() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val requestedAccelerators = mutableListOf<Accelerator>()
        val embedderFactory = CardEmbedderFactory { accelerator ->
            requestedAccelerators += accelerator
            if (accelerator == Accelerator.GPU) {
                throw LiteRtException(1, "GPU unavailable")
            }
            FakeCardEmbeddingEngine()
        }

        val viewModel = CardScannerViewModel(
            app = app,
            tcgDexFetch = createMockFetcher(),
            cardIndexLoader = { createSyntheticIndex() },
            cardEmbedderFactory = embedderFactory,
        )

        viewModel.load(preferred = Accelerator.GPU)

        val readyState = withTimeout(5.seconds) {
            viewModel.uiState.first { it.ready }
        }
        assertEquals(listOf(Accelerator.GPU, Accelerator.CPU), requestedAccelerators)
        assertEquals(Accelerator.CPU, readyState.accelerator)
        assertEquals(TestFixtures.sampleCatalog.size, readyState.totalIndexedCards)
        assertEquals(TestFixtures.furretMeta, viewModel.findCardMeta(TestFixtures.furretMeta.id))
        assertNull(viewModel.findCardMeta("unknown-999"))
    }

    @Test
    fun loadCardDetailsAndClearCache_updateImagesPricingAndDetailsState() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dao = FakeCachedCardDao()
        val viewModel = CardScannerViewModel(
            app = app,
            tcgDexFetch = createMockFetcher(dao = dao),
            cardIndexLoader = { createSyntheticIndex() },
            cardEmbedderFactory = { FakeCardEmbeddingEngine() },
        )

        val cardId = TestFixtures.furretMeta.id
        viewModel.loadCardDetails(cardId)

        val loadedState = withTimeout(5.seconds) {
            viewModel.uiState.first { it.cardDetails[cardId] is CardDetailsState.Loaded }
        }
        assertTrue(loadedState.cardImages[cardId] is CardImageState.Loaded)
        assertTrue(loadedState.cardPricing[cardId] is CardPricingState.Loaded)
        assertNotNull(dao.currentEntries[cardId])

        viewModel.clearCardCache()
        val clearedState = withTimeout(5.seconds) {
            viewModel.uiState.first { it.cardDetails.isEmpty() }
        }
        assertTrue(clearedState.cardImages.isEmpty())
        assertTrue(clearedState.cardPricing.isEmpty())
        withTimeout(5.seconds) {
            dao.observeCount().first { it == 0 }
        }
        assertTrue(dao.currentEntries.isEmpty())
    }
}
