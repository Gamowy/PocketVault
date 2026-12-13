package com.app.tcgscanner.viewmodels

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.repositories.UserPreferencesRepository
import com.app.tcgscanner.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class UserPreferencesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createViewModel(fileName: String): Pair<UserPreferencesViewModel, CoroutineScope> {
        val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = storeScope,
            produceFile = { File(tempFolder.root, "$fileName.preferences_pb") },
        )
        val repository = UserPreferencesRepository(dataStore)
        return UserPreferencesViewModel(repository) to storeScope
    }

    @Test
    fun emitsDefaultsAndUpdatesThemeAndPricingProvider() = runBlocking {
        val (viewModel, storeScope) = createViewModel("vm_prefs_theme_pricing")
        try {
            val initial = withTimeout(5.seconds) {
                viewModel.preferences.filterNotNull().first()
            }
            assertEquals(ThemeMode.SYSTEM, initial.themeMode)
            assertEquals(PricingProvider.CARDMARKET, initial.pricingProvider)

            viewModel.setThemeMode(ThemeMode.DARK)
            val afterTheme = withTimeout(5.seconds) {
                viewModel.preferences.filterNotNull().first { it.themeMode == ThemeMode.DARK }
            }
            assertEquals(ThemeMode.DARK, afterTheme.themeMode)

            viewModel.setPricingProvider(PricingProvider.TCGPLAYER)
            val afterPricing = withTimeout(5.seconds) {
                viewModel.preferences.filterNotNull().first {
                    it.pricingProvider == PricingProvider.TCGPLAYER
                }
            }
            assertEquals(PricingProvider.TCGPLAYER, afterPricing.pricingProvider)
        } finally {
            storeScope.cancel()
        }
    }

    @Test
    fun setAppLanguage_updatesStoredPreference() = runBlocking {
        val (viewModel, storeScope) = createViewModel("vm_prefs_language")
        try {
            withTimeout(5.seconds) { viewModel.preferences.filterNotNull().first() }

            viewModel.setAppLanguage(AppLanguage.POLISH)

            val updated = withTimeout(5.seconds) {
                viewModel.preferences.filterNotNull().first {
                    it.appLanguage == AppLanguage.POLISH
                }
            }
            assertEquals(AppLanguage.POLISH, updated.appLanguage)
        } finally {
            storeScope.cancel()
        }
    }
}
