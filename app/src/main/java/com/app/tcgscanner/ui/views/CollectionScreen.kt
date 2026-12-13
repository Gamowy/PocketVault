package com.app.tcgscanner.ui.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.core.db.CollectionCardEntity
import com.app.tcgscanner.core.db.CollectionCardWithPrice
import com.app.tcgscanner.models.CardCondition
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.models.CollectionFilterState
import com.app.tcgscanner.models.CollectionSortOption
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.models.formatCardPrice
import com.app.tcgscanner.ui.components.CardScannerIcons
import com.app.tcgscanner.ui.components.Chip
import com.app.tcgscanner.ui.components.POKEMON_CARD_ASPECT_RATIO
import com.app.tcgscanner.ui.components.PokeballEmblem
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TCG_FLOATING_NAV_BAR_CLEARANCE
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.TcgCardArtwork
import com.app.tcgscanner.ui.components.rememberHoloBorderBrush
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.ui.navigation.CollectionRoute
import com.app.tcgscanner.ui.navigation.ManualAddCardRoute
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardDetailViewModel
import com.app.tcgscanner.viewmodels.CardImageState
import com.app.tcgscanner.viewmodels.CardScannerUiState
import com.app.tcgscanner.viewmodels.ManualCardSearchViewModel
import com.app.tcgscanner.viewmodels.ManualSearchResultItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private data class SetFilterOption(
    val setId: String,
    val setName: String,
    val count: Int,
)

fun EntryProviderScope<NavKey>.collectionSection(
    reselectEvents: Flow<NavKey>,
    scannerState: StateFlow<CardScannerUiState>,
    collectionCards: StateFlow<List<CollectionCardWithPrice>>,
    collectionCount: StateFlow<Int>,
    collectionFilterState: StateFlow<CollectionFilterState>,
    userPreferences: State<UserPreferences>,
    findCardMeta: (cardId: String) -> CardMeta?,
    observeCollectionEntry: (entryId: Long) -> Flow<CollectionCardEntity?>,
    onLoadCardDetails: (cardId: String) -> Unit,
    onLoadCardsDetails: (cardIds: List<String>) -> Unit,
    onBackfillCollectionImage: (cardId: String, lowResUrl: String, highResUrl: String) -> Unit,
    onAddCardToCollection: (cardId: String, returnToScanner: Boolean) -> Unit,
    onQuickAddManualCard: (ManualSearchResultItem) -> Unit,
    onUpdateCardCondition: (entryId: Long, condition: CardCondition) -> Unit,
    onRemoveCardFromCollection: (entryId: Long, displayName: String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionSelected: (CollectionSortOption) -> Unit,
    onToggleConditionFilter: (CardCondition) -> Unit,
    onClearConditionFilters: () -> Unit,
    onSelectSetFilter: (String?) -> Unit,
    onClearAllFilters: () -> Unit,
    onScanCardClick: () -> Unit,
    onManualAddClick: () -> Unit,
    onOpenManualCardDetail: (cardId: String) -> Unit,
    onCardClick: (cardId: String, entryId: Long) -> Unit,
    onBack: () -> Unit,
) {
    entry<CollectionRoute> {
        CollectionScreen(
            reselectEvents = reselectEvents,
            collectionCards = collectionCards,
            collectionCount = collectionCount,
            filterStateFlow = collectionFilterState,
            scannerState = scannerState,
            pricingProvider = userPreferences.value.pricingProvider,
            onLoadCardsDetails = onLoadCardsDetails,
            onBackfillCollectionImage = onBackfillCollectionImage,
            onSearchQueryChange = onSearchQueryChange,
            onSortOptionSelected = onSortOptionSelected,
            onToggleConditionFilter = onToggleConditionFilter,
            onClearConditionFilters = onClearConditionFilters,
            onSelectSetFilter = onSelectSetFilter,
            onClearAllFilters = onClearAllFilters,
            onScanCardClick = onScanCardClick,
            onManualAddClick = onManualAddClick,
            onCardClick = onCardClick,
        )
    }

    entry<ManualAddCardRoute> {
        val searchViewModel: ManualCardSearchViewModel = koinViewModel()
        ManualAddCardScreen(
            searchStateFlow = searchViewModel.uiState,
            scannerState = scannerState,
            onQueryChange = searchViewModel::updateQuery,
            onClearQuery = searchViewModel::clearQuery,
            onSourceSelected = searchViewModel::selectSource,
            onSetSelected = searchViewModel::selectSet,
            onRetryOnlineSearch = searchViewModel::retryOnlineSearch,
            onLoadCardDetails = onLoadCardDetails,
            onCardClick = { item -> onOpenManualCardDetail(item.cardId) },
            onQuickAddClick = onQuickAddManualCard,
            onBack = onBack,
        )
    }

    entry<CardDetailRoute> { key ->
        val viewModel: CardDetailViewModel = koinViewModel(
            parameters = { parametersOf(key) },
        )
        val uiState by scannerState.collectAsStateWithLifecycle()
        val route = viewModel.route
        val cardId = route.cardId
        val entryId = route.collectionEntryId

        val collectionEntry by remember(entryId) {
            if (entryId != null) observeCollectionEntry(entryId) else emptyFlow()
        }.collectAsStateWithLifecycle(initialValue = null)

        LaunchedEffect(cardId) {
            onLoadCardDetails(cardId)
        }

        val liveImageState = uiState.cardImages[cardId]
        LaunchedEffect(collectionEntry?.id, liveImageState) {
            val entry = collectionEntry
            if (entry != null &&
                (entry.imageLowUrl == null || entry.imageHighUrl == null) &&
                liveImageState is CardImageState.Loaded
            ) {
                onBackfillCollectionImage(cardId, liveImageState.lowResUrl, liveImageState.highResUrl)
            }
        }

        val cardMeta = findCardMeta(cardId)
        val loadedDetails = (uiState.cardDetails[cardId] as? CardDetailsState.Loaded)?.details
        val displayName = loadedDetails?.name ?: collectionEntry?.name ?: cardMeta?.name ?: cardId
        val canAddToCollection = route.fromScan || route.fromManualSearch

        CardDetailScreen(
            cardId = cardId,
            cardMeta = cardMeta,
            imageState = liveImageState,
            pricingState = uiState.cardPricing[cardId],
            detailsState = uiState.cardDetails[cardId],
            defaultPricingProvider = userPreferences.value.pricingProvider,
            showAddToCollection = canAddToCollection,
            onAddToCollection = if (canAddToCollection) {
                { onAddCardToCollection(cardId, route.fromScan) }
            } else {
                null
            },
            collectionEntry = collectionEntry,
            onUpdateCondition = if (entryId != null) {
                { condition -> onUpdateCardCondition(entryId, condition) }
            } else {
                null
            },
            onRemoveFromCollection = if (entryId != null) {
                { onRemoveCardFromCollection(entryId, displayName) }
            } else {
                null
            },
            onBack = onBack,
        )
    }
}

@Composable
fun CollectionScreen(
    reselectEvents: Flow<NavKey>,
    collectionCards: StateFlow<List<CollectionCardWithPrice>>,
    collectionCount: StateFlow<Int>,
    scannerState: StateFlow<CardScannerUiState>,
    onCardClick: (cardId: String, entryId: Long) -> Unit,
    modifier: Modifier = Modifier,
    filterStateFlow: StateFlow<CollectionFilterState> = remember { MutableStateFlow(CollectionFilterState()) },
    pricingProvider: PricingProvider = PricingProvider.CARDMARKET,
    onLoadCardsDetails: (cardIds: List<String>) -> Unit = {},
    onBackfillCollectionImage: (cardId: String, lowResUrl: String, highResUrl: String) -> Unit = { _, _, _ -> },
    onSearchQueryChange: (String) -> Unit = {},
    onSortOptionSelected: (CollectionSortOption) -> Unit = {},
    onToggleConditionFilter: (CardCondition) -> Unit = {},
    onClearConditionFilters: () -> Unit = {},
    onSelectSetFilter: (String?) -> Unit = {},
    onClearAllFilters: () -> Unit = {},
    onScanCardClick: () -> Unit = {},
    onManualAddClick: () -> Unit = {},
) {
    val gridState = rememberLazyGridState()
    val cards by collectionCards.collectAsStateWithLifecycle()
    val totalCount by collectionCount.collectAsStateWithLifecycle()
    val filterState by filterStateFlow.collectAsStateWithLifecycle()
    val uiState by scannerState.collectAsStateWithLifecycle()

    val availableSets = remember(cards) {
        cards
            .groupBy { it.entry.setId }
            .map { (setId, group) ->
                SetFilterOption(
                    setId = setId,
                    setName = group.first().entry.setName.ifBlank { setId.uppercase(Locale.ROOT) },
                    count = group.size,
                )
            }
            .sortedBy { it.setName.lowercase(Locale.ROOT) }
    }

    LaunchedEffect(availableSets, filterState.selectedSetId) {
        val selectedSetId = filterState.selectedSetId
        if (selectedSetId != null && availableSets.none { it.setId == selectedSetId }) {
            onSelectSetFilter(null)
        }
    }

    val displayedCards = remember(cards, filterState, uiState.cardPricing, pricingProvider) {
        val query = filterState.searchQuery.trim()
        val filtered = cards.filter { item ->
            val entry = item.entry
            val matchesQuery = query.isEmpty() ||
                entry.name.contains(query, ignoreCase = true) ||
                entry.setName.contains(query, ignoreCase = true) ||
                entry.setId.contains(query, ignoreCase = true) ||
                entry.localId.contains(query, ignoreCase = true) ||
                "#${entry.localId}".contains(query, ignoreCase = true) ||
                entry.cardId.contains(query, ignoreCase = true)

            val matchesCondition = filterState.selectedConditions.isEmpty() ||
                entry.parsedCondition in filterState.selectedConditions

            val matchesSet = filterState.selectedSetId == null ||
                entry.setId == filterState.selectedSetId

            matchesQuery && matchesCondition && matchesSet
        }

        when (filterState.sortOption) {
            CollectionSortOption.DATE_ADDED_DESC -> filtered.sortedWith(
                compareByDescending<CollectionCardWithPrice> { it.entry.addedAtMs }
                    .thenByDescending { it.entry.id },
            )

            CollectionSortOption.DATE_ADDED_ASC -> filtered.sortedWith(
                compareBy<CollectionCardWithPrice> { it.entry.addedAtMs }
                    .thenBy { it.entry.id },
            )

            CollectionSortOption.NAME_ASC -> filtered.sortedWith(
                compareBy<CollectionCardWithPrice> { it.entry.name.lowercase(Locale.ROOT) }
                    .thenByDescending { it.entry.addedAtMs },
            )

            CollectionSortOption.NAME_DESC -> filtered.sortedWith(
                compareByDescending<CollectionCardWithPrice> { it.entry.name.lowercase(Locale.ROOT) }
                    .thenByDescending { it.entry.addedAtMs },
            )

            CollectionSortOption.PRICE_DESC -> filtered.sortedWith(
                compareBy<CollectionCardWithPrice> { item ->
                    val price = resolveEffectivePrice(
                        item = item,
                        livePricingState = uiState.cardPricing[item.entry.cardId],
                        provider = pricingProvider,
                    )?.first
                    if (price == null) 1 else 0
                }
                    .thenByDescending { item ->
                        resolveEffectivePrice(
                            item = item,
                            livePricingState = uiState.cardPricing[item.entry.cardId],
                            provider = pricingProvider,
                        )?.first ?: Float.NEGATIVE_INFINITY
                    }
                    .thenByDescending { it.entry.addedAtMs },
            )

            CollectionSortOption.PRICE_ASC -> filtered.sortedWith(
                compareBy<CollectionCardWithPrice> { item ->
                    val price = resolveEffectivePrice(
                        item = item,
                        livePricingState = uiState.cardPricing[item.entry.cardId],
                        provider = pricingProvider,
                    )?.first
                    if (price == null) 1 else 0
                }
                    .thenBy { item ->
                        resolveEffectivePrice(
                            item = item,
                            livePricingState = uiState.cardPricing[item.entry.cardId],
                            provider = pricingProvider,
                        )?.first ?: Float.POSITIVE_INFINITY
                    }
                    .thenByDescending { it.entry.addedAtMs },
            )

            CollectionSortOption.CONDITION_BEST -> filtered.sortedWith(
                compareBy<CollectionCardWithPrice> { it.entry.parsedCondition.ordinal }
                    .thenByDescending { it.entry.addedAtMs },
            )
        }
    }

    LaunchedEffect(reselectEvents, displayedCards.isNotEmpty()) {
        reselectEvents.collect { route ->
            if (route == CollectionRoute && displayedCards.isNotEmpty()) {
                gridState.animateScrollToItem(0)
            }
        }
    }

    LaunchedEffect(
        filterState.sortOption,
        filterState.selectedConditions,
        filterState.selectedSetId,
    ) {
        if (displayedCards.isNotEmpty()) {
            gridState.scrollToItem(0)
        }
    }

    val cardsNeedingFetch = remember(cards, uiState.cardDetails) {
        cards
            .filter {
                it.entry.imageLowUrl == null ||
                    it.entry.imageHighUrl == null ||
                    it.cachedFetchedAtMs == null
            }
            .map { it.entry.cardId }
            .distinct()
            .filter { it !in uiState.cardDetails }
    }

    LaunchedEffect(cardsNeedingFetch) {
        if (cardsNeedingFetch.isNotEmpty()) {
            onLoadCardsDetails(cardsNeedingFetch)
        }
    }

    LaunchedEffect(cards, uiState.cardImages) {
        cards
            .filter { it.entry.imageLowUrl == null || it.entry.imageHighUrl == null }
            .map { it.entry.cardId }
            .distinct()
            .forEach { cardId ->
                val loaded = uiState.cardImages[cardId] as? CardImageState.Loaded
                if (loaded != null) {
                    onBackfillCollectionImage(cardId, loaded.lowResUrl, loaded.highResUrl)
                }
            }
    }

    val defaultCurrency = when (pricingProvider) {
        PricingProvider.CARDMARKET -> "EUR"
        PricingProvider.TCGPLAYER -> "USD"
    }
    val providerAccent = when (pricingProvider) {
        PricingProvider.CARDMARKET -> TcgTheme.colors.tcgGold
        PricingProvider.TCGPLAYER -> TcgTheme.colors.holoAccent
    }
    val (collectionTotalValue, collectionCurrency, pricedCardCount) = remember(
        cards,
        uiState.cardPricing,
        pricingProvider,
    ) {
        var sum = 0.0
        var currency = defaultCurrency
        var pricedCount = 0
        cards.forEach { item ->
            val resolved = resolveEffectivePrice(
                item = item,
                livePricingState = uiState.cardPricing[item.entry.cardId],
                provider = pricingProvider,
            )
            if (resolved != null) {
                sum += resolved.first.toDouble()
                currency = resolved.second
                pricedCount++
            }
        }
        Triple(sum.toFloat(), currency, pricedCount)
    }
    val isLoadingAnyPrice = remember(cards, uiState.cardPricing) {
        cards.any { uiState.cardPricing[it.entry.cardId] is CardPricingState.Loading }
    }

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.cardBackBlue,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                PokedexScreenHeader(
                    title = stringResource(R.string.nav_collection),
                    subtitle = stringResource(R.string.collection_binder_subtitle),
                    trailing = {
                        if (cards.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = providerAccent.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, providerAccent.copy(alpha = 0.6f)),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (pricedCardCount == 0 && isLoadingAnyPrice) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 1.75.dp,
                                            color = providerAccent,
                                        )
                                    } else {
                                        Text(
                                            text = formatCardPrice(collectionTotalValue, collectionCurrency),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            ),
                        ) {
                            val badgeLabel = when {
                                filterState.hasActiveFilters && totalCount > 0 -> stringResource(
                                    R.string.collection_count_filtered_format,
                                    displayedCards.size,
                                    totalCount,
                                )

                                totalCount == 1 -> stringResource(R.string.collection_count_single)
                                else -> stringResource(R.string.collection_count_format, totalCount)
                            }
                            Text(
                                text = badgeLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    },
                )

                if (cards.isEmpty()) {
                    EmptyCollectionState(
                        onScanCardClick = onScanCardClick,
                        onManualAddClick = onManualAddClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CollectionControlsBar(
                        filterState = filterState,
                        availableSets = availableSets,
                        onSearchQueryChange = onSearchQueryChange,
                        onSortOptionSelected = onSortOptionSelected,
                        onToggleConditionFilter = onToggleConditionFilter,
                        onClearConditionFilters = onClearConditionFilters,
                        onSelectSetFilter = onSelectSetFilter,
                        onClearAllFilters = onClearAllFilters,
                    )

                    if (displayedCards.isEmpty()) {
                        NoMatchingCardsState(
                            onClearFilters = onClearAllFilters,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = navBarBottomPadding + TCG_FLOATING_NAV_BAR_CLEARANCE + 80.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(displayedCards, key = { it.entry.id }) { item ->
                                val entry = item.entry
                                val imageState = if (entry.imageLowUrl != null && entry.imageHighUrl != null) {
                                    CardImageState.Loaded(
                                        highResUrl = entry.imageHighUrl,
                                        lowResUrl = entry.imageLowUrl,
                                    )
                                } else {
                                    uiState.cardImages[entry.cardId] ?: CardImageState.Unavailable
                                }

                                BinderCardTile(
                                    item = item,
                                    imageState = imageState,
                                    livePricingState = uiState.cardPricing[entry.cardId],
                                    pricingProvider = pricingProvider,
                                    onClick = { onCardClick(entry.cardId, entry.id) },
                                )
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = dropUnlessResumed(block = onManualAddClick),
                containerColor = TcgTheme.colors.pokeballRed,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = TCG_FLOATING_NAV_BAR_CLEARANCE + 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.manual_add_fab_cd),
                )
            }
        }
    }
}

@Composable
private fun CollectionControlsBar(
    filterState: CollectionFilterState,
    availableSets: List<SetFilterOption>,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionSelected: (CollectionSortOption) -> Unit,
    onToggleConditionFilter: (CardCondition) -> Unit,
    onClearConditionFilters: () -> Unit,
    onSelectSetFilter: (String?) -> Unit,
    onClearAllFilters: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var conditionMenuExpanded by remember { mutableStateOf(false) }
    var setMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Search Input Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = if (filterState.searchQuery.isNotBlank()) {
                    TcgTheme.colors.holoAccent.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                },
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = if (filterState.searchQuery.isNotBlank()) {
                        TcgTheme.colors.holoAccent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(19.dp),
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (filterState.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.collection_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = filterState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(TcgTheme.colors.holoAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (filterState.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }

        // Sort & Filter Chip Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Sort Chip + Dropdown
            Box {
                val isCustomSort = filterState.sortOption != CollectionSortOption.DATE_ADDED_DESC
                ControlFilterChip(
                    label = stringResource(filterState.sortOption.shortLabelResId),
                    icon = Icons.AutoMirrored.Outlined.Sort,
                    active = isCustomSort,
                    accentColor = TcgTheme.colors.tcgGold,
                    showDropdownArrow = true,
                    onClick = { sortMenuExpanded = true },
                )

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                ) {
                    CollectionSortOption.entries.forEach { option ->
                        val selected = option == filterState.sortOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(option.labelResId),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = TcgTheme.colors.tcgGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                sortMenuExpanded = false
                                onSortOptionSelected(option)
                            },
                        )
                    }
                }
            }

            // Condition Filter Chip + Multi-select Dropdown
            Box {
                val selectedConditions = filterState.selectedConditions
                val conditionLabel = when (selectedConditions.size) {
                    0 -> stringResource(R.string.collection_filter_condition)
                    1 -> selectedConditions.first().shortCode
                    else -> stringResource(
                        R.string.collection_filter_condition_count,
                        selectedConditions.size,
                    )
                }
                val conditionAccent = if (selectedConditions.size == 1) {
                    cardConditionColor(selectedConditions.first())
                } else {
                    TcgTheme.colors.holoAccent
                }

                ControlFilterChip(
                    label = conditionLabel,
                    icon = Icons.Outlined.Verified,
                    active = selectedConditions.isNotEmpty(),
                    accentColor = conditionAccent,
                    showDropdownArrow = true,
                    onClick = { conditionMenuExpanded = true },
                )

                DropdownMenu(
                    expanded = conditionMenuExpanded,
                    onDismissRequest = { conditionMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.collection_filter_all_conditions),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selectedConditions.isEmpty()) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                },
                            )
                        },
                        trailingIcon = if (selectedConditions.isEmpty()) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = TcgTheme.colors.holoAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            onClearConditionFilters()
                            conditionMenuExpanded = false
                        },
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    CardCondition.entries.forEach { condition ->
                        val selected = condition in selectedConditions
                        val color = cardConditionColor(condition)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = color.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                                    ) {
                                        Text(
                                            text = condition.shortCode,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = color,
                                        )
                                    }
                                    Text(
                                        text = stringResource(condition.labelResId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = { onToggleConditionFilter(condition) },
                        )
                    }
                }
            }

            // Set Filter Chip + Dropdown
            if (availableSets.isNotEmpty()) {
                Box {
                    val activeSet = availableSets.firstOrNull { it.setId == filterState.selectedSetId }
                    ControlFilterChip(
                        label = activeSet?.setName ?: stringResource(R.string.collection_filter_set),
                        icon = Icons.Outlined.CollectionsBookmark,
                        active = activeSet != null,
                        accentColor = TcgTheme.colors.cardBackBlue,
                        showDropdownArrow = true,
                        onClick = { setMenuExpanded = true },
                    )

                    DropdownMenu(
                        expanded = setMenuExpanded,
                        onDismissRequest = { setMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.collection_filter_all_sets),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (activeSet == null) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                )
                            },
                            trailingIcon = if (activeSet == null) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = TcgTheme.colors.cardBackBlue,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                setMenuExpanded = false
                                onSelectSetFilter(null)
                            },
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )

                        availableSets.forEach { setOption ->
                            val selected = setOption.setId == filterState.selectedSetId
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = setOption.setName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 180.dp),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        ) {
                                            Text(
                                                text = setOption.count.toString(),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = TcgTheme.colors.cardBackBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    setMenuExpanded = false
                                    onSelectSetFilter(setOption.setId)
                                },
                            )
                        }
                    }
                }
            }

            // One-tap Reset Filters Chip
            if (filterState.hasActiveFilters) {
                ControlFilterChip(
                    label = stringResource(R.string.collection_filter_reset),
                    icon = Icons.Filled.Close,
                    active = true,
                    accentColor = TcgTheme.colors.pokeballRed,
                    showDropdownArrow = false,
                    onClick = onClearAllFilters,
                )
            }
        }
    }
}

@Composable
private fun ControlFilterChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accentColor: Color,
    showDropdownArrow: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (active) {
        accentColor.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (active) {
        accentColor.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val contentTint = if (active) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                start = 10.dp,
                end = if (showDropdownArrow) 6.dp else 10.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 132.dp),
            )
            if (showDropdownArrow) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun NoMatchingCardsState(
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = TCG_FLOATING_NAV_BAR_CLEARANCE),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(TcgTheme.colors.holoAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = TcgTheme.colors.holoAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.collection_no_matches_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.collection_no_matches_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                FilledTonalButton(
                    onClick = onClearFilters,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterListOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.collection_clear_filters_action),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCollectionState(
    onScanCardClick: () -> Unit,
    onManualAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = TCG_FLOATING_NAV_BAR_CLEARANCE),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PokeballEmblem(modifier = Modifier.size(56.dp))

                Text(
                    text = stringResource(R.string.collection_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.collection_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = dropUnlessResumed(block = onScanCardClick),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TcgTheme.colors.pokeballRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = CardScannerIcons.Filled,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.collection_empty_action),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                FilledTonalButton(
                    onClick = dropUnlessResumed(block = onManualAddClick),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.manual_add_action),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun BinderCardTile(
    item: CollectionCardWithPrice,
    imageState: CardImageState,
    livePricingState: CardPricingState?,
    pricingProvider: PricingProvider,
    onClick: () -> Unit,
) {
    val entry = item.entry
    val condition = entry.parsedCondition
    val conditionColor = cardConditionColor(condition)
    val addedDateFormatted = remember(entry.addedAtMs) {
        DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
            .format(Date(entry.addedAtMs))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = dropUnlessResumed(block = onClick)),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Sleeved card pocket visual
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = 1.dp,
                        brush = rememberHoloBorderBrush(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                    ),
            ) {
                TcgCardArtwork(
                    cardName = entry.name,
                    imageState = imageState,
                    useHighRes = false,
                    cornerRadius = 10.dp,
                    modifier = Modifier.fillMaxSize(),
                )

                // Subtle top/bottom scrim so overlay badges remain crisp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.35f),
                                ),
                            ),
                        ),
                )

                // Top-start condition badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF141318).copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, conditionColor.copy(alpha = 0.85f)),
                ) {
                    Text(
                        text = condition.shortCode,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = conditionColor,
                    )
                }

                // Top-end collector number pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF141318).copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = stringResource(R.string.card_number_format, entry.localId),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TcgTheme.colors.tcgGold,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.setName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = addedDateFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    CollectionPriceChip(
                        item = item,
                        livePricingState = livePricingState,
                        provider = pricingProvider,
                    )
                }
            }
        }
    }
}

private fun resolveEffectivePrice(
    item: CollectionCardWithPrice,
    livePricingState: CardPricingState?,
    provider: PricingProvider,
): Pair<Float, String>? {
    if (livePricingState is CardPricingState.Loaded) {
        return when (provider) {
            PricingProvider.CARDMARKET -> {
                val cm = livePricingState.pricing.cardmarket
                val primary = cm?.let { if (it.normal.hasAnyPrice) it.normal else it.holo }
                val price = primary?.primaryPrice
                if (cm != null && price != null) price to cm.currency else null
            }

            PricingProvider.TCGPLAYER -> {
                val tp = livePricingState.pricing.tcgplayer
                val price = tp?.primaryVariant?.primaryPrice
                if (tp != null && price != null) price to tp.currency else null
            }
        }
    }

    return when (provider) {
        PricingProvider.CARDMARKET -> item.cardmarketPrice?.let { it to "EUR" }
        PricingProvider.TCGPLAYER -> item.tcgplayerPrice?.let { it to "USD" }
    }
}

@Composable
private fun CollectionPriceChip(
    item: CollectionCardWithPrice,
    livePricingState: CardPricingState?,
    provider: PricingProvider,
) {
    val badgeAccent = when (provider) {
        PricingProvider.CARDMARKET -> TcgTheme.colors.tcgGold
        PricingProvider.TCGPLAYER -> TcgTheme.colors.holoAccent
    }

    val formattedPrice = resolveEffectivePrice(
        item = item,
        livePricingState = livePricingState,
        provider = provider,
    )?.let { (price, currency) -> formatCardPrice(price, currency) }

    when {
        formattedPrice != null -> {
            Chip(
                label = formattedPrice,
                containerColor = badgeAccent.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        }

        livePricingState is CardPricingState.Loading -> {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.5.dp,
                color = badgeAccent,
            )
        }

        else -> {
            Text(
                text = stringResource(R.string.pricing_dash),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenPreview() {
    val sampleEntries = listOf(
        CollectionCardWithPrice(
            entry = CollectionCardEntity(
                id = 1L,
                cardId = "sv3pt5-151",
                name = "Mew ex",
                setId = "sv3pt5",
                setName = "151",
                localId = "151",
                imageLowUrl = null,
                imageHighUrl = null,
                condition = CardCondition.NEAR_MINT.name,
                addedAtMs = System.currentTimeMillis(),
            ),
            cardmarketPrice = 12.49f,
            tcgplayerPrice = 14.99f,
            cachedFetchedAtMs = System.currentTimeMillis(),
        ),
        CollectionCardWithPrice(
            entry = CollectionCardEntity(
                id = 2L,
                cardId = "swsh3-136",
                name = "Furret",
                setId = "swsh3",
                setName = "Darkness Ablaze",
                localId = "136",
                imageLowUrl = null,
                imageHighUrl = null,
                condition = CardCondition.LIGHTLY_PLAYED.name,
                addedAtMs = System.currentTimeMillis() - 86_400_000L,
            ),
            cardmarketPrice = 0.25f,
            tcgplayerPrice = 0.29f,
            cachedFetchedAtMs = System.currentTimeMillis(),
        ),
    )

    TcgScannerTheme {
        CollectionScreen(
            reselectEvents = emptyFlow(),
            collectionCards = MutableStateFlow(sampleEntries),
            collectionCount = MutableStateFlow(sampleEntries.size),
            scannerState = MutableStateFlow(CardScannerUiState()),
            onCardClick = { _, _ -> },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenEmptyDarkPreview() {
    TcgScannerTheme(darkTheme = true) {
        CollectionScreen(
            reselectEvents = emptyFlow(),
            collectionCards = MutableStateFlow(emptyList()),
            collectionCount = MutableStateFlow(0),
            scannerState = MutableStateFlow(CardScannerUiState()),
            onCardClick = { _, _ -> },
        )
    }
}
