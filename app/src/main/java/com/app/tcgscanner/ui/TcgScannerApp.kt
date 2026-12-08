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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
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
import com.google.ai.edge.litert.Accelerator

@Composable
fun TcgScannerApp(
    modifier: Modifier = Modifier,
    userPreferences: UserPreferences = UserPreferences(),
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onAppLanguageSelected: (AppLanguage) -> Unit = {},
    onPricingProviderSelected: (PricingProvider) -> Unit = {},
) {
    val scannerViewModel: CardScannerViewModel = viewModel()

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
            onOpenCardDetail = { cardId ->
                navigator.navigate(CardDetailRoute(cardId = cardId))
            },
            onBack = { navigator.goBack() },
        )
        collectionSection(
            reselectEvents = navigator.reselectEvents,
            scannerState = scannerViewModel.uiState,
            userPreferences = userPreferencesState,
            findCardMeta = { cardId -> scannerViewModel.findCardMeta(cardId) },
            onLoadCardDetails = { cardId -> scannerViewModel.loadCardDetails(cardId) },
            onCardClick = { cardId ->
                navigator.navigate(CardDetailRoute(cardId = cardId))
            },
            onBack = { navigator.goBack() },
        )
        settingsSection(
            userPreferences = userPreferencesState,
            cachedCardCount = scannerViewModel.cachedCardCount,
            onThemeModeSelected = { currentOnThemeModeSelected(it) },
            onAppLanguageSelected = { currentOnAppLanguageSelected(it) },
            onPricingProviderSelected = { currentOnPricingProviderSelected(it) },
            onClearCardCache = { scannerViewModel.clearCardCache() },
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
