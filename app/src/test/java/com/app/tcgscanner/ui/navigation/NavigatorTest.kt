package com.app.tcgscanner.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {

    private fun createNavigator(startRoute: NavKey = ScannerRoute): Pair<NavigationState, Navigator> {
        val state = NavigationState(
            startRoute = startRoute,
            topLevelRoute = mutableStateOf(startRoute),
            backStacks = TOP_LEVEL_ROUTES.associateWith { NavBackStack(it) },
        )
        return state to Navigator(state)
    }

    @Test
    fun navigate_switchesTopLevelTabsAndPushesNestedRoutes() {
        val (state, navigator) = createNavigator()

        navigator.navigate(CollectionRoute)
        assertEquals(CollectionRoute, state.topLevelRoute)
        assertEquals(CollectionRoute, state.currentRoute)

        navigator.navigate(ManualAddCardRoute)
        assertEquals(ManualAddCardRoute, state.currentRoute)

        navigator.goBack()
        assertEquals(CollectionRoute, state.currentRoute)

        // Pressing back at a non-start top-level tab returns to startRoute (ScannerRoute)
        navigator.goBack()
        assertEquals(ScannerRoute, state.topLevelRoute)
        assertEquals(ScannerRoute, state.currentRoute)
    }

    @Test
    fun reselectingActiveTopLevelTab_popsNestedStackOrEmitsReselectEvent() = runTest {
        val (state, navigator) = createNavigator()
        navigator.navigate(CollectionRoute)
        navigator.navigate(ManualAddCardRoute)

        // First tap pops back to root of CollectionRoute
        navigator.navigate(CollectionRoute)
        assertEquals(CollectionRoute, state.currentRoute)

        // Second tap at root emits a reselect event
        val eventDeferred = async(start = CoroutineStart.UNDISPATCHED) {
            navigator.reselectEvents.first()
        }
        navigator.navigate(CollectionRoute)
        assertEquals(CollectionRoute, eventDeferred.await())
    }

    @Test
    fun returnToScanner_resetsScannerStackToRoot() {
        val (state, navigator) = createNavigator()
        navigator.navigate(ScanResultRoute("/tmp/card.jpg"))
        navigator.navigate(CardDetailRoute(cardId = "swsh3-136", fromScan = true))

        navigator.returnToScanner()

        assertEquals(ScannerRoute, state.topLevelRoute)
        assertEquals(ScannerRoute, state.currentRoute)
        assertEquals(1, state.backStacks[ScannerRoute]?.size)
    }

    @Test
    fun returnToCollection_fromScannerFlow_clearsBothScannerAndCollectionStacks() {
        val (state, navigator) = createNavigator()
        navigator.navigate(ScanResultRoute("/tmp/card.jpg"))
        navigator.navigate(ManualAddCardRoute)
        navigator.navigate(CardDetailRoute(cardId = "base1-4", fromManualSearch = true))

        navigator.returnToCollection()

        assertEquals(CollectionRoute, state.topLevelRoute)
        assertEquals(CollectionRoute, state.currentRoute)
        assertEquals(1, state.backStacks[CollectionRoute]?.size)
        assertEquals(1, state.backStacks[ScannerRoute]?.size)
        assertEquals(ScannerRoute, state.backStacks[ScannerRoute]?.lastOrNull())
    }
}
