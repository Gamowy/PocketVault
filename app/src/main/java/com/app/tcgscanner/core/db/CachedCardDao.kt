package com.app.tcgscanner.core.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedCardDao {
    @Query("SELECT * FROM cached_cards WHERE cardId = :cardId LIMIT 1")
    suspend fun getById(cardId: String): CachedCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedCardEntity)

    @Query("SELECT COUNT(*) FROM cached_cards")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM cached_cards")
    suspend fun clearAll()

    @Query(
        """
        DELETE FROM cached_cards
        WHERE cardId NOT IN (
            SELECT cardId FROM cached_cards
            ORDER BY fetchedAtMs DESC
            LIMIT :maxEntries
        )
        AND cardId NOT IN (
            SELECT cardId FROM collection_cards
        )
        """,
    )
    suspend fun pruneToLimit(maxEntries: Int)
}
