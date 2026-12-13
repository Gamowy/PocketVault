package com.app.tcgscanner.ui.views

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.app.tcgscanner.R
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun themePricingCacheAndWipeActions_invokeExpectedCallbacks() {
        var selectedTheme: ThemeMode? = null
        var selectedPricing: PricingProvider? = null
        var cacheCleared = false
        var collectionWiped = false
        var aboutClicked = false

        composeRule.setContent {
            TcgScannerTheme {
                SettingsScreen(
                    userPreferences = UserPreferences(),
                    cachedCardCount = 12,
                    collectionCardCount = 5,
                    onThemeModeSelected = { selectedTheme = it },
                    onAppLanguageSelected = {},
                    onPricingProviderSelected = { selectedPricing = it },
                    onClearCardCache = { cacheCleared = true },
                    onWipeCollection = { collectionWiped = true },
                    onAboutClick = { aboutClicked = true },
                )
            }
        }

        val activity = composeRule.activity

        composeRule.onNodeWithText(activity.getString(R.string.settings_theme_dark)).performClick()
        assertEquals(ThemeMode.DARK, selectedTheme)

        composeRule.onNodeWithText(activity.getString(R.string.pricing_tcgplayer_title))
            .performScrollTo()
            .performClick()
        assertEquals(PricingProvider.TCGPLAYER, selectedPricing)

        composeRule.onNodeWithText(activity.getString(R.string.settings_cache_clear_action))
            .performScrollTo()
            .performClick()
        assertTrue(cacheCleared)

        composeRule.onNodeWithText(activity.getString(R.string.settings_collection_wipe_action))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(activity.getString(R.string.settings_collection_wipe_dialog_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.settings_collection_wipe_confirm))
            .performClick()
        assertTrue(collectionWiped)

        composeRule.onNodeWithText(activity.getString(R.string.settings_about_title))
            .performScrollTo()
            .performClick()
        assertTrue(aboutClicked)
    }
}
