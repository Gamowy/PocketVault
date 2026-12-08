package com.app.tcgscanner.core.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.app.tcgscanner.models.CardCondition

@Entity(
    tableName = "collection_cards",
    indices = [
        Index(value = ["cardId"]),
        Index(value = ["addedAtMs"]),
        Index(value = ["setId"]),
    ],
)
data class CollectionCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cardId: String,
    val name: String,
    val setId: String,
    val setName: String,
    val localId: String,
    val imageLowUrl: String?,
    val imageHighUrl: String?,
    val condition: String = CardCondition.NEAR_MINT.name,
    val addedAtMs: Long,
) {
    val parsedCondition: CardCondition
        get() = CardCondition.fromStorageKey(condition)
}

data class CollectionCardWithPrice(
    @Embedded val entry: CollectionCardEntity,
    val cardmarketPrice: Float?,
    val tcgplayerPrice: Float?,
    val cachedFetchedAtMs: Long?,
)
