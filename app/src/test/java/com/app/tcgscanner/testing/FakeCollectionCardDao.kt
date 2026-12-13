package com.app.tcgscanner.testing

import com.app.tcgscanner.core.db.CollectionCardDao
import com.app.tcgscanner.core.db.CollectionCardEntity
import com.app.tcgscanner.core.db.CollectionCardWithPrice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

class FakeCollectionCardDao(
    private val priceLookup: (cardId: String) -> Triple<Float?, Float?, Long?> = {
        Triple(null, null, null)
    },
) : CollectionCardDao {

    private val nextId = AtomicLong(1L)
    private val entries = MutableStateFlow<List<CollectionCardEntity>>(emptyList())

    val currentEntries: List<CollectionCardEntity>
        get() = entries.value

    override fun observeAll(): Flow<List<CollectionCardWithPrice>> = entries.map { list ->
        list
            .sortedWith(
                compareByDescending<CollectionCardEntity> { it.addedAtMs }
                    .thenByDescending { it.id },
            )
            .map { entry ->
                val (cmPrice, tpPrice, fetchedAtMs) = priceLookup(entry.cardId)
                CollectionCardWithPrice(
                    entry = entry,
                    cardmarketPrice = cmPrice,
                    tcgplayerPrice = tpPrice,
                    cachedFetchedAtMs = fetchedAtMs,
                )
            }
    }

    override fun observeById(entryId: Long): Flow<CollectionCardEntity?> = entries.map { list ->
        list.firstOrNull { it.id == entryId }
    }

    override fun observeCount(): Flow<Int> = entries.map { it.size }

    override suspend fun insert(entity: CollectionCardEntity): Long {
        val assignedId = if (entity.id == 0L) nextId.getAndIncrement() else entity.id
        val stored = entity.copy(id = assignedId)
        entries.update { it + stored }
        return assignedId
    }

    override suspend fun updateCondition(entryId: Long, condition: String) {
        entries.update { list ->
            list.map { if (it.id == entryId) it.copy(condition = condition) else it }
        }
    }

    override suspend fun backfillImageUrls(
        cardId: String,
        imageLowUrl: String,
        imageHighUrl: String,
    ) {
        entries.update { list ->
            list.map { entry ->
                if (entry.cardId == cardId &&
                    (entry.imageLowUrl == null || entry.imageHighUrl == null)
                ) {
                    entry.copy(
                        imageLowUrl = entry.imageLowUrl ?: imageLowUrl,
                        imageHighUrl = entry.imageHighUrl ?: imageHighUrl,
                    )
                } else {
                    entry
                }
            }
        }
    }

    override suspend fun deleteById(entryId: Long) {
        entries.update { list -> list.filterNot { it.id == entryId } }
    }

    override suspend fun clearAll() {
        entries.value = emptyList()
    }
}
