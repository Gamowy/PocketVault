package com.app.tcgscanner.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.app.tcgscanner.ui.navigation.CardDetailRoute

class CardDetailViewModel(
    val route: CardDetailRoute
) : ViewModel() {

    class Factory(
        private val route: CardDetailRoute
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CardDetailViewModel(route) as T
        }
    }
}
