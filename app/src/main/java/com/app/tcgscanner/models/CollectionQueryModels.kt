package com.app.tcgscanner.models

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.app.tcgscanner.R

enum class CollectionSortOption(
    @StringRes val labelResId: Int,
    @StringRes val shortLabelResId: Int,
) {
    DATE_ADDED_DESC(
        labelResId = R.string.collection_sort_newest,
        shortLabelResId = R.string.collection_sort_newest_short,
    ),
    DATE_ADDED_ASC(
        labelResId = R.string.collection_sort_oldest,
        shortLabelResId = R.string.collection_sort_oldest_short,
    ),
    NAME_ASC(
        labelResId = R.string.collection_sort_name_asc,
        shortLabelResId = R.string.collection_sort_name_asc_short,
    ),
    NAME_DESC(
        labelResId = R.string.collection_sort_name_desc,
        shortLabelResId = R.string.collection_sort_name_desc_short,
    ),
    PRICE_DESC(
        labelResId = R.string.collection_sort_price_desc,
        shortLabelResId = R.string.collection_sort_price_desc_short,
    ),
    PRICE_ASC(
        labelResId = R.string.collection_sort_price_asc,
        shortLabelResId = R.string.collection_sort_price_asc_short,
    ),
    CONDITION_BEST(
        labelResId = R.string.collection_sort_condition_best,
        shortLabelResId = R.string.collection_sort_condition_best_short,
    ),
}

@Immutable
data class CollectionFilterState(
    val searchQuery: String = "",
    val sortOption: CollectionSortOption = CollectionSortOption.DATE_ADDED_DESC,
    val selectedConditions: Set<CardCondition> = emptySet(),
    val selectedSetId: String? = null,
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedConditions.isNotEmpty() ||
            selectedSetId != null
}
