package com.app.tcgscanner.core.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionCardDao {
    @Query(
        """
        SELECT collection_cards.*,
               cached_cards.cardmarketPrice AS cardmarketPrice,
               cached_cards.tcgplayerPrice AS tcgplayerPrice,
               cached_cards.fetchedAtMs AS cachedFetchedAtMs
        FROM collection_cards
        LEFT JOIN cached_cards ON collection_cards.cardId = cached_cards.cardId
        ORDER BY collection_cards.addedAtMs DESC, collection_cards.id DESC
        """,
    )
    fun observeAll(): Flow<List<CollectionCardWithPrice>>

    @Query("SELECT * FROM collection_cards WHERE id = :entryId LIMIT 1")
    fun observeById(entryId: Long): Flow<CollectionCardEntity?>

    @Query("SELECT COUNT(*) FROM collection_cards")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CollectionCardEntity): Long

    @Query("UPDATE collection_cards SET condition = :condition WHERE id = :entryId")
    suspend fun updateCondition(entryId: Long, condition: String)

    @Query(
        """
        UPDATE collection_cards
        SET imageLowUrl = COALESCE(imageLowUrl, :imageLowUrl),
            imageHighUrl = COALESCE(imageHighUrl, :imageHighUrl)
        WHERE cardId = :cardId AND (imageLowUrl IS NULL OR imageHighUrl IS NULL)
        """,
    )
    suspend fun backfillImageUrls(cardId: String, imageLowUrl: String, imageHighUrl: String)

    @Query("DELETE FROM collection_cards WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query("DELETE FROM collection_cards")
    suspend fun clearAll()
}
