package com.app.tcgscanner.ui.views

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.viewmodels.CardScannerUiState
import com.app.tcgscanner.viewmodels.ManualCardSearchUiState
import com.app.tcgscanner.viewmodels.ManualSearchResultItem
import com.app.tcgscanner.viewmodels.ManualSearchSource
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class ManualAddCardScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun resultsList_opensDetailOnRowTapAndQuickAddsOnPlusClick() {
        val item = ManualSearchResultItem(
            cardId = "base1-4",
            name = "Charizard",
            localId = "4",
            setId = "base1",
            setName = "Base Set",
        )
        val state = MutableStateFlow(
            ManualCardSearchUiState(
                query = "Char",
                source = ManualSearchSource.LOCAL,
                totalLocalCards = 5242,
                isLoadingCatalog = false,
                results = listOf(item),
                totalMatchingCount = 1,
            ),
        )
        var detailClicked: ManualSearchResultItem? = null
        var quickAdded: ManualSearchResultItem? = null
        var selectedSource: ManualSearchSource? = null

        composeRule.setContent {
            TcgScannerTheme {
                ManualAddCardScreen(
                    searchStateFlow = state,
                    scannerState = MutableStateFlow(CardScannerUiState()),
                    onQueryChange = {},
                    onClearQuery = {},
                    onSourceSelected = { selectedSource = it },
                    onSetSelected = {},
                    onRetryOnlineSearch = {},
                    onLoadCardDetails = {},
                    onCardClick = { detailClicked = it },
                    onQuickAddClick = { quickAdded = it },
                    onBack = {},
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText("Charizard").assertIsDisplayed().performClick()
        assertEquals(item, detailClicked)

        composeRule.onNodeWithContentDescription(
            activity.getString(R.string.manual_add_quick_add_cd, "Charizard"),
        ).performClick()
        assertEquals(item, quickAdded)

        composeRule.onNodeWithText(activity.getString(R.string.manual_add_source_online)).performClick()
        assertEquals(ManualSearchSource.ONLINE, selectedSource)
    }

    @Test
    fun onlineErrorState_displaysRetryAndSwitchOfflineActions() {
        val state = MutableStateFlow(
            ManualCardSearchUiState(
                query = "Pikachu",
                source = ManualSearchSource.ONLINE,
                isLoadingCatalog = false,
                onlineError = "No internet",
            ),
        )
        var retried = false
        var switchedTo: ManualSearchSource? = null

        composeRule.setContent {
            TcgScannerTheme {
                ManualAddCardScreen(
                    searchStateFlow = state,
                    scannerState = MutableStateFlow(CardScannerUiState()),
                    onQueryChange = {},
                    onClearQuery = {},
                    onSourceSelected = { switchedTo = it },
                    onSetSelected = {},
                    onRetryOnlineSearch = { retried = true },
                    onLoadCardDetails = {},
                    onCardClick = {},
                    onQuickAddClick = {},
                    onBack = {},
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText(activity.getString(R.string.manual_add_online_error_title)).assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.action_retry)).performClick()
        assertTrue(retried)

        composeRule.onNodeWithText(activity.getString(R.string.manual_add_switch_offline_cta)).performClick()
        assertEquals(ManualSearchSource.LOCAL, switchedTo)
    }
}
