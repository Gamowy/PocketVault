package com.app.tcgscanner.models

import androidx.compose.runtime.Immutable
import java.text.DecimalFormat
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

enum class TcgPlayerVariantType {
    NORMAL,
    HOLOFOIL,
    REVERSE_HOLOFOIL,
    FIRST_EDITION,
    FIRST_EDITION_HOLOFOIL,
    UNLIMITED,
    UNLIMITED_HOLOFOIL,
}

@Immutable
data class TcgPlayerPriceVariant(
    val type: TcgPlayerVariantType,
    val market: Float? = null,
    val low: Float? = null,
    val mid: Float? = null,
    val high: Float? = null,
    val directLow: Float? = null,
) {
    val hasAnyPrice: Boolean
        get() = market != null ||
            low != null ||
            mid != null ||
            high != null ||
            directLow != null

    val primaryPrice: Float?
        get() = market ?: mid ?: low ?: directLow ?: high
}

@Immutable
data class TcgPlayerPricing(
    val currency: String = "USD",
    val updated: String? = null,
    val variants: List<TcgPlayerPriceVariant> = emptyList(),
) {
    val hasAnyPrice: Boolean
        get() = variants.any { it.hasAnyPrice }

    val updatedDate: String?
        get() = updated?.substringBefore('T')?.takeIf { it.isNotBlank() }

    val primaryVariant: TcgPlayerPriceVariant?
        get() = variants.firstOrNull { it.hasAnyPrice }

    val secondaryVariant: TcgPlayerPriceVariant?
        get() = variants.filter { it.hasAnyPrice }.getOrNull(1)
}

@Immutable
data class CardPricing(
    val cardmarket: CardMarketPricing? = null,
    val tcgplayer: TcgPlayerPricing? = null,
) {
    val hasAnyPrice: Boolean
        get() = cardmarket?.hasAnyPrice == true || tcgplayer?.hasAnyPrice == true
}

sealed interface CardPricingState {
    data object Loading : CardPricingState
    data class Loaded(val pricing: CardPricing) : CardPricingState
    data object Unavailable : CardPricingState
}

fun formatCardPrice(
    price: Float,
    currencyCode: String,
    locale: Locale = Locale.getDefault(),
): String {
    val normalizedCode = currencyCode.uppercase(Locale.ROOT)
    return runCatching {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        formatter.currency = Currency.getInstance(normalizedCode)
        if (normalizedCode == "USD" && formatter is DecimalFormat) {
            val symbols = formatter.decimalFormatSymbols
            symbols.currencySymbol = "$"
            formatter.decimalFormatSymbols = symbols
        }
        formatter.maximumFractionDigits = 2
        formatter.minimumFractionDigits = 2
        formatter.format(price.toDouble())
    }.getOrElse {
        if (normalizedCode == "USD") {
            String.format(locale, "$%.2f", price)
        } else {
            String.format(locale, "%.2f %s", price, currencyCode)
        }
    }
}
