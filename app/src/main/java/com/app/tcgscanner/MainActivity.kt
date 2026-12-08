package com.app.tcgscanner

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.ui.TcgScannerApp
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.viewmodels.UserPreferencesViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {
    private val preferencesViewModel: UserPreferencesViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by preferencesViewModel.preferences.collectAsStateWithLifecycle()
            val currentPreferences = preferences ?: return@setContent

            val darkTheme = when (currentPreferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        DefaultLightScrim,
                        DefaultDarkScrim,
                    ) { darkTheme },
                )
                onDispose {}
            }

            TcgScannerTheme(darkTheme = darkTheme) {
                TcgScannerApp(
                    userPreferences = currentPreferences,
                    onThemeModeSelected = preferencesViewModel::setThemeMode,
                    onAppLanguageSelected = preferencesViewModel::setAppLanguage,
                    onPricingProviderSelected = preferencesViewModel::setPricingProvider,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        preferencesViewModel.syncLanguageFromSystemIfNeeded()
    }

    private companion object {
        val DefaultLightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DefaultDarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
