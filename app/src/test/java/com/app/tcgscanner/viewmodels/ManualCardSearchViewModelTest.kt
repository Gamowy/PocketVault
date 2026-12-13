package com.app.tcgscanner.viewmodels

import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.services.TcgDexFetch
import com.app.tcgscanner.testing.MainDispatcherRule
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ManualCardSearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val jsonCodec = TcgDexFetch.createDefaultJsonCodec()

    private fun createFetcher(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "[]",
    ): TcgDexFetch {
        val engine = MockEngine {
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) {
                json(jsonCodec)
            }
        }
        return TcgDexFetch(cachedCardDao = null, jsonCodec = jsonCodec, client = client)
    }

    @Test
    fun localSearch_loadsCatalogRanksExactMatchesFirstAndSupportsMultiToken() = runBlocking {
        val catalog = listOf(
            CardMeta("sv03.5-199", "Charizard ex", "sv03.5", "151", "199"),
            CardMeta("base1-4", "Charizard", "base1", "Base Set", "4"),
            CardMeta("base1-58", "Pikachu", "base1", "Base Set", "58"),
            CardMeta("swsh3-136", "Furret", "swsh3", "Darkness Ablaze", "136"),
        )
        val viewModel = ManualCardSearchViewModel(
            cardCatalogLoader = { catalog },
            tcgDexFetch = createFetcher(),
        )

        val loadedState = withTimeout(5.seconds) {
            viewModel.uiState.first { !it.isLoadingCatalog }
        }
        assertEquals(4, loadedState.totalLocalCards)
        assertEquals(3, loadedState.availableSets.size)

        viewModel.updateQuery("Charizard")
        val nameSearch = withTimeout(5.seconds) {
            viewModel.uiState.first { it.results.size == 2 }
        }
        // Exact name match ("Charizard") should rank ahead of prefix match ("Charizard ex")
        assertEquals("base1-4", nameSearch.results.first().cardId)

        // Multi-token query ("charizard 151") narrows to Charizard ex from 151
        viewModel.updateQuery("charizard 151")
        val multiToken = withTimeout(5.seconds) {
            viewModel.uiState.first { it.results.size == 1 }
        }
        assertEquals("sv03.5-199", multiToken.results.single().cardId)
    }

    @Test
    fun selectSet_withEmptyQuery_listsCardsInNumericLocalIdOrder() = runBlocking {
        val catalog = listOf(
            CardMeta("base1-58", "Pikachu", "base1", "Base Set", "58"),
            CardMeta("base1-10", "Mewtwo", "base1", "Base Set", "10"),
            CardMeta("base1-4", "Charizard", "base1", "Base Set", "4"),
        )
        val viewModel = ManualCardSearchViewModel(
            cardCatalogLoader = { catalog },
            tcgDexFetch = createFetcher(),
        )
        withTimeout(5.seconds) { viewModel.uiState.first { !it.isLoadingCatalog } }

        viewModel.selectSet("base1")
        val setState = withTimeout(5.seconds) {
            viewModel.uiState.first { it.results.size == 3 }
        }
        assertEquals(listOf("4", "10", "58"), setState.results.map { it.localId })
    }

    @Test
    fun onlineSearch_fetchesFromTcgDexAndHandlesErrors() = runBlocking {
        val briefs = listOf(
            TestFixtures.tcgDexBriefDto(id = "base1-4", localId = "4", name = "Charizard"),
            TestFixtures.tcgDexBriefDto(id = "xy12-11", localId = "11", name = "Charizard"),
        )
        val viewModel = ManualCardSearchViewModel(
            cardCatalogLoader = { TestFixtures.sampleCatalog },
            tcgDexFetch = createFetcher(body = jsonCodec.encodeToString(briefs)),
        )
        withTimeout(5.seconds) { viewModel.uiState.first { !it.isLoadingCatalog } }

        viewModel.updateQuery("Charizard")
        viewModel.selectSource(ManualSearchSource.ONLINE)

        val onlineState = withTimeout(5.seconds) {
            viewModel.uiState.first {
                it.source == ManualSearchSource.ONLINE && !it.isSearchingOnline && it.results.isNotEmpty()
            }
        }
        assertEquals(2, onlineState.results.size)
        assertTrue(onlineState.results.all { it.isFromOnline })
        // Known set from local catalog gets full name; unknown set uses uppercase set code
        assertEquals("Base Set", onlineState.results[0].setName)
        assertEquals("XY12", onlineState.results[1].setName)
        assertNull(onlineState.onlineError)

        // Error case
        val failingVm = ManualCardSearchViewModel(
            cardCatalogLoader = { emptyList() },
            tcgDexFetch = createFetcher(status = HttpStatusCode.ServiceUnavailable, body = "{}"),
        )
        withTimeout(5.seconds) { failingVm.uiState.first { !it.isLoadingCatalog } }

        failingVm.updateQuery("Pikachu")
        failingVm.selectSource(ManualSearchSource.ONLINE)

        val errorState = withTimeout(5.seconds) {
            failingVm.uiState.first { it.onlineError != null }
        }
        assertNotNull(errorState.onlineError)
        assertFalse(errorState.isSearchingOnline)
    }

    @Test
    fun isOnlineQueryReady_validatesMinimumQueryRules() {
        assertFalse(ManualCardSearchViewModel.isOnlineQueryReady(""))
        assertFalse(ManualCardSearchViewModel.isOnlineQueryReady(" "))
        assertFalse(ManualCardSearchViewModel.isOnlineQueryReady("a"))
        assertFalse(ManualCardSearchViewModel.isOnlineQueryReady("#"))
        assertTrue(ManualCardSearchViewModel.isOnlineQueryReady("4"))
        assertTrue(ManualCardSearchViewModel.isOnlineQueryReady("#4"))
        assertTrue(ManualCardSearchViewModel.isOnlineQueryReady("me"))
    }
}
