package com.app.tcgscanner.core.di

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.app.tcgscanner.core.db.CachedCardDao
import com.app.tcgscanner.core.db.CollectionCardDao
import com.app.tcgscanner.core.ml.CardEmbedderFactory
import com.app.tcgscanner.repositories.CardCatalogLoader
import com.app.tcgscanner.repositories.CardIndexLoader
import com.app.tcgscanner.repositories.CollectionRepository
import com.app.tcgscanner.repositories.UserPreferencesRepository
import com.app.tcgscanner.services.TcgDexFetch
import com.app.tcgscanner.testing.FakeCachedCardDao
import com.app.tcgscanner.testing.FakeCardEmbeddingEngine
import com.app.tcgscanner.testing.FakeCollectionCardDao
import com.app.tcgscanner.testing.MainDispatcherRule
import com.app.tcgscanner.testing.TestFixtures
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.viewmodels.CardDetailViewModel
import com.app.tcgscanner.viewmodels.CardScannerViewModel
import com.app.tcgscanner.viewmodels.CollectionViewModel
import com.app.tcgscanner.viewmodels.ManualCardSearchViewModel
import com.app.tcgscanner.viewmodels.UserPreferencesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class AppModulesTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun koinGraph_resolvesAllRepositoriesServicesAndViewModels() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = storeScope,
            produceFile = { File(tempFolder.root, "koin_test.preferences_pb") },
        )

        val fakeIndex = com.app.tcgscanner.repositories.CardIndexData(
            cards = TestFixtures.sampleCatalog,
            embeddings = FloatArray(TestFixtures.sampleCatalog.size * 960),
            phashFull = LongArray(TestFixtures.sampleCatalog.size * 4),
            phashArt = LongArray(TestFixtures.sampleCatalog.size * 4),
        )

        val testOverrides = module {
            single<CachedCardDao> { FakeCachedCardDao() }
            single<CollectionCardDao> { FakeCollectionCardDao() }
            single<DataStore<Preferences>> { testDataStore }
            single { CardIndexLoader { fakeIndex } }
            single { CardCatalogLoader { TestFixtures.sampleCatalog } }
            single { CardEmbedderFactory { FakeCardEmbeddingEngine() } }
        }

        val koinApp = koinApplication {
            allowOverride(true)
            androidContext(app)
            modules(appModules + testOverrides)
        }

        try {
            val koin = koinApp.koin
            assertNotNull(koin.get<TcgDexFetch>())
            assertNotNull(koin.get<UserPreferencesRepository>())
            assertNotNull(koin.get<CollectionRepository>())
            assertNotNull(koin.get<UserPreferencesViewModel>())
            assertNotNull(koin.get<CollectionViewModel>())
            assertNotNull(koin.get<ManualCardSearchViewModel>())
            assertNotNull(koin.get<CardScannerViewModel>())

            val route = CardDetailRoute(
                cardId = "base1-4",
                fromManualSearch = true,
            )
            val detailVm = koin.get<CardDetailViewModel> { parametersOf(route) }
            assertEquals("base1-4", detailVm.route.cardId)
        } finally {
            koinApp.close()
            storeScope.cancel()
        }
    }
}
