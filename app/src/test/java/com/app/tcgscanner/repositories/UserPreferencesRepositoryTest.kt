package com.app.tcgscanner.repositories

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun defaultPreferences_matchSystemDefaults() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") },
        )
        val repository = UserPreferencesRepository(dataStore)

        assertEquals(
            UserPreferences(
                themeMode = ThemeMode.SYSTEM,
                appLanguage = AppLanguage.SYSTEM,
                pricingProvider = PricingProvider.CARDMARKET,
            ),
            repository.userPreferences.first(),
        )
    }

    @Test
    fun setters_persistThemeLanguageAndPricingProvider() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") },
        )
        val repository = UserPreferencesRepository(dataStore)

        repository.setThemeMode(ThemeMode.DARK)
        repository.setAppLanguage(AppLanguage.POLISH)
        repository.setPricingProvider(PricingProvider.TCGPLAYER)

        val updated = repository.userPreferences.first()
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(AppLanguage.POLISH, updated.appLanguage)
        assertEquals(PricingProvider.TCGPLAYER, updated.pricingProvider)
    }

    @Test
    fun invalidStoredEnumNames_fallBackSafelyToDefaults() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") },
        )
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("theme_mode")] = "NEON_MODE"
            prefs[stringPreferencesKey("app_language")] = "KLINGON"
            prefs[stringPreferencesKey("pricing_provider")] = "UNKNOWN"
        }
        val repository = UserPreferencesRepository(dataStore)

        assertEquals(UserPreferences(), repository.userPreferences.first())
    }
}
