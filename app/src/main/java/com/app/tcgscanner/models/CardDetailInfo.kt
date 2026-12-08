package com.app.tcgscanner.models

import androidx.compose.runtime.Immutable

@Immutable
data class CardSetInfo(
    val id: String,
    val name: String,
    val logoUrl: String? = null,
    val symbolUrl: String? = null,
    val officialCount: Int? = null,
    val totalCount: Int? = null,
)

@Immutable
data class CardDetailInfo(
    val id: String,
    val localId: String,
    val name: String,
    val category: String? = null,
    val illustrator: String? = null,
    val rarity: String? = null,
    val set: CardSetInfo? = null,
    val types: List<String> = emptyList(),
    val stage: String? = null,
    val evolveFrom: String? = null,
    val description: String? = null,
) {
    val shouldShowEvolveFrom: Boolean
        get() = !evolveFrom.isNullOrBlank() &&
            !stage.equals("Basic", ignoreCase = true)
}

sealed interface CardDetailsState {
    data object Loading : CardDetailsState
    data class Loaded(val details: CardDetailInfo) : CardDetailsState
    data object Unavailable : CardDetailsState
}
