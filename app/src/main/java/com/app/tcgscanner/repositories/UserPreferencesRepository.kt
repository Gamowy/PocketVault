package com.app.tcgscanner.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.userPreferencesDataStore

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val themeMode = prefs[THEME_MODE_KEY]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM
            val appLanguage = prefs[APP_LANGUAGE_KEY]
                ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.SYSTEM
            val pricingProvider = prefs[PRICING_PROVIDER_KEY]
                ?.let { runCatching { PricingProvider.valueOf(it) }.getOrNull() }
                ?: PricingProvider.CARDMARKET

            UserPreferences(
                themeMode = themeMode,
                appLanguage = appLanguage,
                pricingProvider = pricingProvider,
            )
        }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = themeMode.name
        }
    }

    suspend fun setAppLanguage(appLanguage: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[APP_LANGUAGE_KEY] = appLanguage.name
        }
    }

    suspend fun setPricingProvider(pricingProvider: PricingProvider) {
        dataStore.edit { prefs ->
            prefs[PRICING_PROVIDER_KEY] = pricingProvider.name
        }
    }

    private companion object {
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE_KEY = stringPreferencesKey("app_language")
        val PRICING_PROVIDER_KEY = stringPreferencesKey("pricing_provider")
    }
}
