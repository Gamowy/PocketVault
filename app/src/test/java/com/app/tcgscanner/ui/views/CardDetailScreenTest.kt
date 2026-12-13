package com.app.tcgscanner.ui.views

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.testing.TestFixtures
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.viewmodels.CardImageState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class CardDetailScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun previewAddMode_displaysAttributesAndInvokesAddCallback() {
        var addClicked = false
        val details = TestFixtures.cardDetailInfo()

        composeRule.setContent {
            TcgScannerTheme {
                CardDetailScreen(
                    cardId = details.id,
                    cardMeta = TestFixtures.furretMeta,
                    onBack = {},
                    imageState = CardImageState.Unavailable,
                    pricingState = CardPricingState.Loaded(TestFixtures.cardPricing()),
                    detailsState = CardDetailsState.Loaded(details),
                    showAddToCollection = true,
                    onAddToCollection = { addClicked = true },
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onAllNodesWithText("Furret").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("136 / 189").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("swsh3-136").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(activity.getString(R.string.action_add_short)).performClick()
        assertTrue(addClicked)
    }

    @Test
    fun savedCollectionEntry_opensRemoveDialogAndConfirmsRemoval() {
        var removed = false
        val entry = TestFixtures.collectionEntity()
        val details = TestFixtures.cardDetailInfo()

        composeRule.setContent {
            TcgScannerTheme {
                CardDetailScreen(
                    cardId = entry.cardId,
                    cardMeta = TestFixtures.furretMeta,
                    onBack = {},
                    imageState = CardImageState.Unavailable,
                    pricingState = CardPricingState.Unavailable,
                    detailsState = CardDetailsState.Loaded(details),
                    collectionEntry = entry,
                    onUpdateCondition = {},
                    onRemoveFromCollection = { removed = true },
                )
            }
        }

        val activity = composeRule.activity
        val removeLabel = activity.getString(R.string.action_remove_short)

        // Click header Remove pill -> opens confirmation dialog
        composeRule.onNodeWithText(removeLabel).performClick()
        composeRule.onNodeWithText(activity.getString(R.string.collection_remove_dialog_title)).assertIsDisplayed()

        // Confirm removal inside AlertDialog (last matching node is the dialog button)
        val removeNodes = composeRule.onAllNodesWithText(removeLabel)
        removeNodes[1].performClick()
        assertTrue(removed)
    }
}
