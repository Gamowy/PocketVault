package com.app.tcgscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Euro
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardMarketPriceVariant
import com.app.tcgscanner.models.CardMarketPricing
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.models.formatCardPrice
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme

/**
 * Full Cardmarket pricing showcase card used on the Card Detail screen.
 */
@Composable
fun CardMarketPricingCard(
    pricingState: CardPricingState?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(TcgTheme.colors.tcgGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = TcgTheme.colors.tcgGold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.pricing_cardmarket_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (pricingState is CardPricingState.Loaded) {
                    pricingState.pricing.updatedDate?.let { updatedDate ->
                        Chip(
                            label = stringResource(R.string.pricing_updated_format, updatedDate),
                        )
                    }
                }
            }

            when (pricingState) {
                null, CardPricingState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TcgTheme.colors.tcgGold,
                        )
                        Text(
                            text = stringResource(R.string.pricing_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                CardPricingState.Unavailable -> {
                    Text(
                        text = stringResource(R.string.pricing_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is CardPricingState.Loaded -> {
                    LoadedCardMarketBody(pricing = pricingState.pricing)
                }
            }
        }
    }
}

@Composable
private fun LoadedCardMarketBody(
    pricing: CardMarketPricing,
) {
    val hasNormal = pricing.normal.hasAnyPrice
    val hasHolo = pricing.holo.hasAnyPrice
    var showHolo by rememberSaveable(pricing) { mutableStateOf(!hasNormal && hasHolo) }
    val activeVariant = if (showHolo && hasHolo) pricing.holo else pricing.normal
    val dash = stringResource(R.string.pricing_dash)

    if (hasNormal && hasHolo) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VariantToggleTab(
                label = stringResource(R.string.pricing_variant_normal),
                selected = !showHolo,
                onClick = { showHolo = false },
                modifier = Modifier.weight(1f),
            )
            VariantToggleTab(
                label = stringResource(R.string.pricing_variant_holo),
                selected = showHolo,
                onClick = { showHolo = true },
                modifier = Modifier.weight(1f),
            )
        }
    } else if (hasHolo) {
        Chip(
            label = stringResource(R.string.pricing_variant_holo),
            containerColor = TcgTheme.colors.holoAccent.copy(alpha = 0.16f),
            contentColor = TcgTheme.colors.holoAccent,
        )
    }

    // Main 3-column metrics: Trend / Low / Avg
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PriceMetricTile(
            label = stringResource(R.string.pricing_trend_label),
            value = activeVariant.trend?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            highlighted = true,
            modifier = Modifier.weight(1f),
        )
        PriceMetricTile(
            label = stringResource(R.string.pricing_low_label),
            value = activeVariant.low?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            highlighted = false,
            modifier = Modifier.weight(1f),
        )
        PriceMetricTile(
            label = stringResource(R.string.pricing_avg_label),
            value = activeVariant.avg?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            highlighted = false,
            modifier = Modifier.weight(1f),
        )
    }

    val hasAverages = activeVariant.avg1 != null || activeVariant.avg7 != null || activeVariant.avg30 != null
    if (hasAverages) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HistoryStatColumn(
                label = stringResource(R.string.pricing_avg1_label),
                value = activeVariant.avg1?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            )
            HistoryStatColumn(
                label = stringResource(R.string.pricing_avg7_label),
                value = activeVariant.avg7?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            )
            HistoryStatColumn(
                label = stringResource(R.string.pricing_avg30_label),
                value = activeVariant.avg30?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            )
        }
    }
}

@Composable
private fun VariantToggleTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            Color.Transparent
        },
        label = "variantTabBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "variantTabText",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PriceMetricTile(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (highlighted) {
        TcgTheme.colors.tcgGold.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val border = if (highlighted) {
        BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.5f))
    } else {
        null
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = border,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HistoryStatColumn(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Compact Cardmarket summary strip for ScanResultScreen's TopMatchCard.
 */
@Composable
fun CardMarketPricingStrip(
    pricingState: CardPricingState?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
        border = BorderStroke(
            width = 1.dp,
            color = if (pricingState is CardPricingState.Loaded) {
                TcgTheme.colors.tcgGold.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            },
        ),
    ) {
        when (pricingState) {
            null, CardPricingState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = TcgTheme.colors.tcgGold,
                    )
                    Text(
                        text = stringResource(R.string.pricing_loading),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            CardPricingState.Unavailable -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sell,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.pricing_unavailable),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is CardPricingState.Loaded -> {
                val pricing = pricingState.pricing
                val primaryVariant = if (pricing.normal.hasAnyPrice) pricing.normal else pricing.holo
                val primaryPrice = primaryVariant.primaryPrice
                val lowPrice = primaryVariant.low
                val holoPrice = if (pricing.normal.hasAnyPrice) pricing.holo.primaryPrice else null

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Euro,
                                contentDescription = null,
                                tint = TcgTheme.colors.tcgGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.pricing_cardmarket_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        if (primaryPrice != null) {
                            Text(
                                text = formatCardPrice(primaryPrice, pricing.currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (lowPrice != null || holoPrice != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (lowPrice != null) {
                                Chip(
                                    label = stringResource(
                                        R.string.pricing_low_chip_format,
                                        formatCardPrice(lowPrice, pricing.currency),
                                    ),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                )
                            }
                            if (holoPrice != null) {
                                Chip(
                                    label = stringResource(
                                        R.string.pricing_holo_chip_format,
                                        formatCardPrice(holoPrice, pricing.currency),
                                    ),
                                    containerColor = TcgTheme.colors.holoAccent.copy(alpha = 0.16f),
                                    contentColor = TcgTheme.colors.holoAccent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CardMarketPricingCardPreview() {
    val sample = CardMarketPricing(
        currency = "EUR",
        updated = "2026-04-01T10:00:00Z",
        normal = CardMarketPriceVariant(
            trend = 14.85f,
            low = 11.20f,
            avg = 15.10f,
            avg1 = 14.50f,
            avg7 = 14.90f,
            avg30 = 13.80f,
        ),
        holo = CardMarketPriceVariant(
            trend = 29.40f,
            low = 24.00f,
            avg = 30.15f,
            avg1 = 28.90f,
            avg7 = 29.10f,
            avg30 = 27.50f,
        ),
    )
    TcgScannerTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardMarketPricingCard(pricingState = CardPricingState.Loaded(sample))
            CardMarketPricingStrip(pricingState = CardPricingState.Loaded(sample))
        }
    }
}
