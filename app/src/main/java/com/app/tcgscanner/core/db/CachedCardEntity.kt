package com.app.tcgscanner.core.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cached_cards",
    indices = [
        Index(value = ["fetchedAtMs"]),
        Index(value = ["setId"]),
    ],
)
data class CachedCardEntity(
    @PrimaryKey val cardId: String,
    val name: String,
    val setId: String,
    val setName: String,
    val localId: String,
    val rarity: String?,
    val cardmarketPrice: Float?,
    val tcgplayerPrice: Float?,
    val payloadJson: String,
    val fetchedAtMs: Long,
)
