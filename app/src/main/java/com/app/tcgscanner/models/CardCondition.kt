package com.app.tcgscanner.models

import androidx.annotation.StringRes
import com.app.tcgscanner.R

enum class CardCondition(
    val shortCode: String,
    @StringRes val labelResId: Int,
) {
    MINT(shortCode = "MT", labelResId = R.string.card_condition_mint),
    NEAR_MINT(shortCode = "NM", labelResId = R.string.card_condition_near_mint),
    LIGHTLY_PLAYED(shortCode = "LP", labelResId = R.string.card_condition_lightly_played),
    MODERATELY_PLAYED(shortCode = "MP", labelResId = R.string.card_condition_moderately_played),
    HEAVILY_PLAYED(shortCode = "HP", labelResId = R.string.card_condition_heavily_played),
    DAMAGED(shortCode = "DMG", labelResId = R.string.card_condition_damaged),
    ;

    companion object {
        fun fromStorageKey(value: String?): CardCondition {
            if (value.isNullOrBlank()) return NEAR_MINT
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NEAR_MINT
        }
    }
}
