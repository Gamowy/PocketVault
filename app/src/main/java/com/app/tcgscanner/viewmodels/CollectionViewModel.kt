package com.app.tcgscanner.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.tcgscanner.db.CollectionCardEntity
import com.app.tcgscanner.db.CollectionCardWithPrice
import com.app.tcgscanner.db.TcgScannerDatabase
import com.app.tcgscanner.models.CardCondition
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.models.CollectionFilterState
import com.app.tcgscanner.models.CollectionSortOption
import com.app.tcgscanner.repositories.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CollectionViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = CollectionRepository(
        collectionCardDao = TcgScannerDatabase.getInstance(app).collectionCardDao(),
    )

    val collectionCards: StateFlow<List<CollectionCardWithPrice>> = repository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val collectionCount: StateFlow<Int> = repository.observeCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    private val _filterState = MutableStateFlow(CollectionFilterState())
    val filterState: StateFlow<CollectionFilterState> = _filterState.asStateFlow()

    fun observeEntry(entryId: Long): Flow<CollectionCardEntity?> = repository.observeById(entryId)

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun updateSortOption(option: CollectionSortOption) {
        _filterState.update { it.copy(sortOption = option) }
    }

    fun toggleConditionFilter(condition: CardCondition) {
        _filterState.update { state ->
            val updated = if (condition in state.selectedConditions) {
                state.selectedConditions - condition
            } else {
                state.selectedConditions + condition
            }
            state.copy(selectedConditions = updated)
        }
    }

    fun clearConditionFilters() {
        _filterState.update { it.copy(selectedConditions = emptySet()) }
    }

    fun selectSetFilter(setId: String?) {
        _filterState.update { it.copy(selectedSetId = setId) }
    }

    fun clearAllFilters() {
        _filterState.update { state ->
            state.copy(
                searchQuery = "",
                selectedConditions = emptySet(),
                selectedSetId = null,
            )
        }
    }

    /**
     * Inserts a new standalone collection entry for the scanned card and returns its display name.
     */
    fun addCardToCollection(
        cardId: String,
        cardMeta: CardMeta?,
        imageState: CardImageState?,
        detailsState: CardDetailsState?,
    ): String {
        val loadedDetails = (detailsState as? CardDetailsState.Loaded)?.details
        val loadedImages = imageState as? CardImageState.Loaded

        val resolvedName = loadedDetails?.name
            ?: cardMeta?.name
            ?: cardId
        val resolvedSetId = loadedDetails?.set?.id
            ?: cardMeta?.set_id
            ?: cardId.substringBefore("-", missingDelimiterValue = "")
        val resolvedSetName = loadedDetails?.set?.name
            ?: cardMeta?.set_name
            ?: resolvedSetId
        val resolvedLocalId = loadedDetails?.localId
            ?: cardMeta?.localId
            ?: cardId.substringAfterLast("-", missingDelimiterValue = cardId)

        val entity = CollectionCardEntity(
            cardId = cardId,
            name = resolvedName,
            setId = resolvedSetId,
            setName = resolvedSetName,
            localId = resolvedLocalId,
            imageLowUrl = loadedImages?.lowResUrl,
            imageHighUrl = loadedImages?.highResUrl,
            condition = CardCondition.NEAR_MINT.name,
            addedAtMs = System.currentTimeMillis(),
        )

        viewModelScope.launch {
            repository.addCard(entity)
        }

        return resolvedName
    }

    fun updateCardCondition(entryId: Long, condition: CardCondition) {
        viewModelScope.launch {
            repository.updateCondition(entryId = entryId, condition = condition)
        }
    }

    fun backfillImageUrls(cardId: String, lowResUrl: String, highResUrl: String) {
        viewModelScope.launch {
            repository.backfillImageUrls(
                cardId = cardId,
                imageLowUrl = lowResUrl,
                imageHighUrl = highResUrl,
            )
        }
    }

    fun removeCardFromCollection(entryId: Long) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
        }
    }

    fun clearCollection() {
        _filterState.value = CollectionFilterState()
        viewModelScope.launch {
            repository.clearCollection()
        }
    }
}
