package com.app.tcgscanner.ui.views

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CollectionFilterState
import com.app.tcgscanner.testing.TestFixtures
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.viewmodels.CardScannerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class CollectionScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyState_displaysScanAndManualAddActions() {
        var scanClicked = false
        var manualAddClicked = false

        composeRule.setContent {
            TcgScannerTheme {
                CollectionScreen(
                    reselectEvents = emptyFlow(),
                    collectionCards = MutableStateFlow(emptyList()),
                    collectionCount = MutableStateFlow(0),
                    scannerState = MutableStateFlow(CardScannerUiState()),
                    onCardClick = { _, _ -> },
                    onScanCardClick = { scanClicked = true },
                    onManualAddClick = { manualAddClicked = true },
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText(activity.getString(R.string.collection_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.collection_empty_action)).performClick()
        assertTrue(scanClicked)

        composeRule.onNodeWithText(activity.getString(R.string.manual_add_action)).performClick()
        assertTrue(manualAddClicked)
    }

    @Test
    fun populatedCollection_rendersCardsFabAndHandlesSelection() {
        val furret = TestFixtures.collectionCardWithPrice(
            entity = TestFixtures.collectionEntity(id = 10L, cardId = "swsh3-136", name = "Furret"),
            cardmarketPrice = 0.25f,
        )
        val charizard = TestFixtures.collectionCardWithPrice(
            entity = TestFixtures.collectionEntity(
                id = 20L,
                cardId = "base1-4",
                name = "Charizard",
                setId = "base1",
                setName = "Base Set",
                localId = "4",
            ),
            cardmarketPrice = 250.00f,
        )
        var clickedCard: Pair<String, Long>? = null
        var fabClicked = false

        composeRule.setContent {
            TcgScannerTheme {
                CollectionScreen(
                    reselectEvents = emptyFlow(),
                    collectionCards = MutableStateFlow(listOf(furret, charizard)),
                    collectionCount = MutableStateFlow(2),
                    scannerState = MutableStateFlow(CardScannerUiState()),
                    onCardClick = { cardId, entryId -> clickedCard = cardId to entryId },
                    onManualAddClick = { fabClicked = true },
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText("Furret").assertIsDisplayed()
        composeRule.onNodeWithText("Charizard").assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.collection_count_format, 2)).assertIsDisplayed()

        composeRule.onNodeWithText("Charizard").performClick()
        assertEquals("base1-4" to 20L, clickedCard)

        composeRule.onNodeWithContentDescription(activity.getString(R.string.manual_add_fab_cd)).performClick()
        assertTrue(fabClicked)
    }

    @Test
    fun activeFilterWithNoMatches_displaysEmptyFilterStateAndResetAction() {
        val furret = TestFixtures.collectionCardWithPrice()
        var clearFiltersClicked = false

        composeRule.setContent {
            TcgScannerTheme {
                CollectionScreen(
                    reselectEvents = emptyFlow(),
                    collectionCards = MutableStateFlow(listOf(furret)),
                    collectionCount = MutableStateFlow(1),
                    filterStateFlow = MutableStateFlow(CollectionFilterState(searchQuery = "Mewtwo")),
                    scannerState = MutableStateFlow(CardScannerUiState()),
                    onCardClick = { _, _ -> },
                    onClearAllFilters = { clearFiltersClicked = true },
                )
            }
        }

        val activity = composeRule.activity
        composeRule.onNodeWithText(activity.getString(R.string.collection_no_matches_title)).assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.collection_clear_filters_action)).performClick()
        assertTrue(clearFiltersClicked)
    }
}
