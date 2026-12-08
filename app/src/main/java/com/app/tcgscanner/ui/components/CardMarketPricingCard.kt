package com.app.tcgscanner.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AttachMoney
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardMarketPriceVariant
import com.app.tcgscanner.models.CardMarketPricing
import com.app.tcgscanner.models.CardPricing
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.TcgPlayerPriceVariant
import com.app.tcgscanner.models.TcgPlayerPricing
import com.app.tcgscanner.models.TcgPlayerVariantType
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
    isDefault: Boolean = false,
) {
    val cardmarketPricing = (pricingState as? CardPricingState.Loaded)?.pricing?.cardmarket
    PricingProviderCardShell(
        title = stringResource(R.string.pricing_cardmarket_title),
        icon = Icons.AutoMirrored.Outlined.TrendingUp,
        accent = TcgTheme.colors.tcgGold,
        updatedDate = cardmarketPricing?.updatedDate,
        isDefault = isDefault,
        modifier = modifier,
    ) {
        when (pricingState) {
            null, CardPricingState.Loading -> {
                PricingLoadingRow(
                    message = stringResource(R.string.pricing_loading),
                    accent = TcgTheme.colors.tcgGold,
                )
            }

            CardPricingState.Unavailable -> {
                Text(
                    text = stringResource(R.string.pricing_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is CardPricingState.Loaded -> {
                if (cardmarketPricing != null) {
                    LoadedCardMarketBody(pricing = cardmarketPricing)
                } else {
                    Text(
                        text = stringResource(R.string.pricing_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Full TCGplayer pricing showcase card used on the Card Detail screen.
 */
@Composable
fun TcgPlayerPricingCard(
    pricingState: CardPricingState?,
    modifier: Modifier = Modifier,
    isDefault: Boolean = false,
) {
    val tcgPlayerPricing = (pricingState as? CardPricingState.Loaded)?.pricing?.tcgplayer
    PricingProviderCardShell(
        title = stringResource(R.string.pricing_tcgplayer_title),
        icon = Icons.Outlined.AttachMoney,
        accent = TcgTheme.colors.holoAccent,
        updatedDate = tcgPlayerPricing?.updatedDate,
        isDefault = isDefault,
        modifier = modifier,
    ) {
        when (pricingState) {
            null, CardPricingState.Loading -> {
                PricingLoadingRow(
                    message = stringResource(R.string.pricing_tcgplayer_loading),
                    accent = TcgTheme.colors.holoAccent,
                )
            }

            CardPricingState.Unavailable -> {
                Text(
                    text = stringResource(R.string.pricing_tcgplayer_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is CardPricingState.Loaded -> {
                if (tcgPlayerPricing != null) {
                    LoadedTcgPlayerBody(pricing = tcgPlayerPricing)
                } else {
                    Text(
                        text = stringResource(R.string.pricing_tcgplayer_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PricingProviderCardShell(
    title: String,
    icon: ImageVector,
    accent: Color,
    updatedDate: String?,
    isDefault: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isDefault) 1.25.dp else 1.dp,
            color = if (isDefault) {
                accent.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            },
        ),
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
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                updatedDate?.let { date ->
                    Chip(
                        label = stringResource(R.string.pricing_updated_format, date),
                    )
                }
            }

            content()
        }
    }
}

@Composable
private fun PricingLoadingRow(
    message: String,
    accent: Color,
) {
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
            color = accent,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
            highlightAccent = TcgTheme.colors.tcgGold,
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
private fun LoadedTcgPlayerBody(
    pricing: TcgPlayerPricing,
) {
    val variants = pricing.variants
    if (variants.isEmpty()) return

    var selectedIndex by rememberSaveable(pricing) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, variants.lastIndex)
    val activeVariant = variants[safeIndex]
    val dash = stringResource(R.string.pricing_dash)

    if (variants.size > 1) {
        val isScrollable = variants.size > 3
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (isScrollable) {
                        Modifier.horizontalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            variants.forEachIndexed { index, variant ->
                VariantToggleTab(
                    label = stringResource(variant.type.labelResId()),
                    selected = index == safeIndex,
                    onClick = { selectedIndex = index },
                    modifier = if (isScrollable) {
                        Modifier
                    } else {
                        Modifier.weight(1f)
                    },
                )
            }
        }
    } else if (activeVariant.type != TcgPlayerVariantType.NORMAL) {
        Chip(
            label = stringResource(activeVariant.type.labelResId()),
            containerColor = TcgTheme.colors.holoAccent.copy(alpha = 0.16f),
            contentColor = TcgTheme.colors.holoAccent,
        )
    }

    // Main 3-column metrics: Market / Low / Mid
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PriceMetricTile(
            label = stringResource(R.string.pricing_market_label),
            value = activeVariant.market?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            highlighted = true,
            highlightAccent = TcgTheme.colors.holoAccent,
            modifier = Modifier.weight(1f),
        )
        PriceMetricTile(
            label = stringResource(R.string.pricing_low_label),
            value = activeVariant.low?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            highlighted = false,
            modifier = Modifier.weight(1f),
        )
        PriceMetricTile(
            label = stringResource(R.string.pricing_mid_label),
            value = activeVariant.mid?.let { formatCardPrice(it, pricing.currency) } ?: dash,
            highlighted = false,
            modifier = Modifier.weight(1f),
        )
    }

    val hasExtraStats = activeVariant.high != null || activeVariant.directLow != null
    if (hasExtraStats) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            if (activeVariant.high != null) {
                HistoryStatColumn(
                    label = stringResource(R.string.pricing_high_label),
                    value = formatCardPrice(activeVariant.high, pricing.currency),
                )
            }
            if (activeVariant.directLow != null) {
                HistoryStatColumn(
                    label = stringResource(R.string.pricing_direct_low_label),
                    value = formatCardPrice(activeVariant.directLow, pricing.currency),
                )
            }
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
            .padding(horizontal = 10.dp, vertical = 7.dp),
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
    highlightAccent: Color = TcgTheme.colors.tcgGold,
) {
    val containerColor = if (highlighted) {
        highlightAccent.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val border = if (highlighted) {
        BorderStroke(1.dp, highlightAccent.copy(alpha = 0.5f))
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
 * Compact provider-aware pricing summary strip for ScanResultScreen's TopMatchCard.
 */
@Composable
fun CardPricingStrip(
    pricingState: CardPricingState?,
    provider: PricingProvider,
    modifier: Modifier = Modifier,
) {
    val accent = when (provider) {
        PricingProvider.CARDMARKET -> TcgTheme.colors.tcgGold
        PricingProvider.TCGPLAYER -> TcgTheme.colors.holoAccent
    }
    val hasProviderData = when (pricingState) {
        is CardPricingState.Loaded -> when (provider) {
            PricingProvider.CARDMARKET -> pricingState.pricing.cardmarket != null
            PricingProvider.TCGPLAYER -> pricingState.pricing.tcgplayer != null
        }

        else -> false
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasProviderData) {
                accent.copy(alpha = 0.45f)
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
                        color = accent,
                    )
                    Text(
                        text = stringResource(
                            when (provider) {
                                PricingProvider.CARDMARKET -> R.string.pricing_loading
                                PricingProvider.TCGPLAYER -> R.string.pricing_tcgplayer_loading
                            },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            CardPricingState.Unavailable -> {
                PricingStripUnavailableRow(provider = provider)
            }

            is CardPricingState.Loaded -> {
                when (provider) {
                    PricingProvider.CARDMARKET -> {
                        val cm = pricingState.pricing.cardmarket
                        if (cm == null) {
                            PricingStripUnavailableRow(provider = provider)
                        } else {
                            CardMarketStripContent(pricing = cm)
                        }
                    }

                    PricingProvider.TCGPLAYER -> {
                        val tp = pricingState.pricing.tcgplayer
                        if (tp == null) {
                            PricingStripUnavailableRow(provider = provider)
                        } else {
                            TcgPlayerStripContent(pricing = tp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PricingStripUnavailableRow(
    provider: PricingProvider,
) {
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
            text = stringResource(
                when (provider) {
                    PricingProvider.CARDMARKET -> R.string.pricing_unavailable
                    PricingProvider.TCGPLAYER -> R.string.pricing_tcgplayer_unavailable
                },
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CardMarketStripContent(
    pricing: CardMarketPricing,
) {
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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

@Composable
private fun TcgPlayerStripContent(
    pricing: TcgPlayerPricing,
) {
    val primaryVariant = pricing.primaryVariant ?: return
    val primaryPrice = primaryVariant.primaryPrice
    val lowPrice = primaryVariant.low
    val secondaryVariant = pricing.secondaryVariant
    val secondaryPrice = secondaryVariant?.primaryPrice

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
                    imageVector = Icons.Outlined.AttachMoney,
                    contentDescription = null,
                    tint = TcgTheme.colors.holoAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.pricing_tcgplayer_title),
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

        if (lowPrice != null || secondaryPrice != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                if (secondaryVariant != null && secondaryPrice != null) {
                    val formattedSecondary = formatCardPrice(secondaryPrice, pricing.currency)
                    val chipLabel = when (secondaryVariant.type) {
                        TcgPlayerVariantType.HOLOFOIL,
                        TcgPlayerVariantType.REVERSE_HOLOFOIL,
                        -> stringResource(R.string.pricing_holo_chip_format, formattedSecondary)

                        else -> stringResource(
                            R.string.pricing_variant_chip_format,
                            stringResource(secondaryVariant.type.labelResId()),
                            formattedSecondary,
                        )
                    }
                    Chip(
                        label = chipLabel,
                        containerColor = TcgTheme.colors.holoAccent.copy(alpha = 0.16f),
                        contentColor = TcgTheme.colors.holoAccent,
                    )
                }
            }
        }
    }
}

@StringRes
fun TcgPlayerVariantType.labelResId(): Int = when (this) {
    TcgPlayerVariantType.NORMAL -> R.string.pricing_variant_normal
    TcgPlayerVariantType.HOLOFOIL -> R.string.pricing_variant_holofoil
    TcgPlayerVariantType.REVERSE_HOLOFOIL -> R.string.pricing_variant_reverse_holofoil
    TcgPlayerVariantType.FIRST_EDITION -> R.string.pricing_variant_first_edition
    TcgPlayerVariantType.FIRST_EDITION_HOLOFOIL -> R.string.pricing_variant_first_edition_holofoil
    TcgPlayerVariantType.UNLIMITED -> R.string.pricing_variant_unlimited
    TcgPlayerVariantType.UNLIMITED_HOLOFOIL -> R.string.pricing_variant_unlimited_holofoil
}

@Preview(showBackground = true)
@Composable
private fun PricingCardsPreview() {
    val sampleCardMarket = CardMarketPricing(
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
    val sampleTcgPlayer = TcgPlayerPricing(
        currency = "USD",
        updated = "2026-04-01T10:00:00Z",
        variants = listOf(
            TcgPlayerPriceVariant(
                type = TcgPlayerVariantType.NORMAL,
                market = 16.20f,
                low = 12.50f,
                mid = 16.80f,
                high = 24.00f,
                directLow = 14.10f,
            ),
            TcgPlayerPriceVariant(
                type = TcgPlayerVariantType.REVERSE_HOLOFOIL,
                market = 31.50f,
                low = 25.00f,
                mid = 32.00f,
                high = 45.00f,
            ),
        ),
    )
    val state = CardPricingState.Loaded(
        CardPricing(
            cardmarket = sampleCardMarket,
            tcgplayer = sampleTcgPlayer,
        ),
    )
    TcgScannerTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TcgPlayerPricingCard(pricingState = state, isDefault = true)
            CardMarketPricingCard(pricingState = state, isDefault = false)
            CardPricingStrip(pricingState = state, provider = PricingProvider.TCGPLAYER)
        }
    }
}
