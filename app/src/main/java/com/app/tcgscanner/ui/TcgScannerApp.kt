package com.app.tcgscanner.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.app.tcgscanner.R
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.ui.components.TCG_FLOATING_NAV_BAR_CLEARANCE
import com.app.tcgscanner.ui.components.TcgFloatingNavBar
import com.app.tcgscanner.ui.navigation.AboutRoute
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.ui.navigation.ManualAddCardRoute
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
import com.app.tcgscanner.viewmodels.ManualSearchResultItem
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
    val onThemeModeSelectedState = rememberUpdatedState(onThemeModeSelected)
    val onAppLanguageSelectedState = rememberUpdatedState(onAppLanguageSelected)
    val onPricingProviderSelectedState = rememberUpdatedState(onPricingProviderSelected)

    val entryProvider = remember(
        scannerViewModel,
        collectionViewModel,
        navigator,
        resources,
        snackbarHostState,
        coroutineScope,
    ) {
        fun showRootSnackbar(message: String) {
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short,
                )
            }
        }

        fun handleAddCard(cardId: String, returnToScanner: Boolean) {
            val currentScannerUiState = scannerViewModel.uiState.value
            val displayName = collectionViewModel.addCardToCollection(
                cardId = cardId,
                cardMeta = scannerViewModel.findCardMeta(cardId),
                imageState = currentScannerUiState.cardImages[cardId],
                detailsState = currentScannerUiState.cardDetails[cardId],
            )
            if (returnToScanner) {
                navigator.returnToScanner()
            } else {
                navigator.returnToCollection()
            }
            showRootSnackbar(resources.getString(R.string.collection_added_snackbar, displayName))
        }

        fun handleQuickAddManualCard(item: ManualSearchResultItem) {
            val currentScannerUiState = scannerViewModel.uiState.value
            val displayName = collectionViewModel.addCardToCollection(
                cardId = item.cardId,
                cardMeta = scannerViewModel.findCardMeta(item.cardId) ?: item.toCardMeta(),
                imageState = currentScannerUiState.cardImages[item.cardId] ?: item.toDirectImageState(),
                detailsState = currentScannerUiState.cardDetails[item.cardId],
            )
            navigator.returnToCollection()
            showRootSnackbar(resources.getString(R.string.collection_added_snackbar, displayName))
        }

        entryProvider<NavKey> {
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
                    handleAddCard(cardId = cardId, returnToScanner = true)
                },
                onOpenCardDetail = { cardId ->
                    navigator.navigate(CardDetailRoute(cardId = cardId, fromScan = true))
                },
                onManualAddClick = {
                    navigator.navigate(ManualAddCardRoute)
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
                onAddCardToCollection = { cardId, returnToScanner ->
                    handleAddCard(cardId = cardId, returnToScanner = returnToScanner)
                },
                onQuickAddManualCard = { item ->
                    handleQuickAddManualCard(item)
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
                onManualAddClick = {
                    navigator.navigate(ManualAddCardRoute)
                },
                onOpenManualCardDetail = { cardId ->
                    navigator.navigate(
                        CardDetailRoute(
                            cardId = cardId,
                            fromManualSearch = true,
                        ),
                    )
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
                onThemeModeSelected = { onThemeModeSelectedState.value(it) },
                onAppLanguageSelected = { onAppLanguageSelectedState.value(it) },
                onPricingProviderSelected = { onPricingProviderSelectedState.value(it) },
                onClearCardCache = { scannerViewModel.clearCardCache() },
                onWipeCollection = { collectionViewModel.clearCollection() },
                onAboutClick = { navigator.navigate(AboutRoute) },
                onBack = { navigator.goBack() },
            )
        }
    }

    val showBottomBar = navigationState.currentRoute in TOP_LEVEL_ROUTES
    val isScannerActive = navigationState.currentRoute == ScannerRoute
    val selectedIndex = TOP_LEVEL_DESTINATIONS.indexOfFirst {
        it.route == navigationState.topLevelRoute
    }.coerceAtLeast(0)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                entries = navigationState.toDecoratedEntries(entryProvider),
                onBack = { navigator.goBack() },
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith
                        fadeOut(animationSpec = tween(300))
                },
                popTransitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith
                        fadeOut(animationSpec = tween(300))
                },
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showBottomBar) TCG_FLOATING_NAV_BAR_CLEARANCE else 12.dp),
            )

            AnimatedVisibility(
                visible = showBottomBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 2 },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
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
    }
}
