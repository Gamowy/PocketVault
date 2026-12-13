package com.app.tcgscanner.viewmodels

import com.app.tcgscanner.models.CardCondition
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CollectionSortOption
import com.app.tcgscanner.repositories.CollectionRepository
import com.app.tcgscanner.testing.FakeCollectionCardDao
import com.app.tcgscanner.testing.MainDispatcherRule
import com.app.tcgscanner.testing.TestFixtures
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun addCardToCollection_prefersLoadedDetailsOverMetaAndDefaultsToNearMint() = runTest {
        val dao = FakeCollectionCardDao()
        val viewModel = CollectionViewModel(CollectionRepository(dao))

        val loadedDetails = TestFixtures.cardDetailInfo(
            id = "swsh3-136",
            name = "Furret (Loaded)",
            setId = "swsh3",
            setName = "Darkness Ablaze",
            localId = "136",
        )
        val loadedImages = CardImageState.Loaded(
            highResUrl = "https://example.com/high.webp",
            lowResUrl = "https://example.com/low.webp",
        )

        val displayName = viewModel.addCardToCollection(
            cardId = "swsh3-136",
            cardMeta = TestFixtures.furretMeta,
            imageState = loadedImages,
            detailsState = CardDetailsState.Loaded(loadedDetails),
        )

        assertEquals("Furret (Loaded)", displayName)
        assertEquals(1, dao.currentEntries.size)
        val saved = dao.currentEntries.first()
        assertEquals("Furret (Loaded)", saved.name)
        assertEquals(CardCondition.NEAR_MINT, saved.parsedCondition)
        assertEquals("https://example.com/low.webp", saved.imageLowUrl)
        assertEquals("https://example.com/high.webp", saved.imageHighUrl)
    }

    @Test
    fun addCardToCollection_fallsBackToCardIdWhenMetaAndDetailsMissing() = runTest {
        val dao = FakeCollectionCardDao()
        val viewModel = CollectionViewModel(CollectionRepository(dao))

        val displayName = viewModel.addCardToCollection(
            cardId = "base1-4",
            cardMeta = null,
            imageState = CardImageState.Unavailable,
            detailsState = CardDetailsState.Unavailable,
        )

        assertEquals("base1-4", displayName)
        val saved = dao.currentEntries.single()
        assertEquals("base1", saved.setId)
        assertEquals("4", saved.localId)
        assertNull(saved.imageLowUrl)
    }

    @Test
    fun updateConditionBackfillAndRemove_modifyRepositoryState() = runTest {
        val dao = FakeCollectionCardDao()
        val viewModel = CollectionViewModel(CollectionRepository(dao))

        viewModel.addCardToCollection(
            cardId = "swsh3-136",
            cardMeta = TestFixtures.furretMeta,
            imageState = null,
            detailsState = null,
        )
        val entryId = dao.currentEntries.single().id

        viewModel.updateCardCondition(entryId, CardCondition.MINT)
        assertEquals(CardCondition.MINT, viewModel.observeEntry(entryId).first()?.parsedCondition)

        viewModel.backfillImageUrls(
            cardId = "swsh3-136",
            lowResUrl = "https://example.com/low.webp",
            highResUrl = "https://example.com/high.webp",
        )
        assertEquals("https://example.com/low.webp", dao.currentEntries.single().imageLowUrl)

        viewModel.removeCardFromCollection(entryId)
        assertTrue(dao.currentEntries.isEmpty())
    }

    @Test
    fun filterActionsAndClearCollection_updateFilterStateCorrectly() = runTest {
        val dao = FakeCollectionCardDao()
        val viewModel = CollectionViewModel(CollectionRepository(dao))

        viewModel.updateSearchQuery("Charizard")
        viewModel.updateSortOption(CollectionSortOption.PRICE_DESC)
        viewModel.toggleConditionFilter(CardCondition.MINT)
        viewModel.toggleConditionFilter(CardCondition.NEAR_MINT)
        viewModel.selectSetFilter("base1")

        var state = viewModel.filterState.value
        assertEquals("Charizard", state.searchQuery)
        assertEquals(CollectionSortOption.PRICE_DESC, state.sortOption)
        assertEquals(setOf(CardCondition.MINT, CardCondition.NEAR_MINT), state.selectedConditions)
        assertEquals("base1", state.selectedSetId)
        assertTrue(state.hasActiveFilters)

        viewModel.toggleConditionFilter(CardCondition.MINT)
        assertEquals(setOf(CardCondition.NEAR_MINT), viewModel.filterState.value.selectedConditions)

        viewModel.clearConditionFilters()
        assertTrue(viewModel.filterState.value.selectedConditions.isEmpty())

        viewModel.clearAllFilters()
        state = viewModel.filterState.value
        assertEquals("", state.searchQuery)
        assertNull(state.selectedSetId)
        assertFalse(state.hasActiveFilters)
        // Sort option is preserved across clearAllFilters
        assertEquals(CollectionSortOption.PRICE_DESC, state.sortOption)

        viewModel.updateSearchQuery("Pikachu")
        viewModel.clearCollection()
        assertEquals("", viewModel.filterState.value.searchQuery)
        assertEquals(CollectionSortOption.DATE_ADDED_DESC, viewModel.filterState.value.sortOption)
    }
}
