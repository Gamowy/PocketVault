package com.app.tcgscanner.repositories

import com.app.tcgscanner.core.db.CollectionCardDao
import com.app.tcgscanner.core.db.CollectionCardEntity
import com.app.tcgscanner.core.db.CollectionCardWithPrice
import com.app.tcgscanner.models.CardCondition
import kotlinx.coroutines.flow.Flow

class CollectionRepository(
    private val collectionCardDao: CollectionCardDao,
) {
    fun observeAll(): Flow<List<CollectionCardWithPrice>> = collectionCardDao.observeAll()

    fun observeById(entryId: Long): Flow<CollectionCardEntity?> =
        collectionCardDao.observeById(entryId)

    fun observeCount(): Flow<Int> = collectionCardDao.observeCount()

    suspend fun addCard(entity: CollectionCardEntity): Long = collectionCardDao.insert(entity)

    suspend fun updateCondition(entryId: Long, condition: CardCondition) {
        collectionCardDao.updateCondition(entryId = entryId, condition = condition.name)
    }

    suspend fun backfillImageUrls(cardId: String, imageLowUrl: String, imageHighUrl: String) {
        collectionCardDao.backfillImageUrls(
            cardId = cardId,
            imageLowUrl = imageLowUrl,
            imageHighUrl = imageHighUrl,
        )
    }

    suspend fun deleteEntry(entryId: Long) {
        collectionCardDao.deleteById(entryId)
    }

    suspend fun clearCollection() {
        collectionCardDao.clearAll()
    }
}
