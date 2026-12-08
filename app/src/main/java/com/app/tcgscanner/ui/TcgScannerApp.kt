package com.app.tcgscanner.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.app.tcgscanner.R
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.ui.components.TcgFloatingNavBar
import com.app.tcgscanner.ui.navigation.AboutRoute
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.ui.navigation.Navigator
import com.app.tcgscanner.ui.navigation.ScanResultRoute
import com.app.tcgscanner.ui.navigation.ScannerRoute
import com.app.tcgscanner.ui.navigation.TOP_LEVEL_DESTINATIONS
import com.app.tcgscanner.ui.navigation.TOP_LEVEL_ROUTES
import com.app.tcgscanner.ui.navigation.rememberNavigationState
import com.app.tcgscanner.ui.views.collectionSection
import com.app.tcgscanner.ui.views.scannerSection
import com.app.tcgscanner.ui.views.settingsSection
import com.app.tcgscanner.viewmodels.CardScannerViewModel
import com.app.tcgscanner.viewmodels.CollectionViewModel
import com.google.ai.edge.litert.Accelerator
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun TcgScannerApp(
    modifier: Modifier = Modifier,
    userPreferences: UserPreferences = UserPreferences(),
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onAppLanguageSelected: (AppLanguage) -> Unit = {},
    onPricingProviderSelected: (PricingProvider) -> Unit = {},
) {
    val scannerViewModel: CardScannerViewModel = koinViewModel()
    val collectionViewModel: CollectionViewModel = koinViewModel()
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scannerViewModel.load(Accelerator.GPU)
    }

    val navigationState = rememberNavigationState(
        startRoute = ScannerRoute,
        topLevelRoutes = TOP_LEVEL_ROUTES,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    val userPreferencesState = rememberUpdatedState(userPreferences)
    val currentOnThemeModeSelected by rememberUpdatedState(onThemeModeSelected)
    val currentOnAppLanguageSelected by rememberUpdatedState(onAppLanguageSelected)
    val currentOnPricingProviderSelected by rememberUpdatedState(onPricingProviderSelected)

    fun showRootSnackbar(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    fun handleAddScannedCard(cardId: String) {
        val currentScannerUiState = scannerViewModel.uiState.value
        val displayName = collectionViewModel.addCardToCollection(
            cardId = cardId,
            cardMeta = scannerViewModel.findCardMeta(cardId),
            imageState = currentScannerUiState.cardImages[cardId],
            detailsState = currentScannerUiState.cardDetails[cardId],
        )
        navigator.returnToScanner()
        showRootSnackbar(resources.getString(R.string.collection_added_snackbar, displayName))
    }

    val entryProvider = entryProvider<NavKey> {
        scannerSection(
            scannerState = scannerViewModel.uiState,
            userPreferences = userPreferencesState,
            onPhotoCaptured = { imagePath ->
                scannerViewModel.identifyCard(imagePath)
                navigator.navigate(ScanResultRoute(imagePath = imagePath))
            },
            onIdentifyRequested = { imagePath ->
                scannerViewModel.identifyCard(imagePath)
            },
            onLoadCardsDetails = { cardIds ->
                scannerViewModel.loadCardsDetails(cardIds)
            },
            onAddToCollection = { cardId ->
                handleAddScannedCard(cardId)
            },
            onOpenCardDetail = { cardId ->
                navigator.navigate(CardDetailRoute(cardId = cardId, fromScan = true))
            },
            onBack = { navigator.goBack() },
        )
        collectionSection(
            reselectEvents = navigator.reselectEvents,
            scannerState = scannerViewModel.uiState,
            collectionCards = collectionViewModel.collectionCards,
            collectionCount = collectionViewModel.collectionCount,
            collectionFilterState = collectionViewModel.filterState,
            userPreferences = userPreferencesState,
            findCardMeta = { cardId -> scannerViewModel.findCardMeta(cardId) },
            observeCollectionEntry = { entryId -> collectionViewModel.observeEntry(entryId) },
            onLoadCardDetails = { cardId -> scannerViewModel.loadCardDetails(cardId) },
            onLoadCardsDetails = { cardIds -> scannerViewModel.loadCardsDetails(cardIds) },
            onBackfillCollectionImage = { cardId, lowResUrl, highResUrl ->
                collectionViewModel.backfillImageUrls(cardId, lowResUrl, highResUrl)
            },
            onAddCardToCollection = { cardId ->
                handleAddScannedCard(cardId)
            },
            onUpdateCardCondition = { entryId, condition ->
                collectionViewModel.updateCardCondition(entryId, condition)
            },
            onRemoveCardFromCollection = { entryId, displayName ->
                collectionViewModel.removeCardFromCollection(entryId)
                navigator.goBack()
                showRootSnackbar(resources.getString(R.string.collection_removed_snackbar, displayName))
            },
            onSearchQueryChange = { query ->
                collectionViewModel.updateSearchQuery(query)
            },
            onSortOptionSelected = { option ->
                collectionViewModel.updateSortOption(option)
            },
            onToggleConditionFilter = { condition ->
                collectionViewModel.toggleConditionFilter(condition)
            },
            onClearConditionFilters = {
                collectionViewModel.clearConditionFilters()
            },
            onSelectSetFilter = { setId ->
                collectionViewModel.selectSetFilter(setId)
            },
            onClearAllFilters = {
                collectionViewModel.clearAllFilters()
            },
            onScanCardClick = {
                navigator.navigate(ScannerRoute)
            },
            onCardClick = { cardId, entryId ->
                navigator.navigate(
                    CardDetailRoute(
                        cardId = cardId,
                        fromScan = false,
                        collectionEntryId = entryId,
                    ),
                )
            },
            onBack = { navigator.goBack() },
        )
        settingsSection(
            userPreferences = userPreferencesState,
            cachedCardCount = scannerViewModel.cachedCardCount,
            collectionCardCount = collectionViewModel.collectionCount,
            onThemeModeSelected = { currentOnThemeModeSelected(it) },
            onAppLanguageSelected = { currentOnAppLanguageSelected(it) },
            onPricingProviderSelected = { currentOnPricingProviderSelected(it) },
            onClearCardCache = { scannerViewModel.clearCardCache() },
            onWipeCollection = { collectionViewModel.clearCollection() },
            onAboutClick = { navigator.navigate(AboutRoute) },
            onBack = { navigator.goBack() },
        )
    }

    val showBottomBar = navigationState.currentRoute in TOP_LEVEL_ROUTES
    val isScannerActive = navigationState.currentRoute == ScannerRoute
    val selectedIndex = TOP_LEVEL_DESTINATIONS.indexOfFirst {
        it.route == navigationState.topLevelRoute
    }.coerceAtLeast(0)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                Box(
                    modifier = if (isScannerActive) {
                        Modifier.background(Color.Black)
                    } else {
                        Modifier
                    },
                ) {
                    TcgFloatingNavBar(
                        destinations = TOP_LEVEL_DESTINATIONS,
                        selectedIndex = selectedIndex,
                        onDestinationSelected = { destination ->
                            navigator.navigate(destination.route)
                        },
                        darkSurface = isScannerActive,
                    )
                }
            }
        },
    ) { innerPadding ->
        NavDisplay(
            entries = navigationState.toDecoratedEntries(entryProvider),
            onBack = { navigator.goBack() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}
