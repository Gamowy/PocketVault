package com.app.tcgscanner.models

import androidx.compose.runtime.Immutable
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

@Immutable
data class CardMarketPriceVariant(
    val trend: Float? = null,
    val low: Float? = null,
    val avg: Float? = null,
    val avg1: Float? = null,
    val avg7: Float? = null,
    val avg30: Float? = null,
) {
    val hasAnyPrice: Boolean
        get() = trend != null ||
            low != null ||
            avg != null ||
            avg1 != null ||
            avg7 != null ||
            avg30 != null

    val primaryPrice: Float?
        get() = trend ?: avg ?: low ?: avg7 ?: avg30 ?: avg1
}

@Immutable
data class CardMarketPricing(
    val currency: String = "EUR",
    val updated: String? = null,
    val normal: CardMarketPriceVariant = CardMarketPriceVariant(),
    val holo: CardMarketPriceVariant = CardMarketPriceVariant(),
) {
    val hasAnyPrice: Boolean
        get() = normal.hasAnyPrice || holo.hasAnyPrice

    val updatedDate: String?
        get() = updated?.substringBefore('T')?.takeIf { it.isNotBlank() }
}

sealed interface CardPricingState {
    data object Loading : CardPricingState
    data class Loaded(val pricing: CardMarketPricing) : CardPricingState
    data object Unavailable : CardPricingState
}

fun formatCardPrice(
    price: Float,
    currencyCode: String,
    locale: Locale = Locale.getDefault(),
): String {
    return runCatching {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        formatter.currency = Currency.getInstance(currencyCode.uppercase(Locale.ROOT))
        formatter.maximumFractionDigits = 2
        formatter.minimumFractionDigits = 2
        formatter.format(price.toDouble())
    }.getOrElse {
        String.format(locale, "%.2f %s", price, currencyCode)
    }
}
