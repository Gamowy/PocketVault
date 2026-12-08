package com.app.tcgscanner.viewmodels

import android.app.Application
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.repositories.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserPreferencesViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = UserPreferencesRepository(app)

    val preferences: StateFlow<UserPreferences?> = repository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            val savedPreferences = repository.userPreferences.first()
            val currentOsLanguage = currentAppCompatLanguage()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (currentOsLanguage != savedPreferences.appLanguage) {
                    repository.setAppLanguage(currentOsLanguage)
                }
            } else if (savedPreferences.appLanguage != currentOsLanguage) {
                applyAppLanguage(savedPreferences.appLanguage)
            }
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(themeMode)
        }
    }

    fun setAppLanguage(appLanguage: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguage(appLanguage)
            applyAppLanguage(appLanguage)
        }
    }

    fun setPricingProvider(pricingProvider: PricingProvider) {
        viewModelScope.launch {
            repository.setPricingProvider(pricingProvider)
        }
    }

    fun syncLanguageFromSystemIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        viewModelScope.launch {
            val savedLanguage = repository.userPreferences.first().appLanguage
            val currentOsLanguage = currentAppCompatLanguage()
            if (currentOsLanguage != savedLanguage) {
                repository.setAppLanguage(currentOsLanguage)
            }
        }
    }

    private fun currentAppCompatLanguage(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        val tag = if (locales.isEmpty) null else locales.get(0)?.toLanguageTag()
        return AppLanguage.fromLanguageTag(tag)
    }

    private fun applyAppLanguage(language: AppLanguage) {
        val localeList = if (language.languageTag != null) {
            LocaleListCompat.forLanguageTags(language.languageTag)
        } else {
            LocaleListCompat.getEmptyLocaleList()
        }
        if (AppCompatDelegate.getApplicationLocales() != localeList) {
            AppCompatDelegate.setApplicationLocales(localeList)
        }
    }
}
