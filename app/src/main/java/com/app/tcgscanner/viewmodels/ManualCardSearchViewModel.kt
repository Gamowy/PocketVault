package com.app.tcgscanner.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.repositories.CardCatalogLoader
import com.app.tcgscanner.services.TcgDexCardBriefDto
import com.app.tcgscanner.services.TcgDexFetch
import com.app.tcgscanner.services.resolveImageUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

enum class ManualSearchSource {
    LOCAL,
    ONLINE,
}

data class ManualSearchSetOption(
    val setId: String,
    val setName: String,
    val count: Int,
)

data class ManualSearchResultItem(
    val cardId: String,
    val name: String,
    val localId: String,
    val setId: String,
    val setName: String,
    val directImageLowUrl: String? = null,
    val directImageHighUrl: String? = null,
    val isFromOnline: Boolean = false,
) {
    fun toCardMeta(): CardMeta = CardMeta(
        id = cardId,
        name = name,
        set_id = setId,
        set_name = setName.ifBlank { setId.uppercase(Locale.ROOT) },
        localId = localId,
    )

    fun toDirectImageState(): CardImageState.Loaded? {
        val low = directImageLowUrl ?: return null
        val high = directImageHighUrl ?: low
        return CardImageState.Loaded(highResUrl = high, lowResUrl = low)
    }
}

data class ManualCardSearchUiState(
    val query: String = "",
    val source: ManualSearchSource = ManualSearchSource.LOCAL,
    val selectedSetId: String? = null,
    val availableSets: List<ManualSearchSetOption> = emptyList(),
    val totalLocalCards: Int = 0,
    val isLoadingCatalog: Boolean = true,
    val isSearchingOnline: Boolean = false,
    val onlineError: String? = null,
    val results: List<ManualSearchResultItem> = emptyList(),
    val totalMatchingCount: Int = 0,
)

class ManualCardSearchViewModel(
    private val cardCatalogLoader: CardCatalogLoader,
    private val tcgDexFetch: TcgDexFetch,
) : ViewModel() {

    private var localCatalog: List<CardMeta> = emptyList()
    private var setNamesById: Map<String, String> = emptyMap()
    private var searchJob: Job? = null

    private val _uiState = MutableStateFlow(ManualCardSearchUiState())
    val uiState: StateFlow<ManualCardSearchUiState> = _uiState.asStateFlow()

    init {
        loadCatalog()
    }

    private fun loadCatalog() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { cardCatalogLoader.load() }.getOrDefault(emptyList())
            }
            localCatalog = loaded

            val sets = loaded
                .groupBy { it.set_id }
                .map { (setId, group) ->
                    ManualSearchSetOption(
                        setId = setId,
                        setName = group.first().set_name.ifBlank { setId.uppercase(Locale.ROOT) },
                        count = group.size,
                    )
                }
                .sortedBy { it.setName.lowercase(Locale.ROOT) }

            setNamesById = sets.associate { it.setId to it.setName }

            _uiState.update { state ->
                state.copy(
                    availableSets = sets,
                    totalLocalCards = loaded.size,
                    isLoadingCatalog = false,
                )
            }

            if (_uiState.value.source == ManualSearchSource.LOCAL) {
                runLocalSearch()
            }
        }
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query, onlineError = null) }
        when (_uiState.value.source) {
            ManualSearchSource.LOCAL -> runLocalSearch()
            ManualSearchSource.ONLINE -> scheduleOnlineSearch(debounceMs = ONLINE_DEBOUNCE_MS)
        }
    }

    fun clearQuery() {
        updateQuery("")
    }

    fun selectSource(source: ManualSearchSource) {
        if (_uiState.value.source == source) return
        searchJob?.cancel()
        _uiState.update { state ->
            state.copy(
                source = source,
                isSearchingOnline = false,
                onlineError = null,
                results = emptyList(),
                totalMatchingCount = 0,
            )
        }
        when (source) {
            ManualSearchSource.LOCAL -> runLocalSearch()
            ManualSearchSource.ONLINE -> scheduleOnlineSearch(debounceMs = 0L)
        }
    }

    fun selectSet(setId: String?) {
        _uiState.update { it.copy(selectedSetId = setId) }
        if (_uiState.value.source == ManualSearchSource.LOCAL) {
            runLocalSearch()
        }
    }

    fun retryOnlineSearch() {
        if (_uiState.value.source == ManualSearchSource.ONLINE) {
            scheduleOnlineSearch(debounceMs = 0L)
        }
    }

    private fun runLocalSearch() {
        searchJob?.cancel()
        val currentState = _uiState.value
        val trimmedQuery = currentState.query.trim()
        val selectedSetId = currentState.selectedSetId

        if (trimmedQuery.isEmpty() && selectedSetId == null) {
            _uiState.update {
                it.copy(
                    results = emptyList(),
                    totalMatchingCount = 0,
                    isSearchingOnline = false,
                    onlineError = null,
                )
            }
            return
        }

        val snapshot = localCatalog
        searchJob = viewModelScope.launch {
            val (items, totalCount) = withContext(Dispatchers.Default) {
                filterAndRankLocal(
                    catalog = snapshot,
                    query = trimmedQuery,
                    selectedSetId = selectedSetId,
                )
            }
            _uiState.update { state ->
                if (state.source != ManualSearchSource.LOCAL) {
                    state
                } else {
                    state.copy(
                        results = items,
                        totalMatchingCount = totalCount,
                        isSearchingOnline = false,
                        onlineError = null,
                    )
                }
            }
        }
    }

    private fun scheduleOnlineSearch(debounceMs: Long) {
        searchJob?.cancel()
        val trimmedQuery = _uiState.value.query.trim()
        if (!isOnlineQueryReady(trimmedQuery)) {
            _uiState.update {
                it.copy(
                    isSearchingOnline = false,
                    onlineError = null,
                    results = emptyList(),
                    totalMatchingCount = 0,
                )
            }
            return
        }

        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs.milliseconds)
            }
            _uiState.update { it.copy(isSearchingOnline = true, onlineError = null) }

            val result = tcgDexFetch.searchCardsAsync(
                query = trimmedQuery,
                limit = MAX_ONLINE_RESULTS,
            )

            result.fold(
                onSuccess = { dtos ->
                    val mapped = dtos.map { dto -> dto.toSearchResultItem(setNamesById) }
                    _uiState.update { state ->
                        if (state.source != ManualSearchSource.ONLINE) {
                            state
                        } else {
                            state.copy(
                                isSearchingOnline = false,
                                onlineError = null,
                                results = mapped,
                                totalMatchingCount = mapped.size,
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        if (state.source != ManualSearchSource.ONLINE) {
                            state
                        } else {
                            state.copy(
                                isSearchingOnline = false,
                                onlineError = error.localizedMessage ?: "error",
                                results = emptyList(),
                                totalMatchingCount = 0,
                            )
                        }
                    }
                },
            )
        }
    }

    private fun filterAndRankLocal(
        catalog: List<CardMeta>,
        query: String,
        selectedSetId: String?,
    ): Pair<List<ManualSearchResultItem>, Int> {
        val base = if (selectedSetId != null) {
            catalog.filter { it.set_id == selectedSetId }
        } else {
            catalog
        }

        if (query.isEmpty()) {
            val sorted = base.sortedWith(
                compareBy<CardMeta> { parseNumericLocalId(it.localId) }
                    .thenBy { it.localId }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )
            return sorted.take(MAX_LOCAL_RESULTS).map { it.toSearchResultItem() } to sorted.size
        }

        val normalizedQuery = query.lowercase(Locale.ROOT)
        val strippedQuery = normalizedQuery.removePrefix("#")
        val tokens = normalizedQuery.split(WHITESPACE_REGEX).filter { it.isNotBlank() }

        val scored = ArrayList<Pair<CardMeta, Int>>()
        for (card in base) {
            val nameLower = card.name.lowercase(Locale.ROOT)
            val setNameLower = card.set_name.lowercase(Locale.ROOT)
            val setIdLower = card.set_id.lowercase(Locale.ROOT)
            val localIdLower = card.localId.lowercase(Locale.ROOT)
            val idLower = card.id.lowercase(Locale.ROOT)

            val allTokensMatch = tokens.all { token ->
                val cleanToken = token.removePrefix("#")
                nameLower.contains(token) ||
                    setNameLower.contains(token) ||
                    setIdLower.contains(token) ||
                    idLower.contains(token) ||
                    (cleanToken.isNotEmpty() && localIdLower.contains(cleanToken))
            }
            if (!allTokensMatch) continue

            val score = when {
                idLower == normalizedQuery -> 0
                nameLower == normalizedQuery -> 1
                strippedQuery.isNotEmpty() && localIdLower == strippedQuery -> 2
                nameLower.startsWith(normalizedQuery) -> 3
                nameLower.contains(" $normalizedQuery") -> 4
                nameLower.contains(normalizedQuery) -> 5
                idLower.startsWith(normalizedQuery) -> 6
                setIdLower == normalizedQuery -> 7
                else -> 8
            }
            scored.add(card to score)
        }

        scored.sortWith(
            compareBy<Pair<CardMeta, Int>> { it.second }
                .thenBy { it.first.name.lowercase(Locale.ROOT) }
                .thenBy { parseNumericLocalId(it.first.localId) }
                .thenBy { it.first.id },
        )

        val total = scored.size
        val topItems = scored.take(MAX_LOCAL_RESULTS).map { (card, _) -> card.toSearchResultItem() }
        return topItems to total
    }

    companion object {
        const val MAX_LOCAL_RESULTS = 60
        const val MAX_ONLINE_RESULTS = 40
        private const val ONLINE_DEBOUNCE_MS = 350L
        private val WHITESPACE_REGEX = Regex("\\s+")

        fun isOnlineQueryReady(query: String): Boolean {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return false
            if (trimmed.startsWith("#")) return trimmed.length >= 2
            if (trimmed.all { it.isDigit() }) return true
            return trimmed.length >= 2
        }
    }
}

private fun CardMeta.toSearchResultItem(): ManualSearchResultItem = ManualSearchResultItem(
    cardId = id,
    name = name,
    localId = localId,
    setId = set_id,
    setName = set_name.ifBlank { set_id.uppercase(Locale.ROOT) },
    isFromOnline = false,
)

private fun TcgDexCardBriefDto.toSearchResultItem(
    knownSetNames: Map<String, String>,
): ManualSearchResultItem {
    val parsedSetId = id.substringBefore("-", missingDelimiterValue = "")
    val resolvedSetName = knownSetNames[parsedSetId]
        ?: parsedSetId.uppercase(Locale.ROOT)
    return ManualSearchResultItem(
        cardId = id,
        name = name,
        localId = localId,
        setId = parsedSetId,
        setName = resolvedSetName,
        directImageLowUrl = resolveImageUrl(highQuality = false),
        directImageHighUrl = resolveImageUrl(highQuality = true),
        isFromOnline = true,
    )
}

private fun parseNumericLocalId(localId: String): Int {
    val digits = localId.takeWhile { it.isDigit() }
    return digits.toIntOrNull() ?: Int.MAX_VALUE
}
