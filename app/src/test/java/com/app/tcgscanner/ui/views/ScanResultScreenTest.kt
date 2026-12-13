package com.app.tcgscanner.ui.views

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.app.tcgscanner.R
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.testing.TestFixtures
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.viewmodels.CardScannerUiState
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
class ScanResultScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun resultState_displaysTopMatchAndTriggersAddDetailAndManualAddCallbacks() {
        val result = TestFixtures.recognitionResult(imagePath = "/tmp/card.jpg")
        val state = MutableStateFlow(CardScannerUiState(result = result))
        var addedCardId: String? = null
        var viewedCardId: String? = null
        var manualAddClicked = false

        composeRule.setContent {
            TcgScannerTheme {
                ScanResultScreen(
                    imagePath = "/tmp/card.jpg",
                    scannerState = state,
                    pricingProvider = PricingProvider.CARDMARKET,
                    onIdentifyRequested = {},
                    onLoadCardsDetails = {},
                    onAddToCollection = { addedCardId = it },
                    onViewCardDetail = { viewedCardId = it },
                    onManualAddClick = { manualAddClicked = true },
                    onBack = {},
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onAllNodesWithText("Furret").onFirst().assertIsDisplayed()

        composeRule.onNodeWithText(activity.getString(R.string.manual_add_action)).performClick()
        assertTrue(manualAddClicked)

        val addLabel = activity.getString(R.string.action_add_to_collection)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(addLabel))
        composeRule.onNodeWithText(addLabel).performClick()
        assertEquals("swsh3-136", addedCardId)

        val detailsLabel = activity.getString(R.string.action_open_card_details)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(detailsLabel))
        composeRule.onNodeWithText(detailsLabel).performClick()
        assertEquals("swsh3-136", viewedCardId)
    }

    @Test
    fun errorState_displaysErrorMessageAndRetryCallback() {
        val state = MutableStateFlow(CardScannerUiState(error = "Decode failed"))
        var retriedPath: String? = null

        composeRule.setContent {
            TcgScannerTheme {
                ScanResultScreen(
                    imagePath = "/tmp/bad.jpg",
                    scannerState = state,
                    pricingProvider = PricingProvider.CARDMARKET,
                    onIdentifyRequested = { retriedPath = it },
                    onLoadCardsDetails = {},
                    onAddToCollection = {},
                    onViewCardDetail = {},
                    onManualAddClick = {},
                    onBack = {},
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText("Decode failed").assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.action_retry)).performClick()
        assertEquals("/tmp/bad.jpg", retriedPath)
    }
}
