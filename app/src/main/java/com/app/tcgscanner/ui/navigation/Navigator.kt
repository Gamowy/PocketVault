package com.app.tcgscanner.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class Navigator(val state: NavigationState) {
    private val _reselectEvents = MutableSharedFlow<NavKey>(extraBufferCapacity = 1)
    val reselectEvents = _reselectEvents.asSharedFlow()

    fun navigate(route: NavKey) {
        if (route in state.backStacks.keys) {
            if (state.topLevelRoute == route) {
                val stack = state.backStacks[route]
                if (stack != null && stack.size > 1) {
                    while (stack.size > 1) {
                        stack.removeLastOrNull()
                    }
                } else {
                    _reselectEvents.tryEmit(route)
                }
            } else {
                state.topLevelRoute = route
            }
        } else {
            state.backStacks[state.topLevelRoute]?.add(route)
        }
    }

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute]
            ?: error("Stack for ${state.topLevelRoute} not found")
        val currentRoute = currentStack.lastOrNull()

        if (currentRoute == state.topLevelRoute) {
            state.topLevelRoute = state.startRoute
        } else {
            currentStack.removeLastOrNull()
        }
    }

    fun returnToScanner() {
        state.topLevelRoute = ScannerRoute
        val scannerStack = state.backStacks[ScannerRoute]
        if (scannerStack != null) {
            while (scannerStack.size > 1) {
                scannerStack.removeLastOrNull()
            }
        }
    }

    fun returnToCollection() {
        val previousTopLevel = state.topLevelRoute
        if (previousTopLevel != CollectionRoute) {
            val previousStack = state.backStacks[previousTopLevel]
            if (previousStack != null) {
                while (previousStack.size > 1) {
                    previousStack.removeLastOrNull()
                }
            }
        }
        state.topLevelRoute = CollectionRoute
        val collectionStack = state.backStacks[CollectionRoute]
        if (collectionStack != null) {
            while (collectionStack.size > 1) {
                collectionStack.removeLastOrNull()
            }
        }
    }
}
