package com.app.tcgscanner.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.app.tcgscanner.core.db.TcgScannerDatabase
import com.app.tcgscanner.core.ml.CardEmbedder
import com.app.tcgscanner.core.ml.CardEmbedderFactory
import com.app.tcgscanner.repositories.CardCatalogLoader
import com.app.tcgscanner.repositories.CardIndexLoader
import com.app.tcgscanner.repositories.CardRepository
import com.app.tcgscanner.repositories.CollectionRepository
import com.app.tcgscanner.repositories.UserPreferencesRepository
import com.app.tcgscanner.repositories.userPreferencesDataStore
import com.app.tcgscanner.services.TcgDexFetch
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.viewmodels.CardDetailViewModel
import com.app.tcgscanner.viewmodels.CardScannerViewModel
import com.app.tcgscanner.viewmodels.CollectionViewModel
import com.app.tcgscanner.viewmodels.ManualCardSearchViewModel
import com.app.tcgscanner.viewmodels.UserPreferencesViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val databaseModule = module {
    single { TcgScannerDatabase.getInstance(androidContext()) }
    single { get<TcgScannerDatabase>().cachedCardDao() }
    single { get<TcgScannerDatabase>().collectionCardDao() }
}

val networkModule = module {
    single { TcgDexFetch.createDefaultJsonCodec() }
    single { TcgDexFetch.createDefaultHttpClient(jsonCodec = get()) }
    single {
        TcgDexFetch(
            cachedCardDao = get(),
            jsonCodec = get(),
            client = get(),
        )
    }
}

val preferencesModule = module {
    single<DataStore<Preferences>> { androidContext().userPreferencesDataStore }
    single { UserPreferencesRepository(dataStore = get()) }
}

val mlModule = module {
    single { CardIndexLoader { CardRepository.loadFromAssets(androidContext()) } }
    single { CardCatalogLoader { CardRepository.loadCatalogFromAssets(androidContext()) } }
    single { CardEmbedderFactory { accelerator -> CardEmbedder(androidContext(), accelerator) } }
}

val repositoryModule = module {
    single { CollectionRepository(collectionCardDao = get()) }
}

val viewModelModule = module {
    viewModel { UserPreferencesViewModel(repository = get()) }
    viewModel { CollectionViewModel(repository = get()) }
    viewModel {
        ManualCardSearchViewModel(
            cardCatalogLoader = get(),
            tcgDexFetch = get(),
        )
    }
    viewModel {
        CardScannerViewModel(
            app = androidApplication(),
            tcgDexFetch = get(),
            cardIndexLoader = get(),
            cardEmbedderFactory = get(),
        )
    }
    viewModel { (route: CardDetailRoute) ->
        CardDetailViewModel(route = route)
    }
}

val appModules = listOf(
    databaseModule,
    networkModule,
    preferencesModule,
    mlModule,
    repositoryModule,
    viewModelModule,
)
